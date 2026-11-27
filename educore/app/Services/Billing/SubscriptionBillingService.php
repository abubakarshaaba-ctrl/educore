<?php

namespace App\Services\Billing;

use App\Models\Tenant;
use App\Services\PricingService;
use Carbon\CarbonImmutable;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Str;
use Illuminate\Validation\ValidationException;

class SubscriptionBillingService
{
    public const CYCLES = ['termly' => ['days' => 112, 'rate_minor' => 30000], 'annual' => ['days' => 365, 'rate_minor' => 90000]];

    public function __construct(private BillingAccountService $accounts) {}

    private function fail(string $message): never
    {
        throw ValidationException::withMessages(['billing' => $message]);
    }

    public function quote(Tenant $tenant, string $operation, string $cycle, int $capacity): array
    {
        if (!isset(self::CYCLES[$cycle])) $this->fail('Choose a 112-day term or a 365-day annual subscription.');
        $account = $this->accounts->synchronize($tenant);
        $current = $this->accounts->current($account);
        $active = $this->accounts->activeCount($account);
        if ($capacity < max(51, $active) || $capacity > 1000000) $this->fail('Paid capacity must cover all active students and exceed the 50-student free limit.');
        $latest = DB::table('subscription_periods')->where('tenant_id', $account->id)->whereNull('reversed_at')->orderByDesc('ends_at')->first();
        $startOnConfirmation = false;
        if ($operation === 'top_up') {
            if (!$current) $this->fail('A current paid period is required for a top-up. Purchase or renew a subscription first.');
            if ($current->legacy && !isset(self::CYCLES[$current->billing_cycle])) $this->fail('The preserved legacy period has no verified billing cycle. Ask the superadmin to reconcile its original receipt before calculating a prorated top-up.');
            if ($capacity <= $current->capacity) $this->fail('A top-up must increase the current paid capacity.');
            if ($latest && $latest->id !== $current->id) $this->fail('A renewal is already scheduled. Review that renewal before changing current capacity.');
            $cycle = isset(self::CYCLES[$current->billing_cycle]) ? $current->billing_cycle : 'termly';
            $start = CarbonImmutable::now()->startOfDay();
            $end = CarbonImmutable::parse($current->ends_at);
            $remaining = max(1, (int) ceil(now()->diffInSeconds($end, false) / 86400));
            $remaining = min(self::CYCLES[$cycle]['days'], $remaining);
            $amount = (int) ceil(($capacity - $current->capacity) * PricingService::cycleRateMinor($cycle) * $remaining / self::CYCLES[$cycle]['days']);
            $before = (int) $current->capacity;
            $periodId = (int) $current->id;
        } elseif (in_array($operation, ['initial', 'renewal'], true)) {
            if ($operation === 'initial' && $current) $this->fail('Use a top-up or renewal for an existing paid subscription.');
            $start = $latest && CarbonImmutable::parse($latest->ends_at)->isFuture()
                ? CarbonImmutable::parse($latest->ends_at) : CarbonImmutable::now()->startOfDay();
            $startOnConfirmation = !$latest || CarbonImmutable::parse($latest->ends_at)->lessThanOrEqualTo(now());
            $end = $start->addDays(self::CYCLES[$cycle]['days']);
            $amount = $capacity * PricingService::cycleRateMinor($cycle);
            $before = $current ? (int) $current->capacity : 50;
            $periodId = null;
            $operation = $current || $latest ? 'renewal' : 'initial';
        } else $this->fail('Choose initial purchase, renewal, or capacity top-up.');

        return [
            'tenant_id' => (int) $account->id, 'operation' => $operation, 'billing_cycle' => $cycle,
            'student_count' => $capacity, 'capacity_before' => $before, 'amount_minor' => $amount, 'currency' => 'NGN',
            'subscription_period_id' => $periodId, 'period_starts_at' => $start->toDateTimeString(),
            'period_ends_at' => $end->toDateTimeString(), 'start_on_confirmation' => $startOnConfirmation,
        ];
    }

