<?php

namespace Tests\Feature;

use App\Http\Controllers\WebsiteAnalyticsController;
use App\Http\Middleware\RecordMarketingAnalytics;
use App\Services\MarketingAnalytics;
use Illuminate\Http\Request;
use Illuminate\Routing\Route;
use Illuminate\Session\ArraySessionHandler;
use Illuminate\Session\Store;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Schema;
use Symfony\Component\HttpFoundation\Response;
use Symfony\Component\HttpKernel\Exception\HttpException;
use Tests\TestCase;

final class MarketingAnalyticsTest extends TestCase
{
    private Store $browser;
    private MarketingAnalytics $analytics;
    private object $migration;

    protected function setUp(): void
    {
        parent::setUp();
        config(['marketing-analytics.enabled' => true]);
        $this->migration = require database_path('migrations/2026_12_21_100000_create_marketing_analytics_daily_table.php');
        if (!Schema::hasTable(MarketingAnalytics::TABLE)) {
            $this->migration->up();
        }
        $this->browser = new Store('browser', new ArraySessionHandler(120));
        $this->browser->start();
        $this->analytics = app(MarketingAnalytics::class);
        $this->travelTo(\Carbon\Carbon::parse('2026-12-21 14:00:00', 'Africa/Lagos'));
    }

    protected function tearDown(): void
    {
        $this->travelBack();
        if (Schema::hasTable(MarketingAnalytics::TABLE)) {
            $this->migration->down();
        }
        parent::tearDown();
    }

    private function browserRequest(string $url, string $method = 'GET', ?string $routeName = null, array $headers = []): Request
    {
        $request = Request::create($url, $method, [], [], [], [
            'HTTP_USER_AGENT' => 'Mozilla/5.0 Website Analytics Test',
            ...$headers,
        ]);
        $request->setLaravelSession($this->browser);
        if ($routeName) {
            $route = (new Route([$method], $request->path(), fn () => null))->name($routeName);
            $request->setRouteResolver(fn () => $route);
        }
        return $request;
    }

    private function hits(string $event, ?string $channel = null, ?string $path = null): int
    {
        $query = DB::table(MarketingAnalytics::TABLE)->where('event', $event);
        if ($channel !== null) {
            $query->where('channel', $channel);
        }
        if ($path !== null) {
            $query->where('path', $path);
        }
        return (int) $query->sum('hits');
    }

    public function test_public_page_views_and_visit_are_counted_without_raw_tracking_parameters(): void
    {
        $this->analytics->page($this->browserRequest('https://educoreng.online/?utm_source=google&utm_medium=organic&private=student@example.com'));
        $this->analytics->page($this->browserRequest('https://educoreng.online/staff-attendance-management', headers: [
            'HTTP_REFERER' => 'https://educoreng.online/?ref=private',
        ]));
        $this->analytics->page($this->browserRequest('https://educoreng.online/get-started'));
        $this->assertSame(1, $this->hits('visit', 'google'));
        $this->assertSame(3, $this->hits('page_view', 'google'));
        $this->assertSame(1, $this->hits('page_view', 'google', '/'));
        $this->assertSame(1, $this->hits('school_form'));
        $this->assertSame(0, $this->hits('agent_form'));

        $dump = DB::table(MarketingAnalytics::TABLE)->get()->toJson();
        $this->assertStringNotContainsString('student@example.com', $dump);
        $this->assertStringNotContainsString('utm_', $dump);
        $this->assertStringNotContainsString('private', $dump);
        $this->assertStringNotContainsString('Mozilla', $dump);
    }

