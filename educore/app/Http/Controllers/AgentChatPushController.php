<?php

namespace App\Http\Controllers;

use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;

class AgentChatPushController extends Controller
{
    use ResolvesAgentSession;

    public function agent(Request $request)
    {
        return $this->device($request, $this->agent()->id, null);
    }

    public function admin(Request $request)
    {
        abort_unless($request->user()?->is_super_admin, 403);
        return $this->device($request, null, $request->user()->id);
    }

    private function device(Request $request, ?int $agent, ?int $admin)
    {
        $key = $agent ? 'agent_chat_device' : 'admin_chat_device';
        $devices = DB::table('agent_chat_push_devices');
        $session = $request->hasSession() ? $request->session() : null;
        $previous = $session?->get($key);
        $owned = (clone $devices)->where('agent_id', $agent)->where('admin_id', $admin);
        if ($request->isMethod('delete')) {
            $token = $request->validate(['token' => ['nullable','string','max:4096']])['token'] ?? null;
            $owned->whereIn('token_hash', array_filter([$previous, $token ? hash('sha256', $token) : null]))->delete();
            $session?->forget($key);
            return response()->noContent();
        }
        $token = $request->validate(['token' => ['required','string','max:4096']])['token'];
        $hash = hash('sha256', $token);
        DB::transaction(function () use ($devices, $owned, $hash, $token, $previous, $agent, $admin) {
            if ($previous && $previous !== $hash) {
                (clone $owned)->where('token_hash', $previous)->delete();
            }
            if (!(clone $owned)->where('token_hash', $hash)->exists()) {
                $devices->upsert([[
                    'token_hash' => $hash, 'token' => encrypt($token),
                    'agent_id' => $agent, 'admin_id' => $admin,
                    'last_message_id' => DB::table('agent_chat_messages')->max('id') ?? 0,
                ]], ['token_hash'], ['token','agent_id','admin_id','last_message_id']);
            }
        });
        $session?->put($key, $hash);
        return response()->noContent();
    }
}
