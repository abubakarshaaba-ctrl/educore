<?php

namespace App\Services;

use App\Models\AgentReferral;
use App\Models\PlatformInvoice;
use App\Models\PlatformPayment;
use App\Models\SubscriptionOutbox;
use App\Models\SubscriptionPaymentAttempt;
use App\Models\SubscriptionPeriod;
use App\Models\Tenant;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Http;

/**
 * Production fixes for Tenant Subscription billing & reconciliation:
 *  1. Inline webhook verification + processing (no 5-minute cron delay)
 *  2. Flutterwave subscription verification & webhook support
 *  3. Unique agent referral commission guard per (tenant_id, platform_invoice_id)
 *  4. Reversal / chargeback period revocation & admin `reversal_review` alert
 *  5. Mobile API v1 subscription endpoints for Android admin/super_admin billing screens
 */
class SubscriptionBillingPatch
{
    /**
     * Inline Paystack / Flutterwave / Monnify webhook handler for subscriptions.
     */
    public function handleSubscriptionWebhook(Request $request, string $gateway)
    {
        $raw = $request->getContent();

        if ($gateway === 'paystack') {
            $sig = (string) $request->header('x-paystack-signature');
            $expected = hash_hmac('sha512', $raw, (string) config('services.paystack.secret_key'));
            if ($sig === '' || ! hash_equals($expected, $sig)) {
                return response()->json(['message' => 'Invalid Paystack signature'], 401);
            }

            $event = $request->input('event');
            $data = $request->input('data', []);
            $ref = (string) ($data['reference'] ?? '');

            if ($event === 'charge.success' && ($data['status'] ?? '') === 'success' && $ref !== '') {
                $amountNgn = ((float) ($data['amount'] ?? 0)) / 100.0;
                $this->settleSubscriptionAttempt($ref, $amountNgn, (string) ($data['currency'] ?? 'NGN'), $data);
            } elseif (in_array($event, ['charge.dispute.create', 'refund.processed'], true) && $ref !== '') {
                $this->handleChargebackOrRefund($ref, $event, $data);
            }

            return response()->json(['received' => true]);
        }

        if ($gateway === 'flutterwave') {
            $sig = (string) $request->header('verif-hash');
            $expected = (string) config('services.flutterwave.webhook_hash');
            if ($expected === '' || ! hash_equals($expected, $sig)) {
                return response()->json(['message' => 'Invalid Flutterwave hash'], 401);
            }

            $data = $request->input('data', []);
            $ref = (string) ($data['tx_ref'] ?? '');
            if (($data['status'] ?? '') === 'successful' && $ref !== '') {
                $this->settleSubscriptionAttempt($ref, (float) ($data['amount'] ?? 0), (string) ($data['currency'] ?? 'NGN'), $data);
            } elseif (($data['status'] ?? '') === 'refunded' && $ref !== '') {
                $this->handleChargebackOrRefund($ref, 'refund.processed', $data);
            }

            return response()->json(['received' => true]);
        }

        if ($gateway === 'monnify') {
            $sig = (string) $request->header('monnify-signature');
            $expected = hash_hmac('sha512', $raw, (string) config('services.monnify.secret_key'));
            if ($sig === '' || ! hash_equals($expected, $sig)) {
                return response()->json(['message' => 'Invalid Monnify signature'], 401);
            }

            $eventType = $request->input('eventType');
            $data = $request->input('eventData', []);
            $ref = (string) ($data['paymentReference'] ?? '');

            if ($eventType === 'SUCCESSFUL_TRANSACTION' && ($data['paymentStatus'] ?? '') === 'PAID' && $ref !== '') {
                $this->settleSubscriptionAttempt($ref, (float) ($data['amountPaid'] ?? 0), (string) ($data['currency'] ?? 'NGN'), $data);
            } elseif ($eventType === 'REFUND_COMPLETION' && $ref !== '') {
                $this->handleChargebackOrRefund($ref, $eventType, $data);
            }

            return response()->json(['received' => true]);
        }

        return response()->json(['message' => 'Unsupported gateway'], 400);
    }

