package ng.educore.app.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.fragment.app.FragmentActivity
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
import ng.educore.app.core.security.BiometricAuthManager
import ng.educore.app.core.security.BiometricCapability
import ng.educore.app.core.security.BiometricDecryptedCredential
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Response
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val sessionStore = SessionStore(application)
    private val api = EduCoreApiClient.create(sessionStore)
    private val biometricManager = BiometricAuthManager(application)
    private var chatPollJob: Job? = null
    @Volatile
    private var isAppInForeground: Boolean = true
    @Volatile
    private var isQuietSyncRunning: Boolean = false
    private val seenNotificationIds = mutableSetOf<Int>()
    private var notificationsSeeded = false
    private var lastSyncedPushKey: String? = null
    private var sessionLoginId: String? = null
    private var sessionPassword: String? = null

    private val _uiState = MutableStateFlow(
        AppUiState(
            clockedInAt = sessionStore.clockedInAt,
            darkTheme = sessionStore.darkTheme,
            attendanceSession = defaultAttendanceSession(),
            waecScale = emptyList(),
            pendingFeeCheckout = sessionStore.pendingFeeReference?.let { ref ->
                PendingCheckout(type = "fee", invoiceId = sessionStore.pendingFeeInvoiceId, reference = ref)
            },
            pendingSubscriptionCheckout = sessionStore.pendingSubReference?.let { ref ->
                PendingCheckout(type = "subscription", invoiceId = sessionStore.pendingSubInvoiceId, reference = ref)
            },
            biometricCapability = biometricManager.getCapability(),
            biometricEnrollment = biometricManager.getEnrollmentMeta(),
            offlineDrafts = readOfflineDrafts(),
            timetableRemindersEnabled = sessionStore.timetableRemindersEnabled,
        )
    )
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    init {
        bootstrap()
    }

    private fun jsonBody(block: JSONObject.() -> Unit): RequestBody {
        val obj = JSONObject()
        obj.block()
        return obj.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
    }

    private fun parseJson(resp: Response<ResponseBody>): JSONObject? {
        val text = runCatching {
            if (resp.isSuccessful) resp.body()?.string() else resp.errorBody()?.string()
        }.getOrNull()?.trim().orEmpty()
        if (!text.startsWith("{")) return null
        return runCatching { JSONObject(text) }.getOrNull()
    }

    private fun extractServerMessage(resp: Response<ResponseBody>, fallback: String): String {
        val obj = parseJson(resp)
        val errorsObj = obj?.optJSONObject("errors")
        if (errorsObj != null) {
            val keys = errorsObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val arr = errorsObj.optJSONArray(k)
                val first = arr?.optString(0)?.takeIf { it.isNotBlank() }
                if (first != null) return first
            }
        }
        val msg = obj?.optString("message")?.takeIf { it.isNotBlank() && it != "Server Error" }
        return msg ?: fallback
    }

    private fun parseDoubleFlex(raw: Any?): Double {
        if (raw == null || raw == JSONObject.NULL) return 0.0
        if (raw is Number) return raw.toDouble()
        val s = raw.toString().replace(",", "").replace("₦", "").replace("%", "").trim()
        return s.toDoubleOrNull() ?: 0.0
    }

    private fun JSONObject.optCleanString(key: String, fallback: String = ""): String {
        if (isNull(key)) return fallback
        val v = optString(key, fallback)
        return if (v == "null" || v.isBlank()) fallback else v
    }

    private fun JSONObject.optLabelValue(vararg keys: String): String {
        for (key in keys) {
            if (!has(key) || isNull(key)) continue
            val raw = opt(key) ?: continue
            if (raw is JSONObject) {
                val n = raw.optCleanString("name")
                    .ifBlank { raw.optCleanString("title") }
                    .ifBlank { raw.optCleanString("label") }
                if (n.isNotBlank()) return n
            } else {
                val s = raw.toString().trim()
                if (s.startsWith("{")) {
                    val obj = runCatching { JSONObject(s) }.getOrNull()
                    val n = obj?.optCleanString("name").orEmpty()
                        .ifBlank { obj?.optCleanString("title").orEmpty() }
                        .ifBlank { obj?.optCleanString("label").orEmpty() }
                    if (n.isNotBlank()) return n
                } else if (s.isNotBlank() && s != "null") {
                    return s
                }
            }
        }
        return ""
    }

    private fun String.splitFullName(): Pair<String, String> {
        val parts = trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        return when {
            parts.isEmpty() -> "Student" to ""
            parts.size == 1 -> parts[0] to ""
            else -> parts.first() to parts.drop(1).joinToString(" ")
        }
    }

    private fun nativeDeviceKey(): String {
        val raw = runCatching {
            Settings.Secure.getString(getApplication<Application>().contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull().orEmpty()
        return raw.ifBlank { "android-${UUID.nameUUIDFromBytes(BuildConfig.APPLICATION_ID.toByteArray())}" }
    }

    private fun bootstrap() {
        viewModelScope.launch {
            val splashDelay = async { delay(1200) }
            val savedToken = sessionStore.token
            if (!savedToken.isNullOrBlank()) {
                try {
                    loadWorkspaceData()
                } catch (e: Exception) {
                    val msg = e.message.orEmpty()
                    val isAuthExpired = msg.contains("401") ||
                        msg.contains("403") ||
                        msg.contains("Session expired", ignoreCase = true) ||
                        msg.contains("Invalid agent session", ignoreCase = true)
                    if (isAuthExpired) {
                        sessionStore.clearAuth()
                        _uiState.update { it.copy(user = null, isOfflineMode = false) }
                    } else {
                        val restored = restoreOfflineSnapshot()
                        if (!restored) {
                            _uiState.update { it.copy(user = null, isOfflineMode = false) }
                        }
                    }
                }
            }
            checkAppUpdate()
            splashDelay.await()
            _uiState.update { it.copy(showSplash = false) }
        }
    }

    fun signIn(
        emailOrId: String,
        password: String,
        portalMode: String = "auto",
        fromBiometric: Boolean = false,
    ) {
        val cleanInput = emailOrId.trim()
        if (cleanInput.isEmpty() || password.isEmpty()) {
            _uiState.update { it.copy(authError = "Please enter your email or login ID and password.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, authError = null, authNotice = null) }
            try {
                if (portalMode == "agent") {
                    val agentResult = signInAgentPortal(cleanInput, password, "Invalid partner agent email or password.")
                    if (agentResult != null) {
                        _uiState.update { it.copy(isLoading = false, authError = agentResult) }
                    }
                    return@launch
                }

                // 1. Primary unified login for Superadmin, School Admin, Staff, Parents, Students (/api/v1/auth/login)
                val v1Resp = api.loginV1(jsonBody {
                    put("login_id", cleanInput)
                    put("password", password)
                    put("device", "Android")
                })

                if (v1Resp.isSuccessful) {
                    val body = parseJson(v1Resp)
                    val token = body?.optString("token").orEmpty()
                    val userObj = body?.optJSONObject("user")
                    if (token.isBlank() || userObj == null) {
                        _uiState.update {
                            it.copy(isLoading = false, authError = "Unexpected response from server. Please try again.")
                        }
                        return@launch
                    }

                    sessionStore.authMode = SessionStore.MODE_API_V1
                    sessionStore.token = token
                    sessionStore.agentCsrf = null
                    sessionStore.agentEmail = null

                    val user = parseApiUser(userObj)
                    val tenant = parseSchoolInfo(body.optJSONObject("school"))
                    val roleGroup = user.roleGroup()
                    val capability = biometricManager.getCapability()
                    val isEligible = biometricManager.isEligibleRoleGroup(roleGroup)
                    if (isEligible) {
                        sessionLoginId = cleanInput
                        sessionPassword = password
                    } else {
                        sessionLoginId = null
                        sessionPassword = null
                    }
                    val shouldOfferBiometricEnroll = !fromBiometric &&
                        isEligible &&
                        capability == BiometricCapability.AVAILABLE &&
                        !biometricManager.isEnrolledForUser(user.id)

                    _uiState.update {
                        it.copy(
                            user = user,
                            tenant = tenant,
                            biometricCapability = capability,
                            biometricEnrollment = biometricManager.getEnrollmentMeta(),
                        )
                    }

                    loadWorkspaceData()
                    registerFcmTokenIfAvailable(getApplication())
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            showBiometricEnrollPrompt = shouldOfferBiometricEnroll,
                            toastMessage = "Welcome, ${user.name}",
                        )
                    }
                    return@launch
                }

                val v1Code = v1Resp.code()
                val v1Message = extractServerMessage(v1Resp, "Invalid login credentials.")

                if (fromBiometric && (v1Code == 401 || v1Code == 403)) {
                    val err = if (v1Code == 403) {
                        v1Message
                    } else {
                        "Your password may have changed. Sign in with your password once to update your saved biometric login."
                    }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            authError = err,
                            biometricEnrollment = biometricManager.getEnrollmentMeta(),
                        )
                    }
                    return@launch
                }

                // 403 means account exists but is deactivated / school suspended / employment ended
                if (v1Code == 403) {
                    _uiState.update { it.copy(isLoading = false, authError = v1Message) }
                    return@launch
                }

                // 2. Fallback to Agent Portal login (/agent/portal/login) when logging in with an email
                if (cleanInput.contains("@") && (v1Code == 422 || v1Code == 401 || v1Code == 404)) {
                    val agentErr = signInAgentPortal(cleanInput, password, v1Message)
                    if (agentErr == null) return@launch
                    _uiState.update { it.copy(isLoading = false, authError = agentErr) }
                    return@launch
                }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        authError = if (v1Code == 404) {
                            "Sign-in endpoint unavailable. Please update the app or verify server address."
                        } else {
                            v1Message
                        },
                    )
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        authError = "Unable to reach the server. Check your internet connection and try again.",
                    )
                }
            }
        }
    }

    fun refreshBiometricStatus() {
        _uiState.update {
            it.copy(
                biometricCapability = biometricManager.getCapability(),
                biometricEnrollment = biometricManager.getEnrollmentMeta(),
            )
        }
    }

    fun hasSessionBiometricCredentials(): Boolean {
        return !sessionLoginId.isNullOrBlank() && !sessionPassword.isNullOrBlank()
    }

    fun dismissBiometricEnrollPrompt() {
        _uiState.update { it.copy(showBiometricEnrollPrompt = false) }
    }

    fun clearBiometricPasswordError() {
        _uiState.update { it.copy(biometricPasswordError = null, isVerifyingBiometricPassword = false) }
    }

    fun enrollBiometricWithSessionCredentials(activity: FragmentActivity) {
        val user = _uiState.value.user ?: return
        val loginId = sessionLoginId
        val password = sessionPassword
        _uiState.update { it.copy(showBiometricEnrollPrompt = false) }
        if (loginId.isNullOrBlank() || password.isNullOrBlank()) {
            _uiState.update { it.copy(toastMessage = "Please confirm your password in Profile settings to enable biometric sign-in.") }
            return
        }
        val group = user.roleGroup()
        val roleLabel = when (group) {
            "student" -> "Student"
            "parent" -> "Parent"
            else -> _uiState.value.staffRoleLabel()
        }
        biometricManager.promptForEnrollment(
            activity = activity,
            userId = user.id,
            displayName = user.name,
            roleGroup = group,
            roleLabel = roleLabel,
            loginId = loginId,
            password = password,
            onSuccess = { meta ->
                _uiState.update {
                    it.copy(
                        biometricCapability = biometricManager.getCapability(),
                        biometricEnrollment = meta,
                        toastMessage = "Biometric sign-in enabled",
                    )
                }
            },
            onError = { msg ->
                _uiState.update { it.copy(toastMessage = msg) }
            },
        )
    }

    fun verifyPasswordAndEnrollBiometric(
        activity: FragmentActivity,
        loginIdInput: String,
        passwordInput: String,
        onVerified: () -> Unit,
    ) {
        val user = _uiState.value.user ?: return
        val group = user.roleGroup()
        if (!biometricManager.isEligibleRoleGroup(group)) {
            _uiState.update { it.copy(biometricPasswordError = "Biometric sign-in is available for school portal accounts only.") }
            return
        }
        val cleanLoginId = loginIdInput.trim()
        if (cleanLoginId.isEmpty() || passwordInput.isEmpty()) {
            _uiState.update { it.copy(biometricPasswordError = "Enter your login ID/email and password.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isVerifyingBiometricPassword = true, biometricPasswordError = null) }
            try {
                val resp = api.loginV1(jsonBody {
                    put("login_id", cleanLoginId)
                    put("password", passwordInput)
                    put("device", "Android")
                })
                if (!resp.isSuccessful) {
                    val msg = extractServerMessage(resp, "Incorrect password. Please try again.")
                    _uiState.update { it.copy(isVerifyingBiometricPassword = false, biometricPasswordError = msg) }
                    return@launch
                }
                val body = parseJson(resp)
                val token = body?.optString("token").orEmpty()
                val verifiedUserId = body?.optJSONObject("user")?.optInt("id", 0) ?: 0
                if (verifiedUserId != 0 && verifiedUserId != user.id) {
                    _uiState.update {
                        it.copy(
                            isVerifyingBiometricPassword = false,
                            biometricPasswordError = "Entered credentials belong to a different account.",
                        )
                    }
                    return@launch
                }
                if (token.isNotBlank()) {
                    sessionStore.token = token
                }
                sessionLoginId = cleanLoginId
                sessionPassword = passwordInput
                _uiState.update { it.copy(isVerifyingBiometricPassword = false, biometricPasswordError = null) }
                onVerified()
                enrollBiometricWithSessionCredentials(activity)
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isVerifyingBiometricPassword = false,
                        biometricPasswordError = "Could not verify password. Check your connection and try again.",
                    )
                }
            }
        }
    }

    fun disableBiometricLogin() {
        biometricManager.clearEnrollment()
        _uiState.update {
            it.copy(
                biometricCapability = biometricManager.getCapability(),
                biometricEnrollment = biometricManager.getEnrollmentMeta(),
                showBiometricEnrollPrompt = false,
                toastMessage = "Biometric sign-in disabled",
            )
        }
    }

    fun triggerBiometricLogin(activity: FragmentActivity) {
        _uiState.update { it.copy(authError = null, authNotice = null) }
        biometricManager.promptForLogin(
            activity = activity,
            onSuccess = { cred: BiometricDecryptedCredential ->
                signIn(
                    emailOrId = cred.loginId,
                    password = cred.password,
                    portalMode = cred.portalMode,
                    fromBiometric = true,
                )
            },
            onKeyInvalidated = { msg ->
                _uiState.update {
                    it.copy(
                        biometricCapability = biometricManager.getCapability(),
                        biometricEnrollment = biometricManager.getEnrollmentMeta(),
                        authError = msg,
                    )
                }
            },
            onError = { msg ->
                _uiState.update { it.copy(authError = msg) }
            },
        )
    }

    fun removeSavedBiometricAccount() {
        biometricManager.clearEnrollment()
        _uiState.update {
            it.copy(
                biometricCapability = biometricManager.getCapability(),
                biometricEnrollment = biometricManager.getEnrollmentMeta(),
                authError = null,
                authNotice = "Saved biometric sign-in removed from this device.",
            )
        }
    }

    private suspend fun signInAgentPortal(email: String, password: String, fallbackErr: String): String? {
        val csrfPage = api.agentLoginPage()
        val csrfJson = parseJson(csrfPage)
        val csrf = csrfJson?.optString("csrf").orEmpty()
        if (!csrfPage.isSuccessful || csrf.isBlank()) {
            return "Partner Agent sign-in is temporarily unavailable."
        }
        sessionStore.agentCsrf = csrf
        val agentResp = api.agentLogin(email, password)
        if (agentResp.isSuccessful) {
            val agentJson = parseJson(agentResp)
            val newCsrf = agentJson?.optString("csrf")?.takeIf { it.isNotBlank() } ?: csrf
            val agentId = agentJson?.optInt("agent_id", 1) ?: 1

            sessionStore.authMode = SessionStore.MODE_AGENT
            sessionStore.agentCsrf = newCsrf
            sessionStore.agentEmail = email
            sessionStore.token = SessionStore.MODE_AGENT
            sessionStore.lastPortalRole = "agent"

            val provisionalUser = UserProfile(
                id = agentId,
                name = email.substringBefore("@"),
                email = email,
                role = "agent",
                role_key = "agent",
                portal = "agent",
                title = "Partner Referral Agent",
            )
            _uiState.update { it.copy(user = provisionalUser) }
            loadWorkspaceData()
            registerFcmTokenIfAvailable(getApplication())
            val resolvedName = _uiState.value.user?.name ?: provisionalUser.name
            _uiState.update { it.copy(isLoading = false, toastMessage = "Welcome, $resolvedName") }
            return null
        }
        return extractServerMessage(agentResp, fallbackErr)
    }

    fun forgotPassword(email: String) {
        val clean = email.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, authError = null, authNotice = null) }
            try {
                val resp = api.forgotPasswordV1(jsonBody { put("email", clean) })
                runCatching {
                    val page = api.agentForgotPage()
                    val csrf = parseJson(page)?.optString("csrf").orEmpty()
                    if (csrf.isNotBlank()) {
                        sessionStore.agentCsrf = csrf
                        api.agentForgot(clean)
                    }
                }
                val msg = extractServerMessage(
                    resp,
                    "If that email is registered, a password reset link has been sent."
                )
                _uiState.update { it.copy(isLoading = false, authNotice = msg) }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        authError = "Unable to send reset request right now. Check your connection.",
                    )
                }
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            stopChatPolling()
            val savedFcm = sessionStore.fcmToken
            val mode = sessionStore.authMode
            if (!savedFcm.isNullOrBlank()) {
                runCatching {
                    if (mode == SessionStore.MODE_AGENT) {
                        api.unregisterAgentChatPush(token = savedFcm, nativeKey = nativeDeviceKey())
                    } else {
                        api.unregisterPushToken(jsonBody {
                            put("token", savedFcm)
                            put("platform", "android")
                        })
                    }
                }
            }
            runCatching {
                if (mode == SessionStore.MODE_AGENT) api.agentLogout() else api.logoutV1()
            }
            sessionStore.clearAuth()
            sessionLoginId = null
            sessionPassword = null
            seenNotificationIds.clear()
            notificationsSeeded = false
            lastSyncedPushKey = null
            _uiState.update {
                AppUiState(
                    showSplash = false,
                    darkTheme = it.darkTheme,
                    clockedInAt = null,
                    attendanceSession = defaultAttendanceSession(),
                    waecScale = emptyList(),
                    biometricCapability = biometricManager.getCapability(),
                    biometricEnrollment = biometricManager.getEnrollmentMeta(),
                )
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            try {
                loadWorkspaceData()
                _uiState.update { it.copy(isOfflineMode = false, toastMessage = "Data synced") }
            } catch (e: Exception) {
                val msg = e.message.orEmpty()
                if (msg.contains("401") || msg.contains("403")) {
                    sessionStore.clearAuth()
                    _uiState.update { it.copy(user = null, isOfflineMode = false, authError = "Session expired. Please sign in again.") }
                } else {
                    _uiState.update {
                        it.copy(
                            isOfflineMode = it.user != null,
                            toastMessage = if (it.user != null) "Offline mode — showing last synced data" else "Could not refresh right now",
                        )
                    }
                }
            } finally {
                _uiState.update { it.copy(isRefreshing = false) }
            }
        }
    }

    fun setAppInForeground(inForeground: Boolean) {
        isAppInForeground = inForeground
    }

    fun refreshQuietly() {
        if (sessionStore.token.isNullOrBlank() || isQuietSyncRunning) return
        viewModelScope.launch(Dispatchers.IO) {
            isQuietSyncRunning = true
            try {
                if (_uiState.value.offlineDrafts.isNotEmpty()) {
                    runCatching { syncOfflineDraftsInternal(silent = true) }
                }
                runCatching { loadWorkspaceData() }
            } finally {
                isQuietSyncRunning = false
            }
        }
    }

    private suspend fun loadWorkspaceData() {
        if (sessionStore.authMode == SessionStore.MODE_AGENT) {
            loadAgentWorkspace()
        } else {
            loadV1Workspace()
        }
        val now = System.currentTimeMillis()
        _uiState.update { it.copy(isOfflineMode = false, lastSyncedAtMillis = now) }
        saveOfflineSnapshot(_uiState.value, now)
    }

    private suspend fun loadAgentWorkspace() {
        val dashResp = api.agentDashboard()
        if (!dashResp.isSuccessful) {
            throw IllegalStateException("Agent session expired (${dashResp.code()})")
        }
        val dash = parseJson(dashResp) ?: throw IllegalStateException("Invalid agent session")
        dash.optCleanString("csrf").takeIf { it.isNotBlank() }?.let { sessionStore.agentCsrf = it }
        val schoolsJson = runCatching { parseJson(api.agentSchools()) }.getOrNull()
        val earningsJson = runCatching { parseJson(api.agentEarnings()) }.getOrNull()
        val noticesJson = runCatching { parseJson(api.agentMessages()) }.getOrNull()
        val profileJson = runCatching { parseJson(api.agentProfile()) }.getOrNull()
        profileJson?.optCleanString("csrf")?.takeIf { it.isNotBlank() }?.let { sessionStore.agentCsrf = it }
        val privateChat = runCatching { parseJson(api.agentChatPrivate()) }.getOrNull()
        val groupChat = runCatching { parseJson(api.agentChatGroup()) }.getOrNull()

        val name = dash.optCleanString("name").ifBlank {
            profileJson?.optCleanString("name").orEmpty().ifBlank {
                sessionStore.agentEmail?.substringBefore("@") ?: "Agent"
            }
        }
        val email = profileJson?.optCleanString("email").orEmpty().ifBlank { sessionStore.agentEmail.orEmpty() }
        val agentPhone = profileJson?.optCleanString("phone").orEmpty()
        val stateLocation = profileJson?.optCleanString("state").orEmpty()
            .ifBlank { profileJson?.optCleanString("location").orEmpty() }
            .ifBlank { profileJson?.optCleanString("state_location").orEmpty() }
        val bankName = profileJson?.optCleanString("bank_name").orEmpty()
        val accountNumber = profileJson?.optCleanString("account_number").orEmpty()
        val accountName = profileJson?.optCleanString("account_name").orEmpty()
            .ifBlank { profileJson?.optCleanString("account_holder").orEmpty() }
        val commissionRate = profileJson?.optCleanString("commission_rate", "15%").orEmpty().ifBlank { "15%" }
        val referralUrl = dash.optCleanString("referral")
        val referralCode = profileJson?.optCleanString("referral_code").orEmpty()
            .ifBlank { referralUrl.substringAfterLast("/").substringAfterLast("=") }
            .ifBlank { "PARTNER" }
        val totalEarned = parseDoubleFlex(dash.opt("total_earned"))
        val unpaid = parseDoubleFlex(dash.opt("unpaid"))
        val paidOut = parseDoubleFlex(
            earningsJson?.opt("paid_out")
                ?: dash.opt("paid_out")
                ?: (totalEarned - unpaid).coerceAtLeast(0.0)
        )
        val totalSchools = dash.optInt("total_schools", 0)
        val approved = dash.optInt("approved", 0)
        val conversionRate = if (totalSchools > 0) ((approved * 100) / totalSchools) else 0

        val resolvedAgentId = profileJson?.optInt("id")?.takeIf { it > 0 }
            ?: dash.optInt("id").takeIf { it > 0 }
            ?: _uiState.value.user?.id?.takeIf { it > 0 }
            ?: 1

        val transactions = mutableListOf<AgentTransaction>()
        val earningsArr = earningsJson?.optJSONArray("commissions")
            ?: earningsJson?.optJSONArray("items")
            ?: JSONArray()
        for (i in 0 until earningsArr.length()) {
            val row = earningsArr.optJSONObject(i) ?: continue
            val detail = row.optCleanString("detail")
            val rowType = row.optCleanString("type").lowercase()
            if (rowType == "payout") continue
            transactions.add(
                AgentTransaction(
                    id = row.optCleanString("id", "COM-${i + 1}"),
                    school = row.optCleanString("school", row.optCleanString("title", "Commission")),
                    amount = parseDoubleFlex(row.opt("commission").takeIf { it != null && it != JSONObject.NULL }
                        ?: row.opt("amount").takeIf { it != null && it != JSONObject.NULL }
                        ?: detail),
                    status = row.optCleanString("status").ifBlank {
                        if (detail.contains("paid", ignoreCase = true) || detail.contains("settled", ignoreCase = true)) "paid" else "pending"
                    },
                    date = row.optCleanString("date", detail),
                    saleAmount = parseDoubleFlex(row.opt("sale_amount").takeIf { it != null && it != JSONObject.NULL } ?: 0.0),
                    plan = row.optCleanString("plan"),
                    bank = row.optCleanString("bank"),
                )
            )
        }

        val payoutsList = mutableListOf<AgentPayoutItem>()
        val payoutsArr = earningsJson?.optJSONArray("payouts") ?: JSONArray()
        for (i in 0 until payoutsArr.length()) {
            val row = payoutsArr.optJSONObject(i) ?: continue
            payoutsList.add(
                AgentPayoutItem(
                    id = row.optCleanString("id", "PAY-${i + 1}"),
                    date = row.optCleanString("date", row.optCleanString("paid_at", row.optCleanString("detail"))),
                    amount = parseDoubleFlex(row.opt("amount")),
                    bank = row.optCleanString("bank", row.optCleanString("bank_name")),
                    status = row.optCleanString("status", "paid"),
                )
            )
        }
        val recordedPayouts = earningsJson?.optInt("recorded_payouts", payoutsList.size)
            ?: dash.optInt("recorded_payouts", payoutsList.size)

        val referralsList = mutableListOf<AgentReferralItem>()
        val tenantsList = mutableListOf<TenantInfo>()
        val schoolsArr = schoolsJson?.optJSONArray("items")
            ?: schoolsJson?.optJSONArray("referrals")
            ?: schoolsJson?.optJSONArray("data")
            ?: JSONArray()
        for (i in 0 until schoolsArr.length()) {
            val row = schoolsArr.optJSONObject(i) ?: continue
            val detail = row.optCleanString("detail", "")
            val schoolName = row.optCleanString("school", row.optCleanString("title", row.optCleanString("name", "School")))
            val refStatus = row.optCleanString("status").ifBlank {
                when {
                    detail.contains("active", ignoreCase = true) || detail.contains("approved", ignoreCase = true) || detail.contains("paid", ignoreCase = true) -> "active"
                    detail.contains("suspend", ignoreCase = true) || detail.contains("reject", ignoreCase = true) -> "suspended"
                    else -> "pending"
                }
            }
            val refDate = row.optCleanString("date", row.optCleanString("created_at", detail))
            val refPlan = row.optCleanString("plan")
            val refSale = parseDoubleFlex(row.opt("sale_amount").takeIf { it != null && it != JSONObject.NULL } ?: 0.0)
            referralsList.add(
                AgentReferralItem(
                    id = row.optInt("id", i + 1),
                    schoolName = schoolName,
                    date = refDate,
                    plan = refPlan,
                    saleAmount = refSale,
                    status = refStatus,
                )
            )
            tenantsList.add(
                TenantInfo(
                    id = row.optInt("id", i + 1),
                    name = schoolName,
                    subdomain = row.optCleanString("slug", "school"),
                    address = detail,
                    students_capacity = row.optInt("students_count", 0),
                    status = refStatus,
                )
            )
        }

        val announcements = mutableListOf<AnnouncementItem>()
        val notifications = mutableListOf<NotificationItem>()
        val agentReadNoticeIds = sessionStore.getReadNoticeIds("agent_$resolvedAgentId")
        val noticesArr = noticesJson?.optJSONArray("items") ?: JSONArray()
        for (i in 0 until noticesArr.length()) {
            val row = noticesArr.optJSONObject(i) ?: continue
            val title = row.optCleanString("title", "EduCoreNG Update")
            val detail = row.optCleanString("detail", row.optCleanString("body"))
            val id = row.optInt("id", i + 1)
            val serverRead = row.optBoolean("is_read", row.optBoolean("read", false))
            val isReadFinal = serverRead || id in agentReadNoticeIds
            announcements.add(
                AnnouncementItem(
                    id = id,
                    title = title,
                    body = detail,
                    audience = "Partners",
                    author = "EduCoreNG",
                    date = row.optCleanString("time", row.optCleanString("created_at")),
                    isRead = isReadFinal,
                )
            )
            notifications.add(
                NotificationItem(
                    id = id,
                    title = title,
                    body = detail,
                    channel = NotificationHelper.CHANNEL_NOTICES,
                    target_tab = "notices",
                    read = isReadFinal,
                    created_at = row.optCleanString("time", row.optCleanString("created_at")),
                )
            )
        }

        val privateUnread = dash.optInt("chat_private_unread", 0)
        val groupUnread = dash.optInt("chat_group_unread", 0)
        val threads = listOf(
            buildAgentThread(-1, "Superadmin team", "Private conversation", "agent/portal/chat/private", privateChat, privateUnread),
            buildAgentThread(-2, "Agent Community", "Group conversation", "agent/portal/chat/group", groupChat, groupUnread),
        )

        val currentUser = _uiState.value.user ?: UserProfile(
            id = resolvedAgentId,
            name = name,
            email = email,
            role = "agent",
            role_key = "agent",
            portal = "agent",
            title = "Partner Referral Agent",
        )

        val roleFilteredNotifications = notifications.filter {
            NotificationHelper.isChannelAllowedForRole("agent", it.channel)
        }
        val prevUnreadChat = _uiState.value.chatUnreadCount
        val nextUnreadChat = privateUnread + groupUnread
        if (!notificationsSeeded) {
            seenNotificationIds.addAll(roleFilteredNotifications.map { it.id })
            notificationsSeeded = true
        } else {
            val newlyArrived = roleFilteredNotifications.filter { !it.read && it.id !in seenNotificationIds }
            newlyArrived.take(2).forEach { item ->
                notifyLocal(
                    channelId = item.channel,
                    title = item.title.ifBlank { "EduCoreNG Partner Update" },
                    body = item.body.ifBlank { "You have a new partner announcement." },
                    targetTab = item.target_tab.ifBlank { "notices" },
                )
            }
            seenNotificationIds.addAll(roleFilteredNotifications.map { it.id })
            if (nextUnreadChat > prevUnreadChat) {
                val targetThread = when {
                    privateUnread > (_uiState.value.chatThreads.find { it.id == -1 }?.unread_count ?: 0) -> -1
                    groupUnread > (_uiState.value.chatThreads.find { it.id == -2 }?.unread_count ?: 0) -> -2
                    else -> -1
                }
                notifyLocal(
                    channelId = NotificationHelper.CHANNEL_AGENT_CHAT,
                    title = "New partner chat message",
                    body = "You have $nextUnreadChat unread message(s) in Partner Chat.",
                    targetTab = "chat",
                    targetThreadId = targetThread,
                )
            }
        }

        sessionStore.lastPortalRole = "agent"
        _uiState.update { state ->
            val activeMsgs = when (state.activeChatThreadId) {
                -1 -> parsePortalChatMessages(-1, privateChat)
                -2 -> parsePortalChatMessages(-2, groupChat)
                else -> state.chatMessages
            }
            state.copy(
                user = currentUser.copy(
                    id = resolvedAgentId,
                    name = name,
                    email = email,
                    phone = agentPhone.ifBlank { currentUser.phone },
                    role = "agent",
                    role_key = "agent",
                    portal = "agent",
                    title = "Partner Referral Agent",
                    referral_code = referralCode,
                ),
                tenant = TenantInfo(id = 0, name = "EduCoreNG Partner Portal", subdomain = "agent", status = "active"),
                tenants = tenantsList,
                announcements = announcements,
                notifications = roleFilteredNotifications,
                unreadCount = roleFilteredNotifications.count { !it.read },
                agentSummary = AgentSummaryResponse(
                    referralCode = referralCode,
                    referralUrl = referralUrl,
                    availableCommission = totalEarned,
                    pendingCommission = unpaid,
                    activeSchools = approved,
                    conversionRate = conversionRate,
                    totalSchools = maxOf(totalSchools, referralsList.size),
                    approvedReferrals = approved,
                    paidOut = paidOut,
                    recordedPayouts = recordedPayouts,
                    phone = agentPhone,
                    stateLocation = stateLocation,
                    bankName = bankName,
                    accountNumber = accountNumber,
                    accountName = accountName,
                    commissionRate = commissionRate,
                    transactions = transactions,
                    referrals = referralsList,
                    payouts = payoutsList,
                ),
                chatThreads = threads,
                chatMessages = activeMsgs,
                chatUnreadCount = nextUnreadChat,
            )
        }
        startChatPolling()
    }

    private suspend fun loadV1Workspace() {
        val bootResp = api.bootstrap()
        if (bootResp.code() == 401 || bootResp.code() == 403) {
            throw IllegalStateException("Session expired (${bootResp.code()})")
        }
        val bootJson = parseJson(bootResp)

        val dashResp = api.dashboard()
        if (dashResp.code() == 401 || dashResp.code() == 403) {
            throw IllegalStateException("Session expired (${dashResp.code()})")
        }
        val dashJson = parseJson(dashResp)

        val userObj = bootJson?.optJSONObject("user")
        var resolvedUser = if (userObj != null) {
            parseApiUser(userObj)
        } else {
            _uiState.value.user ?: throw IllegalStateException("User profile unavailable")
        }

        val profileJson = runCatching { parseJson(api.profile()) }.getOrNull()
        if (profileJson != null) {
            resolvedUser = mergeProfileIntoUser(resolvedUser, profileJson)
        }

        val activePortalRole = resolvedUser.portalRole()
        sessionStore.lastPortalRole = activePortalRole

        val schoolObj = bootJson?.optJSONObject("school")
        val academicObj = bootJson?.optJSONObject("academic")
        val accessObj = bootJson?.optJSONObject("access")
        val profileSchool = profileJson?.optJSONObject("school") ?: profileJson?.optJSONObject("tenant")
        val baseTenant = parseSchoolInfo(schoolObj ?: profileSchool, academicObj, accessObj)

        val roleGroup = resolvedUser.roleGroup()
        val userReadKey = "${activePortalRole}_${resolvedUser.id}"
        val readNoticeIds = sessionStore.getReadNoticeIds(userReadKey)
        val readMessageIds = sessionStore.getReadMessageIds(userReadKey)
        val defaultAttDate = _uiState.value.attendanceDate.ifBlank {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        }
        val defaultAttSession = _uiState.value.attendanceSession.ifBlank { defaultAttendanceSession() }

        var nextState = _uiState.value.copy(
            user = resolvedUser,
            tenant = baseTenant,
            students = emptyList(),
            classSummary = emptyList(),
            classLevels = emptyList(),
            classArms = emptyList(),
            classArmOptions = emptyList(),
            subjects = emptyList(),
            waecScale = parseGradingScale(bootJson),
            fees = emptyList(),
            admissions = emptyList(),
            timetable = emptyList(),
            examTimetable = emptyList(),
            dutyTimetable = emptyList(),
            calendarEvents = emptyList(),
            announcements = emptyList(),
            messages = emptyList(),
            staffAttendanceRecords = emptyList(),
            staffAttendanceToday = null,
            staffAttendanceOverview = emptyList(),
            notifications = emptyList(),
            unreadCount = 0,
            attendanceRows = emptyList(),
            attendanceDate = defaultAttDate,
            attendanceSession = defaultAttSession,
            attendanceVersion = null,
            activeClassArmId = null,
            scores = emptyList(),
            scoreAssignments = emptyList(),
            scoreAssessments = emptyList(),
            scoreTemplateName = "",
            activeScoreClassId = null,
            activeScoreSubjectId = null,
            activeScoreTermId = null,
            activeScoreVersion = null,
            chatThreads = emptyList(),
            platformAgents = emptyList(),
            chatUnreadCount = 0,
            stats = DashboardStats(),
            staffLastNetPay = null,
            staffPayslipsAvailable = null,
            staffPayslips = emptyList(),
            staffWeeklyPeriods = null,
            staffNoticesCount = null,
            adminNewStaffThisTerm = null,
            adminOpenRiskFlags = 0,
            adminAttendanceRecordedToday = null,
            adminEnrolmentTrend = emptyList(),
            staffDirectory = emptyList(),
            feeTransactions = emptyList(),
            subscriptionSummary = null,
            subscriptionGateways = emptyList(),
            subscriptionInvoices = emptyList(),
            subscriptionAttempts = emptyList(),
            platformBillingOverview = null,
            platformMetrics = null,
            clockedInAt = sessionStore.clockedInAt,
        )

        nextState = parseDashboardMetricsIntoState(nextState, dashJson, readNoticeIds)
        nextState = loadSharedCommunications(nextState, activePortalRole, roleGroup, readNoticeIds, readMessageIds)

        nextState = when (roleGroup) {
            "super_admin" -> loadSuperAdminWorkspace(nextState, readNoticeIds)
            "parent" -> loadParentWorkspace(nextState, readNoticeIds)
            "student" -> loadStudentWorkspace(nextState, resolvedUser)
            else -> loadSchoolAdminAndStaffWorkspace(nextState, resolvedUser)
        }

        _uiState.value = nextState.copy(
            clockedInAt = sessionStore.clockedInAt,
            offlineDrafts = readOfflineDrafts(),
            availableUpdate = _uiState.value.availableUpdate,
            timetableRemindersEnabled = sessionStore.timetableRemindersEnabled,
            isOfflineMode = false,
        )

        if (roleGroup == "parent" || roleGroup == "student") {
            evaluateSmartAlerts(nextState)
        }
        if (sessionStore.timetableRemindersEnabled) {
            evaluateTimetableAlerts(_uiState.value)
        }
        checkAppUpdate()
        startChatPolling()
    }

    private fun parseDashboardMetricsIntoState(
        base: AppUiState,
        dashJson: JSONObject?,
        readNoticeIds: Set<Int>,
    ): AppUiState {
        if (dashJson == null) return base
        val metricsArr = dashJson.optJSONArray("metrics") ?: JSONArray()
        var studentsCnt = 0
        var staffCnt = 0
        var attRate = 0.0
        var pendingAdm = 0
        var collected = 0.0
        var invoiced = 0.0
        var outstanding = 0.0
        var staffLastNetPay = base.staffLastNetPay
        var staffPayslipsAvailable = base.staffPayslipsAvailable
        var staffWeeklyPeriods = base.staffWeeklyPeriods
        var staffNoticesCount = base.staffNoticesCount

        for (i in 0 until metricsArr.length()) {
            val m = metricsArr.optJSONObject(i) ?: continue
            val key = m.optString("key").lowercase()
            val label = m.optString("label").lowercase()
            val v = parseDoubleFlex(m.optString("display_value").ifBlank { m.optString("value") })
            when (key) {
                "students", "children" -> studentsCnt = v.toInt()
                "staff" -> staffCnt = v.toInt()
                "schools" -> {}
                "attendance_rate" -> attRate = v
                "pending_admissions" -> pendingAdm = v.toInt()
                "collected", "monthly_revenue" -> collected = v
                "billed" -> invoiced = v
                "outstanding" -> outstanding = v
                "last_net_pay", "net_pay", "salary", "latest_net_pay" -> staffLastNetPay = v
                "payslips", "payslips_available", "payslips_count" -> staffPayslipsAvailable = v.toInt()
                "weekly_periods", "periods", "timetable_periods" -> staffWeeklyPeriods = v.toInt()
                "notices", "announcements", "notices_count" -> staffNoticesCount = v.toInt()
                else -> when {
                    label.contains("net pay") -> staffLastNetPay = v
                    label.contains("payslip") -> staffPayslipsAvailable = v.toInt()
                    label.contains("weekly period") -> staffWeeklyPeriods = v.toInt()
                    label.contains("notice") -> staffNoticesCount = v.toInt()
                }
            }
        }

        var announcements = base.announcements
        val sectionsArr = dashJson.optJSONArray("sections") ?: JSONArray()
        for (s in 0 until sectionsArr.length()) {
            val sec = sectionsArr.optJSONObject(s) ?: continue
            if (sec.optString("key") == "announcements") {
                val items = sec.optJSONArray("items") ?: JSONArray()
                val parsed = mutableListOf<AnnouncementItem>()
                for (j in 0 until items.length()) {
                    val it = items.optJSONObject(j) ?: continue
                    val nId = it.optString("id").toIntOrNull() ?: (j + 1)
                    val serverRead = it.optBoolean("is_read", it.optBoolean("read", false))
                    parsed.add(
                        AnnouncementItem(
                            id = nId,
                            title = it.optString("title"),
                            body = it.optString("subtitle").ifBlank { it.optString("supporting_text") },
                            audience = "School",
                            author = "Admin",
                            date = it.optString("timestamp"),
                            isRead = serverRead || nId in readNoticeIds,
                        )
                    )
                }
                if (parsed.isNotEmpty()) announcements = parsed
            }
        }

        return base.copy(
            stats = base.stats.copy(
                activeStudents = studentsCnt,
                totalStaff = staffCnt,
                attendanceRate = attRate,
                pendingAdmissions = pendingAdm,
                totalCollected = collected,
                totalInvoiced = invoiced,
                totalOutstanding = outstanding,
                collectionRate = if (invoiced > 0) ((collected / invoiced) * 100.0) else 0.0,
            ),
            staffLastNetPay = staffLastNetPay,
            staffPayslipsAvailable = staffPayslipsAvailable,
            staffWeeklyPeriods = staffWeeklyPeriods,
            staffNoticesCount = staffNoticesCount,
            announcements = announcements,
        )
    }

    private suspend fun loadSharedCommunications(
        base: AppUiState,
        activePortalRole: String,
        roleGroup: String,
        readNoticeIds: Set<Int>,
        readMessageIds: Set<Int>,
    ): AppUiState {
        var next = base
        val notifJson = runCatching { parseJson(api.notifications()) }.getOrNull()
        if (notifJson != null) {
            val arr = notifJson.optJSONArray("notifications") ?: notifJson.optJSONArray("data") ?: JSONArray()
            val parsedNotifs = (0 until arr.length()).mapNotNull { idx ->
                val o = arr.optJSONObject(idx) ?: return@mapNotNull null
                val deep = o.optJSONObject("deep_link")
                val deepType = deep?.optCleanString("type").orEmpty()
                val title = o.optCleanString("title")
                val body = o.optCleanString("body")
                val channel = o.optCleanString("channel").lowercase().ifBlank {
                    inferNotificationChannel(title, body, deepType)
                }
                NotificationItem(
                    id = o.optInt("id", idx + 1),
                    title = title,
                    body = body,
                    channel = channel,
                    target_tab = mapDeepLinkToTab(deepType.ifBlank { null }, roleGroup),
                    read = o.optBoolean("is_read", o.optBoolean("read", false)),
                    created_at = o.optCleanString("published_at").ifBlank { o.optCleanString("created_at") },
                )
            }
            val filteredNotifs = parsedNotifs.filter {
                NotificationHelper.isChannelAllowedForRole(activePortalRole, it.channel)
            }
            if (!notificationsSeeded) {
                seenNotificationIds.addAll(filteredNotifs.map { it.id })
                notificationsSeeded = true
            } else {
                val newlyArrived = filteredNotifs.filter { !it.read && it.id !in seenNotificationIds }
                newlyArrived.take(2).forEach { item ->
                    notifyLocal(
                        channelId = item.channel,
                        title = item.title.ifBlank { "EduCoreNG" },
                        body = item.body.ifBlank { "You have a new school update." },
                        targetTab = item.target_tab.ifBlank { "notifications" },
                    )
                }
                seenNotificationIds.addAll(filteredNotifs.map { it.id })
            }
            next = next.copy(
                notifications = filteredNotifs,
                unreadCount = filteredNotifs.count { !it.read },
            )
        }

        val msgJson = runCatching { parseJson(api.messages()) }.getOrNull()
        if (msgJson != null) {
            val myId = next.user?.id ?: 0
            val myName = next.user?.name.orEmpty()
            val parsed = parseMessagesList(msgJson, myId, myName).map { msg ->
                if (msg.id in readMessageIds) msg.copy(isRead = true) else msg
            }
            next = next.copy(
                messages = mergeMessageLists(parsed, _uiState.value.messages),
            )
        }

        val annJson = runCatching { parseJson(api.announcements()) }.getOrNull()
        if (annJson != null) {
            val arr = annJson.optJSONArray("announcements") ?: annJson.optJSONArray("data") ?: JSONArray()
            if (arr.length() > 0) {
                next = next.copy(
                    announcements = (0 until arr.length()).mapNotNull { idx ->
                        val o = arr.optJSONObject(idx) ?: return@mapNotNull null
                        val id = o.optInt("id", idx + 1)
                        val serverRead = o.optBoolean("is_read", o.optBoolean("read", false))
                        AnnouncementItem(
                            id = id,
                            title = o.optCleanString("title"),
                            body = o.optCleanString("body"),
                            audience = o.optCleanString("audience", "all"),
                            author = o.optCleanString("author", "Administration"),
                            date = o.optCleanString("publish_date").ifBlank { o.optCleanString("created_at") },
                            isRead = serverRead || id in readNoticeIds,
                        )
                    }
                )
            }
        }

        val calJson = runCatching { parseJson(api.calendarEvents()) }.getOrNull()
        if (calJson != null) {
            next = next.copy(calendarEvents = parseCalendarEvents(calJson))
        }
        return next
    }

    private suspend fun loadSuperAdminWorkspace(
        base: AppUiState,
        readNoticeIds: Set<Int>,
    ): AppUiState {
        var stats = base.stats
        var tenants = base.tenants
        var platformBillingOverview = base.platformBillingOverview
        var subscriptionInvoices = base.subscriptionInvoices
        var subscriptionAttempts = base.subscriptionAttempts
        var announcements = base.announcements
        var chatUnread = base.chatUnreadCount
        var platformAgents = base.platformAgents
        var chatThreads = base.chatThreads

        val pDash = runCatching { parseJson(api.platformDashboard()) }.getOrNull()
        if (pDash != null) {
            val m = pDash.optJSONObject("metrics")
            val att = pDash.optJSONObject("attention")
            val rev = parseDoubleFlex(m?.opt("total_revenue"))
            val mRev = parseDoubleFlex(m?.opt("monthly_revenue"))
            stats = stats.copy(
                activeStudents = m?.optInt("students", stats.activeStudents) ?: stats.activeStudents,
                totalStaff = m?.optInt("platform_users", stats.totalStaff) ?: stats.totalStaff,
                totalCollected = if (rev > 0.0) rev else mRev,
                totalInvoiced = if (rev > 0.0) rev else mRev,
                collectionRate = if (rev > 0.0 || mRev > 0.0) 100.0 else 0.0,
                pendingAdmissions = att?.optInt("pending", stats.pendingAdmissions) ?: stats.pendingAdmissions,
            )
        }

        val pTenants = runCatching { parseJson(api.platformTenants()) }.getOrNull()
        val tenantArr = pTenants?.optJSONArray("tenants") ?: pDash?.optJSONArray("recent_schools") ?: JSONArray()
        tenants = (0 until tenantArr.length()).mapNotNull { idx ->
            val t = tenantArr.optJSONObject(idx) ?: return@mapNotNull null
            TenantInfo(
                id = t.optInt("id", idx + 1),
                name = t.optString("name", "School"),
                subdomain = t.optString("slug", "school"),
                address = t.optString("address"),
                current_session = t.optString("session"),
                current_term = t.optString("term"),
                students_capacity = t.optInt("students_count", t.optInt("students_capacity", 0)),
                status = t.optString("status", "active"),
            )
        }

        val pBill = runCatching { parseJson(api.platformBilling()) }.getOrNull()
        if (pBill != null) {
            val m = pBill.optJSONObject("metrics")
            platformBillingOverview = PlatformBillingOverview(
                totalRevenue = parseDoubleFlex(m?.opt("total_revenue")),
                confirmedPayments = m?.optInt("confirmed_payments", 0) ?: 0,
                pendingTransfers = m?.optInt("pending_transfers", 0) ?: 0,
                pendingInvoices = m?.optInt("pending_invoices", 0) ?: 0,
            )
            subscriptionInvoices = parseSubscriptionInvoices(pBill.optJSONArray("invoices"))
            subscriptionAttempts = parseSubscriptionAttempts(pBill.optJSONArray("attempts"))
        }

        val platformMetrics = buildPlatformMetrics(pDash, tenants, platformBillingOverview)

        val bJson = runCatching { parseJson(api.platformBroadcasts()) }.getOrNull()
        val bArr = bJson?.optJSONArray("broadcasts") ?: JSONArray()
        if (bArr.length() > 0) {
            announcements = (0 until bArr.length()).mapNotNull { idx ->
                val b = bArr.optJSONObject(idx) ?: return@mapNotNull null
                val bId = b.optInt("id", idx + 1)
                AnnouncementItem(
                    id = bId,
                    title = b.optString("title"),
                    body = b.optString("body"),
                    audience = b.optString("audience", "all"),
                    author = "Super Admin",
                    date = b.optString("created_at"),
                    isRead = b.optBoolean("is_read", b.optBoolean("read", false)) || bId in readNoticeIds,
                )
            }
        }

        val plansJson = runCatching { parseJson(api.platformPlans()) }.getOrNull()
        val parsedPlans = parsePlatformPlans(plansJson)

        val agentsJson = runCatching { parseJson(api.platformAgents()) }.getOrNull()
        if (agentsJson != null) {
            val chatCounts = agentsJson.optJSONObject("chat")
            val groupUnread = chatCounts?.optInt("group_unread", 0) ?: 0
            val privateUnread = chatCounts?.optInt("private_unread", 0) ?: 0
            chatUnread = groupUnread + privateUnread
            val groupChat = runCatching { parseJson(api.platformAgentGroupChat()) }.getOrNull()
            val (parsedAgents, threads) = parsePlatformAgentsAndThreads(agentsJson, groupChat, groupUnread)
            platformAgents = parsedAgents
            chatThreads = threads
        }

        return base.copy(
            stats = stats,
            tenants = tenants,
            platformBillingOverview = platformBillingOverview,
            platformMetrics = platformMetrics,
            subscriptionInvoices = subscriptionInvoices,
            subscriptionAttempts = subscriptionAttempts,
            announcements = announcements,
            chatUnreadCount = chatUnread,
            platformAgents = platformAgents,
            chatThreads = chatThreads,
            platformPlans = if (parsedPlans.isNotEmpty()) parsedPlans else base.platformPlans,
        )
    }

    private fun parsePlatformPlans(json: JSONObject?): List<PlatformPlanItem> {
        if (json == null) return emptyList()
        val arr = json.optJSONArray("plans")
            ?: json.optJSONArray("data")
            ?: return emptyList()
        return (0 until arr.length()).mapNotNull { idx ->
            val p = arr.optJSONObject(idx) ?: return@mapNotNull null
            PlatformPlanItem(
                id = p.optInt("id", idx + 1),
                name = p.optCleanString("name").ifBlank { p.optCleanString("title", "Plan #${idx + 1}") },
                code = p.optCleanString("code").ifBlank { p.optCleanString("slug") },
                priceNgn = parseDoubleFlex(p.opt("price_ngn")).takeIf { it > 0.0 }
                    ?: parseDoubleFlex(p.opt("price")).takeIf { it > 0.0 }
                    ?: parseDoubleFlex(p.opt("amount")),
                billingCycle = p.optCleanString("billing_cycle").ifBlank { p.optCleanString("interval", "termly") },
                maxStudents = p.optInt("max_students", p.optInt("student_limit", p.optInt("capacity", 0))),
                description = p.optCleanString("description"),
                active = p.optBoolean("active", p.optBoolean("is_active", true)),
            )
        }
    }

    private fun buildPlatformMetrics(
        pDash: JSONObject?,
        tenants: List<TenantInfo>,
        billing: PlatformBillingOverview?,
    ): PlatformMetrics {
        val pm = pDash?.optJSONObject("metrics")
        val att = pDash?.optJSONObject("attention")
        val totalSchoolsFromList = tenants.size
        val activeFromList = tenants.count { it.status.equals("active", ignoreCase = true) }
        val pendingFromList = tenants.count {
            it.status.equals("pending", ignoreCase = true) ||
                it.status.equals("pending_setup", ignoreCase = true)
        }
        val suspendedFromList = tenants.count { it.status.equals("suspended", ignoreCase = true) }
        val expiredFromList = tenants.count { it.status.equals("expired", ignoreCase = true) }
        val revDash = parseDoubleFlex(pm?.opt("total_revenue"))
        val revBill = billing?.totalRevenue ?: 0.0
        val totalRev = if (revDash > 0.0) revDash else revBill
        val monthlyRev = parseDoubleFlex(pm?.opt("monthly_revenue"))
        val totalStudentsVal = pm?.optInt("students", 0) ?: 0
        val staffVal = pm?.optInt("staff_accounts",
            pm.optInt("staff", pm.optInt("platform_users", 0))) ?: 0
        return PlatformMetrics(
            totalRevenue = totalRev,
            monthlyRevenue = monthlyRev,
            activeSchools = pm?.optInt("active_schools",
                pm.optInt("schools_active", activeFromList)) ?: activeFromList,
            totalSchools = pm?.optInt("total_schools",
                pm.optInt("schools", totalSchoolsFromList)) ?: totalSchoolsFromList,
            pendingSetup = pm?.optInt("pending_setup",
                att?.optInt("pending", pendingFromList) ?: pendingFromList) ?: pendingFromList,
            totalStudents = if (totalStudentsVal > 0) totalStudentsVal else tenants.sumOf { it.students_capacity },
            staffAccounts = staffVal,
            expiredSubscriptions = pm?.optInt("expired_subscriptions",
                att?.optInt("expired", expiredFromList) ?: expiredFromList) ?: expiredFromList,
            suspendedSchools = pm?.optInt("suspended_schools",
                att?.optInt("suspended", suspendedFromList) ?: suspendedFromList) ?: suspendedFromList,
            expiringSoon = pm?.optInt("expiring_soon",
                att?.optInt("expiring_soon", 0) ?: 0) ?: 0,
        )
    }

    private fun parsePlatformAgentsAndThreads(
        agentsJson: JSONObject,
        groupChat: JSONObject?,
        groupUnread: Int,
    ): Pair<List<PlatformAgentItem>, List<ChatThread>> {
        val threadList = mutableListOf<ChatThread>()
        threadList.add(
            buildAgentThread(
                id = -2,
                title = "Agent Community",
                subtitle = "All active agents group",
                remotePath = "platform/agents/chat/group",
                chatJson = groupChat,
                unread = groupUnread,
            )
        )
        val agArr = agentsJson.optJSONArray("agents") ?: agentsJson.optJSONArray("data") ?: JSONArray()
        val agentItems = mutableListOf<PlatformAgentItem>()
        for (i in 0 until agArr.length()) {
            val ag = agArr.optJSONObject(i) ?: continue
            val agId = ag.optInt("id")
            val agName = ag.optCleanString("name").ifBlank { "Agent #$agId" }
            val agEmail = ag.optCleanString("email")
            val agPhone = ag.optCleanString("phone")
            val agRefs = ag.optInt("referrals", ag.optInt("referrals_count", 0))
            val statusStr = ag.optCleanString("status")
            val agActive = if (ag.has("active")) ag.optBoolean("active", true)
                else if (ag.has("is_active")) ag.optBoolean("is_active", true)
                else !statusStr.equals("inactive", true) && !statusStr.equals("suspended", true)
            val agUnread = ag.optInt("unread", 0)
            val commRate = ag.optCleanString("commission_rate")
            agentItems.add(
                PlatformAgentItem(
                    id = agId,
                    name = agName,
                    email = agEmail,
                    phone = agPhone,
                    referralCode = ag.optCleanString("referral_code").ifBlank { ag.optCleanString("code") },
                    commissionRate = commRate,
                    pendingPayout = parseDoubleFlex(ag.opt("pending_payout")).takeIf { it > 0.0 }
                        ?: parseDoubleFlex(ag.opt("pending_commission")),
                    totalEarned = parseDoubleFlex(ag.opt("total_earned")).takeIf { it > 0.0 }
                        ?: parseDoubleFlex(ag.opt("commission_total")),
                    stateLocation = ag.optCleanString("state").ifBlank { ag.optCleanString("location") },
                    referrals = agRefs,
                    active = agActive,
                    unread = agUnread,
                )
            )
            if (!agActive) continue
            threadList.add(
                ChatThread(
                    id = agId,
                    title = agName,
                    subtitle = agEmail,
                    last_message = "$agRefs referrals",
                    unread_count = agUnread,
                    remotePath = "platform/agents/chat/private/$agId",
                )
            )
        }
        return agentItems to threadList
    }

    private suspend fun loadParentWorkspace(
        base: AppUiState,
        readNoticeIds: Set<Int>,
    ): AppUiState {
        var students = base.students
        var activeChildId = base.activeChildId
        var stats = base.stats
        var announcements = base.announcements
        var fees = base.fees
        var feeTransactions = base.feeTransactions
        var gradingScale = base.waecScale

        val pDash = runCatching { parseJson(api.parentDashboard(activeChildId?.toLong())) }.getOrNull()
        if (pDash != null) {
            val childrenArr = pDash.optJSONArray("children") ?: JSONArray()
            students = (0 until childrenArr.length()).mapNotNull { idx ->
                val c = childrenArr.optJSONObject(idx) ?: return@mapNotNull null
                val (fn, ln) = c.optString("name", "Student").splitFullName()
                StudentRecord(
                    id = c.optInt("id"),
                    admission_no = c.optCleanString("admission_number")
                        .ifBlank { c.optCleanString("student_number") }
                        .ifBlank { c.optCleanString("admission_no") },
                    first_name = fn,
                    last_name = ln,
                    class_name = c.optLabelValue("class", "class_name", "current_class", "arm"),
                    status = "active",
                )
            }
            if (activeChildId == null || students.none { it.id == activeChildId }) {
                activeChildId = students.firstOrNull()?.id
            }
            val attObj = pDash.optJSONObject("attendance")
            if (attObj != null) {
                stats = stats.copy(attendanceRate = parseDoubleFlex(attObj.opt("rate")))
            }
            val annArr = pDash.optJSONArray("announcements") ?: JSONArray()
            if (annArr.length() > 0 && announcements.isEmpty()) {
                announcements = (0 until annArr.length()).mapNotNull { idx ->
                    val a = annArr.optJSONObject(idx) ?: return@mapNotNull null
                    val aId = a.optInt("id", idx + 1)
                    val serverRead = a.optBoolean("is_read", a.optBoolean("read", false))
                    AnnouncementItem(
                        id = aId,
                        title = a.optString("title"),
                        body = a.optString("body"),
                        audience = "Parents",
                        author = "School",
                        date = a.optString("publish_date"),
                        isRead = serverRead || aId in readNoticeIds,
                    )
                }
            }
        }

        val pFees = runCatching { parseJson(api.parentFees()) }.getOrNull()
        if (pFees != null) {
            fees = parseInvoiceList(pFees.optJSONArray("invoices") ?: JSONArray())
            val totalBilled = fees.sumOf { it.total_amount }
            val totalPaid = fees.sumOf { it.amount_paid }
            val totalOut = fees.sumOf { it.outstanding }
            stats = stats.copy(
                totalInvoiced = totalBilled,
                totalCollected = totalPaid,
                totalOutstanding = totalOut,
                collectionRate = if (totalBilled > 0) ((totalPaid / totalBilled) * 100.0) else 0.0,
            )
        }

        val pPayJson = runCatching { parseJson(api.parentFeePayments()) }.getOrNull()
        if (pPayJson != null) {
            val arr = pPayJson.optJSONArray("payments") ?: pPayJson.optJSONArray("data") ?: JSONArray()
            feeTransactions = parsePaymentTransactionList(arr)
        }

        val pAttJson = runCatching { parseJson(api.parentAttendance(activeChildId?.toLong())) }.getOrNull()
        val parentAttLog = parseStudentAttendanceLog(pAttJson, activeChildId ?: 0)
        if (stats.attendanceRate <= 0.0 && parentAttLog.isNotEmpty()) {
            val attended = parentAttLog.count {
                val st = it.status.lowercase()
                st == "present" || st == "late" || st == "excused"
            }
            stats = stats.copy(attendanceRate = (attended.toDouble() / parentAttLog.size) * 100.0)
        }
        val pAttRate = pAttJson?.let {
            val rateRaw = it.opt("rate").takeIf { v -> v != null && v != JSONObject.NULL }
                ?: it.optJSONObject("summary")?.opt("rate")
                ?: it.optJSONObject("attendance")?.opt("rate")
            if (rateRaw != null) parseDoubleFlex(rateRaw) else 0.0
        } ?: 0.0
        if (pAttRate > 0.0) {
            stats = stats.copy(attendanceRate = pAttRate)
        }

        val pResults = runCatching { parseJson(api.parentResults(activeChildId?.toLong())) }.getOrNull()
        if (gradingScale.isEmpty()) gradingScale = parseGradingScale(pResults)
        val scores = parsePublishedResults(pResults, gradingScale)

        val sched = runCatching { parseJson(api.schedule()) }.getOrNull()
        val timetable = parseSchedule(sched)
        val examTimetable = parseExamTimetable(sched).ifEmpty {
            parseExamTimetable(runCatching { parseJson(api.examTimetable()) }.getOrNull())
        }

        return base.copy(
            students = students,
            activeChildId = activeChildId,
            stats = stats,
            announcements = announcements,
            fees = fees,
            feeTransactions = feeTransactions,
            waecScale = gradingScale,
            scores = scores,
            timetable = timetable,
            examTimetable = examTimetable,
            studentAttendanceLog = parentAttLog,
        )
    }

    private suspend fun loadStudentWorkspace(
        base: AppUiState,
        resolvedUser: UserProfile,
    ): AppUiState {
        var students = base.students
        var stats = base.stats
        var gradingScale = base.waecScale

        val sDash = runCatching { parseJson(api.studentDashboard()) }.getOrNull()
        if (sDash != null) {
            val stObj = sDash.optJSONObject("student")
            if (stObj != null) {
                val (fn, ln) = stObj.optString("name", resolvedUser.name).splitFullName()
                students = listOf(
                    StudentRecord(
                        id = stObj.optInt("id"),
                        admission_no = stObj.optCleanString("admission_number")
                            .ifBlank { stObj.optCleanString("student_number") }
                            .ifBlank { stObj.optCleanString("admission_no") },
                        first_name = fn,
                        last_name = ln,
                        class_name = stObj.optLabelValue("class", "class_name", "current_class", "arm"),
                        status = "active",
                    )
                )
            }
            val attObj = sDash.optJSONObject("attendance")
            if (attObj != null) {
                stats = stats.copy(attendanceRate = parseDoubleFlex(attObj.opt("rate")))
            }
        }
        val sAttJson = runCatching { parseJson(api.studentAttendance()) }.getOrNull()
        val studentAttLog = parseStudentAttendanceLog(sAttJson, students.firstOrNull()?.id ?: 0)
        val sAttRate = sAttJson?.let {
            val rateRaw = it.opt("rate").takeIf { v -> v != null && v != JSONObject.NULL }
                ?: it.optJSONObject("summary")?.opt("rate")
                ?: it.optJSONObject("attendance")?.opt("rate")
            if (rateRaw != null) parseDoubleFlex(rateRaw) else 0.0
        } ?: 0.0
        if (sAttRate > 0.0) {
            stats = stats.copy(attendanceRate = sAttRate)
        } else if (stats.attendanceRate <= 0.0 && studentAttLog.isNotEmpty()) {
            val attended = studentAttLog.count {
                val st = it.status.lowercase()
                st == "present" || st == "late" || st == "excused"
            }
            stats = stats.copy(attendanceRate = (attended.toDouble() / studentAttLog.size) * 100.0)
        }

        val sResults = runCatching { parseJson(api.studentResults()) }.getOrNull()
        if (gradingScale.isEmpty()) gradingScale = parseGradingScale(sResults)
        val scores = parsePublishedResults(sResults, gradingScale)

        val studentTtJson = runCatching { parseJson(api.studentTimetable()) }.getOrNull()
        val sched = runCatching { parseJson(api.schedule()) }.getOrNull()
        val timetable = parseSchedule(studentTtJson).ifEmpty { parseSchedule(sched) }
        val examTimetable = parseExamTimetable(sched).ifEmpty {
            parseExamTimetable(runCatching { parseJson(api.examTimetable()) }.getOrNull())
        }

        return base.copy(
            students = students,
            stats = stats,
            waecScale = gradingScale,
            scores = scores,
            timetable = timetable,
            examTimetable = examTimetable,
            studentAttendanceLog = studentAttLog,
        )
    }

    private suspend fun loadSchoolAdminAndStaffWorkspace(
        base: AppUiState,
        resolvedUser: UserProfile,
    ): AppUiState {
        val isAdminPortal = resolvedUser.portal == "admin" ||
            resolvedUser.role_key in listOf("admin", "principal", "head", "head_teacher", "vice_principal", "academic_administrator")

        var next = if (isAdminPortal) {
            loadAdminSection(base)
        } else if (resolvedUser.role_key == "accountant") {
            loadAccountantSummarySection(base)
        } else {
            base
        }

        next = loadFeesAndSubscriptionSection(next, isAdminPortal, resolvedUser.role_key == "accountant")
        next = loadStaffAndClassRosterSection(next, resolvedUser)
        next = loadAttendanceAndScoresSection(next)
        next = loadAdmissionsAndSchedulesSection(next)
        val payslipsJson = runCatching { parseJson(api.payslips()) }.getOrNull()
        if (payslipsJson != null) {
            val parsedPayslips = parsePayslipsList(payslipsJson)
            if (parsedPayslips.isNotEmpty()) {
                next = next.copy(
                    staffPayslips = parsedPayslips,
                    staffPayslipsAvailable = next.staffPayslipsAvailable ?: parsedPayslips.size,
                    staffLastNetPay = next.staffLastNetPay ?: parsedPayslips.firstOrNull()?.netPay,
                )
            }
        }
        return next
    }

    private suspend fun loadAdminSection(base: AppUiState): AppUiState {
        var next = base
        val aDash = runCatching { parseJson(api.adminDashboard()) }.getOrNull()
        if (aDash != null) {
            next = parseAdminDashboardIntoState(next, aDash)
        }

        val aStu = runCatching { parseJson(api.adminStudents()) }.getOrNull()
        val stArr = aStu?.optJSONArray("students") ?: JSONArray()
        if (stArr.length() > 0) {
            val students = (0 until stArr.length()).mapNotNull { idx ->
                val s = stArr.optJSONObject(idx) ?: return@mapNotNull null
                val (fn, ln) = s.optString("name", "Student").splitFullName()
                StudentRecord(
                    id = s.optInt("id"),
                    admission_no = s.optString("admission_number"),
                    first_name = fn,
                    last_name = ln,
                    gender = s.optString("gender"),
                    class_name = s.optString("class"),
                    status = s.optString("status", "active"),
                )
            }
            next = next.copy(students = students)
        }

        val aFin = runCatching { parseJson(api.adminFinance()) }.getOrNull()
        if (aFin != null) {
            val fees = parseInvoiceList(aFin.optJSONArray("invoices") ?: JSONArray())
            val sumObj = aFin.optJSONObject("summary")
            val updatedStats = if (sumObj != null) {
                val billed = parseDoubleFlex(sumObj.opt("billed"))
                val collected = parseDoubleFlex(sumObj.opt("collected"))
                val outstanding = parseDoubleFlex(sumObj.opt("outstanding"))
                next.stats.copy(
                    totalInvoiced = billed,
                    totalCollected = collected,
                    totalOutstanding = outstanding,
                    collectionRate = if (billed > 0) ((collected / billed) * 100.0) else 0.0,
                )
            } else next.stats
            next = next.copy(fees = fees, stats = updatedStats)
        }

        val aMgmt = runCatching { parseJson(api.adminManagement()) }.getOrNull()
        if (aMgmt != null) {
            next = parseAdminManagementIntoState(next, aMgmt)
        }

        val aStaff = runCatching { parseJson(api.adminStaff()) }.getOrNull()
        if (aStaff != null) {
            val parsedStaff = parseStaffDirectoryPayload(aStaff)
            if (parsedStaff.isNotEmpty()) {
                next = next.copy(staffDirectory = parsedStaff)
            }
        }

        val aAcad = runCatching { parseJson(api.adminAcademics()) }.getOrNull()
        if (aAcad != null) {
            next = next.copy(
                waecScale = next.waecScale.ifEmpty { parseGradingScale(aAcad) },
                examTimetable = next.examTimetable.ifEmpty { parseExamTimetable(aAcad) },
                dutyTimetable = next.dutyTimetable.ifEmpty { parseDutyTimetable(aAcad) },
            )
        }
        return next
    }

    private fun parseAdminDashboardIntoState(base: AppUiState, aDash: JSONObject): AppUiState {
        val m = aDash.optJSONObject("metrics")
        val ops = aDash.optJSONObject("operations")
        val fin = aDash.optJSONObject("finance")
        val att = aDash.optJSONObject("attention")
        val billed = parseDoubleFlex(fin?.opt("billed"))
        val collected = parseDoubleFlex(fin?.opt("collected"))
        val outstanding = parseDoubleFlex(fin?.opt("outstanding"))
        val attRateRaw = m?.opt("attendance_rate")
        val attRecorded = attRateRaw != null && attRateRaw != JSONObject.NULL &&
            attRateRaw.toString().isNotBlank() && attRateRaw.toString() != "null"
        var adminNewStaffThisTerm = base.adminNewStaffThisTerm
        var adminOpenRiskFlags = base.adminOpenRiskFlags
        if (m != null) {
            when {
                m.has("new_staff_this_term") && !m.isNull("new_staff_this_term") ->
                    adminNewStaffThisTerm = m.optInt("new_staff_this_term")
                m.has("new_staff") && !m.isNull("new_staff") ->
                    adminNewStaffThisTerm = m.optInt("new_staff")
            }
            adminOpenRiskFlags = m.optInt("open_risk_flags",
                m.optInt("risk_flags",
                    att?.optInt("risk_flags", att.optInt("open_risk_flags", 0)) ?: 0))
        }
        val trendArr = aDash.optJSONArray("enrolment_trend")
            ?: aDash.optJSONArray("enrollment_trend")
            ?: aDash.optJSONObject("charts")?.optJSONArray("enrolment_trend")
            ?: aDash.optJSONObject("charts")?.optJSONArray("enrollment_trend")
        val adminEnrolmentTrend = if (trendArr != null && trendArr.length() > 0) {
            (0 until trendArr.length()).mapNotNull { idx ->
                val pt = trendArr.optJSONObject(idx) ?: return@mapNotNull null
                val lbl = pt.optCleanString("label").ifBlank { pt.optCleanString("month") }
                if (lbl.isBlank()) return@mapNotNull null
                AgentTrendPoint(lbl, pt.optInt("value", pt.optInt("count", 0)))
            }
        } else base.adminEnrolmentTrend

        return base.copy(
            adminAttendanceRecordedToday = m?.optBoolean("attendance_recorded_today", attRecorded) ?: attRecorded,
            adminNewStaffThisTerm = adminNewStaffThisTerm,
            adminOpenRiskFlags = adminOpenRiskFlags,
            adminEnrolmentTrend = adminEnrolmentTrend,
            stats = base.stats.copy(
                activeStudents = m?.optInt("students", base.stats.activeStudents) ?: base.stats.activeStudents,
                totalStaff = m?.optInt("staff", base.stats.totalStaff) ?: base.stats.totalStaff,
                totalClasses = ops?.optInt("classes", base.stats.totalClasses) ?: base.stats.totalClasses,
                attendanceRate = parseDoubleFlex(attRateRaw),
                pendingAdmissions = m?.optInt("pending_admissions", base.stats.pendingAdmissions) ?: base.stats.pendingAdmissions,
                totalInvoiced = billed,
                totalCollected = collected,
                totalOutstanding = outstanding,
                collectionRate = if (billed > 0) ((collected / billed) * 100.0) else 0.0,
            ),
        )
    }

    private fun parseAdminManagementIntoState(base: AppUiState, aMgmt: JSONObject): AppUiState {
        val lvArr = aMgmt.optJSONArray("class_levels") ?: JSONArray()
        val classLevels = (0 until lvArr.length()).mapNotNull { idx ->
            val lv = lvArr.optJSONObject(idx) ?: return@mapNotNull null
            ClassLevelItem(name = lv.optString("name"))
        }
        val subArr = aMgmt.optJSONArray("subjects") ?: JSONArray()
        val subjects = (0 until subArr.length()).mapNotNull { idx ->
            val sb = subArr.optJSONObject(idx) ?: return@mapNotNull null
            SubjectItem(id = sb.optInt("id"), name = sb.optString("name"), code = sb.optString("code"))
        }
        val stfArr = aMgmt.optJSONArray("staff") ?: aMgmt.optJSONArray("teachers") ?: JSONArray()
        val staffDirectory = if (stfArr.length() > 0) {
            (0 until stfArr.length()).mapNotNull { idx ->
                val stf = stfArr.optJSONObject(idx) ?: return@mapNotNull null
                val userObj = stf.optJSONObject("user") ?: stf.optJSONObject("staff")
                val rowUserId = stf.optInt("user_id").takeIf { it > 0 }
                    ?: userObj?.optInt("id")?.takeIf { it > 0 }
                    ?: 0
                StaffDirectoryItem(
                    id = stf.optInt("id", idx + 1),
                    userId = rowUserId,
                    name = stf.optCleanString("name", "Staff Member"),
                    staffId = stf.optCleanString("staff_id").ifBlank { stf.optCleanString("employee_id") },
                    role = stf.optCleanString("role").ifBlank { stf.optCleanString("designation") },
                    department = stf.optCleanString("department"),
                    email = stf.optCleanString("email"),
                    phone = stf.optCleanString("phone"),
                    status = stf.optCleanString("status", "active"),
                )
            }
        } else base.staffDirectory

        return base.copy(
            classLevels = classLevels,
            subjects = subjects,
            staffDirectory = staffDirectory,
        )
    }

    private suspend fun loadAccountantSummarySection(base: AppUiState): AppUiState {
        val accDash = runCatching { parseJson(api.accountantDashboard()) }.getOrNull()
        val sumObj = accDash?.optJSONObject("summary") ?: return base
        val billed = parseDoubleFlex(sumObj.opt("billed"))
        val collected = parseDoubleFlex(sumObj.opt("collected"))
        val outstanding = parseDoubleFlex(sumObj.opt("outstanding"))
        return base.copy(
            stats = base.stats.copy(
                totalInvoiced = billed,
                totalCollected = collected,
                totalOutstanding = outstanding,
                collectionRate = if (billed > 0) ((collected / billed) * 100.0) else 0.0,
            )
        )
    }

    private suspend fun loadFeesAndSubscriptionSection(
        base: AppUiState,
        isAdminPortal: Boolean,
        isAccountant: Boolean,
    ): AppUiState {
        var next = base
        if (isAdminPortal || isAccountant) {
            val feesIdxJson = runCatching { parseJson(api.feesIndex()) }.getOrNull()
            if (feesIdxJson != null) {
                val invArr = feesIdxJson.optJSONArray("invoices") ?: feesIdxJson.optJSONArray("data")
                val txArr = feesIdxJson.optJSONArray("transactions") ?: feesIdxJson.optJSONArray("payments")
                next = next.copy(
                    fees = if (invArr != null && invArr.length() > 0) parseInvoiceList(invArr) else next.fees,
                    feeTransactions = if (txArr != null) parsePaymentTransactionList(txArr) else next.feeTransactions,
                )
            }
        }
        if (isAdminPortal) {
            val subJson = runCatching { parseJson(api.adminSubscription()) }.getOrNull()
            if (subJson != null) {
                val parsedSub = parseSubscriptionPayload(subJson)
                next = next.copy(
                    subscriptionSummary = parsedSub.first,
                    subscriptionGateways = parsedSub.second,
                    subscriptionInvoices = parsedSub.third,
                    subscriptionAttempts = parseSubscriptionAttempts(subJson.optJSONArray("attempts")),
                )
            }
            if (next.subscriptionInvoices.isEmpty()) {
                val invJson = runCatching { parseJson(api.adminSubscriptionInvoices()) }.getOrNull()
                val invArr = invJson?.optJSONArray("invoices") ?: invJson?.optJSONArray("data")
                if (invArr != null && invArr.length() > 0) {
                    next = next.copy(subscriptionInvoices = parseSubscriptionInvoices(invArr))
                }
            }
        }
        return next
    }

    private suspend fun loadStaffAndClassRosterSection(
        base: AppUiState,
        resolvedUser: UserProfile,
    ): AppUiState {
        var next = base
        val clsJson = runCatching { parseJson(api.classes()) }.getOrNull()
        if (clsJson != null) {
            val clsArr = clsJson.optJSONArray("classes") ?: JSONArray()
            val armOpts = mutableListOf<ClassArmOption>()
            val summaries = mutableListOf<ClassSummaryItem>()
            val subMap = linkedMapOf<Int, SubjectItem>()
            for (i in 0 until clsArr.length()) {
                val c = clsArr.optJSONObject(i) ?: continue
                val cId = c.optLong("id")
                val cName = c.optString("name")
                val cnt = c.optInt("students_count", 0)
                val tutorObj = c.optJSONObject("form_tutor")
                val isTutor = c.optBoolean("is_form_tutor", false) ||
                    (tutorObj != null && (tutorObj.optInt("id", -1) == resolvedUser.id ||
                        tutorObj.optString("email").equals(resolvedUser.email, ignoreCase = true) ||
                        tutorObj.optString("name").equals(resolvedUser.name, ignoreCase = true)))
                armOpts.add(ClassArmOption(id = cId, name = cName, studentsCount = cnt, isFormTutor = isTutor))
                summaries.add(
                    ClassSummaryItem(
                        name = cName,
                        arms = tutorObj?.optString("name").orEmpty().ifBlank { cName },
                        count = cnt,
                    )
                )
                val sArr = c.optJSONArray("subjects") ?: JSONArray()
                for (j in 0 until sArr.length()) {
                    val sb = sArr.optJSONObject(j) ?: continue
                    val sId = sb.optInt("id")
                    subMap[sId] = SubjectItem(id = sId, name = sb.optString("name"), code = sb.optString("code"))
                }
            }
            next = next.copy(
                classArmOptions = armOpts,
                classArms = armOpts.map { it.name },
                classSummary = if (summaries.isNotEmpty()) summaries else next.classSummary,
                subjects = if (next.subjects.isEmpty() && subMap.isNotEmpty()) subMap.values.toList() else next.subjects,
                stats = if (next.stats.totalClasses == 0) next.stats.copy(totalClasses = armOpts.size) else next.stats,
            )
        }

        val activeArmId = next.classArmOptions.firstOrNull()?.id
        next = next.copy(activeClassArmId = activeArmId)

        if (next.students.isEmpty() && next.classArmOptions.isNotEmpty()) {
            val fetchedByArm = next.classArmOptions.take(12).flatMap { arm ->
                val csJson = runCatching { parseJson(api.classStudents(arm.id)) }.getOrNull()
                val stArr = csJson?.optJSONArray("students") ?: JSONArray()
                val armName = csJson?.optJSONObject("class")?.optCleanString("name").orEmpty().ifBlank { arm.name }
                (0 until stArr.length()).mapNotNull { idx ->
                    val s = stArr.optJSONObject(idx) ?: return@mapNotNull null
                    val (fn, ln) = s.optCleanString("name", "Student").splitFullName()
                    StudentRecord(
                        id = s.optInt("id"),
                        admission_no = s.optCleanString("admission_number"),
                        first_name = fn,
                        last_name = ln,
                        gender = s.optCleanString("gender"),
                        class_name = armName,
                        status = "active",
                    )
                }
            }
            next = next.copy(students = fetchedByArm.distinctBy { "${it.id}-${it.class_name}" })
        }

        val staffAtt = runCatching { parseJson(api.staffAttendance()) }.getOrNull()
        if (staffAtt != null) {
            val parsedStaff = parseStaffAttendancePayload(staffAtt)
            val activeClockIn = parsedStaff.first?.takeIf {
                it.clockInTime.isNotBlank() && it.clockOutTime.isBlank()
            }?.clockInTime
            if (activeClockIn != null) {
                sessionStore.clockedInAt = activeClockIn
            } else if (parsedStaff.first?.clockOutTime?.isNotBlank() == true) {
                sessionStore.clockedInAt = null
            }
            next = next.copy(
                staffAttendanceToday = parsedStaff.first,
                staffAttendanceRecords = parsedStaff.second,
                staffAttendanceOverview = parsedStaff.third,
            )
        }
        return next
    }

    private suspend fun loadAttendanceAndScoresSection(base: AppUiState): AppUiState {
        var next = base
        val activeClassArmId = next.activeClassArmId
        if (activeClassArmId != null) {
            val morningJson = runCatching {
                parseJson(api.classAttendance(activeClassArmId, date = next.attendanceDate, session = "morning"))
            }.getOrNull()
            val afternoonJson = runCatching {
                parseJson(api.classAttendance(activeClassArmId, date = next.attendanceDate, session = "afternoon"))
            }.getOrNull()
            val selectedArmName = next.classArmOptions.find { it.id == activeClassArmId }?.name.orEmpty()
            val baseJson = morningJson ?: afternoonJson
            var attendanceDate = next.attendanceDate
            var attendanceVersion = next.attendanceVersion
            var attendanceRows = emptyList<AttendanceStudentRow>()

            if (baseJson != null) {
                val serverDate = baseJson.optCleanString("date")
                if (serverDate.isNotBlank()) attendanceDate = serverDate
                attendanceVersion = baseJson.optCleanString("version")
                val armName = baseJson.optJSONObject("class")?.optCleanString("name").orEmpty().ifBlank { selectedArmName }
                val mMap = buildSessionStatusMap(morningJson)
                val aMap = buildSessionStatusMap(afternoonJson)
                val stArr = baseJson.optJSONArray("students") ?: JSONArray()
                attendanceRows = (0 until stArr.length()).mapNotNull { idx ->
                    val r = stArr.optJSONObject(idx) ?: return@mapNotNull null
                    val id = r.optInt("id")
                    val (fn, ln) = r.optCleanString("name", "Student").splitFullName()
                    val mStatus = mMap[id] ?: normalizeAttendanceStatus(r.optCleanString("status", "present"))
                    val aStatus = aMap[id] ?: mStatus
                    AttendanceStudentRow(
                        id = id,
                        admission_no = r.optCleanString("admission_number"),
                        first_name = fn,
                        last_name = ln,
                        class_name = armName,
                        status = if (next.attendanceSession.equals("afternoon", true)) aStatus else mStatus,
                        morningStatus = mStatus,
                        afternoonStatus = aStatus,
                    )
                }
            }

            if (attendanceRows.isEmpty()) {
                val csFallback = runCatching { parseJson(api.classStudents(activeClassArmId)) }.getOrNull()
                val stArr = csFallback?.optJSONArray("students") ?: JSONArray()
                val armName = csFallback?.optJSONObject("class")?.optCleanString("name").orEmpty().ifBlank { selectedArmName }
                attendanceRows = if (stArr.length() > 0) {
                    (0 until stArr.length()).mapNotNull { idx ->
                        val s = stArr.optJSONObject(idx) ?: return@mapNotNull null
                        val (fn, ln) = s.optCleanString("name", "Student").splitFullName()
                        AttendanceStudentRow(
                            id = s.optInt("id"),
                            admission_no = s.optCleanString("admission_number"),
                            first_name = fn,
                            last_name = ln,
                            class_name = armName,
                            status = "present",
                        )
                    }
                } else {
                    next.students
                        .filter { selectedArmName.isBlank() || it.class_name.equals(selectedArmName, ignoreCase = true) }
                        .map {
                            AttendanceStudentRow(
                                id = it.id,
                                admission_no = it.admission_no,
                                first_name = it.first_name,
                                last_name = it.last_name,
                                class_name = it.class_name,
                                status = "present",
                            )
                        }
                }
            }
            next = next.copy(
                attendanceDate = attendanceDate,
                attendanceVersion = attendanceVersion,
                attendanceRows = attendanceRows,
            )
        }

        val assignJson = runCatching { parseJson(api.scoreAssignments()) }.getOrNull()
        if (assignJson != null) {
            val aArr = assignJson.optJSONArray("assignments") ?: JSONArray()
            val scoreAssignments = (0 until aArr.length()).mapNotNull { idx ->
                val a = aArr.optJSONObject(idx) ?: return@mapNotNull null
                ScoreAssignmentOption(
                    classId = a.optLong("class_arm_id"),
                    className = a.optString("class_name"),
                    subjectId = a.optLong("subject_id"),
                    subjectName = a.optString("subject_name"),
                )
            }
            val updatedSubjects = if (next.subjects.isEmpty() && scoreAssignments.isNotEmpty()) {
                scoreAssignments.distinctBy { it.subjectId }.map {
                    SubjectItem(id = it.subjectId.toInt(), name = it.subjectName)
                }
            } else next.subjects
            next = next.copy(scoreAssignments = scoreAssignments, subjects = updatedSubjects)

            val firstAssign = scoreAssignments.firstOrNull()
            if (firstAssign != null) {
                val sheetJson = runCatching { parseJson(api.scoreSheet(firstAssign.classId, firstAssign.subjectId)) }.getOrNull()
                if (sheetJson != null) {
                    val sheetScale = parseGradingScale(sheetJson).ifEmpty { next.waecScale }
                    val scoreAssessments = parseScoreAssessments(sheetJson)
                    val scores = parseScoreSheetRecords(sheetJson, scoreAssessments, sheetScale)
                    next = next.copy(
                        activeScoreClassId = firstAssign.classId,
                        activeScoreSubjectId = firstAssign.subjectId,
                        activeScoreTermId = sheetJson.optJSONObject("term")?.optLong("id"),
                        activeScoreVersion = sheetJson.optCleanString("version"),
                        scoreTemplateName = extractTemplateName(sheetJson),
                        waecScale = sheetScale,
                        scoreAssessments = scoreAssessments,
                        scores = scores,
                    )
                }
            }
        }
        return next
    }

    private fun buildSessionStatusMap(json: JSONObject?): Map<Int, String> {
        val arr = json?.optJSONArray("students") ?: return emptyMap()
        val map = mutableMapOf<Int, String>()
        for (i in 0 until arr.length()) {
            val r = arr.optJSONObject(i) ?: continue
            map[r.optInt("id")] = normalizeAttendanceStatus(r.optCleanString("status", "present"))
        }
        return map
    }

    private suspend fun loadAdmissionsAndSchedulesSection(base: AppUiState): AppUiState {
        var next = base
        val admJson = runCatching { parseJson(api.admissions()) }.getOrNull()
        if (admJson != null) {
            val arr = admJson.optJSONArray("admissions") ?: admJson.optJSONArray("data") ?: JSONArray()
            val admissions = (0 until arr.length()).mapNotNull { idx ->
                val a = arr.optJSONObject(idx) ?: return@mapNotNull null
                val fullName = a.optString("applicant_name").ifBlank {
                    listOf(a.optString("first_name"), a.optString("other_names"), a.optString("last_name"))
                        .filter { it.isNotBlank() }
                        .joinToString(" ")
                }
                val classObj = a.optJSONObject("applying_for_class_level")
                AdmissionRecord(
                    id = a.optInt("id"),
                    ref = a.optString("application_number").ifBlank { a.optString("ref") },
                    applicant_name = fullName.ifBlank { "Applicant" },
                    target_class = classObj?.optString("name") ?: a.optString("target_class"),
                    guardian_name = a.optString("guardian_name"),
                    phone = a.optString("guardian_phone").ifBlank { a.optString("phone") },
                    email = a.optString("guardian_email").ifBlank { a.optString("email") },
                    application_date = a.optString("created_at").take(10),
                    status = a.optString("status", "pending"),
                    fee_status = a.optString("fee_status"),
                )
            }
            next = next.copy(admissions = admissions)
        }

        val sched = runCatching { parseJson(api.schedule()) }.getOrNull()
        val timetable = parseSchedule(sched)
        val examTimetable = parseExamTimetable(sched).ifEmpty {
            parseExamTimetable(runCatching { parseJson(api.examTimetable()) }.getOrNull())
        }
        val dutyTimetable = parseDutyTimetable(sched).ifEmpty {
            parseDutyTimetable(runCatching { parseJson(api.dutyTimetable()) }.getOrNull())
        }
        return next.copy(
            timetable = timetable,
            examTimetable = examTimetable,
            dutyTimetable = dutyTimetable,
        )
    }

    private fun parseApiUser(u: JSONObject): UserProfile {
        val rolesArr = u.optJSONArray("roles") ?: JSONArray()
        val rolesList = (0 until rolesArr.length()).mapNotNull { rolesArr.optString(it).takeIf { s -> s.isNotBlank() } }
        val portal = u.optCleanString("portal")
        val roleKey = u.optCleanString("role_key").lowercase()
        val displayRole = u.optCleanString("role")
        val staffObj = u.optJSONObject("staff") ?: u.optJSONObject("staff_profile")
        val studentObj = u.optJSONObject("student") ?: u.optJSONObject("student_profile")
        val canonicalRole = when {
            portal == "platform" || roleKey == "super_admin" || rolesList.contains("super_admin") -> "super_admin"
            portal == "parent" || roleKey == "parent" -> "parent"
            portal == "student" || roleKey == "student" -> "student"
            roleKey.isNotBlank() -> roleKey
            else -> displayRole.lowercase().ifBlank { "staff" }
        }
        val realStaffId = listOf(
            u.optCleanString("staff_id"),
            u.optCleanString("employee_id"),
            u.optCleanString("staff_code"),
            u.optCleanString("staff_number"),
            u.optCleanString("staff_no"),
            staffObj?.optCleanString("staff_id").orEmpty(),
            staffObj?.optCleanString("employee_id").orEmpty(),
            staffObj?.optCleanString("staff_code").orEmpty(),
            staffObj?.optCleanString("staff_number").orEmpty(),
        ).firstOrNull { it.isNotBlank() }
        val realAdmissionNo = listOf(
            u.optCleanString("admission_number"),
            u.optCleanString("admission_no"),
            studentObj?.optCleanString("admission_number").orEmpty(),
            studentObj?.optCleanString("admission_no").orEmpty(),
        ).firstOrNull { it.isNotBlank() }
        val dept = listOf(
            u.optCleanString("department"),
            staffObj?.optCleanString("department").orEmpty(),
            staffObj?.optJSONObject("department")?.optCleanString("name").orEmpty(),
        ).firstOrNull { it.isNotBlank() }
        val designation = listOf(
            u.optCleanString("designation"),
            u.optCleanString("job_title"),
            staffObj?.optCleanString("designation").orEmpty(),
            displayRole,
        ).firstOrNull { it.isNotBlank() }
        val phone = listOf(
            u.optCleanString("phone"),
            u.optCleanString("phone_number"),
            staffObj?.optCleanString("phone").orEmpty(),
            studentObj?.optCleanString("phone").orEmpty(),
        ).firstOrNull { it.isNotBlank() }
        val photo = listOf(
            u.optCleanString("photo_url"),
            u.optCleanString("avatar_url"),
            u.optCleanString("passport_url"),
            staffObj?.optCleanString("photo_url").orEmpty(),
            studentObj?.optCleanString("photo_url").orEmpty(),
        ).firstOrNull { it.isNotBlank() }
        val qrCode = listOf(
            u.optCleanString("qr_code"),
            u.optCleanString("qr_token"),
            u.optCleanString("id_token"),
            u.optCleanString("barcode"),
            staffObj?.optCleanString("qr_code").orEmpty(),
            staffObj?.optCleanString("qr_token").orEmpty(),
        ).firstOrNull { it.isNotBlank() }
        val empType = listOf(
            u.optCleanString("employment_type"),
            staffObj?.optCleanString("employment_type").orEmpty(),
        ).firstOrNull { it.isNotBlank() }
        val userStatus = u.optCleanString("status").ifBlank {
            staffObj?.optCleanString("status").orEmpty().ifBlank { "active" }
        }
        return UserProfile(
            id = u.optInt("id"),
            name = u.optCleanString("name", "EduCore User"),
            email = u.optCleanString("email"),
            role = canonicalRole,
            role_key = roleKey.ifBlank { canonicalRole },
            portal = portal,
            staff_id = realStaffId,
            admission_number = realAdmissionNo,
            department = dept,
            phone = phone,
            photo_url = photo,
            qr_code = qrCode,
            status = userStatus,
            school_code = u.optCleanString("school_code").takeIf { it.isNotBlank() },
            employment_type = empType,
            title = designation,
            roles = rolesList,
        )
    }

    private fun mergeProfileIntoUser(base: UserProfile, profileJson: JSONObject): UserProfile {
        val u = profileJson.optJSONObject("user")
            ?: profileJson.optJSONObject("profile")
            ?: profileJson.optJSONObject("data")
            ?: profileJson
        val staffObj = profileJson.optJSONObject("staff")
            ?: profileJson.optJSONObject("staff_profile")
            ?: u.optJSONObject("staff")
        val studentObj = profileJson.optJSONObject("student")
            ?: u.optJSONObject("student")
        val parsed = parseApiUser(u)
        val staffId = listOf(
            parsed.staff_id.orEmpty(),
            staffObj?.optCleanString("staff_id").orEmpty(),
            staffObj?.optCleanString("employee_id").orEmpty(),
            staffObj?.optCleanString("staff_code").orEmpty(),
            staffObj?.optCleanString("staff_number").orEmpty(),
            profileJson.optCleanString("staff_id"),
            profileJson.optCleanString("employee_id"),
            base.staff_id.orEmpty(),
        ).firstOrNull { it.isNotBlank() }
        val admissionNo = listOf(
            parsed.admission_number.orEmpty(),
            studentObj?.optCleanString("admission_number").orEmpty(),
            profileJson.optCleanString("admission_number"),
            base.admission_number.orEmpty(),
        ).firstOrNull { it.isNotBlank() }
        val dept = listOf(
            parsed.department.orEmpty(),
            staffObj?.optCleanString("department").orEmpty(),
            staffObj?.optJSONObject("department")?.optCleanString("name").orEmpty(),
            profileJson.optCleanString("department"),
            base.department.orEmpty(),
        ).firstOrNull { it.isNotBlank() }
        val phone = listOf(
            parsed.phone.orEmpty(),
            staffObj?.optCleanString("phone").orEmpty(),
            profileJson.optCleanString("phone"),
            base.phone.orEmpty(),
        ).firstOrNull { it.isNotBlank() }
        val photo = listOf(
            parsed.photo_url.orEmpty(),
            staffObj?.optCleanString("photo_url").orEmpty(),
            profileJson.optCleanString("photo_url"),
            base.photo_url.orEmpty(),
        ).firstOrNull { it.isNotBlank() }
        val qr = listOf(
            parsed.qr_code.orEmpty(),
            staffObj?.optCleanString("qr_code").orEmpty(),
            staffObj?.optCleanString("qr_token").orEmpty(),
            profileJson.optCleanString("qr_code"),
            profileJson.optCleanString("qr_token"),
            base.qr_code.orEmpty(),
        ).firstOrNull { it.isNotBlank() }
        val empType = listOf(
            parsed.employment_type.orEmpty(),
            staffObj?.optCleanString("employment_type").orEmpty(),
            profileJson.optCleanString("employment_type"),
            base.employment_type.orEmpty(),
        ).firstOrNull { it.isNotBlank() }
        val schoolCode = listOf(
            parsed.school_code.orEmpty(),
            profileJson.optJSONObject("school")?.optCleanString("code").orEmpty(),
            profileJson.optJSONObject("school")?.optCleanString("slug").orEmpty(),
            base.school_code.orEmpty(),
        ).firstOrNull { it.isNotBlank() }
        return base.copy(
            name = parsed.name.takeIf { it.isNotBlank() && it != "EduCore User" } ?: base.name,
            email = parsed.email.ifBlank { base.email },
            staff_id = staffId,
            admission_number = admissionNo,
            department = dept,
            phone = phone,
            photo_url = photo,
            qr_code = qr,
            employment_type = empType,
            school_code = schoolCode,
            status = parsed.status.ifBlank { base.status },
            title = parsed.title?.takeIf { it.isNotBlank() } ?: base.title,
        )
    }

    private fun inferNotificationChannel(title: String, body: String, deepType: String): String {
        val role = _uiState.value.user?.portalRole().orEmpty()
        return NotificationHelper.normalizeChannelId(
            rawChannel = null,
            typeHint = deepType,
            title = title,
            body = body,
            portalRole = role,
        )
    }

    private fun normalizeAttendanceStatus(raw: String): String {
        return if (raw.lowercase() == "absent") "absent" else "present"
    }

    private fun extractAttachmentMeta(o: JSONObject): Triple<String, String, String> {
        val firstFromArray = o.optJSONArray("attachments")?.optJSONObject(0)
        val rawAttach = o.opt("attachment") ?: firstFromArray
        var attachUrl = ""
        var attachName = ""
        var attachType = ""
        when (rawAttach) {
            is JSONObject -> {
                attachUrl = rawAttach.optCleanString("url")
                    .ifBlank { rawAttach.optCleanString("download_url") }
                    .ifBlank { rawAttach.optCleanString("path") }
                attachName = rawAttach.optCleanString("name")
                    .ifBlank { rawAttach.optCleanString("original_name") }
                    .ifBlank { rawAttach.optCleanString("filename", "Attachment") }
                attachType = rawAttach.optCleanString("mime")
                    .ifBlank { rawAttach.optCleanString("mime_type") }
                    .ifBlank { rawAttach.optCleanString("type") }
            }
            is String -> {
                if (rawAttach.isNotBlank() && rawAttach != "null") {
                    attachUrl = rawAttach
                    attachName = rawAttach.substringAfterLast("/").ifBlank { "Attachment" }
                }
            }
        }
        if (attachUrl.isBlank()) {
            attachUrl = o.optCleanString("attachment_url")
                .ifBlank { o.optCleanString("file_url") }
                .ifBlank { o.optCleanString("media_url") }
        }
        if (attachName.isBlank() && attachUrl.isNotBlank()) {
            attachName = o.optCleanString("attachment_name")
                .ifBlank { o.optCleanString("file_name") }
                .ifBlank { attachUrl.substringAfterLast("/").ifBlank { "Attachment" } }
        }
        if (attachType.isBlank()) {
            attachType = o.optCleanString("attachment_type")
                .ifBlank { o.optCleanString("file_type") }
        }
        if (attachUrl.isNotBlank() &&
            !attachUrl.startsWith("http://", true) &&
            !attachUrl.startsWith("https://", true) &&
            !attachUrl.startsWith("content://", true) &&
            !attachUrl.startsWith("file://", true)
        ) {
            attachUrl = BuildConfig.API_BASE_URL.trimEnd('/') + "/" + attachUrl.trimStart('/')
        }
        return Triple(attachUrl, attachName, attachType)
    }

    private fun parseMessagesList(
        msgJson: JSONObject,
        myUserId: Int = _uiState.value.user?.id ?: 0,
        myUserName: String = _uiState.value.user?.name.orEmpty(),
    ): List<MessageItem> {
        val arr = msgJson.optJSONArray("messages")
            ?: msgJson.optJSONObject("messages")?.optJSONArray("data")
            ?: msgJson.optJSONArray("data")
            ?: msgJson.optJSONObject("data")?.optJSONArray("data")
            ?: msgJson.optJSONArray("threads")
            ?: JSONArray()
        return (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            val senderObj = o.optJSONObject("sender") ?: o.optJSONObject("user")
            val senderId = senderObj?.optInt("id")?.takeIf { it > 0 }
                ?: o.optInt("sender_id", o.optInt("user_id", 0))
            val senderName = senderObj?.optCleanString("name").orEmpty()
                .ifBlank { o.optCleanString("sender_name") }
                .ifBlank { o.optCleanString("from_name") }
                .ifBlank { o.optCleanString("from") }
                .ifBlank { "School Office" }
            val senderRole = senderObj?.optCleanString("role").orEmpty()
                .ifBlank { o.optCleanString("sender_role") }
            val isRootMine = if (o.has("is_mine")) {
                o.optBoolean("is_mine", false)
            } else {
                (senderId > 0 && myUserId > 0 && senderId == myUserId) ||
                    (myUserName.isNotBlank() && senderName.equals(myUserName, ignoreCase = true))
            }
            val subject = o.optCleanString("subject")
                .ifBlank { o.optCleanString("title") }
                .ifBlank { "Message" }
            val body = o.optCleanString("body")
                .ifBlank { o.optCleanString("message") }
                .ifBlank { o.optCleanString("content") }
                .ifBlank { o.optCleanString("last_message") }
            val date = o.optCleanString("sent_at")
                .ifBlank { o.optCleanString("updated_at") }
                .ifBlank { o.optCleanString("created_at") }
                .ifBlank { o.optCleanString("date") }
            val status = o.optCleanString("status", "Open").replaceFirstChar { it.uppercase() }
            val channel = o.optCleanString("channel")
            val target = o.optCleanString("target").ifBlank { o.optCleanString("audience") }
            val category = o.optCleanString("category")
            val isSupportTicket = o.optBoolean("is_support_ticket", false)
            val recObj = o.optJSONObject("recipient") ?: o.optJSONObject("to_user")
            val recipientId = recObj?.optInt("id")?.takeIf { it > 0 }
                ?: o.optInt("recipient_id", o.optInt("to_user_id", 0))
            val recipientName = recObj?.optCleanString("name").orEmpty()
                .ifBlank { o.optCleanString("recipient_name") }
            val context = o.optCleanString("context")
                .ifBlank { o.optCleanString("student_name").takeIf { it.isNotBlank() }?.let { "Re: $it" }.orEmpty() }
                .ifBlank { category }
            val (rootAttachUrl, rootAttachName, rootAttachType) = extractAttachmentMeta(o)
            val repliesArr = o.optJSONArray("replies") ?: JSONArray()
            val replies = (0 until repliesArr.length()).mapNotNull { rIdx ->
                val r = repliesArr.optJSONObject(rIdx) ?: return@mapNotNull null
                val rs = r.optJSONObject("sender") ?: r.optJSONObject("user")
                val rSenderId = rs?.optInt("id")?.takeIf { it > 0 }
                    ?: r.optInt("sender_id", r.optInt("user_id", 0))
                val rSenderName = rs?.optCleanString("name").orEmpty()
                    .ifBlank { r.optCleanString("sender_name") }
                    .ifBlank { r.optCleanString("user_name") }
                    .ifBlank { "User" }
                val rIsMine = if (r.has("is_mine")) {
                    r.optBoolean("is_mine", false)
                } else {
                    (rSenderId > 0 && myUserId > 0 && rSenderId == myUserId) ||
                        (myUserName.isNotBlank() && rSenderName.equals(myUserName, ignoreCase = true))
                }
                val (rAttachUrl, rAttachName, rAttachType) = extractAttachmentMeta(r)
                MessageReplyItem(
                    id = r.optInt("id", rIdx + 1),
                    senderName = rSenderName,
                    senderRole = rs?.optCleanString("role").orEmpty()
                        .ifBlank { r.optCleanString("sender_role") },
                    body = r.optCleanString("body")
                        .ifBlank { r.optCleanString("message") }
                        .ifBlank { r.optCleanString("content") },
                    date = r.optCleanString("created_at").ifBlank { r.optCleanString("sent_at") },
                    isMine = rIsMine,
                    attachmentUrl = rAttachUrl,
                    attachmentName = rAttachName,
                    attachmentType = rAttachType,
                )
            }
            MessageItem(
                id = o.optInt("id", idx + 1),
                subject = subject,
                body = body,
                senderId = senderId,
                senderName = senderName,
                senderRole = senderRole,
                date = date,
                isRead = o.optBoolean("is_read", o.optBoolean("read", false)),
                isMine = isRootMine,
                status = status,
                context = context,
                attachmentUrl = rootAttachUrl,
                attachmentName = rootAttachName,
                attachmentType = rootAttachType,
                channel = channel,
                target = target,
                category = category,
                isSupportTicket = isSupportTicket,
                recipientId = recipientId,
                recipientName = recipientName,
                replies = replies,
            )
        }
    }

    private fun mergeMessageLists(fresh: List<MessageItem>, existing: List<MessageItem>): List<MessageItem> {
        if (existing.isEmpty()) return fresh
        val existingById = existing.associateBy { it.id }
        val freshIds = fresh.map { it.id }.toSet()
        val mergedFresh = fresh.map { item ->
            val prev = existingById[item.id]
            if (prev == null) {
                item
            } else {
                val mergedReplies = if (item.replies.isNotEmpty()) {
                    val prevRepliesById = prev.replies.associateBy { it.id }
                    item.replies.map { r ->
                        val pr = prevRepliesById[r.id]
                        if (r.attachmentUrl.isBlank() && pr != null && pr.attachmentUrl.isNotBlank()) {
                            r.copy(
                                attachmentUrl = pr.attachmentUrl,
                                attachmentName = pr.attachmentName,
                                attachmentType = pr.attachmentType,
                            )
                        } else r
                    }
                } else prev.replies
                item.copy(
                    isRead = item.isRead || prev.isRead,
                    attachmentUrl = item.attachmentUrl.ifBlank { prev.attachmentUrl },
                    attachmentName = item.attachmentName.ifBlank { prev.attachmentName },
                    attachmentType = item.attachmentType.ifBlank { prev.attachmentType },
                    replies = mergedReplies,
                )
            }
        }
        // Preserve newly sent optimistic items created in this session if not yet indexed by server
        val recentThreshold = System.currentTimeMillis() - 120_000L
        val preservedOptimistic = existing.filter { prev ->
            prev.id !in freshIds && prev.isMine && prev.date.isNotBlank() &&
                runCatching {
                    val ms = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).parse(prev.date)?.time ?: 0L
                    ms >= recentThreshold
                }.getOrDefault(false)
        }
        return preservedOptimistic + mergedFresh
    }

    private fun parseStaffAttendancePayload(json: JSONObject): Triple<StaffAttendanceRecord?, List<StaffAttendanceRecord>, List<StaffAttendanceRecord>> {
        val todayObj = json.optJSONObject("today")
        val todayRec = todayObj?.let { parseSingleStaffAttendance(it, 0) }
        val histArr = json.optJSONArray("history")
            ?: json.optJSONArray("records")
            ?: json.optJSONArray("logs")
            ?: json.optJSONArray("attendance")
            ?: json.optJSONArray("data")
            ?: JSONArray()
        val history = (0 until histArr.length()).mapNotNull { idx ->
            histArr.optJSONObject(idx)?.let { parseSingleStaffAttendance(it, idx + 1) }
        }
        val overviewArr = json.optJSONArray("overview")
            ?: json.optJSONArray("staff")
            ?: json.optJSONArray("team")
            ?: JSONArray()
        val overview = (0 until overviewArr.length()).mapNotNull { idx ->
            overviewArr.optJSONObject(idx)?.let { parseSingleStaffAttendance(it, idx + 1) }
        }
        return Triple(todayRec, history, overview)
    }

    private fun parseSingleStaffAttendance(o: JSONObject, fallbackId: Int): StaffAttendanceRecord {
        val staffObj = o.optJSONObject("staff") ?: o.optJSONObject("user")
        val resolvedName = listOf(
            staffObj?.optCleanString("name").orEmpty(),
            staffObj?.optCleanString("full_name").orEmpty(),
            listOf(staffObj?.optCleanString("first_name").orEmpty(), staffObj?.optCleanString("last_name").orEmpty())
                .filter { it.isNotBlank() }.joinToString(" "),
            o.optCleanString("staff_name"),
            o.optCleanString("full_name"),
            o.optCleanString("name"),
            listOf(o.optCleanString("first_name"), o.optCleanString("last_name"))
                .filter { it.isNotBlank() }.joinToString(" "),
        ).firstOrNull { it.isNotBlank() }.orEmpty()
        val resolvedStaffId = staffObj?.optCleanString("staff_id").orEmpty()
            .ifBlank { staffObj?.optCleanString("employee_id").orEmpty() }
            .ifBlank { o.optCleanString("staff_id") }
            .ifBlank { o.optCleanString("employee_id") }
        val clockIn = o.optCleanString("clock_in")
            .ifBlank { o.optCleanString("clock_in_at") }
            .ifBlank { o.optCleanString("check_in") }
        val clockOut = o.optCleanString("clock_out")
            .ifBlank { o.optCleanString("clock_out_at") }
            .ifBlank { o.optCleanString("check_out") }
        val status = o.optCleanString("status").ifBlank {
            when {
                clockOut.isNotBlank() -> "completed"
                clockIn.isNotBlank() -> "clocked_in"
                else -> "not_clocked_in"
            }
        }
        return StaffAttendanceRecord(
            id = o.optInt("id", fallbackId),
            date = o.optCleanString("date").ifBlank { o.optCleanString("attendance_date") }.ifBlank { clockIn.take(10) },
            staffName = resolvedName,
            staffId = resolvedStaffId,
            clockInTime = clockIn,
            clockOutTime = clockOut,
            status = status,
            method = o.optCleanString("method").ifBlank { o.optCleanString("source") },
        )
    }

    private fun parseScoreAssessments(sheetJson: JSONObject): List<ScoreAssessmentMeta> {
        val atArr = sheetJson.optJSONArray("assessment_types") ?: JSONArray()
        data class RawAssessment(
            val meta: ScoreAssessmentMeta,
            val groupKey: String,
            val isActive: Boolean,
            val sortOrder: Int,
        )
        val rawItems = (0 until atArr.length()).mapNotNull { idx ->
            val at = atArr.optJSONObject(idx) ?: return@mapNotNull null
            val name = at.optCleanString("name", "Assessment")
            val max = parseDoubleFlex(at.opt("max")).takeIf { it > 0.0 }
                ?: parseDoubleFlex(at.opt("max_score")).takeIf { it > 0.0 }
                ?: 100.0
            val isExam = at.optBoolean("is_exam", name.contains("exam", ignoreCase = true))
            val groupKey = listOf(
                at.optCleanString("template_id"),
                at.optCleanString("assessment_template_id"),
                at.optCleanString("class_level_id"),
                at.optCleanString("section_id"),
                at.optCleanString("section"),
                at.optCleanString("level"),
            ).firstOrNull { it.isNotBlank() }.orEmpty()
            val isActive = at.optBoolean("is_active", at.optBoolean("active", true))
            val sortOrder = at.optInt("order", at.optInt("sort_order", idx))
            RawAssessment(
                meta = ScoreAssessmentMeta(
                    id = at.optLong("id"),
                    name = name,
                    max = max,
                    isExam = isExam,
                ),
                groupKey = groupKey,
                isActive = isActive,
                sortOrder = sortOrder,
            )
        }
        if (rawItems.isEmpty()) return emptyList()

        val idsWithScores = mutableSetOf<Long>()
        val stArr = sheetJson.optJSONArray("students") ?: JSONArray()
        for (i in 0 until stArr.length()) {
            val scoresObj = stArr.optJSONObject(i)?.optJSONObject("scores") ?: continue
            rawItems.forEach { item ->
                val idStr = item.meta.id.toString()
                val cell = scoresObj.optJSONObject(idStr)
                val v = cell?.opt("value")?.takeIf { it != JSONObject.NULL }
                    ?: cell?.opt("total")?.takeIf { it != JSONObject.NULL }
                    ?: scoresObj.opt(idStr)?.takeIf { it != JSONObject.NULL }
                if (v != null && v.toString().isNotBlank() && v.toString() != "0" && v.toString() != "0.0") {
                    idsWithScores.add(item.meta.id)
                }
            }
        }

        val grouped = rawItems.groupBy { it.groupKey }
        val candidates: List<RawAssessment> = if (grouped.size > 1 && grouped.keys.any { it.isNotBlank() }) {
            val targetTemplateId = sheetJson.optCleanString("assessment_template_id")
                .ifBlank { sheetJson.optJSONObject("template")?.optCleanString("id").orEmpty() }
                .ifBlank { sheetJson.optJSONObject("class")?.optCleanString("class_level_id").orEmpty() }
            grouped[targetTemplateId]
                ?: grouped.values.maxByOrNull { group ->
                    val scoreMatch = group.count { it.meta.id in idsWithScores } * 100
                    val activeScore = if (group.all { it.isActive }) 20 else 0
                    val sum = group.sumOf { it.meta.max }
                    val sumBonus = if (Math.abs(sum - 100.0) < 0.01) 50 else 0
                    scoreMatch + activeScore + sumBonus
                }
                ?: rawItems
        } else {
            rawItems.filter { it.isActive }.ifEmpty { rawItems }
        }

        val totalRawMax = candidates.sumOf { it.meta.max }
        val hasDuplicateNames = candidates.map { it.meta.name.trim().lowercase() }.distinct().size < candidates.size
        val deduped: List<RawAssessment> = if (!hasDuplicateNames && Math.abs(totalRawMax - 100.0) < 0.01) {
            candidates
        } else if (hasDuplicateNames || totalRawMax > 105.0) {
            val byName = candidates.groupBy { it.meta.name.trim().lowercase() }
            val picked = byName.values.map { list ->
                list.firstOrNull { it.meta.id in idsWithScores } ?: list.first()
            }
            val pickedLast = byName.values.map { list ->
                list.firstOrNull { it.meta.id in idsWithScores } ?: list.last()
            }
            val pickedSum = picked.sumOf { it.meta.max }
            val pickedLastSum = pickedLast.sumOf { it.meta.max }
            when {
                Math.abs(pickedSum - 100.0) < 0.01 -> picked
                Math.abs(pickedLastSum - 100.0) < 0.01 -> pickedLast
                else -> {
                    val exams = candidates.filter { it.meta.isExam }
                    val cas = candidates.filter { !it.meta.isExam }
                    val bestExam = exams.firstOrNull { it.meta.id in idsWithScores } ?: exams.firstOrNull()
                    if (bestExam != null) {
                        val neededCa = 100.0 - bestExam.meta.max
                        val distinctFirstCa = cas.groupBy { it.meta.name.trim().lowercase() }.values.map { it.first() }
                        val distinctLastCa = cas.groupBy { it.meta.name.trim().lowercase() }.values.map { it.last() }
                        when {
                            Math.abs(distinctFirstCa.sumOf { it.meta.max } - neededCa) < 0.01 -> distinctFirstCa + bestExam
                            Math.abs(distinctLastCa.sumOf { it.meta.max } - neededCa) < 0.01 -> distinctLastCa + bestExam
                            else -> {
                                val matchingPair = exams.firstNotNullOfOrNull { ex ->
                                    val rem = 100.0 - ex.meta.max
                                    when {
                                        Math.abs(distinctFirstCa.sumOf { it.meta.max } - rem) < 0.01 -> distinctFirstCa + ex
                                        Math.abs(distinctLastCa.sumOf { it.meta.max } - rem) < 0.01 -> distinctLastCa + ex
                                        else -> null
                                    }
                                }
                                matchingPair ?: (if (Math.abs(pickedSum - 100.0) <= Math.abs(pickedLastSum - 100.0)) picked else pickedLast)
                            }
                        }
                    } else {
                        picked
                    }
                }
            }
        } else {
            candidates
        }

        return deduped
            .sortedWith(compareBy<RawAssessment> { if (it.meta.isExam) 1 else 0 }.thenBy { it.sortOrder }.thenBy { it.meta.id })
            .map { it.meta }
    }

    private fun parseSchoolInfo(
        school: JSONObject?,
        academic: JSONObject? = null,
        access: JSONObject? = null,
    ): TenantInfo {
        val sessionName = academic?.optJSONObject("session")?.optCleanString("name").orEmpty()
        val termName = academic?.optJSONObject("term")?.optCleanString("name").orEmpty()
        return TenantInfo(
            id = school?.optInt("id", 0) ?: 0,
            name = school?.optCleanString("name")?.ifBlank { "EduCoreNG" } ?: "EduCoreNG",
            subdomain = school?.optCleanString("slug")?.ifBlank { "educore" } ?: "educore",
            current_session = sessionName,
            current_term = termName,
            status = access?.optCleanString("state")?.ifBlank { "active" } ?: "active",
        )
    }

    private fun parseInvoiceList(arr: JSONArray): List<InvoiceRecord> {
        return (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            val total = parseDoubleFlex(o.opt("total_amount").takeIf { it != null } ?: o.opt("total"))
            val paid = parseDoubleFlex(o.opt("amount_paid").takeIf { it != null } ?: o.opt("paid"))
            val bal = parseDoubleFlex(o.opt("balance").takeIf { it != null } ?: (total - paid))
            InvoiceRecord(
                id = o.optInt("id"),
                ref = o.optString("invoice_number").ifBlank { o.optString("number").ifBlank { o.optString("ref") } },
                student_id = o.optInt("student_id", 0),
                student_name = o.optLabelValue("student_name", "student"),
                class_name = o.optLabelValue("class", "class_name", "current_class"),
                term = o.optLabelValue("term", "term_name"),
                session = o.optLabelValue("session", "academic_session", "session_name"),
                total_amount = total,
                amount_paid = paid,
                outstanding = bal.coerceAtLeast(0.0),
                status = o.optString("status", if (bal <= 0.0) "paid" else "pending"),
                due_date = o.optString("due_date"),
            )
        }
    }

    private fun parsePaymentTransactionList(arr: JSONArray?): List<PaymentTransactionRecord> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            PaymentTransactionRecord(
                id = o.optInt("id", idx + 1),
                invoice_id = o.optInt("invoice_id", 0),
                invoice_ref = o.optString("invoice_number").ifBlank { o.optString("invoice_ref") },
                student_name = o.optString("student_name").ifBlank { o.optString("student") },
                reference = o.optString("reference").ifBlank { o.optString("gateway_reference") },
                gateway = o.optString("gateway").ifBlank { o.optString("method") },
                channel = o.optString("channel"),
                amount = parseDoubleFlex(o.opt("amount")),
                paid_by_name = o.optString("paid_by_name"),
                paid_at = o.optString("paid_at").ifBlank { o.optString("created_at") },
            )
        }
    }

    private fun parseSubscriptionInvoices(arr: JSONArray?): List<SubscriptionInvoiceRecord> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            val minor = parseDoubleFlex(o.opt("amount_minor"))
            val ngn = parseDoubleFlex(o.opt("amount_ngn")).takeIf { it > 0.0 }
                ?: parseDoubleFlex(o.opt("amount")).takeIf { it > 0.0 }
                ?: (minor / 100.0)
            SubscriptionInvoiceRecord(
                id = o.optInt("id", idx + 1),
                invoiceNumber = o.optString("invoice_number").ifBlank { "SUB-${idx + 1}" },
                operation = o.optString("operation", "renewal"),
                billingCycle = o.optString("billing_cycle", "termly"),
                studentCount = o.optInt("student_count", 0),
                amountNgn = ngn,
                status = o.optString("status", "pending"),
                dueDate = o.optString("due_date"),
                paidAt = o.optString("paid_at"),
            )
        }
    }

    private fun parseSubscriptionAttempts(arr: JSONArray?): List<SubscriptionAttemptRecord> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            val minor = parseDoubleFlex(o.opt("amount_minor"))
            val ngn = parseDoubleFlex(o.opt("amount_ngn")).takeIf { it > 0.0 }
                ?: parseDoubleFlex(o.opt("amount")).takeIf { it > 0.0 }
                ?: (minor / 100.0)
            SubscriptionAttemptRecord(
                id = o.optInt("id", idx + 1),
                reference = o.optString("reference"),
                gateway = o.optString("gateway"),
                amountNgn = ngn,
                status = o.optString("status", "pending"),
                transferReference = o.optString("transfer_reference"),
                createdAt = o.optString("created_at"),
            )
        }
    }

    private fun parseSubscriptionPayload(subJson: JSONObject): Triple<SubscriptionSummary, List<SubscriptionGatewayOption>, List<SubscriptionInvoiceRecord>> {
        val subObj = subJson.optJSONObject("subscription") ?: JSONObject()
        val gwObj = subJson.optJSONObject("gateways")
        val bankObj = gwObj?.optJSONObject("bank_transfer")
        val summary = SubscriptionSummary(
            state = subObj.optString("state", "free"),
            capacity = subObj.optInt("capacity", 50),
            activeStudents = subObj.optInt("active_students", 0),
            remainingSlots = subObj.optInt("remaining_slots", 0),
            expiresAt = subObj.optString("expires_at"),
            billingUrl = subJson.optString("billing_url"),
            bankName = bankObj?.optString("bank_name").orEmpty(),
            bankAccountName = bankObj?.optString("account_name").orEmpty(),
            bankAccountNumber = bankObj?.optString("account_number").orEmpty(),
        )
        val gateways = mutableListOf<SubscriptionGatewayOption>()
        listOf("paystack" to "Paystack", "monnify" to "Monnify", "flutterwave" to "Flutterwave").forEach { (key, label) ->
            val entry = gwObj?.optJSONObject(key)
            if (entry != null && entry.optBoolean("enabled", true)) {
                gateways.add(SubscriptionGatewayOption(key = key, label = entry.optString("label").ifBlank { label }, enabled = true))
            }
        }
        if (gateways.isEmpty()) {
            gateways.add(SubscriptionGatewayOption("paystack", "Paystack", true))
            gateways.add(SubscriptionGatewayOption("monnify", "Monnify", true))
        }
        val invoices = parseSubscriptionInvoices(subJson.optJSONArray("invoices"))
        return Triple(summary, gateways, invoices)
    }

    private fun extractTemplateName(sheetJson: JSONObject): String {
        return listOf(
            sheetJson.optJSONObject("template")?.optCleanString("name").orEmpty(),
            sheetJson.optJSONObject("assessment_template")?.optCleanString("name").orEmpty(),
            sheetJson.optCleanString("template_name"),
        ).firstOrNull { it.isNotBlank() }.orEmpty()
    }

    private fun parseGradingScale(json: JSONObject?): List<WaecGradeScaleItem> {
        if (json == null) return emptyList()
        val arr = json.optJSONArray("grading_scale")
            ?: json.optJSONArray("grade_scale")
            ?: json.optJSONArray("grading_scales")
            ?: json.optJSONArray("grades")
            ?: json.optJSONObject("academic")?.optJSONArray("grading_scale")
            ?: return emptyList()
        return (0 until arr.length()).mapNotNull { idx ->
            val g = arr.optJSONObject(idx) ?: return@mapNotNull null
            val letter = g.optCleanString("grade")
                .ifBlank { g.optCleanString("grade_letter") }
                .ifBlank { g.optCleanString("letter") }
            if (letter.isBlank()) return@mapNotNull null
            val min = parseDoubleFlex(g.opt("min_score").takeIf { it != null && it != JSONObject.NULL } ?: g.opt("min")).toInt()
            val max = parseDoubleFlex(g.opt("max_score").takeIf { it != null && it != JSONObject.NULL } ?: g.opt("max")).toInt()
            val remark = g.optCleanString("remark").ifBlank { g.optCleanString("description") }
            val isPass = g.optBoolean("is_pass_grade", g.optBoolean("is_pass", !letter.startsWith("F", true)))
            val point = g.optInt("grade_point", g.optInt("point", 0))
            WaecGradeScaleItem(letter, min, max, remark, isPass, point)
        }
    }

    private fun parsePublishedResults(resJson: JSONObject?, scale: List<WaecGradeScaleItem>): List<ScoreRecord> {
        if (resJson == null) return emptyList()
        val stObj = resJson.optJSONObject("student")
        val stId = stObj?.optInt("id", 0) ?: 0
        val stName = stObj?.optCleanString("name").orEmpty()
        val clsName = stObj?.optLabelValue("class", "class_name", "current_class").orEmpty()
        val out = mutableListOf<ScoreRecord>()
        var rowId = 1
        val resultsArr = resJson.optJSONArray("results") ?: JSONArray()
        for (i in 0 until resultsArr.length()) {
            val r = resultsArr.optJSONObject(i) ?: continue
            val termLabel = r.optLabelValue("term", "term_name")
            val sessionLabel = r.optLabelValue("session", "academic_session", "session_name")
            val subs = r.optJSONArray("subjects") ?: JSONArray()
            for (j in 0 until subs.length()) {
                val s = subs.optJSONObject(j) ?: continue
                val assArr = s.optJSONArray("assessments") ?: JSONArray()
                var ca1 = 0
                var ca2 = 0
                var exam = 0
                val breakdown = mutableListOf<ScoreComponentValue>()
                for (k in 0 until assArr.length()) {
                    val a = assArr.optJSONObject(k) ?: continue
                    val n = a.optCleanString("name", "Component ${k + 1}")
                    val maxScore = parseDoubleFlex(a.opt("max")).takeIf { it > 0.0 } ?: 100.0
                    val v = parseDoubleFlex(a.opt("score"))
                    val isExam = n.contains("exam", ignoreCase = true)
                    breakdown.add(
                        ScoreComponentValue(
                            assessmentId = a.optLong("id", (k + 1).toLong()),
                            name = n,
                            max = maxScore,
                            score = v,
                            isExam = isExam,
                        )
                    )
                    when {
                        isExam -> exam = v.toInt()
                        ca1 == 0 -> ca1 = v.toInt()
                        else -> ca2 += v.toInt()
                    }
                }
                val tot = parseDoubleFlex(s.opt("total")).toInt()
                val fallback = gradeFromScale(tot, scale)
                val gradeLetter = s.optCleanString("grade")
                    .ifBlank { s.optCleanString("grade_letter") }
                    .ifBlank { fallback.grade_letter }
                val remark = s.optCleanString("remark").ifBlank { fallback.remark }
                val isPass = if (s.has("is_pass")) {
                    s.optBoolean("is_pass", true)
                } else if (gradeLetter.isNotBlank()) {
                    !gradeLetter.startsWith("F", true)
                } else {
                    tot >= 40
                }
                out.add(
                    ScoreRecord(
                        id = rowId++,
                        student_id = stId,
                        student_name = stName,
                        class_name = clsName,
                        subject = s.optCleanString("subject"),
                        ca1 = ca1,
                        ca2 = ca2,
                        exam = exam,
                        total = tot,
                        grade = WaecGrade(gradeLetter, remark, isPass),
                        breakdown = breakdown,
                        term = termLabel,
                        session = sessionLabel,
                    )
                )
            }
        }
        return out
    }

    private fun parseScoreSheetRecords(
        sheetJson: JSONObject,
        assessments: List<ScoreAssessmentMeta>,
        scale: List<WaecGradeScaleItem>,
    ): List<ScoreRecord> {
        val className = sheetJson.optJSONObject("class")?.optCleanString("name").orEmpty()
        val subjectName = sheetJson.optJSONObject("subject")?.optCleanString("name").orEmpty()
        val stArr = sheetJson.optJSONArray("students") ?: JSONArray()
        val maxTotal = assessments.sumOf { it.max }.coerceAtLeast(1.0)
        val out = mutableListOf<ScoreRecord>()
        for (i in 0 until stArr.length()) {
            val st = stArr.optJSONObject(i) ?: continue
            val stId = st.optInt("id")
            val stName = st.optCleanString("name", "Student")
            val scoresObj = st.optJSONObject("scores") ?: JSONObject()
            var ca1 = 0
            var ca2 = 0
            var exam = 0
            var dynamicTotal = 0.0
            val breakdown = mutableListOf<ScoreComponentValue>()
            assessments.forEachIndexed { idx, meta ->
                val cell = scoresObj.optJSONObject(meta.id.toString())
                val raw = cell?.opt("value")?.takeIf { it != JSONObject.NULL }
                    ?: cell?.opt("total")?.takeIf { it != JSONObject.NULL }
                    ?: scoresObj.opt(meta.id.toString())?.takeIf { it != JSONObject.NULL }
                val v = parseDoubleFlex(raw)
                dynamicTotal += v
                breakdown.add(
                    ScoreComponentValue(
                        assessmentId = meta.id,
                        name = meta.name,
                        max = meta.max,
                        score = v,
                        isExam = meta.isExam,
                    )
                )
                when {
                    meta.isExam -> exam = v.toInt()
                    idx == 0 -> ca1 = v.toInt()
                    else -> ca2 += v.toInt()
                }
            }
            val tot = Math.round(dynamicTotal).toInt()
            val pct = Math.round((dynamicTotal / maxTotal) * 100.0).toInt().coerceIn(0, 100)
            val fallback = gradeFromScale(pct, scale)
            val gradeLetter = st.optCleanString("grade")
                .ifBlank { st.optCleanString("grade_letter") }
                .ifBlank { fallback.grade_letter }
            val remark = st.optCleanString("remark").ifBlank { fallback.remark }
            val isPass = if (st.has("is_pass")) {
                st.optBoolean("is_pass", true)
            } else if (gradeLetter.isNotBlank()) {
                !gradeLetter.startsWith("F", true)
            } else {
                pct >= 40
            }
            out.add(
                ScoreRecord(
                    id = stId,
                    student_id = stId,
                    student_name = stName,
                    class_name = className,
                    subject = subjectName,
                    ca1 = ca1,
                    ca2 = ca2,
                    exam = exam,
                    total = tot,
                    grade = WaecGrade(gradeLetter, remark, isPass),
                    breakdown = breakdown,
                )
            )
        }
        return out
    }

    private fun parseSchedule(schedJson: JSONObject?): List<TimetableEntry> {
        if (schedJson == null) return emptyList()
        val out = mutableListOf<TimetableEntry>()
        fun appendArray(arr: JSONArray?, sourceTag: String) {
            if (arr == null) return
            for (i in 0 until arr.length()) {
                val dayObj = arr.optJSONObject(i) ?: continue
                val dayName = dayObj.optCleanString("day")
                val periods = dayObj.optJSONArray("periods")
                if (periods != null) {
                    for (j in 0 until periods.length()) {
                        val p = periods.optJSONObject(j) ?: continue
                        val start = p.optCleanString("start_time")
                        val end = p.optCleanString("end_time")
                        val range = listOf(start, end).filter { it.isNotBlank() }.joinToString("–").ifBlank { "Period ${j + 1}" }
                        out.add(
                            TimetableEntry(
                                day = dayName,
                                period = range,
                                class_name = p.optCleanString("class"),
                                subject = p.optCleanString("subject"),
                                teacher = p.optCleanString("teacher"),
                                room = p.optCleanString("venue").ifBlank { "Class" },
                                source = p.optCleanString("source", sourceTag),
                            )
                        )
                    }
                } else {
                    val start = dayObj.optCleanString("start_time")
                    val end = dayObj.optCleanString("end_time")
                    val range = listOf(start, end).filter { it.isNotBlank() }.joinToString("–").ifBlank { dayObj.optCleanString("period") }
                    out.add(
                        TimetableEntry(
                            day = dayName,
                            period = range,
                            class_name = dayObj.optCleanString("class").ifBlank { dayObj.optCleanString("class_name") },
                            subject = dayObj.optCleanString("subject"),
                            teacher = dayObj.optCleanString("teacher"),
                            room = dayObj.optCleanString("venue").ifBlank { dayObj.optCleanString("room", "Class") },
                            source = dayObj.optCleanString("source", sourceTag),
                        )
                    )
                }
            }
        }
        val primary = schedJson.optJSONArray("week")
            ?: schedJson.optJSONArray("class_timetable")
            ?: schedJson.optJSONArray("lessons")
        appendArray(primary, "class")
        val subjectSchedule = schedJson.optJSONArray("subject_schedule")
            ?: schedJson.optJSONArray("teaching_schedule")
            ?: schedJson.optJSONArray("my_subjects")
        appendArray(subjectSchedule, "subject")
        return out
    }

    private fun parseExamTimetable(json: JSONObject?): List<ExamTimetableEntry> {
        if (json == null) return emptyList()
        val arr = json.optJSONArray("exam_timetable")
            ?: json.optJSONArray("exams")
            ?: json.optJSONArray("data")
            ?: return emptyList()
        return (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            val subject = o.optCleanString("subject").ifBlank { o.optJSONObject("subject")?.optCleanString("name").orEmpty() }
            if (subject.isBlank() && o.optCleanString("title").isBlank()) return@mapNotNull null
            val start = o.optCleanString("start_time")
            val end = o.optCleanString("end_time")
            val timeRange = listOf(start, end).filter { it.isNotBlank() }.joinToString("–")
                .ifBlank { o.optCleanString("time") }
            ExamTimetableEntry(
                id = o.optInt("id", idx + 1),
                date = o.optCleanString("exam_date").ifBlank { o.optCleanString("date") },
                time = timeRange,
                subject = subject.ifBlank { o.optCleanString("title") },
                className = o.optCleanString("class").ifBlank { o.optCleanString("class_name") },
                venue = o.optCleanString("venue").ifBlank { o.optCleanString("room") },
                invigilator = o.optCleanString("invigilator"),
            )
        }
    }

    private fun parseDutyTimetable(json: JSONObject?): List<DutyTimetableEntry> {
        if (json == null) return emptyList()
        val arr = json.optJSONArray("duty_timetable")
            ?: json.optJSONArray("duties")
            ?: json.optJSONArray("duty_roster")
            ?: json.optJSONArray("data")
            ?: return emptyList()
        return (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            val duty = o.optCleanString("duty").ifBlank { o.optCleanString("title") }.ifBlank { o.optCleanString("task") }
            val staff = o.optCleanString("staff_name").ifBlank { o.optJSONObject("staff")?.optCleanString("name").orEmpty() }
            if (duty.isBlank() && staff.isBlank()) return@mapNotNull null
            DutyTimetableEntry(
                id = o.optInt("id", idx + 1),
                day = o.optCleanString("day").ifBlank { o.optCleanString("day_of_week") },
                date = o.optCleanString("duty_date").ifBlank { o.optCleanString("date") },
                duty = duty,
                staffName = staff,
                location = o.optCleanString("location").ifBlank { o.optCleanString("area") },
                shift = o.optCleanString("shift").ifBlank { o.optCleanString("time") },
            )
        }
    }

    private fun parseCalendarEvents(json: JSONObject?): List<CalendarEventItem> {
        if (json == null) return emptyList()
        val arr = json.optJSONArray("events")
            ?: json.optJSONArray("calendar_events")
            ?: json.optJSONArray("data")
            ?: return emptyList()
        return (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            val title = o.optCleanString("title")
            if (title.isBlank()) return@mapNotNull null
            CalendarEventItem(
                id = o.optInt("id", idx + 1),
                title = title,
                description = o.optCleanString("description").ifBlank { o.optCleanString("body") },
                startDate = o.optCleanString("start_date").ifBlank { o.optCleanString("date") },
                endDate = o.optCleanString("end_date"),
                category = o.optCleanString("category").ifBlank { o.optCleanString("type") },
                audience = o.optCleanString("audience"),
            )
        }
    }

    private fun mapDeepLinkToTab(type: String?, roleGroup: String): String {
        val low = type?.trim()?.lowercase().orEmpty()
        return when {
            low in listOf("attendance") -> if (roleGroup == "staff") "attend" else "home"
            low in listOf("results", "scores", "report_card") -> if (roleGroup in listOf("parent", "student", "staff")) "scores" else "home"
            low in listOf("fees", "invoice", "payment") -> "payments"
            low in listOf("admissions") -> "schools"
            low in listOf("staff_chat", "staff_room") -> "staff_chat"
            low in listOf("chat", "agent_chat", "partner_chat") -> "chat"
            low in listOf("notice", "notices", "announcement", "announcements", "broadcast", "broadcasts") ->
                if (roleGroup == "super_admin") "broadcasts" else "notices"
            low in listOf("message", "messages", "inbox", "support", "support_ticket") -> "inbox"
            else -> "notifications"
        }
    }

    private fun buildAgentThread(
        id: Int,
        title: String,
        subtitle: String,
        remotePath: String,
        chatJson: JSONObject?,
        unread: Int,
    ): ChatThread {
        val items = chatJson?.optJSONArray("items")
        val last = items?.takeIf { it.length() > 0 }?.optJSONObject(items.length() - 1)
        val preview = last?.optCleanString("detail")?.takeIf { it.isNotBlank() }
            ?: last?.optCleanString("body")?.takeIf { it.isNotBlank() }
            ?: if (last != null && !last.isNull("attachment")) "Attachment" else subtitle
        return ChatThread(
            id = id,
            title = title,
            subtitle = subtitle,
            last_message = preview,
            last_sender_name = last?.optCleanString("sender_name").orEmpty(),
            last_message_at = last?.optCleanString("time").orEmpty()
                .ifBlank { last?.optCleanString("created_at").orEmpty() },
            unread_count = unread,
            remotePath = remotePath,
        )
    }

    private fun parsePortalChatMessages(threadId: Int, chatJson: JSONObject?): List<ChatMessage> {
        if (chatJson == null) return emptyList()
        val items = chatJson.optJSONArray("items") ?: JSONArray()
        val out = mutableListOf<ChatMessage>()
        val seenIds = mutableSetOf<Int>()
        val myId = _uiState.value.user?.id ?: 0
        for (i in 0 until items.length()) {
            val m = items.optJSONObject(i) ?: continue
            val senderId = m.optInt("sender_id", 0)
            val mine = if (m.has("mine") || m.has("is_me")) {
                m.optBoolean("mine", m.optBoolean("is_me", false))
            } else {
                senderId > 0 && myId > 0 && senderId == myId
            }
            val rawId = m.optInt("id", 0)
            val uniqueId = if (rawId > 0 && seenIds.add(rawId)) rawId else (1_000_000 + i)
            val receiptStatus = when {
                m.optCleanString("receipt_status").isNotBlank() -> m.optCleanString("receipt_status")
                m.optCleanString("status").isNotBlank() -> m.optCleanString("status")
                m.optCleanString("read_at").isNotBlank() -> "read"
                m.optCleanString("delivered_at").isNotBlank() -> "delivered"
                mine -> "sent"
                else -> ""
            }
            val rawAttach = m.opt("attachment")
            var attachUrl = ""
            var attachName = ""
            var attachType = ""
            when (rawAttach) {
                is JSONObject -> {
                    attachUrl = rawAttach.optCleanString("url", rawAttach.optCleanString("path"))
                    attachName = rawAttach.optCleanString("name", rawAttach.optCleanString("filename", "Attachment"))
                    attachType = rawAttach.optCleanString("mime", rawAttach.optCleanString("type"))
                }
                is String -> {
                    if (rawAttach.isNotBlank() && rawAttach != "null") {
                        attachUrl = rawAttach
                        attachName = rawAttach.substringAfterLast("/").ifBlank { "Attachment" }
                    }
                }
            }
            if (attachUrl.isBlank()) {
                attachUrl = m.optCleanString("attachment_url", m.optCleanString("media_url"))
                if (attachUrl.isNotBlank()) {
                    attachName = m.optCleanString("attachment_name", attachUrl.substringAfterLast("/").ifBlank { "Attachment" })
                    attachType = m.optCleanString("attachment_type")
                }
            }
            if (attachUrl.isNotBlank() && !attachUrl.startsWith("http://", true) && !attachUrl.startsWith("https://", true)) {
                attachUrl = BuildConfig.API_BASE_URL.trimEnd('/') + "/" + attachUrl.trimStart('/')
            }
            val senderName = m.optCleanString("sender_name")
                .ifBlank { m.optCleanString("sender") }
                .ifBlank { if (mine) "You" else "Superadmin team" }
            out.add(
                ChatMessage(
                    id = uniqueId,
                    thread_id = threadId,
                    sender_id = senderId.takeIf { it > 0 } ?: if (mine) myId else 0,
                    sender_name = senderName,
                    sender_role = if (mine) "self" else "partner",
                    body = m.optCleanString("detail").ifBlank { m.optCleanString("body") },
                    created_at = m.optCleanString("time").ifBlank { m.optCleanString("created_at") },
                    is_mine = mine,
                    status = receiptStatus,
                    attachmentUrl = attachUrl,
                    attachmentName = attachName,
                    attachmentType = attachType,
                )
            )
        }
        return out
    }

    private suspend fun fetchPortalChatJson(remotePath: String): JSONObject? {
        return when {
            remotePath == "agent/portal/chat/private" -> parseJson(api.agentChatPrivate())
            remotePath == "agent/portal/chat/group" -> parseJson(api.agentChatGroup())
            remotePath == "platform/agents/chat/group" -> parseJson(api.platformAgentGroupChat())
            remotePath.startsWith("platform/agents/chat/private/") -> {
                val id = remotePath.removePrefix("platform/agents/chat/private/").toIntOrNull() ?: return null
                parseJson(api.platformAgentPrivateChat(id))
            }
            else -> null
        }
    }

    private fun resolveChatRemotePath(threadId: Int): String {
        val existing = _uiState.value.chatThreads.find { it.id == threadId }?.remotePath.orEmpty()
        if (existing.isNotBlank()) return existing
        val role = _uiState.value.user?.portalRole().orEmpty()
        return when {
            role == "agent" && threadId == -2 -> "agent/portal/chat/group"
            role == "agent" -> "agent/portal/chat/private"
            role == "super_admin" && threadId == -2 -> "platform/agents/chat/group"
            role == "super_admin" && threadId > 0 -> "platform/agents/chat/private/$threadId"
            else -> ""
        }
    }

    fun openChatThread(threadId: Int) {
        _uiState.update { state ->
            val updatedThreads = state.chatThreads.map {
                if (it.id == threadId) it.copy(unread_count = 0) else it
            }
            state.copy(
                activeChatThreadId = threadId,
                chatMessages = emptyList(),
                chatThreads = updatedThreads,
                chatUnreadCount = updatedThreads.sumOf { it.unread_count },
            )
        }
        viewModelScope.launch {
            val path = resolveChatRemotePath(threadId)
            val chatJson = runCatching { fetchPortalChatJson(path) }.getOrNull()
            val msgs = parsePortalChatMessages(threadId, chatJson)
            _uiState.update { state ->
                if (state.activeChatThreadId == threadId) {
                    val updatedThreads = state.chatThreads.map {
                        if (it.id == threadId) it.copy(unread_count = 0) else it
                    }
                    state.copy(
                        chatMessages = msgs,
                        chatThreads = updatedThreads,
                        chatUnreadCount = updatedThreads.sumOf { it.unread_count },
                    )
                } else state
            }
        }
    }

    fun closeChatThread() {
        _uiState.update { it.copy(activeChatThreadId = null, chatMessages = emptyList()) }
    }

    fun createChatThread(threadId: Int?, title: String, message: String, onSuccess: () -> Unit = {}) {
        val target = threadId?.let { id -> _uiState.value.chatThreads.find { it.id == id } }
            ?: _uiState.value.chatThreads.firstOrNull { it.id > 0 }
            ?: _uiState.value.chatThreads.firstOrNull()
        if (target == null) {
            _uiState.update { it.copy(toastMessage = "Select a chat channel from your list") }
            return
        }
        openChatThread(target.id)
        val cleanMsg = message.trim()
        val cleanTitle = title.trim()
        val payload = when {
            cleanTitle.isNotBlank() && cleanMsg.isNotBlank() -> "$cleanTitle: $cleanMsg"
            cleanMsg.isNotBlank() -> cleanMsg
            else -> cleanTitle
        }
        if (payload.isNotBlank()) {
            sendChatMessage(target.id, payload, onSuccess = onSuccess)
        } else {
            onSuccess()
        }
    }

    fun sendChatMessage(threadId: Int, body: String, onSuccess: () -> Unit = {}) {
        val cleanBody = body.trim()
        if (cleanBody.isBlank() || _uiState.value.isSendingChatMessage) return
        val clientId = UUID.randomUUID().toString()
        val path = resolveChatRemotePath(threadId).takeIf { it.isNotBlank() } ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSendingChatMessage = true) }
            try {
                val resp = when {
                    path == "agent/portal/chat/private" -> api.sendAgentChatPrivate(cleanBody, clientId)
                    path == "agent/portal/chat/group" -> api.sendAgentChatGroup(cleanBody, clientId)
                    path == "platform/agents/chat/group" -> api.sendPlatformAgentGroupChat(
                        jsonBody {
                            put("body", cleanBody)
                            put("client_message_id", clientId)
                        }
                    )
                    path.startsWith("platform/agents/chat/private/") -> {
                        val agId = path.removePrefix("platform/agents/chat/private/").toIntOrNull() ?: return@launch
                        api.sendPlatformAgentPrivateChat(
                            agId,
                            jsonBody {
                                put("body", cleanBody)
                                put("client_message_id", clientId)
                            }
                        )
                    }
                    else -> {
                        _uiState.update { it.copy(isSendingChatMessage = false) }
                        return@launch
                    }
                }

                if (resp.isSuccessful) {
                    val fresh = runCatching { fetchPortalChatJson(path) }.getOrNull()
                    val msgs = parsePortalChatMessages(threadId, fresh)
                    _uiState.update { state ->
                        val updatedThreads = state.chatThreads.map { t ->
                            if (t.id == threadId) t.copy(last_message = cleanBody, unread_count = 0) else t
                        }
                        if (state.activeChatThreadId == threadId && msgs.isNotEmpty()) {
                            state.copy(
                                isSendingChatMessage = false,
                                chatMessages = msgs,
                                chatThreads = updatedThreads,
                                chatUnreadCount = updatedThreads.sumOf { it.unread_count },
                            )
                        } else {
                            state.copy(
                                isSendingChatMessage = false,
                                chatThreads = updatedThreads,
                                chatUnreadCount = updatedThreads.sumOf { it.unread_count },
                            )
                        }
                    }
                    onSuccess()
                } else {
                    _uiState.update {
                        it.copy(
                            isSendingChatMessage = false,
                            toastMessage = extractServerMessage(resp, "Failed to send message"),
                        )
                    }
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isSendingChatMessage = false,
                        toastMessage = "Failed to send message",
                    )
                }
            }
        }
    }

    private fun startChatPolling() {
        if (chatPollJob?.isActive == true) return
        chatPollJob = viewModelScope.launch(Dispatchers.IO) {
            var pollTick = 0
            while (isActive && !sessionStore.token.isNullOrBlank()) {
                delay(15_000)
                pollTick++
                if (!isAppInForeground) continue

                val activeId = _uiState.value.activeChatThreadId
                val activeThread = _uiState.value.chatThreads.find { it.id == activeId }

                if (sessionStore.authMode == SessionStore.MODE_AGENT) {
                    // Always refresh unread counts across BOTH Private (-1) & Group (-2) threads
                    val dash = runCatching { parseJson(api.agentDashboard()) }.getOrNull()
                    if (dash != null) {
                        dash.optCleanString("csrf").takeIf { it.isNotBlank() }?.let { sessionStore.agentCsrf = it }
                        val privUnread = dash.optInt("chat_private_unread", 0)
                        val grpUnread = dash.optInt("chat_group_unread", 0)
                        val prevPriv = _uiState.value.chatThreads.find { it.id == -1 }?.unread_count ?: 0
                        val prevGrp = _uiState.value.chatThreads.find { it.id == -2 }?.unread_count ?: 0
                        val nextUnread = privUnread + grpUnread
                        val prevUnread = _uiState.value.chatUnreadCount
                        if (nextUnread > prevUnread) {
                            val targetThread = when {
                                privUnread > prevPriv -> -1
                                grpUnread > prevGrp -> -2
                                else -> activeId ?: -1
                            }
                            notifyLocal(
                                channelId = NotificationHelper.CHANNEL_AGENT_CHAT,
                                title = if (targetThread == -2) "New Agent Community message" else "New message from Superadmin team",
                                body = "You have $nextUnread unread message(s) in Partner Chat.",
                                targetTab = "chat",
                                targetThreadId = targetThread,
                            )
                        }
                        if (privUnread != prevPriv || grpUnread != prevGrp || nextUnread != prevUnread) {
                            _uiState.update { st ->
                                val updatedThreads = st.chatThreads.map { t ->
                                    when (t.id) {
                                        -1 -> t.copy(unread_count = privUnread)
                                        -2 -> t.copy(unread_count = grpUnread)
                                        else -> t
                                    }
                                }
                                st.copy(
                                    chatUnreadCount = nextUnread,
                                    chatThreads = updatedThreads,
                                )
                            }
                        }
                    }

                    if (activeThread != null && activeThread.remotePath.isNotBlank()) {
                        val chatJson = runCatching { fetchPortalChatJson(activeThread.remotePath) }.getOrNull()
                        val msgs = parsePortalChatMessages(activeThread.id, chatJson)
                        val previousLastId = _uiState.value.chatMessages.lastOrNull()?.id
                        val newest = msgs.lastOrNull()
                        if (newest != null && newest.id != previousLastId && !newest.is_mine) {
                            notifyLocal(
                                channelId = NotificationHelper.CHANNEL_AGENT_CHAT,
                                title = "${newest.sender_name} · ${activeThread.title}",
                                body = newest.body.ifBlank { "New attachment" },
                                targetTab = "chat",
                                targetThreadId = activeThread.id,
                            )
                        }
                        if (msgs.isNotEmpty()) {
                            _uiState.update { st ->
                                if (st.activeChatThreadId == activeThread.id) st.copy(chatMessages = msgs) else st
                            }
                        }
                    }

                    if (pollTick % 2 == 0) {
                        pollAgentNoticesQuietly()
                    }
                } else {
                    if (activeThread != null && activeThread.remotePath.isNotBlank()) {
                        val chatJson = runCatching { fetchPortalChatJson(activeThread.remotePath) }.getOrNull()
                        val msgs = parsePortalChatMessages(activeThread.id, chatJson)
                        val previousLastId = _uiState.value.chatMessages.lastOrNull()?.id
                        val newest = msgs.lastOrNull()
                        if (newest != null && newest.id != previousLastId && !newest.is_mine) {
                            notifyLocal(
                                channelId = NotificationHelper.CHANNEL_AGENT_CHAT,
                                title = "${newest.sender_name} · ${activeThread.title}",
                                body = newest.body.ifBlank { "New attachment" },
                                targetTab = "chat",
                                targetThreadId = activeThread.id,
                            )
                        }
                        if (msgs.isNotEmpty()) {
                            _uiState.update { st ->
                                if (st.activeChatThreadId == activeThread.id) st.copy(chatMessages = msgs) else st
                            }
                        }
                    }
                    if (pollTick % 2 == 0 && sessionStore.authMode == SessionStore.MODE_API_V1) {
                        pollNotificationsQuietly()
                        pollMessagesAndNoticesQuietly()
                    }
                }
            }
        }
    }

    private suspend fun pollAgentNoticesQuietly() {
        val currentUser = _uiState.value.user ?: return
        val noticesJson = runCatching { parseJson(api.agentMessages()) }.getOrNull() ?: return
        val agentReadNoticeIds = sessionStore.getReadNoticeIds("agent_${currentUser.id}")
        val noticesArr = noticesJson.optJSONArray("items") ?: JSONArray()
        val announcements = mutableListOf<AnnouncementItem>()
        val notifications = mutableListOf<NotificationItem>()
        for (i in 0 until noticesArr.length()) {
            val row = noticesArr.optJSONObject(i) ?: continue
            val title = row.optCleanString("title", "EduCoreNG Update")
            val detail = row.optCleanString("detail", row.optCleanString("body"))
            val id = row.optInt("id", i + 1)
            val serverRead = row.optBoolean("is_read", row.optBoolean("read", false))
            val isReadFinal = serverRead || id in agentReadNoticeIds
            val createdAt = row.optCleanString("time", row.optCleanString("created_at"))
            announcements.add(
                AnnouncementItem(
                    id = id,
                    title = title,
                    body = detail,
                    audience = "Partners",
                    author = "EduCoreNG",
                    date = createdAt,
                    isRead = isReadFinal,
                )
            )
            notifications.add(
                NotificationItem(
                    id = id,
                    title = title,
                    body = detail,
                    channel = NotificationHelper.CHANNEL_NOTICES,
                    target_tab = "notices",
                    read = isReadFinal,
                    created_at = createdAt,
                )
            )
        }
        val filtered = notifications.filter { NotificationHelper.isChannelAllowedForRole("agent", it.channel) }
        if (!notificationsSeeded) {
            seenNotificationIds.addAll(filtered.map { it.id })
            notificationsSeeded = true
        } else {
            filtered.filter { !it.read && it.id !in seenNotificationIds }.take(2).forEach { item ->
                notifyLocal(
                    channelId = item.channel,
                    title = item.title.ifBlank { "EduCoreNG Partner Update" },
                    body = item.body.ifBlank { "You have a new announcement." },
                    targetTab = "notices",
                )
            }
            seenNotificationIds.addAll(filtered.map { it.id })
        }
        _uiState.update { st ->
            st.copy(
                announcements = announcements,
                notifications = filtered,
                unreadCount = filtered.count { !it.read },
            )
        }
    }

    private suspend fun pollMessagesAndNoticesQuietly() {
        val currentUser = _uiState.value.user ?: return
        val role = currentUser.portalRole()
        val userReadKey = "${role}_${currentUser.id}"
        val readMsgIds = sessionStore.getReadMessageIds(userReadKey)
        val readNoticeIds = sessionStore.getReadNoticeIds(userReadKey)

        val msgJson = runCatching { parseJson(api.messages()) }.getOrNull()
        if (msgJson != null) {
            val parsedMsgs = parseMessagesList(msgJson, currentUser.id, currentUser.name).map { msg ->
                if (msg.id in readMsgIds) msg.copy(isRead = true) else msg
            }
            _uiState.update { st ->
                st.copy(messages = mergeMessageLists(parsedMsgs, st.messages))
            }
        }

        val annJson = runCatching { parseJson(api.announcements()) }.getOrNull()
        if (annJson != null) {
            val arr = annJson.optJSONArray("announcements") ?: annJson.optJSONArray("data") ?: JSONArray()
            if (arr.length() > 0) {
                val parsedNotices = (0 until arr.length()).mapNotNull { idx ->
                    val o = arr.optJSONObject(idx) ?: return@mapNotNull null
                    val id = o.optInt("id", idx + 1)
                    val serverRead = o.optBoolean("is_read", o.optBoolean("read", false))
                    AnnouncementItem(
                        id = id,
                        title = o.optCleanString("title"),
                        body = o.optCleanString("body"),
                        audience = o.optCleanString("audience", "all"),
                        author = o.optCleanString("author", "Administration"),
                        date = o.optCleanString("publish_date").ifBlank { o.optCleanString("created_at") },
                        isRead = serverRead || id in readNoticeIds,
                    )
                }
                _uiState.update { st -> st.copy(announcements = parsedNotices) }
            }
        }
    }

    private suspend fun pollNotificationsQuietly() {
        val currentUser = _uiState.value.user ?: return
        val activePortalRole = currentUser.portalRole()
        val roleGroup = currentUser.roleGroup()
        val notifJson = runCatching { parseJson(api.notifications()) }.getOrNull() ?: return
        val arr = notifJson.optJSONArray("notifications") ?: notifJson.optJSONArray("data") ?: JSONArray()
        val parsedNotifs = (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            val deep = o.optJSONObject("deep_link")
            val deepType = deep?.optCleanString("type").orEmpty()
            val title = o.optCleanString("title")
            val body = o.optCleanString("body")
            val channel = NotificationHelper.normalizeChannelId(
                rawChannel = o.optCleanString("channel").ifBlank { null },
                typeHint = deepType,
                title = title,
                body = body,
                portalRole = activePortalRole,
            )
            NotificationItem(
                id = o.optInt("id", idx + 1),
                title = title,
                body = body,
                channel = channel,
                target_tab = mapDeepLinkToTab(deepType.ifBlank { null }, roleGroup),
                read = o.optBoolean("is_read", o.optBoolean("read", false)),
                created_at = o.optCleanString("published_at").ifBlank { o.optCleanString("created_at") },
            )
        }.filter { NotificationHelper.isChannelAllowedForRole(activePortalRole, it.channel) }

        if (!notificationsSeeded) {
            seenNotificationIds.addAll(parsedNotifs.map { it.id })
            notificationsSeeded = true
        } else {
            parsedNotifs.filter { !it.read && it.id !in seenNotificationIds }.take(2).forEach { item ->
                notifyLocal(
                    channelId = item.channel,
                    title = item.title.ifBlank { "EduCoreNG" },
                    body = item.body.ifBlank { "You have a new school update." },
                    targetTab = item.target_tab.ifBlank { "notifications" },
                )
            }
            seenNotificationIds.addAll(parsedNotifs.map { it.id })
        }
        if (parsedNotifs.isNotEmpty()) {
            _uiState.update { st ->
                st.copy(
                    notifications = parsedNotifs,
                    unreadCount = parsedNotifs.count { !it.read },
                )
            }
        }
    }

    private fun stopChatPolling() {
        chatPollJob?.cancel()
        chatPollJob = null
    }

    override fun onCleared() {
        super.onCleared()
        stopChatPolling()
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
        if (sessionStore.authMode == SessionStore.MODE_API_V1) {
            viewModelScope.launch {
                runCatching { api.markNotificationRead(item.id) }
            }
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
        if (sessionStore.authMode == SessionStore.MODE_API_V1) {
            viewModelScope.launch {
                runCatching { api.markAllNotificationsRead() }
            }
        }
    }

    private fun currentUserReadKey(): String {
        val u = _uiState.value.user ?: return "guest"
        return "${u.portalRole()}_${u.id}"
    }

    fun markNoticeRead(item: AnnouncementItem) {
        if (item.isRead) return
        sessionStore.markNoticeIdsRead(currentUserReadKey(), listOf(item.id))
        _uiState.update { state ->
            val updatedNotices = state.announcements.map {
                if (it.id == item.id) it.copy(isRead = true) else it
            }
            val updatedNotifs = state.notifications.map { n ->
                if (!n.read && (n.id == item.id || n.title.equals(item.title, ignoreCase = true))) n.copy(read = true) else n
            }
            state.copy(
                announcements = updatedNotices,
                notifications = updatedNotifs,
                unreadCount = updatedNotifs.count { !it.read },
            )
        }
    }

    fun markAllNoticesRead() {
        val ids = _uiState.value.announcements.map { it.id }
        sessionStore.markNoticeIdsRead(currentUserReadKey(), ids)
        _uiState.update { state ->
            val updatedNotifs = state.notifications.map { n ->
                if (!n.read && n.channel == NotificationHelper.CHANNEL_NOTICES) n.copy(read = true) else n
            }
            state.copy(
                announcements = state.announcements.map { it.copy(isRead = true) },
                notifications = updatedNotifs,
                unreadCount = updatedNotifs.count { !it.read },
                toastMessage = "All notices marked as read",
            )
        }
    }

    fun markMessageRead(item: MessageItem) {
        if (!item.isRead) {
            sessionStore.markMessageIdsRead(currentUserReadKey(), listOf(item.id))
            _uiState.update { state ->
                state.copy(
                    messages = state.messages.map {
                        if (it.id == item.id) it.copy(isRead = true) else it
                    },
                )
            }
            if (sessionStore.authMode == SessionStore.MODE_API_V1 && item.id > 0) {
                viewModelScope.launch {
                    runCatching { api.markMessageRead(item.id) }
                }
            }
        }
        // Fetch live thread detail & latest replies from GET /api/v1/messages/{id}
        if (sessionStore.authMode == SessionStore.MODE_API_V1 && item.id > 0) {
            viewModelScope.launch {
                runCatching { parseJson(api.messageThread(item.id)) }.getOrNull()?.let { detailJson ->
                    val threadObj = detailJson.optJSONObject("thread")
                        ?: detailJson.optJSONObject("message")
                        ?: detailJson.optJSONObject("data")
                        ?: detailJson
                    val repliesArr = threadObj.optJSONArray("replies")
                        ?: detailJson.optJSONArray("replies")
                        ?: threadObj.optJSONArray("messages")
                        ?: detailJson.optJSONArray("messages")
                        ?: return@let
                    val myId = _uiState.value.user?.id ?: -1
                    val myName = _uiState.value.user?.name.orEmpty()
                    val updatedReplies = (0 until repliesArr.length()).mapNotNull { rIdx ->
                        val r = repliesArr.optJSONObject(rIdx) ?: return@mapNotNull null
                        val rs = r.optJSONObject("sender") ?: r.optJSONObject("user")
                        val senderId = rs?.optInt("id")?.takeIf { it > 0 }
                            ?: r.optInt("sender_id", r.optInt("user_id", -1))
                        val rName = rs?.optCleanString("name").orEmpty()
                            .ifBlank { r.optCleanString("sender_name") }
                            .ifBlank { r.optCleanString("user_name") }
                        val isMine = if (r.has("is_mine")) {
                            r.optBoolean("is_mine", false)
                        } else {
                            (senderId > 0 && senderId == myId) ||
                                (myName.isNotBlank() && rName.equals(myName, ignoreCase = true))
                        }
                        val (rAttachUrl, rAttachName, rAttachType) = extractAttachmentMeta(r)
                        MessageReplyItem(
                            id = r.optInt("id", rIdx + 1),
                            senderName = rName.ifBlank { if (isMine) myName else item.senderName }
                                .ifBlank { "User" },
                            senderRole = rs?.optCleanString("role").orEmpty()
                                .ifBlank { r.optCleanString("sender_role") },
                            body = r.optCleanString("body")
                                .ifBlank { r.optCleanString("message") }
                                .ifBlank { r.optCleanString("content") },
                            date = r.optCleanString("created_at")
                                .ifBlank { r.optCleanString("sent_at") },
                            isMine = isMine,
                            attachmentUrl = rAttachUrl,
                            attachmentName = rAttachName,
                            attachmentType = rAttachType,
                        )
                    }.filter { it.body.isNotBlank() || it.attachmentUrl.isNotBlank() }
                    val (rootUrl, rootName, rootType) = extractAttachmentMeta(threadObj)
                    if (updatedReplies.isNotEmpty() || rootUrl.isNotBlank()) {
                        _uiState.update { state ->
                            state.copy(
                                messages = state.messages.map { m ->
                                    if (m.id == item.id) m.copy(
                                        replies = if (updatedReplies.isNotEmpty()) updatedReplies else m.replies,
                                        attachmentUrl = rootUrl.ifBlank { m.attachmentUrl },
                                        attachmentName = rootName.ifBlank { m.attachmentName },
                                        attachmentType = rootType.ifBlank { m.attachmentType },
                                        isRead = true,
                                    ) else m
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    fun markAllMessagesRead() {
        val ids = _uiState.value.messages.map { it.id }
        sessionStore.markMessageIdsRead(currentUserReadKey(), ids)
        _uiState.update { state ->
            state.copy(
                messages = state.messages.map { it.copy(isRead = true) },
                toastMessage = "All messages marked as read",
            )
        }
        if (sessionStore.authMode == SessionStore.MODE_API_V1) {
            viewModelScope.launch {
                runCatching { api.markAllMessagesRead() }
            }
        }
    }

    fun setPendingTargetTab(tab: String?, threadId: Int? = null) {
        if (!tab.isNullOrBlank()) {
            _uiState.update {
                it.copy(
                    pendingTargetTab = tab,
                    pendingTargetThreadId = threadId ?: it.pendingTargetThreadId,
                )
            }
        }
    }

    fun consumePendingTargetTab() {
        _uiState.update { it.copy(pendingTargetTab = null, pendingTargetThreadId = null) }
    }

    fun syncFcmTokenIfNeeded(context: Context) {
        if (sessionStore.token.isNullOrBlank()) return
        val role = sessionStore.lastPortalRole.orEmpty().ifBlank { _uiState.value.user?.portalRole().orEmpty() }
        val token = sessionStore.fcmToken
        val key = "${sessionStore.authMode}:$role:${_uiState.value.user?.id ?: 0}:$token"
        if (token.isNullOrBlank() || lastSyncedPushKey != key) {
            registerFcmTokenIfAvailable(context)
        }
    }

    fun registerFcmTokenIfAvailable(context: Context) {
        if (sessionStore.token.isNullOrBlank()) return
        val existing = sessionStore.fcmToken
        if (!existing.isNullOrBlank()) {
            viewModelScope.launch(Dispatchers.IO) { pushRegisterTokenToServer(existing) }
        }
        runCatching {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }
            if (FirebaseApp.getApps(context).isNotEmpty()) {
                val messaging = FirebaseMessaging.getInstance()
                messaging.isAutoInitEnabled = true
                messaging.token.addOnSuccessListener { token ->
                    if (!token.isNullOrBlank()) {
                        sessionStore.fcmToken = token
                        viewModelScope.launch(Dispatchers.IO) { pushRegisterTokenToServer(token) }
                    }
                }
            }
        }
    }

    private suspend fun pushRegisterTokenToServer(token: String) {
        runCatching {
            val mode = sessionStore.authMode
            val role = sessionStore.lastPortalRole.orEmpty().ifBlank { _uiState.value.user?.portalRole().orEmpty() }
            val userId = _uiState.value.user?.id ?: 0
            val syncKey = "$mode:$role:$userId:$token"
            val succeeded = when {
                mode == SessionStore.MODE_AGENT -> {
                    var resp = api.registerAgentChatPush(token = token, nativeKey = nativeDeviceKey())
                    if (!resp.isSuccessful) {
                        val dashJson = runCatching { parseJson(api.agentDashboard()) }.getOrNull()
                        dashJson?.optCleanString("csrf")?.takeIf { it.isNotBlank() }?.let { sessionStore.agentCsrf = it }
                        resp = api.registerAgentChatPush(token = token, nativeKey = nativeDeviceKey())
                    }
                    resp.isSuccessful
                }
                role == "super_admin" -> {
                    val r1 = api.registerPushToken(jsonBody {
                        put("token", token)
                        put("platform", "android")
                    })
                    val r2 = api.registerPlatformAgentChatDevice(jsonBody {
                        put("token", token)
                        put("native_key", nativeDeviceKey())
                    })
                    r1.isSuccessful || r2.isSuccessful
                }
                else -> {
                    val resp = api.registerPushToken(jsonBody {
                        put("token", token)
                        put("platform", "android")
                    })
                    resp.isSuccessful
                }
            }
            if (succeeded) {
                lastSyncedPushKey = syncKey
            }
        }
    }

    private fun notifyLocal(
        channelId: String,
        title: String,
        body: String,
        targetTab: String,
        targetThreadId: Int? = null,
    ) {
        NotificationHelper.showNotification(
            context = getApplication(),
            channelId = channelId,
            title = title,
            body = body,
            targetTab = targetTab,
            targetThreadId = targetThreadId,
        )
    }

    fun toggleDarkTheme(currentResolvedDark: Boolean) {
        val next = !currentResolvedDark
        sessionStore.darkTheme = next
        _uiState.update { it.copy(darkTheme = next) }
    }

    fun loadStaffAttendance() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingColleagues = true) }
            runCatching { parseJson(api.staffAttendance()) }.getOrNull()?.let { json ->
                val parsed = parseStaffAttendancePayload(json)
                val settingsObj = json.optJSONObject("settings") ?: json.optJSONObject("config")
                val activeIn = parsed.first?.takeIf { it.clockInTime.isNotBlank() && it.clockOutTime.isBlank() }?.clockInTime
                if (activeIn != null) sessionStore.clockedInAt = activeIn
                else if (parsed.first?.clockOutTime?.isNotBlank() == true) sessionStore.clockedInAt = null
                _uiState.update {
                    it.copy(
                        staffAttendanceToday = parsed.first,
                        staffAttendanceRecords = parsed.second,
                        staffAttendanceOverview = parsed.third,
                        clockedInAt = sessionStore.clockedInAt,
                        staffAttendanceSettings = settingsObj?.let { s -> parseStaffAttendanceSettings(s) } ?: it.staffAttendanceSettings,
                    )
                }
            }

            // Always fetch live colleagues endpoint (accessible to ALL staff roles for "Clock in for a friend")
            var colleaguesLoaded = emptyList<StaffDirectoryItem>()
            runCatching { parseJson(api.staffAttendanceColleagues()) }.getOrNull()?.let { cJson ->
                colleaguesLoaded = parseStaffDirectoryPayload(cJson)
            }

            // Admin / Super Admin: load full attendance settings, overview, QR token, and directory
            val role = _uiState.value.user?.portalRole().orEmpty()
            if (role in listOf("admin", "super_admin")) {
                runCatching { parseJson(api.adminStaffAttendance()) }.getOrNull()?.let { aJson ->
                    val settingsObj = aJson.optJSONObject("settings")
                        ?: aJson.optJSONObject("config")
                        ?: aJson.optJSONObject("data")?.optJSONObject("settings")
                    val overviewArr = aJson.optJSONArray("overview")
                        ?: aJson.optJSONArray("records")
                        ?: aJson.optJSONArray("staff")
                        ?: aJson.optJSONArray("today")
                    val overviewList = if (overviewArr != null) {
                        (0 until overviewArr.length()).mapNotNull { idx ->
                            overviewArr.optJSONObject(idx)?.let { parseSingleStaffAttendance(it, idx + 1) }
                        }
                    } else null
                    val qrVal = aJson.optCleanString("qr_token")
                        .ifBlank { aJson.optCleanString("token") }
                        .ifBlank { aJson.optJSONObject("qr")?.optCleanString("token").orEmpty() }
                    _uiState.update {
                        it.copy(
                            staffAttendanceSettings = settingsObj?.let { s -> parseStaffAttendanceSettings(s) } ?: it.staffAttendanceSettings,
                            staffAttendanceOverview = if (!overviewList.isNullOrEmpty()) overviewList else it.staffAttendanceOverview,
                            staffAttendanceQrToken = qrVal.ifBlank { it.staffAttendanceQrToken },
                        )
                    }
                }
                if (colleaguesLoaded.isEmpty()) {
                    runCatching { parseJson(api.adminStaff()) }.getOrNull()?.let { staffJson ->
                        colleaguesLoaded = parseStaffDirectoryPayload(staffJson)
                    }
                }
                loadAdminAttendanceQr()
            }

            _uiState.update {
                it.copy(
                    staffDirectory = if (colleaguesLoaded.isNotEmpty()) colleaguesLoaded else it.staffDirectory,
                    isLoadingColleagues = false,
                )
            }
        }
    }

    fun loadAdminAttendanceQr() {
        viewModelScope.launch {
            runCatching { parseJson(api.adminStaffAttendanceQr()) }.getOrNull()?.let { qrJson ->
                val dataObj = qrJson.optJSONObject("data")
                val token = listOf(
                    qrJson.optCleanString("token"),
                    qrJson.optCleanString("qr_token"),
                    qrJson.optCleanString("code"),
                    qrJson.optCleanString("payload"),
                    dataObj?.optCleanString("token").orEmpty(),
                    dataObj?.optCleanString("qr_token").orEmpty(),
                    dataObj?.optCleanString("code").orEmpty(),
                ).firstOrNull { it.isNotBlank() }.orEmpty()
                if (token.isNotBlank()) {
                    _uiState.update { it.copy(staffAttendanceQrToken = token) }
                }
            }
        }
    }

    fun searchStaffColleagues(query: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingColleagues = true) }
            val result = runCatching {
                parseJson(api.staffAttendanceColleagues(query.trim().takeIf { it.isNotBlank() }))
            }.getOrNull()?.let { parseStaffDirectoryPayload(it) }.orEmpty()
            _uiState.update {
                it.copy(
                    staffDirectory = if (result.isNotEmpty()) result else it.staffDirectory,
                    isLoadingColleagues = false,
                )
            }
        }
    }

    private fun parseStaffAttendanceSettings(s: JSONObject): StaffAttendanceSettings {
        return StaffAttendanceSettings(
            enabled = s.optBoolean("enabled", s.optBoolean("is_enabled", true)),
            workStartTime = s.optCleanString("work_start_time")
                .ifBlank { s.optCleanString("start_time") }
                .ifBlank { s.optCleanString("opening_time", "08:00") },
            lateAfterTime = s.optCleanString("late_after_time")
                .ifBlank { s.optCleanString("late_after") }
                .ifBlank { s.optCleanString("late_threshold", "08:15") },
            workEndTime = s.optCleanString("work_end_time")
                .ifBlank { s.optCleanString("end_time") }
                .ifBlank { s.optCleanString("closing_time", "16:00") },
            allowFriendClockIn = s.optBoolean(
                "allow_friend_clock_in",
                s.optBoolean("allow_proxy_clock_in", s.optBoolean("proxy_enabled", true)),
            ),
            requireQrCode = s.optBoolean("require_qr_code", s.optBoolean("require_qr", true)),
            requirePhotoVerification = s.optBoolean("require_photo_verification", s.optBoolean("require_photo", true)),
            qrExpiryMinutes = s.optInt("qr_expiry_minutes", s.optInt("qr_ttl_minutes", 5)),
            geofenceEnabled = s.optBoolean("geofence_enabled", false),
            geofenceRadiusMeters = s.optInt("geofence_radius_meters", s.optInt("geofence_radius", s.optInt("radius_meters", 200))),
            latitude = s.optCleanString("latitude").ifBlank { s.optCleanString("lat") },
            longitude = s.optCleanString("longitude").ifBlank { s.optCleanString("lng") },
            notes = s.optCleanString("notes"),
        )
    }

    fun updateStaffAttendanceSettings(settings: StaffAttendanceSettings, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingAttendanceSettings = true) }
            try {
                val resp = api.updateAdminStaffAttendanceSettings(
                    jsonBody {
                        put("enabled", settings.enabled)
                        put("is_enabled", settings.enabled)
                        put("work_start_time", settings.workStartTime.trim())
                        put("start_time", settings.workStartTime.trim())
                        put("late_after_time", settings.lateAfterTime.trim())
                        put("late_after", settings.lateAfterTime.trim())
                        put("work_end_time", settings.workEndTime.trim())
                        put("end_time", settings.workEndTime.trim())
                        put("allow_friend_clock_in", settings.allowFriendClockIn)
                        put("allow_proxy_clock_in", settings.allowFriendClockIn)
                        put("require_qr_code", settings.requireQrCode)
                        put("require_photo_verification", settings.requirePhotoVerification)
                        put("qr_expiry_minutes", settings.qrExpiryMinutes.coerceIn(1, 1440))
                        put("geofence_enabled", settings.geofenceEnabled)
                        put("geofence_radius_meters", settings.geofenceRadiusMeters.coerceAtLeast(10))
                        if (settings.latitude.isNotBlank()) put("latitude", settings.latitude.trim())
                        if (settings.longitude.isNotBlank()) put("longitude", settings.longitude.trim())
                        if (settings.notes.isNotBlank()) put("notes", settings.notes.trim())
                    }
                )
                if (resp.isSuccessful) {
                    val savedJson = parseJson(resp)
                    val savedObj = savedJson?.optJSONObject("settings")
                        ?: savedJson?.optJSONObject("config")
                        ?: savedJson?.optJSONObject("data")
                    _uiState.update {
                        it.copy(
                            isSavingAttendanceSettings = false,
                            staffAttendanceSettings = savedObj?.let { s -> parseStaffAttendanceSettings(s) } ?: settings,
                            toastMessage = "Staff attendance settings saved",
                        )
                    }
                    onSuccess()
                    loadStaffAttendance()
                } else {
                    _uiState.update {
                        it.copy(
                            isSavingAttendanceSettings = false,
                            toastMessage = extractServerMessage(resp, "Could not save staff attendance settings (${resp.code()})."),
                        )
                    }
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isSavingAttendanceSettings = false,
                        toastMessage = "Could not connect to save staff attendance settings.",
                    )
                }
            }
        }
    }

    private fun parseStaffDirectoryPayload(obj: JSONObject): List<StaffDirectoryItem> {
        val dataObj = obj.optJSONObject("data")
        val arr = obj.optJSONArray("colleagues")
            ?: obj.optJSONArray("staff")
            ?: obj.optJSONArray("users")
            ?: obj.optJSONArray("teachers")
            ?: obj.optJSONArray("members")
            ?: obj.optJSONArray("items")
            ?: obj.optJSONArray("data")
            ?: dataObj?.optJSONArray("colleagues")
            ?: dataObj?.optJSONArray("staff")
            ?: dataObj?.optJSONArray("users")
            ?: dataObj?.optJSONArray("data")
            ?: JSONArray()
        return (0 until arr.length()).mapNotNull { idx ->
            val stf = arr.optJSONObject(idx) ?: return@mapNotNull null
            val userObj = stf.optJSONObject("user") ?: stf.optJSONObject("staff")
            val name = listOf(
                stf.optCleanString("name"),
                stf.optCleanString("full_name"),
                listOf(stf.optCleanString("first_name"), stf.optCleanString("last_name"))
                    .filter { it.isNotBlank() }.joinToString(" "),
                userObj?.optCleanString("name").orEmpty(),
                userObj?.optCleanString("full_name").orEmpty(),
                listOf(userObj?.optCleanString("first_name").orEmpty(), userObj?.optCleanString("last_name").orEmpty())
                    .filter { it.isNotBlank() }.joinToString(" "),
            ).firstOrNull { it.isNotBlank() }.orEmpty()
            if (name.isBlank()) return@mapNotNull null
            val rowUserId = stf.optInt("user_id").takeIf { it > 0 }
                ?: userObj?.optInt("id")?.takeIf { it > 0 }
                ?: 0
            val resolvedId = if (rowUserId > 0) rowUserId else stf.optInt("id", idx + 1)
            StaffDirectoryItem(
                id = resolvedId,
                userId = rowUserId,
                name = name,
                staffId = stf.optCleanString("staff_id")
                    .ifBlank { stf.optCleanString("employee_id") }
                    .ifBlank { userObj?.optCleanString("staff_id").orEmpty() },
                role = stf.optCleanString("role")
                    .ifBlank { stf.optCleanString("designation") }
                    .ifBlank { stf.optCleanString("title") }
                    .ifBlank { userObj?.optCleanString("role").orEmpty() }
                    .ifBlank { "Staff" },
                department = stf.optCleanString("department").ifBlank { userObj?.optCleanString("department").orEmpty() },
                email = stf.optCleanString("email").ifBlank { userObj?.optCleanString("email").orEmpty() },
                phone = stf.optCleanString("phone").ifBlank { userObj?.optCleanString("phone").orEmpty() },
                status = stf.optCleanString("status", "active"),
            )
        }
    }

    fun clockInStaff(token: String, latitude: Double? = null, longitude: Double? = null) {
        val cleanToken = token.trim()
        if (cleanToken.isBlank()) {
            _uiState.update { it.copy(toastMessage = "Enter the school display QR code or your Staff ID card token.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isClockingInOut = true) }
            try {
                val resp = api.clockIn(
                    jsonBody {
                        put("token", cleanToken)
                        if (latitude != null && longitude != null) {
                            put("latitude", latitude)
                            put("longitude", longitude)
                            put("lat", latitude)
                            put("lng", longitude)
                        }
                    }
                )
                if (!resp.isSuccessful) {
                    _uiState.update {
                        it.copy(
                            isClockingInOut = false,
                            toastMessage = extractServerMessage(resp, "Invalid or unrecognised QR code. Use the display screen QR or your staff ID card."),
                        )
                    }
                    return@launch
                }
                val stamp = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                sessionStore.clockedInAt = stamp
                _uiState.update {
                    it.copy(
                        isClockingInOut = false,
                        clockedInAt = stamp,
                        toastMessage = "Clocked in at $stamp",
                    )
                }
                loadStaffAttendance()
                refreshQuietly()
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isClockingInOut = false,
                        toastMessage = "Could not clock in right now. Check your connection.",
                    )
                }
            }
        }
    }

    fun clockInForFriend(
        friend: StaffDirectoryItem,
        photoBase64: String,
        qrToken: String,
        latitude: Double? = null,
        longitude: Double? = null,
    ) {
        val cleanToken = qrToken.trim()
        if (cleanToken.isBlank()) {
            _uiState.update { it.copy(toastMessage = "Please scan the school display QR code first.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isClockingInOut = true) }
            try {
                val resp = api.proxyClockIn(
                    jsonBody {
                        put("token", cleanToken)
                        put("qr_token", cleanToken)
                        if (friend.id > 0) {
                            put("colleague_user_id", friend.id)
                            put("user_id", friend.id)
                            put("target_user_id", friend.id)
                        }
                        if (friend.staffId.isNotBlank()) put("staff_id", friend.staffId)
                        put("friend_name", friend.name)
                        if (photoBase64.isNotBlank()) {
                            put("photo_base64", photoBase64)
                            put("photo", photoBase64)
                            put("verification_photo", photoBase64)
                        }
                        if (latitude != null && longitude != null) {
                            put("latitude", latitude)
                            put("longitude", longitude)
                            put("lat", latitude)
                            put("lng", longitude)
                        }
                    }
                )
                if (!resp.isSuccessful) {
                    _uiState.update {
                        it.copy(
                            isClockingInOut = false,
                            toastMessage = extractServerMessage(
                                resp,
                                "Could not submit friend clock-in. Verify the school QR code and connection.",
                            ),
                        )
                    }
                    return@launch
                }
                val stamp = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                _uiState.update {
                    it.copy(
                        isClockingInOut = false,
                        toastMessage = "Clocked in ${friend.name} at $stamp with photo verification",
                    )
                }
                loadStaffAttendance()
                refreshQuietly()
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isClockingInOut = false,
                        toastMessage = "Could not clock in ${friend.name} right now. Check your connection.",
                    )
                }
            }
        }
    }

    fun createAdminStaff(name: String, email: String, role: String, department: String, phone: String) {
        val cleanName = name.trim()
        val cleanEmail = email.trim()
        if (cleanName.isBlank() || cleanEmail.isBlank()) {
            _uiState.update { it.copy(toastMessage = "Name and email are required.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val parts = cleanName.splitFullName()
                val resp = api.createAdminStaff(
                    jsonBody {
                        put("name", cleanName)
                        put("first_name", parts.first)
                        put("last_name", parts.second)
                        put("email", cleanEmail)
                        put("role", role.trim().ifBlank { "teacher" })
                        if (department.isNotBlank()) put("department", department.trim())
                        if (phone.isNotBlank()) put("phone", phone.trim())
                    }
                )
                if (!resp.isSuccessful) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            toastMessage = extractServerMessage(resp, "Could not add staff member."),
                        )
                    }
                    return@launch
                }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        toastMessage = "Staff member $cleanName added and synced",
                    )
                }
                refreshQuietly()
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        toastMessage = "Could not add staff member right now.",
                    )
                }
            }
        }
    }

    fun createAdminSubject(name: String, code: String) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) {
            _uiState.update { it.copy(toastMessage = "Subject name is required.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val resp = api.createAdminSubject(
                    jsonBody {
                        put("name", cleanName)
                        if (code.isNotBlank()) put("code", code.trim().uppercase())
                    }
                )
                if (!resp.isSuccessful) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            toastMessage = extractServerMessage(resp, "Could not create subject."),
                        )
                    }
                    return@launch
                }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        toastMessage = "Subject \"$cleanName\" added and synced",
                    )
                }
                refreshQuietly()
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        toastMessage = "Could not create subject right now.",
                    )
                }
            }
        }
    }

    fun createAdminClass(levelName: String, armName: String) {
        val cleanLevel = levelName.trim()
        if (cleanLevel.isBlank()) {
            _uiState.update { it.copy(toastMessage = "Class level name is required.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val resp = api.createAdminClass(
                    jsonBody {
                        put("name", cleanLevel)
                        put("level", cleanLevel)
                        if (armName.isNotBlank()) {
                            put("arm", armName.trim())
                            put("arm_name", armName.trim())
                        }
                    }
                )
                if (!resp.isSuccessful) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            toastMessage = extractServerMessage(resp, "Could not create class."),
                        )
                    }
                    return@launch
                }
                val label = if (armName.isNotBlank()) "$cleanLevel ${armName.trim()}" else cleanLevel
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        toastMessage = "Class \"$label\" created and synced",
                    )
                }
                refreshQuietly()
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        toastMessage = "Could not create class right now.",
                    )
                }
            }
        }
    }

    fun updateAdminStudent(
        id: Int,
        firstName: String,
        lastName: String,
        gender: String,
        status: String,
        guardian: String,
        phone: String,
    ) {
        val fn = firstName.trim()
        val ln = lastName.trim()
        if (fn.isBlank()) {
            _uiState.update { it.copy(toastMessage = "First name is required.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val resp = api.updateAdminStudent(
                    id,
                    jsonBody {
                        put("first_name", fn)
                        put("last_name", ln)
                        if (gender.isNotBlank()) put("gender", gender.lowercase())
                        if (status.isNotBlank()) put("status", status.lowercase())
                        if (guardian.isNotBlank()) put("guardian_name", guardian.trim())
                        if (phone.isNotBlank()) put("guardian_phone", phone.trim())
                    },
                )
                if (!resp.isSuccessful) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            toastMessage = extractServerMessage(resp, "Could not update student."),
                        )
                    }
                    return@launch
                }
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        students = state.students.map { s ->
                            if (s.id == id) s.copy(
                                first_name = fn,
                                last_name = ln,
                                gender = gender.ifBlank { s.gender },
                                status = status.ifBlank { s.status },
                                guardian = guardian.ifBlank { s.guardian },
                                phone = phone.ifBlank { s.phone },
                            ) else s
                        },
                        toastMessage = "Student updated and synced",
                    )
                }
                refreshQuietly()
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoading = false, toastMessage = "Could not update student right now.") }
            }
        }
    }

    fun updateAdminStaff(
        id: Int,
        name: String,
        role: String,
        department: String,
        phone: String,
        status: String,
    ) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) {
            _uiState.update { it.copy(toastMessage = "Staff name is required.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val parts = cleanName.splitFullName()
                val resp = api.updateAdminStaff(
                    id,
                    jsonBody {
                        put("name", cleanName)
                        put("first_name", parts.first)
                        put("last_name", parts.second)
                        if (role.isNotBlank()) put("role", role.trim())
                        if (department.isNotBlank()) put("department", department.trim())
                        if (phone.isNotBlank()) put("phone", phone.trim())
                        if (status.isNotBlank()) put("status", status.lowercase())
                    },
                )
                if (!resp.isSuccessful) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            toastMessage = extractServerMessage(resp, "Could not update staff member."),
                        )
                    }
                    return@launch
                }
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        staffDirectory = state.staffDirectory.map { st ->
                            if (st.id == id) st.copy(
                                name = cleanName,
                                role = role.ifBlank { st.role },
                                department = department.ifBlank { st.department },
                                phone = phone.ifBlank { st.phone },
                                status = status.ifBlank { st.status },
                            ) else st
                        },
                        toastMessage = "Staff member updated and synced",
                    )
                }
                refreshQuietly()
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoading = false, toastMessage = "Could not update staff member right now.") }
            }
        }
    }

    fun updateAdminClass(id: Long, name: String) {
        val clean = name.trim()
        if (clean.isBlank()) {
            _uiState.update { it.copy(toastMessage = "Class name is required.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val resp = api.updateAdminClass(
                    id,
                    jsonBody {
                        put("name", clean)
                    },
                )
                if (!resp.isSuccessful) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            toastMessage = extractServerMessage(resp, "Could not update class."),
                        )
                    }
                    return@launch
                }
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        classArmOptions = state.classArmOptions.map { c ->
                            if (c.id == id) c.copy(name = clean) else c
                        },
                        toastMessage = "Class updated and synced",
                    )
                }
                refreshQuietly()
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoading = false, toastMessage = "Could not update class right now.") }
            }
        }
    }

    fun updateAdminSubject(id: Int, name: String, code: String) {
        val clean = name.trim()
        if (clean.isBlank()) {
            _uiState.update { it.copy(toastMessage = "Subject name is required.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val resp = api.updateAdminSubject(
                    id,
                    jsonBody {
                        put("name", clean)
                        if (code.isNotBlank()) put("code", code.trim().uppercase())
                    },
                )
                if (!resp.isSuccessful) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            toastMessage = extractServerMessage(resp, "Could not update subject."),
                        )
                    }
                    return@launch
                }
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        subjects = state.subjects.map { sub ->
                            if (sub.id == id) sub.copy(name = clean, code = code.trim().uppercase()) else sub
                        },
                        toastMessage = "Subject updated and synced",
                    )
                }
                refreshQuietly()
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoading = false, toastMessage = "Could not update subject right now.") }
            }
        }
    }

    private data class MessagePostResult(
        val response: Response<ResponseBody>,
        val usedTarget: String,
        val serverMessage: String? = null,
    )

    private data class StaffRoomAttempt(
        val target: String,
        val recipientId: Int?,
    )

    private fun isRetryableRecipientOrTargetError(code: Int, errMsg: String): Boolean {
        if (code != 422) return false
        val low = errMsg.trim().lowercase()
        return low.isBlank() ||
            low.contains("target") ||
            low.contains("recipient") ||
            low.contains("to_user") ||
            low.contains("school communication") ||
            low.contains("select a valid") ||
            low.contains("selected") ||
            low.contains("audience")
    }

    private fun resolveTargetCandidates(recipient: MessageRecipientItem?, fallbackHint: String = ""): List<String> {
        val primary = recipient?.resolvedTarget()?.takeIf { it.isNotBlank() }
            ?: fallbackHint.trim().lowercase().takeIf { it.isNotBlank() }
            ?: "user"
        val ordered = linkedSetOf(primary)
        when (primary) {
            "staff_room", "staff_chat", "all_staff", "school_staff" -> {
                ordered.addAll(listOf("staff_room", "staff_chat", "all_staff", "school_staff", "staff", "teachers", "user", "specific"))
            }
            "staff", "teacher", "teachers" -> {
                ordered.addAll(listOf("staff", "teacher", "teachers", "staff_room", "user", "specific"))
            }
            "parent", "parents" -> {
                ordered.addAll(listOf("parent", "parents", "user", "specific"))
            }
            "super_admin" -> {
                ordered.addAll(listOf("super_admin", "support", "user", "specific"))
            }
            "school_admin" -> {
                ordered.addAll(listOf("school_admin", "admin", "staff", "user", "specific"))
            }
            else -> {
                ordered.addAll(listOf("user", "specific", "individual"))
            }
        }
        return ordered.toList()
    }

    private suspend fun createMessageWithTargets(
        targets: List<String>,
        buildBody: JSONObject.(String) -> Unit,
    ): MessagePostResult {
        val candidates = targets.distinct().ifEmpty { listOf("user") }
        var lastResp: Response<ResponseBody>? = null
        var lastTarget = candidates.first()
        var lastErrMsg: String? = null
        for (idx in candidates.indices) {
            val candidate = candidates[idx]
            lastTarget = candidate
            val resp = api.createMessage(
                jsonBody {
                    put("target", candidate)
                    buildBody(candidate)
                }
            )
            lastResp = resp
            if (resp.isSuccessful) {
                return MessagePostResult(resp, candidate, null)
            }
            val errMsg = extractServerMessage(resp, "")
            lastErrMsg = errMsg.takeIf { it.isNotBlank() }
            if (!isRetryableRecipientOrTargetError(resp.code(), errMsg) || idx == candidates.lastIndex) {
                return MessagePostResult(resp, candidate, lastErrMsg)
            }
        }
        return MessagePostResult(lastResp!!, lastTarget, lastErrMsg)
    }

    private suspend fun createMessageAttachmentWithTargets(
        targets: List<String>,
        recipientId: Int?,
        channel: String?,
        subject: String,
        textBody: String,
        bytes: ByteArray,
        fileName: String,
        mime: String,
    ): MessagePostResult {
        val candidates = targets.distinct().ifEmpty { listOf("user") }
        var lastResp: Response<ResponseBody>? = null
        var lastTarget = candidates.first()
        var lastErrMsg: String? = null
        for (idx in candidates.indices) {
            val candidate = candidates[idx]
            lastTarget = candidate
            val recPart = recipientId?.takeIf { it > 0 }?.toString()?.toRequestBody("text/plain".toMediaType())
            val targetPart = candidate.toRequestBody("text/plain".toMediaType())
            val channelPart = channel?.takeIf { it.isNotBlank() }?.toRequestBody("text/plain".toMediaType())
            val subjPart = subject.toRequestBody("text/plain".toMediaType())
            val bodyPart = textBody.toRequestBody("text/plain".toMediaType())
            val msgPart = textBody.toRequestBody("text/plain".toMediaType())
            val filePart = MultipartBody.Part.createFormData(
                "attachment",
                fileName,
                bytes.toRequestBody(mime.toMediaTypeOrNull()),
            )
            val resp = api.createMessageAttachment(
                recipientId = recPart,
                toUserId = recPart,
                target = targetPart,
                channel = channelPart,
                subject = subjPart,
                body = bodyPart,
                message = msgPart,
                attachment = filePart,
            )
            lastResp = resp
            if (resp.isSuccessful) {
                return MessagePostResult(resp, candidate, null)
            }
            val errMsg = extractServerMessage(resp, "")
            lastErrMsg = errMsg.takeIf { it.isNotBlank() }
            if (!isRetryableRecipientOrTargetError(resp.code(), errMsg) || idx == candidates.lastIndex) {
                return MessagePostResult(resp, candidate, lastErrMsg)
            }
        }
        return MessagePostResult(lastResp!!, lastTarget, lastErrMsg)
    }

    private suspend fun readAttachmentPayload(fileUri: Uri): Triple<ByteArray, String, String>? {
        val resolver = getApplication<Application>().contentResolver
        val mime = resolver.getType(fileUri) ?: "application/octet-stream"
        var fileName = "attachment"
        resolver.query(fileUri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) fileName = cursor.getString(idx)?.takeIf { it.isNotBlank() } ?: fileName
            }
        }
        val bytes = resolver.openInputStream(fileUri)?.use { it.readBytes() } ?: return null
        return Triple(bytes, fileName, mime)
    }

    private suspend fun resolveStaffRoomAttempts(): List<StaffRoomAttempt> {
        val myId = _uiState.value.user?.id ?: 0
        var recipients = _uiState.value.messageRecipients
        if (recipients.isEmpty()) {
            recipients = runCatching { parseMessageRecipients(parseJson(api.messageRecipients())) }
                .getOrDefault(emptyList())
            if (recipients.isNotEmpty()) {
                _uiState.update { it.copy(messageRecipients = recipients) }
            }
        }

        val attempts = linkedSetOf<StaffRoomAttempt>()

        // 1. Any explicit Staff Chat / All Staff group recipient advertised by /messages/recipients
        recipients.filter { it.isStaffGroupChannel() }.forEach { grp ->
            val tgt = grp.resolvedTarget()
            grp.id.takeIf { it > 0 && it != myId }?.let { gid ->
                attempts.add(StaffRoomAttempt(tgt, gid))
            }
            attempts.add(StaffRoomAttempt(tgt, null))
        }

        // 2. Group room targets (no single colleague recipient_id; avoids invalid ID errors)
        listOf("staff_room", "staff_chat", "all_staff", "school_staff", "staff", "teachers", "all_teachers", "colleagues")
            .forEach { attempts.add(StaffRoomAttempt(it, null)) }

        // 3. Verified staff colleagues (NEVER super_admin, parent, student, agent, or self)
        val staffRecCandidates = recipients.filter { r ->
            r.id > 0 && r.id != myId && !r.isStaffGroupChannel() && r.isStaffColleagueRecipient()
        }
        val colleaguePairs = mutableListOf<Pair<Int, String>>()
        staffRecCandidates.take(2).forEach { col ->
            colleaguePairs.add(col.id to col.resolvedTarget())
        }

        // Include verified user_id from staffDirectory / colleagues endpoint if needed
        var dir = _uiState.value.staffDirectory
        if (dir.isEmpty()) {
            val colJson = runCatching { parseJson(api.staffAttendanceColleagues()) }.getOrNull()
            if (colJson != null) {
                dir = parseStaffDirectoryPayload(colJson)
                if (dir.isNotEmpty()) {
                    _uiState.update { it.copy(staffDirectory = dir) }
                }
            }
        }
        dir.mapNotNull { st ->
            val uid = if (st.userId > 0) st.userId else st.id
            uid.takeIf { it > 0 && it != myId }?.let { validId ->
                val hintTarget = if (st.role.contains("admin", true)) "school_admin" else "staff"
                validId to hintTarget
            }
        }.filter { (uid, _) -> colleaguePairs.none { it.first == uid } }
            .take(1)
            .forEach { colleaguePairs.add(it) }

        colleaguePairs.forEach { (colId, colTarget) ->
            val perColTargets = linkedSetOf(
                colTarget,
                "staff_room",
                "staff_chat",
                "all_staff",
                "staff",
                "teacher",
                "school_admin",
                "user",
                "specific",
                "individual",
            )
            perColTargets.forEach { tgt ->
                attempts.add(StaffRoomAttempt(tgt, colId))
            }
        }

        return attempts.toList()
    }

    private suspend fun sendStaffRoomMessageWithAttempts(
        fullBody: String,
    ): MessagePostResult {
        val attempts = resolveStaffRoomAttempts()
        var lastResp: Response<ResponseBody>? = null
        var lastTarget = attempts.firstOrNull()?.target ?: "staff_room"
        var lastErrMsg: String? = null
        for (idx in attempts.indices) {
            val attempt = attempts[idx]
            lastTarget = attempt.target
            val resp = api.createMessage(
                jsonBody {
                    put("target", attempt.target)
                    attempt.recipientId?.takeIf { it > 0 }?.let { rid ->
                        put("recipient_id", rid)
                        put("to_user_id", rid)
                    }
                    put("subject", "Staff Room")
                    put("body", fullBody)
                    put("message", fullBody)
                    put("channel", "staff_room")
                    put("category", "staff_room")
                    put("audience", "staff")
                }
            )
            lastResp = resp
            if (resp.isSuccessful) {
                return MessagePostResult(resp, attempt.target, null)
            }
            val errMsg = extractServerMessage(resp, "")
            lastErrMsg = errMsg.takeIf { it.isNotBlank() }
            if (!isRetryableRecipientOrTargetError(resp.code(), errMsg) || idx == attempts.lastIndex) {
                return MessagePostResult(resp, attempt.target, lastErrMsg)
            }
        }
        return MessagePostResult(lastResp!!, lastTarget, lastErrMsg)
    }

    private suspend fun sendStaffRoomAttachmentWithAttempts(
        fullBody: String,
        bytes: ByteArray,
        fileName: String,
        mime: String,
    ): MessagePostResult {
        val attempts = resolveStaffRoomAttempts()
        var lastResp: Response<ResponseBody>? = null
        var lastTarget = attempts.firstOrNull()?.target ?: "staff_room"
        var lastErrMsg: String? = null
        for (idx in attempts.indices) {
            val attempt = attempts[idx]
            lastTarget = attempt.target
            val recPart = attempt.recipientId?.takeIf { it > 0 }?.toString()?.toRequestBody("text/plain".toMediaType())
            val targetPart = attempt.target.toRequestBody("text/plain".toMediaType())
            val channelPart = "staff_room".toRequestBody("text/plain".toMediaType())
            val subjPart = "Staff Room".toRequestBody("text/plain".toMediaType())
            val bodyPart = fullBody.toRequestBody("text/plain".toMediaType())
            val msgPart = fullBody.toRequestBody("text/plain".toMediaType())
            val filePart = MultipartBody.Part.createFormData(
                "attachment",
                fileName,
                bytes.toRequestBody(mime.toMediaTypeOrNull()),
            )
            val resp = api.createMessageAttachment(
                recipientId = recPart,
                toUserId = recPart,
                target = targetPart,
                channel = channelPart,
                subject = subjPart,
                body = bodyPart,
                message = msgPart,
                attachment = filePart,
            )
            lastResp = resp
            if (resp.isSuccessful) {
                return MessagePostResult(resp, attempt.target, null)
            }
            val errMsg = extractServerMessage(resp, "")
            lastErrMsg = errMsg.takeIf { it.isNotBlank() }
            if (!isRetryableRecipientOrTargetError(resp.code(), errMsg) || idx == attempts.lastIndex) {
                return MessagePostResult(resp, attempt.target, lastErrMsg)
            }
        }
        return MessagePostResult(lastResp!!, lastTarget, lastErrMsg)
    }

    fun refreshStaffChatRoom() {
        viewModelScope.launch {
            val user = _uiState.value.user ?: return@launch
            val readKey = "${user.portalRole()}_${user.id}"
            val readIds = sessionStore.getReadMessageIds(readKey)
            val msgJson = runCatching { parseJson(api.messages()) }.getOrNull()
            if (msgJson != null) {
                val parsed = parseMessagesList(msgJson, user.id, user.name).map { msg ->
                    if (msg.id in readIds) msg.copy(isRead = true) else msg
                }
                _uiState.update { st ->
                    st.copy(messages = mergeMessageLists(parsed, st.messages))
                }
            }
            if (_uiState.value.messageRecipients.isEmpty()) {
                runCatching { parseMessageRecipients(parseJson(api.messageRecipients())) }
                    .getOrNull()
                    ?.takeIf { it.isNotEmpty() }
                    ?.let { list -> _uiState.update { it.copy(messageRecipients = list) } }
            }
            // Hydrate replies on Staff Room threads so messages & attachments from all colleagues appear live
            val roomThreads = _uiState.value.messages.filter { it.isStaffRoomThread() && it.id > 0 }.take(8)
            roomThreads.forEach { thread ->
                markMessageRead(thread)
            }
        }
    }

    fun sendStaffChatMessage(threadId: Int?, body: String, quotePrefix: String?, onSuccess: () -> Unit = {}) {
        val cleanBody = body.trim()
        if (cleanBody.isBlank() || _uiState.value.isReplyingMessage) return
        val fullBody = if (!quotePrefix.isNullOrBlank()) "$quotePrefix\n$cleanBody" else cleanBody
        val existingThread = threadId?.let { id -> _uiState.value.messages.find { it.id == id } }
            ?: _uiState.value.messages.firstOrNull { it.isStaffRoomThread() }
        val existingRoomId = existingThread?.id
        viewModelScope.launch {
            _uiState.update { it.copy(isReplyingMessage = true) }
            try {
                // 1. Prefer appending to an existing Staff Room thread if the server accepts /reply
                if (existingRoomId != null) {
                    val replyResp = runCatching {
                        api.replyMessage(existingRoomId, jsonBody {
                            put("body", fullBody)
                            put("message", fullBody)
                            existingThread.target.takeIf { it.isNotBlank() }?.let { put("target", it) }
                            put("channel", "staff_room")
                        })
                    }.getOrNull()
                    if (replyResp != null && replyResp.isSuccessful) {
                        val u = _uiState.value.user
                        val replyJson = parseJson(replyResp)?.let { it.optJSONObject("reply") ?: it.optJSONObject("data") ?: it }
                        val newReplyId = replyJson?.optInt("id")?.takeIf { it > 0 }
                            ?: (System.currentTimeMillis() and 0x7FFFFFFF).toInt()
                        val newReply = MessageReplyItem(
                            id = newReplyId,
                            senderName = u?.name?.ifBlank { "You" } ?: "You",
                            senderRole = u?.role.orEmpty(),
                            body = fullBody,
                            date = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date()),
                            isMine = true,
                        )
                        _uiState.update { state ->
                            state.copy(
                                isReplyingMessage = false,
                                messages = state.messages.map { m ->
                                    if (m.id == existingRoomId) m.copy(replies = m.replies + newReply, isRead = true) else m
                                },
                            )
                        }
                        onSuccess()
                        refreshStaffChatRoom()
                        return@launch
                    }
                }

                // 2. Create a Staff Room message directly using validated group/colleague target attempts
                val result = sendStaffRoomMessageWithAttempts(fullBody)
                if (!result.response.isSuccessful) {
                    _uiState.update {
                        it.copy(
                            isReplyingMessage = false,
                            toastMessage = result.serverMessage ?: "Could not send message to Staff Room.",
                        )
                    }
                    return@launch
                }
                val data = parseJson(result.response)?.let { it.optJSONObject("message") ?: it.optJSONObject("data") ?: it }
                val newId = data?.optInt("id")?.takeIf { it > 0 } ?: (System.currentTimeMillis() and 0x7FFFFFFF).toInt()
                val me = _uiState.value.user
                val newMsg = MessageItem(
                    id = newId,
                    subject = "Staff Room",
                    body = fullBody,
                    senderId = me?.id ?: 0,
                    senderName = me?.name?.ifBlank { "You" } ?: "You",
                    senderRole = me?.role.orEmpty(),
                    date = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date()),
                    isRead = true,
                    isMine = true,
                    status = "Open",
                    context = "Staff Room",
                    channel = "staff_room",
                    target = result.usedTarget,
                    category = "staff_room",
                )
                _uiState.update { state ->
                    state.copy(
                        isReplyingMessage = false,
                        messages = listOf(newMsg) + state.messages,
                    )
                }
                onSuccess()
                refreshStaffChatRoom()
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isReplyingMessage = false,
                        toastMessage = "Could not send message. Check your connection.",
                    )
                }
            }
        }
    }

    fun sendStaffChatAttachment(
        threadId: Int?,
        body: String,
        quotePrefix: String?,
        fileUri: Uri,
        onSuccess: () -> Unit = {},
    ) {
        if (_uiState.value.isReplyingMessage) return
        val cleanBody = body.trim()
        val existingRoomId = threadId ?: _uiState.value.messages.firstOrNull { it.isStaffRoomThread() }?.id
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isReplyingMessage = true) }
            try {
                val payload = readAttachmentPayload(fileUri) ?: run {
                    _uiState.update {
                        it.copy(isReplyingMessage = false, toastMessage = "Unable to read selected file")
                    }
                    return@launch
                }
                val (bytes, fileName, mime) = payload
                if (bytes.size > 10 * 1024 * 1024) {
                    _uiState.update {
                        it.copy(isReplyingMessage = false, toastMessage = "Attachment must be under 10 MB")
                    }
                    return@launch
                }
                val textBody = cleanBody.ifBlank { "Shared file: $fileName" }
                val fullBody = if (!quotePrefix.isNullOrBlank()) "$quotePrefix\n$textBody" else textBody
                val filePart = MultipartBody.Part.createFormData(
                    "attachment",
                    fileName,
                    bytes.toRequestBody(mime.toMediaTypeOrNull()),
                )
                val bodyPart = fullBody.toRequestBody("text/plain".toMediaType())
                val msgPart = fullBody.toRequestBody("text/plain".toMediaType())

                if (existingRoomId != null) {
                    val replyResp = runCatching {
                        api.replyMessageAttachment(existingRoomId, bodyPart, msgPart, filePart)
                    }.getOrNull()
                    if (replyResp != null && replyResp.isSuccessful) {
                        val u = _uiState.value.user
                        val parsed = parseJson(replyResp)?.let { it.optJSONObject("reply") ?: it.optJSONObject("data") ?: it }
                        val (srvUrl, srvName, srvType) = parsed?.let { extractAttachmentMeta(it) } ?: Triple("", "", "")
                        val newReply = MessageReplyItem(
                            id = parsed?.optInt("id")?.takeIf { it > 0 } ?: (System.currentTimeMillis() and 0x7FFFFFFF).toInt(),
                            senderName = u?.name?.ifBlank { "You" } ?: "You",
                            senderRole = u?.role.orEmpty(),
                            body = fullBody,
                            date = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date()),
                            isMine = true,
                            attachmentUrl = srvUrl.ifBlank { fileUri.toString() },
                            attachmentName = srvName.ifBlank { fileName },
                            attachmentType = srvType.ifBlank { mime },
                        )
                        _uiState.update { state ->
                            state.copy(
                                isReplyingMessage = false,
                                messages = state.messages.map { m ->
                                    if (m.id == existingRoomId) m.copy(replies = m.replies + newReply, isRead = true) else m
                                },
                            )
                        }
                        onSuccess()
                        refreshStaffChatRoom()
                        return@launch
                    }
                }

                val result = sendStaffRoomAttachmentWithAttempts(
                    fullBody = fullBody,
                    bytes = bytes,
                    fileName = fileName,
                    mime = mime,
                )
                if (!result.response.isSuccessful) {
                    _uiState.update {
                        it.copy(
                            isReplyingMessage = false,
                            toastMessage = result.serverMessage ?: "Could not upload attachment to Staff Room.",
                        )
                    }
                    return@launch
                }
                val parsed = parseJson(result.response)?.let { it.optJSONObject("message") ?: it.optJSONObject("data") ?: it }
                val (srvUrl, srvName, srvType) = parsed?.let { extractAttachmentMeta(it) } ?: Triple("", "", "")
                val me = _uiState.value.user
                val newMsg = MessageItem(
                    id = parsed?.optInt("id")?.takeIf { it > 0 } ?: (System.currentTimeMillis() and 0x7FFFFFFF).toInt(),
                    subject = "Staff Room",
                    body = fullBody,
                    senderId = me?.id ?: 0,
                    senderName = me?.name?.ifBlank { "You" } ?: "You",
                    senderRole = me?.role.orEmpty(),
                    date = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date()),
                    isRead = true,
                    isMine = true,
                    status = "Open",
                    context = "Staff Room",
                    attachmentUrl = srvUrl.ifBlank { fileUri.toString() },
                    attachmentName = srvName.ifBlank { fileName },
                    attachmentType = srvType.ifBlank { mime },
                    channel = "staff_room",
                    target = result.usedTarget,
                    category = "staff_room",
                )
                _uiState.update { state ->
                    state.copy(
                        isReplyingMessage = false,
                        messages = listOf(newMsg) + state.messages,
                    )
                }
                onSuccess()
                refreshStaffChatRoom()
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isReplyingMessage = false,
                        toastMessage = "Failed to send attachment. Check your connection.",
                    )
                }
            }
        }
    }

    fun clockOutStaff(latitude: Double? = null, longitude: Double? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isClockingInOut = true) }
            try {
                val resp = if (latitude != null && longitude != null) {
                    api.clockOutWithLocation(
                        jsonBody {
                            put("latitude", latitude)
                            put("longitude", longitude)
                            put("lat", latitude)
                            put("lng", longitude)
                        }
                    )
                } else {
                    api.clockOut()
                }
                if (!resp.isSuccessful) {
                    _uiState.update {
                        it.copy(
                            isClockingInOut = false,
                            toastMessage = extractServerMessage(resp, "Could not clock out right now."),
                        )
                    }
                    return@launch
                }
                sessionStore.clockedInAt = null
                _uiState.update {
                    it.copy(
                        isClockingInOut = false,
                        clockedInAt = null,
                        toastMessage = "Clocked out successfully",
                    )
                }
                loadStaffAttendance()
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isClockingInOut = false,
                        toastMessage = "Could not clock out right now. Check your connection.",
                    )
                }
            }
        }
    }

    fun toggleClockIn() {
        val current = _uiState.value.clockedInAt
        if (current != null) {
            clockOutStaff()
        } else {
            val fallbackToken = _uiState.value.user?.qr_code?.takeIf { it.isNotBlank() }
                ?: _uiState.value.user?.staff_id?.takeIf { it.isNotBlank() }
            if (fallbackToken != null) {
                clockInStaff(fallbackToken)
            } else {
                _uiState.update {
                    it.copy(toastMessage = "Open Staff Attendance to enter the school QR or Staff ID code.")
                }
            }
        }
    }

    fun setAttendanceMark(studentId: Int, status: String) {
        setAttendanceSessionMark(studentId, _uiState.value.attendanceSession, status)
    }

    fun setAttendanceSessionMark(studentId: Int, session: String, status: String) {
        val normalized = normalizeAttendanceStatus(status)
        val isAfternoon = session.equals("afternoon", ignoreCase = true)
        _uiState.update { state ->
            state.copy(
                attendanceRows = state.attendanceRows.map { row ->
                    if (row.id == studentId) {
                        val nextMorning = if (isAfternoon) row.morningStatus else normalized
                        val nextAfternoon = if (isAfternoon) normalized else row.afternoonStatus
                        row.copy(
                            status = if (state.attendanceSession.equals("afternoon", true)) nextAfternoon else nextMorning,
                            morningStatus = nextMorning,
                            afternoonStatus = nextAfternoon,
                        )
                    } else row
                }
            )
        }
    }

    fun markAllAttendance(status: String) {
        val allowed = normalizeAttendanceStatus(status)
        _uiState.update { state ->
            state.copy(
                attendanceRows = state.attendanceRows.map {
                    it.copy(status = allowed, morningStatus = allowed, afternoonStatus = allowed)
                }
            )
        }
    }

    fun markAllAttendanceSession(session: String, status: String) {
        val allowed = normalizeAttendanceStatus(status)
        val isAfternoon = session.equals("afternoon", ignoreCase = true)
        _uiState.update { state ->
            state.copy(
                attendanceRows = state.attendanceRows.map { row ->
                    val nextMorning = if (isAfternoon) row.morningStatus else allowed
                    val nextAfternoon = if (isAfternoon) allowed else row.afternoonStatus
                    row.copy(
                        status = if (state.attendanceSession.equals("afternoon", true)) nextAfternoon else nextMorning,
                        morningStatus = nextMorning,
                        afternoonStatus = nextAfternoon,
                    )
                }
            )
        }
    }

    fun selectAttendanceSession(session: String) {
        val normalized = if (session.equals("afternoon", ignoreCase = true)) "afternoon" else "morning"
        _uiState.update { it.copy(attendanceSession = normalized) }
    }

    fun loadAttendanceForDate(date: String) {
        val armId = _uiState.value.activeClassArmId
        if (armId == null) {
            _uiState.update { it.copy(toastMessage = "No class assigned yet") }
            return
        }
        loadAttendanceForClassAndDate(armId, date, _uiState.value.attendanceSession)
    }

    fun loadAttendanceForClassAndDate(classArmId: Long, date: String, session: String = _uiState.value.attendanceSession) {
        val clean = date.trim().ifBlank {
            _uiState.value.attendanceDate.ifBlank { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
        }
        val normalizedSession = if (session.equals("afternoon", ignoreCase = true)) "afternoon" else "morning"
        if (!Regex("""\d{4}-\d{2}-\d{2}""").matches(clean)) {
            _uiState.update { it.copy(toastMessage = "Use date format YYYY-MM-DD") }
            return
        }
        viewModelScope.launch {
            try {
                val morningResp = api.classAttendance(classArmId, date = clean, session = "morning")
                val afternoonResp = runCatching { api.classAttendance(classArmId, date = clean, session = "afternoon") }.getOrNull()
                val mJson = parseJson(morningResp)
                val aJson = afternoonResp?.let { parseJson(it) }
                val json = mJson ?: aJson
                val selectedArmName = _uiState.value.classArmOptions.find { it.id == classArmId }?.name.orEmpty()
                val armName = json?.optJSONObject("class")?.optCleanString("name").orEmpty().ifBlank { selectedArmName }

                val mMap = mutableMapOf<Int, String>()
                val aMap = mutableMapOf<Int, String>()
                val mArr = mJson?.optJSONArray("students") ?: JSONArray()
                for (i in 0 until mArr.length()) {
                    val r = mArr.optJSONObject(i) ?: continue
                    mMap[r.optInt("id")] = normalizeAttendanceStatus(r.optCleanString("status", "present"))
                }
                val aArr = aJson?.optJSONArray("students") ?: JSONArray()
                for (i in 0 until aArr.length()) {
                    val r = aArr.optJSONObject(i) ?: continue
                    aMap[r.optInt("id")] = normalizeAttendanceStatus(r.optCleanString("status", "present"))
                }

                val arr = json?.optJSONArray("students") ?: JSONArray()
                var rows = (0 until arr.length()).mapNotNull { idx ->
                    val r = arr.optJSONObject(idx) ?: return@mapNotNull null
                    val id = r.optInt("id")
                    val (fn, ln) = r.optCleanString("name", "Student").splitFullName()
                    val mStatus = mMap[id] ?: normalizeAttendanceStatus(r.optCleanString("status", "present"))
                    val aStatus = aMap[id] ?: mStatus
                    AttendanceStudentRow(
                        id = id,
                        admission_no = r.optCleanString("admission_number"),
                        first_name = fn,
                        last_name = ln,
                        class_name = armName,
                        status = if (normalizedSession == "afternoon") aStatus else mStatus,
                        morningStatus = mStatus,
                        afternoonStatus = aStatus,
                    )
                }
                if (rows.isEmpty()) {
                    val csFallback = runCatching { parseJson(api.classStudents(classArmId)) }.getOrNull()
                    val stArr = csFallback?.optJSONArray("students") ?: JSONArray()
                    val fallbackArmName = csFallback?.optJSONObject("class")?.optCleanString("name").orEmpty().ifBlank { armName }
                    rows = if (stArr.length() > 0) {
                        (0 until stArr.length()).mapNotNull { idx ->
                            val s = stArr.optJSONObject(idx) ?: return@mapNotNull null
                            val (fn, ln) = s.optCleanString("name", "Student").splitFullName()
                            AttendanceStudentRow(
                                id = s.optInt("id"),
                                admission_no = s.optCleanString("admission_number"),
                                first_name = fn,
                                last_name = ln,
                                class_name = fallbackArmName,
                                status = "present",
                                morningStatus = "present",
                                afternoonStatus = "present",
                            )
                        }
                    } else {
                        _uiState.value.students
                            .filter { selectedArmName.isBlank() || it.class_name.equals(selectedArmName, ignoreCase = true) }
                            .map {
                                AttendanceStudentRow(
                                    id = it.id,
                                    admission_no = it.admission_no,
                                    first_name = it.first_name,
                                    last_name = it.last_name,
                                    class_name = it.class_name,
                                    status = "present",
                                    morningStatus = "present",
                                    afternoonStatus = "present",
                                )
                            }
                    }
                }
                if (!morningResp.isSuccessful && rows.isEmpty()) {
                    _uiState.update { it.copy(toastMessage = extractServerMessage(morningResp, "Could not load attendance for $clean")) }
                    return@launch
                }
                val resolvedDate = json?.optCleanString("date").orEmpty().ifBlank { clean }
                _uiState.update {
                    it.copy(
                        activeClassArmId = classArmId,
                        attendanceDate = resolvedDate,
                        attendanceSession = normalizedSession,
                        attendanceVersion = json?.optCleanString("version"),
                        attendanceRows = rows,
                        toastMessage = if (rows.isNotEmpty()) {
                            "Loaded ${armName.ifBlank { "class" }} (${rows.size} students · Morning & Afternoon)"
                        } else {
                            "No students assigned to ${armName.ifBlank { "this class" }}"
                        },
                    )
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(toastMessage = "Could not load attendance for $clean") }
            }
        }
    }

    fun saveAttendance() {
        val snapshot = _uiState.value
        val armId = snapshot.activeClassArmId
        if (armId == null) {
            _uiState.update { it.copy(toastMessage = "No active class arm to save") }
            return
        }
        if (snapshot.isSavingAttendance) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingAttendance = true) }
            try {
                val dateToSave = snapshot.attendanceDate.ifBlank {
                    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                }
                fun buildRecords(isAfternoon: Boolean): JSONArray = JSONArray().apply {
                    snapshot.attendanceRows.forEach { row ->
                        put(JSONObject().apply {
                            put("student_id", row.id)
                            put("status", if (isAfternoon) row.afternoonStatus else row.morningStatus)
                        })
                    }
                }

                val mResp = api.saveClassAttendance(
                    armId,
                    jsonBody {
                        put("date", dateToSave)
                        put("session", "morning")
                        put("version", snapshot.attendanceVersion.orEmpty())
                        put("request_id", UUID.randomUUID().toString())
                        put("records", buildRecords(false))
                    }
                )
                if (!mResp.isSuccessful) {
                    _uiState.update {
                        it.copy(
                            isSavingAttendance = false,
                            toastMessage = extractServerMessage(mResp, "Failed to save morning attendance"),
                        )
                    }
                    return@launch
                }
                val mJson = parseJson(mResp)
                val nextVersion = mJson?.optString("version")?.takeIf { it.isNotBlank() } ?: snapshot.attendanceVersion.orEmpty()

                val aResp = api.saveClassAttendance(
                    armId,
                    jsonBody {
                        put("date", dateToSave)
                        put("session", "afternoon")
                        put("version", nextVersion)
                        put("request_id", UUID.randomUUID().toString())
                        put("records", buildRecords(true))
                    }
                )
                if (!aResp.isSuccessful) {
                    _uiState.update {
                        it.copy(
                            isSavingAttendance = false,
                            attendanceVersion = nextVersion,
                            toastMessage = extractServerMessage(aResp, "Morning saved, but afternoon failed"),
                        )
                    }
                    return@launch
                }
                val aJson = parseJson(aResp)
                val finalVersion = aJson?.optString("version")?.takeIf { it.isNotBlank() } ?: nextVersion
                val count = snapshot.attendanceRows.size
                _uiState.update {
                    it.copy(
                        isSavingAttendance = false,
                        attendanceVersion = finalVersion,
                        toastMessage = "Saved Morning & Afternoon attendance for $count students",
                    )
                }
                notifyLocal(
                    channelId = NotificationHelper.CHANNEL_ATTENDANCE,
                    title = "Attendance saved",
                    body = "Morning & Afternoon roll call recorded for $count students on $dateToSave.",
                    targetTab = "attend",
                )
            } catch (_: Exception) {
                val dateToSave = snapshot.attendanceDate.ifBlank {
                    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                }
                val armLabel = snapshot.classArmOptions.find { it.id == armId }?.name ?: "Class"
                val draftPayload = JSONObject().apply {
                    put("class_arm_id", armId)
                    put("date", dateToSave)
                    put("version", snapshot.attendanceVersion.orEmpty())
                    put("morning_records", JSONArray().apply {
                        snapshot.attendanceRows.forEach { row ->
                            put(JSONObject().apply {
                                put("student_id", row.id)
                                put("status", row.morningStatus)
                            })
                        }
                    })
                    put("afternoon_records", JSONArray().apply {
                        snapshot.attendanceRows.forEach { row ->
                            put(JSONObject().apply {
                                put("student_id", row.id)
                                put("status", row.afternoonStatus)
                            })
                        }
                    })
                }
                enqueueOfflineDraft(
                    type = "attendance",
                    label = "$armLabel • $dateToSave (${snapshot.attendanceRows.size} students)",
                    payloadJson = draftPayload.toString(),
                )
                _uiState.update {
                    it.copy(
                        isSavingAttendance = false,
                        toastMessage = "Saved offline · queued to sync",
                    )
                }
            }
        }
    }

    fun replyToMessage(messageId: Int, replyBody: String, onSuccess: () -> Unit = {}) {
        val clean = replyBody.trim()
        if (clean.isBlank() || _uiState.value.isReplyingMessage) return
        viewModelScope.launch {
            _uiState.update { it.copy(isReplyingMessage = true) }
            try {
                var resp = api.replyMessage(messageId, jsonBody {
                    put("body", clean)
                    put("message", clean)
                })
                var fallbackError: String? = null
                if (!resp.isSuccessful && (resp.code() == 403 || resp.code() == 404 || resp.code() == 405)) {
                    val parentMsg = _uiState.value.messages.find { it.id == messageId }
                    val myId = _uiState.value.user?.id ?: 0
                    val targetRecipientId = parentMsg?.senderId?.takeIf { it > 0 && it != myId }
                        ?: parentMsg?.recipientId?.takeIf { it > 0 && it != myId }
                    if (parentMsg != null && targetRecipientId != null) {
                        val recObj = _uiState.value.messageRecipients.find { it.id == targetRecipientId }
                        val targetHint = parentMsg.target.ifBlank {
                            if (parentMsg.isSupportThread() && _uiState.value.user?.portalRole() != "super_admin") "super_admin" else ""
                        }
                        val fallback = runCatching {
                            createMessageWithTargets(resolveTargetCandidates(recObj, targetHint)) {
                                put("recipient_id", targetRecipientId)
                                put("to_user_id", targetRecipientId)
                                put("subject", if (parentMsg.subject.startsWith("Re:", true)) parentMsg.subject else "Re: ${parentMsg.subject}")
                                put("body", clean)
                                put("message", clean)
                                put("parent_id", messageId)
                                put("thread_id", messageId)
                                if (parentMsg.isSupportTicket) put("is_support_ticket", true)
                            }
                        }.getOrNull()
                        if (fallback != null && fallback.response.isSuccessful) {
                            resp = fallback.response
                        } else if (fallback != null) {
                            fallbackError = fallback.serverMessage
                        }
                    }
                }
                if (!resp.isSuccessful) {
                    val fallbackMsg = if (resp.code() == 404 || resp.code() == 405) {
                        "Direct thread reply is not yet enabled on the server."
                    } else {
                        "Could not send reply."
                    }
                    _uiState.update {
                        it.copy(
                            isReplyingMessage = false,
                            toastMessage = fallbackError ?: extractServerMessage(resp, fallbackMsg),
                        )
                    }
                    return@launch
                }
                val u = _uiState.value.user
                val newReply = MessageReplyItem(
                    id = (System.currentTimeMillis() and 0x7FFFFFFF).toInt(),
                    senderName = u?.name ?: "You",
                    senderRole = u?.role.orEmpty(),
                    body = clean,
                    date = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date()),
                    isMine = true,
                )
                _uiState.update { state ->
                    state.copy(
                        isReplyingMessage = false,
                        messages = state.messages.map { m ->
                            if (m.id == messageId) {
                                m.copy(replies = m.replies + newReply, isRead = true)
                            } else m
                        },
                        toastMessage = "Reply sent",
                    )
                }
                onSuccess()
                _uiState.value.messages.find { it.id == messageId }?.let { markMessageRead(it) }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isReplyingMessage = false,
                        toastMessage = "Could not send reply. Check your connection.",
                    )
                }
            }
        }
    }

    fun sendMessageReplyAttachment(
        messageId: Int,
        replyBody: String,
        fileUri: Uri,
        onSuccess: () -> Unit = {},
    ) {
        if (_uiState.value.isReplyingMessage) return
        val clean = replyBody.trim()
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isReplyingMessage = true) }
            try {
                val payload = readAttachmentPayload(fileUri) ?: run {
                    _uiState.update {
                        it.copy(isReplyingMessage = false, toastMessage = "Unable to read selected file")
                    }
                    return@launch
                }
                val (bytes, fileName, mime) = payload
                if (bytes.size > 10 * 1024 * 1024) {
                    _uiState.update {
                        it.copy(isReplyingMessage = false, toastMessage = "Attachment must be under 10 MB")
                    }
                    return@launch
                }
                val textBody = clean.ifBlank { "Shared file: $fileName" }
                val filePart = MultipartBody.Part.createFormData(
                    "attachment",
                    fileName,
                    bytes.toRequestBody(mime.toMediaTypeOrNull()),
                )
                val bodyPart = textBody.toRequestBody("text/plain".toMediaType())
                val msgPart = textBody.toRequestBody("text/plain".toMediaType())
                var resp = api.replyMessageAttachment(messageId, bodyPart, msgPart, filePart)
                var fallbackError: String? = null
                if (!resp.isSuccessful && (resp.code() == 403 || resp.code() == 404 || resp.code() == 405)) {
                    val parentMsg = _uiState.value.messages.find { it.id == messageId }
                    val myId = _uiState.value.user?.id ?: 0
                    val targetId = parentMsg?.senderId?.takeIf { it > 0 && it != myId }
                        ?: parentMsg?.recipientId?.takeIf { it > 0 && it != myId }
                    if (parentMsg != null && targetId != null) {
                        val recObj = _uiState.value.messageRecipients.find { it.id == targetId }
                        val targetHint = parentMsg.target.ifBlank {
                            if (parentMsg.isSupportThread() && _uiState.value.user?.portalRole() != "super_admin") "super_admin" else ""
                        }
                        val fallback = runCatching {
                            createMessageAttachmentWithTargets(
                                targets = resolveTargetCandidates(recObj, targetHint),
                                recipientId = targetId,
                                channel = parentMsg.channel.ifBlank { null },
                                subject = if (parentMsg.subject.startsWith("Re:", true)) parentMsg.subject else "Re: ${parentMsg.subject}",
                                textBody = textBody,
                                bytes = bytes,
                                fileName = fileName,
                                mime = mime,
                            )
                        }.getOrNull()
                        if (fallback != null && fallback.response.isSuccessful) {
                            resp = fallback.response
                        } else if (fallback != null) {
                            fallbackError = fallback.serverMessage
                        }
                    }
                }
                if (!resp.isSuccessful) {
                    _uiState.update {
                        it.copy(
                            isReplyingMessage = false,
                            toastMessage = fallbackError ?: extractServerMessage(resp, "Could not upload attachment."),
                        )
                    }
                    return@launch
                }
                val parsed = parseJson(resp)?.let { it.optJSONObject("reply") ?: it.optJSONObject("data") ?: it }
                val (srvUrl, srvName, srvType) = parsed?.let { extractAttachmentMeta(it) } ?: Triple("", "", "")
                val u = _uiState.value.user
                val newReply = MessageReplyItem(
                    id = parsed?.optInt("id")?.takeIf { it > 0 } ?: (System.currentTimeMillis() and 0x7FFFFFFF).toInt(),
                    senderName = u?.name ?: "You",
                    senderRole = u?.role.orEmpty(),
                    body = textBody,
                    date = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date()),
                    isMine = true,
                    attachmentUrl = srvUrl.ifBlank { fileUri.toString() },
                    attachmentName = srvName.ifBlank { fileName },
                    attachmentType = srvType.ifBlank { mime },
                )
                _uiState.update { state ->
                    state.copy(
                        isReplyingMessage = false,
                        messages = state.messages.map { m ->
                            if (m.id == messageId) {
                                m.copy(replies = m.replies + newReply, isRead = true)
                            } else m
                        },
                        toastMessage = "Reply sent",
                    )
                }
                onSuccess()
                _uiState.value.messages.find { it.id == messageId }?.let { markMessageRead(it) }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isReplyingMessage = false,
                        toastMessage = "Could not send attachment. Check your connection.",
                    )
                }
            }
        }
    }

    fun loadMessageRecipients() {
        viewModelScope.launch {
            runCatching { parseMessageRecipients(parseJson(api.messageRecipients())) }
                .getOrNull()
                ?.takeIf { it.isNotEmpty() }
                ?.let { list ->
                    _uiState.update { it.copy(messageRecipients = list) }
                }
        }
    }

    fun sendDirectMessage(
        recipientId: Int,
        subject: String,
        body: String,
        onSuccess: () -> Unit = {},
    ) {
        val cleanSubject = subject.trim()
        val cleanBody = body.trim()
        if (recipientId <= 0 || cleanSubject.isBlank() || cleanBody.isBlank() || _uiState.value.isSendingMessage) {
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSendingMessage = true) }
            try {
                val recObj = _uiState.value.messageRecipients.find { it.id == recipientId }
                if (_uiState.value.user?.portalRole() == "admin" && recObj != null && recObj.isStaffColleagueRecipient()) {
                    _uiState.update {
                        it.copy(
                            isSendingMessage = false,
                            toastMessage = "Direct communication with staff is restricted to Staff Chat Room.",
                        )
                    }
                    return@launch
                }
                val targetCandidates = resolveTargetCandidates(recObj)
                val result = createMessageWithTargets(targetCandidates) {
                    put("recipient_id", recipientId)
                    put("to_user_id", recipientId)
                    put("subject", cleanSubject)
                    put("body", cleanBody)
                    put("message", cleanBody)
                    if (targetCandidates.firstOrNull() == "super_admin") {
                        put("is_support_ticket", true)
                    }
                }
                if (!result.response.isSuccessful) {
                    _uiState.update {
                        it.copy(
                            isSendingMessage = false,
                            toastMessage = result.serverMessage ?: "Could not send message.",
                        )
                    }
                    return@launch
                }
                val json = parseJson(result.response)
                val data = json?.optJSONObject("message") ?: json?.optJSONObject("data") ?: json
                val recipientName = recObj?.name.orEmpty()
                val createdId = data?.optInt("id")?.takeIf { it > 0 } ?: (System.currentTimeMillis() and 0x7FFFFFFF).toInt()
                val newMsg = MessageItem(
                    id = createdId,
                    subject = cleanSubject,
                    body = cleanBody,
                    senderId = _uiState.value.user?.id ?: 0,
                    senderName = _uiState.value.user?.name?.ifBlank { "You" } ?: "You",
                    senderRole = _uiState.value.user?.role.orEmpty(),
                    date = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date()),
                    isRead = true,
                    isMine = true,
                    status = "Open",
                    context = if (recipientName.isNotBlank()) "To: $recipientName" else "",
                    target = result.usedTarget,
                    isSupportTicket = result.usedTarget == "super_admin",
                    recipientId = recipientId,
                    recipientName = recipientName,
                )
                _uiState.update {
                    it.copy(
                        isSendingMessage = false,
                        messages = listOf(newMsg) + it.messages,
                        toastMessage = if (recipientName.isNotBlank()) "Message sent to $recipientName" else "Message sent",
                    )
                }
                onSuccess()
                refreshQuietly()
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isSendingMessage = false,
                        toastMessage = "Could not send message. Check your connection.",
                    )
                }
            }
        }
    }

    fun sendDirectMessageAttachment(
        recipientId: Int,
        subject: String,
        body: String,
        fileUri: Uri,
        onSuccess: () -> Unit = {},
    ) {
        val cleanSubject = subject.trim()
        val cleanBody = body.trim()
        if (recipientId <= 0 || cleanSubject.isBlank() || _uiState.value.isSendingMessage) return
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isSendingMessage = true) }
            try {
                val payload = readAttachmentPayload(fileUri) ?: run {
                    _uiState.update {
                        it.copy(isSendingMessage = false, toastMessage = "Unable to read selected file")
                    }
                    return@launch
                }
                val (bytes, fileName, mime) = payload
                if (bytes.size > 10 * 1024 * 1024) {
                    _uiState.update {
                        it.copy(isSendingMessage = false, toastMessage = "Attachment must be under 10 MB")
                    }
                    return@launch
                }
                val textBody = cleanBody.ifBlank { "Shared file: $fileName" }
                val recObj = _uiState.value.messageRecipients.find { it.id == recipientId }
                if (_uiState.value.user?.portalRole() == "admin" && recObj != null && recObj.isStaffColleagueRecipient()) {
                    _uiState.update {
                        it.copy(
                            isSendingMessage = false,
                            toastMessage = "Direct communication with staff is restricted to Staff Chat Room.",
                        )
                    }
                    return@launch
                }
                val result = createMessageAttachmentWithTargets(
                    targets = resolveTargetCandidates(recObj),
                    recipientId = recipientId,
                    channel = null,
                    subject = cleanSubject,
                    textBody = textBody,
                    bytes = bytes,
                    fileName = fileName,
                    mime = mime,
                )
                if (!result.response.isSuccessful) {
                    _uiState.update {
                        it.copy(
                            isSendingMessage = false,
                            toastMessage = result.serverMessage ?: "Could not send attachment.",
                        )
                    }
                    return@launch
                }
                val json = parseJson(result.response)
                val data = json?.optJSONObject("message") ?: json?.optJSONObject("data") ?: json
                val (srvUrl, srvName, srvType) = data?.let { extractAttachmentMeta(it) } ?: Triple("", "", "")
                val recipientName = recObj?.name.orEmpty()
                val createdId = data?.optInt("id")?.takeIf { it > 0 } ?: (System.currentTimeMillis() and 0x7FFFFFFF).toInt()
                val newMsg = MessageItem(
                    id = createdId,
                    subject = cleanSubject,
                    body = textBody,
                    senderId = _uiState.value.user?.id ?: 0,
                    senderName = _uiState.value.user?.name?.ifBlank { "You" } ?: "You",
                    senderRole = _uiState.value.user?.role.orEmpty(),
                    date = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date()),
                    isRead = true,
                    isMine = true,
                    status = "Open",
                    context = if (recipientName.isNotBlank()) "To: $recipientName" else "",
                    attachmentUrl = srvUrl.ifBlank { fileUri.toString() },
                    attachmentName = srvName.ifBlank { fileName },
                    attachmentType = srvType.ifBlank { mime },
                    target = result.usedTarget,
                    isSupportTicket = result.usedTarget == "super_admin",
                    recipientId = recipientId,
                    recipientName = recipientName,
                )
                _uiState.update {
                    it.copy(
                        isSendingMessage = false,
                        messages = listOf(newMsg) + it.messages,
                        toastMessage = if (recipientName.isNotBlank()) "Message sent to $recipientName" else "Message sent",
                    )
                }
                onSuccess()
                refreshQuietly()
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isSendingMessage = false,
                        toastMessage = "Could not send attachment. Check your connection.",
                    )
                }
            }
        }
    }

    fun createAdminAdmission(
        applicantName: String,
        targetClass: String,
        guardianName: String,
        phone: String,
        email: String,
        onSuccess: () -> Unit = {},
    ) {
        val cleanName = applicantName.trim()
        val cleanClass = targetClass.trim()
        val cleanGuardian = guardianName.trim()
        val cleanPhone = phone.trim()
        if (cleanName.isBlank() || cleanClass.isBlank() || cleanGuardian.isBlank() || cleanPhone.isBlank() || _uiState.value.isCreatingAdmission) {
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isCreatingAdmission = true) }
            try {
                val (fn, ln) = cleanName.splitFullName()
                val body = jsonBody {
                    put("applicant_name", cleanName)
                    put("first_name", fn)
                    put("last_name", ln.ifBlank { fn })
                    put("name", cleanName)
                    put("target_class", cleanClass)
                    put("class_name", cleanClass)
                    put("guardian_name", cleanGuardian)
                    put("parent_name", cleanGuardian)
                    put("phone", cleanPhone)
                    put("guardian_phone", cleanPhone)
                    if (email.isNotBlank()) {
                        put("email", email.trim())
                        put("guardian_email", email.trim())
                    }
                    _uiState.value.tenant?.let { put("tenant_id", it.id) }
                    _uiState.value.classArmOptions.firstOrNull {
                        it.name.equals(cleanClass, ignoreCase = true)
                    }?.let { put("class_arm_id", it.id) }
                }
                val resp = api.createAdmission(body)
                if (!resp.isSuccessful) {
                    _uiState.update {
                        it.copy(
                            isCreatingAdmission = false,
                            toastMessage = extractServerMessage(resp, "Could not log application."),
                        )
                    }
                    return@launch
                }
                val json = parseJson(resp)
                val data = json?.optJSONObject("admission") ?: json?.optJSONObject("data") ?: json
                val record = AdmissionRecord(
                    id = data?.optInt("id") ?: (System.currentTimeMillis() and 0x7FFFFFFF).toInt(),
                    ref = data?.optCleanString("ref").orEmpty()
                        .ifBlank { data?.optCleanString("reference").orEmpty() }
                        .ifBlank { "ADM-${System.currentTimeMillis() % 10000}" },
                    applicant_name = cleanName,
                    target_class = cleanClass,
                    guardian_name = cleanGuardian,
                    phone = cleanPhone,
                    email = email.trim(),
                    application_date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()),
                    status = data?.optCleanString("status", "pending").orEmpty().ifBlank { "pending" },
                    fee_status = data?.optCleanString("fee_status", "awaiting_verification").orEmpty(),
                )
                _uiState.update {
                    it.copy(
                        isCreatingAdmission = false,
                        admissions = listOf(record) + it.admissions,
                        toastMessage = "Application logged (${record.ref})",
                    )
                }
                onSuccess()
                refreshQuietly()
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isCreatingAdmission = false,
                        toastMessage = "Could not log application. Check your connection.",
                    )
                }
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
                val matchedArm = _uiState.value.classArmOptions.find { it.name.equals(className, ignoreCase = true) }
                    ?: _uiState.value.classArmOptions.firstOrNull()
                if (matchedArm == null) {
                    _uiState.update { it.copy(toastMessage = "No class arms configured on server.") }
                    return@launch
                }
                val resp = api.createAdminStudent(jsonBody {
                    put("first_name", firstName.trim())
                    put("last_name", lastName.trim())
                    put("gender", gender.lowercase())
                    put("current_class_arm_id", matchedArm.id)
                    if (guardian.isNotBlank()) put("guardian_name", guardian.trim())
                    if (phone.isNotBlank()) put("guardian_phone", phone.trim())
                })
                if (!resp.isSuccessful) {
                    _uiState.update { it.copy(toastMessage = extractServerMessage(resp, "Could not enroll student")) }
                    return@launch
                }
                _uiState.update { it.copy(toastMessage = "Enrolled ${firstName.trim()} ${lastName.trim()}") }
                notifyLocal(
                    channelId = NotificationHelper.CHANNEL_ADMISSIONS,
                    title = "New student enrolled",
                    body = "${firstName.trim()} ${lastName.trim()} added to ${matchedArm.name}.",
                    targetTab = "classes",
                )
                refresh()
            } catch (_: Exception) {
                _uiState.update { it.copy(toastMessage = "Could not enroll student") }
            }
        }
    }

    fun selectScoreAssignment(classId: Long, subjectId: Long) {
        viewModelScope.launch {
            try {
                val resp = api.scoreSheet(classId, subjectId)
                val sheetJson = parseJson(resp)
                if (!resp.isSuccessful || sheetJson == null) {
                    _uiState.update { it.copy(toastMessage = extractServerMessage(resp, "Could not load score sheet.")) }
                    return@launch
                }
                val termId = sheetJson.optJSONObject("term")?.optLong("id")
                val version = sheetJson.optCleanString("version")
                val templateName = extractTemplateName(sheetJson)
                val sheetScale = parseGradingScale(sheetJson).ifEmpty { _uiState.value.waecScale }
                val assessments = parseScoreAssessments(sheetJson)
                val parsedScores = parseScoreSheetRecords(sheetJson, assessments, sheetScale)
                _uiState.update {
                    it.copy(
                        activeScoreClassId = classId,
                        activeScoreSubjectId = subjectId,
                        activeScoreTermId = termId,
                        activeScoreVersion = version,
                        scoreTemplateName = templateName,
                        waecScale = sheetScale,
                        scoreAssessments = assessments,
                        scores = parsedScores,
                    )
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(toastMessage = "Could not load score sheet.") }
            }
        }
    }

    fun recordScore(studentId: Int, componentScores: Map<Long, Double>) {
        val st = _uiState.value
        val targetClassId = st.activeScoreClassId ?: st.scoreAssignments.firstOrNull()?.classId
        val targetSubjectId = st.activeScoreSubjectId ?: st.scoreAssignments.firstOrNull()?.subjectId
        val termId = st.activeScoreTermId
        if (targetClassId == null || targetSubjectId == null || termId == null) {
            _uiState.update { it.copy(toastMessage = "Select an assigned class & subject score sheet first.") }
            return
        }
        viewModelScope.launch {
            try {
                val perStudent = JSONObject()
                var totalScore = 0.0
                val assessments = st.scoreAssessments
                assessments.forEach { meta ->
                    val valNum = (componentScores[meta.id] ?: 0.0).coerceIn(0.0, meta.max)
                    totalScore += valNum
                    perStudent.put(meta.id.toString(), valNum)
                }
                val scoresMap = JSONObject().apply {
                    put(studentId.toString(), perStudent)
                }
                val resp = api.saveScores(jsonBody {
                    put("class_arm_id", targetClassId)
                    put("subject_id", targetSubjectId)
                    put("term_id", termId)
                    put("version", st.activeScoreVersion.orEmpty())
                    put("request_id", UUID.randomUUID().toString())
                    put("scores", scoresMap)
                })
                if (!resp.isSuccessful) {
                    _uiState.update { it.copy(toastMessage = extractServerMessage(resp, "Could not save score")) }
                    return@launch
                }
                val maxSum = st.scoreAssessments.sumOf { it.max }.coerceAtLeast(1.0)
                val roundedTotal = Math.round(totalScore).toInt()
                val roundedMax = Math.round(maxSum).toInt()
                val pct = Math.round((totalScore / maxSum) * 100.0).toInt().coerceIn(0, 100)
                val grade = gradeFromScale(pct, st.waecScale)
                val assign = st.scoreAssignments.find { it.classId == targetClassId && it.subjectId == targetSubjectId }
                val gradeSuffix = grade.grade_letter.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
                _uiState.update {
                    it.copy(toastMessage = "Saved ${assign?.subjectName ?: "score"} ($roundedTotal/$roundedMax$gradeSuffix)")
                }
                selectScoreAssignment(targetClassId, targetSubjectId)
            } catch (_: Exception) {
                val perStudent = JSONObject()
                st.scoreAssessments.forEach { meta ->
                    perStudent.put(meta.id.toString(), (componentScores[meta.id] ?: 0.0).coerceIn(0.0, meta.max))
                }
                val assign = st.scoreAssignments.find { it.classId == targetClassId && it.subjectId == targetSubjectId }
                val studentName = st.scores.find { it.student_id == studentId }?.student_name
                    ?: st.students.find { it.id == studentId }?.let { "${it.first_name} ${it.last_name}".trim() }
                    ?: "Student #$studentId"
                val draftPayload = JSONObject().apply {
                    put("class_arm_id", targetClassId)
                    put("subject_id", targetSubjectId)
                    put("term_id", termId)
                    put("version", st.activeScoreVersion.orEmpty())
                    put("scores", JSONObject().apply { put(studentId.toString(), perStudent) })
                }
                enqueueOfflineDraft(
                    type = "score",
                    label = "$studentName • ${assign?.subjectName ?: "Subject"}",
                    payloadJson = draftPayload.toString(),
                )
                _uiState.update { it.copy(toastMessage = "Saved offline · queued to sync") }
            }
        }
    }

    fun recordBulkScores(
        scoresByStudent: Map<Int, Map<Long, Double>>,
        onSuccess: () -> Unit = {},
    ) {
        val st = _uiState.value
        val targetClassId = st.activeScoreClassId ?: st.scoreAssignments.firstOrNull()?.classId
        val targetSubjectId = st.activeScoreSubjectId ?: st.scoreAssignments.firstOrNull()?.subjectId
        val termId = st.activeScoreTermId
        if (targetClassId == null || targetSubjectId == null || termId == null) {
            _uiState.update { it.copy(toastMessage = "Select an assigned class & subject score sheet first.") }
            return
        }
        if (scoresByStudent.isEmpty() || st.isSavingBulkScores) {
            _uiState.update { it.copy(toastMessage = "Enter at least one student score before saving.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingBulkScores = true) }
            val scoresMap = JSONObject()
            scoresByStudent.forEach { (studentId, compMap) ->
                val perStudent = JSONObject()
                st.scoreAssessments.forEach { meta ->
                    val valNum = (compMap[meta.id] ?: 0.0).coerceIn(0.0, meta.max)
                    perStudent.put(meta.id.toString(), valNum)
                }
                scoresMap.put(studentId.toString(), perStudent)
            }
            val assign = st.scoreAssignments.find { it.classId == targetClassId && it.subjectId == targetSubjectId }
            try {
                val resp = api.saveScores(jsonBody {
                    put("class_arm_id", targetClassId)
                    put("subject_id", targetSubjectId)
                    put("term_id", termId)
                    put("version", st.activeScoreVersion.orEmpty())
                    put("request_id", UUID.randomUUID().toString())
                    put("scores", scoresMap)
                })
                if (!resp.isSuccessful) {
                    _uiState.update {
                        it.copy(
                            isSavingBulkScores = false,
                            toastMessage = extractServerMessage(resp, "Could not save class scores"),
                        )
                    }
                    return@launch
                }
                _uiState.update {
                    it.copy(
                        isSavingBulkScores = false,
                        toastMessage = "Saved ${scoresByStudent.size} student score(s) for ${assign?.subjectName ?: "class"}",
                    )
                }
                selectScoreAssignment(targetClassId, targetSubjectId)
                onSuccess()
            } catch (_: Exception) {
                val draftPayload = JSONObject().apply {
                    put("class_arm_id", targetClassId)
                    put("subject_id", targetSubjectId)
                    put("term_id", termId)
                    put("version", st.activeScoreVersion.orEmpty())
                    put("scores", scoresMap)
                }
                enqueueOfflineDraft(
                    type = "score",
                    label = "Bulk (${scoresByStudent.size}) • ${assign?.subjectName ?: "Subject"}",
                    payloadJson = draftPayload.toString(),
                )
                _uiState.update {
                    it.copy(
                        isSavingBulkScores = false,
                        toastMessage = "Saved ${scoresByStudent.size} scores offline · queued to sync",
                    )
                }
                onSuccess()
            }
        }
    }

    fun payInvoice(
        invoiceId: Int,
        amount: Double,
        gateway: String = "paystack",
        paidByName: String = "",
        paidByPhone: String = "",
    ) {
        if (_uiState.value.isSubmittingPayment) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingPayment = true) }
            try {
                val roleGroup = _uiState.value.user?.roleGroup()
                if (roleGroup == "parent") {
                    val resp = api.parentFeeCheckout(invoiceId, jsonBody {
                        put("gateway", gateway)
                        put("amount", amount)
                    })
                    val json = parseJson(resp)
                    if (!resp.isSuccessful || json == null) {
                        _uiState.update {
                            it.copy(
                                isSubmittingPayment = false,
                                toastMessage = extractServerMessage(resp, "Could not start online checkout."),
                            )
                        }
                        return@launch
                    }
                    val checkoutUrl = json.optString("checkout_url")
                    val reference = json.optString("reference")
                    val provider = json.optString("provider", gateway)
                    val billedAmt = parseDoubleFlex(json.opt("amount")).takeIf { it > 0.0 } ?: amount

                    if (reference.isNotBlank()) {
                        sessionStore.pendingFeeReference = reference
                        sessionStore.pendingFeeInvoiceId = invoiceId
                    }
                    val pending = if (reference.isNotBlank()) {
                        PendingCheckout(
                            type = "fee",
                            invoiceId = invoiceId,
                            reference = reference,
                            checkoutUrl = checkoutUrl,
                            provider = provider,
                            amount = billedAmt,
                        )
                    } else null

                    _uiState.update {
                        it.copy(
                            isSubmittingPayment = false,
                            pendingFeeCheckout = pending,
                            launchCheckoutUrl = checkoutUrl.takeIf { url -> url.isNotBlank() },
                            toastMessage = if (checkoutUrl.isNotBlank()) "Opening $provider checkout…" else "Checkout initialized ($reference)",
                        )
                    }
                } else {
                    val payerName = paidByName.trim().ifBlank { _uiState.value.user?.name ?: "Bursar Desk" }
                    val idempotencyKey = "android-fee-$invoiceId-${UUID.randomUUID()}"
                    val resp = api.recordFeePayment(
                        invoiceId,
                        idempotencyKey,
                        jsonBody {
                            put("amount", amount)
                            put("gateway", gateway)
                            put("paid_by_name", payerName)
                            if (paidByPhone.isNotBlank()) put("paid_by_phone", paidByPhone.trim())
                        },
                    )
                    if (!resp.isSuccessful) {
                        _uiState.update {
                            it.copy(
                                isSubmittingPayment = false,
                                toastMessage = extractServerMessage(resp, "Could not record fee payment."),
                            )
                        }
                        return@launch
                    }
                    _uiState.update {
                        it.copy(
                            isSubmittingPayment = false,
                            toastMessage = "Recorded ${formatNaira(amount)} (${gateway.replace('_', ' ')})",
                        )
                    }
                    notifyLocal(
                        channelId = NotificationHelper.CHANNEL_FEES,
                        title = "Fee payment recorded",
                        body = "${formatNaira(amount)} recorded via ${gateway.replace('_', ' ')}.",
                        targetTab = "payments",
                    )
                    loadWorkspaceData()
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(isSubmittingPayment = false, toastMessage = "Could not process fee payment")
                }
            }
        }
    }

    fun consumeCheckoutUrl() {
        _uiState.update { it.copy(launchCheckoutUrl = null) }
    }

    fun clearPendingCheckout(type: String) {
        if (type == "subscription") {
            sessionStore.pendingSubReference = null
            sessionStore.pendingSubInvoiceId = 0
            _uiState.update { it.copy(pendingSubscriptionCheckout = null) }
        } else {
            sessionStore.pendingFeeReference = null
            sessionStore.pendingFeeInvoiceId = 0
            _uiState.update { it.copy(pendingFeeCheckout = null) }
        }
    }

    fun handlePaymentReturnUri(type: String?, reference: String?) {
        if (reference.isNullOrBlank()) {
            verifyPendingPaymentsOnResume()
            return
        }
        if (type == "subscription") {
            sessionStore.pendingSubReference = reference
            verifyPendingSubscriptionPayment(reference)
        } else {
            sessionStore.pendingFeeReference = reference
            verifyPendingFeePayment(reference)
        }
    }

    fun verifyPendingPaymentsOnResume() {
        if (sessionStore.token.isNullOrBlank() || sessionStore.authMode != SessionStore.MODE_API_V1) return
        val feeRef = _uiState.value.pendingFeeCheckout?.reference ?: sessionStore.pendingFeeReference
        if (!feeRef.isNullOrBlank()) {
            verifyPendingFeePayment(feeRef, silentIfPending = true)
        }
        val subRef = _uiState.value.pendingSubscriptionCheckout?.reference ?: sessionStore.pendingSubReference
        if (!subRef.isNullOrBlank()) {
            verifyPendingSubscriptionPayment(subRef, silentIfPending = true)
        }
    }

    fun verifyPendingFeePayment(manualRef: String? = null, silentIfPending: Boolean = false) {
        val ref = manualRef ?: _uiState.value.pendingFeeCheckout?.reference ?: sessionStore.pendingFeeReference ?: return
        viewModelScope.launch {
            try {
                val resp = api.verifyParentFeePayment(jsonBody { put("reference", ref) })
                val json = parseJson(resp)
                val invoiceObj = json?.optJSONObject("invoice")
                val status = invoiceObj?.optString("status").orEmpty()
                val verified = json?.optBoolean("verified", resp.isSuccessful && (status == "paid" || status == "partially_paid")) ?: false
                if (resp.isSuccessful && verified) {
                    sessionStore.pendingFeeReference = null
                    sessionStore.pendingFeeInvoiceId = 0
                    _uiState.update {
                        it.copy(
                            pendingFeeCheckout = null,
                            toastMessage = "Payment $ref verified and reconciled",
                        )
                    }
                    notifyLocal(
                        channelId = NotificationHelper.CHANNEL_FEES,
                        title = "Fee payment confirmed",
                        body = "Reference $ref has been verified and reconciled.",
                        targetTab = "payments",
                    )
                    loadWorkspaceData()
                } else if (!silentIfPending) {
                    _uiState.update {
                        it.copy(toastMessage = extractServerMessage(resp, "Payment $ref is still awaiting gateway confirmation."))
                    }
                }
            } catch (_: Exception) {
                if (!silentIfPending) {
                    _uiState.update { it.copy(toastMessage = "Unable to verify payment right now.") }
                }
            }
        }
    }

    fun createSubscriptionInvoice(operation: String, billingCycle: String, anticipatedEnrollment: Int) {
        if (_uiState.value.isSubmittingPayment) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingPayment = true) }
            try {
                val purchaseKey = "android-sub-${UUID.randomUUID()}"
                val resp = api.createSubscriptionInvoice(jsonBody {
                    put("operation", operation)
                    put("billing_cycle", billingCycle)
                    put("anticipated_enrollment", anticipatedEnrollment)
                    put("purchase_key", purchaseKey)
                })
                if (!resp.isSuccessful) {
                    _uiState.update {
                        it.copy(
                            isSubmittingPayment = false,
                            toastMessage = extractServerMessage(resp, "Could not generate subscription invoice."),
                        )
                    }
                    return@launch
                }
                _uiState.update { it.copy(isSubmittingPayment = false, toastMessage = "Subscription invoice generated") }
                loadWorkspaceData()
            } catch (_: Exception) {
                _uiState.update { it.copy(isSubmittingPayment = false, toastMessage = "Failed to generate subscription invoice") }
            }
        }
    }

    fun checkoutSubscriptionInvoice(invoiceId: Int, gateway: String) {
        if (_uiState.value.isSubmittingPayment) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingPayment = true) }
            try {
                val resp = api.checkoutSubscriptionInvoice(invoiceId, jsonBody { put("gateway", gateway) })
                val json = parseJson(resp)
                if (!resp.isSuccessful || json == null) {
                    _uiState.update {
                        it.copy(
                            isSubmittingPayment = false,
                            toastMessage = extractServerMessage(resp, "Could not initialize subscription checkout."),
                        )
                    }
                    return@launch
                }
                val ref = json.optString("reference")
                val url = json.optString("checkout_url")
                val amt = parseDoubleFlex(json.opt("amount"))
                if (ref.isNotBlank()) {
                    sessionStore.pendingSubReference = ref
                    sessionStore.pendingSubInvoiceId = invoiceId
                }
                _uiState.update {
                    it.copy(
                        isSubmittingPayment = false,
                        pendingSubscriptionCheckout = if (ref.isNotBlank()) {
                            PendingCheckout("subscription", invoiceId, ref, url, gateway, amt)
                        } else null,
                        launchCheckoutUrl = url.takeIf { u -> u.isNotBlank() },
                        toastMessage = if (url.isNotBlank()) "Opening $gateway subscription checkout…" else "Checkout started ($ref)",
                    )
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(isSubmittingPayment = false, toastMessage = "Could not initialize subscription checkout") }
            }
        }
    }

    fun submitSubscriptionBankTransfer(invoiceId: Int, transferReference: String) {
        val cleanRef = transferReference.trim()
        if (cleanRef.isEmpty() || _uiState.value.isSubmittingPayment) return
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingPayment = true) }
            try {
                val resp = api.submitSubscriptionBankTransfer(invoiceId, jsonBody {
                    put("transfer_reference", cleanRef)
                })
                if (!resp.isSuccessful) {
                    _uiState.update {
                        it.copy(
                            isSubmittingPayment = false,
                            toastMessage = extractServerMessage(resp, "Could not submit bank transfer reference."),
                        )
                    }
                    return@launch
                }
                _uiState.update {
                    it.copy(isSubmittingPayment = false, toastMessage = "Bank transfer $cleanRef submitted for confirmation")
                }
                loadWorkspaceData()
            } catch (_: Exception) {
                _uiState.update { it.copy(isSubmittingPayment = false, toastMessage = "Failed to submit transfer reference") }
            }
        }
    }

    fun verifyPendingSubscriptionPayment(manualRef: String? = null, silentIfPending: Boolean = false) {
        val ref = manualRef ?: _uiState.value.pendingSubscriptionCheckout?.reference ?: sessionStore.pendingSubReference ?: return
        viewModelScope.launch {
            try {
                val resp = api.verifySubscriptionPayment(jsonBody { put("reference", ref) })
                val json = parseJson(resp)
                val verified = json?.optBoolean("verified", false) == true
                if (resp.isSuccessful && verified) {
                    sessionStore.pendingSubReference = null
                    sessionStore.pendingSubInvoiceId = 0
                    _uiState.update {
                        it.copy(
                            pendingSubscriptionCheckout = null,
                            toastMessage = json?.optString("message")?.ifBlank { "Subscription activated ($ref)" } ?: "Subscription activated",
                        )
                    }
                    notifyLocal(
                        channelId = NotificationHelper.CHANNEL_FEES,
                        title = "Subscription activated",
                        body = "Reference $ref verified and school plan updated.",
                        targetTab = "billing",
                    )
                    loadWorkspaceData()
                } else if (!silentIfPending) {
                    _uiState.update {
                        it.copy(toastMessage = extractServerMessage(resp, "Subscription payment $ref is still awaiting confirmation."))
                    }
                }
            } catch (_: Exception) {
                if (!silentIfPending) {
                    _uiState.update { it.copy(toastMessage = "Unable to verify subscription right now.") }
                }
            }
        }
    }

    fun updateAdmissionStatus(admissionId: Int, status: String) {
        viewModelScope.launch {
            try {
                val resp = api.updateAdmissionStatus(admissionId, jsonBody { put("status", status) })
                if (!resp.isSuccessful) {
                    _uiState.update { it.copy(toastMessage = extractServerMessage(resp, "Could not update admission status")) }
                    return@launch
                }
                _uiState.update { state ->
                    state.copy(
                        admissions = state.admissions.map { if (it.id == admissionId) it.copy(status = status) else it },
                        toastMessage = "Updated admission to $status",
                    )
                }
                notifyLocal(
                    channelId = NotificationHelper.CHANNEL_ADMISSIONS,
                    title = "Admission status updated",
                    body = "Application status set to $status.",
                    targetTab = "schools",
                )
            } catch (_: Exception) {
                _uiState.update { it.copy(toastMessage = "Could not update admission status") }
            }
        }
    }

    fun publishAnnouncement(title: String, body: String, audience: String) {
        viewModelScope.launch {
            try {
                val todayIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                val isSuperAdmin = _uiState.value.user?.roleGroup() == "super_admin"
                val normalizedAudience = when {
                    audience.contains("Agent", ignoreCase = true) -> "agents"
                    audience.contains("School Admin", ignoreCase = true) -> "school_admins"
                    audience.contains("Parent", ignoreCase = true) && !audience.contains("Staff", ignoreCase = true) -> "parents"
                    audience.contains("Staff", ignoreCase = true) && !audience.contains("Parent", ignoreCase = true) -> "staff"
                    else -> "all"
                }
                val resp = if (isSuperAdmin) {
                    api.createPlatformBroadcast(jsonBody {
                        put("title", title.trim())
                        put("body", body.trim())
                        put("audience", normalizedAudience)
                    })
                } else {
                    val annPayload = jsonBody {
                        put("title", title.trim())
                        put("body", body.trim())
                        put("message", body.trim())
                        put("audience", normalizedAudience)
                        put("publish_date", todayIso)
                    }
                    val annResp = runCatching { api.createAnnouncement(annPayload) }.getOrNull()
                    if (annResp != null && annResp.code() != 404 && annResp.code() != 405) {
                        annResp
                    } else {
                        api.createCalendarEvent(jsonBody {
                            put("title", title.trim())
                            put("description", body.trim())
                            put("start_date", todayIso)
                            put("audience", normalizedAudience)
                        })
                    }
                }
                if (!resp.isSuccessful) {
                    _uiState.update { it.copy(toastMessage = extractServerMessage(resp, "Could not publish announcement")) }
                    return@launch
                }
                val created = AnnouncementItem(
                    id = (System.currentTimeMillis() % Int.MAX_VALUE).toInt(),
                    title = title.trim(),
                    body = body.trim(),
                    audience = audience,
                    author = _uiState.value.user?.name ?: "Admin",
                    date = todayIso,
                )
                _uiState.update {
                    it.copy(
                        announcements = listOf(created) + it.announcements,
                        toastMessage = "Announcement published",
                    )
                }
                notifyLocal(
                    channelId = NotificationHelper.CHANNEL_NOTICES,
                    title = created.title,
                    body = created.body,
                    targetTab = if (isSuperAdmin) "broadcasts" else "notices",
                )
            } catch (_: Exception) {
                _uiState.update { it.copy(toastMessage = "Could not publish announcement") }
            }
        }
    }

    fun selectParentChild(childId: Int) {
        if (childId <= 0 || childId == _uiState.value.activeChildId) return
        _uiState.update { it.copy(activeChildId = childId) }
        viewModelScope.launch {
            try {
                val pDash = runCatching { parseJson(api.parentDashboard(childId.toLong())) }.getOrNull()
                val pResults = runCatching { parseJson(api.parentResults(childId.toLong())) }.getOrNull()
                _uiState.update { state ->
                    var nextStats = state.stats
                    val attObj = pDash?.optJSONObject("attendance")
                    if (attObj != null) {
                        nextStats = nextStats.copy(attendanceRate = parseDoubleFlex(attObj.opt("rate")))
                    }
                    val nextScale = state.waecScale.ifEmpty { parseGradingScale(pResults) }
                    val nextScores = if (pResults != null) parsePublishedResults(pResults, nextScale) else state.scores
                    state.copy(
                        activeChildId = childId,
                        stats = nextStats,
                        waecScale = nextScale,
                        scores = nextScores,
                    )
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(toastMessage = "Could not load selected child's records") }
            }
        }
    }

    fun selectParentPeriod(period: String) {
        _uiState.update { it.copy(parentSelectedPeriod = period) }
    }

    fun checkFeeInvoiceStatus(invoiceId: Int) {
        viewModelScope.launch {
            try {
                val resp = api.parentFeeInvoiceStatus(invoiceId)
                val json = parseJson(resp)
                if (!resp.isSuccessful || json == null) {
                    _uiState.update { it.copy(toastMessage = extractServerMessage(resp, "Could not check invoice status")) }
                    return@launch
                }
                val invObj = json.optJSONObject("invoice")
                val status = invObj?.optCleanString("status").orEmpty().ifBlank { "unknown" }
                val outstanding = parseDoubleFlex(invObj?.opt("outstanding"))
                _uiState.update {
                    it.copy(
                        toastMessage = "Invoice status: ${status.replace('_', ' ').replaceFirstChar { c -> c.uppercase() }} · Balance ${formatNaira(outstanding)}",
                    )
                }
                if (status.equals("paid", true)) loadWorkspaceData()
            } catch (_: Exception) {
                _uiState.update { it.copy(toastMessage = "Unable to check invoice status right now") }
            }
        }
    }

    fun checkSubscriptionInvoiceStatus(invoiceId: Int) {
        viewModelScope.launch {
            try {
                val resp = api.subscriptionInvoiceStatus(invoiceId)
                val json = parseJson(resp)
                if (!resp.isSuccessful || json == null) {
                    _uiState.update { it.copy(toastMessage = extractServerMessage(resp, "Could not check subscription invoice status")) }
                    return@launch
                }
                val invObj = json.optJSONObject("invoice")
                val invStatus = invObj?.optCleanString("status").orEmpty().ifBlank { "pending" }
                val subState = json.optJSONObject("subscription")?.optCleanString("state").orEmpty()
                _uiState.update {
                    it.copy(
                        toastMessage = buildString {
                            append("Invoice: ${invStatus.replace('_', ' ').replaceFirstChar { c -> c.uppercase() }}")
                            if (subState.isNotBlank()) append(" · Plan: ${subState.uppercase()}")
                        },
                    )
                }
                if (invStatus.equals("paid", true)) loadWorkspaceData()
            } catch (_: Exception) {
                _uiState.update { it.copy(toastMessage = "Unable to check subscription invoice status") }
            }
        }
    }

    fun createCalendarEvent(
        title: String,
        description: String,
        startDate: String,
        endDate: String,
        category: String,
        audience: String,
    ) {
        val cleanTitle = title.trim()
        val cleanStart = startDate.trim()
        if (cleanTitle.isEmpty() || cleanStart.isEmpty()) {
            _uiState.update { it.copy(toastMessage = "Event title and start date are required") }
            return
        }
        viewModelScope.launch {
            try {
                val resp = api.createCalendarEvent(jsonBody {
                    put("title", cleanTitle)
                    put("description", description.trim())
                    put("start_date", cleanStart)
                    if (endDate.isNotBlank()) put("end_date", endDate.trim())
                    if (category.isNotBlank()) put("category", category.trim().lowercase())
                    put("audience", audience.trim().lowercase().ifBlank { "all" })
                })
                if (!resp.isSuccessful) {
                    _uiState.update { it.copy(toastMessage = extractServerMessage(resp, "Could not create calendar event")) }
                    return@launch
                }
                val created = CalendarEventItem(
                    id = (System.currentTimeMillis() % Int.MAX_VALUE).toInt(),
                    title = cleanTitle,
                    description = description.trim(),
                    startDate = cleanStart,
                    endDate = endDate.trim().ifBlank { cleanStart },
                    category = category.trim().lowercase(),
                    audience = audience.trim().ifBlank { "all" },
                )
                _uiState.update {
                    it.copy(
                        calendarEvents = listOf(created) + it.calendarEvents,
                        toastMessage = "Calendar event added",
                    )
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(toastMessage = "Could not create calendar event") }
            }
        }
    }

    fun estimatePricing(studentCount: Int) {
        val count = studentCount.coerceAtLeast(1)
        val isFree = count <= 50
        val termly = if (isFree) 0.0 else count * 300.0
        _uiState.update {
            it.copy(
                pricingQuote = PricingQuote(
                    students = count,
                    termlyNgn = termly,
                    annualNgn = termly * 3.0,
                    isFree = isFree,
                )
            )
        }
    }

    fun loadPublicClasses() {
        val current = _uiState.value
        if (current.classArmOptions.isNotEmpty() && current.classLevels.isEmpty()) {
            _uiState.update {
                it.copy(classLevels = current.classArmOptions.map { c -> ClassLevelItem(name = c.name) })
            }
        } else if (current.classLevels.isEmpty() && current.classArms.isEmpty()) {
            _uiState.update {
                it.copy(
                    classLevels = listOf("JSS 1", "JSS 2", "JSS 3", "SSS 1", "SSS 2", "SSS 3").map { name ->
                        ClassLevelItem(name = name)
                    }
                )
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
                val (fn, ln) = applicantName.trim().splitFullName()
                val body = jsonBody {
                    put("applicant_name", applicantName.trim())
                    put("first_name", fn)
                    put("last_name", ln.ifBlank { fn })
                    put("name", applicantName.trim())
                    put("target_class", targetClass.trim())
                    put("class_name", targetClass.trim())
                    put("guardian_name", guardianName.trim())
                    put("parent_name", guardianName.trim())
                    put("phone", phone.trim())
                    put("guardian_phone", phone.trim())
                    if (email.isNotBlank()) {
                        put("email", email.trim())
                        put("guardian_email", email.trim())
                    }
                    _uiState.value.tenant?.let { put("tenant_id", it.id) }
                    _uiState.value.classArmOptions.firstOrNull {
                        it.name.equals(targetClass.trim(), ignoreCase = true)
                    }?.let { put("class_arm_id", it.id) }
                }

                // Authenticated portal users submit straight to live POST /api/v1/admissions
                val resp = if (_uiState.value.user != null) {
                    val v1 = runCatching { api.createAdmission(body) }.getOrNull()
                    if (v1 != null && v1.code() != 404 && v1.code() != 405) v1 else api.publicApply(body)
                } else {
                    api.publicApply(body)
                }

                if (resp.isSuccessful) {
                    val json = parseJson(resp)
                    val data = json?.optJSONObject("admission") ?: json?.optJSONObject("data") ?: json
                    val record = AdmissionRecord(
                        id = data?.optInt("id") ?: 1,
                        ref = data?.optCleanString("ref").orEmpty()
                            .ifBlank { data?.optCleanString("reference").orEmpty() }
                            .ifBlank { "ADM-${System.currentTimeMillis() % 10000}" },
                        applicant_name = applicantName.trim(),
                        target_class = targetClass.trim(),
                        guardian_name = guardianName.trim(),
                        phone = phone.trim(),
                        email = email.trim(),
                        status = data?.optCleanString("status", "pending").orEmpty().ifBlank { "pending" },
                    )
                    _uiState.update {
                        it.copy(
                            publicSubmitting = false,
                            publicApplyResult = record,
                            admissions = listOf(record) + it.admissions,
                            toastMessage = "Application submitted (${record.ref})",
                        )
                    }
                    if (_uiState.value.user != null) refreshQuietly()
                } else {
                    val detail = extractServerMessage(resp, "")
                    val slug = _uiState.value.tenant?.subdomain.orEmpty()
                    val fallbackMsg = if (slug.isNotBlank()) {
                        "Online form returned (${resp.code()}). You can also open https://$slug.educoreng.online/admissions below."
                    } else {
                        "Online admission endpoint is unavailable (${resp.code()}). Open your school's web admission portal link below."
                    }
                    _uiState.update {
                        it.copy(
                            publicSubmitting = false,
                            publicFormError = detail.takeIf { it.isNotBlank() && resp.code() != 404 && resp.code() != 405 } ?: fallbackMsg,
                        )
                    }
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        publicSubmitting = false,
                        publicFormError = "Could not submit application. Check your connection or open the web admission portal.",
                    )
                }
            }
        }
    }

    fun submitPublicContact(
        name: String,
        email: String,
        message: String,
        subject: String = "Support Ticket",
        category: String = "General",
    ) {
        if (name.isBlank() || email.isBlank() || message.isBlank()) {
            _uiState.update { it.copy(publicFormError = "Please enter your name, email address, and message.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(publicSubmitting = true, publicFormError = null, publicContactSent = false) }
            try {
                val user = _uiState.value.user
                val tenant = _uiState.value.tenant
                val cleanSubject = subject.trim().ifBlank { "Support Ticket" }
                val composedBody = buildString {
                    appendLine("[Support Ticket · $category]")
                    if (tenant != null) appendLine("School: ${tenant.name} (${tenant.subdomain})")
                    appendLine("From: ${name.trim()} <${email.trim()}>")
                    appendLine()
                    append(message.trim())
                }

                // 1) For signed-in School Admins, route ticket through live POST /api/v1/messages to Super Admin/Support
                if (user != null) {
                    val recipientsJson = runCatching { parseJson(api.messageRecipients()) }.getOrNull()
                    val recipients = parseMessageRecipients(recipientsJson)
                    if (recipients.isNotEmpty()) {
                        _uiState.update { it.copy(messageRecipients = recipients) }
                    }
                    val superAdminRecipient = recipients.firstOrNull {
                        it.role.contains("super", ignoreCase = true) ||
                            it.portal.contains("platform", ignoreCase = true) ||
                            it.name.contains("super", ignoreCase = true) ||
                            it.name.contains("support", ignoreCase = true) ||
                            it.name.contains("educore", ignoreCase = true)
                    } ?: recipients.firstOrNull()

                    val msgResp = runCatching {
                        api.createMessage(
                            jsonBody {
                                put("subject", "[${category}] $cleanSubject")
                                put("body", composedBody)
                                put("message", composedBody)
                                put("category", category.lowercase())
                                put("is_support_ticket", true)
                                put("target", "super_admin")
                                if (superAdminRecipient != null) {
                                    put("recipient_id", superAdminRecipient.id)
                                    put("to_user_id", superAdminRecipient.id)
                                }
                            }
                        )
                    }.getOrNull()

                    if (msgResp != null && msgResp.isSuccessful) {
                        _uiState.update {
                            it.copy(
                                publicSubmitting = false,
                                publicContactSent = true,
                                toastMessage = "Support ticket sent to Super Admin",
                            )
                        }
                        refreshQuietly()
                        return@launch
                    }
                }

                // 2) Fallback to support/contact endpoints if present
                val payload = jsonBody {
                    put("name", name.trim())
                    put("email", email.trim())
                    put("subject", cleanSubject)
                    put("category", category)
                    put("message", composedBody)
                    user?.let {
                        put("user_id", it.id)
                        put("role", it.portalRole())
                    }
                    tenant?.let {
                        put("school_name", it.name)
                        put("tenant_id", it.id)
                    }
                }
                val resp = if (user != null) {
                    val v1Resp = runCatching { api.submitSupportInquiry(payload) }.getOrNull()
                    if (v1Resp != null && v1Resp.isSuccessful) v1Resp else api.publicContact(payload)
                } else {
                    api.publicContact(payload)
                }
                if (resp.isSuccessful) {
                    _uiState.update {
                        it.copy(
                            publicSubmitting = false,
                            publicContactSent = true,
                            toastMessage = "Support ticket sent to EduCoreNG",
                        )
                    }
                } else {
                    val detail = extractServerMessage(resp, "")
                    val msg = if (detail.isNotBlank() && resp.code() != 404 && resp.code() != 405) {
                        detail
                    } else {
                        "In-app ticket delivery to Super Admin returned (${resp.code()}). Tap 'Send via Email' below to reach support@educoreng.online directly."
                    }
                    _uiState.update {
                        it.copy(
                            publicSubmitting = false,
                            publicFormError = msg,
                        )
                    }
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        publicSubmitting = false,
                        publicFormError = "Could not connect to support server. Tap 'Send via Email' below to reach support@educoreng.online directly.",
                    )
                }
            }
        }
    }

    private fun parseMessageRecipients(json: JSONObject?): List<MessageRecipientItem> {
        if (json == null) return emptyList()
        val dataObj = json.optJSONObject("data")
        val collected = mutableListOf<MessageRecipientItem>()
        val seenIds = mutableSetOf<String>()

        fun appendArray(arr: JSONArray?, defaultPortal: String = "", defaultTarget: String = "") {
            if (arr == null) return
            for (idx in 0 until arr.length()) {
                val r = arr.optJSONObject(idx) ?: continue
                val name = r.optCleanString("name")
                    .ifBlank { r.optCleanString("full_name") }
                    .ifBlank { r.optCleanString("label") }
                if (name.isBlank()) continue
                val recId = r.optInt("user_id").takeIf { it > 0 }
                    ?: r.optInt("recipient_id").takeIf { it > 0 }
                    ?: r.optInt("id", idx + 1)
                val tgt = r.optCleanString("target")
                    .ifBlank { r.optCleanString("type") }
                    .ifBlank { r.optCleanString("group") }
                    .ifBlank { defaultTarget }
                val key = "${recId}_${tgt}_$name"
                if (seenIds.add(key)) {
                    collected.add(
                        MessageRecipientItem(
                            id = recId,
                            name = name,
                            role = r.optCleanString("role")
                                .ifBlank { r.optCleanString("role_key") }
                                .ifBlank { r.optCleanString("designation") },
                            email = r.optCleanString("email"),
                            portal = r.optCleanString("portal").ifBlank { defaultPortal },
                            target = tgt,
                        )
                    )
                }
            }
        }

        appendArray(
            json.optJSONArray("recipients")
                ?: json.optJSONArray("users")
                ?: json.optJSONArray("data")
                ?: dataObj?.optJSONArray("recipients")
                ?: dataObj?.optJSONArray("users")
                ?: dataObj?.optJSONArray("data")
        )
        listOf(
            Triple("parents", "parent", "parent"),
            Triple("staff", "staff", "staff"),
            Triple("teachers", "teacher", "staff"),
            Triple("colleagues", "staff", "staff"),
            Triple("super_admins", "platform", "super_admin"),
            Triple("support", "platform", "super_admin"),
        ).forEach { (key, defPortal, defTarget) ->
            appendArray(json.optJSONArray(key) ?: dataObj?.optJSONArray(key), defPortal, defTarget)
        }
        return collected
    }

    // ---- Super Admin: Full Agent Management ----

    fun createPlatformAgent(
        name: String,
        email: String,
        phone: String,
        commissionRate: String,
        stateLocation: String,
        onSuccess: () -> Unit = {},
    ) {
        if (name.isBlank() || email.isBlank()) {
            _uiState.update { it.copy(toastMessage = "Agent name and email are required.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isManagingPlatform = true) }
            try {
                val resp = api.createPlatformAgent(
                    jsonBody {
                        put("name", name.trim())
                        put("email", email.trim())
                        if (phone.isNotBlank()) put("phone", phone.trim())
                        if (commissionRate.isNotBlank()) {
                            commissionRate.filter { it.isDigit() || it == '.' }.toDoubleOrNull()?.let {
                                put("commission_rate", it)
                            }
                        }
                        if (stateLocation.isNotBlank()) put("state", stateLocation.trim())
                        put("active", true)
                    }
                )
                if (resp.isSuccessful) {
                    _uiState.update {
                        it.copy(
                            isManagingPlatform = false,
                            toastMessage = "Partner agent created",
                        )
                    }
                    onSuccess()
                    refreshQuietly()
                } else {
                    _uiState.update {
                        it.copy(
                            isManagingPlatform = false,
                            toastMessage = extractServerMessage(resp, "Could not create agent (${resp.code()})."),
                        )
                    }
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isManagingPlatform = false,
                        toastMessage = "Network error while creating agent.",
                    )
                }
            }
        }
    }

    fun updatePlatformAgent(
        agentId: Int,
        name: String? = null,
        phone: String? = null,
        active: Boolean? = null,
        commissionRate: String? = null,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isManagingPlatform = true) }
            try {
                val resp = api.updatePlatformAgent(
                    agentId,
                    jsonBody {
                        if (!name.isNullOrBlank()) put("name", name.trim())
                        if (phone != null) put("phone", phone.trim())
                        if (active != null) {
                            put("active", active)
                            put("is_active", active)
                            put("status", if (active) "active" else "inactive")
                        }
                        if (!commissionRate.isNullOrBlank()) {
                            commissionRate.filter { it.isDigit() || it == '.' }.toDoubleOrNull()?.let {
                                put("commission_rate", it)
                            }
                        }
                    },
                )
                if (resp.isSuccessful) {
                    _uiState.update { state ->
                        state.copy(
                            isManagingPlatform = false,
                            platformAgents = state.platformAgents.map { a ->
                                if (a.id == agentId) {
                                    a.copy(
                                        name = name?.takeIf { it.isNotBlank() } ?: a.name,
                                        phone = phone ?: a.phone,
                                        active = active ?: a.active,
                                        commissionRate = commissionRate?.takeIf { it.isNotBlank() } ?: a.commissionRate,
                                    )
                                } else a
                            },
                            toastMessage = "Agent updated",
                        )
                    }
                    onSuccess()
                    refreshQuietly()
                } else {
                    _uiState.update {
                        it.copy(
                            isManagingPlatform = false,
                            toastMessage = extractServerMessage(resp, "Could not update agent (${resp.code()})."),
                        )
                    }
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isManagingPlatform = false,
                        toastMessage = "Network error while updating agent.",
                    )
                }
            }
        }
    }

    fun markPlatformAgentPayout(agentId: Int, status: String = "paid", note: String = "") {
        // Note: /api/v1/platform/agents/payouts collides with PlatformAgent model binding on the live server.
        // Do not send a broken PATCH request; guide the Super Admin to the web portal until a payout endpoint is added.
        _uiState.update {
            it.copy(
                toastMessage = "Agent payouts are processed on the web admin portal (no payout API route on server yet).",
            )
        }
    }

    // ---- Super Admin: Full Billing, Subscriptions & Tenant Management ----

    fun createPlatformTenant(
        name: String,
        slug: String,
        adminEmail: String,
        capacity: Int,
        onSuccess: () -> Unit = {},
    ) {
        if (name.isBlank() || slug.isBlank() || adminEmail.isBlank()) {
            _uiState.update { it.copy(toastMessage = "School name, slug, and admin email are required.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isManagingPlatform = true) }
            try {
                val resp = api.createPlatformTenant(
                    jsonBody {
                        put("name", name.trim())
                        put("slug", slug.trim().lowercase().replace(" ", "-"))
                        put("admin_email", adminEmail.trim())
                        put("students_capacity", capacity.coerceAtLeast(10))
                    }
                )
                if (resp.isSuccessful) {
                    _uiState.update {
                        it.copy(
                            isManagingPlatform = false,
                            toastMessage = "School created successfully",
                        )
                    }
                    onSuccess()
                    refreshQuietly()
                } else {
                    _uiState.update {
                        it.copy(
                            isManagingPlatform = false,
                            toastMessage = extractServerMessage(resp, "Could not create school (${resp.code()})."),
                        )
                    }
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isManagingPlatform = false,
                        toastMessage = "Network error while creating school.",
                    )
                }
            }
        }
    }

    fun updatePlatformTenant(
        tenantId: Int,
        status: String? = null,
        capacity: Int? = null,
        planCode: String? = null,
        extendDays: Int? = null,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isManagingPlatform = true) }
            try {
                val resp = api.updatePlatformTenant(
                    tenantId,
                    jsonBody {
                        if (!status.isNullOrBlank()) put("status", status.trim().lowercase())
                        if (capacity != null && capacity > 0) {
                            put("students_capacity", capacity)
                            put("capacity", capacity)
                        }
                        if (!planCode.isNullOrBlank()) put("plan", planCode.trim())
                        if (extendDays != null && extendDays > 0) put("extend_days", extendDays)
                    },
                )
                if (resp.isSuccessful) {
                    _uiState.update { state ->
                        state.copy(
                            isManagingPlatform = false,
                            tenants = state.tenants.map { t ->
                                if (t.id == tenantId) {
                                    t.copy(
                                        status = status ?: t.status,
                                        students_capacity = capacity ?: t.students_capacity,
                                    )
                                } else t
                            },
                            toastMessage = "School subscription updated",
                        )
                    }
                    onSuccess()
                    refreshQuietly()
                } else {
                    _uiState.update {
                        it.copy(
                            isManagingPlatform = false,
                            toastMessage = extractServerMessage(resp, "Could not update school (${resp.code()})."),
                        )
                    }
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isManagingPlatform = false,
                        toastMessage = "Network error while updating school.",
                    )
                }
            }
        }
    }

    fun deletePlatformTenant(tenantId: Int, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isManagingPlatform = true) }
            try {
                val resp = api.deletePlatformTenant(tenantId)
                if (resp.isSuccessful) {
                    _uiState.update { state ->
                        state.copy(
                            isManagingPlatform = false,
                            tenants = state.tenants.filterNot { it.id == tenantId },
                            toastMessage = "School deleted",
                        )
                    }
                    onSuccess()
                } else {
                    _uiState.update {
                        it.copy(
                            isManagingPlatform = false,
                            toastMessage = extractServerMessage(resp, "Could not delete school (${resp.code()})."),
                        )
                    }
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isManagingPlatform = false,
                        toastMessage = "Network error while deleting school.",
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
                val resp = api.mobileReleaseLatest()
                if (resp.isSuccessful) {
                    _uiState.update {
                        it.copy(
                            healthStatus = "Online · ${BuildConfig.API_BASE_URL}",
                            toastMessage = "Server is online",
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            healthStatus = "Online (${resp.code()}) · ${BuildConfig.API_BASE_URL}",
                            toastMessage = "Server responded (${resp.code()})",
                        )
                    }
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        healthStatus = "Offline or unreachable",
                        toastMessage = "Could not reach server",
                    )
                }
            }
        }
    }

    fun updateAgentProfile(
        phone: String,
        stateLocation: String,
        bankName: String,
        accountNumber: String,
        accountName: String,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingAgentProfile = true) }
            try {
                if (sessionStore.agentCsrf.isNullOrBlank()) {
                    val pJson = runCatching { parseJson(api.agentProfile()) }.getOrNull()
                    val csrf = pJson?.optCleanString("csrf").orEmpty()
                    if (csrf.isNotBlank()) sessionStore.agentCsrf = csrf
                }
                val fields = mapOf(
                    "phone" to phone.trim(),
                    "state" to stateLocation.trim(),
                    "location" to stateLocation.trim(),
                    "bank_name" to bankName.trim(),
                    "account_number" to accountNumber.trim(),
                    "account_name" to accountName.trim(),
                    "account_holder" to accountName.trim(),
                )
                val resp = api.updateAgentProfile(fields)
                if (resp.isSuccessful) {
                    _uiState.update { state ->
                        val updatedSummary = state.agentSummary?.copy(
                            phone = phone.trim(),
                            stateLocation = stateLocation.trim(),
                            bankName = bankName.trim(),
                            accountNumber = accountNumber.trim(),
                            accountName = accountName.trim(),
                        )
                        state.copy(
                            isSavingAgentProfile = false,
                            user = state.user?.copy(phone = phone.trim()),
                            agentSummary = updatedSummary,
                            toastMessage = extractServerMessage(resp, "Profile and payout bank details saved"),
                        )
                    }
                    runCatching { loadAgentWorkspace() }
                } else {
                    _uiState.update {
                        it.copy(
                            isSavingAgentProfile = false,
                            toastMessage = extractServerMessage(resp, "Could not save profile details"),
                        )
                    }
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isSavingAgentProfile = false,
                        toastMessage = "Unable to update profile right now",
                    )
                }
            }
        }
    }

    fun updateAgentPassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String,
    ) {
        if (currentPassword.isBlank() || newPassword.isBlank()) {
            _uiState.update { it.copy(toastMessage = "Enter your current and new password") }
            return
        }
        if (newPassword.length < 8) {
            _uiState.update { it.copy(toastMessage = "New password must be at least 8 characters") }
            return
        }
        if (newPassword != confirmPassword) {
            _uiState.update { it.copy(toastMessage = "New passwords do not match") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingAgentPassword = true) }
            try {
                if (sessionStore.agentCsrf.isNullOrBlank()) {
                    val pJson = runCatching { parseJson(api.agentProfile()) }.getOrNull()
                    val csrf = pJson?.optCleanString("csrf").orEmpty()
                    if (csrf.isNotBlank()) sessionStore.agentCsrf = csrf
                }
                val resp = api.updateAgentPassword(
                    mapOf(
                        "current_password" to currentPassword,
                        "password" to newPassword,
                        "password_confirmation" to confirmPassword,
                    )
                )
                if (resp.isSuccessful) {
                    _uiState.update {
                        it.copy(
                            isUpdatingAgentPassword = false,
                            toastMessage = extractServerMessage(resp, "Password updated successfully"),
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isUpdatingAgentPassword = false,
                            toastMessage = extractServerMessage(resp, "Could not update password"),
                        )
                    }
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isUpdatingAgentPassword = false,
                        toastMessage = "Unable to update password right now",
                    )
                }
            }
        }
    }

    fun sendAgentChatAttachment(
        threadId: Int,
        body: String,
        fileUri: Uri,
        onSuccess: () -> Unit = {},
    ) {
        if (_uiState.value.isSendingChatMessage) return
        val path = resolveChatRemotePath(threadId)
        val isSupportedPath = path == "agent/portal/chat/private" ||
            path == "agent/portal/chat/group" ||
            path == "platform/agents/chat/group" ||
            path.startsWith("platform/agents/chat/private/")
        if (!isSupportedPath) {
            if (body.isNotBlank()) sendChatMessage(threadId, body, onSuccess = onSuccess)
            else _uiState.update { it.copy(toastMessage = "Select a partner chat thread to attach files.") }
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isSendingChatMessage = true) }
            try {
                val payload = readAttachmentPayload(fileUri) ?: run {
                    _uiState.update {
                        it.copy(
                            isSendingChatMessage = false,
                            toastMessage = "Unable to read selected file",
                        )
                    }
                    return@launch
                }
                val (bytes, fileName, mime) = payload
                if (bytes.size > 10 * 1024 * 1024) {
                    _uiState.update {
                        it.copy(
                            isSendingChatMessage = false,
                            toastMessage = "Attachment must be under 10 MB",
                        )
                    }
                    return@launch
                }
                val filePart = MultipartBody.Part.createFormData(
                    "attachment",
                    fileName,
                    bytes.toRequestBody(mime.toMediaTypeOrNull()),
                )
                val bodyPart = body.trim().toRequestBody("text/plain".toMediaType())
                val clientIdPart = UUID.randomUUID().toString().toRequestBody("text/plain".toMediaType())
                val resp = when {
                    path == "agent/portal/chat/private" ->
                        api.sendAgentChatPrivateAttachment(bodyPart, clientIdPart, filePart)
                    path == "agent/portal/chat/group" ->
                        api.sendAgentChatGroupAttachment(bodyPart, clientIdPart, filePart)
                    path == "platform/agents/chat/group" ->
                        api.sendPlatformAgentGroupChatAttachment(bodyPart, clientIdPart, filePart)
                    else -> {
                        val agId = path.removePrefix("platform/agents/chat/private/").toIntOrNull()
                        if (agId == null) {
                            _uiState.update {
                                it.copy(isSendingChatMessage = false, toastMessage = "Invalid partner thread")
                            }
                            return@launch
                        }
                        api.sendPlatformAgentPrivateChatAttachment(agId, bodyPart, clientIdPart, filePart)
                    }
                }
                if (resp.isSuccessful) {
                    val fresh = runCatching { fetchPortalChatJson(path) }.getOrNull()
                    val msgs = parsePortalChatMessages(threadId, fresh)
                    _uiState.update { state ->
                        val updatedThreads = state.chatThreads.map { t ->
                            if (t.id == threadId) t.copy(
                                last_message = body.trim().ifBlank { fileName },
                                unread_count = 0,
                            ) else t
                        }
                        if (state.activeChatThreadId == threadId && msgs.isNotEmpty()) {
                            state.copy(
                                isSendingChatMessage = false,
                                chatMessages = msgs,
                                chatThreads = updatedThreads,
                                chatUnreadCount = updatedThreads.sumOf { it.unread_count },
                            )
                        } else {
                            state.copy(
                                isSendingChatMessage = false,
                                chatThreads = updatedThreads,
                                chatUnreadCount = updatedThreads.sumOf { it.unread_count },
                            )
                        }
                    }
                    onSuccess()
                } else {
                    _uiState.update {
                        it.copy(
                            isSendingChatMessage = false,
                            toastMessage = extractServerMessage(resp, "Could not upload attachment"),
                        )
                    }
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isSendingChatMessage = false,
                        toastMessage = "Failed to send attachment",
                    )
                }
            }
        }
    }

    private fun checkAppUpdate() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { parseJson(api.mobileReleaseLatest()) }.getOrNull()?.let { json ->
                val data = json.optJSONObject("release") ?: json.optJSONObject("data") ?: json
                val latestCode = data.optInt("version_code", 0)
                val latestName = data.optCleanString("version_name")
                val message = data.optCleanString("message")
                val downloadUrl = data.optCleanString("download_url", "https://educoreng.online/download/app")
                val forceUpdate = data.optBoolean("force_update", false)
                val dismissed = sessionStore.dismissedUpdateVersionCode
                if (latestCode > BuildConfig.VERSION_CODE && (forceUpdate || latestCode != dismissed)) {
                    _uiState.update {
                        it.copy(
                            availableUpdate = AppUpdateInfo(
                                versionCode = latestCode,
                                versionName = latestName.ifBlank { "v$latestCode" },
                                message = message,
                                downloadUrl = downloadUrl,
                                forceUpdate = forceUpdate,
                            )
                        )
                    }
                }
            }
        }
    }

    fun dismissAppUpdate() {
        val current = _uiState.value.availableUpdate ?: return
        if (current.forceUpdate) return
        sessionStore.dismissedUpdateVersionCode = current.versionCode
        _uiState.update { it.copy(availableUpdate = null) }
    }

    private fun readOfflineDrafts(): List<OfflineDraftItem> {
        val arr = sessionStore.loadOfflineDraftsJson()
        return (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            val id = o.optCleanString("id")
            val type = o.optCleanString("type")
            val payload = o.optCleanString("payload_json")
            if (id.isBlank() || type.isBlank() || payload.isBlank()) return@mapNotNull null
            OfflineDraftItem(
                id = id,
                type = type,
                label = o.optCleanString("label", type.replaceFirstChar { it.uppercase() }),
                payloadJson = payload,
                createdAt = o.optLong("created_at", System.currentTimeMillis()),
            )
        }
    }

    private fun persistOfflineDrafts(items: List<OfflineDraftItem>) {
        val arr = JSONArray()
        items.forEach { d ->
            arr.put(
                JSONObject().apply {
                    put("id", d.id)
                    put("type", d.type)
                    put("label", d.label)
                    put("payload_json", d.payloadJson)
                    put("created_at", d.createdAt)
                }
            )
        }
        sessionStore.saveOfflineDraftsJson(arr.toString())
        _uiState.update { it.copy(offlineDrafts = items) }
    }

    private fun enqueueOfflineDraft(type: String, label: String, payloadJson: String) {
        val current = readOfflineDrafts().toMutableList()
        current.add(
            OfflineDraftItem(
                id = UUID.randomUUID().toString(),
                type = type,
                label = label,
                payloadJson = payloadJson,
            )
        )
        persistOfflineDrafts(current)
    }

    fun syncOfflineDrafts() {
        if (_uiState.value.isSyncingDrafts) return
        viewModelScope.launch(Dispatchers.IO) {
            syncOfflineDraftsInternal(silent = false)
        }
    }

    private suspend fun syncOfflineDraftsInternal(silent: Boolean) {
        val drafts = readOfflineDrafts()
        if (drafts.isEmpty()) return
        _uiState.update { it.copy(isSyncingDrafts = true) }
        val remaining = mutableListOf<OfflineDraftItem>()
        var syncedCount = 0
        for (draft in drafts) {
            val ok = runCatching {
                val payload = JSONObject(draft.payloadJson)
                when (draft.type) {
                    "attendance" -> {
                        val armId = payload.optLong("class_arm_id")
                        val date = payload.optString("date")
                        val version = payload.optString("version")
                        val morning = payload.optJSONArray("morning_records") ?: JSONArray()
                        val afternoon = payload.optJSONArray("afternoon_records") ?: JSONArray()
                        val mResp = api.saveClassAttendance(
                            armId,
                            jsonBody {
                                put("date", date)
                                put("session", "morning")
                                put("version", version)
                                put("request_id", UUID.randomUUID().toString())
                                put("records", morning)
                            },
                        )
                        if (!mResp.isSuccessful) return@runCatching false
                        val nextVer = parseJson(mResp)?.optString("version")?.takeIf { it.isNotBlank() } ?: version
                        val aResp = api.saveClassAttendance(
                            armId,
                            jsonBody {
                                put("date", date)
                                put("session", "afternoon")
                                put("version", nextVer)
                                put("request_id", UUID.randomUUID().toString())
                                put("records", afternoon)
                            },
                        )
                        aResp.isSuccessful
                    }
                    "score" -> {
                        val resp = api.saveScores(
                            jsonBody {
                                put("class_arm_id", payload.optLong("class_arm_id"))
                                put("subject_id", payload.optLong("subject_id"))
                                put("term_id", payload.optLong("term_id"))
                                put("version", payload.optString("version"))
                                put("request_id", UUID.randomUUID().toString())
                                put("scores", payload.optJSONObject("scores") ?: JSONObject())
                            }
                        )
                        resp.isSuccessful
                    }
                    else -> true
                }
            }.getOrDefault(false)
            if (ok) syncedCount++ else remaining.add(draft)
        }
        persistOfflineDrafts(remaining)
        _uiState.update { state ->
            val msg = when {
                silent && syncedCount == 0 -> state.toastMessage
                syncedCount > 0 && remaining.isEmpty() -> "Synced $syncedCount offline draft(s)"
                syncedCount > 0 -> "Synced $syncedCount draft(s); ${remaining.size} still pending"
                else -> "Still offline · ${remaining.size} draft(s) queued"
            }
            state.copy(isSyncingDrafts = false, toastMessage = msg)
        }
        if (syncedCount > 0 && !silent) {
            refreshQuietly()
        }
    }

    private fun parseStudentAttendanceLog(json: JSONObject?, defaultChildId: Int): List<StudentAttendanceEntry> {
        if (json == null) return emptyList()
        val arr = json.optJSONArray("records")
            ?: json.optJSONArray("attendance")
            ?: json.optJSONArray("history")
            ?: json.optJSONArray("logs")
            ?: json.optJSONArray("items")
            ?: json.optJSONArray("data")
            ?: json.optJSONObject("data")?.let { d ->
                d.optJSONArray("records") ?: d.optJSONArray("attendance") ?: d.optJSONArray("items")
            }
            ?: JSONArray()
        return (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            val date = o.optCleanString("date")
                .ifBlank { o.optCleanString("attendance_date") }
                .ifBlank { o.optCleanString("recorded_at").take(10) }
                .ifBlank { return@mapNotNull null }
            val status = o.optCleanString("status")
                .ifBlank { o.optCleanString("morning_status") }
                .ifBlank { "present" }
                .lowercase(Locale.US)
            StudentAttendanceEntry(
                id = o.optInt("id", idx + 1),
                date = date,
                status = status,
                session = o.optCleanString("session"),
                note = o.optCleanString("note").ifBlank { o.optCleanString("remark") },
                childId = o.optInt("student_id", defaultChildId),
            )
        }
    }

    private fun evaluateSmartAlerts(state: AppUiState) {
        val user = state.user ?: return
        val userKey = "${user.portalRole()}_${user.id}"
        val keys = mutableListOf<String>()
        val freshAlerts = mutableListOf<Triple<String, String, String>>() // channel, title, body

        state.scores.forEach { s ->
            val key = "score:${s.student_id}:${s.subject}:${s.term}:${s.session}:${s.total}"
            keys.add(key)
        }
        state.studentAttendanceLog.filter {
            val st = it.status.lowercase(Locale.US)
            st == "absent" || st == "late"
        }.forEach { entry ->
            val key = "att:${entry.childId}:${entry.date}:${entry.session}:${entry.status}"
            keys.add(key)
        }
        state.fees.filter { it.outstanding > 0.0 && !it.status.equals("paid", true) }.forEach { inv ->
            val key = "fee:${inv.id}:${inv.status}:${inv.due_date}"
            keys.add(key)
        }

        if (!sessionStore.hasSeededAlerts(userKey)) {
            sessionStore.markAlertSeenKeys(userKey, keys)
            sessionStore.setSeededAlerts(userKey)
            return
        }

        val seen = sessionStore.getAlertSeenKeys(userKey)
        val newlySeen = mutableListOf<String>()

        state.studentAttendanceLog.filter {
            val st = it.status.lowercase(Locale.US)
            st == "absent" || st == "late"
        }.forEach { entry ->
            val key = "att:${entry.childId}:${entry.date}:${entry.session}:${entry.status}"
            if (key !in seen) {
                newlySeen.add(key)
                val label = entry.status.replaceFirstChar { it.uppercase() }
                freshAlerts.add(
                    Triple(
                        NotificationHelper.CHANNEL_ATTENDANCE,
                        "Attendance alert: $label",
                        "Marked $label on ${entry.date}${entry.session.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()}.",
                    )
                )
            }
        }

        val newScores = state.scores.filter { s ->
            val key = "score:${s.student_id}:${s.subject}:${s.term}:${s.session}:${s.total}"
            key !in seen
        }
        if (newScores.isNotEmpty()) {
            newScores.forEach { s ->
                newlySeen.add("score:${s.student_id}:${s.subject}:${s.term}:${s.session}:${s.total}")
            }
            val first = newScores.first()
            freshAlerts.add(
                Triple(
                    NotificationHelper.CHANNEL_SCORES,
                    if (newScores.size == 1) "New result: ${first.subject}" else "${newScores.size} new results published",
                    if (newScores.size == 1) "Score ${first.total}${first.grade.grade_letter.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()} is now available." else "Open Results to view and share the updated report card.",
                )
            )
        }

        state.fees.filter { it.outstanding > 0.0 && !it.status.equals("paid", true) }.forEach { inv ->
            val key = "fee:${inv.id}:${inv.status}:${inv.due_date}"
            if (key !in seen) {
                newlySeen.add(key)
                freshAlerts.add(
                    Triple(
                        NotificationHelper.CHANNEL_FEES,
                        "Fee invoice due",
                        "${inv.student_name}: ${formatNaira(inv.outstanding)} outstanding${inv.due_date.takeIf { it.isNotBlank() }?.let { " (due $it)" }.orEmpty()}.",
                    )
                )
            }
        }

        if (newlySeen.isNotEmpty()) {
            sessionStore.markAlertSeenKeys(userKey, newlySeen)
            freshAlerts.take(3).forEach { (channel, title, body) ->
                val tab = when (channel) {
                    NotificationHelper.CHANNEL_ATTENDANCE -> "home"
                    NotificationHelper.CHANNEL_SCORES -> "scores"
                    NotificationHelper.CHANNEL_FEES -> "payments"
                    else -> "notifications"
                }
                notifyLocal(channel, title, body, tab)
            }
        }
    }

    fun loadStaffPayslips() {
        viewModelScope.launch {
            try {
                val json = parseJson(api.payslips())
                if (json != null) {
                    val parsed = parsePayslipsList(json)
                    _uiState.update { st ->
                        st.copy(
                            staffPayslips = parsed,
                            staffPayslipsAvailable = parsed.size,
                            staffLastNetPay = parsed.firstOrNull()?.netPay ?: st.staffLastNetPay,
                        )
                    }
                }
            } catch (_: Exception) {
                // Keep existing payslips on network error
            }
        }
    }

    private fun parsePayslipsList(json: JSONObject): List<PayslipItem> {
        val arr = json.optJSONArray("payslips")
            ?: json.optJSONArray("data")
            ?: json.optJSONArray("items")
            ?: json.optJSONObject("data")?.let { d ->
                d.optJSONArray("payslips") ?: d.optJSONArray("data") ?: d.optJSONArray("items")
            }
            ?: JSONArray()
        return (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            val periodRaw = o.optCleanString("period")
                .ifBlank { o.optCleanString("pay_period") }
                .ifBlank { o.optCleanString("title") }
                .ifBlank {
                    listOf(
                        o.optCleanString("month"),
                        o.optCleanString("year"),
                    ).filter { it.isNotBlank() }.joinToString(" ")
                }
                .ifBlank { "Payslip #${o.optInt("id", idx + 1)}" }
            val basic = parseDoubleFlex(
                o.opt("basic_salary") ?: o.opt("basic") ?: o.opt("base_salary")
            )
            val allow = parseDoubleFlex(
                o.opt("allowances") ?: o.opt("total_allowances") ?: o.opt("allowance")
            )
            val deduct = parseDoubleFlex(
                o.opt("deductions") ?: o.opt("total_deductions") ?: o.opt("deduction")
            )
            val net = parseDoubleFlex(
                o.opt("net_pay") ?: o.opt("net_salary") ?: o.opt("amount")
            ).let { if (it > 0.0) it else (basic + allow - deduct).coerceAtLeast(0.0) }

            val lines = mutableListOf<PayslipLineItem>()
            val itemsArr = o.optJSONArray("items") ?: o.optJSONArray("line_items") ?: o.optJSONArray("breakdown")
            if (itemsArr != null) {
                for (j in 0 until itemsArr.length()) {
                    val li = itemsArr.optJSONObject(j) ?: continue
                    val label = li.optCleanString("label")
                        .ifBlank { li.optCleanString("name") }
                        .ifBlank { li.optCleanString("title") }
                    val amt = parseDoubleFlex(li.opt("amount") ?: li.opt("value"))
                    val kind = li.optCleanString("type")
                        .ifBlank { li.optCleanString("kind") }
                        .ifBlank { "earning" }
                    if (label.isNotBlank()) {
                        lines.add(PayslipLineItem(label = label, amount = amt, kind = kind))
                    }
                }
            }
            PayslipItem(
                id = o.optInt("id", idx + 1),
                period = periodRaw,
                status = o.optCleanString("status", "paid"),
                basicSalary = basic,
                allowances = allow,
                deductions = deduct,
                netPay = net,
                paidAt = o.optCleanString("paid_at")
                    .ifBlank { o.optCleanString("payment_date") }
                    .ifBlank { o.optCleanString("created_at") },
                reference = o.optCleanString("reference").ifBlank { o.optCleanString("ref") },
                lineItems = lines,
            )
        }
    }

    fun updateProfilePassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String,
        onSuccess: () -> Unit = {},
    ) {
        if (currentPassword.isBlank() || newPassword.isBlank()) {
            _uiState.update { it.copy(toastMessage = "Enter your current and new password") }
            return
        }
        if (newPassword.length < 8) {
            _uiState.update { it.copy(toastMessage = "New password must be at least 8 characters") }
            return
        }
        if (newPassword != confirmPassword) {
            _uiState.update { it.copy(toastMessage = "New passwords do not match") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingProfilePassword = true) }
            try {
                val resp = api.updateProfilePassword(jsonBody {
                    put("current_password", currentPassword)
                    put("password", newPassword)
                    put("password_confirmation", confirmPassword)
                })
                if (resp.isSuccessful) {
                    _uiState.update {
                        it.copy(
                            isUpdatingProfilePassword = false,
                            toastMessage = extractServerMessage(resp, "Password updated successfully"),
                        )
                    }
                    onSuccess()
                } else {
                    _uiState.update {
                        it.copy(
                            isUpdatingProfilePassword = false,
                            toastMessage = extractServerMessage(resp, "Could not update password"),
                        )
                    }
                }
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isUpdatingProfilePassword = false,
                        toastMessage = "Unable to update password right now",
                    )
                }
            }
        }
    }

    fun toggleTimetableReminders(enabled: Boolean) {
        sessionStore.timetableRemindersEnabled = enabled
        _uiState.update {
            it.copy(
                timetableRemindersEnabled = enabled,
                toastMessage = if (enabled) {
                    "Class & exam alerts enabled"
                } else {
                    "Class & exam alerts paused"
                },
            )
        }
        if (enabled) {
            evaluateTimetableAlerts(_uiState.value)
        }
    }

    private fun evaluateTimetableAlerts(state: AppUiState) {
        val user = state.user ?: return
        val todayIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val todayDay = SimpleDateFormat("EEEE", Locale.US).format(Date())
        val userKey = "${user.portalRole()}_${user.id}"
        val seen = sessionStore.getAlertSeenKeys(userKey)

        val todayExams = state.examTimetable.filter { it.date.startsWith(todayIso) }
        val todayPeriods = state.timetable.filter {
            it.day.equals(todayDay, ignoreCase = true) || it.day.startsWith(todayDay.take(3), ignoreCase = true)
        }

        val newKeys = mutableListOf<String>()
        if (todayExams.isNotEmpty()) {
            val examKey = "tt_exam:$todayIso:${todayExams.size}"
            if (examKey !in seen) {
                newKeys.add(examKey)
                val first = todayExams.first()
                notifyLocal(
                    channelId = NotificationHelper.CHANNEL_NOTICES,
                    title = if (todayExams.size == 1) "Exam today: ${first.subject}" else "${todayExams.size} exams scheduled today",
                    body = listOfNotNull(
                        first.time.takeIf { it.isNotBlank() },
                        first.venue.takeIf { it.isNotBlank() },
                        first.className.takeIf { it.isNotBlank() },
                    ).joinToString(" · ").ifBlank { "Open Timetable > Exams for details." },
                    targetTab = "timetable",
                )
            }
        }
        if (todayPeriods.isNotEmpty()) {
            val schedKey = "tt_day:$todayIso:${todayPeriods.size}"
            if (schedKey !in seen) {
                newKeys.add(schedKey)
                val first = todayPeriods.first()
                notifyLocal(
                    channelId = NotificationHelper.CHANNEL_NOTICES,
                    title = "$todayDay schedule · ${todayPeriods.size} periods",
                    body = "First up: ${first.subject}${first.period.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()}",
                    targetTab = "timetable",
                )
            }
        }
        if (newKeys.isNotEmpty()) {
            sessionStore.markAlertSeenKeys(userKey, newKeys)
        }
    }

    fun sendDebtorInAppReminder(invoice: InvoiceRecord) {
        if (invoice.outstanding <= 0.0) {
            _uiState.update { it.copy(toastMessage = "This invoice has no outstanding balance.") }
            return
        }
        viewModelScope.launch {
            try {
                var recipients = _uiState.value.messageRecipients
                if (recipients.isEmpty()) {
                    recipients = runCatching { parseMessageRecipients(parseJson(api.messageRecipients())) }
                        .getOrDefault(emptyList())
                    if (recipients.isNotEmpty()) {
                        _uiState.update { it.copy(messageRecipients = recipients) }
                    }
                }
                val studentRecord = _uiState.value.students.find {
                    (invoice.student_id > 0 && it.id == invoice.student_id) ||
                        "${it.first_name} ${it.last_name}".trim().equals(invoice.student_name.trim(), true)
                }
                val guardianHint = studentRecord?.guardian.orEmpty().trim()
                val studentHint = invoice.student_name.trim()
                val match = recipients.firstOrNull { r ->
                    (guardianHint.isNotBlank() && r.name.contains(guardianHint, ignoreCase = true)) ||
                        (studentHint.isNotBlank() && r.name.contains(studentHint, ignoreCase = true))
                }
                if (match == null) {
                    _uiState.update {
                        it.copy(toastMessage = "No linked inbox account found for ${invoice.student_name}. Use Share via WhatsApp / SMS.")
                    }
                    return@launch
                }
                val schoolName = _uiState.value.tenant?.name.orEmpty().ifBlank { "School Accounts" }
                val dueClause = invoice.due_date.takeIf { it.isNotBlank() }?.let { " (Due $it)" }.orEmpty()
                val body = "Hello ${match.name}, this is a gentle reminder from $schoolName regarding outstanding fees of ${formatNaira(invoice.outstanding)} for ${invoice.student_name} (Ref: ${invoice.ref})$dueClause."
                val result = createMessageWithTargets(resolveTargetCandidates(match, "parent")) {
                    put("subject", "Fee Reminder • ${invoice.ref}")
                    put("body", body)
                    put("message", body)
                    put("recipient_id", match.id)
                    put("to_user_id", match.id)
                }
                if (result.response.isSuccessful) {
                    _uiState.update { it.copy(toastMessage = "In-app fee reminder sent to ${match.name}") }
                } else {
                    _uiState.update {
                        it.copy(toastMessage = result.serverMessage ?: "Could not send in-app reminder. Try WhatsApp / SMS share.")
                    }
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(toastMessage = "Offline — use WhatsApp / SMS share instead") }
            }
        }
    }

    private fun saveOfflineSnapshot(state: AppUiState, timestamp: Long) {
        val user = state.user ?: return
        runCatching {
            val root = JSONObject().apply {
                put("savedAt", timestamp)
                put("user", JSONObject().apply {
                    put("id", user.id)
                    put("name", user.name)
                    put("email", user.email)
                    put("role", user.role)
                    put("role_key", user.role_key)
                    put("portal", user.portal)
                    put("staff_id", user.staff_id ?: "")
                    put("admission_number", user.admission_number ?: "")
                    put("department", user.department ?: "")
                    put("phone", user.phone ?: "")
                    put("photo_url", user.photo_url ?: "")
                    put("qr_code", user.qr_code ?: "")
                    put("status", user.status)
                    put("school_code", user.school_code ?: "")
                    put("employment_type", user.employment_type ?: "")
                    put("title", user.title ?: "")
                    put("referral_code", user.referral_code ?: "")
                    put("roles", JSONArray(user.roles))
                })
                state.tenant?.let { t ->
                    put("tenant", JSONObject().apply {
                        put("id", t.id)
                        put("name", t.name)
                        put("subdomain", t.subdomain)
                        put("address", t.address)
                        put("current_session", t.current_session)
                        put("current_term", t.current_term)
                        put("students_capacity", t.students_capacity)
                        put("status", t.status)
                    })
                }
                put("stats", JSONObject().apply {
                    put("activeStudents", state.stats.activeStudents)
                    put("totalStaff", state.stats.totalStaff)
                    put("totalClasses", state.stats.totalClasses)
                    put("totalInvoiced", state.stats.totalInvoiced)
                    put("totalCollected", state.stats.totalCollected)
                    put("totalOutstanding", state.stats.totalOutstanding)
                    put("collectionRate", state.stats.collectionRate)
                    put("presentToday", state.stats.presentToday)
                    put("lateToday", state.stats.lateToday)
                    put("absentToday", state.stats.absentToday)
                    put("attendanceRate", state.stats.attendanceRate)
                    put("pendingAdmissions", state.stats.pendingAdmissions)
                })
                put("students", JSONArray().apply {
                    state.students.take(300).forEach { s ->
                        put(JSONObject().apply {
                            put("id", s.id)
                            put("admission_no", s.admission_no)
                            put("first_name", s.first_name)
                            put("last_name", s.last_name)
                            put("gender", s.gender)
                            put("class_name", s.class_name)
                            put("status", s.status)
                            put("guardian", s.guardian)
                            put("phone", s.phone)
                        })
                    }
                })
                put("staffDirectory", JSONArray().apply {
                    state.staffDirectory.take(200).forEach { st ->
                        put(JSONObject().apply {
                            put("id", st.id)
                            put("name", st.name)
                            put("staffId", st.staffId)
                            put("role", st.role)
                            put("department", st.department)
                            put("email", st.email)
                            put("phone", st.phone)
                            put("status", st.status)
                        })
                    }
                })
                put("timetable", JSONArray().apply {
                    state.timetable.take(150).forEach { tt ->
                        put(JSONObject().apply {
                            put("day", tt.day)
                            put("period", tt.period)
                            put("class_name", tt.class_name)
                            put("subject", tt.subject)
                            put("teacher", tt.teacher)
                            put("room", tt.room)
                            put("source", tt.source)
                        })
                    }
                })
                put("examTimetable", JSONArray().apply {
                    state.examTimetable.take(120).forEach { ex ->
                        put(JSONObject().apply {
                            put("id", ex.id)
                            put("date", ex.date)
                            put("time", ex.time)
                            put("subject", ex.subject)
                            put("className", ex.className)
                            put("venue", ex.venue)
                            put("invigilator", ex.invigilator)
                        })
                    }
                })
                put("calendarEvents", JSONArray().apply {
                    state.calendarEvents.take(80).forEach { ev ->
                        put(JSONObject().apply {
                            put("id", ev.id)
                            put("title", ev.title)
                            put("description", ev.description)
                            put("startDate", ev.startDate)
                            put("endDate", ev.endDate)
                            put("category", ev.category)
                            put("audience", ev.audience)
                        })
                    }
                })
                put("scores", JSONArray().apply {
                    state.scores.take(300).forEach { sc ->
                        put(JSONObject().apply {
                            put("id", sc.id)
                            put("student_id", sc.student_id)
                            put("student_name", sc.student_name)
                            put("class_name", sc.class_name)
                            put("subject", sc.subject)
                            put("ca1", sc.ca1)
                            put("ca2", sc.ca2)
                            put("exam", sc.exam)
                            put("total", sc.total)
                            put("grade_letter", sc.grade.grade_letter)
                            put("remark", sc.grade.remark)
                            put("is_pass_grade", sc.grade.is_pass_grade)
                            put("term", sc.term)
                            put("session", sc.session)
                        })
                    }
                })
                put("fees", JSONArray().apply {
                    state.fees.take(250).forEach { inv ->
                        put(JSONObject().apply {
                            put("id", inv.id)
                            put("ref", inv.ref)
                            put("student_id", inv.student_id)
                            put("student_name", inv.student_name)
                            put("class_name", inv.class_name)
                            put("term", inv.term)
                            put("session", inv.session)
                            put("total_amount", inv.total_amount)
                            put("amount_paid", inv.amount_paid)
                            put("outstanding", inv.outstanding)
                            put("status", inv.status)
                            put("due_date", inv.due_date)
                        })
                    }
                })
                put("announcements", JSONArray().apply {
                    state.announcements.take(60).forEach { a ->
                        put(JSONObject().apply {
                            put("id", a.id)
                            put("title", a.title)
                            put("body", a.body)
                            put("audience", a.audience)
                            put("author", a.author)
                            put("date", a.date)
                            put("isRead", a.isRead)
                        })
                    }
                })
                put("tenants", JSONArray().apply {
                    state.tenants.take(200).forEach { t ->
                        put(JSONObject().apply {
                            put("id", t.id)
                            put("name", t.name)
                            put("subdomain", t.subdomain)
                            put("address", t.address)
                            put("current_session", t.current_session)
                            put("current_term", t.current_term)
                            put("students_capacity", t.students_capacity)
                            put("status", t.status)
                        })
                    }
                })
            }
            sessionStore.saveOfflineSnapshot(root.toString())
        }
    }

    private fun restoreOfflineSnapshot(): Boolean {
        val raw = sessionStore.loadOfflineSnapshot() ?: return false
        return runCatching {
            val root = JSONObject(raw)
            val uObj = root.optJSONObject("user") ?: return false
            val rolesArr = uObj.optJSONArray("roles") ?: JSONArray()
            val user = UserProfile(
                id = uObj.optInt("id"),
                name = uObj.optString("name"),
                email = uObj.optString("email"),
                role = uObj.optString("role"),
                role_key = uObj.optString("role_key"),
                portal = uObj.optString("portal"),
                staff_id = uObj.optString("staff_id").takeIf { it.isNotBlank() },
                admission_number = uObj.optString("admission_number").takeIf { it.isNotBlank() },
                department = uObj.optString("department").takeIf { it.isNotBlank() },
                phone = uObj.optString("phone").takeIf { it.isNotBlank() },
                photo_url = uObj.optString("photo_url").takeIf { it.isNotBlank() },
                qr_code = uObj.optString("qr_code").takeIf { it.isNotBlank() },
                status = uObj.optString("status", "active"),
                school_code = uObj.optString("school_code").takeIf { it.isNotBlank() },
                employment_type = uObj.optString("employment_type").takeIf { it.isNotBlank() },
                title = uObj.optString("title").takeIf { it.isNotBlank() },
                referral_code = uObj.optString("referral_code").takeIf { it.isNotBlank() },
                roles = (0 until rolesArr.length()).mapNotNull { rolesArr.optString(it).takeIf { s -> s.isNotBlank() } },
            )
            val tObj = root.optJSONObject("tenant")
            val tenant = tObj?.let {
                TenantInfo(
                    id = it.optInt("id"),
                    name = it.optString("name"),
                    subdomain = it.optString("subdomain"),
                    address = it.optString("address"),
                    current_session = it.optString("current_session"),
                    current_term = it.optString("current_term"),
                    students_capacity = it.optInt("students_capacity"),
                    status = it.optString("status", "active"),
                )
            }
            val stObj = root.optJSONObject("stats")
            val stats = if (stObj != null) {
                DashboardStats(
                    activeStudents = stObj.optInt("activeStudents"),
                    totalStaff = stObj.optInt("totalStaff"),
                    totalClasses = stObj.optInt("totalClasses"),
                    totalInvoiced = stObj.optDouble("totalInvoiced"),
                    totalCollected = stObj.optDouble("totalCollected"),
                    totalOutstanding = stObj.optDouble("totalOutstanding"),
                    collectionRate = stObj.optDouble("collectionRate"),
                    presentToday = stObj.optInt("presentToday"),
                    lateToday = stObj.optInt("lateToday"),
                    absentToday = stObj.optInt("absentToday"),
                    attendanceRate = stObj.optDouble("attendanceRate"),
                    pendingAdmissions = stObj.optInt("pendingAdmissions"),
                )
            } else DashboardStats()

            val sArr = root.optJSONArray("students") ?: JSONArray()
            val students = (0 until sArr.length()).mapNotNull { i ->
                val o = sArr.optJSONObject(i) ?: return@mapNotNull null
                StudentRecord(
                    id = o.optInt("id"),
                    admission_no = o.optString("admission_no"),
                    first_name = o.optString("first_name"),
                    last_name = o.optString("last_name"),
                    gender = o.optString("gender"),
                    class_name = o.optString("class_name"),
                    status = o.optString("status", "active"),
                    guardian = o.optString("guardian"),
                    phone = o.optString("phone"),
                )
            }
            val sdArr = root.optJSONArray("staffDirectory") ?: JSONArray()
            val staffDir = (0 until sdArr.length()).mapNotNull { i ->
                val o = sdArr.optJSONObject(i) ?: return@mapNotNull null
                StaffDirectoryItem(
                    id = o.optInt("id"),
                    name = o.optString("name"),
                    staffId = o.optString("staffId"),
                    role = o.optString("role"),
                    department = o.optString("department"),
                    email = o.optString("email"),
                    phone = o.optString("phone"),
                    status = o.optString("status", "active"),
                )
            }
            val ttArr = root.optJSONArray("timetable") ?: JSONArray()
            val timetable = (0 until ttArr.length()).mapNotNull { i ->
                val o = ttArr.optJSONObject(i) ?: return@mapNotNull null
                TimetableEntry(
                    day = o.optString("day"),
                    period = o.optString("period"),
                    class_name = o.optString("class_name"),
                    subject = o.optString("subject"),
                    teacher = o.optString("teacher"),
                    room = o.optString("room"),
                    source = o.optString("source", "class"),
                )
            }
            val exArr = root.optJSONArray("examTimetable") ?: JSONArray()
            val exams = (0 until exArr.length()).mapNotNull { i ->
                val o = exArr.optJSONObject(i) ?: return@mapNotNull null
                ExamTimetableEntry(
                    id = o.optInt("id"),
                    date = o.optString("date"),
                    time = o.optString("time"),
                    subject = o.optString("subject"),
                    className = o.optString("className"),
                    venue = o.optString("venue"),
                    invigilator = o.optString("invigilator"),
                )
            }
            val calArr = root.optJSONArray("calendarEvents") ?: JSONArray()
            val events = (0 until calArr.length()).mapNotNull { i ->
                val o = calArr.optJSONObject(i) ?: return@mapNotNull null
                CalendarEventItem(
                    id = o.optInt("id"),
                    title = o.optString("title"),
                    description = o.optString("description"),
                    startDate = o.optString("startDate"),
                    endDate = o.optString("endDate"),
                    category = o.optString("category"),
                    audience = o.optString("audience"),
                )
            }
            val scArr = root.optJSONArray("scores") ?: JSONArray()
            val scores = (0 until scArr.length()).mapNotNull { i ->
                val o = scArr.optJSONObject(i) ?: return@mapNotNull null
                ScoreRecord(
                    id = o.optInt("id"),
                    student_id = o.optInt("student_id"),
                    student_name = o.optString("student_name"),
                    class_name = o.optString("class_name"),
                    subject = o.optString("subject"),
                    ca1 = o.optInt("ca1"),
                    ca2 = o.optInt("ca2"),
                    exam = o.optInt("exam"),
                    total = o.optInt("total"),
                    grade = WaecGrade(
                        grade_letter = o.optString("grade_letter"),
                        remark = o.optString("remark"),
                        is_pass_grade = o.optBoolean("is_pass_grade"),
                    ),
                    term = o.optString("term"),
                    session = o.optString("session"),
                )
            }
            val fArr = root.optJSONArray("fees") ?: JSONArray()
            val fees = (0 until fArr.length()).mapNotNull { i ->
                val o = fArr.optJSONObject(i) ?: return@mapNotNull null
                InvoiceRecord(
                    id = o.optInt("id"),
                    ref = o.optString("ref"),
                    student_id = o.optInt("student_id"),
                    student_name = o.optString("student_name"),
                    class_name = o.optString("class_name"),
                    term = o.optString("term"),
                    session = o.optString("session"),
                    total_amount = o.optDouble("total_amount"),
                    amount_paid = o.optDouble("amount_paid"),
                    outstanding = o.optDouble("outstanding"),
                    status = o.optString("status"),
                    due_date = o.optString("due_date"),
                )
            }
            val aArr = root.optJSONArray("announcements") ?: JSONArray()
            val announcements = (0 until aArr.length()).mapNotNull { i ->
                val o = aArr.optJSONObject(i) ?: return@mapNotNull null
                AnnouncementItem(
                    id = o.optInt("id"),
                    title = o.optString("title"),
                    body = o.optString("body"),
                    audience = o.optString("audience"),
                    author = o.optString("author"),
                    date = o.optString("date"),
                    isRead = o.optBoolean("isRead"),
                )
            }
            val tArr = root.optJSONArray("tenants") ?: JSONArray()
            val tenants = (0 until tArr.length()).mapNotNull { i ->
                val o = tArr.optJSONObject(i) ?: return@mapNotNull null
                TenantInfo(
                    id = o.optInt("id"),
                    name = o.optString("name"),
                    subdomain = o.optString("subdomain"),
                    address = o.optString("address"),
                    current_session = o.optString("current_session"),
                    current_term = o.optString("current_term"),
                    students_capacity = o.optInt("students_capacity"),
                    status = o.optString("status", "active"),
                )
            }

            val savedAt = root.optLong("savedAt", 0L).takeIf { it > 0L }
            _uiState.update {
                it.copy(
                    user = user,
                    tenant = tenant,
                    stats = stats,
                    students = students,
                    staffDirectory = staffDir,
                    timetable = timetable,
                    examTimetable = exams,
                    calendarEvents = events,
                    scores = scores,
                    fees = fees,
                    announcements = announcements,
                    tenants = tenants,
                    isOfflineMode = true,
                    lastSyncedAtMillis = savedAt,
                    timetableRemindersEnabled = sessionStore.timetableRemindersEnabled,
                )
            }
            true
        }.getOrDefault(false)
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun clearAuthError() {
        _uiState.update { it.copy(authError = null, authNotice = null) }
    }
}
