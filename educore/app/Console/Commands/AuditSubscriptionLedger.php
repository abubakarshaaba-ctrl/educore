<?php
namespace App\Console\Commands;
use Illuminate\Console\Command;
use Illuminate\Support\Facades\DB;
class AuditSubscriptionLedger extends Command
{
    protected $signature = 'billing:audit';
    protected $description = 'Read-only report of legacy invoices, paid invoices missing ledger events, and verified payments awaiting application.';
    public function handle(): int
    {
        $rows = [];
        foreach (DB::table('platform_invoices')->whereNull('terms_hash')->get(['id','invoice_number','tenant_id','status']) as $invoice) $rows[] = [$invoice->id,$invoice->tenant_id,$invoice->invoice_number,'legacy_terms_review'];
        foreach (DB::table('platform_invoices as i')->where('i.status','paid')->whereNotExists(fn ($q) => $q->selectRaw('1')->from('subscription_entitlement_events as e')->whereColumn('e.invoice_id','i.id')->whereIn('e.operation',['initial','renewal','top_up','legacy_reconciled']))->get(['i.id','i.tenant_id','i.invoice_number']) as $invoice) $rows[] = [$invoice->id,$invoice->tenant_id,$invoice->invoice_number,'paid_without_entitlement_event'];
        foreach (DB::table('subscription_payment_attempts')->whereNotNull('verified_at')->whereNull('applied_at')->whereNull('refunded_at')->get(['invoice_id','tenant_id','reference']) as $attempt) $rows[] = [$attempt->invoice_id,$attempt->tenant_id,$attempt->reference,'verified_not_applied'];
        if (\Illuminate\Support\Facades\Schema::hasTable('school_group_members')) {
            foreach (DB::table('school_group_members as m')->join('tenants as t','t.id','=','m.tenant_id')->where('m.role','!=','lead')->where('t.students_capacity','>',50)->whereNotNull('t.subscription_expires_at')->get(['t.id']) as $member) $rows[] = ['�',$member->id,'legacy campus entitlement','reconcile_member_receipts_to_billing_lead'];
        }
        $this->table(['Invoice','Billing account','Reference','Review'], $rows);
        $this->info('No payments, capacities, or periods were changed. Review ambiguous legacy history before granting or extending access.');
        return self::SUCCESS;
    }
}
