package ng.educore.app.core.model

data class LoginRequest(val email: String, val password: String)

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

data class TenantInfo(
    val id: Int,
    val name: String,
    val subdomain: String,
    val current_session: String,
    val current_term: String,
    val students_capacity: Int,
    val status: String,
)

data class DashboardStats(
    val activeStudents: Int,
    val totalClasses: Int,
    val totalCollected: Double,
    val totalOutstanding: Double,
    val collectionRate: Double,
    val attendanceRate: Double,
    val pendingAdmissions: Int,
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

data class DashboardResponse(
    val user: UserProfile,
    val tenant: TenantInfo,
    val tenants: List<TenantInfo> = emptyList(),
    val stats: DashboardStats,
    val timetable: List<TimetableEntry> = emptyList(),
    val announcements: List<AnnouncementItem> = emptyList(),
)

data class AnnouncementRequest(
    val title: String,
    val body: String,
    val audience: String,
)

data class AgentTrendPoint(val label: String, val value: Int)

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
    val monthlyTrend: List<AgentTrendPoint>,
    val transactions: List<AgentTransaction>,
)

data class ScoreRecord(
    val id: Int,
    val student_id: Int,
    val student_name: String,
    val subject: String,
    val total: Int,
    val grade: WaecGrade,
)

data class WaecGrade(
    val grade_letter: String,
    val remark: String,
    val is_pass_grade: Boolean,
)

data class InvoiceRecord(
    val id: Int,
    val ref: String,
    val student_name: String,
    val total_amount: Double,
    val amount_paid: Double,
    val outstanding: Double,
    val status: String,
)

data class ListResponse<T>(val data: List<T>)
