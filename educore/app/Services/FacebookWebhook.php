<?php

namespace App\Services;

use Illuminate\Http\Request;
use Illuminate\Support\Facades\Crypt;
use Illuminate\Support\Facades\DB;

final class FacebookWebhook
{
    public static function answer(string $text): ?string
    {
        $question = strtolower(trim($text, " \t\n\r?!.,"));
        return match ($question) {
            'hi', 'hello', 'good morning', 'good afternoon', 'good evening' =>
                'Welcome to EduCore! This is an automated reply. Type FEATURES, DEMO or AGENT for help.',
            'features', 'what is educore', 'what does educore do' =>
                'EduCore helps schools manage attendance, timetables, CBT, assessments and report cards. Explore https://educoreng.online or reply DEMO.',
            'demo', 'can i book a demo', 'how do i book a demo' =>
                'Which feature would you like to see? Please suggest a convenient time (WAT) here. Our team will confirm availability. Please leave out student details.',
            'agent', 'partner', 'how do i become an agent', 'commission' =>
                'EduCore partners earn 10% commission on qualifying subscriptions through their referral link. Register at https://educoreng.online/agent/register and use your dashboard link to introduce schools.',
            default => null,
        };
    }

    public static function signed(string $raw, string $signature, string $secret): bool
    {
        return $secret !== '' && hash_equals('sha256='.hash_hmac('sha256', $raw, $secret), $signature);
    }

    public static function queue(string $kind, string $key, array $payload, int $expires): void
    {
        $page = config('facebook.page');
        DB::table('facebook_outbox')->upsert([[
            'page' => $page,
            'fingerprint' => hash('sha256', "$page:$kind:$key"),
            'kind' => $kind,
            'expires' => $expires,
            'payload' => Crypt::encryptString(json_encode($payload, JSON_THROW_ON_ERROR)),
        ]], ['fingerprint'], ['fingerprint']);
    }

    public static function events(array $data, string $page, int $now): iterable
    {
        if (($data['object'] ?? null) !== 'page' || !is_array($data['entry'] ?? null)) {
            return;
        }
        foreach ($data['entry'] as $entry) {
            if (($entry['id'] ?? null) !== $page || !is_array($entry['messaging'] ?? null)) {
                continue;
            }
            foreach ($entry['messaging'] as $event) {
                $message = $event['message'] ?? [];
                $sender = $event['sender']['id'] ?? '';
                $time = $event['timestamp'] ?? null;
                if (($event['recipient']['id'] ?? null) !== $page || !is_string($sender)
                    || !ctype_digit($sender) || $sender === $page || !is_int($time)
                    || !empty($message['is_echo']) || isset($message['attachments'])
                    || !is_string($message['mid'] ?? null) || $message['mid'] === ''
                    || !is_string($message['text'] ?? null)) {
                    continue;
                }
                $sent = intdiv($time, 1000);
                $answer = self::answer($message['text']);
                if ($answer && $sent <= $now + 60 && $sent > $now - 1800) {
                    yield ['reply', $message['mid'], [
                        'recipient' => ['id' => $sender],
                        'messaging_type' => 'RESPONSE',
                        'message' => ['text' => $answer],
                    ], $sent + 1800];
                }
            }
        }
    }

    public function __invoke(Request $request)
    {
        $page = config('facebook.page');
        abort_unless(ctype_digit($page), 404);
        if ($request->isMethod('GET')) {
            $token = config('facebook.verify');
            $challenge = $request->query('hub_challenge');
            abort_unless(is_string($token) && $token !== '' && $request->query('hub_mode') === 'subscribe'
                && is_string($request->query('hub_verify_token'))
                && hash_equals($token, $request->query('hub_verify_token'))
                && is_string($challenge) && ctype_digit($challenge), 403);
            return response($challenge, 200, ['Content-Type' => 'text/plain']);
        }
        $raw = $request->getContent();
        abort_if(strlen($raw) > 1048576, 413);
        abort_unless(self::signed($raw, (string) $request->header('X-Hub-Signature-256'),
            (string) config('facebook.secret')), 403);
        $data = json_decode($raw, true);
        abort_unless(is_array($data), 400);
        if (config('facebook.replies')) {
            foreach (self::events($data, $page, time()) as $item) {
                self::queue(...$item);
            }
        }
        return response('OK');
    }
}
