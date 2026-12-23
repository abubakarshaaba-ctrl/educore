package ng.educore.app.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ng.educore.app.core.model.*
import ng.educore.app.core.network.EduCoreApiClient
import ng.educore.app.core.network.SessionStore
import ng.educore.app.core.notifications.NotificationHelper
import retrofit2.HttpException
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AppUiState(
    val showSplash: Boolean = true,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val authError: String? = null,
    val toastMessage: String? = null,
    val user: UserProfile? = null,
    val tenant: TenantInfo? = null,
    val tenants: List<TenantInfo> = emptyList(),
    val classArms: List<String> = emptyList(),
    val subjects: List<SubjectItem> = emptyList(),
    val stats: DashboardStats = DashboardStats(),
    val students: List<StudentRecord> = emptyList(),
    val attendanceDate: String = "",
    val attendanceRows: List<AttendanceStudentRow> = emptyList(),
    val scores: List<ScoreRecord> = emptyList(),
    val fees: List<InvoiceRecord> = emptyList(),
    val admissions: List<AdmissionRecord> = emptyList(),
    val timetable: List<TimetableEntry> = emptyList(),
    val announcements: List<AnnouncementItem> = emptyList(),
    val agentSummary: AgentSummaryResponse? = null,
    val pricingQuote: PricingQuote? = null,
    val notifications: List<NotificationItem> = emptyList(),
    val unreadCount: Int = 0,
    val pendingTargetTab: String? = null,
    val clockedInAt: String? = null,
    val darkTheme: Boolean? = null,
)

fun formatNaira(amount: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale("en", "NG"))
    nf.maximumFractionDigits = 0
    return "₦${nf.format(amount)}"
}

