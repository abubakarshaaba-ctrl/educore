<?php
namespace App\Console\Commands;
use App\Services\Billing\BillingMaintenanceService;
use Illuminate\Console\Command;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Schema;
class ReconcileSubscriptionBilling extends Command
{
    protected $signature = 'billing:reconcile {--limit=100}';
    protected $description = 'Re-verify retained payment attempts, enqueue missed reminders, and retry billing notification delivery.';
    public function handle(BillingMaintenanceService $billing): int
    {
        if (!Schema::hasTable('subscription_payment_attempts')) { $this->error('Run the billing migration first.'); return self::FAILURE; }
        $limit = max(1, min(1000, (int) $this->option('limit')));
        $result = $billing->reconcile($limit);
        $queued = $billing->enqueueReminders(); $sent = $billing->deliver($limit);
        DB::table('subscription_billing_outbox')->updateOrInsert(['event_key'=>'health:reconcile'],[
            'tenant_id'=>0,'type'=>'maintenance_health','payload'=>json_encode($result+['reminders_queued'=>$queued,'notifications_sent'=>$sent]),
            'available_at'=>now(),'sent_at'=>now(),'created_at'=>now(),'updated_at'=>now(),
        ]);
        $this->info(json_encode($result + ['reminders_queued' => $queued, 'notifications_sent' => $sent]));
        $held = DB::table('subscription_payment_attempts')->whereNotNull('verified_at')->whereNull('applied_at')->count();
        if ($held) $this->warn($held.' verified payment(s) require entitlement review.');
        return self::SUCCESS;
    }
}
