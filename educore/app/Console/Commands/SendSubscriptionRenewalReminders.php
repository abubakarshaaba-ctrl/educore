<?php
namespace App\Console\Commands;
use Illuminate\Console\Command;
use App\Services\Billing\BillingMaintenanceService;
class SendSubscriptionRenewalReminders extends Command
{
    protected $signature = 'tenants:send-renewal-reminders';
    protected $description = 'Queue deduplicated renewal reminders, including thresholds missed during downtime.';
    public function handle(BillingMaintenanceService $billing): int
    {
        $this->info($billing->enqueueReminders().' reminder(s) queued.');
        $billing->deliver();
        return self::SUCCESS;
    }
}
