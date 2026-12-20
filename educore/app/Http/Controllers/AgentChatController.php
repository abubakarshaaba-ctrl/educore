<?php

namespace App\Http\Controllers;

use App\Models\PlatformAgent;
use App\Services\AgentChat\AgentChatService;
use Illuminate\Http\Request;
use Illuminate\Http\UploadedFile;
use Illuminate\Support\Facades\Storage;
use Illuminate\Support\Str;
use Illuminate\Validation\ValidationException;
use Illuminate\Support\Facades\DB;

class AgentChatController extends Controller
{
    use ResolvesAgentSession;

    public function __construct(private readonly AgentChatService $chat)
    {
    }

    public function agentShow(Request $request, string $channel)
    {
        $agent = $this->agent();
        return $this->show($request, AgentChatService::RECIPIENT_AGENT, (int) $agent->id,
            $channel === 'private' ? $agent : null, $agent);
    }

    public function agentSend(Request $request, string $channel)
    {
        $agent = $this->agent();
        return $this->send($request, AgentChatService::RECIPIENT_AGENT, (int) $agent->id, $agent->name,
            $channel === 'private' ? $agent : null, $agent);
    }

    public function adminShow(Request $request, string $channel, ?string $agent = null)
    {
        $recipient = $this->recipient($channel, $agent);
        abort_unless($request->user(), 403);
        return $this->show($request, AgentChatService::RECIPIENT_ADMIN, (int) $request->user()->id, $recipient, null);
    }

    public function adminSend(Request $request, string $channel, ?string $agent = null)
    {
        $recipient = $this->recipient($channel, $agent);
        abort_unless($request->user(), 403);
        return $this->send($request, AgentChatService::RECIPIENT_ADMIN, (int) $request->user()->id, 'Superadmin',
            $recipient, null);
    }

    public function agentDownload(string $channel, string $message)
    {
        $agent = $this->agent();
        return $this->download($message, $channel === 'private' ? $agent : null);
    }

    public function adminDownload(string $channel, string $message, ?string $agent = null)
    {
        return $this->download($message, $this->recipient($channel, $agent));
    }

    public function agentReceipts(Request $request, string $channel)
    {
        $agent = $this->agent();
        $privateAgentId = $channel === 'private' ? (int) $agent->id : null;
        return $this->acknowledge($request, AgentChatService::RECIPIENT_AGENT, (int) $agent->id, $privateAgentId);
    }

    public function adminReceipts(Request $request, string $channel, ?string $agent = null)
    {
        $recipient = $this->recipient($channel, $agent);
        abort_unless($request->user(), 403);
        return $this->acknowledge($request, AgentChatService::RECIPIENT_ADMIN, (int) $request->user()->id, $recipient?->id);
    }

    public function adminUnread(Request $request)
    {
        abort_unless($request->user()?->is_super_admin, 403);
        $unread = $this->chat->unread(AgentChatService::RECIPIENT_ADMIN, (int) $request->user()->id);
        return response()->json([
            'chat' => [
                'unread' => $unread['total'],
                'group_unread' => $unread['group'],
                'private_unread' => $unread['private'],
                'by_agent' => $unread['by_agent'],
            ],
        ])->header('Cache-Control', 'private, no-store');
    }

    private function acknowledge(Request $request, string $viewerType, int $viewerId, ?int $privateAgentId)
    {
        $data = $request->validate([
            'state' => ['required', 'in:delivered,read'],
            'message_ids' => ['required', 'array', 'min:1', 'max:100'],
            'message_ids.*' => ['integer', 'min:1'],
        ]);
        $result = $this->chat->acknowledge($viewerType, $viewerId, $privateAgentId,
            $data['message_ids'], $data['state']);
        $unread = $this->chat->unread($viewerType, $viewerId);
        return response()->json($result + [
            'message' => 'Receipt updated.',
            'chat_unread' => $unread['total'],
            'chat_group_unread' => $unread['group'],
            'chat_private_unread' => $unread['private'],
        ])->header('Cache-Control', 'private, no-store');
    }

    private function download(string $message, ?PlatformAgent $recipient)
    {
        $entry = DB::table('agent_chat_messages')->where('private_agent_id', $recipient?->id)
            ->whereNotNull('attachment_path')->where('id', $message)->first();
        $disk = Storage::disk('local');
        abort_unless($entry && $disk->exists($entry->attachment_path), 404);

        $inlineType = match (pathinfo($entry->attachment_name, PATHINFO_EXTENSION)) {
            'jpg', 'jpeg' => 'image/jpeg', 'png' => 'image/png', 'webp' => 'image/webp',
            'webm' => 'audio/webm', 'ogg' => 'audio/ogg', 'm4a' => 'audio/mp4',
            default => null,
        };
        if ($inlineType) {
            return response()->file($disk->path($entry->attachment_path), [
                'Content-Type' => $inlineType,
                'Cache-Control' => 'private, no-store',
                'X-Content-Type-Options' => 'nosniff',
            ]);
        }

        return $disk->download($entry->attachment_path, $entry->attachment_name, [
            'Content-Type' => 'application/octet-stream',
            'Cache-Control' => 'private, no-store',
            'X-Content-Type-Options' => 'nosniff',
        ]);
    }

