package ng.educore.app.core.model

data class LoginRequest(
    val login_id: String,
    val password: String,
    val device: String = "Android",
)

data class UserProfile(
    val id: Int,
    val name: String,
    val email: String = "",
    val role: String,
    val role_key: String = "",
    val portal: String = "",
    val staff_id: String? = null,
    val admission_number: String? = null,
    val department: String? = null,
    val phone: String? = null,
    val photo_url: String? = null,
    val qr_code: String? = null,
    val status: String = "active",
    val school_code: String? = null,
    val employment_type: String? = null,
    val title: String? = null,
    val referral_code: String? = null,
    val roles: List<String> = emptyList(),
)

data class LoginResponse(
    val user: UserProfile,
    val token: String,
)

data class AuthMeResponse(
    val user: UserProfile,
    val tenant: TenantInfo,
)

data class TenantInfo(
    val id: Int,
    val name: String,
    val subdomain: String,
    val address: String = "",
    val current_session: String = "",
    val current_term: String = "",
    val students_capacity: Int = 0,
    val status: String = "active",
)

data class DashboardStats(
    val activeStudents: Int = 0,
    val totalStaff: Int = 0,
    val totalClasses: Int = 0,
    val totalInvoiced: Double = 0.0,
    val totalCollected: Double = 0.0,
    val totalOutstanding: Double = 0.0,
    val collectionRate: Double = 0.0,
    val presentToday: Int = 0,
    val lateToday: Int = 0,
    val absentToday: Int = 0,
    val attendanceRate: Double = 0.0,
    val pendingAdmissions: Int = 0,
)

data class TimetableEntry(
    val day: String,
    val period: String,
    val class_name: String,
    val subject: String,
    val teacher: String,
    val room: String,
    val source: String = "class",
)

data class AnnouncementItem(
    val id: Int,
    val title: String,
    val body: String,
    val audience: String,
    val author: String,
    val date: String,
    val isRead: Boolean = false,
)

data class AnnouncementRequest(
    val title: String,
    val body: String,
    val audience: String,
)

data class SubjectItem(
    val id: Int,
    val name: String,
    val code: String = "",
)

data class WaecGradeScaleItem(
    val grade_letter: String,
    val min_score: Int,
    val max_score: Int,
    val remark: String,
    val is_pass_grade: Boolean,
    val grade_point: Int = 0,
)

data class ClassLevelItem(
    val name: String,
    val arms: List<String> = emptyList(),
)

data class ClassArmOption(
    val id: Long,
    val name: String,
    val studentsCount: Int = 0,
    val isFormTutor: Boolean = false,
)

data class ClassSummaryItem(
    val name: String,
    val arms: String = "",
    val count: Int = 0,
)

data class ScoreAssignmentOption(
    val classId: Long,
    val className: String,
    val subjectId: Long,
    val subjectName: String,
)

data class ScoreAssessmentMeta(
    val id: Long,
    val name: String,
    val max: Double,
    val isExam: Boolean,
)

data class StudentRecord(
    val id: Int,
    val admission_no: String,
    val first_name: String,
    val last_name: String,
    val gender: String = "",
    val class_name: String = "",
    val status: String = "active",
    val guardian: String = "",
    val phone: String = "",
)

data class AttendanceStudentRow(
    val id: Int,
    val admission_no: String,
    val first_name: String,
    val last_name: String,
    val class_name: String,
    val status: String,
    val morningStatus: String = status,
    val afternoonStatus: String = status,
)

data class WaecGrade(
    val grade_letter: String,
    val remark: String,
    val is_pass_grade: Boolean,
)

data class ScoreComponentValue(
    val assessmentId: Long,
    val name: String,
    val max: Double,
    val score: Double,
    val isExam: Boolean,
)

data class ScoreRecord(
    val id: Int,
    val student_id: Int,
    val student_name: String,
    val class_name: String = "",
    val subject: String,
    val ca1: Int = 0,
    val ca2: Int = 0,
    val exam: Int = 0,
    val total: Int,
    val grade: WaecGrade,
    val breakdown: List<ScoreComponentValue> = emptyList(),
    val term: String = "",
    val session: String = "",
)

data class InvoiceRecord(
    val id: Int,
    val ref: String,
    val student_id: Int = 0,
    val student_name: String,
    val class_name: String = "",
    val term: String = "",
    val session: String = "",
    val total_amount: Double,
    val amount_paid: Double,
    val outstanding: Double,
    val status: String,
    val due_date: String = "",
)

data class AdmissionRecord(
    val id: Int,
    val ref: String,
    val applicant_name: String,
    val target_class: String,
    val guardian_name: String,
    val phone: String = "",
    val email: String = "",
    val application_date: String = "",
    val status: String,
    val fee_status: String = "",
)

data class AgentTrendPoint(
    val label: String,
    val value: Int,
)

