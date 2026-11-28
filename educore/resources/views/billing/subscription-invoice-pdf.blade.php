<!doctype html>
<html lang="en">
<head>
    <meta charset="utf-8">
    <title>Subscription invoice {{ $invoice->invoice_number }}</title>
    <style>
        @page { margin: 44px; }
        body { font: 12px/1.5 "DejaVu Sans", sans-serif; color: #142a47; }
        h1 { font-size: 28px; margin: 0; }
        p { margin: 3px 0 0; }
        .brand { color: #92600b; font-size: 16px; font-weight: bold; }
        .header { border-bottom: 3px solid #d79a21; padding-bottom: 18px; }
        .meta { margin: 24px 0; }
        table { border-collapse: collapse; width: 100%; }
        th, td { padding: 12px 10px; border-bottom: 1px solid #dce4ed; text-align: left; vertical-align: top; }
        thead th { background: #edf3fb; }
        .amount { text-align: right; white-space: nowrap; }
        .total { font-size: 16px; font-weight: bold; }
        .note { margin-top: 18px; color: #4b5e76; }
    </style>
</head>
<body>
    <div class="header">
        <div class="brand">EduCore</div>
        <h1>Subscription invoice</h1>
        <p>{{ $invoice->invoice_number }}</p>
    </div>
    <div class="meta">
        <p><strong>Billed to:</strong> {{ $account->name }}</p>
        <p><strong>Issued:</strong> {{ \Illuminate\Support\Carbon::parse($invoice->created_at)->format('d M Y') }}</p>
        @if($invoice->due_date ?? null)<p><strong>Due:</strong> {{ \Illuminate\Support\Carbon::parse($invoice->due_date)->format('d M Y') }}</p>@endif
        <p><strong>Status:</strong> {{ ($invoice->reversed_at ?? null) ? 'Reversed' : ucfirst($invoice->status) }}</p>
    </div>
    <table>
        <thead><tr><th>Subscription</th><th class="amount">Amount</th></tr></thead>
        <tbody>
            <tr>
                <td>
                    <strong>{{ ucfirst(str_replace('_', ' ', $invoice->operation ?? 'Subscription')) }}</strong>
                    @if($invoice->billing_cycle ?? null)<p>{{ ucfirst($invoice->billing_cycle) }} plan</p>@endif
                    @if($invoice->student_count ?? null)<p>{{ number_format($invoice->student_count) }} student places</p>@endif
                    @if(($invoice->period_starts_at ?? null) && ($invoice->period_ends_at ?? null))
                        <p>{{ \Illuminate\Support\Carbon::parse($invoice->period_starts_at)->format('d M Y') }} to {{ \Illuminate\Support\Carbon::parse($invoice->period_ends_at)->subSecond()->format('d M Y') }}</p>
                    @endif
                </td>
                <td class="amount">NGN {{ number_format($invoice->amount, 2) }}</td>
            </tr>
            <tr class="total"><th scope="row">Invoice total</th><td class="amount">NGN {{ number_format($invoice->amount, 2) }}</td></tr>
        </tbody>
    </table>
    @if($invoice->start_on_confirmation ?? false)<p class="note">Coverage begins on payment confirmation. The listed dates are estimates.</p>@endif
</body>
</html>
