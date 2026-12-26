<?php

namespace App\Http\Controllers;

use App\Services\Notifications\PushNotificationService;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Artisan;
use Illuminate\Support\Facades\Http;
use Illuminate\Support\Facades\Storage;

/**
 * Shell-free deployment for shared hosting.
 *
 * cPanel's Git "Deploy HEAD Commit" requires shell access, which this host
 * does not grant, so .cpanel.yml never runs. This controller replaces it:
 * it downloads the GitHub zipball of master over HTTPS, extracts it, and
 * syncs the same paths .cpanel.yml would have rsynced, then clears caches.
 *
 * Trigger: GET /deploy/pull?token=<DEPLOY_TOKEN from .env>
 */
class SelfDeployController extends Controller
{
    private const REPO = 'abubakarshaaba-ctrl/educoreng';
    private const APK_ASSET_NAME = 'EduCore.apk';
    private const APK_CHECKSUM_ASSET_NAME = 'EduCore.apk.sha256';
    private const ANDROID_RELEASE_TAG_PREFIX = 'android-';
    private const MINIMUM_APK_BYTES = 1048576;

    /** Paths (relative to repo root) synced into the live tree. */
    private const SYNC_PATHS = [
        'educore/app/',
        'educore/routes/',
        'educore/resources/',
        'educore/marketing/blog/',
        'robots.txt',
        'sitemap.xml',
        'educore/config/',
        'educore/database/',
        'educore/bootstrap/app.php',
        'educore/bootstrap/providers.php',
        'educore/tools/',
        'educore/public/',
        'brand/',
        'assets/brand/',
        '.htaccess',
        'index.php',
        '.user.ini',
    ];

    /** Live files that must never be overwritten by stale Git-tracked copies. */
    private const PRESERVED_LIVE_PATHS = [
        'educore/public/downloads/EduCore.apk',
    ];

    /** Files intentionally retired from the live tree after a successful sync. */
    private const DEPRECATED_PATHS = [
        'brand/educore-premium-landing.png',
        'educore/public/brand/educore-premium-landing.png',
        'educore/app/Http/Controllers/ExamBodyRegistrationController.php',
        'educore/app/Models/ExamBodyRegistration.php',
        'educore/resources/views/exam-bodies/index.blade.php',
        // Retired diagnostics, historical SQL fixture, and unused backend-only branding.
        'educore/public/asc-debug.php',
        'educore/database/educore.sql',
        'educore/brand/educore-brand.css',
        'educore/brand/educore-icon.svg',
        'educore/brand/educore-logo-full.svg',
        'educore/brand/educore-logo-horizontal-dark.svg',
        'educore/brand/educore-logo-horizontal.svg',
        'educore/brand/favicon.svg',
        'educore/audit.php',
        'educore/test-gemini.php',
        // Stale deployed files whose modules were retired from the current route/provider tree.
        'educore/app/Http/Middleware/CheckRole.php',
        'educore/app/Http/Controllers/Api/MobilePlatformBroadcastController.php',
        'educore/app/Http/Controllers/ParallelCurriculumDiagnosticsController.php',
        'educore/app/Http/Controllers/ParallelCurriculumWorkspaceController.php',
        'educore/app/Http/Controllers/CertificateController.php',
        'educore/app/Services/Notifications/PlatformBroadcastPushListener.php',
        'educore/app/Models/TenantSubscription.php',
        'educore/app/Models/SubscriptionPlan.php',
        'educore/app/Models/CertificateIssuance.php',
        'educore/app/Models/TenantContext.php',
        'educore/resources/views/certificates/index.blade.php',
        'educore/resources/views/certificates/certificate-pdf.blade.php',
        'educore/resources/views/super/subscriptions.blade.php',
    ];

