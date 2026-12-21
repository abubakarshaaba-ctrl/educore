<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::create('marketing_analytics_daily', function (Blueprint $table) {
            $table->date('day');
            $table->string('channel', 32);
            $table->string('event', 32);
            $table->string('path', 120)->default('');
            $table->unsignedBigInteger('hits')->default(0);
            $table->unique(['day', 'channel', 'event', 'path'], 'marketing_daily_bucket');
            $table->index(['event', 'day'], 'marketing_event_day');
        });
    }

    public function down(): void
    {
        Schema::dropIfExists('marketing_analytics_daily');
    }
};
