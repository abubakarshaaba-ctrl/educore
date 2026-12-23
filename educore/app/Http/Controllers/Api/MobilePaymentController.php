<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\Guardian;
use App\Models\Invoice;
use App\Models\OnlinePaymentLog;
use App\Models\PaymentGatewayConfig;
use App\Models\PaymentTransaction;
use App\Models\PlatformSetting;
use App\Models\Tenant;
use App\Services\PricingService;
use App\Services\SchoolFeePaymentService;
use App\Services\SubscriptionPaymentService;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Http;
use Illuminate\Support\Str;

class MobilePaymentController extends Controller
{
    public function subscription(Request $request, PricingService $pricing)
    {
        return app(SubscriptionBillingController::class)->index($request);
    }

    public function subscriptionInvoices(Request $request)
    {
        return app(SubscriptionBillingController::class)->index($request);
    }

    public function createSubscriptionInvoice(Request $request, PricingService $pricing)
    {
        return app(SubscriptionBillingController::class)->createInvoice($request);
    }

    public function subscriptionCheckout(Request $request, int $invoiceId)
    {
        return app(SubscriptionBillingController::class)->checkout($request, $invoiceId);
    }

    public function submitSubscriptionBankTransfer(Request $request, int $invoiceId)
    {
        return app(SubscriptionBillingController::class)->transfer($request, $invoiceId);
    }

    public function verifySubscription(Request $request, SubscriptionPaymentService $settlement)
    {
        return app(SubscriptionBillingController::class)->verify($request);
    }

    public function subscriptionInvoiceStatus(Request $request, int $invoiceId)
    {
        return app(SubscriptionBillingController::class)->status($request, $invoiceId);
    }

    public function parentFees(Request $request)
    {
        [$guardian, $students, $student] = $this->parentContext($request);
        $gateway = PaymentGatewayConfig::where('tenant_id', $request->user()->tenant_id)
            ->where('is_active', true)->first();

        return response()->json([
            'contract_version' => 2,
            'guardian' => ['id' => $guardian->id, 'name' => $guardian->full_name],
            'children' => $students->map(fn ($child) => [
                'id' => $child->id,
                'name' => $child->full_name,
                'admission_number' => $child->admission_number,
            ])->values(),
            'selected_child_id' => $student?->id,
            'gateway' => $gateway ? ['name' => $gateway->gateway, 'available' => true] : null,
            'invoices' => $student ? $this->childInvoices($student->id) : [],
            'payments' => $this->parentPaymentCollection($request, $students),
        ]);
    }

    public function parentFeeChild(Request $request, int $studentId)
    {
        [, $students] = $this->parentContext($request);
        abort_unless($students->contains('id', $studentId), 403, 'This child is not linked to your parent account.');

        return response()->json([
            'child_id' => $studentId,
            'invoices' => $this->childInvoices($studentId),
            'payments' => $this->parentPaymentCollection($request, $students, $studentId),
        ]);
    }

    public function parentFeeInvoice(Request $request, int $invoiceId)
    {
        [, $students] = $this->parentContext($request);
        $invoice = $this->parentInvoice($request, $students, $invoiceId);

        return response()->json([
            'invoice' => $this->schoolInvoicePayload($invoice) + [
                'items' => $invoice->items()->where('tenant_id', $invoice->tenant_id)->get()->map(fn ($item) => [
                    'description' => $item->description, 'amount' => (float) $item->amount,
                ])->values(),
                'installments' => \Illuminate\Support\Facades\Schema::hasTable('fee_installments')
                    ? \App\Models\FeeInstallment::where('tenant_id', $invoice->tenant_id)->where('invoice_id', $invoice->id)
                        ->orderBy('installment_number')->get()->map(fn ($item) => [
                            'number' => $item->installment_number, 'amount_due' => (float) $item->amount_due,
                            'amount_paid' => (float) $item->amount_paid, 'balance' => (float) $item->balance,
                            'due_date' => $item->due_date?->toDateString(), 'status' => $item->status,
                        ])->values()
                    : [],
            ],
            'payments' => PaymentTransaction::where('tenant_id', $request->user()->tenant_id)
                ->where('invoice_id', $invoice->id)->latest('paid_at')->get()
                ->map(fn (PaymentTransaction $payment) => $this->schoolPaymentPayload($payment))->values(),
        ]);
    }

