<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration {
    public function up(): void
    {
        Schema::table('students', function (Blueprint $t) {
            $t->index(['tenant_id','status','deleted_at'], 'billing_active_students_idx');
        });
        Schema::table('platform_invoices', function (Blueprint $t) {
            $t->string('operation', 20)->nullable();
            $t->string('currency', 3)->default('NGN');
            $t->unsignedBigInteger('amount_minor')->nullable();
            $t->unsignedInteger('capacity_before')->nullable();
            $t->unsignedBigInteger('subscription_period_id')->nullable()->index();
            $t->timestamp('period_starts_at')->nullable();
            $t->timestamp('period_ends_at')->nullable();
            $t->boolean('start_on_confirmation')->default(false);
            $t->string('terms_hash', 64)->nullable();
            $t->string('purchase_key', 100)->nullable()->unique();
            $t->timestamp('frozen_at')->nullable();
            $t->timestamp('reversed_at')->nullable();
            $t->text('cancellation_reason')->nullable();
        });
        Schema::create('subscription_periods', function (Blueprint $t) {
            $t->id(); $t->unsignedBigInteger('tenant_id')->index();
            $t->unsignedBigInteger('invoice_id')->nullable()->unique();
            $t->timestamp('starts_at'); $t->timestamp('ends_at');
            $t->unsignedInteger('capacity'); $t->string('billing_cycle', 20);
            $t->boolean('legacy')->default(false); $t->timestamp('reversed_at')->nullable();
            $t->timestamps(); $t->index(['tenant_id', 'starts_at', 'ends_at']);
        });
        Schema::create('subscription_payment_attempts', function (Blueprint $t) {
            $t->id(); $t->unsignedBigInteger('invoice_id')->index(); $t->unsignedBigInteger('tenant_id')->index();
            $t->string('reference', 100)->unique(); $t->string('gateway', 30);
            $t->string('provider_mode', 10)->default('live');
            $t->string('provider_transaction_id', 120)->nullable();
            $t->unique(['gateway', 'provider_mode', 'provider_transaction_id'], 'subscription_provider_transaction_unique');
            $t->string('status', 30)->default('created')->index();
            $t->unsignedBigInteger('amount_minor'); $t->string('currency', 3)->default('NGN');
            $t->string('terms_hash', 64); $t->text('checkout_url')->nullable();
            $t->unsignedBigInteger('verified_amount_minor')->nullable(); $t->string('verified_currency', 3)->nullable();
            $t->timestamp('verified_at')->nullable(); $t->timestamp('applied_at')->nullable();
            $t->timestamp('refunded_at')->nullable(); $t->string('refund_reference',150)->nullable()->unique();
            $t->unsignedBigInteger('refunded_minor')->default(0);
            $t->unsignedBigInteger('confirmed_by')->nullable();
            $t->string('evidence_reference', 150)->nullable()->unique();
            $t->text('confirmation_reason')->nullable(); $t->text('last_error')->nullable();
            $t->unsignedInteger('verification_attempts')->default(0); $t->timestamp('last_checked_at')->nullable();
            $t->timestamps();
        });
        Schema::create('subscription_entitlement_events', function (Blueprint $t) {
            $t->id(); $t->unsignedBigInteger('tenant_id')->index();
            $t->unsignedBigInteger('invoice_id')->nullable()->index();
            $t->unsignedBigInteger('attempt_id')->nullable()->unique();
            $t->unsignedBigInteger('period_id')->nullable()->index();
            $t->unsignedBigInteger('reversal_of_id')->nullable()->unique();
            $t->string('operation', 30); $t->integer('capacity_before'); $t->integer('capacity_after');
            $t->unsignedBigInteger('amount_minor')->nullable();
            $t->timestamp('starts_at')->nullable(); $t->timestamp('ends_at')->nullable();
            $t->unsignedBigInteger('actor_id')->nullable(); $t->string('evidence_reference', 150)->nullable()->unique();
            $t->text('reason')->nullable(); $t->timestamp('created_at');
        });
        Schema::create('subscription_billing_outbox', function (Blueprint $t) {
            $t->id(); $t->unsignedBigInteger('tenant_id')->index(); $t->string('event_key', 150)->unique();
            $t->string('type', 30); $t->text('payload'); $t->timestamp('available_at')->index();
            $t->timestamp('sent_at')->nullable(); $t->unsignedInteger('attempts')->default(0);
            $t->text('last_error')->nullable(); $t->timestamps();
        });
        Schema::table('platform_payments', function (Blueprint $t) {
            $t->unsignedBigInteger('invoice_id')->nullable()->index();
            $t->unsignedBigInteger('subscription_attempt_id')->nullable()->unique();
            $t->timestamp('reversed_at')->nullable();
            $t->decimal('refunded_amount',12,2)->default(0);
        });
    }

    public function down(): void
    {
        // Financial history is retained. A code rollback must not erase verified payments or entitlements.
        throw new RuntimeException('This financial-ledger migration requires a reviewed data-preserving rollback.');
    }
};
