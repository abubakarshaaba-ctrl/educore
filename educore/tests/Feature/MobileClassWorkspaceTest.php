<?php

namespace Tests\Feature;

use App\Models\AcademicSession;
use App\Models\ApiToken;
use App\Models\ClassArm;
use App\Models\ClassArmSubject;
use App\Models\ClassLevel;
use App\Models\Student;
use App\Models\Subject;
use App\Models\Tenant;
use App\Models\Term;
use App\Models\User;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;
use App\Services\StudentAttendance;
use Illuminate\Support\Facades\DB;
use Illuminate\Validation\ValidationException;
use Tests\TestCase;

class MobileClassWorkspaceTest extends TestCase
{
    protected function setUp(): void
    {
        parent::setUp();

        if (config('database.default') !== 'sqlite' || config('database.connections.sqlite.database') !== ':memory:') {
            $this->markTestSkipped('Mobile class workspace tests require sqlite :memory:.');
        }

        foreach ([
            'calendar_events', 'student_enrollments', 'guardian_student', 'guardians', 'mobile_idempotency_keys', 'api_tokens', 'attendance_records', 'class_arm_subjects', 'students', 'subjects',
            'class_arms', 'academic_tracks', 'class_levels', 'terms', 'academic_sessions', 'users', 'tenants',
        ] as $table) {
            Schema::dropIfExists($table);
        }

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
        $this->createIdempotencyTable();
        Schema::create('academic_sessions', function (Blueprint $table): void {
            $table->id();
            $table->unsignedBigInteger('tenant_id');
            $table->string('name');
            $table->boolean('is_current')->default(false);
            $table->timestamps();
        });
        Schema::create('calendar_events', function (Blueprint $table): void {
            $table->unsignedBigInteger('tenant_id');
            $table->string('type');
            $table->date('start_date');
            $table->date('end_date')->nullable();
        });
        Schema::create('student_enrollments', function (Blueprint $table): void {
            foreach (['student_id', 'tenant_id', 'class_arm_id', 'session_id'] as $column) {
                $table->unsignedBigInteger($column);
            }
            $table->date('start_date')->nullable();
            $table->date('end_date')->nullable();
        });
        Schema::create('terms', function (Blueprint $table): void {
            $table->date('start_date')->nullable();
            $table->date('end_date')->nullable();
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
        Schema::create('academic_tracks', function (Blueprint $table): void {
            $table->id();
            $table->unsignedBigInteger('tenant_id')->nullable();
            $table->string('name');
            $table->string('slug')->nullable();
            $table->string('section')->nullable();
            $table->boolean('is_active')->default(true);
            $table->integer('sort_order')->default(0);
            $table->timestamps();
        });
        Schema::create('class_arms', function (Blueprint $table): void {
            $table->id();
            $table->unsignedBigInteger('tenant_id');
            $table->unsignedBigInteger('class_level_id');
            $table->unsignedBigInteger('academic_track_id')->nullable();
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
            $table->unsignedBigInteger('term_id')->nullable();
            $table->boolean('is_active')->default(true);
            $table->timestamps();
        });
        Schema::create('students', function (Blueprint $table): void {
            $table->id();
            $table->unsignedBigInteger('tenant_id');
            $table->unsignedBigInteger('current_class_arm_id')->nullable();
            $table->string('admission_number');
            $table->string('first_name')->nullable();
            $table->string('middle_name')->nullable();
            $table->string('last_name')->nullable();
            $table->string('gender')->nullable();
            $table->date('date_of_birth')->nullable();
            $table->date('admission_date')->nullable();
            $table->string('status')->default('active');
            $table->timestamps();
            $table->softDeletes();
        });
        Schema::create('guardians', function (Blueprint $table): void {
            $table->id();
            $table->unsignedBigInteger('tenant_id');
            $table->unsignedBigInteger('user_id')->nullable();
            $table->softDeletes();
        });
        Schema::create('guardian_student', function (Blueprint $table): void {
            $table->unsignedBigInteger('guardian_id');
            $table->unsignedBigInteger('student_id');
            $table->boolean('is_primary_contact')->default(false);
            $table->timestamps();
        });
        Schema::create('attendance_records', function (Blueprint $table): void {
            $table->id();
            $table->unsignedBigInteger('tenant_id');
            $table->unsignedBigInteger('student_id');
            $table->unsignedBigInteger('class_arm_id');
            $table->unsignedBigInteger('term_id');
            $table->unsignedBigInteger('marked_by')->nullable();
            $table->date('attendance_date');
            $table->string('afternoon_status')->nullable();
            $table->string('status');
            $table->string('remark')->nullable();
            $table->timestamps();
            $table->unique(['tenant_id', 'student_id', 'attendance_date']);
        });
    }

    public function test_form_tutor_and_subject_assignment_are_merged_into_one_class(): void
    {
        [$tenant, $session] = $this->school('greenfield');
        $teacher = $this->user($tenant, 'form_subject_teacher');
        $classArm = $this->classArm($tenant, $teacher);
        $subject = Subject::create(['tenant_id' => $tenant->id, 'name' => 'Biology', 'code' => 'BIO']);
        ClassArmSubject::create([
            'tenant_id' => $tenant->id,
            'class_arm_id' => $classArm->id,
            'subject_id' => $subject->id,
            'teacher_id' => $teacher->id,
            'session_id' => $session->id,
        ]);
        $this->student($tenant, $classArm, 'STU001');

        $this->withToken(ApiToken::issue($teacher, 'class-test'))
            ->getJson('/api/v1/classes')
            ->assertOk()
            ->assertJsonCount(1, 'classes')
            ->assertJsonPath('classes.0.id', $classArm->id)
            ->assertJsonPath('classes.0.roles.0', 'form_tutor')
            ->assertJsonPath('classes.0.roles.1', 'subject_teacher')
            ->assertJsonPath('classes.0.students_count', 1)
            ->assertJsonPath('classes.0.capabilities.mark_attendance', true);
    }

    public function test_subject_teacher_can_read_students_but_cannot_mark_attendance(): void
    {
        [$tenant, $session] = $this->school('subject-school');
        $formTutor = $this->user($tenant, 'form_teacher');
        $subjectTeacher = $this->user($tenant, 'subject_teacher');
        $classArm = $this->classArm($tenant, $formTutor);
        $student = $this->student($tenant, $classArm, 'STU002');
        $subject = Subject::create(['tenant_id' => $tenant->id, 'name' => 'Mathematics', 'code' => 'MTH']);
        ClassArmSubject::create([
            'tenant_id' => $tenant->id,
            'class_arm_id' => $classArm->id,
            'subject_id' => $subject->id,
            'teacher_id' => $subjectTeacher->id,
            'session_id' => $session->id,
        ]);
        $token = ApiToken::issue($subjectTeacher, 'subject-test');

        $this->withToken($token)
            ->getJson("/api/v1/classes/{$classArm->id}/students")
            ->assertOk()
            ->assertJsonPath('students.0.id', $student->id)
            ->assertJsonPath('class.capabilities.mark_attendance', false);

        $this->withToken($token)
            ->getJson("/api/v1/classes/{$classArm->id}/attendance")
            ->assertForbidden();
    }

    public function test_assigned_form_teacher_can_load_and_save_own_class_attendance(): void
    {
        [$tenant] = $this->school('form-attendance-school');
        $formTeacher = $this->user($tenant, 'form_teacher');
        $classArm = $this->classArm($tenant, $formTeacher);
        $student = $this->student($tenant, $classArm, 'FORM001');
        $token = ApiToken::issue($formTeacher, 'form-attendance-test');

        $this->withToken($token)
            ->getJson("/api/v1/classes/{$classArm->id}/attendance?date=".today()->toDateString())
            ->assertOk()
            ->assertJsonPath('capabilities.save', true)
            ->assertJsonPath('students.0.id', $student->id);

        $this->withToken($token)->postJson("/api/v1/classes/{$classArm->id}/attendance", [
            'date' => today()->toDateString(),
            'version' => 'empty',
            'request_id' => '2199322b-7cc8-73de-a9f1-3e34cb662dde',
            'records' => [[
                'student_id' => $student->id,
                'status' => 'present',
                'afternoon_status' => 'absent',
            ]],
        ])->assertOk()->assertJsonPath('saved', 1);
    }

    public function test_both_marks_are_required_and_corrections_replace_the_same_daily_row(): void
    {
        [$tenant] = $this->school('two-marks');
        $teacher = $this->user($tenant, 'form_teacher');
        $arm = $this->classArm($tenant, $teacher);
        $student = $this->student($tenant, $arm, 'PAIR001');
        $token = ApiToken::issue($teacher, 'paired-register');
        $url = "/api/v1/classes/{$arm->id}/attendance";
        $date = today()->toDateString();
        $version = 'empty';
        foreach ([['late', 'present'], ['present', 'excused'], ['present', null], [null, 'absent']] as [$am, $pm]) {
            $this->withToken($token)->postJson($url, [
                'date' => $date,
                'records' => [array_filter(['student_id' => $student->id, 'status' => $am, 'afternoon_status' => $pm])],
            ])->assertUnprocessable();
        }
        $this->assertDatabaseCount('attendance_records', 0);
        foreach ([
            ['present', 'present', 2], ['present', 'absent', 1],
            ['absent', 'present', 1], ['absent', 'absent', 0],
        ] as [$am, $pm, $present]) {
            $response = $this->withToken($token)->postJson($url, [
                'date' => $date, 'version' => $version,
                'records' => [['student_id' => $student->id, 'status' => $am, 'afternoon_status' => $pm]],
            ])->assertOk()->assertJsonPath('summary.present', $present)
                ->assertJsonPath('summary.absent', 2 - $present);
            $this->assertDatabaseCount('attendance_records', 1);
            $this->withToken($token)->getJson($url.'?date='.$date)
                ->assertOk()->assertJsonPath('students.0.status', $am)
                ->assertJsonPath('students.0.afternoon_status', $pm);
            $version = $response->json('version');
        }
    }

    public function test_unmarked_sessions_do_not_reduce_the_report_rate(): void
    {
        [$tenant, $session] = $this->school('coverage');
        $term = Term::where('tenant_id', $tenant->id)->firstOrFail();
        $arm = $this->classArm($tenant, null);
        $a = $this->student($tenant, $arm, 'A');
        $b = $this->student($tenant, $arm, 'B');
        $students = collect([$a, $b]);
        $base = ['tenant_id' => $tenant->id, 'term_id' => $term->id, 'class_arm_id' => $arm->id];
        foreach (range(1, 5) as $day) {
            foreach ($students as $student) {
                if ($student->id === $b->id && $day === 1) {
                    continue;
                }
                DB::table('attendance_records')->insert($base + [
                    'student_id' => $student->id, 'attendance_date' => "2026-06-0{$day}",
                    'status' => 'present', 'afternoon_status' => 'present',
                ]);
            }
        }
        $reports = fn () => StudentAttendance::reports($tenant->id, $arm->id, $term->id);
        $gaps = fn () => StudentAttendance::gaps($tenant->id, $arm->id, $term, $students);
        $this->assertSame(100.0, $reports()[$b->id]['rate']);
        $this->assertSame(8, $reports()[$b->id]['days_open']);
        $this->assertSame([$b->id => 2], $gaps()['missing']);
        DB::table('student_enrollments')->insert([
            'tenant_id' => $tenant->id, 'student_id' => $b->id, 'session_id' => $session->id,
            'class_arm_id' => $arm->id, 'start_date' => '2026-06-03',
        ]);
        $this->assertSame([], $gaps()['missing']);
        $this->assertSame(6, $reports()[$b->id]['days_open']);
        DB::table('calendar_events')->insert([
            'tenant_id' => $tenant->id, 'type' => 'holiday', 'start_date' => '2026-06-03', 'end_date' => '2026-06-04',
        ]);
        $this->assertSame(2, $reports()[$b->id]['days_open']);
        $this->assertSame(6, $reports()[$a->id]['days_open']);
        $this->expectException(ValidationException::class);
        StudentAttendance::checkDate($term, '2026-06-04');
    }

    public function test_out_of_term_date_is_rejected_even_if_it_is_in_the_past(): void
    {
        $this->travelTo(\Illuminate\Support\Carbon::parse('2025-12-12 12:00'));
        $term = new Term(['is_current' => true, 'start_date' => '2025-09-01', 'end_date' => '2025-12-12']);
        StudentAttendance::checkDate($term, '2025-09-01');
        StudentAttendance::checkDate($term, '2025-12-12');
        $this->expectException(ValidationException::class);
        StudentAttendance::checkDate($term, '2025-12-13');
    }

    public function test_date_picker_only_accepts_school_days_in_an_active_term(): void
    {
        $this->travelTo(\Illuminate\Support\Carbon::parse('2026-10-07 12:00'));
        $term = new Term(['tenant_id' => 1, 'is_current' => true, 'start_date' => '2026-09-14', 'end_date' => '2026-12-13']);
        $this->assertNull(StudentAttendance::closureReason($term, '2026-09-14'));
        $this->assertNull(StudentAttendance::closureReason($term, '2026-10-07'));
        $this->assertNotNull(StudentAttendance::closureReason(null, '2026-10-07'));
        $this->assertNotNull(StudentAttendance::closureReason($term, '2026-09-11'));
        $this->assertNotNull(StudentAttendance::closureReason($term, '2026-10-08'));
        DB::table('calendar_events')->insert(['tenant_id' => 1, 'type' => 'holiday', 'start_date' => '2026-10-01']);
        $this->assertNotNull(StudentAttendance::closureReason($term, '2026-10-01'));
        $term->is_current = false;
        $this->assertNotNull(StudentAttendance::closureReason($term, '2026-10-07'));
    }

    public function test_teacher_can_correct_an_ended_current_term_but_cannot_mark_outside_it(): void
    {
        [$tenant] = $this->school('term-limits');
        $teacher = $this->user($tenant, 'form_teacher');
        $arm = $this->classArm($tenant, $teacher);
        $student = $this->student($tenant, $arm, 'TERM001');
        $token = ApiToken::issue($teacher, 'dated-register');
        $url = "/api/v1/classes/{$arm->id}/attendance";
        $date = today()->subDay()->toDateString();
        DB::table('terms')->where('tenant_id', $tenant->id)->update(['end_date' => $date]);
        foreach (['absent', 'present'] as $mark) {
            $payload = [
                'date' => $date,
                'records' => [['student_id' => $student->id, 'status' => 'present', 'afternoon_status' => $mark]],
            ];
            $this->withToken($token)->postJson($url, $payload)->assertOk();
            $this->withToken($token)->getJson($url.'?date='.$date)->assertOk()->assertJsonPath('students.0.afternoon_status', $mark);
        }
        $this->assertDatabaseCount('attendance_records', 1);
        $outside = today()->toDateString();
        $this->withToken($token)->getJson($url.'?date='.$outside)->assertUnprocessable()->assertJsonValidationErrors('date');
        $this->withToken($token)->postJson($url, ['date' => $outside] + $payload)->assertUnprocessable()->assertJsonValidationErrors('date');
        $this->assertDatabaseCount('attendance_records', 1);

        DB::table('terms')->where('tenant_id', $tenant->id)->update(['is_current' => false]);
        $this->withToken($token)->getJson($url.'?date='.$date)->assertUnprocessable()->assertJsonValidationErrors('date');
        $this->withToken($token)->postJson($url, $payload)->assertUnprocessable();
    }

    public function test_register_counts_a_split_week_and_keeps_legacy_daily_marks_single(): void
    {
        $base = ['tenant_id' => 1, 'class_arm_id' => 1, 'term_id' => 1, 'student_id' => 1];
        $table = \Illuminate\Support\Facades\DB::table('attendance_records');
        foreach (range(1, 5) as $day) {
            $table->insert($base + [
                'attendance_date' => "2026-06-0{$day}",
                'status' => $day === 3 ? 'absent' : 'present',
                'afternoon_status' => 'present',
            ]);
        }
        $query = fn () => \App\Models\AttendanceRecord::withoutTenantScope()->sessionMarks()->where('tenant_id', 1);
        $this->assertSame(10, $query()->countRegisterSessions());
        $this->assertSame(9, $query()->where('status', 'present')->count());
        $this->assertSame('morning', $query()->where('status', 'absent')->first()->mark_session);
        $table->insert($base + ['attendance_date' => '2026-05-29', 'status' => 'late']);
        $this->assertSame(11, $query()->countRegisterSessions());
        $this->assertSame('present', $query()->where('mark_session', 'daily')->first()->status);
        $this->assertDatabaseHas('attendance_records', ['status' => 'late', 'afternoon_status' => null]);
    }

    public function test_administrator_can_save_attendance_and_stale_version_is_rejected(): void
    {
        [$tenant] = $this->school('admin-school');
        $administrator = $this->user($tenant, 'admin');
        $classArm = $this->classArm($tenant, null);
        $student = $this->student($tenant, $classArm, 'STU003');
        $token = ApiToken::issue($administrator, 'admin-test');

        $this->withToken($token)
            ->getJson("/api/v1/classes/{$classArm->id}/attendance?date=".today()->toDateString())
            ->assertOk()
            ->assertJsonPath('version', 'empty');

        $payload = [
            'date' => today()->toDateString(),
            'version' => 'empty',
            'request_id' => '0199322b-7cc8-73de-a9f1-3e34cb662dde',
            'records' => [[
                'student_id' => $student->id,
                'status' => 'present',
                'afternoon_status' => 'absent',
                'remark' => null,
            ]],
        ];

        $this->withToken($token)
            ->postJson("/api/v1/classes/{$classArm->id}/attendance", $payload)
            ->assertOk()
            ->assertJsonPath('saved', 1)
            ->assertJsonPath('summary.present', 1)
            ->assertJsonPath('request_id', $payload['request_id']);

        $this->withToken($token)
            ->postJson("/api/v1/classes/{$classArm->id}/attendance", $payload)
            ->assertOk()
            ->assertJsonPath('request_id', $payload['request_id'])
            ->assertJsonPath('summary.present', 1);

        $payload['records'][0]['status'] = 'absent';
        $this->withToken($token)->postJson("/api/v1/classes/{$classArm->id}/attendance", $payload)
            ->assertUnprocessable();

        $payload['request_id'] = '1199322b-7cc8-73de-a9f1-3e34cb662dde';
        $this->withToken($token)->postJson("/api/v1/classes/{$classArm->id}/attendance", $payload)
            ->assertConflict()->assertJsonPath('message', 'Attendance changed on the server. Reload the sheet before saving your draft.');
    }

    public function test_class_from_another_tenant_is_not_visible(): void
    {
        [$tenantA] = $this->school('school-a');
        [$tenantB] = $this->school('school-b');
        $adminA = $this->user($tenantA, 'admin');
        $classB = $this->classArm($tenantB, null);

        $this->withToken(ApiToken::issue($adminA, 'tenant-test'))
            ->getJson("/api/v1/classes/{$classB->id}")
            ->assertNotFound();
    }

    private function school(string $slug): array
    {
        $tenant = Tenant::create(['name' => str($slug)->headline(), 'slug' => $slug, 'status' => 'active']);
        $session = AcademicSession::create([
            'tenant_id' => $tenant->id,
            'name' => '2026/2027',
            'is_current' => true,
        ]);
        Term::createQuietly([
            'tenant_id' => $tenant->id,
            'session_id' => $session->id,
            'name' => 'First Term',
            'start_date' => today()->subYears(2),
            'end_date' => today()->addYears(2),
            'is_current' => true,
        ]);

        return [$tenant, $session];
    }

    private function user(Tenant $tenant, string $role): User
    {
        return User::create([
            'tenant_id' => $tenant->id,
            'name' => str($role)->headline().' '.uniqid(),
            'role' => $role,
            'is_active' => true,
            'employment_status' => User::STAFF_STATUS_ACTIVE,
        ]);
    }

    private function classArm(Tenant $tenant, ?User $formTutor): ClassArm
    {
        $level = ClassLevel::create([
            'tenant_id' => $tenant->id,
            'name' => 'SS 2',
            'section' => 'senior',
        ]);

        return ClassArm::create([
            'tenant_id' => $tenant->id,
            'class_level_id' => $level->id,
            'form_tutor_id' => $formTutor?->id,
            'name' => 'A',
        ]);
    }

    private function student(Tenant $tenant, ClassArm $classArm, string $admissionNumber): Student
    {
        return Student::create([
            'tenant_id' => $tenant->id,
            'current_class_arm_id' => $classArm->id,
            'admission_number' => $admissionNumber,
            'first_name' => 'Amina',
            'last_name' => 'Bello',
            'gender' => 'female',
            'status' => Student::STATUS_ACTIVE,
        ]);
    }

    private function createIdempotencyTable(): void
    {
        Schema::create('mobile_idempotency_keys', function (Blueprint $table): void {
            $table->id(); $table->unsignedBigInteger('tenant_id'); $table->unsignedBigInteger('user_id');
            $table->string('scope', 100); $table->uuid('request_id'); $table->char('request_hash', 64);
            $table->string('status', 20)->default('processing'); $table->longText('response_json')->nullable();
            $table->timestamps(); $table->unique(['user_id', 'scope', 'request_id']);
        });
    }
}
