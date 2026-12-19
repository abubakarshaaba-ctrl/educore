<?php

namespace App\Console\Commands;

use App\Models\PlatformAgent;
use App\Models\User;
use App\Services\Notifications\PushNotificationService;
use Illuminate\Console\Command;
use Illuminate\Support\Facades\DB;

class SendAgentChatPush extends Command
{
    protected $signature = 'agents:send-chat-push';
    protected $description = 'Deliver new agent chat notifications to opted-in agent and Super Admin devices';

    public function handle(PushNotificationService $push): int
    {
        if (!\Illuminate\Support\Facades\Schema::hasTable('agent_chat_push_devices') || !\Illuminate\Support\Facades\Schema::hasTable('agent_chat_messages')) {
            $this->warn('Chat notification storage is not migrated.');
            return self::FAILURE;
        }
        $latest = DB::table('agent_chat_messages')->max('id');
        if (!$latest) {
            return self::SUCCESS;
        }
        DB::table('agent_chat_push_devices')->where('last_message_id', '<', $latest)
            ->chunkById(100, function ($devices) use ($push, $latest) {
                foreach ($devices as $device) {
                    try {
                        $this->deliver($push, $device, $latest);
                    } catch (\Throwable $error) {
                        report($error);
                    }
                }
            });
        return self::SUCCESS;
    }

    private function deliver(PushNotificationService $push, object $device, int $latest): void
    {
        $binding = DB::table('agent_chat_push_devices')->where('id', $device->id)
            ->where('agent_id', $device->agent_id)->where('admin_id', $device->admin_id)
            ->where('last_message_id', $device->last_message_id);
        $account = $device->agent_id ? PlatformAgent::query() : User::where('is_super_admin', true);
        if (!$account->whereKey($device->agent_id ?? $device->admin_id)->where('is_active', true)->exists()) {
            $binding->delete();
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
                return;
            }
            if ($result !== 'sent' || !$current->update(['last_message_id' => $message->id])) {
                return;
            }
            $cursor = $message->id;
        }
        DB::table('agent_chat_push_devices')->where('id', $device->id)->where('last_message_id', $cursor)
            ->where('agent_id', $device->agent_id)->where('admin_id', $device->admin_id)->update(['last_message_id' => $latest]);
    }
}