fun UserProfile.roleGroup(): String = when (role) {
    "parent" -> "parent"
    "agent" -> "agent"
    "super_admin" -> "super_admin"
    "student" -> "student"
    else -> "staff"
}

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val sessionStore = SessionStore(application)
    private val api = EduCoreApiClient.create(sessionStore)

    private val _uiState = MutableStateFlow(
        AppUiState(
            clockedInAt = sessionStore.clockedInAt,
            darkTheme = sessionStore.darkTheme,
        )
    )
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    init {
        bootstrap()
    }

    private fun bootstrap() {
        viewModelScope.launch {
            val splashDelay = async { delay(950) }
            val savedToken = sessionStore.token
            if (!savedToken.isNullOrBlank()) {
                try {
                    api.me()
                    loadWorkspaceData()
                } catch (_: Exception) {
                    sessionStore.clearAuth()
                }
            }
            splashDelay.await()
            _uiState.update { it.copy(showSplash = false) }
        }
    }

    fun signIn(email: String, password: String) {
        val cleanEmail = email.trim()
        if (cleanEmail.isEmpty() || password.isEmpty()) {
            _uiState.update { it.copy(authError = "Please enter your email and password.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, authError = null) }
            try {
                val res = api.login(LoginRequest(cleanEmail, password))
                sessionStore.token = res.token
                _uiState.update { it.copy(user = res.user) }
                loadWorkspaceData()
                _uiState.update { it.copy(isLoading = false, toastMessage = "Welcome, ${res.user.name}") }
            } catch (e: HttpException) {
                val msg = if (e.code() == 401) {
                    "Invalid email or password. Please try again."
                } else {
                    "Unable to sign in (${e.code()}). Please try again."
                }
                _uiState.update { it.copy(isLoading = false, authError = msg) }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        authError = "Unable to reach the server. Check your connection and try again.",
                    )
                }
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            val savedFcm = sessionStore.fcmToken
            if (!savedFcm.isNullOrBlank()) {
                runCatching {
                    api.unregisterPushToken(DeviceTokenRequest(token = savedFcm, platform = "android"))
                }
            }
            try {
                api.logout()
            } catch (_: Exception) {
                // Clear local session even if offline
            }
            sessionStore.clearAuth()
            _uiState.update {
                AppUiState(
                    showSplash = false,
                    darkTheme = it.darkTheme,
                    clockedInAt = null,
                )
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            try {
                loadWorkspaceData()
                _uiState.update { it.copy(toastMessage = "Data refreshed") }
            } catch (_: Exception) {
                _uiState.update { it.copy(toastMessage = "Could not refresh right now") }
            } finally {
                _uiState.update { it.copy(isRefreshing = false) }
            }
        }
    }

    private suspend fun loadWorkspaceData() {
        val dash = api.dashboard()
        val meta = runCatching { api.meta() }.getOrNull()
        val students = runCatching { api.students().data }.getOrDefault(emptyList())
        val attendance = runCatching { api.attendance() }.getOrNull()
        val scoresRes = runCatching { api.scores() }.getOrNull()
        val feesRes = runCatching { api.fees() }.getOrNull()
        val admissions = runCatching { api.admissions().data }.getOrDefault(emptyList())
        val timetable = runCatching { api.timetable().data }.getOrDefault(dash.timetable)
        val announcements = runCatching { api.announcements().data }.getOrDefault(dash.announcements)
        val agent = runCatching { api.agentSummary() }.getOrNull()
        val notifRes = runCatching { api.notifications() }.getOrNull()

        _uiState.update {
            it.copy(
                user = dash.user,
                tenant = dash.tenant,
                tenants = dash.tenants.ifEmpty { meta?.tenants.orEmpty() },
                classArms = meta?.classArms.orEmpty(),
                subjects = meta?.subjects.orEmpty().ifEmpty { scoresRes?.subjects.orEmpty() },
                stats = dash.stats,
                students = students,
                attendanceDate = attendance?.date ?: "",
                attendanceRows = attendance?.data.orEmpty(),
                scores = scoresRes?.data.orEmpty(),
                fees = feesRes?.data.orEmpty(),
                admissions = admissions,
                timetable = timetable,
                announcements = announcements,
                agentSummary = agent,
                notifications = notifRes?.data.orEmpty(),
                unreadCount = notifRes?.unreadCount ?: 0,
            )
        }
    }

    private suspend fun reloadNotifications() {
        val notifRes = runCatching { api.notifications() }.getOrNull() ?: return
        _uiState.update {
            it.copy(
                notifications = notifRes.data,
                unreadCount = notifRes.unreadCount,
            )
        }
    }

    fun markNotificationRead(item: NotificationItem) {
        if (item.read) return
        _uiState.update { state ->
            val updated = state.notifications.map {
                if (it.id == item.id) it.copy(read = true) else it
            }
            state.copy(
                notifications = updated,
                unreadCount = updated.count { !it.read },
            )
        }
        viewModelScope.launch {
            runCatching { api.markNotificationRead(item.id) }
        }
    }

    fun markAllNotificationsRead() {
        _uiState.update { state ->
            state.copy(
                notifications = state.notifications.map { it.copy(read = true) },
                unreadCount = 0,
                toastMessage = "All notifications marked as read",
            )
        }
        viewModelScope.launch {
            runCatching { api.markAllNotificationsRead() }
        }
    }

    fun setPendingTargetTab(tab: String?) {
        if (!tab.isNullOrBlank()) {
            _uiState.update { it.copy(pendingTargetTab = tab) }
        }
    }

    fun consumePendingTargetTab() {
        _uiState.update { it.copy(pendingTargetTab = null) }
    }

    fun registerFcmTokenIfAvailable(context: Context) {
        if (sessionStore.token.isNullOrBlank()) return
        val existing = sessionStore.fcmToken
        if (!existing.isNullOrBlank()) {
            viewModelScope.launch {
                runCatching {
                    api.registerPushToken(DeviceTokenRequest(token = existing, platform = "android"))
                }
            }
        }
        runCatching {
            if (FirebaseApp.getApps(context).isNotEmpty()) {
                FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                    if (!token.isNullOrBlank()) {
                        sessionStore.fcmToken = token
                        viewModelScope.launch {
                            runCatching {
                                api.registerPushToken(DeviceTokenRequest(token = token, platform = "android"))
                            }
                        }
                    }
                }
            }
        }
    }

    private fun notifyLocal(channelId: String, title: String, body: String, targetTab: String) {
        NotificationHelper.showNotification(
            context = getApplication(),
            channelId = channelId,
            title = title,
            body = body,
            targetTab = targetTab,
        )
    }

    fun toggleDarkTheme(currentResolvedDark: Boolean) {
        val next = !currentResolvedDark
        sessionStore.darkTheme = next
        _uiState.update { it.copy(darkTheme = next) }
    }

    fun toggleClockIn() {
        val current = _uiState.value.clockedInAt
        if (current != null) {
            sessionStore.clockedInAt = null
            _uiState.update { it.copy(clockedInAt = null, toastMessage = "Clocked out") }
        } else {
            val stamp = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            sessionStore.clockedInAt = stamp
            _uiState.update { it.copy(clockedInAt = stamp, toastMessage = "Clocked in at $stamp") }
        }
    }

    fun setAttendanceMark(studentId: Int, status: String) {
        _uiState.update { state ->
            state.copy(
                attendanceRows = state.attendanceRows.map {
                    if (it.id == studentId) it.copy(status = status) else it
                }
            )
        }
    }

    fun saveAttendance() {
        viewModelScope.launch {
            val snapshot = _uiState.value
            try {
                val res = api.saveAttendance(
                    AttendanceSaveRequest(
                        date = snapshot.attendanceDate.ifBlank {
                            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                        },
                        records = snapshot.attendanceRows.map { AttendanceMarkEntry(it.id, it.status) },
                    )
                )
                _uiState.update {
                    it.copy(
                        stats = res.stats,
                        toastMessage = "Saved ${res.updated} attendance marks",
                    )
                }
                notifyLocal(
                    channelId = NotificationHelper.CHANNEL_ATTENDANCE,
                    title = "Attendance roll call saved",
                    body = "${res.updated} attendance mark(s) recorded for ${res.date}.",
                    targetTab = "attend",
                )
                reloadNotifications()
            } catch (_: Exception) {
                _uiState.update { it.copy(toastMessage = "Failed to save attendance") }
            }
        }
    }

    fun enrollStudent(
        firstName: String,
        lastName: String,
        gender: String,
        className: String,
        guardian: String,
        phone: String,
    ) {
        viewModelScope.launch {
            try {
                val res = api.createStudent(
                    CreateStudentRequest(firstName.trim(), lastName.trim(), gender, className, guardian.trim(), phone.trim())
                )
                _uiState.update {
                    it.copy(
                        students = listOf(res.data) + it.students,
                        toastMessage = "Enrolled ${res.data.first_name} ${res.data.last_name}",
                    )
                }
                notifyLocal(
                    channelId = NotificationHelper.CHANNEL_ADMISSIONS,
                    title = "New student enrolled",
                    body = "${res.data.first_name} ${res.data.last_name} added to ${res.data.class_name}.",
                    targetTab = "classes",
                )
                refresh()
            } catch (_: Exception) {
                _uiState.update { it.copy(toastMessage = "Could not enroll student") }
            }
        }
    }

    fun recordScore(studentId: Int, subject: String, ca1: Int, ca2: Int, exam: Int) {
        viewModelScope.launch {
            try {
                val res = api.createScore(CreateScoreRequest(studentId, subject, ca1, ca2, exam))
                _uiState.update {
                    it.copy(
                        scores = listOf(res.data) + it.scores,
                        toastMessage = "Saved ${res.data.subject} (${res.data.total}/100 · ${res.data.grade.grade_letter})",
                    )
                }
                notifyLocal(
                    channelId = NotificationHelper.CHANNEL_SCORES,
                    title = "New ${res.data.subject} score",
                    body = "${res.data.student_name} scored ${res.data.total}/100 (${res.data.grade.grade_letter}).",
                    targetTab = "scores",
                )
                reloadNotifications()
            } catch (_: Exception) {
                _uiState.update { it.copy(toastMessage = "Could not save score") }
            }
        }
    }

    fun payInvoice(invoiceId: Int, amount: Double) {
        viewModelScope.launch {
            try {
                val res = api.payInvoice(invoiceId, PayInvoiceRequest(amount))
                _uiState.update { state ->
                    state.copy(
                        fees = state.fees.map { if (it.id == invoiceId) res.data else it },
                        stats = res.summary,
                        toastMessage = "Payment recorded on ${res.data.ref}",
                    )
                }
                notifyLocal(
                    channelId = NotificationHelper.CHANNEL_FEES,
                    title = "Tuition payment recorded",
                    body = "${formatNaira(amount)} received for ${res.data.student_name} (${res.data.ref}).",
                    targetTab = "payments",
                )
                reloadNotifications()
            } catch (_: Exception) {
                _uiState.update { it.copy(toastMessage = "Could not record payment") }
            }
        }
    }

    fun updateAdmissionStatus(admissionId: Int, status: String) {
        viewModelScope.launch {
            try {
                val res = api.updateAdmissionStatus(admissionId, AdmissionStatusRequest(status))
                _uiState.update { state ->
                    state.copy(
                        admissions = state.admissions.map { if (it.id == admissionId) res.data else it },
                        toastMessage = "Updated ${res.data.applicant_name} to $status",
                    )
                }
                notifyLocal(
                    channelId = NotificationHelper.CHANNEL_ADMISSIONS,
                    title = "Admission status updated",
                    body = "${res.data.applicant_name} is now $status.",
                    targetTab = "schools",
                )
                reloadNotifications()
            } catch (_: Exception) {
                _uiState.update { it.copy(toastMessage = "Could not update admission status") }
            }
        }
    }

    fun publishAnnouncement(title: String, body: String, audience: String) {
        viewModelScope.launch {
            try {
                val res = api.postAnnouncement(AnnouncementRequest(title.trim(), body.trim(), audience))
                _uiState.update {
                    it.copy(
                        announcements = listOf(res.data) + it.announcements,
                        toastMessage = "Announcement published",
                    )
                }
                notifyLocal(
                    channelId = NotificationHelper.CHANNEL_NOTICES,
                    title = res.data.title,
                    body = res.data.body,
                    targetTab = "inbox",
                )
                reloadNotifications()
            } catch (_: Exception) {
                _uiState.update { it.copy(toastMessage = "Could not publish announcement") }
            }
        }
    }

    fun estimatePricing(studentCount: Int) {
        viewModelScope.launch {
            try {
                val res = api.pricing(studentCount.coerceAtLeast(1))
                _uiState.update { it.copy(pricingQuote = res.quote) }
            } catch (_: Exception) {
                _uiState.update { it.copy(toastMessage = "Could not calculate estimate") }
            }
        }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun clearAuthError() {
        _uiState.update { it.copy(authError = null) }
    }
}
