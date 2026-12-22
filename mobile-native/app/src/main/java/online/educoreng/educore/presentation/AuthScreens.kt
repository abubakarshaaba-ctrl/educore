package online.educoreng.educore.presentation

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.res.painterResource
import androidx.compose.runtime.key
import androidx.compose.runtime.LaunchedEffect
import online.educoreng.educore.R
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import online.educoreng.educore.core.designsystem.component.EduCoreInfoBanner
import online.educoreng.educore.core.designsystem.component.EduCoreOfflineBanner
import online.educoreng.educore.core.designsystem.component.EduCorePrimaryButton
import online.educoreng.educore.core.designsystem.component.EduCoreSecondaryButton
import online.educoreng.educore.core.designsystem.component.EduCoreTextButton
import online.educoreng.educore.core.designsystem.component.EduCoreTextField
import online.educoreng.educore.core.designsystem.theme.EduCoreColors
import online.educoreng.educore.core.designsystem.theme.EduCoreElevation
import online.educoreng.educore.core.designsystem.theme.EduCoreSizes
import online.educoreng.educore.core.designsystem.theme.EduCoreSpacing
import online.educoreng.educore.core.model.SessionSnapshot

@Composable
internal fun AuthenticationScreen(
    state: AppUiState,
    onLogin: (String, String, Boolean) -> Unit,
    onForgotPassword: () -> Unit,
    onRequestReset: (String) -> Unit,
    onBackToLogin: () -> Unit,
    appearance: String,
    onAppearance: (String) -> Unit,
) {
    var portal by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    val notificationTarget by online.educoreng.educore.notification.NotificationDeepLinkStore.pending.collectAsStateWithLifecycle()
    LaunchedEffect(notificationTarget, portal) {
        if (portal.isEmpty()) {
            val type = notificationTarget?.type.orEmpty()
            if (type.startsWith("admin_agent_")) portal = "Superadmin"
            else if (type.startsWith("agent_")) portal = "Agent"
        }
    }
    if (portal.isNotEmpty()) {
        AgentWorkspace(admin = portal == "Superadmin", onExit = { online.educoreng.educore.notification.NotificationDeepLinkStore.consume(); portal = "" },
            appearance = appearance, onAppearance = onAppearance)
        return
    }
    PortalAuthFrame(appearance, onAppearance, screenKey = state.authMode.name) {
        if (!state.isOnline) EduCoreOfflineBanner(message = "Connect to the internet to sign in.")
        when (state.authMode) {
            AuthMode.LOGIN -> LoginForm(state, onLogin, onForgotPassword, onPortal = { portal = it })
            AuthMode.FORGOT_PASSWORD -> ForgotPasswordForm(state, onRequestReset, onBackToLogin)
        }
    }
}