    public function parentFeeCheckout(Request $request, int $invoiceId)
    {
        [$guardian, $students] = $this->parentContext($request);
        $invoice = $this->parentInvoice($request, $students, $invoiceId);
        $balance = max(0, (float) $invoice->total_amount - (float) $invoice->amount_paid);
        abort_if($balance <= 0 || $invoice->status === 'paid', 422, 'This invoice is already fully paid.');

        $config = PaymentGatewayConfig::where('tenant_id', $invoice->tenant_id)->where('is_active', true)->first();
        abort_unless($config, 422, 'Online fee payment has not been configured by this school.');
        abort_unless(in_array($config->gateway, ['paystack', 'flutterwave', 'monnify'], true), 422,
            'This school payment gateway is not supported by the mobile app.');

        $reference = 'SMS-'.strtoupper(Str::random(14));
        $log = OnlinePaymentLog::create([
            'tenant_id' => $invoice->tenant_id,
            'invoice_id' => $invoice->id,
            'student_id' => $invoice->student_id,
            'gateway' => $config->gateway,
            'reference' => $reference,
            'amount' => $balance,
            'status' => 'pending',
        ]);

        $email = $request->user()->email ?: 'parent@educoreng.online';
        $checkoutUrl = $this->startTenantGateway($config, $log, $guardian->full_name ?: $invoice->student?->full_name, $email);
        if (! $checkoutUrl) {
            $log->update(['status' => 'failed']);
            abort(503, 'The school payment gateway could not start checkout.');
        }

        return response()->json([
            'provider' => $config->gateway,
            'reference' => $reference,
            'amount' => $balance,
            'currency' => 'NGN',
            'checkout_url' => $checkoutUrl,
        ]);
    }

    public function verifyParentFee(Request $request, SchoolFeePaymentService $settlement)
    {
        [, $students] = $this->parentContext($request);
        $data = $request->validate(['reference' => ['required', 'string', 'max:120']]);
        $log = OnlinePaymentLog::where('tenant_id', $request->user()->tenant_id)
            ->where('reference', $data['reference'])->first();
        abort_unless($log && $students->contains('id', $log->student_id), 403,
            'This payment does not belong to your parent account.');

        if ($log->status !== 'success' || ! $log->verified_at) {
            $config = PaymentGatewayConfig::where('tenant_id', $log->tenant_id)
                ->where('gateway', $log->gateway)->where('is_active', true)->first();
            abort_unless($config && $this->verifyTenantPayment($config, $log), 422,
                'Payment could not be verified yet. If payment completed, retry shortly.');
            $log->update(['status' => 'success', 'verified_at' => now()]);
            $log->refresh();
        }

        $settlement->settle($log);

        return $this->parentFeeStatus($request, (int) $log->invoice_id);
    }

    public function parentFeeStatus(Request $request, int $invoiceId)
    {
        [, $students] = $this->parentContext($request);
        $invoice = $this->parentInvoice($request, $students, $invoiceId);
        $latest = PaymentTransaction::where('tenant_id', $request->user()->tenant_id)
            ->where('invoice_id', $invoice->id)->latest('paid_at')->first();

        return response()->json([
            'invoice' => $this->schoolInvoicePayload($invoice->fresh()),
            'latest_payment' => $latest ? $this->schoolPaymentPayload($latest) : null,
        ]);
    }

    public function parentPayments(Request $request)
    {
        [, $students] = $this->parentContext($request);

        return response()->json([
            'payments' => $this->parentPaymentCollection($request, $students),
        ]);
    }



