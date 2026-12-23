<?php

namespace App\Services;

use App\Models\BankSubaccount;
use App\Models\OnlinePaymentLog;
use App\Models\PaymentTransaction;
use App\Models\StudentFeeInvoice;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Notification;
use Illuminate\Support\Str;
use RuntimeException;

class SchoolFeePaymentService
{
    /**
     * Compute multi-account split breakdown (school subaccount(s) vs platform fee)
     * in exact NGN amounts, assigning rounding remainder to the primary school account.
     */
    public function computeSubaccountSplits(int $tenantId, float $amountNgn): array
    {
        $subaccounts = BankSubaccount::query()
            ->where('tenant_id', $tenantId)
            ->where('is_active', true)
            ->orderByDesc('is_primary')
            ->get();

        if ($subaccounts->isEmpty()) {
            return [
                'gross_ngn' => round($amountNgn, 2),
                'platform_fee_ngn' => 0.0,
                'splits' => [],
            ];
        }

        $totalKobo = (int) round($amountNgn * 100);
        $allocatedKobo = 0;
        $splits = [];

        foreach ($subaccounts as $index => $sub) {
            $sharePct = (float) ($sub->percentage_share ?? 0);
            if ($sharePct <= 0) {
                continue;
            }
            $isLast = $index === $subaccounts->count() - 1;
            $subKobo = $isLast
                ? max(0, $totalKobo - $allocatedKobo)
                : (int) floor($totalKobo * ($sharePct / 100.0));
            $allocatedKobo += $subKobo;

            $splits[] = [
                'subaccount_code' => $sub->subaccount_code,
                'bank_name' => $sub->bank_name,
                'account_number' => $sub->account_number,
                'share_percent' => $sharePct,
                'amount_ngn' => round($subKobo / 100, 2),
                'amount_kobo' => $subKobo,
            ];
        }

        $platformKobo = max(0, $totalKobo - $allocatedKobo);

        return [
            'gross_ngn' => round($amountNgn, 2),
            'platform_fee_ngn' => round($platformKobo / 100, 2),
            'splits' => $splits,
        ];
    }

    /**
     * Atomically settle a verified online gateway transaction onto a student invoice.
     * Safe against duplicate webhooks, concurrent return callbacks, and currency mismatches.
     */
    public function settleOnlinePayment(
        string $reference,
        string $gateway,
        float $verifiedAmountNgn,
        string $currency = 'NGN',
        array $gatewayPayload = [],
        string $paidByName = 'Online Checkout'
    ): array {
        if (strtoupper($currency) !== 'NGN') {
            throw new RuntimeException("Unsupported payment currency: {$currency}");
        }

        return DB::transaction(function () use ($reference, $gateway, $verifiedAmountNgn, $currency, $gatewayPayload, $paidByName) {
            /** @var OnlinePaymentLog|null $log */
            $log = OnlinePaymentLog::query()
                ->where('reference', $reference)
                ->lockForUpdate()
                ->first();

            if (! $log) {
                throw new RuntimeException("Payment reference {$reference} was not found.");
            }

            if ($log->status === 'verified') {
                $existingTx = PaymentTransaction::query()->where('reference', $reference)->first();
                $invoice = StudentFeeInvoice::find($log->student_fee_invoice_id);
                return [
                    'already_settled' => true,
                    'invoice' => $invoice,
                    'transaction' => $existingTx,
                    'log' => $log,
                ];
            }

            /** @var StudentFeeInvoice|null $invoice */
            $invoice = StudentFeeInvoice::query()
                ->where('id', $log->student_fee_invoice_id)
                ->lockForUpdate()
                ->first();

            if (! $invoice) {
                throw new RuntimeException("Target fee invoice {$log->student_fee_invoice_id} missing.");
            }

            $expectedNgn = round((float) $log->amount, 2);
            if ($verifiedAmountNgn + 0.01 < $expectedNgn) {
                $log->update([
                    'status' => 'amount_mismatch',
                    'gateway_response' => $gatewayPayload,
                ]);
                throw new RuntimeException("Amount mismatch for {$reference}: expected {$expectedNgn}, received {$verifiedAmountNgn}.");
            }

            $balance = max(0.0, round((float) $invoice->total_amount - (float) $invoice->amount_paid, 2));
            if ($balance <= 0.0) {
                $log->update([
                    'status' => 'verified',
                    'verified_at' => now(),
                    'gateway_response' => $gatewayPayload,
                ]);
                return [
                    'already_settled' => true,
                    'invoice' => $invoice,
                    'transaction' => PaymentTransaction::query()->where('reference', $reference)->first(),
                    'log' => $log,
                ];
            }

            $appliedAmount = min($balance, round($verifiedAmountNgn, 2));
            $splits = $this->computeSubaccountSplits((int) $invoice->tenant_id, $appliedAmount);

            $tx = PaymentTransaction::query()->firstOrCreate(
                ['reference' => $reference],
                [
                    'tenant_id' => $invoice->tenant_id,
                    'student_fee_invoice_id' => $invoice->id,
                    'student_id' => $invoice->student_id,
                    'gateway' => $gateway,
                    'channel' => 'online',
                    'currency' => $currency,
                    'amount' => $appliedAmount,
                    'paid_by_name' => $paidByName,
                    'split_breakdown' => $splits,
                    'status' => 'confirmed',
                    'paid_at' => now(),
                ]
            );

            $newPaid = round((float) $invoice->amount_paid + $appliedAmount, 2);
            $newStatus = $newPaid + 0.01 >= (float) $invoice->total_amount ? 'paid' : 'partially_paid';

            $invoice->amount_paid = $newPaid;
            $invoice->status = $newStatus;
            $invoice->save();

            if (method_exists($invoice, 'allocatePaymentToInstallments')) {
                $invoice->allocatePaymentToInstallments($appliedAmount, $tx->id);
            }

            $log->update([
                'status' => 'verified',
                'verified_at' => now(),
                'gateway_response' => $gatewayPayload,
            ]);

            return [
                'already_settled' => false,
                'invoice' => $invoice->fresh(),
                'transaction' => $tx,
                'log' => $log->fresh(),
            ];
        });
    }