    public function pull(Request $request, PushNotificationService $push)
    {
        $expected = (string) (config('app.deploy_token') ?: self::derivedToken());

        if ($expected === '' || !hash_equals($expected, (string) $request->query('token'))) {
            abort(403, 'Invalid deploy token.');
        }

        // Keep running even if the gateway (Cloudflare) times out the request.
        @set_time_limit(0);
        @ignore_user_abort(true);

        $docroot = dirname(base_path()); // public_html
        $work    = storage_path('app/self-deploy');
        $zipPath = $work . '/repo.zip';

        @mkdir($work, 0755, true);

        // Older deployer versions expanded a second copy of the repository
        // under storage/app/self-deploy/tree. Remove any stale copy before
        // starting so abandoned files cannot consume the host's inode/quota
        // allowance or leave unwritable paths behind.
        $legacyExtractDir = $work . '/tree';
        $this->rrmdir($legacyExtractDir);

        // 1. Download the master zipball from GitHub. Public repos work
        //    anonymously; private repos use a server-side read-only token.
        //    Credentials are never accepted in the deployment URL.
        $ghToken = (string) config('app.deploy_gh_token', env('DEPLOY_GH_TOKEN', ''));

        $headers = ['User-Agent' => 'educore-self-deploy'];
        if ($ghToken !== '') {
            $headers['Authorization'] = 'Bearer ' . $ghToken;
        }

        // Download through a validated temporary file. Shared hosting has
        // occasionally returned a truncated/non-ZIP body while still reporting
        // HTTP 200, which previously surfaced only as {"step":"unzip"}.
        // Try GitHub's API zipball first, then the direct codeload endpoint.
        $downloadResult = $this->downloadRepositoryArchive($headers, $zipPath);
        if (! $downloadResult['ok']) {
            return response()->json([
                'ok' => false,
                'step' => 'download',
                'status' => $downloadResult['status'] ?? null,
                'hint' => $downloadResult['hint'],
                'archive_bytes' => $downloadResult['bytes'] ?? null,
                'free_bytes' => $downloadResult['free_bytes'] ?? null,
            ], 200);
        }

        // 2. Extract. Shared-host ZipArchive::extractTo() has intermittently
        // failed to create nested directories, so extract each entry manually.
        $zip = new \ZipArchive();
        $zipOpen = $zip->open($zipPath);
        if ($zipOpen !== true) {
            @unlink($zipPath);
            return response()->json([
                'ok' => false,
                'step' => 'unzip',
                'zip_error_code' => is_int($zipOpen) ? $zipOpen : null,
                'archive_bytes' => @filesize($zipPath) ?: ($downloadResult['bytes'] ?? null),
                'free_bytes' => @disk_free_space($work) ?: null,
                'hint' => 'Downloaded archive could not be opened as ZIP. The temporary archive was removed; retry deployment.',
            ], 500);
        }

        // 2. Stream only deployable ZIP entries directly into the live tree.
        // This intentionally avoids expanding a duplicate repository under
        // storage/app/self-deploy/tree. Shared hosts commonly enforce inode or
        // account quotas while disabling disk_free_space(), which made the old
        // extract-then-copy flow fail with "free bytes: unknown" even though
        // the final live destination itself remained writable.
        try {
            $copied = $this->syncZipToLiveTree($zip, $docroot);
        } catch (\Throwable $e) {
            $zip->close();
            @unlink($zipPath);

            return response()->json([
                'ok' => false,
                'step' => 'sync-zip',
                'hint' => mb_substr($e->getMessage(), 0, 400),
            ], 500);
        }
        $zip->close();

        // Shared-host copies do not prune removed source files. Delete only
        // explicitly retired paths so obsolete public assets cannot linger.
        $removed = 0;
        foreach (self::DEPRECATED_PATHS as $path) {
            $target = $docroot . '/' . $path;
            if (is_file($target) && @unlink($target)) {
                $removed++;
            }
        }

        // 4. Clear every Laravel cache before loading the new route/controller tree.
        // Manually deleting the common cache files is not sufficient when a
        // previous deployment created additional compiled caches (or when a
        // shared host keeps stale route/config bytecode alive). optimize:clear
        // is safe here and ensures /parallel-curriculum executes the version
        // just copied from master.
        foreach (glob(storage_path('framework/views') . '/*.php') ?: [] as $f) @unlink($f);
        foreach (['routes-v7.php', 'config.php', 'events.php', 'services.php', 'packages.php'] as $f) {
            @unlink(base_path('bootstrap/cache/' . $f));
        }

        try {
            Artisan::call('optimize:clear');
        } catch (\Throwable $e) {
            // Cache cleanup must never prevent the database migration from
            // running; the explicit file cleanup above remains the fallback.
        }

        $migrated = 'skipped';
        $migrationOk = true;
        try {
            Artisan::call('migrate', ['--force' => true]);
            $migrated = trim(Artisan::output()) ?: 'nothing to migrate';
        } catch (\Throwable $e) {
            $migrationOk = false;
            $migrated = 'error: ' . $e->getMessage();
        }

        if (! $migrationOk) {
            $opcacheReset = function_exists('opcache_reset') ? opcache_reset() : null;

            @unlink($zipPath);

            return response()->json([
                'ok' => false,
                'step' => 'migrate',
                'copied' => $copied,
                'removed' => $removed,
                'opcache_reset' => $opcacheReset,
                'migrated' => mb_substr($migrated, 0, 1000),
                'deployed_at' => now()->toDateTimeString(),
                'hint' => 'Code was copied, but a required database migration failed. Resolve the migration error before using the updated application.',
            ], 500);
        }

        // 5. Pull and verify the newest signed Android production release.
        // The last known-good APK remains untouched until the new APK and its
        // independently published checksum have both been validated.
        $apk = $this->syncLatestApk($headers, $docroot);

        // Only announce an Android update after the canonical /download/app
        // asset has been atomically replaced and checksum-verified. This avoids
        // notifying users while the public download URL still serves the
        // previous APK.
        $mobileRelease = $this->recordAndNotifyMobileRelease($apk, $push);

        // opcache_reset() only clears the CURRENT PHP-FPM worker's cache —
        // other workers keep serving stale bytecode until they individually
        // revalidate. The shipped .user.ini (opcache.validate_timestamps=1)
        // is the actual fix; this call is just a best-effort nudge for the
        // worker handling this request.
        $opcacheReset = function_exists('opcache_reset') ? opcache_reset() : null;

        // 6. Tidy up the workspace. There is no extracted repository tree in
        // the new streaming deploy path; only the downloaded archive remains.
        @unlink($zipPath);
        $this->rrmdir($legacyExtractDir);

        return response()->json([
            'ok'       => true,
            'deploy_mode' => 'zip-stream',
            'indexnow_last_accepted' => json_decode((string) @file_get_contents(storage_path('app/indexnow-last-response.json')), true),
            'copied'   => $copied,
            'removed'  => $removed,
            'apk'      => $apk,
            'mobile_release' => $mobileRelease,
            'opcache_reset' => $opcacheReset,
            'migrated' => mb_substr($migrated, 0, 500),
            'deployed_at' => now()->toDateTimeString(),
        ]);
    }

