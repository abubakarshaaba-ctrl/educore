# Phase 4 — local MySQL staging

PR #176 remains a draft. Keep production on hold until the hosted checks below are complete.

## Database

PHP 8.4.27 and MySQL Community Server 8.4.13 ran in the cloud workspace. The server used a private Unix socket with TCP disabled. No live records or credentials were used.

- A fresh database initially failed with MySQL error 1071. Both unique storage paths are now limited to 768 characters to fit the 3,072-byte utf8mb4 index budget. The assessment component index has a shorter explicit name to avoid error 1059. These edits affect new migration runs. They do not resize existing columns.
- All 191 migrations completed from empty. A second database ran the 181 migrations through November 30, then the 10 December migrations. Both reported nothing pending. All 238 table definitions matched after ignoring auto-increment counters.
- The November baseline used recovered migrations. It does not represent a backup of the deployed database. MySQL can retain partial tables after a failed migration. Inspect schema and migration history before retrying on an existing database.

## Validation

- The full SQLite regression suite passed all 685 tests with 4,467 assertions using the Android sources documented in phase 3.

- MySQL passed 26 tests with 189 assertions covering renewal, staff navigation, repository permissions, curriculum grounding, mobile attendance and parallel curriculum access. A separate MySQL database passed 9 tests with 73 assertions covering checkout and the seven marketing analytics cases.
- SubscriptionCheckoutTest prevents stray HTTP requests. Paystack and Monnify responses are simulated. Both checkouts rejected another reference and credited one payment after repeated verification.
- The question bank remains accessible to authorized teachers through a web session. It is excluded from the native module list. Agent notification logic is unchanged.
- Composer production platform checks and Laravel config, event, route and view caching passed. The cached app registered 1,269 routes. In-process HTTPS requests returned 200 for the homepage, login and health check, 302 to login for anonymous billing access and 401 for anonymous API bootstrap.
- The Git archive contains the root PHP entry point, Apache rules, Composer lockfile, Laravel routes and all 191 migrations. It also contains Node entry points. It excludes local environment credentials and installed PHP dependencies.

## Hosted release gates

1. Use a disposable staging host with the target PHP extensions and MySQL settings. Take a restorable backup and rehearse restoring it with sensitive records sanitized. Compare the deployed migration ledger, indexes and column sizes with the recovery schema. Never run migrate:fresh on a shared database.
2. Verify private archive retrieval at the exact candidate commit, including the previous HTTP 404 scenario. Install locked Composer dependencies without development packages in a new release directory. Preserve environment secrets and persistent uploads. Confirm PHP handles requests, Apache rules protect the application directory and unrelated source files are not publicly served.
3. Test sandbox checkout and signed callback delivery using isolated provider accounts. Test-mode settlement requires a local or testing environment under the current billing guard. Keep live keys out of this rehearsal. Check duplicate events, failed payments, renewal access and matching ledger entries.
4. Exercise the installed Android build, school domains, staff, student and parent flows, background jobs and scheduled tasks. Verify rollback with the previous release and restored staging database before approving deployment.
