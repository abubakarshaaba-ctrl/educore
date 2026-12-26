<?php

use App\Http\Controllers\AttendanceController;
use App\Http\Controllers\AcademicSessionController;
use App\Http\Controllers\Auth\LoginController;
use App\Http\Controllers\CbtController;
use App\Http\Controllers\ClassController;
use App\Http\Controllers\DashboardController;
use App\Http\Controllers\FeeController;
use App\Http\Controllers\NotificationController;
use App\Http\Controllers\ReportCardController;
use App\Http\Controllers\ScoreController;
use App\Http\Controllers\PublicMarketingController;
use App\Http\Controllers\SkillRatingController;
use App\Http\Controllers\StaffArchiveController;
use App\Http\Controllers\StaffController;
use App\Http\Controllers\StaffLifecycleController;
use App\Http\Controllers\StaffWorkHistoryController;
use App\Http\Controllers\StudentClassTransferController;
use App\Http\Controllers\StudentController;
use App\Http\Controllers\StudentArchiveController;
use App\Http\Controllers\StudentLifecycleController;
use App\Http\Controllers\SuperAdminController;
use App\Http\Controllers\TenantAccountStatusController;
use App\Http\Controllers\TenantHostController;
use App\Http\Controllers\TenantOnboardingController;
use Illuminate\Support\Facades\Route;

Route::get('mobile/session/{token}', [\App\Http\Controllers\Api\MobilePortalController::class, 'consumeSession'])
    ->middleware(['signed', 'throttle:10,1'])->name('mobile.web-session');

Route::domain('{tenantSubdomain}.' . config('tenancy.local_base_domain', 'educore.test'))
    ->where(['tenantSubdomain' => '[A-Za-z0-9][A-Za-z0-9-]*'])
    ->name('tenant.host.')
    ->middleware('tenant.host')
    ->group(function () {
        // School landing/login pages discarded — everything signs in at the
        // single unified login on the main domain.
        $centralLogin = fn () => redirect()->away(rtrim(config('app.url'), '/') . '/login');
        Route::get('/', $centralLogin)->name('landing');
        Route::get('login', $centralLogin)->name('login');
        Route::post('login', $centralLogin)->name('login.submit');
        Route::get('forgot-password', [TenantHostController::class, 'showForgot'])->name('password.request');
        Route::post('forgot-password', [TenantHostController::class, 'sendResetLink'])
            ->middleware('throttle:tenant-password')
            ->name('password.email');
        Route::get('reset-password/{token}', [TenantHostController::class, 'showReset'])->name('password.reset');
        Route::post('reset-password', [TenantHostController::class, 'reset'])
            ->middleware('throttle:tenant-password')
            ->name('password.update');

        Route::get('apply', [TenantHostController::class, 'applyLanding'])->name('apply');
        Route::get('apply/form', [TenantHostController::class, 'applyForm'])->name('apply.form');
        Route::post('apply/submit', [TenantHostController::class, 'applySubmit'])->name('apply.submit');
        Route::get('apply/status', [TenantHostController::class, 'applyStatusForm'])->name('apply.status.form');
        Route::post('apply/status', [TenantHostController::class, 'applyStatus'])->name('apply.status');
        Route::get('apply/success/{app}', [TenantHostController::class, 'applySuccess'])->name('apply.success');

        Route::get('careers', [TenantHostController::class, 'careersLanding'])->name('careers');
        Route::get('careers/track/{token}', [TenantHostController::class, 'careersTrack'])->name('careers.track');
        Route::post('careers/track/{token}/reply', [TenantHostController::class, 'careersReply'])->name('careers.track.reply');
        Route::get('careers/{posting}', [TenantHostController::class, 'careersShow'])->where('posting', '[0-9]+')->name('careers.show');
        Route::post('careers/{posting}/apply', [TenantHostController::class, 'careersApply'])->where('posting', '[0-9]+')->name('careers.apply');

        Route::get('account-status', [TenantAccountStatusController::class, 'show'])
            ->middleware(['auth', 'active.account'])
            ->name('account-status');
    });

Route::domain('{customSubdomain}.{customDomain}.{customTld}')
    ->where([
        'customSubdomain' => '[A-Za-z0-9][A-Za-z0-9-]*',
        'customDomain' => '[A-Za-z0-9][A-Za-z0-9-]*',
        'customTld' => '[A-Za-z][A-Za-z0-9-]*',
    ])
    ->name('tenant.host.custom.')
    ->middleware('tenant.host')
    ->group(function () {
        // School landing/login pages discarded — unified login handles everyone.
        $centralLogin = fn () => redirect()->away(rtrim(config('app.url'), '/') . '/login');
        Route::get('/', $centralLogin)->name('landing');
        Route::get('login', $centralLogin)->name('login');
        Route::post('login', $centralLogin)->name('login.submit');
        Route::get('forgot-password', [TenantHostController::class, 'showForgot'])->name('password.request');
        Route::post('forgot-password', [TenantHostController::class, 'sendResetLink'])
            ->middleware('throttle:tenant-password')
            ->name('password.email');
        Route::get('reset-password/{token}', [TenantHostController::class, 'showReset'])->name('password.reset');
        Route::post('reset-password', [TenantHostController::class, 'reset'])
            ->middleware('throttle:tenant-password')
            ->name('password.update');

        Route::get('apply', [TenantHostController::class, 'applyLanding'])->name('apply');
        Route::get('apply/form', [TenantHostController::class, 'applyForm'])->name('apply.form');
        Route::post('apply/submit', [TenantHostController::class, 'applySubmit'])->name('apply.submit');
        Route::get('apply/status', [TenantHostController::class, 'applyStatusForm'])->name('apply.status.form');
        Route::post('apply/status', [TenantHostController::class, 'applyStatus'])->name('apply.status');
        Route::get('apply/success/{app}', [TenantHostController::class, 'applySuccess'])->name('apply.success');

        Route::get('careers', [TenantHostController::class, 'careersLanding'])->name('careers');
        Route::get('careers/track/{token}', [TenantHostController::class, 'careersTrack'])->name('careers.track');
        Route::post('careers/track/{token}/reply', [TenantHostController::class, 'careersReply'])->name('careers.track.reply');
        Route::get('careers/{posting}', [TenantHostController::class, 'careersShow'])->where('posting', '[0-9]+')->name('careers.show');
        Route::post('careers/{posting}/apply', [TenantHostController::class, 'careersApply'])->where('posting', '[0-9]+')->name('careers.apply');

        Route::get('account-status', [TenantAccountStatusController::class, 'show'])
            ->middleware(['auth', 'active.account'])
            ->name('account-status');
    });

// â”€â”€ Authentication â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
Route::middleware(\App\Http\Middleware\RecordMarketingAnalytics::class)->group(function () {
    Route::get('/', [PublicMarketingController::class, 'index'])->name('home');
    Route::view('/school-management-software-nigeria', 'product', ['slug' => 'school-management-software-nigeria']);
    Route::view('/school-fees-management', 'product', ['slug' => 'school-fees-management']);
    Route::view('/student-attendance-software', 'product', ['slug' => 'student-attendance-software']);
    Route::view('/online-school-admissions', 'product', ['slug' => 'online-school-admissions']);
    Route::view('/cbt-exam-software', 'product', ['slug' => 'cbt-exam-software']);
    Route::view('/parent-student-portal', 'product', ['slug' => 'parent-student-portal']);
    Route::view('/school-result-management', 'product', ['slug' => 'school-result-management']);
    Route::view('/school-timetable-software', 'product', ['slug' => 'school-timetable-software']);
    Route::view('/staff-attendance-management', 'product', ['slug' => 'staff-attendance-management']);
    Route::view('/exam-timetable-generation', 'product', ['slug' => 'exam-timetable-generation']);
    Route::view('/islamic-school-management', 'product', ['slug' => 'islamic-school-management']);
    Route::get('/privacy', [PublicMarketingController::class, 'privacy'])->name('legal.privacy');
    Route::get('/terms', [PublicMarketingController::class, 'terms'])->name('legal.terms');
    Route::get('/blog', [\App\Http\Controllers\BlogController::class, 'index'])->name('blog.index');
    Route::get('/blog/{slug}', [\App\Http\Controllers\BlogController::class, 'show'])->name('blog.show');
});
Route::get('/85ccd7e40a47840546ebf08719f892a8.txt', [\App\Support\MarketingIndex::class, 'key']);

// Shell-free deployment (cPanel Git deploy requires shell access this host
// lacks). Pulls master from GitHub and syncs the deployable paths.
// Trigger: /deploy/pull?token=<DEPLOY_TOKEN>
Route::get('/deploy/pull', [\App\Http\Controllers\SelfDeployController::class, 'pull'])
    ->middleware('throttle:5,10')
    ->name('deploy.pull');

// Unified mobile app download — serves the signed production APK.
Route::get('/download/app', function () {
    // Prefer the canonical product filename; retain compatibility with older
    // uploaded filenames while installations transition to the unified app.
    $preferred = public_path('downloads/EduCore.apk');
    $apk = file_exists($preferred) ? $preferred : null;

    if (!$apk) {
        $candidates = glob(public_path('downloads/*.apk')) ?: [];
        if ($candidates) {
            usort($candidates, fn ($a, $b) => filemtime($b) <=> filemtime($a));
            $apk = $candidates[0];
        }
    }

    if (!$apk) {
        return response()->view('app-download-soon', [], 404);
    }

    return response()->download($apk, 'EduCore.apk', [
        'Content-Type' => 'application/vnd.android.package-archive',
    ]);
})->middleware(\App\Http\Middleware\RecordMarketingAnalytics::class)->name('app.download');

// Quick diagnostic: what .apk files exist in the downloads folder.
Route::get('/download/app/_debug', function (Illuminate\Http\Request $r) {
    abort_unless($r->query('token') === (config('app.deploy_token') ?: \App\Http\Controllers\SelfDeployController::derivedToken()), 403);
    $files = [];
    foreach (glob(public_path('downloads/*')) ?: [] as $f) {
        $files[] = ['name' => basename($f), 'size' => filesize($f)];
    }
    return response()->json(['dir' => public_path('downloads'), 'files' => $files]);
});
Route::post('/contact', [PublicMarketingController::class, 'sendContact'])->middleware('throttle:public-form')->name('contact.submit');
Route::post('/school-onboarding', [PublicMarketingController::class, 'sendSchoolOnboarding'])->middleware('throttle:public-form')->name('school-onboarding.submit');
Route::get('/get-started',  [\App\Http\Controllers\SchoolRegistrationController::class, 'show'])
    ->middleware(\App\Http\Middleware\RecordMarketingAnalytics::class)->name('school.register');
Route::post('/get-started', [\App\Http\Controllers\SchoolRegistrationController::class, 'store'])->middleware('throttle:6,1')->name('school.register.post');
Route::get('/contact/whatsapp', function () {
    return redirect()->away('https://wa.me/2347065595768', 302, [
        'X-Robots-Tag' => 'noindex, nofollow',
        'Cache-Control' => 'no-store',
        'Referrer-Policy' => 'no-referrer',
    ]);
})->middleware(\App\Http\Middleware\RecordMarketingAnalytics::class)->name('marketing.whatsapp');


// Passwordless access exists only on an activated private LAN installation.
// The controller returns 404 on the public/cloud host.
Route::get('/cbt/lan/access', [\App\Http\Controllers\CbtLanStudentAccessController::class, 'show'])
    ->name('cbt.lan.student.access');
Route::post('/cbt/lan/access', [\App\Http\Controllers\CbtLanStudentAccessController::class, 'authenticate'])
    ->middleware('throttle:20,1')
    ->name('cbt.lan.student.authenticate');

Route::middleware(\App\Http\Middleware\PortalGuard::class)->group(function () {
    // Unified login — accepts all user types (super admin, tenant admin, staff, student, parent)
    Route::get('/login',  [LoginController::class, 'showLogin'])->name('login');
    Route::post('/login', [LoginController::class, 'login'])->middleware('throttle:global-login');

    // Legacy login URLs — GET redirects to unified login; POST is accepted and
    // handled by the unified controller so cached/stale forms never hit a 405.
    Route::get(config('portal.super_admin_login_path', 'platform/login'), fn () => redirect()->route('login'))->name('platform.login');
    Route::post(config('portal.super_admin_login_path', 'platform/login'), [LoginController::class, 'login'])->middleware('throttle:global-login');
    foreach (['admin', 'staff', 'student', 'parent'] as $legacyPortal) {
        Route::get("/{$legacyPortal}/login",  fn () => redirect()->route('login'))->name("{$legacyPortal}.login");
        Route::post("/{$legacyPortal}/login", [LoginController::class, 'login'])->middleware('throttle:global-login');
    }
});

// Unified "forgot password" — every account type except super admins (who
// change their password from inside the Super Admin panel).
Route::middleware(\App\Http\Middleware\PortalGuard::class)->group(function () {
    Route::get('forgot-password', [\App\Http\Controllers\Auth\PasswordResetController::class, 'showForgot'])->name('password.request');
    Route::post('forgot-password', [\App\Http\Controllers\Auth\PasswordResetController::class, 'sendResetLink'])
        ->middleware('throttle:tenant-password')
        ->name('password.email');
    Route::get('reset-password/{token}', [\App\Http\Controllers\Auth\PasswordResetController::class, 'showReset'])->name('password.reset');
    Route::post('reset-password', [\App\Http\Controllers\Auth\PasswordResetController::class, 'reset'])
        ->middleware('throttle:tenant-password')
        ->name('password.update');
});

Route::post('/logout', [LoginController::class, 'logout'])->middleware('auth')->name('logout');

Route::middleware(['auth', 'active.account'])
    ->prefix('account/password-required')
    ->name('account.password-required.')
    ->group(function () {
        Route::get('/', [\App\Http\Controllers\Auth\ForcedPasswordChangeController::class, 'edit'])->name('edit');
        Route::put('/', [\App\Http\Controllers\Auth\ForcedPasswordChangeController::class, 'update'])
            ->middleware('throttle:5,1')
            ->name('update');
    });

// Named stubs so internal route() helpers still resolve â€” they build subdomain URLs directly.
// The old /school/{slug} path is gone; these generate the correct subdomain URL.
Route::name('tenant.')->group(function () {
    $base = fn (string $slug, string $path = '') =>
        config('tenancy.scheme') . '://' . $slug . '.' . config('tenancy.base_domain') . ($path ? '/' . ltrim($path, '/') : '');

    // School portal landing/login discarded — everything goes to the unified login.
    Route::get('_tenant_stub/{slug}',                  fn (string $slug) => redirect()->route('login'))->name('portal.landing');
    Route::get('_tenant_stub/{slug}/login',             fn (string $slug) => redirect()->route('login'))->name('login');
    Route::post('_tenant_stub/{slug}/login',            fn (string $slug) => redirect()->route('login'))->name('login.submit');
    Route::get('_tenant_stub/{slug}/forgot-password',   fn (string $slug) => redirect()->away($base($slug, 'forgot-password')))->name('password.request');
    Route::post('_tenant_stub/{slug}/forgot-password',  fn (string $slug) => redirect()->away($base($slug, 'forgot-password')))->name('password.email');
    Route::get('_tenant_stub/{slug}/reset-password/{token}', fn (string $slug, string $token) => redirect()->away($base($slug, 'reset-password/' . $token)))->name('password.reset');
    Route::post('_tenant_stub/{slug}/reset-password',   fn (string $slug) => redirect()->away($base($slug, 'reset-password')))->name('password.update');
});

// â”€â”€ Authenticated Tenant Routes â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
Route::middleware(['auth', 'active.account', 'tenant'])->group(function () {
    Route::get('account-status', [TenantAccountStatusController::class, 'show'])->name('tenant.account-status');
});

