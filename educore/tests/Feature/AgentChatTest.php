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