    public function hash(array|object $terms): string
    {
        $terms = (array) $terms;
        $values = [];
        foreach (['tenant_id', 'operation', 'billing_cycle', 'student_count', 'capacity_before', 'amount_minor', 'currency', 'subscription_period_id', 'period_starts_at', 'period_ends_at', 'start_on_confirmation'] as $key) {
            $values[$key] = isset($terms[$key]) ? ($key === 'start_on_confirmation' ? (string) (int) $terms[$key] : (string) $terms[$key]) : null;
        }
        return hash('sha256', json_encode($values, JSON_THROW_ON_ERROR));
    }

    public function createInvoice(Tenant $tenant, string $operation, string $cycle, int $capacity, string $key): object
    {
        if (!preg_match('/^[A-Za-z0-9_-]{8,80}$/', $key)) $this->fail('A valid purchase idempotency key is required.');
        return DB::transaction(function () use ($tenant, $operation, $cycle, $capacity, $key) {
            $account = Tenant::lockForUpdate()->findOrFail($this->accounts->account($tenant)->id);
            $purchaseKey = $account->id.':'.$key;
            $existing = DB::table('platform_invoices')->where('purchase_key', $purchaseKey)->first();
            if ($existing) {
                $sameOperation = $existing->operation === $operation || ($operation === 'initial' && $existing->operation === 'renewal');
                if (!$sameOperation || ($operation !== 'top_up' && $existing->billing_cycle !== $cycle) || (int) $existing->student_count !== $capacity) $this->fail('This purchase key was already used for different terms.');
                return $existing;
            }
            $pending = DB::table('platform_invoices')->where('tenant_id', $account->id)->whereIn('status', ['pending','overdue'])->lockForUpdate()->first();
            if ($pending) $this->fail('An unpaid invoice already exists. Pay it, or cancel it after any in-flight payment has been reconciled.');
            $terms = $this->quote($account, $operation, $cycle, $capacity);
            $id = DB::table('platform_invoices')->insertGetId($terms + [
                'invoice_number' => 'INV-'.strtoupper(Str::random(12)), 'plan_id' => null,
                'amount' => $terms['amount_minor'] / 100, 'terms_hash' => $this->hash($terms),
                'purchase_key' => $purchaseKey, 'status' => 'pending', 'due_date' => now()->addDays(7)->toDateString(),
                'notes' => 'Immutable '.$terms['operation'].' quote; capacity and dates activate after confirmed payment.',
                'created_at' => now(), 'updated_at' => now(),
            ]);
            return DB::table('platform_invoices')->find($id);
        });
    }

    public function attempt(int $invoiceId, string $gateway): object
    {
        if (!in_array($gateway, ['paystack','monnify','bank_transfer'], true)) $this->fail('Unsupported payment provider.');
        $accountId = DB::table('platform_invoices')->where('id', $invoiceId)->value('tenant_id');
        return DB::transaction(function () use ($invoiceId, $gateway, $accountId) {
            Tenant::lockForUpdate()->findOrFail($accountId);
            $invoice = DB::table('platform_invoices')->where('id', $invoiceId)->lockForUpdate()->first();
            $this->assertPayable($invoice);
            $existing = DB::table('subscription_payment_attempts')->where('invoice_id', $invoiceId)->whereIn('status', ['created','pending','submitted','verified'])->orderByDesc('id')->first();
            if ($existing) {
                if ($existing->gateway !== $gateway) $this->fail('A payment attempt is already in progress. Reconcile or cancel that attempt before changing payment method.');
                return $existing;
            }
            $mode = $gateway === 'bank_transfer' ? 'manual' : app(SubscriptionGatewayService::class)->mode($gateway);
            $id = DB::table('subscription_payment_attempts')->insertGetId([
                'invoice_id' => $invoiceId, 'tenant_id' => $invoice->tenant_id, 'reference' => 'SUB-'.strtoupper(Str::random(24)),
                'gateway' => $gateway, 'provider_mode' => $mode, 'amount_minor' => $invoice->amount_minor,
                'currency' => $invoice->currency, 'terms_hash' => $invoice->terms_hash,
                'status' => 'created', 'created_at' => now(), 'updated_at' => now(),
            ]);
            DB::table('platform_invoices')->where('id', $invoiceId)->update(['frozen_at' => now(), 'updated_at' => now()]);
            return DB::table('subscription_payment_attempts')->find($id);
        });
    }

