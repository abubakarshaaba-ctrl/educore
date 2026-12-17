<?php

namespace App\Services;

use App\Models\AttendanceRecord;
use App\Models\Term;
use App\Models\ParallelCurriculumAttendanceRecord;
use Illuminate\Support\Carbon;
use Illuminate\Support\Facades\DB;
use Illuminate\Validation\ValidationException;

final class StudentAttendance
{
    public static function rate(int $present, int $marked): ?float
    {
        return $marked ? round(100 * $present / $marked, 1) : null;
    }

    public static function report(int $present = 0, int $absent = 0): array
    {
        $marked = $present + $absent;

        return [
            'days_open' => $marked ?: '—',
            'days_present' => $marked ? $present : '—',
            'days_absent' => $marked ? $absent : '—',
            'rate' => self::rate($present, $marked),
        ];
    }

    public static function reports(int $tenant, int $arm, int $term, ?int $student = null)
    {
        return AttendanceRecord::sessionMarks()->where('tenant_id', $tenant)
            ->where('class_arm_id', $arm)->where('term_id', $term)
            ->when($student, fn ($q) => $q->where('student_id', $student))
            ->selectRaw("student_id, COUNT(*) AS marked, SUM(CASE WHEN status = 'present' THEN 1 ELSE 0 END) AS attended")
            ->groupBy('student_id')->get()
            ->mapWithKeys(fn ($row) => [$row->student_id => self::report((int) $row->attended, $row->marked - $row->attended)]);
    }

    public static function roster($students, Term $term, int $arm, string $date)
    {
        $day = Carbon::parse($date)->toDateString();
        $window = fn ($q) => $q->from('student_enrollments as e')
            ->where('e.tenant_id', $term->tenant_id)->where('e.session_id', $term->session_id)
            ->whereColumn('e.student_id', 'students.id')->where('e.class_arm_id', $arm);

        return $students->where(fn ($q) => $q->whereNull('students.admission_date')->orWhere('students.admission_date', '<=', $day))
            ->where(fn ($q) => $q->whereNotExists($window)
                ->orWhereExists(fn ($e) => $window($e)
                    ->where(fn ($d) => $d->whereNull('e.start_date')->orWhere('e.start_date', '<=', $day))
                    ->where(fn ($d) => $d->whereNull('e.end_date')->orWhere('e.end_date', '>=', $day))));
    }

    public static function termClosure(?Term $term): ?string
    {
        if (!$term || !$term->is_current) {
            return 'Select the current term or ask the administrator to activate it.';
        }
        if (!$term->start_date || !$term->end_date) {
            return 'Ask the administrator to set the current term dates.';
        }
        if (today()->lt($term->start_date)) {
            return 'The current term begins on '.$term->start_date->format('j F Y').'.';
        }
        // A term can remain current during the break for corrections.
        // Validate the register date against its end date below.

        return null;
    }

    public static function closureReason(?Term $term, string $date): ?string
    {
        if ($reason = self::termClosure($term)) {
            return $reason;
        }
        $day = Carbon::parse($date)->toDateString();
        $lastDay = min(today()->toDateString(), $term->end_date->toDateString());
        if ($day > $lastDay || $day < $term->start_date->toDateString()) {
            return 'Choose a school day from '.$term->start_date->format('j F Y').' to '.Carbon::parse($lastDay)->format('j F Y').'.';
        }
        if (DB::table('calendar_events')->where('tenant_id', $term->tenant_id)
            ->where('type', 'holiday')->where('start_date', '<=', $day)
            ->whereRaw('COALESCE(end_date, start_date) >= ?', [$day])->exists()) {
            return 'The selected date is a school holiday. Choose another day within the current term.';
        }

        return null;
    }

    public static function checkDate(?Term $term, string $date, string $field = 'date'): void
    {
        if ($reason = self::closureReason($term, $date)) {
            throw ValidationException::withMessages([$field => 'Attendance register closed. '.$reason]);
        }
    }

    /** Only dates actually registered by this class establish expected slots.
     * Do not invent a second session on historical single-mark dates.
     */
    public static function gaps(int $tenant, int $arm, Term $term, $students): array
    {
        $marks = AttendanceRecord::sessionMarks()->where('tenant_id', $tenant)
            ->where('class_arm_id', $arm)->where('term_id', $term->id)
            ->get(['attendance_date', 'student_id', 'slot']);
        $windows = DB::table('student_enrollments')->where('tenant_id', $tenant)
            ->where('class_arm_id', $arm)->where('session_id', $term->session_id)
            ->get(['student_id', 'start_date', 'end_date'])->groupBy('student_id');
        return self::coverage($marks, $students, $windows);
    }

    public static function parallelGaps(int $tenant, array $report): array
    {
        $registers = ParallelCurriculumAttendanceRecord::sessionMarks()
            ->where('tenant_id', $tenant)->where('term_id', $report['term']->id)
            ->where('parallel_curriculum_class_id', $report['class']->id)
            ->get(['parallel_curriculum_class_arm_id', 'student_id', 'attendance_date', 'slot'])
            ->groupBy('parallel_curriculum_class_arm_id');
        $missing = [];
        $empty = false;
        foreach ($report['results']->groupBy('enrolment.parallel_curriculum_class_arm_id') as $arm => $rows) {
            $coverage = self::coverage($registers->get($arm, collect()), $rows->pluck('student')->filter(), collect());
            $missing += $coverage['missing'];
            $empty = $empty || $coverage['empty'];
        }

        return compact('missing', 'empty');
    }

    private static function coverage($marks, $students, $windows): array
    {
        $slots = [];
        $seen = [];
        foreach ($marks as $mark) {
            $date = $mark->attendance_date->toDateString();
            $slots[$date][$mark->slot] = true;
            $seen[$mark->student_id][$date] = true;
        }

        $missing = [];
        foreach ($students as $student) {
            $ranges = $windows->get($student->id);
            foreach ($slots as $date => $held) {
                if (isset($seen[$student->id][$date]) || ($student->admission_date && $date < $student->admission_date->toDateString())) {
                    continue;
                }
                if ($ranges && !$ranges->contains(fn ($r) => (!$r->start_date || $date >= $r->start_date)
                    && (!$r->end_date || $date <= $r->end_date))) {
                    continue;
                }
                $missing[$student->id] = ($missing[$student->id] ?? 0) + count($held);
            }
        }

        return ['missing' => $missing, 'empty' => !$slots];
    }
}
