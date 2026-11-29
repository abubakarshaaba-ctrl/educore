@extends('agent.layout')
@section('title','Earnings & Payouts')
@section('content')
@include('agent.metrics', ['items' => [
    ['Commission earned', '₦'.number_format($agent->total_earned, 2), 'money'],
    ['Paid out', '₦'.number_format($agent->total_paid, 2), 'money'],
    ['Unpaid balance', '₦'.number_format($agent->unpaidBalance(), 2), 'money'],
    ['Recorded payouts', number_format($payouts->total()), 'check'],
]])
@include('agent.referrals-table', ['tableId' => 'commissions', 'heading' => 'Commission history', 'emptyMessage' => 'No commissions earned yet.'])
<section class="agent-panel">
    <header class="agent-head"><h2 id="payouts">Payout history</h2><a href="{{ route('agent.portal.profile') }}#bank-details">Manage payout bank details</a></header>
    <div class="agent-table" tabindex="0" role="region" aria-labelledby="payouts">
        <table aria-labelledby="payouts">
            <thead><tr><th scope="col">Date</th><th scope="col" class="number">Amount</th><th scope="col">Bank</th><th scope="col">Reference</th><th scope="col">Status</th></tr></thead>
            <tbody>
            @forelse($payouts as $payout)
                <tr>
                    <td>{{ $payout->created_at?->format('d M Y') ?? '—' }}</td>
                    <td class="number">₦{{ number_format($payout->amount, 2) }}</td>
                    <td>{{ $payout->bank_name ?? '—' }}</td>
                    <td>{{ $payout->reference ?? '—' }}</td>
                    <td><span class="agent-status agent-status--{{ $payout->status }}">{{ ucfirst($payout->status) }}</span></td>
                </tr>
            @empty
                <tr><td class="empty" colspan="5">No payouts recorded yet.</td></tr>
            @endforelse
            </tbody>
        </table>
    </div>
    @if($payouts->hasPages())
        <div class="agent-content">{{ $payouts->links('pagination::simple-bootstrap-4') }}</div>
    @endif
</section>
@endsection

