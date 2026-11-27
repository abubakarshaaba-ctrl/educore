@extends('layouts.app')
@section('title','Transport Management')
@section('page-title','Transport')

@push('styles')
<style>
.tabs{display:flex;align-items:flex-end;gap:2px;width:100%;max-width:100%;margin-bottom:20px;border-bottom:1px solid var(--border);overflow-x:auto;overflow-y:hidden;flex-wrap:nowrap;-webkit-overflow-scrolling:touch;scrollbar-width:thin;overscroll-behavior-x:contain;scroll-snap-type:x proximity}
.tab{display:inline-flex;align-items:center;justify-content:center;flex:0 0 auto;min-height:42px;padding:0 15px;font-size:12.5px;font-weight:700;border:0;border-bottom:3px solid transparent;border-radius:8px 8px 0 0;background:transparent;color:var(--slate);text-decoration:none;white-space:nowrap;transition:all 150ms;scroll-snap-align:start}
.tab:hover{background:#F8FAFC;color:var(--midnight)}
.tab.active{background:var(--indigo-bg);color:var(--midnight);border-bottom-color:var(--indigo);font-weight:800}
.card{background:white;border:1px solid var(--border);border-radius:12px;overflow:hidden;margin-bottom:16px}
.card-head{padding:13px 18px;border-bottom:1px solid var(--border);background:#F8FAFC;display:flex;align-items:center;justify-content:space-between}
.card-title{font-size:13px;font-weight:700}
table{width:100%;border-collapse:collapse;font-size:12.5px;min-width:680px}
th{padding:8px 10px;background:#F8FAFC;border-bottom:1px solid var(--border);font-size:10px;font-weight:700;text-transform:uppercase;letter-spacing:.06em;color:var(--slate-light);text-align:left}
td{padding:9px 10px;border-bottom:1px solid var(--border);color:var(--midnight);vertical-align:middle}
tr:hover td{background:#FAFBFF}
.btn{display:inline-flex;align-items:center;gap:5px;padding:7px 12px;font-size:12px;font-weight:600;font-family:inherit;border:none;border-radius:8px;cursor:pointer;text-decoration:none;transition:all 150ms}
.btn-primary{background:var(--indigo);color:white}
.btn-ghost{background:#F1F5F9;color:var(--slate);border:1px solid var(--border)}
.btn-danger{background:#FEF2F2;color:var(--crimson);border:1px solid #FECACA}
.fg{display:flex;flex-direction:column;gap:5px;margin-bottom:12px}
.fl{font-size:11px;font-weight:700;color:var(--slate);text-transform:uppercase;letter-spacing:.05em}
.fc{padding:9px 12px;font-size:13px;font-family:inherit;border:1.5px solid var(--border);border-radius:8px;background:#F8FAFC;outline:none;width:100%}
.fc:focus{border-color:var(--indigo)}
.form-row{display:grid;grid-template-columns:1fr 1fr;gap:12px}
.alert-success{background:#ECFDF5;border:1px solid #A7F3D0;border-radius:8px;padding:10px 14px;font-size:13px;color:#059669;margin-bottom:14px}
.badge{display:inline-flex;font-size:11px;font-weight:600;padding:2px 8px;border-radius:20px}
.b-active{background:#ECFDF5;color:#059669}.b-inactive{background:#FEF2F2;color:#DC2626}
.staff-chip{display:flex;align-items:center;gap:5px;font-size:12px}
.staff-dot{width:8px;height:8px;border-radius:50%;flex-shrink:0}
.tbl-wrap{overflow-x:auto;width:100%}
@media(max-width:960px) { .pg-2col-lg { grid-template-columns:1fr !important; } }
@media(max-width:640px) { .form-row { grid-template-columns:1fr; } .tab{min-height:44px;padding:0 13px} }
.transport-workspace :is(.fc,select,input){max-width:100%;min-width:0;box-sizing:border-box}
.transport-workspace :is(.btn,summary){min-height:44px}
.transport-workspace summary{cursor:pointer;color:var(--brand-navy);font-weight:700;padding:8px 0}
.transport-workspace details form{margin-top:6px}
.transport-workspace #cancelBtn[hidden]{display:none!important}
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
    <a href="{{ route('transport.routes') }}" class="tab active" aria-current="page">🛣 Routes</a>
    <a href="{{ route('transport.buses') }}" class="tab">🚌 Buses</a>
    <a href="{{ route('transport.assignments') }}" class="tab">👦 Student Assignments</a>
</div>

@if(session('success'))<div class="alert-success">✓ {{ session('success') }}</div>@endif

<div class="pg-2col-lg">

    {{-- Routes table --}}
    <div class="card">
        <div class="card-head">
            <span class="card-title">🛣 Transport Routes ({{ $routes->count() }})</span>
        </div>
        <div class="tbl-wrap">
        <div class="tbl"><table class="finance-responsive-table" role="table">
            <thead role="rowgroup">
                <tr role="row">
                    <th scope="col" role="columnheader">Route</th>
                    <th scope="col" role="columnheader">Bus</th>
                    <th scope="col" role="columnheader">Driver</th>
                    <th scope="col" role="columnheader">Bus assistant</th>
                    <th scope="col" role="columnheader" data-numeric>Fare</th>
                    <th scope="col" role="columnheader">Times</th>
                    <th scope="col" role="columnheader" data-numeric>Students</th>
                    <th scope="col" role="columnheader">Status</th>
                    <th scope="col" role="columnheader">Actions</th>
                </tr>
            </thead>
            <tbody role="rowgroup">
            @forelse($routes as $route)
            <tr role="row">
                <td role="cell" data-label="Route" style="font-weight:600">{{ $route->name }}</td>
                <td role="cell" data-label="Bus" style="font-size:12px">{{ optional($route->bus)->plate_number ?? '—' }}</td>
                <td role="cell" data-label="Driver">
                    @if($route->driver)
                    <div class="staff-chip">
                        <div class="staff-dot" style="background:#2563EB"></div>
                        {{ $route->driver->name }}
                    </div>
                    @else <span style="color:var(--slate-light);font-size:12px">Unassigned</span> @endif
                </td>
                <td role="cell" data-label="Bus assistant">
                    @if($route->assistant)
                    <div class="staff-chip">
                        <div class="staff-dot" style="background:#059669"></div>
                        {{ $route->assistant->name }}
                    </div>
                    @else <span style="color:var(--slate-light);font-size:12px">—</span> @endif
                </td>
                <td role="cell" data-label="Fare" data-numeric>₦{{ number_format($route->fare, 2) }}</td>
                <td role="cell" data-label="Times" style="font-size:11px;color:var(--slate)">
                    @if($route->morning_time)<div>🌅 {{ $route->morning_time }}</div>@endif
                    @if($route->evening_time)<div>🌇 {{ $route->evening_time }}</div>@endif
                    @if(!$route->morning_time && !$route->evening_time)—@endif
                </td>
                <td role="cell" data-label="Students" data-numeric style="font-weight:600">{{ $route->assignments_count }}</td>
                <td role="cell" data-label="Status"><span class="badge {{ $route->is_active ? 'b-active':'b-inactive' }}">{{ $route->is_active ? 'Active':'Inactive' }}</span></td>
                <td role="cell" data-label="Action">
                    <details class="transport-actions"><summary>Actions</summary>
                        <a href="{{ route('transport.manifest', $route) }}" class="btn btn-ghost" style="padding:4px 8px;font-size:11px">Manifest</a>
                        <button class="btn btn-ghost" style="padding:4px 8px;font-size:11px"
                                data-route="{{ json_encode($route->only(['name', 'morning_time', 'evening_time', 'fare', 'bus_id', 'driver_id', 'assistant_id', 'is_active'])) }}"
                                data-update-url="{{ route('transport.routes.update', $route) }}"
                                onclick="editRoute(this)">Edit</button>
                        <form method="POST" action="{{ route('transport.routes.destroy', $route) }}">
                            @csrf @method('DELETE')
                            <button class="btn btn-danger" style="padding:4px 8px;font-size:11px"
                                    onclick="return confirm('Remove route?')">Remove route</button>
                        </form>
                    </details>
                </td>
            </tr>
            @empty
            <tr role="row"><td role="cell" colspan="9" style="text-align:center;padding:50px;color:var(--slate-light)">No routes added yet.</td></tr>
            @endforelse
            </tbody>
        </table></div>
        </div>
    </div>

    {{-- Add/Edit Route Form --}}
    <div>
        <div class="card">
            <div class="card-head"><span class="card-title" id="formTitle">➕ Add Route</span></div>
            <div style="padding:18px">
            <form method="POST" id="routeForm" action="{{ route('transport.routes.store') }}">
                @csrf
                <input type="hidden" name="_method" id="formMethod" value="POST">

                <div class="fg"><label class="fl" for="fName">Route Name *</label>
                    <input name="name" id="fName" class="fc" required placeholder="e.g. Maitama – School"></div>
                <div class="form-row">
                    <div class="fg"><label class="fl" for="fMorning">Morning Time</label>
                        <input name="morning_time" id="fMorning" type="time" class="fc"></div>
                    <div class="fg"><label class="fl" for="fEvening">Evening Time</label>
                        <input name="evening_time" id="fEvening" type="time" class="fc"></div>
                </div>
                <div class="form-row">
                    <div class="fg"><label class="fl" for="fFare">Fare (₦) *</label>
                        <input name="fare" id="fFare" type="number" class="fc" min="0" step="0.01" required value="0"></div>
                    <div class="fg"><label class="fl" for="fBus">Bus</label>
                        <select name="bus_id" id="fBus" class="fc">
                            <option value="">— None —</option>
                            @foreach($buses as $bus)
                            <option value="{{ $bus->id }}">{{ $bus->plate_number }} ({{ $bus->capacity }} seats)</option>
                            @endforeach
                        </select>
                    </div>
                </div>

                {{-- Driver --}}
                <div class="fg"><label class="fl" for="fDriver">Driver</label>
                    <select name="driver_id" id="fDriver" class="fc">
                        <option value="">— Unassigned —</option>
                        @foreach($drivers as $d)
                        <option value="{{ $d->id }}">{{ $d->name }} <span style="color:var(--slate-light)">({{ $d->roleLabel() }})</span></option>
                        @endforeach
                    </select>
                </div>

                {{-- Bus Assistant --}}
                <div class="fg"><label class="fl" for="fAssistant">Bus Assistant / Conductor</label>
                    <select name="assistant_id" id="fAssistant" class="fc">
                        <option value="">— Unassigned —</option>
                        @foreach($assistants as $a)
                        <option value="{{ $a->id }}">{{ $a->name }} <span style="color:var(--slate-light)">({{ $a->roleLabel() }})</span></option>
                        @endforeach
                    </select>
                </div>

                <div id="routeStatus" hidden>
                    <div class="fg"><label class="fl" for="fActive">Status</label>
                        <select class="fc" id="fActive" name="is_active">
                            <option value="1">Active</option><option value="0">Inactive</option>
                        </select>
                    </div>
                </div>
                <div style="display:flex;gap:8px;margin-top:4px">
                    <button type="submit" class="btn btn-primary" style="flex:1;justify-content:center" id="submitBtn">+ Add Route</button>
                    <button type="button" class="btn btn-ghost" onclick="resetForm()" id="cancelBtn" hidden>Cancel</button>
                </div>
            </form>
            </div>
        </div>

        {{-- Staff on routes summary --}}
        @php
            $unassignedDrivers = $drivers->whereNotIn('id', $routes->pluck('driver_id')->filter()->toArray());
        @endphp
        @if($drivers->isNotEmpty())
        <div class="card">
            <div class="card-head"><span class="card-title">👨‍✈️ Transport Staff</span></div>
            <div style="padding:14px">
            @foreach($drivers->merge($assistants)->unique('id') as $d)
            @php
                $onRoute = $routes->where('driver_id', $d->id)->first()
                        ?? $routes->where('assistant_id', $d->id)->first();
                $asRole = $routes->where('driver_id', $d->id)->first() ? 'Driver' : ($routes->where('assistant_id', $d->id)->first() ? 'Assistant' : null);
            @endphp
            <div style="display:flex;align-items:center;justify-content:space-between;padding:7px 0;border-bottom:1px solid var(--border)">
                <div>
                    <div style="font-size:13px;font-weight:600">{{ $d->name }}</div>
                    <div style="font-size:11px;color:var(--slate-light)">{{ $d->roleLabel() }}</div>
                </div>
                <div style="text-align:right">
                    @if($onRoute)
                    <span class="badge b-active">{{ $asRole }}: {{ Str::limit($onRoute->name,20) }}</span>
                    @else
                    <span class="badge" style="background:#F1F5F9;color:#94A3B8">Unassigned</span>
                    @endif
                </div>
            </div>
            @endforeach
            </div>
        </div>
        @endif
    </div>
</div>
</div>
@endsection

@push('scripts')
<script>
function editRoute(button) {
    const route = JSON.parse(button.dataset.route);
    document.getElementById('formTitle').textContent = '✏️ Edit Route: ' + route.name;
    document.getElementById('routeForm').action = button.dataset.updateUrl;
    document.getElementById('formMethod').value = 'PATCH';
    document.getElementById('fName').value    = route.name || '';
    document.getElementById('fMorning').value = route.morning_time || '';
    document.getElementById('fEvening').value = route.evening_time || '';
    document.getElementById('fFare').value    = route.fare || 0;
    document.getElementById('fBus').value       = route.bus_id || '';
    document.getElementById('fDriver').value    = route.driver_id || '';
    document.getElementById('fAssistant').value = route.assistant_id || '';
    document.getElementById('fActive').value = route.is_active ? '1' : '0';
    document.getElementById('routeStatus').hidden = false;
    document.getElementById('submitBtn').textContent = 'Save changes';
    document.getElementById('cancelBtn').hidden = false;
    document.getElementById('routeForm').scrollIntoView({behavior:'smooth'});
}
function resetForm() {
    document.getElementById('formTitle').textContent = '➕ Add Route';
    document.getElementById('routeForm').action = '{{ route('transport.routes.store') }}';
    document.getElementById('formMethod').value = 'POST';
    document.getElementById('routeForm').reset();
    document.getElementById('routeStatus').hidden = true;
    document.getElementById('submitBtn').textContent = '+ Add Route';
    document.getElementById('cancelBtn').hidden = true;
}
</script>
@endpush
