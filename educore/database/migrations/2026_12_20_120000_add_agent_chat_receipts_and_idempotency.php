<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration {
    public function up(): void
    {
        // Additive receipt metadata. Historical rows keep receipt_tracked = false
        // so they are never surfaced as newly unread or retroactively acknowledged.
        if (Schema::hasTable('agent_chat_messages')) {
            Schema::table('agent_chat_messages', function (Blueprint $table) {
                if (!Schema::hasColumn('agent_chat_messages', 'client_message_id')) {
                    $table->string('client_message_id', 100)->nullable();
                }
                if (!Schema::hasColumn('agent_chat_messages', 'receipt_tracked')) {
                    $table->boolean('receipt_tracked')->default(false);
                }
            });
        }

        if (!Schema::hasTable('agent_chat_message_receipts')) {
            Schema::create('agent_chat_message_receipts', function (Blueprint $table) {
                $table->id();
                $table->unsignedBigInteger('message_id');
                $table->string('recipient_type', 16);
                $table->unsignedBigInteger('recipient_id');
                $table->timestamp('delivered_at')->nullable();
                $table->timestamp('read_at')->nullable();
                $table->timestamps();
                $table->unique(['message_id', 'recipient_type', 'recipient_id'], 'agent_chat_receipt_unique');
                $table->index(['recipient_type', 'recipient_id', 'read_at'], 'agent_chat_receipt_recipient_unread');
                $table->foreign('message_id')->references('id')->on('agent_chat_messages')->cascadeOnDelete();
            });
        }

        if (!Schema::hasTable('agent_chat_message_requests')) {
            Schema::create('agent_chat_message_requests', function (Blueprint $table) {
                $table->id();
                $table->string('sender_type', 16);
                $table->unsignedBigInteger('sender_id');
                $table->string('conversation_key', 64);
                $table->string('client_message_id', 100);
                $table->unsignedBigInteger('message_id')->nullable();
                $table->timestamps();
                $table->unique(
                    ['sender_type', 'sender_id', 'conversation_key', 'client_message_id'],
                    'agent_chat_request_idempotency_unique'
                );
                $table->index('message_id');
                $table->foreign('message_id')->references('id')->on('agent_chat_messages')->cascadeOnDelete();
            });
        }
    }

    public function down(): void
    {
        Schema::dropIfExists('agent_chat_message_requests');
        Schema::dropIfExists('agent_chat_message_receipts');
        if (Schema::hasTable('agent_chat_messages')) {
            Schema::table('agent_chat_messages', function (Blueprint $table) {
                $columns = array_values(array_filter(
                    ['client_message_id', 'receipt_tracked'],
                    fn (string $column) => Schema::hasColumn('agent_chat_messages', $column)
                ));
                if ($columns !== []) {
                    $table->dropColumn($columns);
                }
            });
        }
    }
};