Route::middleware(['auth', 'active.account', 'tenant', 'tenant.access', 'tenant.onboarding.complete', \App\Http\Middleware\StaffOnly::class])
    ->prefix('data-migrations')->name('migrations.')->group(function () {
        Route::get('/', [\App\Http\Controllers\DataMigrationController::class, 'index'])->name('index');
        Route::post('/', [\App\Http\Controllers\DataMigrationController::class, 'store'])->name('store');
        Route::post('requests/{migrationRequest}/school-approve', [\App\Http\Controllers\DataMigrationController::class, 'schoolApprove'])->name('school-approve');
        Route::post('requests/{migrationRequest}/reject', [\App\Http\Controllers\DataMigrationController::class, 'reject'])->name('reject');
        Route::post('{migration}/ingest', [\App\Http\Controllers\DataMigrationController::class, 'ingest'])->name('ingest');
        Route::get('{migration}', [\App\Http\Controllers\DataMigrationController::class, 'show'])->name('show');
    });

// â”€â”€ Onboarding wizard removed â€” each step now lives in its own module â”€â”€â”€â”€â”€â”€
// These routes are kept for backward compatibility (e.g. old bookmarks, the
// middleware that redirects incomplete tenants). Each one redirects to the
// correct existing page. POST save routes now complete onboarding automatically
// and redirect to the relevant destination.
Route::middleware(['auth', 'active.account', 'tenant', 'tenant.access', \App\Http\Middleware\StaffOnly::class])
    ->prefix('onboarding')
    ->name('tenant.onboarding.')
    ->group(function () {
        // All GET pages â†’ redirect to the proper module
        Route::get('/', fn () => redirect()->route('dashboard'))->name('index');
        Route::get('profile',           fn () => redirect()->route('settings.school-profile'))->name('profile');
        Route::get('branding',          fn () => redirect()->route('settings.branding'))->name('branding');
        Route::get('academic-session',  fn () => redirect()->route('academic-cycle.index'))->name('session');
        Route::get('classes',           fn () => redirect()->route('classes.index'))->name('classes');
        Route::get('subjects',          fn () => redirect()->route('subjects.index'))->name('subjects');
        Route::get('settings',          fn () => redirect()->route('settings.school-profile'))->name('settings');
        Route::get('portals',           fn () => redirect()->route('portal-accounts.index'))->name('portals');
        Route::get('review',            fn () => redirect()->route('dashboard'))->name('review');

        // POST save routes â€” keep TenantOnboardingController for the actual save logic
        // (settings, classes, subjects etc. are still saved via these endpoints by the middleware)
        Route::post('profile',           [TenantOnboardingController::class, 'saveProfile'])->name('profile.save');
        Route::post('branding',          [TenantOnboardingController::class, 'saveBranding'])->name('branding.save');
        Route::post('academic-session',  [TenantOnboardingController::class, 'saveAcademicSession'])->name('session.save');
        Route::post('classes',           [TenantOnboardingController::class, 'saveClasses'])->name('classes.save');
        Route::post('subjects',          [TenantOnboardingController::class, 'saveSubjects'])->name('subjects.save');
        Route::post('settings',          [TenantOnboardingController::class, 'saveSettings'])->name('settings.save');
        Route::post('complete',          [TenantOnboardingController::class, 'complete'])->name('complete');
    });

// Keep the short-lived knowledge-base URL working for cached sidebar links
// and bookmarks created before the canonical route was consolidated below.
Route::redirect('academic-knowledge-base', '/academic-repository/knowledge')
    ->name('academic-repository.knowledge.legacy');

// Platform-owned academic resources are read-only inside each school.
// Management and imports remain exclusively under the Super Admin routes below.
Route::middleware(['auth', 'active.account', 'tenant', 'tenant.access', 'tenant.onboarding.complete', \App\Http\Middleware\StaffOnly::class, \App\Http\Middleware\CheckModuleAccess::class])
    ->prefix('academic-repository')->name('academic-repository.')->group(function () {
        Route::get('/', [\App\Http\Controllers\AcademicRepositoryController::class, 'index'])->name('index');

        // Register the static knowledge routes before the resource wildcard.
        // Keeping them in the canonical route file makes manual deployments and
        // route caching deterministic.
        Route::prefix('knowledge')->name('knowledge.')->group(function () {
            Route::get('/', [\App\Http\Controllers\AcademicRepositoryKnowledgeController::class, 'index'])->name('index');
            Route::get('ingestion', [\App\Http\Controllers\AcademicRepositoryIngestionController::class, 'index'])->name('ingestion.index');
            Route::post('ingestion', [\App\Http\Controllers\AcademicRepositoryIngestionController::class, 'store'])->name('ingestion.store');
            Route::get('create', [\App\Http\Controllers\AcademicRepositoryKnowledgeController::class, 'create'])->name('create');
            Route::post('/', [\App\Http\Controllers\AcademicRepositoryKnowledgeController::class, 'store'])->name('store');
            Route::get('{academicTopic}', [\App\Http\Controllers\AcademicRepositoryKnowledgeController::class, 'show'])->whereNumber('academicTopic')->name('show');
            Route::get('{academicTopic}/edit', [\App\Http\Controllers\AcademicRepositoryKnowledgeController::class, 'edit'])->whereNumber('academicTopic')->name('edit');
            Route::put('{academicTopic}', [\App\Http\Controllers\AcademicRepositoryKnowledgeController::class, 'update'])->whereNumber('academicTopic')->name('update');
            Route::post('{academicTopic}/approve', [\App\Http\Controllers\AcademicRepositoryKnowledgeController::class, 'approve'])->whereNumber('academicTopic')->name('approve');
            Route::post('{academicTopic}/save-to-lesson-planner', [\App\Http\Controllers\AcademicRepositoryLessonPlanController::class, 'store'])->whereNumber('academicTopic')->name('lesson-planner.store');
            Route::post('{academicTopic}/save-student-note', [\App\Http\Controllers\AcademicRepositoryStudentNoteController::class, 'store'])->whereNumber('academicTopic')->name('student-note.store');
            Route::get('{academicTopic}/generate/{type}', [\App\Http\Controllers\AcademicRepositoryKnowledgeController::class, 'generate'])
                ->whereNumber('academicTopic')
                ->whereIn('type', ['lesson-plan', 'student-note'])
                ->name('generate');
        });

        Route::get('{curriculumSource}', [\App\Http\Controllers\AcademicRepositoryController::class, 'show'])->whereNumber('curriculumSource')->name('show');
        Route::get('{curriculumSource}/download', [\App\Http\Controllers\AcademicRepositoryController::class, 'download'])->whereNumber('curriculumSource')->name('download');
    });

Route::get('/student-class-assignment/{token}', [\App\Http\Controllers\PublicStudentClassAssignmentController::class, 'index'])
    ->middleware('throttle:30,1')->name('public.student-class-assignment');
Route::post('/student-class-assignment/{token}', [\App\Http\Controllers\PublicStudentClassAssignmentController::class, 'store'])
    ->middleware('throttle:10,1')->name('public.student-class-assignment.store');

