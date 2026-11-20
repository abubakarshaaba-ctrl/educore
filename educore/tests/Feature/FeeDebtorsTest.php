<?php

namespace Tests\Feature;

use App\Models\User;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\DB;
use Tests\TestCase;

class FeeDebtorsTest extends TestCase
{
    use RefreshDatabase;

    public function test_debtors_filter_uses_historical_class_and_exports_the_same_selection(): void
    {
        $school = DB::table('tenants')->insertGetId(['name' => 'Sample Academy', 'slug' => 'sample-academy', 'status' => 'active']);
        $admin = User::forceCreate(['tenant_id' => $school, 'name' => 'Finance Admin', 'email' => 'finance@example.test',
            'password' => bcrypt('test-password'), 'role' => 'admin', 'is_active' => true]);
        $session = DB::table('academic_sessions')->insertGetId(['tenant_id' => $school, 'name' => '2025/2026']);
        $term = DB::table('terms')->insertGetId(['tenant_id' => $school, 'session_id' => $session,
            'name' => 'First Term', 'start_date' => '2025-09-01', 'end_date' => '2025-12-01']);
        $level = DB::table('class_levels')->insertGetId(['tenant_id' => $school, 'name' => 'Year 10', 'section' => 'senior_secondary']);
        $old = DB::table('class_arms')->insertGetId(['tenant_id' => $school, 'class_level_id' => $level, 'name' => 'Gold']);
        $new = DB::table('class_arms')->insertGetId(['tenant_id' => $school, 'class_level_id' => $level, 'name' => 'Silver']);
        foreach (['Ada Partial' => [10000, 3500], 'Tara Unpaid' => [12000, 0], 'Ife Settled' => [9000, 9000]] as $name => [$billed, $paid]) {
            [$first, $last] = explode(' ', $name);
            $student = DB::table('students')->insertGetId(['tenant_id' => $school, 'current_class_arm_id' => $new,
                'first_name' => $first, 'last_name' => $last, 'admission_number' => 'S-'.$first, 'status' => 'active']);
            $period = ['tenant_id' => $school, 'student_id' => $student, 'session_id' => $session, 'term_id' => $term];
            DB::table('student_enrollments')->insert($period + ['class_arm_id' => $old]);
            DB::table('invoices')->insert($period + ['invoice_number' => 'INV-'.$first, 'total_amount' => $billed,
                'amount_paid' => $paid, 'status' => $paid === 0 ? 'unpaid' : ($paid === $billed ? 'paid' : 'partially_paid')]);
        }
        $filters = ['session_id' => $session, 'term_id' => $term, 'class_level_id' => $level, 'class_arm_id' => $old, 'status' => 'partially_paid'];

        $this->actingAs($admin)->get(route('fees.debtors', $filters))->assertOk()
            ->assertSee('S-Ada')->assertSee('6,500.00')->assertDontSee('S-Tara')->assertDontSee('S-Ife');
        $pdf = $this->get(route('fees.debtors.pdf', $filters))->assertOk()->assertHeader('Content-Type', 'application/pdf');
        $this->assertStringStartsWith('%PDF', $pdf->getContent());
        if ($capture = getenv('EDUCORE_DEBTORS_PDF_CAPTURE')) {
            file_put_contents($capture, $pdf->getContent());
        }
        $this->get(route('fees.debtors', array_replace($filters, ['status' => 'unpaid'])))->assertOk()
            ->assertSee('S-Tara')->assertDontSee('S-Ada');
        $this->get(route('fees.debtors', array_replace($filters, ['class_arm_id' => $new])))->assertOk()
            ->assertSee('No outstanding balances match these filters.');
        $otherSchool = DB::table('tenants')->insertGetId(['name' => 'Other School', 'slug' => 'other-school', 'status' => 'active']);
        $otherSession = DB::table('academic_sessions')->insertGetId(['tenant_id' => $otherSchool, 'name' => '2025/2026']);
        $this->getJson(route('fees.debtors.pdf', ['session_id' => $otherSession]))
            ->assertUnprocessable()->assertJsonValidationErrors('session_id');
    }

    public function test_disabled_modules_are_blocked_on_direct_links(): void
    {
        config(['edu_modules.parallel-curriculum' => false, 'edu_modules.academic-repository' => false, 'edu_modules.lesson-planner' => false]);
        foreach (['/parallel-curriculum', '/academic-repository', '/academic-knowledge-base', '/lesson-planner', '/api/v1/lesson-plans'] as $uri) {
            $this->get($uri)->assertNotFound();
        }
    }
}
