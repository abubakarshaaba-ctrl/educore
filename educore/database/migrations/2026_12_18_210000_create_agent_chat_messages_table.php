<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration {
    public function up(): void
    {
        Schema::create('agent_chat_messages', function (Blueprint $table) {
            $table->id();
            // A null recipient identifies the shared active-agents group.
            $table->foreignId('private_agent_id')->nullable()->constrained('platform_agents')->cascadeOnDelete();
            $table->foreignId('sender_agent_id')->nullable()->constrained('platform_agents')->cascadeOnDelete();
            $table->unsignedBigInteger('sender_admin_id')->nullable();
            $table->string('sender_name');
            $table->text('body');
            $table->timestamp('created_at');
            $table->index(['private_agent_id', 'id']);
        });
    }

    public function down(): void
    {
        Schema::dropIfExists('agent_chat_messages');
    }
};