    /**
     * Deterministic fallback token derived from APP_KEY, so no .env edit is
     * needed on the server (cPanel editor risks BOM corruption). Retrieve it
     * once via tools/show-deploy-token.php or artisan tinker.
     */
    public static function derivedToken(): string
    {
        return hash_hmac('sha256', 'educore-self-deploy', (string) config('app.key'));
    }

    /**
     * Download master as a real ZIP file and reject HTML/JSON/truncated bodies.
     *
     * The archive is written atomically so a failed request can never leave a
     * corrupt repo.zip behind for the extraction step.
     */
    private function downloadRepositoryArchive(array $headers, string $zipPath): array
    {
        $tmpPath = $zipPath . '.tmp-' . bin2hex(random_bytes(5));
        @unlink($tmpPath);
        @unlink($zipPath);

        $sources = [
            'https://api.github.com/repos/' . self::REPO . '/zipball/master',
            'https://codeload.github.com/' . self::REPO . '/zip/refs/heads/master',
        ];

        $lastStatus = null;
        $lastHint = 'Repository archive download failed.';
        $lastBytes = 0;

        foreach ($sources as $source) {
            try {
                $response = Http::withHeaders($headers)
                    ->withOptions(['allow_redirects' => true])
                    ->timeout(180)
                    ->get($source);

                $lastStatus = $response->status();
                if (! $response->successful()) {
                    $lastHint = 'GitHub archive request failed with HTTP ' . $response->status() . '.';
                    continue;
                }

                $body = $response->body();
                $bytes = strlen($body);
                $lastBytes = $bytes;

                // Every GitHub ZIP starts with a PK local-file header. Checking
                // before writing catches rate-limit/error pages and truncated
                // proxy responses that may otherwise look like HTTP success.
                if ($bytes < 10240 || strncmp($body, "PK\x03\x04", 4) !== 0) {
                    $lastHint = 'GitHub returned an invalid or truncated ZIP archive.';
                    unset($body);
                    continue;
                }

                $freeBytes = @disk_free_space(dirname($zipPath));
                // Streaming deployment keeps only the ZIP plus one temporary
                // destination file at a time. Reserve a modest safety margin
                // instead of the old 3x-archive requirement used by full-tree
                // extraction.
                $minimumFree = $bytes + (16 * 1024 * 1024);
                if (is_numeric($freeBytes) && $freeBytes > 0 && $freeBytes < $minimumFree) {
                    unset($body);
                    return [
                        'ok' => false,
                        'status' => $lastStatus,
                        'bytes' => $bytes,
                        'free_bytes' => (int) $freeBytes,
                        'required_free_bytes' => $minimumFree,
                        'hint' => 'Insufficient free disk space for the deployment archive and streaming safety margin.',
                    ];
                }

                $written = @file_put_contents($tmpPath, $body, LOCK_EX);
                unset($body);

                if ($written !== $bytes) {
                    @unlink($tmpPath);
                    $lastHint = 'Unable to write the complete GitHub archive to the deployment workspace.';
                    continue;
                }

                clearstatcache(true, $tmpPath);
                $diskBytes = @filesize($tmpPath);
                if ($diskBytes !== $bytes) {
                    @unlink($tmpPath);
                    $lastHint = 'Deployment archive size changed while being written.';
                    continue;
                }

                if (! @rename($tmpPath, $zipPath)) {
                    @unlink($tmpPath);
                    $lastHint = 'Unable to atomically install the downloaded deployment archive.';
                    continue;
                }

                return [
                    'ok' => true,
                    'status' => $lastStatus,
                    'bytes' => $bytes,
                    'source' => $source,
                ];
            } catch (\Throwable $e) {
                @unlink($tmpPath);
                $lastHint = mb_substr($e->getMessage(), 0, 220);
            }
        }

        @unlink($tmpPath);
        @unlink($zipPath);

        return [
            'ok' => false,
            'status' => $lastStatus,
            'bytes' => $lastBytes,
            'free_bytes' => @disk_free_space(dirname($zipPath)) ?: null,
            'hint' => $lastHint,
        ];
    }

