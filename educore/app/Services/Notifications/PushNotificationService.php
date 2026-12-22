<?php

namespace App\Services\Notifications;

use App\Models\Announcement;
use App\Models\DeviceToken;
use App\Models\ExamPeriod;
use App\Models\MessageThread;
use App\Models\User;
use App\Support\EduCoreRichText;
use Illuminate\Support\Facades\Cache;
use Illuminate\Support\Facades\Http;
use Illuminate\Support\Facades\Log;
use Illuminate\Support\Str;

/**
 * Sends push notifications through Firebase Cloud Messaging HTTP v1.
 *
 * EduCoreNG Android pushes use a data-only, high-priority FCM contract.
 *
 * The native FirebaseMessagingService is the single notification renderer for
 * foreground, background and terminated-process delivery. Keeping rendering
 * in one place preserves deep links, channel selection, icon/branding and
 * version gating consistently. Do not add a top-level FCM "notification"
 * payload here; doing so lets Android bypass the native service in background
 * delivery and recreates the notification regression fixed in September 2026.
 */
class PushNotificationService
{
    public function notifyAnnouncementPublished(Announcement $announcement, ?int $calendarEventId = null): array
    {
        $query = User::query()
            ->where('tenant_id', $announcement->tenant_id)
            ->where('is_active', true)
            ->where('is_super_admin', false);

        match ($announcement->audience) {
            'staff' => $query->whereIn('role', User::staffRoleNames()),
            'students' => $query->where('role', 'student'),
            'parents' => $query->where('role', 'parent'),
            'tenant_admin' => $query->whereIn('role', User::roleAliasesFor('admin')),
            'admin' => $query->whereIn('role', ['admin', 'principal', 'vice_principal']),
            default => $query,
        };

        $stats = ['users' => 0, 'tokens' => 0, 'sent' => 0, 'failed' => 0, 'queued' => 0];

        $query->orderBy('id')->chunkById(100, function ($users) use ($announcement, $calendarEventId, &$stats) {
            foreach ($users as $user) {
                $stats['users']++;
                $result = $this->sendToUser(
                    $user,
                    $announcement->priority === 'urgent'
                        ? 'Urgent school announcement'
                        : 'New school announcement',
                    Str::limit(EduCoreRichText::plainText($announcement->title.': '.$announcement->body), 180),
                    [
                        'type' => $calendarEventId ? 'calendar_event' : 'announcement',
                        'announcement_id' => (string) $announcement->id,
                        'destination_type' => $calendarEventId ? 'calendar_event' : 'announcement',
                        'destination_id' => (string) ($calendarEventId ?? $announcement->id),
                    ],
                );
                $stats['tokens'] += $result['tokens'];
                $stats['sent'] += $result['sent'];
                $stats['failed'] += $result['failed'];
                $stats['queued'] += $result['queued'] ?? 0;
            }
        });

        return $stats;
    }

    public function notifyMessageThread(MessageThread $thread, User $sender, string $body): void
    {
        if ($thread->student_id) {
            $thread->loadMissing(['student.guardians']);
            $recipientIds = collect([$thread->initiated_by])
                ->merge($thread->replies()->pluck('sender_id'))
                ->when($thread->student?->user_id, fn ($ids) => $ids->push($thread->student->user_id))
                ->merge($thread->student?->guardians?->pluck('user_id')->filter() ?? collect());
        } else {
            $recipientIds = collect([$thread->initiated_by, $thread->recipient_user_id])
                ->merge($thread->replies()->pluck('sender_id'));

            if ($thread->audience === 'all_staff') {
                $recipientIds = $recipientIds->merge(
                    User::query()
                        ->where('tenant_id', $thread->tenant_id)
                        ->where('is_active', true)
                        ->whereIn('role', User::staffRoleNames())
                        ->pluck('id')
                );
            } elseif ($thread->audience === 'all_parents') {
                $recipientIds = $recipientIds->merge(
                    User::query()
                        ->where('tenant_id', $thread->tenant_id)
                        ->where('is_active', true)
                        ->where('role', 'parent')
                        ->pluck('id')
                );
            }
        }

        $recipientIds = $recipientIds
            ->filter()
            ->map(fn ($id) => (int) $id)
            ->reject(fn ($id) => $id === (int) $sender->id)
            ->unique()
            ->values();

        if ($recipientIds->isEmpty()) {
            return;
        }

        User::query()
            ->where('tenant_id', $thread->tenant_id)
            ->whereIn('id', $recipientIds)
            ->where('is_active', true)
            ->get()
            ->each(fn (User $user) => $this->sendToUser(
                $user,
                'New message: '.Str::limit($thread->subject, 70),
                Str::limit($sender->name.': '.EduCoreRichText::plainText($body), 180),
                [
                    'type' => 'message',
                    'thread_id' => (string) $thread->id,
                    'destination_type' => 'message_thread',
                    'destination_id' => (string) $thread->id,
                ],
            ));
    }

