# Unified subscription billing

## Approved policy

50 active students are free. Verified payment is required before adding student capacity above the free limit. Subscription expiry does not disable existing school login or portal access; it produces a renewal warning while paid student capacity remains unavailable until payment is confirmed. Explicit platform suspension or inactive tenant status can still deny access. Termly purchases last 112 days; annual purchases last 365 days. Initial purchases and expired renewals start on confirmation. Early renewals start after the last paid period. Top-ups charge only added slots, prorated by remaining whole days, and never extend expiry. Group schools share their billing lead account and pooled active student count.

## Audit remediation

1. School-fee and subscription webhooks require valid configured signatures.
2. Settlement locks the account, invoice and attempt and commits money and entitlement together.
3. Each renewal has its own capacity; old higher capacity does not carry forward unpaid.
4. Web, mobile and public portal decisions use the same expiry policy.
5. Invoice terms and payment attempts are immutable and hashed; settlement verifies amount, currency, provider identity and environment.
6. References survive checkout failures; callbacks, signed webhooks and scheduled reconciliation recover payment.
7. Initial purchases, renewals and prorated top-ups have distinct operations.
8. Missing expiry never means unlimited paid access.
9. Group schools use one account and active student total.
10. Unpaid invoice cancellation requires evidence and cannot discard an unresolved charge.
11. Immutable entitlement history links receipts, actors, periods and reversals; external refunds are recorded separately from payment execution.
12. School administrators and superadmins share the billing workspace. Superadmin-only actions require independent verification evidence.
13. Inclusive paid-through dates and exclusive storage boundaries are consistent; durations are explicit.
14. Mobile subscription routes have one canonical registration and shared controller.
15. Reminder and payment-recovery work uses a durable outbox with retries and deduplication.

## Rollout and verification

Back up the production database and application before rollout. This migration preserves financial history and deliberately refuses automatic destructive rollback. Run on staging with production-like data first. Require the full repository CI suite before merging.

The cPanel deploy definition now runs a fail-closed preflight before copying application code. It requires PHP 8.2+, applies the repository migrations against the live environment, and checks the resulting schema. Set \`PHP_BIN\` if the host default CLI is unsuitable. Verify the host stops subsequent deployment tasks when preflight fails. Put the site in maintenance for the reviewed rollout and clear caches after release. Do not deploy code against the old schema. On failure restore the previous application and investigate; do not drop ledger tables.

Run \`php artisan billing:audit\` before and after rollout. Review every legacy invoice and pooled billing account flagged by the report. Existing dated paid caches are preserved as legacy periods, but unknown original cycles cannot be topped up until independently reconciled. Historical group-member receipts must be reconciled to the billing lead; do not sum historical capacities automatically.

Configure the host cron to run \`php artisan schedule:run\` every minute. Confirm \`billing:reconcile\` runs every five minutes and verify its health timestamp in the superadmin workspace. Configure Paystack and Monnify callbacks to \`/webhooks/subscriptions/paystack\` and \`/webhooks/subscriptions/monnify\`; verify provider-specific production credentials and signatures. Test-mode payments cannot activate production capacity.

Confirm a school at 50 can view billing, adding student 51 is blocked, an unconfirmed transfer changes no capacity, and one verified payment grants exactly the invoice quantity. Replay verification and webhook requests and confirm only one payment and entitlement are recorded. Exercise renewal, top-up, expiry warnings with continued access, pooled account ownership, refunds and scheduler retries.

Refund controls record externally completed and independently verified refunds; they never send money. Full reversals adjust entitlement, while excess-payment refunds preserve valid capacity.

## Validation limitations

Focused tests exercise real Laravel/Eloquent transactions and SQLite using a standalone bootstrap. They do not replace the full application suite, MySQL concurrency tests, production gateway sandbox checks, or authenticated browser testing. Shared Blade output renders for both roles. Native browser inspection was blocked by automatic approval review.
