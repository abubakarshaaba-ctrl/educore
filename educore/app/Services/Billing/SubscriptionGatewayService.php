<?php

namespace App\Services\Billing;

use App\Models\PlatformSetting;
use App\Models\Tenant;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Http;
use Illuminate\Validation\ValidationException;

class SubscriptionGatewayService
{
    public function mode(string $gateway): string
    {
        return filter_var(PlatformSetting::valueFor($gateway.'_is_live', false), FILTER_VALIDATE_BOOLEAN) ? 'live' : 'test';
    }

    public function available(): array
    {
        $result = [];
        if (filled(PlatformSetting::valueFor('paystack_secret_key'))) $result[] = ['name' => 'paystack', 'available' => $this->mode('paystack') === 'live' || in_array(config('app.env'),['local','testing'],true), 'mode'=>$this->mode('paystack')];
        if ($this->monnifyConfig()) $result[] = ['name' => 'monnify', 'available' => $this->mode('monnify') === 'live' || in_array(config('app.env'),['local','testing'],true), 'mode'=>$this->mode('monnify')];
        $bank = PlatformSetting::valuesFor(['bank_transfer_bank_name','bank_transfer_account_name','bank_transfer_account_number']);
        if (count(array_filter($bank)) === 3) $result[] = ['name' => 'bank_transfer', 'available' => true,
            'bank_name' => $bank['bank_transfer_bank_name'], 'account_name' => $bank['bank_transfer_account_name'], 'account_number' => $bank['bank_transfer_account_number']];
        return $result;
    }

    private function monnifyConfig(): ?array
    {
        $keys = PlatformSetting::valuesFor(['monnify_api_key','monnify_secret_key','monnify_contract_code']);
        return count(array_filter($keys)) === 3 ? $keys + ['base' => $this->mode('monnify') === 'live' ? 'https://api.monnify.com' : 'https://sandbox.monnify.com'] : null;
    }

    private function monnifyToken(array $keys): ?string
    {
        $response = Http::timeout(15)->withBasicAuth($keys['monnify_api_key'], $keys['monnify_secret_key'])->post($keys['base'].'/api/v1/auth/login');
        return $response->successful() && $response->json('requestSuccessful') === true ? $response->json('responseBody.accessToken') : null;
    }

    public function start(object $attempt, string $email): object
    {
        if ($attempt->gateway === 'bank_transfer' || $attempt->applied_at) return $attempt;
        $this->assertModeAllowed($attempt->provider_mode);
        if ($attempt->checkout_url) return $attempt;
        if ($attempt->provider_mode !== $this->mode($attempt->gateway)) throw ValidationException::withMessages(['payment' => 'The gateway mode changed. Reconcile the original attempt before making another payment.']);
        $invoice = DB::table('platform_invoices')->find($attempt->invoice_id);
        app(SubscriptionBillingService::class)->assertPayable($invoice);
        $callback = route('billing.v3.callback', ['reference' => $attempt->reference]);
        // Persist before leaving the process: a timeout never discards the reference.
        DB::table('subscription_payment_attempts')->where('id', $attempt->id)->update(['status' => 'pending', 'updated_at' => now()]);
        if ($attempt->gateway === 'paystack') {
            $secret = PlatformSetting::valueFor('paystack_secret_key');
            if (!filled($secret)) throw ValidationException::withMessages(['payment' => 'Paystack is not configured.']);
            $response = Http::timeout(20)->withToken($secret)->post('https://api.paystack.co/transaction/initialize', [
                'email' => $email, 'amount' => (int) $attempt->amount_minor, 'currency' => $attempt->currency,
                'reference' => $attempt->reference, 'callback_url' => $callback,
                'metadata' => ['invoice_id' => $attempt->invoice_id, 'billing_account_id' => $attempt->tenant_id],
            ]);
            $url = $response->successful() && $response->json('status') === true ? $response->json('data.authorization_url') : null;
        } else {
            $keys = $this->monnifyConfig();
            $token = $keys ? $this->monnifyToken($keys) : null;
            if (!$token) throw ValidationException::withMessages(['payment' => 'Monnify is not configured or temporarily unavailable.']);
            $response = Http::timeout(20)->withToken($token)->post($keys['base'].'/api/v1/merchant/transactions/init-transaction', [
                'amount' => $attempt->amount_minor / 100, 'currencyCode' => $attempt->currency,
                'customerName' => Tenant::findOrFail($attempt->tenant_id)->name, 'customerEmail' => $email,
                'paymentReference' => $attempt->reference, 'paymentDescription' => 'EduCoreNG invoice '.$invoice->invoice_number,
                'contractCode' => $keys['monnify_contract_code'], 'redirectUrl' => $callback, 'paymentMethods' => ['CARD','ACCOUNT_TRANSFER'],
            ]);
            $url = $response->successful() && $response->json('requestSuccessful') === true ? $response->json('responseBody.checkoutUrl') : null;
        }
        if (!$url || !filter_var($url, FILTER_VALIDATE_URL) || parse_url($url, PHP_URL_SCHEME) !== 'https') throw ValidationException::withMessages(['payment' => 'Checkout could not be started. The payment reference is retained for reconciliation; do not pay again until it is checked.']);
        DB::table('subscription_payment_attempts')->where('id', $attempt->id)->update(['checkout_url' => $url, 'updated_at' => now()]);
        return DB::table('subscription_payment_attempts')->find($attempt->id);
    }

