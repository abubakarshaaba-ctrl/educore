<?php

namespace App\Console\Commands;

use App\Http\Controllers\PaymentGatewayController;
use App\Models\OnlinePaymentLog;
use App\Services\SchoolFeePaymentService;
use Illuminate\Console\Command;

/**
 * Schedule in routes/console.php:
 *   Schedule::command('educore:reconcile-school-fees')->everyTwoMinutes()->withoutOverlapping();
 */
class ReconcileSchoolFees extends Command
{
    protected $signature = 'educore:reconcile-school-fees {--limit=50}';
    protected $description = 'Poll pending online fee checkout logs against gateways and reconcile settled invoices.';

    public function handle(
        PaymentGatewayController $gatewayController,
        SchoolFeePaymentService $feeService
    ): int {
        $logs = OnlinePaymentLog::query()
            ->where('status', 'pending')
            ->where('created_at', '<=', now()->subMinutes(1))
            ->orderBy('created_at')
            ->limit((int) $this->option('limit'))
            ->get();

        $settled = 0;
        $expired = 0;

        foreach ($logs as $log) {
            $verified = $gatewayController->verifyWithGateway($log->gateway, $log->reference);
            if ($verified['ok']) {
                $feeService->settleOnlinePayment(
                    reference: $log->reference,
                    gateway: $log->gateway,
                    verifiedAmountNgn: $verified['amount_ngn'],
                    currency: $verified['currency'],
                    gatewayPayload: $verified['raw'],
                    paidByName: $verified['payer_name'] ?: 'Auto Reconciler'
                );
                $settled++;
                continue;
            }

            if ($log->created_at->lt(now()->subHours(24))) {
                $log->update(['status' => 'expired']);
                $expired++;
            }
        }

        $this->info("Reconciled {$settled} fee payment(s); expired {$expired} stale log(s).");
        return self::SUCCESS;
    }
}
