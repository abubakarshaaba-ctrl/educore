<?php

namespace Tests\Unit;

use App\Services\Notifications\PushNotificationService;
use Illuminate\Support\Facades\Cache;
use Illuminate\Support\Facades\Http;
use Tests\TestCase;

class PushNotificationPayloadTest extends TestCase
{
    protected function setUp(): void
    {
        parent::setUp();
        Cache::forget('fcm_access_token');

        $key = openssl_pkey_new([
            'private_key_bits' => 2048,
            'private_key_type' => OPENSSL_KEYTYPE_RSA,
        ]);
        $this->assertNotFalse($key);
        openssl_pkey_export($key, $privateKey);

        config([
            'services.fcm.project_id' => 'educore-test',
            'services.fcm.credentials_json' => json_encode([
                'client_email' => 'firebase-adminsdk@example.iam.gserviceaccount.com',
                'private_key' => $privateKey,
            ]),
            'services.fcm.credentials' => null,
        ]);
    }

    public function test_device_push_is_data_only_high_priority_and_native_rendered(): void
    {
        $sentMessage = null;
        Http::fake(function ($request) use (&$sentMessage) {
            if (str_contains($request->url(), 'oauth2.googleapis.com/token')) {
                return Http::response(['access_token' => 'test-access-token'], 200);
            }

            $sentMessage = $request->data()['message'] ?? null;

            return Http::response(['name' => 'projects/educore-test/messages/1'], 200);
        });

        $ok = app(PushNotificationService::class)->send(
            'device-token',
            'Test title',
            'Test body',
            [
                'type' => 'announcement',
                'destination_type' => 'announcement',
                'destination_id' => '5',
            ],
        );

        $this->assertTrue($ok);
        $this->assertSame('device-token', $sentMessage['token']);
        $this->assertArrayNotHasKey('notification', $sentMessage);
        $this->assertSame('high', $sentMessage['android']['priority']);
        $this->assertArrayNotHasKey('notification', $sentMessage['android']);
        $this->assertSame('announcement', $sentMessage['data']['type']);
        $this->assertSame('announcement', $sentMessage['data']['destination_type']);
        $this->assertSame('5', $sentMessage['data']['destination_id']);
        $this->assertSame('Test title', $sentMessage['data']['title']);
        $this->assertSame('Test body', $sentMessage['data']['body']);
    }

    public function test_app_update_topic_uses_the_same_data_only_contract(): void
    {
        $sentMessage = null;
        Http::fake(function ($request) use (&$sentMessage) {
            if (str_contains($request->url(), 'oauth2.googleapis.com/token')) {
                return Http::response(['access_token' => 'test-access-token'], 200);
            }

            $sentMessage = $request->data()['message'] ?? null;

            return Http::response(['name' => 'projects/educore-test/messages/2'], 200);
        });

        $ok = app(PushNotificationService::class)->sendToTopic(
            'educore_app_updates',
            'EduCoreNG update available',
            'A newer build is ready.',
            ['type' => 'app_update', 'version_code' => '999'],
        );

        $this->assertTrue($ok);
        $this->assertSame('educore_app_updates', $sentMessage['topic']);
        $this->assertArrayNotHasKey('notification', $sentMessage);
        $this->assertSame('high', $sentMessage['android']['priority']);
        $this->assertSame('app_update', $sentMessage['data']['type']);
        $this->assertSame('EduCoreNG update available', $sentMessage['data']['title']);
        $this->assertSame('A newer build is ready.', $sentMessage['data']['body']);
    }
    public function test_school_browser_push_contains_only_generic_same_origin_destination(): void
    {
        $sent = null;
        Http::fake(function ($request) use (&$sent) {
            if (str_contains($request->url(), 'oauth2.googleapis.com/token')) {
                return Http::response(['access_token' => 'test-access-token'], 200);
            }
            $sent = $request->data()['message'];
            return Http::response(['name' => 'projects/educore-test/messages/web'], 200);
        });
        $device = new \App\Models\DeviceToken(['token' => 'browser-token', 'platform' => 'web']);
        $this->assertTrue(app(PushNotificationService::class)->sendSchoolBrowserAlert($device, [
            'destination_type' => 'message_thread', 'destination_id' => '42',
            'body' => 'Private student information',
        ], 'school-123'));
        $this->assertSame('school_web', $sent['data']['type']);
        $this->assertSame('/school-push/open/message_thread/42', $sent['data']['path']);
        $this->assertSame('school-123', $sent['data']['tag']);
        $this->assertArrayNotHasKey('body', $sent['data']);
        $this->assertArrayNotHasKey('notification', $sent);
        $this->assertSame('high', $sent['webpush']['headers']['Urgency']);
    }