Route::middleware(['auth', 'active.account', 'tenant', 'tenant.access', 'tenant.onboarding.complete', \App\Http\Middleware\StaffOnly::class, \App\Http\Middleware\CheckModuleAccess::class])->group(function () {

    // Dashboard
    Route::get('/dashboard', [DashboardController::class, 'index'])->name('dashboard');

    // â”€â”€ Student Bulk Upload â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('students/bulk')->name('students.bulk-upload.')->group(function () {
        Route::get('/',          [\App\Http\Controllers\StudentBulkUploadController::class, 'index'])->name('index');
        Route::get('/template',  [\App\Http\Controllers\StudentBulkUploadController::class, 'template'])->name('template');
        Route::post('/import',   [\App\Http\Controllers\StudentBulkUploadController::class, 'import'])->name('import');
    });

    Route::prefix('students/public-class-links')->name('students.public-class-links.')->group(function () {
        Route::get('/', [\App\Http\Controllers\PublicStudentClassAssignmentController::class, 'manage'])->name('index');
        Route::post('/', [\App\Http\Controllers\PublicStudentClassAssignmentController::class, 'generate'])->name('generate');
        Route::patch('{link}/revoke', [\App\Http\Controllers\PublicStudentClassAssignmentController::class, 'revoke'])->name('revoke');
    });

    // â”€â”€ Student Transfers (must be before students resource) â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('students/transfers')->name('students.transfers.')->group(function () {
        Route::get('/',                     [\App\Http\Controllers\StudentTransferController::class, 'index'])->name('index');
        Route::post('request',              [\App\Http\Controllers\StudentTransferController::class, 'request'])->name('request');
        Route::post('{transfer}/approve',   [\App\Http\Controllers\StudentTransferController::class, 'approve'])->name('approve');
        Route::post('{transfer}/reject',    [\App\Http\Controllers\StudentTransferController::class, 'reject'])->name('reject');
    });

    // â”€â”€ Students â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    // Interclass transfers stay separate from cross-school transfers.
    Route::prefix('students/class-transfers')
        ->name('students.class-transfers.')
        ->middleware('can:student.transfer.view')
        ->group(function () {
        Route::get('/', [StudentClassTransferController::class, 'index'])->name('index');
        Route::get('create', [StudentClassTransferController::class, 'create'])->middleware('can:student.transfer.request')->name('create');
        Route::post('/', [StudentClassTransferController::class, 'store'])->middleware('can:student.transfer.request')->name('store');
        Route::get('{classTransfer}', [StudentClassTransferController::class, 'show'])->name('show');
        Route::get('{classTransfer}/document', [StudentClassTransferController::class, 'downloadDocument'])->name('document');
        Route::post('{classTransfer}/approve', [StudentClassTransferController::class, 'approve'])->middleware('can:student.transfer.approve')->name('approve');
        Route::post('{classTransfer}/reject', [StudentClassTransferController::class, 'reject'])->middleware('can:student.transfer.reject')->name('reject');
        Route::post('{classTransfer}/cancel', [StudentClassTransferController::class, 'cancel'])->middleware('can:student.transfer.cancel')->name('cancel');
    });

    Route::prefix('students/archive')
        ->name('students.archive.')
        ->middleware('can:student.archive.view')
        ->group(function () {
            Route::get('/', [StudentArchiveController::class, 'index'])->name('index');
            Route::get('export', [StudentArchiveController::class, 'export'])->middleware('can:student.archive.export')->name('export');
            Route::get('{student}', [StudentArchiveController::class, 'show'])->name('show');
            Route::post('{student}/reactivate', [StudentLifecycleController::class, 'reactivate'])->middleware('can:student.reactivate')->name('reactivate');
            Route::post('{student}/readmit', [StudentLifecycleController::class, 'readmit'])->middleware('can:student.readmit')->name('readmit');
        });

    Route::get('students/status-history/{history}/document', [StudentLifecycleController::class, 'downloadDocument'])
        ->middleware('can:student.status.view')
        ->name('students.status-history.document');

    Route::get('students/{student}/status', [StudentLifecycleController::class, 'showStatus'])
        ->middleware('can:student.status.view')
        ->name('students.status.show');
    Route::post('students/{student}/status', [StudentLifecycleController::class, 'updateStatus'])
        ->middleware(['can:student.status.change', 'can:student.status.approve'])
        ->name('students.status.update');
    Route::get('students/{student}/reactivate', [StudentLifecycleController::class, 'reactivateForm'])
        ->middleware('can:student.reactivate')
        ->name('students.reactivate.form');
    Route::post('students/{student}/reactivate', [StudentLifecycleController::class, 'reactivate'])
        ->middleware('can:student.reactivate')
        ->name('students.reactivate');
    Route::get('students/{student}/readmit', [StudentLifecycleController::class, 'readmitForm'])
        ->middleware('can:student.readmit')
        ->name('students.readmit.form');
    Route::post('students/{student}/readmit', [StudentLifecycleController::class, 'readmit'])
        ->middleware('can:student.readmit')
        ->name('students.readmit');
    Route::get('students/{student}/graduation-correction', [StudentLifecycleController::class, 'graduationCorrectionForm'])
        ->middleware('can:student.status.correct-graduation')
        ->name('students.graduation-correction.form');
    Route::post('students/{student}/graduation-correction', [StudentLifecycleController::class, 'correctGraduation'])
        ->middleware('can:student.status.correct-graduation')
        ->name('students.graduation-correction');

    Route::resource('students', StudentController::class)
         ->only(['index', 'create', 'store', 'show', 'edit', 'update', 'destroy']);

    // ── Guardian management ───────────────────────────────────────────
    Route::get('guardians/{guardian}/edit',                  [\App\Http\Controllers\GuardianController::class, 'edit'])->name('guardians.edit');
    Route::put('guardians/{guardian}',                       [\App\Http\Controllers\GuardianController::class, 'update'])->name('guardians.update');
    Route::post('students/{student}/guardians',              [\App\Http\Controllers\GuardianController::class, 'store'])->name('guardians.store');
    Route::post('students/{student}/guardians/{guardian}/primary', [\App\Http\Controllers\GuardianController::class, 'setPrimary'])->name('guardians.set-primary');
    Route::delete('students/{student}/guardians/{guardian}', [\App\Http\Controllers\GuardianController::class, 'detach'])->name('guardians.detach');

    Route::prefix('academic-session')->name('academic-cycle.')->group(function () {
        Route::get('/',                                  [AcademicSessionController::class, 'index'])->name('index');

        // Sessions (static before wildcard)
        Route::post('sessions',                          [AcademicSessionController::class, 'storeSession'])->name('sessions.store');
        Route::get('sessions',                           [AcademicSessionController::class, 'sessions'])->name('sessions');
        Route::patch('sessions/{session}',               [AcademicSessionController::class, 'updateSession'])->name('sessions.update');
        Route::delete('sessions/{session}',              [AcademicSessionController::class, 'destroySession'])->name('sessions.destroy');
        Route::post('sessions/{session}/activate',       [AcademicSessionController::class, 'activateSession'])->name('sessions.activate');
        Route::post('sessions/{session}/close',          [AcademicSessionController::class, 'closeSession'])->name('sessions.close');

        // Terms (static before wildcard)
        Route::post('terms',                             [AcademicSessionController::class, 'storeTerm'])->name('terms.store');
        Route::get('terms',                              [AcademicSessionController::class, 'terms'])->name('terms');
        Route::patch('terms/{term}',                     [AcademicSessionController::class, 'updateTerm'])->name('terms.update');
        Route::delete('terms/{term}',                    [AcademicSessionController::class, 'destroyTerm'])->name('terms.destroy');
        Route::post('terms/{term}/activate',             [AcademicSessionController::class, 'activateTerm'])->name('terms.activate');
        Route::post('terms/{term}/close',                [AcademicSessionController::class, 'closeTerm'])->name('terms.close');

        Route::get('readiness',                          [AcademicSessionController::class, 'readiness'])->name('readiness');
        Route::get('repair',                             [AcademicSessionController::class, 'repair'])->name('repair.index');
    });

    // â”€â”€ Staff Bulk Upload â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('staff/bulk')->name('staff.bulk-upload.')->group(function () {
        Route::get('/',         [\App\Http\Controllers\StaffBulkUploadController::class, 'index'])->name('index');
        Route::get('/template', [\App\Http\Controllers\StaffBulkUploadController::class, 'template'])->name('template');
        Route::post('/import',  [\App\Http\Controllers\StaffBulkUploadController::class, 'import'])->name('import');
    });

    // â”€â”€ Classes â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('classes')->name('classes.')->group(function () {
        // â”€â”€ Static routes FIRST â€” must be before any {wildcard} routes â”€â”€
        Route::get('levels',                     [ClassController::class, 'levels'])->name('levels');
        Route::post('levels',                    [ClassController::class, 'storeLevel'])->name('levels.store');
        Route::patch('levels/{level}',           [ClassController::class, 'updateLevel'])->name('levels.update');
        Route::delete('levels/{level}',          [ClassController::class, 'destroyLevel'])->name('levels.destroy');
        Route::get('arms',                       [ClassController::class, 'arms'])->name('arms');
        Route::post('arms',                      [ClassController::class, 'storeArm'])->name('arms.store');
        Route::patch('arms/{arm}',               [ClassController::class, 'updateArm'])->name('arms.update');
        Route::delete('arms/{arm}',              [ClassController::class, 'destroyArm'])->name('arms.destroy');
        Route::post('assign-subject',            [ClassController::class, 'assignSubject'])->name('assign-subject');
        Route::match(['patch','delete'], 'subjects/{cas}/toggle', [ClassController::class, 'toggleSubject'])->name('subjects.toggle');
        Route::get('grading',                    [ClassController::class, 'grading'])->name('grading');
        Route::post('grading',                   [ClassController::class, 'storeGrade'])->name('grading.store');
        Route::delete('grading/{grade}',         [ClassController::class, 'destroyGrade'])->name('grading.destroy');
        Route::get('promotion',                  [ClassController::class, 'promotion'])->name('promotion');
        Route::post('promotion',                 [ClassController::class, 'savePromotion'])->name('promotion.save');
        Route::get('promotion/preview',          [ClassController::class, 'promotionPreview'])->name('promotion.preview');
        Route::post('promotion/run',             [ClassController::class, 'runPromotion'])->name('promotion.run');
        Route::get('promotion/history',          [ClassController::class, 'promotionHistory'])->name('promotion.history');
        Route::get('bulk-promote',               [ClassController::class, 'bulkPromotePage'])->name('bulk-promote.page');
        Route::post('bulk-promote',              [ClassController::class, 'bulkPromote'])->name('bulk-promote');
        // â”€â”€ Wildcard routes LAST â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
        Route::get('{classArm}',                 [ClassController::class, 'show'])->name('show');
        Route::get('{classArm}/subjects',        [ClassController::class, 'subjects'])->name('subjects');
        Route::post('{classArm}/subjects',       [ClassController::class, 'storeSubject'])->name('subjects.store');
    });

    // â”€â”€ Subjects â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::resource('subjects', \App\Http\Controllers\SubjectController::class)
         ->only(['index', 'create', 'store', 'show', 'edit', 'update']);
    Route::patch('subjects/{subject}/toggle', [\App\Http\Controllers\SubjectController::class, 'toggle'])
         ->name('subjects.toggle');

    // â”€â”€ Staff â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('staff')->name('staff.')->group(function () {
    Route::get('/',             [StaffController::class, 'index'])->name('index');
    Route::get('create',        [StaffController::class, 'create'])->name('create');
    Route::post('/',            [StaffController::class, 'store'])->name('store');
    Route::get('id-cards/download-all', [\App\Http\Controllers\StaffAttendanceController::class, 'downloadAllIdCards'])->name('id-cards.download-all');
    Route::get('archive',       [StaffArchiveController::class, 'index'])->middleware('can:staff.archive.view')->name('archive.index');
    Route::get('archive/export', [StaffArchiveController::class, 'export'])->middleware('can:staff.archive.export')->name('archive.export');
    Route::get('archive/{staff}', [StaffArchiveController::class, 'show'])->middleware('can:staff.archive.view')->name('archive.show');
    Route::get('status-history/{history}/document', [StaffLifecycleController::class, 'downloadStatusDocument'])->name('status.document');
    Route::get('work-history/{history}', [StaffWorkHistoryController::class, 'show'])->middleware('can:staff.work-history.view')->name('work-history.show');
    Route::get('work-history/{history}/document', [StaffWorkHistoryController::class, 'downloadDocument'])->middleware('can:staff.work-history.view')->name('work-history.document');
    Route::get('{staff}/status', [StaffLifecycleController::class, 'showStatus'])->middleware('can:staff.status.view')->name('status.show');
    Route::post('{staff}/status', [StaffLifecycleController::class, 'updateStatus'])->middleware(['can:staff.status.change', 'can:staff.status.approve'])->name('status.update');
    Route::get('{staff}/reinstate', [StaffLifecycleController::class, 'reinstateForm'])->middleware('can:staff.reinstate')->name('reinstate.form');
    Route::post('{staff}/reinstate', [StaffLifecycleController::class, 'reinstate'])->middleware('can:staff.reinstate')->name('reinstate');
    Route::get('{staff}/work-history', [StaffWorkHistoryController::class, 'index'])->middleware('can:staff.work-history.view')->name('work-history.index');
    Route::post('{staff}/work-history', [StaffWorkHistoryController::class, 'store'])->middleware(['can:staff.work-history.manage', 'can:staff.work-history.approve'])->name('work-history.store');
    Route::get('{staff}/id-card/download', [\App\Http\Controllers\StaffAttendanceController::class, 'downloadIdCard'])->name('id-card.download');
    Route::get('{staff}/edit',  [StaffController::class, 'edit'])->name('edit');
    Route::get('{staff}',       [StaffController::class, 'show'])->name('show');
    Route::put('{staff}',       [StaffController::class, 'update'])->name('update');
    Route::patch('{staff}/toggle',         [StaffController::class, 'toggle'])->name('toggle');
        Route::match(['post', 'patch'], '{staff}/reset-password', [StaffController::class, 'resetPassword'])
            ->middleware('throttle:5,10')
            ->name('reset-password');
    });

    // â”€â”€ Scores â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('scores')->name('scores.')->group(function () {
        Route::get('assessment-types',              [ScoreController::class, 'assessmentTypes'])->name('assessment-types');
        Route::post('assessment-types',             [ScoreController::class, 'storeAssessmentType'])->name('assessment-types.store');
        Route::put('assessment-types/{at}',         [ScoreController::class, 'updateAssessmentType'])->name('assessment-types.update');
        Route::patch('assessment-types/{at}/migrate', [ScoreController::class, 'migrateAssessmentType'])->name('assessment-types.migrate');
        Route::delete('assessment-types/{at}',      [ScoreController::class, 'destroyAssessmentType'])->name('assessment-types.destroy');
        Route::get('/',                 [ScoreController::class, 'index'])->name('index');
        Route::get('entry',             [ScoreController::class, 'entry'])->name('entry');
        Route::post('save',             [ScoreController::class, 'save'])->name('save');
        Route::get('broadsheet',        [ScoreController::class, 'broadsheet'])->name('broadsheet');
        Route::get('broadsheet/pdf',    [ScoreController::class, 'broadsheetPdf'])->name('broadsheet.pdf');
        Route::get('cumulative-broadsheet', [ScoreController::class, 'cumulativeBroadsheet'])->name('cumulative-broadsheet');
        Route::get('cumulative-broadsheet/pdf', [ScoreController::class, 'cumulativeBroadsheetPdf'])->name('cumulative-broadsheet.pdf');
    });

    // ── Parallel Curriculum Integration ───────────────────────────────
    Route::prefix('parallel-curriculum')->name('parallel-curriculum.')->group(function () {
        Route::get('/', [\App\Http\Controllers\ParallelCurriculumController::class, 'index'])->name('index');
        Route::get('setup', [\App\Http\Controllers\ParallelCurriculumController::class, 'setup'])->name('setup');
        Route::get('student-assignments', [\App\Http\Controllers\ParallelCurriculumController::class, 'studentAssignments'])->name('student-assignments');
        Route::get('class-list', [\App\Http\Controllers\ParallelCurriculumDirectoryController::class, 'classList'])->name('class-list');
        Route::get('teacher-list', [\App\Http\Controllers\ParallelCurriculumDirectoryController::class, 'teacherList'])->name('teacher-list');
        Route::get('lifecycle', [\App\Http\Controllers\ParallelCurriculumLifecycleController::class, 'index'])->name('lifecycle.index');
        Route::post('lifecycle/arms', [\App\Http\Controllers\ParallelCurriculumLifecycleController::class, 'storeArm'])->name('lifecycle.arms.store');
        Route::put('lifecycle/arms/{arm}', [\App\Http\Controllers\ParallelCurriculumLifecycleController::class, 'updateArm'])->name('lifecycle.arms.update');
        Route::delete('lifecycle/arms/{arm}', [\App\Http\Controllers\ParallelCurriculumLifecycleController::class, 'archiveArm'])->name('lifecycle.arms.archive');
        Route::post('lifecycle/class-grades', [\App\Http\Controllers\ParallelCurriculumLifecycleController::class, 'storeClassGrade'])->name('lifecycle.grades.store');
        Route::delete('lifecycle/class-grades/{grade}', [\App\Http\Controllers\ParallelCurriculumLifecycleController::class, 'destroyClassGrade'])->name('lifecycle.grades.destroy');
        Route::post('lifecycle/promotion-rules', [\App\Http\Controllers\ParallelCurriculumLifecycleController::class, 'storePromotionRule'])->name('lifecycle.promotion-rules.store');
        Route::post('lifecycle/arm-teachers', [\App\Http\Controllers\ParallelCurriculumLifecycleController::class, 'storeArmTeacher'])->name('lifecycle.arm-teachers.store');
        Route::post('lifecycle/arm-teaching-mode', [\App\Http\Controllers\ParallelCurriculumLifecycleController::class, 'storeArmTeachingMode'])->name('lifecycle.arm-teaching-mode.store');
        Route::post('lifecycle/promotions/execute', [\App\Http\Controllers\ParallelCurriculumLifecycleController::class, 'executePromotion'])->name('lifecycle.promotions.execute');
        Route::post('lifecycle/transfers', [\App\Http\Controllers\ParallelCurriculumLifecycleController::class, 'transfer'])->name('lifecycle.transfers.store');
        Route::get('operations', [\App\Http\Controllers\ParallelCurriculumOperationsController::class, 'index'])->name('operations.index');
        Route::post('operations/periods', [\App\Http\Controllers\ParallelCurriculumOperationsController::class, 'storePeriod'])->name('operations.periods.store');
        Route::post('operations/working-days', [\App\Http\Controllers\ParallelCurriculumOperationsController::class, 'saveWorkingDays'])->name('operations.working-days.save');
        Route::post('operations/staff-attendance/clock-in', [\App\Http\Controllers\ParallelCurriculumOperationsController::class, 'clockInStaff'])->name('operations.staff-attendance.clock-in');
        Route::post('operations/staff-attendance/clock-out', [\App\Http\Controllers\ParallelCurriculumOperationsController::class, 'clockOutStaff'])->name('operations.staff-attendance.clock-out');
        Route::delete('operations/periods/{period}', [\App\Http\Controllers\ParallelCurriculumOperationsController::class, 'destroyPeriod'])->name('operations.periods.destroy');
        Route::post('operations/attendance', [\App\Http\Controllers\ParallelCurriculumOperationsController::class, 'saveAttendance'])->name('operations.attendance.save');
        Route::get('operations/attendance/export', [\App\Http\Controllers\ParallelCurriculumOperationsController::class, 'exportAttendance'])->name('operations.attendance.export');
        Route::get('student-assignments/template', [\App\Http\Controllers\ParallelCurriculumController::class, 'downloadStudentAssignmentTemplate'])->name('student-assignments.template');
        Route::post('student-assignments/import', [\App\Http\Controllers\ParallelCurriculumController::class, 'importStudentAssignments'])->name('student-assignments.import');
        Route::post('curricula', [\App\Http\Controllers\ParallelCurriculumController::class, 'storeCurriculum'])->name('curricula.store');
        Route::put('curricula/{curriculum}', [\App\Http\Controllers\ParallelCurriculumController::class, 'updateCurriculum'])->name('curricula.update');
        Route::post('classes', [\App\Http\Controllers\ParallelCurriculumController::class, 'storeClass'])->name('classes.store');
        Route::put('classes/{class}', [\App\Http\Controllers\ParallelCurriculumController::class, 'updateClass'])->name('classes.update');
        Route::post('subjects', [\App\Http\Controllers\ParallelCurriculumController::class, 'storeSubject'])->name('subjects.store');
        Route::put('subjects/{subject}', [\App\Http\Controllers\ParallelCurriculumController::class, 'updateSubject'])->name('subjects.update');
        Route::post('grades', [\App\Http\Controllers\ParallelCurriculumController::class, 'storeGrade'])->name('grades.store');
        Route::delete('grades/{grade}', [\App\Http\Controllers\ParallelCurriculumController::class, 'destroyGrade'])->name('grades.destroy');
        Route::post('class-subjects', [\App\Http\Controllers\ParallelCurriculumController::class, 'storeClassSubject'])->name('class-subjects.store');
        Route::delete('class-subjects/{assignment}', [\App\Http\Controllers\ParallelCurriculumController::class, 'destroyClassSubject'])->name('class-subjects.destroy');
        Route::post('enrolments', [\App\Http\Controllers\ParallelCurriculumController::class, 'assignStudents'])->name('enrolments.store');
        Route::delete('enrolments/{enrolment}', [\App\Http\Controllers\ParallelCurriculumController::class, 'destroyEnrolment'])->name('enrolments.destroy');
        Route::post('integrations', [\App\Http\Controllers\ParallelCurriculumController::class, 'storeIntegration'])->name('integrations.store');
        Route::delete('integrations/{integration}', [\App\Http\Controllers\ParallelCurriculumController::class, 'destroyIntegration'])->name('integrations.destroy');
        Route::get('form-teacher-comments', [\App\Http\Controllers\ParallelCurriculumResultController::class, 'formTeacherComments'])->name('form-teacher-comments.index');
        Route::post('form-teacher-comments', [\App\Http\Controllers\ParallelCurriculumResultController::class, 'saveFormTeacherComments'])->name('form-teacher-comments.save');
        Route::get('skills', [\App\Http\Controllers\ParallelCurriculumSkillRatingController::class, 'index'])->name('skills.index');
        Route::post('skills', [\App\Http\Controllers\ParallelCurriculumSkillRatingController::class, 'save'])->name('skills.save');
        Route::get('attendance', [\App\Http\Controllers\ParallelCurriculumOperationsController::class, 'attendance'])->name('attendance.index');
        Route::get('results', [\App\Http\Controllers\ParallelCurriculumResultController::class, 'index'])->name('results.index');
        Route::get('results/broadsheet', [\App\Http\Controllers\ParallelCurriculumResultController::class, 'broadsheet'])->name('results.broadsheet');
        Route::get('results/broadsheet/pdf', [\App\Http\Controllers\ParallelCurriculumResultController::class, 'broadsheetPdf'])->name('results.broadsheet.pdf');
        Route::get('results/class/{class}/student/{student}', [\App\Http\Controllers\ParallelCurriculumResultController::class, 'student'])->name('results.student');
        Route::get('results/class/{class}/student/{student}/pdf', [\App\Http\Controllers\ParallelCurriculumResultController::class, 'pdf'])->name('results.student.pdf');
        Route::get('results/class/{class}/student/{student}/cumulative', [\App\Http\Controllers\ParallelCurriculumResultController::class, 'cumulative'])->name('results.student.cumulative');
        Route::get('results/class/{class}/student/{student}/cumulative/pdf', [\App\Http\Controllers\ParallelCurriculumResultController::class, 'cumulativePdf'])->name('results.student.cumulative.pdf');
        Route::post('results/publish', [\App\Http\Controllers\ParallelCurriculumResultController::class, 'publish'])->name('results.publish');
        Route::post('results/unpublish', [\App\Http\Controllers\ParallelCurriculumResultController::class, 'unpublish'])->name('results.unpublish');
        Route::get('score-sheet', [\App\Http\Controllers\ParallelCurriculumController::class, 'scoreSheet'])->name('score-sheet');
        Route::post('scores', [\App\Http\Controllers\ParallelCurriculumController::class, 'saveScores'])->name('scores.save');
        Route::post('sync', [\App\Http\Controllers\ParallelCurriculumController::class, 'sync'])->name('sync');
        Route::get('breakdown/{composite}', [\App\Http\Controllers\ParallelCurriculumController::class, 'breakdown'])->name('breakdown');
    });

    // â”€â”€ Score Import â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('scores/import')->name('scores.import.')->group(function () {
        Route::get('/',          [\App\Http\Controllers\ScoreImportController::class, 'index'])->name('index');
        Route::get('template',   [\App\Http\Controllers\ScoreImportController::class, 'download'])->name('template');
        Route::post('upload',    [\App\Http\Controllers\ScoreImportController::class, 'upload'])->name('upload');
    });

    // â”€â”€ Annual School Census (ASC) â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('asc')->name('asc.')->group(function () {
        Route::get('infrastructure',       [\App\Http\Controllers\AscController::class, 'infrastructure'])->name('infrastructure');
        Route::post('infrastructure',      [\App\Http\Controllers\AscController::class, 'saveInfrastructure'])->name('infrastructure.save');
        Route::get('report',               [\App\Http\Controllers\AscController::class, 'report'])->name('report');
    });

    // â”€â”€ Reports â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('exams')->name('exams.')->group(function () {
        Route::get('/',                        [\App\Http\Controllers\ExamPeriodController::class, 'index'])->name('index');
        Route::get('create',                   [\App\Http\Controllers\ExamPeriodController::class, 'create'])->name('create');
        Route::post('/',                       [\App\Http\Controllers\ExamPeriodController::class, 'store'])->name('store');
        Route::get('{period}',                 [\App\Http\Controllers\ExamPeriodController::class, 'show'])->name('show');
        Route::get('{period}/edit',            [\App\Http\Controllers\ExamPeriodController::class, 'edit'])->name('edit');
        Route::put('{period}',                 [\App\Http\Controllers\ExamPeriodController::class, 'update'])->name('update');
        Route::delete('{period}',              [\App\Http\Controllers\ExamPeriodController::class, 'destroy'])->name('destroy');
        Route::post('{period}/timetable',      [\App\Http\Controllers\ExamPeriodController::class, 'generateTimetable'])->name('timetable.generate');
        Route::post('{period}/staff-pool',     [\App\Http\Controllers\ExamPeriodController::class, 'saveStaffPool'])->name('staff-pool.save');
        Route::post('{period}/supervision',    [\App\Http\Controllers\ExamPeriodController::class, 'generateSupervision'])->name('supervision.generate');
        Route::post('{period}/publish',        [\App\Http\Controllers\ExamPeriodController::class, 'publish'])->name('publish');
        Route::post('{period}/unpublish',      [\App\Http\Controllers\ExamPeriodController::class, 'unpublish'])->name('unpublish');
    });

    Route::prefix('reports')->name('reports.')->group(function () {
        Route::get('/',                [ReportCardController::class, 'index'])->name('index');
        Route::post('compute',         [ReportCardController::class, 'compute'])->name('compute');
        Route::get('preview',          [ReportCardController::class, 'preview'])->name('preview');
        Route::match(['get','post'], 'pdf/{student}', [ReportCardController::class, 'pdf'])->name('pdf');
        Route::match(['get','post'], 'pdf-class',      [ReportCardController::class, 'pdfClass'])->name('pdf-class');
        Route::get('remarks',                [ReportCardController::class, 'remarks'])->name('remarks');
        Route::get('remarks/page',           [ReportCardController::class, 'remarks'])->name('remarks.page.view');
        Route::post('remarks/bulk',          [ReportCardController::class, 'bulkRemarks'])->name('remarks.bulk');
        Route::post('remarks/{summary}',     [ReportCardController::class, 'saveRemark'])->name('remarks.save');
        // Publication
        Route::get('publications',     [ReportCardController::class, 'publicationStatus'])->name('publications');
        Route::post('publish',         [ReportCardController::class, 'publish'])->name('publish');
        Route::post('unpublish',       [ReportCardController::class, 'unpublish'])->name('unpublish');
    });

    // â”€â”€ Skills â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('skills')->name('skills.')->group(function () {
        Route::get('/',     [SkillRatingController::class, 'index'])->name('index');
        Route::get('sheet', [SkillRatingController::class, 'sheet'])->name('sheet');
        Route::post('save', [SkillRatingController::class, 'save'])->name('save');
    });

    // â”€â”€ Student Attendance â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('attendance')->name('attendance.')->group(function () {
        Route::get('/',               [AttendanceController::class, 'index'])->name('index');
        Route::get('sheet',           [AttendanceController::class, 'sheet'])->name('sheet');
        Route::post('save',           [AttendanceController::class, 'save'])->name('save');
        Route::get('report',          [AttendanceController::class, 'report'])->name('report');
        Route::get('student/{student}',[AttendanceController::class, 'studentHistory'])->name('student');
    });

    // â”€â”€ Staff Attendance â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('staff-attendance')->name('staff-attendance.')
         ->group(function () {
        Route::get('/',                    [\App\Http\Controllers\StaffAttendanceController::class, 'index'])->name('index');
        Route::get('settings',             [\App\Http\Controllers\StaffAttendanceController::class, 'settings'])->name('settings');
        Route::post('settings',            [\App\Http\Controllers\StaffAttendanceController::class, 'saveSettings'])->name('settings.save');
        Route::get('qr',                   [\App\Http\Controllers\StaffAttendanceController::class, 'qrDisplay'])->name('qr');
        Route::get('report',               [\App\Http\Controllers\StaffAttendanceController::class, 'monthlyReport'])->name('report');
        Route::get('my',                   [\App\Http\Controllers\StaffAttendanceController::class, 'myAttendance'])->name('my');
        Route::post('manual',              [\App\Http\Controllers\StaffAttendanceController::class, 'manualOverride'])->name('manual');
        Route::get('offline-queue',        [\App\Http\Controllers\StaffAttendanceController::class, 'offlineQueue'])->name('offline-queue');
        Route::post('offline-queue/{record}/process', [\App\Http\Controllers\StaffAttendanceController::class, 'processOffline'])->name('offline.process');
        Route::get('proxy-review',                    [\App\Http\Controllers\StaffAttendanceController::class, 'proxyReviewQueue'])->name('proxy-review');
        Route::post('proxy-review/{record}/decide',   [\App\Http\Controllers\StaffAttendanceController::class, 'proxyReviewDecide'])->name('proxy-review.decide');
        Route::post('proxy',               [\App\Http\Controllers\StaffAttendanceController::class, 'proxyClock'])->name('proxy');
        // API endpoints (for QR scanner app / JS)
        Route::post('api/clockin',          [\App\Http\Controllers\StaffAttendanceController::class, 'clockInQr'])->name('api.clockin');
        Route::post('api/clockout',         [\App\Http\Controllers\StaffAttendanceController::class, 'clockOut'])->name('api.clockout');
        Route::post('api/offline-upload',   [\App\Http\Controllers\StaffAttendanceController::class, 'uploadOffline'])->name('api.offline');
        // Proxy verification
        Route::get('api/staff-search',      [\App\Http\Controllers\StaffAttendanceController::class, 'staffSearch'])->name('api.staff-search');
        Route::post('api/proxy/initiate',   [\App\Http\Controllers\StaffAttendanceController::class, 'initiateProxy'])->name('api.proxy.initiate');
        Route::post('api/proxy/verify',     [\App\Http\Controllers\StaffAttendanceController::class, 'verifyProxy'])->name('api.proxy.verify');
        Route::post('api/proxy/verify-face',[\App\Http\Controllers\StaffAttendanceController::class, 'verifyProxyFace'])->name('api.proxy.verify-face');
        // Staff PIN management
        Route::post('set-pin',              [\App\Http\Controllers\StaffAttendanceController::class, 'setPin'])->name('set-pin');
        Route::get('id-card/{staff}',       [\App\Http\Controllers\StaffAttendanceController::class, 'idCard'])->name('id-card');
        Route::post('reset-qr',             [\App\Http\Controllers\StaffAttendanceController::class, 'resetStaticQr'])->name('reset-qr');
    });

    // â”€â”€ CBT â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('cbt')->name('cbt.')->group(function () {
        // â”€â”€ Question Banks â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
        Route::get('banks',                          [CbtController::class, 'banks'])->name('banks');
        Route::get('banks/create',                   [CbtController::class, 'createBank'])->name('banks.create');
        Route::post('banks',                         [CbtController::class, 'storeBank'])->name('banks.store');
        Route::get('banks/{bank}',                   [CbtController::class, 'showBank'])->name('banks.show');
        Route::get('banks/{bank}/edit',              [CbtController::class, 'editBank'])->name('banks.edit');
        Route::put('banks/{bank}',                   [CbtController::class, 'updateBank'])->name('banks.update');
        Route::delete('banks/{bank}',                [CbtController::class, 'destroyBank'])->name('banks.destroy');
        // â”€â”€ Questions â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
        Route::get('banks/{bank}/questions',         [CbtController::class, 'questions'])->name('questions');
        Route::post('banks/{bank}/questions',        [CbtController::class, 'storeQuestion'])->name('questions.store');
        Route::get('questions/{q}/edit',             [CbtController::class, 'editQuestion'])->name('questions.edit');
        Route::put('questions/{q}',                  [CbtController::class, 'updateQuestion'])->name('questions.update');
        Route::delete('questions/{q}',               [CbtController::class, 'destroyQuestion'])->name('questions.destroy');
        Route::post('banks/{bank}/reshuffle',        [CbtController::class, 'reshuffleBank'])->name('banks.reshuffle');
        Route::post('banks/{bank}/questions/{q}/duplicate', [CbtController::class, 'duplicateQuestionBranch'])->name('questions.duplicate');
        // â”€â”€ Bulk Import â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
        Route::get('bulk-template',                  [CbtController::class, 'bulkUploadTemplate'])->name('bulk-template');
        Route::get('banks/{bank}/bulk-upload',       [CbtController::class, 'bulkUploadPage'])->name('bulk-upload');
        Route::post('banks/{bank}/bulk-import',      [CbtController::class, 'bulkImport'])->name('bulk-import');
        Route::post('banks/{bank}/bulk-import/{batch}/confirm', [CbtController::class, 'confirmBulkImport'])->name('bulk-import.confirm');
        // â”€â”€ Exams â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
        Route::get('exams',                          [CbtController::class, 'exams'])->name('exams');
        Route::post('exams',                         [CbtController::class, 'storeExam'])->name('exams.store');
        Route::post('exams/{exam}/close',            [CbtController::class, 'closeExam'])->name('close');
        Route::post('exams/{exam}/publish',          [CbtController::class, 'publishExam'])->name('publish');
        Route::put('exams/{exam}/schedule',           [CbtController::class, 'rescheduleExam'])->name('exams.schedule');
        Route::put('exams/{exam}/security',          [CbtController::class, 'updateSecurity'])->name('exams.security');
        Route::get('exams/{exam}/builder',           [\App\Http\Controllers\CbtExamSectionController::class, 'builder'])->name('exams.builder');
        Route::post('exams/{exam}/sections',         [\App\Http\Controllers\CbtExamSectionController::class, 'store'])->name('sections.store');
        Route::post('exams/{exam}/sections/reorder', [\App\Http\Controllers\CbtExamSectionController::class, 'reorder'])->name('sections.reorder');
        Route::put('sections/{section}',             [\App\Http\Controllers\CbtExamSectionController::class, 'update'])->name('sections.update');
        Route::delete('sections/{section}',          [\App\Http\Controllers\CbtExamSectionController::class, 'destroy'])->name('sections.destroy');
        Route::post('sections/{section}/duplicate',  [\App\Http\Controllers\CbtExamSectionController::class, 'duplicate'])->name('sections.duplicate');
        Route::post('sections/{section}/questions',  [\App\Http\Controllers\CbtExamSectionController::class, 'attachQuestion'])->name('sections.questions.attach');
        Route::post('sections/{section}/questions/create', [\App\Http\Controllers\CbtExamSectionController::class, 'createQuestion'])->name('sections.questions.create');
        Route::post('sections/{section}/questions/reorder', [\App\Http\Controllers\CbtExamSectionController::class, 'reorderQuestions'])->name('sections.questions.reorder');
        Route::post('sections/{section}/questions/{question}/duplicate', [\App\Http\Controllers\CbtExamSectionController::class, 'duplicateQuestion'])->name('sections.questions.duplicate');
        Route::put('sections/{section}/questions/{question}', [\App\Http\Controllers\CbtExamSectionController::class, 'updateQuestion'])->name('sections.questions.update');
        Route::delete('sections/{section}/questions/{question}', [\App\Http\Controllers\CbtExamSectionController::class, 'removeQuestion'])->name('sections.questions.remove');
        Route::get('results/{exam?}',                [CbtController::class, 'results'])->name('results');
        Route::post('session/{session}/grade-essay', [CbtController::class, 'gradeEssay'])->name('grade-essay');
        Route::get('exams/{exam}/results/{format}',  [\App\Http\Controllers\CbtReportController::class, 'export'])->whereIn('format', ['csv', 'pdf'])->name('results.export');
        Route::get('retakes',                        [\App\Http\Controllers\CbtRetakeController::class, 'index'])->name('retakes');
        Route::post('exams/{exam}/students/{student}/retake', [\App\Http\Controllers\CbtRetakeController::class, 'authorizeRetake'])->name('retakes.authorize');
        Route::post('retakes/{authorization}/revoke', [\App\Http\Controllers\CbtRetakeController::class, 'revoke'])->name('retakes.revoke');
        Route::post('attempts/{session}/invalidate', [\App\Http\Controllers\CbtRetakeController::class, 'invalidate'])->name('attempts.invalidate');
        // ── LAN deployment (offline exam-taking) ────────────────────────
        Route::get('lan',                            [\App\Http\Controllers\CbtLanController::class, 'dashboard'])->name('lan');
        Route::get('exams/{exam}/lan-export',         [\App\Http\Controllers\CbtLanController::class, 'exportPackage'])->name('lan.export');
        Route::post('lan/import',                     [\App\Http\Controllers\CbtLanController::class, 'importPackage'])->name('lan.import');
        Route::post('exams/{exam}/lan-sync',          [\App\Http\Controllers\CbtLanController::class, 'syncNow'])->name('lan.sync');
    });

    // â”€â”€ Fees â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('fees')->name('fees.')->group(function () {
        Route::get('subaccounts',                [FeeController::class, 'subaccounts'])->name('subaccounts');
        Route::post('subaccounts',               [FeeController::class, 'storeSubaccount'])->name('subaccounts.store');
        Route::get('categories',                 [FeeController::class, 'categories'])->name('categories');
        Route::post('categories',                [FeeController::class, 'storeCategory'])->name('categories.store');
        Route::get('structures',                 [FeeController::class, 'structures'])->name('structures');
        Route::post('structures',                [FeeController::class, 'storeStructure'])->name('structures.store');
        Route::get('invoices',                   [FeeController::class, 'invoices'])->name('invoices');
        Route::get('debtors', [\App\Http\Controllers\FeeDebtorsController::class, 'index'])->name('debtors');
        Route::get('debtors/pdf', [\App\Http\Controllers\FeeDebtorsController::class, 'pdf'])->name('debtors.pdf');
        Route::post('invoices/generate',         [FeeController::class, 'generateInvoices'])->name('invoices.generate');
        Route::get('invoices/{invoice}',         [FeeController::class, 'showInvoice'])->name('invoices.show');
        Route::get('invoices/{invoice}/print',   [FeeController::class, 'printInvoice'])->name('invoices.print');
        Route::post('payment/{invoice}',         [FeeController::class, 'recordPayment'])->name('payment.record');
    });

    // â”€â”€ Fee Reminders â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('fees/reminders')->name('fees.reminders.')->group(function () {
        Route::get('/',       [\App\Http\Controllers\FeeReminderController::class, 'index'])->name('index');
        Route::post('send',   [\App\Http\Controllers\FeeReminderController::class, 'sendReminder'])->name('send');
        Route::post('bulk',   [\App\Http\Controllers\FeeReminderController::class, 'bulkSend'])->name('bulk');
    });

    // â”€â”€ Payment Gateway â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('fees/gateway')->name('fees.gateway.')->group(function () {
        Route::get('settings',             [\App\Http\Controllers\PaymentGatewayController::class, 'settings'])->name('settings');
        Route::post('settings',            [\App\Http\Controllers\PaymentGatewayController::class, 'saveSettings'])->name('settings.save');
        Route::get('pay/{invoice}',        [\App\Http\Controllers\PaymentGatewayController::class, 'initiate'])->name('initiate');
        Route::get('paystack/callback',    [\App\Http\Controllers\PaymentGatewayController::class, 'paystackCallback'])->name('paystack.callback');
        Route::get('flutterwave/callback', [\App\Http\Controllers\PaymentGatewayController::class, 'flutterwaveCallback'])->name('flutterwave.callback');
        Route::get('monnify/callback',     [\App\Http\Controllers\PaymentGatewayController::class, 'monnifyCallback'])->name('monnify.callback');
    });

    // â”€â”€ Notifications â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('notifications')->name('notifications.')->group(function () {
        Route::get('/',         [NotificationController::class, 'index'])->name('index');
        Route::post('send',     [NotificationController::class, 'send'])->name('send');
        Route::get('logs',      [NotificationController::class, 'logs'])->name('logs');
        Route::get('templates', [NotificationController::class, 'templates'])->name('templates');
        Route::get('settings',  [NotificationController::class, 'notificationSettings'])->name('settings');
        Route::get('triggers',  [\App\Http\Controllers\NotificationTriggerController::class, 'index'])->name('triggers');
        Route::post('triggers', [\App\Http\Controllers\NotificationTriggerController::class, 'save'])->name('triggers.save');
        Route::post('triggers/test', [\App\Http\Controllers\NotificationTriggerController::class, 'test'])->name('triggers.test');
    });

    // â”€â”€ Messages â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('messages')->name('messages.')->group(function () {
        Route::get('/',                [\App\Http\Controllers\MessagingController::class, 'inbox'])->name('inbox');
        Route::get('compose',          [\App\Http\Controllers\MessagingController::class, 'compose'])->name('compose');
        Route::post('/',               [\App\Http\Controllers\MessagingController::class, 'store'])->name('store');
        Route::get('{thread}',         [\App\Http\Controllers\MessagingController::class, 'thread'])->name('thread');
        Route::post('{thread}/reply',  [\App\Http\Controllers\MessagingController::class, 'reply'])->name('reply');
        Route::patch('{thread}/close', [\App\Http\Controllers\MessagingController::class, 'close'])->name('close');
    });

    // â”€â”€ Lesson Planner â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('lesson-planner')->name('lesson-planner.')->group(function () {
        Route::get('/',                                [\App\Http\Controllers\LessonPlannerController::class, 'index'])->name('index');
        Route::get('/create',                          [\App\Http\Controllers\LessonPlannerController::class, 'create'])->name('create');
        Route::post('/',                               [\App\Http\Controllers\LessonPlannerController::class, 'store'])->name('store');
        Route::post('/generate',                       [\App\Http\Controllers\LessonPlannerController::class, 'generate'])->name('generate');
        Route::get('/{lessonPlan}',                    [\App\Http\Controllers\LessonPlannerController::class, 'show'])->name('show');
        Route::get('/{lessonPlan}/edit',               [\App\Http\Controllers\LessonPlannerController::class, 'edit'])->name('edit');
        Route::put('/{lessonPlan}',                    [\App\Http\Controllers\LessonPlannerController::class, 'update'])->name('update');
        Route::delete('/{lessonPlan}',                 [\App\Http\Controllers\LessonPlannerController::class, 'destroy'])->name('destroy');
        Route::get('/{lessonPlan}/print',              [\App\Http\Controllers\LessonPlannerController::class, 'print'])->name('print');
        Route::post('/{lessonPlan}/generate-notes',    [\App\Http\Controllers\LessonPlannerController::class, 'generateNotes'])->name('generate-notes');
        Route::post('/{lessonPlan}/notes/regenerate-missing', [\App\Http\Controllers\LessonPlannerController::class, 'regenerateMissing'])->name('regenerate-missing');
        Route::put('/{lessonPlan}/notes', [\App\Http\Controllers\LessonPlannerController::class, 'updateNote'])->name('notes.update');
        Route::get('/{lessonPlan}/notes',              [\App\Http\Controllers\LessonPlannerController::class, 'notes'])->name('notes');
        Route::get('/{lessonPlan}/notes/print',        [\App\Http\Controllers\LessonPlannerController::class, 'printNotes'])->name('print-notes');
    });

    // â”€â”€ Timetable â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('timetable')->name('timetable.')->group(function () {
        Route::get('/',               [\App\Http\Controllers\TimetableController::class, 'index'])->name('index');
        Route::get('view',            [\App\Http\Controllers\TimetableController::class, 'view'])->name('view');
        Route::post('store',          [\App\Http\Controllers\TimetableController::class, 'store'])->name('store');
        Route::delete('{period}',     [\App\Http\Controllers\TimetableController::class, 'destroy'])->name('destroy');
        Route::get('configure',       [\App\Http\Controllers\TimetableController::class, 'configure'])->name('configure');
        Route::post('config',         [\App\Http\Controllers\TimetableController::class, 'saveConfig'])->name('config.save');
        Route::get('frequency',       [\App\Http\Controllers\TimetableController::class, 'frequency'])->name('frequency');
        Route::match(['get','post'], 'frequency/load', [\App\Http\Controllers\TimetableController::class, 'loadFrequency'])->name('frequency.load');
        Route::post('frequency/save', [\App\Http\Controllers\TimetableController::class, 'saveFrequency'])->name('frequency.save');
        Route::post('generate',       [\App\Http\Controllers\TimetableController::class, 'generate'])->name('generate');
        Route::get('teacher',         [\App\Http\Controllers\TimetableController::class, 'teacher'])->name('teacher');
        Route::get('conflicts',       [\App\Http\Controllers\TimetableController::class, 'conflicts'])->name('conflicts');
    });

    // â”€â”€ School Settings â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('settings')->name('settings.')->group(function () {
        Route::get('/',             [\App\Http\Controllers\SchoolSettingController::class, 'index'])->name('index');
        Route::post('/',            [\App\Http\Controllers\SchoolSettingController::class, 'update'])->name('update');
        Route::get('grading',       fn () => redirect()->route('classes.grading'))->name('grading');
        Route::get('promotion',     fn () => redirect()->route('classes.promotion'))->name('promotion');
        Route::get('letter-templates',       [\App\Http\Controllers\LetterTemplateController::class, 'edit'])->name('letter-templates.edit');
        Route::put('letter-templates/{type}', [\App\Http\Controllers\LetterTemplateController::class, 'update'])->name('letter-templates.update');
    });

    // â”€â”€ Academic Calendar â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('calendar')->name('calendar.')->group(function () {
        Route::get('/',          [\App\Http\Controllers\CalendarController::class, 'index'])->name('index');
        Route::post('/',         [\App\Http\Controllers\CalendarController::class, 'store'])->name('store');
        Route::patch('{event}',  [\App\Http\Controllers\CalendarController::class, 'update'])->name('update');
        Route::delete('{event}', [\App\Http\Controllers\CalendarController::class, 'destroy'])->name('destroy');
        Route::get('api/events', [\App\Http\Controllers\CalendarController::class, 'apiEvents'])->name('api');
    });

    // â”€â”€ Admissions â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('admissions')->name('admissions.')->group(function () {
        Route::get('/',                    [\App\Http\Controllers\AdmissionController::class, 'index'])->name('index');
        Route::get('create',               [\App\Http\Controllers\AdmissionController::class, 'create'])->name('create');
        Route::post('/',                   [\App\Http\Controllers\AdmissionController::class, 'store'])->name('store');
        Route::get('export',               [\App\Http\Controllers\AdmissionController::class, 'exportCsv'])->name('export');
        Route::post('bulk-status',         [\App\Http\Controllers\AdmissionController::class, 'bulkStatus'])->name('bulk-status');
        Route::get('portal',               [\App\Http\Controllers\PublicAdmissionController::class, 'portalApplications'])->name('portal');
        Route::get('portal/settings',      [\App\Http\Controllers\PublicAdmissionController::class, 'portalSettings'])->name('portal.settings');
        Route::post('portal/settings',     [\App\Http\Controllers\PublicAdmissionController::class, 'savePortalSettings'])->name('portal.settings.save');
        Route::get('{admission}',          [\App\Http\Controllers\AdmissionController::class, 'show'])->name('show');
        Route::patch('{admission}/status', [\App\Http\Controllers\AdmissionController::class, 'updateStatus'])->name('status');
        Route::post('{admission}/transfer/verify', [\App\Http\Controllers\AdmissionController::class, 'verifyApplicationTransfer'])->name('transfer.verify');
        Route::delete('{admission}',       [\App\Http\Controllers\AdmissionController::class, 'destroy'])->name('destroy');
        Route::get('{admission}/documents',      [\App\Http\Controllers\AdmissionController::class, 'documents'])->name('documents');
        Route::get('{admission}/documents/{doc}/download', [\App\Http\Controllers\AdmissionController::class, 'downloadDocument'])->name('documents.download');
        Route::post('{admission}/documents/{doc}/verify',  [\App\Http\Controllers\AdmissionController::class, 'verifyDocument'])->name('documents.verify');
        Route::post('{admission}/interview',     [\App\Http\Controllers\AdmissionController::class, 'scheduleInterview'])->name('interview');
        Route::post('{admission}/score',         [\App\Http\Controllers\AdmissionController::class, 'recordInterview'])->name('score');
        Route::post('{admission}/offer',         [\App\Http\Controllers\AdmissionController::class, 'sendOffer'])->name('offer');
        Route::get('{admission}/offer/download', [\App\Http\Controllers\AdmissionController::class, 'downloadOfferLetter'])->name('offer.download');
    });

    // â”€â”€ Health Records â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('health')->name('health.')->group(function () {
        Route::get('/',         [\App\Http\Controllers\HealthRecordController::class, 'index'])->name('index');
        Route::get('{student}', [\App\Http\Controllers\HealthRecordController::class, 'show'])->name('show');
        Route::post('{student}',[\App\Http\Controllers\HealthRecordController::class, 'upsert'])->name('upsert');
    });

    // â”€â”€ Expenses â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('expenses')->name('expenses.')->group(function () {
        Route::get('/',            [\App\Http\Controllers\ExpenseController::class, 'index'])->name('index');
        Route::post('/',           [\App\Http\Controllers\ExpenseController::class, 'store'])->name('store');
        Route::delete('{expense}', [\App\Http\Controllers\ExpenseController::class, 'destroy'])->name('destroy');
    });

    // â”€â”€ Payroll â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('payroll')->name('payroll.')->group(function () {
        Route::get('/',                  [\App\Http\Controllers\PayrollController::class, 'index'])->name('index');
        Route::get('create',             [\App\Http\Controllers\PayrollController::class, 'create'])->name('create');
        Route::post('generate',          [\App\Http\Controllers\PayrollController::class, 'generatePeriod'])->name('generate');
        Route::get('salary/settings',    [\App\Http\Controllers\PayrollController::class, 'salarySettings'])->name('salary');
        Route::post('salary/settings',   [\App\Http\Controllers\PayrollController::class, 'saveSalarySetting'])->name('salary.save');
        Route::get('staff-deductions',   [\App\Http\Controllers\PayrollController::class, 'staffDeductions'])->name('staff-deductions');
        Route::post('staff-deductions',  [\App\Http\Controllers\PayrollController::class, 'storeStaffDeduction'])->name('staff-deductions.store');
        Route::delete('staff-deductions/{deduction}', [\App\Http\Controllers\PayrollController::class, 'destroyStaffDeduction'])->name('staff-deductions.destroy');
        Route::get('tax-bands',          [\App\Http\Controllers\PayrollController::class, 'taxBands'])->name('tax-bands');
        Route::post('tax-bands',         [\App\Http\Controllers\PayrollController::class, 'saveTaxBands'])->name('tax-bands.save');
        Route::get('templates',          [\App\Http\Controllers\PayrollController::class, 'templates'])->name('templates');
        Route::post('templates/deductions',               [\App\Http\Controllers\PayrollController::class, 'storeDeduction'])->name('templates.deduction.store');
        Route::delete('templates/deductions/{deduction}', [\App\Http\Controllers\PayrollController::class, 'destroyDeduction'])->name('templates.deduction.destroy');
        Route::post('templates/roles',                    [\App\Http\Controllers\PayrollController::class, 'storeRoleTemplate'])->name('templates.role.store');
        Route::get('{period}/payslip',   [\App\Http\Controllers\PayrollController::class, 'payslip'])->name('payslip');
        Route::get('{period}/payslip/{item}/pdf', [\App\Http\Controllers\PayrollController::class, 'payslipPdf'])->name('payslip.pdf');
        Route::get('{period}/download/pdf',   [\App\Http\Controllers\PayrollController::class, 'downloadPdf'])->name('download.pdf');
        Route::get('{period}/download/excel', [\App\Http\Controllers\PayrollController::class, 'downloadExcel'])->name('download.excel');
        Route::get('{period}',           [\App\Http\Controllers\PayrollController::class, 'show'])->name('show');
        Route::post('{period}/approve',  [\App\Http\Controllers\PayrollController::class, 'approve'])->name('approve');
        Route::post('{period}/paid',     [\App\Http\Controllers\PayrollController::class, 'markPaid'])->name('paid');
    });

    // â”€â”€ Library â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('library')->name('library.')->group(function () {
        Route::get('/',                     [\App\Http\Controllers\LibraryController::class, 'index'])->name('index');
        Route::post('books',                [\App\Http\Controllers\LibraryController::class, 'store'])->name('books.store');
        Route::get('loans',                 [\App\Http\Controllers\LibraryController::class, 'loans'])->name('loans');
        Route::post('loans',                [\App\Http\Controllers\LibraryController::class, 'issueBook'])->name('issue');
        Route::patch('loans/{loan}/return', [\App\Http\Controllers\LibraryController::class, 'returnBook'])->name('return');
    });

    // â”€â”€ Announcements â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('announcements')->name('announcements.')->group(function () {
        Route::get('/',                      [\App\Http\Controllers\AnnouncementController::class, 'index'])->name('index');
        Route::get('manage',                 [\App\Http\Controllers\AnnouncementController::class, 'manage'])->name('manage');
        Route::post('/',                     [\App\Http\Controllers\AnnouncementController::class, 'store'])->name('store');
        Route::delete('{announcement}',      [\App\Http\Controllers\AnnouncementController::class, 'destroy'])->name('destroy');
        Route::patch('{announcement}/toggle',[\App\Http\Controllers\AnnouncementController::class, 'toggle'])->name('toggle');
    });

    // â”€â”€ Analytics â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('analytics')->name('analytics.')->group(function () {
        Route::get('/',            [\App\Http\Controllers\AnalyticsController::class, 'index'])->name('index');
        Route::get('class-report', [\App\Http\Controllers\AnalyticsController::class, 'classReport'])->name('class-report');
        Route::get('subjects',     [\App\Http\Controllers\AnalyticsController::class, 'subjectAnalysis'])->name('subjects');
        Route::get('teachers',     [\App\Http\Controllers\AnalyticsController::class, 'teacherReport'])->name('teachers');
        Route::get('financial',    [\App\Http\Controllers\AnalyticsController::class, 'financial'])->name('financial');
        Route::get('comparative',  [\App\Http\Controllers\AnalyticsController::class, 'comparative'])->name('comparative');
        Route::get('outcomes',     [\App\Http\Controllers\AnalyticsController::class, 'outcomes'])->name('outcomes');
    });

    // â”€â”€ Grade Book â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('gradebook')->name('gradebook.')->group(function () {
        Route::get('/', [\App\Http\Controllers\GradeBookController::class, 'index'])->name('index');
    });

    // â”€â”€ Exports â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('exports')->name('exports.')->group(function () {
        Route::get('/',          [\App\Http\Controllers\ExportController::class, 'index'])->name('index');
        Route::get('broadsheet', [\App\Http\Controllers\ExportController::class, 'broadsheetCsv'])->name('broadsheet');
        Route::get('students',   [\App\Http\Controllers\ExportController::class, 'studentsCsv'])->name('students');
        Route::get('fees',       [\App\Http\Controllers\ExportController::class, 'feesCsv'])->name('fees');
    });

    // â”€â”€ Push Notifications â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('push')->name('push.')->group(function () {
        Route::post('subscribe',   [\App\Http\Controllers\PushNotificationController::class, 'subscribe'])->name('subscribe');
        Route::post('unsubscribe', [\App\Http\Controllers\PushNotificationController::class, 'unsubscribe'])->name('unsubscribe');
        Route::post('test',        [\App\Http\Controllers\PushNotificationController::class, 'sendTest'])->name('test');
        Route::post('broadcast',   [\App\Http\Controllers\PushNotificationController::class, 'broadcast'])->name('broadcast');
        Route::get('vapid-key',    [\App\Http\Controllers\PushNotificationController::class, 'vapidKey'])->name('vapid-key');
    });

    // â”€â”€ Academic Risk Flagging â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('risk')->name('risk.')->group(function () {
        Route::get('/',                  [\App\Http\Controllers\RiskFlagController::class, 'index'])->name('index');
        Route::get('/{flag}',            [\App\Http\Controllers\RiskFlagController::class, 'show'])->name('show');
        Route::post('/compute',          [\App\Http\Controllers\RiskFlagController::class, 'compute'])->name('compute');
        Route::post('/{flag}/acknowledge',[\App\Http\Controllers\RiskFlagController::class, 'acknowledge'])->name('acknowledge');
        Route::post('/{flag}/resolve',   [\App\Http\Controllers\RiskFlagController::class, 'resolve'])->name('resolve');
        Route::post('/config/save',      [\App\Http\Controllers\RiskFlagController::class, 'saveConfig'])->name('config.save');
    });

    // â”€â”€ Fee Invoice Generation â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('fees/generate')->name('fees.generate.')->group(function () {
        Route::get('/',                  [\App\Http\Controllers\InvoiceGenerationController::class, 'index'])->name('index');
        Route::post('/preview',          [\App\Http\Controllers\InvoiceGenerationController::class, 'preview'])->name('preview');
        Route::post('/',                 [\App\Http\Controllers\InvoiceGenerationController::class, 'generate'])->name('store');
        Route::get('/batches',           [\App\Http\Controllers\InvoiceGenerationController::class, 'batches'])->name('batches');
        Route::delete('/batch/{batch}/void',   [\App\Http\Controllers\InvoiceGenerationController::class, 'voidBatch'])->name('batch.void');
        Route::post('/discounts',              [\App\Http\Controllers\InvoiceGenerationController::class, 'storeDiscount'])->name('discount.store');
        Route::delete('/discounts/{discount}', [\App\Http\Controllers\InvoiceGenerationController::class, 'destroyDiscount'])->name('discount.destroy');
    });

    // â”€â”€ Fee Payment Plans â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::get('fees/plans',                           [\App\Http\Controllers\FeePaymentPlanController::class, 'index'])->name('fees.plans.index');
    Route::post('fees/plans',                          [\App\Http\Controllers\FeePaymentPlanController::class, 'store'])->name('fees.plans.store');
    Route::patch('fees/plans/{plan}/toggle',           [\App\Http\Controllers\FeePaymentPlanController::class, 'toggle'])->name('fees.plans.toggle');
    Route::delete('fees/plans/{plan}',                 [\App\Http\Controllers\FeePaymentPlanController::class, 'destroy'])->name('fees.plans.destroy');
    Route::get('fees/plans/overdue',                   [\App\Http\Controllers\FeePaymentPlanController::class, 'overdue'])->name('fees.plans.overdue');
    Route::post('fees/plans/reminders',                [\App\Http\Controllers\FeePaymentPlanController::class, 'sendReminders'])->name('fees.plans.reminders');
    Route::post('fees/plans/invoice/{invoice}/assign', [\App\Http\Controllers\FeePaymentPlanController::class, 'assignToInvoice'])->name('fees.plans.assign');
    Route::post('fees/plans/installment/{inst}/pay',   [\App\Http\Controllers\FeePaymentPlanController::class, 'payInstallment'])->name('fees.plans.installment.pay');


    // â”€â”€ School Admin Self-Service Billing â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::get('billing/subscription', [\App\Http\Controllers\BillingController::class, 'index'])->name('billing.subscription');
    Route::post('billing/subscription/generate', [\App\Http\Controllers\BillingController::class, 'generateInvoice'])->name('billing.generate-invoice');

    // â”€â”€ Support Tickets & Platform Notices â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::get('support',          [\App\Http\Controllers\SupportController::class, 'index'])->name('support.index');
    Route::post('support',         [\App\Http\Controllers\SupportController::class, 'store'])->name('support.store');
    Route::get('platform-notices', [\App\Http\Controllers\SupportController::class, 'platformNotices'])->name('platform.notices');

    // â”€â”€ Dismiss platform broadcast â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::post('broadcasts/{id}/dismiss', [\App\Http\Controllers\SupportController::class, 'dismissBroadcast'])->name('broadcast.dismiss');

    // â”€â”€ Internal Messaging (staff â†” admin, no student required) â”€â”€â”€â”€â”€
    Route::get('messages/internal/compose', [\App\Http\Controllers\MessagingController::class, 'composeInternal'])->name('messages.internal.compose');
    Route::post('messages/internal',        [\App\Http\Controllers\MessagingController::class, 'storeInternal'])->name('messages.internal.store');

    // â”€â”€ Parent/Student Online Payment â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::get('fees/pay/{invoice}', [\App\Http\Controllers\PaymentGatewayController::class, 'initiateFromPortal'])->name('fees.gateway.pay');

    // â”€â”€ Staff Permissions â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::get('staff/{staff}/permissions',   [\App\Http\Controllers\StaffPermissionController::class, 'show'])->name('staff.permissions');
    Route::put('staff/{staff}/permissions',   [\App\Http\Controllers\StaffPermissionController::class, 'update'])->name('staff.permissions.update');

    // â”€â”€ Student Transcript (admin, principal, vice principal only) â”€â”€â”€
    Route::get('transcripts',              [\App\Http\Controllers\StudentController::class, 'transcriptIndex'])->name('students.transcript.index');
    Route::get('transcripts/search',       [\App\Http\Controllers\StudentController::class, 'transcriptIndex'])->name('students.transcript.search');
    Route::get('students/{student}/transcript',     [\App\Http\Controllers\StudentController::class, 'transcript'])->name('students.transcript');
    Route::get('students/{student}/transcript/pdf', [\App\Http\Controllers\StudentController::class, 'transcriptPdf'])->name('students.transcript.pdf');
    Route::get('students/{student}/id-card',         [\App\Http\Controllers\StudentIdCardController::class, 'show'])->name('students.id-card');

    // -- Discipline & Conduct ------------------------------------------------
    Route::prefix('discipline')->name('discipline.')->group(function () {
        Route::get('/',              [\App\Http\Controllers\DisciplineController::class, 'index'])->name('index');
        Route::post('/',             [\App\Http\Controllers\DisciplineController::class, 'store'])->name('store');
        Route::patch('{record}/resolve', [\App\Http\Controllers\DisciplineController::class, 'resolve'])->name('resolve');
        Route::delete('{record}',    [\App\Http\Controllers\DisciplineController::class, 'destroy'])->name('destroy');
    });

    // -- Alumni ----------------------------------------------------------------
    Route::prefix('alumni')->name('alumni.')->group(function () {
        Route::get('/',                   [\App\Http\Controllers\AlumniController::class, 'index'])->name('index');
        Route::put('{student}',           [\App\Http\Controllers\AlumniController::class, 'update'])->name('update');
    });

    // -- Scholarships & Fee Waivers --------------------------------------------
    Route::prefix('scholarships')->name('scholarships.')->group(function () {
        Route::get('/',           [\App\Http\Controllers\ScholarshipController::class, 'index'])->name('index');
        Route::post('/',          [\App\Http\Controllers\ScholarshipController::class, 'store'])->name('store');
        Route::patch('{scholarship}/revoke', [\App\Http\Controllers\ScholarshipController::class, 'revoke'])->name('revoke');
    });

    // -- Procurement (vendors + purchase orders) -------------------------------
    Route::prefix('procurement')->name('procurement.')->group(function () {
        Route::get('/',                    [\App\Http\Controllers\ProcurementController::class, 'index'])->name('index');
        Route::post('vendors',             [\App\Http\Controllers\ProcurementController::class, 'storeVendor'])->name('vendors.store');
        Route::post('orders',              [\App\Http\Controllers\ProcurementController::class, 'storeOrder'])->name('orders.store');
        Route::patch('orders/{order}/approve', [\App\Http\Controllers\ProcurementController::class, 'approve'])->name('orders.approve');
        Route::patch('orders/{order}/received', [\App\Http\Controllers\ProcurementController::class, 'markReceived'])->name('orders.received');
        Route::patch('orders/{order}/cancel',  [\App\Http\Controllers\ProcurementController::class, 'cancel'])->name('orders.cancel');
    });

    // -- Asset / Inventory Management -------------------------------------------
    // Named "inventory" (not "assets") — public/assets/ is a real static
    // directory (brand images etc.), so a route prefixed /assets/ never
    // reaches Laravel: Apache serves/blocks the physical folder first.
    Route::prefix('inventory')->name('inventory.')->group(function () {
        Route::get('/',           [\App\Http\Controllers\AssetController::class, 'index'])->name('index');
        Route::post('/',          [\App\Http\Controllers\AssetController::class, 'store'])->name('store');
        Route::patch('{asset}',   [\App\Http\Controllers\AssetController::class, 'update'])->name('update');
        Route::delete('{asset}',  [\App\Http\Controllers\AssetController::class, 'destroy'])->name('destroy');
    });

    // -- Visitor / Gate Pass Log ------------------------------------------------
    Route::prefix('visitors')->name('visitors.')->group(function () {
        Route::get('/',              [\App\Http\Controllers\VisitorLogController::class, 'index'])->name('index');
        Route::post('/',             [\App\Http\Controllers\VisitorLogController::class, 'store'])->name('store');
        Route::patch('{visitor}/checkout', [\App\Http\Controllers\VisitorLogController::class, 'checkOut'])->name('checkout');
    });

    // -- Boarding / Hostel Management --------------------------------------------
    Route::prefix('hostels')->name('hostels.')->group(function () {
        Route::get('/',                 [\App\Http\Controllers\HostelController::class, 'index'])->name('index');
        Route::post('/',                [\App\Http\Controllers\HostelController::class, 'storeHostel'])->name('store');
        Route::post('{hostel}/rooms',   [\App\Http\Controllers\HostelController::class, 'storeRoom'])->name('rooms.store');
        Route::get('{hostel}/rooms',    [\App\Http\Controllers\HostelController::class, 'roomsFor'])->name('rooms.for');
        Route::post('allocate',         [\App\Http\Controllers\HostelController::class, 'allocate'])->name('allocate');
        Route::patch('allocations/{allocation}/vacate', [\App\Http\Controllers\HostelController::class, 'vacate'])->name('vacate');
    });

    // -- Staff Leave Management ---------------------------------------------------
    Route::prefix('leave')->name('leave.')->group(function () {
        Route::get('/',              [\App\Http\Controllers\StaffLeaveController::class, 'index'])->name('index');
        Route::post('/',             [\App\Http\Controllers\StaffLeaveController::class, 'store'])->name('store');
        Route::patch('{leaveRequest}/approve', [\App\Http\Controllers\StaffLeaveController::class, 'approve'])->name('approve');
        Route::patch('{leaveRequest}/reject',  [\App\Http\Controllers\StaffLeaveController::class, 'reject'])->name('reject');
        Route::patch('{leaveRequest}/cancel',  [\App\Http\Controllers\StaffLeaveController::class, 'cancel'])->name('cancel');
    });

    // -- Substitute / Relief Teacher Coverage ------------------------------------
    Route::prefix('coverage')->name('coverage.')->group(function () {
        Route::get('/',                [\App\Http\Controllers\ClassCoverageController::class, 'index'])->name('index');
        Route::post('/',               [\App\Http\Controllers\ClassCoverageController::class, 'store'])->name('store');
        Route::patch('{assignment}/complete', [\App\Http\Controllers\ClassCoverageController::class, 'complete'])->name('complete');
        Route::patch('{assignment}/cancel',   [\App\Http\Controllers\ClassCoverageController::class, 'cancel'])->name('cancel');
    });

    // -- Recruitment / Applicant Tracking ----------------------------------------
    Route::prefix('recruitment')->name('recruitment.')->group(function () {
        Route::get('/',                     [\App\Http\Controllers\RecruitmentController::class, 'index'])->name('index');
        Route::post('postings',             [\App\Http\Controllers\RecruitmentController::class, 'storePosting'])->name('postings.store');
        Route::patch('postings/{posting}/close', [\App\Http\Controllers\RecruitmentController::class, 'closePosting'])->name('postings.close');
        Route::get('postings/{posting}',    [\App\Http\Controllers\RecruitmentController::class, 'show'])->name('show');
        Route::post('postings/{posting}/applicants', [\App\Http\Controllers\RecruitmentController::class, 'storeApplicant'])->name('applicants.store');
        Route::patch('applicants/{applicant}/status', [\App\Http\Controllers\RecruitmentController::class, 'updateApplicantStatus'])->name('applicants.status');
        Route::post('applicants/{applicant}/interview', [\App\Http\Controllers\RecruitmentController::class, 'scheduleInterview'])->name('applicants.interview');
        Route::post('applicants/{applicant}/message', [\App\Http\Controllers\RecruitmentController::class, 'sendMessage'])->name('applicants.message');
        Route::get('applicants/{applicant}/documents', [\App\Http\Controllers\RecruitmentController::class, 'documents'])->name('applicants.documents');
        Route::get('applicants/{applicant}/documents/{doc}/download', [\App\Http\Controllers\RecruitmentController::class, 'downloadDocument'])->name('applicants.documents.download');
        Route::post('applicants/{applicant}/documents/{doc}/verify', [\App\Http\Controllers\RecruitmentController::class, 'verifyDocument'])->name('applicants.documents.verify');
        Route::post('applicants/{applicant}/offer', [\App\Http\Controllers\RecruitmentController::class, 'sendOffer'])->name('applicants.offer');
        Route::get('applicants/{applicant}/offer/download', [\App\Http\Controllers\RecruitmentController::class, 'downloadOfferLetter'])->name('applicants.offer.download');
    });

    // -- Staff Disciplinary Actions -----------------------------------------------
    Route::prefix('staff-discipline')->name('staff-discipline.')->group(function () {
        Route::get('/',              [\App\Http\Controllers\StaffDisciplinaryController::class, 'index'])->name('index');
        Route::post('/',             [\App\Http\Controllers\StaffDisciplinaryController::class, 'store'])->name('store');
        Route::patch('{action}/deactivate-deduction', [\App\Http\Controllers\StaffDisciplinaryController::class, 'deactivateDeduction'])->name('deactivate-deduction');
        Route::patch('{action}/rescind', [\App\Http\Controllers\StaffDisciplinaryController::class, 'rescind'])->name('rescind');
    });

    // â”€â”€ Transport Management â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('transport')->name('transport.')->group(function () {
        Route::get('routes',                   [\App\Http\Controllers\TransportController::class, 'routes'])->name('routes');
        Route::post('routes',                  [\App\Http\Controllers\TransportController::class, 'storeRoute'])->name('routes.store');
        Route::patch('routes/{route}',         [\App\Http\Controllers\TransportController::class, 'updateRoute'])->name('routes.update');
        Route::delete('routes/{route}',        [\App\Http\Controllers\TransportController::class, 'destroyRoute'])->name('routes.destroy');
        Route::get('buses',                    [\App\Http\Controllers\TransportController::class, 'buses'])->name('buses');
        Route::post('buses',                   [\App\Http\Controllers\TransportController::class, 'storeBus'])->name('buses.store');
        Route::delete('buses/{bus}',           [\App\Http\Controllers\TransportController::class, 'destroyBus'])->name('buses.destroy');
        Route::get('assignments',              [\App\Http\Controllers\TransportController::class, 'assignments'])->name('assignments');
        Route::post('assign',                  [\App\Http\Controllers\TransportController::class, 'assign'])->name('assign');
        Route::delete('unassign/{student}',    [\App\Http\Controllers\TransportController::class, 'unassign'])->name('unassign');
        Route::get('routes/{route}/manifest',  [\App\Http\Controllers\TransportController::class, 'manifest'])->name('manifest');
    });

    // â”€â”€ SMS Campaigns â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('sms')->name('sms.')->group(function () {
        Route::get('/',                        [\App\Http\Controllers\SmsCampaignController::class, 'index'])->name('index');
        Route::get('create',                   [\App\Http\Controllers\SmsCampaignController::class, 'create'])->name('create');
        Route::post('/',                       [\App\Http\Controllers\SmsCampaignController::class, 'store'])->name('store');
        Route::get('{campaign}',               [\App\Http\Controllers\SmsCampaignController::class, 'show'])->name('show');
        Route::post('{campaign}/send',         [\App\Http\Controllers\SmsCampaignController::class, 'send'])->name('send');
        Route::delete('{campaign}',            [\App\Http\Controllers\SmsCampaignController::class, 'destroy'])->name('destroy');
    });

    // â”€â”€ Parent Portal Admin (setup accounts) â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::post('parent/setup-account',        [\App\Http\Controllers\ParentPortalController::class, 'setupAccount'])->name('parent.setup');


    // â”€â”€ Curriculum Management â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('curriculum')->name('curriculum.')->group(function () {

        // Academic Tracks
        Route::get('tracks',              [\App\Http\Controllers\CurriculumController::class, 'tracks'])->name('tracks');
        Route::post('tracks',             [\App\Http\Controllers\CurriculumController::class, 'storeTracks'])->name('tracks.store');
        Route::patch('tracks/{track}/toggle', [\App\Http\Controllers\CurriculumController::class, 'toggleTrack'])->name('tracks.toggle');
        Route::delete('tracks/{track}',   [\App\Http\Controllers\CurriculumController::class, 'destroyTrack'])->name('tracks.destroy');

        // Class Level Subject Rules
        Route::get('levels/{level}/subjects',         [\App\Http\Controllers\CurriculumController::class, 'levelSubjects'])->name('level-subjects');
        Route::post('levels/{level}/subjects',        [\App\Http\Controllers\CurriculumController::class, 'storeLevelSubject'])->name('level-subjects.store');
        Route::patch('level-subjects/{rule}',         [\App\Http\Controllers\CurriculumController::class, 'updateLevelSubject'])->name('level-subjects.update');
        Route::delete('level-subjects/{rule}',        [\App\Http\Controllers\CurriculumController::class, 'destroyLevelSubject'])->name('level-subjects.destroy');
        Route::post('levels/{level}/subjects/bulk',   [\App\Http\Controllers\CurriculumController::class, 'bulkSetLevelSubjects'])->name('level-subjects.bulk');

        // Class Arm Track Assignment
        Route::get('arm-tracks',                  [\App\Http\Controllers\CurriculumController::class, 'armTrackAssignment'])->name('arm-tracks');
        Route::patch('arm-tracks/{arm}',          [\App\Http\Controllers\CurriculumController::class, 'setArmTrack'])->name('arm-tracks.set');

        // Student Subject Selection
        Route::get('students/{student}/subjects',      [\App\Http\Controllers\CurriculumController::class, 'studentSubjects'])->name('student-subjects');
        Route::post('students/{student}/sync',         [\App\Http\Controllers\CurriculumController::class, 'syncCompulsoryForStudent'])->name('student-subjects.sync');
        Route::post('students/{student}/elective',     [\App\Http\Controllers\CurriculumController::class, 'addStudentElective'])->name('student-subjects.add');
        Route::delete('students/{student}/elective',   [\App\Http\Controllers\CurriculumController::class, 'removeStudentElective'])->name('student-subjects.remove');

        // Teacher Subject Allocation per Class Arm
        Route::get('arms/{arm}/teachers',         [\App\Http\Controllers\CurriculumController::class, 'armTeacherSubjects'])->name('arm-teachers');
        Route::post('arms/{arm}/teachers',        [\App\Http\Controllers\CurriculumController::class, 'setArmTeacher'])->name('arm-teachers.set');
        Route::delete('arms/{arm}/teachers',      [\App\Http\Controllers\CurriculumController::class, 'removeArmTeacher'])->name('arm-teachers.remove');

        // Migration utility
        Route::post('backfill',                   [\App\Http\Controllers\CurriculumController::class, 'backfillFromClassArmSubjects'])->name('backfill');
    });


    // â”€â”€ Portal Account Management (Admin only) â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('portal-accounts')->name('portal-accounts.')->group(function () {
        Route::get('/',                    [\App\Http\Controllers\PortalAccountController::class, 'index'])->name('index');
        Route::post('students/{student}',  [\App\Http\Controllers\PortalAccountController::class, 'createStudentAccount'])->name('students.create');
        Route::post('guardians/{guardian}',[\App\Http\Controllers\PortalAccountController::class, 'createGuardianAccount'])->name('guardians.create');
        Route::post('reset/{user}',        [\App\Http\Controllers\PortalAccountController::class, 'resetPassword'])->name('reset');
        Route::patch('toggle/{user}',      [\App\Http\Controllers\PortalAccountController::class, 'toggleAccess'])->name('toggle');
        Route::post('bulk-students',       [\App\Http\Controllers\PortalAccountController::class, 'bulkCreateStudents'])->name('bulk-students');
    });

    // â”€â”€ User Profile (ALL authenticated users) â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('profile')->name('profile.')->group(function () {
        Route::get('/',           [\App\Http\Controllers\ProfileController::class, 'edit'])->name('edit');
        Route::post('/',          [\App\Http\Controllers\ProfileController::class, 'update'])->name('update');
        Route::post('password',   [\App\Http\Controllers\ProfileController::class, 'updatePassword'])->name('password');
        Route::post('photo',      [\App\Http\Controllers\ProfileController::class, 'updatePhoto'])->name('photo');
        Route::post('bank-details', [\App\Http\Controllers\ProfileController::class, 'updateBankDetails'])->name('bank-details');
        Route::post('email',      [\App\Http\Controllers\ProfileController::class, 'updateEmail'])->name('email');
    });

}); // End auth+tenant

