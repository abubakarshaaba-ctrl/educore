<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Support\Facades\Schema;

return new class extends Migration {
    public function up(): void
    {
        // Repair installations where the original migration was recorded but the
        // notification table is missing. Existing subscriptions are untouched.
        if (!Schema::hasTable('agent_chat_push_devices')) {
            (require database_path('migrations/2026_12_18_230000_create_agent_chat_push_devices.php'))->up();
        }
    }

    public function down(): void
    {
        // Do not drop existing notification subscriptions on rollback.
    }
};