    public function notifyExamSupervisionPublished(ExamPeriod $period): void
    {
        $byUser = $period->entries()->with(['examSession', 'supervisors'])->get()
            ->flatMap->supervisors
            ->groupBy('user_id');

        foreach ($byUser as $userId => $supervisorRows) {
            $user = User::find($userId);
            if (! $user || !$user->is_active || (int) $user->tenant_id !== (int) $period->tenant_id) {
                continue;
            }

            $count = $supervisorRows->count();
            $this->sendToUser(
                $user,
                'Exam Supervision Schedule',
                "You have {$count} supervision ".($count === 1 ? 'duty' : 'duties')." for {$period->title}. Open EduCoreNG to view.",
                ['type' => 'exam_supervision', 'exam_period_id' => (string) $period->id, 'destination_type' => 'exam_supervision', 'destination_id' => (string) $period->id],
            );
        }
    }

    public function sendToUser(User $user, string $title, string $body, array $data = []): array
    {
        $tokens = DeviceToken::where('user_id', $user->id)
            ->get()
            ->filter(fn ($device) => is_string($device->token) && trim($device->token) !== '')
            ->values();

        $stats = ['tokens' => $tokens->count(), 'sent' => 0, 'failed' => 0, 'queued' => 0];
        foreach ($tokens as $device) {
            if ($device->platform === 'web') {
                $stats[$this->enqueueSchoolBrowserAlert($user, $device, $data) ? 'queued' : 'failed']++;
                continue;
            }
            $payload = $data;
            if ($device->platform === 'android' && $user->tenant_id) {
                $payload['school_recipient'] = $user->tenant_id.':'.$user->id;
            }
            if ($this->send($device->token, $title, $body, $payload)) {
                $stats['sent']++;
            } else {
                $stats['failed']++;
            }
        }

        return $stats;
    }

    private function enqueueSchoolBrowserAlert(User $user, DeviceToken $device, array $data): bool
    {
        try {
            \Illuminate\Support\Facades\DB::table('school_web_push_outbox')->insert([
                'tenant_id' => $user->tenant_id, 'user_id' => $user->id, 'device_id' => $device->id,
                'token_hash' => hash('sha256', $device->token),
                'kind' => $data['destination_type'] ?? $data['type'] ?? 'announcement',
                'destination_id' => filter_var($data['destination_id'] ?? null, FILTER_VALIDATE_INT, ['options' => ['min_range' => 1]]) ?: null,
                'available_at' => now(), 'created_at' => now(), 'updated_at' => now(),
            ]);
            return true;
        } catch (\Throwable $error) {
            Log::warning('School browser notification enqueue failed.', ['exception' => get_class($error)]);
            Cache::put('school_push_last_failed', now()->toIso8601String(), now()->addDays(7));
            return false;
        }
    }

