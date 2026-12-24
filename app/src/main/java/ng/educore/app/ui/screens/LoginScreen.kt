package ng.educore.app.ui.screens

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.biometric.BiometricManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ng.educore.app.core.designsystem.components.BrandCrestBox
import ng.educore.app.core.designsystem.theme.ChampagneGold
import ng.educore.app.core.designsystem.theme.Emerald
import ng.educore.app.core.designsystem.theme.MidnightNavy
import ng.educore.app.core.designsystem.theme.MidnightNavyElevated
import ng.educore.app.core.designsystem.theme.PureWhite
import ng.educore.app.core.security.BiometricCapability
import ng.educore.app.core.security.BiometricEnrollmentMeta

@Composable
fun LoginScreen(
    isLoading: Boolean,
    errorMessage: String?,
    noticeMessage: String? = null,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onClearError: () -> Unit,
    onSignIn: (email: String, password: String, portalMode: String) -> Unit,
    onForgotPassword: (email: String) -> Unit = {},
    onOpenPublicScreen: (String) -> Unit = {},
    biometricCapability: BiometricCapability = BiometricCapability.UNAVAILABLE,
    biometricEnrollment: BiometricEnrollmentMeta = BiometricEnrollmentMeta(),
    onBiometricSignIn: () -> Unit = {},
    onClearBiometricAccount: () -> Unit = {},
) {
    val context = LocalContext.current
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var portalMode by remember { mutableStateOf("auto") }
    var showPassword by remember { mutableStateOf(false) }
    var showForgotDialog by remember { mutableStateOf(false) }
    var showBiometricInfoDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState()),
    ) {
        // Gorgeous top gradient banner with EduCoreNG icon branding
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(MidnightNavy, MidnightNavyElevated),
                    )
                )
                .statusBarsPadding()
                .padding(start = 22.dp, end = 22.dp, top = 16.dp, bottom = 48.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        BrandCrestBox(size = 46.dp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Edu",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite,
                            )
                            Text(
                                "CoreNG",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = ChampagneGold,
                            )
                        }
                    }
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier.testTag("theme_toggle_button"),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = PureWhite.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.24f)),
                            modifier = Modifier.size(38.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (darkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                    contentDescription = "Toggle theme",
                                    tint = PureWhite,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (portalMode == "agent") "Welcome back, Partner" else "Welcome back",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                        letterSpacing = (-0.4).sp,
                    )
                    Text(
                        text = if (portalMode == "agent") {
                            "Manage your referred schools, track commissions and payouts, and connect with partner onboarding support."
                        } else {
                            "Access your school workspace for attendance, timetables, results, fees, and campus updates."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = PureWhite.copy(alpha = 0.88f),
                    )
                }
            }
        }

        // Form Card overlapping the banner
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = (-24).dp)
                .padding(horizontal = 18.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            listOf(
                                "auto" to "School Portal",
                                "agent" to "Agent Portal",
                            ).forEach { (mode, label) ->
                                val selected = portalMode == mode
                                Surface(
                                    onClick = {
                                        portalMode = mode
                                        if (errorMessage != null) onClearError()
                                    },
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (selected) MidnightNavy else Color.Transparent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("portal_${mode}_tab"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) PureWhite else MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.1f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            )
                        }
                    } else if (!noticeMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = noticeMessage,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            )
                        }
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = {
                            email = it
                            if (errorMessage != null) onClearError()
                        },
                        label = { Text(if (portalMode == "agent") "Agent email address" else "Email address or ID") },
                        placeholder = { Text(if (portalMode == "agent") "partner@educoreng.online" else "you@educoreng.online") },
                        leadingIcon = {
                            Icon(Icons.Outlined.MailOutline, contentDescription = null)
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_email_input"),
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            if (errorMessage != null) onClearError()
                        },
                        label = { Text("Password") },
                        placeholder = { Text("Enter your password") },
                        leadingIcon = {
                            Icon(Icons.Outlined.Lock, contentDescription = null)
                        },
                        singleLine = true,
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(
                                onClick = { showPassword = !showPassword },
                                modifier = Modifier.testTag("login_password_visibility_toggle"),
                            ) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (showPassword) "Hide password" else "Show password",
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (!isLoading) onSignIn(email, password, portalMode)
                            }
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_password_input"),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(
                            onClick = { showForgotDialog = true },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("forgot_password_button"),
                        ) {
                            Text(
                                "Forgot password?",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    // Gold button with black text ("Sign in")
                    Button(
                        onClick = { if (!isLoading) onSignIn(email, password, portalMode) },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChampagneGold,
                            contentColor = Color.Black,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("login_submit_button"),
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = Color.Black,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Signing in…", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color.Black)
                        } else {
                            Text(
                                "Sign in",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black,
                            )
                        }
                    }

                    if (portalMode == "auto") {
                        val isEnrolledReady = biometricEnrollment.enabled &&
                            biometricCapability == BiometricCapability.AVAILABLE
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = MaterialTheme.colorScheme.outline,
                            )
                            Text(
                                text = "OR",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            HorizontalDivider(
                                modifier = Modifier.weight(1f),
                                color = MaterialTheme.colorScheme.outline,
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                if (isEnrolledReady) {
                                    onBiometricSignIn()
                                } else {
                                    showBiometricInfoDialog = true
                                }
                            },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (darkTheme) ChampagneGold.copy(alpha = 0.55f) else MidnightNavy.copy(alpha = 0.35f),
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = if (darkTheme) ChampagneGold else MidnightNavy,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag(if (isEnrolledReady) "biometric_login_button" else "biometric_setup_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Fingerprint,
                                contentDescription = "Biometric Sign In",
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Biometric Sign In",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = if (portalMode == "agent") {
                        "New partner agent? Reach out to EduCoreNG onboarding support for account activation."
                    } else {
                        "Need an account? Contact your school administrator for portal access."
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "EduCoreNG Multi-Tenant School ERP",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showForgotDialog) {
        var resetEmail by remember(email) { mutableStateOf(email) }
        AlertDialog(
            onDismissRequest = { showForgotDialog = false },
            title = { Text("Reset Password", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Enter the email address registered on your EduCoreNG account to receive a reset link.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = resetEmail,
                        onValueChange = { resetEmail = it },
                        label = { Text("Email address") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("forgot_password_email_input"),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (resetEmail.isNotBlank()) {
                            onForgotPassword(resetEmail.trim())
                            showForgotDialog = false
                        }
                    },
                    enabled = resetEmail.isNotBlank(),
                    modifier = Modifier.testTag("forgot_password_submit_button"),
                ) {
                    Text("Send reset link")
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgotDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showBiometricInfoDialog) {
        val titleText = when (biometricCapability) {
            BiometricCapability.NOT_ENROLLED -> "Set up Biometrics"
            BiometricCapability.UNAVAILABLE -> "Biometrics Unavailable"
            BiometricCapability.AVAILABLE -> "Enable Biometric Sign In"
        }
        val bodyText = when (biometricCapability) {
            BiometricCapability.NOT_ENROLLED ->
                "Add a fingerprint or strong biometric in your Android Security Settings first. After signing in once with your password, you can enable Biometric Sign In for instant access."
            BiometricCapability.UNAVAILABLE ->
                "This device does not currently have compatible biometric hardware available. Please sign in with your email address or ID and password."
            BiometricCapability.AVAILABLE ->
                "Sign in once with your email address or ID and password to link this account. You will be prompted right after sign-in, or you can enable it anytime in Profile & Settings."
        }
        AlertDialog(
            onDismissRequest = { showBiometricInfoDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Fingerprint,
                    contentDescription = null,
                    tint = if (darkTheme) ChampagneGold else MidnightNavy,
                )
            },
            title = { Text(titleText, style = MaterialTheme.typography.titleMedium) },
            text = {
                Text(
                    bodyText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                if (biometricCapability == BiometricCapability.NOT_ENROLLED) {
                    TextButton(
                        onClick = {
                            showBiometricInfoDialog = false
                            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                Intent(Settings.ACTION_BIOMETRIC_ENROLL).apply {
                                    putExtra(
                                        Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED,
                                        BiometricManager.Authenticators.BIOMETRIC_STRONG,
                                    )
                                }
                            } else {
                                Intent(Settings.ACTION_SECURITY_SETTINGS)
                            }
                            runCatching { context.startActivity(intent) }
                                .onFailure {
                                    runCatching { context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS)) }
                                }
                        },
                        modifier = Modifier.testTag("biometric_open_settings_button"),
                    ) {
                        Text("Open Settings")
                    }
                } else {
                    TextButton(
                        onClick = { showBiometricInfoDialog = false },
                        modifier = Modifier.testTag("biometric_info_ok_button"),
                    ) {
                        Text("Got it")
                    }
                }
            },
            dismissButton = if (biometricCapability == BiometricCapability.NOT_ENROLLED) {
                {
                    TextButton(onClick = { showBiometricInfoDialog = false }) {
                        Text("Cancel")
                    }
                }
            } else null,
        )
    }
}