    public function assertPayable(?object $invoice): void
    {
        if (!$invoice || !in_array($invoice->status, ['pending','overdue'], true) || $invoice->reversed_at) $this->fail('This invoice is not payable.');
        if (!$invoice->terms_hash || !$invoice->amount_minor || !hash_equals($invoice->terms_hash, $this->hash($invoice))) $this->fail('Invoice terms need reconciliation before payment.');
        if ($invoice->operation === 'top_up' && CarbonImmutable::parse($invoice->period_ends_at)->isPast()) $this->fail('This top-up period has ended. Create a renewal instead.');
    }

    public function submitTransfer(int $invoiceId, string $reference): object
    {
        if (strlen(trim($reference)) < 3) $this->fail('Provide the bank transfer reference.');
        $attempt = $this->attempt($invoiceId, 'bank_transfer');
        return DB::transaction(function () use ($attempt, $reference) {
            $locked = DB::table('subscription_payment_attempts')->where('id', $attempt->id)->lockForUpdate()->first();
            if ($locked->evidence_reference && $locked->evidence_reference !== trim($reference)) $this->fail('A submitted transfer reference cannot be overwritten. Ask the platform administrator to review it.');
            DB::table('subscription_payment_attempts')->where('id', $attempt->id)->update(['evidence_reference' => trim($reference), 'status' => 'submitted', 'updated_at' => now()]);
            DB::table('platform_invoices')->where('id', $attempt->invoice_id)->update(['payment_method' => 'bank_transfer', 'payment_ref' => trim($reference), 'updated_at' => now()]);
            return DB::table('subscription_payment_attempts')->find($attempt->id);
        });
    }

    public function confirmTransfer(int $attemptId, int $actorId, string $reference, string $reason): Tenant
    {
        if (!$actorId || strlen(trim($reference)) < 3 || strlen(trim($reason)) < 10) $this->fail('Payment confirmation requires an administrator, a receipt/reference, and an evidence note of at least 10 characters.');
        return DB::transaction(function () use ($attemptId, $actorId, $reference, $reason) {
            $attempt = DB::table('subscription_payment_attempts')->find($attemptId);
            if (!$attempt || $attempt->gateway !== 'bank_transfer') $this->fail('Only a submitted bank transfer can be confirmed manually.');
            Tenant::lockForUpdate()->findOrFail($attempt->tenant_id);
            $attempt = DB::table('subscription_payment_attempts')->where('id', $attemptId)->lockForUpdate()->first();
            if ($attempt->applied_at) return Tenant::findOrFail($attempt->tenant_id);
            if ($attempt->status !== 'submitted' || $attempt->evidence_reference !== trim($reference)) $this->fail('The confirmed bank reference must match the school\'s submitted reference.');
            DB::table('subscription_payment_attempts')->where('id', $attemptId)->update([
                'status' => 'verified', 'verified_at' => now(), 'verified_amount_minor' => $attempt->amount_minor,
                'verified_currency' => $attempt->currency, 'confirmed_by' => $actorId,
                'confirmation_reason' => trim($reason), 'updated_at' => now(),
            ]);
            return $this->settleAttempt($attemptId);
        });
    }

