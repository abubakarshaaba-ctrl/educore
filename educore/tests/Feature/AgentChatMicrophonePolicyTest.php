<?php

namespace Tests\Feature;

use App\Http\Middleware\SecurityHeaders;
use Illuminate\Http\Request;
use Illuminate\Routing\Route;
use Symfony\Component\HttpFoundation\Response;
use Tests\TestCase;

class AgentChatMicrophonePolicyTest extends TestCase
{
    public function test_only_chat_documents_allow_the_microphone(): void
    {
        foreach ([
            'agent.portal.chat.show' => 'microphone=(self)',
            'super.agents.chat.show' => 'microphone=(self)',
            'agent.portal.messages' => 'microphone=()',
            'staff-attendance.qr' => 'camera=*, microphone=()',
        ] as $name => $expected) {
            $request = Request::create('https://example.test/page');
            $route = (new Route('GET', '/page', fn () => null))->name($name);
            $request->setRouteResolver(fn () => $route);
            $response = (new SecurityHeaders())->handle($request, fn () => new Response());
            $this->assertSame($expected, $response->headers->get('Permissions-Policy'));
        }
    }
}
