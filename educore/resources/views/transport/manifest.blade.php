@extends('layouts.app')
@section('title','Route Manifest — '.$route->name)
@section('page-title','Transport Manifest')
@push('styles')
<style>
.card{background:white;border:1px solid var(--border);border-radius:12px;overflow:hidden}
.card-head{padding:13px 18px;border-bottom:1px solid var(--border);background:#F8FAFC;display:flex;align-items:center;justify-content:space-between}
table{width:100%;border-collapse:collapse;font-size:13px}th{padding:9px 14px;background:#F8FAFC;border-bottom:1px solid var(--border);font-size:10px;font-weight:700;text-transform:uppercase;letter-spacing:.06em;color:var(--slate-light);text-align:left}td{padding:9px 14px;border-bottom:1px solid var(--border)}
.btn{display:inline-flex;align-items:center;gap:5px;padding:8px 14px;font-size:12px;font-weight:600;font-family:inherit;border:none;border-radius:8px;cursor:pointer;text-decoration:none}
.btn-ghost{background:#F1F5F9;color:var(--slate);border:1px solid var(--border)}
.transport-workspace :is(.fc,select,input){max-width:100%;min-width:0;box-sizing:border-box}
.transport-workspace :is(.btn,summary){min-height:44px}
.transport-workspace summary{cursor:pointer;color:var(--brand-navy);font-weight:700;padding:8px 0}
.transport-workspace details form{margin-top:6px}
@media(max-width:900px){
    .page-content .transport-workspace .finance-responsive-table tbody tr{gap:8px 12px}
}
.manifest-heading{display:flex;align-items:center;gap:10px;margin-bottom:18px;flex-wrap:wrap}
@media(max-width:900px){
    .page-content .transport-workspace td[data-label="No."]{display:none}
    .page-content .transport-workspace td[data-label="Student"]{grid-column:1/-1}
}
</style>
@endpush
@section('content')
<div class="transport-workspace">
@if($errors->any())
    <div class="card" role="alert" style="padding:16px;margin-bottom:14px"><strong>Review the transport information</strong>
        <ul>@foreach($errors->all() as $error)<li>{{ $error }}</li>@endforeach</ul>
    </div>
@endif
<div class="manifest-heading">
    <a href="{{ route('transport.routes') }}" class="btn btn-ghost">← Routes</a>
    <div>
        <div style="font-size:16px;font-weight:700">{{ $route->name }}</div>
        <div style="font-size:12px;color:var(--slate-light)">{{ $assignments->count() }} students · Fare: ₦{{ number_format($route->fare) }} · {{ optional($route->bus)->plate_number ?? 'No bus' }}</div>
    </div>
    <button onclick="window.print()" class="btn" style="margin-left:auto;background:var(--indigo);color:white">🖨 Print</button>
</div>
<div class="card">
    <div class="card-head"><span style="font-size:13px;font-weight:700">Passenger Manifest</span><span style="font-size:12px;color:var(--slate-light)">{{ now()->format('d M Y') }}</span></div>
    <div class="tbl"><table class="finance-responsive-table" role="table"><thead role="rowgroup"><tr role="row"><th scope="col" role="columnheader">No.</th><th scope="col" role="columnheader">Student</th><th scope="col" role="columnheader">Class</th><th scope="col" role="columnheader">Pickup stop</th><th scope="col" role="columnheader">Direction</th><th scope="col" role="columnheader">Guardian</th><th scope="col" role="columnheader">Guardian phone</th></tr></thead>
    <tbody role="rowgroup">
    @forelse($assignments as $i => $a)
    @php $g = $a->student?->guardians?->first(); @endphp
    <tr role="row">
        <td role="cell" data-label="No.">{{ $i+1 }}</td>
        <td role="cell" data-label="Student" style="font-weight:600">{{ optional($a->student)->full_name }}<div style="font-size:11px;color:var(--slate-light)">{{ optional($a->student)->admission_number }}</div></td>
        <td role="cell" data-label="Class">{{ optional(optional(optional($a->student)->currentClassArm)->classLevel)->name }}</td>
        <td role="cell" data-label="Pickup stop">{{ $a->pickup_stop ?? '—' }}</td>
        <td role="cell" data-label="Direction">{{ ucfirst($a->direction) }}</td>
        <td role="cell" data-label="Guardian">{{ optional($g)->full_name ?? '—' }}</td>
        <td role="cell" data-label="Guardian phone">{{ optional($g)->phone ?? '—' }}</td>
    </tr>
    @empty
    <tr role="row"><td role="cell" colspan="7" style="text-align:center;padding:40px;color:var(--slate-light)">No students assigned to this route.</td></tr>
    @endforelse
    </tbody></table></div>
</div>
</div>
@endsection