    /**
     * Record manual bursar/desk fee payment with strict Idempotency-Key deduplication,
     * overpayment prevention, and automatic installment allocation.
     */
    public function recordManualPayment(
        int $invoiceId,
        int $tenantId,
        float $amount,
        string $channel,
        string $paidByName,
        ?string $paidByPhone = null,
        ?string $idempotencyKey = null
    ): array {
        if ($amount <= 0) {
            throw new RuntimeException('Payment amount must be greater than zero.');
        }

        $dedupRef = $idempotencyKey
            ? 'MAN-' . substr(hash('sha256', "{$tenantId}:{$invoiceId}:{$idempotencyKey}"), 0, 20)
            : 'MAN-' . Str::upper(Str::random(12));

        return DB::transaction(function () use ($invoiceId, $tenantId, $amount, $channel, $paidByName, $paidByPhone, $dedupRef) {
            if ($idempotencyKey !== null) {
                $existing = PaymentTransaction::query()->where('reference', $dedupRef)->first();
                if ($existing) {
                    return [
                        'already_settled' => true,
                        'invoice' => StudentFeeInvoice::find($invoiceId),
                        'transaction' => $existing,
                    ];
                }
            }

            /** @var StudentFeeInvoice|null $invoice */
            $invoice = StudentFeeInvoice::query()
                ->where('id', $invoiceId)
                ->where('tenant_id', $tenantId)
                ->lockForUpdate()
                ->first();

            if (! $invoice) {
                throw new RuntimeException('Invoice not found for this school.');
            }

            $balance = max(0.0, round((float) $invoice->total_amount - (float) $invoice->amount_paid, 2));
            if ($balance <= 0.0) {
                throw new RuntimeException('Invoice is already fully paid.');
            }
            if ($amount > $balance + 0.01) {
                throw new RuntimeException("Payment amount exceeds outstanding balance of {$balance}.");
            }

            $tx = PaymentTransaction::create([
                'tenant_id' => $tenantId,
                'student_fee_invoice_id' => $invoice->id,
                'student_id' => $invoice->student_id,
                'reference' => $dedupRef,
                'gateway' => $channel,
                'channel' => $channel,
                'currency' => 'NGN',
                'amount' => round($amount, 2),
                'paid_by_name' => $paidByName,
                'paid_by_phone' => $paidByPhone,
                'status' => 'confirmed',
                'paid_at' => now(),
            ]);

            $newPaid = round((float) $invoice->amount_paid + $amount, 2);
            $invoice->amount_paid = $newPaid;
            $invoice->status = $newPaid + 0.01 >= (float) $invoice->total_amount ? 'paid' : 'partially_paid';
            $invoice->save();

            if (method_exists($invoice, 'allocatePaymentToInstallments')) {
                $invoice->allocatePaymentToInstallments($amount, $tx->id);
            }

            return [
                'already_settled' => false,
                'invoice' => $invoice->fresh(),
                'transaction' => $tx,
            ];
        });
    }
}
