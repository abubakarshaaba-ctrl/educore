@extends('layouts.super')
@section('title','Website Analytics')
@section('page-title','Website Analytics')
@push('styles')
<style>
.wa-head{display:flex;justify-content:space-between;align-items:center;gap:14px;flex-wrap:wrap;margin-bottom:18px}
.wa-period{display:flex;gap:6px;flex-wrap:wrap}.wa-period a{border:1px solid var(--border);border-radius:6px;background:#fff;padding:8px 12px;color:var(--midnight);font-size:12px;text-decoration:none}.wa-period a[aria-current]{background:var(--midnight);color:white;border-color:var(--midnight)}
.wa-note{color:var(--slate-light);font-size:12px;line-height:1.6;margin:8px 0 16px}.wa-warning{padding:12px 14px;background:#fff8e7;border:1px solid #e9d4a1;border-radius:8px;margin-bottom:16px;font-size:13px}
.wa-grid{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:12px;margin:16px 0}
.wa-card,.wa-panel{background:#fff;border:1px solid var(--border);border-radius:10px;min-width:0}
.wa-card{padding:16px}.wa-label{font-size:12px;color:var(--slate-light);font-weight:600}.wa-value{font-size:28px;font-weight:750;color:var(--midnight);margin:5px 0;line-height:1.3}.wa-sub{font-size:11px;color:var(--slate-light)}
.wa-panel{margin:16px 0;padding:16px}.wa-panel h2{color:var(--midnight);font-size:16px;margin:0 0 12px}.wa-table{overflow:auto}.wa-table table{width:100%;border-collapse:collapse;font-size:12px;white-space:nowrap}.wa-table th,.wa-table td{padding:10px 12px;text-align:right;border-bottom:1px solid var(--border)}.wa-table th{background:#f8fafc;color:var(--slate-light);font-weight:600}.wa-table th:first-child,.wa-table td:first-child{text-align:left}.wa-table tbody tr:last-child td{border-bottom:0}.wa-page{max-width:520px;overflow:hidden;text-overflow:ellipsis}.wa-page a{color:var(--indigo);text-decoration:underline}.wa-split{display:grid;grid-template-columns:1fr 1fr;gap:14px;align-items:start}.wa-bar{display:inline-block;height:8px;background:#D79A21;border-radius:2px;min-width:0;vertical-align:middle}.wa-track{width:90px;display:inline-block;background:#f0f2f5;text-align:left;line-height:8px;margin-right:8px}
@media(max-width:1000px){.wa-grid{grid-template-columns:repeat(2,minmax(0,1fr))}.wa-split{grid-template-columns:1fr}}@media(max-width:520px){.wa-card{padding:12px}.wa-value{font-size:23px}.wa-panel{padding:12px}.wa-page{max-width:220px}}
</style>
@endpush
@section('content')
@php
    $channelNames = \App\Services\MarketingAnalytics::CHANNELS;
    $rate = fn ($converted, $visits) => $visits > 0 ? number_format(100 * $converted / $visits, 1).'%' : '—';
    $comparisonAvailable = $firstRecorded && $firstRecorded <= $previousStart->toDateString();
    $cards = [
        'visit' => ['Daily browser visits', 'Approximate, not unique people'],
        'page_view' => ['Public page views', 'Successful public page requests'],
        'school_registered' => ['Schools registered', 'Website account creation'],
        'agent_applied' => ['Agent applications', 'Submitted; approval is separate'],
        'school_form' => ['School registration page views', 'Form visits, including repeats'],
        'agent_form' => ['Agent registration page views', 'Form visits, including repeats'],
        'apk_request' => ['Android download requests', 'Initial APK responses, not installs'],
        'whatsapp_click' => ['WhatsApp link clicks', 'Redirects, not messages received'],
    ];
@endphp
<div class="wa-head">
    <div>
        <strong>{{ $start->format('d M Y') }} – {{ $end->format('d M Y') }}</strong>
        <div class="wa-sub">Nigeria time (Africa/Lagos) · Today is incomplete</div>
    </div>
    <nav class="wa-period" aria-label="Reporting period">
        @foreach([1 => 'Today', 7 => '7 days', 28 => '28 days', 90 => '90 days'] as $n => $label)
            <a href="{{ route('super.website-analytics', ['period' => $n]) }}" @if($days === $n) aria-current="page" @endif>{{ $label }}</a>
        @endforeach
    </nav>
</div>
@if(!$available)
    <div class="wa-warning">Website analytics is unavailable. Check that the analytics database migration has completed and the database is accessible.</div>
@else
    @if(!$collectionEnabled)
        <div class="wa-warning">New analytics collection is switched off. Historical aggregate data remains available.</div>
    @endif
    @if(!$firstRecorded)
        <div class="wa-warning">Waiting for the first eligible public visit. No historical data has been imported.</div>
    @elseif($firstRecorded > $start->toDateString())
        <div class="wa-warning">Collection data begins on {{ \Carbon\Carbon::parse($firstRecorded)->format('d M Y') }}. Earlier dates are not measured.</div>
    @endif
    <p class="wa-note">This report measures activity on the public EduCoreNG website. Search impressions, rankings and AI citations remain in <a href="https://search.google.com/search-console?resource_id=https%3A%2F%2Feducoreng.online%2F" target="_blank" rel="noopener noreferrer">Google Search Console</a> and <a href="https://www.bing.com/webmasters/" target="_blank" rel="noopener noreferrer">Bing Webmaster Tools</a>. Some browsers suppress referral information; traffic without a recognisable source appears as Direct / unknown.</p>
    <div class="wa-grid">
        @foreach($cards as $key => [$label, $description])
            <div class="wa-card">
                <div class="wa-label">{{ $label }}</div>
                <div class="wa-value">{{ $firstRecorded && $firstRecorded <= $end->toDateString() ? number_format($metrics[$key]) : '—' }}</div>
                <div class="wa-sub">{{ $description }}</div>
                @if($comparisonAvailable)
                    <div class="wa-sub" style="margin-top:5px">Previous {{ number_format($previous[$key]) }} · {{ sprintf('%+d', $metrics[$key] - $previous[$key]) }}</div>
                @endif
            </div>
        @endforeach
    </div>
    <div class="wa-grid" style="grid-template-columns:repeat(auto-fit,minmax(190px,1fr))">
        <div class="wa-card">
            <div class="wa-label">School registration conversion</div>
            <div class="wa-value">{{ $rate($metrics['school_converted_visit'], $metrics['visit']) }}</div>
            <div class="wa-sub">{{ number_format($metrics['school_converted_visit']) }} tracked visits registered / {{ number_format($metrics['visit']) }} visits</div>
        </div>
        <div class="wa-card">
            <div class="wa-label">Agent application conversion</div>
            <div class="wa-value">{{ $rate($metrics['agent_converted_visit'], $metrics['visit']) }}</div>
            <div class="wa-sub">{{ number_format($metrics['agent_converted_visit']) }} tracked visits applied / {{ number_format($metrics['visit']) }} visits</div>
        </div>
    </div>
    <p class="wa-note">A visit is counted once per existing browser session each Lagos calendar day. A successful same-day registration or application converts that visit once. Registrations without a measured visit are included in account creation counts but not in conversion rates. Cookie restrictions, simultaneous requests and undetected automated traffic may affect estimates. Previous period: {{ $previousStart->format('d M') }} – {{ $previousEnd->format('d M Y') }}@unless($comparisonAvailable) (insufficient historical data)@endunless.</p>
    <section class="wa-panel">
        <h2>Traffic sources and conversions</h2>
        <div class="wa-table"><table>
            <thead><tr><th>Source</th><th>Visits</th><th>Views</th><th>Schools</th><th>Agents</th><th>APK</th><th>WhatsApp</th><th>School conversion</th></tr></thead>
            <tbody>
            @forelse($channels as $source => $row)
                <tr><td>{{ $channelNames[$source] ?? 'Other' }}</td>
                    <td>{{ number_format($row['visit'] ?? 0) }}</td><td>{{ number_format($row['page_view'] ?? 0) }}</td>
                    <td>{{ number_format($row['school_registered'] ?? 0) }}</td><td>{{ number_format($row['agent_applied'] ?? 0) }}</td>
                    <td>{{ number_format($row['apk_request'] ?? 0) }}</td><td>{{ number_format($row['whatsapp_click'] ?? 0) }}</td>
                    <td>{{ $rate($row['school_converted_visit'] ?? 0, $row['visit'] ?? 0) }}</td></tr>
            @empty
                <tr><td colspan="8">No recorded traffic for this period.</td></tr>
            @endforelse
            </tbody>
        </table></div>
    </section>
    <div class="wa-split">
        <section class="wa-panel">
            <h2>Top public pages</h2>
            <div class="wa-table"><table>
                <thead><tr><th scope="col">Page</th><th scope="col">Views</th></tr></thead>
                <tbody>
                @forelse($pages as $page)
                    <tr><td class="wa-page"><a href="{{ 'https://educoreng.online'.$page->path }}" target="_blank" rel="noopener noreferrer">{{ $page->path }}</a></td><td>{{ number_format($page->total) }}</td></tr>
                @empty
                    <tr><td colspan="2">No recorded page views.</td></tr>
                @endforelse
                </tbody>
            </table></div>
        </section>
        <section class="wa-panel">
            <h2>Daily activity</h2>
            <div class="wa-table"><table>
                <thead><tr><th>Date</th><th>Visits</th><th>Views</th><th>Schools</th><th>Agents</th></tr></thead>
                <tbody>
                    @php $peak = max(1, (int) $daily->map(fn ($row) => (int) ($row['visit'] ?? 0))->max()); @endphp
                    @for($date = $end->copy(); $date->gte($start); $date->subDay())
                        @php
                            $day = $date->toDateString();
                            $row = $daily->get($day);
                            $observedPeriod = $firstRecorded && $day >= $firstRecorded;
                            $visits = (int) ($row['visit'] ?? 0);
                        @endphp
                        <tr><td>{{ $date->format('d M') }}</td>
                        <td>@if($observedPeriod)<span class="wa-track" aria-hidden="true"><span class="wa-bar" style="width:{{ min(100, 100*$visits/$peak) }}%"></span></span>{{ number_format($visits) }}@else — @endif</td>
                        @foreach(['page_view','school_registered','agent_applied'] as $event)
                            <td>{{ $observedPeriod ? number_format($row[$event] ?? 0) : '—' }}</td>
                        @endforeach
                        </tr>
                    @endfor
                </tbody>
            </table></div>
        </section>
    </div>
@endif
@endsection
