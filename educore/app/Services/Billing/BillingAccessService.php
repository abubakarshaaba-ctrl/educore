<?php

namespace App\Services\Billing;

use App\Models\Tenant;
use App\Services\TenantAccessDecision;
use Carbon\CarbonImmutable;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Schema;

class BillingAccessService
{
    public function __construct(private BillingAccountService $accounts) {}

    public function decision(?Tenant $tenant): TenantAccessDecision
    {
        if (!$tenant || $tenant->trashed()) return TenantAccessDecision::deny('missing', 'This school account is unavailable.');
        $account = $this->accounts->account($tenant);
        foreach ([$tenant, $account] as $school) {
            if ($school->status === Tenant::STATUS_SUSPENDED) return TenantAccessDecision::deny('suspended', 'This school account is suspended. Contact platform support.');
            if (!in_array($school->status, [Tenant::STATUS_ACTIVE, Tenant::STATUS_SUBSCRIPTION_EXPIRED], true)) return TenantAccessDecision::deny('inactive', 'This school account is not active.');
        }
        if (!Schema::hasTable('subscription_periods')) return $this->legacyDecision($tenant, $account);
        $summary = $this->accounts->summary($tenant);
        $period = $summary['period'];
        if ($period) {
            $end = CarbonImmutable::parse($period->ends_at);
            if ($end->lessThanOrEqualTo(now()->addDays(14))) return TenantAccessDecision::warning('expiring_soon', 'Renew your subscription before the displayed end date. Early renewal starts after your current paid period.', $end->subSecond(), $summary);
            return TenantAccessDecision::allow('The paid subscription is active.', $summary);
        }
        if ($summary['active_students'] <= 50) return TenantAccessDecision::free($summary);
        $latest = DB::table('subscription_periods')->where('tenant_id', $account->id)->whereNull('reversed_at')->where('ends_at', '<=', now())->orderByDesc('ends_at')->first();
        $days = Schema::hasTable('platform_settings') ? max(0, (int) DB::table('platform_settings')->where('key', 'grace_period_days')->value('value')) : 0;
        if ($latest && $days > 0 && CarbonImmutable::parse($latest->ends_at)->addDays($days)->isFuture()) return TenantAccessDecision::warning('grace', 'Your subscription has expired and is in its grace period. Renew to avoid interruption; additional paid slots remain blocked.', CarbonImmutable::parse($latest->ends_at)->subSecond(), $summary);

        $message = $latest
            ? 'Your subscription has expired. School access remains available; renew through Subscription & Billing to restore paid student capacity.'
            : 'Your school exceeds the free student limit and has no current paid subscription. School access remains available; complete payment through Subscription & Billing to add capacity above the free limit.';

        return TenantAccessDecision::warning(
            'expired',
            $message,
            $latest ? CarbonImmutable::parse($latest->ends_at)->subSecond() : null,
            $summary
        );
    }

    private function legacyDecision(Tenant $tenant, Tenant $account): TenantAccessDecision
    {
        // Safe rolling-upgrade fallback: preserve existing paid access, never treat a missing expiry as paid.
        if ($this->accounts->activeCount($tenant) <= 50) return TenantAccessDecision::free(['student_limit'=>50,'all_features'=>true]);
        $end = $account->subscription_expires_at ? CarbonImmutable::parse($account->subscription_expires_at)->startOfDay()->addDay() : null;
        if ($end && $end->isFuture()) return $end->lessThanOrEqualTo(now()->addDays(14))
            ? TenantAccessDecision::warning('expiring_soon','Your subscription is expiring soon. Review your renewal.',$end->subSecond())
            : TenantAccessDecision::allow();
        $days = Schema::hasTable('platform_settings') ? max(0,(int)DB::table('platform_settings')->where('key','grace_period_days')->value('value')) : 0;
        if ($end && $days && $end->addDays($days)->isFuture()) return TenantAccessDecision::warning('grace','Renew during the subscription grace period.',$end->subSecond());

        return TenantAccessDecision::warning(
            'expired',
            'The paid subscription is expired or not recorded. School access remains available; contact billing support to review paid student capacity.',
            $end?->subSecond()
        );
    }
}
