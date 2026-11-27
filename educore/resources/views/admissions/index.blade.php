@extends('layouts.app')
@section('title','Admissions')
@section('page-title','Admissions')
@push('styles')
<style>
.ph{display:flex;align-items:center;justify-content:space-between;margin-bottom:16px;flex-wrap:wrap;gap:10px}.ph-actions{display:flex;gap:8px;flex-wrap:wrap}

.card{background:white;border:1px solid var(--border);border-radius:12px;overflow:hidden;min-width:0}.filter-bar{background:white;border:1px solid var(--border);border-radius:10px;padding:12px 16px;margin-bottom:14px;display:flex;gap:12px;align-items:flex-end;flex-wrap:wrap}.fg{display:flex;flex-direction:column;gap:4px;min-width:0}.fl{font-size:10px;font-weight:700;color:var(--slate);text-transform:uppercase;letter-spacing:.05em}.fc{padding:8px 11px;font-size:13px;font-family:inherit;border:1px solid var(--border);border-radius:8px;background:#F8FAFC;outline:none;max-width:100%}.tbl{width:100%;max-width:100%;overflow-x:auto;-webkit-overflow-scrolling:touch;overscroll-behavior-inline:contain}.tbl table{min-width:820px}table{width:100%;border-collapse:collapse}thead th{font-size:10px;font-weight:700;color:var(--slate-light);text-transform:uppercase;letter-spacing:.05em;padding:8px 14px;text-align:left;background:#F8FAFC;border-bottom:1px solid var(--border);white-space:nowrap}tbody td{padding:11px 14px;border-bottom:1px solid var(--border);font-size:13px;vertical-align:top}tbody tr:last-child td{border-bottom:none}tbody tr:hover td{background:#F8FAFC}.status{display:inline-flex;font-size:10px;font-weight:600;padding:2px 8px;border-radius:20px}.s-pending{background:#FFFBEB;color:var(--amber)}.s-admitted{background:#ECFDF5;color:var(--emerald)}.s-rejected{background:#FEF2F2;color:var(--crimson)}.s-shortlisted{background:#EFF6FF;color:var(--indigo)}.s-withdrawn{background:#F1F5F9;color:var(--slate)}.btn{display:inline-flex;align-items:center;justify-content:center;gap:5px;padding:8px 14px;font-size:12.5px;font-weight:600;font-family:inherit;border-radius:8px;border:none;cursor:pointer;text-decoration:none;transition:all 150ms;min-height:38px}.btn-p{background:var(--indigo);color:white}.btn-sm{padding:4px 10px;font-size:11px;min-height:32px}.admission-pagination{margin-top:14px;max-width:100%;overflow-x:auto;-webkit-overflow-scrolling:touch}
@media(max-width:768px){.ph{align-items:flex-start}.ph-actions{width:100%;display:grid;grid-template-columns:1fr 1fr}.ph-actions .btn{width:100%}.filter-bar{display:grid;grid-template-columns:1fr 1fr}.filter-bar .btn{grid-column:1/-1}.fg,.fc{width:100%;min-width:0}.tbl table{min-width:760px}}
@media(max-width:520px){.filter-bar{grid-template-columns:1fr;padding:12px}.filter-bar .btn{grid-column:auto;width:100%}.ph-actions{grid-template-columns:1fr 1fr;gap:6px}.ph-actions .btn{font-size:11px;padding:8px 9px}.tbl table{min-width:720px}thead th{font-size:9px;padding:8px 9px}tbody td{font-size:11px;padding:9px}.status{font-size:9px}.btn-sm{font-size:10px}}
@media(max-width:360px){.ph-actions{grid-template-columns:1fr}}

.admission-list thead th {background:#eef2f7;color:#334155}
.admission-list th,.admission-list td {text-align:start}
.admission-list .btn {min-height:40px}
@media screen and (max-width:900px) {
    .admission-list {overflow:visible}
    .page-content .admission-list table,.admission-list tbody {display:block;min-width:0}
    .admission-list thead {position:absolute;width:1px;height:1px;overflow:hidden;clip-path:inset(50%)}
    .page-content .admission-list tbody tr {display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px;padding:14px;height:auto!important;min-height:0!important;border-bottom:1px solid var(--border)}
    .page-content .admission-list tbody td {display:block;min-width:0;padding:0;border:0;white-space:normal;overflow-wrap:anywhere}
    .admission-list td:nth-child(2) {order:-1;grid-column:1/-1;font-size:14px}
    .admission-list td[data-label]:not(:nth-child(2)):not(:last-child)::before {display:block;content:attr(data-label);margin-bottom:4px;color:var(--slate);font-size:11px;font-family:inherit;font-weight:700}
    .admission-list td.admission-empty {grid-column:1/-1}
    .admission-list td:last-child {align-self:end}
}
    .admission-stats {
        display: grid;
        grid-template-columns: repeat(5, minmax(0, 1fr));
        margin: 6px 0 24px;
    }
    .admission-stat {padding: 3px clamp(10px, 1.6vw, 24px); border-inline-start: 1px solid #cbd5e1}
    .admission-stat:first-child {border-inline-start: 0; padding-inline-start: 0}
    .admission-stat dt {margin-bottom: 4px; color: var(--midnight); font-size: 13px; font-weight: 650}
    .admission-stat dd {margin: 0; color: var(--midnight); font: 700 clamp(26px, 3vw, 38px)/1.05 Georgia, serif; font-variant-numeric: tabular-nums; overflow-wrap: anywhere}
    .admission-stat .admission-stat-share {margin-top: 6px; color: var(--slate); line-height: 1.3; font-size: 12px; font-family: inherit; font-weight: 500}
    @media (max-width: 700px) {
        .admission-stats {grid-template-columns: repeat(2, minmax(0, 1fr))}
        .admission-stat {padding: 10px 12px; border-block-end: 1px solid var(--border)}
        .admission-stat:nth-child(odd) {border-inline-start: 0; padding-inline-start: 0}
        .admission-stat:first-child {grid-column: 1/-1}
        .admission-stat:nth-child(even) {border-inline-start: 0; padding-inline-start: 0}
        .admission-stat:nth-child(odd):not(:first-child) {border-inline-start: 1px solid #cbd5e1; padding-inline-start: 12px}
        .admission-stat:nth-last-child(-n+2) {border-block-end: 0}
    }
.admissions-success {margin:0 0 14px;padding:10px 14px;border:1px solid #a7f3d0;border-radius:8px;background:#ecfdf5;color:#065f46;font-weight:600}
</style>
@endpush
@section('content')
@if(session('success'))
    <p class="admissions-success" role="status">{{ session('success') }}</p>
@endif
<div class="ph">
    <div><h2 style="font-size:18px;font-weight:700">Admissions Management</h2></div>
    <div class="ph-actions">
        <a href="{{ route('admissions.export') }}{{ request('status') ? '?status='.request('status') : '' }}" class="btn" style="background:white;border:1px solid var(--border);color:var(--midnight)">⬇ Export CSV</a>
        <a href="{{ route('admissions.create') }}" class="btn btn-p">+ New Application</a>
    </div>
</div>
<dl class="admission-stats" aria-label="Application totals">
    <div class="admission-stat">
        <dt>Total applications</dt>
        <dd>{{ number_format($stats['total']) }}</dd>
    </div>
    @foreach(['pending' => 'Pending', 'shortlisted' => 'Shortlisted', 'admitted' => 'Admitted', 'rejected' => 'Rejected'] as $key => $label)
        <div class="admission-stat">
            <dt>{{ $label }}</dt>
            <dd>{{ number_format($stats[$key]) }}</dd>
            @if($stats['total'] > 0)
                <dd class="admission-stat-share">{{ number_format(100 * $stats[$key] / $stats['total'], 1) }}% of applications</dd>
            @endif
        </div>
    @endforeach
</dl>
<form method="GET">
<div class="filter-bar">
    <div class="fg"><label class="fl" for="admission-search">Search</label><input type="search" id="admission-search" name="search" class="fc" value="{{ request('search') }}" placeholder="Name or App. No."></div>
    <div class="fg"><label class="fl" for="admission-status">Status</label>
        <select id="admission-status" name="status" class="fc"><option value="">All</option>@foreach(['pending','shortlisted','admitted','rejected','withdrawn'] as $s)<option value="{{ $s }}" {{ request('status')===$s?'selected':'' }}>{{ ucfirst($s) }}</option>@endforeach</select>
    </div>
    <button type="submit" class="btn btn-p">Filter</button>
</div>
</form>
<div class="card">
<div class="tbl admission-list"><table role="table">
    <thead role="rowgroup"><tr role="row"><th role="columnheader" scope="col">App. No.</th><th role="columnheader" scope="col">Name</th><th role="columnheader" scope="col">Gender</th><th role="columnheader" scope="col">Class Applied</th><th role="columnheader" scope="col">Guardian</th><th role="columnheader" scope="col">Date</th><th role="columnheader" scope="col">Status</th><th role="columnheader" scope="col">Review</th></tr></thead>
    <tbody role="rowgroup">
    @forelse($admissions as $adm)
    <tr role="row">
        <td role="cell" data-label="Application no." style="font-family:monospace;font-size:11px">{{ $adm->application_number }}</td>
        <td role="cell" data-label="Applicant"><strong>{{ $adm->last_name }}, {{ $adm->first_name }}</strong></td>
        <td role="cell" data-label="Gender">{{ ucfirst($adm->gender) }}</td>
        <td role="cell" data-label="Class applied">{{ optional($adm->applyingForClassLevel)->name ?? '—' }}</td>
        <td role="cell" data-label="Guardian">{{ $adm->guardian_name }}<br><span style="font-size:11px;color:var(--slate-light)">{{ $adm->guardian_phone }}</span></td>
        <td role="cell" data-label="Application date" style="font-size:11px">{{ \Carbon\Carbon::parse($adm->application_date)->format('d M Y') }}</td>
        <td role="cell" data-label="Status"><span class="status s-{{ $adm->status }}">{{ ucfirst($adm->status) }}</span></td>
        <td role="cell" data-label="Review"><a href="{{ route('admissions.show',$adm) }}" class="btn btn-p btn-sm">Review</a></td>
    </tr>
    @empty
    <tr role="row"><td class="admission-empty" role="cell" colspan="8" style="text-align:center;padding:40px;color:var(--slate-light)">No applications found</td></tr>
    @endforelse
    </tbody>
</table></div>
</div>
<div class="admission-pagination">{{ $admissions->links() }}</div>
@endsection