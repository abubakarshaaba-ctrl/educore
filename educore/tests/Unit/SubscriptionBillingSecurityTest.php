<?php
namespace Tests\Unit;
use App\Models\Tenant;
use App\Models\PlatformSetting;
use App\Http\Controllers\BillingWorkspaceController;
use App\Services\Billing\BillingAccessService;
use App\Services\Billing\BillingMaintenanceService;
use Carbon\Carbon;
use Carbon\CarbonImmutable;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Http;
use Illuminate\Support\Str;
class SubscriptionBillingSecurityTest extends \Tests\Support\BillingTestCase
{
    public function test_wrong_receipt_or_missing_evidence_cannot_confirm_transfer(): void
    {
        $invoice=$this->invoice();$attempt=$this->billing->submitTransfer($invoice->id,'BANK-VALID');
        $this->rejected(fn()=>$this->billing->confirmTransfer($attempt->id,9,'BANK-OTHER','Receipt checked independently.'));
        $this->rejected(fn()=>$this->billing->confirmTransfer($attempt->id,9,'BANK-VALID','short'));
        self::assertSame(50,$this->accounts->summary($this->school())['students_capacity']);
    }
    public function test_school_admin_cannot_access_another_billing_account_invoice(): void
    {
        $invoice=$this->invoice();
        $user=new class(Tenant::findOrFail(2)){public function __construct(public $tenant){$this->tenant_id=$tenant->id;}public $tenant_id;public function isAdmin(){return true;}public function isSuperAdmin(){return false;}};
        $request=Request::create('/billing/manage');$request->setUserResolver(fn()=>$user);
        $controller=new BillingWorkspaceController($this->accounts,$this->billing,$this->gateways);
        try{$controller->account($request,$invoice->id);self::fail('Cross-school invoice access must be denied.');}catch(\Symfony\Component\HttpKernel\Exception\HttpException $e){self::assertSame(403,$e->getStatusCode());}
    }
    public function test_school_admin_cannot_confirm_bank_transfer_or_reverse_entitlement(): void
    {
        $user=new class{public function isSuperAdmin(){return false;}};
        $request=Request::create('/billing/manage','POST');$request->setUserResolver(fn()=>$user);
        $controller=new BillingWorkspaceController($this->accounts,$this->billing,$this->gateways);
        foreach(['confirm','reverse'] as $method){try{$controller->$method($request,1);self::fail('Superadmin authorization is required.');}catch(\Symfony\Component\HttpKernel\Exception\HttpException $e){self::assertSame(403,$e->getStatusCode());}}
    }
    public function test_initial_period_starts_on_confirmation_even_if_invoice_was_created_earlier(): void
    {
        $invoice=$this->invoice();Carbon::setTestNow('2026-11-04 18:00:00');CarbonImmutable::setTestNow(Carbon::now());$this->pay($invoice);
        $period=$this->accounts->current($this->school());self::assertSame('2026-11-04 00:00:00',$period->starts_at);
        self::assertSame(112,(int)CarbonImmutable::parse($period->starts_at)->diffInDays(CarbonImmutable::parse($period->ends_at)));
    }
    public function test_annual_and_termly_durations_are_the_same_for_all_payment_paths(): void
    {
        $invoice=$this->invoice(100,'initial','annual');self::assertSame(9000000,(int)$invoice->amount_minor);$this->pay($invoice);
        $period=$this->accounts->current($this->school());self::assertSame(365,(int)CarbonImmutable::parse($period->starts_at)->diffInDays(CarbonImmutable::parse($period->ends_at)));
    }
    public function test_paying_does_not_unsuspend_a_school(): void
    {
        DB::table('tenants')->where('id',1)->update(['status'=>'suspended']);$this->pay($this->invoice());
        self::assertSame('suspended',$this->school()->status);self::assertTrue((new BillingAccessService($this->accounts))->decision($this->school())->isDenied());
    }
    public function test_missing_or_expired_subscription_blocks_above_free_limit_outside_grace(): void
    {
        for($i=0;$i<51;$i++)DB::table('students')->insert(['tenant_id'=>1,'status'=>'active']);
        $access=new BillingAccessService($this->accounts);$decision=$access->decision($this->school());
        self::assertSame('expired',$decision->state);self::assertFalse($decision->isWarning());self::assertTrue($decision->isDenied());
        $this->pay($this->invoice());$period=$this->accounts->current($this->school());
        PlatformSetting::setValue('grace_period_days',3,'integer');Carbon::setTestNow(CarbonImmutable::parse($period->ends_at)->addDay());CarbonImmutable::setTestNow(Carbon::now());
        self::assertSame('grace',$access->decision($this->school())->state);
        self::assertSame(50,$this->accounts->summary($this->school())['students_capacity']);
        Carbon::setTestNow(CarbonImmutable::parse($period->ends_at)->addDays(4));CarbonImmutable::setTestNow(Carbon::now());
        $decision=$access->decision($this->school());
        self::assertSame('expired',$decision->state);self::assertFalse($decision->isWarning());self::assertTrue($decision->isDenied());
    }
    public function test_test_mode_cannot_activate_a_production_subscription(): void
    {
        config(['app.env'=>'production']);PlatformSetting::setValue('paystack_secret_key','test-secret');PlatformSetting::setValue('paystack_is_live',false,'boolean');
        $attempt=$this->billing->attempt($this->invoice()->id,'paystack');$this->rejected(fn()=>$this->gateways->verify($attempt->reference));
        self::assertSame(0,DB::table('platform_payments')->count());
    }
    public function test_verified_payment_is_recovered_after_callback_failure(): void
    {
        PlatformSetting::setValue('paystack_secret_key','secret');PlatformSetting::setValue('paystack_is_live',true,'boolean');$attempt=$this->billing->attempt($this->invoice()->id,'paystack');
        Http::fake(['api.paystack.co/*'=>Http::response(['status'=>true,'data'=>['id'=>555,'status'=>'success','reference'=>$attempt->reference,'amount'=>$attempt->amount_minor,'currency'=>'NGN','domain'=>'live']])]);
        $result=(new BillingMaintenanceService($this->accounts,$this->gateways))->reconcile();self::assertSame(1,$result['applied']);self::assertSame(100,$this->accounts->summary($this->school())['students_capacity']);
    }
    public function test_top_up_reversal_restores_previous_capacity_and_keeps_period_dates(): void
    {
        $this->pay($this->invoice());$before=$this->accounts->current($this->school());$this->pay($this->invoice(120,'top_up'));
        $event=DB::table('subscription_entitlement_events')->where('operation','top_up')->first();$this->billing->reverse($event->id,9,'PROVIDER-REFUND','Confirmed external refund for added slots.');
        $after=$this->accounts->current($this->school());self::assertSame(100,(int)$after->capacity);self::assertSame($before->ends_at,$after->ends_at);
        self::assertNotNull(DB::table('platform_payments')->where('invoice_id',$event->invoice_id)->value('reversed_at'));
    }
    public function test_legacy_paid_invoice_repairs_entitlement_without_recording_payment_twice(): void
    {
        DB::table('platform_invoices')->insert(['id'=>1,'tenant_id'=>1,'invoice_number'=>'INV-OLD','amount'=>30000,'student_count'=>100,'billing_cycle'=>'termly','status'=>'paid','payment_ref'=>'OLD-RECEIPT','paid_at'=>now()]);
        DB::table('platform_payments')->insert(['tenant_id'=>1,'reference'=>'OLD-RECEIPT','amount'=>30000,'currency'=>'NGN','status'=>'confirmed','payment_method'=>'bank_transfer','description'=>'Invoice INV-OLD payment','paid_at'=>now()]);
        $this->billing->reconcileLegacy(1,9,'OLD-RECEIPT','Verified original statement and missing entitlement.','2026-11-02','2027-02-21',100);
        $this->billing->reconcileLegacy(1,9,'OLD-RECEIPT','Verified original statement and missing entitlement.','2026-11-02','2027-02-21',100);
        self::assertSame(1,DB::table('platform_payments')->count());self::assertSame(100,$this->accounts->summary($this->school())['students_capacity']);self::assertSame(1,DB::table('subscription_entitlement_events')->count());
    }
    public function test_paid_legacy_flag_without_original_ledger_cannot_create_another_payment(): void
    {
        DB::table('platform_invoices')->insert(['id'=>1,'tenant_id'=>1,'invoice_number'=>'INV-MISSING','amount'=>30000,'student_count'=>100,'billing_cycle'=>'termly','status'=>'paid']);
        $this->rejected(fn()=>$this->billing->reconcileLegacy(1,9,'UNMATCHED','Evidence is incomplete and needs further review.','2026-11-02','2027-02-21',100));self::assertSame(0,DB::table('platform_payments')->count());
    }
    public function test_email_failure_is_retained_with_backoff_instead_of_losing_the_reminder(): void
    {
        DB::table('subscription_billing_outbox')->insert(['tenant_id'=>1,'event_key'=>'reminder:test','type'=>'renewal_reminder','payload'=>'{"paid_through":"01 Dec 2026"}','available_at'=>now(),'created_at'=>now(),'updated_at'=>now()]);
        (new BillingMaintenanceService($this->accounts,$this->gateways))->deliver();$event=DB::table('subscription_billing_outbox')->first();
        self::assertNull($event->sent_at);self::assertSame(1,(int)$event->attempts);self::assertNotNull($event->last_error);self::assertTrue(CarbonImmutable::parse($event->available_at)->isFuture());
    }