data class AgentTransaction(
    val id: String,
    val school: String,
    val amount: Double,
    val status: String,
    val date: String,
    val saleAmount: Double = 0.0,
    val plan: String = "",
    val bank: String = "",
)

data class AgentReferralItem(
    val id: Int = 0,
    val schoolName: String,
    val date: String = "",
    val plan: String = "",
    val saleAmount: Double = 0.0,
    val status: String = "pending",
)

data class AgentPayoutItem(
    val id: String = "",
    val date: String = "",
    val amount: Double = 0.0,
    val bank: String = "",
    val status: String = "paid",
)

data class AgentSummaryResponse(
    val referralCode: String,
    val referralUrl: String,
    val availableCommission: Double,
    val pendingCommission: Double,
    val activeSchools: Int,
    val conversionRate: Int,
    val totalSchools: Int = 0,
    val approvedReferrals: Int = 0,
    val paidOut: Double = 0.0,
    val recordedPayouts: Int = 0,
    val phone: String = "",
    val stateLocation: String = "",
    val bankName: String = "",
    val accountNumber: String = "",
    val accountName: String = "",
    val commissionRate: String = "15%",
    val monthlyTrend: List<AgentTrendPoint> = emptyList(),
    val transactions: List<AgentTransaction> = emptyList(),
    val referrals: List<AgentReferralItem> = emptyList(),
    val payouts: List<AgentPayoutItem> = emptyList(),
)

data class PricingQuote(
    val students: Int,
    val termlyNgn: Double,
    val annualNgn: Double,
    val isFree: Boolean,
)

data class NotificationItem(
    val id: Int,
    val title: String,
    val body: String,
    val channel: String = "notices",
    val target_tab: String = "inbox",
    val roles: List<String> = emptyList(),
    val read: Boolean = false,
    val created_at: String = "",
)

data class ChatThread(
    val id: Int,
    val title: String,
    val subtitle: String = "",
    val last_message: String = "",
    val last_sender_name: String = "",
    val last_message_at: String = "",
    val unread_count: Int = 0,
    val remotePath: String = "",
)

data class ChatMessage(
    val id: Int,
    val thread_id: Int,
    val sender_id: Int,
    val sender_name: String,
    val sender_role: String,
    val body: String,
    val client_id: String? = null,
    val created_at: String = "",
    val is_mine: Boolean = false,
    val status: String = "",
    val attachmentUrl: String = "",
    val attachmentName: String = "",
    val attachmentType: String = "",
)

data class PaymentTransactionRecord(
    val id: Int,
    val invoice_id: Int = 0,
    val invoice_ref: String = "",
    val student_name: String = "",
    val reference: String = "",
    val gateway: String = "",
    val channel: String = "",
    val amount: Double = 0.0,
    val paid_by_name: String = "",
    val paid_at: String = "",
)

data class PendingCheckout(
    val type: String,
    val invoiceId: Int,
    val reference: String,
    val checkoutUrl: String = "",
    val provider: String = "",
    val amount: Double = 0.0,
)

data class SubscriptionSummary(
    val state: String = "free",
    val capacity: Int = 50,
    val activeStudents: Int = 0,
    val remainingSlots: Int = 50,
    val expiresAt: String = "",
    val billingUrl: String = "",
    val bankName: String = "",
    val bankAccountName: String = "",
    val bankAccountNumber: String = "",
)

data class SubscriptionGatewayOption(
    val key: String,
    val label: String,
    val enabled: Boolean = true,
)

data class SubscriptionInvoiceRecord(
    val id: Int,
    val invoiceNumber: String,
    val operation: String,
    val billingCycle: String,
    val studentCount: Int,
    val amountNgn: Double,
    val status: String,
    val dueDate: String = "",
    val paidAt: String = "",
)

data class SubscriptionAttemptRecord(
    val id: Int = 0,
    val reference: String,
    val gateway: String,
    val amountNgn: Double,
    val status: String,
    val transferReference: String = "",
    val createdAt: String = "",
)

data class PlatformBillingOverview(
    val totalRevenue: Double = 0.0,
    val confirmedPayments: Int = 0,
    val pendingTransfers: Int = 0,
    val pendingInvoices: Int = 0,
)

data class PlatformMetrics(
    val totalRevenue: Double = 0.0,
    val monthlyRevenue: Double = 0.0,
    val activeSchools: Int = 0,
    val totalSchools: Int = 0,
    val pendingSetup: Int = 0,
    val totalStudents: Int = 0,
    val staffAccounts: Int = 0,
    val expiredSubscriptions: Int = 0,
    val suspendedSchools: Int = 0,
    val expiringSoon: Int = 0,
)

data class MessageReplyItem(
    val id: Int = 0,
    val senderName: String = "",
    val senderRole: String = "",
    val body: String = "",
    val date: String = "",
    val isMine: Boolean = false,
    val attachmentUrl: String = "",
    val attachmentName: String = "",
    val attachmentType: String = "",
)

