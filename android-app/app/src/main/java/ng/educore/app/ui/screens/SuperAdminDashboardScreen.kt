package ng.educore.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ng.educore.app.core.designsystem.components.*
import ng.educore.app.core.designsystem.theme.ChampagneGold
import ng.educore.app.core.designsystem.theme.Emerald
import ng.educore.app.ui.AppUiState
import ng.educore.app.ui.formatNaira

@Composable
fun SuperAdminDashboardScreen(
    state: AppUiState,
    onNavigateTab: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Platform Overview", style = MaterialTheme.typography.titleLarge)
            Text(
                "EduCoreNG Multi-Tenant Operations",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        HeroSummaryCard(
            periodLabel = "Revenue & subscriptions",
            badgeLabel = "${state.tenants.size} schools",
            leftLabel = "Collected",
            leftValue = formatNaira(state.stats.totalCollected),
            rightLabel = "Collection rate",
            rightValue = "${state.stats.collectionRate}%",
            footerText = "${state.stats.activeStudents} active students in tenant",
            actionLabel = "Schools",
            onActionClick = { onNavigateTab("schools") },
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            EduCoreCard(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Pending admissions", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Text("${state.stats.pendingAdmissions}", style = MaterialTheme.typography.headlineSmall)
                }
            }
            EduCoreCard(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Attendance today", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Text("${state.stats.attendanceRate}%", style = MaterialTheme.typography.headlineSmall, color = Emerald)
                }
            }
        }

        EduCoreCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Fee collection progress", style = MaterialTheme.typography.titleSmall)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Collected", style = MaterialTheme.typography.bodySmall)
                        Text(formatNaira(state.stats.totalCollected), style = MaterialTheme.typography.labelMedium)
                    }
                    LinearProgressIndicator(
                        progress = { (state.stats.collectionRate / 100.0).toFloat().coerceIn(0f, 1f) },
                        color = Emerald,
                        modifier = Modifier.fillMaxWidth().height(7.dp),
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Outstanding", style = MaterialTheme.typography.bodySmall)
                        Text(formatNaira(state.stats.totalOutstanding), style = MaterialTheme.typography.labelMedium)
                    }
                    val outRatio = if (state.stats.totalInvoiced > 0) {
                        (state.stats.totalOutstanding / state.stats.totalInvoiced).toFloat().coerceIn(0f, 1f)
                    } else 0f
                    LinearProgressIndicator(
                        progress = { outRatio },
                        color = ChampagneGold,
                        modifier = Modifier.fillMaxWidth().height(7.dp),
                    )
                }
            }
        }

        EduCoreCard {
            val pb = state.platformBillingOverview
            HairlineListRow(
                title = "Platform Subscription Billing",
                subtitle = if (pb != null) {
                    "${pb.confirmedPayments} confirmed · ${pb.pendingTransfers} pending transfer(s)"
                } else {
                    "Review tenant invoices, renewals & transfers"
                },
                trailingText = if (pb != null) formatNaira(pb.totalRevenue) else "Open",
                trailingColor = Emerald,
                showDivider = false,
                onClick = { onNavigateTab("billing") },
            )
        }

        EduCoreCard {
            val activeAgents = state.platformAgents.count { it.active }
            val totalReferrals = state.platformAgents.sumOf { it.referrals }
            HairlineListRow(
                title = "Partner agents",
                subtitle = "$activeAgents active agent(s) · $totalReferrals referral(s)",
                trailingText = if (state.chatUnreadCount > 0) "${state.chatUnreadCount} unread" else "Chat",
                trailingColor = if (state.chatUnreadCount > 0) ChampagneGold else Emerald,
                showDivider = false,
                onClick = { onNavigateTab("chat") },
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Registered schools", actionLabel = "Manage", onActionClick = { onNavigateTab("schools") })
            EduCoreCard {
                if (state.tenants.isEmpty()) {
                    HairlineListRow("No schools loaded", "Pull or tap refresh to sync tenants.", showDivider = false)
                } else {
                    state.tenants.forEachIndexed { idx, school ->
                        HairlineListRow(
                            title = school.name,
                            subtitle = "${school.subdomain}.educore.ng · Cap ${school.students_capacity}",
                            trailingText = school.status.replaceFirstChar { it.uppercase() },
                            trailingColor = Emerald,
                            showDivider = idx != state.tenants.lastIndex,
                        )
                    }
                }
            }
        }

        if (state.classSummary.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader("Class levels & arms", actionLabel = "Roster", onActionClick = { onNavigateTab("classes") })
                EduCoreCard {
                    state.classSummary.forEachIndexed { idx, lvl ->
                        HairlineListRow(
                            title = lvl.name,
                            subtitle = "Arms: ${lvl.arms}",
                            trailingText = "${lvl.count} students",
                            showDivider = idx != state.classSummary.lastIndex,
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Messages & notices", actionLabel = "Inbox", onActionClick = { onNavigateTab("inbox") })
            EduCoreCard {
                if (state.announcements.isEmpty() && state.messages.isEmpty()) {
                    HairlineListRow("No notices or messages yet", "Platform broadcasts and inbox messages appear here.", showDivider = false)
                } else {
                    val itemsShown = mutableListOf<Triple<String, String, String>>()
                    state.announcements.take(2).forEach { notice ->
                        itemsShown.add(Triple(notice.title, "${notice.audience} · ${notice.date.take(10)}", if (!notice.isRead) "New" else "Notice"))
                    }
                    state.messages.take(2).forEach { msg ->
                        itemsShown.add(Triple(msg.subject, "${msg.senderName} · ${msg.date.take(10)}", if (!msg.isRead) "New" else "Read"))
                    }
                    itemsShown.forEachIndexed { idx, (t, s, badge) ->
                        HairlineListRow(
                            title = t,
                            subtitle = s,
                            trailingText = badge,
                            showDivider = idx != itemsShown.lastIndex,
                            onClick = { onNavigateTab("inbox") },
                        )
                    }
                }
            }
        }
    }
}
