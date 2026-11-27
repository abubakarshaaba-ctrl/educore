@extends('layouts.app')
@section('title','CBT Retake Control')
@section('page-title','CBT Retake Control')
@push('styles')
<style>
.retake-shell {max-width:1280px;margin:auto}
.retake-shell .head,.retake-shell .filter-actions {display:flex;align-items:center;justify-content:space-between;gap:12px;flex-wrap:wrap}
.retake-shell .head {margin-bottom:18px}
.retake-shell h1,.retake-shell h2 {margin:0;color:var(--midnight)}
.retake-shell h1 {font-size:23px}
.retake-shell h2 {font-size:16px}
.retake-shell .muted {color:var(--slate);font-size:12px}
.retake-shell .card {background:white;border:1px solid var(--border);border-radius:12px;overflow:hidden;margin-bottom:16px}
.retake-shell .section-title {padding:14px 16px}
.retake-shell .filters {display:grid;grid-template-columns:2fr 1fr 1fr auto;gap:12px;padding:14px 16px;border-top:1px solid var(--border);align-items:end}
.retake-shell label {display:grid;gap:5px;min-width:0;font-size:12px;font-weight:600}
.retake-shell .control {width:100%;min-width:0;border:1px solid var(--border);border-radius:8px;padding:8px;background:#f8fafc;color:var(--midnight);font:inherit;min-height:40px}
.retake-shell .retake-btn {display:inline-flex;align-items:center;justify-content:center;min-height:40px;padding:7px 12px;border-radius:8px;border:1px solid var(--border);background:white;color:var(--midnight);text-decoration:none;font:inherit;font-size:12px;font-weight:700;cursor:pointer}
.retake-shell .primary {background:var(--indigo);color:white}
.retake-shell .danger {background:#fef2f2;color:#991b1b;border-color:#fecaca}
.retake-shell table {min-width:0;margin:0;table-layout:auto}
.retake-shell th,.retake-shell td {padding:11px 12px;text-align:left;vertical-align:top;border-bottom:1px solid var(--border);font-size:13px;overflow-wrap:anywhere}
.retake-shell th {background:#eef2f7;color:#334155;font-size:11px;font-weight:750}
.retake-shell .status {display:inline-block;background:#eef2ff;color:#3730a3;border-radius:12px;padding:3px 8px;font-size:11px;font-weight:700}
.retake-shell .inline-reason {display:grid;gap:8px;margin-top:8px;min-width:145px}
.retake-shell details + details {margin-top:8px}
.retake-shell summary {color:var(--indigo);cursor:pointer;font-weight:700;min-height:36px;padding-block:8px}
.retake-shell .notice {padding:12px;border-radius:8px;margin-bottom:14px;background:#ecfdf5;color:#065f46}
.retake-shell .notice.errors {background:#fef2f2;color:#991b1b}
.retake-shell .notice ul {padding-inline-start:20px}
@media screen and (max-width:1000px) {
    .retake-shell .filters {grid-template-columns:repeat(2,minmax(0,1fr))}
    .retake-shell table,.retake-shell tbody {display:block}
    .retake-shell thead {position:absolute;width:1px;height:1px;overflow:hidden;clip-path:inset(50%)}
    .page-content .retake-shell tbody tr {display:grid;grid-template-columns:repeat(2,minmax(0,1fr));height:auto!important;min-height:0!important;gap:12px;padding:14px;border-top:1px solid var(--border)}
    .page-content .retake-shell tbody td {display:block;padding:0;border:0;min-width:0}
    .retake-shell td[data-label]::before {content:attr(data-label);display:block;margin-bottom:4px;font-size:11px;font-weight:700;color:var(--slate)}
    .retake-shell td:first-child,.retake-shell td:last-child {grid-column:1/-1}
}
@media screen and (max-width:540px) {
    .retake-shell .filters {grid-template-columns:1fr}
    .retake-shell .filter-actions {justify-content:flex-start}
}
.retake-shell .action-toggle {width:fit-content;min-height:40px;padding:9px 12px;border:1px solid var(--border);border-radius:8px;background:#fff}
.retake-shell .attempt-action-options {margin-top:8px}
</style>
@endpush
@section('content')
<div class="retake-shell"><div class="head"><div><h1>Retake control</h1><div class="muted">Authorize one new attempt while keeping the student&rsquo;s previous attempts on record.</div></div><a class="retake-btn" href="{{ route('cbt.exams') }}">Back to exams</a></div>@if(session('success'))<div class="notice" role="status">{{ session('success') }}</div>@endif
@if($errors->any())
    <div class="notice errors" role="alert"><ul>@foreach($errors->all() as $error)<li>{{ $error }}</li>@endforeach</ul></div>
@endif
@if($pendingAuthorizations->count())<section class="card" aria-labelledby="unused-retakes"><h2 class="section-title" id="unused-retakes">Unused authorizations</h2><div class="table-wrap">
<table role="table">
<thead role="rowgroup">
<tr role="row">
<th scope="col" role="columnheader">Student</th>
<th scope="col" role="columnheader">Exam</th>
<th scope="col" role="columnheader">Attempt</th>
<th scope="col" role="columnheader">Authorized by</th>
<th scope="col" role="columnheader">Reason</th>
<th scope="col" role="columnheader">Actions</th></tr></thead>
<tbody role="rowgroup">@foreach($pendingAuthorizations as $authorization)<tr role="row">
<td role="cell" data-label="Student">{{ $authorization->student->full_name }}</td>
<td role="cell" data-label="Exam">{{ $authorization->exam->title }}</td>
<td role="cell" data-label="Attempt">#{{ $authorization->attempt_number }}</td>
<td role="cell" data-label="Authorized by">{{ $authorization->authorizer->name }}</td>
<td role="cell" data-label="Reason">{{ $authorization->reason }}</td>
<td role="cell" data-label="Actions">
<details>
<summary class="action-toggle">Actions</summary>
<form class="inline-reason" method="POST" action="{{ route('cbt.retakes.revoke',$authorization) }}">@csrf<label>Revocation reason<input class="control" name="reason" required minlength="5" maxlength="1000"></label><button class="retake-btn danger">Revoke authorization</button></form></details></td></tr>@endforeach</tbody></table></div></section>@endif
<section class="card" aria-labelledby="retake-attempts"><h2 class="section-title" id="retake-attempts">Exam attempts</h2>
<form class="filters" method="GET" action="{{ route('cbt.retakes') }}">
<label>Student<input class="control" name="student" value="{{ request('student') }}" placeholder="Name or admission number"></label>
<label>Exam<select class="control" name="exam_id"><option value="">All exams</option>@foreach($exams as $exam)<option value="{{ $exam->id }}" @selected(request('exam_id')==$exam->id)>{{ $exam->title }}</option>@endforeach</select></label>
<label>Status<select class="control" name="status"><option value="">All statuses</option>@foreach(['in_progress','submitted','auto_submitted','graded','invalidated','cancelled'] as $status)<option value="{{ $status }}" @selected(request('status')===$status)>{{ ucfirst(str_replace('_', ' ', $status)) }}</option>@endforeach</select></label><div class="filter-actions"><button class="retake-btn primary">Filter</button>@if(request()->anyFilled(['student', 'exam_id', 'status']))<a class="retake-btn" href="{{ route('cbt.retakes') }}">Clear</a>@endif</div></form>
<div class="table-wrap">
<table role="table">
<thead role="rowgroup">
<tr role="row">
<th scope="col" role="columnheader">Student</th>
<th scope="col" role="columnheader">Exam</th>
<th scope="col" role="columnheader">Attempt</th>
<th scope="col" role="columnheader">Status</th>
<th scope="col" role="columnheader">Score</th>
<th scope="col" role="columnheader">Integrity</th>
<th scope="col" role="columnheader">Actions</th></tr></thead>
<tbody role="rowgroup">@forelse($attempts as $attempt)<tr role="row" id="attempt-{{ $attempt->id }}">
<td role="cell" data-label="Student"><strong>{{ $attempt->student->full_name }}</strong><div class="muted">{{ $attempt->student->admission_number }}</div></td>
<td role="cell" data-label="Exam">{{ $attempt->exam->title }}<div class="muted">{{ $attempt->exam->questionBank->subject->name ?? '' }}</div></td>
<td role="cell" data-label="Attempt">#{{ $attempt->attempt_number }} @if($attempt->is_active_result)<div class="muted">Active result</div>@endif</td>
<td role="cell" data-label="Status"><span class="status">{{ ucfirst(str_replace('_', ' ', $attempt->status)) }}</span></td>
<td role="cell" data-label="Score">{{ $attempt->raw_score===null?'Pending':$attempt->raw_score.'/'.$attempt->maximum_score }}</td>
<td role="cell" data-label="Integrity">{{ $attempt->focus_loss_count }} {{ \Illuminate\Support\Str::plural('event', $attempt->focus_loss_count) }}</td>
<td role="cell" data-label="Actions">
@if($attempt->isFinal())
<details>
    <summary class="action-toggle">Actions</summary>
    <div class="attempt-action-options">
    <details>
    <summary>Authorize retake</summary>
    <form class="inline-reason" method="POST" action="{{ route('cbt.retakes.authorize', [$attempt->exam, $attempt->student]) }}">
        @csrf
        <label>Retake reason<input class="control" name="reason" required minlength="5" maxlength="1000"></label>
        <button class="retake-btn primary">Authorize</button>
    </form>
    </details>
    @unless($attempt->isInvalid())
    <details>
<summary>Invalidate attempt</summary>
<form class="inline-reason" method="POST" action="{{ route('cbt.attempts.invalidate',$attempt) }}">@csrf<label>Invalidation reason<input class="control" name="reason" required minlength="5" maxlength="1000"></label><button class="retake-btn danger">Invalidate</button></form>
    </details>
    @endunless
    </div>
</details>
@else
    <span class="muted">Available after the attempt ends</span>
@endif
</td></tr>@empty<tr role="row">
<td role="cell" colspan="7" style="text-align:center;padding:30px;color:var(--slate)">No attempts match the filters.</td></tr>@endforelse</tbody></table></div></section><div style="margin-top:12px">{{ $attempts->links() }}</div></div>
@endsection