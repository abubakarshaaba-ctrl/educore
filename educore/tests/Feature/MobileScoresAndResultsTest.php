<?php

namespace Tests\Feature;

use App\Models\AcademicSession;
use App\Models\ApiToken;
use App\Models\AssessmentType;
use App\Models\ClassArm;
use App\Models\ClassArmSubject;
use App\Models\ClassLevel;
use App\Models\ReportCardPublication;
use App\Models\Score;
use App\Models\Student;
use App\Models\Subject;
use App\Models\Tenant;
use App\Models\Term;
use App\Models\TermlySummary;
use App\Models\User;
use App\Services\MobileReportCardService;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Schema;
use Tests\TestCase;

class MobileScoresAndResultsTest extends TestCase
{
    protected function setUp(): void
    {
        parent::setUp();

        if (config('database.default') !== 'sqlite' || config('database.connections.sqlite.database') !== ':memory:') {
            $this->markTestSkipped('Mobile score tests require sqlite :memory:.');
        }

        foreach ([
            'parallel_curriculum_report_publications', 'parallel_curriculum_grades',
            'parallel_curriculum_composites', 'parallel_curriculum_integrations', 'parallel_curriculum_scores',
            'parallel_curriculum_enrolments', 'parallel_curriculum_class_subjects', 'parallel_curriculum_classes',
            'parallel_curriculum_subjects', 'parallel_curricula', 'assessment_template_components', 'assessment_templates',
            'student_enrollments', 'school_settings', 'mobile_idempotency_keys', 'api_tokens', 'report_card_publications',
            'termly_summaries', 'scores', 'assessment_types', 'class_arm_subjects', 'students', 'subjects', 'class_arms',
            'class_levels', 'terms', 'academic_sessions', 'users', 'tenants',
        ] as $table) {
            Schema::dropIfExists($table);
        }

        Schema::create('roles', function (Blueprint $table): void {
            $table->id();
            $table->string('name');
            $table->string('guard_name');
            $table->timestamps();
            $table->unique(['name', 'guard_name']);
        });

        Schema::create('model_has_permissions', function (Blueprint $table): void {
            $table->unsignedBigInteger('permission_id');
            $table->string('model_type');
            $table->unsignedBigInteger('model_id');
            $table->primary(['permission_id', 'model_id', 'model_type']);
        });

        Schema::create('model_has_roles', function (Blueprint $table): void {
            $table->unsignedBigInteger('role_id');
            $table->string('model_type');
            $table->unsignedBigInteger('model_id');
            $table->primary(['role_id', 'model_id', 'model_type']);
        });

        Schema::create('parallel_curriculum_class_arms', function (Blueprint $table): void {
            $table->id();
            $table->unsignedBigInteger('tenant_id');
            $table->unsignedBigInteger('parallel_curriculum_class_id');
            $table->string('name');
            $table->boolean('is_active')->default(true);
        });
        Schema::create('tenants', function (Blueprint $table): void {
            $table->id();
            $table->string('name');
            $table->string('slug');
            $table->string('status')->default('active');
            $table->timestamps();
            $table->softDeletes();
        });
        Schema::create('users', function (Blueprint $table): void {
            $table->id();
            $table->unsignedBigInteger('tenant_id')->nullable();
            $table->string('name');
            $table->string('email')->nullable();
            $table->string('password')->nullable();
            $table->string('staff_id')->nullable();
            $table->string('role')->nullable();
            $table->boolean('is_super_admin')->default(false);
            $table->boolean('is_active')->default(true);
            $table->string('employment_status')->nullable();
            $table->timestamps();
            $table->softDeletes();
        });
        Schema::create('api_tokens', function (Blueprint $table): void {
            $table->id();
            $table->unsignedBigInteger('user_id');
            $table->string('name');
            $table->string('token', 64)->unique();
            $table->string('device')->nullable();
            $table->timestamp('last_used_at')->nullable();
            $table->timestamp('expires_at')->nullable();
            $table->timestamps();
        });
        Schema::create('mobile_idempotency_keys', function (Blueprint $table): void {
            $table->id(); $table->unsignedBigInteger('tenant_id'); $table->unsignedBigInteger('user_id');
            $table->string('scope', 100); $table->uuid('request_id'); $table->char('request_hash', 64);
            $table->string('status', 20)->default('processing'); $table->longText('response_json')->nullable();
            $table->timestamps(); $table->unique(['user_id', 'scope', 'request_id']);
        });
        Schema::create('academic_sessions', function (Blueprint $table): void {
            $table->id();
            $table->unsignedBigInteger('tenant_id');
            $table->string('name');
            $table->boolean('is_current')->default(false);
            $table->timestamps();
        });
        Schema::create('terms', function (Blueprint $table): void {
            $table->id();
            $table->unsignedBigInteger('tenant_id');
            $table->unsignedBigInteger('session_id');
            $table->string('name');
            $table->boolean('is_current')->default(false);
            $table->timestamps();
        });
        Schema::create('class_levels', function (Blueprint $table): void {
            $table->id();
            $table->unsignedBigInteger('tenant_id');
            $table->string('name');
            $table->string('section')->nullable();
            $table->integer('order_index')->default(0);
            $table->timestamps();
            $table->softDeletes();
        });
        Schema::create('class_arms', function (Blueprint $table): void {
            $table->id();
            $table->unsignedBigInteger('tenant_id');
            $table->unsignedBigInteger('class_level_id');
            $table->unsignedBigInteger('form_tutor_id')->nullable();
            $table->string('name');
            $table->timestamps();
            $table->softDeletes();
        });
        Schema::create('subjects', function (Blueprint $table): void {
            $table->id();
            $table->unsignedBigInteger('tenant_id');
            $table->string('name');
            $table->string('code')->nullable();
            $table->boolean('is_active')->default(true);
            $table->timestamps();
            $table->softDeletes();
        });
        Schema::create('class_arm_subjects', function (Blueprint $table): void {
            $table->id();
            $table->unsignedBigInteger('tenant_id');
            $table->unsignedBigInteger('class_arm_id');
            $table->unsignedBigInteger('subject_id');
            $table->unsignedBigInteger('teacher_id')->nullable();
            $table->unsignedBigInteger('session_id');
            $table->timestamps();
        });
        Schema::create('students', function (Blueprint $table): void {
            $table->id();
            $table->unsignedBigInteger('tenant_id');
            $table->unsignedBigInteger('user_id')->nullable();
            $table->unsignedBigInteger('current_class_arm_id')->nullable();
            $table->string('admission_number');
            $table->string('first_name')->nullable();
            $table->string('middle_name')->nullable();
            $table->string('last_name')->nullable();
            $table->string('gender')->nullable();
            $table->string('status')->default('active');
            $table->timestamps();
            $table->softDeletes();
        });
        Schema::create('assessment_types', function (Blueprint $table): void {
            $table->id();
            $table->unsignedBigInteger('tenant_id');
            $table->unsignedBigInteger('term_id');
            $table->string('name');
            $table->float('weight_percentage');
            $table->float('objective_max')->nullable();
            $table->float('theory_max')->nullable();
            $table->boolean('is_exam')->default(false);
            $table->timestamps();
        });
        Schema::create('scores', function (Blueprint $table): void {
            $table->id();
            $table->unsignedBigInteger('tenant_id');
            $table->unsignedBigInteger('student_id');
            $table->unsignedBigInteger('subject_id');
            $table->unsignedBigInteger('assessment_type_id');
            $table->unsignedBigInteger('term_id');
            $table->unsignedBigInteger('session_id');
            $table->unsignedBigInteger('entered_by')->nullable();
            $table->float('score')->nullable();
            $table->float('objective_score')->nullable();
            $table->float('theory_score')->nullable();
            $table->unsignedBigInteger('cbt_exam_id')->nullable();
            $table->timestamp('entered_at')->nullable();
            $table->string('score_source')->nullable();
            $table->string('source_reference_type')->nullable();
            $table->unsignedBigInteger('source_reference_id')->nullable();
            $table->boolean('is_source_locked')->default(false);
            $table->timestamp('source_synced_at')->nullable();
            $table->timestamps();
            $table->unique(['tenant_id', 'student_id', 'subject_id', 'assessment_type_id', 'term_id']);
        });
        Schema::create('termly_summaries', function (Blueprint $table): void {
            $table->id();
            $table->unsignedBigInteger('tenant_id');
            $table->unsignedBigInteger('student_id');
            $table->unsignedBigInteger('class_arm_id');
            $table->unsignedBigInteger('term_id');
            $table->unsignedBigInteger('session_id');
            $table->float('total_score')->default(0);
            $table->float('final_average')->default(0);
            $table->integer('position_in_class')->nullable();
            $table->float('class_highest_avg')->nullable();
            $table->float('class_lowest_avg')->nullable();
            $table->integer('total_students_in_class')->nullable();
            $table->integer('subjects_offered')->default(0);
            $table->integer('subjects_failed')->default(0);
            $table->json('subject_breakdown')->nullable();
            $table->string('promotion_status')->default('pending');
            $table->text('form_tutor_remark')->nullable();
            $table->text('principal_remark')->nullable();
            $table->timestamp('computed_at')->nullable();
            $table->timestamps();
        });
        Schema::create('report_card_publications', function (Blueprint $table): void {
            $table->id();
            $table->unsignedBigInteger('tenant_id');
            $table->unsignedBigInteger('class_arm_id');
            $table->unsignedBigInteger('term_id');
            $table->string('status')->default('draft');
            $table->timestamp('published_at')->nullable();
            $table->unsignedBigInteger('published_by')->nullable();
            $table->timestamp('archived_at')->nullable();
            $table->text('note')->nullable();
            $table->timestamps();
        });
        Schema::create('school_settings', function (Blueprint $table): void {
            $table->id();
            $table->unsignedBigInteger('tenant_id');
            $table->string('key');
            $table->text('value')->nullable();
            $table->string('group')->nullable();
            $table->timestamps();
        });
        Schema::create('student_enrollments', function (Blueprint $table): void {
            $table->id();
            $table->unsignedBigInteger('tenant_id');
            $table->unsignedBigInteger('student_id');
            $table->unsignedBigInteger('class_arm_id');
            $table->unsignedBigInteger('session_id');
            $table->unsignedBigInteger('term_id')->nullable();
            $table->date('start_date')->nullable();
            $table->date('end_date')->nullable();
            $table->boolean('is_current')->default(true);
            $table->string('status')->default('active');
            $table->unsignedBigInteger('created_by')->nullable();
            $table->unsignedBigInteger('ended_by')->nullable();
            $table->text('ended_reason')->nullable();
            $table->timestamps();
        });
        Schema::create('assessment_templates', function (Blueprint $table): void {
            $table->id();
            $table->unsignedBigInteger('tenant_id');
            $table->string('name');
            $table->text('description')->nullable();
            $table->string('status')->default('active');
            $table->timestamps();
        });
        Schema::create('assessment_template_components', function (Blueprint $table): void {
            $table->id();
            $table->unsignedBigInteger('tenant_id');
            $table->unsignedBigInteger('assessment_template_id');
            $table->string('name');
            $table->float('weight_percentage');
            $table->string('component_type')->default('continuous_assessment');
            $table->string('entry_mode')->default('manual');
            $table->float('objective_max')->nullable();
            $table->float('theory_max')->nullable();
            $table->unsignedSmallInteger('sort_order')->default(0);
            $table->timestamps();
        });
        Schema::create('parallel_curricula', function (Blueprint $table): void {
            $table->id();
            $table->unsignedBigInteger('tenant_id');
            $table->string('name');
            $table->string('code')->nullable();
            $table->unsignedBigInteger('default_assessment_template_id')->nullable();
            $table->boolean('is_active')->default(true);
            $table->timestamps();
        });
        Schema::create('parallel_curriculum_subjects', function (Blueprint $table): void {
            $table->id();
            $table->unsignedBigInteger('tenant_id');
            $table->unsignedBigInteger('parallel_curriculum_id');
            $table->string('name');
            $table->string('code')->nullable();
            $table->boolean('is_active')->default(true);
            $table->timestamps();
        });
        Schema::create('parallel_curriculum_classes', function (Blueprint $table): void {
            $table->id();
            $table->unsignedBigInteger('tenant_id');
            $table->unsignedBigInteger('parallel_curriculum_id');
            $table->unsignedBigInteger('assessment_template_id')->nullable();
            $table->string('name');
            $table->string('code')->nullable();
            $table->unsignedSmallInteger('sort_order')->default(0);
            $table->boolean('is_active')->default(true);
            $table->timestamps();
        });
        Schema::create('parallel_curriculum_class_subjects', function (Blueprint $table): void {
            $table->id();
            $table->unsignedBigInteger('tenant_id');
            $table->unsignedBigInteger('parallel_curriculum_class_id');
            $table->unsignedBigInteger('parallel_curriculum_subject_id');
            $table->unsignedBigInteger('teacher_id')->nullable();
            $table->boolean('is_active')->default(true);
            $table->timestamps();
        });
        Schema::create('parallel_curriculum_enrolments', function (Blueprint $table): void {
            $table->id();
            $table->unsignedBigInteger('tenant_id');
            $table->unsignedBigInteger('parallel_curriculum_id');
            $table->unsignedBigInteger('parallel_curriculum_class_id');
            $table->unsignedBigInteger('student_id');
            $table->unsignedBigInteger('session_id');
            $table->boolean('is_active')->default(true);
            $table->timestamps();
        });
        Schema::create('parallel_curriculum_scores', function (Blueprint $table): void {
            $table->id();
            $table->unsignedBigInteger('tenant_id');
            $table->unsignedBigInteger('parallel_curriculum_id');
            $table->unsignedBigInteger('parallel_curriculum_class_id');
            $table->unsignedBigInteger('student_id');
            $table->unsignedBigInteger('parallel_curriculum_subject_id');
            $table->unsignedBigInteger('assessment_template_component_id');
            $table->unsignedBigInteger('term_id');
            $table->unsignedBigInteger('session_id');
            $table->unsignedBigInteger('entered_by')->nullable();
            $table->float('score')->nullable();
            $table->timestamp('entered_at')->nullable();
            $table->timestamps();
            $table->unique([
                'parallel_curriculum_id', 'student_id', 'parallel_curriculum_subject_id',
                'assessment_template_component_id', 'term_id',
            ]);
        });
        Schema::create('parallel_curriculum_integrations', function (Blueprint $table): void {
            $table->id();
            $table->unsignedBigInteger('tenant_id');
            $table->unsignedBigInteger('parallel_curriculum_id');
            $table->unsignedBigInteger('destination_class_level_id');
            $table->unsignedBigInteger('destination_subject_id');
            $table->string('calculation_method')->default('arithmetic_mean');
            $table->boolean('require_all_subjects')->default(true);
            $table->unsignedSmallInteger('minimum_completed_subjects')->default(1);
            $table->boolean('auto_sync')->default(true);
            $table->boolean('is_active')->default(true);
            $table->timestamps();
        });
        Schema::create('parallel_curriculum_composites', function (Blueprint $table): void {
            $table->id();
            $table->unsignedBigInteger('tenant_id');
            $table->unsignedBigInteger('parallel_curriculum_id');
            $table->unsignedBigInteger('parallel_curriculum_integration_id')->nullable();
            $table->unsignedBigInteger('parallel_curriculum_class_id');
            $table->unsignedBigInteger('conventional_class_arm_id')->nullable();
            $table->unsignedBigInteger('student_id');
            $table->unsignedBigInteger('destination_subject_id')->nullable();
            $table->unsignedBigInteger('term_id');
            $table->unsignedBigInteger('session_id');
            $table->float('average_score')->nullable();
            $table->unsignedSmallInteger('subject_count')->default(0);
            $table->unsignedSmallInteger('completed_subject_count')->default(0);
            $table->json('subject_breakdown')->nullable();
            $table->string('sync_status')->default('pending');
            $table->string('sync_message')->nullable();
            $table->timestamp('computed_at')->nullable();
            $table->timestamps();
        });
        Schema::create('parallel_curriculum_grades', function (Blueprint $table): void {
            $table->id();
            $table->unsignedBigInteger('tenant_id');
            $table->unsignedBigInteger('parallel_curriculum_id');
            $table->string('grade_letter');
            $table->float('min_score');
            $table->float('max_score');
            $table->string('remark')->nullable();
            $table->boolean('is_pass_grade')->default(true);
            $table->unsignedSmallInteger('sort_order')->default(0);
            $table->timestamps();
        });
        Schema::create('parallel_curriculum_class_grades', function (Blueprint $table): void {
            $table->id();
            $table->unsignedBigInteger('tenant_id');
            $table->unsignedBigInteger('parallel_curriculum_id');
            $table->unsignedBigInteger('parallel_curriculum_class_id');
            $table->string('grade_letter');
            $table->float('min_score');
            $table->float('max_score');
            $table->string('remark')->nullable();
            $table->boolean('is_pass_grade')->default(true);
            $table->unsignedSmallInteger('sort_order')->default(0);
            $table->timestamps();
        });
        Schema::create('parallel_curriculum_report_publications', function (Blueprint $table): void {
            $table->id();
            $table->unsignedBigInteger('tenant_id');
            $table->unsignedBigInteger('parallel_curriculum_id');
            $table->unsignedBigInteger('parallel_curriculum_class_id');
            $table->unsignedBigInteger('term_id');
            $table->string('status')->default('draft');
            $table->unsignedBigInteger('published_by')->nullable();
            $table->timestamp('published_at')->nullable();
            $table->timestamp('unpublished_at')->nullable();
            $table->timestamps();
        });
    }

