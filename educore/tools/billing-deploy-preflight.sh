#!/bin/sh
set -eu
# Stop before migrations or rsync if the checkout lacks Laravel.
for file in artisan composer.json bootstrap/app.php config/app.php routes/web.php app/Models/Term.php app/Http/Controllers/DashboardController.php app/Http/Controllers/SelfDeployController.php app/Services/AcademicCycleService.php resources/views/dashboard/index.blade.php database/migrations/2025_01_01_000003_create_academic_foundation_tables.php; do
    test -s "educore/$file" || { echo "Missing or empty Laravel file: $file" >&2; exit 1; }
done
# Run additive migrations against the live environment before copying new code.
# Override PHP_BIN in the deployment environment if the host's default PHP is unsuitable.
PHP_BIN=${PHP_BIN:-php}
"$PHP_BIN" -r 'exit(PHP_VERSION_ID >= 80200 ? 0 : 1);'
LIVE_APP=/home/educoren/public_html/educore
MIGRATIONS="$(pwd)/educore/database/migrations"
test -f "$LIVE_APP/artisan"
test -d "$MIGRATIONS"
"$PHP_BIN" "$LIVE_APP/artisan" migrate --force --realpath --path="$MIGRATIONS"
# Do not trust a zero exit from a misconfigured CLI without booting and checking schema.
EDUCORE_LIVE_APP="$LIVE_APP" "$PHP_BIN" -r '
require getenv("EDUCORE_LIVE_APP")."/vendor/autoload.php";
$app = require getenv("EDUCORE_LIVE_APP")."/bootstrap/app.php";
$app->make(Illuminate\Contracts\Console\Kernel::class)->bootstrap();
exit(Illuminate\Support\Facades\Schema::hasTable("subscription_payment_attempts") && Illuminate\Support\Facades\Schema::hasColumn("platform_payments", "refunded_amount") ? 0 : 1);
'
