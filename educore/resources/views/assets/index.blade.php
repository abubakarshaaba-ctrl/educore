@extends('layouts.app')
@section('title','Asset & Inventory')
@section('page-title','Asset & Inventory Management')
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
.btn-danger{background:#FEF2F2;color:#DC2626;border:1px solid #FECACA;padding:5px 10px;font-size:11px}
table{width:100%;border-collapse:collapse;font-size:13px}
th{padding:9px 14px;background:#F8FAFC;border-bottom:1px solid var(--border);font-size:10px;font-weight:700;text-transform:uppercase;letter-spacing:.06em;color:#94A3B8;text-align:left}
td{padding:10px 14px;border-bottom:1px solid var(--border)}
tr:last-child td{border:none}
.badge{display:inline-flex;font-size:10px;font-weight:700;padding:2px 8px;border-radius:20px;text-transform:capitalize}
.b-in_use{background:#ECFDF5;color:#059669}.b-in_storage{background:#F1F5F9;color:#475569}
.b-under_repair{background:#FFFBEB;color:#D97706}.b-disposed{background:#FEF2F2;color:#DC2626}
.asset-heading{display:flex;align-items:center;justify-content:space-between;gap:12px;flex-wrap:wrap;margin-bottom:16px}
.asset-heading h1{font-size:24px;margin:0}
.asset-heading p{margin:4px 0 0;color:#475569}
.asset-workspace h2{margin:0}
.asset-workspace .fc{min-width:0;max-width:100%;box-sizing:border-box}
.asset-workspace .btn,.asset-workspace summary{min-height:44px}
.asset-workspace summary{cursor:pointer;padding-block:8px;font-weight:700;color:var(--brand-navy)}
.asset-workspace .asset-subtitle,.asset-details{color:#475569}
.asset-actions form{margin-top:6px}
.asset-filters{display:grid;grid-template-columns:minmax(0,2fr) minmax(0,1fr) auto auto;gap:12px;align-items:end}
.asset-filters .fg{margin:0}
@media(max-width:600px){.asset-filters{grid-template-columns:minmax(0,1fr)}.asset-filters .btn{justify-content:center}}
@media(max-width:900px){.fr{grid-template-columns:1fr 1fr}}
@media(max-width:600px){.fr{grid-template-columns:1fr}}
</style>
@endpush
@section('asset-editor')
<div class="card" id="asset-form">
    <h2 class="ch">{{ $editing ? 'Edit asset' : 'Add asset' }}</h2>
    <div class="cb">
        <form method="POST" action="{{ $editing ? route('inventory.update', $editing) : route('inventory.store') }}">
            @csrf
            @if($editing) @method('PATCH') @endif
            <div class="fr">
                <div class="fg"><label class="fl" for="asset-name">Name *</label><input type="text" id="asset-name" name="name" value="{{ old('name', $editing?->name) }}" class="fc" required></div>
                <div class="fg"><label class="fl" for="asset-category">Category</label><input type="text" id="asset-category" name="category" value="{{ old('category', $editing?->category) }}" class="fc" placeholder="e.g. Furniture, IT Equipment"></div>
                <div class="fg"><label class="fl" for="asset-serial_number">Serial Number</label><input type="text" id="asset-serial_number" name="serial_number" value="{{ old('serial_number', $editing?->serial_number) }}" class="fc"></div>
                <div class="fg"><label class="fl" for="asset-location">Location</label><input type="text" id="asset-location" name="location" value="{{ old('location', $editing?->location) }}" class="fc" placeholder="e.g. Staff Room, Lab 2"></div>
                <div class="fg"><label class="fl" for="asset-assigned_to">Assigned To</label>
                    <select id="asset-assigned_to" name="assigned_to" class="fc">
                        <option value="">— Unassigned —</option>
                        @if($editing?->assigned_to && !$staff->contains('id', $editing->assigned_to))
                            <option value="{{ $editing->assigned_to }}" @selected((string) old('assigned_to', $editing->assigned_to) === (string) $editing->assigned_to)>{{ $editing->assignedTo?->name ?? 'Former assignee' }} (inactive)</option>
                        @endif
                        @foreach($staff as $s)<option value="{{ $s->id }}" @selected((string) old('assigned_to', $editing?->assigned_to) === (string) $s->id)>{{ $s->name }}</option>@endforeach
                    </select>
                </div>
                <div class="fg"><label class="fl" for="asset-purchase_date">Purchase Date</label><input type="date" id="asset-purchase_date" name="purchase_date" value="{{ old('purchase_date', $editing?->purchase_date?->format('Y-m-d')) }}" class="fc"></div>
                <div class="fg"><label class="fl" for="asset-purchase_cost">Purchase Cost</label><input type="number" min="0" step="0.01" id="asset-purchase_cost" name="purchase_cost" value="{{ old('purchase_cost', $editing?->purchase_cost) }}" class="fc"></div>
                <div class="fg"><label class="fl" for="asset-condition">Condition *</label>
                    <select id="asset-condition" name="condition" class="fc" required>
                        <option value="new" @selected(old('condition', $editing?->condition ?? 'good') === 'new')>New</option><option value="good" @selected(old('condition', $editing?->condition ?? 'good') === 'good')>Good</option>
                        <option value="fair" @selected(old('condition', $editing?->condition ?? 'good') === 'fair')>Fair</option><option value="poor" @selected(old('condition', $editing?->condition ?? 'good') === 'poor')>Poor</option><option value="damaged" @selected(old('condition', $editing?->condition ?? 'good') === 'damaged')>Damaged</option>
                    </select>
                </div>
                <div class="fg"><label class="fl" for="asset-status">Status *</label>
                    <select id="asset-status" name="status" class="fc" required>
                        <option value="in_use" @selected(old('status', $editing?->status ?? 'in_use') === 'in_use')>In Use</option><option value="in_storage" @selected(old('status', $editing?->status ?? 'in_use') === 'in_storage')>In Storage</option>
                        <option value="under_repair" @selected(old('status', $editing?->status ?? 'in_use') === 'under_repair')>Under Repair</option><option value="disposed" @selected(old('status', $editing?->status ?? 'in_use') === 'disposed')>Disposed</option>
                    </select>
                </div>
            </div>
            <div class="fg"><label class="fl" for="asset-notes">Notes</label><textarea id="asset-notes" name="notes" class="fc" rows="2">{{ old('notes', $editing?->notes) }}</textarea></div>
            <button type="submit" class="btn btn-p">{{ $editing ? 'Save changes' : 'Add asset' }}</button>
            @if($editing)<a class="btn" href="{{ route('inventory.index') }}">Cancel edit</a>@endif
        </form>
    </div>
</div>

@endsection

@section('content')
<div class="asset-workspace">
<header class="asset-heading">
    <div><h1>Asset &amp; Inventory</h1><p>Find equipment and track its location, condition, and assignment.</p></div>
    <a class="btn btn-p" href="{{ $editing ? route('inventory.index').'#asset-form' : '#asset-form' }}">Add asset</a>
</header>

@if($errors->any())
    <div class="card cb" role="alert">
        <strong>Review the asset information</strong>
        <ul>@foreach($errors->all() as $error)<li>{{ $error }}</li>@endforeach</ul>
    </div>
@endif


@if($editing)
    @yield('asset-editor')
@endif

<div class="card">
    <h2 class="ch">Asset register ({{ $assets->total() }})</h2>
    <form method="GET" action="{{ route('inventory.index') }}" class="asset-filters cb">
        <div class="fg"><label class="fl" for="asset-search">Search assets</label><input id="asset-search" class="fc" type="search" name="q" value="{{ $search }}" placeholder="Name, serial number, or location"></div>
        <div class="fg"><label class="fl" for="asset-filter-status">Status</label>
            <select id="asset-filter-status" class="fc" name="status">
                <option value="">All statuses</option>
                @foreach(['in_use' => 'In use', 'in_storage' => 'In storage', 'under_repair' => 'Under repair', 'disposed' => 'Disposed'] as $value => $label)
                    <option value="{{ $value }}" @selected($status === $value)>{{ $label }}</option>
                @endforeach
            </select>
        </div>
        <button class="btn btn-p" type="submit">Filter</button>
        @if($search !== '' || $status !== '')<a class="btn" href="{{ route('inventory.index') }}">Clear filters</a>@endif
    </form>
    <div style="overflow-x:auto"><table class="finance-responsive-table" role="table">
        <thead role="rowgroup"><tr role="row">
            @foreach(['Asset', 'Category', 'Location', 'Assigned to', 'Condition', 'Status', 'Actions'] as $heading)
                <th scope="col" role="columnheader">{{ $heading }}</th>
            @endforeach
        </tr></thead>
        <tbody role="rowgroup">
        @forelse($assets as $a)
        <tr role="row">
            <td role="cell" data-label="Asset">
                <div style="font-weight:600">{{ $a->name }}</div>
                @if($a->serial_number)<div class="asset-subtitle">S/N {{ $a->serial_number }}</div>@endif
                @if($a->purchase_date || $a->purchase_cost !== null || $a->notes)
                    <details class="asset-details"><summary>Asset details</summary>
                        @if($a->purchase_date)<div>Purchased {{ $a->purchase_date->format('d M Y') }}</div>@endif
                        @if($a->purchase_cost !== null)<div>Cost ₦{{ number_format($a->purchase_cost, 2) }}</div>@endif
                        @if($a->notes)<div>{{ $a->notes }}</div>@endif
                    </details>
                @endif
            </td>
            <td role="cell" data-label="Category">{{ $a->category ?? '—' }}</td>
            <td role="cell" data-label="Location">{{ $a->location ?? '—' }}</td>
            <td role="cell" data-label="Assigned to">{{ optional($a->assignedTo)->name ?? '—' }}</td>
            <td role="cell" data-label="Condition">{{ ucfirst($a->condition) }}</td>
            <td role="cell" data-label="Status"><span class="badge b-{{ $a->status }}">{{ ucwords(str_replace('_',' ',$a->status)) }}</span></td>
            <td role="cell" data-label="Action">
                <details class="asset-actions">
                    <summary>Actions</summary>
                    <a class="btn" href="{{ route('inventory.index', ['edit' => $a->id, 'q' => $search, 'status' => $status]).'#asset-form' }}">Edit asset</a>
                    <form method="POST" action="{{ route('inventory.destroy', $a) }}" onsubmit="return confirm('Remove this asset?')">
                    @csrf @method('DELETE')
                    <button class="btn btn-danger">Remove</button>
                    </form>
                </details>
            </td>
        </tr>
        @empty
        <tr role="row"><td role="cell" colspan="7" style="text-align:center;padding:30px;color:#94A3B8">{{ $search !== '' || $status !== '' ? 'No assets match your filters.' : 'No assets recorded yet.' }}</td></tr>
        @endforelse
        </tbody>
    </table></div>
    @if($assets->hasPages())<div class="cb">{{ $assets->links() }}</div>@endif
</div>
@unless($editing)
    @yield('asset-editor')
@endunless
</div>
@endsection
