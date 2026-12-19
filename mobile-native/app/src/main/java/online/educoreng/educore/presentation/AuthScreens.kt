package online.educoreng.educore.presentation

import androidx.compose.foundation.Canvas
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
    onLogin: (String, String) -> Unit,
    onForgotPassword: () -> Unit,
    onRequestReset: (String) -> Unit,
    onBackToLogin: () -> Unit,
    appearance: String,
    onAppearance: (String) -> Unit,
) {
    var portal by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    if (portal.isNotEmpty()) {
        AgentWorkspace(admin = portal == "Superadmin", onExit = { portal = "" },
            appearance = appearance, onAppearance = onAppearance)
        return
    }
    PortalAuthFrame(appearance, onAppearance) {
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
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Column(
        Modifier.fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.fillMaxWidth().background(
                Brush.linearGradient(listOf(EduCoreColors.Navy900, EduCoreColors.Navy800))
            ),
        ) {
            Canvas(Modifier.matchParentSize()) {
                listOf(.48f, .75f, 1.04f).forEach { radius ->
                    drawCircle(EduCoreColors.Gold400.copy(alpha = .13f),
                        radius = size.height * radius,
                        center = Offset(size.width * .96f, size.height * .06f),
                        style = Stroke(1.dp.toPx()))
                }
            }
            Column(Modifier.widthIn(max = 540.dp).fillMaxWidth().align(Alignment.Center)
                .padding(horizontal = 24.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    EduCoreBrand(onDark = true)
                    Spacer(Modifier.weight(1f))
                    AppearanceMenu(appearance, onAppearance, onDark = true)
                }
                Text("Your school. Your workspace.", style = MaterialTheme.typography.headlineMedium,
                    color = Color.White, fontWeight = FontWeight.SemiBold)
                Text("Sign in to your EduCoreNG account.", color = Color.White.copy(alpha = .82f),
                    style = MaterialTheme.typography.bodyMedium)
                Box(Modifier.size(width = 38.dp, height = 3.dp).background(EduCoreColors.Gold400))
            }
        }
        Column(Modifier.widthIn(max = 540.dp).fillMaxWidth().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
    }
}

@Composable
private fun LoginForm(state: AppUiState, onLogin: (String, String) -> Unit,
                      onForgotPassword: () -> Unit, onPortal: (String) -> Unit) {
    Text("Welcome back", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
    Text("Choose your account", style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Row(Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Surface(Modifier.weight(1f), shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer) {
                Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.School, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Staff", fontWeight = FontWeight.Medium)
                }
            }
            Surface(onClick = { onPortal("Agent") }, enabled = !state.isBusy,
                modifier = Modifier.weight(1f), shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Person, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Agent")
                }
            }
        }
    }
    var loginId by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var attempted by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val canSubmit = state.isOnline && !state.isBusy
    val submit = {
        if (canSubmit) {
            attempted = true
            if (loginId.isNotBlank() && password.isNotBlank()) {
                keyboard?.hide()
                onLogin(loginId.trim(), password)
            }
        }
    }
    Text("Staff sign-in", style = MaterialTheme.typography.titleLarge)
    EduCoreTextField(value = loginId, onValueChange = { loginId = it }, label = "Staff ID / Login ID",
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
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        EduCoreTextButton("Forgot password?", onForgotPassword, enabled = !state.isBusy)
    }
    PortalPrimaryButton(if (state.isBusy) "Signing in…" else "Sign in", submit, canSubmit)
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

