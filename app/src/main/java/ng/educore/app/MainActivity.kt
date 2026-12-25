package ng.educore.app

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import ng.educore.app.core.designsystem.theme.EduCoreTheme
import ng.educore.app.core.network.SessionStore
import ng.educore.app.core.notifications.NotificationHelper
import ng.educore.app.ui.AppViewModel
import ng.educore.app.ui.navigation.EduCoreAppShell
import ng.educore.app.ui.portalRole
import ng.educore.app.ui.screens.ContactInquiryScreen
import ng.educore.app.ui.screens.LegalInfoScreen
import ng.educore.app.ui.screens.LoginScreen
import ng.educore.app.ui.screens.PublicApplyScreen
import ng.educore.app.ui.screens.SplashScreen

class MainActivity : FragmentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NotificationHelper.createChannels(this)
        handleNotificationIntent(intent)
        enableEdgeToEdge()
        setContent {
            val state by vm.uiState.collectAsState()
            val resolvedDark = state.darkTheme ?: isSystemInDarkTheme()
            var askedPermission by remember { mutableStateOf(false) }

            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission(),
                onResult = { granted ->
                    if (granted) {
                        vm.registerFcmTokenIfAvailable(this@MainActivity)
                    }
                },
            )

            LaunchedEffect(state.user?.id) {
                if (state.user != null) {
                    vm.registerFcmTokenIfAvailable(this@MainActivity)
                    if (!askedPermission &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !NotificationHelper.hasNotificationPermission(this@MainActivity)
                    ) {
                        askedPermission = true
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }

            LaunchedEffect(state.launchCheckoutUrl) {
                val url = state.launchCheckoutUrl
                if (!url.isNullOrBlank()) {
                    runCatching {
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    }
                    vm.consumeCheckoutUrl()
                }
            }

            var publicScreen by remember { mutableStateOf<String?>(null) }
            BackHandler(enabled = state.user == null && publicScreen != null) {
                publicScreen = null
            }

            EduCoreTheme(darkTheme = resolvedDark) {
                when {
                    state.showSplash -> SplashScreen()
                    state.user == null -> when (publicScreen) {
                        "apply" -> Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                            PublicApplyScreen(
                                state = state,
                                onLoadClasses = vm::loadPublicClasses,
                                onSubmit = vm::submitPublicApplication,
                                onClearFeedback = vm::clearPublicFeedback,
                                onBack = { publicScreen = null },
                            )
                        }
                        "contact" -> Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                            ContactInquiryScreen(
                                state = state,
                                onSubmit = vm::submitPublicContact,
                                onClearFeedback = vm::clearPublicFeedback,
                                onBack = { publicScreen = null },
                            )
                        }
                        "privacy" -> Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                            LegalInfoScreen(isTerms = false, onBack = { publicScreen = null })
                        }
                        "terms" -> Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                            LegalInfoScreen(isTerms = true, onBack = { publicScreen = null })
                        }
                        else -> LoginScreen(
                            isLoading = state.isLoading,
                            errorMessage = state.authError,
                            noticeMessage = state.authNotice,
                            darkTheme = resolvedDark,
                            onToggleTheme = { vm.toggleDarkTheme(resolvedDark) },
                            onClearError = vm::clearAuthError,
                            onSignIn = vm::signIn,
                            onForgotPassword = vm::forgotPassword,
                            onOpenPublicScreen = { publicScreen = it },
                            biometricCapability = state.biometricCapability,
                            biometricEnrollment = state.biometricEnrollment,
                            onBiometricSignIn = { vm.triggerBiometricLogin(this@MainActivity) },
                            onClearBiometricAccount = vm::removeSavedBiometricAccount,
                        )
                    }
                    else -> EduCoreAppShell(
                        state = state,
                        darkTheme = resolvedDark,
                        onToggleTheme = { vm.toggleDarkTheme(resolvedDark) },
                        onRefresh = vm::refresh,
                        onRefreshQuietly = vm::refreshQuietly,
                        onToggleClockIn = vm::toggleClockIn,
                        onClockInStaff = vm::clockInStaff,
                        onClockInForFriend = vm::clockInForFriend,
                        onClockOutStaff = vm::clockOutStaff,
                        onLoadStaffAttendance = vm::loadStaffAttendance,
                        onMarkAttendance = vm::setAttendanceMark,
                        onMarkAttendanceSession = vm::setAttendanceSessionMark,
                        onMarkAllAttendance = vm::markAllAttendance,
                        onMarkAllAttendanceSession = vm::markAllAttendanceSession,
                        onLoadAttendanceClassDate = vm::loadAttendanceForClassAndDate,
                        onLoadAttendanceDate = vm::loadAttendanceForDate,
                        onSelectAttendanceSession = vm::selectAttendanceSession,
                        onSaveAttendance = vm::saveAttendance,
                        onEnrollStudent = vm::enrollStudent,
                        onSelectScoreAssignment = vm::selectScoreAssignment,
                        onRecordScore = vm::recordScore,
                        onPayInvoice = vm::payInvoice,
                        onVerifyPendingFeePayment = { vm.verifyPendingFeePayment() },
                        onClearPendingFeeCheckout = { vm.clearPendingCheckout("fee") },
                        onCreateSubscriptionInvoice = vm::createSubscriptionInvoice,
                        onCheckoutSubscriptionInvoice = vm::checkoutSubscriptionInvoice,
                        onSubmitSubscriptionBankTransfer = vm::submitSubscriptionBankTransfer,
                        onVerifyPendingSubscription = { vm.verifyPendingSubscriptionPayment() },
                        onClearPendingSubscription = { vm.clearPendingCheckout("subscription") },
                        onUpdateAdmissionStatus = vm::updateAdmissionStatus,
                        onPublishAnnouncement = vm::publishAnnouncement,
                        onMarkNoticeRead = vm::markNoticeRead,
                        onMarkAllNoticesRead = vm::markAllNoticesRead,
                        onMarkMessageRead = vm::markMessageRead,
                        onMarkAllMessagesRead = vm::markAllMessagesRead,
                        onReplyMessage = vm::replyToMessage,
                        onSendReplyAttachment = vm::sendMessageReplyAttachment,
                        onEstimatePricing = vm::estimatePricing,
                        onMarkNotificationRead = vm::markNotificationRead,
                        onMarkAllNotificationsRead = vm::markAllNotificationsRead,
                        onOpenChatThread = vm::openChatThread,
                        onCloseChatThread = vm::closeChatThread,
                        onCreateChatThread = vm::createChatThread,
                        onSendChatMessage = vm::sendChatMessage,
                        onLoadPublicClasses = vm::loadPublicClasses,
                        onSubmitPublicApplication = vm::submitPublicApplication,
                        onSubmitPublicContact = vm::submitPublicContact,
                        onClearPublicFeedback = vm::clearPublicFeedback,
                        onCheckServerHealth = vm::checkServerHealth,
                        onConsumePendingTargetTab = vm::consumePendingTargetTab,
                        onNotificationPermissionGranted = { vm.registerFcmTokenIfAvailable(this@MainActivity) },
                        onClearToast = vm::clearToast,
                        onSignOut = {
                            publicScreen = null
                            vm.signOut()
                        },
                        onSelectParentChild = vm::selectParentChild,
                        onSelectParentPeriod = vm::selectParentPeriod,
                        onCheckFeeInvoiceStatus = vm::checkFeeInvoiceStatus,
                        onCheckSubscriptionInvoiceStatus = vm::checkSubscriptionInvoiceStatus,
                        onCreateCalendarEvent = vm::createCalendarEvent,
                        onUpdateAgentProfile = vm::updateAgentProfile,
                        onUpdateAgentPassword = vm::updateAgentPassword,
                        onSendAgentChatAttachment = vm::sendAgentChatAttachment,
                        hasSessionBiometricCredentials = vm.hasSessionBiometricCredentials(),
                        onEnrollBiometricFromSettings = { vm.enrollBiometricWithSessionCredentials(this@MainActivity) },
                        onVerifyAndEnrollBiometric = { loginId, password, onVerified ->
                            vm.verifyPasswordAndEnrollBiometric(this@MainActivity, loginId, password, onVerified)
                        },
                        onDisableBiometric = vm::disableBiometricLogin,
                        onClearBiometricPasswordError = vm::clearBiometricPasswordError,
                        onConfirmBiometricPrompt = { vm.enrollBiometricWithSessionCredentials(this@MainActivity) },
                        onDismissBiometricPrompt = vm::dismissBiometricEnrollPrompt,
                        onCreateAdminStaff = vm::createAdminStaff,
                        onCreateAdminSubject = vm::createAdminSubject,
                        onCreateAdminClass = vm::createAdminClass,
                        onSendStaffChatMessage = vm::sendStaffChatMessage,
                        onSendStaffChatAttachment = vm::sendStaffChatAttachment,
                        onRefreshStaffChatRoom = vm::refreshStaffChatRoom,
                        onSearchStaffColleagues = vm::searchStaffColleagues,
                        onSaveStaffAttendanceSettings = vm::updateStaffAttendanceSettings,
                        onSubmitSupportTicket = vm::submitPublicContact,
                        onCreatePlatformAgent = vm::createPlatformAgent,
                        onUpdatePlatformAgent = vm::updatePlatformAgent,
                        onMarkPlatformAgentPayout = vm::markPlatformAgentPayout,
                        onCreatePlatformTenant = vm::createPlatformTenant,
                        onUpdatePlatformTenant = vm::updatePlatformTenant,
                        onDeletePlatformTenant = vm::deletePlatformTenant,
                        onUpdateAdminStudent = vm::updateAdminStudent,
                        onUpdateAdminStaff = vm::updateAdminStaff,
                        onUpdateAdminClass = vm::updateAdminClass,
                        onUpdateAdminSubject = vm::updateAdminSubject,
                        onRefreshAttendanceQr = vm::loadAdminAttendanceQr,
                        onSyncOfflineDrafts = vm::syncOfflineDrafts,
                        onDismissUpdate = vm::dismissAppUpdate,
                        onUpdateProfilePassword = vm::updateProfilePassword,
                        onRefreshPayslips = vm::loadStaffPayslips,
                        onRecordBulkScores = vm::recordBulkScores,
                        onToggleTimetableReminders = vm::toggleTimetableReminders,
                        onSendFeeReminder = vm::sendDebtorInAppReminder,
                        onSendDirectMessage = vm::sendDirectMessage,
                        onSendDirectAttachment = vm::sendDirectMessageAttachment,
                        onLoadMessageRecipients = vm::loadMessageRecipients,
                        onCreateAdmission = vm::createAdminAdmission,
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.setAppInForeground(true)
        vm.refreshBiometricStatus()
        vm.verifyPendingPaymentsOnResume()
        vm.syncFcmTokenIfNeeded(this)
        vm.refreshQuietly()
    }

    override fun onPause() {
        super.onPause()
        vm.setAppInForeground(false)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        val cachedRole = vm.uiState.value.user?.portalRole()?.takeIf { it.isNotBlank() }
            ?: SessionStore(this).lastPortalRole.orEmpty()
        val (targetTab, targetThreadId) = NotificationHelper.extractNotificationTarget(intent, cachedRole)
        if (!targetTab.isNullOrBlank() || targetThreadId != null) {
            vm.setPendingTargetTab(targetTab ?: "notifications", targetThreadId)
            intent?.removeExtra(NotificationHelper.EXTRA_TARGET_TAB)
            intent?.removeExtra(NotificationHelper.EXTRA_TARGET_THREAD_ID)
            listOf(
                "type",
                "event",
                "channel",
                "target_tab",
                "tab",
                "chat_type",
                "thread_type",
                "scope",
                "thread_id",
                "chat_thread_id",
                "agent_id",
            ).forEach { intent?.removeExtra(it) }
        }
        val uri = intent?.data
        if (uri != null && uri.scheme == "educore" && uri.host == "payment") {
            val type = uri.getQueryParameter("type")
            val ref = uri.getQueryParameter("reference") ?: uri.getQueryParameter("trxref")
            vm.handlePaymentReturnUri(type, ref)
            vm.setPendingTargetTab(if (type == "subscription") "billing" else "payments")
            intent.data = null
        }
    }
}
