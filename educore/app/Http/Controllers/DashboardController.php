<?php

namespace App\Http\Controllers;

use App\Services\StudentAttendance;

use App\Models\Admission;
use App\Models\Announcement;
use App\Models\AttendanceRecord;
use App\Models\ClassArm;
use App\Models\Invoice;
use App\Models\PayrollPeriod;
use App\Models\SchoolExpense;
use App\Models\Student;
use App\Models\StudentRiskFlag;
use App\Models\User;
use App\Services\AcademicCycleService;
use App\Services\Scores\ScoreEntryProgress;
use Illuminate\Support\Facades\Auth;
use Illuminate\Support\Facades\DB;
use Carbon\Carbon;

class DashboardController extends Controller
{
    public function index()
    {
        $user = Auth::user();

        if ($user->is_super_admin) {
            return $this->superDashboard();
        }

        // Operational roles get purpose-built dashboards. Do this before the
        // generic student-directory test because legacy ROLE_ACCESS entries can
        // otherwise make these users inherit the school-wide admin dashboard.
        if ($user->roleKey() === 'admission_officer') {
            return $this->admissionOfficerDashboard();
        }

        if ($user->isAccountant() || in_array($user->roleKey(), ['bursar', 'finance_officer'], true)) {
            return $this->accountantDashboard();
        }

        // Staff self-service uses the unified portal shell and never receives
        // school-wide fee totals, all-student lists, or administration widgets.
        if (!$user->canAccessExactModule('students')) {
            return redirect()->route('staff.portal.dashboard');
        }

        return $this->schoolDashboard();
    }

    private function admissionOfficerDashboard()
    {
        $total = Admission::count();
        $stats = [
            'total' => $total,
            'pending' => Admission::where('status', 'pending')->count(),
            'shortlisted' => Admission::where('status', 'shortlisted')->count(),
            'admitted' => Admission::where('status', 'admitted')->count(),
            'rejected' => Admission::where('status', 'rejected')->count(),
            'withdrawn' => Admission::where('status', 'withdrawn')->count(),
            'this_month' => Admission::whereBetween('application_date', [now()->startOfMonth()->toDateString(), now()->endOfMonth()->toDateString()])->count(),
            'upcoming_interviews' => Admission::whereNotNull('interview_date')->whereDate('interview_date', '>=', today())->count(),
            'offers_pending' => Admission::where('status', 'admitted')->where(fn ($q) => $q->whereNull('offer_letter_sent')->orWhere('offer_letter_sent', false))->count(),
            'conversion_rate' => $total > 0 ? round((Admission::where('status', 'admitted')->count() / $total) * 100, 1) : 0,
        ];

        $recentApplications = Admission::with('applyingForClassLevel')
            ->latest('application_date')
            ->latest('id')
            ->limit(8)
            ->get();

        $upcomingInterviews = Admission::with('applyingForClassLevel')
            ->whereNotNull('interview_date')
            ->whereDate('interview_date', '>=', today())
            ->orderBy('interview_date')
            ->limit(6)
            ->get();

        $applicationsByClass = Admission::with('applyingForClassLevel')
            ->selectRaw('applying_for_class_level_id, COUNT(*) as total')
            ->groupBy('applying_for_class_level_id')
            ->orderByDesc('total')
            ->limit(8)
            ->get();

        return view('dashboard.admission-officer', compact(
            'stats', 'recentApplications', 'upcomingInterviews', 'applicationsByClass'
        ));
    }

    private function accountantDashboard()
    {
        $tenantId = (int) auth()->user()->tenant_id;
        $currentTerm = app(AcademicCycleService::class)->currentTermForTenant($tenantId);
        $invoiceQuery = Invoice::query()
            ->when($currentTerm, fn ($q) => $q->where('term_id', $currentTerm->id));

        $totalInvoiced = (clone $invoiceQuery)->sum('total_amount');
        $totalCollected = (clone $invoiceQuery)->sum('amount_paid');
        $totalOutstanding = max(0, $totalInvoiced - $totalCollected);

        $stats = [
            'invoiced' => $totalInvoiced,
            'collected' => $totalCollected,
            'outstanding' => $totalOutstanding,
            'collection_rate' => $totalInvoiced > 0 ? round(($totalCollected / $totalInvoiced) * 100, 1) : 0,
            'unpaid_invoices' => (clone $invoiceQuery)->where('status', 'unpaid')->count(),
            'partial_invoices' => (clone $invoiceQuery)->where('status', 'partially_paid')->count(),
            'overdue_invoices' => (clone $invoiceQuery)->where('status', '!=', 'paid')->whereNotNull('due_date')->whereDate('due_date', '<', today())->count(),
            'expenses_this_month' => SchoolExpense::whereBetween('expense_date', [now()->startOfMonth()->toDateString(), now()->endOfMonth()->toDateString()])->sum('amount'),
            'expenses_current_term' => $currentTerm ? SchoolExpense::where('term_id', $currentTerm->id)->sum('amount') : SchoolExpense::sum('amount'),
        ];

        $recentInvoices = Invoice::with('student')
            ->when($currentTerm, fn ($q) => $q->where('term_id', $currentTerm->id))
            ->latest('updated_at')
            ->limit(8)
            ->get();

        $recentExpenses = SchoolExpense::latest('expense_date')->latest('id')->limit(6)->get();
        $payrollPeriods = PayrollPeriod::latest('period_end')->latest('id')->limit(5)->get();
        $latestPayroll = $payrollPeriods->first();

        return view('dashboard.accountant', compact(
            'currentTerm', 'stats', 'recentInvoices', 'recentExpenses', 'payrollPeriods', 'latestPayroll'
        ));
    }

