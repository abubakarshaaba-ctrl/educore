<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration {
    public function up(): void
    {
        if (Schema::hasTable('agent_activity_push_outbox')) return;
        Schema::create('agent_activity_push_outbox', function (Blueprint $table) {
            $table->id();
            $table->unsignedBigInteger('agent_id');
            $table->unsignedBigInteger('device_id');
            $table->string('event_key', 100);
            $table->string('kind', 32);
            $table->unsignedSmallInteger('attempts')->default(0);
            $table->timestamp('available_at')->index();
            $table->timestamps();
            $table->unique(['device_id', 'event_key']);
        });
    }
    public function down(): void
    {
        Schema::dropIfExists('agent_activity_push_outbox');
    }
};
