<?php

namespace App\Console\Commands;

use App\Models\DeviceToken;
use App\Models\User;
use App\Services\Notifications\PushNotificationService;
use Illuminate\Console\Command;
use Illuminate\Support\Facades\Cache;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Schema;
use Illuminate\Support\Facades\Log;

final class SendSchoolWebPush extends Command
{
    protected $signature = 'schools:send-web-push';
    protected $description = 'Deliver opted-in school browser notifications with retry and tenant isolation';
    public function handle(PushNotificationService $push): int
    {
        $lock = Cache::lock('educore:school-web-push', 180);
        if (!$lock->get()) return self::SUCCESS;
        $stats = ['sent' => 0, 'retry' => 0, 'discarded' => 0, 'checked' => 0];
        $deadline = microtime(true) + 100;
        try {
            if (!Schema::hasTable('school_web_push_outbox') || !Schema::hasTable('device_tokens')) return self::FAILURE;
            $rows = DB::table('school_web_push_outbox')->where('available_at', '<=', now())
                ->orderBy('available_at')->orderBy('id')->limit(50)->get();
            foreach ($rows as $row) {
                if (microtime(true) >= $deadline) break;
                $stats['checked']++;
                $item = DB::table('school_web_push_outbox')->where('id', $row->id);
                $device = DeviceToken::where('user_id', $row->user_id)->where('platform', 'web')->find($row->device_id);
                // Recheck the current user, tenant and installation before every send.
                if (!$device || !hash_equals($row->token_hash, hash('sha256', $device->token))
                    || !User::whereKey($row->user_id)->where('tenant_id', $row->tenant_id)->where('is_active', true)->where('is_super_admin', false)->exists()
                    || $row->created_at < now()->subDays(2)->toDateTimeString()) {
                    $item->delete();
                    $stats['discarded']++;
                    continue;
                }
                try {
                    if ($push->sendSchoolBrowserAlert($device, ['destination_type' => $row->kind,
                        'destination_id' => $row->destination_id], 'school-'.$row->id)) {
                        $item->delete();
                        $stats['sent']++;
                        continue;
                    }
                    if (!DeviceToken::whereKey($device->id)->exists()) {
                        $item->delete();
                        $stats['discarded']++;
                        continue;
                    }
                } catch (\Throwable $error) {
                    Log::warning('School web push delivery failed.', ['exception' => get_class($error)]);
                }
                $stats['retry']++;
                $item->update(['attempts' => $row->attempts + 1,
                    'available_at' => now()->addMinutes(min(60, 2 ** min(5, $row->attempts))),
                    'updated_at' => now()]);
            }
            return $stats['retry'] ? self::FAILURE : self::SUCCESS;
        } finally {
            try { Cache::put('school_web_push_scheduler', $stats + ['at' => now()->toIso8601String()], now()->addDays(2)); }
            finally { $lock->release(); }
        }
    }
}