    public function test_teacher_receives_only_current_session_assignments_without_duplicates(): void
    {
        $school = $this->school();
        $teacher = $this->user($school['tenant'], 'subject_teacher');
        $oldSession = AcademicSession::create(['tenant_id' => $school['tenant']->id, 'name' => '2025/2026', 'is_current' => false]);

        foreach ([$school['session']->id, $school['session']->id, $oldSession->id] as $sessionId) {
            ClassArmSubject::create([
                'tenant_id' => $school['tenant']->id, 'class_arm_id' => $school['class']->id,
                'subject_id' => $school['subject']->id, 'teacher_id' => $teacher->id, 'session_id' => $sessionId,
            ]);
        }

        $this->withToken(ApiToken::issue($teacher, 'scores-test'))->getJson('/api/v1/scores/teaching')
            ->assertOk()->assertJsonPath('contract_version', 2)->assertJsonCount(1, 'assignments')
            ->assertJsonPath('assignments.0.subject_name', 'Biology');
    }

    public function test_score_save_validates_range_and_rejects_stale_version(): void
    {
        $school = $this->school();
        $admin = $this->user($school['tenant'], 'admin');
        $token = ApiToken::issue($admin, 'score-admin');
        $type = AssessmentType::create([
            'tenant_id' => $school['tenant']->id, 'term_id' => $school['term']->id,
            'name' => 'CA 1', 'weight_percentage' => 20, 'is_exam' => false,
        ]);

        $sheet = $this->withToken($token)->getJson("/api/v1/scores/sheet?class_arm_id={$school['class']->id}&subject_id={$school['subject']->id}")
            ->assertOk()->assertJsonPath('locked', false);
        $version = $sheet->json('version');
        $payload = [
            'class_arm_id' => $school['class']->id, 'subject_id' => $school['subject']->id,
            'term_id' => $school['term']->id, 'version' => $version,
            'request_id' => '0199322b-7cc8-73de-a9f1-3e34cb662dde',
            'scores' => [$school['student']->id => [$type->id => 21]],
        ];
        $this->withToken($token)->postJson('/api/v1/scores/save', $payload)->assertUnprocessable();

        $payload['scores'][$school['student']->id][$type->id] = 18;
        $this->withToken($token)->postJson('/api/v1/scores/save', $payload)
            ->assertOk()->assertJsonPath('saved', 1)->assertJsonPath('request_id', $payload['request_id']);
        $this->withToken($token)->postJson('/api/v1/scores/save', $payload)
            ->assertOk()->assertJsonPath('saved', 1)->assertJsonPath('request_id', $payload['request_id']);

        $payload['scores'][$school['student']->id][$type->id] = 17;
        $this->withToken($token)->postJson('/api/v1/scores/save', $payload)->assertUnprocessable();

        $payload['request_id'] = '1199322b-7cc8-73de-a9f1-3e34cb662dde';
        $this->withToken($token)->postJson('/api/v1/scores/save', $payload)
            ->assertConflict()->assertJsonPath('message', 'Scores changed on the server. Reload the sheet before saving your draft.');
    }

