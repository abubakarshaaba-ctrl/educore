<?php

namespace Tests\Unit;

use App\Models\Tenant;
use App\Services\PricingService;
use Carbon\CarbonImmutable;
use PHPUnit\Framework\TestCase;

class SubscriptionPaymentPromptTest extends TestCase
{
    public function test_free_schools_do_not_require_payment(): void
    {
        $tenant = $this->tenant(null, null);
        foreach ([0, 49, 50] as $count) {
            self::assertFalse(PricingService::subscriptionPaymentRequired($tenant, $count));
        }
    }

    public function test_fifty_first_student_requires_payment_without_paid_coverage(): void
    {
        self::assertTrue(PricingService::subscriptionPaymentRequired($this->tenant(null, null), 51));
        self::assertTrue(PricingService::subscriptionPaymentRequired($this->tenant(50, CarbonImmutable::tomorrow()), 51));
    }

    public function test_capacity_alone_does_not_hide_the_prompt_without_a_current_subscription(): void
    {
        self::assertTrue(PricingService::subscriptionPaymentRequired($this->tenant(100, null), 51));
        self::assertTrue(PricingService::subscriptionPaymentRequired($this->tenant(100, CarbonImmutable::yesterday()), 51));
    }

    public function test_current_paid_coverage_hides_the_prompt_until_capacity_is_exceeded(): void
    {
        $tenant = $this->tenant(100, CarbonImmutable::tomorrow());
        self::assertFalse(PricingService::subscriptionPaymentRequired($tenant, 51));
        self::assertFalse(PricingService::subscriptionPaymentRequired($tenant, 100));
        self::assertTrue(PricingService::subscriptionPaymentRequired($tenant, 101));
    }

    private function tenant(?int $capacity, ?CarbonImmutable $expiry): Tenant
    {
        $tenant = $this->getMockBuilder(Tenant::class)->onlyMethods(['getAttribute', '__isset'])->getMock();
        $tenant->method('__isset')->willReturnCallback(fn ($key) => $key === 'students_capacity' ? $capacity !== null : $expiry !== null);
        $tenant->method('getAttribute')->willReturnCallback(fn ($key) => match ($key) {
            'students_capacity' => $capacity,
            'subscription_expires_at' => $expiry,
            default => null,
        });

        return $tenant;
    }
}