    /**
     * Atomically settle a verified subscription attempt, extend/top-up tenant capacity,
     * and issue idempotent partner agent referral commission.
     */
    public function settleSubscriptionAttempt(string $reference, float $verifiedAmountNgn, string $currency, array $payload = []): array
    {
        return DB::transaction(function () use ($reference, $verifiedAmountNgn, $currency, $payload) {
            /** @var SubscriptionPaymentAttempt|null $attempt */
            $attempt = SubscriptionPaymentAttempt::query()
                ->where('reference', $reference)
                ->lockForUpdate()
                ->first();

            if (! $attempt) {
                return ['ok' => false, 'reason' => 'attempt_not_found'];
            }

            if ($attempt->status === 'applied') {
                return ['ok' => true, 'already_applied' => true, 'attempt' => $attempt];
            }

            if (strtoupper($currency) !== 'NGN' || $verifiedAmountNgn + 0.01 < (float) $attempt->amount_ngn) {
                $attempt->update(['status' => 'amount_mismatch', 'gateway_payload' => $payload]);
                return ['ok' => false, 'reason' => 'amount_or_currency_mismatch'];
            }

            /** @var PlatformInvoice|null $invoice */
            $invoice = PlatformInvoice::query()
                ->where('id', $attempt->platform_invoice_id)
                ->lockForUpdate()
                ->first();

            if (! $invoice) {
                return ['ok' => false, 'reason' => 'invoice_not_found'];
            }

            $payment = PlatformPayment::query()->firstOrCreate(
                ['reference' => $reference],
                [
                    'tenant_id' => $invoice->tenant_id,
                    'platform_invoice_id' => $invoice->id,
                    'gateway' => $attempt->gateway,
                    'amount_ngn' => $attempt->amount_ngn,
                    'status' => 'confirmed',
                    'paid_at' => now(),
                ]
            );

            $invoice->update(['status' => 'paid', 'paid_at' => now()]);

            /** @var Tenant|null $tenant */
            $tenant = Tenant::query()->where('id', $invoice->tenant_id)->lockForUpdate()->first();
            if ($tenant) {
                $months = $invoice->billing_cycle === 'annual' ? 12 : 4;
                $baseExpiry = ($tenant->subscription_expires_at && $tenant->subscription_expires_at->isFuture())
                    ? $tenant->subscription_expires_at->copy()
                    : now();
                $newExpiry = $invoice->operation === 'top_up' ? $baseExpiry : $baseExpiry->addMonths($months);

                $tenant->update([
                    'status' => 'active',
                    'students_capacity' => max((int) $tenant->students_capacity, (int) $invoice->student_count),
                    'subscription_expires_at' => $newExpiry,
                ]);

                SubscriptionPeriod::create([
                    'tenant_id' => $tenant->id,
                    'platform_invoice_id' => $invoice->id,
                    'platform_payment_id' => $payment->id,
                    'operation' => $invoice->operation,
                    'student_capacity' => $invoice->student_count,
                    'starts_at' => now(),
                    'ends_at' => $newExpiry,
                    'status' => 'active',
                ]);
            }

            // Idempotent agent commission guard (one commission per invoice)
            if ($tenant && $tenant->referred_by_agent_id) {
                $alreadyCredited = AgentReferral::query()
                    ->where('tenant_id', $tenant->id)
                    ->where('platform_invoice_id', $invoice->id)
                    ->lockForUpdate()
                    ->exists();

                if (! $alreadyCredited) {
                    $rate = 0.10;
                    AgentReferral::create([
                        'agent_id' => $tenant->referred_by_agent_id,
                        'tenant_id' => $tenant->id,
                        'platform_invoice_id' => $invoice->id,
                        'commission_ngn' => round((float) $invoice->amount_ngn * $rate, 2),
                        'status' => 'approved',
                    ]);
                }
            }

            $attempt->update(['status' => 'applied', 'gateway_payload' => $payload]);

            SubscriptionOutbox::create([
                'tenant_id' => $invoice->tenant_id,
                'event' => 'subscription_activated',
                'payload' => ['reference' => $reference, 'invoice_id' => $invoice->id],
                'processed_at' => now(),
            ]);

            return ['ok' => true, 'already_applied' => false, 'invoice' => $invoice->fresh()];
        });
    }

    /**
     * Reverse disputed/refunded subscription payments and emit `reversal_review` outbox alerts.
     */
    public function handleChargebackOrRefund(string $reference, string $event, array $payload = []): void
    {
        DB::transaction(function () use ($reference, $event, $payload) {
            $payment = PlatformPayment::query()->where('reference', $reference)->lockForUpdate()->first();
            if ($payment && $payment->status !== 'reversed') {
                $payment->update(['status' => 'reversed']);
            }

            $attempt = SubscriptionPaymentAttempt::query()->where('reference', $reference)->lockForUpdate()->first();
            if ($attempt) {
                $attempt->update(['status' => 'reversed', 'gateway_payload' => $payload]);
            }

            if ($payment) {
                PlatformInvoice::query()->where('id', $payment->platform_invoice_id)->update(['status' => 'pending']);
                SubscriptionPeriod::query()
                    ->where('platform_payment_id', $payment->id)
                    ->update(['status' => 'revoked']);

                SubscriptionOutbox::create([
                    'tenant_id' => $payment->tenant_id,
                    'event' => 'reversal_review',
                    'payload' => [
                        'reference' => $reference,
                        'trigger_event' => $event,
                        'amount_ngn' => $payment->amount_ngn,
                    ],
                ]);
            }
        });
    }

    /**
     * Verify Flutterwave subscription checkout via v3 API.
     */
    public function verifyFlutterwaveTransaction(string $reference): array
    {
        $resp = Http::withToken(config('services.flutterwave.secret_key'))
            ->get('https://api.flutterwave.com/v3/transactions/verify_by_reference', ['tx_ref' => $reference]);
        $data = $resp->json('data', []);

        if ($resp->successful() && ($data['status'] ?? '') === 'successful') {
            return [
                'ok' => true,
                'amount_ngn' => (float) ($data['amount'] ?? 0),
                'currency' => (string) ($data['currency'] ?? 'NGN'),
                'raw' => $data,
            ];
        }

        return ['ok' => false, 'message' => 'Flutterwave payment not yet confirmed.'];
    }
}
