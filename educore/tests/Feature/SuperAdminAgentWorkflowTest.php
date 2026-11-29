<?php

namespace Tests\Feature;

use App\Models\AgentReferral;
use App\Models\PlatformAgent;
use App\Models\Tenant;
use App\Models\User;
use App\Notifications\AgentUpdateNotification;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\Hash;
use Illuminate\Support\Facades\Notification;
use Tests\TestCase;

final class SuperAdminAgentWorkflowTest extends TestCase
{
    use RefreshDatabase;

    public function test_superadmin_can_review_commissions_and_record_payouts_once(): void
    {
        Notification::fake();
        $admin = $this->createUser(true);
        $agent = PlatformAgent::create([
            'name' => 'Sample Agent', 'email' => 'sample-agent@example.test',
            'commission_rate' => 10, 'referral_code' => 'SAMPLE', 'is_active' => false,
        ]);
        $tenant = Tenant::create(['name' => 'Example School', 'slug' => 'example-school', 'email' => 'school@example.test']);
        $referral = AgentReferral::create([
            'agent_id' => $agent->id, 'tenant_id' => $tenant->id, 'sale_amount' => 1000,
            'commission_amount' => 100, 'sale_date' => now(), 'status' => 'pending',
        ]);

        $this->actingAs($this->createUser(false))->get(route('super.agents.index'))->assertForbidden();
        $this->actingAs($admin)->get(route('super.agents.index', ['q' => 'Sample']))->assertOk()->assertSee('Sample Agent');
        $this->post(route('super.agents.activate', $agent))->assertSessionHas('success');
        $this->assertTrue($agent->fresh()->is_active);
        $this->post(route('super.agents.referrals.approve', $referral))->assertSessionHas('success');
        $this->post(route('super.agents.referrals.approve', $referral))->assertSessionHasErrors('commission');
        $this->assertSame(100.0, $agent->fresh()->total_earned);
        $this->post(route('super.agents.pay', $agent), ['amount' => '101.00'])->assertSessionHasErrors('amount');
        $this->post(route('super.agents.pay', $agent), ['amount' => '75.25'])->assertSessionHas('success');
        $this->assertSame(24.75, $agent->fresh()->unpaidBalance());
        $this->get(route('super.agents.show', $agent))->assertOk()->assertSee('Payout history')->assertSee('75.25');
        Notification::assertSentToTimes($agent, AgentUpdateNotification::class, 3);

        $tokenBroker = \Illuminate\Support\Facades\Password::broker('agents');
        $tokenBroker->createToken($agent);
        $this->actingAs(User::where('email', 'admin@example.test')->firstOrFail())
            ->delete(route('super.agents.destroy', $agent))->assertForbidden();
        $this->actingAs($admin)->delete(route('super.agents.destroy', $agent))->assertRedirect(route('super.agents.index'));
        $this->assertSoftDeleted($agent);
        $this->assertDatabaseMissing('agent_password_reset_tokens', ['email' => $agent->email]);
        $this->assertDatabaseHas('agent_referrals', ['agent_id' => $agent->id, 'status' => 'approved']);
        $this->assertDatabaseHas('agent_payouts', ['agent_id' => $agent->id, 'amount' => 75.25]);
        $this->get(route('super.agents.index', ['status' => 'removed']))->assertOk()->assertSee('Sample Agent');
        $this->get(route('super.agents.show', $agent))->assertOk()->assertSee('Payout history')->assertDontSee('Confirm removal');
        $this->patch(route('super.agents.toggle', $agent))->assertNotFound();
        $this->withSession(['agent_id' => $agent->id])->get(route('agent.portal.dashboard'))->assertRedirect(route('agent.portal.login'));

    }

    private function createUser(bool $superAdmin): User
    {
        return User::create([
            'name' => $superAdmin ? 'Super Admin' : 'School Admin',
            'email' => $superAdmin ? 'super@example.test' : 'admin@example.test',
            'password' => Hash::make('sample-password'),
            'role' => $superAdmin ? 'super_admin' : 'admin',
            'is_active' => true, 'is_super_admin' => $superAdmin,
        ]);
    }
}

