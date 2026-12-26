@extends('layouts.app')
@section('title','Export Data')
@section('page-title','Export Data')
@push('styles')
<style>
.export-grid{display:grid;grid-template-columns:repeat(3,1fr);gap:16px}
.export-card{background:white;border:1px solid var(--border);border-radius:12px;padding:24px;display:flex;flex-direction:column;gap:12px}
.export-icon{width:48px;height:48px;border-radius:12px;display:flex;align-items:center;justify-content:center;font-size:22px}
.export-title{font-size:15px;font-weight:700;color:var(--midnight)}
.export-desc{font-size:13px;color:var(--slate);line-height:1.5}
.fg{display:flex;flex-direction:column;gap:5px}
.fl{font-size:11px;font-weight:600;color:var(--slate);text-transform:uppercase;letter-spacing:.05em}
.fc{padding:9px 12px;font-size:13px;font-family:inherit;border:1px solid var(--border);border-radius:8px;background:#F8FAFC;outline:none;width:100%}
.btn{display:inline-flex;align-items:center;gap:6px;padding:9px 18px;font-size:13px;font-weight:600;font-family:inherit;border-radius:8px;border:1px solid transparent;cursor:pointer;transition:all 150ms;text-decoration:none;justify-content:center;width:100%}
.btn-p{background:var(--indigo);color:white}.btn-g{background:var(--emerald);color:white}
@media(max-width:768px){.export-grid{grid-template-columns:1fr}}
</style>
@endpush
@section('content')
<div class="reporting-workspace">
<header class="report-heading"><h1>Export data</h1><p>Choose a report and download a CSV for the selected class, term, or session.</p></header>
<div class="export-grid">
    <div class="export-card">
        <div class="export-icon" style="background:#EFF6FF">📊</div>
        <div class="export-title">Broadsheet CSV</div>
        <div class="export-desc">Export full class broadsheet with all students, scores, averages and positions.</div>
        <form method="GET" action="{{ route('exports.broadsheet') }}">
            <div class="fg" style="margin-bottom:10px">
                <label for="broadsheet-class" class="fl">Class</label>
                <select id="broadsheet-class" name="class_arm_id" class="fc" required>
                    <option value="">Select class</option>
                    @foreach($classArms as $arm)
                        <option value="{{ $arm->id }}">{{ $arm->classLevel?->name ?? 'Class' }} {{ $arm->name }}</option>
                    @endforeach
                </select>
            </div>
            <div class="fg" style="margin-bottom:12px">
                <label for="broadsheet-term" class="fl">Term</label>
                <select id="broadsheet-term" name="term_id" class="fc" required>
                    <option value="">Select term</option>
                    @foreach($terms as $t)
                        <option value="{{ $t->id }}">{{ $t->name }} — {{ $t->session?->name ?? 'Session unavailable' }}</option>
                    @endforeach
                </select>
            </div>
            <button type="submit" class="btn btn-p">⬇ Download Broadsheet</button>
        </form>
    </div>
    <div class="export-card">
        <div class="export-icon" style="background:#ECFDF5">👥</div>
        <div class="export-title">Student List CSV</div>
        <div class="export-desc">Export all active students with class assignments and personal details.</div>
        <form method="GET" action="{{ route('exports.students') }}">
        <div class="fg" style="margin-bottom:12px">
            <label class="fl" for="scls">Filter by Class (optional)</label>
            <select id="scls" name="class_arm_id" class="fc">
                <option value="">All Classes</option>
                @foreach($classArms as $arm)
                    <option value="{{ $arm->id }}">{{ $arm->classLevel?->name ?? 'Class' }} {{ $arm->name }}</option>
                @endforeach
            </select>
        </div>
        <button class="btn btn-p" type="submit">Download Students</button>
        </form>
    </div>
    <div class="export-card">
        <div class="export-icon" style="background:#FFFBEB">💰</div>
        <div class="export-title">Fee Report CSV</div>
        <div class="export-desc">Export fee collection data with billed, paid and outstanding balances.</div>
        <form method="GET" action="{{ route('exports.fees') }}">
        <div class="fg" style="margin-bottom:12px">
            <label class="fl" for="fsess">Session</label>
            <select id="fsess" name="session_id" class="fc">
                <option value="">All Sessions</option>
                @foreach($sessions as $s)
                    <option value="{{ $s->id }}">{{ $s->name }}</option>
                @endforeach
            </select>
        </div>
        <button class="btn btn-p" type="submit">Download Fee Report</button>
        </form>
    </div>
</div>
</div>
@endsection
