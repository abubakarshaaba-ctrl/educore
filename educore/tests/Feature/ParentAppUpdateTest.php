<?php

namespace Tests\Feature;

use App\Jobs\SendParentAppUpdate;
use App\Models\DeviceToken;
use App\Models\Guardian;
use App\Models\Student;
use App\Models\Tenant;
use App\Models\User;
use App\Services\Notifications\PushNotificationService;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Tests\TestCase;

class ParentAppUpdateTest extends TestCase
{
    use RefreshDatabase;

    public function test_only_current_active_linked_parent_devices_receive_school_updates(): void
    {
        $school = Tenant::create(['name' => 'Family', 'slug' => 'family', 'status' => Tenant::STATUS_ACTIVE]);
        $student = Student::create([
            'tenant_id' => $school->id, 'first_name' => 'Amina', 'last_name' => 'Test',
            'admission_number' => 'FAM01', 'status' => Student::STATUS_ACTIVE,
        ]);
        foreach (['active', 'inactive', 'unlinked'] as $kind) {
            $parent = User::create([
                'tenant_id' => $school->id, 'name' => $kind, 'email' => $kind.'@example.test',
                'password' => 'test-only', 'role' => 'parent', 'is_active' => $kind !== 'inactive',
            ]);
            $guardian = Guardian::create([
                'tenant_id' => $school->id, 'user_id' => $parent->id,
                'first_name' => $kind, 'last_name' => 'Test', 'relationship' => 'mother',
            ]);
            if ($kind !== 'unlinked') {
                $guardian->students()->attach($student->id, ['tenant_id' => $school->id]);
            }
            foreach (['android', 'web'] as $platform) {
                DeviceToken::create(['user_id' => $parent->id, 'token' => "$kind-$platform", 'platform' => $platform, 'last_seen_at' => now()]);
            }
        }
        $push = new class extends PushNotificationService {
            public array $sent = [];

            public function send(string $deviceToken, string $title, string $body, array $data = []): bool
            {
                $this->sent[] = [$deviceToken, $data];

                return true;
            }
        };
        foreach ([SendParentAppUpdate::FEES, SendParentAppUpdate::RESULTS] as $destination) {
            $job = new SendParentAppUpdate($school->id, $student->id, $destination, 10);
            $job->handle($push);
            [$token, $data] = end($push->sent);
            $this->assertSame('active-android', $token);
            $this->assertSame($destination, $data['destination_type']);
            $this->assertSame((string) $student->id, $data['destination_id']);
        }
        $student->guardians()->detach();
        $job->handle($push);
        $this->assertCount(2, $push->sent);
    }
}
