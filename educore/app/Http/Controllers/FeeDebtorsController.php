<?php

namespace App\Http\Controllers;

use App\Models\AcademicSession;
use App\Models\ClassArm;
use App\Models\ClassLevel;
use App\Models\Term;
use Barryvdh\DomPDF\Facade\Pdf;
use Illuminate\Database\Query\Builder;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;
use Illuminate\Validation\Rule;
use Illuminate\Validation\ValidationException;

class FeeDebtorsController extends Controller
{
    private const STATUSES = [
        'all' => 'All outstanding',
        'partially_paid' => 'Partially paid',
        'unpaid' => 'Unpaid',
    ];

    public function index(Request $request)
    {
        $data = $this->report($request);
        $data['summary'] = (clone $data['query'])->selectRaw('COUNT(*) AS students, COALESCE(SUM(balance), 0) AS balance')->first();
        $data['rows'] = $this->ordered($data['query'])->paginate(30)->withQueryString();

        return response()->view('fees.debtors', $data)->header('Cache-Control', 'private, no-store');
    }

    public function pdf(Request $request)
    {
        $data = $this->report($request);
        $data['rows'] = $this->ordered($data['query'])->get();

        $pdf = Pdf::loadView('fees.debtors-pdf', $data)->setPaper('a4', 'portrait');
        $pdf->render();
        $document = $pdf->getDomPDF();
        $canvas = $document->getCanvas();
        $canvas->page_text($canvas->get_width() - 77, $canvas->get_height() - 21, '{PAGE_NUM} / {PAGE_COUNT}',
            $document->getFontMetrics()->getFont('DejaVu Sans'), 8, [0.32, 0.38, 0.47]);

        return $pdf->download('fee-debtors-'.now()->format('Y-m-d').'.pdf')
            ->header('Cache-Control', 'private, no-store');
    }

    private function ordered(Builder $query): Builder
    {
        return $query->orderBy('last_name')->orderBy('first_name')->orderBy('student_id');
    }

    private function report(Request $request): array
    {
        $user = $request->user();
        $tenant = $user?->tenant;
        abort_unless($tenant && $user->canAccessModule('fees'), 403);
        $tenantId = $tenant->id;
        $fields = [
            'session_id' => 'academic_sessions',
            'term_id' => 'terms',
            'class_level_id' => 'class_levels',
            'class_arm_id' => 'class_arms',
        ];
        $rules = ['status' => ['nullable', Rule::in(array_keys(self::STATUSES))]];
        foreach ($fields as $field => $table) {
            $rules[$field] = ['nullable', 'integer', Rule::exists($table, 'id')->where('tenant_id', $tenantId)];
        }
        $filters = $request->validate($rules);
        $status = $filters['status'] ?? 'all';
        $sessions = AcademicSession::where('tenant_id', $tenantId)->latest('id')->get();
        $terms = Term::where('tenant_id', $tenantId)->latest('id')->get();
        $levels = ClassLevel::withTrashed()->where('tenant_id', $tenantId)->orderBy('order_index')->get();
        $arms = ClassArm::withTrashed()->where('tenant_id', $tenantId)->orderBy('name')->get();
        $term = $terms->find($filters['term_id'] ?? null);
        $arm = $arms->find($filters['class_arm_id'] ?? null);
        if ($term && !empty($filters['session_id']) && (int) $term->session_id !== (int) $filters['session_id']) {
            throw ValidationException::withMessages(['term_id' => 'Choose a term in the selected academic session.']);
        }
        if ($arm && !empty($filters['class_level_id']) && (int) $arm->class_level_id !== (int) $filters['class_level_id']) {
            throw ValidationException::withMessages(['class_arm_id' => 'Choose a class arm in the selected class level.']);
        }

        $invoices = DB::table('invoices as i')
            ->join('students as s', fn ($join) => $join->on('s.id', '=', 'i.student_id')->on('s.tenant_id', '=', 'i.tenant_id'))
            ->join('terms as t', fn ($join) => $join->on('t.id', '=', 'i.term_id')->on('t.tenant_id', '=', 'i.tenant_id'))
            ->join('academic_sessions as a', fn ($join) => $join->on('a.id', '=', 'i.session_id')->on('a.tenant_id', '=', 'i.tenant_id'))
            ->leftJoin('student_enrollments as e', fn ($join) => $join->on('e.student_id', '=', 'i.student_id')
                ->on('e.tenant_id', '=', 'i.tenant_id')->on('e.session_id', '=', 'i.session_id')->on('e.term_id', '=', 'i.term_id'))
            ->leftJoin('class_arms as c', fn ($join) => $join->on('c.tenant_id', '=', 'i.tenant_id')
                ->whereRaw('c.id = COALESCE(e.class_arm_id, CASE WHEN t.is_current = 1 AND a.is_current = 1 THEN s.current_class_arm_id END)'))
            ->where('i.tenant_id', $tenantId)->whereNull('i.deleted_at')->where('i.status', '!=', 'waived');
        $columns = ['session_id' => 'i.session_id', 'term_id' => 'i.term_id', 'class_level_id' => 'c.class_level_id', 'class_arm_id' => 'c.id'];
        foreach ($columns as $filter => $column) {
            if (!empty($filters[$filter])) {
                $invoices->where($column, $filters[$filter]);
            }
        }
        $balances = $invoices->select('i.student_id', 's.admission_number', 's.first_name', 's.last_name', 's.middle_name')
            ->selectRaw('SUM(i.total_amount) AS billed')
            ->selectRaw('SUM(CASE WHEN i.amount_paid > i.total_amount THEN i.total_amount ELSE i.amount_paid END) AS paid')
            ->selectRaw('SUM(CASE WHEN i.amount_paid < i.total_amount THEN i.total_amount - i.amount_paid ELSE 0 END) AS balance')
            ->groupBy('i.student_id', 's.admission_number', 's.first_name', 's.last_name', 's.middle_name');
        $query = DB::query()->fromSub($balances, 'debtors')->where('balance', '>', 0);
        if ($status !== 'all') {
            $query->where('paid', $status === 'unpaid' ? '<=' : '>', 0);
        }
        $labels = [
            'Academic session' => $sessions->find($filters['session_id'] ?? $term?->session_id)?->name ?? 'All sessions',
            'Term' => $term?->name ?? 'All terms',
            'Class level' => $levels->find($filters['class_level_id'] ?? $arm?->class_level_id)?->name ?? 'All levels',
            'Class arm' => $arm?->name ?? 'All arms',
            'Payment status' => self::STATUSES[$status],
        ];
        $statuses = self::STATUSES;

        return compact('tenant', 'query', 'filters', 'status', 'statuses', 'sessions', 'terms', 'levels', 'arms', 'labels');
    }
}
