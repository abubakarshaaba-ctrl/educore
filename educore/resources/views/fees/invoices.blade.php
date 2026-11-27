@extends('layouts.app')
@section('title', 'Invoices')
@section('page-title', 'Invoices')

@push('styles')
<style>
    .invoice-toolbar{display:flex;gap:8px;flex-wrap:wrap;margin-bottom:20px;max-width:100%;overflow-x:auto;-webkit-overflow-scrolling:touch}
    .invoice-summary{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:14px;margin-bottom:20px}
    .invoice-kpi{background:#fff;border:1px solid var(--border);border-radius:12px;padding:16px;min-width:0}
    .invoice-kpi-label{font-size:11px;font-weight:700;color:var(--slate);text-transform:uppercase;letter-spacing:.05em;margin-bottom:6px}
    .invoice-kpi-value{font-size:22px;font-weight:800;color:var(--midnight);letter-spacing:-.02em;overflow-wrap:anywhere}
    .invoice-kpi-value.success{color:var(--emerald)}
    .invoice-kpi-value.danger{color:var(--crimson)}
    .invoice-kpi-sub{font-size:12px;color:var(--slate-light);margin-top:3px}
    .invoice-filters{display:grid;grid-template-columns:minmax(220px,1.5fr) minmax(160px,.8fr) minmax(150px,.7fr) auto auto;gap:12px;align-items:end}
    .invoice-filter{display:flex;flex-direction:column;gap:6px;min-width:0}
    .invoice-filter.search{min-width:0}
    .invoice-filter input,.invoice-filter select{width:100%;min-width:0}
    .invoice-progress{width:88px;height:7px;background:#E2E8F0;border-radius:999px;overflow:hidden}
    .invoice-progress>span{display:block;height:100%;border-radius:999px;background:var(--emerald)}
    .invoice-number{font-family:ui-monospace,SFMono-Regular,Menlo,Monaco,Consolas,monospace;font-size:12px}
    .invoice-student small{display:block;color:var(--slate-light);margin-top:2px}
    .invoice-money-paid{color:var(--emerald);font-weight:700}
    .invoice-money-balance{color:var(--crimson);font-weight:700}
    .invoice-table-wrap{width:100%;max-width:100%;overflow-x:auto;-webkit-overflow-scrolling:touch;overscroll-behavior-inline:contain}
    @media(max-width:1100px){.invoice-summary{grid-template-columns:repeat(2,minmax(0,1fr))}.invoice-filters{grid-template-columns:1fr 1fr 1fr}.invoice-filters .btn{justify-content:center}}
    @media(max-width:640px){.invoice-toolbar{flex-wrap:nowrap;padding-bottom:2px}.invoice-toolbar .page-tab{flex:0 0 auto}.invoice-summary{grid-template-columns:repeat(2,minmax(0,1fr))!important;gap:8px;margin-bottom:14px}.invoice-kpi{padding:10px 11px;border-radius:10px}.invoice-kpi-label{font-size:8.5px;line-height:1.25;margin-bottom:4px}.invoice-kpi-value{font-size:17px}.invoice-kpi-sub{font-size:9px}.invoice-filters{grid-template-columns:1fr;gap:9px}.invoice-filters .btn{width:100%;min-height:40px;justify-content:center}.invoice-progress{width:72px}.invoice-table-wrap table,.tbl table{min-width:760px!important}.invoice-table-wrap th,.invoice-table-wrap td,.tbl th,.tbl td{font-size:10.5px;padding:8px 10px}}
    @media(max-width:360px){.invoice-kpi{padding:9px}.invoice-kpi-label{font-size:8px}.invoice-kpi-value{font-size:16px}.invoice-kpi-sub{font-size:8.5px}}
    .invoice-summary-label{margin:0 0 8px;color:var(--midnight)}
    .ch .invoice-result-count{font-size:12px;color:#dbe5f4;margin:4px 0 0}
    .invoice-pagination{border-top:1px solid var(--border);padding:14px}
    .invoice-mobile-label{display:none}
    @media screen and (min-width:641px){
        .invoice-table-wrap .invoice-amount{text-align:end;font-variant-numeric:tabular-nums}
    }
    @media screen and (max-width:640px){
        .invoice-filters{grid-template-columns:repeat(2,minmax(0,1fr))}
        .invoice-filter.search,.invoice-filters:not(:has(> a))>button{grid-column:1/-1}
        .invoice-table-wrap table{display:block;min-width:0!important}
        .invoice-table-wrap thead{position:absolute;width:1px;height:1px;overflow:hidden;clip-path:inset(50%)}
        .invoice-table-wrap tbody{display:block}
        .invoice-table-wrap tbody tr{
            display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:8px 12px;
            padding:12px;border-bottom:1px solid var(--border);
        }
        .invoice-table-wrap tbody td{display:block;padding:0;border:0;white-space:normal;min-width:0;overflow-wrap:anywhere}
        .invoice-table-wrap .invoice-student,.invoice-table-wrap .invoice-number,.invoice-table-wrap .invoice-open{grid-column:1/-1}
        .invoice-table-wrap .invoice-student{grid-row:1}
        .invoice-table-wrap .invoice-number{grid-row:2}
        .invoice-table-wrap .invoice-student strong{font-size:14px}
        .invoice-table-wrap .invoice-progress{width:100%}
        .invoice-mobile-label{display:block;color:var(--slate);font-size:11px;margin-bottom:2px}
        .invoice-open .btn{width:100%;min-height:44px;justify-content:center}
    }
</style>
@endpush

@section('content')
<div class="page-tabs invoice-toolbar" role="navigation" aria-label="Fee management sections">
    <a href="{{ route('fees.subaccounts') }}" class="page-tab">Bank Accounts</a>
    <a href="{{ route('fees.categories') }}" class="page-tab">Fee Categories</a>
    <a href="{{ route('fees.structures') }}" class="page-tab">Fee Structures</a>
    <a href="{{ route('fees.invoices') }}" class="page-tab active" aria-current="page">Invoices</a>
    <a href="{{ route('fees.generate.index') }}" class="page-tab">Generate invoices</a>
    <a href="{{ route('fees.debtors') }}" class="page-tab">Fee Debtors</a>
    <a href="{{ route('fees.plans.index') }}" class="page-tab">Payment plans</a>
    <a href="{{ route('fees.reminders.index') }}" class="page-tab">Fee reminders</a>
    <a href="{{ route('fees.gateway.settings') }}" class="page-tab">Online payments</a>
</div>

@if(session('success'))
    <div class="alert alert-success" role="status">{{ session('success') }}</div>
@endif

<div class="card" style="margin-bottom:16px">
    <div class="cb">
        <form method="GET" class="invoice-filters" aria-label="Filter invoices">
            <div class="invoice-filter search">
                <label class="form-label" for="invoice-search">Search</label>
                <input id="invoice-search" type="search" name="search" class="form-control" placeholder="Name, admission no. or invoice no." value="{{ request('search') }}">
            </div>
            <div class="invoice-filter">
                <label class="form-label" for="invoice-term">Term</label>
                <select id="invoice-term" name="term_id" class="form-control">
                    <option value="">All terms</option>
                    @foreach($terms as $term)
                        <option value="{{ $term->id }}" {{ request('term_id') == $term->id ? 'selected' : '' }}>
                            {{ $term->name }} — {{ $term->session->name ?? '' }}
                        </option>
                    @endforeach
                </select>
            </div>
            <div class="invoice-filter">
                <label class="form-label" for="invoice-status">Status</label>
                <select id="invoice-status" name="status" class="form-control">
                    <option value="">All statuses</option>
                    <option value="unpaid" {{ request('status') === 'unpaid' ? 'selected' : '' }}>Unpaid</option>
                    <option value="partially_paid" {{ request('status') === 'partially_paid' ? 'selected' : '' }}>Partial</option>
                    <option value="paid" {{ request('status') === 'paid' ? 'selected' : '' }}>Paid</option>
                </select>
            </div>
            <button type="submit" class="btn btn-primary">Filter</button>
            @if(request()->anyFilled(['search','term_id','status']))
                <a href="{{ route('fees.invoices') }}" class="btn btn-ghost">Clear</a>
            @endif
        </form>
    </div>
</div>

<h2 class="invoice-summary-label">School billing totals</h2>
<div class="invoice-summary" aria-label="Invoice summary">
    <div class="invoice-kpi">
        <div class="invoice-kpi-label">Total billed</div>
        <div class="invoice-kpi-value">&#8358;{{ number_format($summary['total']) }}</div>
        <div class="invoice-kpi-sub">All invoices</div>
    </div>
    <div class="invoice-kpi">
        <div class="invoice-kpi-label">Collected</div>
        <div class="invoice-kpi-value success">&#8358;{{ number_format($summary['collected']) }}</div>
        <div class="invoice-kpi-sub">{{ $summary['paid'] }} paid invoices</div>
    </div>
    <div class="invoice-kpi">
        <div class="invoice-kpi-label">Outstanding</div>
        <div class="invoice-kpi-value danger">&#8358;{{ number_format($summary['total'] - $summary['collected']) }}</div>
        <div class="invoice-kpi-sub">{{ $summary['unpaid'] }} unpaid</div>
    </div>
    <div class="invoice-kpi">
        <div class="invoice-kpi-label">Collection rate</div>
        <div class="invoice-kpi-value">{{ $summary['total'] > 0 ? round(($summary['collected'] / $summary['total']) * 100) : 0 }}%</div>
        <div class="invoice-kpi-sub">Of total billed</div>
    </div>
</div>

<div class="card">
    <div class="ch">
        <div>
            <strong>Invoice register</strong>
            <div class="invoice-result-count">{{ $invoices->total() ? $invoices->firstItem().'–'.$invoices->lastItem().' of '.number_format($invoices->total()).' invoices' : '0 invoices' }}</div>
        </div>
    </div>

    @if($invoices->count())
        <div class="responsive-table invoice-table-wrap">
            <table role="table" aria-label="Invoice register">
                <thead role="rowgroup">
                    <tr role="row">
                        <th scope="col" role="columnheader">Invoice no.</th>
                        <th scope="col" role="columnheader">Student</th>
                        <th scope="col" role="columnheader" class="invoice-amount">Total</th>
                        <th scope="col" role="columnheader" class="invoice-amount">Paid</th>
                        <th scope="col" role="columnheader" class="invoice-amount">Balance</th>
                        <th scope="col" role="columnheader">Progress</th>
                        <th scope="col" role="columnheader">Status</th>
                        <th scope="col" role="columnheader"><span class="sr-only">Actions</span></th>
                    </tr>
                </thead>
                <tbody role="rowgroup">
                    @foreach($invoices as $invoice)
                        @php $pct = $invoice->total_amount > 0 ? ($invoice->amount_paid / $invoice->total_amount) * 100 : 0; @endphp
                        <tr role="row">
                            <td role="cell" class="invoice-number">{{ $invoice->invoice_number }}</td>
                            <td role="cell" class="invoice-student">
                                <strong>{{ optional($invoice->student)->full_name }}</strong>
                                <small>{{ optional($invoice->term)->name }}</small>
                            </td>
                            <td role="cell" class="invoice-amount"><span class="invoice-mobile-label" aria-hidden="true">Total</span>&#8358;{{ number_format($invoice->total_amount) }}</td>
                            <td role="cell" class="invoice-money-paid invoice-amount"><span class="invoice-mobile-label" aria-hidden="true">Paid</span>&#8358;{{ number_format($invoice->amount_paid) }}</td>
                            <td role="cell" class="invoice-money-balance invoice-amount"><span class="invoice-mobile-label" aria-hidden="true">Balance</span>&#8358;{{ number_format($invoice->balance) }}</td>
                            <td role="cell">
                                <span class="invoice-mobile-label" aria-hidden="true">Payment progress</span>
                                <div class="invoice-progress" role="progressbar" aria-label="Payment progress" aria-valuemin="0" aria-valuemax="100" aria-valuenow="{{ min(round($pct),100) }}">
                                    <span style="width:{{ min($pct,100) }}%"></span>
                                </div>
                            </td>
                            <td role="cell">
                                @if($invoice->status === 'paid')
                                    <span class="badge badge-success">Paid</span>
                                @elseif($invoice->status === 'partially_paid')
                                    <span class="badge badge-warning">Partial</span>
                                @else
                                    <span class="badge badge-error">Unpaid</span>
                                @endif
                            </td>
                            <td role="cell" class="invoice-open"><a href="{{ route('fees.invoices.show', $invoice) }}" class="btn btn-ghost" aria-label="Open invoice {{ $invoice->invoice_number }}">Open invoice</a></td>
                        </tr>
                    @endforeach
                </tbody>
            </table>
        </div>
        @if($invoices->hasPages())
            <div class="invoice-pagination">{{ $invoices->links() }}</div>
        @endif
    @else
        <div class="empty-state">
            <h3>No invoices found</h3>
            <p>{{ request()->anyFilled(['search','term_id','status']) ? 'Try adjusting your filters.' : 'Open the invoice generator to begin billing students.' }}</p>
            @if(request()->anyFilled(['search','term_id','status']))
                <a href="{{ route('fees.invoices') }}" class="btn btn-ghost">Clear filters</a>
            @endif
        </div>
    @endif
</div>
@endsection
