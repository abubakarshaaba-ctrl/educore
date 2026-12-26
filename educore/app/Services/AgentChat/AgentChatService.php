<?php

namespace App\Services\AgentChat;

use App\Models\PlatformAgent;
use Illuminate\Database\QueryException;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Schema;

class AgentChatService
{
    public const RECIPIENT_AGENT = 'agent';
    public const RECIPIENT_ADMIN = 'admin';

    private function tablesReady(): bool
    {
        return Schema::hasTable('agent_chat_messages')
            && Schema::hasTable('agent_chat_message_receipts')
            && Schema::hasTable('agent_chat_message_requests')
            && Schema::hasColumn('agent_chat_messages', 'receipt_tracked')
            && Schema::hasColumn('agent_chat_messages', 'client_message_id');
    }

    public function conversationKey(?int $privateAgentId): string
    {
        return $privateAgentId ? 'private:'.$privateAgentId : 'group';
    }

    /** Find an already accepted send for a stable client retry key. */
    public function idempotentMessage(string $senderType, int $senderId, ?int $privateAgentId, ?string $clientMessageId): ?object
    {
        if (!$clientMessageId || !$this->tablesReady()) {
            return null;
        }
        $request = DB::table('agent_chat_message_requests')
            ->where('sender_type', $senderType)
            ->where('sender_id', $senderId)
            ->where('conversation_key', $this->conversationKey($privateAgentId))
            ->where('client_message_id', $clientMessageId)
            ->first();
        if (!$request || !$request->message_id) {
            return null;
        }
        return DB::table('agent_chat_messages')->where('id', $request->message_id)->first();
    }

    /**
     * Insert the message, its idempotency key and materialized recipient rows.
     * Returns ['row' => object, 'duplicate' => bool].
     */
    public function createMessage(
        string $senderType,
        int $senderId,
        string $senderName,
        ?int $privateAgentId,
        string $body,
        ?string $attachmentPath = null,
        ?string $attachmentName = null,
        ?string $clientMessageId = null,
    ): array {
        $tracked = $this->tablesReady();
        $conversationKey = $this->conversationKey($privateAgentId);
        $clientMessageId = $clientMessageId !== null && trim($clientMessageId) !== ''
            ? trim($clientMessageId) : null;

        $existing = $this->idempotentMessage($senderType, $senderId, $privateAgentId, $clientMessageId);
        if ($existing) {
            return ['row' => $existing, 'duplicate' => true];
        }

        try {
            return DB::transaction(function () use (
                $senderType, $senderId, $senderName, $privateAgentId, $body,
                $attachmentPath, $attachmentName, $clientMessageId, $conversationKey, $tracked
            ) {
                if ($clientMessageId && $tracked) {
                    $request = DB::table('agent_chat_message_requests')
                        ->where('sender_type', $senderType)
                        ->where('sender_id', $senderId)
                        ->where('conversation_key', $conversationKey)
                        ->where('client_message_id', $clientMessageId)
                        ->lockForUpdate()->first();
                    if ($request && $request->message_id) {
                        $row = DB::table('agent_chat_messages')->where('id', $request->message_id)->first();
                        if ($row) {
                            return ['row' => $row, 'duplicate' => true];
                        }
                    }
                }

                $values = [
                    'private_agent_id' => $privateAgentId,
                    'sender_agent_id' => $senderType === self::RECIPIENT_AGENT ? $senderId : null,
                    'sender_admin_id' => $senderType === self::RECIPIENT_ADMIN ? $senderId : null,
                    'sender_name' => $senderName,
                    'body' => $body,
                    'attachment_path' => $attachmentPath,
                    'attachment_name' => $attachmentName,
                    'created_at' => now(),
                ];
                if ($tracked) {
                    $values['client_message_id'] = $clientMessageId;
                    $values['receipt_tracked'] = true;
                }
                $id = DB::table('agent_chat_messages')->insertGetId($values);

                if ($tracked) {
                    if ($clientMessageId) {
                        DB::table('agent_chat_message_requests')->insert([
                            'sender_type' => $senderType,
                            'sender_id' => $senderId,
                            'conversation_key' => $conversationKey,
                            'client_message_id' => $clientMessageId,
                            'message_id' => $id,
                            'created_at' => now(),
                            'updated_at' => now(),
                        ]);
                    }

                    $recipients = $this->recipients($senderType, $senderId, $privateAgentId);
                    if ($recipients !== []) {
                        $now = now();
                        $rows = [];
                        foreach ($recipients as $recipient) {
                            $rows[] = [
                                'message_id' => $id,
                                'recipient_type' => $recipient['type'],
                                'recipient_id' => $recipient['id'],
                                'created_at' => $now,
                                'updated_at' => $now,
                            ];
                        }
                        DB::table('agent_chat_message_receipts')->insert($rows);
                    }
                }

                $row = DB::table('agent_chat_messages')->where('id', $id)->first();
                return ['row' => $row, 'duplicate' => false];
            }, 3);
        } catch (QueryException $exception) {
            // A concurrent retry may have won the unique idempotency insert.
            $existing = $this->idempotentMessage($senderType, $senderId, $privateAgentId, $clientMessageId);
            if ($existing) {
                return ['row' => $existing, 'duplicate' => true];
            }
            throw $exception;
        }
    }