    private function parentContext(Request $request): array
    {
        $user = $request->user();
        abort_unless($user?->isParent(), 403, 'Parent portal access only.');
        $guardian = Guardian::where('user_id', $user->id)->first();
        abort_unless($guardian && (int) $guardian->tenant_id === (int) $user->tenant_id, 403,
            'No guardian profile is linked to this account.');
        $students = $guardian->students()->where('students.tenant_id', $user->tenant_id)->get();
        $student = $students->first();
        if ($request->filled('child_id')) {
            $student = $students->firstWhere('id', (int) $request->integer('child_id'));
            abort_unless($student, 403, 'This child is not linked to your parent account.');
        }
        return [$guardian, $students, $student];
    }



    private function parentInvoice(Request $request, $students, int $invoiceId): Invoice
    {
        $invoice = Invoice::with(['student', 'term.session'])
            ->where('id', $invoiceId)->where('tenant_id', $request->user()->tenant_id)->first();
        abort_unless($invoice && $students->contains('id', $invoice->student_id), 403,
            'This invoice does not belong to a child linked to your account.');
        return $invoice;
    }

    private function childInvoices(int $studentId)
    {
        return Invoice::with(['student', 'term.session'])->where('student_id', $studentId)
            ->latest()->limit(50)->get()->map(fn (Invoice $invoice) => $this->schoolInvoicePayload($invoice))->values();
    }







    private function parentPaymentCollection(Request $request, $students, ?int $studentId = null)
    {
        $studentIds = $students->pluck('id');
        $query = PaymentTransaction::where('tenant_id', $request->user()->tenant_id)
            ->whereIn('student_id', $studentIds)->latest('paid_at')->limit(100);
        if ($studentId) $query->where('student_id', $studentId);
        return $query->get()->map(fn (PaymentTransaction $payment) => $this->schoolPaymentPayload($payment))->values();
    }









    private function startTenantGateway(PaymentGatewayConfig $config, OnlinePaymentLog $log, ?string $name, string $email): ?string
    {
        $amount = (float) $log->amount;
        if ($config->gateway === 'paystack') {
            $response = Http::withToken($config->secret_key)->post('https://api.paystack.co/transaction/initialize', [
                'email' => $email, 'amount' => (int) round($amount * 100), 'currency' => 'NGN',
                'reference' => $log->reference, 'callback_url' => config('app.url').'/parent/fees',
            ]);
            return $response->successful() && $response->json('status') ? $response->json('data.authorization_url') : null;
        }
        if ($config->gateway === 'flutterwave') {
            $response = Http::withToken($config->secret_key)->post('https://api.flutterwave.com/v3/payments', [
                'tx_ref' => $log->reference, 'amount' => $amount, 'currency' => 'NGN',
                'redirect_url' => config('app.url').'/parent/fees',
                'customer' => ['email' => $email, 'name' => $name ?: 'EduCoreNG Parent'],
                'customizations' => ['title' => 'EduCoreNG School Fees', 'description' => 'School fee payment'],
            ]);
            return $response->successful() && $response->json('status') === 'success' ? $response->json('data.link') : null;
        }
        if ($config->gateway === 'monnify') {
            $base = $config->is_live ? 'https://api.monnify.com' : 'https://sandbox.monnify.com';
            $auth = Http::withBasicAuth($config->public_key, $config->secret_key)->post($base.'/api/v1/auth/login');
            $token = $auth->successful() ? $auth->json('responseBody.accessToken') : null;
            if (! $token || ! filled($config->contract_code)) return null;
            $response = Http::withToken($token)->post($base.'/api/v1/merchant/transactions/init-transaction', [
                'amount' => $amount, 'customerName' => $name ?: 'EduCoreNG Parent', 'customerEmail' => $email,
                'paymentReference' => $log->reference, 'paymentDescription' => 'EduCoreNG School Fees',
                'currencyCode' => 'NGN', 'contractCode' => $config->contract_code,
                'redirectUrl' => config('app.url').'/parent/fees', 'paymentMethods' => ['CARD', 'ACCOUNT_TRANSFER'],
            ]);
            return $response->successful() ? $response->json('responseBody.checkoutUrl') : null;
        }
        return null;
    }

