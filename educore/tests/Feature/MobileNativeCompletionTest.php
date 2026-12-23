<?php

namespace Tests\Feature;

use App\Models\ApiToken;
use App\Models\Tenant;
use App\Models\User;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Tests\TestCase;

class MobileNativeCompletionTest extends TestCase
{
    use RefreshDatabase;

    private function account(Tenant $tenant, string $role): User
    {
        return User::create([
            'email' => uniqid().'@example.test', 'password' => 'test-only',
            'tenant_id' => $tenant->id, 'name' => 'Mobile Test User', 'role' => $role, 'is_active' => true,
        ]);
    }

    public function test_staff_leave_is_self_scoped_and_only_pending_requests_can_be_withdrawn(): void
    {
        $tenant = Tenant::create(['name' => 'Mobile Leave School', 'slug' => 'leave-'.uniqid(), 'status' => Tenant::STATUS_ACTIVE]);
        $first = $this->account($tenant, 'teacher');
        $second = $this->account($tenant, 'teacher');
        $firstToken = ApiToken::issue($first, 'mobile-leave-first');
        $secondToken = ApiToken::issue($second, 'mobile-leave-second');
        $data = ['leave_type' => 'annual', 'start_date' => '2027-01-04', 'end_date' => '2027-01-06', 'reason' => 'Test leave'];
        $id = $this->withToken($firstToken)->postJson('/api/v1/staff/leave', $data)
            ->assertCreated()->json('id');
        $this->withToken($firstToken)->getJson('/api/v1/staff/leave')->assertOk()
            ->assertJsonPath('requests.0.days_requested', 3);
        $this->withToken($firstToken)->postJson('/api/v1/staff/leave', $data)->assertUnprocessable();
        $this->withToken($secondToken)->getJson('/api/v1/staff/leave')->assertOk()->assertJsonCount(0, 'requests');
        $this->withToken($secondToken)->postJson('/api/v1/staff/leave/'.$id.'/cancel')->assertNotFound();
        $this->withToken($firstToken)->postJson('/api/v1/staff/leave/'.$id.'/cancel')->assertOk();
        $this->withToken($firstToken)->postJson('/api/v1/staff/leave/'.$id.'/cancel')->assertNotFound();
        $this->withToken($firstToken)->getJson('/api/v1/staff/leave')->assertJsonPath('requests.0.status', 'cancelled');
    }

    public function test_parent_cannot_use_staff_or_admin_attendance_endpoints(): void
    {
        $tenant = Tenant::create(['name' => 'Mobile Guard School', 'slug' => 'guard-'.uniqid(), 'status' => Tenant::STATUS_ACTIVE]);
        $parent = $this->account($tenant, 'parent');
        $token = ApiToken::issue($parent, 'mobile-native-guard');
        $this->withToken($token)->getJson('/api/v1/staff/leave')->assertForbidden();
        $this->withToken($token)->getJson('/api/v1/staff/tasks')->assertForbidden();
        $this->withToken($token)->getJson('/api/v1/admin/staff-attendance/qr')->assertForbidden();
        $this->withToken($token)->getJson('/api/v1/admin/staff-attendance/proxy-reviews/1/photo/profile')->assertForbidden();
        $this->withToken($token)->getJson('/api/v1/parent/results/1/pdf?child_id=1&parallel=false')->assertForbidden();
    }
}
