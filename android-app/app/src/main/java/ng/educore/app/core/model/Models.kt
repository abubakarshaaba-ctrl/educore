package ng.educore.app.core.model

data class LoginRequest(
    val email: String,
    val password: String,
)

data class UserProfile(
    val id: Int,
    val name: String,
    val email: String,
    val role: String,
    val title: String? = null,
    val referral_code: String? = null,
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
    val current_session: String,
    val current_term: String,
    val students_capacity: Int,
    val status: String,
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
)

data class AnnouncementItem(
    val id: Int,
    val title: String,
    val body: String,
    val audience: String,
    val author: String,
    val date: String,
)

data class AnnouncementRequest(
    val title: String,
    val body: String,
    val audience: String,
)

data class SubjectItem(
    val id: Int,
    val name: String,
    val code: String,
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

data class ClassSummaryItem(
    val name: String,
    val arms: String = "",
    val count: Int = 0,
)

data class MetaResponse(
    val tenant: TenantInfo,
    val tenants: List<TenantInfo> = emptyList(),
    val classLevels: List<ClassLevelItem> = emptyList(),
    val classArms: List<String> = emptyList(),
    val subjects: List<SubjectItem> = emptyList(),
    val waecScale: List<WaecGradeScaleItem> = emptyList(),
)

data class DashboardResponse(
    val user: UserProfile,
    val tenant: TenantInfo,
    val tenants: List<TenantInfo> = emptyList(),
    val stats: DashboardStats,
    val classSummary: List<ClassSummaryItem> = emptyList(),
    val timetable: List<TimetableEntry> = emptyList(),
    val announcements: List<AnnouncementItem> = emptyList(),
)

data class StudentRecord(
    val id: Int,
    val admission_no: String,
    val first_name: String,
    val last_name: String,
    val gender: String,
    val class_name: String,
    val status: String,
    val guardian: String = "",
    val phone: String = "",
)

data class CreateStudentRequest(
    val first_name: String,
    val last_name: String,
    val gender: String,
    val class_name: String,
    val guardian: String,
    val phone: String,
)

data class AttendanceStudentRow(
    val id: Int,
    val admission_no: String,
    val first_name: String,
    val last_name: String,
    val class_name: String,
    val status: String,
)

data class AttendanceResponse(
    val date: String,
    val data: List<AttendanceStudentRow> = emptyList(),
    val stats: DashboardStats = DashboardStats(),
)

data class AttendanceMarkEntry(
    val student_id: Int,
    val status: String,
)

data class AttendanceSaveRequest(
    val date: String,
    val records: List<AttendanceMarkEntry>,
)

data class AttendanceSaveResponse(
    val ok: Boolean,
    val date: String,
    val updated: Int,
    val stats: DashboardStats,
)

data class WaecGrade(
    val grade_letter: String,
    val remark: String,
    val is_pass_grade: Boolean,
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
)

data class ScoresResponse(
    val data: List<ScoreRecord> = emptyList(),
    val waecScale: List<WaecGradeScaleItem> = emptyList(),
    val subjects: List<SubjectItem> = emptyList(),
)

data class CreateScoreRequest(
    val student_id: Int,
    val subject: String,
    val ca1: Int,
    val ca2: Int,
    val exam: Int,
)

data class InvoiceRecord(
    val id: Int,
    val ref: String,
    val student_id: Int = 0,
    val student_name: String,
    val class_name: String = "",
    val term: String = "",
    val total_amount: Double,
    val amount_paid: Double,
    val outstanding: Double,
    val status: String,
    val due_date: String = "",
)

data class FeesResponse(
    val data: List<InvoiceRecord> = emptyList(),
    val summary: DashboardStats = DashboardStats(),
)

data class PayInvoiceRequest(
    val amount: Double,
)

data class PayInvoiceResponse(
    val ok: Boolean,
    val data: InvoiceRecord,
    val summary: DashboardStats,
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

data class AdmissionStatusRequest(
    val status: String,
)

data class AdmissionStatusResponse(
    val ok: Boolean,
    val data: AdmissionRecord,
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
)

data class AgentSummaryResponse(
    val referralCode: String,
    val referralUrl: String,
    val availableCommission: Double,
    val pendingCommission: Double,
    val activeSchools: Int,
    val conversionRate: Int,
    val monthlyTrend: List<AgentTrendPoint> = emptyList(),
    val transactions: List<AgentTransaction> = emptyList(),
)

data class PricingQuote(
    val students: Int,
    val termlyNgn: Double,
    val annualNgn: Double,
    val isFree: Boolean,
)

data class PricingResponse(
    val freeThreshold: Int,
    val ratePerStudentNgn: Double,
    val quote: PricingQuote? = null,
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

data class NotificationsResponse(
    val data: List<NotificationItem> = emptyList(),
    val unreadCount: Int = 0,
)

data class NotificationReadResponse(
    val ok: Boolean = true,
    val data: NotificationItem? = null,
)

data class OkResponse(
    val ok: Boolean = true,
)

data class DeviceTokenRequest(
    val token: String,
    val platform: String = "android",
)

data class ChatThread(
    val id: Int,
    val title: String,
    val subtitle: String = "",
    val last_message: String = "",
    val last_sender_name: String = "",
    val last_message_at: String = "",
    val unread_count: Int = 0,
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
)

data class ChatThreadsResponse(
    val data: List<ChatThread> = emptyList(),
    val totalUnread: Int = 0,
)

data class ChatMessagesResponse(
    val thread: ChatThread? = null,
    val data: List<ChatMessage> = emptyList(),
)

data class CreateChatThreadRequest(
    val title: String,
    val subtitle: String = "Partner support conversation",
    val message: String = "",
)

data class CreateChatThreadResponse(
    val data: ChatThread,
    val message: ChatMessage? = null,
)

data class SendChatMessageRequest(
    val body: String,
    val client_id: String? = null,
)

data class SendChatMessageResponse(
    val data: ChatMessage,
    val duplicate: Boolean = false,
)

data class CreateStudentResponse(
    val data: StudentRecord,
    val invoice: InvoiceRecord? = null,
)

data class HealthResponse(
    val status: String,
    val service: String = "EduCoreNG",
    val runtime: String = "",
    val database: String = "",
    val tenant: String = "",
)

data class PublicClassesResponse(
    val data: List<ClassLevelItem> = emptyList(),
    val tenant: TenantInfo? = null,
)

data class PublicApplyRequest(
    val applicant_name: String,
    val target_class: String,
    val guardian_name: String,
    val phone: String,
    val email: String = "",
)

data class PublicApplyResponse(
    val ok: Boolean = true,
    val data: AdmissionRecord,
)

data class ContactRequest(
    val name: String,
    val email: String,
    val message: String,
)

data class ContactResponse(
    val ok: Boolean = true,
)

data class ListResponse<T>(val data: List<T> = emptyList())
data class ItemResponse<T>(val data: T)