    public function test_published_and_source_controlled_scores_cannot_be_changed(): void
    {
        $school = $this->school();
        $admin = $this->user($school['tenant'], 'admin');
        $token = ApiToken::issue($admin, 'score-lock');
        $type = AssessmentType::create([
            'tenant_id' => $school['tenant']->id, 'term_id' => $school['term']->id,
            'name' => 'Exam', 'weight_percentage' => 60, 'is_exam' => true,
        ]);
        Score::create([
            'tenant_id' => $school['tenant']->id, 'student_id' => $school['student']->id,
            'subject_id' => $school['subject']->id, 'assessment_type_id' => $type->id,
            'term_id' => $school['term']->id, 'session_id' => $school['session']->id,
            'score' => 50, 'is_source_locked' => true, 'score_source' => 'cbt',
        ]);
        $sheet = $this->withToken($token)->getJson("/api/v1/scores/sheet?class_arm_id={$school['class']->id}&subject_id={$school['subject']->id}")
            ->assertOk()->assertJsonPath("students.0.scores.{$type->id}.locked", true);
        $payload = [
            'class_arm_id' => $school['class']->id, 'subject_id' => $school['subject']->id,
            'term_id' => $school['term']->id, 'version' => $sheet->json('version'),
            'request_id' => '0199322b-7cc8-73de-a9f1-3e34cb662dde',
            'scores' => [$school['student']->id => [$type->id => 40]],
        ];
        $this->withToken($token)->postJson('/api/v1/scores/save', $payload)->assertUnprocessable();

        ReportCardPublication::create([
            'tenant_id' => $school['tenant']->id, 'class_arm_id' => $school['class']->id,
            'term_id' => $school['term']->id, 'status' => 'published',
        ]);
        $fresh = $this->withToken($token)->getJson("/api/v1/scores/sheet?class_arm_id={$school['class']->id}&subject_id={$school['subject']->id}")
            ->assertOk()->assertJsonPath('locked', true);
        $payload['version'] = $fresh->json('version');
        $this->withToken($token)->postJson('/api/v1/scores/save', $payload)->assertStatus(423);
    }

