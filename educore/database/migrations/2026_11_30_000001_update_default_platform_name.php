<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        if (Schema::hasTable('platform_settings')) {
            DB::table('platform_settings')
                ->where('key', 'platform_name')
                ->where('value', 'EduCore')
                ->update(['value' => 'EduCoreNG']);
        }
    }

    public function down(): void
    {
        // A pre-existing custom name may already have been EduCoreNG.
    }
};
