<?php

namespace App\Models\Concerns;

use Illuminate\Database\Eloquent\Builder;
use Illuminate\Support\Facades\DB;

trait HasStudentSessions
{
    /** Read-only projection. Keep the tenant scope and all filtering on the outer builder.
     * A legacy register contributes one daily mark, never two inferred sessions.
     */
    public function scopeSessionMarks(Builder $query): Builder
    {
        $table = $this->getTable();
        $columns = array_diff($this->getFillable(), ['status', 'afternoon_status']);
        $marks = DB::table($table)
            ->crossJoin(DB::raw('(SELECT 1 AS slot UNION ALL SELECT 2) AS slots'))
            ->where(fn ($q) => $q->where('slot', 1)->orWhereNotNull('afternoon_status'))
            ->select(['id', ...array_values($columns), 'created_at', 'updated_at', 'slot'])
            ->selectRaw("CASE WHEN afternoon_status IS NULL THEN 'daily'
                WHEN slot = 1 THEN 'morning' ELSE 'afternoon' END AS mark_session")
            ->selectRaw("CASE WHEN slot = 2 THEN afternoon_status
                WHEN status IN ('present','late') THEN 'present' ELSE 'absent' END AS status");

        // Keep the original register intact. Exclude ineligible dates on every read,
        // including older rows and subsequently declared holidays.
        $marks->whereNotExists(fn ($q) => $q->from('calendar_events as h')
            ->whereColumn('h.tenant_id', "$table.tenant_id")->where('h.type', 'holiday')
            ->whereColumn('h.start_date', '<=', "$table.attendance_date")
            ->whereRaw("COALESCE(h.end_date, h.start_date) >= $table.attendance_date"))
            ->whereNotExists(fn ($q) => $q->from('students as pupil')
                ->whereColumn('pupil.id', "$table.student_id")
                ->whereColumn('pupil.tenant_id', "$table.tenant_id")
                ->whereColumn('pupil.admission_date', '>', "$table.attendance_date"))
            ->whereNotExists(fn ($q) => $q->from('terms as t')
                ->whereColumn('t.id', "$table.term_id")->whereColumn('t.tenant_id', "$table.tenant_id")
                ->where(fn ($d) => $d->whereColumn('t.start_date', '>', "$table.attendance_date")
                    ->orWhereColumn('t.end_date', '<', "$table.attendance_date")));

        if ($table === 'attendance_records') {
            $window = fn ($q) => $q->from('student_enrollments as e')
                ->join('terms as cycle', 'cycle.session_id', '=', 'e.session_id')
                ->whereColumn('cycle.id', "$table.term_id")
                ->whereColumn('e.tenant_id', "$table.tenant_id")
                ->whereColumn('e.student_id', "$table.student_id")
                ->whereColumn('e.class_arm_id', "$table.class_arm_id");
            $marks->where(fn ($q) => $q->whereNotExists($window)
                ->orWhereExists(fn ($e) => $window($e)
                    ->where(fn ($d) => $d->whereNull('e.start_date')->orWhereColumn('e.start_date', '<=', "$table.attendance_date"))
                    ->where(fn ($d) => $d->whereNull('e.end_date')->orWhereColumn('e.end_date', '>=', "$table.attendance_date"))));
        }

        return $query->fromSub($marks, $table);
    }

    public function scopeCountRegisterSessions(Builder $query): int
    {
        return $query->distinct()->get(['attendance_date', 'slot'])->count();
    }

    public function morningMark(): ?string
    {
        return $this->afternoon_status === null ? null : $this->status;
    }

    public function newlyAbsent(string $morning, string $afternoon): bool
    {
        return ($morning === 'absent' && $this->status !== 'absent')
            || ($afternoon === 'absent' && $this->afternoon_status !== 'absent');
    }

    public static function sessionTotals(iterable $records): array
    {
        $totals = ['present' => 0, 'absent' => 0];
        foreach ($records as $record) {
            $totals[in_array($record->status, ['present', 'late'], true) ? 'present' : 'absent']++;
            if ($record->afternoon_status !== null) {
                $totals[$record->afternoon_status]++;
            }
        }

        return $totals;
    }
}
