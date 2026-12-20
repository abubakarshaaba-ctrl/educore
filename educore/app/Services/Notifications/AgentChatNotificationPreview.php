<?php

namespace App\Services\Notifications;

use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Schema;

final class AgentChatNotificationPreview
{
    public const MAX_TITLE = 60;
    public const MAX_BODY = 80;

    private static function clean(string $text): string
    {
        // A single, readable line; remove controls and bidi overrides. Keep
        // normal Unicode/emoji and never use HTML or file contents.
        $text = preg_replace('/[\x00-\x1F\x7F\x{202A}-\x{202E}\x{2066}-\x{2069}]/u', ' ', $text) ?? '';
        return trim(preg_replace('/\s+/u', ' ', $text) ?? '');
    }

    public static function limit(string $text, int $length): string
    {
        $clean = self::clean($text);
        return mb_strlen($clean, 'UTF-8') > $length
            ? rtrim(mb_substr($clean, 0, $length - 1, 'UTF-8')).'…'
            : $clean;
    }

    /** Only expose content to a recipient materialized when the message was sent. */
    public static function forRecipient(object $message, object $device, bool $hasReceiptTicket = false): ?array
    {
        if (empty($message->receipt_tracked)) return null;
        if (!$hasReceiptTicket) {
            if (!Schema::hasTable('agent_chat_message_receipts')) return null;
            $type = $device->agent_id ? 'agent' : 'admin';
            $id = $device->agent_id ?? $device->admin_id;
            if (!$id || !DB::table('agent_chat_message_receipts')->where('message_id', $message->id)
                ->where('recipient_type', $type)->where('recipient_id', $id)->exists()) return null;
        }
        return self::format($message);
    }

    /** @return array{title: string, body: string} */
    public static function format(object $message): array
    {
        $sender = self::limit((string) ($message->sender_name ?? ''), 48) ?: 'EduCoreNG';
        $body = self::clean((string) ($message->body ?? ''));
        if (!empty($message->attachment_name) || !empty($message->attachment_path)) {
            $extension = strtolower(pathinfo((string) ($message->attachment_name ?? ''), PATHINFO_EXTENSION));
            $kind = match ($extension) {
                'jpg', 'jpeg', 'png', 'webp' => 'Photo',
                'webm', 'ogg', 'm4a' => 'Voice message',
                default => 'Document',
            };
            $body = $kind.($body !== '' ? ' · '.$body : '');
        }
        if ($body === '') $body = 'You have a new chat message.';
        $group = empty($message->private_agent_id);
        return [
            'title' => $group ? 'EduCoreNG Agents' : self::limit($sender, self::MAX_TITLE),
            'body' => self::limit($group ? $sender.': '.$body : $body, self::MAX_BODY),
        ];
    }
}
