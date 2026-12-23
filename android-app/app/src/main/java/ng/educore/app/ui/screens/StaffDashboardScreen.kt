package ng.educore.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ng.educore.app.core.designsystem.components.*

@Composable
fun StaffDashboardScreen(
    onOpenInbox: () -> Unit,
) {
    var clockedIn by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Good morning, Ibrahim", style = MaterialTheme.typography.titleLarge)
            Text(
                "Greenfield International School",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        HeroSummaryCard(
            periodLabel = "First Term · 2026/2027",
            badgeLabel = if (clockedIn) "Clocked in" else "Ready",
            leftLabel = "Attendance",
            leftValue = "96%",
            rightLabel = "Classes",
            rightValue = "08",
            footerText = if (clockedIn) "Active since 07:48" else "Monday, 14 September",
            actionLabel = if (clockedIn) "Clock out" else "Clock in",
            onActionClick = { clockedIn = !clockedIn },
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Quick actions")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                QuickActionTile("Attend", Icons.Outlined.CheckBox, onClick = {}, modifier = Modifier.weight(1f))
                QuickActionTile("Scores", Icons.Outlined.Grading, onClick = {}, modifier = Modifier.weight(1f))
                QuickActionTile("Schedule", Icons.Outlined.Schedule, onClick = {}, modifier = Modifier.weight(1f))
                QuickActionTile("Chat", Icons.Outlined.MailOutline, onClick = onOpenInbox, modifier = Modifier.weight(1f))
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Today's schedule", actionLabel = "View all", onActionClick = {})
            EduCoreCard {
                HairlineListRow("Mathematics", "JSS 2A · 40 students", leadingText = "08:00")
                HairlineListRow("Basic Science", "JSS 1B · 32 students", leadingText = "09:00", showDivider = false)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Recent announcements", actionLabel = "Inbox", onActionClick = onOpenInbox)
            EduCoreCard {
                HairlineListRow("1st Term Mid-Term Break", "All Parents & Staff · 12 Oct")
                HairlineListRow("CA 1 Score Entry Deadline", "Academic Staff · 09 Oct", showDivider = false)
            }
        }
    }
}
