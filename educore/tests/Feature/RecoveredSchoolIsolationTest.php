<?php

namespace Tests\Feature;

use App\Models\AcademicTrack;
use App\Models\AssessmentType;
use App\Models\StudentClassTransfer;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Tests\Feature\Concerns\BuildsAcademicCycleTestSchema;
use Tests\TestCase;

class RecoveredSchoolIsolationTest extends TestCase
{
    use RefreshDatabase, BuildsAcademicCycleTestSchema;

    public function test_assessments_and_transfers_are_private_and_default_tracks_remain_available(): void
    {
        $schools = [$this->tenantFixture(), $this->tenantFixture(['email' => 'second@example.test'])];
        $shared = AcademicTrack::create(['name' => 'Shared', 'slug' => 'shared']);
        foreach ($schools as $index => $school) {
            $actors[$index] = $this->actorFixture($school);
            $session = $this->sessionFixture($school, '2026/2027', true);
            $term = $this->termFixture($school, $session, '2nd Term', true);
            $from = $this->classArmFixture($school, 'Primary 1', 1);
            $to = $this->classArmFixture($school, 'Primary 2', 2);
            $student = $this->studentFixture($school, $from);
            $transfers[$index] = StudentClassTransfer::create([
                'tenant_id' => $school->id, 'student_id' => $student->id,
                'academic_session_id' => $session->id, 'term_id' => $term->id,
                'from_class_arm_id' => $from->id, 'to_class_arm_id' => $to->id,
                'effective_date' => '2026-02-01', 'reason' => 'Reassignment',
                'requested_by' => $actors[$index]->id,
            ]);
            $tracks[$index] = AcademicTrack::create([
                'tenant_id' => $school->id, 'name' => 'Local', 'slug' => "local-$index",
            ]);
        }

        foreach ($actors as $i => $actor) {
            $this->actingAs($actor);
            $this->assertSame([$actor->tenant_id], AssessmentType::distinct()->pluck('tenant_id')->all());
            $this->assertSame($transfers[$i]->id, StudentClassTransfer::sole()->id);
            $ids = AcademicTrack::forTenant()->pluck('id');
            $this->assertContains($shared->id, $ids);
            $this->assertContains($tracks[$i]->id, $ids);
            $this->assertNotContains($tracks[1 - $i]->id, $ids);
            $this->assertNull((new AcademicTrack())->resolveRouteBinding($shared->id));
            $this->assertNull((new AcademicTrack())->resolveRouteBinding($tracks[1 - $i]->id));
        }
    }
}