    /**
     * Materialized recipients at send time. This is deliberately independent
     * from Firebase acceptance or device state.
     *
     * @return array<int, array{type: string, id: int}>
     */
    public function recipients(string $senderType, int $senderId, ?int $privateAgentId): array
    {
        if ($privateAgentId) {
            if ($senderType === self::RECIPIENT_AGENT) {
                return $this->activeSuperAdmins()
                    ->map(fn (int $id) => ['type' => self::RECIPIENT_ADMIN, 'id' => $id])
                    ->values()->all();
            }
            $agentId = DB::table('platform_agents')->where('id', $privateAgentId)
                ->where('is_active', true)->whereNull('deleted_at')->value('id');
            return $agentId ? [['type' => self::RECIPIENT_AGENT, 'id' => (int) $agentId]] : [];
        }

        $recipients = [];
        $agents = DB::table('platform_agents')->where('is_active', true)->whereNull('deleted_at')->pluck('id');
        foreach ($agents as $agentId) {
            if ($senderType === self::RECIPIENT_AGENT && (int) $agentId === $senderId) {
                continue;
            }
            $recipients[] = ['type' => self::RECIPIENT_AGENT, 'id' => (int) $agentId];
        }
        foreach ($this->activeSuperAdmins() as $adminId) {
            if ($senderType === self::RECIPIENT_ADMIN && $adminId === $senderId) {
                continue;
            }
            $recipients[] = ['type' => self::RECIPIENT_ADMIN, 'id' => $adminId];
        }
        return $recipients;
    }

    /** @return \Illuminate\Support\Collection<int, int> */
    private function activeSuperAdmins()
    {
        if (!Schema::hasTable('users')
            || !Schema::hasColumn('users', 'is_super_admin')
            || !Schema::hasColumn('users', 'is_active')) {
            return collect();
        }
        $query = DB::table('users')->where('is_super_admin', true)->where('is_active', true);
        if (Schema::hasColumn('users', 'deleted_at')) {
            $query->whereNull('deleted_at');
        }
        return $query->pluck('id')->map(fn ($id) => (int) $id);
    }

    /**
     * Batch-load receipt summaries used by JSON and Blade rendering.
     *
     * Aggregate rules (historical receipt rows and timestamps are never
     * modified or deleted when a recipient is deactivated):
     * - Materialized recipients that are currently active (active non-deleted
     *   agent, or active non-deleted superadmin) form the required recipient
     *   set; deactivated/unacknowledged recipients do not block progression.
     * - If no materialized recipient is currently active, aggregates fall back
     *   to historical rows that already have an acknowledgement timestamp, so a
     *   completed state never regresses to "sent" merely because accounts were
     *   later deactivated.
     * - Status is read when every counted recipient has read_at, delivered
     *   when every counted recipient has delivered_at or read_at, otherwise
     *   sent. Legacy untracked rows always stay sent.
     *
     * @param iterable<object> $rows
     * @return array<int, array{status: ?string, receipt_state: ?string, receipt_tracked: bool,
     *     recipient_count: int, delivered_count: int, read_count: int}>
     */
    public function enrich(iterable $rows, string $viewerType, int $viewerId, ?int $viewerAgentId = null): array
    {
        $rows = collect($rows);
        $ids = $rows->filter(fn ($row) => (bool) ($row->receipt_tracked ?? false))->pluck('id')->all();
        $receiptsByMessage = [];
        if ($ids !== [] && Schema::hasTable('agent_chat_message_receipts')) {
            $receipts = DB::table('agent_chat_message_receipts')->whereIn('message_id', $ids)->get();
            foreach ($receipts as $receipt) {
                $receiptsByMessage[(int) $receipt->message_id][] = $receipt;
            }
        }

        $agentIds = [];
        $adminIds = [];
        foreach ($receiptsByMessage as $messageReceipts) {
            foreach ($messageReceipts as $receipt) {
                if ((string) $receipt->recipient_type === self::RECIPIENT_AGENT) {
                    $agentIds[(int) $receipt->recipient_id] = true;
                } elseif ((string) $receipt->recipient_type === self::RECIPIENT_ADMIN) {
                    $adminIds[(int) $receipt->recipient_id] = true;
                }
            }
        }
        $active = $this->activeRecipientSet(array_keys($agentIds), array_keys($adminIds));

        $result = [];
        foreach ($rows as $row) {
            $own = $this->isOwn($row, $viewerType, $viewerId, $viewerAgentId);
            $tracked = (bool) ($row->receipt_tracked ?? false);
            $receipts = $receiptsByMessage[(int) $row->id] ?? [];

            $activeReceipts = [];
            $acknowledgedReceipts = [];
            foreach ($receipts as $receipt) {
                $type = (string) $receipt->recipient_type;
                $recipientId = (int) $receipt->recipient_id;
                if (isset($active[$type][$recipientId])) {
                    $activeReceipts[] = $receipt;
                }
                if ($receipt->delivered_at !== null || $receipt->read_at !== null) {
                    $acknowledgedReceipts[] = $receipt;
                }
            }
            $counted = $activeReceipts !== [] ? $activeReceipts : $acknowledgedReceipts;
            $total = count($counted);
            $delivered = count(array_filter($counted, fn ($r) => $r->delivered_at !== null || $r->read_at !== null));
            $read = count(array_filter($counted, fn ($r) => $r->read_at !== null));

            $status = null;
            if ($own) {
                if (!$tracked) {
                    $status = 'sent';
                } elseif ($total > 0 && $read === $total) {
                    $status = 'read';
                } elseif ($total > 0 && $delivered === $total) {
                    $status = 'delivered';
                } else {
                    $status = 'sent';
                }
            }

            $receiptState = null;
            if ($tracked && !$own) {
                foreach ($receipts as $receipt) {
                    if ((string) $receipt->recipient_type === $viewerType
                        && (int) $receipt->recipient_id === $viewerId) {
                        $receiptState = $receipt->read_at !== null ? 'read'
                            : ($receipt->delivered_at !== null ? 'delivered' : 'pending');
                        break;
                    }
                }
            }

            $result[(int) $row->id] = [
                'status' => $status,
                'receipt_state' => $receiptState,
                'receipt_tracked' => $tracked,
                'recipient_count' => $total,
                'delivered_count' => $delivered,
                'read_count' => $read,
            ];
        }
        return $result;
    }

