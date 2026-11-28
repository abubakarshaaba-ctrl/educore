@once
<style>
    .broadsheet-identity { width:100%; margin:0 0 10pt; color:#172e52; background:#fff; }
    .broadsheet-identity .broadsheet-heading { width:100%; border-collapse:collapse; border-bottom:2pt solid #d79a21; table-layout:fixed; }
    .broadsheet-identity .broadsheet-heading td { border:0; padding:5pt 0; vertical-align:middle; }
    .broadsheet-identity .broadsheet-mark { width:14%; text-align:left; }
    .broadsheet-identity .broadsheet-mark img { display:block; width:auto; height:auto; max-width:48pt; max-height:48pt; }
    .broadsheet-identity .broadsheet-copy { width:72%; text-align:center; overflow-wrap:break-word; }
    .broadsheet-identity .broadsheet-spacer { width:14%; }
    .broadsheet-identity .broadsheet-school { font-size:13pt; font-weight:800; line-height:1.2; text-transform:uppercase; }
    .broadsheet-identity .broadsheet-address { font-size:8pt; margin-top:3pt; }
    .broadsheet-identity .broadsheet-title { font-size:10pt; line-height:1.25; font-weight:800; text-transform:uppercase; margin-top:4pt; }
    .broadsheet-identity .broadsheet-period { font-size:8.5pt; font-weight:700; margin-top:3pt; }
    .broadsheet-identity .broadsheet-class { margin:4pt 0 0; font-size:8.5pt; line-height:1.45; }
    .broadsheet-identity .broadsheet-class p { margin:0; }
    @media screen and (max-width:600px) {
        .broadsheet-identity .broadsheet-mark,.broadsheet-identity .broadsheet-spacer { width:15%; }
        .broadsheet-identity .broadsheet-copy { width:70%; }
        .broadsheet-identity .broadsheet-mark img { max-width:90%; }
        .broadsheet-identity .broadsheet-school { font-size:11pt; }
    }
</style>
@endonce
<div class="broadsheet-identity">
    <table class="broadsheet-heading" role="presentation" data-mobile-table="off">
        <tr>
            <td class="broadsheet-mark">@if(!empty($logo))<img src="{{ $logo }}" alt="">@endif</td>
            <td class="broadsheet-copy">
                <div class="broadsheet-school">{{ $school?->name ?? 'School' }}</div>
                @if($school?->address)<div class="broadsheet-address">{{ $school->address }}</div>@endif
                <div class="broadsheet-title">{{ $reportTitle }}</div>
                @if($termLabel || $sessionLabel)
                    <div class="broadsheet-period">
                        @if($termLabel){{ $termLabel }}@endif
                        @if($termLabel && $sessionLabel) | @endif
                        @if($sessionLabel){{ $sessionLabel }} Academic Session
                        @endif
                    </div>
                @endif
            </td>
            <td class="broadsheet-spacer"></td>
        </tr>
    </table>
    <div class="broadsheet-class">
        <p><strong>Class</strong> {{ $classLabel }}</p>
        <p><strong>Class teacher</strong> {{ $teacherName ?: ($teacherFallback ?? 'Unassigned') }}</p>
    </div>
</div>
