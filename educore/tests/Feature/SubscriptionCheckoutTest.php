<?php

namespace Tests\Feature;

use App\Models\PlatformSetting;
use App\Services\Billing\BillingAccountService;
use App\Services\Billing\SubscriptionBillingService;
use App\Services\Billing\SubscriptionGatewayService;
use Illuminate\Foundation\Testing\RefreshDatabase;
use Illuminate\Support\Facades\Http;
use Illuminate\Support\Str;
use PHPUnit\Framework\Attributes\DataProvider;
use Tests\Feature\Concerns\BuildsAcademicCycleTestSchema;
use Tests\TestCase;

class SubscriptionCheckoutTest extends TestCase
{
    use RefreshDatabase, BuildsAcademicCycleTestSchema;

    public static function providers(): array
    {
        return [['monnify'], ['paystack']];
    }

    #[DataProvider('providers')]
    public function test_checkout_rejects_mismatched_reference_and_applies_once(string $provider): void
    {
        Http::preventStrayRequests();
        $school = $this->tenantFixture(['subscription_expires_at' => null]);
        PlatformSetting::setValue($provider.'_is_live', false, 'boolean');
        foreach (['monnify_api_key', 'monnify_contract_code', 'monnify_secret_key', 'paystack_secret_key'] as $key) {
            PlatformSetting::setValue($key, 'sk_test_fixture');
        }

        $billing = app(SubscriptionBillingService::class);
        $gateway = app(SubscriptionGatewayService::class);
        $invoice = $billing->createInvoice($school, 'initial', 'termly', 100, (string) Str::uuid());
        $attempt = $billing->attempt($invoice->id, $provider);
        $this->assertSame('test', $attempt->provider_mode);
        $url = 'https://checkout.example.test/session';
        if ($provider === 'monnify') {
            $receipt = fn ($reference) => ['requestSuccessful' => true, 'responseBody' => [
                'paymentReference' => $reference, 'transactionReference' => 'txn-1',
                'paymentStatus' => 'PAID', 'amountPaid' => $attempt->amount_minor / 100, 'currencyCode' => 'NGN',
            ]];
            Http::fake([
                'sandbox.monnify.com/api/v1/auth/login' => Http::response([
                    'requestSuccessful' => true, 'responseBody' => ['accessToken' => 'fixture'],
                ]),
                'sandbox.monnify.com/api/v1/merchant/transactions/init-transaction' => Http::response([
                    'requestSuccessful' => true, 'responseBody' => ['checkoutUrl' => $url],
                ]),
                'sandbox.monnify.com/api/v1/merchant/transactions/query*' => Http::sequence()
                    ->push($receipt('unrelated'))->push($receipt($attempt->reference)),
            ]);
        } else {
            $receipt = fn ($reference) => ['status' => true, 'data' => [
                'reference' => $reference, 'id' => 123, 'domain' => 'test',
                'status' => 'success', 'amount' => $attempt->amount_minor, 'currency' => 'NGN',
            ]];
            Http::fake([
                'api.paystack.co/transaction/initialize' => Http::response([
                    'status' => true, 'data' => ['authorization_url' => $url],
                ]),
                'api.paystack.co/transaction/verify/*' => Http::sequence()
                    ->push($receipt('unrelated'))->push($receipt($attempt->reference)),
            ]);
        }

        $this->assertSame($url, $gateway->start($attempt, $school->email)->checkout_url);
        $this->assertFalse($gateway->verify($attempt->reference));
        $this->assertDatabaseCount('platform_payments', 0);
        $this->assertTrue($gateway->verify($attempt->reference));
        $this->assertTrue($gateway->verify($attempt->reference));
        $this->assertDatabaseCount('platform_payments', 1);
        $this->assertSame(100, app(BillingAccountService::class)->summary($school)['students_capacity']);
    }
}
