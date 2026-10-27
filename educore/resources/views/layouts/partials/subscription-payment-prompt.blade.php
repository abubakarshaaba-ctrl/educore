@php
    $billingPromptUser = auth()->user();
    $billingPromptTenant = request()->attributes->get('current_tenant') ?: $billingPromptUser?->tenant;
    $showSubscriptionPaymentPrompt = false;
    if ($billingPromptTenant && ($billingPromptUser->isAdmin() || ($billingPromptUser->isSuperAdmin() && session('impersonating_tenant_id')))) {
        $billingPromptCount = \App\Services\PricingService::activeStudentCount($billingPromptTenant->id);
        $showSubscriptionPaymentPrompt = \App\Services\PricingService::subscriptionPaymentRequired($billingPromptTenant, $billingPromptCount);
    }
@endphp
@if($showSubscriptionPaymentPrompt)
    <div class="tenant-access-banner" role="alert" aria-label="Subscription payment required">
        <div>
            <strong>Your school has exceeded the {{ \App\Services\PricingService::FREE_THRESHOLD }}-student free limit.</strong>
            <p>You have {{ number_format($billingPromptCount) }} active students. Review your enrollment and pay for subscription coverage in Subscription &amp; Billing.</p>
            <p>The current rate is &#8358;{{ number_format(\App\Services\PricingService::PAID_RATE) }} per student per term, charged for all active students once enrollment exceeds the free limit.</p>
        </div>
        <a href="{{ route('billing.subscription') }}">Review &amp; Pay</a>
    </div>
@endif
