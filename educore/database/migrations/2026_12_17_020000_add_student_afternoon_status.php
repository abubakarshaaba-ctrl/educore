<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Schema;

return new class extends Migration {
    private const TABLES = ['attendance_records', 'parallel_curriculum_attendance_records'];

    public function up(): void
    {
        foreach (self::TABLES as $table) {
            if (!Schema::hasColumn($table, 'afternoon_status')) {
                Schema::table($table, function (Blueprint $blueprint) {
                    // status is the morning mark. Null afternoon identifies historical daily rows.
                    $blueprint->enum('afternoon_status', ['present', 'absent'])->nullable();
                });
            }
        }
    }

    public function down(): void
    {
        foreach (self::TABLES as $table) {
            if (Schema::hasColumn($table, 'afternoon_status') && DB::table($table)->whereNotNull('afternoon_status')->exists()) {
                throw new RuntimeException('Cannot remove recorded afternoon marks.');
            }
        }
        foreach (self::TABLES as $table) {
            if (Schema::hasColumn($table, 'afternoon_status')) {
                Schema::table($table, fn (Blueprint $blueprint) => $blueprint->dropColumn('afternoon_status'));
            }
        }
    }
};