    private function verifyTenantPayment(PaymentGatewayConfig $config, OnlinePaymentLog $log): bool
    {
        $amount = (float) $log->amount;
        $response = null;
        if ($config->gateway === 'paystack') {
            $response = Http::withToken($config->secret_key)->get('https://api.paystack.co/transaction/verify/'.rawurlencode($log->reference));
            $verified = $response->successful() && $response->json('status') === true
                && $response->json('data.status') === 'success'
                && $response->json('data.reference') === $log->reference
                && strtoupper((string) $response->json('data.currency')) === 'NGN'
                && (int) $response->json('data.amount') === (int) round($amount * 100);
        } elseif ($config->gateway === 'flutterwave') {
            $response = Http::withToken($config->secret_key)->get('https://api.flutterwave.com/v3/transactions/verify_by_reference', ['tx_ref' => $log->reference]);
            $data = $response->json('data') ?: [];
            $verified = $response->successful() && $response->json('status') === 'success'
                && ($data['status'] ?? null) === 'successful' && ($data['tx_ref'] ?? null) === $log->reference
                && strtoupper((string) ($data['currency'] ?? '')) === 'NGN'
                && abs((float) ($data['amount'] ?? 0) - $amount) < 0.01;
        } else {
            $base = $config->is_live ? 'https://api.monnify.com' : 'https://sandbox.monnify.com';
            $auth = Http::withBasicAuth($config->public_key, $config->secret_key)->post($base.'/api/v1/auth/login');
            $token = $auth->successful() ? $auth->json('responseBody.accessToken') : null;
            if (! $token) return false;
            $response = Http::withToken($token)->get($base.'/api/v1/merchant/transactions/query', ['paymentReference' => $log->reference]);
            $data = $response->json('responseBody') ?: [];
            $verified = $response->successful() && in_array($data['paymentStatus'] ?? null, ['PAID', 'OVERPAID'], true)
                && ($data['paymentReference'] ?? null) === $log->reference
                && strtoupper((string) ($data['currencyCode'] ?? '')) === 'NGN'
                && (float) ($data['amountPaid'] ?? 0) >= $amount;
        }
        if ($verified && $response) $log->update(['gateway_response' => json_encode($response->json())]);
        return $verified;
    }



    private function monnifyToken(array $cfg): ?string
    {
        $response = Http::withBasicAuth($cfg['api_key'], $cfg['secret'])->post($cfg['base'].'/api/v1/auth/login');
        return $response->successful() ? $response->json('responseBody.accessToken') : null;
    }



    private function schoolInvoicePayload(Invoice $invoice): array
    {
        return [
            'id' => $invoice->id,
            'student_id' => $invoice->student_id,
            'student_name' => $invoice->student?->full_name,
            'number' => $invoice->invoice_number,
            'term' => $invoice->term?->name,
            'session' => $invoice->session?->name ?? $invoice->term?->session?->name,
            'total_amount' => (float) $invoice->total_amount,
            'amount_paid' => (float) $invoice->amount_paid,
            'balance' => max(0, (float) $invoice->total_amount - (float) $invoice->amount_paid),
            'status' => $invoice->status,
            'can_pay' => $invoice->status !== 'paid' && ((float) $invoice->total_amount - (float) $invoice->amount_paid) > 0,
            'due_date' => optional($invoice->due_date)->toDateString(),
        ];
    }

    private function schoolPaymentPayload(PaymentTransaction $payment): array
    {
        return [
            'id' => $payment->id,
            'invoice_id' => $payment->invoice_id,
            'student_id' => $payment->student_id,
            'reference' => $payment->gateway_reference,
            'gateway' => $payment->gateway,
            'amount' => (float) $payment->amount_paid,
            'currency' => $payment->currency ?? 'NGN',
            'status' => $payment->status,
            'paid_at' => optional($payment->paid_at)->toIso8601String(),
        ];
    }
}

