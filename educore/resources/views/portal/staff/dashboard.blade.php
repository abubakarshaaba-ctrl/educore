@extends('layouts.app')
@section('title','My Dashboard')
@section('page-title','My Dashboard')

@push('styles')
<style>
.sp-banner{display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:16px;padding-bottom:18px;margin-bottom:18px;border-bottom:1px solid var(--border)}
.sp-banner-main{min-width:0;flex:1 1 240px}
.sp-banner-eyebrow{font-size:11px;font-weight:700;color:var(--slate);margin-bottom:4px}
.sp-banner-name{margin:0;font:600 clamp(24px,3vw,32px)/1.2 Georgia,"Times New Roman",serif;color:var(--brand-navy);overflow-wrap:anywhere}
.sp-banner-sub{font-size:13px;color:var(--slate);margin-top:4px}
.sp-banner-id{text-align:right;color:var(--slate)}
.sp-banner-id .lbl,.sp-banner-id .school{font-size:11px}
.sp-banner-id .val{font-size:14px;font-weight:700;color:var(--brand-navy)}

.sp-stats{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));border:1px solid var(--border);border-radius:6px;background:#fff;margin-bottom:16px}
.sp-stat{padding:14px 16px;min-width:0;border-right:1px solid var(--border)}
.sp-stat:last-child{border-right:0}
.sp-stat-val{font-size:23px;font-weight:800;color:var(--brand-navy);overflow-wrap:anywhere}
.sp-stat-label{font-size:11px;font-weight:700;text-transform:uppercase;letter-spacing:.04em;color:var(--slate);margin-top:4px}

