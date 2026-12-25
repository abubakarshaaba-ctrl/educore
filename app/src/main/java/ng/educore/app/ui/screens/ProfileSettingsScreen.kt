package ng.educore.app.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ng.educore.app.core.designsystem.components.EduCoreCard
import ng.educore.app.core.designsystem.theme.ChampagneGold
import ng.educore.app.core.designsystem.theme.Emerald
import ng.educore.app.core.designsystem.theme.MidnightNavy
import ng.educore.app.core.designsystem.theme.PureWhite
import ng.educore.app.core.designsystem.theme.SoftRed
import ng.educore.app.core.notifications.NotificationHelper
import ng.educore.app.core.security.BiometricCapability
import ng.educore.app.ui.AppUiState
import ng.educore.app.ui.formatNaira
import ng.educore.app.ui.portalRole
import ng.educore.app.ui.roleGroup

@Composable
fun ProfileSettingsScreen(
    state: AppUiState,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onEstimatePricing: (students: Int) -> Unit,
    onRefresh: () -> Unit,
    onSignOut: () -> Unit,
    onNavigateTab: (String) -> Unit = {},
    onCheckHealth: () -> Unit = {},
    onUpdateAgentProfile: (phone: String, stateLocation: String, bankName: String, accountNumber: String, accountName: String) -> Unit = { _, _, _, _, _ -> },
    onUpdateAgentPassword: (currentPassword: String, newPassword: String, confirmPassword: String) -> Unit = { _, _, _ -> },
    hasSessionBiometricCredentials: Boolean = false,
    onEnrollBiometricFromSettings: () -> Unit = {},
    onVerifyAndEnrollBiometric: (loginId: String, password: String, onVerified: () -> Unit) -> Unit = { _, _, _ -> },
    onDisableBiometric: () -> Unit = {},
    onClearBiometricPasswordError: () -> Unit = {},
) {
    var showIdCard by remember { mutableStateOf(false) }
    var showEstimator by remember { mutableStateOf(false) }
    var showBiometricPasswordDialog by remember { mutableStateOf(false) }
    val user = state.user
    val portalRole = user?.portalRole().orEmpty()
    val roleGroup = user?.roleGroup().orEmpty()
    val isBiometricEligible = roleGroup in setOf("staff", "student", "parent", "super_admin")
    val context = LocalContext.current
    var permissionGranted by remember { mutableStateOf(NotificationHelper.hasNotificationPermission(context)) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        permissionGranted = granted
        if (!granted) {
            NotificationHelper.openNotificationSettings(context)
        }
    }
    val roleChannels = remember(portalRole) { NotificationHelper.channelsForRole(portalRole) }
    val channelStates = remember(portalRole) {
        mutableStateMapOf<String, Boolean>().apply {
            roleChannels.forEach { spec ->
                put(spec.id, NotificationHelper.isChannelEnabled(context, spec.id))
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Profile & settings", style = MaterialTheme.typography.titleLarge)

        EduCoreCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(user?.name ?: "User", style = MaterialTheme.typography.titleMedium)
                Text(
                    user?.title ?: user?.role.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    user?.email.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (portalRole == "agent") {
            val agent = state.agentSummary
            var phoneInput by remember(agent?.phone) { mutableStateOf(agent?.phone ?: user?.phone.orEmpty()) }
            var stateInput by remember(agent?.stateLocation) { mutableStateOf(agent?.stateLocation.orEmpty()) }
            var bankNameInput by remember(agent?.bankName) { mutableStateOf(agent?.bankName.orEmpty()) }
            var accountNoInput by remember(agent?.accountNumber) { mutableStateOf(agent?.accountNumber.orEmpty()) }
            var accountHolderInput by remember(agent?.accountName) { mutableStateOf(agent?.accountName.orEmpty()) }

            var currentPwd by remember { mutableStateOf("") }
            var newPwd by remember { mutableStateOf("") }
            var confirmPwd by remember { mutableStateOf("") }
            var showPwd by remember { mutableStateOf(false) }

            Text("Profile & Bank Details", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

            EduCoreCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("Contact details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Full name", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(user?.name.orEmpty(), style = MaterialTheme.typography.bodyLarge)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Email", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(user?.email.orEmpty(), style = MaterialTheme.typography.bodyLarge)
                    }
                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { phoneInput = it },
                        label = { Text("Phone") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = stateInput,
                        onValueChange = { stateInput = it },
                        label = { Text("State / location") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                    Text("Bank details for payouts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = bankNameInput,
                        onValueChange = { bankNameInput = it },
                        label = { Text("Bank name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = accountNoInput,
                        onValueChange = { accountNoInput = it.filter(Char::isDigit).take(20) },
                        label = { Text("Account number") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = accountHolderInput,
                        onValueChange = { accountHolderInput = it },
                        label = { Text("Account holder") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = {
                            onUpdateAgentProfile(
                                phoneInput,
                                stateInput,
                                bankNameInput,
                                accountNoInput,
                                accountHolderInput,
                            )
                        },
                        enabled = !state.isSavingAgentProfile,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MidnightNavy,
                            contentColor = PureWhite,
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("settings_save_agent_button"),
                    ) {
                        Text(if (state.isSavingAgentProfile) "Saving..." else "Save details", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            EduCoreCard {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("Change password", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    val vis = if (showPwd) VisualTransformation.None else PasswordVisualTransformation()
                    val trailIcon: @Composable () -> Unit = {
                        IconButton(onClick = { showPwd = !showPwd }) {
                            Icon(
                                if (showPwd) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (showPwd) "Hide password" else "Show password",
                            )
                        }
                    }
                    OutlinedTextField(
                        value = currentPwd,
                        onValueChange = { currentPwd = it },
                        label = { Text("Current password") },
                        singleLine = true,
                        visualTransformation = vis,
                        trailingIcon = trailIcon,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = newPwd,
                        onValueChange = { newPwd = it },
                        label = { Text("New password") },
                        singleLine = true,
                        visualTransformation = vis,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = confirmPwd,
                        onValueChange = { confirmPwd = it },
                        label = { Text("Confirm new password") },
                        singleLine = true,
                        visualTransformation = vis,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = {
                            onUpdateAgentPassword(currentPwd, newPwd, confirmPwd)
                            if (newPwd.length >= 8 && newPwd == confirmPwd) {
                                currentPwd = ""
                                newPwd = ""
                                confirmPwd = ""
                            }
                        },
                        enabled = !state.isUpdatingAgentPassword && currentPwd.isNotBlank() && newPwd.isNotBlank(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MidnightNavy,
                            contentColor = PureWhite,
                        ),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text(if (state.isUpdatingAgentPassword) "Updating..." else "Update password", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        EduCoreCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Dark appearance", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Alpha37 Navy night theme",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = darkTheme,
                    onCheckedChange = { onToggleTheme() },
                    modifier = Modifier.testTag("settings_dark_switch"),
                )
            }
            if (isBiometricEligible) {
                val enrolledForThisUser = state.biometricEnrollment.enabled &&
                    state.biometricEnrollment.userId == user?.id
                val biometricCap = state.biometricCapability
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = biometricCap == BiometricCapability.NOT_ENROLLED) {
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
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Biometric quick sign-in", style = MaterialTheme.typography.titleSmall)
                        val bioSubtitle = when {
                            biometricCap == BiometricCapability.UNAVAILABLE ->
                                "Biometric hardware unavailable on this device"
                            biometricCap == BiometricCapability.NOT_ENROLLED ->
                                "Tap to add biometrics in Android Settings"
                            enrolledForThisUser ->
                                "Enabled for ${state.biometricEnrollment.displayName}"
                            state.biometricEnrollment.enabled ->
                                "Linked to another account · turn on to switch"
                            else ->
                                "Sign in quickly to the school portal using your biometrics"
                        }
                        Text(
                            bioSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = enrolledForThisUser,
                        enabled = biometricCap == BiometricCapability.AVAILABLE,
                        onCheckedChange = { wantEnable ->
                            if (wantEnable) {
                                if (hasSessionBiometricCredentials) {
                                    onEnrollBiometricFromSettings()
                                } else {
                                    onClearBiometricPasswordError()
                                    showBiometricPasswordDialog = true
                                }
                            } else {
                                onDisableBiometric()
                            }
                        },
                        modifier = Modifier.testTag("settings_biometric_switch"),
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showIdCard = true }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Digital Identity Card", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "View verified account badge",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text("View", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            if (portalRole in listOf("admin", "accountant")) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showEstimator = true }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("Subscription Fee Estimator", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Live quote from server pricing API",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text("Open", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateTab("billing") }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text("Subscription & Billing", style = MaterialTheme.typography.titleSmall)
                        Text(
                            state.subscriptionSummary?.let {
                                "${it.state.uppercase()} · ${it.activeStudents}/${it.capacity} student slots"
                            } ?: "Manage tenant plan, invoices & transfers",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text("Manage", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        if (portalRole == "super_admin") {
            Text("Platform management", style = MaterialTheme.typography.titleMedium)

            EduCoreCard {
                val platformLinks = listOf(
                    Triple("All Schools", "Browse, inspect, and manage onboarded schools", "schools"),
                    Triple("Provision School", "School onboarding & setup guide", "provision"),
                    Triple("Platform Analytics", "Revenue trends, enrolment & growth metrics", "platform_analytics"),
                    Triple("Pricing & Plans", "Configure tenant pricing & live estimator", "platform_pricing"),
                    Triple("Revenue & Payments", "Subscription billing, invoices & settlements", "billing"),
                    Triple("Partner Agents", "Monitor partner agent network & performance", "platform_agents"),
                    Triple("Partner Support Chat", "Direct & group chat with partner agents", "chat"),
                    Triple("Platform Broadcasts", "Publish announcements across schools", "broadcasts"),
                )
                platformLinks.forEachIndexed { idx, (label, desc, route) ->
                    if (idx > 0) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateTab(route) }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("super_admin_more_$route"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(label, style = MaterialTheme.typography.titleSmall)
                            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("Open", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        val isSchoolPortalAccount = state.user?.roleGroup() in listOf("staff", "parent", "student")
        val resourceLinks = buildList {
            if (portalRole in listOf("admin", "admission_officer")) {
                add(Triple("Online Admissions Form", "Submit a new applicant request", "apply"))
            }
            if (portalRole == "agent") {
                add(Triple("Partner Support Chat", "Live onboarding & partner desk", "chat"))
            }
            if (portalRole == "admin") {
                add(Triple("Contact & Support", "Send an inquiry to EduCoreNG", "contact"))
            }
            if (!isSchoolPortalAccount) {
                add(Triple("Privacy Policy", "Data stewardship & security notes", "privacy"))
                add(Triple("Terms of Service", "Pricing & acceptable use", "terms"))
            }
        }
        if (resourceLinks.isNotEmpty()) {
            Text("Resources & support", style = MaterialTheme.typography.titleMedium)

            EduCoreCard {
                resourceLinks.forEachIndexed { idx, (label, desc, route) ->
                    if (idx > 0) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateTab(route) }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(label, style = MaterialTheme.typography.titleSmall)
                            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("Open", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        Text("Notification preferences", style = MaterialTheme.typography.titleMedium)

        EduCoreCard {
            if (!permissionGranted) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f).padding(end = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            "System notifications are turned off",
                            style = MaterialTheme.typography.titleSmall,
                            color = SoftRed,
                        )
                        Text(
                            "Enable device alerts to receive instant updates.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Button(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                NotificationHelper.openNotificationSettings(context)
                            }
                        },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("settings_notifications_enable_button"),
                    ) {
                        Text("Enable", style = MaterialTheme.typography.labelMedium)
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            }
            roleChannels.forEachIndexed { idx, spec ->
                if (idx > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                }
                val isEnabled = channelStates[spec.id] ?: true
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(spec.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            spec.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = isEnabled,
                        onCheckedChange = { checked ->
                            channelStates[spec.id] = checked
                            NotificationHelper.setChannelEnabled(context, spec.id, checked)
                        },
                    )
                }
            }
        }

        OutlinedButton(
            onClick = onSignOut,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = SoftRed),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("settings_signout_button"),
        ) {
            Text("Sign out", style = MaterialTheme.typography.labelLarge)
        }
    }

    if (showIdCard && user != null) {
        val idLabel = when (portalRole) {
            "student" -> "Admission No."
            "agent" -> "Referral Code"
            "parent" -> "Guardian ID"
            else -> "Staff ID"
        }
        val realIdValue = when (portalRole) {
            "student" -> user.admission_number?.takeIf { it.isNotBlank() }
                ?: user.staff_id?.takeIf { it.isNotBlank() }
                ?: "Not assigned"
            "agent" -> state.agentSummary?.referralCode?.takeIf { it.isNotBlank() }
                ?: user.referral_code?.takeIf { it.isNotBlank() }
                ?: "Not assigned"
            else -> user.staff_id?.takeIf { it.isNotBlank() }
                ?: user.admission_number?.takeIf { it.isNotBlank() }
                ?: "Not assigned"
        }
        val initials = user.name
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "EC" }
        val verifyToken = user.qr_code?.takeIf { it.isNotBlank() }
            ?: realIdValue.takeIf { it != "Not assigned" }
            ?: "PENDING"
        val periodText = listOfNotNull(
            state.tenant?.current_term?.takeIf { it.isNotBlank() },
            state.tenant?.current_session?.takeIf { it.isNotBlank() },
        ).joinToString(" · ")
        val statusLabel = user.status.replace('_', ' ').replaceFirstChar { it.uppercase() }.ifBlank { "Active" }

        AlertDialog(
            onDismissRequest = { showIdCard = false },
            title = { Text("Digital Identity Card", style = MaterialTheme.typography.titleMedium) },
            text = {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MidnightNavy,
                    contentColor = PureWhite,
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    state.tenant?.name?.ifBlank { "EduCoreNG Platform" } ?: "EduCoreNG Platform",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ChampagneGold,
                                )
                                if (periodText.isNotBlank()) {
                                    Text(
                                        periodText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PureWhite.copy(alpha = 0.7f),
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Emerald.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, Emerald.copy(alpha = 0.6f)),
                            ) {
                                Text(
                                    statusLabel.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Emerald,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }

                        HorizontalDivider(color = PureWhite.copy(alpha = 0.14f))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(ChampagneGold.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    initials,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ChampagneGold,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(user.name, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                Text(
                                    user.title?.takeIf { it.isNotBlank() } ?: user.role.replace('_', ' ').replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PureWhite.copy(alpha = 0.8f),
                                )
                                if (!user.department.isNullOrBlank()) {
                                    Text(
                                        user.department,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ChampagneGold.copy(alpha = 0.9f),
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = PureWhite.copy(alpha = 0.08f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(idLabel, style = MaterialTheme.typography.labelSmall, color = PureWhite.copy(alpha = 0.7f))
                                    Text(
                                        realIdValue,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = FontFamily.Monospace,
                                        color = ChampagneGold,
                                    )
                                }
                                if (!user.employment_type.isNullOrBlank()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text("Type", style = MaterialTheme.typography.labelSmall, color = PureWhite.copy(alpha = 0.7f))
                                        Text(
                                            user.employment_type.replace('_', ' ').replaceFirstChar { it.uppercase() },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PureWhite,
                                        )
                                    }
                                }
                                if (!user.phone.isNullOrBlank()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text("Phone", style = MaterialTheme.typography.labelSmall, color = PureWhite.copy(alpha = 0.7f))
                                        Text(user.phone, style = MaterialTheme.typography.labelSmall, color = PureWhite)
                                    }
                                }
                                if (user.email.isNotBlank()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text("Email", style = MaterialTheme.typography.labelSmall, color = PureWhite.copy(alpha = 0.7f))
                                        Text(user.email, style = MaterialTheme.typography.labelSmall, color = PureWhite.copy(alpha = 0.9f))
                                    }
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = PureWhite,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(26.dp),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    val seed = verifyToken.hashCode()
                                    for (i in 0 until 28) {
                                        val thick = (((seed ushr (i % 16)) xor (i * 7)) and 1) == 0
                                        Box(
                                            modifier = Modifier
                                                .width(if (thick) 3.dp else 1.5.dp)
                                                .fillMaxHeight()
                                                .background(MidnightNavy),
                                        )
                                    }
                                }
                                Text(
                                    verifyToken,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MidnightNavy,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showIdCard = false }) { Text("Close") }
            },
        )
    }

    if (showEstimator) {
        var studentInput by remember { mutableStateOf("120") }
        AlertDialog(
            onDismissRequest = { showEstimator = false },
            title = { Text("Fee Estimator", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = studentInput,
                        onValueChange = { studentInput = it.filter(Char::isDigit) },
                        label = { Text("Active students") },
                        singleLine = true,
                    )
                    Button(
                        onClick = { onEstimatePricing(studentInput.toIntOrNull() ?: 1) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text("Calculate quote")
                    }
                    state.pricingQuote?.let { q ->
                        EduCoreCard {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Termly", style = MaterialTheme.typography.bodySmall)
                                    Text(if (q.isFree) "Free" else formatNaira(q.termlyNgn), style = MaterialTheme.typography.titleSmall, color = Emerald)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Annual (3 terms)", style = MaterialTheme.typography.bodySmall)
                                    Text(if (q.isFree) "Free" else formatNaira(q.annualNgn), style = MaterialTheme.typography.titleSmall)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showEstimator = false }) { Text("Done") }
            },
        )
    }

    if (showBiometricPasswordDialog && user != null) {
        val defaultLoginId = remember(user.id) {
            user.email.takeIf { it.isNotBlank() }
                ?: user.staff_id?.takeIf { it.isNotBlank() }
                ?: user.admission_number.orEmpty()
        }
        var loginIdInput by remember(user.id) { mutableStateOf(defaultLoginId) }
        var passwordInput by remember { mutableStateOf("") }
        var showConfirmPwd by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = {
                if (!state.isVerifyingBiometricPassword) {
                    onClearBiometricPasswordError()
                    showBiometricPasswordDialog = false
                }
            },
            title = { Text("Confirm Your Password", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Verify your EduCoreNG password before enabling hardware-backed biometric sign-in.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!state.biometricPasswordError.isNullOrBlank()) {
                        Text(
                            state.biometricPasswordError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    OutlinedTextField(
                        value = loginIdInput,
                        onValueChange = {
                            loginIdInput = it
                            if (state.biometricPasswordError != null) onClearBiometricPasswordError()
                        },
                        label = { Text("Email or Login ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = {
                            passwordInput = it
                            if (state.biometricPasswordError != null) onClearBiometricPasswordError()
                        },
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = if (showConfirmPwd) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showConfirmPwd = !showConfirmPwd }) {
                                Icon(
                                    if (showConfirmPwd) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (showConfirmPwd) "Hide password" else "Show password",
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onVerifyAndEnrollBiometric(loginIdInput, passwordInput) {
                            showBiometricPasswordDialog = false
                            passwordInput = ""
                        }
                    },
                    enabled = !state.isVerifyingBiometricPassword && loginIdInput.isNotBlank() && passwordInput.isNotBlank(),
                ) {
                    Text(if (state.isVerifyingBiometricPassword) "Verifying..." else "Continue")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onClearBiometricPasswordError()
                        showBiometricPasswordDialog = false
                    },
                    enabled = !state.isVerifyingBiometricPassword,
                ) {
                    Text("Cancel")
                }
            },
        )
    }
}
