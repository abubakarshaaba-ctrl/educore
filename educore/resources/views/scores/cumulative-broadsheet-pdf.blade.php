<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<title>Annual class broadsheet</title>
@include('pdf.partials.corporate-document-styles')
<style>
@page { size:A4 landscape; margin:22pt 25pt; }
body { font-size:8pt; max-width:none; padding:0; }
h1 { font-size:17pt; }
.masthead { margin-bottom:8pt; }
.masthead td { padding:8pt 0; }
.context { margin-bottom:8pt; }
.matrix { table-layout:fixed; }
.matrix th,.matrix td { border:0.6pt solid #d7e1ed; padding:4pt 2pt; text-align:center; vertical-align:middle; overflow-wrap:break-word; }
.matrix th { color:#fff; background:#102b4e; font-size:7pt; }
.matrix .subject-heading { background:#294b74; }
.matrix .learner { text-align:left; padding-left:6pt; }
.matrix .learner small,.matrix .grade { color:#485e76; font-size:7pt; }
.matrix .grade { display:block; }
.matrix tr:nth-child(even) td { background:#f3f6fa; }
.matrix td.summary { background:#e8eef7; font-weight:bold; }
.matrix td.rank { background:#fff3d8; font-weight:bold; }
.matrix tr.statistics td { background:#e8eef7; font-size:7pt; }
.key { margin-top:7pt; font-size:7pt; }
.break { page-break-before:always; }
</style>
</head>
<body>
@php
    $subjectGroups = $subjects->values()->chunk(12);
    if ($subjectGroups->isEmpty()) $subjectGroups = collect([collect()]);
    $subjectCodes = $subjects->values()->mapWithKeys(fn ($subject, $index) => [$subject->id => 'S'.($index + 1)]);
    $termWidth = 23 / max(1, $terms->count());
@endphp
@foreach($subjectGroups as $group)
    <section @unless($loop->first) class="break" @endunless>
        <table class="masthead">
            <tr>
                <td><p class="issuer">{{ $tenant->name ?? 'School' }}</p>
                    <p>{{ $classArm->classLevel?->name }} {{ $classArm->name }} · {{ $session->name }}</p>
                </td>
                <td class="right">
                    <h1>Annual class broadsheet</h1>
                    <p class="muted">{{ $matrix->count() }} {{ \Illuminate\Support\Str::plural('learner', $matrix->count()) }} · {{ $subjects->count() }} subjects
                    @if($subjectGroups->count() > 1) · Subject group {{ $loop->iteration }} of {{ $loop->count }} @endif</p>
                </td>
            </tr>
        </table>
        <p class="context">
            <strong>Annual average</strong> is the mean of recorded term averages. A dash indicates no recorded result.
            @if($terms->isNotEmpty())
                <br><strong>Terms</strong>
                @foreach($terms as $term)
                    T{{ $loop->iteration }} {{ $term->name }}@unless($loop->last) · @endunless
                @endforeach
            @endif
        </p>

        <table class="matrix">
            <colgroup>
                <col style="width:19%">
                @foreach($terms as $term)<col style="width:{{ $termWidth }}%">@endforeach
                @foreach($group as $subject)<col style="width:{{ ($terms->isEmpty() ? 62 : 39) / max(1, $group->count()) }}%">@endforeach
                <col style="width:7%"><col style="width:7%"><col style="width:5%">
            </colgroup>
            <thead>
                <tr>
                    <th scope="col" class="learner" style="width:19%">Learner</th>
                    @foreach($terms as $term)<th scope="col" style="width:{{ $termWidth }}%">T{{ $loop->iteration }} avg.</th>@endforeach
                    @foreach($group as $subject)<th scope="col" class="subject-heading" style="width:{{ ($terms->isEmpty() ? 62 : 39) / max(1, $group->count()) }}%">{{ $subjectCodes[$subject->id] }}</th>@endforeach
                    <th scope="col" style="width:7%">Subject total</th>
                    <th scope="col" style="width:7%">Annual avg.</th>
                    <th scope="col" style="width:5%">Pos.</th>
                </tr>
            </thead>
            <tbody>
                @foreach($matrix as $row)
                    <tr>
                        <td class="learner"><strong>{{ $row['student']->full_name }}</strong><br><small>{{ $row['student']->admission_number }}</small></td>
                        @foreach($terms as $term)
                            @php($average = $row['term_averages'][(int) $term->id] ?? null)
                            <td>{{ $average === null ? '–' : number_format($average, 1) }}</td>
                        @endforeach
                        @foreach($group as $subject)
                            @php($result = $row['subjects'][(int) $subject->id] ?? [])
                            <td>
                                {{ isset($result['average']) ? number_format($result['average'], 1) : '–' }}
                                @if(isset($result['average']) && !empty($result['grade']) && $result['grade'] !== '—')
                                    <span class="grade">{{ $result['grade'] }}</span>
                                @endif
                            </td>
                        @endforeach
                        <td class="summary">{{ number_format($row['total'], 1) }}</td>
                        <td class="summary">{{ $row['average'] === null ? '–' : number_format($row['average'], 1) }}</td>
                        <td class="rank">{{ $row['position'] ?? '–' }}</td>
                    </tr>
                @endforeach
                @if($group->isNotEmpty())
                    <tr class="statistics">
                        <td class="learner"><strong>Class statistics</strong><br>High / Low / Avg.</td>
                        @foreach($terms as $term)<td>–</td>@endforeach
                        @foreach($group as $subject)
                            @php($stats = $subjectStats->get((int) $subject->id, []))
                            <td>{{ $stats['highest'] ?? '–' }}<br>{{ $stats['lowest'] ?? '–' }}<br>{{ $stats['avg'] ?? '–' }}</td>
                        @endforeach
                        <td colspan="3"></td>
                    </tr>
                @endif
            </tbody>
        </table>
        @if($group->isNotEmpty())
            <p class="key"><strong>Subject key</strong>
                @foreach($group as $subject)
                    {{ $subjectCodes[$subject->id] }} {{ $subject->name }}@unless($loop->last) · @endunless
                @endforeach
            </p>
        @endif
        <footer>Academic records · Generated by EduCore</footer>
    </section>
@endforeach
</body>
</html>