    private function schoolDashboard()
    {
        $tenantId = (int) auth()->user()->tenant_id;
        $currentTerm = app(AcademicCycleService::class)->currentTermForTenant($tenantId);

        // ── Core Stats ────────────────────────────────────────────────
        $totalStudents   = Student::where('status', Student::STATUS_ACTIVE)->count();
        $totalStaff      = User::activeStaff($tenantId)->count();
        $totalClasses    = ClassArm::count();

        // ── Fee Stats ─────────────────────────────────────────────────
        $totalInvoiced   = Invoice::when($currentTerm, fn($q) => $q->where('term_id', $currentTerm->id))->sum('total_amount');
        $totalCollected  = Invoice::when($currentTerm, fn($q) => $q->where('term_id', $currentTerm->id))->sum('amount_paid');
        $totalOutstanding= $totalInvoiced - $totalCollected;
        $collectionRate  = $totalInvoiced > 0 ? round(($totalCollected / $totalInvoiced) * 100, 1) : 0;

        // ── Attendance (today) ────────────────────────────────────────
        $today           = today()->toDateString();
        $todayAttendance = AttendanceRecord::sessionMarks()->whereDate('attendance_date', $today)->get();
        $presentToday    = $todayAttendance->where('status', 'present')->count();
        $absentToday     = $todayAttendance->where('status', '!=', 'present')->count();
        $attendanceRate = StudentAttendance::rate($presentToday, $presentToday + $absentToday);

        // ── Weekly Attendance Trend (last 7 days) ─────────────────────
        $attendanceTrend = AttendanceRecord::sessionMarks()->selectRaw(
            "DATE(attendance_date) as recorded_day, COUNT(*) as total, SUM(CASE WHEN status = 'present' THEN 1 ELSE 0 END) as present"
        )
        ->where('attendance_date', '>=', now()->subDays(6)->toDateString())
        ->groupByRaw('DATE(attendance_date)')
        ->orderBy('recorded_day')
        ->get()
        ->map(fn($r) => [
            'date'    => Carbon::parse($r->recorded_day)->format('D'),
            'rate'    => StudentAttendance::rate($r->present, $r->total),
            'present' => $r->present,
            'total'   => $r->total,
        ]);

        // ── Fee Collection Monthly Trend (last 6 months) ──────────────
        $invoiceQuery = Invoice::query();
        $month = $invoiceQuery->getConnection()->getDriverName() === 'sqlite'
            ? "strftime('%Y-%m', updated_at)"
            : "DATE_FORMAT(updated_at, '%Y-%m')";

        $feesTrend = $invoiceQuery->selectRaw("$month as paid_month, SUM(amount_paid) as collected")
        ->where('amount_paid', '>', 0)
        ->where('updated_at', '>=', now()->subMonths(5)->startOfMonth())
        ->groupBy('paid_month')
        ->orderBy('paid_month')
        ->get()
        ->map(fn($r) => [
            'label'     => Carbon::createFromFormat('!Y-m', $r->paid_month)->format('M'),
            'collected' => (float)$r->collected,
        ]);

        // ── Students by Class Level ───────────────────────────────────
        $attendanceByClass = $todayAttendance->groupBy('class_arm_id');
        $studentsByClass = ClassArm::with('classLevel')
            ->withCount(['students as student_count' => fn($q) => $q->where('status', Student::STATUS_ACTIVE)])
            ->whereRelation('students', 'status', Student::STATUS_ACTIVE)
            ->orderBy('class_level_id')
            ->get()
            ->map(function ($a) use ($attendanceByClass) {
                $records = $attendanceByClass->get($a->id, collect());
                $present = $records->where('status', 'present')->count();

                return [
                    'present' => $present,
                    'absent' => $records->count() - $present,
                    'rate' => StudentAttendance::rate($present, $records->count()),
                    'label' => optional($a->classLevel)->name . ' ' . $a->name,
                    'count' => $a->student_count,
                ];
            });

        // ── Enrollment Growth (last 6 months, cumulative active students) ──
        $enrollmentGrowth = collect(range(5, 0))->map(function ($monthsAgo) {
            $cutoff = now()->subMonths($monthsAgo)->endOfMonth();
            return [
                'label' => $cutoff->format('M'),
                'count' => Student::where('status', Student::STATUS_ACTIVE)
                    ->where('admission_date', '<=', $cutoff)
                    ->count(),
            ];
        });
        $enrollmentGrowthPct = null;
        if ($enrollmentGrowth->first()['count'] > 0) {
            $enrollmentGrowthPct = round(
                (($enrollmentGrowth->last()['count'] - $enrollmentGrowth->first()['count']) / $enrollmentGrowth->first()['count']) * 100,
                1
            );
        }
        $newAdmissionsThisMonth = Student::where('status', Student::STATUS_ACTIVE)
            ->whereMonth('admission_date', now()->month)
            ->whereYear('admission_date', now()->year)
            ->count();

        // ── Staff Growth (new hires this term vs total) ───────────────
        $newStaffThisTerm = $currentTerm
            ? User::activeStaff($tenantId)->where('employment_started_at', '>=', $currentTerm->start_date)->count()
            : 0;

        // ── Trial / Subscription Status ───────────────────────────────
        $tenant = auth()->user()->tenant;
        $isOnTrial = \App\Services\PricingService::isFree(\App\Services\PricingService::activeStudentCount($tenantId));
        $trialDaysLeft = 0;

        // ── Platform Broadcasts ───────────────────────────────────────
        $broadcasts = [];
        try {
            if (\Illuminate\Support\Facades\Schema::hasTable('platform_broadcasts')) {
                $tenantStatus = $tenant ? ($isOnTrial ? 'trial' : ($tenant->is_active ? 'active' : 'expired')) : 'active';
                $broadcasts = \Illuminate\Support\Facades\DB::table('platform_broadcasts')
                    ->whereIn('target', ['all', $tenantStatus])
                    ->where(fn($q) => $q->whereNull('expires_at')->orWhere('expires_at', '>=', now()))
                    ->whereNotExists(fn($q) => $q->from('platform_broadcast_dismissals')
                        ->whereColumn('broadcast_id', 'platform_broadcasts.id')
                        ->where('tenant_id', $tenantId))
                    ->orderByDesc('created_at')
                    ->get();
            }
        } catch (\Exception $e) {}

        // ── Risk Flags ────────────────────────────────────────────────
        $openRiskFlags = null;
        try {
            $openRiskFlags = StudentRiskFlag::where('status', 'open')
                ->when($currentTerm, fn($q) => $q->where('term_id', $currentTerm->id))
                ->selectRaw("risk_level, COUNT(*) as count")
                ->groupBy('risk_level')
                ->pluck('count', 'risk_level');
        } catch (\Exception $e) {}

        // ── Pending Admissions ────────────────────────────────────────
        $pendingAdmissions = 0;
        try {
            $pendingAdmissions = Admission::where('status', 'pending')->count();
        } catch (\Exception $e) {}

        // ── Recent Announcements ──────────────────────────────────────
        $announcements = [];
        try {
            $announcements = Announcement::latest()->limit(3)->get();
        } catch (\Exception $e) {}

        // ── Gender breakdown ──────────────────────────────────────────
        $genderBreakdown = Student::where('status', Student::STATUS_ACTIVE)
            ->selectRaw("IFNULL(gender,'unknown') as gender, COUNT(*) as count")
            ->groupBy('gender')
            ->pluck('count','gender');

        $scoreEntryProgress = null;
        if (Auth::user()->canAccessExactModule('scores')) {
            $classes = $currentTerm
                ? app(ScoreEntryProgress::class)->forClasses(ClassArm::get(), $currentTerm)
                : [];
            $scoreEntryProgress = [
                'entered' => array_sum(array_column($classes, 'entered')),
                'expected' => array_sum(array_column($classes, 'expected')),
            ];
        }

        $todayLessons = null;
        if (Auth::user()->canAccessModule('timetable')) {
            $todayLessons = $currentTerm?->session_id
                ? \App\Models\TimetablePeriod::with(['classArm.classLevel', 'subject', 'teacher'])
                    ->where('session_id', $currentTerm->session_id)
                    ->where('day_of_week', strtolower(now()->englishDayOfWeek))
                    ->orderBy('start_time')->orderBy('id')->limit(6)->get()
                : collect();
        }

        $staffAttendance = null;
        if (Auth::user()->canAccessModule('staff-attendance')) {
            $staffAttendance = [
                'recorded' => \App\Models\StaffAttendanceRecord::where('tenant_id', $tenantId)
                    ->whereDate('attendance_date', $today)
                    ->whereIn('status', ['early', 'present', 'late'])->count(),
                'pending' => \App\Models\StaffOfflineClockIn::where('tenant_id', $tenantId)->where('status', 'pending')->count()
                    + \App\Models\StaffProxyRequest::where('tenant_id', $tenantId)->where('status', 'pending')->count(),
            ];
        }

        $upcomingEvents = auth()->user()->canAccessModule('calendar')
            ? \App\Models\CalendarEvent::where('tenant_id', auth()->user()->tenant_id)
                ->whereDate('start_date', '>=', today())->orderBy('start_date')->orderBy('id')->limit(4)->get()
            : null;

        $recentActivity = collect();
        $dashboardUser = auth()->user();
        if ($dashboardUser->canManage('students')) {
            $createdAt = Student::where('tenant_id', $tenantId)->latest('created_at')->value('created_at');
            if ($createdAt) $recentActivity->push(['label' => 'Student record created', 'at' => $createdAt, 'url' => route('students.index')]);
        }
        if ($dashboardUser->canManage('attendance')) {
            $updatedAt = AttendanceRecord::where('tenant_id', $tenantId)->latest('updated_at')->value('updated_at');
            if ($updatedAt) $recentActivity->push(['label' => 'Attendance register updated', 'at' => $updatedAt, 'url' => route('attendance.index')]);
        }
        $recentActivity = $recentActivity->sortByDesc('at');

        return view('dashboard.index', compact(
            'staffAttendance',
            'scoreEntryProgress', 'todayLessons',
            'currentTerm', 'totalStudents', 'totalStaff', 'totalClasses',
            'totalInvoiced', 'totalCollected', 'totalOutstanding', 'collectionRate',
            'presentToday', 'absentToday', 'attendanceRate',
            'attendanceTrend', 'feesTrend', 'studentsByClass',
            'openRiskFlags', 'pendingAdmissions', 'announcements', 'genderBreakdown',
            'isOnTrial', 'trialDaysLeft', 'broadcasts',
            'enrollmentGrowth', 'enrollmentGrowthPct', 'newAdmissionsThisMonth', 'newStaffThisTerm', 'upcomingEvents', 'recentActivity'
        ));
    }

