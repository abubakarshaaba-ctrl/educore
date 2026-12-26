<?php

namespace App\Console\Commands;

use App\Models\PlatformAgent;
use App\Services\Notifications\PushNotificationService;
use Illuminate\Console\Command;
use Illuminate\Support\Facades\Cache;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Log;
use Illuminate\Support\Facades\Schema;

final class SendAgentActivityPush extends Command
{
    protected $signature = 'agents:send-activity-push';
    protected $description = 'Deliver opted-in agent announcement and earnings alerts';
    public function handle(PushNotificationService $push): int
    {
        $lock = Cache::lock('educore:agent-activity-push', 180);
        if (!$lock->get()) return self::SUCCESS;
        $stats = ['sent' => 0, 'retry' => 0, 'discarded' => 0, 'checked' => 0];
        $deadline = microtime(true) + 100;
        try {
            if (!Schema::hasTable('agent_activity_push_outbox') || !Schema::hasTable('agent_chat_push_devices')) return self::FAILURE;
            $rows = DB::table('agent_activity_push_outbox')->where('available_at', '<=', now())
                ->orderBy('available_at')->orderBy('id')->limit(50)->get();
            foreach ($rows as $row) {
                if (microtime(true) >= $deadline) break;
                $stats['checked']++;
                $item = DB::table('agent_activity_push_outbox')->where('id', $row->id);
                $device = DB::table('agent_chat_push_devices')->where('id', $row->device_id)
                    ->where('agent_id', $row->agent_id)->whereNull('admin_id')->first();
                if (!$device || !PlatformAgent::whereKey($row->agent_id)->where('is_active', true)->exists()
                    || $row->created_at < now()->subDays(2)->toDateTimeString()) {
                    $item->delete();
                    $stats['discarded']++;
                    continue;
                }
                try {
                    $route = $row->kind === 'announcement' ? 'agent.portal.messages' : 'agent.portal.earnings';
                    $result = $push->sendAgentActivityAlert(decrypt($device->token), route($route, [], false), 'agent-'.$row->id, $row->kind);
                    if ($result === 'sent') {
                        $item->delete();
                        $stats['sent']++;
                        continue;
                    }
                    if ($result === 'expired') {
                        DB::table('agent_chat_push_devices')->where('id', $device->id)
                            ->where('agent_id', $row->agent_id)->where('token_hash', $device->token_hash)->delete();
                        $item->delete();
                        $stats['discarded']++;
                        continue;
                    }
                } catch (\Throwable $error) {
                    Log::warning('Agent activity push failed.', ['exception' => get_class($error)]);
                }
                $stats['retry']++;
                $item->update(['attempts' => $row->attempts + 1,
                    'available_at' => now()->addMinutes(min(60, 2 ** min(5, $row->attempts))),
                    'updated_at' => now()]);
            }
            return $stats['retry'] ? self::FAILURE : self::SUCCESS;
        } finally {
            try {
                Cache::put('agent_activity_push_scheduler', $stats + ['at' => now()->toIso8601String()], now()->addDays(2));
                if ($stats['sent']) Cache::put('agent_activity_push_last_accepted', now()->toIso8601String(), now()->addDays(7));
            } finally { $lock->release(); }
        }
    }
}