    public function test_agent_earnings_push_uses_generic_data_and_safe_destination(): void
    {
        $sent = null;
        Http::fake(function ($request) use (&$sent) {
            if (str_contains($request->url(), 'oauth2.googleapis.com/token')) {
                return Http::response(['access_token' => 'test-access-token'], 200);
            }
            $sent = $request->data()['message'];
            return Http::response(['name' => 'projects/educore-test/messages/agent'], 200);
        });
        $this->assertSame('sent', app(PushNotificationService::class)->sendAgentActivityAlert(
            'agent-token', '/agent/portal/earnings', 'agent-123', 'payout'
        ));
        $this->assertSame('agent_activity', $sent['data']['type']);
        $this->assertSame('/agent/portal/earnings', $sent['data']['path']);
        $this->assertSame('agent-123', $sent['data']['tag']);
        $this->assertArrayNotHasKey('notification', $sent);
    }

    public function test_chat_push_is_high_priority_non_collapsible_and_survives_temporary_offline_periods(): void
    {
        $sent = null;
        Http::fake(function ($request) use (&$sent) {
            if (str_contains($request->url(), 'oauth2.googleapis.com/token')) {
                return Http::response(['access_token' => 'test-access-token'], 200);
            }
            $sent = $request->data()['message'];
            return Http::response(['name' => 'projects/educore-test/messages/chat'], 200);
        });
        $this->assertSame('sent', app(PushNotificationService::class)->sendChatBrowserAlert(
            'agent-token', '/agent/portal/chat/private', 'chat-123', 'sealed-ticket', str_repeat('a', 64),
            ['title' => 'Haruna', 'body' => 'Good morning.']
        ));
        $this->assertSame('agent_chat', $sent['data']['type']);
        $this->assertSame('chat-123', $sent['data']['tag']);
        $this->assertSame('Haruna', $sent['data']['title']);
        $this->assertSame('Good morning.', $sent['data']['body']);
        $this->assertSame('sealed-ticket', $sent['data']['receipt_ticket']);
        $this->assertSame(str_repeat('a', 64), $sent['data']['native_binding']);
        $this->assertSame('high', $sent['android']['priority']);
        $this->assertSame('86400s', $sent['android']['ttl']);
        $this->assertArrayNotHasKey('collapse_key', $sent['android']);
        $this->assertArrayNotHasKey('notification', $sent);
        $this->assertArrayNotHasKey('notification', $sent['android']);
    }

    public function test_chat_preview_formatting_bounds_unicode_separates_group_sender_and_hides_attachment_names(): void
    {
        $preview = \App\Services\Notifications\AgentChatNotificationPreview::format((object) [
            'sender_name' => "Haruna\nAbubakar", 'private_agent_id' => 42,
            'body' => str_repeat('é', 100),
        ]);
        $this->assertSame('Haruna Abubakar', $preview['title']);
        $this->assertSame(80, mb_strlen($preview['body'], 'UTF-8'));
        $this->assertStringEndsWith('…', $preview['body']);
        $group = \App\Services\Notifications\AgentChatNotificationPreview::format((object) [
            'sender_name' => 'Haruna', 'private_agent_id' => null, 'body' => 'Hello everyone',
        ]);
        $this->assertSame(['title' => 'EduCoreNG Agents', 'body' => 'Haruna: Hello everyone'], $group);
        foreach (['jpg' => 'Photo', 'm4a' => 'Voice message', 'pdf' => 'Document'] as $extension => $label) {
            $file = \App\Services\Notifications\AgentChatNotificationPreview::format((object) [
                'sender_name' => 'Haruna', 'private_agent_id' => 42, 'body' => '',
                'attachment_name' => 'confidential-name.'.$extension, 'attachment_path' => 'agent-chat/internal-location',
            ]);
            $this->assertSame($label, $file['body']);
        }
    }
}