.sp-actions{margin-bottom:16px}
.sp-actions:not(:has(.sp-ql)){display:none}
.sp-quick{display:grid;grid-template-columns:repeat(auto-fit,minmax(min(140px,100%),1fr));gap:8px;padding:12px}
.sp-ql{display:flex;align-items:center;gap:8px;min-height:44px;padding:8px;border-radius:5px;border:1px solid var(--border);text-decoration:none;font-size:12px;font-weight:700;color:var(--brand-navy)}
.sp-ql:hover{background:#f6f8fb}
.sp-ql:focus-visible{outline:3px solid var(--brand-gold);outline-offset:2px}
.sp-ql span{display:grid;place-items:center;flex:0 0 30px;height:30px;border-radius:5px;background:#eef2f7}

.sp-grid{display:grid;grid-template-columns:1fr 1fr;gap:16px;margin-bottom:16px}
.sp-card{min-width:0;background:white;border:1px solid var(--border);border-radius:6px;overflow:hidden}
.sp-schedule{margin-bottom:16px}
.sp-schedule-scroll{overflow-x:auto;-webkit-overflow-scrolling:touch}
.sp-card-head{padding:13px 18px;border-bottom:1px solid var(--border);background:#F8FAFC;display:flex;align-items:center;justify-content:space-between;font:600 17px/1.25 Georgia,"Times New Roman",serif;color:var(--brand-navy)}
.sp-card-head h2{margin:0;font:inherit}
.sp-row{display:flex;align-items:center;justify-content:space-between;padding:11px 18px;border-bottom:1px solid var(--border)}
.sp-row:last-child{border-bottom:none}
.sp-badge{font-size:10px;font-weight:700;padding:2px 8px;border-radius:20px;text-transform:capitalize}
.sp-badge-paid{background:#ECFDF5;color:#059669}
.sp-badge-pending{background:#FFFBEB;color:#D97706}
.sp-empty{padding:36px;text-align:center;color:var(--slate-light,#7A7F87);font-size:13px}
.sp-empty-icon{font-size:28px;margin-bottom:8px}

.sp-tt-table{width:100%;border-collapse:collapse;font-size:13px}
.sp-tt-table th{font-size:11px;font-weight:700;text-transform:uppercase;letter-spacing:.05em;color:var(--slate-light,#7A7F87);padding:10px 16px;text-align:left;background:#F8FAFC;border-bottom:1px solid var(--border)}
.sp-tt-table td{padding:10px 16px;border-bottom:1px solid var(--border)}
.sp-tt-table tr:last-child td{border-bottom:none}

@media(max-width:1000px){
    .sp-stats{grid-template-columns:repeat(2,minmax(0,1fr))}
    .sp-stat:nth-child(2){border-right:0}
    .sp-stat:nth-child(-n+2){border-bottom:1px solid var(--border)}
    .sp-grid{grid-template-columns:1fr}
}
@media(max-width:600px){
    .sp-banner{gap:10px}
    .sp-banner-id{text-align:left}
    .sp-stat{padding:12px}
    .sp-stat-val{font-size:20px}
    .sp-quick{grid-template-columns:repeat(2,minmax(0,1fr))}
    .sp-tt-table{table-layout:fixed;min-width:0!important;font-size:11px}
    .sp-tt-table th,.sp-tt-table td{padding:8px 6px;white-space:normal;overflow-wrap:anywhere}
    .sp-tt-table th{font-size:9px}
    .sp-tt-table td:last-child{min-width:48px}
}
@media(max-width:360px){.sp-quick{grid-template-columns:1fr}}
</style>
@endpush

@section('content')

{{-- Welcome banner --}}
<div class="sp-banner">
    <div class="sp-banner-main">
        <div class="sp-banner-eyebrow">Welcome back</div>
        <h1 class="sp-banner-name">{{ $user->name }}</h1>
        <div class="sp-banner-sub">
            {{ ucwords(str_replace('_', ' ', $user->role ?? '')) }}
            @if($currentTerm) · {{ $currentTerm->name }} @endif
        </div>
    </div>
    <div class="sp-banner-id">
        <div class="lbl">Staff ID</div>
        <div class="val">{{ $user->staff_id ?? '—' }}</div>
        <div class="school">{{ optional($tenant)->name }}</div>
    </div>
</div>

{{-- Priority teaching tasks — authorization remains the source of truth. --}}
<section class="sp-card sp-actions" aria-labelledby="staff-actions-title">
    <div class="sp-card-head"><h2 id="staff-actions-title">Priority Actions</h2></div>
    <div class="sp-quick">
    @if($user->canAccessModule('attendance'))
    <a href="{{ route('attendance.index') }}" class="sp-ql">
        <span aria-hidden="true">📋</span>Mark Attendance
    </a>
    @endif
    @if($user->canAccessModule('scores.entry'))
    <a href="{{ route('scores.index') }}" class="sp-ql">
        <span aria-hidden="true">✏️</span>Enter Scores
    </a>
    @endif
    @if($user->canAccessModule('lesson-planner'))
    <a href="{{ route('lesson-planner.index') }}" class="sp-ql">
        <span aria-hidden="true">📝</span>Lesson Planner
    </a>
    @endif
    @if($user->canAccessModule('classes'))
    <a href="{{ route('classes.index') }}" class="sp-ql">
        <span aria-hidden="true">🏫</span>My Classes
    </a>
    @endif
    @if($user->canAccessModule('timetable.view') || $user->canAccessModule('timetable'))
    <a href="{{ route('timetable.index') }}" class="sp-ql">
        <span aria-hidden="true">📅</span>My Timetable
    </a>
    @endif
    @if($user->canAccessModule('messages'))
    <a href="{{ route('staff.portal.messages') }}" class="sp-ql">
        <span aria-hidden="true">💬</span>Messages
    </a>
    @endif
    </div>
</section>

{{-- KPI stat cards --}}
<div class="sp-stats">
    <div class="sp-stat">
        <div class="sp-stat-val">₦{{ number_format(optional($latestPayslip)->net_pay ?? 0) }}</div>
        <div class="sp-stat-label">Last Net Pay</div>
    </div>
    <div class="sp-stat">
        <div class="sp-stat-val">{{ $recentPayroll->count() }}</div>
        <div class="sp-stat-label">Payslips Available</div>
    </div>
    <div class="sp-stat">
        <div class="sp-stat-val">{{ $timetable->flatten()->count() }}</div>
        <div class="sp-stat-label">Weekly Periods</div>
    </div>
    <div class="sp-stat">
        <div class="sp-stat-val">{{ $announcements->count() }}</div>
        <div class="sp-stat-label">Notices</div>
    </div>
</div>

{{-- Weekly timetable (teachers only) --}}
@if($timetable->isNotEmpty())
<section class="sp-card sp-schedule" aria-labelledby="staff-timetable-title">
    <div class="sp-card-head"><h2 id="staff-timetable-title">My Weekly Timetable</h2></div>
    <div class="sp-schedule-scroll responsive-table" tabindex="0" role="region" aria-label="Weekly timetable table"><table class="sp-tt-table">
        <thead><tr><th>Day</th><th>Period</th><th>Subject</th><th>Class</th><th>Time</th></tr></thead>
        <tbody>
        @foreach(['Monday','Tuesday','Wednesday','Thursday','Friday'] as $day)
            @if($timetable->has($day))
                @foreach($timetable[$day] as $i => $p)
                <tr>
                    @if($i === 0)<td rowspan="{{ $timetable[$day]->count() }}" style="font-weight:700;color:var(--midnight);vertical-align:top">{{ $day }}</td>@endif
                    <td style="color:var(--slate-light,#7A7F87)">{{ $i + 1 }}</td>
                    <td style="font-weight:600">{{ optional($p->subject)->name ?? '—' }}</td>
                    <td>{{ optional(optional($p->classArm)->classLevel)->name }} {{ optional($p->classArm)->name }}</td>
                    <td style="font-family:monospace;font-size:12px">{{ substr($p->start_time,0,5) }} – {{ substr($p->end_time,0,5) }}</td>
                </tr>
                @endforeach
            @endif
        @endforeach
        </tbody>
    </table></div>
</section>
@endif

<div class="sp-grid">
    {{-- Recent payroll --}}
    <div class="sp-card">
        <div class="sp-card-head">
            <span>Recent Payslips</span>
            <a href="{{ route('staff.portal.payroll') }}" style="font-size:11px;color:var(--indigo);font-weight:600;text-decoration:none">All →</a>
        </div>
        @forelse($recentPayroll as $item)
        <div class="sp-row">
            <div>
                <div style="font-weight:600;font-size:13px;color:var(--midnight)">{{ optional($item->period)->title ?? '—' }}</div>
                <div style="font-size:11px;color:var(--slate-light,#7A7F87)">
                    {{ optional($item->period)->period_start ? \Carbon\Carbon::parse($item->period->period_start)->format('M Y') : '' }}
                </div>
            </div>
            <div style="text-align:right">
                <div style="font-weight:700;color:#059669">₦{{ number_format($item->net_pay) }}</div>
                <span class="sp-badge {{ $item->payment_status === 'paid' ? 'sp-badge-paid' : 'sp-badge-pending' }}">
                    {{ ucfirst($item->payment_status ?? 'pending') }}
                </span>
            </div>
        </div>
        @empty
        <div class="sp-empty"><div class="sp-empty-icon">💰</div>No payslips generated yet.</div>
        @endforelse
    </div>

    {{-- Announcements --}}
    <div class="sp-card">
        <div class="sp-card-head"><span>School Notices</span></div>
        @forelse($announcements as $ann)
        <div class="sp-row" style="display:block">
            <div style="font-weight:600;font-size:13px;color:var(--midnight)">{{ $ann->title }}</div>
            <div style="font-size:11px;color:var(--slate-light,#7A7F87);margin-top:2px">
                {{ $ann->publish_date ? \Carbon\Carbon::parse($ann->publish_date)->format('d M Y') : '' }}
            </div>
        </div>
        @empty
        <div class="sp-empty"><div class="sp-empty-icon">📢</div>No notices.</div>
        @endforelse
    </div>
</div>

@endsection