    public function settleAttempt(int $attemptId): Tenant
    {
        $snapshot = DB::table('subscription_payment_attempts')->find($attemptId);
        if (!$snapshot) $this->fail('Payment attempt not found.');
        return DB::transaction(function () use ($snapshot) {
            $tenant = Tenant::lockForUpdate()->findOrFail($snapshot->tenant_id);
            $invoice = DB::table('platform_invoices')->where('id', $snapshot->invoice_id)->lockForUpdate()->first();
            $attempt = DB::table('subscription_payment_attempts')->where('id', $snapshot->id)->lockForUpdate()->first();
            if ($attempt->applied_at) return $this->accounts->synchronize($tenant);
            if ($attempt->refunded_at || $attempt->status === 'refunded') $this->fail('This payment was refunded and cannot activate entitlement.');
            $this->assertPayable($invoice);
            if ($attempt->status !== 'verified' || !$attempt->verified_at
                || (int) $attempt->verified_amount_minor < (int) $invoice->amount_minor
                || $attempt->verified_currency !== $invoice->currency
                || !hash_equals($invoice->terms_hash, $attempt->terms_hash)
                || (int) $attempt->amount_minor !== (int) $invoice->amount_minor) $this->fail('Verified payment does not match the immutable invoice terms.');
            $this->accounts->synchronize($tenant);
            $effectiveStart = $invoice->start_on_confirmation ? CarbonImmutable::now()->startOfDay()->toDateTimeString() : $invoice->period_starts_at;
            $effectiveEnd = $invoice->start_on_confirmation ? CarbonImmutable::parse($effectiveStart)->addDays(self::CYCLES[$invoice->billing_cycle]['days'])->toDateTimeString() : $invoice->period_ends_at;
            if ($invoice->operation === 'top_up') {
                $period = DB::table('subscription_periods')->where('id', $invoice->subscription_period_id)->lockForUpdate()->first();
                if (!$period || $period->reversed_at || CarbonImmutable::parse($period->ends_at)->lessThanOrEqualTo(now())
                    || (int) $period->capacity !== (int) $invoice->capacity_before) $this->fail('This verified top-up needs administrator review because its paid period or capacity has changed.');
                DB::table('subscription_periods')->where('id', $period->id)->update(['capacity' => $invoice->student_count, 'updated_at' => now()]);
                $periodId = $period->id;
            } else {
                $overlap = DB::table('subscription_periods')->where('tenant_id', $tenant->id)->whereNull('reversed_at')
                    ->where('starts_at', '<', $effectiveEnd)->where('ends_at', '>', $effectiveStart)->exists();
                if ($overlap) $this->fail('This verified renewal overlaps another paid period and needs administrator review.');
                $periodId = DB::table('subscription_periods')->insertGetId([
                    'tenant_id' => $tenant->id, 'invoice_id' => $invoice->id, 'starts_at' => $effectiveStart,
                    'ends_at' => $effectiveEnd, 'capacity' => $invoice->student_count,
                    'billing_cycle' => $invoice->billing_cycle, 'legacy' => false, 'created_at' => now(), 'updated_at' => now(),
                ]);
            }
            DB::table('platform_payments')->insert([
                'tenant_id' => $tenant->id, 'subscription_id' => null, 'invoice_id' => $invoice->id,
                'subscription_attempt_id' => $attempt->id, 'reference' => $attempt->reference,
                'amount' => $attempt->verified_amount_minor / 100, 'currency' => $invoice->currency, 'status' => 'confirmed',
                'payment_method' => $attempt->gateway, 'confirmed_by' => $attempt->confirmed_by,
                'description' => 'Invoice '.$invoice->invoice_number.' '.$invoice->operation,
                'paid_at' => $attempt->verified_at, 'created_at' => now(), 'updated_at' => now(),
            ]);
            DB::table('subscription_entitlement_events')->insert([
                'tenant_id' => $tenant->id, 'invoice_id' => $invoice->id, 'attempt_id' => $attempt->id, 'period_id' => $periodId,
                'operation' => $invoice->operation, 'capacity_before' => $invoice->capacity_before, 'capacity_after' => $invoice->student_count,
                'starts_at' => $effectiveStart, 'ends_at' => $effectiveEnd,
                'actor_id' => $attempt->confirmed_by, 'reason' => $attempt->confirmation_reason, 'created_at' => now(),
            ]);
            DB::table('platform_invoices')->where('id', $invoice->id)->update(['status' => 'paid', 'paid_at' => now(), 'payment_ref' => $attempt->reference, 'payment_method' => $attempt->gateway, 'updated_at' => now()]);
            DB::table('subscription_payment_attempts')->where('id', $attempt->id)->update(['status' => 'applied', 'applied_at' => now(), 'last_error' => null, 'updated_at' => now()]);
            DB::table('subscription_billing_outbox')->insertOrIgnore([
                'tenant_id' => $tenant->id, 'event_key' => 'payment:'.$attempt->id, 'type' => 'payment_confirmed',
                'payload' => json_encode(['invoice_id' => $invoice->id, 'attempt_id' => $attempt->id, 'amount' => $invoice->amount_minor / 100]),
                'available_at' => now(), 'created_at' => now(), 'updated_at' => now(),
            ]);
            DB::table('subscription_billing_outbox')->insertOrIgnore([
                'tenant_id' => $tenant->id, 'event_key' => 'commission:'.$attempt->id, 'type' => 'referral_commission',
                'payload' => json_encode(['invoice_id'=>$invoice->id,'attempt_id'=>$attempt->id,'amount'=>$invoice->amount_minor/100]),
                'available_at'=>now(),'created_at'=>now(),'updated_at'=>now(),
            ]);
            if ($attempt->verified_amount_minor > $invoice->amount_minor) DB::table('subscription_billing_outbox')->insertOrIgnore([
                'tenant_id'=>$tenant->id,'event_key'=>'overpayment:'.$attempt->id,'type'=>'reversal_review',
                'payload'=>json_encode(['attempt_id'=>$attempt->id,'overpayment_minor'=>$attempt->verified_amount_minor-$invoice->amount_minor,'reason'=>'Verified provider amount exceeds invoice; review the extra funds for refund.']),
                'available_at'=>now(),'created_at'=>now(),'updated_at'=>now(),
            ]);
            // Payment settlement never clears a school suspension imposed by an administrator.
            if ($tenant->status === Tenant::STATUS_SUBSCRIPTION_EXPIRED) $tenant->forceFill(['status' => Tenant::STATUS_ACTIVE])->save();
            return $this->accounts->synchronize($tenant);
        }, 3);
    }