// â”€â”€ 2FA Challenge & Setup (auth required, but before 2fa gate) â”€â”€â”€â”€â”€â”€â”€â”€â”€
Route::middleware('auth')->group(function () {
    Route::get('two-factor/setup',    [\App\Http\Controllers\Auth\TwoFactorController::class, 'setup'])->name('2fa.setup');
    Route::post('two-factor/confirm', [\App\Http\Controllers\Auth\TwoFactorController::class, 'confirm'])->name('2fa.confirm');
    Route::post('two-factor/disable', [\App\Http\Controllers\Auth\TwoFactorController::class, 'disable'])->name('2fa.disable');
    Route::get('two-factor/challenge',  [\App\Http\Controllers\Auth\TwoFactorController::class, 'challenge'])->name('2fa.challenge');
    Route::post('two-factor/challenge', [\App\Http\Controllers\Auth\TwoFactorController::class, 'verify'])->name('2fa.verify');
});

// â”€â”€ Super Admin Routes â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
// Tenant subscription checkout remains available to the owning school admin.
// Keep it outside the Super Admin boundary while retaining authentication and
// controller-level invoice ownership checks.
Route::middleware(['auth', 'active.account'])->prefix('super')->name('super.')->group(function () {
    Route::get('billing/{invoice}/pay',      [SuperAdminController::class, 'tenantPayInitiate'])->name('billing.pay');
    Route::post('billing/{invoice}/bank-transfer', [\App\Http\Controllers\BillingController::class, 'submitBankTransfer'])->name('billing.bank-transfer');
    Route::get('billing/pay/callback',       [SuperAdminController::class, 'tenantPayCallback'])->name('billing.pay.callback');
    Route::get('billing/pay/monnify/callback', [SuperAdminController::class, 'monnifyPayCallback'])->name('billing.pay.monnify.callback');
    Route::get('billing/{invoice}/pay/monnify', [SuperAdminController::class, 'monnifyPayInitiate'])->name('billing.pay.monnify');
    Route::post('stop-impersonating', [SuperAdminController::class, 'stopImpersonating'])->name('stop-impersonating');
});

