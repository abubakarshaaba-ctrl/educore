<?php

use App\Http\Controllers\Api\AcademicRepositoryController as ApiAcademicRepositoryController;
use App\Http\Controllers\Api\AccountantController;
use App\Http\Controllers\Api\AdminController;
use App\Http\Controllers\Api\AdminStaffAttendanceController;
use App\Http\Controllers\Api\AdmissionOfficerController;
use App\Http\Controllers\Api\AttendanceController;
use App\Http\Controllers\Api\AuthController;
use App\Http\Controllers\Api\ExamDutyController;
use App\Http\Controllers\Api\HealthOfficerController;
use App\Http\Controllers\Api\MessageController;
use App\Http\Controllers\Api\MobileBootstrapController;
use App\Http\Controllers\Api\MobileClassController;
use App\Http\Controllers\Api\MobileCommunicationController;
use App\Http\Controllers\Api\MobileAcademicKnowledgeController;
use App\Http\Controllers\Api\MobileAdvancedAdministrationController;
use App\Http\Controllers\Api\MobileDashboardController;
use App\Http\Controllers\Api\MobileLessonPlannerController;
use App\Http\Controllers\Api\MobileOperationsController;
use App\Http\Controllers\Api\MobilePaymentController;
use App\Http\Controllers\Api\MobileParallelCurriculumLifecycleController;
use App\Http\Controllers\Api\MobileParallelCurriculumResultController;
use App\Http\Controllers\Api\MobileParallelCurriculumSkillController;
use App\Http\Controllers\Api\MobileReleaseController;
use App\Http\Controllers\Api\MobilePortalController;
use App\Http\Controllers\Api\MobileScheduleController;
use App\Http\Controllers\Api\MobileTransfersController;
use App\Http\Controllers\Api\ParentController;
use App\Http\Controllers\Api\ParallelCurriculumScoreController;
use App\Http\Controllers\Api\PlatformBroadcastController;
use App\Http\Controllers\Api\PlatformController;
use App\Http\Controllers\Api\ProfileController;
use App\Http\Controllers\Api\PushController;
use App\Http\Controllers\Api\ReportsController;
use App\Http\Controllers\Api\ScoreController;
use App\Http\Controllers\Api\SkillsController;
use App\Http\Controllers\Api\StaffAttendanceApiController;
use App\Http\Controllers\Api\StaffCardController;
use App\Http\Controllers\Api\StudentController;
use App\Http\Controllers\Api\TeacherController;
use App\Http\Controllers\Api\TimetableController;
use App\Http\Controllers\Api\TransportOfficerController;
use App\Http\Controllers\StaffAttendanceController;
use App\Http\Middleware\AuthenticateApiToken;
use Illuminate\Support\Facades\Route;

Route::post('lan/sync', [\App\Http\Controllers\CbtLanController::class, 'apiSync'])
    ->middleware('throttle:30,1');

/*
|--------------------------------------------------------------------------
| Mobile API (v1) — EduCoreNG Staff App
|--------------------------------------------------------------------------
| Bearer-token auth via AuthenticateApiToken (see ApiToken model).
| All data access is tenant-scoped through the authenticated user.
*/

