<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration {
    public function up(): void
    {
        if (Schema::hasTable('agent_chat_push_devices') && !Schema::hasColumn('agent_chat_push_devices', 'native_key_hash')) {
            Schema::table('agent_chat_push_devices', function (Blueprint $table) {
                $table->char('native_key_hash', 64)->nullable()->unique('agent_chat_native_key_unique');
                $table->timestamp('native_token_invalid_at')->nullable()->index();
            });
        }
    }

    public function down(): void
    {
        if (Schema::hasTable('agent_chat_push_devices') && Schema::hasColumn('agent_chat_push_devices', 'native_key_hash')) {
            Schema::table('agent_chat_push_devices', function (Blueprint $table) {
                $table->dropUnique('agent_chat_native_key_unique');
                $table->dropIndex(['native_token_invalid_at']);
                $table->dropColumn(['native_key_hash', 'native_token_invalid_at']);
            });
        }
    }
};
