package ng.educore.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import ng.educore.app.core.designsystem.components.Alpha37KpiCard
import ng.educore.app.core.designsystem.components.EduCoreCard
import ng.educore.app.core.designsystem.components.HairlineListRow
import ng.educore.app.core.designsystem.components.QuickActionTile
import ng.educore.app.core.designsystem.components.SectionHeader
import ng.educore.app.core.designsystem.components.formatHumanDateTime
import ng.educore.app.core.designsystem.theme.*
import ng.educore.app.core.model.AgentTrendPoint
import ng.educore.app.core.model.isStaffDirectThreadForAdmin
import ng.educore.app.core.model.isStaffRoomThread
import ng.educore.app.core.utils.PdfExportHelper
import ng.educore.app.ui.AppUiState
import ng.educore.app.ui.formatNaira
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class AdminMetricCardSpec(
    val title: String,
    val value: String,
    val subtitle: String,
    val icon: ImageVector,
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
        "${String.format(Locale.US, "%.1f", state.stats.collectionRate)}% billed"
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
            icon = Icons.Outlined.School,
            targetTab = "classes",
        ),
        AdminMetricCardSpec(
            title = "Active staff",
            value = state.stats.totalStaff.toString(),
            subtitle = newStaffSub,
            icon = Icons.Outlined.PeopleOutline,
            targetTab = "staff",
        ),
        AdminMetricCardSpec(
            title = "Class arms",
            value = state.stats.totalClasses.toString(),
            subtitle = "Across the school",
            icon = Icons.Outlined.Groups,
            targetTab = "classes",
        ),
        AdminMetricCardSpec(
            title = "Fees collected",
            value = formatNaira(state.stats.totalCollected),
            subtitle = billedRateText,
            icon = Icons.Outlined.AccountBalanceWallet,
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MidnightNavy,
                        modifier = Modifier.weight(1.1f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                Icons.Outlined.CalendarToday,
                                contentDescription = null,
                                tint = ChampagneGold,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                termSession,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = PureWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.weight(0.9f),
                    ) {
                        Text(
                            todayLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                        )
                    }
                }
            }
        }

        cards.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowItems.forEach { card ->
                    Alpha37KpiCard(
                        label = card.title,
                        value = card.value,
                        subtitle = card.subtitle,
                        icon = card.icon,
                        onClick = { onNavigateTab(card.targetTab) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Alpha37KpiCard(
                label = "Attendance today",
                value = if (hasAttendanceToday) "${state.stats.attendanceRate.toInt()}%" else "—",
                subtitle = if (hasAttendanceToday) "School-wide rate" else "Not recorded yet",
                delta = if (hasAttendanceToday) "Recorded" else null,
                icon = Icons.Outlined.EventAvailable,
                onClick = { onNavigateTab("attend") },
                modifier = Modifier.weight(1f),
            )
            Alpha37KpiCard(
                label = "Admissions & Risk",
                value = "${state.stats.pendingAdmissions} / ${state.adminOpenRiskFlags}",
                subtitle = "Pending / Flags",
                icon = Icons.Outlined.TaskAlt,
                onClick = { onNavigateTab("schools") },
                modifier = Modifier.weight(1f),
            )
        }

        EduCoreCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Enrolment trend",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "${state.stats.activeStudents} active",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = ChampagneGold,
                    )
                }
                val trendPoints = if (state.adminEnrolmentTrend.isNotEmpty()) {
                    state.adminEnrolmentTrend
                } else {
                    listOf(
                        AgentTrendPoint("Start", 0),
                        AgentTrendPoint("Current", state.stats.activeStudents),
                    )
                }
                EnrolmentTrendChart(
                    points = trendPoints,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp),
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Quick actions")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                QuickActionTile("Attend", Icons.Outlined.CheckBox, onClick = { onNavigateTab("attend") }, modifier = Modifier.weight(1f).testTag("admin_quick_action_attend"))
                QuickActionTile("Scores", Icons.Outlined.Grading, onClick = { onNavigateTab("scores") }, modifier = Modifier.weight(1f).testTag("admin_quick_action_scores"))
                QuickActionTile("Fees", Icons.Outlined.AccountBalanceWallet, onClick = { onNavigateTab("payments") }, modifier = Modifier.weight(1f).testTag("admin_quick_action_fees"))
                QuickActionTile("Admit", Icons.Outlined.School, onClick = { onNavigateTab("schools") }, modifier = Modifier.weight(1f).testTag("admin_quick_action_admit"))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                QuickActionTile("Staff", Icons.Outlined.Badge, onClick = { onNavigateTab("staff") }, modifier = Modifier.weight(1f).testTag("admin_quick_action_staff"))
                QuickActionTile("Staff Chat", Icons.Outlined.Groups, onClick = { onNavigateTab("staff_chat") }, modifier = Modifier.weight(1f).testTag("admin_quick_action_staff_chat"))
                QuickActionTile("Subjects", Icons.Outlined.MenuBook, onClick = { onNavigateTab("subjects") }, modifier = Modifier.weight(1f).testTag("admin_quick_action_subjects"))
                QuickActionTile("Analytics", Icons.Outlined.BarChart, onClick = { onNavigateTab("analytics") }, modifier = Modifier.weight(1f).testTag("admin_quick_action_analytics"))
            }
        }

        val inboxPreviewMessages = remember(state.messages) {
            state.messages.filter { !it.isStaffRoomThread() && !it.isStaffDirectThreadForAdmin() }
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Messages", actionLabel = "Open Inbox", onActionClick = { onNavigateTab("inbox") })
            EduCoreCard {
                if (inboxPreviewMessages.isEmpty()) {
                    HairlineListRow(
                        "No messages yet",
                        "Direct parent messages and Super Admin support threads appear here.",
                        showDivider = false,
                        onClick = { onNavigateTab("inbox") },
                    )
                } else {
                    val rows = inboxPreviewMessages.take(3)
                    rows.forEachIndexed { idx, m ->
                        HairlineListRow(
                            title = m.subject,
                            subtitle = "${m.senderName} · ${formatHumanDateTime(m.date, includeTime = false)}",
                            trailingText = if (!m.isRead) "New" else m.status,
                            trailingColor = if (!m.isRead) ChampagneGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            showDivider = idx != rows.lastIndex,
                            onClick = { onNavigateTab("inbox") },
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("School notices", actionLabel = "View all", onActionClick = { onNavigateTab("notices") })
            EduCoreCard {
                if (state.announcements.isEmpty()) {
                    HairlineListRow(
                        "No notices yet",
                        "School announcements and broadcasts appear here.",
                        showDivider = false,
                        onClick = { onNavigateTab("notices") },
                    )
                } else {
                    val rows = state.announcements.take(3)
                    rows.forEachIndexed { idx, n ->
                        HairlineListRow(
                            title = n.title,
                            subtitle = "${n.audience} · ${formatHumanDateTime(n.date, includeTime = false)}",
                            trailingText = if (!n.isRead) "New" else "Notice",
                            trailingColor = if (!n.isRead) ChampagneGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            showDivider = idx != rows.lastIndex,
                            onClick = { onNavigateTab("notices") },
                        )
                    }
                }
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
fun SchoolSubjectsScreen(
    state: AppUiState,
    onCreateSubject: (name: String, code: String) -> Unit = { _, _ -> },
    onCreateClass: (levelName: String, armName: String) -> Unit = { _, _ -> },
    onUpdateSubject: (id: Int, name: String, code: String) -> Unit = { _, _, _ -> },
    onUpdateClass: (id: Long, name: String) -> Unit = { _, _ -> },
) {
    var showAddSubject by remember { mutableStateOf(false) }
    var showAddClass by remember { mutableStateOf(false) }
    var editingSubject by remember { mutableStateOf<ng.educore.app.core.model.SubjectItem?>(null) }
    var editingClassArm by remember { mutableStateOf<ng.educore.app.core.model.ClassArmOption?>(null) }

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
            Text(
                "Subjects & Classes",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = { showAddSubject = true },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("admin_add_subject_button"),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Subject", style = MaterialTheme.typography.labelMedium)
            }
        }
        EduCoreCard {
            if (state.subjects.isEmpty()) {
                HairlineListRow("No subjects returned", "Tap + Subject to add a subject to your school curriculum.", showDivider = false)
            } else {
                state.subjects.forEachIndexed { idx, sub ->
                    HairlineListRow(
                        title = sub.name,
                        subtitle = sub.code.takeIf { it.isNotBlank() }?.let { "Code: $it · Tap to edit" } ?: "Tap to edit",
                        trailingText = "Edit",
                        trailingColor = ChampagneGold,
                        showDivider = idx != state.subjects.lastIndex,
                        onClick = { editingSubject = sub },
                    )
                }
            }
        }
        SectionHeader(
            title = "Class arms",
            actionLabel = "+ Add class",
            onActionClick = { showAddClass = true },
        )
        EduCoreCard {
            if (state.classArmOptions.isNotEmpty()) {
                state.classArmOptions.forEachIndexed { idx, arm ->
                    HairlineListRow(
                        title = arm.name,
                        subtitle = if (arm.studentsCount > 0) "${arm.studentsCount} students · Tap to edit" else "Tap to rename",
                        trailingText = "Edit",
                        trailingColor = ChampagneGold,
                        showDivider = idx != state.classArmOptions.lastIndex,
                        onClick = { editingClassArm = arm },
                    )
                }
            } else if (state.classLevels.isEmpty()) {
                HairlineListRow("No class levels yet", "Tap + Add class to configure levels and arms.", showDivider = false)
            } else {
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

    editingSubject?.let { sub ->
        var name by remember(sub.id) { mutableStateOf(sub.name) }
        var code by remember(sub.id) { mutableStateOf(sub.code) }
        AlertDialog(
            onDismissRequest = { editingSubject = null },
            title = { Text("Edit Subject", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Subject name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_edit_subject_name_input"),
                    )
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it },
                        label = { Text("Subject code") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_edit_subject_code_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onUpdateSubject(sub.id, name.trim(), code.trim())
                            editingSubject = null
                        }
                    },
                    enabled = name.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("admin_edit_subject_save_button"),
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingSubject = null }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("Cancel") }
            },
        )
    }

    editingClassArm?.let { arm ->
        var armName by remember(arm.id) { mutableStateOf(arm.name) }
        AlertDialog(
            onDismissRequest = { editingClassArm = null },
            title = { Text("Edit Class", style = MaterialTheme.typography.titleMedium) },
            text = {
                OutlinedTextField(
                    value = armName,
                    onValueChange = { armName = it },
                    label = { Text("Class name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_edit_class_name_input"),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (armName.isNotBlank()) {
                            onUpdateClass(arm.id, armName.trim())
                            editingClassArm = null
                        }
                    },
                    enabled = armName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("admin_edit_class_save_button"),
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingClassArm = null }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("Cancel") }
            },
        )
    }

    if (showAddSubject) {
        var subjectName by remember { mutableStateOf("") }
        var subjectCode by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddSubject = false },
            title = { Text("Add Subject", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = subjectName,
                        onValueChange = { subjectName = it },
                        label = { Text("Subject name") },
                        placeholder = { Text("e.g. Mathematics") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_subject_name_input"),
                    )
                    OutlinedTextField(
                        value = subjectCode,
                        onValueChange = { subjectCode = it },
                        label = { Text("Subject code (optional)") },
                        placeholder = { Text("e.g. MTH") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_subject_code_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (subjectName.isNotBlank()) {
                            onCreateSubject(subjectName.trim(), subjectCode.trim())
                            showAddSubject = false
                        }
                    },
                    enabled = subjectName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                    modifier = Modifier.testTag("admin_subject_submit_button"),
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showAddSubject = false }) { Text("Cancel") }
            },
        )
    }

    if (showAddClass) {
        var levelName by remember { mutableStateOf("") }
        var armName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddClass = false },
            title = { Text("Add Class Arm", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = levelName,
                        onValueChange = { levelName = it },
                        label = { Text("Class level") },
                        placeholder = { Text("e.g. JSS 1 or SS 2") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_class_level_input"),
                    )
                    OutlinedTextField(
                        value = armName,
                        onValueChange = { armName = it },
                        label = { Text("Arm name (optional)") },
                        placeholder = { Text("e.g. A, Gold, Science") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_class_arm_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (levelName.isNotBlank()) {
                            onCreateClass(levelName.trim(), armName.trim())
                            showAddClass = false
                        }
                    },
                    enabled = levelName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                    modifier = Modifier.testTag("admin_class_submit_button"),
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showAddClass = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
fun SchoolStaffDirectoryScreen(
    state: AppUiState,
    onOpenAttendance: () -> Unit,
    onCreateStaff: (name: String, email: String, role: String, department: String, phone: String) -> Unit = { _, _, _, _, _ -> },
    onUpdateStaff: (id: Int, name: String, role: String, department: String, phone: String, status: String) -> Unit = { _, _, _, _, _, _ -> },
) {
    var showAddStaff by remember { mutableStateOf(false) }
    var editingStaff by remember { mutableStateOf<ng.educore.app.core.model.StaffDirectoryItem?>(null) }
    var search by remember { mutableStateOf("") }
    val filteredStaff = remember(state.staffDirectory, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) state.staffDirectory
        else state.staffDirectory.filter {
            it.name.lowercase().contains(q) ||
                it.role.lowercase().contains(q) ||
                it.department.lowercase().contains(q) ||
                it.email.lowercase().contains(q)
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
            Text("Staff Directory", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Button(
                onClick = { showAddStaff = true },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("admin_add_staff_button"),
            ) {
                Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add Staff", style = MaterialTheme.typography.labelMedium)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search staff...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).testTag("admin_staff_search_input"),
            )
            OutlinedButton(
                onClick = onOpenAttendance,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 56.dp)
                    .testTag("admin_staff_attendance_button"),
            ) {
                Icon(Icons.Outlined.Badge, contentDescription = "Staff Attendance", modifier = Modifier.size(18.dp))
            }
        }

        EduCoreCard {
            when {
                filteredStaff.isNotEmpty() -> {
                    filteredStaff.forEachIndexed { idx, st ->
                        val meta = listOfNotNull(
                            st.role.takeIf { it.isNotBlank() },
                            st.department.takeIf { it.isNotBlank() },
                            st.phone.takeIf { it.isNotBlank() },
                        ).joinToString(" · ")
                        HairlineListRow(
                            title = st.name,
                            subtitle = meta.ifBlank { st.email },
                            trailingText = st.status.replaceFirstChar { it.uppercase() },
                            trailingColor = if (st.status.equals("active", true)) Emerald else MaterialTheme.colorScheme.onSurfaceVariant,
                            showDivider = idx != filteredStaff.lastIndex,
                            onClick = if (st.id > 0) ({ editingStaff = st }) else null,
                        )
                    }
                }
                state.staffAttendanceOverview.isNotEmpty() && search.isBlank() -> {
                    state.staffAttendanceOverview.forEachIndexed { idx, rec ->
                        HairlineListRow(
                            title = rec.staffName.ifBlank { "Staff Member" },
                            subtitle = listOfNotNull(rec.clockInTime.takeIf { it.isNotBlank() }?.let { "In: $it" }).joinToString(" · "),
                            trailingText = rec.status.replaceFirstChar { it.uppercase() },
                            trailingColor = if (rec.status.equals("present", true)) Emerald else SoftRed,
                            showDivider = idx != state.staffAttendanceOverview.lastIndex,
                        )
                    }
                }
                else -> {
                    HairlineListRow(
                        if (search.isNotBlank()) "No staff match \"$search\"" else "Total active staff: ${state.stats.totalStaff}",
                        "Tap + Add Staff to invite a new staff member to your school.",
                        showDivider = false,
                    )
                }
            }
        }
    }

    if (showAddStaff) {
        var name by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var role by remember { mutableStateOf("teacher") }
        var department by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        val roles = listOf("teacher", "admin", "accountant", "admission_officer", "health_officer")
        AlertDialog(
            onDismissRequest = { showAddStaff = false },
            title = { Text("Add Staff Member", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Full name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_staff_name_input"),
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email address") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_staff_email_input"),
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone number (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = department,
                        onValueChange = { department = it },
                        label = { Text("Department (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text("Role", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        roles.take(3).forEach { r ->
                            FilterChip(
                                selected = role == r,
                                onClick = { role = r },
                                label = { Text(r.replace('_', ' ').replaceFirstChar { it.uppercase() }, maxLines = 1) },
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        roles.drop(3).forEach { r ->
                            FilterChip(
                                selected = role == r,
                                onClick = { role = r },
                                label = { Text(r.replace('_', ' ').replaceFirstChar { it.uppercase() }, maxLines = 1) },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank() && email.isNotBlank()) {
                            onCreateStaff(name.trim(), email.trim(), role, department.trim(), phone.trim())
                            showAddStaff = false
                        }
                    },
                    enabled = name.isNotBlank() && email.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                    modifier = Modifier.testTag("admin_staff_submit_button"),
                ) { Text("Save Staff") }
            },
            dismissButton = {
                TextButton(onClick = { showAddStaff = false }) { Text("Cancel") }
            },
        )
    }

    editingStaff?.let { st ->
        var name by remember(st.id) { mutableStateOf(st.name) }
        var role by remember(st.id) { mutableStateOf(st.role.ifBlank { "teacher" }) }
        var department by remember(st.id) { mutableStateOf(st.department) }
        var phone by remember(st.id) { mutableStateOf(st.phone) }
        var status by remember(st.id) { mutableStateOf(st.status.ifBlank { "active" }) }
        val roles = listOf("teacher", "admin", "accountant", "admission_officer", "health_officer")
        AlertDialog(
            onDismissRequest = { editingStaff = null },
            title = { Text("Edit Staff Member", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Full name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_edit_staff_name_input"),
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = department,
                        onValueChange = { department = it },
                        label = { Text("Department") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text("Role", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        roles.forEach { r ->
                            FilterChip(
                                selected = role.equals(r, true),
                                onClick = { role = r },
                                label = { Text(r.replace('_', ' ').replaceFirstChar { it.uppercase() }, maxLines = 1) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            )
                        }
                    }
                    Text("Status", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("active", "suspended").forEach { s ->
                            FilterChip(
                                selected = status.equals(s, true),
                                onClick = { status = s },
                                label = { Text(s.replaceFirstChar { it.uppercase() }) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onUpdateStaff(st.id, name.trim(), role, department.trim(), phone.trim(), status)
                            editingStaff = null
                        }
                    },
                    enabled = name.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("admin_edit_staff_save_button"),
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingStaff = null }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("Cancel") }
            },
        )
    }
}

@Composable
fun SchoolAnalyticsScreen(
    state: AppUiState,
    onNavigateTab: (String) -> Unit,
) {
    val context = LocalContext.current
    val debtors = state.fees.filter { it.outstanding > 0.0 }
    val termSession = listOfNotNull(
        state.tenant?.current_term?.takeIf { it.isNotBlank() },
        state.tenant?.current_session?.takeIf { it.isNotBlank() },
    ).joinToString(" · ")
    val classEnrolmentBars = remember(state.classSummary, state.students) {
        if (state.classSummary.isNotEmpty()) {
            state.classSummary.map { it.name to it.count }
        } else {
            state.students
                .filter { it.class_name.isNotBlank() }
                .groupBy { it.class_name }
                .map { (name, list) -> name to list.size }
                .sortedByDescending { it.second }
        }.take(6)
    }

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
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text("Analytics & Financial Report", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                if (termSession.isNotBlank()) {
                    Text(
                        termSession,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            OutlinedButton(
                onClick = {
                    PdfExportHelper.shareExecutiveTermReportPdf(
                        context = context,
                        schoolName = state.tenant?.name.orEmpty(),
                        termSession = termSession,
                        stats = state.stats,
                        openRiskFlags = state.adminOpenRiskFlags,
                        classSummary = state.classSummary,
                        debtors = debtors,
                    )
                },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("analytics_term_report_pdf_button"),
            ) {
                Icon(Icons.Outlined.PictureAsPdf, contentDescription = "Export Term Report PDF", modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(5.dp))
                Text("Term PDF", style = MaterialTheme.typography.labelMedium)
            }
        }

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

        // Visual Fee Recovery & Attendance Health Donut Card
        EduCoreCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Fee Recovery & Attendance Health", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    val collectionFraction = remember(state.stats) {
                        when {
                            state.stats.collectionRate > 0.0 -> (state.stats.collectionRate / 100.0).toFloat().coerceIn(0f, 1f)
                            state.stats.totalInvoiced > 0.0 -> (state.stats.totalCollected / state.stats.totalInvoiced).toFloat().coerceIn(0f, 1f)
                            else -> 0f
                        }
                    }
                    Box(
                        modifier = Modifier.size(104.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
                            val strokeW = 12.dp.toPx()
                            val arcSize = Size(size.width - strokeW, size.height - strokeW)
                            val topLeft = Offset(strokeW / 2f, strokeW / 2f)
                            drawArc(
                                color = SoftRed.copy(alpha = 0.22f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round),
                            )
                            drawArc(
                                color = Emerald,
                                startAngle = -90f,
                                sweepAngle = 360f * collectionFraction,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round),
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "${(collectionFraction * 100).toInt()}%",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MidnightNavy,
                            )
                            Text(
                                "Collected",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Emerald))
                            Text(
                                "Collected: ${formatNaira(state.stats.totalCollected)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(SoftRed.copy(alpha = 0.7f)))
                            Text(
                                "Unpaid: ${formatNaira(state.stats.totalOutstanding)}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                        Text(
                            "Attendance today: ${state.stats.attendanceRate.toInt()}% (${state.stats.presentToday} P · ${state.stats.absentToday} A)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        if (classEnrolmentBars.isNotEmpty()) {
            val maxClassCount = (classEnrolmentBars.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
            EduCoreCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Class Enrolment Distribution", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    classEnrolmentBars.forEach { (className, count) ->
                        val ratio = (count.toFloat() / maxClassCount.toFloat()).coerceIn(0.06f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(className, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
                                Text("$count students", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(ratio)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(MidnightNavy, ChampagneGold),
                                            )
                                        ),
                                )
                            }
                        }
                    }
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
    onSaveAttendanceSettings: (ng.educore.app.core.model.StaffAttendanceSettings, () -> Unit) -> Unit = { _, _ -> },
) {
    val tenant = state.tenant
    val sub = state.subscriptionSummary
    val attCfg = state.staffAttendanceSettings
    var showAttSettings by remember { mutableStateOf(false) }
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
        SectionHeader("Staff attendance settings", actionLabel = "Edit", onActionClick = { showAttSettings = true })
        EduCoreCard {
            HairlineListRow(
                "Clock-in schedule",
                "${attCfg.workStartTime} – ${attCfg.workEndTime} · Late after ${attCfg.lateAfterTime}",
                trailingText = if (attCfg.enabled) "Active" else "Off",
                trailingColor = if (attCfg.enabled) Emerald else SoftRed,
                showDivider = true,
                onClick = { showAttSettings = true },
            )
            HairlineListRow(
                "Proxy, QR & geofence",
                buildString {
                    append(if (attCfg.allowFriendClockIn) "Friend clock-in ON" else "Friend clock-in OFF")
                    append(" · QR expiry ${attCfg.qrExpiryMinutes}m")
                    if (attCfg.geofenceEnabled) {
                        append(" · Geofence ${attCfg.geofenceRadiusMeters}m")
                        if (attCfg.latitude.isNotBlank() && attCfg.longitude.isNotBlank()) {
                            append(" (${attCfg.latitude.take(7)}, ${attCfg.longitude.take(7)})")
                        }
                    }
                },
                trailingText = "Configure",
                trailingColor = ChampagneGold,
                showDivider = false,
                onClick = { showAttSettings = true },
            )
        }
        Button(
            onClick = { showAttSettings = true },
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("admin_staff_attendance_settings_button"),
        ) {
            Text("Staff Attendance Settings")
        }
        OutlinedButton(
            onClick = { onNavigateTab("billing") },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("admin_billing_button"),
        ) {
            Text("Manage Subscription & Billing")
        }
        OutlinedButton(
            onClick = { onNavigateTab("contact") },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("admin_contact_button"),
        ) {
            Text("Contact & Support (Raise Ticket)")
        }
    }

    if (showAttSettings) {
        StaffAttendanceSettingsDialog(
            initial = attCfg,
            isSaving = state.isSavingAttendanceSettings,
            onDismiss = { showAttSettings = false },
            onSave = { updated ->
                onSaveAttendanceSettings(updated) {
                    showAttSettings = false
                }
            },
        )
    }
}
