<?php

namespace Tests\Unit;

use App\Models\Student;
use App\Models\Tenant;
use App\Models\PlatformSetting;
use App\Services\Billing\BillingAccountService;
use App\Services\Billing\SubscriptionBillingService;
use App\Services\Billing\SubscriptionGatewayService;
use App\Services\Billing\BillingAccessService;
use App\Services\Billing\BillingMaintenanceService;
use Carbon\Carbon;
use Carbon\CarbonImmutable;
use Illuminate\Container\Container;
use Illuminate\Config\Repository;
use Illuminate\Database\Capsule\Manager as Capsule;
use Illuminate\Database\Eloquent\Model;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Events\Dispatcher;
use Illuminate\Support\Facades\Facade;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Http;
use Illuminate\Support\Str;
use Illuminate\Translation\ArrayLoader;
use Illuminate\Translation\Translator;
use Illuminate\Validation\Factory;
use Illuminate\Validation\ValidationException;
use PHPUnit\Framework\TestCase;

class UnifiedSubscriptionBillingTest extends \Tests\Support\BillingTestCase
{
    public function test_pending_invoice_and_bank_reference_never_unlock_slots(): void
    {
        $invoice=$this->invoice();$attempt=$this->billing->submitTransfer($invoice->id,'REAL-BANK-REF');
        self::assertSame(50,$this->accounts->summary($this->school())['students_capacity']);
        $this->rejected(fn()=>$this->billing->settleAttempt($attempt->id));
        self::assertSame(0,DB::table('platform_payments')->count());
        $this->billing->confirmTransfer($attempt->id,9,'REAL-BANK-REF','Bank statement matches all invoice details.');
        self::assertSame(100,$this->accounts->summary($this->school())['students_capacity']);
        self::assertSame(1,DB::table('subscription_entitlement_events')->count());
    }

    public function test_repeated_confirmation_is_idempotent(): void
    {
        $invoice=$this->invoice();$attempt=$this->pay($invoice);$expiry=$this->school()->subscription_expires_at;
        $this->billing->confirmTransfer($attempt->id,9,$attempt->evidence_reference,'Same verified receipt retry.');
        $this->billing->settleAttempt($attempt->id);
        self::assertSame(1,DB::table('platform_payments')->count()); self::assertSame(1,DB::table('subscription_periods')->count());
        self::assertEquals($expiry,$this->school()->subscription_expires_at);
    }

    public function test_top_up_charges_extra_slots_only_and_keeps_expiry(): void
    {
        $this->pay($this->invoice());$period=$this->accounts->current($this->school());
        Carbon::setTestNow(Carbon::now()->addDays(56));CarbonImmutable::setTestNow(Carbon::now());
        $quote=$this->billing->quote($this->school(),'top_up','termly',120);
        self::assertSame(300000,$quote['amount_minor']);
        $invoice=$this->invoice(120,'top_up');$this->pay($invoice);
        self::assertSame($period->ends_at,$this->accounts->current($this->school())->ends_at);
        self::assertSame(120,$this->accounts->summary($this->school())['students_capacity']);
    }

    public function test_renewal_capacity_changes_only_when_its_period_starts(): void
    {
        $this->pay($this->invoice(100));$current=$this->accounts->current($this->school());
        $renewal=$this->invoice(51,'renewal');self::assertSame(1530000,(int)$renewal->amount_minor);$this->pay($renewal);
        self::assertSame(100,$this->accounts->summary($this->school())['students_capacity']);
        Carbon::setTestNow($current->ends_at);CarbonImmutable::setTestNow($current->ends_at);
        self::assertSame(51,$this->accounts->summary($this->school())['students_capacity']);
    }

    public function test_last_free_slot_and_paid_boundary_are_enforced_for_reactivation_and_imports(): void
    {
        for($i=0;$i<49;$i++)DB::table('students')->insert(['tenant_id'=>1,'status'=>'active']);
        Student::create(['tenant_id'=>1,'first_name'=>'Final free','status'=>'active']);
        $this->rejected(fn()=>Student::create(['tenant_id'=>1,'first_name'=>'Blocked','status'=>'active']));
        $inactive=Student::create(['tenant_id'=>1,'first_name'=>'Inactive','status'=>'withdrawn']);
        $this->rejected(fn()=>$inactive->update(['status'=>'active']));
        $this->pay($this->invoice(51));$inactive->fresh()->update(['status'=>'active']);
        $this->rejected(fn()=>DB::transaction(function(){Student::create(['tenant_id'=>1,'first_name'=>'Imported','status'=>'active']);}));
        self::assertSame(51,$this->accounts->activeCount($this->school()));
    }