data class MessageItem(
    val id: Int,
    val subject: String,
    val body: String,
    val senderId: Int = 0,
    val senderName: String = "",
    val senderRole: String = "",
    val date: String = "",
    val isRead: Boolean = false,
    val isMine: Boolean = false,
    val status: String = "Open",
    val context: String = "",
    val attachmentUrl: String = "",
    val attachmentName: String = "",
    val attachmentType: String = "",
    val channel: String = "",
    val target: String = "",
    val category: String = "",
    val isSupportTicket: Boolean = false,
    val recipientId: Int = 0,
    val recipientName: String = "",
    val replies: List<MessageReplyItem> = emptyList(),
)

fun MessageItem.isStaffRoomThread(): Boolean {
    val ch = channel.trim().lowercase()
    val tgt = target.trim().lowercase()
    val cat = category.trim().lowercase()
    val subj = subject.trim().lowercase()
    val ctx = context.trim().lowercase()
    val staffGroupTokens = setOf(
        "staff_room",
        "staff_chat",
        "all_staff",
        "school_staff",
        "staff_group",
    )
    return ch in staffGroupTokens ||
        tgt in staffGroupTokens ||
        cat in staffGroupTokens ||
        ch == "staff" ||
        tgt == "staff" ||
        subj == "staff room" ||
        subj.contains("staff group chat") ||
        subj.contains("staff room") ||
        subj.contains("staff chat") ||
        ctx.contains("staff room") ||
        ctx.contains("staff chat")
}

fun MessageItem.isStaffDirectThreadForAdmin(): Boolean {
    if (isSupportThread() || isStaffRoomThread()) return false
    val tgt = target.trim().lowercase()
    val role = senderRole.trim().lowercase()
    val ctx = context.trim().lowercase()
    if (tgt.contains("parent") || role.contains("parent") || role.contains("guardian") || ctx.contains("parent")) {
        return false
    }
    val staffRoles = listOf(
        "teacher", "staff", "accountant", "bursar", "admission", "health", "nurse",
        "hod", "counselor", "librarian", "coordinator", "vice_principal", "vice principal",
    )
    return staffRoles.any { role.contains(it) || tgt == it }
}

fun MessageItem.isSupportThread(): Boolean {
    val tgt = target.trim().lowercase()
    val role = senderRole.trim().lowercase()
    val subj = subject.trim().lowercase()
    val ctx = context.trim().lowercase()
    return isSupportTicket ||
        tgt == "super_admin" ||
        role.contains("super") ||
        ctx.contains("support") ||
        subj.contains("[technical") ||
        subj.contains("[billing") ||
        subj.contains("[account access") ||
        subj.contains("[feature request") ||
        subj.contains("[general]") ||
        subj.contains("support ticket")
}

data class StaffAttendanceRecord(
    val id: Int = 0,
    val date: String = "",
    val staffName: String = "",
    val staffId: String = "",
    val clockInTime: String = "",
    val clockOutTime: String = "",
    val status: String = "present",
    val method: String = "",
)

data class ExamTimetableEntry(
    val id: Int = 0,
    val date: String = "",
    val time: String = "",
    val subject: String = "",
    val className: String = "",
    val venue: String = "",
    val invigilator: String = "",
)

data class DutyTimetableEntry(
    val id: Int = 0,
    val day: String = "",
    val date: String = "",
    val duty: String = "",
    val staffName: String = "",
    val location: String = "",
    val shift: String = "",
)

data class CalendarEventItem(
    val id: Int = 0,
    val title: String = "",
    val description: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val category: String = "",
    val audience: String = "",
)

data class PlatformAgentItem(
    val id: Int,
    val name: String,
    val email: String = "",
    val phone: String = "",
    val referralCode: String = "",
    val commissionRate: String = "",
    val pendingPayout: Double = 0.0,
    val totalEarned: Double = 0.0,
    val stateLocation: String = "",
    val referrals: Int = 0,
    val active: Boolean = true,
    val unread: Int = 0,
)

data class StaffDirectoryItem(
    val id: Int = 0,
    val userId: Int = 0,
    val name: String,
    val staffId: String = "",
    val role: String = "",
    val department: String = "",
    val email: String = "",
    val phone: String = "",
    val status: String = "active",
)

data class StaffAttendanceSettings(
    val enabled: Boolean = true,
    val workStartTime: String = "08:00",
    val lateAfterTime: String = "08:15",
    val workEndTime: String = "16:00",
    val allowFriendClockIn: Boolean = true,
    val requireQrCode: Boolean = true,
    val requirePhotoVerification: Boolean = true,
    val qrExpiryMinutes: Int = 5,
    val geofenceEnabled: Boolean = false,
    val geofenceRadiusMeters: Int = 200,
    val latitude: String = "",
    val longitude: String = "",
    val notes: String = "",
)

