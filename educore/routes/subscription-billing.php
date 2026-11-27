<?php

use App\Http\Controllers\BillingWorkspaceController;
use App\Http\Controllers\BillingWebhookController;
use Illuminate\Support\Facades\Route;

Route::middleware(['web','auth','active.account'])->prefix('billing/manage')->name('billing.v3.')->group(function () {
    Route::get('/', [BillingWorkspaceController::class, 'index'])->name('workspace');
    Route::post('quote', [BillingWorkspaceController::class, 'quote'])->name('quote');
    Route::post('invoices', [BillingWorkspaceController::class, 'generateInvoice'])->name('invoices');
    Route::get('invoices/{invoice}/pdf', [BillingWorkspaceController::class, 'downloadInvoice'])->whereNumber('invoice')->name('invoice.pdf');
    Route::post('invoices/{invoice}/checkout', [BillingWorkspaceController::class, 'checkout'])->name('checkout');
    Route::post('invoices/{invoice}/transfer', [BillingWorkspaceController::class, 'transfer'])->name('transfer');
    Route::post('invoices/{invoice}/cancel', [BillingWorkspaceController::class, 'cancel'])->name('cancel');
    Route::post('attempts/{attempt}/confirm', [BillingWorkspaceController::class, 'confirm'])->middleware('super.admin')->name('confirm');
    Route::post('verify', [BillingWorkspaceController::class, 'verify'])->middleware('throttle:20,1')->name('verify');
    Route::post('events/{event}/reverse', [BillingWorkspaceController::class, 'reverse'])->middleware('super.admin')->name('reverse');
    Route::post('invoices/{invoice}/reconcile-legacy', [BillingWorkspaceController::class, 'reconcileLegacy'])->middleware('super.admin')->name('legacy');
    Route::post('alerts/{alert}/resolve', [BillingWorkspaceController::class, 'resolveAlert'])->middleware('super.admin')->name('resolve-alert');
    Route::post('attempts/{attempt}/refund', [BillingWorkspaceController::class, 'recordRefund'])->middleware('super.admin')->name('refund');
});
Route::middleware('web')->get('billing/payment-return', [BillingWorkspaceController::class, 'callback'])->middleware('throttle:30,1')->name('billing.v3.callback');
Route::post('webhooks/subscriptions/{gateway}', [BillingWebhookController::class, 'receive'])->whereIn('gateway', ['paystack','monnify'])->name('billing.v3.webhook');
