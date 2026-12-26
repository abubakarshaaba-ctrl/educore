<?php

namespace App\Http\Controllers;

use App\Services\StudentAttendance;

use App\Models\AcademicSession;
use App\Models\AttendanceRecord;
use App\Models\ClassArm;
use App\Models\Student;
use App\Models\Term;
use App\Services\AcademicCycleService;
use App\Services\Notifications\ActivityEmailService;
use Illuminate\Support\Carbon;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Auth;
use Illuminate\Support\Facades\DB;
use Illuminate\Validation\Rule;

class AttendanceController extends Controller
{
    private const ATTENDANCE_STATUSES = ['present', 'absent'];

    private function tenantId(): int
    {
        return (int) auth()->user()->tenant_id;
    }

    // ---------------------------------------------------------------
    // ATTENDANCE DASHBOARD — Select class/date
    // ---------------------------------------------------------------
    public function index()
    {
        $user = auth()->user();

        // Admin-tier: sees all classes.
        // Form teachers: ONLY their assigned form class (form_tutor_id).
        // Subject teachers without form duty: no attendance (no 'attendance' module in their role).
        $isAdminTier = $user->canAccessExactModule('students') || $user->isSuperAdmin();
        if ($isAdminTier) {
            $classArms = ClassArm::with('classLevel')->get();
        } else {
            // A teacher can only mark attendance for the class they are FORM TUTOR of.
            // Teaching a subject here does not grant attendance rights for that class.
            $classArms = ClassArm::with('classLevel')
                ->where('form_tutor_id', $user->id)
                ->get();
        }
        $terms     = Term::with('session')->latest()->get();

        $currentTerm = $terms->first(fn ($term) => $term->is_current && (int) $term->tenant_id === (int) $this->tenantId());
        $termClosure = StudentAttendance::termClosure($currentTerm);
        $parallelFormClasses = collect();
        $parallelService = app(\App\Services\ParallelCurriculumService::class);
        if ($parallelService->enabledForTenant($this->tenantId())) {


            $parallelFormClasses = $parallelService
                ->formTeacherArmsForUser($user)
                ->map(function ($arm) use ($currentTerm): array {
                    $class = $arm->curriculumClass;
                    $curriculum = $class?->curriculum;
                    $operationsParameters = array_filter([
                        'parallel_curriculum_id' => $curriculum?->id,
                        'session_id' => $currentTerm?->session_id,
                        'term_id' => $currentTerm?->id,
                        'class_id' => $class?->id,
                        'arm_id' => $arm->id,
                        'date' => now()->toDateString(),
                    ]);

                    return [
                        'arm' => $arm,
                        'label' => trim(
                            ($curriculum?->name ?? 'Parallel Curriculum')
                            .' · '.($class?->name ?? 'Class')
                            .' '.$arm->name
                        ),
                        'attendance_url' => route(
                            'parallel-curriculum.operations.index',
                            $operationsParameters
                        ).'#learner-attendance',
                        'comments_url' => route(
                            'parallel-curriculum.form-teacher-comments.index',
                            array_filter([
                                'arm_id' => $arm->id,
                                'term_id' => $currentTerm?->id,
                            ])
                        ),
                    ];
                })
                ->values();
        }

        // Today's summary across all classes
        $todaySummary = AttendanceRecord::sessionMarks()->whereDate('attendance_date', today())
            ->selectRaw('status, COUNT(*) as count')
            ->groupBy('status')
            ->pluck('count', 'status');

        // ── Weekly trend (last 7 days) ───────────────────────────────
        $weeklyTrend = \App\Models\AttendanceRecord::sessionMarks()->selectRaw(
                "attendance_date, COUNT(*) as total, SUM(CASE WHEN status='present' THEN 1 ELSE 0 END) as present"
            )
            ->where('attendance_date', '>=', now()->subDays(6)->toDateString())
            ->groupBy('attendance_date')
            ->orderBy('attendance_date')
            ->get()
            ->map(fn($r) => [
                'date'    => \Carbon\Carbon::parse($r->attendance_date)->format('D d/m'),
                'rate'    => StudentAttendance::rate($r->present, $r->total),
                'present' => $r->present,
                'total'   => $r->total,
            ]);

        // ── Class breakdown (today) ────────────────────────────────────
        $classBreakdown = \App\Models\AttendanceRecord::sessionMarks()->whereDate('attendance_date', today())
            ->with('classArm.classLevel')
            ->selectRaw("class_arm_id, COUNT(*) as total, SUM(CASE WHEN status='present' THEN 1 ELSE 0 END) as present")
            ->groupBy('class_arm_id')
            ->get()
            ->map(fn($r) => [
                'class' => optional(optional($r->classArm)->classLevel)->name . ' ' . optional($r->classArm)->name,
                'rate'  => StudentAttendance::rate($r->present, $r->total),
                'present'=> $r->present,
                'total' => $r->total,
            ])->sortByDesc('rate');

        return view('attendance.index', compact(
            'termClosure', 'currentTerm',
            'weeklyTrend',
            'classBreakdown',
            'classArms',
            'terms',
            'todaySummary',
            'parallelFormClasses'
        ));
    }

