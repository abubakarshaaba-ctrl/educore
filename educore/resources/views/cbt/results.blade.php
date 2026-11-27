@extends('layouts.app')
@section('title','CBT Results')
@section('page-title','CBT Results')
@push('styles')
<style>
.shell{max-width:1400px;margin:auto}.head{display:flex;justify-content:space-between;gap:14px;align-items:flex-start;margin-bottom:16px}.head h1{font-size:22px;color:var(--midnight);margin:0 0 4px}.muted{font-size:11px;color:var(--slate)}.actions{display:flex;gap:7px;flex-wrap:wrap}.btn{display:inline-flex;align-items:center;justify-content:center;border:0;border-radius:8px;padding:9px 12px;font:700 11px inherit;text-decoration:none;cursor:pointer}.btn-primary{background:var(--indigo);color:#fff}.btn-light{background:#fff;color:var(--midnight);border:1px solid var(--border)}.stats{display:grid;grid-template-columns:repeat(5,1fr);gap:9px;margin-bottom:14px}.stat{background:#fff;border:1px solid var(--border);border-radius:10px;padding:12px}.stat strong{font-size:18px;color:var(--midnight);display:block}.stat span{font-size:9px;color:var(--slate);text-transform:uppercase}.card{background:#fff;border:1px solid var(--border);border-radius:12px;overflow:hidden}.toolbar{display:flex;gap:8px;padding:13px;border-bottom:1px solid var(--border)}.control{border:1px solid var(--border);border-radius:8px;padding:8px 10px;font:inherit;font-size:11px;background:#F8FAFC}.table-wrap{overflow-x:auto}table{width:100%;border-collapse:collapse;min-width:1000px}th,td{padding:10px 12px;border-bottom:1px solid var(--border);text-align:left;font-size:11px}th{background:#F8FAFC;color:var(--slate);font-size:9px;text-transform:uppercase;letter-spacing:.04em}.status{display:inline-flex;padding:3px 8px;border-radius:20px;background:#F1F5F9;color:var(--slate);font-weight:700}.pending{color:#B45309}.active-result{color:#047857;font-weight:700}.details{background:#F8FAFC}.breakdown{display:grid;grid-template-columns:1fr 1fr;gap:14px}.panel{background:#fff;border:1px solid var(--border);border-radius:9px;padding:12px}.panel h3{font-size:12px;margin:0 0 8px;color:var(--midnight)}.manual-row{display:flex;gap:8px;align-items:center;border-top:1px solid #EEF2F7;padding:8px 0}.manual-row span{flex:1}.manual-row input{width:70px}.alert{background:#ECFDF5;border:1px solid #A7F3D0;color:#065F46;padding:10px;border-radius:8px;margin-bottom:12px;font-size:11px}.empty{text-align:center;padding:35px;color:var(--slate)}@media(max-width:900px){.stats{grid-template-columns:1fr 1fr}.head{display:block}.actions{margin-top:10px}.breakdown{grid-template-columns:1fr}.toolbar{flex-wrap:wrap}}@media print{.actions,.toolbar,.layout-sidebar,.app-sidebar{display:none!important}.card{border:0}.details{display:table-row!important}}
    .head>div{min-width:0}
    .head h1{overflow-wrap:anywhere}
    .result-filters{display:grid;grid-template-columns:minmax(170px,1fr) minmax(170px,1fr) minmax(125px,.7fr) minmax(75px,.4fr) auto auto;align-items:end}
    .result-field{min-width:0}
    .result-field label{display:block;font-weight:700;margin-bottom:4px}
    .result-field .control{width:100%;min-width:0}
    .result-label{display:none}
    .result-score{text-align:end;font-variant-numeric:tabular-nums}
    .result-filter-note{padding:8px 13px;color:var(--slate)}
    .attempt-row{scroll-margin-top:72px}
    .attempt-row:target{background:#eff5ff}
    .attempt-row .btn{min-height:40px}
    .result-breakdown[hidden]{display:none}
    @media screen and (max-width:768px){
        .result-filters{grid-template-columns:repeat(2,minmax(0,1fr))}
        .result-field:first-child,.result-field:nth-child(2){grid-column:1/-1}
        .result-table table{display:block;min-width:0!important}
        .result-table thead{position:absolute;width:1px;height:1px;overflow:hidden;clip-path:inset(50%)}
        .result-table tbody{display:block}
        .result-table tbody tr{height:auto!important;min-height:0!important}
        .stats{grid-template-columns:repeat(3,minmax(0,1fr))}
        .stat{min-width:0;padding:10px}
        .attempt-row{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:10px;padding:12px;border-top:1px solid var(--border)}
        .attempt-row td{display:block;padding:0;border:0;min-width:0;white-space:normal;text-align:start;overflow-wrap:anywhere}
        .attempt-student,.attempt-breakdown{grid-column:1/-1}
        .attempt-breakdown .btn{width:100%;min-height:44px}
        .result-label{display:block;font-size:11px;font-weight:700;color:var(--slate)}
        .result-breakdown:not([hidden]),.result-breakdown>td{display:block;white-space:normal}
        .manual-row span{min-width:0;overflow-wrap:anywhere}
        .manual-row input.control{flex:0 0 64px;min-width:0}
    }
    @media print{.result-filter-note,.attempt-breakdown{display:none!important}}
    .results-menu > summary {
        width: fit-content;
        min-height: 40px;
        padding: 10px 12px;
        border: 1px solid var(--border);
        border-radius: 8px;
        background: white;
        color: var(--midnight);
        font-size: 12px;
        font-weight: 700;
        cursor: pointer;
    }
    .results-menu-items {display:flex;flex-wrap:wrap;gap:7px;margin-top:8px}
</style>
@endpush
@section('content')
<div class="shell">
    @if(session('success'))<div class="alert" role="status">{{ session('success') }}</div>@endif
    @if($errors->any())<div role="alert" class="result-filter-note">{{ $errors->first() }}</div>@endif

    <div class="head">
        <div>
            <h1>{{ $exam?->title ?? 'CBT results' }}</h1>
            @if($exam)
                <div class="muted">{{ $exam->questionBank?->subject?->name }} · {{ $exam->assignedClassNames() }}</div>
            @endif
        </div>
        <div class="actions">
            <a class="btn btn-light" href="{{ route('cbt.exams') }}">Exams</a>
            @if($exam || auth()->user()->isSuperAdmin() || auth()->user()->isAdmin())
                <details class="results-menu">
                    <summary>Actions</summary>
                    <div class="results-menu-items">
                        @if(auth()->user()->isSuperAdmin() || auth()->user()->isAdmin())
                            <a class="btn btn-light" href="{{ route('cbt.retakes') }}">Retake control</a>
                        @endif
                        @if($exam)
                            <a class="btn btn-light" href="{{ route('cbt.results.export', ['exam' => $exam, 'format' => 'csv'] + request()->only(['student', 'status', 'attempt_number'])) }}">CSV</a>
                            <a class="btn btn-light" href="{{ route('cbt.results.export', ['exam' => $exam, 'format' => 'pdf'] + request()->only(['student', 'status', 'attempt_number'])) }}">PDF</a>
                            <button class="btn btn-primary" type="button" onclick="window.print()">Print</button>
                        @endif
                    </div>
                </details>
            @endif
        </div>
    </div>

    @php
        $hasScoredAttempts = $sessions->contains(fn ($attempt) => !$attempt->awaitingMarking() && $attempt->display_percentage !== null);
    @endphp
    <div class="stats" aria-label="Filtered attempt summary">
        <div class="stat"><strong>{{ $stats['total'] }}</strong><span>Attempts</span></div>
        <div class="stat"><strong>{{ $stats['submitted'] }}</strong><span>Final</span></div>
        <div class="stat"><strong>{{ $hasScoredAttempts ? $stats['avg_score'].'%' : '—' }}</strong><span>Average</span></div>
        <div class="stat"><strong>{{ $hasScoredAttempts ? $stats['highest'].'%' : '—' }}</strong><span>Highest</span></div>
        <div class="stat"><strong>{{ $hasScoredAttempts ? $stats['lowest'].'%' : '—' }}</strong><span>Lowest</span></div>
    </div>

    <div class="card">
        <form class="toolbar result-filters" method="GET" action="{{ route('cbt.results', $exam ? ['exam' => $exam] : []) }}" aria-label="Filter attempts">
            <div class="result-field">
                <label for="result-exam">Exam</label>
                <select class="control" id="result-exam" onchange="if(this.value)location.href=this.value">
                    @foreach($exams as $item)
                        <option value="{{ route('cbt.results', $item) }}" @selected($exam?->id === $item->id)>{{ $item->title }}</option>
                    @endforeach
                </select>
            </div>
            <div class="result-field">
                <label for="result-student">Student</label>
                <input class="control" type="search" id="result-student" name="student" value="{{ request('student') }}" placeholder="Name or admission no.">
            </div>
            <div class="result-field">
                <label for="result-status">Status</label>
                <select class="control" id="result-status" name="status">
                    <option value="">All statuses</option>
                    @foreach(['in_progress', 'submitted', 'auto_submitted', 'graded', 'invalidated', 'cancelled'] as $status)
                        <option value="{{ $status }}" @selected(request('status') === $status)>{{ ucfirst(str_replace('_', ' ', $status)) }}</option>
                    @endforeach
                </select>
            </div>
            <div class="result-field">
                <label for="result-attempt">Attempt</label>
                <input class="control" type="number" id="result-attempt" min="1" name="attempt_number" value="{{ request('attempt_number') }}">
            </div>
            <button class="btn btn-primary" type="submit">Filter</button>
            @if($exam && request()->anyFilled(['student', 'status', 'attempt_number']))
                <a class="btn btn-light" href="{{ route('cbt.results', $exam) }}">Clear</a>
            @endif
        </form>
        @if($sessions->isNotEmpty())
            <p class="result-filter-note">Pending manual sections are excluded from totals.</p>
            <div class="responsive-table table-wrap result-table">
                <table role="table" aria-label="CBT attempts">
                    <thead role="rowgroup">
                        <tr role="row">
                            <th role="columnheader" scope="col">Student</th>
                            <th role="columnheader" scope="col">Attempt</th>
                            @foreach($exam->sections as $section)
                                <th role="columnheader" scope="col" class="result-score">{{ $section->code }} · {{ $section->name }}</th>
                            @endforeach
                            <th role="columnheader" scope="col" class="result-score">Total</th>
                            <th role="columnheader" scope="col">Status</th>
                            <th role="columnheader" scope="col">Integrity</th>
                            <th role="columnheader" scope="col">Actions</th>
                        </tr>
                    </thead>
                    <tbody role="rowgroup">
                    @foreach($sessions as $session)
                        <tr role="row" id="attempt-{{ $session->id }}" class="attempt-row">
                            <td role="cell" class="attempt-student">
                                <strong>{{ $session->student->full_name }}</strong>
                                <div class="muted">{{ $session->student->admission_number }}</div>
                            </td>
                            <td role="cell">
                                <span class="result-label" aria-hidden="true">Attempt</span>#{{ $session->attempt_number }}
                                @if($session->is_active_result)<div class="active-result">Active result</div>@endif
                            </td>
                            @foreach($exam->sections as $section)
                                @php $sectionAttempt = $session->sectionAttempts->firstWhere('cbt_exam_section_id', $section->id); @endphp
                                <td role="cell" class="result-score {{ $sectionAttempt?->status === 'scored' ? '' : 'pending' }}">
                                    <span class="result-label" aria-hidden="true">{{ $section->name }}</span>
                                    {{ $sectionAttempt?->status === 'scored' ? $sectionAttempt->raw_score.'/'.$sectionAttempt->maximum_score : 'Pending' }}
                                </td>
                            @endforeach
                            <td role="cell" class="result-score">
                                <span class="result-label" aria-hidden="true">Total</span>
                                {{ $session->raw_score === null ? 'Pending' : $session->raw_score.'/'.$session->maximum_score }}
                                @if($session->percentage !== null)<div class="muted">{{ number_format($session->percentage, 1) }}%</div>@endif
                            </td>
                            <td role="cell"><span class="result-label" aria-hidden="true">Status</span><span class="status">{{ str_replace('_', ' ', $session->status) }}</span></td>
                            <td role="cell"><span class="result-label" aria-hidden="true">Integrity</span>{{ $session->integrityEvents->count() }} event(s)</td>
                            <td role="cell" class="attempt-breakdown">
                                <button class="btn btn-light" type="button" data-attempt-breakdown
                                        aria-label="Breakdown for {{ $session->student->full_name }}, attempt {{ $session->attempt_number }}"
                                        aria-expanded="false" aria-controls="detail{{ $session->id }}">Breakdown</button>
                            </td>
                        </tr>
                        <tr role="row" id="detail{{ $session->id }}" class="details result-breakdown" hidden>
                            <td role="cell" colspan="{{ 6 + $exam->sections->count() }}">
                                <div class="breakdown">
                                    <div class="panel">
                                        <h3>Section and integrity record</h3>
                                        @foreach($exam->sections as $section)
                                            @php $attempt = $session->sectionAttempts->firstWhere('cbt_exam_section_id', $section->id); @endphp
                                            <div class="manual-row"><span>{{ $section->name }}</span><b>{{ $attempt?->status === 'scored' ? $attempt->raw_score.'/'.$attempt->maximum_score : 'Awaiting scoring' }}</b></div>
                                        @endforeach
                                        <div class="manual-row"><span>Focus loss / integrity events</span><b>{{ $session->focus_loss_count }} / {{ $session->integrityEvents->count() }}</b></div>
                                        <div class="manual-row"><span>Submission reason</span><b>{{ str_replace('_', ' ', $session->submission_reason ?: 'student submit') }}</b></div>
                                    </div>
                                    <div class="panel">
                                        <h3>Manual scoring by question</h3>
                                        @php $scoreGroups = $manualScoreGroups->get($session->id, collect()); @endphp
                                        @if($scoreGroups->count())
                                            <form method="POST" action="{{ route('cbt.grade-essay', $session) }}">
                                                @csrf
                                                @foreach($scoreGroups as $scoreGroup)
                                                    @php
                                                        $rootQuestion = $scoreGroup['question'];
                                                        $questionLabel = $rootQuestion->reference_code ?: $rootQuestion->sequence;
                                                    @endphp
                                                    <div class="manual-row">
                                                        <span><strong>Question {{ $questionLabel }}</strong> · {{ Str::limit($rootQuestion->question_text, 90) }}
                                                            <span class="muted">{{ $scoreGroup['branch_count'] }} {{ Str::plural('part', $scoreGroup['branch_count']) }} · Total max {{ $scoreGroup['maximum_score'] }}</span>
                                                        </span>
                                                        <input class="control" type="number" name="manual_scores[{{ $scoreGroup['question_id'] }}]" min="0" max="{{ $scoreGroup['maximum_score'] }}" step=".25" required aria-label="Score for question {{ $questionLabel }}">
                                                    </div>
                                                @endforeach
                                                <button class="btn btn-primary" type="submit" style="margin-top:8px">Complete scoring</button>
                                            </form>
                                        @else
                                            <div class="muted">No manual response is pending.</div>
                                        @endif
                                    </div>
                                </div>
                            </td>
                        </tr>
                    @endforeach
                    </tbody>
                </table>
            </div>
        @else
            <div class="empty">
                {{ request()->anyFilled(['student', 'status', 'attempt_number']) ? 'No attempts match these filters.' : 'No attempts have been recorded for this exam.' }}
            </div>
        @endif
    </div>
</div>
@endsection

@push('scripts')
<script>
(() => {
    function setExpanded(button, expanded) {
        document.getElementById(button.getAttribute('aria-controls')).hidden = !expanded;
        button.setAttribute('aria-expanded', String(expanded));
    }

    document.querySelectorAll('[data-attempt-breakdown]').forEach(button => {
        button.addEventListener('click', () => setExpanded(button, button.getAttribute('aria-expanded') === 'false'));
    });

    function openLinkedAttempt() {
        const id = location.hash.slice(1);
        if (!/^attempt-\d+$/.test(id)) return;
        const attempt = document.getElementById(id);
        const button = attempt?.querySelector('[data-attempt-breakdown]');
        if (!button) return;
        setExpanded(button, true);
        attempt.scrollIntoView({block: 'nearest'});
    }

    window.addEventListener('hashchange', openLinkedAttempt);
    openLinkedAttempt();
})();
</script>
@endpush
