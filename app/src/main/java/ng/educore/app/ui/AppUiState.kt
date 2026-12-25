package ng.educore.app.ui

import ng.educore.app.core.model.*
import ng.educore.app.core.security.BiometricCapability
import ng.educore.app.core.security.BiometricEnrollmentMeta
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

data class DirectMessagePrefill(
    val recipientHint: String = "",
    val subject: String = "",
    val body: String = "",
)

data class AppUiState(
    val showSplash: Boolean = true,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val authError: String? = null,
    val authNotice: String? = null,
    val toastMessage: String? = null,
    val user: UserProfile? = null,
    val tenant: TenantInfo? = null,
    val tenants: List<TenantInfo> = emptyList(),
    val classLevels: List<ClassLevelItem> = emptyList(),
    val classArms: List<String> = emptyList(),
    val classArmOptions: List<ClassArmOption> = emptyList(),
    val activeClassArmId: Long? = null,
    val attendanceVersion: String? = null,
    val classSummary: List<ClassSummaryItem> = emptyList(),
    val subjects: List<SubjectItem> = emptyList(),
    val waecScale: List<WaecGradeScaleItem> = emptyList(),
    val scoreAssignments: List<ScoreAssignmentOption> = emptyList(),
    val scoreAssessments: List<ScoreAssessmentMeta> = emptyList(),
    val scoreTemplateName: String = "",
    val activeScoreClassId: Long? = null,
    val activeScoreSubjectId: Long? = null,
    val activeScoreTermId: Long? = null,
    val activeScoreVersion: String? = null,
    val stats: DashboardStats = DashboardStats(),
    val students: List<StudentRecord> = emptyList(),
    val attendanceDate: String = "",
    val attendanceSession: String = "morning",
    val attendanceRows: List<AttendanceStudentRow> = emptyList(),
    val scores: List<ScoreRecord> = emptyList(),
    val fees: List<InvoiceRecord> = emptyList(),
    val admissions: List<AdmissionRecord> = emptyList(),
    val timetable: List<TimetableEntry> = emptyList(),
    val examTimetable: List<ExamTimetableEntry> = emptyList(),
    val dutyTimetable: List<DutyTimetableEntry> = emptyList(),
    val calendarEvents: List<CalendarEventItem> = emptyList(),
    val announcements: List<AnnouncementItem> = emptyList(),
    val messages: List<MessageItem> = emptyList(),
    val staffAttendanceRecords: List<StaffAttendanceRecord> = emptyList(),
    val staffAttendanceToday: StaffAttendanceRecord? = null,
    val staffAttendanceOverview: List<StaffAttendanceRecord> = emptyList(),
    val isClockingInOut: Boolean = false,
    val agentSummary: AgentSummaryResponse? = null,
    val pricingQuote: PricingQuote? = null,
    val notifications: List<NotificationItem> = emptyList(),
    val unreadCount: Int = 0,
    val chatThreads: List<ChatThread> = emptyList(),
    val activeChatThreadId: Int? = null,
    val chatMessages: List<ChatMessage> = emptyList(),
    val chatUnreadCount: Int = 0,
    val isSendingChatMessage: Boolean = false,
    val pendingTargetTab: String? = null,
    val pendingTargetThreadId: Int? = null,
    val clockedInAt: String? = null,
    val darkTheme: Boolean? = null,
    val publicSubmitting: Boolean = false,
    val publicFormError: String? = null,
    val publicApplyResult: AdmissionRecord? = null,
    val publicContactSent: Boolean = false,
    val healthStatus: String? = null,
    val feeTransactions: List<PaymentTransactionRecord> = emptyList(),
    val pendingFeeCheckout: PendingCheckout? = null,
    val pendingSubscriptionCheckout: PendingCheckout? = null,
    val launchCheckoutUrl: String? = null,
    val subscriptionSummary: SubscriptionSummary? = null,
    val subscriptionGateways: List<SubscriptionGatewayOption> = emptyList(),
    val subscriptionInvoices: List<SubscriptionInvoiceRecord> = emptyList(),
    val subscriptionAttempts: List<SubscriptionAttemptRecord> = emptyList(),
    val platformBillingOverview: PlatformBillingOverview? = null,
    val platformMetrics: PlatformMetrics? = null,
    val platformAgents: List<PlatformAgentItem> = emptyList(),
    val activeChildId: Int? = null,
    val parentSelectedPeriod: String = "",
    val isSubmittingPayment: Boolean = false,
    val isSavingAgentProfile: Boolean = false,
    val isUpdatingAgentPassword: Boolean = false,
    val staffLastNetPay: Double? = null,
    val staffPayslipsAvailable: Int? = null,
    val staffWeeklyPeriods: Int? = null,
    val staffNoticesCount: Int? = null,
    val isSavingAttendance: Boolean = false,
    val isReplyingMessage: Boolean = false,
    val isSendingMessage: Boolean = false,
    val isCreatingAdmission: Boolean = false,
    val adminNewStaffThisTerm: Int? = null,
    val adminOpenRiskFlags: Int = 0,
    val adminAttendanceRecordedToday: Boolean? = null,
    val adminEnrolmentTrend: List<AgentTrendPoint> = emptyList(),
    val staffDirectory: List<StaffDirectoryItem> = emptyList(),
    val biometricCapability: BiometricCapability = BiometricCapability.UNAVAILABLE,
    val biometricEnrollment: BiometricEnrollmentMeta = BiometricEnrollmentMeta(),
    val showBiometricEnrollPrompt: Boolean = false,
    val isVerifyingBiometricPassword: Boolean = false,
    val biometricPasswordError: String? = null,
    val staffAttendanceSettings: StaffAttendanceSettings = StaffAttendanceSettings(),
    val staffAttendanceQrToken: String = "",
    val isLoadingColleagues: Boolean = false,
    val isSavingAttendanceSettings: Boolean = false,
    val messageRecipients: List<MessageRecipientItem> = emptyList(),
    val platformPlans: List<PlatformPlanItem> = emptyList(),
    val isManagingPlatform: Boolean = false,
    val studentAttendanceLog: List<StudentAttendanceEntry> = emptyList(),
    val availableUpdate: AppUpdateInfo? = null,
    val offlineDrafts: List<OfflineDraftItem> = emptyList(),
    val isSyncingDrafts: Boolean = false,
    val staffPayslips: List<PayslipItem> = emptyList(),
    val isUpdatingProfilePassword: Boolean = false,
    val isSavingBulkScores: Boolean = false,
    val isOfflineMode: Boolean = false,
    val lastSyncedAtMillis: Long? = null,
    val timetableRemindersEnabled: Boolean = false,
)

