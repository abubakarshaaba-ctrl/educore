<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::table('admission_portal_settings', fn (Blueprint $table) => $table->unsignedBigInteger('transfer_bank_id')->nullable());
        Schema::table('admissions', function (Blueprint $table) {
            $table->unsignedBigInteger('transfer_bank_id')->nullable();
            $table->string('transfer_reference', 100)->nullable();
            $table->unsignedBigInteger('transfer_verified_by')->nullable();
            $table->index(['tenant_id', 'transfer_reference']);
        });
    }

    public function down(): void
    {
        Schema::table('admissions', function (Blueprint $table) {
            $table->dropIndex(['tenant_id', 'transfer_reference']);
            $table->dropColumn(['transfer_bank_id', 'transfer_reference', 'transfer_verified_by']);
        });
        Schema::table('admission_portal_settings', fn (Blueprint $table) => $table->dropColumn('transfer_bank_id'));
    }
};