    public function cancel(int $invoiceId, int $actorId, string $reason): void
    {
        DB::transaction(function () use ($invoiceId, $actorId, $reason) {
            $invoice = DB::table('platform_invoices')->find($invoiceId);
            if (!$invoice) $this->fail('Invoice not found.');
            Tenant::lockForUpdate()->findOrFail($invoice->tenant_id);
            $invoice = DB::table('platform_invoices')->where('id', $invoiceId)->lockForUpdate()->first();
            if (!in_array($invoice->status, ['pending','overdue'], true) || strlen(trim($reason)) < 10) $this->fail('Only an unpaid invoice can be cancelled, with a reason.');
            if (!$invoice->terms_hash && (filled($invoice->payment_reference ?? null) || filled($invoice->payment_ref))) $this->fail('A legacy payment reference exists. Reconcile that payment before cancelling the invoice.');
            if (DB::table('subscription_payment_attempts')->where('invoice_id', $invoiceId)->whereNotIn('status', ['failed','cancelled','refunded'])->exists()) $this->fail('Reconcile the in-flight payment before cancelling this invoice.');
            DB::table('platform_invoices')->where('id', $invoiceId)->update(['status' => 'cancelled', 'cancellation_reason' => $reason, 'updated_at' => now()]);
            DB::table('subscription_entitlement_events')->insert([
                'tenant_id' => $invoice->tenant_id, 'invoice_id' => $invoiceId, 'operation' => 'invoice_cancelled',
                'capacity_before' => $invoice->capacity_before ?? 50, 'capacity_after' => $invoice->capacity_before ?? 50,
                'actor_id' => $actorId, 'reason' => $reason, 'created_at' => now(),
            ]);
        });
    }

