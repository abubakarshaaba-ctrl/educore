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
            <strong>Review your school's student capacity and subscription.</strong>
            <p>You have {{ number_format($billingPromptCount) }} active students and capacity for {{ number_format(\App\Services\PricingService::capacityFor($billingPromptTenant)) }}. If you have reached this limit, pay for additional capacity before enrolling more students. Renew any expired subscription in Subscription &amp; Billing.</p>
            <p>The current rate is &#8358;{{ number_format(\App\Services\PricingService::paidRate()) }} per student per term, charged for all active students once enrollment exceeds the free limit.</p>
        </div>
        <a href="{{ route('billing.subscription') }}">Review &amp; Pay</a>
    </div>
@endif

