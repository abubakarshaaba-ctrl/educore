package ng.educore.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import ng.educore.app.core.designsystem.components.EduCoreCard
import ng.educore.app.core.designsystem.components.HairlineListRow
import ng.educore.app.core.designsystem.components.QuickActionTile
import ng.educore.app.core.designsystem.components.SectionHeader
import ng.educore.app.core.designsystem.theme.*
import ng.educore.app.core.model.AgentTrendPoint
import ng.educore.app.ui.AppUiState
import ng.educore.app.ui.formatNaira
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class AdminMetricCardSpec(
    val title: String,
    val value: String,
    val subtitle: String,
    val topAccent: Color,
    val tintBg: Color,
    val icon: ImageVector,
    val iconTint: Color,
    val iconBg: Color,
    val targetTab: String,
)

@Composable
fun SchoolAdminDashboardScreen(
    state: AppUiState,
    onNavigateTab: (String) -> Unit,
) {
    val firstName = state.user?.name?.split(" ")?.firstOrNull().orEmpty().ifBlank { "Admin" }
    val tenant = state.tenant
    val schoolName = tenant?.name?.takeIf { it.isNotBlank() } ?: "EduCoreNG"
    val termSession = listOfNotNull(
        tenant?.current_term?.takeIf { it.isNotBlank() },
        tenant?.current_session?.takeIf { it.isNotBlank() },
    ).joinToString(" · ").ifBlank { "Active Session" }
    val todayLabel = SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault()).format(Date())
    val isDark = MaterialTheme.colorScheme.background == NightCanvas

    val billedRateText = if (state.stats.totalInvoiced > 0) {
        "${String.format(Locale.US, "%.1f", state.stats.collectionRate)}% of fees billed"
    } else {
        "No fees billed yet"
    }
    val hasAttendanceToday = state.adminAttendanceRecordedToday == true || state.stats.attendanceRate > 0.0
    val newStaffSub = state.adminNewStaffThisTerm?.let { "$it new this term" } ?: "Across the school"

    val cards = listOf(
        AdminMetricCardSpec(
            title = "Active students",
            value = state.stats.activeStudents.toString(),
            subtitle = "Currently enrolled",
            topAccent = Color(0xFF1D4ED8),
            tintBg = if (isDark) NightSurface else Color(0xFFF0F6FF),
            icon = Icons.Outlined.PeopleOutline,
            iconTint = Color(0xFF1D4ED8),
            iconBg = Color(0xFFDBEAFE),
            targetTab = "classes",
        ),
        AdminMetricCardSpec(
            title = "Active staff",
            value = state.stats.totalStaff.toString(),
            subtitle = newStaffSub,
            topAccent = Emerald,
            tintBg = if (isDark) NightSurface else Color(0xFFF0FDF4),
            icon = Icons.Outlined.PersonOutline,
            iconTint = Color(0xFF0369A1),
            iconBg = Color(0xFFE0F2FE),
            targetTab = "staff",
        ),
        AdminMetricCardSpec(
            title = "Class arms",
            value = state.stats.totalClasses.toString(),
            subtitle = "Across the school",
            topAccent = Color(0xFF7C3AED),
            tintBg = if (isDark) NightSurface else Color(0xFFF5F3FF),
            icon = Icons.Outlined.HomeWork,
            iconTint = Emerald,
            iconBg = Color(0xFFDCFCE7),
            targetTab = "classes",
        ),
        AdminMetricCardSpec(
            title = "Fees collected",
            value = formatNaira(state.stats.totalCollected),
            subtitle = billedRateText,
            topAccent = ChampagneGold,
            tintBg = if (isDark) NightSurface else Color(0xFFFFFBEB),
            icon = Icons.Outlined.CreditCard,
            iconTint = Color(0xFFB45309),
            iconBg = Color(0xFFFEF3C7),
            targetTab = "payments",
        ),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Welcome Header Card (matches live web School Admin Screenshot 14-26-12-22)
        EduCoreCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                color = if (isDark) NightText else MidnightNavy,
                                fontWeight = FontWeight.Bold,
                            )
                        ) { append("Welcome back, ") }
                        withStyle(
                            SpanStyle(
                                color = ChampagneGold,
                                fontWeight = FontWeight.Bold,
                            )
                        ) { append(firstName) }
                    },
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    "$schoolName · School overview",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(2.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MidnightNavy,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            Icons.Outlined.CalendarToday,
                            contentDescription = null,
                            tint = ChampagneGold,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            termSession,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = PureWhite,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Text(
                        todayLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    )
                }
            }
        }

        // 2x2 Colored Top-Accent KPI Cards
        cards.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                rowItems.forEach { card ->
                    AdminKpiCard(
                        spec = card,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigateTab(card.targetTab) },
                    )
                }
            }
        }

        // 5th KPI Card: Attendance today
        Row(modifier = Modifier.fillMaxWidth()) {
            AdminKpiCard(
                spec = AdminMetricCardSpec(
                    title = "Attendance today",
                    value = if (hasAttendanceToday) "${state.stats.attendanceRate.toInt()}%" else "—",
                    subtitle = if (hasAttendanceToday) "School-wide rate" else "Attendance not recorded yet",
                    topAccent = Color(0xFF1D4ED8),
                    tintBg = if (isDark) NightSurface else Color(0xFFF0F6FF),
                    icon = Icons.Outlined.EventAvailable,
                    iconTint = Color(0xFFBE185D),
                    iconBg = Color(0xFFFCE7F3),
                    targetTab = "attend",
                ),
                modifier = Modifier
                    .fillMaxWidth(0.5f)
                    .padding(end = 6.dp)
                    .clickable { onNavigateTab("attend") },
            )
        }

        // Summary Chips Row (Pending admissions & Open risk flags)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isDark) NightSurfaceAlt else Color(0xFFEFF6FF),
                modifier = Modifier.clickable { onNavigateTab("schools") },
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = if (isDark) ChampagneGold else MidnightNavy)) {
                            append("${state.stats.pendingAdmissions}")
                        }
                        withStyle(SpanStyle(color = if (isDark) NightText else SlateDark)) {
                            append(" pending admissions")
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isDark) NightSurfaceAlt else Color(0xFFFFFBEB),
                modifier = Modifier.clickable { onNavigateTab("analytics") },
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = if (isDark) ChampagneGold else MidnightNavy)) {
                            append("${state.adminOpenRiskFlags}")
                        }
                        withStyle(SpanStyle(color = if (isDark) NightText else SlateDark)) {
                            append(" open risk flags")
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                )
            }
        }

        // Enrolment trend chart card (live backend points only — no invented data)
        EduCoreCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "Enrolment trend",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "Current roster by admission month",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (state.adminEnrolmentTrend.isEmpty()) {
                    Text(
                        "Current active enrolment: ${state.stats.activeStudents} student(s) across ${state.stats.totalClasses} class arms. Monthly trend chart will populate as backend trend data is returned.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                } else {
                    EnrolmentTrendChart(
                        points = state.adminEnrolmentTrend,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp),
                    )
                }
            }
        }

        // Quick Actions
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Quick actions")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                QuickActionTile("Attend", Icons.Outlined.CheckBox, onClick = { onNavigateTab("attend") }, modifier = Modifier.weight(1f))
                QuickActionTile("Scores", Icons.Outlined.Grading, onClick = { onNavigateTab("scores") }, modifier = Modifier.weight(1f))
                QuickActionTile("Fees", Icons.Outlined.AccountBalanceWallet, onClick = { onNavigateTab("payments") }, modifier = Modifier.weight(1f))
                QuickActionTile("Admit", Icons.Outlined.School, onClick = { onNavigateTab("schools") }, modifier = Modifier.weight(1f))
            }
        }

        // Notices & Messages Preview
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
                    state.announcements.take(2).forEach { n ->
                        itemsShown.add(Triple(n.title, "${n.audience} · ${n.date.take(10)}", if (!n.isRead) "New" else "Notice"))
                    }
                    state.messages.take(2).forEach { m ->
                        itemsShown.add(Triple(m.subject, "${m.senderName} · ${m.date.take(10)}", if (!m.isRead) "New" else m.status))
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
private fun AdminKpiCard(
    spec: AdminMetricCardSpec,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = spec.tintBg,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.5.dp)
                    .background(spec.topAccent),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        spec.title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(spec.iconBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            spec.icon,
                            contentDescription = null,
                            tint = spec.iconTint,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Text(
                    spec.value,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    spec.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun EnrolmentTrendChart(
    points: List<AgentTrendPoint>,
    modifier: Modifier = Modifier,
) {
    val maxVal = (points.maxOfOrNull { it.value } ?: 1).coerceAtLeast(1)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 8.dp, vertical = 8.dp),
        ) {
            val stepX = if (points.size > 1) size.width / (points.size - 1) else size.width
            val coords = points.mapIndexed { idx, pt ->
                val x = if (points.size > 1) idx * stepX else size.width / 2f
                val ratio = (pt.value.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                val y = size.height * (0.9f - ratio * 0.78f)
                Offset(x, y)
            }
            val linePath = Path().apply {
                coords.forEachIndexed { idx, off ->
                    if (idx == 0) moveTo(off.x, off.y) else lineTo(off.x, off.y)
                }
            }
            val areaPath = Path().apply {
                addPath(linePath)
                lineTo(coords.last().x, size.height)
                lineTo(coords.first().x, size.height)
                close()
            }
            drawPath(
                path = areaPath,
                brush = Brush.verticalGradient(
                    colors = listOf(ChampagneGold.copy(alpha = 0.28f), ChampagneGold.copy(alpha = 0.04f)),
                ),
            )
            drawPath(
                path = linePath,
                color = ChampagneGold,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
            )
            coords.forEach { pt ->
                drawCircle(color = ChampagneGold, radius = 4.5.dp.toPx(), center = pt)
                drawCircle(color = PureWhite, radius = 2.2.dp.toPx(), center = pt)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            points.forEach { pt ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(pt.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${pt.value}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun SchoolSubjectsScreen(state: AppUiState) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Subjects & Curriculum", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        EduCoreCard {
            if (state.subjects.isEmpty()) {
                HairlineListRow("No subjects returned", "Configured school subjects will appear here once synced.", showDivider = false)
            } else {
                state.subjects.forEachIndexed { idx, sub ->
                    HairlineListRow(
                        title = sub.name,
                        subtitle = sub.code.takeIf { it.isNotBlank() }?.let { "Code: $it" } ?: "School subject",
                        showDivider = idx != state.subjects.lastIndex,
                    )
                }
            }
        }
        if (state.classLevels.isNotEmpty()) {
            SectionHeader("Class levels")
            EduCoreCard {
                state.classLevels.forEachIndexed { idx, lvl ->
                    HairlineListRow(
                        title = lvl.name,
                        subtitle = lvl.arms.takeIf { it.isNotEmpty() }?.joinToString(", ").orEmpty().ifBlank { "Configured level" },
                        showDivider = idx != state.classLevels.lastIndex,
                    )
                }
            }
        }
    }
}

@Composable
fun SchoolStaffDirectoryScreen(
    state: AppUiState,
    onOpenAttendance: () -> Unit,
) {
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
            Text("Staff Directory", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            OutlinedButton(onClick = onOpenAttendance, shape = RoundedCornerShape(10.dp)) {
                Text("Staff Attendance", style = MaterialTheme.typography.labelMedium)
            }
        }
        EduCoreCard {
            when {
                state.staffDirectory.isNotEmpty() -> {
                    state.staffDirectory.forEachIndexed { idx, st ->
                        val meta = listOfNotNull(
                            st.staffId.takeIf { it.isNotBlank() },
                            st.role.takeIf { it.isNotBlank() },
                            st.department.takeIf { it.isNotBlank() },
                        ).joinToString(" · ")
                        HairlineListRow(
                            title = st.name,
                            subtitle = meta.ifBlank { st.email },
                            trailingText = st.status.replaceFirstChar { it.uppercase() },
                            trailingColor = if (st.status.equals("active", true)) Emerald else MaterialTheme.colorScheme.onSurfaceVariant,
                            showDivider = idx != state.staffDirectory.lastIndex,
                        )
                    }
                }
                state.staffAttendanceOverview.isNotEmpty() -> {
                    state.staffAttendanceOverview.forEachIndexed { idx, rec ->
                        HairlineListRow(
                            title = rec.staffName.ifBlank { "Staff Member" },
                            subtitle = listOfNotNull(rec.staffId.takeIf { it.isNotBlank() }, rec.clockInTime.takeIf { it.isNotBlank() }?.let { "In: $it" }).joinToString(" · "),
                            trailingText = rec.status.replaceFirstChar { it.uppercase() },
                            trailingColor = if (rec.status.equals("present", true)) Emerald else SoftRed,
                            showDivider = idx != state.staffAttendanceOverview.lastIndex,
                        )
                    }
                }
                else -> {
                    HairlineListRow(
                        "Total active staff: ${state.stats.totalStaff}",
                        "Tap Staff Attendance to review daily clock-in logs. Full staff directory list appears when returned by the management API.",
                        showDivider = false,
                    )
                }
            }
        }
    }
}

@Composable
fun SchoolAnalyticsScreen(
    state: AppUiState,
    onNavigateTab: (String) -> Unit,
) {
    val debtors = state.fees.filter { it.outstanding > 0.0 }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Analytics & Financial Report", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            EduCoreCard(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Total billed", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatNaira(state.stats.totalInvoiced), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
            }
            EduCoreCard(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Total collected", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatNaira(state.stats.totalCollected), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Emerald)
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            EduCoreCard(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Outstanding", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatNaira(state.stats.totalOutstanding), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = SoftRed)
                }
            }
            EduCoreCard(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Open risk flags", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${state.adminOpenRiskFlags}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = ChampagneGold)
                }
            }
        }
        if (state.adminEnrolmentTrend.isNotEmpty()) {
            EduCoreCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enrolment trend", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    EnrolmentTrendChart(points = state.adminEnrolmentTrend, modifier = Modifier.fillMaxWidth().height(170.dp))
                }
            }
        }
        SectionHeader("Top fee debtors (${debtors.size})", actionLabel = "Open Fees", onActionClick = { onNavigateTab("payments") })
        EduCoreCard {
            if (debtors.isEmpty()) {
                HairlineListRow("No unpaid invoices", "All student invoices are currently settled.", showDivider = false)
            } else {
                debtors.sortedByDescending { it.outstanding }.take(10).forEachIndexed { idx, inv ->
                    HairlineListRow(
                        title = inv.student_name.ifBlank { inv.ref },
                        subtitle = "${inv.class_name} · ${inv.ref}",
                        trailingText = formatNaira(inv.outstanding),
                        trailingColor = SoftRed,
                        showDivider = idx != debtors.take(10).lastIndex,
                        onClick = { onNavigateTab("payments") },
                    )
                }
            }
        }
    }
}

