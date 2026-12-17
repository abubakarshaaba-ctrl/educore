@extends('layouts.app')
@section('title', 'Mark Attendance')
@section('page-title', 'Attendance')

@push('styles')
<style>
    .context-bar { background:white;border:1px solid var(--border);border-radius:10px;padding:14px 20px;margin-bottom:16px;display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:10px; }
    .context-info h2 { font-size:15px;font-weight:700;color:var(--midnight); }
    .context-info p { font-size:13px;color:var(--slate);margin-top:2px; }
    .alert-success { background:#ECFDF5;border:1px solid #A7F3D0;border-radius:8px;padding:12px 16px;font-size:13px;color:var(--emerald);margin-bottom:16px; }
    .sheet-card { background:white;border:1px solid var(--border);border-radius:12px;box-shadow:0 1px 3px rgba(0,0,0,0.05);overflow:hidden; }
    .attendance-register { width:100%;min-width:0; }
    .attendance-register th,.attendance-register td { padding:10px 16px; }
    .attendance-register td { font-size:13px;vertical-align:middle; }
    .attendance-register .status-th { width:55%; }
    .attendance-register .student-index { color:var(--slate);margin-right:6px; }
    .student-name { font-weight:600;color:var(--midnight); }
    .student-adm  { font-size:11px;color:var(--slate-light); }

    .status-options { margin:5px 0;display:flex;gap:6px;flex-wrap:wrap;min-width:0;border:0;padding:0; }
    .status-radio,.status-options legend { position:absolute;width:1px;height:1px;overflow:hidden;clip-path:inset(50%); }
    .status-radio:focus-visible + .status-label { outline:2px solid var(--indigo);outline-offset:2px; }
    .status-label { padding:5px 10px;border-radius:6px;font-size:11px;font-weight:700;cursor:pointer;border:1.5px solid var(--border);color:var(--slate);transition:background 150ms;min-height:36px;display:inline-flex;align-items:center;white-space:nowrap; }
    .status-label:hover { border-color:var(--indigo);color:var(--indigo); }
    .status-radio.present:checked + .status-label { background:#ECFDF5;border-color:#059669;color:#059669; }
    .status-radio.absent:checked  + .status-label { background:#FEF2F2;border-color:#DC2626;color:#DC2626; }

    .sheet-footer { padding:14px 20px;border-top:1px solid var(--border);background:#F8FAFC;display:flex;align-items:center;justify-content:space-between;gap:12px;flex-wrap:wrap; }
    .bulk-actions { display:flex;gap:8px;flex-wrap:wrap; }
    .bulk-btn { padding:7px 14px;font-size:12px;font-weight:600;font-family:inherit;border-radius:7px;border:1.5px solid var(--border);background:white;cursor:pointer;transition:all 150ms; }
    .bulk-btn:hover { border-color:var(--indigo);color:var(--indigo); }
    .btn { display:inline-flex;align-items:center;gap:6px;padding:9px 18px;font-size:13px;font-weight:600;font-family:inherit;border-radius:8px;border:none;cursor:pointer;transition:background 150ms; }
    .btn-primary { background:var(--indigo);color:white; }
    .btn-primary:hover { background:#1D4ED8; }
    .btn-ghost { background:white;color:var(--midnight);border:1px solid var(--border); }
    @media(max-width:600px) {
        .attendance-register { table-layout:fixed;min-width:0!important; }
        .attendance-register th,.attendance-register td { padding:8px; }
        .status-options { display:grid;grid-template-columns:repeat(2,minmax(0,1fr)); }
        .status-label { justify-content:center;padding:4px; }
        .sheet-footer { padding:12px; }
        .student-name { overflow-wrap:anywhere; }
    }
</style>
@endpush

@section('content')

@if(session('success'))<div class="alert-success">{{ session('success') }}</div>@endif
@if($errors->any())
<div class="alert-error" style="background:#FEF2F2;border:1px solid #FCA5A5;color:#991B1B;padding:12px 16px;border-radius:8px;margin-bottom:16px;font-size:13px">
    @foreach($errors->all() as $error)
        <div>{{ $error }}</div>
    @endforeach
</div>
@endif
@if($readOnlyReason !== null)
<div class="alert-error" style="background:#FFFBEB;border:1px solid #FCD34D;color:#92400E;padding:12px 16px;border-radius:8px;margin-bottom:16px;font-size:13px">
    <strong>View only.</strong> {{ $readOnlyReason }}
    @if($term?->start_date && $term?->end_date)
        Current term runs from {{ $term->start_date->format('j M Y') }} to {{ $term->end_date->format('j M Y') }}.
    @endif
</div>
@endif

<div class="context-bar">
    <div class="context-info">
        <h2>{{ $classArm->classLevel->name }} {{ $classArm->name }} — {{ date('l, d F Y', strtotime($date)) }}</h2>
        <p>{{ $students->count() }} students · {{ $readOnlyReason === null ? 'Mark both sessions, then save once' : 'View only' }}</p>
    </div>
    <div style="display:flex;gap:8px">
        <a href="{{ route('attendance.index') }}" class="btn btn-ghost" style="font-size:12px;padding:7px 12px">← Back</a>
    </div>
</div>

<form method="GET" action="{{ route('attendance.sheet') }}" style="display:flex;align-items:center;gap:10px;flex-wrap:wrap;margin-bottom:14px">
    <input type="hidden" name="class_arm_id" value="{{ $classArm->id }}">
    <label for="register-date">Register date</label>
    <input type="date" id="register-date" name="date" value="{{ $date }}" max="{{ today()->toDateString() }}" required>
    <button type="submit" class="btn btn-ghost">Open date</button>
</form>

<form id="attendance-register" method="POST" action="{{ route('attendance.save') }}">
    @csrf
    <input type="hidden" name="class_arm_id" value="{{ $classArm->id }}">
    <input type="hidden" name="date" value="{{ $date }}">
    <input type="hidden" name="term_id" value="{{ $currentTermId ?? '' }}">

    <div class="sheet-card">
        <div class="responsive-table"><table class="attendance-register">
            <thead>
                <tr>
                    <th scope="col">Student</th>
                    <th scope="col" class="status-th">Attendance status</th>
                </tr>
            </thead>
            <tbody>
                @forelse($students as $i => $student)
                @php $rec = $existing->get($student->id); @endphp
                <tr>
                    <td>
                        <div class="student-name"><span class="student-index">{{ $i + 1 }}.</span>{{ $student->full_name }}</div>
                        <div class="student-adm">{{ $student->admission_number }}</div>
                    </td>
                    <td>
                        @if($rec && $rec->afternoon_status === null)
                        <small>Historical daily mark · {{ ucfirst($rec->status) }}@if($readOnlyReason === null) · Saving replaces it with two sessions.@endif</small>
                        @endif
                        @foreach(['morning' => $rec?->morningMark(), 'afternoon' => $rec?->afternoon_status] as $session => $saved)
                        <fieldset class="status-options" @disabled($readOnlyReason !== null)>
                            <legend>{{ ucfirst($session) }} for {{ $student->full_name }}</legend>
                            <strong style="grid-column:1/-1;flex-basis:100%" aria-hidden="true">{{ ucfirst($session) }}</strong>
                            @foreach($attendanceStatuses as $status)
                            <input type="radio" required class="status-radio {{ $status }}"
                                name="attendance[{{ $student->id }}][{{ $session }}]"
                                id="att_{{ $student->id }}_{{ $session }}_{{ $status }}"
                                value="{{ $status }}" @checked(old("attendance.{$student->id}.{$session}", $saved) === $status)>
                            <label for="att_{{ $student->id }}_{{ $session }}_{{ $status }}" class="status-label">
                                {{ ucfirst($status) }}
                            </label>
                            @endforeach
                        </fieldset>
                        @endforeach
                    </td>
                </tr>
                @empty
                <tr><td colspan="2">No students are enrolled in this class.</td></tr>
                @endforelse
            </tbody>
        </table></div>

        @if($readOnlyReason === null && $students->isNotEmpty())
        <div class="sheet-footer">
            <div class="bulk-actions">
                <span style="font-size:12px;color:var(--slate);margin-right:4px">Both sessions for all:</span>
                @foreach($attendanceStatuses as $status)
                <button type="button" class="bulk-btn" onclick="markAll('{{ $status }}')">{{ ucfirst($status) }}</button>
                @endforeach
            </div>
            <button type="submit" class="btn btn-primary">
                <svg width="14" height="14" viewBox="0 0 24 24" fill="currentColor"><path d="M17 3H5c-1.11 0-2 .9-2 2v14c0 1.1.89 2 2 2h14c1.1 0 2-.9 2-2V7l-4-4zm-5 16c-1.66 0-3-1.34-3-3s1.34-3 3-3 3 1.34 3 3-1.34 3-3 3zm3-10H5V5h10v4z"/></svg>
                Save both sessions
            </button>
        </div>
        @endif
    </div>
</form>

@push('scripts')
<script>
function markAll(status) {
    document.querySelectorAll(`#attendance-register input[type="radio"][value="${status}"]`).forEach(r => r.checked = true);
}
</script>
@endpush
@endsection
