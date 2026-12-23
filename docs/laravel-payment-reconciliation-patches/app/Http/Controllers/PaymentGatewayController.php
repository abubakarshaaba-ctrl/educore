<?php

namespace App\Http\Controllers;

use App\Models\OnlinePaymentLog;
use App\Models\StudentFeeInvoice;
use App\Services\SchoolFeePaymentService;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Http;
use Illuminate\Support\Str;

/**
 * Routes to wire in routes/web.php:
 *   Route::post('/fees/invoices/{invoice}/checkout', [PaymentGatewayController::class, 'checkout'])->name('fees.checkout');
 *   Route::get('/fees/gateway/{gateway}/callback', [PaymentGatewayController::class, 'callback'])->name('fees.gateway.callback');
 *   Route::post('/webhooks/fees/paystack', [PaymentGatewayController::class, 'paystackWebhook'])->withoutMiddleware([\Illuminate\Foundation\Http\Middleware\VerifyCsrfToken::class]);
 *   Route::post('/webhooks/fees/flutterwave', [PaymentGatewayController::class, 'flutterwaveWebhook'])->withoutMiddleware([\Illuminate\Foundation\Http\Middleware\VerifyCsrfToken::class]);
 *   Route::post('/webhooks/fees/monnify', [PaymentGatewayController::class, 'monnifyWebhook'])->withoutMiddleware([\Illuminate\Foundation\Http\Middleware\VerifyCsrfToken::class]);
 */
class PaymentGatewayController extends Controller
{
    public function __construct(private readonly SchoolFeePaymentService $feeService)
    {
    }

    public function checkout(Request $request, StudentFeeInvoice $invoice)
    {
        $gateway = strtolower((string) $request->input('gateway', 'paystack'));
        $balance = max(0.0, round((float) $invoice->total_amount - (float) $invoice->amount_paid, 2));
        if ($balance <= 0.0) {
            return back()->with('error', 'This invoice is already settled.');
        }

        $reference = 'FEE-' . Str::upper(Str::random(12));
        $splits = $this->feeService->computeSubaccountSplits((int) $invoice->tenant_id, $balance);

        $log = OnlinePaymentLog::create([
            'tenant_id' => $invoice->tenant_id,
            'student_fee_invoice_id' => $invoice->id,
            'reference' => $reference,
            'gateway' => $gateway,
            'amount' => $balance,
            'currency' => 'NGN',
            'status' => 'pending',
            'meta' => ['splits' => $splits],
        ]);

        $callbackUrl = route('fees.gateway.callback', ['gateway' => $gateway, 'reference' => $reference]);
        $email = $invoice->student?->guardian_email ?: auth()->user()?->email ?: 'billing@educoreng.online';

        if ($gateway === 'paystack') {
            $payload = [
                'email' => $email,
                'amount' => (int) round($balance * 100),
                'currency' => 'NGN',
                'reference' => $reference,
                'callback_url' => $callbackUrl,
                'metadata' => [
                    'invoice_id' => $invoice->id,
                    'tenant_id' => $invoice->tenant_id,
                    'splits' => $splits['splits'],
                ],
            ];
            if (! empty($splits['splits'][0]['subaccount_code'])) {
                $payload['subaccount'] = $splits['splits'][0]['subaccount_code'];
            }

            $response = Http::withToken(config('services.paystack.secret_key'))
                ->post('https://api.paystack.co/transaction/initialize', $payload);

            if (! $response->successful() || ! $response->json('status')) {
                $log->update(['status' => 'failed', 'gateway_response' => $response->json()]);
                return back()->with('error', 'Unable to initialize Paystack checkout.');
            }

            return redirect()->away($response->json('data.authorization_url'));
        }

        if ($gateway === 'flutterwave') {
            $payload = [
                'tx_ref' => $reference,
                'amount' => $balance,
                'currency' => 'NGN',
                'redirect_url' => $callbackUrl,
                'customer' => [
                    'email' => $email,
                    'name' => $invoice->student?->full_name ?: 'Guardian',
                ],
                'meta' => [
                    'invoice_id' => $invoice->id,
                    'tenant_id' => $invoice->tenant_id,
                ],
            ];
            if (! empty($splits['splits'])) {
                $payload['subaccounts'] = collect($splits['splits'])->map(fn ($s) => [
                    'id' => $s['subaccount_code'],
                    'transaction_split_ratio' => $s['share_percent'],
                ])->values()->all();
            }

            $response = Http::withToken(config('services.flutterwave.secret_key'))
                ->post('https://api.flutterwave.com/v3/payments', $payload);

            if (! $response->successful() || $response->json('status') !== 'success') {
                $log->update(['status' => 'failed', 'gateway_response' => $response->json()]);
                return back()->with('error', 'Unable to initialize Flutterwave checkout.');
            }

            return redirect()->away($response->json('data.link'));
        }

        if ($gateway === 'monnify') {
            $auth = base64_encode(config('services.monnify.api_key') . ':' . config('services.monnify.secret_key'));
            $tokenResp = Http::withHeaders(['Authorization' => "Basic {$auth}"])
                ->post(rtrim(config('services.monnify.base_url', 'https://api.monnify.com'), '/') . '/api/v1/auth/login');
            $accessToken = $tokenResp->json('responseBody.accessToken');

            $payload = [
                'amount' => $balance,
                'customerName' => $invoice->student?->full_name ?: 'Guardian',
                'customerEmail' => $email,
                'paymentReference' => $reference,
                'paymentDescription' => "School Fees {$invoice->invoice_number}",
                'currencyCode' => 'NGN',
                'contractCode' => config('services.monnify.contract_code'),
                'redirectUrl' => $callbackUrl,
            ];
            if (! empty($splits['splits'])) {
                $payload['incomeSplitConfig'] = collect($splits['splits'])->map(fn ($s) => [
                    'subAccountCode' => $s['subaccount_code'],
                    'splitPercentage' => $s['share_percent'],
                    'feePercentage' => $s['share_percent'],
                ])->values()->all();
            }

            $initResp = Http::withToken($accessToken)
                ->post(rtrim(config('services.monnify.base_url', 'https://api.monnify.com'), '/') . '/api/v1/merchant/transactions/init-transaction', $payload);

            if (! $initResp->successful() || ! $initResp->json('requestSuccessful')) {
                $log->update(['status' => 'failed', 'gateway_response' => $initResp->json()]);
                return back()->with('error', 'Unable to initialize Monnify checkout.');
            }

            return redirect()->away($initResp->json('responseBody.checkoutUrl'));
        }

        return back()->with('error', 'Unsupported payment gateway.');
    }