    /**
     * Currently active materialized recipients, keyed by type and id.
     * Historical receipt rows are left untouched regardless of this set.
     *
     * @return array{agent: array<int, true>, admin: array<int, true>}
     */
    private function activeRecipientSet(array $agentIds, array $adminIds): array
    {
        $active = ['agent' => [], 'admin' => []];
        if ($agentIds !== [] && Schema::hasTable('platform_agents')) {
            $query = DB::table('platform_agents')->whereIn('id', $agentIds);
            if (Schema::hasColumn('platform_agents', 'is_active')) {
                $query->where('is_active', true);
            }
            if (Schema::hasColumn('platform_agents', 'deleted_at')) {
                $query->whereNull('deleted_at');
            }
            foreach ($query->pluck('id') as $id) {
                $active[self::RECIPIENT_AGENT][(int) $id] = true;
            }
        }
        if ($adminIds !== []
            && Schema::hasTable('users')
            && Schema::hasColumn('users', 'is_super_admin')
            && Schema::hasColumn('users', 'is_active')) {
            $query = DB::table('users')->whereIn('id', $adminIds)
                ->where('is_super_admin', true)->where('is_active', true);
            if (Schema::hasColumn('users', 'deleted_at')) {
                $query->whereNull('deleted_at');
            }
            foreach ($query->pluck('id') as $id) {
                $active[self::RECIPIENT_ADMIN][(int) $id] = true;
            }
        }
        return $active;
    }

    public function isOwn(object $row, string $viewerType, int $viewerId, ?int $viewerAgentId = null): bool
    {
        if ($viewerType === self::RECIPIENT_AGENT) {
            return $row->sender_agent_id !== null && (int) $row->sender_agent_id === (int) ($viewerAgentId ?? $viewerId);
        }
        return $row->sender_admin_id !== null && (int) $row->sender_admin_id === $viewerId;
    }

