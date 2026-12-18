<?php

namespace App\Http\Controllers;

use App\Models\PlatformAgent;
use Illuminate\Http\Request;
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

    private function recipient(string $channel, ?string $id): ?PlatformAgent
    {
        abort_unless(auth()->user()?->is_super_admin, 403);
        abort_if(($channel === 'group') !== ($id === null), 404);

        return $id === null ? null : PlatformAgent::where('is_active', true)->findOrFail($id);
    }

    private function show(Request $request, ?PlatformAgent $recipient, ?PlatformAgent $agent)
    {
        $messages = DB::table('agent_chat_messages')->where('private_agent_id', $recipient?->id)
            ->orderByDesc('id')->cursorPaginate(40);
        $template = $request->ajax() ? 'agent.chat-history' : 'agent.chat';
        return response()->view($template, compact('messages', 'agent', 'recipient'))
            ->header('Cache-Control', 'private, no-store')->header('Vary', 'X-Requested-With');
    }

    private function send(Request $request, ?PlatformAgent $recipient, ?PlatformAgent $agent)
    {
        $data = $request->validate(['body' => ['required', 'string', 'max:4000']]);
        DB::table('agent_chat_messages')->insert([
            'private_agent_id' => $recipient?->id,
            'sender_agent_id' => $agent?->id,
            'sender_admin_id' => $agent ? null : $request->user()->id,
            'sender_name' => $agent ? $agent->name : 'Superadmin',
            'body' => $data['body'],
            'created_at' => now(),
        ]);

        return redirect()->to($request->url());
    }
}
