package online.educoreng.educore.presentation

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.ReportDrawnWhen
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import online.educoreng.educore.core.designsystem.theme.EduCoreColors
import online.educoreng.educore.core.designsystem.theme.EduCoreTheme

@Composable
fun EduCoreFoundationApp(viewModel: MainViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val view = LocalView.current
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    ReportDrawnWhen { state.phase != AppPhase.STARTING }

    LaunchedEffect(state.phase) {
        if (
            state.phase == AppPhase.READY &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(state.message) {
        state.message?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.consumeMessage()
        }
    }

    LaunchedEffect(state.portalUrl) {
        state.portalUrl?.let { url ->
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            }.onFailure {
                snackbarHostState.showSnackbar("No browser is available to open this workspace.")
            }
            viewModel.consumePortalUrl()
        }
    }

    val preferences = remember(context) { context.getSharedPreferences("educore_appearance", android.content.Context.MODE_PRIVATE) }
    var appearance by remember { mutableStateOf(preferences.getString("mode", "System") ?: "System") }
    val dark = when (appearance) { "Dark" -> true; "Light" -> false; else -> isSystemInDarkTheme() }
    var parentDrawerVisible by remember { mutableStateOf(false) }
    val parentReady = state.phase == AppPhase.READY && state.session?.let(ShellNavigationPolicy::isParent) == true
    DisposableEffect(parentReady, view) {
        val controller = (context as? Activity)?.window?.let { WindowCompat.getInsetsController(it, view) }
        val previousNavAppearance = controller?.isAppearanceLightNavigationBars
        onDispose {
            if (parentReady && previousNavAppearance != null) {
                controller?.isAppearanceLightNavigationBars = previousNavAppearance
            }
        }
    }
    SideEffect {
        (context as? Activity)?.window?.let { window ->
            val bars = WindowCompat.getInsetsController(window, view)
            bars.isAppearanceLightStatusBars = !dark && !(parentReady && parentDrawerVisible)
            if (parentReady) bars.isAppearanceLightNavigationBars = !dark && !parentDrawerVisible
        }
    }
    EduCoreTheme(darkTheme = dark) {
        Box(
            modifier = Modifier.fillMaxSize().background(androidx.compose.material3.MaterialTheme.colorScheme.background),
        ) {
            when (state.phase) {
                // Deliberately render only the app background while the encrypted
                // session is restored. There is no custom branded splash page.
                AppPhase.STARTING -> Box(Modifier.fillMaxSize())
                AppPhase.SIGNED_OUT -> AuthenticationScreen(
                    state = state,
                    onLogin = viewModel::login,
                    onForgotPassword = viewModel::showForgotPassword,
                    onRequestReset = viewModel::requestPasswordReset,
                    onBackToLogin = viewModel::showLogin,
                    appearance = appearance,
                    onAppearance = { appearance = it; preferences.edit().putString("mode", it).apply() },
                )
                AppPhase.BLOCKED -> AccessBlockedScreen(
                    session = requireNotNull(state.session),
                    busy = state.isBusy,
                    online = state.isOnline,
                    onRetry = viewModel::retryBootstrap,
                    onLogout = viewModel::logout,
                )
                AppPhase.READY -> AuthorizedShell(
                    session = requireNotNull(state.session),
                    online = state.isOnline,
                    busy = state.isBusy,
                    dashboard = state.dashboard,
                    appearance = appearance,
                    onAppearance = { appearance = it; preferences.edit().putString("mode", it).apply() },
                    snackbarHostState = snackbarHostState,
                    onRefresh = viewModel::retryBootstrap,
                    onRefreshDashboard = viewModel::retryDashboard,
                    onOpenWebModule = viewModel::openWebModule,
                    onLogout = viewModel::logout,
                    onParentDrawerVisibility = { parentDrawerVisible = it },
                )
            }
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 16.dp, vertical = 88.dp),
            )
        }
    }
}

