<?php

namespace App\Services\AgentChat;

use App\Models\PlatformAgent;
use App\Models\User;
use Illuminate\Support\Facades\Crypt;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Schema;

class NativeChatPush
{
    public static function ready(): bool
    {
        return Schema::hasTable('agent_chat_push_devices')
            && Schema::hasColumn('agent_chat_push_devices', 'native_key_hash')
            && Schema::hasColumn('agent_chat_push_devices', 'native_token_invalid_at');
    }

    private static function recipient(object $device): array
    {
        return $device->agent_id
            ? ['agent', (int) $device->agent_id]
            : ['admin', (int) $device->admin_id];
    }

    private static function active(object $device): bool
    {
        [$type, $id] = self::recipient($device);
        return $id > 0 && ($type === 'agent'
            ? PlatformAgent::whereKey($id)->where('is_active', true)->exists()
            : User::whereKey($id)->where('is_super_admin', true)->where('is_active', true)->exists());
    }

    // A receipt ticket is authenticated encryption, scoped to a single
    // materialized recipient/message and current native binding. It is not a
    // session or a permission to access content, send messages, or mark read.
    public function ticket(object $device, int $messageId): ?string
    {
        if (!$device->native_key_hash || !Schema::hasTable('agent_chat_message_receipts')) return null;
        [$type, $id] = self::recipient($device);
        if (!DB::table('agent_chat_message_receipts')->where('message_id', $messageId)
            ->where('recipient_type', $type)->where('recipient_id', $id)->exists()) return null;

        return Crypt::encryptString(json_encode([
            'purpose' => 'agent-chat-delivered-v1',
            'device' => (int) $device->id,
            'binding' => $device->native_key_hash,
            'type' => $type,
            'recipient' => $id,
            'message' => $messageId,
            // Align with the 24-hour FCM TTL and allow a short offline retry window.
            'expires' => now()->addHours(30)->timestamp,
        ], JSON_THROW_ON_ERROR));
    }

    public function acknowledge(string $ticket): bool
    {
        if (!self::ready() || !Schema::hasTable('agent_chat_message_receipts')) return false;
        try {
            $data = json_decode(Crypt::decryptString($ticket), true, 512, JSON_THROW_ON_ERROR);
        } catch (\Throwable) {
            return false;
        }
        if (!is_array($data) || ($data['purpose'] ?? null) !== 'agent-chat-delivered-v1'
            || !is_int($data['expires'] ?? null) || $data['expires'] < now()->timestamp
            || !is_int($data['device'] ?? null) || !is_int($data['recipient'] ?? null)
            || !is_int($data['message'] ?? null) || !is_string($data['binding'] ?? null)
            || !in_array($data['type'] ?? null, ['agent', 'admin'], true)) return false;

        return DB::transaction(function () use ($data) {
            $device = DB::table('agent_chat_push_devices')->where('id', $data['device'])
                ->where('native_key_hash', $data['binding'])->lockForUpdate()->first();
            if (!$device || self::recipient($device) !== [$data['type'], $data['recipient']]
                || !self::active($device)) return false;
            $receipt = DB::table('agent_chat_message_receipts')->where('message_id', $data['message'])
                ->where('recipient_type', $data['type'])->where('recipient_id', $data['recipient']);
            if (!(clone $receipt)->exists()) return false;
            // Never overwrite existing delivery/read timestamps or imply the user opened chat.
            $receipt->whereNull('delivered_at')->update(['delivered_at' => now(), 'updated_at' => now()]);
            return true;
        }, 3);
    }

    public function rotate(string $key, string $token): string
    {
        if (!self::ready()) return 'missing';
        return DB::transaction(function () use ($key, $token) {
            $device = DB::table('agent_chat_push_devices')->where('native_key_hash', hash('sha256', $key))
                ->lockForUpdate()->first();
            if (!$device || !self::active($device)) return 'missing';
            $hash = hash('sha256', $token);
            if ($hash === $device->token_hash && $device->native_token_invalid_at === null) return 'ok';
            // The capability may only replace its own binding. Never reassign
            // a token already associated with a different installation/account.
            if (DB::table('agent_chat_push_devices')->where('token_hash', $hash)
                ->where('id', '!=', $device->id)->exists()) return 'conflict';
            DB::table('agent_chat_push_devices')->where('id', $device->id)->update([
                'token_hash' => $hash,
                'token' => encrypt($token),
                'native_token_invalid_at' => null,
            ]);
            return 'ok';
        }, 3);
    }
}
