<?php

namespace App\Console\Commands;

use App\Models\PlatformAgent;
use App\Models\User;
use App\Services\Notifications\PushNotificationService;
use App\Services\Notifications\AgentChatNotificationPreview;
use App\Services\AgentChat\NativeChatPush;
use Illuminate\Console\Command;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Cache;
use Illuminate\Support\Facades\Schema;
use Illuminate\Support\Facades\Log;

class SendAgentChatPush extends Command
{
    protected $signature = 'agents:send-chat-push {--quick : Bound work when invoked after an HTTP response} {--message-id= : Target recipients of a newly persisted message}';
    protected $description = 'Deliver new agent chat notifications to opted-in agent and Super Admin devices';

    public function handle(PushNotificationService $push): int
    {
        $quick = (bool) $this->option('quick');
        // Only scheduled sweeps need a global lock. Both paths claim individual
        // devices below, so an unrelated slow device cannot block a new chat.
        $lock = $quick ? null : Cache::lock('educore:agent-chat-push:dispatch', 600);
        if ($lock && !$lock->get()) return self::SUCCESS;
        $stats = ['sent' => 0, 'retry' => 0, 'expired' => 0, 'checked' => 0];
        $deadline = microtime(true) + ($quick ? 12 : 120);
        try {
            if (!Schema::hasTable('agent_chat_push_devices') || !Schema::hasTable('agent_chat_messages')) {
                $this->warn('Chat notification storage is not migrated.');
                $stats['retry']++;
                return self::FAILURE;
            }
            $targetId = $quick ? (int) $this->option('message-id') : 0;
            $target = $targetId > 0 ? DB::table('agent_chat_messages')->where('id', $targetId)->first() : null;
            if ($targetId > 0 && !$target) return self::SUCCESS;
            $latest = $target ? (int) $target->id : DB::table('agent_chat_messages')->max('id');
            if (!$latest) return self::SUCCESS;

            $devices = DB::table('agent_chat_push_devices')->where('last_message_id', '<', $latest);
            if (NativeChatPush::ready()) {
                // Preserve native bindings temporarily after FCM reports expiration.
                // A later token renewal can resume from the same cursor.
                $devices->whereNull('native_token_invalid_at');
                if (!$quick) DB::table('agent_chat_push_devices')
                    ->where('native_token_invalid_at', '<', now()->subDays(30))->delete();
            }
            if ($target) {
                // Match the existing conversation visibility rules. Process any
                // older pending messages for selected devices before this one.
                $devices->where(function ($query) use ($target) {
                    $query->where(function ($agents) use ($target) {
                        $agents->whereNotNull('agent_id');
                        if ($target->private_agent_id !== null) $agents->where('agent_id', $target->private_agent_id);
                        if ($target->sender_agent_id !== null) $agents->where('agent_id', '!=', $target->sender_agent_id);
                    })->orWhere(function ($admins) use ($target) {
                        $admins->whereNotNull('admin_id');
                        if ($target->sender_admin_id !== null) $admins->where('admin_id', '!=', $target->sender_admin_id);
                    });
                });
            }
            $devices->chunkById(100, function ($devices) use ($push, $latest, &$stats, $deadline, $quick) {
                foreach ($devices as $device) {
                    if (microtime(true) >= $deadline || ($quick && $stats['checked'] >= 25)) return false;
                    $claim = Cache::lock('educore:agent-chat-push:device:'.$device->id, 180);
                    if (!$claim->get()) continue;
                    $stats['checked']++;
                    try {
                        // Refresh the cursor and owner after acquiring the lock.
                        $current = DB::table('agent_chat_push_devices')->where('id', $device->id)->first();
                        if ($current && $current->last_message_id < $latest
                            && $current->agent_id === $device->agent_id && $current->admin_id === $device->admin_id
                            && $current->token_hash === $device->token_hash
                            && empty($current->native_token_invalid_at)) {
                            $this->deliver($push, $current, $latest, $stats, $deadline);
                        }
                    } catch (\Throwable $error) {
                        $stats['retry']++;
                        Log::warning('Agent chat delivery failed.', ['exception' => get_class($error)]);
                    } finally {
                        $claim->release();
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
            } finally { $lock?->release(); }
        }
    }

    private function deliver(PushNotificationService $push, object $device, int $latest, array &$stats, float $deadline): void
    {
        $binding = DB::table('agent_chat_push_devices')->where('id', $device->id)
            ->where('agent_id', $device->agent_id)->where('admin_id', $device->admin_id)
            ->where('last_message_id', $device->last_message_id)->where('token_hash', $device->token_hash);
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
                ->where('agent_id', $device->agent_id)->where('admin_id', $device->admin_id)->where('last_message_id', $cursor)
                ->where('token_hash', $device->token_hash);
            if (!(clone $current)->exists()) {
                return;
            }
            $params = ['channel' => $message->private_agent_id ? 'private' : 'group'];
            if (!$device->agent_id && $message->private_agent_id) {
                $params['agent'] = $message->private_agent_id;
            }
            $route = $device->agent_id ? 'agent.portal.chat.show' : 'super.agents.chat.show';
            $token = decrypt($device->token);
            $destination = route($route, $params, false);
            $tag = 'chat-'.$message->id;
            $nativeBinding = $device->native_key_hash ?? null;
            $ticket = $nativeBinding ? app(NativeChatPush::class)->ticket($device, (int) $message->id) : null;
            $preview = AgentChatNotificationPreview::forRecipient($message, $device, $ticket !== null);
            $result = $push->sendChatBrowserAlert($token, $destination, $tag, $ticket, $nativeBinding, $preview);
            if ($result === 'expired') {
                if (!empty($device->native_key_hash)) {
                    $current->update(['native_token_invalid_at' => now()]);
                } else {
                    $current->delete();
                }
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
            ->where('agent_id', $device->agent_id)->where('admin_id', $device->admin_id)
            ->where('token_hash', $device->token_hash)->update(['last_message_id' => $latest]);
    }
}