@Composable
fun SchoolSettingsOverviewScreen(
    state: AppUiState,
    onNavigateTab: (String) -> Unit,
) {
    val tenant = state.tenant
    val sub = state.subscriptionSummary
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("School Settings", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        EduCoreCard {
            HairlineListRow("School name", tenant?.name ?: "EduCoreNG", showDivider = true)
            HairlineListRow("School code / slug", tenant?.subdomain ?: "—", showDivider = true)
            HairlineListRow("Current session", tenant?.current_session?.ifBlank { "—" } ?: "—", showDivider = true)
            HairlineListRow("Current term", tenant?.current_term?.ifBlank { "—" } ?: "—", showDivider = true)
            HairlineListRow("Subscription state", sub?.state?.replaceFirstChar { it.uppercase() } ?: tenant?.status?.replaceFirstChar { it.uppercase() } ?: "Active", showDivider = true)
            HairlineListRow(
                "Student capacity",
                if (sub != null) "${sub.activeStudents} / ${sub.capacity} used (${sub.remainingSlots} remaining)" else "${state.stats.activeStudents} enrolled",
                showDivider = false,
            )
        }
        Button(
            onClick = { onNavigateTab("billing") },
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
            modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
            Text("Manage Subscription & Billing")
        }
        OutlinedButton(
            onClick = { onNavigateTab("contact") },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
            Text("Contact & Support")
        }
    }
}