@Composable
internal fun PortalAuthFrame(
    appearance: String,
    onAppearance: (String) -> Unit,
    screenKey: String = "login",
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    // A new auth route owns its own scroll state; switching forms never pans the old page.
    key(screenKey) {
        BoxWithConstraints(
            Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.safeDrawing).imePadding()
        ) {
            val compact = maxHeight < 580.dp
            val wide = maxWidth >= 800.dp && !compact
            val pageContent: @Composable (Modifier) -> Unit = { modifier ->
                Column(modifier.widthIn(max = 500.dp).fillMaxWidth().padding(horizontal = 24.dp, vertical = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
            }
            val brand: @Composable (Modifier) -> Unit = { modifier ->
                Box(modifier.background(Brush.verticalGradient(listOf(EduCoreColors.Navy900, EduCoreColors.Navy800)))) {
                    Canvas(Modifier.matchParentSize()) {
                        listOf(.42f, .66f, .94f).forEach { radius ->
                            drawCircle(EduCoreColors.Gold400.copy(alpha = .16f), radius = size.height * radius,
                                center = Offset(size.width * .94f, size.height * .04f), style = Stroke(1.dp.toPx()))
                        }
                        drawLine(EduCoreColors.Gold400, Offset(0f, size.height - 2.dp.toPx()),
                            Offset(size.width, size.height - 2.dp.toPx()), 2.dp.toPx())
                    }
                    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = if (compact) 16.dp else 26.dp),
                        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 20.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Spacer(Modifier.weight(1f))
                            AppearanceMenu(appearance, onAppearance, onDark = true)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Surface(shape = RoundedCornerShape(16.dp), color = Color.White.copy(alpha = .09f),
                                modifier = Modifier.size(if (compact) 46.dp else 66.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = .2f))) {
                                Image(painterResource(R.drawable.ic_educore_mark), "EduCoreNG logo", Modifier.padding(7.dp))
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("EduCoreNG", style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White, fontWeight = FontWeight.SemiBold)
                                Text("School management & partnerships", color = Color.White.copy(alpha = .78f),
                                    style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
            if (wide) {
                Row(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(Modifier.weight(1f), shape = RoundedCornerShape(18.dp)) { brand(Modifier.fillMaxWidth().heightIn(min = 300.dp)) }
                    pageContent(Modifier.weight(1f))
                }
            } else {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    brand(Modifier.fillMaxWidth())
                    pageContent(Modifier)
                }
            }
        }
    }
}

@Composable
private fun LoginForm(state: AppUiState, onLogin: (String, String, Boolean) -> Unit,
                      onForgotPassword: () -> Unit, onPortal: (String) -> Unit) {
    var schoolPortal by remember { mutableStateOf("Staff") }
    var loginId by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var attempted by remember { mutableStateOf(false) }
    Text("Sign in", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
    Text("Choose your account", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Row(Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("Staff", "Parent", "Agent").forEach { label ->
                val selected = label == schoolPortal
                Surface(
                    onClick = {
                        if (label == "Agent") onPortal(label)
                        else if (!selected) {
                            schoolPortal = label
                            password = ""
                            loginId = ""
                            attempted = false
                            passwordVisible = false
                        }
                    },
                    enabled = !state.isBusy, modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp),
                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                ) {
                    Box(Modifier.padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
                        Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
        }
    }
    val keyboard = LocalSoftwareKeyboardController.current
    val canSubmit = state.isOnline && !state.isBusy
    val submit = {
        if (canSubmit) {
            attempted = true
            if (loginId.isNotBlank() && password.isNotBlank()) {
                keyboard?.hide()
                onLogin(loginId.trim(), password, schoolPortal == "Parent")
            }
        }
    }
    Text(schoolPortal, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    EduCoreTextField(value = loginId, onValueChange = { loginId = it }, label = if (schoolPortal == "Parent") "Parent email or login ID" else "Staff ID / Login ID",
        modifier = Modifier.fillMaxWidth(), enabled = !state.isBusy,
        error = if (attempted && loginId.isBlank()) "Enter your login ID." else state.fieldErrors["login_id"],
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Next),
        leadingIcon = { Icon(Icons.Default.Person, null) })
    EduCoreTextField(value = password, onValueChange = { password = it }, label = "Password",
        modifier = Modifier.fillMaxWidth(), enabled = !state.isBusy,
        error = if (attempted && password.isBlank()) "Enter your password." else state.fieldErrors["password"],
        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { submit() }),
        leadingIcon = { Icon(Icons.Default.Lock, null) },
        trailingIcon = {
            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                Icon(if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    if (passwordVisible) "Hide password" else "Show password")
            }
        })
    PortalPrimaryButton(if (state.isBusy) "Signing in…" else "Sign in", submit, canSubmit)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        EduCoreTextButton("Forgot password?", onForgotPassword, enabled = !state.isBusy)
    }
    if (schoolPortal == "Parent") {
        val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
        EduCoreTextButton("Use a separate parent portal account", {
            runCatching { uriHandler.openUri("https://educoreng.online/portal/login") }
        }, enabled = !state.isBusy)
    }
    androidx.compose.material3.HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        EduCoreTextButton("Super Admin sign-in", { onPortal("Superadmin") }, enabled = !state.isBusy)
    }
}

@Composable
private fun ForgotPasswordForm(
    state: AppUiState,
    onRequestReset: (String) -> Unit,
    onBackToLogin: () -> Unit,
) {
    var email by remember { mutableStateOf("") }
    val canReset = state.isOnline && !state.isBusy && email.isNotBlank()
    val reset = { if (canReset) onRequestReset(email.trim()) }

    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBackToLogin, enabled = !state.isBusy) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to sign in")
        }
        Text("Reset password", style = MaterialTheme.typography.headlineSmall)
    }
    Spacer(Modifier.height(EduCoreSpacing.Sm))
    EduCoreInfoBanner("Enter the email address registered with your EduCoreNG account.")
    Spacer(Modifier.height(EduCoreSpacing.Xl))
    EduCoreTextField(
        value = email,
        onValueChange = { email = it },
        label = "Email address",
        modifier = Modifier.fillMaxWidth(),
        enabled = !state.isBusy,
        error = state.fieldErrors["email"],
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { reset() }),
        leadingIcon = {
            Icon(Icons.Default.Email, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        },
    )
    Spacer(Modifier.height(EduCoreSpacing.Xl))
    EduCorePrimaryButton(
        text = "Send reset link",
        onClick = reset,
        modifier = Modifier.fillMaxWidth(),
        enabled = canReset,
        loading = state.isBusy,
    )
    EduCoreTextButton(
        text = "Back to sign in",
        onClick = onBackToLogin,
        modifier = Modifier.fillMaxWidth(),
        enabled = !state.isBusy,
    )
}

@Composable
internal fun AccessBlockedScreen(
    session: SessionSnapshot,
    busy: Boolean,
    online: Boolean,
    onRetry: () -> Unit,
    onLogout: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(EduCoreSpacing.Xxl),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = EduCoreElevation.Raised),
        ) {
            Column(
                modifier = Modifier.padding(EduCoreSpacing.Xxl),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = EduCoreColors.Warning100,
                    contentColor = EduCoreColors.Warning700,
                ) {
                    Icon(
                        Icons.Default.Lock,
                        contentDescription = null,
                        modifier = Modifier.padding(EduCoreSpacing.Lg).size(EduCoreSizes.LargeIcon),
                    )
                }
                Spacer(Modifier.height(EduCoreSpacing.Lg))
                Text(session.school.name, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                Spacer(Modifier.height(EduCoreSpacing.Sm))
                Text(session.access.message, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(EduCoreSpacing.Xl))
                EduCorePrimaryButton(
                    text = "Check again",
                    onClick = onRetry,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = online,
                    loading = busy,
                    leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null) },
                )
                Spacer(Modifier.height(EduCoreSpacing.Sm))
                EduCoreSecondaryButton("Sign out", onLogout, Modifier.fillMaxWidth(), enabled = !busy)
            }
        }
    }
}



