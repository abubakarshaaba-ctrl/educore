<?php

namespace Tests\Feature;

use App\Models\PlatformAgent;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;
use Illuminate\Http\UploadedFile;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Storage;
use Tests\TestCase;

class AgentChatTest extends TestCase
{
    protected function setUp(): void
    {
        parent::setUp();
        if (config('database.default') !== 'sqlite' || config('database.connections.sqlite.database') !== ':memory:') {
            $this->markTestSkipped('Requires an isolated in-memory database.');
        }

        Schema::create('platform_agents', function (Blueprint $table) {
            $table->id();
            $table->string('name');
            $table->string('password');
            $table->string('email')->nullable();
            $table->timestamp('last_login_at')->nullable();
            $table->boolean('is_active')->default(true);
            $table->timestamps();
            $table->softDeletes();
        });
        (require database_path('migrations/2026_12_18_210000_create_agent_chat_messages_table.php'))->up();
        (require database_path('migrations/2026_12_18_220000_add_agent_chat_attachments.php'))->up();
    }

    public function test_private_and_group_attachments_follow_conversation_access(): void
    {
        Storage::fake('local');
        $first = PlatformAgent::create(['name' => 'First', 'password' => 'one']);
        $second = PlatformAgent::create(['name' => 'Second', 'password' => 'two']);
        $this->enterPortal($first);

        foreach (['private', 'group'] as $channel) {
            $file = UploadedFile::fake()->createWithContent('notes.txt', 'Meeting notes for agents');
            $this->post(route('agent.portal.chat.send', $channel), ['attachment' => $file])
                ->assertSessionHasNoErrors()->assertRedirect();
            $message = DB::table('agent_chat_messages')->latest('id')->first();
            Storage::disk('local')->assertExists($message->attachment_path);
            $links[$channel] = route('agent.portal.chat.download', [$channel, $message->id]);
            $this->get($links[$channel])->assertDownload('notes.txt');
        }
        $this->enterPortal($second);
        $this->get($links['private'])->assertNotFound();
        $this->get($links['group'])->assertDownload('notes.txt');
        $second->update(['is_active' => false]);
        $this->get($links['group'])->assertRedirect(route('agent.portal.login'));
    }

    public function test_voice_notes_play_inline_only_in_the_authorized_conversation(): void
    {
        Storage::fake('local');
        $sender = PlatformAgent::create(['name' => 'Sender', 'password' => 'one']);
        $other = PlatformAgent::create(['name' => 'Other', 'password' => 'two']);
        $this->enterPortal($sender);
        // A short silent Opus recording in an Ogg container.
        $audio = base64_decode('T2dnUwACAAAAAAAAAAB2r/mPAAAAAGrdfMYBE09wdXNIZWFkAQE4AUAfAAAAAABPZ2dTAAAAAAAAAAAAAHav+Y8BAAAAN71b8QE9T3B1c1RhZ3MMAAAATGF2ZjYxLjcuMTAzAQAAAB0AAABlbmNvZGVyPUxhdmM2MS4xOS4xMDEgbGlib3B1c09nZ1MABJgKAAAAAAAAdq/5jwIAAACzPOQmAwMDA5j//pj//pj//g==');
        foreach (['private', 'group'] as $channel) {
            $file = UploadedFile::fake()->createWithContent('Voice note.ogg', $audio);
            $this->post(route('agent.portal.chat.send', $channel), ['attachment' => $file])
                ->assertSessionHasNoErrors()->assertRedirect();
            $id = DB::table('agent_chat_messages')->max('id');
            $links[$channel] = route('agent.portal.chat.download', [$channel, $id]);
            $this->get($links[$channel])->assertOk()->assertHeader('Content-Type', 'audio/ogg');
            $this->get(route('agent.portal.chat.show', $channel), ['X-Requested-With' => 'XMLHttpRequest'])
                ->assertOk()->assertSee('<audio controls', false);
        }
        $this->enterPortal($other);
        $this->get($links['private'])->assertNotFound();
        $this->get($links['group'])->assertOk();
    }

