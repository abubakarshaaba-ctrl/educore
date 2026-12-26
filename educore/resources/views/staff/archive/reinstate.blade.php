@extends('layouts.app')
@section('title', 'Reinstate Staff')
@section('page-title', 'Reinstate Staff')

@push('styles')
<style>
.card{background:#fff;border:1px solid var(--border);border-radius:12px;overflow:hidden;width:100%;min-width:0}
.card-header{padding:14px 18px;background:#F8FAFC;border-bottom:1px solid var(--border);font-weight:700;color:var(--midnight);overflow-wrap:anywhere}
.card-body{padding:18px;min-width:0}
.grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:14px;min-width:0}
.field{display:flex;flex-direction:column;gap:6px;margin-bottom:14px;min-width:0}
.label{font-size:11px;font-weight:700;text-transform:uppercase;letter-spacing:.05em;color:var(--slate)}
.control{width:100%;min-width:0;max-width:100%;box-sizing:border-box;padding:10px 12px;border:1px solid var(--border);border-radius:8px;background:#F8FAFC;font:inherit;font-size:13px}
.btn{display:inline-flex;align-items:center;justify-content:center;gap:6px;padding:9px 14px;min-height:42px;border-radius:8px;border:1px solid var(--border);font-size:13px;font-weight:700;text-decoration:none;cursor:pointer;box-sizing:border-box}
.btn-primary{background:var(--indigo);color:#fff;border-color:var(--indigo)}
.btn-ghost{background:#fff;color:var(--midnight)}
.alert{padding:12px 14px;border-radius:8px;margin-bottom:14px;font-size:13px;overflow-wrap:anywhere}
.alert-error{background:#FEF2F2;border:1px solid #FECACA;color:var(--crimson)}
.alert-info{background:#EFF6FF;border:1px solid #BFDBFE;color:#1D4ED8}
.confirm-row{display:flex;gap:8px;align-items:flex-start;font-size:13px;color:var(--slate);margin-bottom:14px;line-height:1.5;overflow-wrap:anywhere}
.confirm-row input{flex:0 0 auto;width:16px;height:16px;margin-top:2px}
.form-actions{display:flex;gap:8px;flex-wrap:wrap}
.page-intro{margin-bottom:18px;min-width:0}
.page-intro h1,.page-intro div{overflow-wrap:anywhere}
input[type="file"].control{padding:8px}
@media(max-width:768px){.grid{grid-template-columns:1fr}}
@media(max-width:640px){
    .card-header{padding:12px 14px}
    .card-body{padding:14px}
    .form-actions{display:grid;grid-template-columns:1fr}
    .form-actions .btn{width:100%}
}
@media(max-width:420px){.card-body{padding:12px}.field{margin-bottom:12px}}

.reinstate-title {margin:6px 0;font:700 clamp(24px,4vw,34px)/1.15 Georgia,serif;color:var(--midnight)}
.reinstate-error {color:#991b1b;font-size:12px}
.control[aria-invalid="true"] {border-color:#b91c1c}
.alert-error ul {padding-inline-start:20px;margin:6px 0 0}
</style>
@endpush

@section('content')
<div class="page-intro">
    <a href="{{ route('staff.archive.show', $staff) }}" style="font-size:13px;color:var(--indigo);text-decoration:none">Back to archived profile</a>
    <h1 class="reinstate-title">Reinstate {{ $staff->name }}</h1>
    <div style="font-size:13px;color:var(--slate)">Current status: {{ $staff->employmentStatusLabel() }}</div>
</div>

@if($errors->any())<div class="alert alert-error" role="alert"><strong>Review the fields below</strong><ul>@foreach($errors->all() as $error)<li>{{ $error }}</li>@endforeach</ul></div>@endif

<div class="card">
    <div class="card-header">New Employment Period</div>
    <div class="card-body">
        <div class="alert alert-info">
            Reinstatement enables login immediately and starts a new employment period.
        </div>
        <form method="POST" action="{{ route('staff.reinstate', $staff) }}" enctype="multipart/form-data">
            @csrf
            <div class="grid">
                <div class="field">
                    <label class="label" for="reinstate-effective_date">Effective Date</label>
                    <input type="date" name="effective_date" id="reinstate-effective_date" @error('effective_date') aria-invalid="true" aria-describedby="reinstate-effective_date-error" @enderror class="control" value="{{ old('effective_date', now()->toDateString()) }}" required>
                    @error('effective_date')<small class="reinstate-error" id="reinstate-effective_date-error">{{ $message }}</small>@enderror
                </div>
                <div class="field">
                    <label class="label" for="reinstate-position_title">Position Title</label>
                    <input type="text" name="position_title" id="reinstate-position_title" @error('position_title') aria-invalid="true" aria-describedby="reinstate-position_title-error" @enderror class="control" value="{{ old('position_title') }}" required>
                    @error('position_title')<small class="reinstate-error" id="reinstate-position_title-error">{{ $message }}</small>@enderror
                </div>
                <div class="field">
                    <label class="label" for="reinstate-department_name">Department</label>
                    <input type="text" name="department_name" id="reinstate-department_name" @error('department_name') aria-invalid="true" aria-describedby="reinstate-department_name-error" @enderror class="control" value="{{ old('department_name') }}">
                    @error('department_name')<small class="reinstate-error" id="reinstate-department_name-error">{{ $message }}</small>@enderror
                </div>
                <div class="field">
                    <label class="label" for="reinstate-employment_type">Employment Type</label>
                    <input type="text" name="employment_type" id="reinstate-employment_type" @error('employment_type') aria-invalid="true" aria-describedby="reinstate-employment_type-error" @enderror class="control" value="{{ old('employment_type') }}">
                    @error('employment_type')<small class="reinstate-error" id="reinstate-employment_type-error">{{ $message }}</small>@enderror
                </div>
                <div class="field">
                    <label class="label" for="reinstate-functional_role">Functional Role</label>
                    <input type="text" name="functional_role" id="reinstate-functional_role" @error('functional_role') aria-invalid="true" aria-describedby="reinstate-functional_role-error" @enderror class="control" value="{{ old('functional_role') }}">
                    @error('functional_role')<small class="reinstate-error" id="reinstate-functional_role-error">{{ $message }}</small>@enderror
                </div>
                <div class="field">
                    <label class="label" for="reinstate-grade_level">Grade Level</label>
                    <input type="text" name="grade_level" id="reinstate-grade_level" @error('grade_level') aria-invalid="true" aria-describedby="reinstate-grade_level-error" @enderror class="control" value="{{ old('grade_level') }}">
                    @error('grade_level')<small class="reinstate-error" id="reinstate-grade_level-error">{{ $message }}</small>@enderror
                </div>
            </div>
            <div class="field">
                <label class="label" for="reinstate-appointment_type">Appointment Type</label>
                <input type="text" name="appointment_type" id="reinstate-appointment_type" @error('appointment_type') aria-invalid="true" aria-describedby="reinstate-appointment_type-error" @enderror class="control" value="{{ old('appointment_type') }}">
                    @error('appointment_type')<small class="reinstate-error" id="reinstate-appointment_type-error">{{ $message }}</small>@enderror
            </div>
            <div class="field">
                <label class="label" for="reinstate-reason">Reason</label>
                <textarea name="reason" id="reinstate-reason" @error('reason') aria-invalid="true" aria-describedby="reinstate-reason-error" @enderror class="control" rows="4" required>{{ old('reason') }}</textarea>
                    @error('reason')<small class="reinstate-error" id="reinstate-reason-error">{{ $message }}</small>@enderror
            </div>
            <div class="field">
                <label class="label" for="reinstate-document">Supporting document (optional)</label>
                <input type="file" name="document" id="reinstate-document" @error('document') aria-invalid="true" aria-describedby="reinstate-document-error" @enderror class="control" accept=".pdf,.jpg,.jpeg,.png,.doc,.docx">
                    @error('document')<small class="reinstate-error" id="reinstate-document-error">{{ $message }}</small>@enderror
            </div>
            <label class="confirm-row">
                <input type="checkbox" name="confirmation" value="1" required>
                <span>I understand this immediately reactivates the staff account and creates a new employment period.</span>
            </label>
            <div class="form-actions">
                <button type="submit" class="btn btn-primary">Reinstate Staff</button>
                <a href="{{ route('staff.archive.show', $staff) }}" class="btn btn-ghost">Cancel</a>
            </div>
        </form>
    </div>
</div>
@endsection