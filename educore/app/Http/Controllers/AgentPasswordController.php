<?php

namespace App\Http\Controllers;

use App\Models\PlatformAgent;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Hash;
use Illuminate\Support\Facades\Password;
use Throwable;

final class AgentPasswordController extends Controller
{
    public function requestLink()
    {
        if (request()->wantsJson()) return response()->json(['csrf' => csrf_token()])->header('Cache-Control', 'no-store');
        return view('agent.recovery');
    }

    public function emailLink(Request $request)
    {
        $data = $request->validate(['email' => ['required', 'email', 'max:255']]);

        try {
            Password::broker('agents')->sendResetLink($data + ['is_active' => true]);
        } catch (Throwable $exception) {
            report($exception);
        }

        $message = 'If an active agent account matches that email, a reset link will be sent.';
        if ($request->wantsJson()) return response()->json(['message' => $message])->header('Cache-Control', 'no-store');
        return back()->with('status', $message);
    }

    public function showReset(Request $request, string $token)
    {
        $email = $request->query('email');

        return response()->view('agent.recovery', ['resetToken' => $token, 'email' => is_string($email) ? $email : '']);
    }

    public function reset(Request $request)
    {
        $data = $request->validate([
            'email' => ['required', 'email', 'max:255'],
            'token' => ['required', 'string'],
            'password' => ['required', 'string', 'min:8', 'confirmed'],
        ]);

        $status = DB::transaction(function () use ($data) {
            $agent = PlatformAgent::where('email', $data['email'])->where('is_active', true)->lockForUpdate()->first();
            if (!$agent) {
                return Password::INVALID_TOKEN;
            }

            return Password::broker('agents')->reset($data + ['is_active' => true], function (PlatformAgent $agent, string $password) {
                $agent->update(['password' => Hash::make($password)]);
            });
        });

        if ($status !== Password::PASSWORD_RESET) {
            return back()->withErrors(['email' => 'This reset link is invalid or has expired. Request a new link to continue.'])->withInput($request->only('email'));
        }

        $request->session()->forget(['agent_id', 'agent_password_version']);
        $request->session()->regenerate(true);

        return redirect()->route('agent.portal.login')->with('success', 'Password updated. Sign in with your new password.');
    }
}


