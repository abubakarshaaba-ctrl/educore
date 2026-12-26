<dl class="admission-stats" aria-label="{{ $metricsLabel }}">
    @foreach([
        'total' => ['Total applications', '#284c80', '#edf3fc', 'M5 3h14v18H5z M8 8h8 M8 12h8 M8 16h6'],
        'pending' => ['Pending', '#2577c6', '#eaf5ff', 'M12 7v5l3 2 M21 12a9 9 0 1 1-18 0 9 9 0 0 1 18 0z'],
        'shortlisted' => ['Shortlisted', '#b56a25', '#fff3e6', 'M5 4h14v16l-7-5-7 5z'],
        'admitted' => ['Admitted', '#248553', '#e8f8ee', 'm7 12 3 3 7-7 M21 12a9 9 0 1 1-18 0 9 9 0 0 1 18 0z'],
        'rejected' => ['Rejected', '#bb365d', '#fff0f5', 'm8 8 8 8 M16 8l-8 8 M21 12a9 9 0 1 1-18 0 9 9 0 0 1 18 0z'],
    ] as $key => [$label, $accent, $tint, $icon])
        <div class="admission-stat" style="--metric-accent:{{ $accent }};--metric-tint:{{ $tint }}">
            <dt>{{ $label }}</dt>
            <span class="admission-stat-icon" aria-hidden="true"><svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="{{ $icon }}"/></svg></span>
            <dd>{{ number_format($stats[$key]) }}</dd>
            @if($key !== 'total' && $stats['total'] > 0)
                <dd class="admission-stat-share">{{ number_format(100 * $stats[$key] / $stats['total'], 1) }}% of applications</dd>
            @endif
        </div>
    @endforeach
</dl>
