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