Route::middleware(['auth', 'active.account', 'super.admin'])->prefix('super')->name('super.')->group(function () {
    Route::get('/',              [SuperAdminController::class, 'dashboard'])->name('dashboard');
    Route::get('data-migrations', [\App\Http\Controllers\DataMigrationController::class, 'index'])->name('migrations.index');
    Route::get('curriculum-sources', [\App\Http\Controllers\CurriculumSourceController::class, 'index'])->name('curriculum-sources.index');
    Route::get('curriculum-sources/import', [\App\Http\Controllers\CurriculumSourceController::class, 'create'])->name('curriculum-sources.create');
    Route::get('curriculum-sources/topics', [\App\Http\Controllers\CurriculumSourceController::class, 'topics'])->name('curriculum-sources.topics.index');
    Route::post('curriculum-sources/uploads', [\App\Http\Controllers\CurriculumSourceController::class, 'initiateUpload'])->name('curriculum-sources.uploads.initiate');
    Route::get('curriculum-sources/uploads/{upload}', [\App\Http\Controllers\CurriculumSourceController::class, 'uploadStatus'])->whereUuid('upload')->name('curriculum-sources.uploads.status');
    Route::post('curriculum-sources/uploads/{upload}/chunks', [\App\Http\Controllers\CurriculumSourceController::class, 'uploadChunk'])->whereUuid('upload')->name('curriculum-sources.uploads.chunk');
    Route::post('curriculum-sources/uploads/{upload}/complete', [\App\Http\Controllers\CurriculumSourceController::class, 'completeUpload'])->whereUuid('upload')->name('curriculum-sources.uploads.complete');
    Route::delete('curriculum-sources/uploads/{upload}', [\App\Http\Controllers\CurriculumSourceController::class, 'cancelUpload'])->whereUuid('upload')->name('curriculum-sources.uploads.cancel');
    Route::post('curriculum-sources', [\App\Http\Controllers\CurriculumSourceController::class, 'store'])->name('curriculum-sources.store');
    Route::post('curriculum-sources/bulk', [\App\Http\Controllers\CurriculumSourceController::class, 'bulk'])->name('curriculum-sources.bulk');
    Route::post('curriculum-sources/bulk-all', [\App\Http\Controllers\CurriculumSourceController::class, 'bulkAll'])->name('curriculum-sources.bulk-all');
    Route::post('curriculum-sources/{curriculumSource}/activate', [\App\Http\Controllers\CurriculumSourceController::class, 'activate'])->name('curriculum-sources.activate');
    Route::post('curriculum-sources/{curriculumSource}/deactivate', [\App\Http\Controllers\CurriculumSourceController::class, 'deactivate'])->name('curriculum-sources.deactivate');
    Route::post('curriculum-sources/{curriculumSource}/reindex', [\App\Http\Controllers\CurriculumSourceController::class, 'reindex'])->name('curriculum-sources.reindex');
    Route::delete('curriculum-sources/{curriculumSource}', [\App\Http\Controllers\CurriculumSourceController::class, 'destroy'])->name('curriculum-sources.destroy');
    Route::post('curriculum-sources/topics', [\App\Http\Controllers\CurriculumSourceController::class, 'topic'])->name('curriculum-sources.topics.store');
    Route::post('data-migrations', [\App\Http\Controllers\DataMigrationController::class, 'store'])->name('migrations.store');
    Route::get('data-migrations/{migration}', [\App\Http\Controllers\DataMigrationController::class, 'show'])->name('migrations.show');
    Route::post('data-migration-requests/{migrationRequest}/approve', [\App\Http\Controllers\DataMigrationController::class, 'platformApprove'])->name('migrations.approve');
    Route::post('data-migration-requests/{migrationRequest}/reject', [\App\Http\Controllers\DataMigrationController::class, 'reject'])->name('migrations.reject');
    Route::post('data-migrations/{migration}/ingest', [\App\Http\Controllers\DataMigrationController::class, 'ingest'])->name('migrations.ingest');
    Route::get('tenants',        [SuperAdminController::class, 'tenants'])->name('tenants');
    Route::get('tenants/create', [SuperAdminController::class, 'createTenant'])->name('tenants.create');
    Route::post('tenants',       [SuperAdminController::class, 'storeTenant'])->name('tenants.store');
    Route::get('tenants/{tenant}/edit', [SuperAdminController::class, 'editTenant'])->name('tenant.edit');
    Route::patch('tenants/{tenant}',    [SuperAdminController::class, 'updateTenant'])->name('tenant.update');
    Route::get('tenants/{tenant}',      [SuperAdminController::class, 'showTenant'])->name('tenant.show');
    Route::post('tenants/{tenant}/admins/{admin}/reset-password', [SuperAdminController::class, 'resetTenantAdminPassword'])
        ->middleware('throttle:5,10')
        ->name('tenant.admin.reset-password');
    Route::patch('tenants/{tenant}/toggle',  [SuperAdminController::class, 'toggleTenant'])->name('tenant.toggle');
    Route::post('tenants/{tenant}/extend',   [SuperAdminController::class, 'extendTenant'])->name('tenant.extend');
    Route::delete('tenants/{tenant}',        [SuperAdminController::class, 'destroyTenant'])->name('tenant.destroy');
    Route::post('impersonate/{tenant}',      [SuperAdminController::class, 'impersonate'])->name('impersonate');
    Route::get('plans',          [SuperAdminController::class, 'plans'])->name('plans');
    Route::post('plans', [SuperAdminController::class, 'savePricing'])->name('plans.save');
    Route::get('payments',       [SuperAdminController::class, 'payments'])->name('payments');
    Route::get('settings',               [SuperAdminController::class, 'settings'])->name('settings');
    Route::post('settings',              [SuperAdminController::class, 'saveSettings'])->name('settings.save');
    Route::post('password', [\App\Http\Controllers\ProfileController::class, 'updatePassword'])->name('password.update');
    Route::get('payment-gateways',       [SuperAdminController::class, 'paymentGateways'])->name('payment-gateways');
    Route::post('payment-gateways',      [SuperAdminController::class, 'savePaymentGateways'])->name('payment-gateways.save');
    Route::get('analytics',      [SuperAdminController::class, 'analytics'])->name('analytics');
    Route::get('website-analytics', [\App\Http\Controllers\WebsiteAnalyticsController::class, 'index'])->name('website-analytics');
    Route::post('send-renewals', [SuperAdminController::class, 'sendRenewalReminders'])->name('send-renewals');

    // â”€â”€ Tenant Self-Service Subscription Payment â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    // â”€â”€ Billing & Invoicing â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::get('billing',                  [SuperAdminController::class, 'billingInvoices'])->name('billing');
    Route::post('billing/generate',        [SuperAdminController::class, 'generateInvoice'])->name('billing.generate');
    Route::post('billing/{invoice}/paid',  [SuperAdminController::class, 'markInvoicePaid'])->name('billing.paid');
    Route::get('billing/{invoice}/pdf',    [SuperAdminController::class, 'invoicePdf'])->name('billing.pdf');

    // â”€â”€ School Groups / Chains â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::prefix('groups')->name('groups.')->group(function () {
        Route::get('/',                   [\App\Http\Controllers\SchoolGroupController::class, 'index'])->name('index');
        Route::post('/',                  [\App\Http\Controllers\SchoolGroupController::class, 'store'])->name('store');
        Route::get('{group}',             [\App\Http\Controllers\SchoolGroupController::class, 'show'])->name('show');
        Route::post('{group}/members',    [\App\Http\Controllers\SchoolGroupController::class, 'addMember'])->name('members.add');
        Route::delete('{group}/members/{tenant}', [\App\Http\Controllers\SchoolGroupController::class, 'removeMember'])->name('members.remove');
        Route::post('{group}/members/{tenant}/lead', [\App\Http\Controllers\SchoolGroupController::class, 'setLead'])->name('members.set-lead');
        Route::get('{group}/report',      [\App\Http\Controllers\SchoolGroupController::class, 'report'])->name('report');
        Route::delete('{group}',          [\App\Http\Controllers\SchoolGroupController::class, 'destroy'])->name('destroy');
    });

    Route::prefix('agents')->name('agents.')->group(function () {
        Route::get('/',                              [\App\Http\Controllers\AgentController::class, 'index'])->name('index');
        Route::post('/',                             [\App\Http\Controllers\AgentController::class, 'store'])->name('store');
        Route::get('settings',                       [\App\Http\Controllers\AgentController::class, 'settings'])->name('settings');
        Route::post('settings',                      [\App\Http\Controllers\AgentController::class, 'saveSettings'])->name('settings.save');
        Route::match(['post', 'delete'], 'chat-push/device', [\App\Http\Controllers\AgentChatPushController::class, 'admin'])
            ->middleware('throttle:30,1')->name('chat.device');
        Route::get('chat/unread', [\App\Http\Controllers\AgentChatController::class, 'adminUnread'])
            ->name('chat.unread');
        Route::get('chat/{channel}/files/{message}/{agent?}', [\App\Http\Controllers\AgentChatController::class, 'adminDownload'])
            ->whereIn('channel', ['group', 'private'])->whereNumber('message')->whereNumber('agent')->name('chat.download');
        Route::get('chat/{channel}/{agent?}', [\App\Http\Controllers\AgentChatController::class, 'adminShow'])
            ->whereIn('channel', ['group', 'private'])->whereNumber('agent')->name('chat.show');
        Route::post('chat/{channel}/{agent?}', [\App\Http\Controllers\AgentChatController::class, 'adminSend'])
            ->whereIn('channel', ['group', 'private'])->whereNumber('agent')->middleware('throttle:30,1')->name('chat.send');
        Route::post('chat/{channel}/receipts/{agent?}', [\App\Http\Controllers\AgentChatController::class, 'adminReceipts'])
            ->whereIn('channel', ['group', 'private'])->whereNumber('agent')->name('chat.receipts');
        Route::get('{agent}',                        [\App\Http\Controllers\AgentController::class, 'show'])->withTrashed()->name('show');
        Route::delete('{agent}', [\App\Http\Controllers\AgentController::class, 'destroy'])->name('destroy');
        Route::patch('{agent}/toggle',               [\App\Http\Controllers\AgentController::class, 'toggle'])->name('toggle');
        Route::patch('{agent}/password',             [\App\Http\Controllers\AgentController::class, 'updatePassword'])->name('password.update');
        Route::post('{agent}/pay',                   [\App\Http\Controllers\AgentController::class, 'recordPayment'])->withTrashed()->name('pay');
        Route::post('referrals/{referral}/approve',  [\App\Http\Controllers\AgentController::class, 'approveCommission'])->name('referrals.approve');
        Route::post('messages',                      [\App\Http\Controllers\AgentController::class, 'sendMessage'])->name('messages.send');
        Route::post('{agent}/activate',              [\App\Http\Controllers\AgentController::class, 'activate'])->name('activate');
    });

    Route::get('tenants/{tenant}/white-label',    [\App\Http\Controllers\WhiteLabelController::class, 'settings'])->name('white-label');
    Route::post('tenants/{tenant}/white-label',   [\App\Http\Controllers\WhiteLabelController::class, 'save'])->name('white-label.save');
    Route::post('tenants/{tenant}/verify-domain', [\App\Http\Controllers\WhiteLabelController::class, 'verifyDomain'])->name('verify-domain');

    // â”€â”€ Support Inbox â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::get('support',                [SuperAdminController::class, 'supportInbox'])->name('support');
    Route::post('support/{ticket}/reply',[SuperAdminController::class, 'replyTicket'])->name('support.reply');
    Route::post('support/{ticket}/close',[SuperAdminController::class, 'closeTicket'])->name('support.close');

    // â”€â”€ Broadcasts â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    Route::get('broadcasts',             [SuperAdminController::class, 'broadcasts'])->name('broadcasts');
    Route::post('broadcasts',            [\App\Http\Controllers\WebPlatformBroadcastController::class, 'store'])->name('broadcasts.store');
    Route::delete('broadcasts/{id}',     [SuperAdminController::class, 'deleteBroadcast'])->name('broadcasts.delete');
}); // End super admin


