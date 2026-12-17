<?php

namespace Tests\Feature;

use App\Models\AcademicSession;
use App\Models\Tenant;
use App\Models\Term;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Tests\TestCase;

class ReportResumptionDateTest extends TestCase
{
    use RefreshDatabase;

    public function test_reports_follow_scheduled_terms_without_activating_them(): void
    {
        $session = $this->sessionForSchool('greenfield');
        $first = $this->term($session, '1st Term', '2026-09-12', '2026-12-13', true);
        $third = $this->term($session, 'Third Term', '2027-04-26', '2027-07-16');
        $this->assertNull($first->nextReportTermStart());

        $second = $this->term($session, 'Second Term', '2027-01-11', '2027-04-02');
        $this->assertSame('Monday, 11 January 2027', $first->nextReportTermStart()?->format('l, j F Y'));
        $this->assertSame('2027-04-26', $second->nextReportTermStart()?->toDateString());
        $this->assertTrue($first->refresh()->is_current);
        $this->assertFalse($second->refresh()->is_current);

        $second->update(['start_date' => '2027-01-12']);
        $this->assertSame('2027-01-12', $first->nextReportTermStart()?->toDateString());
    }

    public function test_third_term_uses_only_the_same_schools_following_session(): void
    {
        $session = $this->sessionForSchool('oak');
        $third = $this->term($session, '3rd Term', '2027-04-26', '2027-07-16');
        $this->term($this->sessionForSchool('elm', '2027/2028'), 'First Term', '2027-09-01', '2027-12-10');
        $later = AcademicSession::create(['tenant_id' => $session->tenant_id, 'name' => '2028/2029', 'is_current' => false]);
        $this->term($later, 'First Term', '2028-09-04', '2028-12-10');
        $this->assertNull($third->nextReportTermStart());

        $next = AcademicSession::create(['tenant_id' => $session->tenant_id, 'name' => '2027/2028', 'is_current' => false]);
        $this->term($next, 'Term 1', '2027-09-13', '2027-12-10');
        $this->assertSame('2027-09-13', $third->nextReportTermStart()?->toDateString());
    }

    private function sessionForSchool(string $slug, string $name = '2026/2027'): AcademicSession
    {
        $school = Tenant::create(['name' => $slug, 'slug' => $slug, 'status' => Tenant::STATUS_ACTIVE]);

        return AcademicSession::create(['tenant_id' => $school->id, 'name' => $name, 'is_current' => true]);
    }

    private function term(AcademicSession $session, string $name, string $start, string $end, bool $current = false): Term
    {
        return Term::create([
            'tenant_id' => $session->tenant_id,
            'session_id' => $session->id,
            'name' => $name,
            'start_date' => $start,
            'end_date' => $end,
            'is_current' => $current,
        ]);
    }
}
