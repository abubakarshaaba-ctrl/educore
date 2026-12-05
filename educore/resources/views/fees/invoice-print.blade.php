<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Invoice {{ $invoice->invoice_number }}</title>
<style>
    @page { margin: 34pt 37pt; }
    * { box-sizing: border-box; }
    body { margin:0; color:#162b45; font:10pt/1.45 "DejaVu Sans",sans-serif; }
    .sheet { max-width:780px; margin:0 auto; }
    h1,h2,p { margin:0; }
    h1 { font-size:25pt; letter-spacing:1pt; }
    h2 { font-size:12pt; margin:20pt 0 7pt; }
    table { width:100%; border-collapse:collapse; }
    thead { display:table-header-group; }
    tr { page-break-inside:avoid; }
    .masthead { border-top:4pt solid #c4922b; border-bottom:1pt solid #d7e1ed; margin-bottom:15pt; }
    .masthead td { vertical-align:top; padding:14pt 0; }
    .school { font-size:16pt; font-weight:bold; }
    .muted { color:#485e76; }
    .right { text-align:right; }
    .status { color:#4d3a13; background:#fff3d8; padding:3pt 7pt; font-size:8pt; }
    .party td { width:50%; padding:9pt; vertical-align:top; background:#f2f6fa; border:1pt solid white; }
    .label { font-size:8pt; font-weight:bold; text-transform:uppercase; color:#485e76; }
    .lines th,.lines td { border-bottom:1pt solid #dce5ef; padding:7pt 8pt; vertical-align:top; }
    .lines th { background:#e8eef7; text-align:left; }
    .lines .money { text-align:right; white-space:nowrap; }
    .totals { width:53%; margin:12pt 0 0 auto; page-break-inside:avoid; }
    .totals td { padding:6pt 8pt; border-bottom:1pt solid #dce5ef; }
    .balance td { background:#102b4e; color:white; font-weight:bold; }
    footer { border-top:1pt solid #d7e1ed; padding-top:8pt; margin-top:22pt; font-size:8pt; color:#485e76; }
    .toolbar { margin-bottom:18px; text-align:right; }
    .toolbar a { color:#102b4e; font-weight:bold; }
    @media screen { body { padding:24px; } }
    @media print { .toolbar { display:none; } }
</style>
</head>
<body>
<main class="sheet">
    @unless($download)
        <div class="toolbar"><a href="{{ route('fees.invoices.print', ['invoice' => $invoice, 'format' => 'pdf']) }}">Download invoice (PDF)</a></div>
    @endunless
    <table class="masthead">
        <tr>
            <td>
                <p class="school">{{ $tenant?->name ?? 'School' }}</p>
                @if($tenant?->address)<p class="muted">{{ $tenant->address }}</p>@endif
                @if($tenant?->phone)<p class="muted">{{ $tenant->phone }}</p>@endif
                @if($tenant?->email)<p class="muted">{{ $tenant->email }}</p>@endif
            </td>
            <td class="right" style="width:40%">
                <h1>Invoice</h1>
                <p><strong>{{ $invoice->invoice_number }}</strong></p>
                <p style="margin-top:6pt"><span class="status">{{ str($invoice->status)->replace('_', ' ')->headline() }}</span></p>
            </td>
        </tr>
    </table>
    <table class="party">
        <tr>
            <td>
                <p class="label">Billed to</p>
                <p><strong>{{ $invoice->student?->full_name ?? 'Student' }}</strong></p>
                @if($invoice->student?->admission_number)<p>Admission no. {{ $invoice->student->admission_number }}</p>@endif
                <p>{{ $invoice->student?->currentClassArm?->classLevel?->name }} {{ $invoice->student?->currentClassArm?->name }}</p>
            </td>
            <td>
                <p class="label">Invoice details</p>
                <p>Issued {{ $invoice->created_at?->format('d M Y') ?? 'Not recorded' }}</p>
                <p>Due {{ $invoice->due_date?->format('d M Y') ?? 'Not specified' }}</p>
                @if($invoice->term)<p>{{ $invoice->term->name }} {{ $invoice->session?->name ?? $invoice->term->session?->name }}</p>@endif
            </td>
        </tr>
    </table>
    <h2>Fee items</h2>
    <table class="lines">
        <thead><tr><th scope="col">Description</th><th scope="col" class="money">Amount (NGN)</th></tr></thead>
        <tbody>
            @forelse($invoice->items as $item)
                <tr><td>{{ $item->description ?: $item->feeCategory?->name ?? 'Fee item' }}</td><td class="money">{{ number_format($item->amount, 2) }}</td></tr>
            @empty
                <tr><td colspan="2">No item breakdown is available for this invoice.</td></tr>
            @endforelse
        </tbody>
    </table>
    <table class="totals">
        @if((float) $invoice->discount_amount > 0)
            <tr><td>Discount applied</td><td class="right">{{ number_format($invoice->discount_amount, 2) }}</td></tr>
        @endif
        <tr><td>Total billed</td><td class="right">{{ number_format($invoice->total_amount, 2) }}</td></tr>
        <tr><td>Amount paid</td><td class="right">{{ number_format($invoice->amount_paid, 2) }}</td></tr>
        <tr class="balance"><td>Balance due (NGN)</td><td class="right">{{ number_format($invoice->balance, 2) }}</td></tr>
    </table>
    @if($invoice->transactions->isNotEmpty())
        <h2>Payments received</h2>
        <table class="lines">
            <thead><tr><th scope="col">Date</th><th scope="col">Reference</th><th scope="col">Method</th><th scope="col" class="money">Amount (NGN)</th></tr></thead>
            <tbody>
                @foreach($invoice->transactions as $transaction)
                    <tr><td>{{ $transaction->paid_at?->format('d M Y') }}</td><td>{{ $transaction->gateway_reference }}</td><td>{{ str($transaction->gateway)->replace('_', ' ')->headline() }}</td><td class="money">{{ number_format($transaction->amount_paid, 2) }}</td></tr>
                @endforeach
            </tbody>
        </table>
    @endif
    <footer>Generated by EduCore on {{ now()->format('d M Y') }}.</footer>
</main>
</body>
</html>
