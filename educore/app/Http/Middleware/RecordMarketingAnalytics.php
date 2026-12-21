<?php

namespace App\Http\Middleware;

use App\Services\MarketingAnalytics;
use Closure;
use Illuminate\Http\Request;
use Symfony\Component\HttpFoundation\Response;

final class RecordMarketingAnalytics
{
    public function handle(Request $request, Closure $next): Response
    {
        $response = $next($request);

        if (!$request->isMethod('GET')) {
            return $response;
        }

        $analytics = app(MarketingAnalytics::class);
        if ($request->routeIs('app.download')) {
            // Ignore subsequent byte-range chunks and unsuccessful downloads.
            if (in_array($response->getStatusCode(), [200, 206], true)
                && str_contains((string) $response->headers->get('Content-Type'), 'application/vnd.android.package-archive')
                && (!$request->headers->has('Range') || preg_match('/^bytes=0-\d*$/D', $request->headers->get('Range')))) {
                $analytics->action($request, 'apk_request');
            }
        } elseif ($request->routeIs('marketing.whatsapp')) {
            if ($response->isRedirection()) {
                $analytics->action($request, 'whatsapp_click');
            }
        } elseif ($response->getStatusCode() === 200
            && str_contains((string) $response->headers->get('Content-Type'), 'text/html')) {
            $analytics->page($request);
        }

        return $response;
    }
}
