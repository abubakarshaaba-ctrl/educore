<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::create('facebook_outbox', function (Blueprint $table) {
            $table->id();
            $table->string('page', 32);
            $table->char('fingerprint', 64)->unique();
            $table->string('kind', 12);
            $table->string('state', 16)->default('pending');
            $table->unsignedBigInteger('expires');
            $table->text('payload')->nullable();
            $table->string('remote_id')->nullable();
            $table->index(['page', 'state', 'expires']);
        });
    }

    public function down(): void
    {
        Schema::dropIfExists('facebook_outbox');
    }
};
