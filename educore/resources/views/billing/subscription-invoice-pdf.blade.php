<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<title>Subscription invoice {{ $invoice->invoice_number }}</title>
@include('pdf.partials.corporate-document-styles')
</head>
<body>
@php
    $status = !empty($invoice->reversed_at) ? 'Reversed' : str($invoice->status ?? 'pending')->headline()->toString();
    $currency = $invoice->currency ?? 'NGN';
    $amount = isset($invoice->amount_minor) ? $invoice->amount_minor / 100 : $invoice->amount;
    $operation = match ($invoice->operation ?? null) {
        'initial' => 'New subscription',
        'renewal' => 'Subscription renewal',
        'top_up' => 'Capacity top-up',
        default => 'EduCoreNG school subscription',
    };
@endphp
<table class="masthead">
    <tr>
        <td>
            <p class="issuer">{{ $issuer['platform_name'] ?? 'EduCoreNG' }}</p>
            @if(!empty($issuer['office_address']))<p class="muted">{{ $issuer['office_address'] }}</p>@endif
            @if(!empty($issuer['support_email']))<p class="muted">{{ $issuer['support_email'] }}</p>@endif
            @if(!empty($issuer['support_phone']))<p class="muted">{{ $issuer['support_phone'] }}</p>@endif
        </td>
        <td class="right" style="width:45%">
            <h1>Subscription invoice</h1>
            <p class="ref">{{ $invoice->invoice_number }}</p>
            <span class="status {{ $status === 'Paid' ? 'complete' : '' }}">{{ $status }}</span>
        </td>
    </tr>
</table>
<table class="meta">
    <tr>
        <td>
            <p class="label">Billed to</p>
            <p><strong>{{ $account->name }}</strong></p>
            @if($account->address)<p>{{ $account->address }}</p>@endif
            @if($account->email)<p>{{ $account->email }}</p>@endif
        </td>
        <td>
            <p class="label">Invoice details</p>
            @if(!empty($invoice->created_at))<p>Issued {{ \Illuminate\Support\Carbon::parse($invoice->created_at)->format('d M Y') }}</p>@endif
            @if(!empty($invoice->due_date))<p>Due {{ \Illuminate\Support\Carbon::parse($invoice->due_date)->format('d M Y') }}</p>@endif
            @if($status === 'Paid' && !empty($invoice->paid_at))<p>Paid {{ \Illuminate\Support\Carbon::parse($invoice->paid_at)->format('d M Y') }}</p>@endif
        </td>
    </tr>
</table>

<h2>Subscription charges</h2>
<table class="lines">
    <thead><tr><th scope="col">Description</th><th scope="col" class="amount">Amount ({{ $currency }})</th></tr></thead>
    <tbody>
        <tr>
            <td>
                <p><strong>{{ $operation }}</strong></p>
                @if(!empty($invoice->billing_cycle))<p>{{ str($invoice->billing_cycle)->headline() }} billing</p>@endif
                @if(!empty($invoice->student_count))<p>{{ number_format($invoice->student_count) }} total student places</p>@endif
                @if(($invoice->operation ?? null) === 'top_up' && isset($invoice->capacity_before, $invoice->student_count))
                    <p>{{ number_format(max(0, $invoice->student_count - $invoice->capacity_before)) }} additional places</p>
                @endif
                @if(!empty($invoice->period_starts_at) && !empty($invoice->period_ends_at))
                    <p>{{ \Illuminate\Support\Carbon::parse($invoice->period_starts_at)->format('d M Y') }} to {{ \Illuminate\Support\Carbon::parse($invoice->period_ends_at)->subSecond()->format('d M Y') }}</p>
                @endif
            </td>
            <td class="amount">{{ number_format($amount, 2) }}</td>
        </tr>
    </tbody>
</table>
<table class="totals">
    <tr class="emphasis"><td>Invoice total ({{ $currency }})</td><td class="amount">{{ number_format($amount, 2) }}</td></tr>
</table>
@if(!empty($invoice->start_on_confirmation) && $status === 'Pending')
    <p class="note">Coverage begins on payment confirmation. The listed dates are estimates.</p>
@endif
<footer>EduCoreNG subscription billing · {{ $invoice->invoice_number }}</footer>
</body>
</html>
