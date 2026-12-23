<?php

namespace App\Http\Controllers\Api;

use App\Services\StudentAttendance;

use App\Http\Controllers\Controller;
use App\Models\Announcement;
use App\Models\AttendanceRecord;
use App\Models\Guardian;
use App\Models\Invoice;
use App\Models\ReportCardPublication;
use App\Models\Student;
use App\Models\Term;
use App\Models\TermlySummary;
use App\Services\MobileReportCardService;
use App\Services\ParallelCurriculumResultService;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Schema;

class ParentController extends Controller
{
    public function dashboard(Request $request)
    {
        [$guardian, $students, $student] = $this->context($request);
        $term = Term::where('is_current', true)->first();
        $summary = $student && $term
            ? TermlySummary::where('student_id', $student->id)->where('term_id', $term->id)->first()
            : null;
        if ($summary && ! ReportCardPublication::where('class_arm_id', $summary->class_arm_id)
            ->where('term_id', $summary->term_id)->where('status', 'published')->exists()) {
            $summary = null;
        }

        $records = $student && $term
            ? AttendanceRecord::sessionMarks()->where('student_id', $student->id)->where('term_id', $term->id)->get(['status'])
            : collect();
        $present = $records->where('status', 'present')->count();
        $rate = StudentAttendance::rate($present, $records->count()) ?? 0.0;

        $outstanding = $student
            ? (float) (Invoice::where('student_id', $student->id)
                ->where('status', '!=', 'paid')
                ->selectRaw('COALESCE(SUM(total_amount - amount_paid), 0) as balance')
                ->value('balance') ?? 0)
            : 0;

        $announcements = Announcement::where('is_published', true)
            ->whereIn('audience', ['all', 'parents'])
            ->where(fn ($query) => $query->whereNull('expire_date')->orWhere('expire_date', '>=', now()->toDateString()))
            ->latest(Schema::hasColumn('announcements', 'publish_date') ? 'publish_date' : 'created_at')
            ->limit(6)
            ->get(['id', 'title', 'body', 'priority', 'publish_date']);

        return response()->json([
            'guardian' => ['id' => $guardian->id, 'name' => $guardian->full_name, 'relationship' => $guardian->relationship],
            'children' => $students->map(fn (Student $child) => $this->studentPayload($child)),
            'selected_child' => $student ? $this->studentPayload($student) : null,
            'current_term' => $term?->only(['id', 'name']),
            'result' => $summary ? [
                'average' => $summary->final_average,
                'position' => $summary->position_in_class,
                'class_size' => $summary->total_students_in_class,
            ] : null,
            'attendance' => ['total' => $records->count(), 'present' => $present, 'rate' => $rate],
            'outstanding_balance' => $outstanding,
            'announcements' => $announcements,
        ]);
    }

    public function invoices(Request $request)
    {
        [, , $student] = $this->context($request);
        $invoices = $student
            ? Invoice::with(['term.session'])
                ->where('student_id', $student->id)
                ->latest()
                ->limit(50)
                ->get()
                ->map(fn (Invoice $invoice) => [
                    'id' => $invoice->id,
                    'number' => $invoice->invoice_number,
                    'term' => $invoice->term?->name,
                    'session' => $invoice->session?->name,
                    'total_amount' => $invoice->total_amount,
                    'amount_paid' => $invoice->amount_paid,
                    'balance' => $invoice->balance,
                    'status' => $invoice->status,
                    'due_date' => $invoice->due_date,
                ])
            : collect();

        return response()->json(['invoices' => $invoices]);
    }

    public function results(
        Request $request,
        MobileReportCardService $reports,
        ParallelCurriculumResultService $parallelResults
    ) {
        [, $students, $student] = $this->context($request);
        $results = $student ? $reports->forStudent($student) : collect();
        $otherCurriculumResults = $student ? $parallelResults->publishedForStudent($student) : collect();

        return response()->json([
            'student' => $student ? $this->studentPayload($student) : null,
            'children' => $students->map(fn (Student $child) => $this->studentPayload($child))->values(),
            'results' => $results,
            'parallel_results' => $otherCurriculumResults,
        ]);
    }

