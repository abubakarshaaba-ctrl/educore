<?php

namespace App\Services\Scores;

use App\Models\AssessmentType;
use App\Models\ClassArmSubject;
use App\Models\Score;
use App\Models\Student;
use App\Models\Term;
use Illuminate\Support\Collection;

class ScoreEntryProgress
{
    public function forClasses(Collection $classArms, Term $term): array
    {
        $assessmentIds = AssessmentType::where('term_id', $term->id)->pluck('id');
        if ($assessmentIds->isEmpty()) {
            return [];
        }

        $progress = [];
        foreach ($classArms as $arm) {
            $students = Student::where('current_class_arm_id', $arm->id)
                ->where('status', Student::STATUS_ACTIVE);
            $studentCount = $students->count();
            if ($studentCount === 0) {
                continue;
            }

            $subjectIds = ClassArmSubject::where('class_arm_id', $arm->id)->distinct()->pluck('subject_id');
            $expected = $studentCount * $subjectIds->count() * $assessmentIds->count();
            if ($expected === 0) {
                continue;
            }

            $entered = Score::where('term_id', $term->id)
                ->whereIn('student_id', $students->select('id'))
                ->whereIn('subject_id', $subjectIds)
                ->whereIn('assessment_type_id', $assessmentIds)
                ->whereNotNull('score')
                ->count();

            $progress[$arm->id] = [
                'arm' => $arm,
                'expected' => $expected,
                'entered' => $entered,
                'pct' => floor(100 * $entered / $expected),
                'students' => $studentCount,
                'subjects' => $subjectIds->count(),
            ];
        }

        return $progress;
    }
}
