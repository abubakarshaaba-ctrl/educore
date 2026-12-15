<?php

namespace App\Http\Controllers;

use App\Models\Tenant;
use App\Services\Billing\BillingAccountService;
use App\Services\Billing\SubscriptionBillingService;
use App\Services\Billing\SubscriptionGatewayService;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Str;

class BillingWorkspaceController extends Controller
{
    public function __construct(private BillingAccountService $accounts, private SubscriptionBillingService $billing, private SubscriptionGatewayService $gateways) {}

    public function account(Request $request, ?int $invoiceId = null): Tenant
    {
        $user = $request->user();
        abort_unless($user && ($user->isAdmin() || $user->isSuperAdmin()), 403);
        $invoice = $invoiceId ? DB::table('platform_invoices')->find($invoiceId) : null;
        if ($invoiceId) abort_unless($invoice, 404);
        $tenantId = $invoice?->tenant_id ?: ($user->isSuperAdmin() ? $request->integer('tenant_id') : $user->tenant_id);
        $tenant = Tenant::findOrFail($tenantId);
        $account = $this->accounts->account($tenant);
        abort_unless($user->isSuperAdmin() || ($user->tenant && $this->accounts->account($user->tenant)->id === $account->id), 403);
        return $account;
    }

    public function index(Request $request)
    {
        abort_unless(\Illuminate\Support\Facades\Schema::hasTable('subscription_payment_attempts'), 503, 'Billing maintenance: the subscription ledger migration must be applied before opening the new billing workspace.');
        $user = $request->user();
        abort_unless($user && ($user->isAdmin() || $user->isSuperAdmin()), 403);
        $schools = $user->isSuperAdmin() ? Tenant::orderBy('name')->get() : collect([$user->tenant]);
        if (!$request->filled('tenant_id') && $user->isSuperAdmin()) $request->merge(['tenant_id' => $schools->first()?->id]);
        if ($schools->isEmpty()) return view('billing.workspace', ['schools' => $schools, 'account' => null, 'isSuper' => true, 'layout' => 'layouts.super']);
        $account = $this->account($request);
        $summary = $this->accounts->summary($account);
        $invoices = DB::table('platform_invoices')->where('tenant_id', $account->id)->latest('id')->paginate(15)->withQueryString();
        $attempts = DB::table('subscription_payment_attempts')->where('tenant_id', $account->id)->latest('id')->limit(100)->get();
        $events = DB::table('subscription_entitlement_events')->where('tenant_id', $account->id)->latest('id')->limit(100)->get();
        $periods = DB::table('subscription_periods')->where('tenant_id', $account->id)->orderByDesc('starts_at')->limit(30)->get();
        $alerts = DB::table('subscription_billing_outbox')->where('tenant_id', $account->id)->where('type', 'reversal_review')->whereNull('sent_at')->get();
        $gateways = $this->gateways->available(); $isSuper = $user->isSuperAdmin();
        $layout = $isSuper ? 'layouts.super' : 'layouts.app';
        $purchaseKey = (string) Str::uuid();
        $health = [
            'last_run' => DB::table('subscription_billing_outbox')->where('event_key','health:reconcile')->first(),
            'pending_notifications' => DB::table('subscription_billing_outbox')->whereNull('sent_at')->whereIn('type',['renewal_reminder','payment_confirmed'])->count(),
            'failed_deliveries' => DB::table('subscription_billing_outbox')->whereNull('sent_at')->whereNotNull('last_error')->count(),
        ];
        return view('billing.workspace', compact('account','summary','schools','invoices','attempts','events','periods','alerts','gateways','isSuper','layout','purchaseKey','health'));
    }

    public function quote(Request $request)
    {
        $account = $this->account($request);
        $data = $request->validate(['operation' => 'required|in:initial,renewal,top_up', 'billing_cycle' => 'required|in:termly,annual', 'anticipated_enrollment' => 'required|integer|min:51|max:1000000']);
        $quote = $this->billing->quote($account, $data['operation'], $data['billing_cycle'], (int) $data['anticipated_enrollment']);
        return response()->json($quote + ['amount' => $quote['amount_minor'] / 100, 'paid_through' => \Carbon\CarbonImmutable::parse($quote['period_ends_at'])->subSecond()->toDateString(), 'terms_hash' => $this->billing->hash($quote)]);
    }

