<?php

namespace App\Http\Controllers\Portal;

use App\Http\Controllers\Controller;
use App\Models\Announcement;
use App\Models\MessageThread;
use App\Models\MessageThreadReply;
use App\Models\PayrollItem;
use App\Models\PayrollPeriod;
use App\Models\StaffAttendanceRecord;
use App\Models\Term;
use App\Models\TimetablePeriod;
use App\Services\AcademicCycleService;
use Barryvdh\DomPDF\Facade\Pdf;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Auth;
use Illuminate\Support\Facades\Schema;

class StaffPortalController extends Controller
{
    // ── Dashboard ─────────────────────────────────────────────────────
    public function dashboard()
    {
        $user   = Auth::user();
        $tenant = $user->tenant;

        $currentTerm = app(AcademicCycleService::class)->currentTermForTenant((int) $user->tenant_id);

        // Last 3 payroll items for this staff member
        $recentPayroll = PayrollItem::where('staff_id', $user->id)
            ->with('period')
            ->latest()
            ->limit(3)
            ->get();

        // This term's timetable if user is a teacher
        $timetable = collect();
        if (Schema::hasTable('timetable_periods')) {
            $timetable = TimetablePeriod::where('teacher_id', $user->id)
                ->with(['subject', 'classArm.classLevel'])
                ->orderBy('day_of_week')
                ->orderBy('start_time')
                ->get()
                ->groupBy(fn($p) => ucfirst($p->day_of_week));
        }

        // Recent attendance for this staff
        $attendance = collect();
        if (Schema::hasTable('staff_attendance_records')) {
            $attendance = StaffAttendanceRecord::where('user_id', $user->id)
                ->latest()
                ->limit(10)
                ->get();
        }

        // School announcements targeted at staff/all
        $announcements = Announcement::where('tenant_id', $tenant->id)
            ->where('is_published', true)
            ->whereIn('audience', ['all', 'staff'])
            ->latest(Schema::hasColumn('announcements', 'publish_date') ? 'publish_date' : 'created_at')
            ->limit(5)
            ->get();

        $latestPayslip = $recentPayroll->first();

        return view('portal.staff.dashboard', compact(
            'user', 'tenant', 'currentTerm',
            'recentPayroll', 'timetable', 'attendance',
            'announcements', 'latestPayslip'
        ));
    }

    // ── Payroll History ───────────────────────────────────────────────
    public function payroll(Request $request)
    {
        $user = Auth::user();

        $payroll = PayrollItem::where('tenant_id', $user->tenant_id)->where('staff_id', $user->id);

        if ($request->query('format') === 'csv') {
            return response()->streamDownload(function () use ($payroll) {
                $output = fopen('php://output', 'w');
                fputcsv($output, ['Period', 'Start date', 'End date', 'Gross pay (NGN)', 'Deductions (NGN)', 'Net pay (NGN)', 'Status'], escape: '');
                foreach ($payroll->with('period')->latest('id')->lazy(200) as $item) {
                    $title = $item->period?->title ?? '';
                    if (preg_match('/^\s*[=+@-]|^[\t\r\n]/', $title)) {
                        $title = "'".$title;
                    }
                    fputcsv($output, [
                        $title, $item->period?->period_start, $item->period?->period_end,
                        $item->gross_pay, $item->total_deductions, $item->net_pay, $item->payment_status,
                    ], escape: '');
                }
                fclose($output);
            }, 'My-Pay-History.csv', ['Content-Type' => 'text/csv; charset=UTF-8', 'Cache-Control' => 'private, no-store']);
        }

        $items = (clone $payroll)->with('period')->latest()->paginate(20);
        $totals = (clone $payroll)
            ->selectRaw('SUM(gross_pay) as total_gross, SUM(total_deductions) as total_deductions, SUM(net_pay) as total_net, COUNT(*) as count')
            ->first();

        return view('portal.staff.payroll', compact('user', 'items', 'totals'));
    }

    // ── Payslip Print / PDF ───────────────────────────────────────────
    public function payslipPrint(Request $request, PayrollPeriod $period)
    {
        $user = Auth::user();

        $item = PayrollItem::where('tenant_id', $user->tenant_id)->where('staff_id', $user->id)
            ->where('payroll_period_id', $period->id)
            ->firstOrFail();

        abort_unless((int) $period->tenant_id === (int) $user->tenant_id, 404);

        $tenant = $user->tenant;

        $data = compact('period', 'item', 'tenant');
        if ($request->query('format') === 'pdf') {
            $response = app('dompdf.wrapper')->loadView('payroll.payslip-pdf', $data)
                ->setPaper('a4')->download("Payslip-{$period->id}.pdf");
            $response->headers->set('Cache-Control', 'private, no-store');

            return $response;
        }

        return response()->view('payroll.payslip-pdf', $data)->header('Cache-Control', 'private, no-store');
    }

    // ── Messages (student-linked threads this staff member is party to) ──
    public function messages()
    {
        $userId = Auth::id();

        $threads = MessageThread::where(function ($q) use ($userId) {
                $q->where('initiated_by', $userId)
                  ->orWhereHas('replies', fn ($r) => $r->where('sender_id', $userId));
            })
            ->with(['student', 'initiator', 'replies' => fn ($q) => $q->latest()->limit(1)])
            ->latest()
            ->paginate(20);

        $unreadCount = MessageThread::whereHas('replies', fn ($q) =>
            $q->where('is_read', false)->where('sender_id', '!=', $userId)
        )->count();

        return view('portal.staff.messages', compact('threads', 'unreadCount', 'userId'));
    }

    public function messageThread(MessageThread $thread)
    {
        $user = Auth::user();
        abort_unless(
            (int) $thread->initiated_by === (int) $user->id
                || $thread->replies()->where('sender_id', $user->id)->exists(),
            403,
            'You are not a participant in this conversation.'
        );

        $thread->load(['student', 'initiator', 'replies.sender']);

        $thread->replies()
            ->where('sender_id', '!=', $user->id)
            ->where('is_read', false)
            ->update(['is_read' => true, 'read_at' => now()]);

        return view('portal.staff.message-thread', compact('thread'));
    }

    public function messageReply(Request $request, MessageThread $thread)
    {
        $user = Auth::user();
        abort_unless((int) $thread->tenant_id === (int) $user->tenant_id, 404);
        abort_if($thread->status !== 'open', 422, 'This thread has been closed.');
        abort_unless(
            (int) $thread->initiated_by === (int) $user->id
                || $thread->replies()->where('sender_id', $user->id)->exists(),
            403,
            'You are not a participant in this conversation.'
        );

        $data = $request->validate(['body' => ['required', 'string', 'max:10000']]);

        MessageThreadReply::create([
            'tenant_id' => $user->tenant_id,
            'thread_id' => $thread->id,
            'sender_id' => $user->id,
            'body'      => $data['body'],
        ]);

        $thread->touch();
        try {
            app(\App\Services\Notifications\PushNotificationService::class)->notifyMessageThread($thread, $user, $data['body']);
        } catch (\Throwable $error) { report($error); }
        return back()->with('success', 'Reply sent.');
    }
}