    public function reverse(int $eventId, int $actorId, string $evidence, string $reason): void
    {
        if (!$actorId || strlen(trim($evidence)) < 3 || strlen(trim($reason)) < 10) $this->fail('A confirmed external refund/chargeback reference and reason are required. This operation does not transfer money.');
        DB::transaction(function () use ($eventId, $actorId, $evidence, $reason) {
            $event = DB::table('subscription_entitlement_events')->find($eventId);
            if (!$event || !in_array($event->operation, ['initial','renewal','top_up','legacy_reconciled'], true)) $this->fail('Only a paid entitlement can be reversed.');
            $tenant = Tenant::lockForUpdate()->findOrFail($event->tenant_id);
            if (DB::table('subscription_entitlement_events')->where('reversal_of_id', $eventId)->exists()) return;
            $period = DB::table('subscription_periods')->where('id', $event->period_id)->lockForUpdate()->first();
            if ($event->operation === 'top_up') {
                $after = max(50, $period->capacity - ($event->capacity_after - $event->capacity_before));
                DB::table('subscription_periods')->where('id', $period->id)->update(['capacity' => $after, 'updated_at' => now()]);
            } else {
                if (DB::table('subscription_entitlement_events')->where('period_id', $period->id)->where('operation', 'top_up')->whereNotIn('id', DB::table('subscription_entitlement_events')->whereNotNull('reversal_of_id')->select('reversal_of_id'))->exists()) $this->fail('Reverse this period\'s top-up payments before reversing the base subscription.');
                $after = 50;
                DB::table('subscription_periods')->where('id', $period->id)->update(['reversed_at' => now(), 'updated_at' => now()]);
            }
            DB::table('subscription_entitlement_events')->insert([
                'tenant_id' => $tenant->id, 'invoice_id' => $event->invoice_id, 'period_id' => $period->id,
                'reversal_of_id' => $event->id, 'operation' => 'reversal', 'capacity_before' => $period->capacity, 'capacity_after' => $after,
                'actor_id' => $actorId, 'evidence_reference' => trim($evidence), 'reason' => $reason, 'created_at' => now(),
            ]);
            DB::table('platform_invoices')->where('id', $event->invoice_id)->update(['reversed_at' => now(), 'updated_at' => now()]);
            $payment=DB::table('platform_payments')->where('invoice_id',$event->invoice_id)->first();
            if($payment)DB::table('platform_payments')->where('id',$payment->id)->update(['reversed_at'=>now(),'refunded_amount'=>$payment->amount,'updated_at'=>now()]);
            $this->accounts->synchronize($tenant);
        });
    }

