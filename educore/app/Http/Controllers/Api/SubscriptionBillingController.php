<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Http\Controllers\BillingWorkspaceController;
use App\Services\Billing\BillingAccountService;
use App\Services\Billing\SubscriptionGatewayService;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Str;

class SubscriptionBillingController extends Controller
{
    public function __construct(private BillingWorkspaceController $workspace, private BillingAccountService $accounts, private SubscriptionGatewayService $gateways) {}

    public function index(Request $request)
    {
        $account = $this->workspace->account($request);
        $summary = $this->accounts->summary($account);
        $invoices = DB::table('platform_invoices')->where('tenant_id', $account->id)->latest('id')->limit(50)->get()->map(fn ($invoice) => $this->invoicePayload($invoice));
        return response()->json([
            'contract_version' => 3, 'tenant' => ['id' => $account->id, 'name' => $account->name, 'status' => $account->status] + $summary,
            'subscription' => $summary, 'pricing' => ['free_threshold' => 50, 'rate_per_student_per_term' => \App\Services\PricingService::paidRate(), 'termly_days' => 112, 'annual_days' => 365, 'top_up_prorated' => true],
            'gateways' => $this->gateways->available(), 'invoices' => $invoices,
            'outstanding_invoice' => $invoices->first(fn ($invoice) => in_array($invoice['status'], ['pending','overdue'], true)),
            'payments' => DB::table('platform_payments')->where('tenant_id', $account->id)->latest('id')->limit(50)->get(),
            'attempts' => DB::table('subscription_payment_attempts')->where('tenant_id', $account->id)->latest('id')->limit(50)->get(),
            'billing_url' => route('billing.v3.workspace', ['tenant_id' => $account->id]),
        ]);
    }

    public function createInvoice(Request $request)
    {
        $account = $this->workspace->account($request);
        $period = $this->accounts->summary($account)['period'];
        if ($request->integer('anticipated_enrollment') <= 50 && $this->accounts->activeCount($account) <= 50) return response()->json(['free'=>true,'amount'=>0,'capacity'=>50,'invoice'=>null,'message'=>'Up to 50 active students are free.']);
        if (!$request->filled('operation')) $request->merge(['operation' => !$period ? 'initial' : ($request->integer('anticipated_enrollment') > $period->capacity ? 'top_up' : 'renewal')]);
        if (!$request->filled('purchase_key')) $request->merge(['purchase_key' => $request->header('Idempotency-Key') ?: (string) Str::uuid()]);
        $request->headers->set('Accept', 'application/json');
        $response = $this->workspace->generateInvoice($request);
        $payload = $response->getData(true);
        if (isset($payload['invoice'])) $payload['invoice'] = $this->invoicePayload((object)$payload['invoice']);
        return response()->json($payload + ['free'=>false,'amount'=>$payload['invoice']['amount']??0,'capacity'=>$payload['invoice']['student_count']??0],201);
    }

    public function checkout(Request $request, int $invoice)
    {
        $request->headers->set('Accept', 'application/json');
        return $this->workspace->checkout($request, $invoice);
    }

    public function transfer(Request $request, int $invoice)
    {
        $request->headers->set('Accept', 'application/json');
        $response=$this->workspace->transfer($request,$invoice);$payload=$response->getData(true);
        return response()->json($payload+['invoice'=>$this->invoicePayload(DB::table('platform_invoices')->find($invoice))]);
    }

    public function verify(Request $request)
    {
        $request->headers->set('Accept', 'application/json');
        $response=$this->workspace->verify($request);$payload=$response->getData(true);
        $attempt=DB::table('subscription_payment_attempts')->where('reference',$request->input('reference'))->first();
        return response()->json($payload+['invoice'=>$this->invoicePayload(DB::table('platform_invoices')->find($attempt->invoice_id))]);
    }

    public function status(Request $request, int $invoice)
    {
        $account = $this->workspace->account($request, $invoice);
        return response()->json(['invoice' => $this->invoicePayload(DB::table('platform_invoices')->find($invoice)), 'subscription' => $this->accounts->summary($account)]);
    }

    private function invoicePayload(object $invoice): array
    {
        return (array) $invoice + ['number' => $invoice->invoice_number, 'payment_status' => $invoice->reversed_at ? 'reversed' : ($invoice->status === 'paid' ? 'paid' : 'awaiting_confirmation')];
    }
}