    public function generateInvoice(Request $request)
    {
        $account = $this->account($request);
        $data = $request->validate(['operation' => 'required|in:initial,renewal,top_up', 'billing_cycle' => 'required|in:termly,annual', 'anticipated_enrollment' => 'required|integer|min:51|max:1000000', 'purchase_key' => 'required|string|min:8|max:80', 'terms_hash' => 'nullable|string|size:64']);
        $quote = $this->billing->quote($account, $data['operation'], $data['billing_cycle'], (int) $data['anticipated_enrollment']);
        abort_if(!empty($data['terms_hash']) && !hash_equals($data['terms_hash'], $this->billing->hash($quote)), 409, 'The quote changed. Review the updated dates and price before continuing.');
        $invoice = $this->billing->createInvoice($account, $data['operation'], $data['billing_cycle'], (int) $data['anticipated_enrollment'], $data['purchase_key']);
        return $this->result($request, $account, 'Invoice created. Review the immutable price, capacity and dates before payment.', ['invoice' => $invoice]);
    }

    public function downloadInvoice(Request $request, int $invoice)
    {
        $this->account($request, $invoice);
        $record = DB::table('platform_invoices')->find($invoice);
        abort_unless($record, 404);

        $account = Tenant::findOrFail($record->tenant_id);
        $issuer = \App\Models\PlatformSetting::valuesFor(['platform_name', 'office_address', 'support_email', 'support_phone']);
        $number = preg_replace('/[^A-Za-z0-9_-]+/', '-', $record->invoice_number);
        $response = app('dompdf.wrapper')->loadView('billing.subscription-invoice-pdf', [
            'account' => $account,
            'invoice' => $record,
            'issuer' => $issuer,
        ])->setPaper('a4')->download('Subscription-Invoice-'.(trim($number, '-') ?: $record->id).'.pdf');
        $response->headers->set('Cache-Control', 'private, no-store');

        return $response;
    }

    public function checkout(Request $request, int $invoice)
    {
        $account = $this->account($request, $invoice);
        $data = $request->validate(['gateway' => 'required|in:paystack,monnify']);
        $attempt = $this->billing->attempt($invoice, $data['gateway']);
        $attempt = $this->gateways->start($attempt, $request->user()->email ?: 'admin@educoreng.online');
        if ($request->expectsJson()) return response()->json(['reference' => $attempt->reference, 'checkout_url' => $attempt->checkout_url, 'amount' => $attempt->amount_minor / 100, 'currency' => $attempt->currency]);
        return redirect()->away($attempt->checkout_url);
    }

    public function transfer(Request $request, int $invoice)
    {
        $account = $this->account($request, $invoice);
        $data = $request->validate(['transfer_reference' => 'required|string|min:3|max:150']);
        $attempt = $this->billing->submitTransfer($invoice, $data['transfer_reference']);
        return $this->result($request, $account, 'Reference received. Capacity stays blocked until funds are verified.', ['attempt' => $attempt]);
    }

    public function confirm(Request $request, int $attempt)
    {
        abort_unless($request->user()?->isSuperAdmin(), 403);
        $record = DB::table('subscription_payment_attempts')->find($attempt); abort_unless($record, 404);
        $account = $this->account($request, $record->invoice_id);
        $data = $request->validate(['reference' => 'required|string|min:3|max:150','reason' => 'required|string|min:10|max:2000','funds_verified' => 'accepted']);
        $this->billing->confirmTransfer($attempt, $request->user()->id, $data['reference'], $data['reason']);
        return $this->result($request, $account, 'Payment confirmed and entitlement applied atomically.');
    }

    public function verify(Request $request)
    {
        $data = $request->validate(['reference' => 'required|string|max:100']);
        $attempt = DB::table('subscription_payment_attempts')->where('reference', $data['reference'])->first(); abort_unless($attempt, 404);
        $account = $this->account($request, $attempt->invoice_id);
        $ok = $this->gateways->verify($attempt->reference);
        return $this->result($request, $account, $ok ? 'Verified payment applied.' : 'Payment is not yet confirmed. Its reference is retained; do not pay again.', ['verified' => $ok]);
    }

    public function callback(Request $request)
    {
        $reference = $request->query('reference') ?: $request->query('paymentReference');
        abort_unless(is_string($reference) && strlen($reference) <= 100, 422);
        $attempt = DB::table('subscription_payment_attempts')->where('reference', $reference)->first();
        if (!$attempt) return response('Payment reference needs review. Please sign in and contact billing support.', 202);
        if ($request->user()) $this->account($request, $attempt->invoice_id);
        $ok = $this->gateways->verify($reference);
        if ($request->user()) return $this->result($request, Tenant::findOrFail($attempt->tenant_id), $ok ? 'Payment verified.' : 'Payment confirmation is pending.');
        return response($ok ? 'Payment verified. Sign in to EduCoreNG to view your subscription.' : 'Confirmation is pending. Your payment reference has been retained for reconciliation.', $ok ? 200 : 202);
    }

