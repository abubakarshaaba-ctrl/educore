<?php

namespace Tests\Feature;

use App\Services\Billing\BillingAccessService;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\DB;
use Tests\Feature\Concerns\BuildsAcademicCycleTestSchema;
use Tests\TestCase;

class RenewalAccessTest extends TestCase
{
    use RefreshDatabase, BuildsAcademicCycleTestSchema;

    public function test_exam_attempts_use_school_access_checks(): void
    {
        foreach (['exams.start', 'exams.begin', 'session.submit', 'session.autosave', 'session.integrity'] as $action) {
            $route = app('router')->getRoutes()->getByName('cbt.'.$action);
            $this->assertContains('tenant.access', $route->gatherMiddleware(), $action);
        }
    }

    public function test_expired_school_can_only_sign_in_for_renewal_above_free_limit(): void
    {
        $school = $this->tenantFixture(['subscription_expires_at' => now()->subMonth()]);
        $admin = $this->actorFixture($school);
        $admin->forceFill(['role' => 'admin'])->save();
        $staff = $this->actorFixture($school);
        $arm = $this->classArmFixture($school, 'Primary 1', 1);
        $access = app(BillingAccessService::class);
        for ($i = 1; $i <= 50; ++$i) {
            $this->studentFixture($school, $arm, ['admission_number' => "ADM-$i"]);
        }
        $this->assertTrue($access->decision($school)->allowed);
        DB::table('subscription_periods')->insert([
            'tenant_id' => $school->id, 'starts_at' => now()->subDay(),
            'ends_at' => now()->addDay(), 'capacity' => 60, 'billing_cycle' => 'termly',
        ]);
        $this->studentFixture($school, $arm, ['admission_number' => 'ADM-51']);
        $this->assertTrue($access->decision($school)->allowed);
        DB::table('subscription_periods')->update(['ends_at' => now()->subHour()]);
        DB::table('platform_settings')->updateOrInsert(['key' => 'grace_period_days'], ['value' => '2']);
        $this->assertSame('grace', $access->decision($school)->state);
        $this->assertSame(2, $access->decision($school)->metadata['grace_days']);
        $this->travel(3)->days();
        $this->assertTrue($access->decision($school)->isDenied());

        $credentials = ['login_id' => $admin->email, 'password' => 'password'];
        $this->postJson('/api/v1/auth/login', ['login_id' => $staff->email, 'password' => 'password'])->assertForbidden();
        $token = $this->postJson('/api/v1/auth/login', $credentials)->assertOk()->json('token');
        $this->withToken($token)->getJson('/api/v1/admin/subscription')->assertOk();
        $this->withToken($token)->getJson('/api/v1/admin/management')->assertForbidden()
            ->assertJsonPath('code', 'subscription_required');
        $this->withToken($token)->getJson('/api/v1/me')->assertForbidden();
        $this->withToken($token)->getJson('/api/v1/bootstrap')->assertOk()
            ->assertJsonPath('access.allowed', false)
            ->assertJsonPath('modules', [])
            ->assertJsonPath('permissions', []);
        $this->app['auth']->forgetGuards();
        $this->post('/login', $credentials)->assertOk()->assertSee('/billing/manage', false);
        $this->get('/dashboard')->assertRedirect(route('tenant.account-status'));
        $this->get('/account-status')->assertOk()->assertSee('Renew subscription');
        $this->get(route('billing.v3.workspace'))->assertOk();
    }
}