    public function test_browser_push_respects_conversations_and_skips_sender_and_old_messages(): void
    {
        Schema::create('users', function (Blueprint $table) {
            $table->id();
            $table->boolean('is_super_admin');
            $table->boolean('is_active');
            $table->softDeletes();
        });
        (require database_path('migrations/2026_12_18_230000_create_agent_chat_push_devices.php'))->up();
        $first = PlatformAgent::create(['name' => 'First', 'password' => 'one']);
        $second = PlatformAgent::create(['name' => 'Second', 'password' => 'two']);
        $this->enterPortal($first);
        $this->post(route('agent.portal.chat.send', 'group'), ['body' => 'Before enrolment'])->assertRedirect();
        $this->enterPortal($second);
        $this->postJson(route('agent.portal.chat.device'), ['token' => 'browser-two'])->assertNoContent();
        $this->post(route('agent.portal.chat.send', 'group'), ['body' => 'Own message'])->assertRedirect();
        $this->enterPortal($first);
        $this->post(route('agent.portal.chat.send', 'private'), ['body' => 'Private'])->assertRedirect();
        $this->post(route('agent.portal.chat.send', 'group'), ['body' => 'Group'])->assertRedirect();
        $this->mock(\App\Services\Notifications\PushNotificationService::class)
            ->shouldReceive('sendChatBrowserAlert')->once()
            ->with('browser-two', route('agent.portal.chat.show', 'group', false), \Mockery::type('string'))
            ->andReturn('sent');
        $this->artisan('agents:send-chat-push')->assertSuccessful();
        $this->artisan('agents:send-chat-push')->assertSuccessful();
        $second->update(['is_active' => false]);
        $this->post(route('agent.portal.chat.send', 'group'), ['body' => 'After deactivation'])->assertRedirect();
        $this->artisan('agents:send-chat-push')->assertSuccessful();
        $this->assertDatabaseMissing('agent_chat_push_devices', ['agent_id' => $second->id]);
    }

    public function test_notification_registration_is_idempotent_and_reports_missing_storage(): void
    {
        $agent = PlatformAgent::create(['name' => 'Agent', 'password' => 'one']);
        $this->enterPortal($agent);
        $url = route('agent.portal.chat.device');
        $this->postJson($url, ['token' => 'android-one'])->assertStatus(503);
        Schema::create('users', function (Blueprint $table) { $table->id(); });
        (require database_path('migrations/2026_12_19_150000_repair_agent_chat_push_storage.php'))->up();
        $this->postJson($url, ['token' => 'android-one'])->assertNoContent();
        $this->postJson(route('agent.portal.chat.send', 'group'), ['body' => 'Later'])->assertCreated();
        $this->postJson($url, ['token' => 'android-one'])->assertNoContent();
        $this->assertDatabaseCount('agent_chat_push_devices', 1);
        $this->assertDatabaseHas('agent_chat_push_devices', ['agent_id' => $agent->id, 'last_message_id' => 0]);
        $this->deleteJson($url, ['token' => 'android-one'])->assertNoContent();
        $this->assertDatabaseCount('agent_chat_push_devices', 0);
    }

    public function test_failed_delivery_preserves_cursor_and_retries_without_resending_accepted_alerts(): void
    {
        Schema::create('users', function (Blueprint $table) { $table->id(); });
        (require database_path('migrations/2026_12_18_230000_create_agent_chat_push_devices.php'))->up();
        $sender = PlatformAgent::create(['name' => 'Sender', 'password' => 'one']);
        $recipient = PlatformAgent::create(['name' => 'Recipient', 'password' => 'two']);
        $this->enterPortal($recipient);
        $this->postJson(route('agent.portal.chat.device'), ['token' => 'recipient-device'])->assertNoContent();
        $this->enterPortal($sender);
        $this->postJson(route('agent.portal.chat.send', 'group'), ['body' => 'New message'])->assertCreated();
        $this->mock(\App\Services\Notifications\PushNotificationService::class)
            ->shouldReceive('sendChatBrowserAlert')->twice()
            ->with('recipient-device', route('agent.portal.chat.show', 'group', false), \Mockery::type('string'))
            ->andReturn('retry', 'sent');
        $this->artisan('agents:send-chat-push')->assertExitCode(1);
        $this->assertDatabaseHas('agent_chat_push_devices', ['agent_id' => $recipient->id, 'last_message_id' => 0]);
        $this->artisan('agents:send-chat-push')->assertSuccessful();
        $this->assertDatabaseHas('agent_chat_push_devices', ['agent_id' => $recipient->id,
            'last_message_id' => DB::table('agent_chat_messages')->max('id')]);
        $this->artisan('agents:send-chat-push')->assertSuccessful();
    }

    public function test_private_photo_renders_inline_and_remains_scoped_to_its_agent(): void
    {
        Storage::fake('local');
        $sender = PlatformAgent::create(['name' => 'Sender', 'password' => 'one']);
        $other = PlatformAgent::create(['name' => 'Other', 'password' => 'two']);
        $this->enterPortal($sender);
        $photo = UploadedFile::fake()->image('photo.jpg');
        $this->post(route('agent.portal.chat.send', 'private'), ['attachment' => $photo, 'body' => 'Sample caption'])
            ->assertSessionHasNoErrors()->assertRedirect();
        $id = DB::table('agent_chat_messages')->max('id');
        $url = route('agent.portal.chat.download', ['private', $id]);
        $this->get(route('agent.portal.chat.show', 'private'), ['X-Requested-With' => 'XMLHttpRequest'])
            ->assertOk()->assertSee('class="chat-photo"', false)->assertSee($url)->assertSee('Sample caption');
        $this->get($url)->assertOk()->assertHeader('Content-Type', 'image/jpeg');
        $this->enterPortal($other);
        $this->get($url)->assertNotFound();
        $this->get(route('agent.portal.chat.download', ['group', $id]))->assertNotFound();
    }