    public function test_parallel_score_api_is_assignment_scoped_and_locks_after_publication(): void
    {
        $school = $this->school();
        $teacher = $this->user($school['tenant'], 'subject_teacher');
        $unassignedTeacher = $this->user($school['tenant'], 'subject_teacher');
        $accountant = $this->user($school['tenant'], 'accountant');

        DB::table('school_settings')->insert([
            'tenant_id' => $school['tenant']->id,
            'key' => 'parallel_curriculum_enabled',
            'value' => '1',
            'group' => 'academic',
            'created_at' => now(),
            'updated_at' => now(),
        ]);

        $templateId = DB::table('assessment_templates')->insertGetId([
            'tenant_id' => $school['tenant']->id,
            'name' => 'Parallel 40/60',
            'status' => 'active',
            'created_at' => now(),
            'updated_at' => now(),
        ]);
        $componentId = DB::table('assessment_template_components')->insertGetId([
            'tenant_id' => $school['tenant']->id,
            'assessment_template_id' => $templateId,
            'name' => 'Continuous Assessment',
            'weight_percentage' => 40,
            'component_type' => 'continuous_assessment',
            'entry_mode' => 'manual',
            'sort_order' => 1,
            'created_at' => now(),
            'updated_at' => now(),
        ]);

        $curriculumId = DB::table('parallel_curricula')->insertGetId([
            'tenant_id' => $school['tenant']->id,
            'name' => 'Islamiyyah',
            'code' => 'ISL',
            'default_assessment_template_id' => $templateId,
            'is_active' => true,
            'created_at' => now(),
            'updated_at' => now(),
        ]);
        $parallelSubjectId = DB::table('parallel_curriculum_subjects')->insertGetId([
            'tenant_id' => $school['tenant']->id,
            'parallel_curriculum_id' => $curriculumId,
            'name' => 'Qur\'an',
            'code' => 'QRN',
            'is_active' => true,
            'created_at' => now(),
            'updated_at' => now(),
        ]);
        $parallelClassId = DB::table('parallel_curriculum_classes')->insertGetId([
            'tenant_id' => $school['tenant']->id,
            'parallel_curriculum_id' => $curriculumId,
            'assessment_template_id' => null,
            'name' => 'Mutawassitah 1',
            'code' => 'M1',
            'sort_order' => 1,
            'is_active' => true,
            'created_at' => now(),
            'updated_at' => now(),
        ]);
        DB::table('parallel_curriculum_class_subjects')->insert([
            'tenant_id' => $school['tenant']->id,
            'parallel_curriculum_class_id' => $parallelClassId,
            'parallel_curriculum_subject_id' => $parallelSubjectId,
            'teacher_id' => $teacher->id,
            'is_active' => true,
            'created_at' => now(),
            'updated_at' => now(),
        ]);
        DB::table('parallel_curriculum_enrolments')->insert([
            'tenant_id' => $school['tenant']->id,
            'parallel_curriculum_id' => $curriculumId,
            'parallel_curriculum_class_id' => $parallelClassId,
            'student_id' => $school['student']->id,
            'session_id' => $school['session']->id,
            'is_active' => true,
            'created_at' => now(),
            'updated_at' => now(),
        ]);
        DB::table('student_enrollments')->insert([
            'tenant_id' => $school['tenant']->id,
            'student_id' => $school['student']->id,
            'class_arm_id' => $school['class']->id,
            'session_id' => $school['session']->id,
            'term_id' => $school['term']->id,
            'start_date' => now()->toDateString(),
            'is_current' => true,
            'status' => 'active',
            'created_at' => now(),
            'updated_at' => now(),
        ]);

        $teacherToken = ApiToken::issue($teacher, 'parallel-score-teacher');
        $this->withToken($teacherToken)->getJson('/api/v1/parallel-scores/teaching')
            ->assertOk()
            ->assertJsonCount(1, 'assignments')
            ->assertJsonPath('assignments.0.workspace_type', 'parallel_curriculum')
            ->assertJsonPath('assignments.0.subject_name', 'Qur\'an');

        $this->withToken(ApiToken::issue($unassignedTeacher, 'parallel-score-other'))
            ->getJson('/api/v1/parallel-scores/teaching')
            ->assertOk()
            ->assertJsonCount(0, 'assignments');

        $this->withToken(ApiToken::issue($accountant, 'parallel-score-accountant'))
            ->getJson('/api/v1/parallel-scores/teaching')
            ->assertForbidden();

        $sheet = $this->withToken($teacherToken)->getJson(
            "/api/v1/parallel-scores/sheet?class_arm_id={$parallelClassId}&subject_id={$parallelSubjectId}"
        )->assertOk()
            ->assertJsonPath('workspace_type', 'parallel_curriculum')
            ->assertJsonPath('locked', false)
            ->assertJsonPath("assessment_types.0.id", $componentId);

        $payload = [
            'class_arm_id' => $parallelClassId,
            'subject_id' => $parallelSubjectId,
            'term_id' => $school['term']->id,
            'version' => $sheet->json('version'),
            'request_id' => '2199322b-7cc8-73de-a9f1-3e34cb662dde',
            'scores' => [
                $school['student']->id => [$componentId => 35],
            ],
        ];

        $this->withToken($teacherToken)->postJson('/api/v1/parallel-scores/save', $payload)
            ->assertOk()
            ->assertJsonPath('saved', 1);

        $this->assertDatabaseHas('parallel_curriculum_scores', [
            'student_id' => $school['student']->id,
            'parallel_curriculum_subject_id' => $parallelSubjectId,
            'assessment_template_component_id' => $componentId,
            'score' => 35,
        ]);

        ReportCardPublication::create([
            'tenant_id' => $school['tenant']->id,
            'class_arm_id' => $school['class']->id,
            'term_id' => $school['term']->id,
            'status' => 'published',
        ]);

        $lockedSheet = $this->withToken($teacherToken)->getJson(
            "/api/v1/parallel-scores/sheet?class_arm_id={$parallelClassId}&subject_id={$parallelSubjectId}"
        )->assertOk()
            ->assertJsonPath('locked', true)
            ->assertJsonPath("students.0.scores.{$componentId}.locked", true);

        $payload['version'] = $lockedSheet->json('version');
        $payload['request_id'] = '3199322b-7cc8-73de-a9f1-3e34cb662dde';
        $payload['scores'][$school['student']->id][$componentId] = 30;

        $this->withToken($teacherToken)->postJson('/api/v1/parallel-scores/save', $payload)
            ->assertUnprocessable();

        $this->assertDatabaseHas('parallel_curriculum_scores', [
            'student_id' => $school['student']->id,
            'parallel_curriculum_subject_id' => $parallelSubjectId,
            'assessment_template_component_id' => $componentId,
            'score' => 35,
        ]);
    }