    public function reportPdf(Request $request, int $result, \App\Services\ReportCardDocumentService $documents)
    {
        $request->validate(['child_id' => ['required', 'integer'], 'parallel' => ['nullable', 'in:true,false,1,0']]);
        [, , $student] = $this->context($request);
        abort_unless($student, 404, 'No linked child selected.');
        $tenant = (int) $request->user()->tenant_id;

        if ($request->boolean('parallel')) {
            // The official parallel renderer independently verifies the publication and linked learner.
            $request->merge(['student_id' => $student->id]);
            $response = app(\App\Http\Controllers\Portal\ParentPortalController::class)->parallelResultPdf($request, $result);
        } else {
            $summary = TermlySummary::where('tenant_id', $tenant)
                ->where('student_id', $student->id)->whereKey($result)->firstOrFail();
            abort_unless(ReportCardPublication::where('tenant_id', $tenant)
                ->where('class_arm_id', $summary->class_arm_id)->where('term_id', $summary->term_id)
                ->where('status', 'published')->exists(), 404, 'Published report unavailable.');
            $response = $documents->download($tenant, (int) $summary->id);
        }

        $response->headers->set('Cache-Control', 'private, no-store');
        return $response;
    }

    public function attendance(Request $request)
    {
        [, $students, $student] = $this->context($request);
        $terms = Term::with('session')->latest('start_date')->get();
        $term = $request->filled('term_id')
            ? $terms->firstWhere('id', $request->integer('term_id'))
            : ($terms->firstWhere('is_current', true) ?? $terms->first());

        if ($request->filled('term_id')) {
            abort_unless($term, 422, 'The selected term is not available for this school.');
        }

        $records = $student
            ? AttendanceRecord::sessionMarks()->where('student_id', $student->id)
                ->when($term, fn ($query) => $query->where('term_id', $term->id))
                ->orderByDesc('attendance_date')
                ->orderBy('slot')->limit(732)
                ->get(['attendance_date', 'mark_session', 'status', 'remark'])
                ->map(fn (AttendanceRecord $record) => [
                    'date' => $record->attendance_date?->toDateString(),
                    'mark_session' => $record->mark_session,
                    'status' => (string) $record->status,
                    'remark' => $record->remark,
                ])
                ->filter(fn (array $record) => filled($record['date']))
                ->values()
            : collect();

        return response()->json([
            'contract_version' => 1,
            'portal' => 'parent',
            'student' => $student ? $this->studentPayload($student) : null,
            'children' => $students->map(fn (Student $child) => $this->studentPayload($child))->values(),
            'terms' => $terms->map(fn (Term $item) => [
                'id' => $item->id,
                'name' => $item->name,
                'session' => $item->session?->name,
                'is_current' => (bool) $item->is_current,
            ])->values(),
            'selected_term_id' => $term?->id,
            'records' => $records,
            'stats' => [
                'total' => $records->count(),
                'present' => $records->where('status', 'present')->count(),
                'absent' => $records->where('status', 'absent')->count(),
                'rate' => StudentAttendance::rate($records->where('status', 'present')->count(), $records->count()) ?? 0,
            ],
            'generated_at' => now()->toIso8601String(),
        ]);
    }

    private function context(Request $request): array
    {
        $user = $request->user();
        abort_unless($user?->isParent(), 403, 'Parent portal access only.');

        $guardian = Guardian::where('user_id', $user->id)->first();
        abort_unless($guardian, 403, 'No guardian profile is linked to this account.');
        abort_unless((int) $guardian->tenant_id === (int) $user->tenant_id, 403, 'Guardian profile is outside your school.');

        $students = $guardian->students()
            ->with(['currentClassArm.classLevel'])
            ->where('students.tenant_id', $user->tenant_id)
            ->orderBy('first_name')
            ->get();

        $student = $students->first();
        if ($request->filled('child_id')) {
            $student = $students->firstWhere('id', (int) $request->integer('child_id'));
            abort_unless($student, 403, 'This child is not linked to your parent account.');
        }

        return [$guardian, $students, $student];
    }

    private function studentPayload(Student $student): array
    {
        return [
            'id' => $student->id,
            'name' => $student->full_name,
            'admission_number' => $student->admission_number,
            'status' => $student->status,
            'class' => $student->currentClassArm ? [
                'id' => $student->currentClassArm->id,
                'name' => trim(($student->currentClassArm->classLevel?->name ?? '').' '.$student->currentClassArm->name),
            ] : null,
        ];
    }
}
