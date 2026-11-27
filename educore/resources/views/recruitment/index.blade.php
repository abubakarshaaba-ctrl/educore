@extends('layouts.app')
@section('title','Recruitment')
@section('page-title','Recruitment & Applicant Tracking')
@push('styles')
<style>
.card{background:white;border:1px solid var(--border);border-radius:12px;overflow:hidden;margin-bottom:16px}
.ch{padding:13px 18px;border-bottom:1px solid var(--border);background:#F8FAFC;font-size:13px;font-weight:700;color:var(--midnight)}
.cb{padding:18px}
.fr{display:grid;grid-template-columns:1fr 1fr;gap:12px}
.fg{display:flex;flex-direction:column;gap:5px;margin-bottom:12px}
.fl{font-size:11px;font-weight:600;color:var(--slate);text-transform:uppercase;letter-spacing:.05em}
.fc{padding:9px 12px;font-size:13px;font-family:inherit;border:1px solid var(--border);border-radius:8px;background:#F8FAFC;outline:none;width:100%}
.fc:focus{border-color:var(--indigo);background:white}
.btn{display:inline-flex;align-items:center;gap:6px;padding:9px 18px;font-size:13px;font-weight:600;border-radius:8px;border:none;cursor:pointer;font-family:inherit}
.btn-p{background:var(--indigo);color:white}
.btn-danger{background:#FEF2F2;color:#DC2626;border:1px solid #FECACA;padding:5px 10px;font-size:11px}
table{width:100%;border-collapse:collapse;font-size:13px}
th{padding:9px 14px;background:#F8FAFC;border-bottom:1px solid var(--border);font-size:10px;font-weight:700;text-transform:uppercase;letter-spacing:.06em;color:#94A3B8;text-align:left}
td{padding:10px 14px;border-bottom:1px solid var(--border)}
tr:last-child td{border:none}
.badge{display:inline-flex;font-size:10px;font-weight:700;padding:2px 8px;border-radius:20px;text-transform:capitalize}
.b-open{background:#ECFDF5;color:#059669}.b-closed{background:#F1F5F9;color:#475569}
@media(max-width:600px){.fr{grid-template-columns:1fr}}

.recruitment-register {overflow-x:auto}
.page-content .recruitment-register th,.page-content .recruitment-register td {text-align:start;overflow-wrap:anywhere}
.page-content .recruitment-register thead th {background:#eef2f7;color:#334155}
.recruitment-register .btn {min-height:40px}
@media(max-width:850px) {
    .page-content .recruitment-register table,.recruitment-register tbody {display:block;min-width:0}
    .recruitment-register thead {position:absolute;width:1px;height:1px;overflow:hidden;clip-path:inset(50%)}
    .page-content .recruitment-register tbody tr {display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px;padding:14px;height:auto!important;min-height:0!important;border-bottom:1px solid var(--border)}
    .page-content .recruitment-register tbody td {display:block;min-width:0;padding:0;border:0;white-space:normal}
    .recruitment-register td:first-child,.recruitment-register td:last-child {grid-column:1/-1}
    .recruitment-register td[data-label]:not(:first-child):not(:last-child)::before {display:block;content:attr(data-label);margin-bottom:4px;color:var(--slate);font-size:11px;font-weight:700}
}

.recruitment-feedback {margin:0 0 14px;padding:12px 14px;border:1px solid #a7f3d0;border-radius:8px;background:#ecfdf5;color:#065f46;overflow-wrap:anywhere}
.recruitment-feedback.is-error {border-color:#fecaca;background:#fef2f2;color:#991b1b}
.recruitment-feedback ul {margin:6px 0 0;padding-inline-start:20px}

.page-content form .fg {min-width:0}
.page-content form .fc {max-width:100%;min-width:0;box-sizing:border-box}
</style>
@endpush
@section('content')
@if(session('success'))<p class="recruitment-feedback" role="status">{{ session('success') }}</p>@endif
@if($errors->any())
    <div class="recruitment-feedback is-error" role="alert">
        <strong>Review the following fields</strong>
        <ul>@foreach($errors->all() as $error)<li>{{ $error }}</li>@endforeach</ul>
    </div>
@endif
<div class="card">
    <div class="ch">Public Careers Page</div>
    <div class="cb" style="display:flex;align-items:center;gap:10px;flex-wrap:wrap">
        <span style="font-size:13px;color:var(--slate)">Share this link with candidates:</span>
        <code style="background:#F8FAFC;border:1px solid var(--border);border-radius:6px;padding:6px 10px;font-size:12px">{{ $careersUrl }}</code>
        <a href="{{ $careersUrl }}" target="_blank" class="btn" style="background:#F1F5F9;color:#475569;padding:6px 12px;font-size:12px">Open ↗</a>
    </div>
</div>

<div class="card">
    <div class="ch">Post a Job Opening</div>
    <div class="cb">
        <form method="POST" action="{{ route('recruitment.postings.store') }}">
            @csrf
            <div class="fr">
                <div class="fg"><label class="fl" for="opening-title">Title *</label><input type="text" name="title" id="opening-title" class="fc" placeholder="e.g. Mathematics Teacher" required value="{{ old('title') }}"></div>
                <div class="fg"><label class="fl" for="opening-department">Department</label><input type="text" name="department" id="opening-department" class="fc" value="{{ old('department') }}"></div>
            </div>
            <div class="fg"><label class="fl" for="opening-description">Description</label><textarea name="description" id="opening-description" class="fc" rows="2">{{ old('description') }}</textarea></div>
            <div class="fg"><label class="fl" for="opening-requirements">Requirements</label><textarea name="requirements" id="opening-requirements" class="fc" rows="2">{{ old('requirements') }}</textarea></div>
            <div class="fg" style="max-width:220px"><label class="fl" for="opening-closes_at">Closes On</label><input type="date" name="closes_at" id="opening-closes_at" class="fc" value="{{ old('closes_at') }}"></div>
            <button type="submit" class="btn btn-p">Post Job Opening</button>
        </form>
    </div>
</div>

<div class="card">
    <div class="ch">Job Postings</div>
    <div class="recruitment-register"><table role="table">
        <thead role="rowgroup"><tr role="row"><th scope="col" role="columnheader">Title</th><th scope="col" role="columnheader">Department</th><th scope="col" role="columnheader">Applicants</th><th scope="col" role="columnheader">Status</th><th scope="col" role="columnheader">Actions</th></tr></thead>
        <tbody role="rowgroup">
        @forelse($postings as $p)
        <tr role="row">
            <td role="cell" data-label="Title"><a href="{{ route('recruitment.show', $p) }}" style="color:var(--indigo);font-weight:600;text-decoration:none">{{ $p->title }}</a></td>
            <td role="cell" data-label="Department">{{ $p->department ?? '—' }}</td>
            <td role="cell" data-label="Applicants">{{ $p->applicants_count }}</td>
            <td role="cell" data-label="Status"><span class="badge b-{{ $p->status }}">{{ ucfirst($p->status) }}</span></td>
            <td role="cell" data-label="Actions">
                @if($p->status === 'open')
                <form method="POST" action="{{ route('recruitment.postings.close', $p) }}" onsubmit="return confirm('Close this job posting?')">@csrf @method('PATCH')<button class="btn btn-danger">Close</button></form>
                @endif
            </td>
        </tr>
        @empty
        <tr role="row"><td role="cell" colspan="5" style="text-align:center;padding:30px;color:#94A3B8">No job postings yet.</td></tr>
        @endforelse
        </tbody>
    </table></div>
</div>
@endsection