    public function test_student_api_returns_published_parallel_curriculum_result_and_locks_source_scores(): void
    {
        $school = $this->school();
        $studentUser = $this->user($school['tenant'], 'student');
        $teacher = $this->user($school['tenant'], 'subject_teacher');
        $school['student']->update(['user_id' => $studentUser->id]);

        DB::table('school_settings')->insert([
            'tenant_id' => $school['tenant']->id,
            'key' => 'parallel_curriculum_enabled',
            'value' => '1',
            'group' => 'academic',
            'created_at' => now(),
            'updated_at' => now(),
        ]);

        $templateId = DB::table('assessment_templates')->insertGetId([
            'tenant_id' => $school['tenant']->id,
            'name' => 'Parallel 40/60',
            'status' => 'active',
            'created_at' => now(),
            'updated_at' => now(),
        ]);
        $caId = DB::table('assessment_template_components')->insertGetId([
            'tenant_id' => $school['tenant']->id,
            'assessment_template_id' => $templateId,
            'name' => 'CA',
            'weight_percentage' => 40,
            'component_type' => 'continuous_assessment',
            'entry_mode' => 'manual',
            'sort_order' => 1,
            'created_at' => now(),
            'updated_at' => now(),
        ]);
        $examId = DB::table('assessment_template_components')->insertGetId([
            'tenant_id' => $school['tenant']->id,
            'assessment_template_id' => $templateId,
            'name' => 'Exam',
            'weight_percentage' => 60,
            'component_type' => 'exam',
            'entry_mode' => 'manual',
            'sort_order' => 2,
            'created_at' => now(),
            'updated_at' => now(),
        ]);

        $curriculumId = DB::table('parallel_curricula')->insertGetId([
            'tenant_id' => $school['tenant']->id,
            'name' => 'Islamiyyah',
            'code' => 'ISL',
            'default_assessment_template_id' => $templateId,
            'is_active' => true,
            'created_at' => now(),
            'updated_at' => now(),
        ]);
        $subjectId = DB::table('parallel_curriculum_subjects')->insertGetId([
            'tenant_id' => $school['tenant']->id,
            'parallel_curriculum_id' => $curriculumId,
            'name' => 'Qur\'an',
            'code' => 'QRN',
            'is_active' => true,
            'created_at' => now(),
            'updated_at' => now(),
        ]);
        $classId = DB::table('parallel_curriculum_classes')->insertGetId([
            'tenant_id' => $school['tenant']->id,
            'parallel_curriculum_id' => $curriculumId,
            'name' => 'Mutawassitah 1',
            'code' => 'M1',
            'sort_order' => 1,
            'is_active' => true,
            'created_at' => now(),
            'updated_at' => now(),
        ]);

        DB::table('parallel_curriculum_class_subjects')->insert([
            'tenant_id' => $school['tenant']->id,
            'parallel_curriculum_class_id' => $classId,
            'parallel_curriculum_subject_id' => $subjectId,
            'teacher_id' => $teacher->id,
            'is_active' => true,
            'created_at' => now(),
            'updated_at' => now(),
        ]);
        DB::table('parallel_curriculum_enrolments')->insert([
            'tenant_id' => $school['tenant']->id,
            'parallel_curriculum_id' => $curriculumId,
            'parallel_curriculum_class_id' => $classId,
            'student_id' => $school['student']->id,
            'session_id' => $school['session']->id,
            'is_active' => true,
            'created_at' => now(),
            'updated_at' => now(),
        ]);
        DB::table('parallel_curriculum_scores')->insert([
            [
                'tenant_id' => $school['tenant']->id,
                'parallel_curriculum_id' => $curriculumId,
                'parallel_curriculum_class_id' => $classId,
                'student_id' => $school['student']->id,
                'parallel_curriculum_subject_id' => $subjectId,
                'assessment_template_component_id' => $caId,
                'term_id' => $school['term']->id,
                'session_id' => $school['session']->id,
                'entered_by' => $teacher->id,
                'score' => 35,
                'entered_at' => now(),
                'created_at' => now(),
                'updated_at' => now(),
            ],
            [
                'tenant_id' => $school['tenant']->id,
                'parallel_curriculum_id' => $curriculumId,
                'parallel_curriculum_class_id' => $classId,
                'student_id' => $school['student']->id,
                'parallel_curriculum_subject_id' => $subjectId,
                'assessment_template_component_id' => $examId,
                'term_id' => $school['term']->id,
                'session_id' => $school['session']->id,
                'entered_by' => $teacher->id,
                'score' => 48,
                'entered_at' => now(),
                'created_at' => now(),
                'updated_at' => now(),
            ],
        ]);

        DB::table('parallel_curriculum_grades')->insert([
            [
                'tenant_id' => $school['tenant']->id,
                'parallel_curriculum_id' => $curriculumId,
                'grade_letter' => 'A',
                'min_score' => 70,
                'max_score' => 100,
                'remark' => 'Excellent',
                'is_pass_grade' => true,
                'sort_order' => 1,
                'created_at' => now(),
                'updated_at' => now(),
            ],
            [
                'tenant_id' => $school['tenant']->id,
                'parallel_curriculum_id' => $curriculumId,
                'grade_letter' => 'F',
                'min_score' => 0,
                'max_score' => 69.99,
                'remark' => 'Needs improvement',
                'is_pass_grade' => false,
                'sort_order' => 2,
                'created_at' => now(),
                'updated_at' => now(),
            ],
        ]);

        DB::table('parallel_curriculum_report_publications')->insert([
            'tenant_id' => $school['tenant']->id,
            'parallel_curriculum_id' => $curriculumId,
            'parallel_curriculum_class_id' => $classId,
            'term_id' => $school['term']->id,
            'status' => 'published',
            'published_by' => $teacher->id,
            'published_at' => now(),
            'created_at' => now(),
            'updated_at' => now(),
        ]);

        $this->withToken(ApiToken::issue($studentUser, 'student-parallel-results'))
            ->getJson('/api/v1/student/results')
            ->assertOk()
            ->assertJsonCount(1, 'parallel_results')
            ->assertJsonPath('parallel_results.0.result_type', 'parallel_curriculum')
            ->assertJsonPath('parallel_results.0.curriculum', 'Islamiyyah')
            ->assertJsonPath('parallel_results.0.class_name', 'Mutawassitah 1')
            ->assertJsonPath('parallel_results.0.subjects.0.subject', 'Qur\'an')
            ->assertJsonPath('parallel_results.0.subjects.0.grade', 'A');

        $this->withToken(ApiToken::issue($teacher, 'teacher-parallel-lock'))
            ->getJson("/api/v1/parallel-scores/sheet?class_arm_id={$classId}&subject_id={$subjectId}")
            ->assertOk()
            ->assertJsonPath('locked', true)
            ->assertJsonPath("students.0.scores.{$caId}.locked", true);
    }

