<?php

namespace App\Http\Controllers\Api\V1;

use App\Http\Controllers\Controller;
use App\Http\Controllers\PaymentGatewayController;
use App\Models\OnlinePaymentLog;
use App\Models\PaymentTransaction;
use App\Models\StudentFeeInvoice;
use App\Services\SchoolFeePaymentService;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Http;
use Illuminate\Support\Str;

/**
 * Mobile API v1 routes in routes/api.php:
 *   Route::post('/v1/parent/fees/{invoice}/checkout', [MobilePaymentController::class, 'parentFeeCheckout']);
 *   Route::post('/v1/parent/fees/verify', [MobilePaymentController::class, 'verifyParentFeePayment']);
 *   Route::get('/v1/parent/fees/{invoice}/status', [MobilePaymentController::class, 'parentFeeInvoiceStatus']);
 *   Route::get('/v1/parent/fees/payments', [MobilePaymentController::class, 'parentFeePayments']);
 *   Route::post('/v1/fees/{invoice}/payments', [MobilePaymentController::class, 'recordBursarPayment']);
 *
 * Also wire public return endpoint in routes/web.php:
 *   Route::get('/mobile/fees/{gateway}/return', [MobilePaymentController::class, 'mobileGatewayReturn'])->name('mobile.fees.return');
 */
class MobilePaymentController extends Controller
{
    public function __construct(
        private readonly SchoolFeePaymentService $feeService,
        private readonly PaymentGatewayController $gatewayController
    ) {
    }

    public function parentFeeCheckout(Request $request, StudentFeeInvoice $invoice)
    {
        $gateway = strtolower((string) $request->input('gateway', 'paystack'));
        $balance = max(0.0, round((float) $invoice->total_amount - (float) $invoice->amount_paid, 2));
        if ($balance <= 0.0) {
            return response()->json(['message' => 'Invoice is already fully paid.'], 422);
        }

        $reference = 'MFEE-' . Str::upper(Str::random(12));
        $splits = $this->feeService->computeSubaccountSplits((int) $invoice->tenant_id, $balance);

        $log = OnlinePaymentLog::create([
            'tenant_id' => $invoice->tenant_id,
            'student_fee_invoice_id' => $invoice->id,
            'reference' => $reference,
            'gateway' => $gateway,
            'amount' => $balance,
            'currency' => 'NGN',
            'status' => 'pending',
            'meta' => ['source' => 'android', 'splits' => $splits],
        ]);

        $callbackUrl = route('mobile.fees.return', ['gateway' => $gateway, 'reference' => $reference]);
        $email = $request->user()?->email ?: 'parent@educoreng.online';

        if ($gateway === 'paystack') {
            $payload = [
                'email' => $email,
                'amount' => (int) round($balance * 100),
                'currency' => 'NGN',
                'reference' => $reference,
                'callback_url' => $callbackUrl,
            ];
            if (! empty($splits['splits'][0]['subaccount_code'])) {
                $payload['subaccount'] = $splits['splits'][0]['subaccount_code'];
            }
            $resp = Http::withToken(config('services.paystack.secret_key'))
                ->post('https://api.paystack.co/transaction/initialize', $payload);

            if (! $resp->successful() || ! $resp->json('status')) {
                $log->update(['status' => 'failed', 'gateway_response' => $resp->json()]);
                return response()->json(['message' => 'Could not initialize Paystack checkout.'], 502);
            }

            return response()->json([
                'reference' => $reference,
                'provider' => 'paystack',
                'amount' => $balance,
                'checkout_url' => $resp->json('data.authorization_url'),
                'splits' => $splits,
            ]);
        }

        if ($gateway === 'flutterwave') {
            $payload = [
                'tx_ref' => $reference,
                'amount' => $balance,
                'currency' => 'NGN',
                'redirect_url' => $callbackUrl,
                'customer' => [
                    'email' => $email,
                    'name' => $request->user()?->name ?: 'Parent',
                ],
            ];
            if (! empty($splits['splits'])) {
                $payload['subaccounts'] = collect($splits['splits'])->map(fn ($s) => [
                    'id' => $s['subaccount_code'],
                    'transaction_split_ratio' => $s['share_percent'],
                ])->values()->all();
            }
            $resp = Http::withToken(config('services.flutterwave.secret_key'))
                ->post('https://api.flutterwave.com/v3/payments', $payload);

            if (! $resp->successful() || $resp->json('status') !== 'success') {
                $log->update(['status' => 'failed', 'gateway_response' => $resp->json()]);
                return response()->json(['message' => 'Could not initialize Flutterwave checkout.'], 502);
            }

            return response()->json([
                'reference' => $reference,
                'provider' => 'flutterwave',
                'amount' => $balance,
                'checkout_url' => $resp->json('data.link'),
                'splits' => $splits,
            ]);
        }

        return response()->json([
            'reference' => $reference,
            'provider' => $gateway,
            'amount' => $balance,
            'checkout_url' => $callbackUrl,
            'splits' => $splits,
        ]);
    }

