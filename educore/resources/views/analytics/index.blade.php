@extends('layouts.app')
@section('title','Analytics')
@section('page-title','Analytics & Reporting')
@push('styles')
<style>
.quick-links{display:flex;gap:10px;margin-bottom:20px;flex-wrap:wrap}
.ql{display:inline-flex;align-items:center;gap:6px;padding:9px 16px;font-size:13px;font-weight:600;background:white;border:1px solid var(--border);border-radius:8px;text-decoration:none;color:var(--midnight);transition:all 150ms}
.ql:hover{background:var(--indigo);color:white;border-color:var(--indigo)}
.sg{display:grid;grid-template-columns:repeat(4,1fr);gap:14px;margin-bottom:20px}
.sc{background:white;border:1px solid var(--border);border-radius:12px;padding:16px 18px}
.sv{font-size:26px;font-weight:800;letter-spacing:-0.03em}
.sl{font-size:11px;font-weight:600;color:var(--slate-light);text-transform:uppercase;letter-spacing:.05em;margin-top:4px}
.two{display:grid;grid-template-columns:minmax(0,1fr) minmax(0,1fr);gap:16px}
.two>*{min-width:0}
.card{background:white;border:1px solid var(--border);border-radius:12px;overflow:hidden;margin-bottom:16px}
.ch{padding:13px 18px;border-bottom:1px solid var(--border);background:#F8FAFC;font-size:13px;font-weight:700;color:var(--midnight)}
table{width:100%;border-collapse:collapse}
thead th{font-size:10px;font-weight:700;color:var(--slate-light);text-transform:uppercase;letter-spacing:.05em;padding:8px 14px;text-align:left;background:#F8FAFC;border-bottom:1px solid var(--border)}
tbody td{padding:10px 14px;border-bottom:1px solid var(--border);font-size:13px}
tbody tr:last-child td{border-bottom:none}
tbody tr:hover td{background:#F8FAFC}
.bar{background:#F1F5F9;border-radius:4px;height:8px;overflow:hidden;width:100%}
.bar-fill{height:8px;border-radius:4px;background:var(--indigo)}
.badge{display:inline-flex;font-size:11px;font-weight:700;padding:2px 8px;border-radius:20px}
.bg{background:#ECFDF5;color:var(--emerald)}.ba{background:#FFFBEB;color:var(--amber)}.br{background:#FEF2F2;color:var(--crimson)}
@media(max-width:1024px){.sg{grid-template-columns:repeat(2,1fr)}.two{grid-template-columns:1fr}}
@media(max-width:520px){.sg{grid-template-columns:1fr}.quick-links{display:grid;grid-template-columns:1fr}.ql{justify-content:center}}
</style>
@endpush
@section('content')
<div class="reporting-workspace">
<header class="report-heading"><h1>School analytics</h1><p>{{ $session?->name ?? 'All sessions' }} · Academic performance, attendance, and fee collection</p></header>
<nav class="quick-links" aria-label="Analytics reports">
    <a href="{{ route('analytics.class-report') }}" class="ql">Class report</a>
    <a href="{{ route('analytics.subjects') }}" class="ql">Subject analysis</a>
    <a href="{{ route('analytics.teachers') }}" class="ql">Teacher report</a>
    <a href="{{ route('analytics.comparative') }}" class="ql">Term comparison</a>
    <a href="{{ route('analytics.outcomes') }}" class="ql">Student outcomes</a>
    @if(auth()->user()->canAccessModule('exports'))
        <a href="{{ route('exports.index') }}" class="ql">Export data</a>
    @endif
</nav>
<div class="sg">
    <div class="sc">
        <div class="sv" style="color:var(--indigo)">{{ $classPerformance->avg('avg_score') ? number_format($classPerformance->avg('avg_score'),1) : '—' }}</div>
        <div class="sl">School Average</div>
    </div>
    <div class="sc">
        <div class="sv">₦{{ number_format($feeCollection->billed ?? 0) }}</div>
        <div class="sl">Total Billed</div>
    </div>
    <div class="sc">
        <div class="sv" style="color:var(--emerald)">₦{{ number_format($feeCollection->collected ?? 0) }}</div>
        <div class="sl">Fees Collected</div>
    </div>
    <div class="sc">
        @php $rate = $attendanceRate?->total > 0 ? round(($attendanceRate->present/$attendanceRate->total)*100) : 0 @endphp
        <div class="sv" style="color:{{ $rate>=75?'var(--emerald)':($rate>=50?'var(--amber)':' var(--crimson)') }}">{{ $rate }}%</div>
        <div class="sl">Attendance Rate</div>
    </div>
</div>
<div class="two">
<div>
<div class="card">
    <div class="ch">Class Performance Rankings</div>
    <div class="tbl"><table class="report-responsive-table" role="table">
        <thead role="rowgroup"><tr role="row"><th scope="col" role="columnheader">Class</th><th scope="col" role="columnheader" data-numeric>Students</th><th scope="col" role="columnheader" data-numeric>Average</th><th scope="col" role="columnheader">Bar</th></tr></thead>
        <tbody role="rowgroup">
        @forelse($classPerformance as $cls)
        @php $a = round($cls->avg_score,1); @endphp
        <tr role="row">
            <td role="cell" data-label="Class"><strong>{{ $cls->class_name }}</strong></td>
            <td role="cell" data-label="Students" data-numeric>{{ $cls->student_count }}</td>
            <td role="cell" data-label="Average" data-numeric><span class="badge {{ $a>=70?'bg':($a>=50?'ba':'br') }}">{{ $a }}</span></td>
            <td role="cell" data-label="Bar"><div class="bar"><div class="bar-fill" style="width:{{ min($a,100) }}%"></div></div></td>
        </tr>
        @empty
        <tr role="row"><td role="cell" colspan="4" style="text-align:center;padding:30px;color:var(--slate-light)">No data. Compute report cards first.</td></tr>
        @endforelse
        </tbody>
    </table></div>
</div>
</div>
<div>
<div class="card">
    <div class="ch">Subject Performance</div>
    <div class="tbl"><table class="report-responsive-table" role="table">
        <thead role="rowgroup"><tr role="row"><th scope="col" role="columnheader">Subject</th><th scope="col" role="columnheader" data-numeric>Average</th><th scope="col" role="columnheader" data-numeric>Min</th><th scope="col" role="columnheader" data-numeric>Max</th></tr></thead>
        <tbody role="rowgroup">
        @forelse($subjectPerformance as $sub)
        @php $a = round($sub->avg_score,1); @endphp
        <tr role="row">
            <td role="cell" data-label="Subject"><strong>{{ $sub->subject }}</strong></td>
            <td role="cell" data-label="Average" data-numeric><span class="badge {{ $a>=70?'bg':($a>=50?'ba':'br') }}">{{ $a }}</span></td>
            <td role="cell" data-label="Min" data-numeric style="color:var(--crimson)">{{ round($sub->min_score) }}</td>
            <td role="cell" data-label="Max" data-numeric style="color:var(--emerald)">{{ round($sub->max_score) }}</td>
        </tr>
        @empty
        <tr role="row"><td role="cell" colspan="4" style="text-align:center;padding:30px;color:var(--slate-light)">No score data yet.</td></tr>
        @endforelse
        </tbody>
    </table></div>
</div>
</div>
</div>

</div>
@endsection