    /** Explicit, evidence-backed repair of pre-ledger invoices; never infer a second grant from a paid flag. */
    public function reconcileLegacy(int $invoiceId, int $actorId, string $reference, string $reason, string $startDate, string $endDate, int $capacity, ?int $legacyPeriodId = null): void
    {
        if (!$actorId || strlen(trim($reference)) < 3 || strlen(trim($reason)) < 20) $this->fail('Legacy repair requires verified funds, the original receipt/reference and a detailed evidence note.');
        DB::transaction(function () use ($invoiceId, $actorId, $reference, $reason, $startDate, $endDate, $capacity, $legacyPeriodId) {
            $invoice = DB::table('platform_invoices')->find($invoiceId);
            if (!$invoice) $this->fail('Invoice not found.');
            $tenant = Tenant::lockForUpdate()->findOrFail($invoice->tenant_id);
            $invoice = DB::table('platform_invoices')->where('id', $invoiceId)->lockForUpdate()->first();
            if (DB::table('subscription_entitlement_events')->where('invoice_id', $invoiceId)->where('operation', 'legacy_reconciled')->exists()) return;
            if ($invoice->terms_hash || $invoice->status === 'cancelled') $this->fail('Only a pre-ledger, non-cancelled invoice can use legacy reconciliation.');
            $start = CarbonImmutable::parse($startDate)->startOfDay(); $end = CarbonImmutable::parse($endDate)->startOfDay()->addDay();
            $days = (int) $start->diffInDays($end, false);
            if (!isset(self::CYCLES[$invoice->billing_cycle]) || ($days !== self::CYCLES[$invoice->billing_cycle]['days'] && !($invoice->billing_cycle === 'annual' && $days === 366))) $this->fail('Use the original verified period: 112 days, 365 days, or a documented 366-day legacy annual period.');
            if ($capacity < 51 || ($invoice->student_count && $capacity !== (int) $invoice->student_count)
                || (int) round($invoice->amount * 100) < $capacity * self::CYCLES[$invoice->billing_cycle]['rate_minor']) $this->fail('The verified invoice amount must cover the capacity being granted; do not retain a larger unpaid capacity.');
            $payment = DB::table('platform_payments')->where('reference', $reference)->lockForUpdate()->first();
            if ($payment && ((int) $payment->tenant_id !== (int) $tenant->id || ($payment->invoice_id && (int) $payment->invoice_id !== $invoiceId)
                || ($payment->status !== 'confirmed') || $payment->reversed_at || (float) $payment->amount < (float) $invoice->amount)) $this->fail('The original ledger payment does not match this account and invoice.');
            if ($invoice->status === 'paid' && !$payment) $this->fail('A paid legacy invoice must be matched to its original confirmed ledger reference; do not record a second payment.');
            if ($payment && !$payment->invoice_id && $invoice->payment_ref !== $reference && !str_contains((string) $payment->description, $invoice->invoice_number)) $this->fail('The original payment is not linked to this invoice.');
            $this->accounts->synchronize($tenant);
            $period = $legacyPeriodId ? DB::table('subscription_periods')->where('id', $legacyPeriodId)->where('tenant_id', $tenant->id)->where('legacy', true)->whereNull('reversed_at')->lockForUpdate()->first() : null;
            if ($legacyPeriodId && !$period) $this->fail('Choose a preserved legacy period belonging to this account.');
            $overlap = DB::table('subscription_periods')->where('tenant_id', $tenant->id)->whereNull('reversed_at')->where('starts_at','<',$end)->where('ends_at','>',$start);
            if ($period) $overlap->where('id','!=',$period->id);
            if ($overlap->exists()) $this->fail('This would overlap existing paid access. Link the preserved legacy period rather than granting a second period.');
            $before = $period ? (int) $period->capacity : 50;
            if ($period) {
                $periodId = $period->id;
                DB::table('subscription_periods')->where('id',$periodId)->update(['invoice_id'=>$invoiceId,'capacity'=>$capacity,'starts_at'=>$start,'ends_at'=>$end,'billing_cycle'=>$invoice->billing_cycle,'legacy'=>false,'updated_at'=>now()]);
            } else $periodId = DB::table('subscription_periods')->insertGetId(['tenant_id'=>$tenant->id,'invoice_id'=>$invoiceId,'starts_at'=>$start,'ends_at'=>$end,'capacity'=>$capacity,'billing_cycle'=>$invoice->billing_cycle,'legacy'=>false,'created_at'=>now(),'updated_at'=>now()]);
            $attemptId = DB::table('subscription_payment_attempts')->insertGetId([
                'invoice_id'=>$invoiceId,'tenant_id'=>$tenant->id,'reference'=>$payment ? $payment->reference : 'SUB-LEGACY-'.strtoupper(Str::random(20)),
                'gateway'=>'bank_transfer','provider_mode'=>'manual','status'=>'applied','amount_minor'=>(int)round($invoice->amount*100),'currency'=>'NGN',
                'terms_hash'=>hash('sha256','legacy:'.$invoiceId.':'.$reference),'verified_amount_minor'=>(int)round($invoice->amount*100),'verified_currency'=>'NGN',
                'verified_at'=>$payment?->paid_at ?: now(),'applied_at'=>now(),'confirmed_by'=>$actorId,'evidence_reference'=>$reference,
                'confirmation_reason'=>'Legacy reconciliation: '.$reason,'created_at'=>now(),'updated_at'=>now(),
            ]);
            if ($payment) DB::table('platform_payments')->where('id',$payment->id)->update(['invoice_id'=>$invoiceId,'subscription_attempt_id'=>$attemptId,'updated_at'=>now()]);
            else DB::table('platform_payments')->insert([
                'tenant_id'=>$tenant->id,'subscription_id'=>null,'invoice_id'=>$invoiceId,'subscription_attempt_id'=>$attemptId,
                'reference'=>DB::table('subscription_payment_attempts')->where('id',$attemptId)->value('reference'),'amount'=>$invoice->amount,'currency'=>'NGN','status'=>'confirmed',
                'payment_method'=>'bank_transfer','confirmed_by'=>$actorId,'description'=>'Verified legacy invoice '.$invoice->invoice_number,
                'paid_at'=>now(),'created_at'=>now(),'updated_at'=>now(),
            ]);
            DB::table('platform_invoices')->where('id',$invoiceId)->update(['status'=>'paid','paid_at'=>$invoice->paid_at ?: now(),'operation'=>'legacy_reconciled','subscription_period_id'=>$periodId,'capacity_before'=>$before,'student_count'=>$capacity,'amount_minor'=>(int)round($invoice->amount*100),'currency'=>'NGN','period_starts_at'=>$start,'period_ends_at'=>$end,'frozen_at'=>now(),'terms_hash'=>hash('sha256','legacy:'.$invoiceId.':'.$reference),'updated_at'=>now()]);
            DB::table('subscription_entitlement_events')->insert(['tenant_id'=>$tenant->id,'invoice_id'=>$invoiceId,'attempt_id'=>$attemptId,'period_id'=>$periodId,'operation'=>'legacy_reconciled','capacity_before'=>$before,'capacity_after'=>$capacity,'starts_at'=>$start,'ends_at'=>$end,'actor_id'=>$actorId,'evidence_reference'=>$reference,'reason'=>$reason,'created_at'=>now()]);
            if ($tenant->status === Tenant::STATUS_SUBSCRIPTION_EXPIRED) $tenant->forceFill(['status'=>Tenant::STATUS_ACTIVE])->save();
            $this->accounts->synchronize($tenant);
        });
    }

