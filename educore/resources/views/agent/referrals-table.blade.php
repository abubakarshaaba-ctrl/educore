<section class="agent-panel">
    <header class="agent-head">
        <h2 id="{{ $tableId }}">{{ $heading }}</h2>
        @if($tableId === 'recent-referrals')<a href="{{ route('agent.portal.schools') }}">View all schools</a>@endif
    </header>
    <div class="agent-table" tabindex="0" role="region" aria-labelledby="{{ $tableId }}">
        <table aria-labelledby="{{ $tableId }}">
            <thead><tr><th scope="col">School</th><th scope="col">Date</th>@if($tableId === 'all-referrals')<th scope="col">Plan</th>@endif<th scope="col" class="number">Sale amount</th><th scope="col" class="number">Commission</th><th scope="col">Status</th></tr></thead>
            <tbody>
            @forelse($referrals as $referral)
                <tr>
                    <td><strong>{{ $referral->tenant?->name ?? '—' }}</strong></td>
                    <td>{{ $referral->sale_date?->format('d M Y') ?? '—' }}</td>
                    @if($tableId === 'all-referrals')<td>{{ $referral->tenant?->plan ?? '—' }}</td>@endif
                    <td class="number">₦{{ number_format($referral->sale_amount, 2) }}</td>
                    <td class="number">₦{{ number_format($referral->commission_amount, 2) }}</td>
                    <td><span class="agent-status agent-status--{{ $referral->status }}">{{ ucfirst($referral->status) }}</span></td>
                </tr>
            @empty
                <tr><td class="empty" colspan="{{ $tableId === 'all-referrals' ? 6 : 5 }}">{{ $emptyMessage }}</td></tr>
            @endforelse
            </tbody>
        </table>
    </div>
    @if($referrals instanceof \Illuminate\Contracts\Pagination\Paginator && $referrals->hasPages())
        <div class="agent-content">{{ $referrals->links('pagination::simple-bootstrap-4') }}</div>
    @endif
</section>