    /**
     * Hosted browser return endpoint: verifies payment on gateway before redirecting into Android app.
     */
    public function mobileGatewayReturn(Request $request, string $gateway)
    {
        $reference = (string) ($request->query('reference') ?: $request->query('trxref') ?: $request->query('tx_ref') ?: '');
        $txId = (string) $request->query('transaction_id', '');

        if ($reference !== '') {
            $verified = $this->gatewayController->verifyWithGateway($gateway, $reference, $txId);
            if ($verified['ok']) {
                $this->feeService->settleOnlinePayment(
                    reference: $reference,
                    gateway: $gateway,
                    verifiedAmountNgn: $verified['amount_ngn'],
                    currency: $verified['currency'],
                    gatewayPayload: $verified['raw'],
                    paidByName: $verified['payer_name'] ?: 'Mobile Checkout'
                );
            }
        }

        return redirect()->away('educore://payment/return?type=fee&reference=' . urlencode($reference));
    }

    public function verifyParentFeePayment(Request $request)
    {
        $reference = trim((string) $request->input('reference', ''));
        if ($reference === '') {
            return response()->json(['message' => 'Reference is required.'], 422);
        }

        $log = OnlinePaymentLog::query()->where('reference', $reference)->first();
        if (! $log) {
            return response()->json(['message' => 'Payment reference not found.'], 404);
        }

        if ($log->status === 'verified') {
            return response()->json([
                'verified' => true,
                'reference' => $reference,
                'invoice' => StudentFeeInvoice::find($log->student_fee_invoice_id),
            ]);
        }

        $verified = $this->gatewayController->verifyWithGateway($log->gateway, $reference);
        if (! $verified['ok']) {
            return response()->json([
                'verified' => false,
                'reference' => $reference,
                'message' => $verified['message'],
            ], 202);
        }

        $result = $this->feeService->settleOnlinePayment(
            reference: $reference,
            gateway: $log->gateway,
            verifiedAmountNgn: $verified['amount_ngn'],
            currency: $verified['currency'],
            gatewayPayload: $verified['raw'],
            paidByName: $request->user()?->name ?: 'Parent Checkout'
        );

        return response()->json([
            'verified' => true,
            'reference' => $reference,
            'invoice' => $result['invoice'],
            'transaction' => $result['transaction'],
        ]);
    }

    public function parentFeeInvoiceStatus(StudentFeeInvoice $invoice)
    {
        return response()->json(['invoice' => $invoice]);
    }

    public function parentFeePayments(Request $request)
    {
        $user = $request->user();
        $studentIds = $user->children()->pluck('id');
        $payments = PaymentTransaction::query()
            ->whereIn('student_id', $studentIds)
            ->orderByDesc('paid_at')
            ->limit(50)
            ->get();

        return response()->json(['payments' => $payments]);
    }

    public function recordBursarPayment(Request $request, StudentFeeInvoice $invoice)
    {
        $validated = $request->validate([
            'amount' => 'required|numeric|min:0.01',
            'gateway' => 'nullable|string|max:40',
            'paid_by_name' => 'nullable|string|max:120',
            'paid_by_phone' => 'nullable|string|max:40',
        ]);

        $result = $this->feeService->recordManualPayment(
            invoiceId: $invoice->id,
            tenantId: (int) $invoice->tenant_id,
            amount: (float) $validated['amount'],
            channel: (string) ($validated['gateway'] ?? 'cash'),
            paidByName: (string) ($validated['paid_by_name'] ?? $request->user()?->name ?? 'Bursar Desk'),
            paidByPhone: $validated['paid_by_phone'] ?? null,
            idempotencyKey: $request->header('Idempotency-Key')
        );

        return response()->json([
            'message' => $result['already_settled'] ? 'Payment already recorded (idempotent replay).' : 'Payment recorded.',
            'invoice' => $result['invoice'],
            'transaction' => $result['transaction'],
        ], $result['already_settled'] ? 200 : 201);
    }
}