    /**
     * Stream deployable files directly from the GitHub ZIP into the live tree.
     *
     * No expanded repository copy is created. Every file is first written to a
     * temporary sibling path and then atomically renamed when possible, so a
     * failed write does not replace the last known-good live file.
     */
    private function syncZipToLiveTree(\ZipArchive $zip, string $docroot): int
    {
        // GitHub wraps every file in the same generated directory.
        $root = explode('/', (string) $zip->getNameIndex(0), 2)[0];
        $required = [
            'educore/artisan',
            'assets/brand/educore-logo-horizontal.svg',
            'educore/public/assets/brand/favicon.svg',
            'educore/resources/views/assets/index.blade.php',
            'educore/composer.json',
            'educore/bootstrap/app.php',
            'educore/config/app.php',
            'educore/routes/web.php',
            'educore/app/Models/Term.php',
            'educore/app/Http/Controllers/DashboardController.php',
            'educore/app/Http/Controllers/SelfDeployController.php',
            'educore/app/Services/AcademicCycleService.php',
            'educore/resources/views/dashboard/index.blade.php',
            'educore/database/migrations/2025_01_01_000003_create_academic_foundation_tables.php',
        ];
        foreach ($required as $path) {
            $entry = $zip->statName($root . '/' . $path);
            if (! $entry || $entry['size'] < 1) {
                throw new \RuntimeException("Incomplete Laravel archive. Missing or empty file {$path}");
            }
        }

        $copied = 0;

        for ($i = 0; $i < $zip->numFiles; $i++) {
            $name = $zip->getNameIndex($i);
            if (! is_string($name) || $name === '') {
                continue;
            }

            $name = ltrim(str_replace('\\', '/', $name), '/');
            if ($name === '' || str_contains($name, "\0")) {
                throw new \RuntimeException('Archive contains an invalid path.');
            }

            $segments = array_values(array_filter(
                explode('/', $name),
                static fn ($segment) => $segment !== ''
            ));

            if (in_array('..', $segments, true)) {
                throw new \RuntimeException('Archive contains an unsafe relative path.');
            }

            // GitHub zipballs always wrap repository content in one generated
            // root directory. Root/directory entries do not need to be written;
            // parent directories are created lazily for eligible files.
            if (count($segments) < 2 || str_ends_with($name, '/')) {
                continue;
            }

            $repoRelative = implode('/', array_slice($segments, 1));
            if (! $this->shouldExtractRepoPath($repoRelative)
                || in_array($repoRelative, self::PRESERVED_LIVE_PATHS, true)) {
                continue;
            }

            $target = $docroot . '/' . $repoRelative;
            $targetDir = dirname($target);
            if (! $this->ensureDirectory($targetDir)) {
                throw new \RuntimeException(
                    'Unable to create live parent directory for: ' . $repoRelative
                    . ' (' . $this->filesystemDiagnostics($targetDir) . ')'
                );
            }

            $source = $zip->getStream($name);
            if ($source === false) {
                throw new \RuntimeException('Unable to read archive entry: ' . $repoRelative);
            }

            $tmp = $target . '.deploytmp-' . bin2hex(random_bytes(5));
            $destination = @fopen($tmp, 'wb');
            if ($destination === false) {
                fclose($source);
                throw new \RuntimeException(
                    'Unable to create deployment temp file for: ' . $repoRelative
                    . ' (' . $this->filesystemDiagnostics($targetDir) . ')'
                );
            }

            $streamed = false;
            try {
                $streamed = stream_copy_to_stream($source, $destination);
            } finally {
                fclose($source);
                fclose($destination);
            }

            if ($streamed === false) {
                @unlink($tmp);
                throw new \RuntimeException(
                    'Unable to stream archive entry: ' . $repoRelative
                    . ' (' . $this->filesystemDiagnostics($targetDir) . ')'
                );
            }

            $stat = $zip->statIndex($i);
            $expectedBytes = is_array($stat) && isset($stat['size'])
                ? (int) $stat['size']
                : null;

            clearstatcache(true, $tmp);
            $writtenBytes = @filesize($tmp);
            if ($expectedBytes !== null
                && is_int($writtenBytes)
                && $writtenBytes !== $expectedBytes) {
                @unlink($tmp);
                throw new \RuntimeException(
                    'Incomplete deployment write for: ' . $repoRelative
                    . " (expected {$expectedBytes} bytes, wrote {$writtenBytes})"
                );
            }

            // Avoid rewriting byte-identical live files.
            if (is_int($writtenBytes)
                && is_file($target)
                && @filesize($target) === $writtenBytes
                && @hash_file('sha256', $target) === @hash_file('sha256', $tmp)) {
                @unlink($tmp);
                continue;
            }

            @chmod($tmp, 0644);

            // rename() is atomic on the same filesystem. Some shared hosts deny
            // replace-on-rename, so fall back to copy while keeping the old live
            // file intact until the completed temp file exists.
            if (! @rename($tmp, $target)) {
                if (! @copy($tmp, $target)) {
                    @unlink($tmp);
                    throw new \RuntimeException(
                        'Unable to replace live file: ' . $repoRelative
                        . ' (' . $this->filesystemDiagnostics($targetDir) . ')'
                    );
                }
                @unlink($tmp);
            }

            $copied++;
        }

        return $copied;
    }

