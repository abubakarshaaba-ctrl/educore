<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration {
    public function up(): void
    {
        Schema::create('agent_chat_push_devices', function (Blueprint $table) {
            $table->id();
            $table->char('token_hash', 64)->unique();
            $table->text('token');
            $table->foreignId('agent_id')->nullable()->constrained('platform_agents')->cascadeOnDelete();
            $table->foreignId('admin_id')->nullable()->constrained('users')->cascadeOnDelete();
            $table->unsignedBigInteger('last_message_id');
        });
    }

    public function down(): void
    {
        Schema::dropIfExists('agent_chat_push_devices');
    }
};