    public function test_cannot_mutate_or_cancel_in_flight_invoice_and_retries_keep_reference(): void
    {
        PlatformSetting::setValue('paystack_is_live',true,'boolean');
        $invoice=$this->invoice();$attempt=$this->billing->attempt($invoice->id,'paystack');
        self::assertSame($attempt->id,$this->billing->attempt($invoice->id,'paystack')->id);
        $this->rejected(fn()=>$this->billing->cancel($invoice->id,9,'Attempt is still in progress.'));
        DB::table('platform_invoices')->where('id',$invoice->id)->update(['student_count'=>200]);
        DB::table('subscription_payment_attempts')->where('id',$attempt->id)->update(['status'=>'verified','verified_at'=>now(),'verified_amount_minor'=>$attempt->amount_minor,'verified_currency'=>'NGN']);
        $this->rejected(fn()=>$this->billing->settleAttempt($attempt->id));
        self::assertSame(0,DB::table('platform_payments')->count());
    }

    public function test_cancelled_invoice_cannot_be_paid(): void
    {
        $invoice=$this->invoice();$this->billing->cancel($invoice->id,9,'School cancelled this unpaid purchase.');
        $this->rejected(fn()=>$this->billing->attempt($invoice->id,'bank_transfer'));
    }

    public function test_creation_is_idempotent_and_duplicate_unpaid_purchases_are_blocked(): void
    {
        $key=(string)Str::uuid();$first=$this->billing->createInvoice($this->school(),'initial','termly',100,$key);
        self::assertSame($first->id,$this->billing->createInvoice($this->school(),'initial','termly',100,$key)->id);
        $this->rejected(fn()=>$this->billing->createInvoice($this->school(),'initial','termly',120,$key));
        $this->rejected(fn()=>$this->invoice(100));self::assertSame(1,DB::table('platform_invoices')->count());
    }

    public function test_payment_and_entitlement_roll_back_together_when_ledger_write_fails(): void
    {
        $invoice=$this->invoice();$attempt=$this->billing->submitTransfer($invoice->id,'BANK-ATOMIC');
        DB::statement("CREATE TRIGGER reject_entitlement BEFORE INSERT ON subscription_entitlement_events BEGIN SELECT RAISE(ABORT,'simulated storage failure'); END");
        try{$this->billing->confirmTransfer($attempt->id,9,'BANK-ATOMIC','Verified statement receipt.');self::fail('Expected transaction rollback.');}catch(\Illuminate\Database\QueryException $e){self::assertStringContainsString('simulated storage failure',$e->getMessage());}
        self::assertSame('pending',DB::table('platform_invoices')->find($invoice->id)->status);
        self::assertSame(0,DB::table('platform_payments')->count());self::assertSame(0,DB::table('subscription_periods')->count());
        self::assertNull(DB::table('subscription_payment_attempts')->find($attempt->id)->verified_at);
    }

    public function test_provider_verification_binds_reference_amount_currency_mode_and_transaction(): void
    {
        PlatformSetting::setValue('paystack_secret_key','test-secret');PlatformSetting::setValue('paystack_is_live',true,'boolean');
        $invoice=$this->invoice();$attempt=$this->billing->attempt($invoice->id,'paystack');
        Http::fake(['api.paystack.co/*'=>Http::sequence()
            ->push(['status'=>true,'data'=>['id'=>123,'status'=>'success','reference'=>$attempt->reference,'amount'=>$attempt->amount_minor-1,'currency'=>'NGN','domain'=>'live']])
            ->push(['status'=>true,'data'=>['id'=>123,'status'=>'success','reference'=>$attempt->reference,'amount'=>$attempt->amount_minor,'currency'=>'NGN','domain'=>'live']])]);
        self::assertFalse($this->gateways->verify($attempt->reference));self::assertSame(0,DB::table('platform_payments')->count());
        self::assertTrue($this->gateways->verify($attempt->reference));self::assertSame(100,$this->accounts->summary($this->school())['students_capacity']);
        self::assertTrue($this->gateways->verify($attempt->reference));self::assertSame(1,DB::table('platform_payments')->count());
    }

