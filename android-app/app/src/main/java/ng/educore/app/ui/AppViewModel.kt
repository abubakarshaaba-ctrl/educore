package ng.educore.app.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import ng.educore.app.BuildConfig
import ng.educore.app.core.model.*
import ng.educore.app.core.network.EduCoreApiClient
import ng.educore.app.core.network.SessionStore
import ng.educore.app.core.notifications.NotificationHelper
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import retrofit2.HttpException
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

data class AppUiState(
    val showSplash: Boolean = true,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val authError: String? = null,
    val toastMessage: String? = null,
    val user: UserProfile? = null,
    val tenant: TenantInfo? = null,
    val tenants: List<TenantInfo> = emptyList(),
    val classLevels: List<ClassLevelItem> = emptyList(),
    val classArms: List<String> = emptyList(),
    val classSummary: List<ClassSummaryItem> = emptyList(),
    val subjects: List<SubjectItem> = emptyList(),
    val waecScale: List<WaecGradeScaleItem> = emptyList(),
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
    val chatThreads: List<ChatThread> = emptyList(),
    val activeChatThreadId: Int? = null,
    val chatMessages: List<ChatMessage> = emptyList(),
    val chatUnreadCount: Int = 0,
    val pendingTargetTab: String? = null,
    val clockedInAt: String? = null,
    val darkTheme: Boolean? = null,
    val publicSubmitting: Boolean = false,
    val publicFormError: String? = null,
    val publicApplyResult: AdmissionRecord? = null,
    val publicContactSent: Boolean = false,
    val healthStatus: String? = null,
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
    private var chatStreamJob: Job? = null
    private val sseClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.SECONDS)
        .build()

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
            stopChatStream()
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
        val chatRes = runCatching { api.chatThreads() }.getOrNull()

        _uiState.update {
            it.copy(
                user = dash.user,
                tenant = dash.tenant,
                tenants = dash.tenants.ifEmpty { meta?.tenants.orEmpty() },
                classLevels = meta?.classLevels.orEmpty(),
                classArms = meta?.classArms.orEmpty(),
                classSummary = dash.classSummary,
                subjects = meta?.subjects.orEmpty().ifEmpty { scoresRes?.subjects.orEmpty() },
                waecScale = scoresRes?.waecScale.orEmpty().ifEmpty { meta?.waecScale.orEmpty() },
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
                chatThreads = chatRes?.data.orEmpty(),
                chatUnreadCount = chatRes?.totalUnread ?: 0,
            )
        }
        startChatStream()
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

    private suspend fun reloadChatThreads() {
        val chatRes = runCatching { api.chatThreads() }.getOrNull() ?: return
        _uiState.update {
            it.copy(
                chatThreads = chatRes.data,
                chatUnreadCount = chatRes.totalUnread,
            )
        }
    }

    fun openChatThread(threadId: Int) {
        _uiState.update { it.copy(activeChatThreadId = threadId, chatMessages = emptyList()) }
        viewModelScope.launch {
            runCatching { api.chatMessages(threadId) }.onSuccess { res ->
                _uiState.update { state ->
                    if (state.activeChatThreadId == threadId) {
                        state.copy(chatMessages = res.data)
                    } else state
                }
                reloadChatThreads()
            }
        }
    }

    fun closeChatThread() {
        _uiState.update { it.copy(activeChatThreadId = null, chatMessages = emptyList()) }
    }

    fun createChatThread(title: String, message: String) {
        viewModelScope.launch {
            try {
                val res = api.createChatThread(CreateChatThreadRequest(title = title, message = message))
                reloadChatThreads()
                openChatThread(res.data.id)
                reloadNotifications()
                _uiState.update { it.copy(toastMessage = "Conversation started") }
            } catch (_: Exception) {
                _uiState.update { it.copy(toastMessage = "Could not start chat") }
            }
        }
    }

    fun sendChatMessage(threadId: Int, body: String) {
        val clientId = UUID.randomUUID().toString()
        viewModelScope.launch {
            try {
                val res = api.sendChatMessage(threadId, SendChatMessageRequest(body = body, client_id = clientId))
                _uiState.update { state ->
                    val exists = state.chatMessages.any { it.id == res.data.id }
                    val updatedMsgs = if (state.activeChatThreadId == threadId && !exists) {
                        state.chatMessages + res.data
                    } else state.chatMessages
                    state.copy(chatMessages = updatedMsgs)
                }
                reloadChatThreads()
                reloadNotifications()
            } catch (_: Exception) {
                _uiState.update { it.copy(toastMessage = "Failed to send message") }
            }
        }
    }

    private fun startChatStream() {
        if (chatStreamJob?.isActive == true) return
        val token = sessionStore.token ?: return
        val url = "${BuildConfig.API_BASE_URL}api/chat/stream"
        chatStreamJob = viewModelScope.launch(Dispatchers.IO) {
            while (isActive && !sessionStore.token.isNullOrBlank()) {
                try {
                    val req = Request.Builder()
                        .url(url)
                        .header("Authorization", "Bearer $token")
                        .header("Accept", "text/event-stream")
                        .build()
                    sseClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) {
                            delay(5000)
                            return@use
                        }
                        val reader = BufferedReader(InputStreamReader(resp.body?.byteStream() ?: return@use))
                        var eventName = ""
                        var line: String?
                        while (isActive && reader.readLine().also { line = it } != null) {
                            val current = line.orEmpty()
                            when {
                                current.startsWith("event:") -> eventName = current.removePrefix("event:").trim()
                                current.startsWith("data:") -> {
                                    val jsonText = current.removePrefix("data:").trim()
                                    if (eventName == "chat:message" || eventName == "chat:thread") {
                                        handleIncomingChatEvent(eventName, jsonText)
                                    }
                                }
                            }
                        }
                    }
                } catch (_: Exception) {
                    delay(5000)
                }
            }
        }
    }

    private suspend fun handleIncomingChatEvent(eventName: String, jsonText: String) {
        val obj = runCatching { JSONObject(jsonText) }.getOrNull() ?: return
        val msgObj = obj.optJSONObject("message")
        val myId = _uiState.value.user?.id
        if (eventName == "chat:message" && msgObj != null) {
            val incoming = ChatMessage(
                id = msgObj.optInt("id"),
                thread_id = msgObj.optInt("thread_id"),
                sender_id = msgObj.optInt("sender_id"),
                sender_name = msgObj.optString("sender_name"),
                sender_role = msgObj.optString("sender_role"),
                body = msgObj.optString("body"),
                client_id = msgObj.optString("client_id").takeIf { it.isNotBlank() },
                created_at = msgObj.optString("created_at"),
            )
            _uiState.update { state ->
                val matchesActive = state.activeChatThreadId == incoming.thread_id
                val exists = state.chatMessages.any { it.id == incoming.id }
                state.copy(
                    chatMessages = if (matchesActive && !exists) state.chatMessages + incoming else state.chatMessages
                )
            }
            if (incoming.sender_id != myId) {
                notifyLocal(
                    channelId = NotificationHelper.CHANNEL_AGENT_CHAT,
                    title = "${incoming.sender_name} · ${obj.optString("threadTitle", "Partner chat")}",
                    body = incoming.body,
                    targetTab = "chat",
                )
            }
        } else if (eventName == "chat:thread") {
            val notifObj = obj.optJSONObject("notification")
            if (msgObj == null || msgObj.optInt("sender_id") != myId) {
                if (notifObj != null) {
                    notifyLocal(
                        channelId = NotificationHelper.CHANNEL_AGENT_CHAT,
                        title = notifObj.optString("title", "New partner chat"),
                        body = notifObj.optString("body", "New conversation started."),
                        targetTab = "chat",
                    )
                }
            }
        }
        reloadChatThreads()
        reloadNotifications()
    }

    private fun stopChatStream() {
        chatStreamJob?.cancel()
        chatStreamJob = null
    }

    override fun onCleared() {
        super.onCleared()
        stopChatStream()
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

    fun loadAttendanceForDate(date: String) {
        val clean = date.trim()
        if (!Regex("""\d{4}-\d{2}-\d{2}""").matches(clean)) {
            _uiState.update { it.copy(toastMessage = "Use date format YYYY-MM-DD") }
            return
        }
        viewModelScope.launch {
            try {
                val res = api.attendance(date = clean)
                _uiState.update {
                    it.copy(
                        attendanceDate = res.date,
                        attendanceRows = res.data,
                        stats = res.stats,
                        toastMessage = "Loaded register for ${res.date}",
                    )
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(toastMessage = "Could not load attendance for $clean") }
            }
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
                val invoiceNote = res.invoice?.let { " · Invoice ${it.ref}" }.orEmpty()
                _uiState.update {
                    it.copy(
                        students = listOf(res.data) + it.students,
                        toastMessage = "Enrolled ${res.data.first_name} ${res.data.last_name}$invoiceNote",
                    )
                }
                notifyLocal(
                    channelId = NotificationHelper.CHANNEL_ADMISSIONS,
                    title = "New student enrolled",
                    body = "${res.data.first_name} ${res.data.last_name} added to ${res.data.class_name}$invoiceNote.",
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

    fun loadPublicClasses() {
        viewModelScope.launch {
            runCatching { api.publicClasses() }.onSuccess { res ->
                _uiState.update { state ->
                    state.copy(
                        classLevels = res.data.ifEmpty { state.classLevels },
                        tenant = res.tenant ?: state.tenant,
                    )
                }
            }
        }
    }

    fun submitPublicApplication(
        applicantName: String,
        targetClass: String,
        guardianName: String,
        phone: String,
        email: String,
    ) {
        if (applicantName.isBlank() || targetClass.isBlank() || guardianName.isBlank() || phone.isBlank()) {
            _uiState.update { it.copy(publicFormError = "Please fill in applicant name, target class, guardian name, and phone.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(publicSubmitting = true, publicFormError = null, publicApplyResult = null) }
            try {
                val res = api.publicApply(
                    PublicApplyRequest(
                        applicant_name = applicantName.trim(),
                        target_class = targetClass.trim(),
                        guardian_name = guardianName.trim(),
                        phone = phone.trim(),
                        email = email.trim(),
                    )
                )
                _uiState.update { state ->
                    state.copy(
                        publicSubmitting = false,
                        publicApplyResult = res.data,
                        admissions = if (state.user != null) listOf(res.data) + state.admissions else state.admissions,
                        toastMessage = "Application submitted (${res.data.ref})",
                    )
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        publicSubmitting = false,
                        publicFormError = "Could not submit application. Please check your connection and try again.",
                    )
                }
            }
        }
    }

    fun submitPublicContact(name: String, email: String, message: String) {
        if (name.isBlank() || email.isBlank() || message.isBlank()) {
            _uiState.update { it.copy(publicFormError = "Please enter your name, email address, and message.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(publicSubmitting = true, publicFormError = null, publicContactSent = false) }
            try {
                api.publicContact(ContactRequest(name.trim(), email.trim(), message.trim()))
                _uiState.update {
                    it.copy(
                        publicSubmitting = false,
                        publicContactSent = true,
                        toastMessage = "Inquiry sent to EduCoreNG support",
                    )
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        publicSubmitting = false,
                        publicFormError = "Unable to send inquiry right now. Please try again.",
                    )
                }
            }
        }
    }

    fun clearPublicFeedback() {
        _uiState.update {
            it.copy(
                publicFormError = null,
                publicApplyResult = null,
                publicContactSent = false,
                publicSubmitting = false,
            )
        }
    }

    fun checkServerHealth() {
        viewModelScope.launch {
            _uiState.update { it.copy(healthStatus = "Checking...") }
            try {
                val res = api.health()
                val label = "Online · ${res.service} (${res.tenant.ifBlank { res.runtime }})"
                _uiState.update { it.copy(healthStatus = label, toastMessage = "Server is online") }
            } catch (_: Exception) {
                _uiState.update { it.copy(healthStatus = "Offline or unreachable", toastMessage = "Could not reach server") }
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