    private function filesystemDiagnostics(string $path): string
    {
        $directory = is_dir($path) ? $path : dirname($path);
        $free = @disk_free_space($directory);

        return 'directory writable: '
            . (is_writable($directory) ? 'yes' : 'no')
            . ', free bytes: '
            . (is_numeric($free) ? (string) (int) $free : 'unknown');
    }

    /**
     * Select only repository paths that can contribute to SYNC_PATHS. Parent
     * directories remain eligible so deployable descendants are recognized.
     */
    private function shouldExtractRepoPath(string $repoPath): bool
    {
        $repoPath = trim(str_replace('\\', '/', $repoPath), '/');
        if ($repoPath === '') {
            return true;
        }

        foreach (self::SYNC_PATHS as $syncPath) {
            $syncPath = trim(str_replace('\\', '/', $syncPath), '/');

            if ($repoPath === $syncPath
                || str_starts_with($repoPath, $syncPath . '/')
                || str_starts_with($syncPath, $repoPath . '/')) {
                return true;
            }
        }

        return false;
    }

    private function ensureDirectory(string $dir): bool
    {
        if (is_dir($dir)) {
            return true;
        }

        if (@mkdir($dir, 0755, true)) {
            return true;
        }

        clearstatcache(true, $dir);
        return is_dir($dir);
    }

