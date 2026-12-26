@extends('layouts.app')
@section('title','Transport Assignments')
@section('page-title','Transport')
@push('styles')
<style>
.tabs{display:flex;align-items:flex-end;gap:2px;width:100%;max-width:100%;margin-bottom:20px;border-bottom:1px solid var(--border);overflow-x:auto;overflow-y:hidden;flex-wrap:nowrap;-webkit-overflow-scrolling:touch;scrollbar-width:thin;overscroll-behavior-x:contain;scroll-snap-type:x proximity}.tab{display:inline-flex;align-items:center;justify-content:center;flex:0 0 auto;min-height:42px;padding:0 15px;font-size:12.5px;font-weight:700;border:0;border-bottom:3px solid transparent;border-radius:8px 8px 0 0;background:transparent;color:var(--slate);text-decoration:none;white-space:nowrap;transition:all 150ms;scroll-snap-align:start}.tab:hover{background:#F8FAFC;color:var(--midnight)}.tab.active{background:var(--indigo-bg);color:var(--midnight);border-bottom-color:var(--indigo);font-weight:800}
.card{background:white;border:1px solid var(--border);border-radius:12px;overflow:hidden;margin-bottom:16px}
.card-head{padding:13px 18px;border-bottom:1px solid var(--border);background:#F8FAFC;display:flex;align-items:center;justify-content:space-between}
table{width:100%;border-collapse:collapse;font-size:13px}th{padding:9px 14px;background:#F8FAFC;border-bottom:1px solid var(--border);font-size:10px;font-weight:700;text-transform:uppercase;letter-spacing:.06em;color:var(--slate-light);text-align:left}td{padding:9px 14px;border-bottom:1px solid var(--border)}
.btn{display:inline-flex;align-items:center;gap:5px;padding:8px 14px;font-size:12px;font-weight:600;font-family:inherit;border:none;border-radius:8px;cursor:pointer;text-decoration:none;transition:all 150ms}
.btn-primary{background:var(--indigo);color:white}.btn-danger{background:#FEF2F2;color:var(--crimson);border:1px solid #FECACA}
.fg{display:flex;flex-direction:column;gap:5px;margin-bottom:12px}.fl{font-size:11px;font-weight:700;color:var(--slate);text-transform:uppercase;letter-spacing:.05em}.fc{padding:9px 12px;font-size:13px;font-family:inherit;border:1.5px solid var(--border);border-radius:8px;background:#F8FAFC;outline:none}
.alert-success{background:#ECFDF5;border:1px solid #A7F3D0;border-radius:8px;padding:10px 14px;font-size:13px;color:#059669;margin-bottom:14px}
.badge{display:inline-flex;font-size:11px;font-weight:600;padding:2px 8px;border-radius:20px;background:#EFF6FF;color:var(--indigo)}
@media(max-width:640px){.tab{min-height:44px;padding:0 13px}}
.transport-workspace :is(.fc,select,input){max-width:100%;min-width:0;box-sizing:border-box}
.transport-workspace :is(.btn,summary){min-height:44px}
.transport-workspace summary{cursor:pointer;color:var(--brand-navy);font-weight:700;padding:8px 0}
.transport-workspace details form{margin-top:6px}
@media(max-width:900px){
    .page-content .transport-workspace .finance-responsive-table tbody tr{gap:8px 12px}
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
<div class="tabs" role="tablist" aria-label="Transport sections">
    <a href="{{ route('transport.routes') }}" class="tab">🛣 Routes</a>
    <a href="{{ route('transport.buses') }}" class="tab">🚌 Buses</a>
    <a href="{{ route('transport.assignments') }}" class="tab active" aria-current="page">👦 Student Assignments</a>
</div>
@if(session('success'))<div class="alert-success">✓ {{ session('success') }}</div>@endif
<div style="display:grid;grid-template-columns:1fr 340px;gap:16px;align-items:start">
<div class="card"><div class="card-head"><span style="font-size:13px;font-weight:700">👦 Student Assignments</span><span style="font-size:12px;color:var(--slate-light)">{{ $students->whereNotNull('transportAssignment')->count() }} assigned / {{ $students->count() }} total</span></div>
<div style="overflow-x:auto"><table class="finance-responsive-table" role="table"><thead role="rowgroup"><tr role="row"><th scope="col" role="columnheader">Student</th><th scope="col" role="columnheader">Class</th><th scope="col" role="columnheader">Route</th><th scope="col" role="columnheader">Pickup stop</th><th scope="col" role="columnheader">Direction</th><th scope="col" role="columnheader">Actions</th></tr></thead>
<tbody role="rowgroup">
@foreach($students as $s)
@php $a = $s->transportAssignment; @endphp
<tr role="row">
    <td role="cell" data-label="Student" style="font-weight:600">{{ $s->full_name }}<div style="font-size:11px;color:var(--slate-light)">{{ $s->admission_number }}</div></td>
    <td role="cell" data-label="Class" style="font-size:12px">{{ optional(optional($s->currentClassArm)->classLevel)->name }} {{ optional($s->currentClassArm)->name }}</td>
    <td role="cell" data-label="Route">{{ $a ? optional($a->route)->name : '—' }}</td>
    <td role="cell" data-label="Pickup stop" style="font-size:12px">{{ optional($a)->pickup_stop ?? '—' }}</td>
    <td role="cell" data-label="Direction">{{ $a ? ucfirst($a->direction) : '—' }}</td>
    <td role="cell" data-label="Action">
        @if($a)
        <form method="POST" action="{{ route('transport.unassign',$s) }}">@csrf @method('DELETE')<button class="btn btn-danger" style="padding:4px 8px;font-size:11px">Unassign</button></form>
        @endif
    </td>
</tr>
@endforeach
</tbody></table></div></div>

<div class="card"><div class="card-head"><span style="font-size:13px;font-weight:700">➕ Assign Student</span></div>
<div style="padding:18px"><form method="POST" action="{{ route('transport.assign') }}">@csrf
    <div class="fg"><label class="fl" for="transport-student_id">Student *</label><select id="transport-student_id" name="student_id" class="fc" required><option value="">Select student...</option>@foreach($students as $s)<option value="{{ $s->id }}">{{ $s->full_name }} ({{ $s->admission_number }})</option>@endforeach</select></div>
    <div class="fg"><label class="fl" for="transport-route_id">Route *</label><select id="transport-route_id" name="route_id" class="fc" required><option value="">Select route...</option>@foreach($routes as $r)<option value="{{ $r->id }}">{{ $r->name }}</option>@endforeach</select></div>
    <div class="fg"><label class="fl" for="transport-pickup_stop">Pickup Stop</label><input id="transport-pickup_stop" name="pickup_stop" class="fc" placeholder="e.g. Junction, before market"></div>
    <div class="fg"><label class="fl" for="transport-direction">Direction *</label><select id="transport-direction" name="direction" class="fc"><option value="both">Both (Morning & Evening)</option><option value="morning">Morning Only</option><option value="evening">Evening Only</option></select></div>
    <button class="btn btn-primary" style="width:100%;justify-content:center;margin-top:4px">Assign to Route</button>
</form></div></div>
</div>
</div>
@endsection
