package ng.educore.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import ng.educore.app.core.designsystem.components.EduCoreCard
import ng.educore.app.core.designsystem.components.HairlineListRow
import ng.educore.app.core.designsystem.theme.*
import ng.educore.app.core.utils.PdfExportHelper
import ng.educore.app.ui.AppUiState
import ng.educore.app.ui.formatNairaExact

private val AccentAmber = Color(0xFFD97706)

@Composable
private fun AgentKpiCard(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 4.dp),
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SoftBlue,
                    modifier = Modifier.size(28.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            icon,
                            contentDescription = null,
                            tint = MidnightNavy,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }
            Text(
                value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun InviteSchoolCard(
    referralUrl: String,
    onCopy: () -> Unit,
    copied: Boolean,
) {
    val context = LocalContext.current
    EduCoreCard {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Invite a school", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Share your referral link so new schools can register under your account.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                "Referral link",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.8f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    referralUrl.ifBlank { "Referral link unavailable" },
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onCopy,
                    enabled = referralUrl.isNotBlank(),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MidnightNavy,
                        contentColor = PureWhite,
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("agent_copy_referral_button"),
                ) {
                    Text(if (copied) "Copied!" else "Copy link", style = MaterialTheme.typography.labelLarge)
                }
                if (referralUrl.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Join EduCoreNG School ERP for smarter attendance, term results, and fee tracking: $referralUrl",
                                )
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share EduCoreNG referral link"))
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("agent_share_referral_button"),
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
fun AgentDashboardScreen(
    state: AppUiState,
    onOpenChat: (() -> Unit)? = null,
    onNavigateTab: ((String) -> Unit)? = null,
) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    val summary = state.agentSummary
    val referrals = summary?.referrals.orEmpty()
    val schoolsCount = summary?.totalSchools ?: referrals.size
    val approvedCount = summary?.approvedReferrals ?: summary?.activeSchools ?: 0
    val refUrl = summary?.referralUrl.orEmpty()

    val isDark = MaterialTheme.colorScheme.background == NightCanvas
    val firstName = state.user?.name?.split(" ")?.firstOrNull().orEmpty().ifBlank { "Partner" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        EduCoreCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = if (isDark) NightText else MidnightNavy, fontWeight = FontWeight.Bold)) {
                                append("Welcome back, ")
                            }
                            withStyle(SpanStyle(color = ChampagneGold, fontWeight = FontWeight.Bold)) {
                                append(firstName)
                            }
                        },
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        "Partner referral overview",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val refCode = summary?.referralCode?.takeIf { it.isNotBlank() }
                    ?: state.user?.referral_code?.takeIf { it.isNotBlank() }
                if (refCode != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MidnightNavy,
                    ) {
                        Text(
                            refCode,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = ChampagneGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        // 2x2 Partner KPI Grid
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AgentKpiCard(
                label = "Schools referred",
                value = schoolsCount.toString(),
                icon = Icons.Outlined.School,
                modifier = Modifier.weight(1f),
            )
            AgentKpiCard(
                label = "Approved referrals",
                value = approvedCount.toString(),
                icon = Icons.Outlined.CheckCircleOutline,
                modifier = Modifier.weight(1f),
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AgentKpiCard(
                label = "Commission earned",
                value = formatNairaExact(summary?.availableCommission ?: 0.0),
                icon = Icons.Outlined.CreditCard,
                modifier = Modifier.weight(1f),
            )
            AgentKpiCard(
                label = "Unpaid balance",
                value = formatNairaExact(summary?.pendingCommission ?: 0.0),
                icon = Icons.Outlined.AccountBalanceWallet,
                modifier = Modifier.weight(1f),
            )
        }

        InviteSchoolCard(
            referralUrl = refUrl,
            copied = copied,
            onCopy = {
                if (refUrl.isNotBlank()) {
                    clipboard.setText(AnnotatedString(refUrl))
                    copied = true
                }
            },
        )

        // Recent referrals card
        EduCoreCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Recent referrals", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (onNavigateTab != null) {
                    TextButton(
                        onClick = { onNavigateTab("referrals") },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("agent_view_all_referrals_link"),
                    ) {
                        Text(
                            "View all schools",
                            style = MaterialTheme.typography.labelLarge,
                            textDecoration = TextDecoration.Underline,
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            if (referrals.isEmpty()) {
                HairlineListRow(
                    title = "No schools referred yet",
                    subtitle = "Share your referral link above to start earning commissions.",
                    showDivider = false,
                )
            } else {
                referrals.take(5).forEachIndexed { idx, ref ->
                    val statusColor = when (ref.status.lowercase()) {
                        "active", "approved", "paid" -> Emerald
                        "rejected", "suspended" -> SoftRed
                        else -> AccentAmber
                    }
                    val sub = listOfNotNull(
                        ref.date.takeIf { it.isNotBlank() },
                        if (ref.saleAmount > 0) "Sale ${formatNairaExact(ref.saleAmount)}" else null,
                    ).joinToString(" · ")
                    HairlineListRow(
                        title = ref.schoolName,
                        subtitle = sub.ifBlank { ref.plan.ifBlank { "Pending review" } },
                        trailingText = ref.status.replaceFirstChar { it.uppercase() },
                        trailingColor = statusColor,
                        showDivider = idx != referrals.take(5).lastIndex,
                    )
                }
            }
        }

        if (onOpenChat != null) {
            EduCoreCard {
                HairlineListRow(
                    title = "Chats",
                    subtitle = if (state.chatUnreadCount > 0) {
                        "${state.chatUnreadCount} unread message(s) from Superadmin team"
                    } else {
                        "Private support & partner group chat"
                    },
                    trailingText = if (state.chatUnreadCount > 0) "${state.chatUnreadCount} new" else "Open",
                    trailingColor = if (state.chatUnreadCount > 0) ChampagneGold else Emerald,
                    showDivider = false,
                    onClick = onOpenChat,
                )
            }
        }
    }
}

@Composable
fun AgentReferralsScreen(
    state: AppUiState,
    onOpenChat: (() -> Unit)? = null,
    onNavigateTab: ((String) -> Unit)? = null,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("all") }
    val summary = state.agentSummary
    val referrals = summary?.referrals.orEmpty()
    val refUrl = summary?.referralUrl.orEmpty()

    val filteredReferrals = remember(referrals, searchQuery, statusFilter) {
        val q = searchQuery.trim().lowercase()
        referrals.filter { ref ->
            val st = ref.status.lowercase()
            val statusMatches = when (statusFilter) {
                "active" -> st in listOf("active", "approved", "paid")
                "pending" -> st !in listOf("active", "approved", "paid", "rejected", "suspended")
                "rejected" -> st in listOf("rejected", "suspended")
                else -> true
            }
            val queryMatches = q.isEmpty() ||
                ref.schoolName.lowercase().contains(q) ||
                ref.plan.lowercase().contains(q) ||
                ref.date.lowercase().contains(q)
            statusMatches && queryMatches
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Referred Schools", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            if (summary != null && referrals.isNotEmpty()) {
                OutlinedButton(
                    onClick = {
                        PdfExportHelper.shareAgentStatementPdf(
                            context = context,
                            agentName = state.user?.name.orEmpty(),
                            summary = summary,
                            filteredReferrals = filteredReferrals,
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("agent_referrals_export_pdf_button"),
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export PDF", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        if (referrals.isNotEmpty()) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search school or plan…") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("agent_referrals_search_input"),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    "all" to "All (${referrals.size})",
                    "active" to "Active (${referrals.count { it.status.lowercase() in listOf("active", "approved", "paid") }})",
                    "pending" to "Pending (${referrals.count { it.status.lowercase() !in listOf("active", "approved", "paid", "rejected", "suspended") }})",
                    "rejected" to "Rejected (${referrals.count { it.status.lowercase() in listOf("rejected", "suspended") }})",
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = statusFilter == key,
                        onClick = { statusFilter = key },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("agent_referrals_filter_$key"),
                    )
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
                Text(
                    "School referrals (${filteredReferrals.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            if (filteredReferrals.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 28.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (referrals.isEmpty()) "No schools referred yet" else "No matching schools found",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                filteredReferrals.forEachIndexed { idx, ref ->
                    val statusLower = ref.status.lowercase()
                    val statusColor = when (statusLower) {
                        "active", "approved", "paid" -> Emerald
                        "rejected", "suspended" -> SoftRed
                        else -> AccentAmber
                    }
                    val sub = buildString {
                        if (ref.date.isNotBlank()) append(ref.date)
                        if (ref.plan.isNotBlank()) {
                            if (isNotEmpty()) append(" · ")
                            append(ref.plan)
                        }
                        if (ref.saleAmount > 0) {
                            if (isNotEmpty()) append("\n")
                            append("Sale amount: ${formatNairaExact(ref.saleAmount)}")
                        }
                    }.ifBlank { "Pending details" }
                    HairlineListRow(
                        title = ref.schoolName,
                        subtitle = sub,
                        trailingText = ref.status.replaceFirstChar { it.uppercase() },
                        trailingColor = statusColor,
                        showDivider = idx != filteredReferrals.lastIndex,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = {
                    if (refUrl.isNotBlank()) {
                        clipboard.setText(AnnotatedString(refUrl))
                        copied = true
                    } else {
                        onNavigateTab?.invoke("home")
                    }
                },
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("agent_referrals_copy_link"),
            ) {
                Text(
                    if (copied) "Referral link copied!" else "Get your referral link",
                    style = MaterialTheme.typography.labelLarge,
                    textDecoration = TextDecoration.Underline,
                )
            }
            if (onOpenChat != null) {
                TextButton(
                    onClick = onOpenChat,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("agent_referrals_help_chat"),
                ) {
                    Text(
                        if (state.chatUnreadCount > 0) "Need help? (${state.chatUnreadCount})" else "Need onboarding help?",
                        style = MaterialTheme.typography.labelLarge,
                        color = Emerald,
                    )
                }
            }
        }
    }
}

@Composable
fun AgentEarningsScreen(
    state: AppUiState,
    onNavigateTab: ((String) -> Unit)? = null,
) {
    val context = LocalContext.current
    val summary = state.agentSummary
    val commissions = summary?.transactions.orEmpty()
    val payouts = summary?.payouts.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Earnings & Payouts", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            if (summary != null) {
                OutlinedButton(
                    onClick = {
                        PdfExportHelper.shareAgentStatementPdf(
                            context = context,
                            agentName = state.user?.name.orEmpty(),
                            summary = summary,
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("agent_earnings_export_pdf_button"),
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Statement PDF", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AgentKpiCard(
                label = "Commission earned",
                value = formatNairaExact(summary?.availableCommission ?: 0.0),
                icon = Icons.Outlined.CreditCard,
                modifier = Modifier.weight(1f),
            )
            AgentKpiCard(
                label = "Paid out",
                value = formatNairaExact(summary?.paidOut ?: 0.0),
                icon = Icons.Outlined.Payments,
                modifier = Modifier.weight(1f),
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AgentKpiCard(
                label = "Unpaid balance",
                value = formatNairaExact(summary?.pendingCommission ?: 0.0),
                icon = Icons.Outlined.AccountBalanceWallet,
                modifier = Modifier.weight(1f),
            )
            AgentKpiCard(
                label = "Recorded payouts",
                value = (summary?.recordedPayouts ?: payouts.size).toString(),
                icon = Icons.Outlined.CheckCircleOutline,
                modifier = Modifier.weight(1f),
            )
        }

        EduCoreCard {
            Text(
                "Commission history",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            if (commissions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 26.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "No commissions earned yet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                commissions.forEachIndexed { idx, tx ->
                    val sub = listOfNotNull(
                        tx.date.takeIf { it.isNotBlank() },
                        if (tx.saleAmount > 0) "Sale ${formatNairaExact(tx.saleAmount)}" else null,
                        tx.status.takeIf { it.isNotBlank() }?.replaceFirstChar { it.uppercase() },
                    ).joinToString(" · ")
                    HairlineListRow(
                        title = tx.school,
                        subtitle = sub,
                        trailingText = formatNairaExact(tx.amount),
                        trailingColor = if (tx.status.equals("paid", true) || tx.status.equals("approved", true)) Emerald else AccentAmber,
                        showDivider = idx != commissions.lastIndex,
                    )
                }
            }
        }

        EduCoreCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Payout history", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (onNavigateTab != null) {
                    TextButton(
                        onClick = { onNavigateTab("profile") },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("agent_manage_payout_link"),
                    ) {
                        Text(
                            "Manage payout bank details",
                            style = MaterialTheme.typography.labelMedium,
                            textDecoration = TextDecoration.Underline,
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            if (payouts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 26.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "No payouts recorded yet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                payouts.forEachIndexed { idx, p ->
                    val sub = listOfNotNull(
                        p.date.takeIf { it.isNotBlank() },
                        p.bank.takeIf { it.isNotBlank() },
                        p.status.takeIf { it.isNotBlank() }?.replaceFirstChar { it.uppercase() },
                    ).joinToString(" · ")
                    HairlineListRow(
                        title = if (p.id.isNotBlank()) p.id else "Payout",
                        subtitle = sub,
                        trailingText = formatNairaExact(p.amount),
                        trailingColor = if (p.status.equals("paid", true)) Emerald else AccentAmber,
                        showDivider = idx != payouts.lastIndex,
                    )
                }
            }
        }
    }
}
