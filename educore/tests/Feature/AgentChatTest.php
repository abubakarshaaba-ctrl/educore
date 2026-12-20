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
        (require database_path('migrations/2026_12_20_120000_add_agent_chat_receipts_and_idempotency.php'))->up();
    }

    private function createAdmins(int $count = 1): array
    {
        Schema::create('users', function (Blueprint $table) {
            $table->id();
            $table->string('name')->default('Admin');
            $table->string('email')->nullable();
            $table->string('password')->nullable();
            $table->boolean('is_super_admin')->default(true);
            $table->boolean('is_active')->default(true);
            $table->softDeletes();
        });
        $ids = [];
        for ($i = 0; $i < $count; $i++) {
            $ids[] = DB::table('users')->insertGetId([
                'name' => 'Admin '.($i + 1),
                'email' => 'admin'.($i + 1).'@example.test',
                'is_super_admin' => true,
                'is_active' => true,
            ]);
        }
        return $ids;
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
            ->with('browser-two', route('agent.portal.chat.show', 'group', false), \Mockery::type('string'), null, null, ['title' => 'EduCoreNG Agents', 'body' => 'First: Group'])
            ->andReturn('sent');
        $this->artisan('agents:send-chat-push')->assertSuccessful();
        $this->artisan('agents:send-chat-push')->assertSuccessful();
        $second->update(['is_active' => false]);
        $this->post(route('agent.portal.chat.send', 'group'), ['body' => 'After deactivation'])->assertRedirect();
        $this->artisan('agents:send-chat-push')->assertSuccessful();
        $this->assertDatabaseMissing('agent_chat_push_devices', ['agent_id' => $second->id]);
    }


    public function test_quick_dispatch_targets_private_recipient_beyond_unrelated_devices_and_retries_in_order(): void
    {
        [$adminId] = $this->createAdmins();
        (require database_path('migrations/2026_12_18_230000_create_agent_chat_push_devices.php'))->up();
        for ($i = 0; $i < 7; $i++) {
            $unrelated = PlatformAgent::create(['name' => 'Unrelated '.$i, 'password' => 'one']);
            $this->enterPortal($unrelated);
            $this->postJson(route('agent.portal.chat.device'), ['token' => 'unrelated-'.$i])->assertNoContent();
        }
        $recipient = PlatformAgent::create(['name' => 'Recipient', 'password' => 'two']);
        $this->enterPortal($recipient);
        $this->postJson(route('agent.portal.chat.device'), ['token' => 'target-device'])->assertNoContent();
        $chat = app(\App\Services\AgentChat\AgentChatService::class);
        $first = $chat->createMessage('admin', $adminId, 'Admin', $recipient->id, 'First')['row'];
        $second = $chat->createMessage('admin', $adminId, 'Admin', $recipient->id, 'Second')['row'];
        $mock = $this->mock(\App\Services\Notifications\PushNotificationService::class);
        $destination = route('agent.portal.chat.show', 'private', false);
        $mock->shouldReceive('sendChatBrowserAlert')->once()->with('target-device', $destination, 'chat-'.$first->id, null, null, ['title' => 'Admin', 'body' => 'First'])->ordered()->andReturn('sent');
        $mock->shouldReceive('sendChatBrowserAlert')->once()->with('target-device', $destination, 'chat-'.$second->id, null, null, ['title' => 'Admin', 'body' => 'Second'])->ordered()->andReturn('sent');

        $device = DB::table('agent_chat_push_devices')->where('agent_id', $recipient->id)->first();
        $claim = \Illuminate\Support\Facades\Cache::lock('educore:agent-chat-push:device:'.$device->id, 180);
        $this->assertTrue($claim->get());
        try {
            $this->artisan('agents:send-chat-push', ['--quick' => true, '--message-id' => $second->id])->assertSuccessful();
            $this->assertDatabaseHas('agent_chat_push_devices', ['id' => $device->id, 'last_message_id' => 0]);
        } finally {
            $claim->release();
        }

        $this->artisan('agents:send-chat-push', ['--quick' => true, '--message-id' => $second->id])->assertSuccessful();
        $this->assertDatabaseHas('agent_chat_push_devices', ['id' => $device->id, 'last_message_id' => $second->id]);
        $this->artisan('agents:send-chat-push', ['--quick' => true, '--message-id' => $second->id])->assertSuccessful();
        $this->artisan('agents:send-chat-push')->assertSuccessful();
    }


    public function test_native_background_receipt_is_scoped_idempotent_and_never_marks_read(): void
    {
        [$adminId] = $this->createAdmins();
        (require database_path('migrations/2026_12_18_230000_create_agent_chat_push_devices.php'))->up();
        (require database_path('migrations/2026_12_20_150000_add_native_agent_chat_push_binding.php'))->up();
        $agent = PlatformAgent::create(['name' => 'Recipient', 'password' => 'one']);
        $other = PlatformAgent::create(['name' => 'Other', 'password' => 'two']);
        $key = str_repeat('a', 64);
        $this->enterPortal($agent);
        $this->postJson(route('agent.portal.chat.device'), ['token' => 'native-one', 'native_key' => $key])->assertNoContent();
        $device = DB::table('agent_chat_push_devices')->where('agent_id', $agent->id)->first();
        $chat = app(\App\Services\AgentChat\AgentChatService::class);
        $message = $chat->createMessage('admin', $adminId, 'Admin', $agent->id, 'Private')['row'];
        $foreign = $chat->createMessage('admin', $adminId, 'Admin', $other->id, 'Other')['row'];
        $push = app(\App\Services\AgentChat\NativeChatPush::class);
        $ticket = $push->ticket($device, $message->id);
        $this->assertNotNull($ticket);
        $this->assertNull($push->ticket($device, $foreign->id));
        $url = '/api/v1/agent-chat/native-delivered';
        $this->postJson($url, ['ticket' => 'invalid'])->assertNotFound();
        $this->postJson($url, ['ticket' => $ticket])->assertNoContent();
        $receipt = DB::table('agent_chat_message_receipts')->where('message_id', $message->id)->where('recipient_type', 'agent')->first();
        $this->assertNotNull($receipt->delivered_at);
        $this->assertNull($receipt->read_at);
        $this->travel(2)->minutes();
        $this->postJson($url, ['ticket' => $ticket])->assertNoContent();
        $this->assertDatabaseHas('agent_chat_message_receipts', ['id' => $receipt->id, 'delivered_at' => $receipt->delivered_at, 'read_at' => null]);
        $this->travel(31)->hours();
        $this->postJson($url, ['ticket' => $ticket])->assertNotFound();
        $fresh = $push->ticket($device, $message->id);
        $this->deleteJson(route('agent.portal.chat.device'), ['native_key' => $key])->assertNoContent();
        $this->postJson($url, ['ticket' => $fresh])->assertNotFound();
    }

    public function test_native_token_rotation_preserves_cursor_and_refuses_other_bindings(): void
    {
        $this->createAdmins();
        (require database_path('migrations/2026_12_18_230000_create_agent_chat_push_devices.php'))->up();
        (require database_path('migrations/2026_12_20_150000_add_native_agent_chat_push_binding.php'))->up();
        $first = PlatformAgent::create(['name' => 'First', 'password' => 'one']);
        $second = PlatformAgent::create(['name' => 'Second', 'password' => 'two']);
        $key = str_repeat('b', 64);
        $this->enterPortal($first);
        $this->postJson(route('agent.portal.chat.device'), ['token' => 'old-native', 'native_key' => $key])->assertNoContent();
        DB::table('agent_chat_push_devices')->where('agent_id', $first->id)->update(['last_message_id' => 42, 'native_token_invalid_at' => now()]);
        $this->enterPortal($second);
        $this->postJson(route('agent.portal.chat.device'), ['token' => 'other-device', 'native_key' => str_repeat('c', 64)])->assertNoContent();
        $url = '/api/v1/agent-chat/native-rotate';
        $this->postJson($url, ['key' => str_repeat('d', 64), 'token' => 'new-native'])->assertNotFound();
        $this->postJson($url, ['key' => $key, 'token' => 'other-device'])->assertStatus(409);
        $this->postJson($url, ['key' => $key, 'token' => 'new-native'])->assertNoContent();
        $this->assertDatabaseHas('agent_chat_push_devices', ['agent_id' => $first->id, 'token_hash' => hash('sha256', 'new-native'), 'last_message_id' => 42, 'native_token_invalid_at' => null]);
        $this->assertDatabaseHas('agent_chat_push_devices', ['agent_id' => $second->id, 'token_hash' => hash('sha256', 'other-device')]);
        $first->update(['is_active' => false]);
        $this->postJson($url, ['key' => $key, 'token' => 'another-native'])->assertNotFound();
    }


    public function test_push_preview_is_not_exposed_to_unmaterialized_recipient(): void
    {
        $this->createAdmins();
        (require database_path('migrations/2026_12_18_230000_create_agent_chat_push_devices.php'))->up();
        $sender = PlatformAgent::create(['name' => 'Sender', 'password' => 'one']);
        $recipient = PlatformAgent::create(['name' => 'Inactive at send', 'password' => 'two']);
        $this->enterPortal($recipient);
        $this->postJson(route('agent.portal.chat.device'), ['token' => 'later-device'])->assertNoContent();
        $recipient->update(['is_active' => false]);
        $this->enterPortal($sender);
        $this->postJson(route('agent.portal.chat.send', 'group'), ['body' => 'Private preview text'])->assertCreated();
        $recipient->update(['is_active' => true]);
        $this->mock(\App\Services\Notifications\PushNotificationService::class)
            ->shouldReceive('sendChatBrowserAlert')->once()
            ->with('later-device', route('agent.portal.chat.show', 'group', false), \Mockery::type('string'), null, null, null)
            ->andReturn('sent');
        $this->artisan('agents:send-chat-push')->assertSuccessful();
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

    public function test_admin_notification_registration_is_idempotent_and_never_returns_500(): void
    {
        [$adminId] = $this->createAdmins();
        $admin = \App\Models\User::findOrFail($adminId);
        (require database_path('migrations/2026_12_18_230000_create_agent_chat_push_devices.php'))->up();
        $this->actingAs($admin);
        $url = route('super.agents.chat.device');

        $this->postJson($url, ['token' => 'admin-device'])->assertNoContent();
        $this->postJson($url, ['token' => 'admin-device'])->assertNoContent();
        $this->assertDatabaseCount('agent_chat_push_devices', 1);
        $this->assertDatabaseHas('agent_chat_push_devices', [
            'admin_id' => $adminId, 'agent_id' => null,
        ]);
        $this->deleteJson($url, ['token' => 'admin-device'])->assertNoContent();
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
            ->with('recipient-device', route('agent.portal.chat.show', 'group', false), \Mockery::type('string'), null, null, ['title' => 'EduCoreNG Agents', 'body' => 'Sender: New message'])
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

    public function test_send_retries_are_idempotent_per_sender_and_conversation(): void
    {
        Storage::fake('local');
        $this->createAdmins();
        $sender = PlatformAgent::create(['name' => 'Sender', 'password' => 'one']);
        $other = PlatformAgent::create(['name' => 'Other', 'password' => 'two']);
        $this->enterPortal($sender);
        $group = route('agent.portal.chat.send', 'group');

        $first = $this->postJson($group, [
            'body' => 'Exactly once',
            'client_message_id' => 'client-123',
        ])->assertCreated()->assertJsonPath('duplicate', false)
            ->assertJsonPath('item.status', 'sent')
            ->assertJsonPath('item.client_message_id', 'client-123')
            ->assertJsonPath('item.receipt_tracked', true);
        $id = $first->json('item.id');

        $this->postJson($group, [
            'body' => 'Exactly once',
            'client_message_id' => 'client-123',
        ])->assertOk()->assertJsonPath('duplicate', true)->assertJsonPath('item.id', $id);

        $this->assertSame(1, DB::table('agent_chat_messages')->where('body', 'Exactly once')->count());
        // Group recipient rows: the other active agent plus the active superadmin, never the sender.
        $this->assertDatabaseCount('agent_chat_message_receipts', 2);
        $this->assertDatabaseMissing('agent_chat_message_receipts', [
            'message_id' => $id, 'recipient_type' => 'agent', 'recipient_id' => $sender->id,
        ]);
        $this->assertDatabaseHas('agent_chat_message_receipts', [
            'message_id' => $id, 'recipient_type' => 'agent', 'recipient_id' => $other->id,
        ]);

        // A same-key retry with an attachment must not leave a duplicate file or row.
        $this->post($group, ['body' => 'With file', 'client_message_id' => 'file-123',
            'attachment' => UploadedFile::fake()->createWithContent('receipt.txt', 'receipt')])
            ->assertSessionHasNoErrors()->assertRedirect();
        $this->post($group, ['body' => 'With file', 'client_message_id' => 'file-123',
            'attachment' => UploadedFile::fake()->createWithContent('receipt.txt', 'receipt')])
            ->assertSessionHasNoErrors()->assertRedirect();
        $stored = DB::table('agent_chat_messages')->where('client_message_id', 'file-123')->get();
        $this->assertCount(1, $stored);
        Storage::disk('local')->assertExists($stored->first()->attachment_path);
        $this->assertCount(1, Storage::disk('local')->allFiles('agent-chat'));
    }

    public function test_private_and_group_receipts_are_recipient_scoped_and_aggregate_status(): void
    {
        [$adminId] = $this->createAdmins();
        $admin = \App\Models\User::findOrFail($adminId);
        $sender = PlatformAgent::create(['name' => 'Sender', 'password' => 'one']);
        $other = PlatformAgent::create(['name' => 'Other', 'password' => 'two']);

        $this->enterPortal($sender);
        $groupMessage = route('agent.portal.chat.show', 'group');
        $privateMessage = route('agent.portal.chat.show', 'private');
        $groupId = $this->postJson($groupMessage, ['body' => 'Group receipt'])->assertCreated()
            ->assertJsonPath('item.status', 'sent')->json('item.id');
        $privateId = $this->postJson($privateMessage, ['body' => 'Private receipt'])->assertCreated()
            ->assertJsonPath('item.status', 'sent')->json('item.id');

        // Private recipients are active superadmins when an agent sends.
        $this->assertDatabaseHas('agent_chat_message_receipts', [
            'message_id' => $privateId, 'recipient_type' => 'admin', 'recipient_id' => $adminId,
        ]);
        $this->assertDatabaseCount('agent_chat_message_receipts', 3);

        $this->enterPortal($other);
        // The other agent only sees the group receipt, not the sender's private receipt.
        $this->getJson($groupMessage)->assertOk()
            ->assertJsonPath('items.0.status', null)
            ->assertJsonPath('items.0.receipt_state', 'pending')
            ->assertJsonPath('unread.group', 1)
            ->assertJsonPath('unread.total', 1);
        $this->postJson(route('agent.portal.chat.receipts', 'group'), [
            'state' => 'read', 'message_ids' => [$groupId],
        ])->assertOk()->assertJsonPath('chat_group_unread', 0);
        $this->assertDatabaseHas('agent_chat_message_receipts', [
            'message_id' => $groupId, 'recipient_type' => 'agent', 'recipient_id' => $other->id,
        ]);
        $this->assertNotNull(DB::table('agent_chat_message_receipts')->where([
            'message_id' => $groupId, 'recipient_type' => 'agent', 'recipient_id' => $other->id,
        ])->value('read_at'));

        // Marking delivered later never downgrades the read timestamp.
        $readAt = DB::table('agent_chat_message_receipts')->where([
            'message_id' => $groupId, 'recipient_type' => 'agent', 'recipient_id' => $other->id,
        ])->value('read_at');
        $this->postJson(route('agent.portal.chat.receipts', 'group'), [
            'state' => 'delivered', 'message_ids' => [$groupId],
        ])->assertOk();
        $this->assertSame($readAt, DB::table('agent_chat_message_receipts')->where([
            'message_id' => $groupId, 'recipient_type' => 'agent', 'recipient_id' => $other->id,
        ])->value('read_at'));

        $this->enterPortal($sender);
        $this->getJson($groupMessage.'?after=0')->assertOk()
            ->assertJsonPath('statuses.0.id', $groupId)
            ->assertJsonPath('statuses.0.status', 'sent');
        $this->getJson($privateMessage.'?after=0')->assertOk()
            ->assertJsonPath('statuses.0.id', $privateId)
            ->assertJsonPath('statuses.0.status', 'sent');

        // Superadmin acknowledges the private conversation and the group conversation.
        $this->actingAs($admin);
        $this->postJson(route('super.agents.chat.receipts', ['channel' => 'private', 'agent' => $sender->id]), [
            'state' => 'read', 'message_ids' => [$privateId],
        ])->assertOk()->assertJsonPath('chat_private_unread', 0);
        $this->postJson(route('super.agents.chat.receipts', ['channel' => 'group']), [
            'state' => 'delivered', 'message_ids' => [$groupId],
        ])->assertOk();
        $this->getJson(route('super.agents.chat.show', ['channel' => 'private', 'agent' => $sender->id]))
            ->assertOk()->assertJsonPath('unread.private', 0);

        $this->enterPortal($sender);
        $this->getJson($privateMessage.'?after=0')->assertOk()
            ->assertJsonPath('statuses.0.status', 'read');
        $this->getJson($groupMessage.'?after=0')->assertOk()
            ->assertJsonPath('statuses.0.status', 'delivered');

        $this->actingAs($admin);
        $this->postJson(route('super.agents.chat.receipts', ['channel' => 'group']), [
            'state' => 'read', 'message_ids' => [$groupId],
        ])->assertOk();
        $this->enterPortal($sender);
        $this->getJson($groupMessage.'?after=0')->assertOk()
            ->assertJsonPath('statuses.0.status', 'read');
    }

    public function test_receipt_acknowledgements_reject_foreign_and_own_messages(): void
    {
        $this->createAdmins();
        $first = PlatformAgent::create(['name' => 'First', 'password' => 'one']);
        $second = PlatformAgent::create(['name' => 'Second', 'password' => 'two']);
        $this->enterPortal($first);
        $groupId = $this->postJson(route('agent.portal.chat.show', 'group'), ['body' => 'Group'])
            ->assertCreated()->json('item.id');
        $privateId = $this->postJson(route('agent.portal.chat.show', 'private'), ['body' => 'Mine'])
            ->assertCreated()->json('item.id');

        $this->enterPortal($second);
        // A group message id cannot be acknowledged through the private endpoint.
        $this->postJson(route('agent.portal.chat.receipts', 'private'), [
            'state' => 'read', 'message_ids' => [$groupId],
        ])->assertNotFound();
        // The first agent's private conversation is not addressable by another agent.
        $this->postJson(route('agent.portal.chat.receipts', 'private'), [
            'state' => 'read', 'message_ids' => [$privateId],
        ])->assertNotFound();
        // The sender's private receipt for the admin was not created for the second agent.
        $this->assertDatabaseMissing('agent_chat_message_receipts', [
            'message_id' => $privateId, 'recipient_type' => 'agent', 'recipient_id' => $second->id,
        ]);

        // Senders cannot mark their own messages read.
        $this->enterPortal($first);
        $this->postJson(route('agent.portal.chat.receipts', 'group'), [
            'state' => 'read', 'message_ids' => [$groupId],
        ])->assertOk()->assertJsonPath('message_ids', []);
        $this->assertDatabaseMissing('agent_chat_message_receipts', [
            'message_id' => $groupId, 'recipient_type' => 'agent', 'recipient_id' => $first->id,
        ]);

        // Unauthenticated callers cannot acknowledge receipts.
        $this->flushSession();
        $this->postJson(route('agent.portal.chat.receipts', 'group'), [
            'state' => 'read', 'message_ids' => [$groupId],
        ])->assertUnauthorized();
    }

    public function test_unread_counts_are_per_recipient_and_legacy_messages_are_not_retroactive(): void
    {
        [$adminId] = $this->createAdmins();
        $sender = PlatformAgent::create(['name' => 'Sender', 'password' => 'one']);
        $other = PlatformAgent::create(['name' => 'Other', 'password' => 'two']);
        Schema::create('agent_referrals', function (Blueprint $table) {
            $table->id();
            $table->unsignedBigInteger('agent_id');
            $table->unsignedBigInteger('tenant_id')->nullable();
            $table->string('status')->nullable();
            $table->timestamps();
        });
        Schema::create('agent_messages', function (Blueprint $table) {
            $table->id();
            $table->string('subject')->nullable();
            $table->text('body')->nullable();
            $table->string('audience')->nullable();
            $table->timestamps();
        });
        Schema::create('agent_message_reads', function (Blueprint $table) {
            $table->id();
            $table->unsignedBigInteger('message_id');
            $table->unsignedBigInteger('agent_id');
            $table->timestamp('read_at')->nullable();
            $table->timestamps();
        });
        $chat = app(\App\Services\AgentChat\AgentChatService::class);

        $this->enterPortal($sender);
        $groupId = $this->postJson(route('agent.portal.chat.show', 'group'), ['body' => 'Group unread'])
            ->assertCreated()->json('item.id');
        $privateId = $this->postJson(route('agent.portal.chat.show', 'private'), ['body' => 'Private unread'])
            ->assertCreated()->json('item.id');

        // Historical rows without receipt tracking never create unread receipts.
        DB::table('agent_chat_messages')->insert([
            'private_agent_id' => null, 'sender_agent_id' => $sender->id,
            'sender_admin_id' => null, 'sender_name' => 'Sender',
            'body' => 'Legacy message', 'created_at' => now(),
        ]);
        $legacy = DB::table('agent_chat_messages')->where('body', 'Legacy message')->first();
        $legacyInfo = $chat->enrich([$legacy], 'agent', $sender->id, $sender->id);
        $this->assertSame('sent', $legacyInfo[(int) $legacy->id]['status']);
        $this->assertFalse($legacyInfo[(int) $legacy->id]['receipt_tracked']);

        // A legacy row (and a message sent before the recipient existed) has no
        // materialized receipt, so an acknowledgement must not claim success.
        $this->enterPortal($other);
        $this->postJson(route('agent.portal.chat.receipts', 'group'), [
            'state' => 'read', 'message_ids' => [(int) $legacy->id],
        ])->assertOk()->assertJsonPath('message_ids', []);
        $this->assertDatabaseMissing('agent_chat_message_receipts', [
            'message_id' => (int) $legacy->id, 'recipient_type' => 'agent', 'recipient_id' => $other->id,
        ]);

        $this->assertSame(['total' => 0, 'group' => 0, 'private' => 0, 'by_agent' => []],
            $chat->unread('agent', $sender->id));
        $this->assertSame(1, $chat->unread('agent', $other->id)['total']);
        $this->assertSame(2, $chat->unread('admin', $adminId)['total']);
        $this->assertSame(1, $chat->unread('admin', $adminId)['by_agent'][$sender->id]);
        $this->assertSame(1, $chat->unread('agent', $other->id)['group']);
        $this->assertSame(1, $chat->unread('admin', $adminId)['private']);

        $this->enterPortal($other);
        $this->getJson(route('agent.portal.dashboard'))->assertOk()
            ->assertJsonPath('chat_unread', 1)
            ->assertJsonPath('chat_group_unread', 1)
            ->assertJsonPath('chat_private_unread', 0);

        // A receipt acknowledgement requires a valid state and valid message ids.
        $this->postJson(route('agent.portal.chat.receipts', 'group'), [
            'state' => 'invalid', 'message_ids' => [$groupId],
        ])->assertStatus(422);
        $this->postJson(route('agent.portal.chat.receipts', 'group'), [
            'state' => 'read', 'message_ids' => [$groupId],
        ])->assertOk();
        $this->assertSame(0, $chat->unread('agent', $other->id)['total']);
        $this->assertSame(2, $chat->unread('admin', $adminId)['total']);
        $this->assertSame($privateId, (int) DB::table('agent_chat_messages')->where('body', 'Private unread')->value('id'));
    }

    public function test_deactivated_group_recipients_do_not_block_aggregate_progress_and_history_is_preserved(): void
    {
        [$adminId] = $this->createAdmins();
        $admin = \App\Models\User::findOrFail($adminId);
        $sender = PlatformAgent::create(['name' => 'Sender', 'password' => 'one']);
        $first = PlatformAgent::create(['name' => 'First recipient', 'password' => 'one']);
        $second = PlatformAgent::create(['name' => 'Second recipient', 'password' => 'two']);
        $this->enterPortal($sender);
        $group = route('agent.portal.chat.show', 'group');
        $id = $this->postJson($group, ['body' => 'Deactivation progression'])->assertCreated()
            ->assertJsonPath('item.status', 'sent')->json('item.id');

        // Three materialized recipients: first, second and the superadmin.
        $this->assertDatabaseCount('agent_chat_message_receipts', 3);

        $this->enterPortal($first);
        $this->postJson(route('agent.portal.chat.receipts', 'group'), [
            'state' => 'delivered', 'message_ids' => [$id],
        ])->assertOk();

        $this->actingAs($admin);
        $this->postJson(route('super.agents.chat.receipts', ['channel' => 'group']), [
            'state' => 'delivered', 'message_ids' => [$id],
        ])->assertOk();

        // The still-active second agent is a pending recipient, so status remains sent.
        $this->enterPortal($sender);
        $this->getJson($group.'?after=0')->assertOk()
            ->assertJsonPath('statuses.0.status', 'sent')
            ->assertJsonPath('statuses.0.recipient_count', 3)
            ->assertJsonPath('statuses.0.delivered_count', 2);

        // Deactivating the non-acknowledging recipient must not erase the historical row.
        $second->update(['is_active' => false]);
        $historical = DB::table('agent_chat_message_receipts')->where([
            'message_id' => $id, 'recipient_type' => 'agent', 'recipient_id' => $second->id,
        ])->first();
        $this->assertNotNull($historical);
        $this->assertNull($historical->delivered_at);
        $this->assertNull($historical->read_at);

        // Only currently active materialized recipients determine the aggregate.
        $this->getJson($group.'?after=0')->assertOk()
            ->assertJsonPath('statuses.0.status', 'delivered')
            ->assertJsonPath('statuses.0.recipient_count', 2)
            ->assertJsonPath('statuses.0.delivered_count', 2)
            ->assertJsonPath('statuses.0.read_count', 0);

        $this->enterPortal($first);
        $this->postJson(route('agent.portal.chat.receipts', 'group'), [
            'state' => 'read', 'message_ids' => [$id],
        ])->assertOk();
        $this->actingAs($admin);
        $this->postJson(route('super.agents.chat.receipts', ['channel' => 'group']), [
            'state' => 'read', 'message_ids' => [$id],
        ])->assertOk();
        $firstReadAt = DB::table('agent_chat_message_receipts')->where([
            'message_id' => $id, 'recipient_type' => 'agent', 'recipient_id' => $first->id,
        ])->value('read_at');
        $this->assertNotNull($firstReadAt);

        $this->enterPortal($sender);
        $this->getJson($group.'?after=0')->assertOk()
            ->assertJsonPath('statuses.0.status', 'read')
            ->assertJsonPath('statuses.0.recipient_count', 2)
            ->assertJsonPath('statuses.0.read_count', 2);

        // Even if every remaining recipient is deactivated later, the completed
        // state does not regress and historical timestamps are never mutated.
        $first->update(['is_active' => false]);
        DB::table('users')->where('id', $adminId)->update(['is_active' => false]);
        $this->enterPortal($sender);
        $this->getJson($group.'?after=0')->assertOk()
            ->assertJsonPath('statuses.0.status', 'read')
            ->assertJsonPath('statuses.0.recipient_count', 2)
            ->assertJsonPath('statuses.0.read_count', 2);

        $this->assertDatabaseCount('agent_chat_message_receipts', 3);
        $this->assertDatabaseHas('agent_chat_message_receipts', [
            'message_id' => $id, 'recipient_type' => 'agent', 'recipient_id' => $second->id,
            'delivered_at' => null, 'read_at' => null,
        ]);
        $this->assertSame($firstReadAt, DB::table('agent_chat_message_receipts')->where([
            'message_id' => $id, 'recipient_type' => 'agent', 'recipient_id' => $first->id,
        ])->value('read_at'));
    }

    public function test_agents_joining_after_a_group_message_are_not_retroactively_tracked(): void
    {
        $this->createAdmins();
        $sender = PlatformAgent::create(['name' => 'Sender', 'password' => 'one']);
        $original = PlatformAgent::create(['name' => 'Original', 'password' => 'two']);
        $this->enterPortal($sender);
        $group = route('agent.portal.chat.show', 'group');
        $firstId = $this->postJson($group, ['body' => 'Before join'])->assertCreated()->json('item.id');

        $late = PlatformAgent::create(['name' => 'Late joiner', 'password' => 'three']);
        $this->assertDatabaseMissing('agent_chat_message_receipts', [
            'message_id' => $firstId, 'recipient_type' => 'agent', 'recipient_id' => $late->id,
        ]);

        $this->enterPortal($late);
        $this->getJson($group)->assertOk()
            ->assertJsonPath('unread.group', 0)
            ->assertJsonPath('items.0.receipt_state', null);
        $this->postJson(route('agent.portal.chat.receipts', 'group'), [
            'state' => 'read', 'message_ids' => [$firstId],
        ])->assertOk()->assertJsonPath('message_ids', []);
        $this->assertDatabaseMissing('agent_chat_message_receipts', [
            'message_id' => $firstId, 'recipient_type' => 'agent', 'recipient_id' => $late->id,
        ]);

        $this->enterPortal($sender);
        $secondId = $this->postJson($group, ['body' => 'After join'])->assertCreated()->json('item.id');
        $this->assertDatabaseHas('agent_chat_message_receipts', [
            'message_id' => $secondId, 'recipient_type' => 'agent', 'recipient_id' => $late->id,
        ]);
        $this->assertDatabaseHas('agent_chat_message_receipts', [
            'message_id' => $secondId, 'recipient_type' => 'agent', 'recipient_id' => $original->id,
        ]);

        $this->enterPortal($late);
        $this->getJson($group.'?after='.$firstId)->assertOk()
            ->assertJsonPath('unread.group', 1)
            ->assertJsonPath('items.0.receipt_state', 'pending');
    }

    public function test_superadmin_web_unread_badges_and_sync_payload_are_recipient_scoped(): void
    {
        [$firstAdminId, $secondAdminId] = $this->createAdmins(2);
        $firstAdmin = \App\Models\User::findOrFail($firstAdminId);
        $secondAdmin = \App\Models\User::findOrFail($secondAdminId);
        Schema::table('platform_agents', function (Blueprint $table) {
            $table->string('referral_code')->nullable();
            $table->decimal('commission_rate', 5, 2)->nullable();
            $table->decimal('total_earned', 12, 2)->default(0);
            $table->decimal('total_paid', 12, 2)->default(0);
        });
        Schema::create('agent_referrals', function (Blueprint $table) {
            $table->id();
            $table->unsignedBigInteger('agent_id');
            $table->unsignedBigInteger('tenant_id')->nullable();
            $table->string('status')->nullable();
            $table->timestamps();
        });
        $sender = PlatformAgent::create(['name' => 'Sender', 'email' => 'sender@example.test',
            'password' => 'one', 'referral_code' => 'SENDER1']);
        PlatformAgent::create(['name' => 'Other', 'email' => 'other@example.test',
            'password' => 'two', 'referral_code' => 'OTHER1', 'is_active' => true]);

        $this->enterPortal($sender);
        $this->postJson(route('agent.portal.chat.show', 'group'), ['body' => 'Group badge'])->assertCreated();
        $this->postJson(route('agent.portal.chat.show', 'private'), ['body' => 'Private badge'])->assertCreated();

        $this->actingAs($firstAdmin);
        $this->get(route('super.agents.index'))->assertOk()
            ->assertSee('id="super-chat-group-unread-badge"', false)
            ->assertSee('data-super-private-unread="'.$sender->id.'"', false)
            ->assertSee(json_encode(route('super.agents.chat.unread')), false);
        $this->getJson(route('super.agents.chat.unread'))->assertOk()
            ->assertJsonPath('chat.unread', 2)
            ->assertJsonPath('chat.group_unread', 1)
            ->assertJsonPath('chat.private_unread', 1)
            ->assertJsonPath('chat.by_agent.'.$sender->id, 1);

        $this->actingAs($secondAdmin);
        $this->getJson(route('super.agents.chat.unread'))->assertOk()
            ->assertJsonPath('chat.unread', 2)
            ->assertJsonPath('chat.by_agent.'.$sender->id, 1);

        // Acking as the first admin clears only that admin's own badges.
        $this->actingAs($firstAdmin);
        $this->postJson(route('super.agents.chat.receipts', ['channel' => 'group']), [
            'state' => 'read', 'message_ids' => [DB::table('agent_chat_messages')->where('body', 'Group badge')->value('id')],
        ])->assertOk();
        $this->postJson(route('super.agents.chat.receipts', ['channel' => 'private', 'agent' => $sender->id]), [
            'state' => 'read', 'message_ids' => [DB::table('agent_chat_messages')->where('body', 'Private badge')->value('id')],
        ])->assertOk()->assertJsonPath('chat_private_unread', 0);
        $this->getJson(route('super.agents.chat.unread'))->assertOk()
            ->assertJsonPath('chat.unread', 0)
            ->assertJsonPath('chat.group_unread', 0)
            ->assertJsonPath('chat.private_unread', 0)
            ->assertJsonPath('chat.by_agent', []);

        $this->actingAs($secondAdmin);
        $this->getJson(route('super.agents.chat.unread'))->assertOk()
            ->assertJsonPath('chat.unread', 2)
            ->assertJsonPath('chat.by_agent.'.$sender->id, 1);

        $notAdminId = DB::table('users')->insertGetId([
            'name' => 'School Admin', 'email' => 'school-admin@example.test', 'password' => 'secret',
            'is_super_admin' => false, 'is_active' => true,
        ]);
        $this->actingAs(\App\Models\User::findOrFail($notAdminId));
        $this->getJson(route('super.agents.chat.unread'))->assertForbidden();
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


