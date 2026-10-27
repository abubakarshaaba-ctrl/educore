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
        foreach ([0, 49] as $count) {
            self::assertFalse(PricingService::subscriptionPaymentRequired($tenant, $count));
        }
    }

    public function test_fifty_first_student_requires_payment_without_paid_coverage(): void
    {
        self::assertTrue(PricingService::subscriptionPaymentRequired($this->tenant(null, null), 50));
        self::assertTrue(PricingService::subscriptionPaymentRequired($this->tenant(null, null), 51));
        self::assertTrue(PricingService::subscriptionPaymentRequired($this->tenant(50, CarbonImmutable::tomorrow()), 51));
    }

    public function test_capacity_alone_does_not_hide_the_prompt_without_a_current_subscription(): void
    {
        self::assertTrue(PricingService::subscriptionPaymentRequired($this->tenant(100, null), 51));
        self::assertTrue(PricingService::subscriptionPaymentRequired($this->tenant(100, CarbonImmutable::yesterday()), 51));
    }

    public function test_prompt_appears_at_each_paid_capacity_and_clears_after_an_increase(): void
    {
        $tenant = $this->tenant(100, CarbonImmutable::tomorrow());
        self::assertFalse(PricingService::subscriptionPaymentRequired($tenant, 51));
        self::assertFalse(PricingService::subscriptionPaymentRequired($tenant, 99));
        self::assertTrue(PricingService::subscriptionPaymentRequired($tenant, 100));
        self::assertTrue(PricingService::subscriptionPaymentRequired($tenant, 101));
        $higherCapacity = $this->tenant(150, CarbonImmutable::tomorrow());
        self::assertFalse(PricingService::subscriptionPaymentRequired($higherCapacity, 100));
        self::assertFalse(PricingService::subscriptionPaymentRequired($higherCapacity, 149));
        self::assertTrue(PricingService::subscriptionPaymentRequired($higherCapacity, 150));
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