// â”€â”€ Legacy Parent Portal (session-based at /portal) â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
Route::prefix('portal')->name('portal.parent.')->group(function () {
    Route::get('login',    [\App\Http\Controllers\ParentPortalController::class, 'loginForm'])->name('login');
    Route::post('login',   [\App\Http\Controllers\ParentPortalController::class, 'login'])->name('login.post');
    Route::post('logout',  [\App\Http\Controllers\ParentPortalController::class, 'logout'])->name('logout');
    Route::get('/',        [\App\Http\Controllers\ParentPortalController::class, 'dashboard'])->name('dashboard');
    Route::get('results',  [\App\Http\Controllers\ParentPortalController::class, 'results'])->name('results');
    Route::get('parallel-results/{publication}/pdf', [\App\Http\Controllers\ParentPortalController::class, 'parallelResultPdf'])->name('parallel-results.pdf');
    Route::get('fees',     [\App\Http\Controllers\ParentPortalController::class, 'fees'])->name('fees');
    Route::get('messages',                        [\App\Http\Controllers\ParentPortalController::class, 'messages'])->name('messages');
    Route::post('messages/{thread}/reply',        [\App\Http\Controllers\ParentPortalController::class, 'replyToThread'])->name('messages.reply');
});


// â”€â”€ Student Portal â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
Route::middleware(['auth', 'active.account', \App\Http\Middleware\IdentifyTenant::class, 'tenant.access', \App\Http\Middleware\StudentPortalAccess::class])
     ->prefix('student')->name('student.portal.')->group(function () {
    Route::get('dashboard',   [\App\Http\Controllers\Portal\StudentPortalController::class, 'dashboard'])->name('dashboard');
    Route::get('results',     [\App\Http\Controllers\Portal\StudentPortalController::class, 'results'])->name('results');
    Route::get('parallel-results/{publication}/pdf', [\App\Http\Controllers\Portal\StudentPortalController::class, 'parallelResultPdf'])->name('parallel-results.pdf');
    Route::get('timetable',   [\App\Http\Controllers\Portal\StudentPortalController::class, 'timetable'])->name('timetable');
    Route::get('attendance',  [\App\Http\Controllers\Portal\StudentPortalController::class, 'attendance'])->name('attendance');
    Route::get('exams',       [\App\Http\Controllers\Portal\StudentPortalController::class, 'exams'])->name('exams');
    Route::get('subjects',    [\App\Http\Controllers\Portal\StudentPortalController::class, 'subjects'])->name('subjects');
    Route::get('report-card/pdf', [\App\Http\Controllers\ReportCardController::class, 'studentPdf'])->name('report-card.pdf');
});