    public function sendSchoolBrowserAlert(DeviceToken $device, array $data, ?string $tag = null): bool
    {
        if ($device->platform !== 'web') return false;
        $kind = $data['destination_type'] ?? $data['type'] ?? 'announcement';
        $kind = match ($kind) {
            'message' => 'message_thread',
            'attendance', 'announcement', 'message_thread', 'calendar_event', 'exam_supervision', 'platform_broadcast', 'test' => $kind,
            default => 'announcement',
        };
        $id = filter_var($data['destination_id'] ?? null, FILTER_VALIDATE_INT, ['options' => ['min_range' => 1]]);
        $params = ['kind' => $kind];
        if ($id) $params['id'] = $id;
        $accepted = $this->sendMessage(['token' => $device->token], 'EduCoreNG', '', [
            'type' => 'school_web', 'kind' => $kind,
            'path' => route('school-push.open', $params, false),
            'tag' => $tag ?? 'school-'.Str::uuid(),
        ], $device->token, true);
        Cache::put($accepted ? 'school_push_last_accepted' : 'school_push_last_failed', now()->toIso8601String(), now()->addDays(7));
        return $accepted;
    }

    public function send(string $deviceToken, string $title, string $body, array $data = []): bool
    {
        return $this->sendMessage(
            ['token' => $deviceToken],
            $title,
            $body,
            array_merge($data, ['title' => $title, 'body' => $body]),
            $deviceToken,
        );
    }

    // Used by both browser service workers and the native Android renderer.
    public function sendChatBrowserAlert(string $token, string $path, string $tag, ?string $ticket = null, ?string $binding = null, ?array $preview = null): string
    {
        $title = AgentChatNotificationPreview::limit((string) ($preview['title'] ?? ''), AgentChatNotificationPreview::MAX_TITLE) ?: 'EduCoreNG';
        $body = AgentChatNotificationPreview::limit((string) ($preview['body'] ?? ''), AgentChatNotificationPreview::MAX_BODY) ?: 'You have a new chat message.';
        return $this->sendAgentAlert($token, $path, $tag, 'agent_chat', $title, $body, $ticket, $binding);
    }

    public function sendAgentActivityAlert(string $token, string $path, string $tag, string $kind): string
    {
        $body = match ($kind) {
            'announcement' => 'A new agent announcement is available.',
            'commission' => 'Your agent commission has been approved.',
            'payout' => 'Your agent earnings have been updated.',
            default => 'You have a new agent update.',
        };
        return $this->sendAgentAlert($token, $path, $tag, 'agent_activity', 'EduCoreNG', $body);
    }

    private function sendAgentAlert(string $token, string $path, string $tag, string $type, string $title, string $body, ?string $ticket = null, ?string $binding = null): string
    {
        try {
            $project = config('services.fcm.project_id');
            $access = $this->accessToken();
            if (!$project || !$access) {
                Log::warning('Agent chat push unavailable: Firebase project or OAuth2 credentials are not ready.');
                return 'retry';
            }
            // Chat alerts are individually tagged, high priority and non-collapsible.
            // Allow a temporarily offline phone to receive the alert on reconnect.
            $ttl = $type === 'agent_chat' ? 86400 : 3600;
            $data = ['type' => $type, 'path' => $path, 'tag' => $tag, 'title' => $title, 'body' => $body];
            if ($ticket !== null) $data['receipt_ticket'] = $ticket;
            if ($binding !== null) $data['native_binding'] = $binding;
            $response = Http::connectTimeout(5)->timeout(10)->withToken($access)->post(
                "https://fcm.googleapis.com/v1/projects/{$project}/messages:send",
                ['message' => ['token' => $token,
                    'data' => $data,
                    'android' => ['priority' => 'high', 'ttl' => $ttl.'s'],
                    'webpush' => ['headers' => ['TTL' => '3600', 'Urgency' => 'high']]]]
            );
            if ($response->successful()) return 'sent';
            $details = collect((array) $response->json('error.details', []));
            $failure = $details->pluck('errorCode')->filter()->first() ?? $response->json('error.status');
            if ($response->status() === 401) Cache::forget('fcm_access_token');
            // Only a definitively unregistered token is removed. Other failures
            // retain the device and its message cursor for a future retry.
            Log::warning('Agent chat push rejected by Firebase.', [
                'http_status' => $response->status(),
                'fcm_error' => is_string($failure) ? $failure : 'unknown',
            ]);
            return $details->contains('errorCode', 'UNREGISTERED') ? 'expired' : 'retry';
        } catch (\Throwable $error) {
            Log::warning('Agent chat push transport failed.', ['exception' => get_class($error)]);
            return 'retry';
        }
    }