    // ---------------------------------------------------------------
    // MARK ATTENDANCE — Daily sheet for a class
    // ---------------------------------------------------------------
    public function sheet(Request $request)
    {
        $request->validate([
            'class_arm_id' => ['required', Rule::exists('class_arms', 'id')->where('tenant_id', $this->tenantId())],
            'date'         => ['required', 'date_format:Y-m-d'],
        ]);

        $classArm = ClassArm::with('classLevel')->findOrFail($request->class_arm_id);

        // Non-admin staff: must be form tutor of this class.
        // Teaching a subject here does not grant attendance rights.
        $attendanceUser = auth()->user();
        if (!$attendanceUser->canAccessExactModule('students') && !$attendanceUser->isSuperAdmin()) {
            abort_if((int) $classArm->form_tutor_id !== (int) $attendanceUser->id, 403, 'You can only mark attendance for your assigned form class.');
        }

        $date     = $request->date;

        $term = Term::current()->where('tenant_id', $this->tenantId())->first();
        $roster = Student::where('current_class_arm_id', $classArm->id);
        StudentAttendance::checkDate($term, $date);
        StudentAttendance::roster($roster, $term, $classArm->id, $date);
        $students = $roster
                  ->where('status', Student::STATUS_ACTIVE)
                           ->orderBy('last_name')
                           ->get();

        // Load existing records for this date
        $existing = AttendanceRecord::whereIn('student_id', $students->pluck('id'))
                                    ->where('class_arm_id', $classArm->id)
                                    ->where('term_id', $term->id)
                                    ->whereDate('attendance_date', $date)
                                    ->get()
                                    ->keyBy('student_id');

        // Scope class arm selector in view: non-admin only sees their form class.
        $classArms = ($attendanceUser->canAccessExactModule('students') || $attendanceUser->isSuperAdmin())
            ? ClassArm::with('classLevel')->get()
            : ClassArm::with('classLevel')->where('form_tutor_id', $attendanceUser->id)->get();

        $currentTermId = $term?->id;
        return view('attendance.sheet', compact(
            'classArm', 'date', 'students', 'existing', 'classArms', 'currentTermId', 'term'
        ) + ['attendanceStatuses' => self::ATTENDANCE_STATUSES]);
    }

    // ---------------------------------------------------------------
    // SAVE ATTENDANCE (bulk)
    // ---------------------------------------------------------------
    public function save(Request $request)
    {
        $request->validate([
            'class_arm_id' => ['required', Rule::exists('class_arms', 'id')->where('tenant_id', $this->tenantId())],
            'date'         => ['required', 'date_format:Y-m-d'],
            'term_id'      => ['required', Rule::exists('terms', 'id')->where('tenant_id', $this->tenantId())],
            'attendance'   => ['required', 'array'],
            'attendance.*' => ['required', 'array:morning,afternoon'],
            'attendance.*.morning' => ['required', Rule::in(self::ATTENDANCE_STATUSES)],
            'attendance.*.afternoon' => ['required', Rule::in(self::ATTENDANCE_STATUSES)],
        ]);

        $classArm = ClassArm::findOrFail($request->class_arm_id);

        // Non-admin staff: must be form tutor of this class.
        $saveUser = auth()->user();
        if (!$saveUser->canAccessExactModule('students') && !$saveUser->isSuperAdmin()) {
            abort_if((int) $classArm->form_tutor_id !== (int) $saveUser->id, 403, 'You can only save attendance for your assigned form class.');
        }

        $term = Term::where('tenant_id', $this->tenantId())->findOrFail($request->term_id);
        StudentAttendance::checkDate($term, $request->date);
        $allowedStudentIds = StudentAttendance::roster(
            Student::where('current_class_arm_id', $classArm->id), $term, $classArm->id, $request->date
        )
            ->where('status', Student::STATUS_ACTIVE)
            ->pluck('id')
            ->map(fn ($id) => (int) $id)
            ->all();

        $notificationCandidates = [];

        DB::transaction(function () use ($request, $allowedStudentIds, &$notificationCandidates) {
            $attendanceDate = Carbon::parse($request->date)->startOfDay();

            foreach ($request->attendance as $studentId => $marks) {
                $status = $marks['morning'];
                $afternoon = $marks['afternoon'];
                $studentId = (int) $studentId;
                abort_unless(in_array($studentId, $allowedStudentIds, true), 403);

                $existing = AttendanceRecord::where('student_id', $studentId)
                    ->whereDate('attendance_date', $attendanceDate)
                    ->first();
                abort_if($existing && ((int) $existing->term_id !== (int) $request->term_id
                    || (int) $existing->class_arm_id !== (int) $request->class_arm_id),
                    409, 'This register already belongs to another term or class.');
                $notify = ($existing ?? new AttendanceRecord())->newlyAbsent($status, $afternoon);
                $attributes = [
                    'class_arm_id' => $request->class_arm_id,
                    'term_id'      => $request->term_id,
                    'status'       => $status,
                    'afternoon_status' => $afternoon,
                    'marked_by'    => Auth::id(),
                ];

                if ($existing) {
                    $existing->update($attributes);
                } else {
                    AttendanceRecord::updateOrCreate([
                        'student_id'      => $studentId,
                        'attendance_date' => $attendanceDate,
                    ], $attributes);
                }

                if ($notify) {
                    $notificationCandidates[] = [
                        'student_id' => $studentId,
                        'status' => 'absent',
                        'session' => $status === $afternoon ? 'both sessions' : ($status === 'absent' ? 'the morning' : 'the afternoon'),
                    ];
                }
            }
        });

        if ($notificationCandidates !== []) {
            $students = Student::with(['guardians', 'tenant'])
                ->whereIn('id', collect($notificationCandidates)->pluck('student_id')->unique())
                ->get()
                ->keyBy('id');
            $emailService = app(ActivityEmailService::class);

            foreach ($notificationCandidates as $candidate) {
                $student = $students->get($candidate['student_id']);
                if ($student) {
                    $emailService->notifyAttendanceStatus($student, $candidate['status'], $request->date, $candidate['session']);
                }
            }
        }

        return back()->with('success', 'Attendance saved for ' . date('d M Y', strtotime($request->date)) . '.');
    }

