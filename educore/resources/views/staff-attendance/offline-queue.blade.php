@extends('layouts.app')
@section('title','Offline Clock-In Queue')
@section('page-title','Staff Attendance')

@push('styles')
<style>
.breadcrumb{display:flex;align-items:center;gap:8px;font-size:13px;color:var(--slate-light);margin-bottom:18px}
.breadcrumb a{color:var(--indigo);text-decoration:none;font-weight:500}
.card{background:white;border:1px solid var(--border);border-radius:12px;overflow:hidden}
.ch{padding:13px 18px;border-bottom:1px solid var(--border);background:#F8FAFC;font-size:13px;font-weight:700}
table{width:100%;border-collapse:collapse}
thead th{font-size:11px;font-weight:600;color:var(--slate-light);text-transform:uppercase;letter-spacing:.05em;padding:9px 14px;text-align:left;background:#F8FAFC;border-bottom:1px solid var(--border)}
tbody td{padding:11px 14px;border-bottom:1px solid var(--border);font-size:13px;vertical-align:middle}
tbody tr:last-child td{border-bottom:none}
.badge{display:inline-flex;font-size:11px;font-weight:700;padding:3px 9px;border-radius:20px}
.b-pending{background:#FFFBEB;color:var(--amber)}.b-applied{background:#ECFDF5;color:var(--emerald)}.b-rejected{background:#FEF2F2;color:var(--crimson)}
.btn{display:inline-flex;align-items:center;gap:5px;padding:6px 12px;font-size:12px;font-weight:600;font-family:inherit;border-radius:7px;border:none;cursor:pointer;text-decoration:none;transition:all 150ms}
.btn-p{background:var(--emerald);color:white}.btn-r{background:#FEF2F2;color:var(--crimson);border:1px solid #FECACA}
.alert-s{background:#ECFDF5;border:1px solid #A7F3D0;border-radius:8px;padding:10px 14px;font-size:13px;color:var(--emerald);margin-bottom:14px}
.nav-tab{display:inline-flex;align-items:center;gap:5px;padding:7px 14px;border-radius:8px;font-size:12.5px;font-weight:600;border:1.5px solid var(--border);background:white;color:var(--slate);text-decoration:none;transition:all 150ms}
.nav-tab:hover{background:#F1F5F9;color:var(--midnight)}
.nav-tab.active{background:var(--indigo);border-color:var(--indigo);color:white}

.page-content .offline-register th,.page-content .offline-register td {text-align:start;overflow-wrap:anywhere}
.page-content .offline-register thead th {background:#eef2f7;color:#334155}
.offline-register td:last-child form {display:inline-flex!important;margin:2px}
.offline-register td:last-child .btn {min-height:40px;justify-content:center}
@media(max-width:900px) {
    .page-content .offline-register table,.offline-register tbody {display:block;min-width:0}
    .offline-register thead {position:absolute;width:1px;height:1px;overflow:hidden;clip-path:inset(50%)}
    .page-content .offline-register tbody tr {display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px;padding:14px;height:auto!important;min-height:0!important;border-bottom:1px solid var(--border)}
    .page-content .offline-register tbody td {display:block;min-width:0;padding:0;border:0;white-space:normal}
    .offline-register td:first-child,.offline-register td:last-child {grid-column:1/-1}
    .offline-register td[data-label]:not(:first-child):not(:last-child)::before {display:block;content:attr(data-label);margin-bottom:4px;color:var(--slate);font:700 11px/1.3 system-ui,sans-serif}
    .offline-register td:last-child form {margin:0 6px 0 0}
}
</style>
@endpush

@section('content')
{{-- Staff Attendance Nav --}}
<div style="display:flex;gap:4px;margin-bottom:20px;flex-wrap:wrap">
    <a href="{{ route('staff-attendance.my') }}"
       class="nav-tab {{ request()->routeIs('staff-attendance.my') ? 'active':'' }}">
        👤 My Attendance
    </a>
    @if(auth()->user()->canManage('staff-attendance'))
    <a href="{{ route('staff-attendance.index') }}"
       class="nav-tab {{ request()->routeIs('staff-attendance.index') ? 'active':'' }}">
        📋 Today's Dashboard
    </a>
    <a href="{{ route('staff-attendance.report') }}"
       class="nav-tab {{ request()->routeIs('staff-attendance.report') ? 'active':'' }}">
        📊 Monthly Report
    </a>
    <a href="{{ route('staff-attendance.qr') }}"
       class="nav-tab {{ request()->routeIs('staff-attendance.qr') ? 'active':'' }}">
        📱 QR Display
    </a>
    <a href="{{ route('staff-attendance.settings') }}"
       class="nav-tab {{ request()->routeIs('staff-attendance.settings*') ? 'active':'' }}">
        ⚙️ Settings
    </a>
    @if($hasPendingOffline)
    <a href="{{ route('staff-attendance.offline-queue') }}"
       class="nav-tab" style="color:var(--amber)">
        📡 Offline Queue
    </a>
    @endif
    <a href="{{ route('staff-attendance.proxy-review') }}"
       class="nav-tab {{ request()->routeIs('staff-attendance.proxy-review') ? 'active':'' }}">
        🪪 Proxy Review
    </a>
    @endif
</div>

<div class="breadcrumb">
    <a href="{{ route('staff-attendance.index') }}">Staff Attendance</a>
    <svg viewBox="0 0 24 24" fill="currentColor" style="width:14px;height:14px"><path d="M10 6L8.59 7.41 13.17 12l-4.58 4.59L10 18l6-6z"/></svg>
    Offline Clock-In Queue
</div>

@if(session('success'))<div class="alert-s">✓ {{ session('success') }}</div>@endif

<div class="card">
    <div class="ch">📡 Pending Offline Clock-Ins — {{ $queue->total() }} record(s)</div>
    <div class="tbl offline-register"><table role="table">
        <thead role="rowgroup"><tr role="row"><th scope="col" role="columnheader">Staff</th><th scope="col" role="columnheader">Clocked By</th><th scope="col" role="columnheader">Date</th><th scope="col" role="columnheader">Clock-In Time</th><th scope="col" role="columnheader">Location</th><th scope="col" role="columnheader">Status</th><th scope="col" role="columnheader">Actions</th></tr></thead>
        <tbody role="rowgroup">
        @forelse($queue as $rec)
        <tr role="row">
            <td role="cell" data-label="Staff"><strong>{{ optional($rec->staff)->name }}</strong></td>
            <td role="cell" data-label="Clocked by" style="font-size:12px;color:var(--slate-light)">{{ optional($rec->clockedBy)->name }}</td>
            <td role="cell" data-label="Date">{{ $rec->attendance_date->format('D d M Y') }}</td>
            <td role="cell" data-label="Clock-in time" style="font-family:monospace;font-weight:700">{{ \Carbon\Carbon::parse($rec->clock_in_time)->format('H:i') }}</td>
            <td role="cell" data-label="Location" style="font-size:11px;color:var(--slate-light)">
                @if($rec->lat && $rec->lng)
                    {{ number_format($rec->lat, 4) }}, {{ number_format($rec->lng, 4) }}
                @else No GPS @endif
            </td>
            <td role="cell" data-label="Status"><span class="badge b-{{ $rec->status }}">{{ ucfirst($rec->status) }}</span></td>
            <td role="cell" data-label="Actions">
                <div style="display:flex;gap:6px">
                    <form method="POST" action="{{ route('staff-attendance.offline.process', $rec) }}" style="display:inline">
                        @csrf
                        <input type="hidden" name="action" value="approve">
                        <button class="btn btn-p">✓ Approve</button>
                    </form>
                    <form method="POST" action="{{ route('staff-attendance.offline.process', $rec) }}" style="display:inline"
                          onsubmit="return confirm('Reject this clock-in?')">
                        @csrf
                        <input type="hidden" name="action" value="reject">
                        <input type="hidden" name="reason" value="Rejected by admin">
                        <button class="btn btn-r">✗ Reject</button>
                    </form>
                </div>
            </td>
        </tr>
        @empty
        <tr role="row"><td role="cell" colspan="7" style="text-align:center;padding:40px;color:var(--slate-light)">No pending offline records.</td></tr>
        @endforelse
        </tbody>
    </table></div>
    <div style="padding:12px 16px">{{ $queue->links() }}</div>
</div>
@endsection