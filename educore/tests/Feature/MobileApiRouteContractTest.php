<?php

namespace Tests\Feature;

use Illuminate\Support\Facades\Route;
use Tests\TestCase;

class MobileApiRouteContractTest extends TestCase
{
    public function test_active_native_mobile_routes_are_registered(): void
    {
        $registered = collect(Route::getRoutes())->flatMap(function ($route) {
            return collect($route->methods())->map(fn (string $method): string => $method.' '.$route->uri());
        })->all();

        $expected = [
            'GET api/v1/bootstrap',
            'GET api/v1/dashboard',
            'GET api/v1/operations/{module}',
            'GET api/v1/academic-cycle',
            'GET api/v1/subjects',
            'GET api/v1/curriculum',
            'GET api/v1/skills',
            'GET api/v1/skills/sheet',
            'PUT api/v1/skills/sheet',
            'GET api/v1/gradebook',
            'GET api/v1/reports',
            'GET api/v1/portal-accounts',
            'GET api/v1/school-settings',
            'GET api/v1/risk',
            'GET api/v1/library/options',
            'GET api/v1/inventory',
            'GET api/v1/hostels',
            'GET api/v1/parallel-curriculum/results',
            'GET api/v1/parallel-curriculum/results/broadsheet',
            'GET api/v1/parallel-curriculum/results/broadsheet/pdf',
            'GET api/v1/parallel-curriculum/results/classes/{class}/students/{student}',
            'GET api/v1/parallel-curriculum/results/classes/{class}/students/{student}/cumulative',
            'GET api/v1/parallel-curriculum/results/classes/{class}/students/{student}/cumulative/pdf',
            'GET api/v1/parallel-curriculum/skills',
            'PUT api/v1/parallel-curriculum/skills',
            'GET api/v1/parallel-curriculum/operations',
            'POST api/v1/parallel-curriculum/operations/working-days',
            'POST api/v1/parallel-curriculum/operations/staff-attendance/clock-in',
            'POST api/v1/parallel-curriculum/operations/staff-attendance/clock-out',
            'POST api/v1/parallel-curriculum/results/publish',
            'POST api/v1/parallel-curriculum/results/unpublish',
            'GET api/v1/parallel-curriculum/lifecycle',
            'POST api/v1/parallel-curriculum/lifecycle/programmes',
            'PUT api/v1/parallel-curriculum/lifecycle/programmes/{curriculum}',
            'POST api/v1/parallel-curriculum/lifecycle/classes',
            'PUT api/v1/parallel-curriculum/lifecycle/classes/{class}',
            'POST api/v1/parallel-curriculum/lifecycle/subjects',
            'PUT api/v1/parallel-curriculum/lifecycle/subjects/{subject}',
            'POST api/v1/parallel-curriculum/lifecycle/class-subjects',
            'DELETE api/v1/parallel-curriculum/lifecycle/class-subjects/{assignment}',
            'POST api/v1/parallel-curriculum/lifecycle/programme-grades',
            'DELETE api/v1/parallel-curriculum/lifecycle/programme-grades/{grade}',
            'GET api/v1/parallel-curriculum/lifecycle/students',
            'POST api/v1/parallel-curriculum/lifecycle/assignments',
            'DELETE api/v1/parallel-curriculum/lifecycle/assignments/{enrolment}',
            'GET api/v1/parallel-curriculum/lifecycle/promotion-preview',
            'POST api/v1/parallel-curriculum/lifecycle/promotions/execute',
            'POST api/v1/parallel-curriculum/lifecycle/transfers',
            'POST api/v1/parallel-curriculum/lifecycle/arms',
            'PUT api/v1/parallel-curriculum/lifecycle/arms/{arm}',
            'DELETE api/v1/parallel-curriculum/lifecycle/arms/{arm}',
            'POST api/v1/parallel-curriculum/lifecycle/grades',
            'DELETE api/v1/parallel-curriculum/lifecycle/grades/{grade}',
            'POST api/v1/parallel-curriculum/lifecycle/arm-teachers',
            'POST api/v1/parallel-curriculum/lifecycle/arm-teaching-mode',
            'POST api/v1/parallel-curriculum/lifecycle/promotion-rules',
            'GET api/v1/scores/cumulative-broadsheet',
            'GET api/v1/scores/cumulative-broadsheet/pdf',
            'GET api/v1/advanced-admin',
            'POST api/v1/advanced-admin/migrations',
            'POST api/v1/advanced-admin/migrations/{migration}/ingest',
            'POST api/v1/advanced-admin/migrations/{migration}/verify',
            'POST api/v1/advanced-admin/migrations/{migration}/blueprint',
            'POST api/v1/advanced-admin/migration-requests/{migrationRequest}/approve',
            'POST api/v1/advanced-admin/migration-requests/{migrationRequest}/reject',
            'POST api/v1/advanced-admin/backup',
            'GET api/v1/transfers',
            'GET api/v1/admin/staff-attendance',
            'GET api/v1/admin/staff-attendance/report',
            'POST api/v1/admin/staff-attendance/manual',
            'GET api/v1/admin/staff-attendance/offline',
            'POST api/v1/admin/staff-attendance/offline/{record}',
            'GET api/v1/admin/staff-attendance/proxy-reviews',
            'POST api/v1/admin/staff-attendance/proxy-reviews/{record}',
            'GET api/v1/admin/staff-attendance/qr',
            'POST api/v1/admin/staff-attendance/reset-qr',
            'PUT api/v1/admin/staff-attendance/settings',
            'GET api/v1/staff-attendance',
            'POST api/v1/staff-attendance/clock-in',
            'POST api/v1/staff-attendance/clock-out',
            'POST api/v1/push/register',
            'POST api/v1/push/unregister',
            'GET api/v1/messages',
            'POST api/v1/messages',
            'GET api/v1/messages/{thread}',
            'POST api/v1/messages/{thread}/reply',
            'GET api/v1/notifications',
            'GET api/v1/calendar/events',
            'POST api/v1/calendar/events',
            'GET api/v1/platform/broadcasts',
            'POST api/v1/platform/broadcasts',
            'POST api/v1/platform/broadcasts/{broadcast}/expire',
        ];

        foreach ($expected as $signature) {
            $this->assertContains($signature, $registered, "Missing native API route: {$signature}");
        }
    }