    public function test_webhook_signature_is_fail_closed(): void
    {
        $body='{"event":"charge.success"}';self::assertFalse($this->gateways->validSignature('paystack',$body,'anything'));
        PlatformSetting::setValue('paystack_secret_key','known-test-secret');
        self::assertTrue($this->gateways->validSignature('paystack',$body,hash_hmac('sha512',$body,'known-test-secret')));
        self::assertFalse($this->gateways->validSignature('paystack',$body.'x',hash_hmac('sha512',$body,'known-test-secret')));
    }

    public function test_no_expiry_above_free_and_expired_period_are_denied_until_renewed(): void
    {
        for($i=0;$i<51;$i++)DB::table('students')->insert(['tenant_id'=>1,'status'=>'active']);
        $access=new BillingAccessService($this->accounts);self::assertTrue($access->decision($this->school())->isDenied());
        $this->pay($this->invoice(51));$end=$this->accounts->current($this->school())->ends_at;
        Carbon::setTestNow(CarbonImmutable::parse($end)->subSecond());CarbonImmutable::setTestNow(Carbon::now());self::assertTrue($access->decision($this->school())->allowed);
        Carbon::setTestNow($end);CarbonImmutable::setTestNow($end);self::assertTrue($access->decision($this->school())->isDenied());
        self::assertSame(50,$this->accounts->summary($this->school())['students_capacity']);
    }

    public function test_group_campuses_share_capacity_payment_and_expiry(): void
    {
        $schema=$this->database->getConnection()->getSchemaBuilder();$schema->create('school_group_members',function(Blueprint $t){$t->id();$t->integer('group_id');$t->integer('tenant_id');$t->string('role');});
        DB::table('school_group_members')->insert([['group_id'=>1,'tenant_id'=>1,'role'=>'lead'],['group_id'=>1,'tenant_id'=>2,'role'=>'member']]);
        $this->pay($this->invoice(51));
        for($i=0;$i<50;$i++)DB::table('students')->insert(['tenant_id'=>1,'status'=>'active']);
        Student::create(['tenant_id'=>2,'first_name'=>'Campus Two','status'=>'active']);
        self::assertSame(51,$this->accounts->summary(Tenant::findOrFail(2))['active_students']);
        $this->rejected(fn()=>Student::create(['tenant_id'=>2,'first_name'=>'No extra slot','status'=>'active']));
        self::assertSame($this->accounts->summary($this->school())['subscription_expires_at'],$this->accounts->summary(Tenant::findOrFail(2))['subscription_expires_at']);
    }

    public function test_reversal_removes_entitlement_once_and_records_external_evidence(): void
    {
        $invoice=$this->invoice();$this->pay($invoice);$event=DB::table('subscription_entitlement_events')->first();
        $this->billing->reverse($event->id,9,'REFUND-123','Refund independently confirmed by provider.');
        $this->billing->reverse($event->id,9,'REFUND-123','Refund independently confirmed by provider.');
        self::assertSame(50,$this->accounts->summary($this->school())['students_capacity']);
        self::assertSame(1,DB::table('subscription_entitlement_events')->where('operation','reversal')->count());
    }

    public function test_reminders_catch_up_without_duplicate_rows(): void
    {
        $this->pay($this->invoice());$end=$this->accounts->current($this->school())->ends_at;
        for($i=0;$i<51;$i++)DB::table('students')->insert(['tenant_id'=>1,'status'=>'active']);
        Carbon::setTestNow(CarbonImmutable::parse($end)->subDays(5));CarbonImmutable::setTestNow(Carbon::now());
        $maintenance=new BillingMaintenanceService($this->accounts,$this->gateways);
        self::assertSame(1,$maintenance->enqueueReminders());self::assertSame(0,$maintenance->enqueueReminders());
        self::assertSame(1,DB::table('subscription_billing_outbox')->where('type','renewal_reminder')->count());
    }
}
