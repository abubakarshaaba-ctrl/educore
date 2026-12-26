<?php

namespace Tests\Feature;

use App\Http\Controllers\DashboardController;
use App\Models\Term;
use App\Services\AcademicCycleService;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Tests\Feature\Concerns\BuildsAcademicCycleTestSchema;
use Tests\TestCase;

class RecoveredDashboardTest extends TestCase
{
    use RefreshDatabase, BuildsAcademicCycleTestSchema;

    public function test_dashboard_follows_the_signed_in_school_and_current_session(): void
    {
        $school = $this->tenantFixture();
        $other = $this->tenantFixture(['email' => 'other@school.test']);
        $actor = $this->actorFixture($school);
        $foreign = $this->sessionFixture($other, '2026/2027', true);
        $this->termFixture($other, $foreign, 'Third Term', true);
        $this->actingAs($actor);
        $session = $this->sessionFixture($school, '2026/2027', true);
        $cycle = app(AcademicCycleService::class);
        $dashboard = app(DashboardController::class);
        foreach (['2nd Term', '3rd Term'] as $name) {
            $term = $this->termFixture($school, $session, $name, false);
            $cycle->activateTerm($school->id, $term, $actor);
            $this->assertSame($term->id, Term::current()->sole()->id);
            $this->assertSame($name, $dashboard->index()->getData()['currentTerm']->name);
            $this->get('/dashboard')->assertOk()->assertSee($name)->assertDontSee('Third Term');
            $actor->role = 'accountant';
            $this->actingAs($actor);
            $finance = $dashboard->index();
            $this->assertSame('dashboard.accountant', $finance->name());
            $this->assertSame($term->id, $finance->getData()['currentTerm']->id);
            $actor->role = 'academic_administrator';
            $this->actingAs($actor);
        }
        $next = $this->sessionFixture($school, '2027/2028', false);
        $cycle->activateSession($school->id, $next, $actor);
        $this->assertNull($dashboard->index()->getData()['currentTerm']);
    }
}