    public function test_registration_counts_and_same_day_conversions_are_distinct(): void
    {
        $this->analytics->page($this->browserRequest('https://educoreng.online/?utm_source=facebook&utm_medium=paid_social'));
        $school = $this->browserRequest('https://educoreng.online/get-started', 'POST', 'school.register.post');
        $agent = $this->browserRequest('https://educoreng.online/agent/register', 'POST', 'agent.register.post');
        // Hooks are invoked once per durable account/application creation.
        $this->analytics->registration($school, 'school_registered');
        $this->analytics->registration($school, 'school_registered');
        $this->analytics->registration($agent, 'agent_applied');
        $this->analytics->registration($agent, 'agent_applied');
        $this->assertSame(2, $this->hits('school_registered', 'paid_social'));
        $this->assertSame(2, $this->hits('agent_applied', 'paid_social'));
        $this->assertSame(1, $this->hits('school_converted_visit', 'paid_social'));
        $this->assertSame(1, $this->hits('agent_converted_visit', 'paid_social'));
        $this->analytics->registration($this->browserRequest('https://educoreng.online/api/register', 'POST', 'api.register'), 'agent_applied');
        $this->assertSame(2, $this->hits('agent_applied'));
        $this->travel(1)->day();
        $this->analytics->registration($school, 'school_registered');
        $this->assertSame(3, $this->hits('school_registered'));
        $this->assertSame(1, $this->hits('school_converted_visit'));
        $this->analytics->page($this->browserRequest('https://educoreng.online/?utm_source=bing'));
        $this->analytics->registration($school, 'school_registered');
        $this->assertSame(2, $this->hits('visit'));
        $this->assertSame(1, $this->hits('school_converted_visit', 'bing'));
    }

    public function test_sources_are_strict_categories_and_never_arbitrary_labels(): void
    {
        $sources = [
            ['https://google.com/search?q=school', 'google'],
            ['https://www.bing.com/search?q=school', 'bing'],
            ['https://gemini.google.com/app', 'gemini'],
            ['https://chatgpt.com/c/private', 'chatgpt'],
            ['https://www.perplexity.ai/search/private', 'perplexity'],
            ['https://copilot.microsoft.com/', 'copilot'],
            ['https://l.facebook.com/l.php?private=1', 'facebook'],
            ['https://educoreng.online/blog', 'direct'],
            ['https://notgoogle.com/search', 'other_referral'],
            ['https://google.com.evil.test/', 'other_referral'],
        ];
        foreach ($sources as [$referrer, $expected]) {
            $request = $this->browserRequest('https://educoreng.online/', headers: ['HTTP_REFERER' => $referrer]);
            $this->assertSame($expected, MarketingAnalytics::channel($request));
        }
        $this->assertSame('whatsapp', MarketingAnalytics::channel($this->browserRequest('https://educoreng.online/?utm_source=whatsapp')));
        $this->assertSame('direct', MarketingAnalytics::channel($this->browserRequest('https://educoreng.online/?utm_source=random-person@example.com')));
        $this->assertSame('referral_link', MarketingAnalytics::channel($this->browserRequest('https://educoreng.online/?ref=ABC123')));
    }

    public function test_opt_out_bots_prefetch_head_and_non_primary_hosts_are_excluded(): void
    {
        $url = 'https://educoreng.online/';
        foreach ([
            ['HTTP_DNT' => '1'], ['HTTP_SEC_GPC' => '1'], ['HTTP_USER_AGENT' => 'Googlebot'],
            ['HTTP_USER_AGENT' => 'OAI-SearchBot'], ['HTTP_SEC_PURPOSE' => 'prefetch;prerender'],
            ['HTTP_USER_AGENT' => ''], ['HTTP_PURPOSE' => 'prefetch'],
        ] as $headers) {
            $this->analytics->page($this->browserRequest($url, headers: $headers));
        }
        $this->analytics->page($this->browserRequest($url, 'HEAD'));
        $this->analytics->page($this->browserRequest('https://myschool.educoreng.online/'));
        $this->assertSame(0, $this->hits('visit'));
        config(['marketing-analytics.enabled' => false]);
        $this->analytics->page($this->browserRequest($url));
        $this->assertSame(0, $this->hits('page_view'));
    }

