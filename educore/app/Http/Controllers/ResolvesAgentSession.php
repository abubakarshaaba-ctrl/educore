<?php

namespace App\Http\Controllers;

use App\Models\PlatformAgent;
use Illuminate\Http\Exceptions\HttpResponseException;
use Illuminate\Support\Facades\Session;

trait ResolvesAgentSession
{
    private function agent(): PlatformAgent
    {
        $id = Session::get('agent_id');
        if (!$id) {
            throw new HttpResponseException(redirect()->route('agent.portal.login'));
        }

        $agent = PlatformAgent::find($id);
        if (!$agent || !$agent->is_active) {
            Session::forget('agent_id');
            throw new HttpResponseException(redirect()->route('agent.portal.login'));
        }

        $version = hash('sha256', (string) $agent->password);
        if (!hash_equals($version, (string) Session::get('agent_password_version'))) {
            Session::forget(['agent_id', 'agent_password_version']);
            throw new HttpResponseException(redirect()->route('agent.portal.login'));
        }

        return $agent;
    }
}
