<?php

namespace App\Services;

use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Log;
use Illuminate\Support\Facades\Schema;

final class MarketingAnalytics
{
    public const TABLE = 'marketing_analytics_daily';
    private const SESSION = 'marketing_analytics.visit';

    public const CHANNELS = [
        'direct' => 'Direct / unknown',
        'google' => 'Google',
        'bing' => 'Bing',
        'other_search' => 'Other search',
        'chatgpt' => 'ChatGPT',
        'gemini' => 'Gemini',
        'perplexity' => 'Perplexity',
        'copilot' => 'Microsoft Copilot',
        'facebook' => 'Facebook',
        'instagram' => 'Instagram',
        'linkedin' => 'LinkedIn',
        'whatsapp' => 'WhatsApp',
        'other_social' => 'Other social',
        'paid_search' => 'Paid search',
        'paid_social' => 'Paid social',
        'paid_other' => 'Other paid campaign',
        'referral_link' => 'Referral link (unverified)',
        'other_referral' => 'Other referral',
    ];

    public const METRICS = [
        'visit', 'page_view', 'school_form', 'agent_form', 'school_registered',
        'agent_applied', 'school_converted_visit', 'agent_converted_visit',
        'apk_request', 'whatsapp_click',
    ];

    public static function eligible(Request $request): bool
    {
        if (!config('marketing-analytics.enabled')
            || !in_array(strtolower($request->getHost()), config('marketing-analytics.hosts', []), true)
            || $request->header('DNT') === '1' || $request->header('Sec-GPC') === '1') {
            return false;
        }

        if ($request->isMethod('HEAD') || str_contains(strtolower(
            $request->header('Purpose', '').' '.$request->header('Sec-Purpose', '').' '.$request->header('X-Purpose', '')
        ), 'prefetch') || str_contains(strtolower($request->header('Sec-Purpose', '')), 'prerender')) {
            return false;
        }

        $agent = $request->userAgent() ?? '';
        return $agent !== '' && !preg_match(
            '/bot|crawler|spider|slurp|headless|preview|facebookexternalhit|curl|wget|python-requests|uptime|googleother|bingpreview|lighthouse/i',
            $agent
        );
    }

    /**
     * Classify only fixed channels. Never persist the original URL, referrer,
     * campaign code, user agent, IP, account identifier or form fields.
     */
    public static function channel(Request $request): string
    {
        $source = $request->query('utm_source');
        $source = is_string($source) ? strtolower(trim($source)) : '';
        $medium = $request->query('utm_medium');
        $medium = is_string($medium) ? strtolower(trim($medium)) : '';
        $tagged = match ($source) {
            'google', 'google.com' => 'google',
            'bing', 'microsoft', 'bing.com' => 'bing',
            'chatgpt', 'chatgpt.com', 'openai' => 'chatgpt',
            'gemini', 'gemini.google.com' => 'gemini',
            'perplexity', 'perplexity.ai' => 'perplexity',
            'copilot', 'copilot.microsoft.com' => 'copilot',
            'facebook', 'fb', 'facebook.com', 'meta' => 'facebook',
            'instagram', 'ig', 'instagram.com' => 'instagram',
            'linkedin', 'linkedin.com' => 'linkedin',
            'whatsapp', 'wa', 'whatsapp.com' => 'whatsapp',
            'twitter', 'x', 'tiktok' => 'other_social',
            default => null,
        };

        if (in_array($medium, ['cpc', 'ppc', 'paid', 'paid_search', 'paid_social', 'paid-social', 'paidsearch', 'paidsocial', 'cpm'], true)) {
            return match (true) {
                in_array($medium, ['paid_social', 'paid-social', 'paidsocial'], true),
                    in_array($tagged, ['facebook', 'instagram', 'linkedin', 'other_social', 'whatsapp'], true) => 'paid_social',
                in_array($medium, ['paid_search', 'paidsearch'], true),
                    in_array($tagged, ['google', 'bing'], true) => 'paid_search',
                default => 'paid_other',
            };
        }
        if ($tagged !== null) {
            return $tagged;
        }
        $ref = $request->query('ref');
        if (is_string($ref) && preg_match('/^[a-z0-9]{1,20}$/iD', $ref)) {
            return 'referral_link';
        }

        $host = strtolower((string) parse_url($request->headers->get('referer', ''), PHP_URL_HOST));
        $domain = fn (string $root): bool => $host === $root || str_ends_with($host, '.'.$root);

        return match (true) {
            $host === '', $domain('educoreng.online') => 'direct',
            $domain('gemini.google.com') => 'gemini',
            $domain('chatgpt.com'), $domain('chat.openai.com') => 'chatgpt',
            $domain('perplexity.ai') => 'perplexity',
            $domain('copilot.microsoft.com') => 'copilot',
            $domain('google.com'), $domain('google.com.ng'), $domain('google.co.uk') => 'google',
            $domain('bing.com') => 'bing',
            $domain('duckduckgo.com'), $domain('yahoo.com'), $domain('brave.com') => 'other_search',
            $domain('facebook.com'), $domain('fb.com'), $domain('fb.me') => 'facebook',
            $domain('instagram.com') => 'instagram',
            $domain('linkedin.com'), $domain('lnkd.in') => 'linkedin',
            $domain('whatsapp.com'), $domain('wa.me') => 'whatsapp',
            $domain('x.com'), $domain('twitter.com'), $domain('t.co'), $domain('tiktok.com') => 'other_social',
            default => 'other_referral',
        };
    }

