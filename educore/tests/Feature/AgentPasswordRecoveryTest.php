<?php

namespace Tests\Feature;

use App\Models\PlatformAgent;
use App\Notifications\AgentResetPasswordNotification;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\Hash;
use Illuminate\Support\Facades\Notification;
use Tests\TestCase;

final class AgentPasswordRecoveryTest extends TestCase
{
    use RefreshDatabase;

    public function test_agent_can_reset_password_once_and_old_sessions_lose_access(): void
    {
        Notification::fake();
        $agent = $this->createAgent(true);
        $oldVersion = hash('sha256', $agent->password);

        $this->post(route('agent.portal.password.email'), ['email' => $agent->email])->assertSessionHas('status');

        $notification = Notification::sent($agent, AgentResetPasswordNotification::class)->sole();
        $mail = $notification->toMail($agent);
        $token = basename(parse_url($mail->actionUrl, PHP_URL_PATH));
        $data = [
            'email' => $agent->email,
            'token' => $token,
            'password' => 'changed-test-password',
            'password_confirmation' => 'changed-test-password',
        ];

        $this->get($mail->actionUrl)->assertOk()->assertHeader('Referrer-Policy', 'no-referrer');
        $this->post(route('agent.portal.password.reset.submit'), $data)->assertRedirect(route('agent.portal.login'));
        $this->assertTrue(Hash::check($data['password'], $agent->fresh()->password));
        $this->post(route('agent.portal.password.reset.submit'), $data)->assertSessionHasErrors('email');

        $this->withSession(['agent_id' => $agent->id, 'agent_password_version' => $oldVersion])
            ->get(route('agent.portal.dashboard'))->assertRedirect(route('agent.portal.login'));
    }

    public function test_inactive_and_unknown_agents_receive_the_same_response_without_an_email(): void
    {
        Notification::fake();
        $agent = $this->createAgent(false);

        foreach ([$agent->email, 'unknown@example.test'] as $email) {
            $this->post(route('agent.portal.password.email'), ['email' => $email])
                ->assertSessionHas('status', 'If an active agent account matches that email, a reset link will be sent.');
        }

        Notification::assertNothingSent();
    }

    public function test_expired_link_cannot_change_the_password(): void
    {
        $agent = $this->createAgent(true);
        $token = \Illuminate\Support\Facades\Password::broker('agents')->createToken($agent);
        $this->travel(31)->minutes();

        $this->post(route('agent.portal.password.reset.submit'), [
            'email' => $agent->email, 'token' => $token,
            'password' => 'changed-test-password', 'password_confirmation' => 'changed-test-password',
        ])->assertSessionHasErrors('email');
        $this->assertSame($agent->password, $agent->fresh()->password);
    }

    public function test_mobile_reset_requests_return_generic_json_and_send_only_to_active_agents(): void
    {
        Notification::fake();
        $agent = $this->createAgent(true);
        $this->getJson(route('agent.portal.password.request'))->assertOk()->assertJsonStructure(['csrf']);
        $message = 'If an active agent account matches that email, a reset link will be sent.';
        $this->postJson(route('agent.portal.password.email'), ['email' => $agent->email])
            ->assertOk()->assertJsonPath('message', $message);
        Notification::assertSentTo($agent, AgentResetPasswordNotification::class);
        $this->postJson(route('agent.portal.password.email'), ['email' => 'unknown@example.test'])
            ->assertOk()->assertJsonPath('message', $message);
        $this->postJson(route('agent.portal.password.email'), ['email' => 'bad-email'])->assertUnprocessable();
    }

    private function createAgent(bool $active): PlatformAgent
    {
        return PlatformAgent::create([
            'name' => 'Test Agent', 'email' => 'agent@example.test', 'referral_code' => 'AGENTEST',
            'is_active' => $active, 'commission_rate' => 10,
            'password' => Hash::make('original-test-password'),
        ]);
    }
}