// â”€â”€ Parent Portal â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
Route::middleware(['auth', 'active.account', \App\Http\Middleware\IdentifyTenant::class, \App\Http\Middleware\EnsureTenantHasApplicationAccess::class, \App\Http\Middleware\ParentPortalAccess::class])
     ->prefix('parent')->name('parent.')->group(function () {
    Route::get('dashboard',             [\App\Http\Controllers\Portal\ParentPortalController::class, 'dashboard'])->name('dashboard');
    Route::get('results',               [\App\Http\Controllers\Portal\ParentPortalController::class, 'results'])->name('results');
    Route::get('parallel-results/{publication}/pdf', [\App\Http\Controllers\Portal\ParentPortalController::class, 'parallelResultPdf'])->name('parallel-results.pdf');
    Route::get('results/pdf',           [\App\Http\Controllers\Portal\ParentPortalController::class, 'reportCardPdf'])->name('results.pdf');
    Route::get('fees',                  [\App\Http\Controllers\Portal\ParentPortalController::class, 'fees'])->name('fees');
    Route::get('fees/pay/{invoice}',    [\App\Http\Controllers\Portal\ParentPortalController::class, 'payFee'])->name('fees.pay');
    Route::get('timetable',             [\App\Http\Controllers\Portal\ParentPortalController::class, 'timetable'])->name('timetable');
    Route::get('attendance',            [\App\Http\Controllers\Portal\ParentPortalController::class, 'attendance'])->name('attendance');
    Route::get('notifications',         [\App\Http\Controllers\Portal\ParentPortalController::class, 'notifications'])->name('notifications');
    Route::get('calendar',              [\App\Http\Controllers\Portal\ParentPortalController::class, 'calendar'])->name('calendar');
});

