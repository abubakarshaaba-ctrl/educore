package online.educoreng.educore.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import online.educoreng.educore.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.ui.platform.LocalDensity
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
import androidx.compose.ui.unit.sp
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
) {
    var portal by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    if (portal.isNotEmpty()) {
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)
            .windowInsetsPadding(WindowInsets.safeDrawing).imePadding().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            AgentWorkspace(admin = portal == "Superadmin", onExit = { portal = "" })
        }
        return
    }
    BoxWithConstraints(
        Modifier.fillMaxSize()
            .background(EduCoreColors.Navy900)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
    ) {
        val fontScale = LocalDensity.current.fontScale
        val split = maxWidth >= 800.dp && maxHeight >= 540.dp && fontScale <= 1.3f
        val compact = maxHeight < 560.dp
        val formPadding = if (maxWidth < 360.dp) 20.dp else 28.dp
        val form: @Composable (Modifier) -> Unit = { modifier ->
            Column(
                modifier,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (!state.isOnline) EduCoreOfflineBanner(message = "Connect to the internet to sign in.")
                when (state.authMode) {
                    AuthMode.LOGIN -> LoginForm(state, onLogin, onForgotPassword, onPortal = { portal = it })
                    AuthMode.FORGOT_PASSWORD -> ForgotPasswordForm(state, onRequestReset, onBackToLogin)
                }
            }
        }
        Column(
            Modifier.fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                .imePadding()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (split) {
                Row(
                    Modifier.widthIn(max = 1040.dp).fillMaxWidth().padding(32.dp),
                    horizontalArrangement = Arrangement.spacedBy(40.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SignInBrand(
                        modifier = Modifier.weight(1f).clip(MaterialTheme.shapes.large).heightIn(min = 360.dp),
                        compact = false,
                        showIcon = state.authMode == AuthMode.LOGIN,
                    )
                    form(Modifier.weight(1f))
                }
            } else {
                SignInBrand(
                    modifier = Modifier.fillMaxWidth(),
                    compact = compact,
                    showIcon = state.authMode == AuthMode.LOGIN,
                )
                form(
                    Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(
                        horizontal = formPadding,
                        vertical = if (compact) 16.dp else 28.dp,
                    ),
                )
            }
        }
    }
}

@Composable
private fun SignInBrand(modifier: Modifier, compact: Boolean, showIcon: Boolean) {
    Box(
        modifier.background(
            Brush.linearGradient(listOf(EduCoreColors.Navy900, EduCoreColors.Navy800)),
        ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.matchParentSize()) {
            val anchor = Offset(size.width * 0.92f, size.height * 0.16f)
            listOf(0.36f, 0.57f, 0.78f).forEach { radius ->
                drawCircle(
                    EduCoreColors.Gold400.copy(alpha = 0.16f),
                    radius = size.height * radius,
                    center = anchor,
                    style = Stroke(1.dp.toPx()),
                )
            }
        }
        Column(
            modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(
                horizontal = 28.dp,
                vertical = if (compact) 16.dp else 30.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp),
        ) {
            if (showIcon) {
                Surface(
                    color = Color(0xFF132B4D),
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f)),
                    modifier = Modifier.size(if (compact) 34.dp else 48.dp),
                ) {
                    Image(painterResource(R.drawable.ic_educore_mark), null, Modifier.padding(4.dp))
                }
            }
            Text(
                buildAnnotatedString {
                    append("Edu")
                    pushStyle(SpanStyle(color = EduCoreColors.Gold400))
                    append("Core")
                    pop()
                },
                color = Color.White,
                style = if (compact) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Box(Modifier.size(width = 32.dp, height = 2.dp).background(EduCoreColors.Gold400))
        }
    }
}

@Composable
private fun LoginForm(state: AppUiState, onLogin: (String, String) -> Unit, onForgotPassword: () -> Unit, onPortal: (String) -> Unit) {
    var account by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("Staff") }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Staff", "Parent", "Agent").forEach { role ->
            androidx.compose.material3.FilterChip(
                selected = account == role,
                onClick = { account = role },
                label = { Text(role) },
                enabled = !state.isBusy,
            )
        }
    }
    if (account == "Agent") {
        EduCorePrimaryButton("Agent sign-in", { onPortal("Agent") }, Modifier.fillMaxWidth())
        EduCoreTextButton("Superadmin sign-in", { onPortal("Superadmin") })
        return
    }
    var loginId by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    val keyboard = LocalSoftwareKeyboardController.current
    var attempted by remember { mutableStateOf(false) }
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

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("$account sign-in", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(
            if (account == "Parent") "Use the email linked to your parent account." else "Use the login provided by your school.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    EduCoreTextField(
        value = loginId,
        onValueChange = { loginId = it },
        label = if (account == "Parent") "Parent email" else "Login ID",
        modifier = Modifier.fillMaxWidth(),
        enabled = !state.isBusy,
        error = if (attempted && loginId.isBlank()) "Enter your login ID." else state.fieldErrors["login_id"],
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Next),
        leadingIcon = {
            Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        },
    )
    EduCoreTextField(
        value = password,
        onValueChange = { password = it },
        label = "Password",
        modifier = Modifier.fillMaxWidth(),
        enabled = !state.isBusy,
        error = if (attempted && password.isBlank()) "Enter your password." else state.fieldErrors["password"],
        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { submit() }),
        leadingIcon = {
            Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        },
        trailingIcon = {
            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                Icon(
                    if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
                )
            }
        },
    )
    Button(
        onClick = submit,
        enabled = canSubmit,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = MaterialTheme.shapes.medium,
        colors = ButtonDefaults.buttonColors(
            containerColor = EduCoreColors.Gold400,
            contentColor = EduCoreColors.Navy900,
            disabledContainerColor = if (state.isBusy) EduCoreColors.Gold400 else MaterialTheme.colorScheme.surfaceContainerHigh,
            disabledContentColor = if (state.isBusy) EduCoreColors.Navy900 else MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    ) {
        if (state.isBusy) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = EduCoreColors.Navy900,
                strokeWidth = 2.dp,
            )
            Spacer(Modifier.width(10.dp))
        }
        Text(if (state.isBusy) "Signing in…" else "Sign in", fontWeight = FontWeight.SemiBold)
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        EduCoreTextButton("Forgot password?", onForgotPassword, enabled = !state.isBusy)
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
    EduCoreInfoBanner("Enter the email address registered with your EduCore account.")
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
