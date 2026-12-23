<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\AssessmentType;
use App\Models\AttendanceRecord;
use App\Models\ClassArm;
use App\Models\ClassArmSubject;
use App\Models\ReportCardPublication;
use App\Models\Score;
use App\Models\StaffLeaveRequest;
use App\Models\Student;
use App\Models\Term;
use App\Models\User;
use App\Services\StudentAttendance;
use Illuminate\Http\Request;
use Illuminate\Support\Carbon;
use Illuminate\Support\Facades\DB;

class MobileStaffSelfServiceController extends Controller
{
    private function staff(Request $request): User
    {
        $user = $request->user();
        abort_unless($user && $user->isTenantStaff() && $user->isEmploymentActive(), 403, 'Active school staff only.');
        return $user;
    }

    private function ownLeave(User $user)
    {
        return StaffLeaveRequest::where('tenant_id', $user->tenant_id)->where('user_id', $user->id);
    }

    public function leave(Request $request)
    {
        $user = $this->staff($request);
        return response()->json(['requests' => $this->ownLeave($user)->latest()->limit(100)->get()
            ->map(fn (StaffLeaveRequest $row) => [
                'id' => $row->id, 'leave_type' => $row->leave_type,
                'start_date' => $row->start_date?->toDateString(), 'end_date' => $row->end_date?->toDateString(),
                'days_requested' => $row->days_requested, 'reason' => $row->reason, 'status' => $row->status,
                'review_notes' => $row->review_notes,
            ])->values()]);
    }

    public function requestLeave(Request $request)
    {
        $user = $this->staff($request);
        $data = $request->validate([
            'leave_type' => ['required', 'in:annual,sick,maternity,paternity,compassionate,unpaid,other'],
            'start_date' => ['required', 'date_format:Y-m-d'],
            'end_date' => ['required', 'date_format:Y-m-d', 'after_or_equal:start_date'],
            'reason' => ['nullable', 'string', 'max:1000'],
        ]);
        $days = (int) Carbon::parse($data['start_date'])->diffInDays(Carbon::parse($data['end_date'])) + 1;
        abort_if($days > 366, 422, 'A leave request cannot span more than 366 days.');
        $row = DB::transaction(function () use ($user, $data, $days) {
            User::whereKey($user->id)->where('tenant_id', $user->tenant_id)->lockForUpdate()->firstOrFail();
            abort_if($this->ownLeave($user)->whereIn('status', ['pending', 'approved'])
                ->where('start_date', '<=', $data['end_date'])->where('end_date', '>=', $data['start_date'])->exists(),
                422, 'An existing leave request overlaps these dates.');
            return StaffLeaveRequest::create($data + [
                'tenant_id' => $user->tenant_id, 'user_id' => $user->id, 'days_requested' => $days, 'status' => 'pending',
            ]);
        });
        return response()->json(['id' => $row->id, 'message' => 'Leave request submitted.'], 201);
    }

    public function cancelLeave(Request $request, int $leave)
    {
        $user = $this->staff($request);
        abort_unless($this->ownLeave($user)->whereKey($leave)->where('status', 'pending')
            ->update(['status' => 'cancelled']) === 1, 404, 'Pending leave request unavailable.');
        return response()->json(['message' => 'Leave request withdrawn.']);
    }

    public function tasks(Request $request)
    {
        $user = $this->staff($request);
        $tenant = (int) $user->tenant_id;
        $term = Term::where('tenant_id', $tenant)->current()->first();
        $date = now('Africa/Lagos')->toDateString();
        $registers = null;
        $unrecorded = null;

        if ($term && $user->canAccessModule('attendance') && now('Africa/Lagos')->isWeekday()
            && ! StudentAttendance::closureReason($term, $date)) {
            $registers = 0;
            $arms = ClassArm::where('tenant_id', $tenant)->where('form_tutor_id', $user->id)->pluck('id');
            foreach ($arms as $arm) {
                $roster = StudentAttendance::roster(Student::where('tenant_id', $tenant)
                    ->where('current_class_arm_id', $arm)->where('status', Student::STATUS_ACTIVE), $term, (int) $arm, $date)->pluck('id');
                $complete = AttendanceRecord::where('tenant_id', $tenant)->where('class_arm_id', $arm)
                    ->where('term_id', $term->id)->whereDate('attendance_date', $date)->whereIn('student_id', $roster)
                    ->whereIn('status', ['present','absent'])->whereIn('afternoon_status', ['present','absent'])
                    ->distinct()->count('student_id');
                if ($complete < $roster->count()) {
                    $registers++;
                }
            }
        }

        if ($term && ($user->canAccessExactModule('scores') || $user->canAccessExactModule('scores.entry'))) {
            $unrecorded = 0;
            $assignments = ClassArmSubject::where('tenant_id', $tenant)->where('teacher_id', $user->id)
                ->where('session_id', $term->session_id)->get()->unique(fn ($row) => $row->class_arm_id.':'.$row->subject_id);
            foreach ($assignments as $assignment) {
                $arm = ClassArm::where('tenant_id', $tenant)->find($assignment->class_arm_id);
                if (! $arm || ReportCardPublication::where('tenant_id', $tenant)->where('class_arm_id', $arm->id)
                    ->where('term_id', $term->id)->where('status', 'published')->exists()) {
                    continue;
                }

                $students = Student::where('tenant_id', $tenant)->where('current_class_arm_id', $arm->id)
                    ->where('status', Student::STATUS_ACTIVE)->pluck('id');
                $types = AssessmentType::resolvedForClassLevel((int) $term->id, (int) $arm->class_level_id);
                $records = Score::where('tenant_id', $tenant)->where('term_id', $term->id)
                    ->where('subject_id', $assignment->subject_id)->whereIn('student_id', $students)
                    ->whereIn('assessment_type_id', $types->pluck('id'))->get()
                    ->keyBy(fn ($score) => $score->student_id.':'.$score->assessment_type_id);

                foreach ($students as $student) {
                    foreach ($types as $type) {
                        $row = $records->get($student.':'.$type->id);
                        if (! $row?->is_source_locked && ($type->isSplit() ? $row?->theory_score : $row?->score) === null) {
                            $unrecorded++;
                        }
                    }
                }
            }
        }

        return response()->json(['date' => $date, 'term_id' => $term?->id,
            'pending_registers' => $registers, 'unrecorded_score_cells' => $unrecorded]);
    }
}
