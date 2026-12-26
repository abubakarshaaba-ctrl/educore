# Laravel recovery phase 3

Draft PR #176 remains isolated from master. Validation used PHP 8.4.27, PHPUnit 11.5.55 and SQLite in memory. No hosted data, deployment, live payment, or push delivery was involved.

The phase 2 baseline had 63 failures and 4 errors across 681 tests. Phase 3 passed all 683 tests with 4,450 assertions and no skips.

## Decisions and fixes

- Schools with up to 50 active students retain free access. Above 50, a paid period or valid grace period is required. On expiry, school administrators can sign in to renew. School operations are blocked, including student exam attempts. Account status, sign-out and required password changes remain available. Mobile bootstrap reports the lock and returns no modules or permissions.
- Calendar dates identify attendance records. Saving a register reuses the locked record and evaluates absence transitions before updating it.
- Mobile student threads and attachments require a matching student or current guardian relationship in the same school. The version 3 directory continues to address staff, parents and authorized audiences. No agent notification code changed.
- Parallel curriculum management and timetable operations use separate permissions. Repository access for teachers requires a grant. Lesson grounding requires approved, indexed, active platform sources with successful extraction.
- Regression fixtures now use the current billing ledger, message targets, Android exam bank path, LAN configuration and school settings. Tests reflect the recovered lesson section order, annual report titles, file download redirects, branding and responsive partials. Tests inspecting controller view data disable the HTML theme injector for those requests. SQLite uses a string for student status to support lifecycle states added by later MySQL migrations.

## Reproduce the native contract check and full suite

The recovery branch lacks Kotlin sources. The route test reads the Retrofit declarations and the agent chat worker's direct POST calls. It fails when the source is missing. From the repository root, with Laravel dependencies installed, a testing app key and an uncached testing configuration, use the following commands. Fetching the archived PR is only needed if its commit is absent locally.

```bash
git fetch origin refs/pull/174/head
revision=87d78b9d2c7650a7aa17dcc2fd8ec7bebf129778
source_root=$(mktemp -d)
git ls-tree -r --name-only "$revision" mobile-native |
  grep -E 'Api.kt$|NativeChatWork.kt$' |
  while read -r file; do
    mkdir -p "$source_root/$(dirname "$file")"
    git show "$revision:$file" > "$source_root/$file"
  done
cd educore
APP_ENV=testing DB_CONNECTION=sqlite DB_DATABASE=:memory: \
  EDUCORE_ANDROID_SOURCE="$source_root/mobile-native" \
  php -d memory_limit=768M vendor/bin/phpunit
```

This validates HTTP methods and paths against archived source. It does not establish Android build or device compatibility. Before release, verify the actual deployed schema and migrations on disposable MySQL staging, exercise renewal with sandbox payment credentials and validate the deployed mobile client separately.
