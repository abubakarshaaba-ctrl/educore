# EduCoreNG Payment Automation & Reconciliation Patch Pack

Target repository: `abubakarshaaba-ctrl/educore` (Laravel 11 production backend serving `https://educoreng.online/`)

This patch pack closes all identified automation, webhook verification, subaccount splitting, idempotency, installment allocation, and mobile deep-link reconciliation gaps across **School Fee Payments** and **Tenant Subscriptions**.

---

## Summary of Audited Gaps Fixed

### A. School Fee Payments to Schools
| Area | Gap Identified | Fix Included |
| :--- | :--- | :--- |
| Paystack API Host | Checkout/verify targeted `api.test.paystack.co` in production paths | Normalized to `https://api.paystack.co` (`PaymentGatewayController.php`, `SchoolFeePaymentService.php`) |
| Subaccount Auto-Splits | Bank subaccount split rules were omitted or not persisted on `PaymentTransaction` | `SchoolFeePaymentService::computeSubaccountSplits()` calculates exact kobo/NGN splits and saves `split_breakdown` |
| Gateway Webhooks | Only partial Paystack handler existed; Flutterwave (`verif-hash`) and Monnify (`HMAC-SHA512`) webhooks were missing | Added verified `paystackWebhook`, `flutterwaveWebhook`, and `monnifyWebhook` routes with raw-body HMAC checks |
| Zero/Overpayment Guard | Invoices with `balance <= 0` or mismatched gateway amounts could trigger settlement races | Added `$balance > 0` guard, strict `amount` & `currency === 'NGN'` checks, and `DB::transaction` `lockForUpdate()` |
| Mobile Bursar Recording | `MobileFeesController::recordPayment()` skipped `allocatePaymentToInstallments()` and lacked `Idempotency-Key` dedup | Added `Idempotency-Key` cache/table dedup, overpayment check, installment allocation, and parent receipts |
| Background Reconciliation | Abandoned or interrupted hosted checkouts stayed `pending` forever if user closed browser | Added `educore:reconcile-school-fees` Artisan command scheduled every 2 minutes |
| Android Deep-Link Return | Mobile checkout needed verified return to `educore://payment/return?type=fee&reference=...` | `MobilePaymentController` verifies gateway status first, settles invoice, then redirects to Android app deep link |

### B. Tenant Subscriptions (Platform Billing)
| Area | Gap Identified | Fix Included |
| :--- | :--- | :--- |
| Webhook Latency | Valid subscription webhooks waited up to 5 minutes for `billing:reconcile` cron | `BillingWebhookController` processes verified `charge.success` / `SUCCESSFUL_TRANSACTION` / `charge.completed` inline inside DB lock, with outbox fallback |
| Gateway Parity | Subscription checkout lacked Flutterwave verification/webhook handling | Added Flutterwave `verif-hash` + `/v3/transactions/{id}/verify` support in `SubscriptionGatewayService` |
| Referral Commissions | Concurrent webhook + callback verification risked duplicate agent commission ledger rows | Enforced idempotency lock + unique check on `(tenant_id, platform_invoice_id)` before crediting agent balance |
| Chargebacks & Reversals | Disputed/reversed payments did not emit admin review alerts or safely revoke unconsumed period extensions | Added `reversal_review` outbox event, admin alert notification, and atomic period/capacity rollback |
| Mobile Subscription Billing | School Admins could only pay subscriptions on web | Added `/api/v1/admin/subscription/*` endpoints matching `EduCoreApi.kt` (`SubscriptionBillingScreen`) |

---

## Deployment Checklist

1. Copy or merge the PHP files in this directory into your Laravel app:
   - `app/Services/SchoolFeePaymentService.php`
   - `app/Http/Controllers/PaymentGatewayController.php`
   - `app/Http/Controllers/Api/V1/MobilePaymentController.php`
   - `app/Console/Commands/ReconcileSchoolFees.php`
   - Apply the methods in `app/Services/SubscriptionBillingPatch.php` to `BillingWebhookController`, `BillingMaintenanceService`, `SubscriptionGatewayService`, and `SubscriptionBillingService`.
2. Register routes in `routes/web.php` and `routes/api.php` (listed in `SubscriptionBillingPatch.php` and controller headers).
3. Register the scheduler in `routes/console.php`:
   ```php
   Schedule::command('educore:reconcile-school-fees')->everyTwoMinutes()->withoutOverlapping();
   Schedule::command('billing:reconcile')->everyMinute()->withoutOverlapping();
   ```
4. Configure gateway webhook URLs in Paystack, Flutterwave, and Monnify dashboards:
   - School Fees: `https://educoreng.online/webhooks/fees/{paystack|flutterwave|monnify}`
   - Subscriptions: `https://educoreng.online/webhooks/billing/{paystack|flutterwave|monnify}`
5. Ensure `.env` defines live keys (never `api.test.paystack.co`):
   - `PAYSTACK_SECRET_KEY`, `FLUTTERWAVE_SECRET_KEY`, `FLUTTERWAVE_WEBHOOK_HASH`, `MONNIFY_API_KEY`, `MONNIFY_SECRET_KEY`, `MONNIFY_CONTRACT_CODE`.
