<?php
namespace App\Http\Controllers;

use App\Models\Student;
use App\Models\StudentHealthRecord;
use Illuminate\Http\Request;

class HealthRecordController extends Controller
{
    public function index(Request $request)
    {
        $search = trim($request->string('q')->limit(150, '')->toString());
        $students = Student::with(['healthRecord', 'currentClassArm.classLevel'])
            ->when($search !== '', function ($query) use ($search) {
                foreach (preg_split('/\s+/u', $search, -1, PREG_SPLIT_NO_EMPTY) as $term) {
                    $query->where(fn ($fields) => $fields->where('first_name', 'like', "%{$term}%")
                        ->orWhere('last_name', 'like', "%{$term}%")
                        ->orWhere('admission_number', 'like', "%{$term}%"));
                }
            })
            ->orderBy('last_name')->orderBy('first_name')->orderBy('id')
            ->paginate(25)->withQueryString();

        return view('health.index', compact('students', 'search'));
    }

    public function show(Student $student)
    {
        abort_unless((int) $student->tenant_id === (int) auth()->user()->tenant_id, 404);
        $student->load('currentClassArm.classLevel');
        $record = StudentHealthRecord::firstOrNew([
            'tenant_id'  => auth()->user()->tenant_id,
            'student_id' => $student->id,
        ]);
        return view('health.show', compact('student', 'record'));
    }

    public function upsert(Request $request, Student $student)
    {
        abort_unless((int) $student->tenant_id === (int) $request->user()->tenant_id, 404);

        $data = $request->validate([
            'blood_group'                   => ['nullable','string','max:5'],
            'genotype'                      => ['nullable','string','max:5'],
            'allergies'                     => ['nullable','string'],
            'chronic_conditions'            => ['nullable','string'],
            'current_medications'           => ['nullable','string'],
            'disability'                    => ['nullable','string','max:255'],
            'emergency_contact_name'        => ['nullable','string','max:255'],
            'emergency_contact_phone'       => ['nullable','string','max:255'],
            'emergency_contact_relationship'=> ['nullable','string','max:255'],
            'doctor_name'                   => ['nullable','string','max:255'],
            'doctor_phone'                  => ['nullable','string','max:255'],
            'notes'                         => ['nullable','string'],
        ]);
        StudentHealthRecord::updateOrCreate(
            ['tenant_id' => auth()->user()->tenant_id, 'student_id' => $student->id],
            $data
        );
        return back()->with('success', 'Health record updated.');
    }
}
