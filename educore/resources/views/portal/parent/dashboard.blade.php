@extends('layouts.portal')
@section('title','Parent Dashboard')
@push('styles')
@include('portal.partials.dashboard-styles')
@endpush

@section('content')
{{-- Child selector --}}
@if($students->count() > 1)
<nav class="family-children" aria-label="Choose child">
    <span>Choose child</span>
    @foreach($students as $s)
    <a href="?student_id={{ $s->id }}" class="family-child" @if($student?->id === $s->id) aria-current="true" @endif>
        {{ $s->full_name }}
    </a>
    @endforeach
</nav>
@endif

@if($student)
{{-- Header --}}
<header class="family-heading">
    <div>
        <div class="family-kicker">Your Child</div>
        <h1>{{ $student->full_name }}</h1>
        <div class="family-context">
            {{ optional(optional($student->currentClassArm)->classLevel)->name }}
            {{ optional($student->currentClassArm)->name }}
            · Adm: {{ $student->admission_number }}
        </div>
    </div>
    @if($currentTerm)
    <div class="family-period">
        <div style="font-size:11px;opacity:.7">Current Term</div>
        <div style="font-size:14px;font-weight:700">{{ $currentTerm->name }}</div>
        <div style="font-size:11px;opacity:.7">{{ optional($currentTerm->session)->name }}</div>
    </div>
    @endif
</header>

{{-- Priority parent tasks --}}
<section class="family-actions" aria-label="Quick actions">
    <h2>Quick actions</h2>
    <div class="family-task-grid">
    @foreach([
        ['parent.attendance','✅','Child Attendance'],
        ['parent.results','📊','Child Results'],
        ['parent.fees','💳','Fees & Payments'],
        ['parent.timetable','📅','Child Timetable'],
    ] as [$route,$icon,$label])
    <a href="{{ route($route, ['student_id'=>$student->id]) }}" class="family-task">
        <span class="family-icon" aria-hidden="true">{{ $icon }}</span>{{ $label }}
    </a>
    @endforeach
    </div>
</section>

{{-- KPIs --}}
<div class="family-metrics">
    <div class="family-metric">
        @php $avg = $summary?->final_average ?? 0; @endphp
        <div class="kv" style="color:{{ $avg>=70?'#059669':($avg>=50?'#D97706':'#DC2626') }}">
            {{ $summary ? number_format($avg,1).'%' : '—' }}
        </div>
        <div class="kl">{{ optional($currentTerm)->name ?? 'Term' }} Average</div>
    </div>
    <div class="family-metric">
        <div class="kv" style="color:#2563EB">{{ $summary ? $summary->position_in_class.'/'.$summary->total_students_in_class : '—' }}</div>
        <div class="kl">Class Position</div>
    </div>
    <div class="family-metric">
        @php
            $hasAttendance = ($attendance?->total ?? 0) > 0;
            $attPct = \App\Services\StudentAttendance::rate((int) $attendance?->present, (int) $attendance?->total);
        @endphp
        <div class="kv" style="color:{{ $attPct>=80?'#059669':($attPct>=60?'#D97706':'#DC2626') }}">
            {{ $hasAttendance ? $attPct.'%' : '—' }}
        </div>
        <div class="kl">Attendance</div>
        @if($hasAttendance)
        <div class="att-bar"><div class="att-fill" style="width:{{ $attPct }}%;background:{{ $attPct>=80?'#059669':($attPct>=60?'#D97706':'#DC2626') }}"></div></div>
        @endif
    </div>
    <div class="family-metric">
        <div class="kv" style="color:{{ $outstanding>0?'#DC2626':'#059669' }}">
            ₦{{ number_format($outstanding) }}
        </div>
        <div class="kl">Outstanding Fees</div>
    </div>
</div>

<div class="family-panels">
    {{-- Announcements --}}
    <div class="card">
        <div class="ch">📢 School Announcements
            <a href="{{ route('parent.notifications') }}" style="font-size:12px;color:var(--brand);font-weight:600;text-decoration:none">All →</a>
        </div>
        @forelse($announcements as $ann)
        <div style="padding:10px 16px;border-bottom:1px solid var(--border)">
            <div style="font-weight:600;font-size:13px">{{ $ann->title }}</div>
            <div style="font-size:11px;color:var(--muted);margin-top:2px">
                {{ $ann->publish_date ? \Carbon\Carbon::parse($ann->publish_date)->format('d M Y') : '' }}
            </div>
        </div>
        @empty
        <div class="empty" style="padding:30px"><div class="empty-icon">📢</div><div>No announcements.</div></div>
        @endforelse
    </div>

    {{-- Calendar --}}
    <div class="card">
        <div class="ch">📆 Upcoming Events
            <a href="{{ route('parent.calendar') }}" style="font-size:12px;color:var(--brand);font-weight:600;text-decoration:none">Full Calendar →</a>
        </div>
        @forelse($calendar as $ev)
        <div style="display:flex;gap:12px;padding:10px 16px;border-bottom:1px solid var(--border);align-items:center">
            <div style="text-align:center;min-width:40px">
                <div style="font-size:16px;font-weight:800;color:#2563EB">{{ \Carbon\Carbon::parse($ev->date)->format('d') }}</div>
                <div style="font-size:9px;color:var(--muted);text-transform:uppercase">{{ \Carbon\Carbon::parse($ev->date)->format('M') }}</div>
            </div>
            <div>
                <div style="font-weight:600;font-size:13px">{{ $ev->title }}</div>
                <div style="font-size:11px;color:var(--muted)">{{ Str::limit($ev->description ?? '', 60) }}</div>
            </div>
        </div>
        @empty
        <div class="empty" style="padding:30px"><div class="empty-icon">📆</div><div>No upcoming events.</div></div>
        @endforelse
    </div>
</div>
@else
<div class="card"><div class="empty"><div class="empty-icon">👦</div><div>No children linked to your account.</div></div></div>
@endif
@endsection
