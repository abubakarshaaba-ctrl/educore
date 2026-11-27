@extends('layouts.app')
@section('title','Health Records')
@section('page-title','Student Health Records')
@push('styles')
<style>
.card{background:white;border:1px solid var(--border);border-radius:12px;overflow:hidden}
.ch{padding:13px 18px;border-bottom:1px solid var(--border);background:#F8FAFC;font-size:13px;font-weight:700;color:var(--midnight)}
table{width:100%;border-collapse:collapse}
thead th{font-size:10px;font-weight:700;color:var(--slate-light);text-transform:uppercase;letter-spacing:.05em;padding:8px 14px;text-align:left;background:#F8FAFC;border-bottom:1px solid var(--border)}
tbody td{padding:11px 14px;border-bottom:1px solid var(--border);font-size:13px}
tbody tr:last-child td{border-bottom:none}tbody tr:hover td{background:#F8FAFC}
.btn{display:inline-flex;align-items:center;gap:5px;padding:8px 14px;font-size:12.5px;font-weight:600;font-family:inherit;border-radius:8px;border:none;cursor:pointer;text-decoration:none;transition:all 150ms}
.btn-p{background:var(--indigo);color:white}.btn-sm{padding:4px 10px;font-size:11px}
.has-record{color:var(--emerald);font-size:11px;font-weight:600}.no-record{color:var(--slate-light);font-size:11px}
.health-heading{margin-bottom:16px}
.health-heading h1,.health-register h2{margin:0}
.health-heading p{margin:4px 0;color:#475569}
.health-search{display:flex;align-items:end;gap:10px;flex-wrap:wrap;padding:14px 18px}
.health-search label{display:grid;gap:5px;flex:1 1 260px;min-width:0;max-width:460px}
.health-search input{min-width:0;width:100%;min-height:44px;padding:8px 12px;border:1px solid var(--border);border-radius:8px}
.health-register .btn{min-height:44px}
.health-register .health-meta{font-size:12px;color:#475569}
.health-pagination{padding:12px 18px}
@media(max-width:560px){.health-search input{box-sizing:border-box}.health-search .btn{justify-content:center}}
</style>
@endpush
@section('content')
<header class="health-heading"><h1>Student health records</h1><p>Find a student’s health information and emergency contact.</p></header>
<div class="card health-register">
<h2 class="ch">Student register ({{ $students->total() }})</h2>
<form class="health-search" method="GET" action="{{ route('health.index') }}">
    <label for="health-search">Search students<input id="health-search" type="search" name="q" value="{{ $search }}" placeholder="Name or admission number" maxlength="150"></label>
    <button type="submit" class="btn btn-p">Search</button>
    @if($search !== '')<a href="{{ route('health.index') }}" class="btn">Clear search</a>@endif
</form>
<div class="tbl"><table class="finance-responsive-table" role="table">
    <thead role="rowgroup"><tr role="row">
        @foreach(['Student', 'Class', 'Blood group', 'Allergies', 'Emergency contact', 'Action'] as $heading)
            <th scope="col" role="columnheader">{{ $heading }}</th>
        @endforeach
    </tr></thead>
    <tbody role="rowgroup">
    @forelse($students as $student)
    <tr role="row">
        <td role="cell" data-label="Student"><strong>{{ $student->full_name }}</strong><div class="health-meta">{{ $student->admission_number }}</div></td>
        <td role="cell" data-label="Class">{{ optional(optional($student->currentClassArm)->classLevel)->name }} {{ optional($student->currentClassArm)->name }}</td>
        <td role="cell" data-label="Blood group">{{ optional($student->healthRecord)->blood_group ?? '—' }}</td>
        <td role="cell" data-label="Allergies">{{ optional($student->healthRecord)->allergies ? Str::limit($student->healthRecord->allergies,30) : 'None recorded' }}</td>
        <td role="cell" data-label="Emergency contact">{{ optional($student->healthRecord)->emergency_contact_name ?? '—' }}<br>{{ optional($student->healthRecord)->emergency_contact_phone }}</td>
        <td role="cell" data-label="Action"><a href="{{ route('health.show', ['student' => $student, 'q' => $search ?: null]) }}" class="btn btn-p btn-sm">{{ $student->healthRecord ? 'Open record' : 'Add record' }}</a></td>
    </tr>
    @empty
    <tr role="row"><td role="cell" colspan="6" style="text-align:center;padding:30px;color:var(--slate-light)">{{ $search !== '' ? 'No students match your search.' : 'No students found.' }}</td></tr>
    @endforelse
    </tbody>
</table></div>
@if($students->hasPages())<div class="health-pagination">{{ $students->links() }}</div>@endif
</div>
@endsection