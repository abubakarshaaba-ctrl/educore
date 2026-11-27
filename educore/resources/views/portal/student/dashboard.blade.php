@extends('layouts.portal')
@section('title','My Dashboard')

@push('styles')
@include('portal.partials.dashboard-styles')
@endpush

@section('content')
{{-- Welcome strip --}}
<header class="family-heading">
    <div>
        <div class="family-kicker">Welcome back</div>
        <h1>{{ $student->first_name }} {{ $student->last_name }}</h1>
        <div class="family-context">
            {{ optional(optional($student->currentClassArm)->classLevel)->name }}
            {{ optional($student->currentClassArm)->name }}
            @if($student->currentClassArm?->academicTrack)
            · <strong>{{ $student->currentClassArm->academicTrack->name }}</strong>
            @endif
        </div>
    </div>
    <div class="family-period">
        <div style="font-size:11px;opacity:.7">Admission No.</div>
        <div style="font-size:15px;font-weight:700;letter-spacing:.06em">{{ $student->admission_number }}</div>
        @if($currentTerm)
        <div style="font-size:11px;opacity:.7;margin-top:4px">{{ $currentTerm->name }}</div>
        @endif
    </div>
</header>

{{-- Priority student tasks --}}
<section class="family-actions" aria-label="Quick actions">
    <h2>Quick actions</h2>
    <div class="family-task-grid">
    <a href="{{ route('student.portal.timetable') }}" class="family-task">
        <span class="family-icon" aria-hidden="true">📅</span>My Timetable
    </a>
    <a href="{{ route('student.portal.attendance') }}" class="family-task">
        <span class="family-icon" aria-hidden="true">✅</span>My Attendance
    </a>
    <a href="{{ route('student.portal.results') }}" class="family-task">
        <span class="family-icon" aria-hidden="true">📊</span>My Results
    </a>
    <a href="{{ route('student.portal.subjects') }}" class="family-task">
        <span class="family-icon" aria-hidden="true">📚</span>My Subjects
    </a>
    <a href="{{ route('student.portal.exams') }}" class="family-task"><span class="family-icon" aria-hidden="true">📝</span>My Exams</a>
    </div>
</section>

{{-- KPIs --}}
<div class="family-metrics">
    <div class="family-metric">
        @php $avg = $summary?->final_average ?? 0; @endphp
        <div class="kv" style="color:{{ $avg>=70?'#059669':($avg>=50?'#D97706':'#DC2626') }}">
            {{ $summary ? number_format($avg,1).'%' : '—' }}
        </div>
        <div class="kl">{{ optional($currentTerm)->name ?? 'Current' }} Average</div>
    </div>
    <div class="family-metric">
        <div class="kv" style="color:#2563EB">
            {{ $summary ? $summary->position_in_class.'/'.$summary->total_students_in_class : '—' }}
        </div>
        <div class="kl">Class Position</div>
    </div>
    <div class="family-metric">
        @php
            $hasAttendance = ($attendance?->total ?? 0) > 0;
            $attPct = $hasAttendance
                ? round(($attendance->present / $attendance->total) * 100) : 0;
        @endphp
        <div class="kv" style="color:{{ $attPct>=80?'#059669':($attPct>=60?'#D97706':'#DC2626') }}">
            {{ $hasAttendance ? $attPct.'%' : '—' }}
        </div>
        <div class="kl">Attendance Rate</div>
        @if($hasAttendance)
        <div class="att-bar">
            <div class="att-fill" style="width:{{ $attPct }}%;background:{{ $attPct>=80?'#059669':($attPct>=60?'#D97706':'#DC2626') }}"></div>
        </div>
        @endif
    </div>
    <div class="family-metric">
        <div class="kv" style="color:#8B5CF6">{{ $upcomingExams->count() }}</div>
        <div class="kl">Upcoming CBT Exams</div>
    </div>
</div>

<div class="family-panels">
    {{-- Upcoming exams --}}
    <div class="card">
        <div class="ch">📝 Upcoming CBT Exams
            <a href="{{ route('student.portal.exams') }}" style="font-size:12px;color:var(--brand);font-weight:600;text-decoration:none">View all →</a>
        </div>
        @forelse($upcomingExams as $exam)
        <div style="display:flex;align-items:center;gap:12px;padding:11px 16px;border-bottom:1px solid var(--border)">
            <div style="width:40px;height:40px;background:#EFF6FF;border-radius:8px;display:flex;align-items:center;justify-content:center;font-size:16px;flex-shrink:0">📝</div>
            <div style="flex:1">
                <div style="font-weight:600;font-size:13px">{{ $exam->title }}</div>
                <div style="font-size:11px;color:var(--muted)">
                    @if($exam->scheduled_start)
                        {{ $exam->scheduled_start->format('d M Y, g:ia') }}
                        @if($exam->scheduled_end) - {{ $exam->scheduled_end->format('g:ia') }} @endif
                    @else
                        TBD
                    @endif
                    · {{ $exam->duration_minutes }} mins
                </div>
            </div>
            <a href="{{ route('cbt.exams.start', $exam) }}" class="btn btn-primary" style="padding:5px 12px;font-size:12px">Start</a>
        </div>
        @empty
        <div class="empty"><div class="empty-icon">📅</div><div>No upcoming exams.</div></div>
        @endforelse
    </div>

    {{-- Recent CBT results --}}
    <div class="card">
        <div class="ch">🏆 Recent Exam Results</div>
        @forelse($recentResults as $sess)
        <div style="display:flex;align-items:center;gap:12px;padding:11px 16px;border-bottom:1px solid var(--border)">
            <div style="flex:1">
                <div style="font-weight:600;font-size:13px">{{ optional($sess->exam)->title }}</div>
                <div style="font-size:11px;color:var(--muted)">{{ $sess->updated_at->format('d M Y') }}</div>
            </div>
            @php
                $pct = $sess->display_percentage ?? 0;
                $totalMarks = $sess->total_possible_marks;
            @endphp
            <div style="text-align:right">
                <div style="font-weight:700;color:{{ $pct>=70?'#059669':($pct>=50?'#D97706':'#DC2626') }}">{{ $pct }}%</div>
                <div style="font-size:11px;color:var(--muted)">{{ $sess->score ?? 0 }}/{{ $totalMarks }}</div>
            </div>
        </div>
        @empty
        <div class="empty"><div class="empty-icon">📊</div><div>No results yet.</div></div>
        @endforelse
    </div>

    {{-- Announcements --}}
    <div class="card family-panel-wide">
        <div class="ch">📢 School Announcements</div>
        @forelse($announcements as $ann)
        <div style="padding:12px 16px;border-bottom:1px solid var(--border)">
            <div style="font-weight:600;font-size:13px">{{ $ann->title }}</div>
            <div style="font-size:12px;color:var(--muted);margin-top:2px">
                {{ $ann->publish_date ? \Carbon\Carbon::parse($ann->publish_date)->format('d M Y') : '' }}
                @if($ann->content) · {{ Str::limit(strip_tags($ann->content), 120) }} @endif
            </div>
        </div>
        @empty
        <div class="empty"><div class="empty-icon">📢</div><div>No announcements.</div></div>
        @endforelse
    </div>
</div>
@endsection
