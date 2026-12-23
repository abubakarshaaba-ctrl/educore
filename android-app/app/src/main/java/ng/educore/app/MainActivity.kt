package ng.educore.app

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import ng.educore.app.core.designsystem.theme.EduCoreTheme
import ng.educore.app.core.notifications.NotificationHelper
import ng.educore.app.ui.AppViewModel
import ng.educore.app.ui.navigation.EduCoreAppShell
import ng.educore.app.ui.screens.LoginScreen
import ng.educore.app.ui.screens.SplashScreen

class MainActivity : ComponentActivity() {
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
                onResult = { /* User preference respected */ },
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

            EduCoreTheme(darkTheme = resolvedDark) {
                when {
                    state.showSplash -> SplashScreen()
                    state.user == null -> LoginScreen(
                        isLoading = state.isLoading,
                        errorMessage = state.authError,
                        darkTheme = resolvedDark,
                        onToggleTheme = { vm.toggleDarkTheme(resolvedDark) },
                        onClearError = vm::clearAuthError,
                        onSignIn = vm::signIn,
                    )
                    else -> EduCoreAppShell(
                        state = state,
                        darkTheme = resolvedDark,
                        onToggleTheme = { vm.toggleDarkTheme(resolvedDark) },
                        onRefresh = vm::refresh,
                        onToggleClockIn = vm::toggleClockIn,
                        onMarkAttendance = vm::setAttendanceMark,
                        onSaveAttendance = vm::saveAttendance,
                        onEnrollStudent = vm::enrollStudent,
                        onRecordScore = vm::recordScore,
                        onPayInvoice = vm::payInvoice,
                        onUpdateAdmissionStatus = vm::updateAdmissionStatus,
                        onPublishAnnouncement = vm::publishAnnouncement,
                        onEstimatePricing = vm::estimatePricing,
                        onMarkNotificationRead = vm::markNotificationRead,
                        onMarkAllNotificationsRead = vm::markAllNotificationsRead,
                        onConsumePendingTargetTab = vm::consumePendingTargetTab,
                        onClearToast = vm::clearToast,
                        onSignOut = vm::signOut,
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        val targetTab = intent?.getStringExtra(NotificationHelper.EXTRA_TARGET_TAB)
        if (!targetTab.isNullOrBlank()) {
            vm.setPendingTargetTab(targetTab)
            intent.removeExtra(NotificationHelper.EXTRA_TARGET_TAB)
        }
    }
}