    private function recipient(string $channel, ?string $id): ?PlatformAgent
    {
        abort_unless(auth()->user()?->is_super_admin, 403);
        abort_if(($channel === 'group') !== ($id === null), 404);

        return $id === null ? null : PlatformAgent::where('is_active', true)->findOrFail($id);
    }

    private function show(Request $request, string $viewerType, int $viewerId, ?PlatformAgent $recipient, ?PlatformAgent $agent)
    {
        $privateAgentId = $recipient?->id;
        $conversation = DB::table('agent_chat_messages')->where('private_agent_id', $privateAgentId);
        $statuses = $this->chat->ownStatuses($privateAgentId, $viewerType, $viewerId);
        if ($request->wantsJson() && $request->has('after')) {
            $data = $request->validate(['after' => ['required', 'integer', 'min:0']]);
            $rows = (clone $conversation)->where('id', '>', $data['after'])->orderBy('id')->limit(101)->get();
            $items = $rows->take(100)->values();
            $info = $this->chat->enrich($items, $viewerType, $viewerId, $agent?->id);
            return response()->json([
                'items' => $items->map(fn ($row) => $this->mobileMessage($row, $viewerType, $viewerId, $agent?->id, $info[(int) $row->id] ?? [])),
                'has_more' => $rows->count() > 100,
                'statuses' => $statuses,
                'unread' => $this->chat->unread($viewerType, $viewerId),
            ])->header('Cache-Control', 'private, no-store');
        }
        $messages = $conversation->orderByDesc('id')->cursorPaginate(40);
        if ($request->wantsJson()) {
            $items = $messages->getCollection()->reverse()->values();
            $info = $this->chat->enrich($items, $viewerType, $viewerId, $agent?->id);
            return response()->json([
                'items' => $items->map(fn ($row) => $this->mobileMessage($row, $viewerType, $viewerId, $agent?->id, $info[(int) $row->id] ?? [])),
                'older' => $messages->nextCursor()?->encode(),
                'statuses' => $statuses,
                'unread' => $this->chat->unread($viewerType, $viewerId),
            ])->header('Cache-Control', 'private, no-store');
        }

        $rows = $messages->getCollection();
        $info = $this->chat->enrich($rows, $viewerType, $viewerId, $agent?->id);
        foreach ($rows as $row) {
            $detail = $info[(int) $row->id] ?? [];
            $row->status = $detail['status'] ?? 'sent';
            $row->receipt_state = $detail['receipt_state'] ?? null;
            $row->receipt_tracked = (bool) ($detail['receipt_tracked'] ?? false);
            $row->client_message_id = $row->client_message_id ?? null;
        }
        $template = $request->ajax() ? 'agent.chat-history' : 'agent.chat';
        return response()->view($template, compact('messages', 'agent', 'recipient'))
            ->header('Cache-Control', 'private, no-store')->header('Vary', 'X-Requested-With');
    }

    // Determine ownership and receipt state from the authenticated principal,
    // never from a name supplied by a client or a display label.
    private function mobileMessage(
        object $row,
        string $viewerType,
        int $viewerId,
        ?int $viewerAgentId,
        array $info = [],
    ): array {
        $own = $this->chat->isOwn($row, $viewerType, $viewerId, $viewerAgentId);
        return [
            'id' => $row->id,
            'title' => $row->sender_name,
            'detail' => $row->body,
            'attachment' => $row->attachment_name,
            'time' => $row->created_at,
            'mine' => $own,
            'status' => $own ? ($info['status'] ?? 'sent') : null,
            'client_message_id' => $row->client_message_id ?? null,
            'receipt_tracked' => (bool) ($info['receipt_tracked'] ?? false),
            'receipt_state' => !$own ? ($info['receipt_state'] ?? null) : null,
            'recipient_count' => $info['recipient_count'] ?? 0,
            'delivered_count' => $info['delivered_count'] ?? 0,
            'read_count' => $info['read_count'] ?? 0,
        ];
    }