Route::prefix('v1')->group(function () {
    // Narrow, purpose-specific native device capabilities; no portal session or read permission.
    Route::post('agent-chat/native-delivered', [\App\Http\Controllers\Api\NativeChatPushController::class, 'acknowledge'])
        ->middleware('throttle:120,1');
    Route::post('agent-chat/native-rotate', [\App\Http\Controllers\Api\NativeChatPushController::class, 'rotate'])
        ->middleware('throttle:30,1');
    Route::post('auth/login', [AuthController::class, 'login'])
        ->middleware('throttle:10,1');
    Route::post('auth/forgot-password', [AuthController::class, 'forgotPassword'])
        ->middleware('throttle:5,1');


    // Public Android release metadata + protected Codemagic release webhook.
    // The webhook authenticates with its own bearer token inside the controller.
    Route::get('mobile-release/latest', [MobileReleaseController::class, 'latest'])
        ->middleware('throttle:60,1');
    Route::post('mobile-release/notify', MobileReleaseController::class)
        ->middleware('throttle:30,1');

    Route::middleware(AuthenticateApiToken::class)->group(function () {
        Route::post('auth/logout', [AuthController::class, 'logout']);

        Route::get('bootstrap', MobileBootstrapController::class);
        Route::get('dashboard', MobileDashboardController::class);
        Route::get('schedule', MobileScheduleController::class);
        Route::get('portal-attendance', \App\Http\Controllers\Api\MobilePortalAttendanceController::class);
        Route::get('operations/{module}', [MobileOperationsController::class, 'show'])
            ->where('module', '[A-Za-z0-9.-]+');
        Route::prefix('academic-repository')->group(function () {
            // Knowledge routes belong in the canonical API route file so they
            // survive partial/manual deployments and Laravel route caching.
            Route::prefix('knowledge')->group(function () {
                Route::get('/', [MobileAcademicKnowledgeController::class, 'index']);
                Route::get('{topic}', [MobileAcademicKnowledgeController::class, 'show'])->whereNumber('topic');
                Route::get('{topic}/generate/{type}', [MobileAcademicKnowledgeController::class, 'generate'])
                    ->whereNumber('topic')
                    ->where('type', 'lesson-plan|student-note');
                Route::post('{topic}/save-lesson-plan', [MobileAcademicKnowledgeController::class, 'saveLessonPlan'])->whereNumber('topic');
                Route::post('{topic}/save-student-note', [MobileAcademicKnowledgeController::class, 'saveStudentNote'])->whereNumber('topic');
            });

            Route::get('classes', [ApiAcademicRepositoryController::class, 'classes']);
            Route::get('resources', [ApiAcademicRepositoryController::class, 'resources']);
            Route::get('resources/{source}', [ApiAcademicRepositoryController::class, 'show'])->whereNumber('source');
            Route::get('resources/{source}/content', [ApiAcademicRepositoryController::class, 'content'])->whereNumber('source');
            Route::get('resources/{source}/download', [ApiAcademicRepositoryController::class, 'download'])->whereNumber('source');
        });
        Route::prefix('lesson-plans')->group(function () {
            Route::get('options', [MobileLessonPlannerController::class, 'options']);
            Route::get('/', [MobileLessonPlannerController::class, 'index']);
            Route::post('/', [MobileLessonPlannerController::class, 'store']);
            Route::get('{lessonPlan}', [MobileLessonPlannerController::class, 'show']);
            Route::patch('{lessonPlan}', [MobileLessonPlannerController::class, 'update']);
            Route::post('{lessonPlan}/generate', [MobileLessonPlannerController::class, 'generate']);
            Route::post('{lessonPlan}/generate-note', [MobileLessonPlannerController::class, 'generateNote']);
            Route::patch('{lessonPlan}/note', [MobileLessonPlannerController::class, 'updateNote']);
            Route::post('{lessonPlan}/publish', [MobileLessonPlannerController::class, 'publish']);
            Route::get('{lessonPlan}/pdf', [MobileLessonPlannerController::class, 'pdf']);
            Route::get('{lessonPlan}/note/pdf', [MobileLessonPlannerController::class, 'notePdf']);
        });
        Route::get('me', [TeacherController::class, 'me']);
        Route::get('profile', [ProfileController::class, 'show']);
        Route::patch('profile', [ProfileController::class, 'update']);
        Route::put('profile/password', [ProfileController::class, 'updatePassword'])
            ->middleware('throttle:8,1');
        Route::post('profile/passport', [ProfileController::class, 'uploadPassport'])
            ->middleware('throttle:12,1');
        Route::get('profile/passport-file', [ProfileController::class, 'passportFile']);
        Route::get('portal/modules', [MobilePortalController::class, 'modules']);
        Route::post('portal/session', [MobilePortalController::class, 'createSession']);
        Route::get('classes', [MobileClassController::class, 'index']);
        Route::get('classes/{classArm}', [MobileClassController::class, 'show']);
        Route::get('classes/{classArm}/students', [MobileClassController::class, 'students']);
        Route::get('classes/{classArm}/students/{student}', [MobileClassController::class, 'student']);
        Route::get('announcements', [TeacherController::class, 'announcements']);
        Route::get('notifications', [MobileCommunicationController::class, 'notifications']);
        Route::post('notifications/read-all', [MobileCommunicationController::class, 'readAll']);
        Route::post('notifications/{announcement}/read', [MobileCommunicationController::class, 'read']);
        Route::get('calendar/events', [MobileCommunicationController::class, 'events']);

        Route::get('classes/{classArm}/attendance', [AttendanceController::class, 'index']);
        Route::post('classes/{classArm}/attendance', [AttendanceController::class, 'store']);

        Route::get('staff-attendance', [StaffAttendanceApiController::class, 'me']);
        Route::post('staff-attendance/clock-in', [StaffAttendanceApiController::class, 'clockIn']);
        Route::post('staff-attendance/clock-out', [StaffAttendanceController::class, 'clockOut']);
        Route::get('staff-attendance/colleagues', [StaffAttendanceController::class, 'staffSearch']);
        Route::post('staff-attendance/proxy-clock-in', [StaffAttendanceApiController::class, 'proxyClockIn']);

        Route::get('scores/teaching', [ScoreController::class, 'teaching']);
        Route::get('scores/sheet', [ScoreController::class, 'sheet']);
        Route::post('scores/save', [ScoreController::class, 'save']);
        Route::get('scores/cumulative-broadsheet', [ScoreController::class, 'cumulativeBroadsheet']);
        Route::get('scores/cumulative-broadsheet/pdf', [ScoreController::class, 'cumulativeBroadsheetPdf']);

        Route::get('parallel-scores/teaching', [ParallelCurriculumScoreController::class, 'teaching']);
        Route::get('parallel-scores/sheet', [ParallelCurriculumScoreController::class, 'sheet']);
        Route::post('parallel-scores/save', [ParallelCurriculumScoreController::class, 'save']);

        Route::prefix('parallel-curriculum/operations')->group(function () {
            Route::get('/', [\App\Http\Controllers\Api\MobileParallelCurriculumOperationsController::class, 'index']);
            Route::post('periods', [\App\Http\Controllers\Api\MobileParallelCurriculumOperationsController::class, 'storePeriod']);
            Route::post('working-days', [\App\Http\Controllers\Api\MobileParallelCurriculumOperationsController::class, 'saveWorkingDays']);
            Route::post('staff-attendance/clock-in', [\App\Http\Controllers\Api\MobileParallelCurriculumOperationsController::class, 'clockInStaff']);
            Route::post('staff-attendance/clock-out', [\App\Http\Controllers\Api\MobileParallelCurriculumOperationsController::class, 'clockOutStaff']);
            Route::delete('periods/{period}', [\App\Http\Controllers\Api\MobileParallelCurriculumOperationsController::class, 'destroyPeriod']);
            Route::post('attendance', [\App\Http\Controllers\Api\MobileParallelCurriculumOperationsController::class, 'saveAttendance']);
            Route::get('attendance/export', [\App\Http\Controllers\Api\MobileParallelCurriculumOperationsController::class, 'exportAttendance']);
        });

        Route::prefix('parallel-curriculum/skills')->group(function () {
            Route::get('/', [MobileParallelCurriculumSkillController::class, 'index']);
            Route::put('/', [MobileParallelCurriculumSkillController::class, 'save']);
        });

        Route::prefix('parallel-curriculum/results')->group(function () {
            Route::get('/', [MobileParallelCurriculumResultController::class, 'index']);
            Route::get('export', [MobileParallelCurriculumResultController::class, 'export']);
            Route::get('broadsheet', [MobileParallelCurriculumResultController::class, 'broadsheet']);
            Route::get('broadsheet/pdf', [MobileParallelCurriculumResultController::class, 'broadsheetPdf']);
            Route::get('classes/{class}/students/{student}', [MobileParallelCurriculumResultController::class, 'student']);
            Route::get('classes/{class}/students/{student}/pdf', [MobileParallelCurriculumResultController::class, 'studentPdf']);
            Route::get('classes/{class}/students/{student}/cumulative', [MobileParallelCurriculumResultController::class, 'cumulativeStudent']);
            Route::get('classes/{class}/students/{student}/cumulative/pdf', [MobileParallelCurriculumResultController::class, 'cumulativeStudentPdf']);
            Route::post('publish', [MobileParallelCurriculumResultController::class, 'publish']);
            Route::post('unpublish', [MobileParallelCurriculumResultController::class, 'unpublish']);
        });

        Route::prefix('parallel-curriculum/lifecycle')->group(function () {
            Route::get('/', [MobileParallelCurriculumLifecycleController::class, 'index']);
            Route::post('programmes', [MobileParallelCurriculumLifecycleController::class, 'storeProgramme']);
            Route::put('programmes/{curriculum}', [MobileParallelCurriculumLifecycleController::class, 'updateProgramme']);
            Route::post('classes', [MobileParallelCurriculumLifecycleController::class, 'storeClass']);
            Route::put('classes/{class}', [MobileParallelCurriculumLifecycleController::class, 'updateClass']);
            Route::post('subjects', [MobileParallelCurriculumLifecycleController::class, 'storeSubject']);
            Route::put('subjects/{subject}', [MobileParallelCurriculumLifecycleController::class, 'updateSubject']);
            Route::post('class-subjects', [MobileParallelCurriculumLifecycleController::class, 'storeClassSubject']);
            Route::delete('class-subjects/{assignment}', [MobileParallelCurriculumLifecycleController::class, 'destroyClassSubject']);
            Route::post('programme-grades', [MobileParallelCurriculumLifecycleController::class, 'storeProgrammeGrade']);
            Route::delete('programme-grades/{grade}', [MobileParallelCurriculumLifecycleController::class, 'destroyProgrammeGrade']);
            Route::get('students', [MobileParallelCurriculumLifecycleController::class, 'students']);
            Route::get('assignments/template', [MobileParallelCurriculumLifecycleController::class, 'downloadStudentAssignmentTemplate']);
            Route::post('assignments/import', [MobileParallelCurriculumLifecycleController::class, 'importStudentAssignments']);
            Route::post('assignments', [MobileParallelCurriculumLifecycleController::class, 'assignStudents']);
            Route::delete('assignments/{enrolment}', [MobileParallelCurriculumLifecycleController::class, 'removeStudent']);
            Route::get('promotion-preview', [MobileParallelCurriculumLifecycleController::class, 'previewPromotion']);
            Route::post('promotions/execute', [MobileParallelCurriculumLifecycleController::class, 'executePromotion']);
            Route::post('transfers', [MobileParallelCurriculumLifecycleController::class, 'transfer']);
            Route::post('arms', [MobileParallelCurriculumLifecycleController::class, 'storeArm']);
            Route::put('arms/{arm}', [MobileParallelCurriculumLifecycleController::class, 'updateArm']);
            Route::delete('arms/{arm}', [MobileParallelCurriculumLifecycleController::class, 'archiveArm']);
            Route::post('grades', [MobileParallelCurriculumLifecycleController::class, 'storeClassGrade']);
            Route::delete('grades/{grade}', [MobileParallelCurriculumLifecycleController::class, 'destroyClassGrade']);
            Route::post('arm-teachers', [MobileParallelCurriculumLifecycleController::class, 'storeArmTeacher']);
            Route::post('arm-teaching-mode', [MobileParallelCurriculumLifecycleController::class, 'storeArmTeachingMode']);
            Route::post('promotion-rules', [MobileParallelCurriculumLifecycleController::class, 'storePromotionRule']);
        });


        Route::get('skills', [SkillsController::class, 'index']);
        Route::get('skills/sheet', [SkillsController::class, 'sheet']);
        Route::put('skills/sheet', [SkillsController::class, 'save']);

        Route::get('reports', [ReportsController::class, 'index']);
        Route::post('reports/compute', [ReportsController::class, 'compute']);
        Route::post('reports/publish', [ReportsController::class, 'publish']);
        Route::post('reports/unpublish', [ReportsController::class, 'unpublish']);
        Route::get('reports/{summary}/pdf', [ReportsController::class, 'pdf']);

        Route::get('timetable/mine', [TimetableController::class, 'mine']);
        Route::get('timetable/form-class', [TimetableController::class, 'formClass']);

        Route::get('id-card', [StaffCardController::class, 'idCard']);
        Route::get('id-card/pdf', [StaffCardController::class, 'idCardPdf']);
        Route::get('id-card/photo-file', [StaffCardController::class, 'photoFile']);
        Route::get('id-card/signature-file', [StaffCardController::class, 'signatureFile']);
        Route::post('id-card/photo', [StaffCardController::class, 'uploadPhoto']);
        Route::get('payslips', [StaffCardController::class, 'payslips']);
        Route::get('payslips/{item}', [StaffCardController::class, 'payslip']);
        Route::get('payslips/{item}/pdf', [StaffCardController::class, 'payslipPdf']);

        Route::get('exam-duties', [ExamDutyController::class, 'index']);
        Route::get('staff/leave', [\App\Http\Controllers\Api\MobileStaffSelfServiceController::class, 'leave']);
        Route::post('staff/leave', [\App\Http\Controllers\Api\MobileStaffSelfServiceController::class, 'requestLeave'])->middleware('throttle:15,1');
        Route::post('staff/leave/{leave}/cancel', [\App\Http\Controllers\Api\MobileStaffSelfServiceController::class, 'cancelLeave'])->whereNumber('leave');
        Route::get('staff/tasks', [\App\Http\Controllers\Api\MobileStaffSelfServiceController::class, 'tasks'])->middleware('throttle:30,1');

        Route::post('push/register', [PushController::class, 'registerToken']);
        Route::post('push/unregister', [PushController::class, 'unregisterToken']);
        Route::post('devices/register', [PushController::class, 'registerToken']);
        Route::post('devices/unregister', [PushController::class, 'unregisterToken']);

        Route::get('messages', [MessageController::class, 'index']);
        Route::get('messages/recipients', [MessageController::class, 'recipients']);
        Route::post('messages', [MessageController::class, 'store']);
        Route::get('messages/replies/{reply}/attachment', [MessageController::class, 'attachment']);
        Route::get('messages/{thread}', [MessageController::class, 'show']);
        Route::post('messages/{thread}/reply', [MessageController::class, 'reply']);

        Route::prefix('transfers')->group(function () {
            Route::get('/', [MobileTransfersController::class, 'index']);
            Route::post('cross-school', [MobileTransfersController::class, 'requestCrossSchool']);
            Route::post('cross-school/{transfer}/approve', [MobileTransfersController::class, 'approveCrossSchool']);
            Route::post('cross-school/{transfer}/reject', [MobileTransfersController::class, 'rejectCrossSchool']);
            Route::post('intra-class', [MobileTransfersController::class, 'requestIntraClass']);
            Route::post('intra-class/{transfer}/approve', [MobileTransfersController::class, 'approveIntraClass']);
            Route::post('intra-class/{transfer}/reject', [MobileTransfersController::class, 'rejectIntraClass']);
            Route::post('intra-class/{transfer}/cancel', [MobileTransfersController::class, 'cancelIntraClass']);
            Route::post('interclass', [MobileTransfersController::class, 'requestInterclass']);
            Route::post('interclass/{transfer}/approve', [MobileTransfersController::class, 'approveInterclass']);
            Route::post('interclass/{transfer}/reject', [MobileTransfersController::class, 'rejectInterclass']);
            Route::post('interclass/{transfer}/cancel', [MobileTransfersController::class, 'cancelInterclass']);
        });

        Route::prefix('student')->group(function () {
            Route::get('dashboard', [StudentController::class, 'dashboard']);
            Route::get('timetable', [StudentController::class, 'timetable']);
            Route::get('results', [StudentController::class, 'results']);
            Route::get('attendance', [StudentController::class, 'attendance']);
        });

        Route::prefix('parent')->group(function () {
            Route::get('dashboard', [ParentController::class, 'dashboard']);
            Route::get('invoices', [ParentController::class, 'invoices']);
            Route::get('results', [ParentController::class, 'results']);
            Route::get('results/{result}/pdf', [ParentController::class, 'reportPdf'])->whereNumber('result')->middleware('throttle:10,1');
            Route::get('attendance', [ParentController::class, 'attendance']);
            Route::get('fees', [MobilePaymentController::class, 'parentFees']);
            Route::get('fees/children/{student}', [MobilePaymentController::class, 'parentFeeChild']);
            Route::get('fees/invoices/{invoice}', [MobilePaymentController::class, 'parentFeeInvoice']);
            Route::post('fees/{invoice}/checkout', [MobilePaymentController::class, 'parentFeeCheckout']);
            Route::post('fees/verify', [MobilePaymentController::class, 'verifyParentFee']);
            Route::get('fees/invoices/{invoice}/status', [MobilePaymentController::class, 'parentFeeStatus']);
            Route::get('fees/payments', [MobilePaymentController::class, 'parentPayments']);
        });

        Route::prefix('advanced-admin')->group(function () {
            Route::get('/', [MobileAdvancedAdministrationController::class, 'index']);
            Route::post('migrations', [MobileAdvancedAdministrationController::class, 'storeMigration']);
            Route::post('migrations/{migration}/ingest', [MobileAdvancedAdministrationController::class, 'ingest']);
            Route::post('migrations/{migration}/verify', [MobileAdvancedAdministrationController::class, 'verify']);
            Route::post('migrations/{migration}/blueprint', [MobileAdvancedAdministrationController::class, 'reconstructBlueprint']);
            Route::post('migration-requests/{migrationRequest}/approve', [MobileAdvancedAdministrationController::class, 'approve']);
            Route::post('migration-requests/{migrationRequest}/reject', [MobileAdvancedAdministrationController::class, 'reject']);
            Route::post('backup', [MobileAdvancedAdministrationController::class, 'backup']);
        });

        Route::prefix('admin')->group(function () {
            Route::get('dashboard', [AdminController::class, 'dashboard']);
            Route::get('students', [AdminController::class, 'students']);
            Route::get('staff', [AdminController::class, 'staff']);
            Route::get('academics', [AdminController::class, 'academics']);
            Route::get('finance', [AdminController::class, 'finance']);
            Route::patch('students/{student}', [AdminController::class, 'updateStudent']);
            Route::patch('staff/{member}', [AdminController::class, 'updateStaff']);
            Route::get('management', [AdminController::class, 'management']);
            Route::post('students', [AdminController::class, 'storeStudent']);
            Route::post('staff', [AdminController::class, 'storeStaff']);
            Route::post('classes', [AdminController::class, 'storeClass']);
            Route::patch('classes/{classArm}', [AdminController::class, 'updateClass']);
            Route::post('subjects', [AdminController::class, 'storeSubject']);
            Route::patch('subjects/{subject}', [AdminController::class, 'updateSubject']);
            Route::get('staff-attendance', [AdminStaffAttendanceController::class, 'index']);
            Route::get('staff-attendance/report', [AdminStaffAttendanceController::class, 'report']);
            Route::post('staff-attendance/manual', [AdminStaffAttendanceController::class, 'manualOverride']);
            Route::get('staff-attendance/offline', [AdminStaffAttendanceController::class, 'offlineQueue']);
            Route::post('staff-attendance/offline/{record}', [AdminStaffAttendanceController::class, 'processOffline'])->whereNumber('record');
            Route::get('staff-attendance/proxy-reviews', [AdminStaffAttendanceController::class, 'proxyReviews']);
            Route::get('staff-attendance/proxy-reviews/{record}/photo/{kind}', [AdminStaffAttendanceController::class, 'proxyPhoto'])->whereNumber('record')->whereIn('kind', ['proxy', 'profile']);
            Route::post('staff-attendance/proxy-reviews/{record}', [AdminStaffAttendanceController::class, 'decideProxy'])->whereNumber('record');
            Route::get('staff-attendance/qr', [AdminStaffAttendanceController::class, 'qr']);
            Route::post('staff-attendance/reset-qr', [AdminStaffAttendanceController::class, 'resetQr'])->middleware('throttle:5,1');
            Route::put('staff-attendance/settings', [AdminStaffAttendanceController::class, 'updateSettings']);
            Route::get('subscription', [MobilePaymentController::class, 'subscription']);
            Route::get('subscription/invoices', [MobilePaymentController::class, 'subscriptionInvoices']);
            Route::post('subscription/invoices', [MobilePaymentController::class, 'createSubscriptionInvoice']);
            Route::post('subscription/invoices/{invoice}/checkout', [MobilePaymentController::class, 'subscriptionCheckout']);
            Route::post('subscription/invoices/{invoice}/bank-transfer', [MobilePaymentController::class, 'submitSubscriptionBankTransfer']);
            Route::get('subscription/invoices/{invoice}/status', [MobilePaymentController::class, 'subscriptionInvoiceStatus']);
            Route::post('subscription/verify', [MobilePaymentController::class, 'verifySubscription']);
        });

        Route::prefix('accountant')->group(function () {
            Route::get('dashboard', [AccountantController::class, 'dashboard']);
            Route::get('payroll', [AccountantController::class, 'payroll']);
            Route::get('preparation-options', [AccountantController::class, 'preparationOptions']);
            Route::post('fees/generate', [AccountantController::class, 'generateFees']);
            Route::post('payroll/generate', [AccountantController::class, 'generatePayroll']);
        });

        Route::middleware('super.admin')->prefix('platform')->group(function () {
            Route::get('dashboard', [PlatformController::class, 'dashboard']);
            Route::get('tenants', [PlatformController::class, 'tenants']);
            Route::get('billing', [PlatformController::class, 'billing']);
            Route::get('plans', [PlatformController::class, 'plans']);
            Route::patch('tenants/{tenant}', [PlatformController::class, 'updateTenant']);
            Route::delete('tenants/{tenant}', [PlatformController::class, 'destroyTenant']);
            Route::post('tenants', [PlatformController::class, 'storeTenant']);
            Route::match(['post', 'delete'], 'agents/chat-push/device', [\App\Http\Controllers\AgentChatPushController::class, 'admin'])->middleware('throttle:30,1');
            Route::get('agents/chat/{channel}/files/{message}/{agent?}', [\App\Http\Controllers\AgentChatController::class, 'adminDownload'])->whereIn('channel', ['private', 'group'])->whereNumber('message')->whereNumber('agent');
            Route::get('agents/chat/{channel}/{agent?}', [\App\Http\Controllers\AgentChatController::class, 'adminShow'])->whereIn('channel', ['private', 'group'])->whereNumber('agent');
            Route::post('agents/chat/{channel}/{agent?}', [\App\Http\Controllers\AgentChatController::class, 'adminSend'])->whereIn('channel', ['private', 'group'])->whereNumber('agent');
            Route::post('agents/chat/{channel}/receipts/{agent?}', [\App\Http\Controllers\AgentChatController::class, 'adminReceipts'])->whereIn('channel', ['private', 'group'])->whereNumber('agent');
            Route::get('agents', [PlatformController::class, 'agents']);
            Route::post('agents', [PlatformController::class, 'storeAgent']);
            Route::patch('agents/{agent}', [PlatformController::class, 'updateAgent']);
            Route::get('broadcasts', [PlatformBroadcastController::class, 'index']);
            Route::post('broadcasts', [PlatformBroadcastController::class, 'store']);
            Route::post('broadcasts/{broadcast}/expire', [PlatformBroadcastController::class, 'expire']);
        });

        Route::prefix('admissions')->group(function () {
            Route::get('/', [AdmissionOfficerController::class, 'index']);
            Route::post('/', [AdmissionOfficerController::class, 'store']);
            Route::get('{admission}', [AdmissionOfficerController::class, 'show']);
            Route::patch('{admission}/status', [AdmissionOfficerController::class, 'updateStatus']);
            Route::post('{admission}/interview', [AdmissionOfficerController::class, 'scheduleInterview']);
            Route::post('{admission}/interview/result', [AdmissionOfficerController::class, 'recordInterview']);
            Route::post('{admission}/offer', [AdmissionOfficerController::class, 'sendOffer']);
        });

        Route::prefix('transport-officer')->group(function () {
            Route::get('dashboard', [TransportOfficerController::class, 'dashboard']);
            Route::get('routes/{route}/manifest', [TransportOfficerController::class, 'manifest']);
            Route::post('assignments', [TransportOfficerController::class, 'assign']);
            Route::delete('assignments/{student}', [TransportOfficerController::class, 'unassign']);
        });

        Route::prefix('health-officer')->group(function () {
            Route::get('dashboard', [HealthOfficerController::class, 'dashboard']);
            Route::get('students/{student}', [HealthOfficerController::class, 'show']);
            Route::post('students/{student}', [HealthOfficerController::class, 'upsert']);
        });
    });
});
 
