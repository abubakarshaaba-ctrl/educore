@extends('agent.layout')
@section('title','Agent Dashboard')
@section('content')
@include('agent.metrics', ['items' => [
    ['Schools referred', $stats['total_schools'], 'school'],
    ['Approved referrals', $stats['approved'], 'check'],
    ['Commission earned', '₦'.number_format($stats['total_earned'], 2), 'money'],
    ['Unpaid balance', '₦'.number_format($stats['unpaid'], 2), 'money'],
]])
<section class="agent-panel agent-content">
    <h2>Invite a school</h2>
    <p>Share your referral link so new schools can register under your account.</p>
    <div class="agent-link">
        <label class="agent-field">Referral link <input id="agent-referral-link" value="{{ $agent->referralLink() }}" readonly></label>
        <button type="button" id="agent-copy-link" class="btn">Copy link</button>
    </div>
    <p class="agent-feedback" id="agent-copy-feedback" role="status"></p>
</section>
@include('agent.referrals-table', ['tableId' => 'recent-referrals', 'heading' => 'Recent referrals', 'emptyMessage' => 'No referrals yet. Share your referral link to get started.'])
@endsection
@push('scripts')
<script>
document.getElementById('agent-copy-link').addEventListener('click', async () => {
    const link = document.getElementById('agent-referral-link');
    const feedback = document.getElementById('agent-copy-feedback');
    try {
        await navigator.clipboard.writeText(link.value);
        feedback.textContent = 'Referral link copied.';
    } catch {
        link.focus();
        link.select();
        feedback.textContent = 'Copy the selected referral link.';
    }
});
</script>
@endpush