    private function superDashboard()
    {
        $hasPlatformPayments = \Illuminate\Support\Facades\Schema::hasTable('platform_payments');

        $stats = [
            'tenants'            => \App\Models\Tenant::count(),
            'active'             => \App\Models\Tenant::where('status', 'active')->count(),
            'expired'            => \App\Models\Tenant::where('status', 'subscription_expired')->count(),
            'suspended'          => \App\Models\Tenant::where('status', 'suspended')->count(),
            'pending'            => \App\Models\Tenant::where('status', 'pending')->count(),
            'total_students'     => Student::withoutTenantScope()->count(),
            'total_users'        => User::whereNotNull('tenant_id')->count(),
            'revenue_this_month' => $hasPlatformPayments ? DB::table('platform_payments')
                                      ->where('status', 'confirmed')
                                      ->whereMonth('paid_at', now()->month)
                                      ->whereYear('paid_at', now()->year)
                                      ->sum('amount') : 0,
            'revenue_total'      => $hasPlatformPayments ? DB::table('platform_payments')
                                      ->where('status', 'confirmed')
                                      ->sum('amount') : 0,
            'expiring_soon'      => \App\Models\Tenant::where('subscription_expires_at', '<=', now()->addDays(14))
                                          ->where('subscription_expires_at', '>=', now())
                                          ->count(),
        ];

        $recentTenants = \App\Models\Tenant::query()
            ->latest()
            ->limit(8)
            ->get();

        $recentPayments = $hasPlatformPayments ? DB::table('platform_payments')
            ->join('tenants', 'tenants.id', '=', 'platform_payments.tenant_id')
            ->select('platform_payments.*', 'tenants.name as school_name')
            ->orderByDesc('platform_payments.created_at')
            ->limit(6)
            ->get() : collect();

        $expiringTenants = \App\Models\Tenant::where('subscription_expires_at', '<=', now()->addDays(14))
            ->where('subscription_expires_at', '>=', now())
            ->orderBy('subscription_expires_at')
            ->get();

        return view('super.dashboard', compact('stats', 'recentTenants', 'recentPayments', 'expiringTenants'));
    }
}