    /** Record funds returned externally when no entitlement was granted, or only an overpayment was returned. */
    public function recordRefund(int $attemptId, int $actorId, string $reference, string $reason): void
    {
        if(!$actorId||strlen(trim($reference))<3||strlen(trim($reason))<20)$this->fail('A confirmed external refund reference and detailed evidence are required.');
        DB::transaction(function()use($attemptId,$actorId,$reference,$reason){
            $attempt=DB::table('subscription_payment_attempts')->find($attemptId);if(!$attempt)$this->fail('Payment attempt not found.');
            $tenant=Tenant::lockForUpdate()->findOrFail($attempt->tenant_id);
            $attempt=DB::table('subscription_payment_attempts')->where('id',$attemptId)->lockForUpdate()->first();
            if($attempt->refunded_at)return;
            if(!$attempt->verified_at)$this->fail('Verify the original charge before recording a refund.');
            $amount=$attempt->applied_at ? max(0,$attempt->verified_amount_minor-$attempt->amount_minor) : $attempt->verified_amount_minor;
            if($amount<=0)$this->fail('Use the entitlement reversal action for a fully applied subscription payment.');
            $payment=DB::table('platform_payments')->where('subscription_attempt_id',$attemptId)->first();
            if($payment&&$payment->reversed_at)$this->fail('This payment already has a full entitlement reversal.');
            DB::table('subscription_payment_attempts')->where('id',$attemptId)->update([
                'refunded_at'=>now(),'refund_reference'=>trim($reference),'refunded_minor'=>$amount,
                'status'=>$attempt->applied_at?'applied':'refunded','last_error'=>null,'updated_at'=>now(),
            ]);
            if($payment)DB::table('platform_payments')->where('id',$payment->id)->update(['refunded_amount'=>$amount/100,'updated_at'=>now()]);
            $capacity=$this->accounts->summary($tenant)['students_capacity'];
            DB::table('subscription_entitlement_events')->insert([
                'tenant_id'=>$tenant->id,'invoice_id'=>$attempt->invoice_id,'operation'=>'payment_refunded',
                'capacity_before'=>$capacity,'capacity_after'=>$capacity,'amount_minor'=>$amount,'actor_id'=>$actorId,
                'evidence_reference'=>trim($reference),'reason'=>$reason,'created_at'=>now(),
            ]);
        });
    }
}
