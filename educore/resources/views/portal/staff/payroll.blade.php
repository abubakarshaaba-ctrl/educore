@extends('layouts.app')
@section('title','Payroll & Payslips')
@section('page-title','Payroll & Payslips')

@push('styles')
<style>
.pr-kpis{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:14px;margin-bottom:20px}
.pr-kpi{background:white;border:1px solid var(--border);border-radius:12px;padding:16px;min-width:0}
.pr-kpi-val{font-size:22px;font-weight:800;letter-spacing:-.02em;overflow-wrap:anywhere}
.pr-kpi-label{font-size:11px;font-weight:700;text-transform:uppercase;letter-spacing:.05em;color:var(--slate-light,#7A7F87);margin-top:4px;overflow-wrap:anywhere}

.pr-card{background:white;border:1px solid var(--border);border-radius:12px;overflow:hidden;min-width:0}
.pr-card-head{padding:13px 18px;border-bottom:1px solid var(--border);background:#F8FAFC;font-size:13px;font-weight:700;color:var(--midnight)}
.pr-table-wrap{width:100%;max-width:100%;overflow-x:auto;-webkit-overflow-scrolling:touch;overscroll-behavior-inline:contain}
.pr-table{width:100%;min-width:760px;border-collapse:collapse;font-size:13px}
.pr-table th{font-size:11px;font-weight:700;text-transform:uppercase;letter-spacing:.05em;color:var(--slate-light,#7A7F87);padding:11px 16px;text-align:left;background:#F8FAFC;border-bottom:1px solid var(--border);white-space:nowrap}
.pr-table td{padding:12px 16px;border-bottom:1px solid var(--border);vertical-align:middle}
.pr-table tr:last-child td{border-bottom:none}
.pr-table tr:hover td{background:#FAFBFC}
.pr-badge{font-size:10px;font-weight:700;padding:2px 8px;border-radius:20px;text-transform:capitalize}
.pr-badge-paid{background:#ECFDF5;color:#059669}
.pr-badge-pending{background:#FFFBEB;color:#D97706}
.pr-empty{padding:48px;text-align:center;color:var(--slate-light,#7A7F87);font-size:13px}
.pr-print-btn{display:inline-flex;align-items:center;gap:5px;padding:6px 13px;background:#071E45;color:white;border-radius:7px;font-size:11px;font-weight:700;text-decoration:none;white-space:nowrap}
.pr-pagination{padding:14px;overflow-x:auto;-webkit-overflow-scrolling:touch}

@media(max-width:1000px){.pr-kpis{grid-template-columns:repeat(2,minmax(0,1fr))}}
@media(max-width:600px){
    .pr-kpis{grid-template-columns:repeat(2,minmax(0,1fr));gap:10px}
    .pr-kpi-val{font-size:18px}
    .pr-print-btn{min-height:44px}
    .page-content .pr-table td[data-label="Action"]{grid-column:1/-1}
    .pr-kpi{padding:14px}
    .pr-table{min-width:700px;font-size:12px}
    .pr-table th,.pr-table td{padding:9px 11px}
    .pr-empty{padding:36px 16px}
    .pr-pagination{padding:10px 12px}
}
</style>
@endpush

@section('content')

<h2 style="font-size:17px;font-weight:800;color:var(--midnight);margin-bottom:16px;overflow-wrap:anywhere">My Payroll & Payslips</h2>

@if($totals && $totals->count > 0)
<div class="pr-kpis">
    <div class="pr-kpi"><div class="pr-kpi-val" style="color:#2563EB">{{ $totals->count }}</div><div class="pr-kpi-label">Payslips</div></div>
    <div class="pr-kpi"><div class="pr-kpi-val" style="color:#059669">₦{{ number_format($totals->total_gross ?? 0, 2) }}</div><div class="pr-kpi-label">Total Gross Earned</div></div>
    <div class="pr-kpi"><div class="pr-kpi-val" style="color:#DC2626">₦{{ number_format($totals->total_deductions ?? 0, 2) }}</div><div class="pr-kpi-label">Total Deductions</div></div>
    <div class="pr-kpi"><div class="pr-kpi-val" style="color:#059669">₦{{ number_format($totals->total_net ?? 0, 2) }}</div><div class="pr-kpi-label">Total Net Pay</div></div>
</div>
@endif

<div class="pr-card">
    <div class="pr-card-head" style="display:flex;align-items:center;justify-content:space-between;gap:8px;flex-wrap:wrap">
        <span>Pay history</span>
        @if($totals->count)
            <a href="{{ route('staff.portal.payroll', ['format' => 'csv']) }}" class="pr-print-btn">Download history CSV</a>
        @endif
    </div>
    <div class="pr-table-wrap"><table class="pr-table finance-responsive-table" role="table">
        <thead role="rowgroup">
            <tr role="row">
                <th scope="col" role="columnheader">Period</th><th scope="col" role="columnheader">Dates</th><th scope="col" role="columnheader" data-numeric>Gross Pay</th><th scope="col" role="columnheader" data-numeric>Deductions</th><th scope="col" role="columnheader" data-numeric>Net Pay</th><th scope="col" role="columnheader">Status</th><th scope="col" role="columnheader">Action</th>
            </tr>
        </thead>
        <tbody role="rowgroup">
        @forelse($items as $item)
        <tr role="row">
            <td role="cell" data-label="Period"><div style="font-weight:700;color:var(--midnight)">{{ optional($item->period)->title ?? '—' }}</div></td>
            <td role="cell" data-label="Dates" style="font-size:12px;color:var(--slate-light,#7A7F87)">
                @if($item->period?->period_start)
                    {{ \Carbon\Carbon::parse($item->period->period_start)->format('d M Y') }}
                    – {{ \Carbon\Carbon::parse($item->period->period_end)->format('d M Y') }}
                @else
                    —
                @endif
            </td>
            <td role="cell" data-label="Gross Pay" data-numeric style="font-weight:600">₦{{ number_format($item->gross_pay ?? 0, 2) }}</td>
            <td role="cell" data-label="Deductions" data-numeric style="color:#DC2626">₦{{ number_format($item->total_deductions ?? 0, 2) }}</td>
            <td role="cell" data-label="Net Pay" data-numeric style="font-weight:800;color:#059669">₦{{ number_format($item->net_pay ?? 0, 2) }}</td>
            <td role="cell" data-label="Status">
                <span class="pr-badge {{ $item->payment_status === 'paid' ? 'pr-badge-paid' : 'pr-badge-pending' }}">
                    {{ ucfirst($item->payment_status ?? 'pending') }}
                </span>
            </td>
            <td role="cell" data-label="Action">
                @if($item->period)
                    <details>
                        <summary>Actions</summary>
                        <a href="{{ route('staff.portal.payslip.print', $item->period) }}" target="_blank" rel="noopener" class="pr-print-btn">View payslip</a>
                        <a href="{{ route('staff.portal.payslip.print', ['period' => $item->period, 'format' => 'pdf']) }}" class="pr-print-btn">Download PDF</a>
                    </details>
                @else
                    —
                @endif
            </td>
        </tr>
        @empty
        <tr role="row"><td role="cell" colspan="7" class="pr-empty">No payslips available yet. Contact payroll administration.</td></tr>
        @endforelse
        </tbody>
    </table></div>
    @if($items->hasPages())
        <div class="pr-pagination">{{ $items->links() }}</div>
    @endif
</div>
@endsection