    /**
     * Acknowledge messages in a specific conversation. Message ids outside the
     * conversation are rejected before any receipt is touched. Sender's own
     * messages are skipped. Timestamps are monotonic: read_at is never removed
     * and delivering never downgrades a read receipt.
     *
     * @param array<int, int|string> $messageIds
     * @return array{message_ids: array<int, int>, state: string}
     */
    public function acknowledge(
        string $recipientType,
        int $recipientId,
        ?int $privateAgentId,
        array $messageIds,
        string $state,
    ): array {
        $ids = collect($messageIds)->map(fn ($id) => (int) $id)->filter(fn ($id) => $id > 0)->unique()->values();
        if ($ids->isEmpty()) {
            return ['message_ids' => [], 'state' => $state];
        }

        $messages = DB::table('agent_chat_messages')
            ->where('private_agent_id', $privateAgentId)
            ->whereIn('id', $ids->all())->get();
        // Reject the whole request if any id belongs to another conversation.
        abort_if($messages->count() !== $ids->count(), 404);

        $allowed = $messages->reject(fn ($row) => $this->isOwn($row, $recipientType, $recipientId))
            ->pluck('id')->map(fn ($id) => (int) $id)->values()->all();
        if ($allowed === [] || !Schema::hasTable('agent_chat_message_receipts')) {
            return ['message_ids' => [], 'state' => $state];
        }

        // Only messages materialized for this recipient at send time can be
        // acknowledged. This prevents an agent who joined later (or a legacy
        // untracked row) from claiming a receipt that does not exist.
        $acknowledgeable = DB::table('agent_chat_message_receipts')
            ->whereIn('message_id', $allowed)
            ->where('recipient_type', $recipientType)
            ->where('recipient_id', $recipientId)
            ->pluck('message_id')->map(fn ($id) => (int) $id)->values()->all();
        if ($acknowledgeable === []) {
            return ['message_ids' => [], 'state' => $state];
        }

        $now = now();
        $owned = DB::table('agent_chat_message_receipts')
            ->whereIn('message_id', $acknowledgeable)
            ->where('recipient_type', $recipientType)
            ->where('recipient_id', $recipientId);

        if ($state === 'read') {
            (clone $owned)->whereNull('delivered_at')->update(['delivered_at' => $now, 'updated_at' => $now]);
            (clone $owned)->whereNull('read_at')->update(['read_at' => $now, 'updated_at' => $now]);
        } else {
            (clone $owned)->whereNull('delivered_at')->update(['delivered_at' => $now, 'updated_at' => $now]);
        }

        return ['message_ids' => $acknowledgeable, 'state' => $state];
    }

    /**
     * Unread receipt counts for a recipient.
     *
     * @return array{total: int, group: int, private: int, by_agent: array<int, int>}
     */
    public function unread(string $recipientType, int $recipientId): array
    {
        $empty = ['total' => 0, 'group' => 0, 'private' => 0, 'by_agent' => []];
        if (!$this->tablesReady()) {
            return $empty;
        }
        $rows = DB::table('agent_chat_message_receipts as r')
            ->join('agent_chat_messages as m', 'm.id', '=', 'r.message_id')
            ->where('r.recipient_type', $recipientType)
            ->where('r.recipient_id', $recipientId)
            ->whereNull('r.read_at')
            ->select('m.private_agent_id')
            ->get();

        $group = 0;
        $private = 0;
        $byAgent = [];
        foreach ($rows as $row) {
            if ($row->private_agent_id === null) {
                $group++;
            } else {
                $private++;
                $agentId = (int) $row->private_agent_id;
                $byAgent[$agentId] = ($byAgent[$agentId] ?? 0) + 1;
            }
        }
        return ['total' => $group + $private, 'group' => $group, 'private' => $private, 'by_agent' => $byAgent];
    }

    /**
     * Current aggregate status for the viewer's own tracked messages in a
     * conversation, used to refresh sent/delivered/read ticks while polling.
     *
     * @return array<int, array{id: int, status: string, delivered_count: int, read_count: int, recipient_count: int}>
     */
    public function ownStatuses(?int $privateAgentId, string $viewerType, int $viewerId): array
    {
        if (!$this->tablesReady()) {
            return [];
        }
        $query = DB::table('agent_chat_messages')->where('private_agent_id', $privateAgentId)
            ->where('receipt_tracked', true);
        if ($viewerType === self::RECIPIENT_AGENT) {
            $query->where('sender_agent_id', $viewerId);
        } else {
            $query->where('sender_admin_id', $viewerId);
        }
        $rows = $query->orderByDesc('id')->limit(120)->get();
        if ($rows->isEmpty()) {
            return [];
        }
        $enriched = $this->enrich($rows, $viewerType, $viewerId, $viewerType === self::RECIPIENT_AGENT ? $viewerId : null);
        $result = [];
        foreach ($rows as $row) {
            $info = $enriched[(int) $row->id] ?? null;
            if (!$info) continue;
            $result[] = [
                'id' => (int) $row->id,
                'status' => $info['status'] ?? 'sent',
                'delivered_count' => $info['delivered_count'],
                'read_count' => $info['read_count'],
                'recipient_count' => $info['recipient_count'],
            ];
        }
        return $result;
    }

    /** Remove an attachment stored for a duplicate retry that was not inserted. */
    public function discardDuplicateAttachment(?string $path, string $existingPath): void
    {
        if ($path !== null && $path !== $existingPath) {
            \Illuminate\Support\Facades\Storage::disk('local')->delete($path);
        }
    }
}
