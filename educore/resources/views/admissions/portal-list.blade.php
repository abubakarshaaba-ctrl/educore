@extends('layouts.admissions')
@section('title','Portal Applications')
@section('page-title','Online Applications')
@push('styles')
<style>
.ph{display:flex;align-items:center;justify-content:space-between;margin-bottom:16px;flex-wrap:wrap;gap:10px}.card{background:white;border:1px solid var(--border);border-radius:12px;overflow:hidden;min-width:0}.ch{padding:13px 18px;border-bottom:1px solid var(--border);background:#F8FAFC;font-size:13px;font-weight:700;color:var(--midnight);display:flex;align-items:center;justify-content:space-between;gap:10px}.ch-actions{display:flex;gap:8px;flex-wrap:wrap}.tbl{width:100%;max-width:100%;overflow-x:auto;-webkit-overflow-scrolling:touch;overscroll-behavior-inline:contain}.tbl table{min-width:820px}table{width:100%;border-collapse:collapse}thead th{font-size:10px;font-weight:700;color:var(--slate-light);text-transform:uppercase;letter-spacing:.05em;padding:8px 14px;text-align:left;background:#F8FAFC;border-bottom:1px solid var(--border);white-space:nowrap}tbody td{padding:11px 14px;border-bottom:1px solid var(--border);font-size:13px;vertical-align:top}tbody tr:last-child td{border-bottom:none}tbody tr:hover td{background:#F8FAFC}.badge{display:inline-flex;font-size:10px;font-weight:600;padding:2px 8px;border-radius:20px}.b-pending{background:#FFFBEB;color:#92400E}.b-shortlisted{background:#EFF6FF;color:var(--indigo)}.b-admitted{background:#ECFDF5;color:var(--emerald)}.b-rejected{background:#FEF2F2;color:var(--crimson)}.btn{display:inline-flex;align-items:center;justify-content:center;gap:5px;padding:6px 12px;font-size:12px;font-weight:600;font-family:inherit;border-radius:7px;border:none;cursor:pointer;text-decoration:none;transition:all 150ms;min-height:36px}.btn-p{background:var(--indigo);color:white}.btn-g{background:var(--emerald);color:white}.portal-box{background:#EFF6FF;border:1px solid #BFDBFE;border-radius:10px;padding:12px 16px;margin-bottom:16px;display:flex;align-items:center;justify-content:space-between;gap:12px;flex-wrap:wrap}.portal-copy{min-width:0;flex:1}.portal-box .url{font-family:monospace;font-size:12px;color:var(--indigo);word-break:break-all;line-height:1.5}.portal-actions{display:flex;gap:8px;flex-shrink:0;flex-wrap:wrap}.portal-pagination{padding:12px 16px;max-width:100%;overflow-x:auto;-webkit-overflow-scrolling:touch}
@media(max-width:768px){.portal-box{align-items:flex-start}.portal-actions{width:100%;display:grid;grid-template-columns:1fr 1fr}.portal-actions .btn{width:100%}.ch{align-items:flex-start;flex-direction:column}.ch-actions{width:100%;display:grid;grid-template-columns:1fr 1fr}.ch-actions .btn{width:100%}.tbl table{min-width:760px}}
@media(max-width:480px){.portal-box{padding:12px}.portal-actions,.ch-actions{gap:6px}.portal-actions .btn,.ch-actions .btn{font-size:11px;padding:7px 8px}.tbl table{min-width:720px}thead th{font-size:9px;padding:8px 9px}tbody td{font-size:11px;padding:9px}.badge{font-size:9px}.portal-pagination{padding:10px 12px}}
@media(max-width:360px){.portal-actions,.ch-actions{grid-template-columns:1fr}}

.portal-metrics {display:grid;grid-template-columns:repeat(5,minmax(0,1fr));margin:20px 0 24px}
.portal-metrics > div {border-inline-start:1px solid #cbd5e1;padding:4px 14px}
.portal-metrics > div:first-child {border:0;padding-inline-start:0}
.portal-metrics dt {font-size:13px;font-weight:650;color:var(--midnight)}
.portal-metrics dd {margin:4px 0 0;font:700 clamp(24px,3vw,38px)/1.05 Georgia,serif;color:var(--midnight);overflow-wrap:anywhere}
.portal-register thead th {background:#eef2f7;color:#334155}
.portal-register th,.portal-register td {text-align:start}
.portal-register .btn {min-height:40px}
@media(max-width:900px) {
    .portal-register {overflow:visible}
    .page-content .portal-register table,.portal-register tbody {display:block;min-width:0}
    .portal-register thead {position:absolute;width:1px;height:1px;overflow:hidden;clip-path:inset(50%)}
    .page-content .portal-register tbody tr {display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px;padding:14px;height:auto!important;min-height:0!important;border-bottom:1px solid var(--border)}
    .page-content .portal-register tbody td {display:block;min-width:0;padding:0;border:0;white-space:normal;overflow-wrap:anywhere}
    .portal-register td:nth-child(2) {order:-1;grid-column:1/-1;font-size:14px}
    .portal-register td[data-label]:not(:nth-child(2)):not(:last-child)::before {display:block;content:attr(data-label);margin-bottom:4px;color:var(--slate);font-size:11px;font-weight:700}
    .portal-register td[colspan] {grid-column:1/-1}
    .portal-register td:last-child {align-self:end}
}
@media(max-width:650px) {
    .portal-metrics {grid-template-columns:repeat(2,minmax(0,1fr));row-gap:10px}
    .portal-metrics > div:first-child {grid-column:1/-1;border-bottom:1px solid var(--border);padding-bottom:10px}
    .portal-metrics > div:nth-child(even) {border-inline-start:0;padding-inline-start:0}
    .portal-copy {flex-basis:100%}
}
</style>
@endpush
@section('admissions-content')
<h1 style="margin-bottom:12px">Online applications</h1>
<div class="portal-box">
    <div class="portal-copy">
        <div style="font-size:11px;font-weight:700;text-transform:uppercase;letter-spacing:.05em;color:var(--indigo);margin-bottom:4px">&#127760; Your Public Portal URL</div>
        <div class="url">{{ $portalUrl }}</div>
    </div>
    <div class="portal-actions">
        <a href="{{ $portalUrl }}" target="_blank" rel="noopener" class="btn btn-p">Preview &#8599;</a>
        <a href="{{ route('admissions.portal.settings') }}" class="btn" style="background:white;border:1px solid var(--border);color:var(--midnight)">&#9881; Settings</a>
    </div>
</div>

@php
$stats = [
    'total' => $applications->total(),
    'pending' => $portalStats['pending'] ?? 0,
    'shortlisted' => $portalStats['shortlisted'] ?? 0,
    'admitted' => $portalStats['admitted'] ?? 0,
    'rejected' => $portalStats['rejected'] ?? 0,
];
@endphp

<dl class="portal-metrics" aria-label="Online application totals">
    @foreach(['total' => 'Total applications', 'pending' => 'Pending', 'shortlisted' => 'Shortlisted', 'admitted' => 'Admitted', 'rejected' => 'Rejected'] as $key => $label)
        <div><dt>{{ $label }}</dt><dd>{{ number_format($stats[$key]) }}</dd></div>
    @endforeach
</dl>

<div class="card">
    <div class="ch">
        <span>Online Applications</span>
        <div class="ch-actions">
            <a href="{{ route('admissions.export') }}?source=portal" class="btn" style="background:white;border:1px solid var(--border);color:var(--midnight)">&#11015; Export CSV</a>
            <a href="{{ route('admissions.index') }}" class="btn" style="background:white;border:1px solid var(--border);color:var(--midnight)">All Applications</a>
        </div>
    </div>
    <div class="tbl portal-register"><table role="table">
        <thead role="rowgroup"><tr role="row"><th scope="col" role="columnheader">App No</th><th scope="col" role="columnheader">Applicant</th><th scope="col" role="columnheader">Class</th><th scope="col" role="columnheader">Guardian</th><th scope="col" role="columnheader">Phone</th><th scope="col" role="columnheader">Applied</th><th scope="col" role="columnheader">Status</th><th scope="col" role="columnheader">Review</th></tr></thead>
        <tbody role="rowgroup">
        @forelse($applications as $adm)
        <tr role="row">
            <td role="cell" data-label="Application no." style="font-family:monospace;font-size:11px">{{ $adm->application_number }}</td>
            <td role="cell" data-label="Applicant"><strong>{{ $adm->last_name }}, {{ $adm->first_name }}</strong></td>
            <td role="cell" data-label="Class" style="font-size:11px">{{ optional($adm->applyingForClassLevel)->name ?? '—' }}</td>
            <td role="cell" data-label="Guardian" style="font-size:12px">{{ $adm->guardian_name }}</td>
            <td role="cell" data-label="Phone" style="font-size:12px">{{ $adm->guardian_phone }}</td>
            <td role="cell" data-label="Applied" style="font-size:11px;color:var(--slate-light)">{{ \Carbon\Carbon::parse($adm->application_date)->format('d M Y') }}</td>
            <td role="cell" data-label="Status"><span class="badge b-{{ $adm->status }}">{{ ucfirst($adm->status) }}</span></td>
            <td role="cell" data-label="Review"><a href="{{ route('admissions.show',$adm) }}" class="btn btn-p">Review</a></td>
        </tr>
        @empty
        <tr role="row"><td role="cell" colspan="8" style="text-align:center;padding:40px;color:var(--slate-light)">No online applications yet. Share your portal URL with parents.</td></tr>
        @endforelse
        </tbody>
    </table></div>
    <div class="portal-pagination">{{ $applications->links() }}</div>
</div>
@endsection