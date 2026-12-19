<?php

namespace App\Http\Controllers;

use App\Models\PlatformAgent;
use Illuminate\Http\Exceptions\HttpResponseException;
use Illuminate\Support\Facades\Session;

trait ResolvesAgentSession
{
    private function requireAgentLogin(): never
    {
        $response = request()->wantsJson()
            ? response()->json(['message' => 'Sign in to your agent account.'], 401)
            : redirect()->route('agent.portal.login');
        throw new HttpResponseException($response);
    }

    private function agent(): PlatformAgent
    {
        $id = Session::get('agent_id');
        if (!$id) {
            $this->requireAgentLogin();
        }

        $agent = PlatformAgent::find($id);
        if (!$agent || !$agent->is_active) {
            Session::forget('agent_id');
            $this->requireAgentLogin();
        }

        $version = hash('sha256', (string) $agent->password);
        if (!hash_equals($version, (string) Session::get('agent_password_version'))) {
            Session::forget(['agent_id', 'agent_password_version']);
            $this->requireAgentLogin();
        }

        return $agent;
    }
}
