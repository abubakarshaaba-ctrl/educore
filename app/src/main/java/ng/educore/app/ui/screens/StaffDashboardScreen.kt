package ng.educore.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.platform.testTag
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
    val icon: ImageVector,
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
            StaffKpiSpec("Collected", formatNaira(state.stats.totalCollected), Icons.Outlined.AccountBalanceWallet, "payments"),
            StaffKpiSpec("Outstanding", formatNaira(state.stats.totalOutstanding), Icons.Outlined.PendingActions, "payments"),
            StaffKpiSpec("Collection rate", "${state.stats.collectionRate.toInt()}%", Icons.Outlined.TrendingUp, "payments"),
            StaffKpiSpec("Notices", "$noticesCount", Icons.Outlined.Campaign, "inbox"),
        )
        "admission_officer" -> listOf(
            StaffKpiSpec("Pending adm.", "${state.stats.pendingAdmissions}", Icons.Outlined.Assignment, "schools"),
            StaffKpiSpec("Students", "${state.stats.activeStudents}", Icons.Outlined.PeopleOutline, "classes"),
            StaffKpiSpec("Classes", "${state.stats.totalClasses}", Icons.Outlined.GridView, "classes"),
            StaffKpiSpec("Notices", "$noticesCount", Icons.Outlined.Campaign, "inbox"),
        )
        "health_officer" -> listOf(
            StaffKpiSpec("Students", "${state.stats.activeStudents}", Icons.Outlined.PeopleOutline, "classes"),
            StaffKpiSpec("Attendance", "${state.stats.attendanceRate.toInt()}%", Icons.Outlined.HealthAndSafety, "staff_attendance"),
            StaffKpiSpec("Staff", "${state.stats.totalStaff}", Icons.Outlined.Badge, "staff_attendance"),
            StaffKpiSpec("Notices", "$noticesCount", Icons.Outlined.Campaign, "inbox"),
        )
        else -> listOf(
            StaffKpiSpec(
                label = "Last net pay",
                value = state.staffLastNetPay?.let { formatNaira(it) } ?: "—",
                icon = Icons.Outlined.LocalOffer,
            ),
            StaffKpiSpec(
                label = "Payslips available",
                value = state.staffPayslipsAvailable?.toString() ?: "—",
                icon = Icons.Outlined.ReceiptLong,
            ),
            StaffKpiSpec(
                label = "Weekly periods",
                value = "$weeklyPeriods",
                icon = Icons.Outlined.CalendarToday,
                targetTab = "timetable",
            ),
            StaffKpiSpec(
                label = "Notices",
                value = "$noticesCount",
                icon = Icons.Outlined.Campaign,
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
        // Pure navy blue centered hero card for Staff Portal with high-contrast text
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MidnightNavy,
            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.32f)),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onNavigateTab("staff_attendance") }
                .testTag("staff_hero_clock_card"),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(MidnightNavy, MidnightNavyElevated),
                        )
                    ),
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawCircle(
                        color = ChampagneGold.copy(alpha = 0.09f),
                        radius = size.minDimension * 0.72f,
                        center = Offset(size.width * 0.92f, size.height * 0.25f),
                    )
                    drawCircle(
                        color = PureWhite.copy(alpha = 0.05f),
                        radius = size.minDimension * 0.54f,
                        center = Offset(size.width * 0.12f, size.height * 0.92f),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isClockedIn) Emerald else ChampagneGold,
                        modifier = Modifier.align(Alignment.TopEnd),
                    ) {
                        Text(
                            if (isClockedIn) "Clocked in" else "Clock in",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isClockedIn) PureWhite else MidnightNavy,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(
                            "WELCOME BACK",
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 1.6.sp,
                            color = ChampagneGold,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            user?.name ?: "Staff Member",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "$roleLabel · $termLabel",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFE2E8F0),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        HorizontalDivider(
                            color = ChampagneGold.copy(alpha = 0.45f),
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                        Text(
                            "Staff ID $staffIdLabel · ${tenant?.name ?: "EduCoreNG"}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = PureWhite.copy(alpha = 0.96f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // 2x2 KPI grid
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

        // Scorebook & Assessment preview directly under KPI grid
        if (isSubjectTeacher && state.scores.isNotEmpty()) {
            val activeAssign = state.scoreAssignments.find {
                it.classId == state.activeScoreClassId && it.subjectId == state.activeScoreSubjectId
            } ?: state.scoreAssignments.firstOrNull()
            EduCoreCard(modifier = Modifier.clickable { onNavigateTab("scores") }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Scorebook & Assessment",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                activeAssign?.let { "${it.className} · ${it.subjectName}" } ?: "Active class assessment",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(
                            onClick = { onNavigateTab("scores") },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("staff_scorebook_open_button"),
                        ) {
                            Text("Open", fontWeight = FontWeight.SemiBold)
                        }
                    }
                    state.scores.take(3).forEachIndexed { idx, sc ->
                        if (idx > 0) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                sc.student_name.ifBlank { sc.subject },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f).padding(end = 8.dp),
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (sc.breakdown.isNotEmpty()) {
                                    sc.breakdown.take(3).forEach { comp ->
                                        CompactMetricPill(text = "${comp.name.take(4)} ${comp.score.toInt()}/${comp.max.toInt()}")
                                    }
                                } else {
                                    CompactMetricPill(text = "CA ${sc.ca1 + sc.ca2}")
                                    CompactMetricPill(text = "Exam ${sc.exam}")
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (sc.grade.is_pass_grade) Emerald else SoftRed,
                                ) {
                                    Text(
                                        text = "${sc.total} · ${sc.grade.grade_letter}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = PureWhite,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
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
                        QuickActionTile("Fees", Icons.Outlined.AccountBalanceWallet, onClick = { onNavigateTab("payments") }, modifier = Modifier.weight(1f).testTag("staff_quick_action_fees"))
                        QuickActionTile("Ledger", Icons.Outlined.PeopleOutline, onClick = { onNavigateTab("classes") }, modifier = Modifier.weight(1f).testTag("staff_quick_action_ledger"))
                        QuickActionTile("Clock In", Icons.Outlined.QrCodeScanner, onClick = { onNavigateTab("staff_attendance") }, modifier = Modifier.weight(1f).testTag("staff_quick_action_clock"))
                        QuickActionTile("Messages", Icons.Outlined.MailOutline, onClick = { onNavigateTab("inbox") }, modifier = Modifier.weight(1f).testTag("staff_quick_action_messages"))
                    }
                    "admission_officer" -> {
                        QuickActionTile("Admit", Icons.Outlined.School, onClick = { onNavigateTab("schools") }, modifier = Modifier.weight(1f).testTag("staff_quick_action_admit"))
                        QuickActionTile("Students", Icons.Outlined.PeopleOutline, onClick = { onNavigateTab("classes") }, modifier = Modifier.weight(1f).testTag("staff_quick_action_students"))
                        QuickActionTile("Apply Form", Icons.Outlined.Assignment, onClick = { onNavigateTab("apply") }, modifier = Modifier.weight(1f).testTag("staff_quick_action_apply"))
                        QuickActionTile("Messages", Icons.Outlined.MailOutline, onClick = { onNavigateTab("inbox") }, modifier = Modifier.weight(1f).testTag("staff_quick_action_messages"))
                    }
                    "health_officer" -> {
                        QuickActionTile("Clinic", Icons.Outlined.MedicalServices, onClick = { onNavigateTab("health") }, modifier = Modifier.weight(1f).testTag("staff_quick_action_clinic"))
                        QuickActionTile("Students", Icons.Outlined.PeopleOutline, onClick = { onNavigateTab("classes") }, modifier = Modifier.weight(1f).testTag("staff_quick_action_students"))
                        QuickActionTile("Clock In", Icons.Outlined.QrCodeScanner, onClick = { onNavigateTab("staff_attendance") }, modifier = Modifier.weight(1f).testTag("staff_quick_action_clock"))
                        QuickActionTile("Messages", Icons.Outlined.MailOutline, onClick = { onNavigateTab("inbox") }, modifier = Modifier.weight(1f).testTag("staff_quick_action_messages"))
                    }
                    "admin" -> {
                        QuickActionTile("Attend", Icons.Outlined.CheckBox, onClick = { onNavigateTab("attend") }, modifier = Modifier.weight(1f).testTag("staff_quick_action_attend"))
                        QuickActionTile("Scores", Icons.Outlined.Grading, onClick = { onNavigateTab("scores") }, modifier = Modifier.weight(1f).testTag("staff_quick_action_scores"))
                        QuickActionTile("Fees", Icons.Outlined.AccountBalanceWallet, onClick = { onNavigateTab("payments") }, modifier = Modifier.weight(1f).testTag("staff_quick_action_fees"))
                        QuickActionTile("Messages", Icons.Outlined.MailOutline, onClick = { onNavigateTab("inbox") }, modifier = Modifier.weight(1f).testTag("staff_quick_action_messages"))
                    }
                    else -> {
                        if (isFormTeacher) {
                            QuickActionTile("Attend", Icons.Outlined.CheckBox, onClick = { onNavigateTab("attend") }, modifier = Modifier.weight(1f).testTag("staff_quick_action_attend"))
                        }
                        if (isSubjectTeacher) {
                            QuickActionTile("Scores", Icons.Outlined.Grading, onClick = { onNavigateTab("scores") }, modifier = Modifier.weight(1f).testTag("staff_quick_action_scores"))
                        }
                        QuickActionTile("Timetable", Icons.Outlined.Schedule, onClick = { onNavigateTab("timetable") }, modifier = Modifier.weight(1f).testTag("staff_quick_action_timetable"))
                        QuickActionTile("Clock In", Icons.Outlined.QrCodeScanner, onClick = { onNavigateTab("staff_attendance") }, modifier = Modifier.weight(1f).testTag("staff_quick_action_clock"))
                        if (!isFormTeacher || !isSubjectTeacher) {
                            QuickActionTile("Messages", Icons.Outlined.MailOutline, onClick = { onNavigateTab("inbox") }, modifier = Modifier.weight(1f).testTag("staff_quick_action_messages"))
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
                        itemsShown.add(Triple(notice.title, "${notice.audience} · ${formatHumanDateTime(notice.date, includeTime = false)}", if (!notice.isRead) "New" else "Notice"))
                    }
                    state.messages.take(2).forEach { msg ->
                        itemsShown.add(Triple(msg.subject, "${msg.senderName} · ${formatHumanDateTime(msg.date, includeTime = false)}", if (!msg.isRead) "New" else msg.status))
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
    Alpha37KpiCard(
        label = spec.label,
        value = spec.value,
        subtitle = "",
        icon = spec.icon,
        modifier = modifier,
    )
}