    public function callback(Request $request, string $gateway)
    {
        $reference = (string) ($request->query('reference') ?: $request->query('trxref') ?: $request->query('tx_ref') ?: '');
        $transactionId = (string) $request->query('transaction_id', '');

        if ($reference === '') {
            return redirect('/fees')->with('error', 'Missing payment reference.');
        }

        $verified = $this->verifyWithGateway($gateway, $reference, $transactionId);
        if (! $verified['ok']) {
            return redirect('/fees')->with('error', $verified['message']);
        }

        $this->feeService->settleOnlinePayment(
            reference: $reference,
            gateway: $gateway,
            verifiedAmountNgn: $verified['amount_ngn'],
            currency: $verified['currency'],
            gatewayPayload: $verified['raw'],
            paidByName: $verified['payer_name'] ?: 'Online Checkout'
        );

        return redirect('/fees')->with('success', "Payment {$reference} confirmed and invoice updated.");
    }

    public function paystackWebhook(Request $request)
    {
        $raw = $request->getContent();
        $signature = (string) $request->header('x-paystack-signature');
        $expected = hash_hmac('sha512', $raw, (string) config('services.paystack.secret_key'));

        if ($signature === '' || ! hash_equals($expected, $signature)) {
            return response()->json(['message' => 'Invalid signature'], 401);
        }

        $event = $request->input('event');
        $data = $request->input('data', []);
        if ($event === 'charge.success' && ($data['status'] ?? '') === 'success') {
            $reference = (string) ($data['reference'] ?? '');
            $amountNgn = ((float) ($data['amount'] ?? 0)) / 100.0;
            $currency = (string) ($data['currency'] ?? 'NGN');
            if ($reference !== '' && $amountNgn > 0) {
                $this->feeService->settleOnlinePayment($reference, 'paystack', $amountNgn, $currency, $data);
            }
        }

        return response()->json(['received' => true]);
    }