    public function test_mobile_report_service_returns_only_published_summaries(): void
    {
        $school = $this->school();
        TermlySummary::create([
            'tenant_id' => $school['tenant']->id, 'student_id' => $school['student']->id,
            'class_arm_id' => $school['class']->id, 'term_id' => $school['term']->id,
            'session_id' => $school['session']->id, 'total_score' => 70, 'final_average' => 70,
            'subjects_offered' => 1, 'subjects_failed' => 0, 'computed_at' => now(),
        ]);

        $this->assertCount(0, app(MobileReportCardService::class)->forStudent($school['student']));
        ReportCardPublication::create([
            'tenant_id' => $school['tenant']->id, 'class_arm_id' => $school['class']->id,
            'term_id' => $school['term']->id, 'status' => 'published',
        ]);
        $this->assertCount(1, app(MobileReportCardService::class)->forStudent($school['student']));
    }

    private function school(): array
    {
        $tenant = Tenant::create(['name' => 'Greenfield Academy', 'slug' => 'greenfield-'.uniqid(), 'status' => 'active']);
        $session = AcademicSession::create(['tenant_id' => $tenant->id, 'name' => '2026/2027', 'is_current' => true]);
        $term = Term::createQuietly(['tenant_id' => $tenant->id, 'session_id' => $session->id, 'name' => 'First Term', 'is_current' => true]);
        $level = ClassLevel::create(['tenant_id' => $tenant->id, 'name' => 'SS 2', 'section' => 'senior']);
        $class = ClassArm::create(['tenant_id' => $tenant->id, 'class_level_id' => $level->id, 'name' => 'A']);
        $subject = Subject::create(['tenant_id' => $tenant->id, 'name' => 'Biology', 'code' => 'BIO']);
        $student = Student::create([
            'tenant_id' => $tenant->id, 'current_class_arm_id' => $class->id, 'admission_number' => 'STU001',
            'first_name' => 'Amina', 'last_name' => 'Bello', 'status' => Student::STATUS_ACTIVE,
        ]);

        return compact('tenant', 'session', 'term', 'class', 'subject', 'student');
    }

    private function user(Tenant $tenant, string $role): User
    {
        return User::create([
            'tenant_id' => $tenant->id, 'name' => str($role)->headline().' '.uniqid(), 'role' => $role,
            'is_active' => true, 'employment_status' => User::STAFF_STATUS_ACTIVE,
        ]);
    }
}
