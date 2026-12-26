@extends('layouts.app')
@section('title','Visitor Log')
@section('page-title','Visitor / Gate Pass Log')
@push('styles')
<style>
.card{background:white;border:1px solid var(--border);border-radius:12px;overflow:hidden;margin-bottom:16px}
.ch{padding:13px 18px;border-bottom:1px solid var(--border);background:#F8FAFC;font-size:13px;font-weight:700;color:var(--midnight)}
.cb{padding:18px}
.fr{display:grid;grid-template-columns:repeat(4,1fr);gap:12px}
.fg{display:flex;flex-direction:column;gap:5px;margin-bottom:12px}
.fl{font-size:11px;font-weight:600;color:var(--slate);text-transform:uppercase;letter-spacing:.05em}
.fc{padding:9px 12px;font-size:13px;font-family:inherit;border:1px solid var(--border);border-radius:8px;background:#F8FAFC;outline:none;width:100%}
.fc:focus{border-color:var(--indigo);background:white}
.btn{display:inline-flex;align-items:center;gap:6px;padding:9px 18px;font-size:13px;font-weight:600;border-radius:8px;border:none;cursor:pointer;font-family:inherit}
.btn-p{background:var(--indigo);color:white}
.btn-g{background:#ECFDF5;color:#059669;border:1px solid #A7F3D0;padding:5px 10px;font-size:11px}
table{width:100%;border-collapse:collapse;font-size:13px}
th{padding:9px 14px;background:#F8FAFC;border-bottom:1px solid var(--border);font-size:10px;font-weight:700;text-transform:uppercase;letter-spacing:.06em;color:#94A3B8;text-align:left}
td{padding:10px 14px;border-bottom:1px solid var(--border)}
tr:last-child td{border:none}
.badge{display:inline-flex;font-size:10px;font-weight:700;padding:2px 8px;border-radius:20px}
.b-in{background:#ECFDF5;color:#059669}.b-out{background:#F1F5F9;color:#475569}
@media(max-width:900px){.fr{grid-template-columns:1fr 1fr}}
@media(max-width:600px){.fr{grid-template-columns:1fr}}
.visitor-heading{display:flex;align-items:center;justify-content:space-between;gap:12px;flex-wrap:wrap;margin-bottom:12px}
.visitor-heading h1,.visitor-workspace h2{margin:0}
.visitor-heading p{margin:4px 0 0;color:#475569}
.visitor-count{display:inline-flex;align-items:center;gap:8px;padding:10px 14px;margin-bottom:14px;border-radius:8px;background:#ecfdf5;color:#065f46;font-weight:700}
.visitor-count strong{font-size:20px}
.visitor-workspace .fc{min-width:0;max-width:100%;box-sizing:border-box}
.visitor-workspace .btn{min-height:44px}
.visitor-secondary{border:1px solid var(--border)}
.visitor-meta{font-size:12px;color:#475569}
.visitor-filters{display:grid;grid-template-columns:minmax(0,2fr) minmax(0,1fr) auto auto;gap:12px;align-items:end}
.visitor-filters .fg{margin:0}
@media(max-width:900px){.page-content .visitor-workspace .finance-responsive-table .visitor-no-action{display:none}}
@media(max-width:600px){.visitor-filters{grid-template-columns:minmax(0,1fr)}.visitor-filters .btn{justify-content:center}}
</style>
@endpush
@section('content')
<div class="visitor-workspace">
<header class="visitor-heading">
    <div><h1>Visitor log</h1><p>Track arrivals, gate passes, and departures.</p></div>
    <a class="btn btn-p" href="#visitor-checkin">Check in visitor</a>
</header>
<a class="visitor-count" href="{{ route('visitors.index', ['status' => 'in']) }}"><strong>{{ $checkedIn }}</strong> currently on premises</a>
@if($errors->any())
    <div class="card cb" role="alert"><strong>Review the visitor details</strong>
        <ul>@foreach($errors->all() as $error)<li>{{ $error }}</li>@endforeach</ul>
    </div>
@endif

<div class="card">
    <h2 class="ch">Visit register ({{ $visitors->total() }})</h2>
    <form class="visitor-filters cb" method="GET" action="{{ route('visitors.index') }}">
        <div class="fg"><label class="fl" for="visitor-search">Search visits</label><input class="fc" id="visitor-search" name="q" type="search" value="{{ $search }}" placeholder="Visitor, host, or badge number"></div>
        <div class="fg"><label class="fl" for="visitor-status">Status</label><select class="fc" id="visitor-status" name="status">
            <option value="">All visits</option>
            <option value="in" @selected($status === 'in')>On premises</option>
            <option value="out" @selected($status === 'out')>Checked out</option>
        </select></div>
        <button class="btn btn-p" type="submit">Filter</button>
        @if($search !== '' || $status !== '')<a class="btn visitor-secondary" href="{{ route('visitors.index') }}">Clear filters</a>@endif
    </form>
    <div style="overflow-x:auto"><table class="finance-responsive-table" role="table">
        <thead role="rowgroup"><tr role="row">
            @foreach(['Visitor', 'Purpose', 'Host', 'Arrival', 'Departure', 'Status', 'Action'] as $heading)
                <th scope="col" role="columnheader">{{ $heading }}</th>
            @endforeach
        </tr></thead>
        <tbody role="rowgroup">
        @forelse($visitors as $v)
        <tr role="row">
            <td role="cell" data-label="Visitor">
                <div style="font-weight:600">{{ $v->visitor_name }}</div>
                @if($v->phone)<div class="visitor-meta">{{ $v->phone }}</div>@endif
                @if($v->badge_number)<div class="visitor-meta">Badge {{ $v->badge_number }}</div>@endif
            </td>
            <td role="cell" data-label="Purpose">{{ $v->purpose ?? '—' }}</td>
            <td role="cell" data-label="Host">{{ $v->host_name ?? '—' }}</td>
            <td role="cell" data-label="Arrival">{{ $v->check_in_at?->format('d M Y, h:ia') }}</td>
            <td role="cell" data-label="Departure">{{ $v->check_out_at?->format('d M Y, h:ia') ?? '—' }}</td>
            <td role="cell" data-label="Status"><span class="badge {{ $v->isCheckedIn() ? 'b-in' : 'b-out' }}">{{ $v->isCheckedIn() ? 'On Premises' : 'Checked Out' }}</span></td>
            <td role="cell" data-label="Action" @class(['visitor-no-action' => !$v->isCheckedIn()])>
                @if($v->isCheckedIn())
                <form method="POST" action="{{ route('visitors.checkout', $v) }}">@csrf @method('PATCH')
                    <button class="btn btn-g">Check out</button>
                </form>
                @else
                    —
                @endif
            </td>
        </tr>
        @empty
        <tr role="row"><td role="cell" colspan="7" style="text-align:center;padding:30px;color:#94A3B8">{{ $search !== '' || $status !== '' ? 'No visits match your filters.' : 'No visitors logged yet.' }}</td></tr>
        @endforelse
        </tbody>
    </table></div>
    @if($visitors->hasPages())<div class="cb">{{ $visitors->links() }}</div>@endif
</div>
<div class="card" id="visitor-checkin">
    <h2 class="ch">Check in visitor</h2>
    <div class="cb">
        <form method="POST" action="{{ route('visitors.store') }}">
            @csrf
            <div class="fr">
                <div class="fg"><label class="fl" for="visitor-visitor_name">Visitor Name *</label><input type="text" id="visitor-visitor_name" name="visitor_name" maxlength="150" value="{{ old('visitor_name') }}" class="fc" required></div>
                <div class="fg"><label class="fl" for="visitor-phone">Phone</label><input type="tel" id="visitor-phone" name="phone" maxlength="30" value="{{ old('phone') }}" class="fc"></div>
                <div class="fg"><label class="fl" for="visitor-purpose">Purpose of Visit</label><input type="text" id="visitor-purpose" name="purpose" maxlength="200" value="{{ old('purpose') }}" class="fc"></div>
                <div class="fg"><label class="fl" for="visitor-host_name">Person to See</label><input type="text" id="visitor-host_name" name="host_name" maxlength="150" value="{{ old('host_name') }}" class="fc"></div>
                <div class="fg"><label class="fl" for="visitor-badge_number">Badge Number</label><input type="text" id="visitor-badge_number" name="badge_number" maxlength="40" value="{{ old('badge_number') }}" class="fc"></div>
            </div>
            <button type="submit" class="btn btn-p">Check in</button>
        </form>
    </div>
</div>

</div>
@endsection
