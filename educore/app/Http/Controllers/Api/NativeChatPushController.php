<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Services\AgentChat\NativeChatPush;
use Illuminate\Http\Request;
use Illuminate\Database\QueryException;

class NativeChatPushController extends Controller
{
    public function acknowledge(Request $request, NativeChatPush $push)
    {
        $data = $request->validate(['ticket' => ['required', 'string', 'max:4096']]);
        return $push->acknowledge($data['ticket']) ? response()->noContent() : response()->json(['message' => 'Receipt unavailable.'], 404);
    }

    public function rotate(Request $request, NativeChatPush $push)
    {
        $data = $request->validate([
            'key' => ['required', 'string', 'regex:/^[a-f0-9]{64}$/'],
            'token' => ['required', 'string', 'max:4096'],
        ]);
        try {
            $result = $push->rotate($data['key'], $data['token']);
        } catch (QueryException $error) {
            // A simultaneous token claim must not leak token/SQL material.
            return response()->json(['message' => 'Token renewal temporarily unavailable.'], 503);
        }
        return match ($result) {
            'ok' => response()->noContent(),
            'conflict' => response()->json(['message' => 'Token already registered.'], 409),
            default => response()->json(['message' => 'Binding unavailable.'], 404),
        };
    }
}