// â”€â”€ Staff Self-Service Portal â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
Route::middleware(['auth', 'active.account', \App\Http\Middleware\IdentifyTenant::class, \App\Http\Middleware\EnsureTenantHasApplicationAccess::class, \App\Http\Middleware\StaffOnly::class])
     ->prefix('my')->name('staff.portal.')->group(function () {
    Route::get('dashboard',                      [\App\Http\Controllers\Portal\StaffPortalController::class, 'dashboard'])->name('dashboard');
    Route::get('payroll',                        [\App\Http\Controllers\Portal\StaffPortalController::class, 'payroll'])->name('payroll');
    Route::get('payroll/{period}/print',         [\App\Http\Controllers\Portal\StaffPortalController::class, 'payslipPrint'])->name('payslip.print');
    Route::get('messages',                       [\App\Http\Controllers\Portal\StaffPortalController::class, 'messages'])->middleware(\App\Http\Middleware\CheckModuleAccess::class)->name('messages');
    Route::get('messages/{thread}',              [\App\Http\Controllers\Portal\StaffPortalController::class, 'messageThread'])->middleware(\App\Http\Middleware\CheckModuleAccess::class)->name('messages.thread');
    Route::post('messages/{thread}/reply',       [\App\Http\Controllers\Portal\StaffPortalController::class, 'messageReply'])->middleware(\App\Http\Middleware\CheckModuleAccess::class)->name('messages.reply');
});

// â”€â”€ Agent Portal â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
Route::prefix('agent/portal')->name('agent.portal.')->group(function () {
    Route::get('forgot-password', [\App\Http\Controllers\AgentPasswordController::class, 'requestLink'])->name('password.request');
    Route::post('forgot-password', [\App\Http\Controllers\AgentPasswordController::class, 'emailLink'])->middleware('throttle:6,1')->name('password.email');
    Route::get('reset-password/{token}', [\App\Http\Controllers\AgentPasswordController::class, 'showReset'])->name('password.reset');
    Route::post('reset-password', [\App\Http\Controllers\AgentPasswordController::class, 'reset'])->middleware('throttle:10,1')->name('password.reset.submit');
    Route::get('login',    [\App\Http\Controllers\AgentPortalController::class, 'loginForm'])->name('login');
    Route::post('login',   [\App\Http\Controllers\AgentPortalController::class, 'login'])->middleware('throttle:10,1')->name('login.post');
    Route::post('logout',  [\App\Http\Controllers\AgentPortalController::class, 'logout'])->name('logout');
    Route::get('dashboard',[\App\Http\Controllers\AgentPortalController::class, 'dashboard'])->name('dashboard');
    Route::get('schools',  [\App\Http\Controllers\AgentPortalController::class, 'schools'])->name('schools');
    Route::get('earnings', [\App\Http\Controllers\AgentPortalController::class, 'earnings'])->name('earnings');
    Route::match(['post', 'delete'], 'chat-push/device', [\App\Http\Controllers\AgentChatPushController::class, 'agent'])
        ->middleware('throttle:30,1')->name('chat.device');
    Route::get('chat/{channel}/files/{message}', [\App\Http\Controllers\AgentChatController::class, 'agentDownload'])
        ->whereIn('channel', ['group', 'private'])->whereNumber('message')->name('chat.download');
    Route::get('chat/{channel}', [\App\Http\Controllers\AgentChatController::class, 'agentShow'])
        ->whereIn('channel', ['group', 'private'])->name('chat.show');
    Route::post('chat/{channel}', [\App\Http\Controllers\AgentChatController::class, 'agentSend'])
        ->whereIn('channel', ['group', 'private'])->middleware('throttle:30,1')->name('chat.send');
    Route::post('chat/{channel}/receipts', [\App\Http\Controllers\AgentChatController::class, 'agentReceipts'])
        ->whereIn('channel', ['group', 'private'])->name('chat.receipts');
    Route::get('messages', [\App\Http\Controllers\AgentPortalController::class, 'messages'])->name('messages');
    Route::get('profile',  [\App\Http\Controllers\AgentPortalController::class, 'profile'])->name('profile');
    Route::post('profile', [\App\Http\Controllers\AgentPortalController::class, 'updateProfile'])->name('profile.update');
    Route::post('password',[\App\Http\Controllers\AgentPortalController::class, 'updatePassword'])->name('password');
});

Route::get('agent/login', fn () => redirect()->route('agent.portal.login'))->name('agent.login');

// â”€â”€ Agent Registration (public onboarding) â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
Route::get('agent/register',  [\App\Http\Controllers\AgentPortalController::class, 'registerForm'])
    ->middleware(\App\Http\Middleware\RecordMarketingAnalytics::class)->name('agent.register');
Route::post('agent/register', [\App\Http\Controllers\AgentPortalController::class, 'register'])->name('agent.register.post');

// â”€â”€ CBT Exam Routes (accessible to students AND staff) â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
Route::middleware(['auth', 'active.account', \App\Http\Middleware\IdentifyTenant::class, 'tenant.access'])->group(function () {
    Route::get('cbt/exams/{exam}/start',          [\App\Http\Controllers\CbtController::class, 'startExam'])->name('cbt.exams.start');
    Route::post('cbt/exams/{exam}/begin',         [\App\Http\Controllers\CbtController::class, 'beginExam'])->name('cbt.exams.begin');
    Route::post('cbt/session/{session}/submit',   [\App\Http\Controllers\CbtController::class, 'submitExam'])->name('cbt.session.submit');
    Route::post('cbt/session/{session}/autosave', [\App\Http\Controllers\CbtAttemptController::class, 'autosave'])->name('cbt.session.autosave');
    Route::post('cbt/session/{session}/integrity',[\App\Http\Controllers\CbtAttemptController::class, 'integrity'])->name('cbt.session.integrity');
});

// â”€â”€ Public Admissions Portal stubs (subdomain handles the real routes) â”€â”€â”€â”€
Route::name('portal.')->group(function () {
    $apply = fn (string $slug, string $path = '') =>
        config('tenancy.scheme') . '://' . $slug . '.' . config('tenancy.base_domain') . '/apply' . ($path ? '/' . ltrim($path, '/') : '');

    Route::get('_apply_stub/{slug}',              fn (string $slug) => redirect()->away($apply($slug)))->name('landing');
    Route::get('_apply_stub/{slug}/form',         fn (string $slug) => redirect()->away($apply($slug, 'form')))->name('form');
    Route::get('_apply_stub/{slug}/success/{app}',fn (string $slug, string $app) => redirect()->away($apply($slug, 'success/' . $app)))->name('success');
    Route::get('_apply_stub/{slug}/status',       fn (string $slug) => redirect()->away($apply($slug, 'status')))->name('status.form');
    Route::post('_apply_stub/{slug}/submit',      fn () => abort(404))->name('submit');
    Route::post('_apply_stub/{slug}/status',      fn () => abort(404))->name('status');
});

// ── Public Careers Portal stubs (subdomain handles the real routes) ────────
Route::name('careers.')->group(function () {
    $careers = fn (string $slug, string $path = '') =>
        config('tenancy.scheme') . '://' . $slug . '.' . config('tenancy.base_domain') . '/careers' . ($path ? '/' . ltrim($path, '/') : '');

    Route::get('_careers_stub/{slug}',                fn (string $slug) => redirect()->away($careers($slug)))->name('landing');
    Route::get('_careers_stub/{slug}/track/{token}',  fn (string $slug, string $token) => redirect()->away($careers($slug, 'track/' . $token)))->name('track');
    Route::post('_careers_stub/{slug}/track/{token}/reply', fn () => abort(404))->name('track.reply');
    Route::get('_careers_stub/{slug}/{posting}',      fn (string $slug, $posting) => redirect()->away($careers($slug, (string) $posting)))->name('show');
    Route::post('_careers_stub/{slug}/{posting}/apply', fn () => abort(404))->name('apply');
});

// â”€â”€ Webhooks â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
// Admission fee payment callback (public â€” no auth)
Route::get('admissions/fee-callback', [\App\Http\Controllers\PublicAdmissionController::class, 'feeCallback'])->name('portal.fee.callback');

Route::post('webhooks/paystack',
    [\App\Http\Controllers\PaymentGatewayController::class, 'paystackWebhook'])
    ->name('webhooks.paystack')->withoutMiddleware(['web']);


require __DIR__.'/school-push.php';
