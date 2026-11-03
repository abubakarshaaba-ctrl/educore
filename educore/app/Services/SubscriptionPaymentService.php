<?php
namespace App\Services;
use App\Models\Tenant;
use App\Services\Billing\SubscriptionBillingService;
use Illuminate\Support\Facades\DB;
use Illuminate\Validation\ValidationException;
/** Compatibility adapter: no caller may assert payment verification by a flag. */
class SubscriptionPaymentService
{
    public function settle(int $invoiceId, string $reference, string $method): Tenant
    {
        $attempt = DB::table('subscription_payment_attempts')->where('invoice_id', $invoiceId)->where('reference', $reference)->first();
        if (!$attempt || !$attempt->verified_at) throw ValidationException::withMessages(['payment' => 'A provider-verified or administrator-confirmed payment attempt is required.']);
        return app(SubscriptionBillingService::class)->settleAttempt($attempt->id);
    }
}
