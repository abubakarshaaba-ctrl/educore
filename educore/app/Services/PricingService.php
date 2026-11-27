<?php

namespace App\Services;

use App\Models\PlatformSetting;
use App\Models\Tenant;
use Illuminate\Support\Facades\Schema;

/**
 * The single, system-wide pricing model: every tenant gets full feature
 * access regardless of size — price scales only with active enrollment,
 * billed per term. Replaces the old Basic/Standard/Premium tiered plans.
 */
class PricingService
{
    public const FREE_THRESHOLD = 50;
    public const PAID_RATE = 300.0;

    public const TERM_RATE_KEY = 'subscription_term_rate_ngn';
    public const MAX_TERM_RATE = 3333;

    public static function paidRate(): int
    {
        return (int) PlatformSetting::valueFor(self::TERM_RATE_KEY, self::PAID_RATE);
    }

    public static function cycleRateMinor(string $cycle): int
    {
        return self::paidRate() * 100 * ($cycle === 'annual' ? 3 : 1);
    }

    /** Per-student rate for this enrollment size. */
    public static function ratePerStudent(int $studentCount): ?float
    {
        if ($studentCount <= self::FREE_THRESHOLD) {
            return 0.0;
        }
        return self::paidRate();
    }

    public static function isCustomQuote(int $studentCount): bool
    {
        return false;
    }

    public static function isFree(int $studentCount): bool
    {
        return $studentCount <= self::FREE_THRESHOLD;
    }

    public static function termlyAmount(int $studentCount): ?float
    {
        $rate = self::ratePerStudent($studentCount);

        return $rate === null ? null : round($studentCount * $rate, 2);
    }

    public static function annualAmount(int $studentCount): ?float
    {
        $termly = self::termlyAmount($studentCount);

        return $termly === null ? null : round($termly * 3, 2);
    }

    public static function tierLabel(int $studentCount): string
    {
        if (self::isFree($studentCount)) {
            return 'Free plan';
        }

        return '₦' . number_format(self::ratePerStudent($studentCount)) . ' / student / term';
    }

    public static function activeStudentCount(int $tenantId): int
    {
        $tenant = Tenant::find($tenantId);
        return $tenant ? app(\App\Services\Billing\BillingAccountService::class)->activeCount($tenant) : 0;
    }

    /**
     * The number of students this tenant is currently paid up for.
     * Null capacity (never paid, or never explicitly raised) defaults to
     * the free threshold — every tenant starts able to hold the free tier.
     */
    public static function capacityFor(Tenant $tenant): int
    {
        if (!Schema::hasTable('subscription_periods')) return $tenant->students_capacity ?? self::FREE_THRESHOLD;
        $accounts = app(\App\Services\Billing\BillingAccountService::class);
        $account = $accounts->synchronize($tenant);
        return (int) ($accounts->current($account)->capacity ?? self::FREE_THRESHOLD);
    }

    /** Whether this tenant can enroll one more active student within their paid capacity. */
    public static function canAddStudent(Tenant $tenant): bool
    {
        return self::activeStudentCount($tenant->id) < self::capacityFor($tenant);
    }

    public static function remainingCapacity(Tenant $tenant): int
    {
        return max(0, self::capacityFor($tenant) - self::activeStudentCount($tenant->id));
    }


    /** Prompt at capacity so schools can pay for room before the next admission. */
    public static function subscriptionPaymentRequired(Tenant $tenant, int $studentCount): bool
    {
        if ($studentCount >= self::capacityFor($tenant)) {
            return true;
        }

        if (self::isFree($studentCount)) {
            return false;
        }

        return !$tenant->subscription_expires_at
            || $tenant->subscription_expires_at->isPast();
    }

    /** All published tiers, for display on pricing/marketing pages. */
    public static function tiers(): array
    {
        return [
            ['range' => 'Up to ' . self::FREE_THRESHOLD . ' students', 'rate' => 'Free', 'cycle' => '—'],
            ['range' => (self::FREE_THRESHOLD + 1) . '+ students', 'rate' => '₦' . number_format(self::paidRate()) . ' / student', 'cycle' => 'Per term'],
        ];
    }
}


