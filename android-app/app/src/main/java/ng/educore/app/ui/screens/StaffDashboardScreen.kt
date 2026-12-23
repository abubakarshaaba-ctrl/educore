package ng.educore.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ng.educore.app.core.designsystem.components.*
import ng.educore.app.ui.AppUiState
import ng.educore.app.ui.portalRole
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StaffDashboardScreen(
    state: AppUiState,
    onToggleClockIn: () -> Unit,
    onNavigateTab: (String) -> Unit,
) {
    val firstName = state.user?.name?.split(" ")?.firstOrNull().orEmpty().ifBlank { "there" }
    val tenant = state.tenant
    val todayLabel = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date())
    val isClockedIn = !state.clockedInAt.isNullOrBlank()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Good morning, $firstName", style = MaterialTheme.typography.titleLarge)
            Text(
                tenant?.name ?: "EduCoreNG",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        val periodText = listOfNotNull(
            tenant?.current_term?.takeIf { it.isNotBlank() },
            tenant?.current_session?.takeIf { it.isNotBlank() },
        ).joinToString(" · ").ifBlank { "Active Session" }
        HeroSummaryCard(
            periodLabel = periodText,
            badgeLabel = if (isClockedIn) "Clocked in" else "Ready",
            leftLabel = "Attendance",
            leftValue = "${state.stats.attendanceRate}%",
            rightLabel = "Classes",
            rightValue = state.stats.totalClasses.toString().padStart(2, '0'),
            footerText = if (isClockedIn) "Since ${state.clockedInAt}" else todayLabel,
            actionLabel = if (isClockedIn) "Clock out" else "Clock in",
            onActionClick = { onNavigateTab("staff_attendance") },
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Quick actions")
            val portalRole = state.user?.portalRole().orEmpty()
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                when (portalRole) {
                    "accountant" -> {
                        QuickActionTile("Fees", Icons.Outlined.AccountBalanceWallet, onClick = { onNavigateTab("payments") }, modifier = Modifier.weight(1f))
                        QuickActionTile("Billing", Icons.Outlined.ReceiptLong, onClick = { onNavigateTab("billing") }, modifier = Modifier.weight(1f))
                        QuickActionTile("Students", Icons.Outlined.PeopleOutline, onClick = { onNavigateTab("classes") }, modifier = Modifier.weight(1f))
                        QuickActionTile("Notices", Icons.Outlined.MailOutline, onClick = { onNavigateTab("inbox") }, modifier = Modifier.weight(1f))
                    }
                    "admission_officer" -> {
                        QuickActionTile("Admit", Icons.Outlined.School, onClick = { onNavigateTab("schools") }, modifier = Modifier.weight(1f))
                        QuickActionTile("Roster", Icons.Outlined.PeopleOutline, onClick = { onNavigateTab("classes") }, modifier = Modifier.weight(1f))
                        QuickActionTile("Apply Form", Icons.Outlined.Assignment, onClick = { onNavigateTab("apply") }, modifier = Modifier.weight(1f))
                        QuickActionTile("Notices", Icons.Outlined.MailOutline, onClick = { onNavigateTab("inbox") }, modifier = Modifier.weight(1f))
                    }
                    "admin" -> {
                        QuickActionTile("Attend", Icons.Outlined.CheckBox, onClick = { onNavigateTab("attend") }, modifier = Modifier.weight(1f))
                        QuickActionTile("Scores", Icons.Outlined.Grading, onClick = { onNavigateTab("scores") }, modifier = Modifier.weight(1f))
                        QuickActionTile("Fees", Icons.Outlined.AccountBalanceWallet, onClick = { onNavigateTab("payments") }, modifier = Modifier.weight(1f))
                        QuickActionTile("Messages", Icons.Outlined.MailOutline, onClick = { onNavigateTab("inbox") }, modifier = Modifier.weight(1f))
                    }
                    else -> {
                        QuickActionTile("Attend", Icons.Outlined.CheckBox, onClick = { onNavigateTab("attend") }, modifier = Modifier.weight(1f))
                        QuickActionTile("Scores", Icons.Outlined.Grading, onClick = { onNavigateTab("scores") }, modifier = Modifier.weight(1f))
                        QuickActionTile("Classes", Icons.Outlined.Schedule, onClick = { onNavigateTab("classes") }, modifier = Modifier.weight(1f))
                        QuickActionTile("Notices", Icons.Outlined.MailOutline, onClick = { onNavigateTab("inbox") }, modifier = Modifier.weight(1f))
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
            SectionHeader("Today's schedule", actionLabel = "Timetables", onActionClick = { onNavigateTab("timetable") })
            EduCoreCard {
                if (state.timetable.isEmpty()) {
                    HairlineListRow("No classes scheduled", "Check the weekly timetable for upcoming periods.", showDivider = false)
                } else {
                    state.timetable.take(3).forEachIndexed { idx, entry ->
                        val startTime = entry.period.substringBefore("–").trim()
                        HairlineListRow(
                            title = entry.subject,
                            subtitle = "${entry.class_name} · ${entry.room}",
                            leadingText = startTime,
                            showDivider = idx != state.timetable.take(3).lastIndex,
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Messages & notices", actionLabel = "View all", onActionClick = { onNavigateTab("inbox") })
            EduCoreCard {
                if (state.announcements.isEmpty() && state.messages.isEmpty()) {
                    HairlineListRow("No messages or notices yet", "School announcements and inbox messages appear here.", showDivider = false)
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