    public function test_android_sign_in_and_private_history_use_the_authenticated_agent(): void
    {
        $agent = PlatformAgent::create(['name' => 'Mobile agent', 'email' => 'agent@example.test',
            'password' => \Illuminate\Support\Facades\Hash::make('agent-test-password'), 'is_active' => true]);
        $this->getJson(route('agent.portal.login'))->assertOk()->assertJsonStructure(['csrf']);
        $credentials = ['email' => $agent->email, 'password' => 'agent-test-password'];
        $this->postJson(route('agent.portal.login.post'), array_merge($credentials, ['password' => 'wrong']))
            ->assertStatus(422)->assertSessionMissing('agent_id');
        $this->postJson(route('agent.portal.login.post'), $credentials)->assertOk()
            ->assertJsonStructure(['csrf', 'name'])->assertSessionHas('agent_id', $agent->id);
        $chat = route('agent.portal.chat.show', 'private');
        $this->postJson($chat, ['body' => 'Private update'])->assertCreated();
        $this->getJson($chat)->assertOk()->assertJsonPath('items.0.detail', 'Private update');
        $this->postJson(route('agent.portal.logout'))->assertOk()->assertSessionMissing('agent_id');
        $this->getJson($chat)->assertUnauthorized();
        $agent->update(['is_active' => false]);
        $this->postJson(route('agent.portal.login.post'), $credentials)->assertForbidden();
    }

    public function test_mobile_ownership_and_incremental_updates_are_scoped_to_the_conversation(): void
    {
        $first = PlatformAgent::create(['name' => 'Same name', 'password' => 'one']);
        $second = PlatformAgent::create(['name' => 'Same name', 'password' => 'two']);
        $group = route('agent.portal.chat.show', 'group');
        $private = route('agent.portal.chat.show', 'private');

        $this->enterPortal($first);
        $id = $this->postJson($group, ['body' => 'First'])
            ->assertCreated()->assertJsonPath('item.mine', true)->json('item.id');
        $this->postJson($private, ['body' => 'Private'])->assertCreated();
        $this->enterPortal($second);
        $this->postJson($group, ['body' => 'Second'])->assertCreated()->assertJsonPath('item.mine', true);
        $this->getJson($group)->assertOk()->assertJsonPath('items.0.mine', false)
            ->assertJsonPath('items.1.mine', true);
        $this->getJson($group.'?after='.$id)->assertOk()->assertJsonCount(1, 'items')
            ->assertJsonPath('items.0.detail', 'Second')->assertJsonPath('has_more', false);
        $this->getJson($private.'?after=0')->assertOk()->assertJsonCount(0, 'items');
    }

    private function enterPortal(PlatformAgent $agent): void
    {
        $this->withSession(['agent_id' => $agent->id, 'agent_password_version' => hash('sha256', $agent->password)]);
    }

    public function test_agents_share_group_messages_and_only_read_their_own_private_messages(): void
    {
        $first = PlatformAgent::create(['name' => 'First agent', 'password' => 'first']);
        $second = PlatformAgent::create(['name' => 'Second agent', 'password' => 'second']);
        $this->enterPortal($first);
        $private = route('agent.portal.chat.send', 'private');
        $group = route('agent.portal.chat.send', 'group');
        $this->post($private, ['body' => 'Private commission question', 'private_agent_id' => $second->id])->assertRedirect($private);
        $this->post($group, ['body' => 'Welcome everyone'])->assertRedirect($group);
        $this->withHeader('X-Requested-With', 'XMLHttpRequest');
        $this->get($private)->assertOk()->assertSee('Private commission question')->assertDontSee('Welcome everyone');
        $this->enterPortal($second);
        $this->get($private)->assertOk()->assertDontSee('Private commission question');
        $this->get($group)->assertOk()->assertSee('Welcome everyone')->assertDontSee('Private commission question');

        $second->update(['is_active' => false]);
        $this->get($group)->assertRedirect(route('agent.portal.login'));
        $this->enterPortal($second);
        $this->post($group, ['body' => 'After deactivation'])->assertRedirect(route('agent.portal.login'));
        $this->assertDatabaseMissing('agent_chat_messages', ['body' => 'After deactivation']);
    }
}


