<?php

namespace App\Services\Billing;

use App\Models\Student;
use App\Models\Tenant;
use Carbon\CarbonImmutable;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Schema;

class BillingAccountService
{
    public function account(Tenant $tenant): Tenant
    {
        return $tenant->billingTenant();
    }

    public function memberIds(Tenant $tenant): array
    {
        $account = $this->account($tenant);
        if (!Schema::hasTable('school_group_members')) return [(int) $account->id];
        $groups = DB::table('school_group_members')->where('tenant_id', $account->id)->where('role', 'lead')->pluck('group_id');
        return $groups->isEmpty() ? [(int) $account->id]
            : DB::table('school_group_members')->whereIn('group_id', $groups)->pluck('tenant_id')->push($account->id)->unique()->map(fn ($id) => (int) $id)->all();
    }

    public function activeCount(Tenant $tenant, bool $lock = false): int
    {
        $query = Student::withoutTenantScope()->whereIn('tenant_id', $this->memberIds($tenant))->where('status', Student::STATUS_ACTIVE);
        return $lock ? $query->lockForUpdate()->get(['id'])->count() : $query->count();
    }

    public function current(Tenant $tenant): ?object
    {
        return DB::table('subscription_periods')->where('tenant_id', $this->account($tenant)->id)
            ->whereNull('reversed_at')->where('starts_at', '<=', now())->where('ends_at', '>', now())
            ->orderByDesc('starts_at')->first();
    }

    public function synchronize(Tenant $tenant): Tenant
    {
        return DB::transaction(function () use ($tenant) {
            $account = Tenant::lockForUpdate()->findOrFail($this->account($tenant)->id);
            $hasPeriods = DB::table('subscription_periods')->where('tenant_id', $account->id)->exists();
            // Preserve the existing paid entitlement exactly once; do not invent a payment.
            if (!$hasPeriods && $account->subscription_expires_at && (int) $account->students_capacity > 50) {
                $end = CarbonImmutable::parse($account->subscription_expires_at)->startOfDay()->addDay();
                DB::table('subscription_periods')->insert([
                    'tenant_id' => $account->id, 'invoice_id' => null,
                    'starts_at' => $end->subDays(112)->min(CarbonImmutable::now()->startOfDay()), 'ends_at' => $end,
                    'capacity' => $account->students_capacity, 'billing_cycle' => 'legacy', 'legacy' => true,
                    'created_at' => now(), 'updated_at' => now(),
                ]);
                $hasPeriods = true;
            }
            $current = $this->current($account);
            $latest = DB::table('subscription_periods')->where('tenant_id', $account->id)->whereNull('reversed_at')->orderByDesc('ends_at')->first();
            $capacity = $current ? (int) $current->capacity : 50;
            // Keep the latest expiry visible even after it expires; current capacity is never inherited from an old period.
            if ($hasPeriods) {
                $expiry = $latest ? CarbonImmutable::parse($latest->ends_at)->subSecond()->toDateString() : null;
                if ((int)$account->students_capacity !== $capacity || $account->subscription_expires_at?->toDateString() !== $expiry) $account->forceFill(['students_capacity' => $capacity, 'subscription_expires_at' => $expiry])->save();
            }
            return $account;
        });
    }

    public function summary(Tenant $tenant): array
    {
        $account = $this->synchronize($tenant);
        $current = $this->current($account);
        $active = $this->activeCount($account);
        $capacity = $current ? (int) $current->capacity : 50;
        $upcoming = DB::table('subscription_periods')->where('tenant_id', $account->id)->whereNull('reversed_at')->where('starts_at', '>', now())->orderBy('starts_at')->first();
        return [
            'billing_account_id' => (int) $account->id, 'billing_account_name' => $account->name,
            'student_limit' => 50, 'all_features' => true,
            'campus_ids' => $this->memberIds($account), 'active_students' => $active, 'students_capacity' => $capacity,
            'remaining_slots' => max(0, $capacity - $active), 'over_capacity' => max(0, $active - $capacity),
            'payment_required' => $active >= $capacity || ($active > 50 && !$current),
            'state' => $current ? 'paid' : ($active <= 50 ? 'free' : 'payment_required'),
            'period' => $current, 'upcoming_period' => $upcoming,
            'subscription_expires_at' => $current ? CarbonImmutable::parse($current->ends_at)->subSecond()->toDateString() : $account->subscription_expires_at?->toDateString(),
            'days_remaining' => $current ? (int) ceil(now()->diffInSeconds(CarbonImmutable::parse($current->ends_at), false) / 86400) : 0,
        ];
    }
}
