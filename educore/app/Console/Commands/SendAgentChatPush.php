<?php

namespace App\Console\Commands;

use App\Models\PlatformAgent;
use App\Models\User;
use App\Services\Notifications\PushNotificationService;
use Illuminate\Console\Command;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Cache;
use Illuminate\Support\Facades\Schema;
use Illuminate\Support\Facades\Log;

class SendAgentChatPush extends Command
{
    protected $signature = 'agents:send-chat-push {--quick : Bound work when invoked after an HTTP response}';
    protected $description = 'Deliver new agent chat notifications to opted-in agent and Super Admin devices';

    public function handle(PushNotificationService $push): int
    {
        // The scheduler and quick-response path share the same lock.
        $lock = Cache::lock('educore:agent-chat-push:dispatch', 600);
        if (!$lock->get()) return self::SUCCESS;
        $stats = ['sent' => 0, 'retry' => 0, 'expired' => 0, 'checked' => 0];
        $quick = (bool) $this->option('quick');
        $deadline = microtime(true) + ($quick ? 12 : 120);
        try {
            if (!Schema::hasTable('agent_chat_push_devices') || !Schema::hasTable('agent_chat_messages')) {
                $this->warn('Chat notification storage is not migrated.');
                $stats['retry']++;
                return self::FAILURE;
            }
            $latest = DB::table('agent_chat_messages')->max('id');
            if (!$latest) return self::SUCCESS;
            DB::table('agent_chat_push_devices')->where('last_message_id', '<', $latest)
                ->chunkById(100, function ($devices) use ($push, $latest, &$stats, $deadline, $quick) {
                    foreach ($devices as $device) {
                        if (microtime(true) >= $deadline || ($quick && $stats['checked'] >= 5)) return false;
                        $stats['checked']++;
                        try {
                            $this->deliver($push, $device, $latest, $stats, $deadline);
                        } catch (\Throwable $error) {
                            $stats['retry']++;
                            Log::warning('Agent chat delivery failed.', ['exception' => get_class($error)]);
                        }
                    }
                    return true;
                });
            return $stats['retry'] ? self::FAILURE : self::SUCCESS;
        } finally {
            try {
                $key = $quick ? 'agent_chat_push_quick' : 'agent_chat_push_scheduler';
                Cache::put($key, $stats + ['at' => now()->toIso8601String()], now()->addDays(2));
                if ($stats['sent']) Cache::put('agent_chat_push_last_accepted', now()->toIso8601String(), now()->addDays(7));
                if ($stats['retry']) Cache::put('agent_chat_push_last_retry', now()->toIso8601String(), now()->addDays(7));
            } finally { $lock->release(); }
        }
    }

    private function deliver(PushNotificationService $push, object $device, int $latest, array &$stats, float $deadline): void
    {
        $binding = DB::table('agent_chat_push_devices')->where('id', $device->id)
            ->where('agent_id', $device->agent_id)->where('admin_id', $device->admin_id)
            ->where('last_message_id', $device->last_message_id);
        $account = $device->agent_id ? PlatformAgent::query() : User::where('is_super_admin', true);
        if (!$account->whereKey($device->agent_id ?? $device->admin_id)->where('is_active', true)->exists()) {
            $binding->delete();
            $stats['expired']++;
            return;
        }
        $messages = DB::table('agent_chat_messages')->whereBetween('id', [$device->last_message_id + 1, $latest]);
        if ($device->agent_id) {
            $messages->where(fn ($q) => $q->whereNull('private_agent_id')->orWhere('private_agent_id', $device->agent_id))
                ->where(fn ($q) => $q->whereNull('sender_agent_id')->orWhere('sender_agent_id', '!=', $device->agent_id));
        } else {
            $messages->where(fn ($q) => $q->whereNull('sender_admin_id')->orWhere('sender_admin_id', '!=', $device->admin_id));
        }
        $cursor = $device->last_message_id;
        foreach ($messages->orderBy('id')->cursor() as $message) {
            if (microtime(true) >= $deadline) return;
            $current = DB::table('agent_chat_push_devices')->where('id', $device->id)
                ->where('agent_id', $device->agent_id)->where('admin_id', $device->admin_id)->where('last_message_id', $cursor);
            if (!(clone $current)->exists()) {
                return;
            }
            $params = ['channel' => $message->private_agent_id ? 'private' : 'group'];
            if (!$device->agent_id && $message->private_agent_id) {
                $params['agent'] = $message->private_agent_id;
            }
            $route = $device->agent_id ? 'agent.portal.chat.show' : 'super.agents.chat.show';
            $result = $push->sendChatBrowserAlert(decrypt($device->token), route($route, $params, false), 'chat-'.$message->id);
            if ($result === 'expired') {
                $current->delete();
                $stats['expired']++;
                return;
            }
            if ($result !== 'sent') {
                $stats['retry']++;
                return;
            }
            $stats['sent']++;
            if (!$current->update(['last_message_id' => $message->id])) return;
            $cursor = $message->id;
        }
        DB::table('agent_chat_push_devices')->where('id', $device->id)->where('last_message_id', $cursor)
            ->where('agent_id', $device->agent_id)->where('admin_id', $device->admin_id)->update(['last_message_id' => $latest]);
    }
}