    public function test_school_fee_webhook_cannot_skip_signature_when_paystack_configuration_is_missing(): void
    {
        $schema=$this->database->getConnection()->getSchemaBuilder();
        $schema->create('online_payment_logs',function(\Illuminate\Database\Schema\Blueprint $t){$t->id();$t->integer('tenant_id');$t->integer('invoice_id');$t->integer('student_id');$t->string('gateway');$t->string('reference');$t->decimal('amount',12,2);$t->string('status');$t->text('gateway_response')->nullable();$t->timestamp('verified_at')->nullable();$t->timestamps();});
        $schema->create('payment_gateway_configs',function(\Illuminate\Database\Schema\Blueprint $t){$t->id();$t->integer('tenant_id');$t->string('gateway');$t->text('secret_key')->nullable();$t->timestamps();});
        DB::table('online_payment_logs')->insert(['tenant_id'=>1,'invoice_id'=>10,'student_id'=>5,'gateway'=>'monnify','reference'=>'FEE-REF','amount'=>1000,'status'=>'pending']);
        $request=Request::create('/webhooks/paystack','POST',['event'=>'charge.success','data'=>['reference'=>'FEE-REF','currency'=>'NGN','amount'=>100000,'status'=>'success']]);$request->headers->set('x-paystack-signature','forged');
        $response=(new \App\Http\Controllers\PaymentGatewayController())->paystackWebhook($request);
        self::assertSame(401,$response->getStatusCode());self::assertSame('pending',DB::table('online_payment_logs')->first()->status);self::assertNull(DB::table('online_payment_logs')->first()->verified_at);
    }
    public function test_refund_of_unapplied_verified_charge_never_grants_capacity(): void
    {
        $invoice=$this->invoice();$attempt=$this->billing->submitTransfer($invoice->id,'BANK-REFUND');
        DB::table('subscription_payment_attempts')->where('id',$attempt->id)->update(['verified_at'=>now(),'verified_amount_minor'=>$invoice->amount_minor,'verified_currency'=>'NGN']);
        $this->billing->recordRefund($attempt->id,9,'REFUND-001','Refund independently matched to the bank statement.');
        $this->billing->recordRefund($attempt->id,9,'REFUND-001','Refund independently matched to the bank statement.');
        self::assertSame(50,$this->accounts->summary($this->school())['students_capacity']);
        self::assertSame(1,DB::table('subscription_entitlement_events')->where('operation','payment_refunded')->count());
        $this->rejected(fn()=>$this->billing->settleAttempt($attempt->id));
    }
    public function test_overpayment_refund_keeps_paid_capacity_and_records_net_revenue(): void
    {
        $invoice=$this->invoice();$attempt=$this->pay($invoice);
        DB::table('subscription_payment_attempts')->where('id',$attempt->id)->update(['verified_amount_minor'=>$invoice->amount_minor+10000]);
        DB::table('platform_payments')->where('subscription_attempt_id',$attempt->id)->update(['amount'=>($invoice->amount_minor+10000)/100]);
        $this->billing->recordRefund($attempt->id,9,'REFUND-EXCESS','Overpayment refund independently matched to bank statement.');
        self::assertSame(100,$this->accounts->summary($this->school())['students_capacity']);
        $payment=DB::table('platform_payments')->where('subscription_attempt_id',$attempt->id)->first();
        self::assertEquals($invoice->amount_minor/100,$payment->amount-$payment->refunded_amount);
    }
}