    public function test_native_client_covers_every_registered_v1_route(): void
    {
        $android = getenv('EDUCORE_ANDROID_SOURCE') ?: dirname(base_path()).'/mobile-native';
        $apiDirectory = $android.'/core/network/src/main/java/online/educoreng/educore/core/network';

        $this->assertDirectoryExists($apiDirectory);

        $native = collect(glob($apiDirectory.'/*Api.kt') ?: [])
            ->flatMap(function (string $apiFile) {
                $source = file_get_contents($apiFile);
                preg_match_all(
                    '/@(GET|POST|PUT|PATCH|DELETE)\("([^"]+)"\)/',
                    $source,
                    $matches,
                    PREG_SET_ORDER
                );

                return collect($matches)->map(
                    fn (array $match): string => $match[1].' '.$match[2]
                );
            })
            ->unique()
            ->values();

        $registered = collect(Route::getRoutes())
            ->filter(fn ($route) => str_starts_with($route->uri(), 'api/v1/'))
            ->flatMap(function ($route) {
                $path = substr($route->uri(), strlen('api/v1/'));

                return collect($route->methods())
                    ->filter(fn (string $method) =>
                        in_array($method, ['GET', 'POST', 'PUT', 'PATCH', 'DELETE'], true)
                    )
                    ->map(fn (string $method): string => $method.' '.$path);
            })
            ->unique()
            ->values();

        // The background worker uses HttpURLConnection independently of Retrofit.
        $worker = $android.'/app/src/main/java/online/educoreng/educore/notification/NativeChatWork.kt';
        $this->assertFileExists($worker);
        $source = file_get_contents($worker);
        $this->assertStringContainsString('requestMethod = "POST"', $source);
        preg_match_all('/nativePost\("([^"]+)"/', $source, $calls);
        foreach ($calls[1] as $path) {
            $native->push('POST '.$path);
        }

        $missing = $registered
            ->reject(fn (string $signature) => $native->contains($signature))
            ->values();

        $this->assertSame(
            [],
            $missing->all(),
            "Android client is missing registered native API routes:\n".
                $missing->implode("\n")
        );
    }
}
