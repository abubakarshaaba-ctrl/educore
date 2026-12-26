<?php

namespace App\Http\Middleware;

use Closure;
use Illuminate\Http\Request;
use Symfony\Component\HttpFoundation\Response;

class SecurityHeaders
{
    public function handle(Request $request, Closure $next): Response
    {
        $response = $next($request);

        $response->headers->set('X-Content-Type-Options', 'nosniff');
        $response->headers->set('X-Frame-Options', 'SAMEORIGIN');
        $response->headers->set('X-XSS-Protection', '1; mode=block');
        $response->headers->set('Referrer-Policy', $request->routeIs('agent.portal.password.reset', 'agent.portal.password.reset.submit')
            ? 'no-referrer' : 'strict-origin-when-cross-origin');
        $needsCamera = $request->routeIs('staff-attendance.my', 'staff-attendance.qr');
        $voiceChat = $request->routeIs('agent.portal.chat.show', 'super.agents.chat.show');
        $microphone = $voiceChat ? 'microphone=(self)' : 'microphone=()';
        $response->headers->set('Permissions-Policy', ($needsCamera ? 'camera=*, ' : '').$microphone);
        $response->headers->set('Feature-Policy',
            ($needsCamera ? "camera 'self'" : "camera 'none'").'; '.($voiceChat ? "microphone 'self'" : "microphone 'none'")
        );

        // Only send HSTS over HTTPS so we don't break local dev
        if ($request->secure()) {
            $response->headers->set(
                'Strict-Transport-Security',
                'max-age=31536000; includeSubDomains'
            );
        }

        // Never let any proxy (Cloudflare, LiteSpeed) cache Laravel-generated responses.
        // Caching strips Set-Cookie headers → browser never gets session/CSRF cookie → 419.
        // Static assets bypass this middleware entirely (served directly by web server).
        $response->headers->set('Cache-Control', 'no-store, no-cache, must-revalidate, max-age=0, private');
        $response->headers->set('Pragma', 'no-cache');
        $response->headers->set('X-Accel-Buffering', 'no');

        return $response;
    }
}