    public function sendToTopic(string $topic, string $title, string $body, array $data = []): bool
    {
        $topic = trim($topic);
        if ($topic === '') {
            return false;
        }

        return $this->sendMessage(
            ['topic' => $topic],
            $title,
            $body,
            array_merge($data, ['title' => $title, 'body' => $body]),
            null,
        );
    }

    private function sendMessage(
        array $target,
        string $title,
        string $body,
        array $data = [],
        ?string $deviceToken = null,
        bool $browser = false,
    ): bool {
        try {
            $projectId = config('services.fcm.project_id');
            $accessToken = $this->accessToken();

            if (! $projectId || ! $accessToken) {
                Log::warning('FCM not configured - skipping push send.');

                return false;
            }

            $message = array_merge($target, [
                'data' => array_map('strval', $data),
                'android' => [
                    'priority' => 'high',
                ],
            ]);

            if ($browser) $message['webpush'] = ['headers' => ['TTL' => '3600', 'Urgency' => 'high']];

            $response = Http::connectTimeout(5)->timeout(15)
                ->retry(2, 250, throw: false)
                ->withToken($accessToken)
                ->post("https://fcm.googleapis.com/v1/projects/{$projectId}/messages:send", [
                    'message' => $message,
                ]);

            if (! $response->successful()) {
                $failure = $response->json('error.details.0.errorCode')
                    ?? $response->json('error.status');

                if ($deviceToken !== null && $failure === 'UNREGISTERED') {
                    DeviceToken::where('token', $deviceToken)->delete();
                }

                Log::warning('FCM send failed.', [
                    'status' => $response->status(),
                    'failure' => $failure,
                    'target' => isset($target['topic']) ? 'topic:'.$target['topic'] : 'device',
                ]);
            }

            return $response->successful();
        } catch (\Throwable $exception) {
            Log::warning('FCM send could not be completed.', [
                'exception' => get_class($exception),
            ]);

            return false;
        }
    }

    /** Cached (55 min) OAuth2 access token for the FCM service account. */
    private function accessToken(): ?string
    {
        return Cache::remember('fcm_access_token', 3300, function () {
            $account = $this->serviceAccount();
            if (! $account || empty($account['private_key']) || empty($account['client_email'])) {
                return null;
            }

            $now = time();
            $header = $this->b64(json_encode(['alg' => 'RS256', 'typ' => 'JWT']));
            $claims = $this->b64(json_encode([
                'iss' => $account['client_email'],
                'scope' => 'https://www.googleapis.com/auth/firebase.messaging',
                'aud' => 'https://oauth2.googleapis.com/token',
                'exp' => $now + 3600,
                'iat' => $now,
            ]));

            $unsigned = "{$header}.{$claims}";
            if (! openssl_sign($unsigned, $signature, $account['private_key'], 'SHA256')) {
                return null;
            }
            $jwt = $unsigned.'.'.$this->b64($signature);

            $response = Http::connectTimeout(5)->timeout(15)
                ->asForm()
                ->post('https://oauth2.googleapis.com/token', [
                    'grant_type' => 'urn:ietf:params:oauth:grant-type:jwt-bearer',
                    'assertion' => $jwt,
                ]);

            return $response->successful() ? $response->json('access_token') : null;
        });
    }

    private function serviceAccount(): ?array
    {
        $inline = config('services.fcm.credentials_json');
        if (is_string($inline) && trim($inline) !== '') {
            $decoded = json_decode($inline, true);
            if (is_array($decoded)) {
                return $decoded;
            }
        }

        $path = config('services.fcm.credentials');
        if (! $path || ! file_exists($path)) {
            return null;
        }

        $decoded = json_decode(file_get_contents($path), true);

        return is_array($decoded) ? $decoded : null;
    }

    private function b64(string $data): string
    {
        return rtrim(strtr(base64_encode($data), '+/', '-_'), '=');
    }
}


