<?php

namespace App\Services\Billing;

use App\Models\Tenant;
use App\Notifications\Tenant\SubscriptionBillingNotification;
use Carbon\CarbonImmutable;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Notification;

class BillingMaintenanceService
{
    public function __construct(private BillingAccountService $accounts, private SubscriptionGatewayService $gateways) {}

    public function enqueueReminders(): int
    {
        $queued = 0;
        $periods = DB::table('subscription_periods')->whereNull('reversed_at')->where('ends_at', '>=', now()->subDays(7))->orderBy('id')->get();
        foreach ($periods as $period) {
            $tenant = Tenant::find($period->tenant_id);
            if (!$tenant || !in_array($tenant->status, [Tenant::STATUS_ACTIVE, Tenant::STATUS_SUBSCRIPTION_EXPIRED], true) || $this->accounts->activeCount($tenant) <= 50) continue;
            // A confirmed next period already covers renewal; do not send renewal demands for this one.
            if (DB::table('subscription_periods')->where('tenant_id', $tenant->id)->whereNull('reversed_at')->where('starts_at', $period->ends_at)->exists()) continue;
            $days = (int) ceil(now()->diffInSeconds(CarbonImmutable::parse($period->ends_at), false) / 86400);
            $due = array_values(array_filter([30,14,7,3,1,0], fn ($threshold) => $days <= $threshold));
            if (!$due) continue;
            $threshold = min($due);
            $queued += DB::table('subscription_billing_outbox')->insertOrIgnore([
                'tenant_id' => $tenant->id, 'event_key' => 'reminder:'.$period->id.':'.$threshold, 'type' => 'renewal_reminder',
                'payload' => json_encode(['period_id' => $period->id, 'days_remaining' => $days, 'paid_through' => CarbonImmutable::parse($period->ends_at)->subSecond()->format('d M Y')]),
                'available_at' => now(), 'created_at' => now(), 'updated_at' => now(),
            ]);
        }
        return $queued;
    }

    public function reconcile(int $limit = 100): array
    {
        $result = ['applied' => 0, 'pending' => 0, 'review' => 0];
        $urgent = DB::table('subscription_billing_outbox')->where('type','verify_payment')->whereNull('sent_at')->pluck('payload')->map(fn($payload)=>json_decode($payload,true)['reference']??null)->filter()->all();
        $attempts = DB::table('subscription_payment_attempts')->whereIn('gateway', ['paystack','monnify'])
            ->whereNull('applied_at')->where('status','!=','refunded')->where(fn($q)=>$q->whereNotIn('status',['cancelled','failed'])->orWhereIn('reference',$urgent))
            ->where(fn ($q) => $q->whereNull('last_checked_at')->orWhere('last_checked_at', '<=', now()->subMinutes(5)))
            ->orderBy('last_checked_at')->orderBy('id')->limit($limit)->get();
        foreach ($attempts as $attempt) {
            try {
                $ok = $this->gateways->verify($attempt->reference);
                $result[$ok ? 'applied' : 'pending']++;
                if ($ok) DB::table('subscription_billing_outbox')->where('event_key', 'verify:'.$attempt->id)->update(['sent_at' => now(), 'updated_at' => now()]);
            } catch (\Throwable $e) {
                $message = $e instanceof \Illuminate\Validation\ValidationException ? implode(' ', array_merge(...array_values($e->errors()))) : 'Provider or reconciliation error; retry or review required.';
                DB::table('subscription_payment_attempts')->where('id', $attempt->id)->update(['last_error' => $message, 'last_checked_at' => now(), 'updated_at' => now()]);
                $result['review']++;
                report($e);
            }
        }
        return $result;
    }

    public function deliver(int $limit = 100): int
    {
        $ids = DB::table('subscription_billing_outbox')->whereNull('sent_at')->where('available_at', '<=', now())
            ->whereIn('type', ['renewal_reminder','payment_confirmed','referral_commission'])->orderBy('id')->limit($limit)->pluck('id');
        $sent = 0;
        foreach ($ids as $id) {
            try {
                $sent += DB::transaction(function () use ($id) {
                    $event = DB::table('subscription_billing_outbox')->where('id', $id)->lockForUpdate()->first();
                    if (!$event || $event->sent_at) return 0;
                    $tenant = Tenant::findOrFail($event->tenant_id);
                    if ($event->type === 'referral_commission') {
                        $payload=json_decode($event->payload,true);
                        // Referral ledger writes and the delivery marker share this transaction.
                        \App\Http\Controllers\AgentController::recordReferralCommission($tenant->id,(float)$payload['amount']);
                        DB::table('subscription_billing_outbox')->where('id',$id)->update(['sent_at'=>now(),'last_error'=>null,'attempts'=>$event->attempts+1,'updated_at'=>now()]);
                        return 1;
                    }
                    $admins = Tenant::whereIn('id', $this->accounts->memberIds($tenant))->get()->flatMap(fn ($school) => $school->admins()->whereNotNull('email')->get())->unique('id');
                    if ($admins->isEmpty()) throw new \RuntimeException('No billing administrator email is configured.');
                    Notification::sendNow($admins, new SubscriptionBillingNotification($event->type, json_decode($event->payload, true), $tenant->name));
                    DB::table('subscription_billing_outbox')->where('id', $id)->update(['sent_at' => now(), 'last_error' => null, 'attempts' => $event->attempts + 1, 'updated_at' => now()]);
                    return 1;
                });
            } catch (\Throwable $e) {
                $attempts = (int) DB::table('subscription_billing_outbox')->where('id', $id)->value('attempts') + 1;
                DB::table('subscription_billing_outbox')->where('id', $id)->update([
                    'attempts' => $attempts, 'last_error' => 'Notification delivery failed; check mail/recipient configuration.',
                    'available_at' => now()->addMinutes(min(1440, 5 * (2 ** min($attempts, 8)))), 'updated_at' => now(),
                ]);
                report($e);
            }
        }
        return $sent;
    }
}