    // ---------------------------------------------------------------
    // ATTENDANCE REPORT — Monthly/term summary per class
    // ---------------------------------------------------------------
    public function report(Request $request)
    {
        $reportUser = auth()->user();
        $isAdminTier = $reportUser->canAccessExactModule('students') || $reportUser->isSuperAdmin();
        $classArms = $isAdminTier
            ? ClassArm::with('classLevel')->get()
            : ClassArm::with('classLevel')->where('form_tutor_id', $reportUser->id)->get();
        $terms     = Term::with('session')->latest()->get();

        if (!$request->filled('class_arm_id') || !$request->filled('term_id')) {
            return view('attendance.report', compact('classArms', 'terms'));
        }

        $request->validate([
            'class_arm_id' => [Rule::exists('class_arms', 'id')->where('tenant_id', $this->tenantId())],
            'term_id'      => [Rule::exists('terms', 'id')->where('tenant_id', $this->tenantId())],
        ]);

        $classArm = ClassArm::with('classLevel')->findOrFail($request->class_arm_id);

        if (!$isAdminTier) {
            abort_if($classArm->form_tutor_id !== $reportUser->id, 403, 'You can only view the attendance report for your assigned form class.');
        }

        $term     = Term::where('tenant_id', $this->tenantId())->findOrFail($request->term_id);

        $students = Student::where('current_class_arm_id', $classArm->id)
                  ->where('status', Student::STATUS_ACTIVE)
                           ->orderBy('last_name')
                           ->get();

        // Get all attendance records for this class/term
        $records = AttendanceRecord::sessionMarks()->whereIn('student_id', $students->pluck('id'))
                                   ->where('class_arm_id', $classArm->id)
                                   ->where('term_id', $term->id)
                                   ->get();

        $gaps = StudentAttendance::gaps($this->tenantId(), $classArm->id, $term, $students);

        // Build summary per student
        $summary = $students->map(function ($student) use ($records, $gaps) {
            $studentRecords = $records->where('student_id', $student->id);
            $present  = $studentRecords->where('status', 'present')->count();
            $absent   = $studentRecords->where('status', 'absent')->count();
            $rate     = StudentAttendance::rate($present, $present + $absent);

            return [
                'student'    => $student,
                'present'    => $present,
                'absent'     => $absent,
                'school_days'=> $present + $absent,
                'unmarked' => $gaps['missing'][$student->id] ?? 0,
                'rate'       => $rate,
            ];
        })->sortByDesc('rate');

        return view('attendance.report', compact(
            'classArms', 'terms', 'classArm', 'term', 'summary', 'gaps'
        ));
    }

    // ---------------------------------------------------------------
    // STUDENT ATTENDANCE HISTORY
    // ---------------------------------------------------------------
    public function studentHistory(Request $request, Student $student)
    {
        $terms   = Term::with('session')->latest()->get();
        $termId  = $request->term_id ?? app(AcademicCycleService::class)->currentTermForTenant($this->tenantId())?->id;

        $records = AttendanceRecord::sessionMarks()->where('student_id', $student->id)
                                   ->when($termId, fn($q) => $q->where('term_id', $termId))
                                   ->orderBy('attendance_date', 'desc')
                                   ->get();

        $stats = [
            'present' => $records->where('status', 'present')->count(),
            'absent'  => $records->where('status', 'absent')->count(),
            'total'   => $records->count(),
        ];

        $stats['rate'] = StudentAttendance::rate($stats['present'], $stats['total']);

        return view('attendance.student', compact('student', 'records', 'stats', 'terms', 'termId'));
    }
}