    public function page(Request $request): void
    {
        // Called only for successful, allowlisted public HTML routes.
        $path = '/'.trim($request->path(), '/');
        if (!preg_match('~^/(?:[a-z0-9-]+(?:/[a-z0-9-]+)?)?$~D', $path) || strlen($path) > 120) {
            return;
        }

        $this->safely($request, function (string $day) use ($request, $path) {
            $visit = $this->visit($request, $day);
            $channel = $visit['channel'] ?? self::channel($request);
            DB::transaction(function () use ($visit, $channel, $day, $path) {
                if ($visit === null) {
                    $this->increment($day, $channel, 'visit');
                }
                $this->increment($day, $channel, 'page_view', $path);
                if ($path === '/get-started') {
                    $this->increment($day, $channel, 'school_form');
                } elseif ($path === '/agent/register') {
                    $this->increment($day, $channel, 'agent_form');
                }
            });

            if ($visit === null && $request->hasSession()) {
                $request->session()->put(self::SESSION, ['day' => $day, 'channel' => $channel]);
            }
        });
    }

    public function action(Request $request, string $event): void
    {
        if (!in_array($event, ['apk_request', 'whatsapp_click'], true)) {
            return;
        }
        $this->safely($request, function (string $day) use ($request, $event) {
            $channel = $this->visit($request, $day)['channel'] ?? self::channel($request);
            $this->increment($day, $channel, $event);
        });
    }

    public function registration(Request $request, string $event): void
    {
        // Direct controller instrumentation after durable creation; excludes
        // admin-created schools/agents and mobile API registrations.
        $routes = ['school_registered' => 'school.register.post', 'agent_applied' => 'agent.register.post'];
        if (!isset($routes[$event]) || !$request->isMethod('POST') || !$request->routeIs($routes[$event])) {
            return;
        }
        $this->safely($request, function (string $day) use ($request, $event) {
            $visit = $this->visit($request, $day);
            $channel = $visit['channel'] ?? self::channel($request);
            $converted = $event === 'school_registered' ? 'school_converted_visit' : 'agent_converted_visit';
            $newConversion = $visit !== null && empty($visit[$converted]);

            DB::transaction(function () use ($day, $channel, $event, $newConversion, $converted) {
                $this->increment($day, $channel, $event);
                if ($newConversion) {
                    $this->increment($day, $channel, $converted);
                }
            });

            if ($newConversion) {
                $visit[$converted] = true;
                $request->session()->put(self::SESSION, $visit);
            }
        });
    }

    private function visit(Request $request, string $day): ?array
    {
        $visit = $request->hasSession() ? $request->session()->get(self::SESSION) : null;
        return is_array($visit) && ($visit['day'] ?? null) === $day
            && isset(self::CHANNELS[$visit['channel'] ?? '']) ? $visit : null;
    }

    private function increment(string $day, string $channel, string $event, string $path = ''): void
    {
        $bucket = compact('day', 'channel', 'event', 'path');
        // Unique bucket + atomic increment, safe on both MySQL and SQLite.
        DB::table(self::TABLE)->insertOrIgnore($bucket + ['hits' => 0]);
        DB::table(self::TABLE)->where($bucket)->increment('hits');
    }

    private function safely(Request $request, callable $work): void
    {
        try {
            if (!self::eligible($request)) {
                return;
            }
            if (!Schema::hasTable(self::TABLE)) {
                return; // A deployment may serve requests before migrations finish.
            }
            $work(now('Africa/Lagos')->toDateString());
        } catch (\Throwable $error) {
            // Analytics must never fail a page, APK response or registration.
            // Do not log exception messages (which may contain request data).
            Log::warning('Marketing analytics counter unavailable', ['type' => get_class($error)]);
        }
    }
}
