<?php

namespace Tests\Feature;

use App\Models\Term;
use App\Services\AcademicCycleService;
use Tests\Feature\Concerns\BuildsAcademicCycleTestSchema;
use Tests\TestCase;

class DashboardActiveTermTest extends TestCase
{
    use BuildsAcademicCycleTestSchema;

    public function test_reactivation_removes_stale_dashboard_terms_only_for_this_school(): void
    {
        $this->rebuildAcademicCycleSchema();
        $school = $this->tenantFixture();
        $other = $this->tenantFixture(['email' => 'other@school.test']);
        $actor = $this->actorFixture($school);
        $past = $this->sessionFixture($school, '2025/2026', false);
        $current = $this->sessionFixture($school, '2026/2027', true);
        $foreign = $this->sessionFixture($other, '2026/2027', true);

        // The minimal lifecycle schema omits assessment template tables.
        [$selected, $unrelated] = Term::withoutEvents(function () use ($school, $other, $past, $current, $foreign) {
            $this->termFixture($school, $past, 'Third Term', true);
            $this->termFixture($school, $current, 'First Term', true);
            return [
                $this->termFixture($school, $current, 'Second Term', true),
                $this->termFixture($other, $foreign, 'First Term', true),
            ];
        });

        $service = app(AcademicCycleService::class);
        $service->activateTerm($school->id, $selected, $actor);
        $this->assertSame([$selected->id], Term::withoutTenantScope()
            ->where('tenant_id', $school->id)->current()->pluck('id')->all());
        $this->assertSame($selected->id, $service->currentTermForTenant($school->id)->id);
        $this->assertTrue($unrelated->fresh()->is_current);
    }
}
