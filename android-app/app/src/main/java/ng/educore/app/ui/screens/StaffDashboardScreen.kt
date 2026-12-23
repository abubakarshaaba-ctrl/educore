package ng.educore.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ng.educore.app.core.designsystem.components.*
import ng.educore.app.core.designsystem.theme.*
import ng.educore.app.ui.*

private data class StaffKpiSpec(
    val label: String,
    val value: String,
    val accent: Color,
    val icon: ImageVector,
    val iconBg: Color,
    val targetTab: String? = null,
)

@Composable
fun StaffDashboardScreen(
    state: AppUiState,
    onToggleClockIn: () -> Unit,
    onNavigateTab: (String) -> Unit,
) {
    val user = state.user
    val tenant = state.tenant
    val portalRole = user?.portalRole().orEmpty()
    val roleLabel = state.staffRoleLabel()
    val isFormTeacher = state.isFormTeacherRole()
    val isSubjectTeacher = state.isSubjectTeacherRole()
    val isClockedIn = !state.clockedInAt.isNullOrBlank()
    val termLabel = tenant?.current_term?.takeIf { it.isNotBlank() } ?: "Active Term"
    val staffIdLabel = user?.staff_id?.takeIf { it.isNotBlank() }
        ?: user?.school_code?.takeIf { it.isNotBlank() }
        ?: "—"

    val noticesCount = state.staffNoticesCount ?: state.announcements.size
    val weeklyPeriods = state.staffWeeklyPeriods ?: state.timetable.size

    val kpis = when (portalRole) {
        "accountant" -> listOf(
            StaffKpiSpec("COLLECTED", formatNaira(state.stats.totalCollected), Emerald, Icons.Outlined.AccountBalanceWallet, Emerald.copy(alpha = 0.14f), "payments"),
            StaffKpiSpec("OUTSTANDING", formatNaira(state.stats.totalOutstanding), ChampagneGold, Icons.Outlined.PendingActions, ChampagneGold.copy(alpha = 0.18f), "payments"),
            StaffKpiSpec("COLLECTION RATE", "${state.stats.collectionRate.toInt()}%", Color(0xFFEA580C), Icons.Outlined.TrendingUp, Color(0xFFEA580C).copy(alpha = 0.14f), "payments"),
            StaffKpiSpec("NOTICES", "$noticesCount", Color(0xFF7C3AED), Icons.Outlined.Campaign, Color(0xFF7C3AED).copy(alpha = 0.14f), "inbox"),
        )
        "admission_officer" -> listOf(
            StaffKpiSpec("PENDING ADM.", "${state.stats.pendingAdmissions}", ChampagneGold, Icons.Outlined.Assignment, ChampagneGold.copy(alpha = 0.18f), "schools"),
            StaffKpiSpec("STUDENTS", "${state.stats.activeStudents}", Emerald, Icons.Outlined.PeopleOutline, Emerald.copy(alpha = 0.14f), "classes"),
            StaffKpiSpec("CLASSES", "${state.stats.totalClasses}", Color(0xFFEA580C), Icons.Outlined.GridView, Color(0xFFEA580C).copy(alpha = 0.14f), "classes"),
            StaffKpiSpec("NOTICES", "$noticesCount", Color(0xFF7C3AED), Icons.Outlined.Campaign, Color(0xFF7C3AED).copy(alpha = 0.14f), "inbox"),
        )
        "health_officer" -> listOf(
            StaffKpiSpec("STUDENTS", "${state.stats.activeStudents}", Emerald, Icons.Outlined.PeopleOutline, Emerald.copy(alpha = 0.14f), "classes"),
            StaffKpiSpec("ATTENDANCE", "${state.stats.attendanceRate.toInt()}%", ChampagneGold, Icons.Outlined.HealthAndSafety, ChampagneGold.copy(alpha = 0.18f), "staff_attendance"),
            StaffKpiSpec("STAFF", "${state.stats.totalStaff}", Color(0xFFEA580C), Icons.Outlined.Badge, Color(0xFFEA580C).copy(alpha = 0.14f), "staff_attendance"),
            StaffKpiSpec("NOTICES", "$noticesCount", Color(0xFF7C3AED), Icons.Outlined.Campaign, Color(0xFF7C3AED).copy(alpha = 0.14f), "inbox"),
        )
        else -> listOf(
            StaffKpiSpec(
                label = "LAST NET PAY",
                value = state.staffLastNetPay?.let { formatNaira(it) } ?: "—",
                accent = Emerald,
                icon = Icons.Outlined.Payments,
                iconBg = Emerald.copy(alpha = 0.14f),
            ),
            StaffKpiSpec(
                label = "PAYSLIPS AVAILABLE",
                value = state.staffPayslipsAvailable?.toString() ?: "—",
                accent = ChampagneGold,
                icon = Icons.Outlined.ReceiptLong,
                iconBg = SoftBlue,
            ),
            StaffKpiSpec(
                label = "WEEKLY PERIODS",
                value = "$weeklyPeriods",
                accent = Color(0xFFEA580C),
                icon = Icons.Outlined.CalendarToday,
                iconBg = Color(0xFFEA580C).copy(alpha = 0.14f),
                targetTab = "timetable",
            ),
            StaffKpiSpec(
                label = "NOTICES",
                value = "$noticesCount",
                accent = Color(0xFF7C3AED),
                icon = Icons.Outlined.Campaign,
                iconBg = Color(0xFF7C3AED).copy(alpha = 0.14f),
                targetTab = "inbox",
            ),
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Blue-to-gold gradient hero card (matches live EduCoreNG Staff Dashboard)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF0B1F3A), Color(0xFF1D4E89), Color(0xFFB88A2D)),
                    )
                )
                .clickable { onNavigateTab("staff_attendance") },
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = size.minDimension * 0.72f,
                    center = Offset(size.width * 0.92f, size.height * 0.25f),
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "WELCOME BACK",
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 1.2.sp,
                        color = Color.White.copy(alpha = 0.85f),
                        fontWeight = FontWeight.SemiBold,
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isClockedIn) Emerald.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.18f),
                    ) {
                        Text(
                            if (isClockedIn) "Clocked in" else "Clock in",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                Text(
                    user?.name ?: "Staff Member",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "$roleLabel · $termLabel",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.92f),
                )
                HorizontalDivider(
                    color = Color.White.copy(alpha = 0.22f),
                    modifier = Modifier.padding(vertical = 8.dp),
                )
                Text(
                    "Staff ID",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f),
                )
                Text(
                    staffIdLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    color = Color.White,
                )
                Text(
                    tenant?.name ?: "EduCoreNG",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.88f),
                )
            }
        }

        // 2x2 KPI grid with colored right-side accent bars
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            kpis.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rowItems.forEach { kpi ->
                        StaffKpiTile(
                            spec = kpi,
                            modifier = Modifier
                                .weight(1f)
                                .then(
                                    if (kpi.targetTab != null) Modifier.clickable { onNavigateTab(kpi.targetTab) }
                                    else Modifier
                                ),
                        )
                    }
                }
            }
        }

        // Role-specific Quick Actions
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Quick actions")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                when (portalRole) {
                    "accountant" -> {
                        QuickActionTile("Fees", Icons.Outlined.AccountBalanceWallet, onClick = { onNavigateTab("payments") }, modifier = Modifier.weight(1f))
                        QuickActionTile("Ledger", Icons.Outlined.PeopleOutline, onClick = { onNavigateTab("classes") }, modifier = Modifier.weight(1f))
                        QuickActionTile("Clock In", Icons.Outlined.QrCodeScanner, onClick = { onNavigateTab("staff_attendance") }, modifier = Modifier.weight(1f))
                        QuickActionTile("Messages", Icons.Outlined.MailOutline, onClick = { onNavigateTab("inbox") }, modifier = Modifier.weight(1f))
                    }
                    "admission_officer" -> {
                        QuickActionTile("Admit", Icons.Outlined.School, onClick = { onNavigateTab("schools") }, modifier = Modifier.weight(1f))
                        QuickActionTile("Students", Icons.Outlined.PeopleOutline, onClick = { onNavigateTab("classes") }, modifier = Modifier.weight(1f))
                        QuickActionTile("Apply Form", Icons.Outlined.Assignment, onClick = { onNavigateTab("apply") }, modifier = Modifier.weight(1f))
                        QuickActionTile("Messages", Icons.Outlined.MailOutline, onClick = { onNavigateTab("inbox") }, modifier = Modifier.weight(1f))
                    }
                    "health_officer" -> {
                        QuickActionTile("Clinic", Icons.Outlined.MedicalServices, onClick = { onNavigateTab("health") }, modifier = Modifier.weight(1f))
                        QuickActionTile("Students", Icons.Outlined.PeopleOutline, onClick = { onNavigateTab("classes") }, modifier = Modifier.weight(1f))
                        QuickActionTile("Clock In", Icons.Outlined.QrCodeScanner, onClick = { onNavigateTab("staff_attendance") }, modifier = Modifier.weight(1f))
                        QuickActionTile("Messages", Icons.Outlined.MailOutline, onClick = { onNavigateTab("inbox") }, modifier = Modifier.weight(1f))
                    }
                    "admin" -> {
                        QuickActionTile("Attend", Icons.Outlined.CheckBox, onClick = { onNavigateTab("attend") }, modifier = Modifier.weight(1f))
                        QuickActionTile("Scores", Icons.Outlined.Grading, onClick = { onNavigateTab("scores") }, modifier = Modifier.weight(1f))
                        QuickActionTile("Fees", Icons.Outlined.AccountBalanceWallet, onClick = { onNavigateTab("payments") }, modifier = Modifier.weight(1f))
                        QuickActionTile("Messages", Icons.Outlined.MailOutline, onClick = { onNavigateTab("inbox") }, modifier = Modifier.weight(1f))
                    }
                    else -> {
                        if (isFormTeacher) {
                            QuickActionTile("Attend", Icons.Outlined.CheckBox, onClick = { onNavigateTab("attend") }, modifier = Modifier.weight(1f))
                        }
                        if (isSubjectTeacher) {
                            QuickActionTile("Scores", Icons.Outlined.Grading, onClick = { onNavigateTab("scores") }, modifier = Modifier.weight(1f))
                        }
                        QuickActionTile("Timetable", Icons.Outlined.Schedule, onClick = { onNavigateTab("timetable") }, modifier = Modifier.weight(1f))
                        QuickActionTile("Clock In", Icons.Outlined.QrCodeScanner, onClick = { onNavigateTab("staff_attendance") }, modifier = Modifier.weight(1f))
                        if (!isFormTeacher || !isSubjectTeacher) {
                            QuickActionTile("Messages", Icons.Outlined.MailOutline, onClick = { onNavigateTab("inbox") }, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        if (portalRole in listOf("admin", "teacher") && (isFormTeacher || portalRole == "admin") && state.classSummary.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader("Class levels & arms", actionLabel = "Roster", onActionClick = { onNavigateTab("classes") })
                EduCoreCard {
                    state.classSummary.take(5).forEachIndexed { idx, lvl ->
                        HairlineListRow(
                            title = lvl.name,
                            subtitle = "Form Tutor: ${lvl.arms}",
                            trailingText = "${lvl.count} students",
                            showDivider = idx != state.classSummary.take(5).lastIndex,
                        )
                    }
                }
            }
        }

        if (portalRole in listOf("admin", "teacher")) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader("Today's schedule", actionLabel = "Timetable", onActionClick = { onNavigateTab("timetable") })
                EduCoreCard {
                    if (state.timetable.isEmpty()) {
                        HairlineListRow(
                            "No classes scheduled",
                            "Check your weekly timetable for upcoming periods.",
                            showDivider = false,
                            onClick = { onNavigateTab("timetable") },
                        )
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
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Messages & notices", actionLabel = "View all", onActionClick = { onNavigateTab("inbox") })
            EduCoreCard {
                if (state.announcements.isEmpty() && state.messages.isEmpty()) {
                    HairlineListRow(
                        "No messages or notices yet",
                        "School announcements and inbox conversations appear here.",
                        showDivider = false,
                    )
                } else {
                    val itemsShown = mutableListOf<Triple<String, String, String>>()
                    state.announcements.take(2).forEach { notice ->
                        itemsShown.add(Triple(notice.title, "${notice.audience} · ${notice.date.take(10)}", if (!notice.isRead) "New" else "Notice"))
                    }
                    state.messages.take(2).forEach { msg ->
                        itemsShown.add(Triple(msg.subject, "${msg.senderName} · ${msg.date.take(10)}", if (!msg.isRead) "New" else msg.status))
                    }
                    itemsShown.forEachIndexed { idx, (t, s, badge) ->
                        HairlineListRow(
                            title = t,
                            subtitle = s,
                            trailingText = badge,
                            trailingColor = if (badge == "New") ChampagneGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            showDivider = idx != itemsShown.lastIndex,
                            onClick = { onNavigateTab("inbox") },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StaffKpiTile(
    spec: StaffKpiSpec,
    modifier: Modifier = Modifier,
) {
    EduCoreCard(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(spec.iconBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        spec.icon,
                        contentDescription = null,
                        tint = spec.accent,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Text(
                    spec.value,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    spec.label,
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 0.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(spec.accent),
            )
        }
    }
}
