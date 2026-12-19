<?php

namespace App\Http\Controllers;

use App\Models\PlatformAgent;
use Illuminate\Http\Request;
use Illuminate\Http\UploadedFile;
use Illuminate\Support\Facades\Storage;
use Illuminate\Support\Str;
use Illuminate\Validation\ValidationException;
use Illuminate\Support\Facades\DB;

class AgentChatController extends Controller
{
    use ResolvesAgentSession;

    public function agentShow(Request $request, string $channel)
    {
        $agent = $this->agent();
        return $this->show($request, $channel === 'private' ? $agent : null, $agent);
    }

    public function agentSend(Request $request, string $channel)
    {
        $agent = $this->agent();
        return $this->send($request, $channel === 'private' ? $agent : null, $agent);
    }

    public function adminShow(Request $request, string $channel, ?string $agent = null)
    {
        return $this->show($request, $this->recipient($channel, $agent), null);
    }

    public function adminSend(Request $request, string $channel, ?string $agent = null)
    {
        return $this->send($request, $this->recipient($channel, $agent), null);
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

    private function show(Request $request, ?PlatformAgent $recipient, ?PlatformAgent $agent)
    {
        $conversation = DB::table('agent_chat_messages')->where('private_agent_id', $recipient?->id);
        if ($request->wantsJson() && $request->has('after')) {
            $data = $request->validate(['after' => ['required', 'integer', 'min:0']]);
            $rows = (clone $conversation)->where('id', '>', $data['after'])->orderBy('id')->limit(101)->get();
            return response()->json([
                'items' => $rows->take(100)->values()->map(fn ($row) => $this->mobileMessage($row, $agent, $request)),
                'has_more' => $rows->count() > 100,
            ])->header('Cache-Control', 'private, no-store');
        }
        $messages = $conversation->orderByDesc('id')->cursorPaginate(40);
        if ($request->wantsJson()) return response()->json([
            'items' => $messages->getCollection()->reverse()->values()->map(fn ($row) => $this->mobileMessage($row, $agent, $request)),
            'older' => $messages->nextCursor()?->encode(),
        ])->header('Cache-Control', 'private, no-store');
        $template = $request->ajax() ? 'agent.chat-history' : 'agent.chat';
        return response()->view($template, compact('messages', 'agent', 'recipient'))
            ->header('Cache-Control', 'private, no-store')->header('Vary', 'X-Requested-With');
    }

    // Determine ownership from the authenticated principal, never from a name
    // supplied by a client or a display label shared by multiple agents.
    private function mobileMessage(object $row, ?PlatformAgent $agent, Request $request): array
    {
        $own = $agent
            ? $row->sender_agent_id !== null && (int) $row->sender_agent_id === (int) $agent->id
            : $row->sender_admin_id !== null && (int) $row->sender_admin_id === (int) $request->user()->id;
        return [
            'id' => $row->id,
            'title' => $row->sender_name,
            'detail' => $row->body,
            'attachment' => $row->attachment_name,
            'time' => $row->created_at,
            'mine' => $own,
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

    private function send(Request $request, ?PlatformAgent $recipient, ?PlatformAgent $agent)
    {
        $data = $request->validate([
            'body' => ['nullable', 'required_without:attachment', 'string', 'max:4000'],
            'attachment' => ['nullable', 'file', 'max:10240'],
        ]);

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
            $id = DB::table('agent_chat_messages')->insertGetId([
                'private_agent_id' => $recipient?->id,
                'sender_agent_id' => $agent?->id,
                'sender_admin_id' => $agent ? null : $request->user()->id,
                'sender_name' => $agent ? $agent->name : 'Superadmin',
                'body' => $data['body'] ?? '',
                'attachment_path' => $path,
                'attachment_name' => $name,
                'created_at' => now(),
            ]);
        } catch (\Throwable $error) {
            if ($path) {
                Storage::disk('local')->delete($path);
            }
            throw $error;
        }

        // Durable cursors are advanced by the scheduled worker. On PHP-FPM,
        // also nudge a bounded dispatch after the response has been flushed.
        // The shared worker lock and a short debounce prevent concurrent sends.
        if (!app()->runningUnitTests() && (function_exists('fastcgi_finish_request') || function_exists('litespeed_finish_request'))) {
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

        if ($request->wantsJson()) {
            $row = DB::table('agent_chat_messages')->where('id', $id)->first();
            return response()->json(['message' => 'Sent.', 'item' => $this->mobileMessage($row, $agent, $request)], 201)
                ->header('Cache-Control', 'private, no-store');
        }
        return redirect()->to($request->url());
    }
}


