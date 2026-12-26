<?php

namespace App\Http\Controllers;

use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Schema;
use Illuminate\Support\Facades\Log;
use Illuminate\Database\QueryException;
use App\Services\AgentChat\NativeChatPush;

class AgentChatPushController extends Controller
{
    // The route action is named agent(); alias the trait resolver so the
    // action does not recurse into itself with a missing Request argument.
    use ResolvesAgentSession { agent as private resolveAgentSession; }

    public function agent(Request $request)
    {
        return $this->device($request, $this->resolveAgentSession()->id, null);
    }

    public function admin(Request $request)
    {
        abort_unless($request->user()?->is_super_admin, 403);
        return $this->device($request, null, $request->user()->id);
    }

    private function device(Request $request, ?int $agent, ?int $admin)
    {
        if (!Schema::hasTable('agent_chat_push_devices') || !Schema::hasTable('agent_chat_messages')) {
            Log::error('Agent chat notification storage is unavailable; run database migrations.');
            return response()->json(['message' => 'Chat notifications are temporarily unavailable. Please try again after the server update.'], 503);
        }

        $nativeKey = $request->validate(['native_key' => ['nullable', 'string', 'regex:/^[a-f0-9]{64}$/']])['native_key'] ?? null;
        if ($nativeKey && !NativeChatPush::ready()) {
            return response()->json(['message' => 'Native chat registration is temporarily unavailable.'], 503);
        }
        $nativeHash = $nativeKey ? hash('sha256', $nativeKey) : null;
        $key = $agent ? 'agent_chat_device' : 'admin_chat_device';
        $devices = DB::table('agent_chat_push_devices');
        $session = $request->hasSession() ? $request->session() : null;
        $previous = $session?->get($key);
        $owned = (clone $devices)->where('agent_id', $agent)->where('admin_id', $admin);
        if ($request->isMethod('delete')) {
            $token = $request->validate(['token' => ['nullable','string','max:4096']])['token'] ?? null;
            $owned->where(function ($query) use ($previous, $token, $nativeHash) {
                $query->whereIn('token_hash', array_filter([$previous, $token ? hash('sha256', $token) : null]));
                if ($nativeHash) $query->orWhere('native_key_hash', $nativeHash);
            })->delete();
            $session?->forget($key);
            return response()->noContent();
        }
        $token = $request->validate(['token' => ['required','string','max:4096']])['token'];
        $hash = hash('sha256', $token);
        try {
            // Use portable, ordinary INSERT/UPDATE statements. Rebinding the same
            // installation to a different account starts at the current message.
            // A repeat registration for its existing owner preserves the cursor.
            $registered = DB::transaction(function () use ($devices, $owned, $hash, $token, $previous, $agent, $admin, $nativeHash) {
                $nativeReady = NativeChatPush::ready();
                $native = $nativeHash ? (clone $devices)->where('native_key_hash', $nativeHash)->lockForUpdate()->first() : null;
                $existing = (clone $devices)->where('token_hash', $hash)->lockForUpdate()->first();
                if ($native) {
                    // The renewal key cannot move to another recipient or claim another binding.
                    if ((string) $native->agent_id !== (string) $agent
                        || (string) $native->admin_id !== (string) $admin
                        || ($existing && $existing->id !== $native->id)) return false;
                    (clone $devices)->where('id', $native->id)->update([
                        'token' => encrypt($token), 'token_hash' => $hash, 'native_token_invalid_at' => null,
                    ]);
                    return true;
                }
                if ($previous && $previous !== $hash) {
                    (clone $owned)->where('token_hash', $previous)->delete();
                }
                if ($existing && (string) $existing->agent_id === (string) $agent
                    && (string) $existing->admin_id === (string) $admin) {
                    if ($nativeHash) (clone $devices)->where('id', $existing->id)->update(['native_key_hash' => $nativeHash, 'native_token_invalid_at' => null]);
                    return true;
                }
                $values = [
                    'token' => encrypt($token),
                    'agent_id' => $agent, 'admin_id' => $admin,
                    'last_message_id' => DB::table('agent_chat_messages')->max('id') ?? 0,
                ];
                // Rebinding the FCM token to another account revokes the old capability.
                if ($nativeReady) $values += ['native_key_hash' => $nativeHash, 'native_token_invalid_at' => null];
                if ($existing) {
                    (clone $devices)->where('id', $existing->id)->update($values);
                } else {
                    (clone $devices)->insert(['token_hash' => $hash] + $values);
                }
                return true;
            }, 3);
            if (!$registered) return response()->json(['message' => 'Device already bound. Sign in again.'], 409);
        } catch (QueryException $exception) {
            // Do not publish SQL or token material in logs or responses.
            Log::error('Agent chat device registration failed.', [
                'sqlstate' => $exception->errorInfo[0] ?? $exception->getCode(),
                'driver_code' => $exception->errorInfo[1] ?? null,
            ]);
            return response()->json(['message' => 'Could not register chat notifications. Please retry shortly.'], 503);
        } catch (\Throwable $exception) {
            // Keep a transport/storage fault from surfacing as a bare HTTP 500
            // on the notification toggle while avoiding secret-bearing logs.
            Log::error('Agent chat device registration failed unexpectedly.', [
                'exception' => get_class($exception),
            ]);
            return response()->json(['message' => 'Could not register chat notifications. Please retry shortly.'], 503);
        }
        $session?->put($key, $hash);
        return response()->noContent();
    }
}

