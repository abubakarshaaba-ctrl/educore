package ng.educore.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ng.educore.app.core.designsystem.components.EduCoreCard
import ng.educore.app.core.designsystem.theme.ChampagneGold
import ng.educore.app.core.designsystem.theme.Emerald
import ng.educore.app.core.designsystem.theme.MidnightNavy
import ng.educore.app.core.designsystem.theme.PureWhite
import ng.educore.app.core.designsystem.theme.SoftRed
import ng.educore.app.core.notifications.NotificationHelper
import ng.educore.app.ui.AppUiState
import ng.educore.app.ui.formatNaira
import ng.educore.app.ui.portalRole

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
) {
    var showIdCard by remember { mutableStateOf(false) }
    var showEstimator by remember { mutableStateOf(false) }
    val user = state.user
    val portalRole = user?.portalRole().orEmpty()
    val context = LocalContext.current
    val permissionGranted = remember { NotificationHelper.hasNotificationPermission(context) }
    val channelStates = remember {
        mutableStateMapOf<String, Boolean>().apply {
            NotificationHelper.allChannels.forEach { spec ->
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
            EduCoreCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Partner Agent Profile", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Referral Code: ${agent?.referralCode ?: user?.referral_code.orEmpty()}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        "Commission Rate: ${agent?.commissionRate ?: "15%"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!agent?.bankName.isNullOrBlank() || !agent?.accountNumber.isNullOrBlank()) {
                        Text(
                            "Payout Account: ${listOfNotNull(agent?.bankName?.takeIf { it.isNotBlank() }, agent?.accountNumber?.takeIf { it.isNotBlank() }, agent?.accountName?.takeIf { it.isNotBlank() }).joinToString(" · ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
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
                Switch(checked = darkTheme, onCheckedChange = { onToggleTheme() })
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
            if (portalRole in listOf("super_admin", "admin", "accountant")) {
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
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onRefresh)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Sync workspace data", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Fetch latest records from EduCoreNG",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text("Sync", style = MaterialTheme.typography.labelMedium, color = Emerald)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onCheckHealth)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text("Server status check", style = MaterialTheme.typography.titleSmall)
                    Text(
                        state.healthStatus ?: "Verify live API connectivity",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text("Check", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
        }

        Text("Resources & support", style = MaterialTheme.typography.titleMedium)

        EduCoreCard {
            val links = buildList {
                if (portalRole in listOf("super_admin", "admin", "admission_officer")) {
                    add(Triple("Online Admissions Form", "Submit a new applicant request", "apply"))
                }
                if (portalRole in listOf("agent", "super_admin")) {
                    add(Triple("Partner Support Chat", "Live onboarding & partner desk", "chat"))
                }
                add(Triple("Contact & Support", "Send an inquiry to EduCoreNG", "contact"))
                add(Triple("Privacy Policy", "Data stewardship & security notes", "privacy"))
                add(Triple("Terms of Service", "Pricing & acceptable use", "terms"))
            }
            links.forEachIndexed { idx, (label, desc, route) ->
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

        Text("Notification preferences", style = MaterialTheme.typography.titleMedium)

        EduCoreCard {
            if (!permissionGranted) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        "System notifications are turned off",
                        style = MaterialTheme.typography.titleSmall,
                        color = SoftRed,
                    )
                    Text(
                        "Enable notifications for EduCoreNG in Android Settings to receive alerts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            }
            NotificationHelper.allChannels.forEachIndexed { idx, spec ->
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
                .height(48.dp),
        ) {
            Text("Sign out", style = MaterialTheme.typography.labelLarge)
        }
    }

    if (showIdCard && user != null) {
        AlertDialog(
            onDismissRequest = { showIdCard = false },
            title = { Text("Digital Identity Card", style = MaterialTheme.typography.titleMedium) },
            text = {
                Surface(shape = RoundedCornerShape(16.dp), color = MidnightNavy, contentColor = PureWhite) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(user.name, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        Text(user.title ?: user.role, style = MaterialTheme.typography.bodySmall, color = ChampagneGold)
                        HorizontalDivider(color = PureWhite.copy(alpha = 0.16f))
                        Text("School: ${state.tenant?.name ?: "EduCoreNG Platform"}", style = MaterialTheme.typography.bodySmall)
                        Text("ID: EDU-${user.id.toString().padStart(4, '0')}", style = MaterialTheme.typography.bodySmall)
                        Text("Status: Verified active", style = MaterialTheme.typography.labelMedium, color = Emerald)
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
                        modifier = Modifier.fillMaxWidth(),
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
}
