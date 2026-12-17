@extends('layouts.app')
@section('title', 'Attendance')
@section('page-title', 'Attendance')

@push('styles')
@include('partials.dashboard-metric-styles')
<style>
    .attendance-analytics {
        display:grid;
        grid-template-columns:minmax(0,2fr) minmax(240px,1fr);
        gap:16px;
        margin-bottom:20px;
    }

    .attendance-trend {
        display:flex;
        align-items:flex-end;
        gap:8px;
        min-height:96px;
    }

    .attendance-trend-day {
        display:flex;
        flex:1 1 0;
        min-width:0;
        flex-direction:column;
        align-items:center;
        justify-content:flex-end;
        gap:4px;
    }

    .attendance-trend-rate {
        font-size:10px;
        font-weight:800;
    }

    .attendance-trend-bar-wrap {
        width:100%;
        height:58px;
        display:flex;
        align-items:flex-end;
    }

    .attendance-trend-bar {
        width:100%;
        min-height:4px;
        border-radius:5px 5px 2px 2px;
    }

    .attendance-trend-label {
        font-size:10px;
        color:var(--brand-gray, var(--slate-light));
        white-space:nowrap;
    }

    .attendance-class-list {
        display:flex;
        flex-direction:column;
        gap:9px;
        max-height:180px;
        overflow-y:auto;
    }

    .attendance-class-row {
        display:grid;
        grid-template-columns:minmax(72px,110px) 1fr 38px;
        gap:8px;
        align-items:center;
        font-size:11px;
    }

    .attendance-class-name {
        overflow:hidden;
        text-overflow:ellipsis;
        white-space:nowrap;
        color:var(--brand-gray, var(--slate));
    }

    .attendance-progress {
        height:6px;
        overflow:hidden;
        border-radius:999px;
        background:#E7EBF0;
    }

    .attendance-progress > span {
        display:block;
        height:100%;
        border-radius:inherit;
    }

    .attendance-class-rate { font-weight:800; text-align:right; }

    .attendance-stats {
        display:grid;
        grid-template-columns:repeat(4,minmax(0,1fr));
        gap:14px;
        margin-bottom:20px;
    }

    .attendance-stat {
        background:#fff;
        border:1px solid var(--brand-border, var(--border));
        border-top:3px solid var(--brand-gold, #D79A21);
        border-radius:12px;
        padding:16px;
        text-align:center;
        box-shadow:0 4px 16px rgba(7,30,69,.05);
    }

    .attendance-stat-value {
        color:var(--brand-navy, var(--midnight));
        font-size:27px;
        font-weight:800;
        letter-spacing:-.035em;
    }

    .attendance-stat-label {
        margin-top:4px;
        color:var(--brand-gray, var(--slate-light));
        font-size:10px;
        font-weight:800;
        letter-spacing:.055em;
        text-transform:uppercase;
    }

    .attendance-launch-grid {
        display:grid;
        grid-template-columns:repeat(2,minmax(0,1fr));
        gap:16px;
    }

    .attendance-empty {
        padding:18px 12px;
        text-align:center;
        color:var(--brand-gray, var(--slate-light));
        font-size:12px;
    }

    .attendance-rate-good { color:#15803D; }
    .attendance-rate-mid { color:#A16207; }
    .attendance-rate-low { color:#B91C1C; }
    .attendance-bg-good { background:#15803D; }
    .attendance-bg-mid { background:#D79A21; }
    .attendance-bg-low { background:#B91C1C; }

    @media(max-width:900px) {
        .attendance-analytics { grid-template-columns:1fr; }
        .attendance-stats { grid-template-columns:repeat(2,minmax(0,1fr)); }
    }

    @media(max-width:640px) {
        .attendance-launch-grid { grid-template-columns:1fr; }
        .attendance-stats { grid-template-columns:repeat(2,minmax(0,1fr)); gap:10px; }
        .attendance-stat { padding:13px 10px; }
        .attendance-stat-value { font-size:23px; }
    }

    .parallel-form-panel{background:#fff;border:1px solid var(--brand-border,var(--border));border-radius:12px;overflow:hidden;margin:0 0 18px}
    .parallel-form-head{padding:12px 16px;background:#F8FAFC;border-bottom:1px solid var(--brand-border,var(--border));display:flex;justify-content:space-between;gap:10px;align-items:center;flex-wrap:wrap}
    .parallel-form-head strong{font-size:13px;color:var(--brand-navy,var(--midnight))}.parallel-form-head span{font-size:11px;color:var(--brand-gray,var(--slate-light))}
    .parallel-form-grid{padding:14px;display:grid;grid-template-columns:repeat(auto-fill,minmax(240px,1fr));gap:10px}
    .parallel-form-card{border:1px solid var(--brand-border,var(--border));border-radius:10px;padding:13px;min-width:0}.parallel-form-card strong{display:block;font-size:12.5px;color:var(--brand-navy,var(--midnight));overflow-wrap:anywhere}.parallel-form-card small{display:block;margin-top:4px;color:var(--brand-gray,var(--slate-light));font-size:10px;line-height:1.45}
    .parallel-form-actions{display:flex;gap:7px;flex-wrap:wrap;margin-top:10px}.parallel-form-actions a{flex:1 1 120px;display:inline-flex;align-items:center;justify-content:center;min-height:35px;padding:7px 9px;border-radius:8px;text-decoration:none;font-size:10.5px;font-weight:800}
    .parallel-attendance-link{background:var(--brand-gold,#D79A21);color:#071E45}.parallel-comment-link{background:#fff;color:var(--brand-navy,var(--midnight));border:1px solid var(--brand-border,var(--border))}
    @media(max-width:640px){.parallel-form-grid{grid-template-columns:1fr;padding:12px}}
</style>
@endpush

@section('content')
@if(!empty($weeklyTrend) && $weeklyTrend->count())
    <div class="attendance-analytics">
        <section class="ec-card" aria-labelledby="attendance-trend-title">
            <div class="ec-card__header">
                <h2 id="attendance-trend-title" class="ec-card__title">Attendance Trend — Last 7 Days</h2>
            </div>
            <div class="ec-card__body">
                @php $maxRate = $weeklyTrend->max('rate') ?: 100; @endphp
                <div class="attendance-trend" aria-label="Seven day attendance trend">
                    @foreach($weeklyTrend as $day)
                        @php
                            $rate = (float) $day['rate'];
                            $rateClass = $rate >= 75 ? 'attendance-rate-good' : ($rate >= 50 ? 'attendance-rate-mid' : 'attendance-rate-low');
                            $barClass = $rate >= 75 ? 'attendance-bg-good' : ($rate >= 50 ? 'attendance-bg-mid' : 'attendance-bg-low');
                            $barHeight = max(4, ($rate / ($maxRate ?: 1)) * 55);
                        @endphp
                        <div class="attendance-trend-day" title="{{ $day['date'] }}: {{ $day['rate'] }}%">
                            <span class="attendance-trend-rate {{ $rateClass }}">{{ $day['rate'] }}%</span>
                            <div class="attendance-trend-bar-wrap" aria-hidden="true">
                                <span class="attendance-trend-bar {{ $barClass }}" style="height:{{ $barHeight }}px"></span>
                            </div>
                            <span class="attendance-trend-label">{{ explode(' ', $day['date'])[0] }}</span>
                        </div>
                    @endforeach
                </div>
            </div>
        </section>

        <section class="ec-card" aria-labelledby="attendance-class-title">
            <div class="ec-card__header">
                <h2 id="attendance-class-title" class="ec-card__title">Today by Class</h2>
            </div>
            <div class="ec-card__body">
                <div class="attendance-class-list">
                    @forelse($classBreakdown ?? [] as $cls)
                        @php
                            $rate = (float) $cls['rate'];
                            $rateClass = $rate >= 75 ? 'attendance-rate-good' : ($rate >= 50 ? 'attendance-rate-mid' : 'attendance-rate-low');
                            $barClass = $rate >= 75 ? 'attendance-bg-good' : ($rate >= 50 ? 'attendance-bg-mid' : 'attendance-bg-low');
                        @endphp
                        <div class="attendance-class-row">
                            <span class="attendance-class-name" title="{{ $cls['class'] }}">{{ $cls['class'] }}</span>
                            <span class="attendance-progress" aria-hidden="true"><span class="{{ $barClass }}" style="width:{{ min(100, max(0, $rate)) }}%"></span></span>
                            <span class="attendance-class-rate {{ $rateClass }}">{{ $cls['rate'] }}%</span>
                        </div>
                    @empty
                        <div class="attendance-empty">No attendance marked today yet.</div>
                    @endforelse
                </div>
            </div>
        </section>
    </div>
@endif

<nav class="page-tabs" aria-label="Attendance sections">
    <a href="{{ route('attendance.index') }}" class="page-tab active" aria-current="page">Mark Attendance</a>
    <a href="{{ route('attendance.report') }}" class="page-tab">Reports</a>
</nav>

@if(($parallelFormClasses ?? collect())->isNotEmpty())
<section class="parallel-form-panel" aria-labelledby="parallel-form-title">
    <div class="parallel-form-head">
        <strong id="parallel-form-title">My Parallel Form Classes</strong>
        <span>All-subject class-teacher assignments include form-teacher responsibility.</span>
    </div>
    <div class="parallel-form-grid">
        @foreach($parallelFormClasses as $parallelFormClass)
            <article class="parallel-form-card">
                <strong>{{ $parallelFormClass['label'] }}</strong>
                <small>You can mark learner attendance and enter term-specific form-teacher comments for this arm.</small>
                <div class="parallel-form-actions">
                    <a class="parallel-attendance-link" href="{{ $parallelFormClass['attendance_url'] }}">Mark Attendance</a>
                    <a class="parallel-comment-link" href="{{ $parallelFormClass['comments_url'] }}">Form Teacher Comments</a>
                </div>
            </article>
        @endforeach
    </div>
</section>
@endif

@include('agent.metrics', ['gridClass' => 'school-kpi-grid', 'summaryLabel' => 'Student attendance today', 'items' => [
    ['Present sessions today', $todaySummary['present'] ?? 0, 'check'],
    ['Absent sessions today', $todaySummary['absent'] ?? 0, 'people'],
]])

<section class="ec-card" aria-labelledby="mark-attendance-title">
    <div class="ec-card__header">
        <h2 id="mark-attendance-title" class="ec-card__title">Mark Attendance</h2>
    </div>
    <div class="ec-card__body">
        <p class="hint" style="margin-top:0">Choose an assigned class and a school day in the current term to view or correct both sessions.</p>

        @if($errors->any())
            <div class="alert-warning" role="alert">{{ $errors->first() }}</div>
        @endif
        @if($termClosure)
            <div class="alert-warning" role="status"><strong>Attendance register closed.</strong> {{ $termClosure }}</div>
            <a href="{{ route('attendance.report') }}" class="btn btn-secondary">View Reports</a>
        @elseif($classArms->isEmpty())
            <div class="alert-warning" role="status">
                You are not assigned as form tutor of any class yet. Contact your administrator for an assignment.
            </div>
        @else
            @if(today()->gt($currentTerm->end_date))
                <p class="hint" role="status">The term ended on {{ $currentTerm->end_date->format('j F Y') }}. Select a school day within this term to review or correct attendance.</p>
            @endif
            <form method="GET" action="{{ route('attendance.sheet') }}">
                <div class="attendance-launch-grid">
                    <div class="fg">
                        <label class="fl" for="attendance-class">Class <span aria-hidden="true">*</span></label>
                        <select id="attendance-class" name="class_arm_id" class="fc" required>
                            <option value="">Select class</option>
                            @foreach($classArms as $arm)
                                <option value="{{ $arm->id }}">{{ $arm->classLevel->name }} {{ $arm->name }}</option>
                            @endforeach
                        </select>
                    </div>
                    <div class="fg">
                        <label class="fl" for="attendance-date">Date <span aria-hidden="true">*</span></label>
                        <input id="attendance-date" type="date" name="date" class="fc" value="{{ today()->gt($currentTerm->end_date) ? '' : today()->toDateString() }}" min="{{ $currentTerm->start_date->toDateString() }}" max="{{ min(today()->toDateString(), $currentTerm->end_date->toDateString()) }}" required>
                    </div>
                </div>
                <div class="ec-actions" style="margin-top:18px">
                    <button type="submit" class="btn btn-primary">Open Attendance Sheet</button>
                    <a href="{{ route('attendance.report') }}" class="btn btn-secondary">View Reports</a>
                </div>
            </form>
        @endif
    </div>
</section>
@endsection