    public function verify(string $reference): bool
    {
        $attempt = DB::table('subscription_payment_attempts')->where('reference', $reference)->first();
        if (!$attempt || !in_array($attempt->gateway, ['paystack','monnify'], true)) return false;
        if ($attempt->status === 'refunded') return false;
        $this->assertModeAllowed($attempt->provider_mode);
        if ($attempt->applied_at) return true;
        if ($attempt->status === 'verified') {
            app(SubscriptionBillingService::class)->settleAttempt($attempt->id);
            return true;
        }
        if ($attempt->provider_mode !== $this->mode($attempt->gateway)) throw ValidationException::withMessages(['payment' => 'Original gateway mode no longer matches the configured mode. Administrator review is required.']);
        DB::table('subscription_payment_attempts')->where('id', $attempt->id)->increment('verification_attempts', 1, ['last_checked_at' => now()]);
        if ($attempt->gateway === 'paystack') {
            $secret = PlatformSetting::valueFor('paystack_secret_key');
            if (!filled($secret)) return false;
            $response = Http::timeout(20)->withToken($secret)->get('https://api.paystack.co/transaction/verify/'.rawurlencode($reference));
            $body = $response->json('data') ?: [];
            $ok = $response->successful() && $response->json('status') === true && ($body['status'] ?? '') === 'success'
                && ($body['reference'] ?? '') === $reference && ($body['domain'] ?? '') === $attempt->provider_mode;
            $amount = (int) ($body['amount'] ?? 0); $currency = strtoupper((string) ($body['currency'] ?? ''));
            $transactionId = (string) ($body['id'] ?? '');
            $terminalFailure = $response->successful() && $response->json('status') === true && ($body['reference'] ?? '') === $reference
                && ($body['domain'] ?? '') === $attempt->provider_mode && in_array($body['status'] ?? '', ['failed','abandoned','reversed'], true);
        } else {
            $keys = $this->monnifyConfig(); $token = $keys ? $this->monnifyToken($keys) : null;
            if (!$token) return false;
            $response = Http::timeout(20)->withToken($token)->get($keys['base'].'/api/v1/merchant/transactions/query', ['paymentReference' => $reference]);
            $body = $response->json('responseBody') ?: [];
            $ok = $response->successful() && $response->json('requestSuccessful') === true
                && in_array($body['paymentStatus'] ?? '', ['PAID','OVERPAID'], true) && ($body['paymentReference'] ?? '') === $reference;
            $amount = (int) round(((float) ($body['amountPaid'] ?? 0)) * 100);
            $currency = strtoupper((string) ($body['currencyCode'] ?? '')); $transactionId = (string) ($body['transactionReference'] ?? '');
            $terminalFailure = $response->successful() && $response->json('requestSuccessful') === true && ($body['paymentReference'] ?? '') === $reference
                && in_array($body['paymentStatus'] ?? '', ['FAILED','EXPIRED','CANCELLED'],true);
        }
        if ($terminalFailure) {
            DB::table('subscription_payment_attempts')->where('id',$attempt->id)->whereNull('applied_at')->update(['status'=>'failed','last_error'=>'Provider confirms this attempt failed or expired. The invoice may be cancelled or retried using a new attempt.','updated_at'=>now()]);
            return false;
        }
        if (!$ok || $currency !== $attempt->currency || $amount < $attempt->amount_minor || !$transactionId) {
            DB::table('subscription_payment_attempts')->where('id', $attempt->id)->update(['last_error' => 'Provider has not confirmed a matching amount, currency, mode and reference.', 'updated_at' => now()]);
            return false;
        }
        // Provider transaction identity is unique, so the same charge cannot pay two attempts.
        DB::transaction(function () use ($attempt, $amount, $currency, $transactionId) {
            $locked = DB::table('subscription_payment_attempts')->where('id', $attempt->id)->lockForUpdate()->first();
            if ($locked->applied_at || $locked->refunded_at || $locked->status === 'refunded') return;
            DB::table('subscription_payment_attempts')->where('id', $attempt->id)->update([
                'provider_transaction_id' => $transactionId, 'verified_amount_minor' => $amount, 'verified_currency' => $currency,
                'verified_at' => now(), 'status' => 'verified', 'last_error' => null, 'updated_at' => now(),
            ]);
        });
        if (DB::table('subscription_payment_attempts')->where('id',$attempt->id)->where('status','refunded')->exists()) return false;
        app(SubscriptionBillingService::class)->settleAttempt($attempt->id);
        return true;
    }

    public function validSignature(string $gateway, string $body, ?string $signature): bool
    {
        if (!in_array($gateway, ['paystack','monnify'], true) || !$signature || !preg_match('/^[a-f0-9]{128}$/i', $signature)) return false;
        $secret = PlatformSetting::valueFor($gateway.'_secret_key');
        return filled($secret) && hash_equals(hash_hmac('sha512', $body, $secret), strtolower($signature));
    }

    private function assertModeAllowed(string $mode): void
    {
        if ($mode !== 'live' && !in_array(config('app.env', 'production'), ['local','testing'], true)) throw ValidationException::withMessages(['payment' => 'Test-mode payments cannot activate production subscriptions. Configure the live payment gateway.']);
    }
}
