<?php

namespace App\Http\Controllers;

use App\Models\Scholarship;
use App\Models\Student;
use Illuminate\Http\Request;
use Illuminate\Validation\Rule;

class ScholarshipController extends Controller
{
    public function index(Request $request)
    {
        $status = $request->string('status')->toString();
        $scholarships = Scholarship::with('student')
            ->when(in_array($status, ['active', 'revoked', 'expired'], true), fn ($query) => $query->where('status', $status))
            ->latest()->paginate(25)->withQueryString();
        $students = Student::where('status', Student::STATUS_ACTIVE)->orderBy('first_name')->get();

        return view('scholarships.index', compact('scholarships', 'students', 'status'));
    }

    public function store(Request $request)
    {
        $data = $request->validate([
            'student_id' => ['required', Rule::exists('students', 'id')->where('tenant_id', $request->user()->tenant_id)->where('status', Student::STATUS_ACTIVE)],
            'name'       => ['required', 'string', 'max:150'],
            'type'       => ['required', 'in:percentage,fixed_amount,full_waiver'],
            'value'      => ['exclude_if:type,full_waiver', 'required', 'nullable', 'numeric', 'decimal:0,2', 'gt:0', $request->input('type') === 'percentage' ? 'max:100' : 'max:9999999999.99'],
            'reason'     => ['nullable', 'string'],
            'starts_at'  => ['nullable', 'date'],
            'ends_at'    => ['nullable', 'date', 'after_or_equal:starts_at'],
        ]);

        $data['value'] = $data['type'] === 'full_waiver' ? 100 : ($data['value'] ?? 0);
        $data['approved_by'] = auth()->id();
        $data['status'] = 'active';

        Scholarship::create($data);

        return back()->with('success', 'Scholarship recorded.');
    }

    public function revoke(Scholarship $scholarship)
    {
        abort_unless((int) $scholarship->tenant_id === (int) auth()->user()->tenant_id, 404);
        $updated = Scholarship::whereKey($scholarship->id)->where('status', 'active')
            ->update(['status' => 'revoked']);
        abort_unless($updated, 422, 'Only active scholarships can be revoked.');
        return back()->with('success', 'Scholarship revoked.');
    }
}
