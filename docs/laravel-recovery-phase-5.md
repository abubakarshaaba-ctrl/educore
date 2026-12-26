# Phase 5 — archive and rollback rehearsal

## Release decision

Keep PR #176 in draft. No production deployment or backup was attempted. The workspace had no hosted staging connection, production backup source or payment provider sandbox credentials. All database work used synthetic data and private local sockets.

## Archive diagnosis

GitHub reported the repository as public with master as the default branch. Anonymous requests to the canonical GitHub API zipball endpoint returned HTTP 200. Both ZIPs passed CRC checks.

| Ref | Size in bytes | Local sync result |
| --- | ---: | --- |
| master at 0cdec50 | 5,544,321 | Rejected before any write because educore/artisan is missing |
| PR #176 at 7cf5d1f | 11,372,275 | 1,517 files copied to a disposable release directory |

The recovered self-deployer requests master. Running it now would target the incomplete tree. The old HTTP 404 was not reproduced. The source host's actual configuration and network path remain unknown. From the intended staging host, verify the repository name, requested revision, cached configuration and outbound GitHub redirect access. Compare anonymous and configured access without logging authorization headers or signed URLs. Verify the archive root against the approved revision before any sync.

## Local results

- The backup command now honors the configured Unix socket, uses distinct filenames and publishes a finished SQL file only after a successful nonempty dump. A simulated failed dump left the prior backup intact and removed partial output.
- A MySQL 8.4.13 dump of the local Phase 4 staging schema was restored onto a separate isolated MySQL instance. All 238 table definitions and 361 rows matched after normalizing redundant explicit utf8mb4 character set declarations. No migrations were pending.
- The sync routine assumes a provisioned Laravel directory. The rehearsal supplied artisan and the unchanged Composer manifests from the preceding recovery release. Both releases installed locked dependencies without development packages, built production caches and used local test settings.
- An atomic directory link switched from acc81cd to 7cf5d1f and back. The candidate used the restored database. The prior release used the original local database. All three stages returned 200 for home, login and health, 302 for signed-out billing and 401 for anonymous API bootstrap. These were in-process Laravel checks. The existing web deployer replaces individual files and does not provide this directory-level rollback.

## Remaining hosted checks

1. Create a protected production snapshot and record its timestamp and checksum privately. Restore to an isolated host with integrations disabled. Compare migration history, schema, tenant counts and financial totals. Sanitize data before opening staging access.
2. Install a pinned Laravel release in a separate staging directory. Verify the actual document root, TLS, Apache access rules, persistent storage and worker configuration. Keep production paths and credentials isolated.
3. Use sandbox-only accounts in the isolated test environment. Verify actual signed Paystack and Monnify callbacks, duplicate delivery and renewal. The production-mode guard rejects test payments. Keep the guard enabled.
4. Rehearse restoring the prior release and database on that host. Reconcile any writes since the snapshot before considering a real rollback. Confirm mobile compatibility and obtain a release decision before switching production.