fun formatNaira(amount: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale("en", "NG"))
    nf.maximumFractionDigits = 0
    return "₦${nf.format(amount)}"
}

fun formatNairaExact(amount: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale("en", "NG"))
    nf.minimumFractionDigits = 2
    nf.maximumFractionDigits = 2
    return "₦${nf.format(amount)}"
}

fun UserProfile.roleTokens(): Set<String> {
    val out = linkedSetOf<String>()
    listOf(role_key, role, portal, title.orEmpty(), department.orEmpty()).forEach { raw ->
        if (raw.isNotBlank()) out.add(raw.lowercase().trim())
    }
    roles.forEach { r ->
        if (r.isNotBlank()) out.add(r.lowercase().trim())
    }
    return out
}

fun UserProfile.portalRole(): String {
    val rk = role_key.lowercase()
    val r = role.lowercase()
    val p = portal.lowercase()
    val all = roleTokens().joinToString(" ")
    return when {
        r == "super_admin" || p == "platform" || rk == "super_admin" || roles.any { it.equals("super_admin", true) } -> "super_admin"
        r == "agent" || p == "agent" || rk == "agent" -> "agent"
        r == "parent" || p == "parent" || rk == "parent" -> "parent"
        r == "student" || p == "student" || rk == "student" -> "student"
        rk == "accountant" || r == "accountant" || roles.any { it.equals("accountant", true) } -> "accountant"
        rk == "admission_officer" || r == "admission_officer" || roles.any { it.equals("admission_officer", true) } -> "admission_officer"
        rk in listOf("health_officer", "health", "nurse", "school_nurse", "clinic_officer") ||
            r in listOf("health_officer", "health", "nurse") ||
            roles.any { it.lowercase() in listOf("health_officer", "nurse", "clinic_officer", "health") } ||
            all.contains("health officer") || all.contains("school nurse") -> "health_officer"
        p == "admin" || rk in listOf("admin", "principal", "head", "head_teacher", "vice_principal", "academic_administrator") -> "admin"
        else -> "teacher"
    }
}

