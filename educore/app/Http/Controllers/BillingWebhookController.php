<?php

namespace App\Http\Controllers;

use App\Services\Billing\SubscriptionGatewayService;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;

class BillingWebhookController extends Controller
{
    public function receive(Request $request, string $gateway, SubscriptionGatewayService $gateways)
    {
        $header = $gateway === 'paystack' ? 'x-paystack-signature' : 'monnify-signature';
        abort_unless($gateways->validSignature($gateway, $request->getContent(), $request->header($header)), 401, 'Invalid webhook signature.');
        $reference = $request->input($gateway === 'paystack' ? 'data.reference' : 'eventData.paymentReference');
        $attempt = DB::table('subscription_payment_attempts')->where('gateway', $gateway)->where('reference', $reference)->first();
        if (!$attempt) return response()->json(['received' => true]);
        $event = (string) $request->input($gateway === 'paystack' ? 'event' : 'eventType');
        if (in_array($event, ['charge.success','SUCCESSFUL_TRANSACTION'], true)) {
            if ($attempt->applied_at) return response()->json(['received' => true]);
            // A durable reconciliation intent is committed before acknowledgement. The worker re-verifies with the provider.
            DB::table('subscription_billing_outbox')->insertOrIgnore([
                'tenant_id' => $attempt->tenant_id, 'event_key' => 'verify:'.$attempt->id, 'type' => 'verify_payment',
                'payload' => json_encode(['reference' => $attempt->reference]), 'available_at' => now(), 'created_at' => now(), 'updated_at' => now(),
            ]);
        } elseif (str_contains(strtolower($event), 'refund') || str_contains(strtolower($event), 'dispute') || str_contains(strtolower($event), 'chargeback')) {
            DB::table('subscription_billing_outbox')->insertOrIgnore([
                'tenant_id' => $attempt->tenant_id, 'event_key' => 'review:'.$attempt->id.':'.hash('sha256', $event.':'.$request->getContent()),
                'type' => 'reversal_review', 'payload' => json_encode(['attempt_id' => $attempt->id, 'provider_event' => $event]),
                'available_at' => now(), 'created_at' => now(), 'updated_at' => now(),
            ]);
        }
        return response()->json(['received' => true]);
    }
}