data class MessageRecipientItem(
    val id: Int,
    val name: String,
    val role: String = "",
    val email: String = "",
    val portal: String = "",
    val target: String = "",
)

fun MessageRecipientItem.isSuperAdminRecipient(): Boolean {
    val tgt = target.trim().lowercase()
    val p = portal.trim().lowercase()
    val r = role.trim().lowercase()
    val n = name.trim().lowercase()
    return tgt == "super_admin" ||
        p == "platform" ||
        r.contains("super_admin") ||
        r.contains("super admin") ||
        n.contains("super admin") ||
        n.contains("educore support")
}

fun MessageRecipientItem.isParentRecipient(): Boolean {
    val tgt = target.trim().lowercase()
    val p = portal.trim().lowercase()
    val r = role.trim().lowercase()
    return tgt == "parent" ||
        tgt == "parents" ||
        p == "parent" ||
        r.contains("parent") ||
        r.contains("guardian")
}

fun MessageRecipientItem.isStudentRecipient(): Boolean {
    val tgt = target.trim().lowercase()
    val p = portal.trim().lowercase()
    val r = role.trim().lowercase()
    return tgt == "student" || tgt == "students" || p == "student" || r.contains("student")
}

fun MessageRecipientItem.isAgentRecipient(): Boolean {
    val tgt = target.trim().lowercase()
    val p = portal.trim().lowercase()
    val r = role.trim().lowercase()
    return tgt == "agent" || p == "agent" || r.contains("agent")
}

fun MessageRecipientItem.isStaffGroupChannel(): Boolean {
    val tgt = target.trim().lowercase()
    val r = role.trim().lowercase()
    val n = name.trim().lowercase()
    val tokens = setOf("staff_room", "staff_chat", "all_staff", "school_staff", "staff_group", "all_teachers")
    return tgt in tokens ||
        r in tokens ||
        n.contains("staff chat") ||
        n.contains("staff room") ||
        n == "all staff"
}

fun MessageRecipientItem.isStaffColleagueRecipient(): Boolean {
    if (isSuperAdminRecipient() || isParentRecipient() || isStudentRecipient() || isAgentRecipient()) {
        return false
    }
    if (isStaffGroupChannel()) return true
    val tgt = target.trim().lowercase()
    val p = portal.trim().lowercase()
    val r = role.trim().lowercase()
    val staffHints = listOf(
        "staff", "teacher", "admin", "school_admin", "principal", "vice_principal",
        "accountant", "bursar", "admission", "health", "nurse", "hod", "counselor",
        "librarian", "coordinator",
    )
    return staffHints.any { tgt.contains(it) || p.contains(it) || r.contains(it) }
}

fun MessageRecipientItem.resolvedTarget(): String {
    val explicit = target.trim().lowercase()
    if (explicit.isNotBlank()) return explicit
    val hay = "${portal.lowercase()} ${role.lowercase()} ${name.lowercase()}"
    return when {
        isSuperAdminRecipient() -> "super_admin"
        isParentRecipient() -> "parent"
        isStaffGroupChannel() -> "staff_room"
        hay.contains("school_admin") || hay.contains("school admin") || hay.contains("principal") || role.equals("admin", true) -> "school_admin"
        hay.contains("teacher") || hay.contains("staff") || hay.contains("accountant") || hay.contains("bursar") || hay.contains("admission") || hay.contains("health") || hay.contains("nurse") -> "staff"
        else -> "user"
    }
}

data class PlatformPlanItem(
    val id: Int = 0,
    val name: String,
    val code: String = "",
    val priceNgn: Double = 0.0,
    val billingCycle: String = "termly",
    val maxStudents: Int = 0,
    val description: String = "",
    val active: Boolean = true,
)

data class StudentAttendanceEntry(
    val id: Int = 0,
    val date: String,
    val status: String,
    val session: String = "",
    val note: String = "",
    val childId: Int = 0,
)

data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val message: String = "",
    val downloadUrl: String = "https://educoreng.online/download/app",
    val forceUpdate: Boolean = false,
)

data class OfflineDraftItem(
    val id: String,
    val type: String,
    val label: String,
    val payloadJson: String,
    val createdAt: Long = System.currentTimeMillis(),
)

data class PayslipLineItem(
    val label: String,
    val amount: Double,
    val kind: String = "earning",
)

data class PayslipItem(
    val id: Int,
    val period: String,
    val status: String = "paid",
    val basicSalary: Double = 0.0,
    val allowances: Double = 0.0,
    val deductions: Double = 0.0,
    val netPay: Double = 0.0,
    val paidAt: String = "",
    val reference: String = "",
    val lineItems: List<PayslipLineItem> = emptyList(),
)