    public function flutterwaveWebhook(Request $request)
    {
        $sig = (string) $request->header('verif-hash');
        $expected = (string) config('services.flutterwave.webhook_hash');
        if ($expected === '' || ! hash_equals($expected, $sig)) {
            return response()->json(['message' => 'Invalid signature'], 401);
        }

        $data = $request->input('data', []);
        if (($request->input('event') === 'charge.completed' || ($data['status'] ?? '') === 'successful')
            && ($data['status'] ?? '') === 'successful'
        ) {
            $reference = (string) ($data['tx_ref'] ?? '');
            $amountNgn = (float) ($data['amount'] ?? 0);
            $currency = (string) ($data['currency'] ?? 'NGN');
            if ($reference !== '' && $amountNgn > 0) {
                $this->feeService->settleOnlinePayment($reference, 'flutterwave', $amountNgn, $currency, $data);
            }
        }

        return response()->json(['received' => true]);
    }

    public function monnifyWebhook(Request $request)
    {
        $raw = $request->getContent();
        $sig = (string) $request->header('monnify-signature');
        $expected = hash_hmac('sha512', $raw, (string) config('services.monnify.secret_key'));

        if ($sig === '' || ! hash_equals($expected, $sig)) {
            return response()->json(['message' => 'Invalid signature'], 401);
        }

        $eventType = $request->input('eventType');
        $data = $request->input('eventData', []);
        if ($eventType === 'SUCCESSFUL_TRANSACTION' && ($data['paymentStatus'] ?? '') === 'PAID') {
            $reference = (string) ($data['paymentReference'] ?? '');
            $amountNgn = (float) ($data['amountPaid'] ?? 0);
            $currency = (string) ($data['currency'] ?? 'NGN');
            if ($reference !== '' && $amountNgn > 0) {
                $this->feeService->settleOnlinePayment($reference, 'monnify', $amountNgn, $currency, $data);
            }
        }

        return response()->json(['received' => true]);
    }

    public function verifyWithGateway(string $gateway, string $reference, string $transactionId = ''): array
    {
        if ($gateway === 'paystack') {
            $resp = Http::withToken(config('services.paystack.secret_key'))
                ->get("https://api.paystack.co/transaction/verify/{$reference}");
            $data = $resp->json('data', []);
            if ($resp->successful() && ($data['status'] ?? '') === 'success') {
                return [
                    'ok' => true,
                    'amount_ngn' => ((float) ($data['amount'] ?? 0)) / 100.0,
                    'currency' => (string) ($data['currency'] ?? 'NGN'),
                    'payer_name' => (string) ($data['customer']['email'] ?? ''),
                    'raw' => $data,
                ];
            }
            return ['ok' => false, 'message' => 'Paystack payment not yet completed.'];
        }

        if ($gateway === 'flutterwave') {
            $url = $transactionId !== ''
                ? "https://api.flutterwave.com/v3/transactions/{$transactionId}/verify"
                : "https://api.flutterwave.com/v3/transactions/verify_by_reference?tx_ref={$reference}";
            $resp = Http::withToken(config('services.flutterwave.secret_key'))->get($url);
            $data = $resp->json('data', []);
            if ($resp->successful() && ($data['status'] ?? '') === 'successful') {
                return [
                    'ok' => true,
                    'amount_ngn' => (float) ($data['amount'] ?? 0),
                    'currency' => (string) ($data['currency'] ?? 'NGN'),
                    'payer_name' => (string) ($data['customer']['name'] ?? ''),
                    'raw' => $data,
                ];
            }
            return ['ok' => false, 'message' => 'Flutterwave payment not yet completed.'];
        }

        if ($gateway === 'monnify') {
            $auth = base64_encode(config('services.monnify.api_key') . ':' . config('services.monnify.secret_key'));
            $base = rtrim(config('services.monnify.base_url', 'https://api.monnify.com'), '/');
            $tokenResp = Http::withHeaders(['Authorization' => "Basic {$auth}"])->post("{$base}/api/v1/auth/login");
            $accessToken = $tokenResp->json('responseBody.accessToken');
            $resp = Http::withToken($accessToken)
                ->get("{$base}/api/v2/transactions/" . urlencode($reference));
            $body = $resp->json('responseBody', []);
            if ($resp->successful() && ($body['paymentStatus'] ?? '') === 'PAID') {
                return [
                    'ok' => true,
                    'amount_ngn' => (float) ($body['amountPaid'] ?? 0),
                    'currency' => (string) ($body['currencyCode'] ?? 'NGN'),
                    'payer_name' => (string) ($body['customer']['name'] ?? ''),
                    'raw' => $body,
                ];
            }
            return ['ok' => false, 'message' => 'Monnify payment not yet completed.'];
        }

        return ['ok' => false, 'message' => 'Unknown gateway'];
    }
}