    /**
     * Download the latest published Android release's exact APK and checksum,
     * then atomically replace the canonical public download only after both
     * the asset content and checksum are valid.
     */
    private function syncLatestApk(array $headers, string $docroot): array
    {
        try {
            $release = Http::withHeaders($headers)
                ->timeout(60)
                ->get('https://api.github.com/repos/' . self::REPO . '/releases/latest');

            if ($release->status() === 404) {
                return ['status' => 'skipped', 'reason' => 'no-release'];
            }

            if (!$release->successful()) {
                return [
                    'status' => 'skipped',
                    'reason' => 'release-query-failed',
                    'http_status' => $release->status(),
                ];
            }

            $releaseData = $release->json();
            $releaseTag = (string) ($releaseData['tag_name'] ?? '');
            if (($releaseData['draft'] ?? false)
                || ($releaseData['prerelease'] ?? false)
                || !str_starts_with($releaseTag, self::ANDROID_RELEASE_TAG_PREFIX)) {
                return [
                    'status' => 'skipped',
                    'reason' => 'not-an-educore-android-production-release',
                    'release' => $releaseTag ?: null,
                ];
            }

            $assets = is_array($releaseData['assets'] ?? null) ? $releaseData['assets'] : [];
            $apkAsset = collect($assets)->first(
                fn ($candidate) => ($candidate['name'] ?? null) === self::APK_ASSET_NAME
            );
            $checksumAsset = collect($assets)->first(
                fn ($candidate) => ($candidate['name'] ?? null) === self::APK_CHECKSUM_ASSET_NAME
            );

            if (!$apkAsset || empty($apkAsset['url'])) {
                return [
                    'status' => 'skipped',
                    'reason' => 'apk-asset-missing',
                    'release' => $releaseTag,
                ];
            }
            if (!$checksumAsset || empty($checksumAsset['url'])) {
                return [
                    'status' => 'skipped',
                    'reason' => 'checksum-asset-missing',
                    'release' => $releaseTag,
                ];
            }

            $assetHeaders = array_merge($headers, [
                'Accept' => 'application/octet-stream',
            ]);

            $checksumDownload = Http::withHeaders($assetHeaders)
                ->timeout(60)
                ->get($checksumAsset['url']);
            if (!$checksumDownload->successful()) {
                return [
                    'status' => 'skipped',
                    'reason' => 'checksum-download-failed',
                    'http_status' => $checksumDownload->status(),
                    'release' => $releaseTag,
                ];
            }

            $checksumLine = trim($checksumDownload->body());
            // Accept both canonical "sha256  EduCore.apk" checksum files and
            // sha256sum output that includes the build-relative path. Older
            // alpha05 was published in the latter form, so rejecting it left
            // /download/app pinned to the previous APK even though deployment
            // itself completed successfully.
            if (!preg_match(
                '/\A([a-f0-9]{64})[ \t]+\*?(?:.*[\\\\\/])?EduCore\.apk\z/i',
                $checksumLine,
                $matches,
            )) {
                return [
                    'status' => 'skipped',
                    'reason' => 'checksum-format-invalid',
                    'release' => $releaseTag,
                    'checksum_preview' => mb_substr($checksumLine, 0, 160),
                ];
            }
            $expectedSha256 = strtolower($matches[1]);

            $download = Http::withHeaders($assetHeaders)
                ->timeout(180)
                ->get($apkAsset['url']);

            if (!$download->successful()) {
                return [
                    'status' => 'skipped',
                    'reason' => 'apk-download-failed',
                    'http_status' => $download->status(),
                    'release' => $releaseTag,
                ];
            }

            $apkBody = $download->body();
            $apkSize = strlen($apkBody);
            if ($apkSize < self::MINIMUM_APK_BYTES || strncmp($apkBody, "PK\x03\x04", 4) !== 0) {
                return [
                    'status' => 'skipped',
                    'reason' => 'apk-content-invalid',
                    'release' => $releaseTag,
                ];
            }

            $actualSha256 = hash('sha256', $apkBody);
            if (!hash_equals($expectedSha256, $actualSha256)) {
                return [
                    'status' => 'skipped',
                    'reason' => 'apk-checksum-mismatch',
                    'release' => $releaseTag,
                ];
            }

            $target = $docroot . '/educore/public/downloads/' . self::APK_ASSET_NAME;
            @mkdir(dirname($target), 0755, true);

            $tmp = $target . '.tmp-' . bin2hex(random_bytes(6));
            $bytesWritten = file_put_contents($tmp, $apkBody, LOCK_EX);
            unset($apkBody);
            if ($bytesWritten !== $apkSize) {
                @unlink($tmp);
                return ['status' => 'skipped', 'reason' => 'apk-write-failed'];
            }

            if (!hash_equals($expectedSha256, (string) hash_file('sha256', $tmp))) {
                @unlink($tmp);
                return ['status' => 'skipped', 'reason' => 'written-apk-checksum-mismatch'];
            }

            @chmod($tmp, 0644);
            if (!@rename($tmp, $target)) {
                @unlink($tmp);
                return ['status' => 'skipped', 'reason' => 'apk-replace-failed'];
            }

            return [
                'status' => 'updated',
                'release' => $releaseTag,
                'size' => filesize($target) ?: null,
                'sha256' => $actualSha256,
                'checksum_verified' => true,
            ];
        } catch (\Throwable $e) {
            return [
                'status' => 'skipped',
                'reason' => 'exception',
                'message' => mb_substr($e->getMessage(), 0, 200),
            ];
        }
    }