fun AppUiState.isFormTeacherRole(): Boolean {
    val u = user ?: return false
    val pr = u.portalRole()
    if (pr in listOf("super_admin", "admin")) return true
    val tokens = u.roleTokens().joinToString(" ")
    return tokens.contains("form_teacher") ||
        tokens.contains("form teacher") ||
        tokens.contains("form_tutor") ||
        tokens.contains("form tutor") ||
        tokens.contains("class_teacher") ||
        tokens.contains("class teacher") ||
        tokens.contains("form subject") ||
        tokens.contains("form_subject") ||
        classArmOptions.any { it.isFormTutor }
}

fun AppUiState.isSubjectTeacherRole(): Boolean {
    val u = user ?: return false
    val pr = u.portalRole()
    if (pr in listOf("super_admin", "admin")) return true
    val tokens = u.roleTokens().joinToString(" ")
    return tokens.contains("subject_teacher") ||
        tokens.contains("subject teacher") ||
        tokens.contains("form subject") ||
        tokens.contains("form_subject") ||
        scoreAssignments.isNotEmpty() ||
        (pr == "teacher" && !isFormTeacherRole())
}

fun AppUiState.staffRoleLabel(): String {
    val u = user ?: return "Staff"
    return when (val pr = u.portalRole()) {
        "super_admin" -> "Super Administrator"
        "admin" -> u.title?.takeIf { it.isNotBlank() } ?: "School Administrator"
        "accountant" -> u.title?.takeIf { it.isNotBlank() } ?: "Accountant"
        "admission_officer" -> u.title?.takeIf { it.isNotBlank() } ?: "Admission Officer"
        "health_officer" -> u.title?.takeIf { it.isNotBlank() } ?: "Health Officer"
        "teacher" -> when {
            isFormTeacherRole() && isSubjectTeacherRole() -> "Form Subject Teacher"
            isFormTeacherRole() -> "Form Teacher"
            isSubjectTeacherRole() -> "Subject Teacher"
            else -> u.title?.takeIf { it.isNotBlank() } ?: "Teacher"
        }
        else -> u.title?.takeIf { it.isNotBlank() }
            ?: pr.replace('_', ' ').replaceFirstChar { it.uppercase() }
    }
}

fun UserProfile.roleGroup(): String = when (portalRole()) {
    "parent" -> "parent"
    "agent" -> "agent"
    "super_admin" -> "super_admin"
    "student" -> "student"
    else -> "staff"
}

internal fun defaultAttendanceSession(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return if (hour >= 12) "afternoon" else "morning"
}

internal fun gradeFromScale(percent: Int, scale: List<WaecGradeScaleItem>): WaecGrade {
    val item = scale.find { percent in it.min_score..it.max_score }
    return if (item != null) {
        WaecGrade(item.grade_letter, item.remark, item.is_pass_grade)
    } else {
        WaecGrade("", "", percent >= 40)
    }
}
