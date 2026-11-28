<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::table('admissions', function (Blueprint $table) {
            $table->decimal('application_fee_due', 12, 2)->nullable();
            $table->string('application_fee_gateway', 24)->nullable();
            $table->timestamp('application_fee_paid_at')->nullable();
        });
    }

    public function down(): void
    {
        Schema::table('admissions', fn (Blueprint $table) => $table->dropColumn([
            'application_fee_due', 'application_fee_gateway', 'application_fee_paid_at',
        ]));
    }
};