    public function test_midnight_uses_lagos_day_and_actions_do_not_count_as_page_views(): void
    {
        $this->travelTo(\Carbon\Carbon::parse('2026-12-21 23:58:00', 'Africa/Lagos'));
        $this->analytics->page($this->browserRequest('https://educoreng.online/?utm_source=chatgpt'));
        $middleware = app(RecordMarketingAnalytics::class);
        $download = $this->browserRequest('https://educoreng.online/download/app', 'GET', 'app.download');
        $middleware->handle($download, fn () => new Response('', 200, ['Content-Type' => 'application/vnd.android.package-archive']));
        $middleware->handle($this->browserRequest('https://educoreng.online/download/app', 'GET', 'app.download', ['HTTP_RANGE' => 'bytes=100-200']),
            fn () => new Response('', 206, ['Content-Type' => 'application/vnd.android.package-archive']));
        $middleware->handle($download, fn () => new Response('', 404, ['Content-Type' => 'text/html']));
        $whatsapp = $this->browserRequest('https://educoreng.online/contact/whatsapp', 'GET', 'marketing.whatsapp');
        $middleware->handle($whatsapp, fn () => new Response('', 302, ['Location' => 'https://wa.me/2347065595768']));
        $this->assertSame(1, $this->hits('apk_request', 'chatgpt'));
        $this->assertSame(1, $this->hits('whatsapp_click', 'chatgpt'));
        $this->assertSame(1, $this->hits('page_view'));
        $this->travel(4)->minutes();
        $this->analytics->page($this->browserRequest('https://educoreng.online/'));
        $this->assertSame(['2026-12-21', '2026-12-22'], DB::table(MarketingAnalytics::TABLE)->where('event', 'visit')->orderBy('day')->pluck('day')->all());
    }

    public function test_allowlist_gate_and_fail_open_before_migration(): void
    {
        $routes = app('router')->getRoutes();
        foreach (['/', '/staff-attendance-management', '/blog/school-attendance-register-nigeria', '/get-started', '/agent/register', '/download/app', '/contact/whatsapp'] as $path) {
            $route = $routes->match(Request::create('https://educoreng.online'.$path));
            $this->assertContains(RecordMarketingAnalytics::class, $route->gatherMiddleware(), $path);
        }
        $admin = $routes->getByName('super.website-analytics');
        $this->assertContains('auth', $admin->gatherMiddleware());
        $this->assertContains('super.admin', $admin->gatherMiddleware());
        $this->assertNotContains(RecordMarketingAnalytics::class, $admin->gatherMiddleware());
        $this->assertNotContains(RecordMarketingAnalytics::class, $routes->getByName('login')->gatherMiddleware());

        $this->migration->down();
        $request = $this->browserRequest('https://educoreng.online/', 'GET', 'home');
        $response = app(RecordMarketingAnalytics::class)->handle($request, fn () => new Response('OK', 200, ['Content-Type' => 'text/html']));
        $this->assertSame('OK', $response->getContent());
        $this->assertFalse(Schema::hasTable(MarketingAnalytics::TABLE));
    }

    public function test_website_report_data_and_access_are_restricted(): void
    {
        $this->analytics->page($this->browserRequest('https://educoreng.online/?utm_source=bing'));
        $this->analytics->registration($this->browserRequest('https://educoreng.online/get-started', 'POST', 'school.register.post'), 'school_registered');
        $request = Request::create('/super/website-analytics?period=7');
        $request->setUserResolver(fn () => (object) ['is_super_admin' => true]);
        $data = app(WebsiteAnalyticsController::class)->index($request)->getData();
        $this->assertTrue($data['available']);
        $this->assertSame(1, $data['metrics']['visit']);
        $this->assertSame(1, $data['metrics']['school_converted_visit']);
        $this->assertSame('2026-12-21', (string) $data['firstRecorded']);
        $this->assertSame('2026-12-15', $data['start']->toDateString());
        $this->assertSame('2026-12-14', $data['previousEnd']->toDateString());

        $request->setUserResolver(fn () => (object) ['is_super_admin' => false]);
        try {
            app(WebsiteAnalyticsController::class)->index($request);
            $this->fail('Tenant users must not see platform website analytics.');
        } catch (HttpException $exception) {
            $this->assertSame(403, $exception->getStatusCode());
        }
    }
}