    public function cancel(Request $request, int $invoice)
    {
        $account = $this->account($request, $invoice);
        $data = $request->validate(['reason' => 'required|string|min:10|max:2000']);
        $this->billing->cancel($invoice, $request->user()->id, $data['reason']);
        return $this->result($request, $account, 'Unpaid invoice cancelled. No capacity was granted.');
    }

    public function reverse(Request $request, int $event)
    {
        abort_unless($request->user()?->isSuperAdmin(), 403);
        $record = DB::table('subscription_entitlement_events')->find($event); abort_unless($record, 404);
        $account = $this->account($request, $record->invoice_id);
        $data = $request->validate(['reference' => 'required|string|min:3|max:150','reason' => 'required|string|min:10|max:2000','refund_verified' => 'accepted']);
        $this->billing->reverse($event, $request->user()->id, $data['reference'], $data['reason']);
        return $this->result($request, $account, 'Externally confirmed reversal recorded. No money was transferred by EduCoreNG.');
    }

    public function reconcileLegacy(Request $request, int $invoice)
    {
        abort_unless($request->user()?->isSuperAdmin(), 403);
        $account = $this->account($request, $invoice);
        $data = $request->validate([
            'reference'=>'required|string|min:3|max:150','reason'=>'required|string|min:20|max:2000',
            'start_date'=>'required|date','end_date'=>'required|date|after_or_equal:start_date',
            'capacity'=>'required|integer|min:51|max:1000000','legacy_period_id'=>'nullable|integer','funds_verified'=>'accepted',
        ]);
        $this->billing->reconcileLegacy($invoice, $request->user()->id, $data['reference'], $data['reason'], $data['start_date'], $data['end_date'], (int)$data['capacity'], isset($data['legacy_period_id']) ? (int)$data['legacy_period_id'] : null);
        return $this->result($request, $account, 'Legacy evidence linked and entitlement repaired without duplicating the payment.');
    }

    public function resolveAlert(Request $request, int $alert)
    {
        abort_unless($request->user()?->isSuperAdmin(), 403);
        $record=DB::table('subscription_billing_outbox')->where('id',$alert)->where('type','reversal_review')->first();abort_unless($record,404);
        $account=$this->accounts->account(Tenant::findOrFail($record->tenant_id));
        $data=$request->validate(['reason'=>'required|string|min:20|max:2000']);
        DB::transaction(function() use($record,$request,$data,$account){
            $locked=DB::table('subscription_billing_outbox')->where('id',$record->id)->lockForUpdate()->first();if($locked->sent_at)return;
            DB::table('subscription_entitlement_events')->insert(['tenant_id'=>$account->id,'operation'=>'review_resolved','capacity_before'=>0,'capacity_after'=>0,'actor_id'=>$request->user()->id,'reason'=>'Provider alert #'.$record->id.': '.$data['reason'],'created_at'=>now()]);
            DB::table('subscription_billing_outbox')->where('id',$record->id)->update(['sent_at'=>now(),'updated_at'=>now()]);
        });
        return $this->result($request,$account,'Provider alert resolution recorded.');
    }

    public function recordRefund(Request $request,int $attempt)
    {
        abort_unless($request->user()?->isSuperAdmin(),403);
        $record=DB::table('subscription_payment_attempts')->find($attempt);abort_unless($record,404);
        $account=$this->account($request,$record->invoice_id);
        $data=$request->validate(['reference'=>'required|string|min:3|max:150','reason'=>'required|string|min:20|max:2000','refund_verified'=>'accepted']);
        $this->billing->recordRefund($attempt,$request->user()->id,$data['reference'],$data['reason']);
        return $this->result($request,$account,'External refund recorded without changing valid subscription access. No money was transferred by EduCoreNG.');
    }

    public function result(Request $request, Tenant $account, string $message, array $payload = [])
    {
        if ($request->expectsJson()) return response()->json($payload + ['message' => $message, 'subscription' => $this->accounts->summary($account)]);
        return redirect()->route('billing.v3.workspace', ['tenant_id' => $account->id])->with('success', $message);
    }
}