    /**
     * Record the newly deployed Android release for the native app's polling
     * endpoint and notify the global update topic. This deliberately runs after
     * syncLatestApk() succeeds so a notification can never point at a stale APK.
     */
    private function recordAndNotifyMobileRelease(array $apk, PushNotificationService $push): array
    {
        if (($apk['status'] ?? null) !== 'updated') {
            return [
                'status' => 'skipped',
                'reason' => 'apk-not-updated',
            ];
        }

        $tag = trim((string) ($apk['release'] ?? ''));
        if (!preg_match('/^android-v(.+)-code(\d+)-b\d+-[0-9a-f]{7,40}$/i', $tag, $matches)) {
            return [
                'status' => 'skipped',
                'reason' => 'release-tag-unparseable',
                'release' => $tag ?: null,
            ];
        }

        $versionName = trim($matches[1]);
        $versionCode = (int) $matches[2];
        if ($versionName === '' || $versionCode < 1) {
            return [
                'status' => 'skipped',
                'reason' => 'release-version-invalid',
                'release' => $tag,
            ];
        }

        $releaseFile = 'mobile-releases/android.json';
        $previous = null;
        if (Storage::disk('local')->exists($releaseFile)) {
            $decoded = json_decode((string) Storage::disk('local')->get($releaseFile), true);
            if (is_array($decoded)) {
                $previous = $decoded;
            }
        }

        $pushAlreadySent = (
            ($previous['source_release_tag'] ?? null) === $tag
            && (int) ($previous['version_code'] ?? 0) === $versionCode
            && ! empty($previous['push_sent_at'])
        );

        $downloadUrl = url('/download/app');
        $body = "EduCoreNG {$versionName} is ready to install. Tap to update.";
        $release = [
            'platform' => 'android',
            'version_name' => $versionName,
            'version_code' => $versionCode,
            'minimum_supported_version_code' => 1,
            'download_url' => $downloadUrl,
            'message' => $body,
            'force_update' => false,
            'published_at' => now()->toIso8601String(),
            'source_release_tag' => $tag,
            'sha256' => $apk['sha256'] ?? null,
            'push_sent_at' => $pushAlreadySent ? (string) $previous['push_sent_at'] : null,
        ];

        Storage::disk('local')->put(
            $releaseFile,
            json_encode($release, JSON_PRETTY_PRINT | JSON_UNESCAPED_SLASHES),
        );

        if ($pushAlreadySent) {
            return [
                'status' => 'recorded',
                'release' => $tag,
                'version_name' => $versionName,
                'version_code' => $versionCode,
                'push' => 'skipped-already-notified',
                'push_sent_at' => $release['push_sent_at'],
            ];
        }

        try {
            $delivered = $push->sendToTopic(
                'educore_app_updates',
                'EduCoreNG update available',
                $body,
                [
                    'type' => 'app_update',
                    'version_name' => $versionName,
                    'version_code' => (string) $versionCode,
                    'minimum_supported_version_code' => '1',
                    'download_url' => $downloadUrl,
                    'force_update' => 'false',
                ],
            );

            if ($delivered) {
                $release['push_sent_at'] = now()->toIso8601String();
                Storage::disk('local')->put(
                    $releaseFile,
                    json_encode($release, JSON_PRETTY_PRINT | JSON_UNESCAPED_SLASHES),
                );
            }

            return [
                'status' => 'recorded',
                'release' => $tag,
                'version_name' => $versionName,
                'version_code' => $versionCode,
                'push' => $delivered ? 'sent' : 'failed',
                'push_sent_at' => $release['push_sent_at'],
                'retryable' => ! $delivered,
            ];
        } catch (\Throwable $e) {
            return [
                'status' => 'recorded',
                'release' => $tag,
                'version_name' => $versionName,
                'version_code' => $versionCode,
                'push' => 'failed',
                'message' => mb_substr($e->getMessage(), 0, 200),
            ];
        }
    }

    private function rrmdir(string $dir): void
    {
        if (!is_dir($dir)) return;

        $it = new \RecursiveIteratorIterator(
            new \RecursiveDirectoryIterator($dir, \FilesystemIterator::SKIP_DOTS),
            \RecursiveIteratorIterator::CHILD_FIRST
        );
        foreach ($it as $item) {
            $item->isDir() ? @rmdir($item->getPathname()) : @unlink($item->getPathname());
        }
        @rmdir($dir);
    }
}