    private function attachmentExtension(UploadedFile $file): string
    {
        $ext = strtolower($file->getClientOriginalExtension());
        $mime = $file->getMimeType();
        $types = [
            'jpg' => 'image/jpeg', 'jpeg' => 'image/jpeg', 'png' => 'image/png',
            'webp' => 'image/webp', 'pdf' => 'application/pdf', 'txt' => 'text/plain',
            'doc' => 'application/msword', 'xls' => 'application/vnd.ms-excel',
            'ppt' => 'application/vnd.ms-powerpoint',
        ];
        if (isset($types[$ext]) && $types[$ext] === $mime) {
            return $ext;
        }

        // Microphone recordings are sometimes identified by their container MIME.
        $recordings = [
            'webm' => ['audio/webm', 'video/webm'],
            'ogg' => ['audio/ogg', 'application/ogg'],
            'm4a' => ['audio/mp4', 'audio/x-m4a', 'video/mp4'],
        ];
        if (in_array($mime, $recordings[$ext] ?? [], true)) {
            return $ext;
        }

        // Fileinfo can report Office Open XML files as ZIP archives.
        $office = ['docx' => 'word/document.xml', 'xlsx' => 'xl/workbook.xml', 'pptx' => 'ppt/presentation.xml'];
        if (isset($office[$ext])) {
            $zip = new \ZipArchive();
            if ($zip->open($file->getPathname(), \ZipArchive::RDONLY) === true) {
                try {
                    if ($zip->locateName('[Content_Types].xml') !== false && $zip->locateName($office[$ext]) !== false) {
                        return $ext;
                    }
                } finally {
                    $zip->close();
                }
            }
        }

        throw ValidationException::withMessages(['attachment' => 'Please select a supported image, document or voice recording in its original format.']);
    }

    private function send(Request $request, string $viewerType, int $viewerId, string $senderName, ?PlatformAgent $recipient, ?PlatformAgent $agent)
    {
        $data = $request->validate([
            'body' => ['nullable', 'required_without:attachment', 'string', 'max:4000'],
            'attachment' => ['nullable', 'file', 'max:10240'],
            'client_message_id' => ['nullable', 'string', 'max:100', 'regex:/^[A-Za-z0-9_.:-]+$/'],
        ]);
        $clientMessageId = $data['client_message_id'] ?? null;
        $privateAgentId = $recipient?->id;

        // Fast path before writing an attachment to disk for an already accepted retry.
        $existing = $this->chat->idempotentMessage($viewerType, $viewerId, $privateAgentId, $clientMessageId);
        if ($existing) {
            return $this->sendResponse($request, $existing, true, $viewerType, $viewerId, $viewerId, $agent, $privateAgentId);
        }

        $file = $request->file('attachment');
        $path = null;
        $name = null;
        if ($file) {
            $ext = $this->attachmentExtension($file);
            $stem = pathinfo($file->getClientOriginalName(), PATHINFO_FILENAME);
            $stem = trim(preg_replace('/[^\p{L}\p{N} _-]+/u', '-', $stem) ?? '', ' -');
            $name = Str::limit($stem ?: 'Attachment', 100, '').'.'.$ext;
            $path = $file->storeAs('agent-chat', (string) Str::uuid(), 'local');
            if (!$path) {
                throw ValidationException::withMessages(['attachment' => 'The file could not be saved. Please try again.']);
            }
        }

        try {
            $result = $this->chat->createMessage(
                $viewerType, $viewerId, $senderName, $privateAgentId,
                $data['body'] ?? '', $path, $name, $clientMessageId
            );
        } catch (\Throwable $error) {
            if ($path) {
                Storage::disk('local')->delete($path);
            }
            throw $error;
        }

        $row = $result['row'];
        $duplicate = (bool) $result['duplicate'];
        if ($duplicate) {
            $this->chat->discardDuplicateAttachment($path, (string) ($row->attachment_path ?? ''));
        } elseif (!app()->runningUnitTests() && (function_exists('fastcgi_finish_request') || function_exists('litespeed_finish_request'))) {
            // Durable cursors are advanced by the scheduled worker. On PHP-FPM,
            // also nudge a bounded dispatch after the response has been flushed.
            // The shared worker lock and a short debounce prevent concurrent sends.
            app()->terminating(function () {
                try {
                    if (\Illuminate\Support\Facades\Cache::add('agent_chat_push_quick_nudge', true, 10)) {
                        \Illuminate\Support\Facades\Artisan::call('agents:send-chat-push', ['--quick' => true]);
                    }
                } catch (\Throwable $error) {
                    \Illuminate\Support\Facades\Log::warning('Agent chat quick dispatch failed; scheduler will retry.', [
                        'exception' => get_class($error),
                    ]);
                }
            });
        }

        return $this->sendResponse($request, $row, $duplicate, $viewerType, $viewerId, $viewerId, $agent, $privateAgentId);
    }

    private function sendResponse(
        Request $request,
        object $row,
        bool $duplicate,
        string $viewerType,
        int $viewerId,
        int $statusViewerId,
        ?PlatformAgent $agent,
        ?int $privateAgentId,
    ) {
        if ($request->wantsJson()) {
            $info = $this->chat->enrich([$row], $viewerType, $viewerId, $agent?->id);
            return response()->json([
                'message' => 'Sent.',
                'duplicate' => $duplicate,
                'item' => $this->mobileMessage($row, $viewerType, $statusViewerId, $agent?->id, $info[(int) $row->id] ?? []),
            ], $duplicate ? 200 : 201)
                ->header('Cache-Control', 'private, no-store');
        }
        return redirect()->to($request->url());
    }
}
