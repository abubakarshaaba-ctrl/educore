@extends('layouts.app')
@section('title','Procurement')
@section('page-title','Procurement')
@push('styles')
<style>
.card{background:white;border:1px solid var(--border);border-radius:12px;overflow:hidden;margin-bottom:16px}
.ch{padding:13px 18px;border-bottom:1px solid var(--border);background:#F8FAFC;font-size:13px;font-weight:700;color:var(--midnight)}
.cb{padding:18px}
.procurement-heading{display:flex;justify-content:space-between;align-items:center;gap:12px;flex-wrap:wrap;margin-bottom:16px}
.procurement-heading h1{font-size:24px;margin:0;color:var(--midnight)}
.procurement-heading p{margin:4px 0 0;color:#475569}
.procurement-actions{display:flex;gap:8px;flex-wrap:wrap}
.procurement-actions a,.procurement summary{min-height:44px}
.procurement-actions a:not(.btn-p){color:var(--brand-navy);background:white;border:1px solid var(--border)}
.procurement .order-details summary{padding-block:4px}
@media(max-width:900px){
    .page-content .procurement .finance-responsive-table tbody tr{gap:8px 12px}
    .page-content .procurement .finance-responsive-table .no-order-actions{display:none}
}
.procurement summary{cursor:pointer;color:var(--brand-navy);padding-block:8px;font-weight:700}
.procurement details ul{padding-inline-start:18px;margin-block:4px 8px}
.procurement details li{margin-bottom:4px}
.procurement .order-details{min-width:0;overflow-wrap:anywhere}
.procurement .order-actions form{margin:6px 0}
.procurement .order-actions button{min-height:44px}
.procurement .fc{min-width:0;max-width:100%;box-sizing:border-box}
.procurement .mini{color:#475569}
.procurement .item-row input{margin:0}
.procurement .item-row button{min-height:44px}
.two{display:grid;grid-template-columns:minmax(0,1fr) minmax(0,2fr);gap:16px}
.two>*{min-width:0}
.fr{display:grid;grid-template-columns:1fr 1fr;gap:10px}
.fg{display:flex;flex-direction:column;gap:5px;margin-bottom:10px}
.fl{font-size:11px;font-weight:600;color:var(--slate);text-transform:uppercase;letter-spacing:.05em}
.fc{padding:8px 11px;font-size:13px;font-family:inherit;border:1px solid var(--border);border-radius:8px;background:#F8FAFC;outline:none;width:100%}
.fc:focus{border-color:var(--indigo);background:white}
.btn{display:inline-flex;align-items:center;gap:6px;padding:9px 16px;font-size:13px;font-weight:600;border-radius:8px;border:none;cursor:pointer;font-family:inherit}
.btn-p{background:var(--indigo);color:white}
.btn-g{background:#ECFDF5;color:#059669;border:1px solid #A7F3D0;padding:5px 10px;font-size:11px}
.btn-danger{background:#FEF2F2;color:#DC2626;border:1px solid #FECACA;padding:5px 10px;font-size:11px}
.item-row{display:grid;grid-template-columns:2fr 1fr 1fr auto;gap:8px;margin-bottom:8px}
table{width:100%;border-collapse:collapse;font-size:13px}
th{padding:9px 14px;background:#F8FAFC;border-bottom:1px solid var(--border);font-size:10px;font-weight:700;text-transform:uppercase;letter-spacing:.06em;color:#94A3B8;text-align:left}
td{padding:10px 14px;border-bottom:1px solid var(--border);vertical-align:top}
tr:last-child td{border:none}
.badge{display:inline-flex;font-size:10px;font-weight:700;padding:2px 8px;border-radius:20px;text-transform:capitalize}
.b-draft{background:#F1F5F9;color:#475569}.b-pending_approval{background:#FFFBEB;color:#D97706}
.b-approved{background:#EFF6FF;color:#2563EB}.b-received{background:#ECFDF5;color:#059669}.b-cancelled{background:#FEF2F2;color:#DC2626}
.mini{font-size:11px;color:#94A3B8}
@media(max-width:1000px){.two{grid-template-columns:1fr}}
@media(max-width:640px){
    .fr{grid-template-columns:1fr}
    .item-row{grid-template-columns:1fr 1fr}
    .item-row>*:first-child{grid-column:1/-1}
    .item-row button{width:100%;justify-content:center}
    .ch{align-items:flex-start;gap:8px;flex-wrap:wrap}
}
</style>
@endpush
@section('content')
<div class="procurement">
<div class="procurement-heading">
    <div><h1>Procurement</h1><p>Register suppliers and track purchase orders from approval to delivery.</p></div>
    <div class="procurement-actions">
        <a class="btn btn-p" href="#new-purchase-order">New purchase order</a>
        <a class="btn" href="#add-vendor">Add vendor</a>
    </div>
</div>

@if($errors->any())
    <div class="card cb" role="alert">
        <strong>Check the information below</strong>
        <ul>@foreach($errors->all() as $error)<li>{{ $error }}</li>@endforeach</ul>
    </div>
@endif

<div class="card" id="purchase-orders">
    <h2 class="ch">Purchase orders</h2>
    <div style="overflow-x:auto"><table class="finance-responsive-table" role="table">
        <thead role="rowgroup"><tr role="row">
            <th scope="col" role="columnheader">Order</th>
            <th scope="col" role="columnheader">Vendor</th>
            <th scope="col" role="columnheader" data-numeric>Total</th>
            <th scope="col" role="columnheader">Status</th>
            <th scope="col" role="columnheader">Actions</th>
        </tr></thead>
        <tbody role="rowgroup">
        @forelse($orders as $o)
        <tr role="row">
            <td role="cell" data-label="Order" class="order-details">
                <strong>{{ $o->po_number }}</strong>
                <details>
                    <summary>Order details</summary>
                    <div>Requested by {{ $o->requester?->name ?? '—' }}</div>
                    @if($o->expected_delivery_date)
                        <div>Expected {{ $o->expected_delivery_date->format('d M Y') }}</div>
                    @endif
                    <ul>
                        @foreach($o->items as $item)
                            <li>{{ $item->item_name }} × {{ $item->quantity }} at ₦{{ number_format($item->unit_price, 2) }}</li>
                        @endforeach
                    </ul>
                    @if($o->notes)<p>{{ $o->notes }}</p>@endif
                </details>
            </td>
            <td role="cell" data-label="Vendor">{{ $o->vendor?->name ?? '—' }}</td>
            <td role="cell" data-label="Total" data-numeric>₦{{ number_format($o->total_amount, 2) }}</td>
            <td role="cell" data-label="Status"><span class="badge b-{{ $o->status }}">{{ ucwords(str_replace('_', ' ', $o->status)) }}</span></td>
            @php($canChangeOrder = in_array($o->status, ['draft', 'pending_approval', 'approved'], true))
            <td role="cell" data-label="Action" @class(['no-order-actions' => !$canChangeOrder])>
                @if($canChangeOrder)
                <details class="order-actions"><summary>Actions</summary>
                @if($o->status === 'pending_approval')
                <form method="POST" action="{{ route('procurement.orders.approve', $o) }}">@csrf @method('PATCH')<button class="btn btn-g">Approve</button></form>
                @endif
                @if($o->status === 'approved')
                <form method="POST" action="{{ route('procurement.orders.received', $o) }}">@csrf @method('PATCH')<button class="btn btn-g">Mark Received</button></form>
                @endif
                <form method="POST" action="{{ route('procurement.orders.cancel', $o) }}" onsubmit="return confirm('Cancel this PO?')">@csrf @method('PATCH')<button class="btn btn-danger">Cancel</button></form>
                </details>
                @else
                    —
                @endif
            </td>
        </tr>
        @empty
        <tr role="row"><td role="cell" colspan="5" style="text-align:center;padding:30px;color:#94A3B8">No purchase orders yet.</td></tr>
        @endforelse
        </tbody>
    </table></div>
    @if($orders->hasPages())
        <div style="padding:14px">{{ $orders->links() }}</div>
    @endif
</div>

<div class="two">
    <div>
        <div class="card" id="add-vendor">
            <h2 class="ch">Add vendor</h2>
            <div class="cb">
                <form method="POST" action="{{ route('procurement.vendors.store') }}">
                    @csrf
                    <div class="fg"><label class="fl" for="procurement-name">Name *</label><input type="text" id="procurement-name" name="name" value="{{ old('name') }}" class="fc" required></div>
                    <div class="fg"><label class="fl" for="procurement-contact_person">Contact Person</label><input type="text" id="procurement-contact_person" name="contact_person" value="{{ old('contact_person') }}" class="fc"></div>
                    <div class="fg"><label class="fl" for="procurement-phone">Phone</label><input type="text" id="procurement-phone" name="phone" value="{{ old('phone') }}" class="fc"></div>
                    <div class="fg"><label class="fl" for="procurement-email">Email</label><input type="email" id="procurement-email" name="email" value="{{ old('email') }}" class="fc"></div>
                    <div class="fg"><label class="fl" for="procurement-category">Category</label><input type="text" id="procurement-category" name="category" value="{{ old('category') }}" class="fc" placeholder="e.g. Stationery, Furniture"></div>
                    <button type="submit" class="btn btn-p" style="width:100%;justify-content:center">Add Vendor</button>
                </form>
            </div>
        </div>
        <div class="card">
            <div class="ch">Vendors ({{ $vendors->count() }})</div>
            <div style="max-height:340px;overflow-y:auto">
            @forelse($vendors as $v)
                <div style="padding:10px 18px;border-bottom:1px solid var(--border)">
                    <div style="font-weight:600;font-size:13px">{{ $v->name }}</div>
                    <div class="mini">{{ $v->contact_person }} {{ $v->phone }}</div>
                </div>
            @empty
                <div style="padding:20px;text-align:center;color:#94A3B8;font-size:13px">No vendors yet.</div>
            @endforelse
            </div>
        </div>
    </div>

    <div>
        <div class="card" id="new-purchase-order">
            <h2 class="ch">New purchase order</h2>
            <div class="cb">
                <form method="POST" action="{{ route('procurement.orders.store') }}" id="poForm">
                    @csrf
                    <div class="fr">
                        <div class="fg"><label class="fl" for="procurement-vendor_id">Vendor *</label>
                            <select id="procurement-vendor_id" name="vendor_id" class="fc" required>
                                <option value="">Select vendor</option>
                                @foreach($vendors->where('is_active', true) as $v)<option value="{{ $v->id }}" @selected((string) old('vendor_id') === (string) $v->id)>{{ $v->name }}</option>@endforeach
                            </select>
                        </div>
                        <div class="fg"><label class="fl" for="procurement-expected_delivery_date">Expected Delivery</label><input type="date" id="procurement-expected_delivery_date" name="expected_delivery_date" value="{{ old('expected_delivery_date') }}" class="fc"></div>
                    </div>
                    <p class="fl">Items *</p>
                    <div id="items">
                        @foreach(array_values((array) old('items') ?: [['quantity' => 1]]) as $index => $line)
                            <div class="item-row">
                                <input type="text" name="items[{{ $index }}][item_name]" class="fc" aria-label="Item name" placeholder="Item name" value="{{ $line['item_name'] ?? '' }}" required>
                                <input type="number" name="items[{{ $index }}][quantity]" class="fc" aria-label="Quantity" placeholder="Qty" min="1" value="{{ $line['quantity'] ?? '' }}" required>
                                <input type="number" step="0.01" min="0" name="items[{{ $index }}][unit_price]" class="fc" aria-label="Unit price" placeholder="Unit price" value="{{ $line['unit_price'] ?? '' }}" required>
                                @if($index > 0)
                                    <button type="button" class="btn btn-danger" aria-label="Remove item" onclick="this.parentElement.remove()">Remove</button>
                                @endif
                            </div>
                        @endforeach
                    </div>
                    <button type="button" onclick="addItemRow()" class="btn" style="background:#F1F5F9;color:#475569;padding:6px 12px;font-size:12px;margin-bottom:12px">+ Add Item</button>
                    <div class="fg"><label class="fl" for="procurement-notes">Notes</label><textarea id="procurement-notes" name="notes" class="fc" rows="2">{{ old('notes') }}</textarea></div>
                    <button type="submit" class="btn btn-p">Create Purchase Order</button>
                </form>
            </div>
        </div>


    </div>
</div>

</div>

<script>
let itemIndex = document.querySelectorAll('#items .item-row').length;
function addItemRow() {
    const div = document.createElement('div');
    div.className = 'item-row';
    div.innerHTML = `
        <input type="text" name="items[${itemIndex}][item_name]" class="fc" aria-label="Item name" placeholder="Item name" required>
        <input type="number" name="items[${itemIndex}][quantity]" class="fc" aria-label="Quantity" placeholder="Qty" min="1" value="1" required>
        <input type="number" step="0.01" name="items[${itemIndex}][unit_price]" class="fc" min="0" aria-label="Unit price" placeholder="Unit price" required>
        <button type="button" class="btn btn-danger" aria-label="Remove item" onclick="this.parentElement.remove()">Remove</button>
    `;
    document.getElementById('items').appendChild(div);
    div.querySelector('input').focus();
    itemIndex++;
}
</script>
@endsection
