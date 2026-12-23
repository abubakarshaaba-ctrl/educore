package online.educoreng.educore.presentation

import android.os.Build
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import online.educoreng.educore.notification.SchoolPush
import com.google.firebase.messaging.FirebaseMessaging
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import online.educoreng.educore.core.common.AppResult
import online.educoreng.educore.core.common.AppError
import online.educoreng.educore.core.data.connectivity.ConnectivityMonitor
import online.educoreng.educore.core.data.repository.SessionRepository
import online.educoreng.educore.core.data.repository.DashboardRepository
import online.educoreng.educore.core.data.repository.CommunicationRepository
import online.educoreng.educore.core.model.SessionSnapshot
import online.educoreng.educore.sync.OfflineSyncCoordinator

@HiltViewModel
class MainViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val sessionRepository: SessionRepository,
    private val dashboardRepository: DashboardRepository,
    private val communicationRepository: CommunicationRepository,
    connectivityMonitor: ConnectivityMonitor,
    private val syncCoordinator: OfflineSyncCoordinator,
) : ViewModel() {
    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            connectivityMonitor.isOnline.collect { online ->
                _uiState.update { it.copy(isOnline = online) }
                if (online) syncCoordinator.schedule()
            }
        }
        restoreSession()
    }

    fun login(loginId: String, password: String, parent: Boolean) {
        if (_uiState.value.isBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, message = null, fieldErrors = emptyMap()) }
            when (val result = sessionRepository.login(loginId, password, deviceName())) {
                is AppResult.Success -> {
                    if (parent == ShellNavigationPolicy.isParent(result.value)) {
                        showSession(result.value)
                    } else {
                        sessionRepository.logout()
                        _uiState.update { it.copy(isBusy = false, message = "Select the matching account type and sign in again.") }
                    }
                }
                is AppResult.Failure -> _uiState.update {
                    it.copy(
                        phase = AppPhase.SIGNED_OUT,
                        isBusy = false,
                        message = result.error.userMessage,
                        fieldErrors = result.error.fieldErrors(),
                    )
                }
            }
        }
    }

    fun showForgotPassword() {
        if (_uiState.value.isBusy) return
        _uiState.update {
            it.copy(
                authMode = AuthMode.FORGOT_PASSWORD,
                message = null,
                fieldErrors = emptyMap(),
            )
        }
    }

    fun showLogin() {
        if (_uiState.value.isBusy) return
        _uiState.update {
            it.copy(
                authMode = AuthMode.LOGIN,
                message = null,
                fieldErrors = emptyMap(),
            )
        }
    }

    fun requestPasswordReset(email: String) {
        if (_uiState.value.isBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, message = null, fieldErrors = emptyMap()) }
            when (val result = sessionRepository.requestPasswordReset(email)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        authMode = AuthMode.LOGIN,
                        isBusy = false,
                        message = result.value,
                    )
                }
                is AppResult.Failure -> _uiState.update {
                    it.copy(
                        isBusy = false,
                        message = result.error.userMessage,
                        fieldErrors = result.error.fieldErrors(),
                    )
                }
            }
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    fun openWebModule(path: String) {
        if (_uiState.value.session?.let(ShellNavigationPolicy::isParent) == true) return
        if (_uiState.value.isBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, message = null) }
            when (val result = sessionRepository.createPortalSession(path)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(isBusy = false, portalUrl = result.value)
                }
                is AppResult.Failure -> _uiState.update {
                    it.copy(isBusy = false, message = result.error.userMessage)
                }
            }
        }
    }

    fun consumePortalUrl() {
        _uiState.update { it.copy(portalUrl = null) }
    }

    fun retryBootstrap() {
        if (_uiState.value.isBusy || !sessionRepository.hasStoredToken()) return
        refreshSession()
    }

    fun retryDashboard() {
        if (_uiState.value.dashboard.isLoading || _uiState.value.phase != AppPhase.READY) return
        loadDashboard()
        _uiState.value.session?.let(::loadStaffPhoto)
    }

    fun logout() {
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true, message = null) }
        SchoolPush.bind(context, null)
        viewModelScope.launch {
            // Do not block local sign-out on Firebase availability.
            val cachedToken = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    com.google.android.gms.tasks.Tasks.await(
                        FirebaseMessaging.getInstance().token, 3, java.util.concurrent.TimeUnit.SECONDS,
                    )
                }.getOrNull()
            }
            if (!cachedToken.isNullOrBlank()) {
                kotlinx.coroutines.withTimeoutOrNull(3000) { communicationRepository.unregisterPushToken(cachedToken) }
            }
            sessionRepository.logout()
            _uiState.value = AppUiState(phase = AppPhase.SIGNED_OUT, isOnline = _uiState.value.isOnline)
        }
    }

    private fun restoreSession() {
        viewModelScope.launch {
            if (!sessionRepository.hasStoredToken()) {
                SchoolPush.bind(context, null)
                _uiState.update { it.copy(phase = AppPhase.SIGNED_OUT) }
                return@launch
            }

            val cached = sessionRepository.session.first()
            if (cached != null && !ShellNavigationPolicy.allowsNativeSchoolSession(cached)) {
                showSession(cached)
                return@launch
            }
            if (cached != null) showSession(cached)
            refreshSession(cached)
        }
    }

    private fun refreshSession(cached: SessionSnapshot? = _uiState.value.session) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, message = null) }
            when (val result = sessionRepository.refresh()) {
                is AppResult.Success -> showSession(result.value)
                is AppResult.Failure -> if (result.error.requiresFreshSignIn()) {
                    SchoolPush.bind(context, null)
                    sessionRepository.logout()
                    _uiState.update {
                        it.copy(
                            phase = AppPhase.SIGNED_OUT,
                            session = null,
                            isBusy = false,
                            message = result.error.userMessage,
                        )
                    }
                } else if (cached != null) {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            message = result.error.userMessage,
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            phase = AppPhase.SIGNED_OUT,
                            isBusy = false,
                            message = result.error.userMessage,
                        )
                    }
                }
            }
        }
    }

    private suspend fun showSession(session: SessionSnapshot) {
        if (!ShellNavigationPolicy.allowsNativeSchoolSession(session)) {
            SchoolPush.bind(context, null)
            sessionRepository.logout()
            _uiState.value = AppUiState(
                phase = AppPhase.SIGNED_OUT,
                isOnline = _uiState.value.isOnline,
                message = "Use the appropriate account portal or sign in on educoreng.online.",
            )
            return
        }
        _uiState.update {
            it.copy(
                phase = if (session.access.allowed) AppPhase.READY else AppPhase.BLOCKED,
                session = session,
                isBusy = false,
                fieldErrors = emptyMap(),
                message = if (session.access.allowed && session.access.severity == "warning") {
                    session.access.message
                } else {
                    null
                },
            )
        }
        SchoolPush.bind(context, session)
        if (session.access.allowed) {
            loadDashboard()
            loadStaffPhoto(session)
        }
    }

    private fun loadStaffPhoto(session: SessionSnapshot) {
        if (session.user.portal !in setOf("admin", "staff")) {
            _uiState.update { it.copy(dashboard = it.dashboard.copy(staffPhoto = null)) }
            return
        }
        viewModelScope.launch {
            when (val result = dashboardRepository.loadStaffPhoto()) {
                is AppResult.Success -> _uiState.update {
                    it.copy(dashboard = it.dashboard.copy(staffPhoto = result.value))
                }
                is AppResult.Failure -> Unit // A missing/unavailable photo falls back to the standard avatar.
            }
        }
    }

    private fun loadDashboard() {
        if (_uiState.value.dashboard.isLoading) return
        _uiState.update {
            it.copy(dashboard = it.dashboard.copy(isLoading = true, errorMessage = null))
        }
        viewModelScope.launch {
            when (val result = dashboardRepository.load()) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        dashboard = it.dashboard.copy(
                            snapshot = result.value,
                            isLoading = false,
                            errorMessage = null,
                        ),
                    )
                }
                is AppResult.Failure -> _uiState.update {
                    it.copy(
                        dashboard = it.dashboard.copy(
                            isLoading = false,
                            errorMessage = result.error.userMessage,
                        ),
                    )
                }
            }
        }
    }

    private fun deviceName(): String = "${Build.MANUFACTURER} ${Build.MODEL}".trim()

    private fun AppError.requiresFreshSignIn(): Boolean = when (this) {
        is AppError.Unauthenticated,
        is AppError.Forbidden,
        is AppError.SubscriptionRestricted -> true
        else -> false
    }

    private fun AppError.fieldErrors(): Map<String, String> =
        (this as? AppError.Validation)
            ?.fieldErrors
            .orEmpty()
            .mapValues { (_, messages) -> messages.firstOrNull().orEmpty() }
            .filterValues(String::isNotBlank)
}

