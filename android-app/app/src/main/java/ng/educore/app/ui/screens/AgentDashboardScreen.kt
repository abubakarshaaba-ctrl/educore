package ng.educore.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import ng.educore.app.core.designsystem.components.*
import ng.educore.app.core.designsystem.theme.ChampagneGold
import ng.educore.app.core.designsystem.theme.Emerald
import ng.educore.app.core.designsystem.theme.MidnightNavy
import ng.educore.app.core.designsystem.theme.SoftRed
import ng.educore.app.ui.AppUiState
import ng.educore.app.ui.formatNaira

@Composable
fun AgentDashboardScreen(
    state: AppUiState,
    onOpenChat: (() -> Unit)? = null,
    onNavigateTab: ((String) -> Unit)? = null,
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }
    val summary = state.agentSummary

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            val firstName = state.user?.name?.split(" ")?.firstOrNull().orEmpty().ifBlank { "there" }
            Text("Good morning, $firstName", style = MaterialTheme.typography.titleLarge)
            Text(
                "Partner Referral Agent · ${summary?.referralCode ?: state.user?.referral_code ?: ""}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        HeroSummaryCard(
            periodLabel = "Partner wallet",
            badgeLabel = "${summary?.activeSchools ?: 0} active schools",
            leftLabel = "Available",
            leftValue = formatNaira(summary?.availableCommission ?: 0.0),
            rightLabel = "Pending",
            rightValue = formatNaira(summary?.pendingCommission ?: 0.0),
            footerText = "Conversion rate: ${summary?.conversionRate ?: 0}% · Rate: ${summary?.commissionRate ?: "15%"}",
            actionLabel = if (copied) "Copied" else "Copy link",
            onActionClick = {
                summary?.referralUrl?.let {
                    clipboard.setText(AnnotatedString(it))
                    copied = true
                }
            },
        )

        if (!summary?.referralUrl.isNullOrBlank()) {
            EduCoreCard {
                HairlineListRow(
                    title = "Share referral link",
                    subtitle = summary?.referralUrl.orEmpty(),
                    trailingText = "Share",
                    trailingColor = ChampagneGold,
                    showDivider = false,
                    onClick = {
                        val url = summary?.referralUrl.orEmpty()
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Join EduCoreNG School ERP for smarter attendance, WAEC results, and fee tracking: $url",
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share EduCoreNG referral link"))
                    },
                )
            }
        }

        if (onOpenChat != null) {
            EduCoreCard {
                HairlineListRow(
                    title = "Partner support chat",
                    subtitle = if (state.chatUnreadCount > 0) {
                        "${state.chatUnreadCount} unread message(s) from Onboarding Desk"
                    } else {
                        "Message EduCoreNG Operations in real time"
                    },
                    trailingText = if (state.chatUnreadCount > 0) "${state.chatUnreadCount} new" else "Open",
                    trailingColor = if (state.chatUnreadCount > 0) ChampagneGold else Emerald,
                    showDivider = false,
                    onClick = onOpenChat,
                )
            }
        }

        val trend = summary?.monthlyTrend.orEmpty()
        if (trend.isNotEmpty()) {
            EduCoreCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Referral performance", style = MaterialTheme.typography.titleSmall)
                        Text("Monthly trend", style = MaterialTheme.typography.labelMedium, color = Emerald)
                    }
                    val maxVal = (trend.maxOfOrNull { it.value } ?: 1).coerceAtLeast(1)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp),
                    ) {
                        val gap = 14.dp.toPx()
                        val barW = ((size.width - gap * (trend.size - 1)) / trend.size).coerceAtLeast(10f)
                        trend.forEachIndexed { idx, pt ->
                            val ratio = pt.value.toFloat() / maxVal.toFloat()
                            val h = (size.height * ratio).coerceAtLeast(6f)
                            drawRoundRect(
                                color = if (idx == trend.lastIndex) ChampagneGold else MidnightNavy,
                                topLeft = Offset(x = idx * (barW + gap), y = size.height - h),
                                size = Size(width = barW, height = h),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        trend.forEach { pt ->
                            Text(
                                pt.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader(
                title = "Referred schools",
                actionLabel = if (onNavigateTab != null) "View all" else null,
                onActionClick = onNavigateTab?.let { nav -> { nav("referrals") } },
            )
            EduCoreCard {
                val preview = state.tenants.take(3)
                if (preview.isEmpty()) {
                    HairlineListRow("No referred schools yet", "Share your partner referral link to onboard schools.", showDivider = false)
                } else {
                    preview.forEachIndexed { idx, t ->
                        HairlineListRow(
                            title = t.name,
                            subtitle = buildString {
                                if (t.subdomain.isNotBlank()) append(t.subdomain)
                                if (t.address.isNotBlank()) {
                                    if (isNotEmpty()) append(" · ")
                                    append(t.address)
                                }
                            }.ifBlank { "EduCoreNG School" },
                            trailingText = t.status.replaceFirstChar { it.uppercase() },
                            trailingColor = if (t.status.equals("active", true) || t.status.equals("approved", true)) Emerald else ChampagneGold,
                            showDivider = idx != preview.lastIndex,
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader(
                title = "Recent transactions",
                actionLabel = if (onNavigateTab != null) "All earnings" else null,
                onActionClick = onNavigateTab?.let { nav -> { nav("earnings") } },
            )
            EduCoreCard {
                val txns = summary?.transactions.orEmpty().take(4)
                if (txns.isEmpty()) {
                    HairlineListRow("No transactions yet", "Commission payouts will appear here.", showDivider = false)
                } else {
                    txns.forEachIndexed { idx, tx ->
                        HairlineListRow(
                            title = tx.school,
                            subtitle = "${tx.id} · ${tx.date}",
                            trailingText = formatNaira(tx.amount),
                            trailingColor = if (tx.status == "paid") Emerald else ChampagneGold,
                            showDivider = idx != txns.lastIndex,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AgentReferralsScreen(
    state: AppUiState,
    onOpenChat: (() -> Unit)? = null,
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var copied by remember { mutableStateOf(false) }
    val summary = state.agentSummary
    val schools = state.tenants
    val activeCount = schools.count { it.status.equals("active", true) || it.status.equals("approved", true) }
    val pendingCount = (schools.size - activeCount).coerceAtLeast(0)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("School referrals", style = MaterialTheme.typography.titleLarge)

        HeroSummaryCard(
            periodLabel = "Partner pipeline",
            badgeLabel = summary?.referralCode?.ifBlank { "Partner" } ?: "Partner",
            leftLabel = "Referred schools",
            leftValue = (summary?.activeSchools ?: schools.size).toString(),
            rightLabel = "Conversion",
            rightValue = "${summary?.conversionRate ?: 0}%",
            footerText = "$activeCount active · $pendingCount pending review",
            actionLabel = if (copied) "Copied" else "Copy link",
            onActionClick = {
                summary?.referralUrl?.let {
                    clipboard.setText(AnnotatedString(it))
                    copied = true
                }
            },
        )

        if (!summary?.referralUrl.isNullOrBlank()) {
            EduCoreCard {
                HairlineListRow(
                    title = "Invite a school",
                    subtitle = summary?.referralUrl.orEmpty(),
                    trailingText = "Share",
                    trailingColor = ChampagneGold,
                    showDivider = onOpenChat != null,
                    onClick = {
                        val url = summary?.referralUrl.orEmpty()
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Onboard your school on EduCoreNG using my partner link: $url",
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share EduCoreNG referral link"))
                    },
                )
                if (onOpenChat != null) {
                    HairlineListRow(
                        title = "Need onboarding help?",
                        subtitle = "Chat directly with the EduCoreNG Partner Desk",
                        trailingText = if (state.chatUnreadCount > 0) "${state.chatUnreadCount} new" else "Chat",
                        trailingColor = Emerald,
                        showDivider = false,
                        onClick = onOpenChat,
                    )
                }
            }
        }

        SectionHeader("Referred schools (${schools.size})")
        EduCoreCard {
            if (schools.isEmpty()) {
                HairlineListRow("No referred schools yet", "Schools registered through your link will appear here.", showDivider = false)
            } else {
                schools.forEachIndexed { idx, t ->
                    val statusLower = t.status.lowercase()
                    val statusColor = when {
                        statusLower in listOf("active", "approved", "paid") -> Emerald
                        statusLower in listOf("rejected", "suspended") -> SoftRed
                        else -> ChampagneGold
                    }
                    HairlineListRow(
                        title = t.name,
                        subtitle = buildString {
                            if (t.subdomain.isNotBlank()) append(t.subdomain)
                            if (t.address.isNotBlank()) {
                                if (isNotEmpty()) append(" · ")
                                append(t.address)
                            }
                            if (t.students_capacity > 0) {
                                if (isNotEmpty()) append("\n")
                                append("Capacity: ${t.students_capacity} students")
                            }
                        }.ifBlank { "Pending school details" },
                        trailingText = t.status.replaceFirstChar { it.uppercase() },
                        trailingColor = statusColor,
                        showDivider = idx != schools.lastIndex,
                    )
                }
            }
        }
    }
}

@Composable
fun AgentEarningsScreen(state: AppUiState) {
    val summary = state.agentSummary
    val txns = summary?.transactions.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Earnings & payouts", style = MaterialTheme.typography.titleLarge)

        HeroSummaryCard(
            periodLabel = "Commission summary",
            badgeLabel = "${summary?.commissionRate ?: "15%"} rate",
            leftLabel = "Available",
            leftValue = formatNaira(summary?.availableCommission ?: 0.0),
            rightLabel = "Pending",
            rightValue = formatNaira(summary?.pendingCommission ?: 0.0),
            footerText = "${txns.size} commission record(s) · ${summary?.activeSchools ?: 0} active schools",
        )

        SectionHeader("Payout bank account")
        EduCoreCard {
            val hasBank = !summary?.bankName.isNullOrBlank() || !summary?.accountNumber.isNullOrBlank()
            if (!hasBank) {
                HairlineListRow(
                    title = "Bank account not configured",
                    subtitle = "Contact Partner Support via chat to update your payout account details.",
                    showDivider = false,
                )
            } else {
                HairlineListRow(
                    title = summary?.bankName?.ifBlank { "Settlement Bank" } ?: "Settlement Bank",
                    subtitle = listOfNotNull(
                        summary?.accountNumber?.takeIf { it.isNotBlank() },
                        summary?.accountName?.takeIf { it.isNotBlank() },
                    ).joinToString(" · "),
                    trailingText = summary?.commissionRate ?: "15%",
                    trailingColor = Emerald,
                    showDivider = false,
                )
            }
        }

        SectionHeader("Commission ledger")
        EduCoreCard {
            if (txns.isEmpty()) {
                HairlineListRow("No payouts or commissions yet", "Earned referral commissions appear here once settled.", showDivider = false)
            } else {
                txns.forEachIndexed { idx, tx ->
                    HairlineListRow(
                        title = tx.school,
                        subtitle = "${tx.id} · ${tx.status.replaceFirstChar { it.uppercase() }} · ${tx.date}",
                        trailingText = formatNaira(tx.amount),
                        trailingColor = if (tx.status.equals("paid", true) || tx.status.equals("approved", true)) Emerald else ChampagneGold,
                        showDivider = idx != txns.lastIndex,
                    )
                }
            }
        }
    }
}
