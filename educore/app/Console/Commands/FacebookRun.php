<?php

namespace App\Console\Commands;

use App\Services\FacebookWebhook;
use Illuminate\Console\Command;
use Illuminate\Support\Facades\Crypt;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Http;

final class FacebookRun extends Command
{
    protected $signature = 'facebook:run {--check : Verify the Page without sending} {--subscribe : Subscribe to Messenger messages only}';
    protected $description = 'Deliver dated EduCore Page posts and routine Messenger answers';

    public function handle(): int
    {
        $page = config('facebook.page');
        $version = config('facebook.version');
        $token = config('facebook.token');
        if (!ctype_digit($page) || !preg_match('/^v[0-9]+[.]0$/D', $version) || !$token) {
            $this->error('Check Page ID, API version and Page token.');
            return 1;
        }
        $kinds = [];
        $outbox = DB::table('facebook_outbox')->where('page', $page);
        $setup = $this->option('check') || $this->option('subscribe');
        if (!$setup) {
            (clone $outbox)->where('expires', '<=', time())->whereNotNull('payload')
                ->update(['payload' => null, 'state' => 'expired']);
            (clone $outbox)->where('expires', '<', time() - 30 * 86400)->delete();
            if (config('facebook.publish')) {
                $kinds[] = 'post';
                $now = now('Africa/Lagos');
                if ($now->hour === 8) {
                    $date = $now->toDateString();
                    $calendar = config('facebook_calendar', []);
                    $text = $calendar[$date] ?? '';
                    if (is_string($text) && trim($text) !== '') {
                        FacebookWebhook::queue('post', $date, ['message' => $text],
                            $now->copy()->startOfHour()->addHour()->timestamp);
                    } elseif ($now->minute === 0) {
                        $this->warn('No approved Facebook post for '.$date);
                    }
                }
            }
            if (config('facebook.replies')) {
                $kinds[] = 'reply';
            }
            $rows = (clone $outbox)->whereIn('kind', $kinds)->where('state', 'pending')
                ->where('expires', '>', time())->orderBy('id')->limit(5)->get();
            if ($rows->isEmpty()) {
                return 0;
            }
        }
        $client = fn () => Http::withToken($token)->withoutRedirecting()->connectTimeout(3)->timeout(8);
        $base = "https://graph.facebook.com/$version";
        try {
            $identity = $client()->get("$base/me", ['fields' => 'id,name']);
            if (!$identity->successful() || $identity->json('id') !== $page) {
                $this->error('Page identity check failed. No sends attempted.');
                return 1;
            }
            if ($setup) {
                $this->info('Verified '.$identity->json('name').' ('.$page.')');
                if ($this->option('check')) {
                    return 0;
                }
                $result = $client()->asForm()->post("$base/$page/subscribed_apps", ['subscribed_fields' => 'messages']);
                return $result->successful() && $result->json('success') === true ? 0 : 1;
            }
        } catch (\Throwable) {
            $this->error('Meta connection failed before delivery.');
            return 1;
        }
        $status = 0;
        foreach ($rows as $row) {
            $record = (clone $outbox)->where('id', $row->id);
            if (!(clone $record)->where('state', 'pending')->where('expires', '>', time())
                ->update(['state' => 'sending', 'payload' => null])) {
                continue;
            }
            $remote = null;
            try {
                $payload = json_decode(Crypt::decryptString($row->payload), true, 16, JSON_THROW_ON_ERROR);
                $post = $row->kind === 'post';
                $result = $post ? $client()->asForm()->post("$base/$page/feed", $payload)
                    : $client()->post("$base/$page/messages", $payload);
                if ($result->successful()) {
                    $remote = $result->json($post ? 'id' : 'message_id');
                }
            } catch (\Throwable) {
                // Delivery may have succeeded. Never retry an ambiguous public send.
            }
            $record->update(['state' => $remote ? 'sent' : 'review', 'remote_id' => $remote]);
            if (!$remote) {
                $status = 1;
                logger()->warning('Review Facebook delivery', ['outbox_id' => $row->id]);
            }
        }
        return $status;
    }
}
