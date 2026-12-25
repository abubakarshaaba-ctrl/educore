package ng.educore.app.ui.screens

import android.app.DatePickerDialog
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ng.educore.app.core.designsystem.components.*
import ng.educore.app.core.designsystem.theme.*
import ng.educore.app.core.model.InvoiceRecord
import ng.educore.app.core.model.ScoreRecord
import ng.educore.app.core.model.StudentRecord
import ng.educore.app.core.utils.CsvExportHelper
import ng.educore.app.core.utils.PdfExportHelper
import ng.educore.app.ui.AppUiState
import ng.educore.app.ui.formatNaira
import ng.educore.app.ui.portalRole
import ng.educore.app.ui.roleGroup
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private fun shiftIsoDate(isoDate: String, daysDelta: Int): String {
    return runCatching {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        fmt.parse(isoDate)?.let { cal.time = it }
        cal.add(Calendar.DAY_OF_MONTH, daysDelta)
        fmt.format(cal.time)
    }.getOrDefault(isoDate)
}

private fun formatCompNum(v: Double): String {
    return if (v % 1.0 == 0.0) v.toInt().toString() else String.format(Locale.US, "%.1f", v)
}

private fun abbreviateCompName(raw: String): String {
    val clean = raw.trim()
    return when {
        clean.equals("Test 1", true) || clean.equals("Test1", true) -> "T1"
        clean.equals("Test 2", true) || clean.equals("Test2", true) -> "T2"
        clean.equals("Test 3", true) || clean.equals("Test3", true) -> "T3"
        clean.equals("Exam", true) || clean.equals("Examination", true) -> "Exam"
        clean.length > 8 -> clean.take(7) + "…"
        else -> clean
    }
}

@Composable
fun AttendanceScreen(
    state: AppUiState,
    onMarkStatus: (studentId: Int, status: String) -> Unit,
    onMarkSessionStatus: (studentId: Int, session: String, status: String) -> Unit = { id, _, s -> onMarkStatus(id, s) },
    onMarkAll: (status: String) -> Unit,
    onMarkAllSession: (session: String, status: String) -> Unit = { _, s -> onMarkAll(s) },
    onLoadClassDate: (classArmId: Long, date: String) -> Unit,
    onLoadDate: (date: String) -> Unit,
    onSelectSession: (session: String) -> Unit = {},
    onSave: () -> Unit,
    onSyncDrafts: () -> Unit = {},
    onFollowUpGuardianInApp: (recipientHint: String, subject: String, body: String) -> Unit = { _, _, _ -> },
) {
    val context = LocalContext.current
    val todayIso = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val activeDate = state.attendanceDate.ifBlank { todayIso }
    var dateInput by remember(activeDate) { mutableStateOf(activeDate) }
    val activeArmName = state.classArmOptions.find { it.id == state.activeClassArmId }?.name
        ?: state.attendanceRows.firstOrNull()?.class_name
        ?: "Class Register"

    val displayDate = remember(dateInput) {
        runCatching {
            val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateInput)
            if (d != null) SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(d) else dateInput
        }.getOrDefault(dateInput)
    }

    val morningPresent = state.attendanceRows.count { it.morningStatus != "absent" }
    val morningAbsent = state.attendanceRows.count { it.morningStatus == "absent" }
    val afternoonPresent = state.attendanceRows.count { it.afternoonStatus != "absent" }
    val afternoonAbsent = state.attendanceRows.count { it.afternoonStatus == "absent" }

    fun openDatePicker() {
        val cal = Calendar.getInstance()
        runCatching {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateInput)?.let { cal.time = it }
        }
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val picked = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth)
                dateInput = picked
                onLoadDate(picked)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH),
        ).show()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val pendingAttDrafts = state.offlineDrafts.count { it.type == "attendance" }
        if (pendingAttDrafts > 0) {
            OfflineDraftBanner(
                count = pendingAttDrafts,
                label = "attendance roll call(s)",
                isSyncing = state.isSyncingDrafts,
                onSync = onSyncDrafts,
            )
        }
        if (state.classArmOptions.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.classArmOptions.forEach { arm ->
                    val selected = state.activeClassArmId == arm.id
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) MidnightNavy else MaterialTheme.colorScheme.surface,
                        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable { onLoadClassDate(arm.id, dateInput.ifBlank { todayIso }) },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (arm.studentsCount > 0) "${arm.name} (${arm.studentsCount})" else arm.name,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) PureWhite else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
            }
        }

        EduCoreCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            activeArmName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "${state.attendanceRows.size} students enrolled",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (state.attendanceRows.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = Emerald.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, Emerald.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable { onMarkAll("present") }
                                .testTag("attendance_all_present_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(Icons.Outlined.DoneAll, contentDescription = null, tint = Emerald, modifier = Modifier.size(16.dp))
                                Text(
                                    "All Present",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Emerald,
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        IconButton(
                            onClick = {
                                val prev = shiftIsoDate(dateInput.ifBlank { todayIso }, -1)
                                dateInput = prev
                                onLoadDate(prev)
                            },
                        ) {
                            Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous day")
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable { openDatePicker() }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                Icons.Outlined.CalendarToday,
                                contentDescription = null,
                                tint = ChampagneGold,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                displayDate,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = {
                                val next = shiftIsoDate(dateInput.ifBlank { todayIso }, 1)
                                dateInput = next
                                onLoadDate(next)
                            },
                        ) {
                            Icon(Icons.Outlined.ChevronRight, contentDescription = "Next day")
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Emerald.copy(alpha = 0.08f),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable { onMarkAllSession("morning", "present") },
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Morning · Tap all P", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Emerald)
                            Text(
                                "$morningPresent P · $morningAbsent A",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ChampagneGold.copy(alpha = 0.12f),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable { onMarkAllSession("afternoon", "present") },
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Afternoon · Tap all P", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = ChampagneGold)
                            Text(
                                "$afternoonPresent P · $afternoonAbsent A",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }

        SectionHeader("Student register")

        EduCoreCard {
            if (state.attendanceRows.isEmpty()) {
                HairlineListRow(
                    "No students found",
                    "Select a class arm or add students to begin marking attendance.",
                    showDivider = false,
                )
            } else {
                state.attendanceRows.forEachIndexed { idx, row ->
                    val morningAbsentSel = row.morningStatus == "absent"
                    val afternoonAbsentSel = row.afternoonStatus == "absent"
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(MidnightNavy.copy(alpha = 0.08f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "${idx + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MidnightNavy,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${row.first_name} ${row.last_name}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    row.admission_no.ifBlank { row.class_name },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                horizontalAlignment = Alignment.End,
                            ) {
                                SessionToggleRow(
                                    prefix = "AM",
                                    isAbsent = morningAbsentSel,
                                    onSelect = { onMarkSessionStatus(row.id, "morning", it) },
                                )
                                SessionToggleRow(
                                    prefix = "PM",
                                    isAbsent = afternoonAbsentSel,
                                    onSelect = { onMarkSessionStatus(row.id, "afternoon", it) },
                                )
                            }
                        }
                        if (idx != state.attendanceRows.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (state.attendanceRows.isNotEmpty()) {
                OutlinedButton(
                    onClick = {
                        PdfExportHelper.shareStudentAttendancePdf(
                            context = context,
                            schoolName = state.tenant?.name.orEmpty(),
                            className = activeArmName,
                            date = activeDate,
                            rows = state.attendanceRows,
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("attendance_export_pdf_button"),
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = "Export Attendance Register PDF", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Register PDF")
                }
            }
            Button(
                onClick = onSave,
                enabled = state.attendanceRows.isNotEmpty() && !state.isSavingAttendance,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("attendance_save_button"),
            ) {
                if (state.isSavingAttendance) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = PureWhite,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Saving...", style = MaterialTheme.typography.labelLarge)
                } else {
                    Text(
                        "Save Attendance",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }

        val absentRows = remember(state.attendanceRows) {
            state.attendanceRows.filter {
                it.morningStatus.equals("absent", true) || it.afternoonStatus.equals("absent", true)
            }
        }
        if (absentRows.isNotEmpty()) {
            SectionHeader("Today's Absentees (${absentRows.size})")
            EduCoreCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    absentRows.forEachIndexed { idx, absRow ->
                        val studentMatch = state.students.find {
                            it.id == absRow.id ||
                                (absRow.admission_no.isNotBlank() && it.admission_no.equals(absRow.admission_no, true))
                        }
                        val fullName = "${absRow.first_name} ${absRow.last_name}".trim().ifBlank { "Student #${absRow.id}" }
                        val guardianPhone = studentMatch?.phone.orEmpty().trim()
                        val guardianName = studentMatch?.guardian.orEmpty().trim()
                        val absentPeriod = when {
                            absRow.morningStatus.equals("absent", true) && absRow.afternoonStatus.equals("absent", true) -> "Full day (AM & PM)"
                            absRow.morningStatus.equals("absent", true) -> "Morning session"
                            else -> "Afternoon session"
                        }
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        fullName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val sub = listOfNotNull(
                                        absentPeriod,
                                        guardianName.takeIf { it.isNotBlank() }?.let { "Guardian: $it" },
                                    ).joinToString(" · ")
                                    Text(
                                        sub,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SoftRed,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (guardianPhone.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$guardianPhone"))
                                            runCatching { context.startActivity(dialIntent) }.onFailure {
                                                Toast.makeText(context, "Unable to open phone dialer.", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("absentee_call_button_${absRow.id}"),
                                    ) {
                                        Icon(Icons.Outlined.Call, contentDescription = "Call Guardian", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Call", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        val school = state.tenant?.name.orEmpty().ifBlank { "EduCoreNG School" }
                                        val msg = buildString {
                                            append("Hello${if (guardianName.isNotBlank()) " $guardianName" else " Guardian"},\n\n")
                                            append("This is an attendance update from $school. ")
                                            append("$fullName (${absRow.class_name.ifBlank { activeArmName }}) was marked absent during $absentPeriod on $displayDate.\n\n")
                                            append("Kindly let the school office know if everything is alright. Thank you.")
                                        }
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "Attendance Follow-up • $fullName")
                                            putExtra(Intent.EXTRA_TEXT, msg)
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, "Follow up with Guardian"))
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("absentee_message_button_${absRow.id}"),
                                ) {
                                    Icon(Icons.Outlined.Share, contentDescription = "Share Guardian Update", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Share", style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val school = state.tenant?.name.orEmpty().ifBlank { "EduCoreNG School" }
                                        val subj = "Attendance Follow-up · $fullName"
                                        val body = buildString {
                                            append("Hello${if (guardianName.isNotBlank()) " $guardianName" else " Guardian"},\n\n")
                                            append("This is an attendance update from $school. ")
                                            append("$fullName (${absRow.class_name.ifBlank { activeArmName }}) was marked absent during $absentPeriod on $displayDate.\n\n")
                                            append("Kindly let us know if everything is alright.")
                                        }
                                        onFollowUpGuardianInApp(guardianName, subj, body)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("absentee_dm_button_${absRow.id}"),
                                ) {
                                    Icon(Icons.Outlined.MailOutline, contentDescription = "In-App DM Guardian", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("DM", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            if (idx != absentRows.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionToggleRow(
    prefix: String,
    isAbsent: Boolean,
    onSelect: (String) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text(
            prefix,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        listOf("present" to "P", "absent" to "A").forEach { (status, label) ->
            val active = if (status == "absent") isAbsent else !isAbsent
            val bg = when {
                active && status == "present" -> Emerald
                active && status == "absent" -> SoftRed
                else -> MaterialTheme.colorScheme.surface
            }
            val fg = if (active) PureWhite else MaterialTheme.colorScheme.onSurface
            Surface(
                shape = RoundedCornerShape(7.dp),
                color = bg,
                border = if (active) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .defaultMinSize(minWidth = 36.dp, minHeight = 36.dp)
                    .clickable { onSelect(status) },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = fg,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClassesRosterScreen(
    state: AppUiState,
    onEnrollStudent: (first: String, last: String, gender: String, className: String, guardian: String, phone: String) -> Unit,
    onUpdateStudent: (id: Int, first: String, last: String, gender: String, status: String, guardian: String, phone: String) -> Unit = { _, _, _, _, _, _, _ -> },
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var selectedArm by remember { mutableStateOf("All") }
    var showEnrollDialog by remember { mutableStateOf(false) }
    var editingStudent by remember { mutableStateOf<StudentRecord?>(null) }
    val portalRole = state.user?.portalRole()
    val canEnroll = portalRole in listOf("super_admin", "admin", "admission_officer")
    val canEditStudent = portalRole in listOf("super_admin", "admin")

    val availableArms = remember(state.classArms, state.students) {
        if (state.classArms.isNotEmpty()) state.classArms
        else state.students.map { it.class_name }.distinct().sorted()
    }

    val filtered = remember(state.students, query, selectedArm) {
        val q = query.trim().lowercase()
        state.students.filter { st ->
            val matchesArm = selectedArm == "All" || st.class_name == selectedArm
            val matchesQuery = q.isEmpty() ||
                "${st.first_name} ${st.last_name} ${st.class_name} ${st.admission_no} ${st.guardian} ${st.phone}".lowercase().contains(q)
            matchesArm && matchesQuery
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (portalRole == "parent") "My children" else "Classes & roster",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (portalRole != "parent" && filtered.isNotEmpty()) {
                    OutlinedButton(
                        onClick = {
                            CsvExportHelper.shareStudentsCsv(
                                context = context,
                                schoolName = state.tenant?.name.orEmpty(),
                                filterLabel = selectedArm,
                                students = filtered,
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("roster_export_csv_button"),
                    ) {
                        Icon(Icons.Outlined.Description, contentDescription = "Export Roster CSV", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("CSV", style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (canEnroll) {
                    Button(
                        onClick = { showEnrollDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("enroll_student_button"),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Enroll", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search name, class, guardian, or ID…") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("roster_search_input"),
        )

        if (availableArms.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("All").plus(availableArms).forEach { arm ->
                    FilterChip(
                        selected = selectedArm == arm,
                        onClick = { selectedArm = arm },
                        label = { Text(arm, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    )
                }
            }
        }

        EduCoreCard {
            if (filtered.isEmpty()) {
                HairlineListRow("No matching students", "Try a different search term or class filter.", showDivider = false)
            } else {
                filtered.forEachIndexed { idx, s ->
                    val cleanClass = s.class_name.takeIf { it.isNotBlank() && !it.trimStart().startsWith("{") }.orEmpty()
                    if (portalRole == "parent") {
                        val subLine = listOfNotNull(
                            s.admission_no.takeIf { it.isNotBlank() },
                            cleanClass.takeIf { it.isNotBlank() },
                        ).joinToString(" · ")
                        HairlineListRow(
                            title = "${s.first_name} ${s.last_name}".trim(),
                            subtitle = subLine.ifBlank { "Student" },
                            showDivider = idx != filtered.lastIndex,
                        )
                    } else {
                        val guardianLine = buildString {
                            if (s.guardian.isNotBlank()) append("Guardian: ${s.guardian}")
                            if (s.phone.isNotBlank()) {
                                if (isNotEmpty()) append(" · ")
                                append(s.phone)
                            }
                        }
                        HairlineListRow(
                            title = "${s.first_name} ${s.last_name}",
                            subtitle = if (guardianLine.isNotEmpty()) {
                                "$cleanClass · ${s.admission_no}\n$guardianLine"
                            } else {
                                "$cleanClass · ${s.admission_no}"
                            },
                            trailingText = if (canEditStudent) "Edit · ${s.status.replaceFirstChar { it.uppercase() }}" else s.status.replaceFirstChar { it.uppercase() },
                            trailingColor = if (s.status.equals("active", true)) Emerald else ChampagneGold,
                            showDivider = idx != filtered.lastIndex,
                            onClick = if (canEditStudent && s.id > 0) ({ editingStudent = s }) else null,
                        )
                    }
                }
            }
        }

        SectionHeader("Weekly timetable")
        EduCoreCard {
            if (state.timetable.isEmpty()) {
                HairlineListRow("No timetable entries", "Schedule updates appear here.", showDivider = false)
            } else {
                state.timetable.forEachIndexed { idx, entry ->
                    HairlineListRow(
                        title = entry.subject,
                        subtitle = "${entry.period} · ${entry.class_name} · ${entry.room}",
                        leadingText = entry.day.take(3),
                        showDivider = idx != state.timetable.lastIndex,
                    )
                }
            }
        }
    }

    if (showEnrollDialog) {
        val arms = availableArms.ifEmpty { listOf("JSS 1 A", "JSS 1 B", "JSS 2 A", "JSS 3 A", "SSS 1 A", "SSS 2 A", "SSS 3 A") }
        var first by remember { mutableStateOf("") }
        var last by remember { mutableStateOf("") }
        var gender by remember { mutableStateOf("Female") }
        var genderExpanded by remember { mutableStateOf(false) }
        var className by remember { mutableStateOf(arms.first()) }
        var classExpanded by remember { mutableStateOf(false) }
        var guardian by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showEnrollDialog = false },
            title = { Text("Enroll new student", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(value = first, onValueChange = { first = it }, label = { Text("First name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = last, onValueChange = { last = it }, label = { Text("Last name") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                    ExposedDropdownMenuBox(
                        expanded = classExpanded,
                        onExpandedChange = { classExpanded = !classExpanded },
                    ) {
                        OutlinedTextField(
                            value = className,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Class arm") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = classExpanded) },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth(),
                        )
                        ExposedDropdownMenu(
                            expanded = classExpanded,
                            onDismissRequest = { classExpanded = false },
                        ) {
                            arms.forEach { arm ->
                                DropdownMenuItem(
                                    text = { Text(arm) },
                                    onClick = {
                                        className = arm
                                        classExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = genderExpanded,
                        onExpandedChange = { genderExpanded = !genderExpanded },
                    ) {
                        OutlinedTextField(
                            value = gender,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Gender") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = genderExpanded) },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth(),
                        )
                        ExposedDropdownMenu(
                            expanded = genderExpanded,
                            onDismissRequest = { genderExpanded = false },
                        ) {
                            listOf("Female", "Male").forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option) },
                                    onClick = {
                                        gender = option
                                        genderExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    OutlinedTextField(value = guardian, onValueChange = { guardian = it }, label = { Text("Guardian name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text(
                        "An initial termly invoice is generated automatically on enrollment.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (first.isNotBlank() && last.isNotBlank()) {
                        onEnrollStudent(first, last, gender, className, guardian, phone)
                        showEnrollDialog = false
                    }
                }) { Text("Enroll") }
            },
            dismissButton = {
                TextButton(onClick = { showEnrollDialog = false }) { Text("Cancel") }
            },
        )
    }

    editingStudent?.let { st ->
        var first by remember(st.id) { mutableStateOf(st.first_name) }
        var last by remember(st.id) { mutableStateOf(st.last_name) }
        var gender by remember(st.id) { mutableStateOf(st.gender.ifBlank { "Female" }) }
        var status by remember(st.id) { mutableStateOf(st.status.ifBlank { "active" }) }
        var guardian by remember(st.id) { mutableStateOf(st.guardian) }
        var phone by remember(st.id) { mutableStateOf(st.phone) }
        AlertDialog(
            onDismissRequest = { editingStudent = null },
            title = { Text("Edit student", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(value = first, onValueChange = { first = it }, label = { Text("First name") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("edit_student_first_input"))
                    OutlinedTextField(value = last, onValueChange = { last = it }, label = { Text("Last name") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("edit_student_last_input"))
                    Text("Gender", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Male", "Female").forEach { g ->
                            FilterChip(
                                selected = gender.equals(g, true),
                                onClick = { gender = g },
                                label = { Text(g) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            )
                        }
                    }
                    Text("Status", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("active", "inactive", "suspended", "graduated").forEach { s ->
                            FilterChip(
                                selected = status.equals(s, true),
                                onClick = { status = s },
                                label = { Text(s.replaceFirstChar { it.uppercase() }) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            )
                        }
                    }
                    OutlinedTextField(value = guardian, onValueChange = { guardian = it }, label = { Text("Guardian name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (first.isNotBlank()) {
                            onUpdateStudent(st.id, first.trim(), last.trim(), gender, status, guardian.trim(), phone.trim())
                            editingStudent = null
                        }
                    },
                    enabled = first.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("edit_student_save_button"),
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingStudent = null }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("Cancel") }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScoresScreen(
    state: AppUiState,
    onSelectAssignment: (classId: Long, subjectId: Long) -> Unit,
    onRecordScore: (studentId: Int, componentScores: Map<Long, Double>) -> Unit,
    onRecordBulkScores: (scoresByStudent: Map<Int, Map<Long, Double>>, onSuccess: () -> Unit) -> Unit = { _, _ -> },
    onSyncDrafts: () -> Unit = {},
) {
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }
    var showBulkDialog by remember { mutableStateOf(false) }
    var editingStudentId by remember { mutableStateOf<Int?>(null) }
    val portalRole = state.user?.portalRole()
    val canEdit = portalRole in listOf("super_admin", "admin", "teacher")
    val isParent = portalRole == "parent"
    val availablePeriods = remember(state.scores, state.tenant?.current_term, state.tenant?.current_session) {
        val set = linkedSetOf<String>()
        val cur = listOfNotNull(
            state.tenant?.current_term?.takeIf { it.isNotBlank() },
            state.tenant?.current_session?.takeIf { it.isNotBlank() },
        ).joinToString(" · ")
        if (cur.isNotBlank()) set.add(cur)
        state.scores.forEach { sc ->
            val p = listOfNotNull(sc.term.takeIf { it.isNotBlank() }, sc.session.takeIf { it.isNotBlank() }).joinToString(" · ")
            if (p.isNotBlank()) set.add(p)
        }
        set.toList()
    }
    var selectedPeriod by remember(state.parentSelectedPeriod, availablePeriods) {
        mutableStateOf(
            state.parentSelectedPeriod.takeIf { it.isNotBlank() && it in availablePeriods } ?: "All"
        )
    }
    val displayedScores = remember(state.scores, isParent, selectedPeriod) {
        if (!isParent || selectedPeriod == "All") state.scores
        else state.scores.filter { sc ->
            val p = listOfNotNull(sc.term.takeIf { it.isNotBlank() }, sc.session.takeIf { it.isNotBlank() }).joinToString(" · ")
            p.equals(selectedPeriod, ignoreCase = true) || (sc.term.isNotBlank() && selectedPeriod.contains(sc.term, true))
        }
    }
    val scale = state.waecScale
    val activeAssignment = state.scoreAssignments.find {
        it.classId == state.activeScoreClassId && it.subjectId == state.activeScoreSubjectId
    } ?: state.scoreAssignments.firstOrNull()

    val entryStudents = remember(state.scores, state.students, activeAssignment) {
        val fromScores = state.scores.map { it.student_id to it.student_name }.distinctBy { it.first }
        val classRoster = state.students
            .filter { activeAssignment == null || it.class_name.equals(activeAssignment.className, ignoreCase = true) }
            .map { it.id to "${it.first_name} ${it.last_name}" }
        (fromScores + classRoster).distinctBy { it.first }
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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    if (canEdit) "Scorebook & Assessment" else "Published Results",
                    style = MaterialTheme.typography.titleLarge,
                )
                activeAssignment?.let {
                    Text(
                        "${it.className} · ${it.subjectName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (canEdit && state.scoreAssessments.isNotEmpty() && entryStudents.isNotEmpty()) {
                Button(
                    onClick = {
                        editingStudentId = entryStudents.first().first
                        showAddDialog = true
                    },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("record_score_button"),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Record", style = MaterialTheme.typography.labelMedium)
                }
            } else if (!canEdit && displayedScores.isNotEmpty()) {
                OutlinedButton(
                    onClick = {
                        val activeStudent = state.activeChildId?.let { cid -> state.students.find { it.id == cid } }
                            ?: state.students.firstOrNull()
                        val fullName = activeStudent?.let { "${it.first_name} ${it.last_name}".trim() }
                            ?: state.user?.name.orEmpty()
                        val periodLine = if (selectedPeriod != "All") selectedPeriod else listOfNotNull(
                            state.tenant?.current_term?.takeIf { it.isNotBlank() },
                            state.tenant?.current_session?.takeIf { it.isNotBlank() },
                        ).joinToString(" · ")
                        PdfExportHelper.shareReportCardPdf(
                            context = context,
                            schoolName = state.tenant?.name.orEmpty(),
                            termSession = periodLine,
                            studentName = fullName,
                            studentNumber = activeStudent?.admission_no.orEmpty(),
                            className = activeStudent?.class_name.orEmpty(),
                            scores = displayedScores,
                            attendanceRate = state.stats.attendanceRate,
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("scores_share_pdf_button"),
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = "Share Report Card PDF", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("PDF", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        if (canEdit && ((state.scoreAssessments.isNotEmpty() && entryStudents.isNotEmpty()) || displayedScores.isNotEmpty())) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (state.scoreAssessments.isNotEmpty() && entryStudents.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { showBulkDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("bulk_score_button"),
                    ) {
                        Icon(Icons.Outlined.GridOn, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Bulk Grid Entry (${entryStudents.size})")
                    }
                }
                if (displayedScores.isNotEmpty()) {
                    OutlinedButton(
                        onClick = {
                            val termLine = listOfNotNull(
                                state.tenant?.current_term?.takeIf { it.isNotBlank() },
                                state.tenant?.current_session?.takeIf { it.isNotBlank() },
                            ).joinToString(" · ")
                            PdfExportHelper.shareClassBroadsheetPdf(
                                context = context,
                                schoolName = state.tenant?.name.orEmpty(),
                                termSession = termLine,
                                className = activeAssignment?.className ?: displayedScores.firstOrNull()?.class_name.orEmpty(),
                                subjectName = activeAssignment?.subjectName ?: displayedScores.firstOrNull()?.subject.orEmpty(),
                                scores = displayedScores,
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("scores_broadsheet_pdf_button"),
                    ) {
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = "Export Broadsheet PDF", modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Broadsheet PDF")
                    }
                    OutlinedButton(
                        onClick = {
                            CsvExportHelper.shareScoresCsv(
                                context = context,
                                schoolName = state.tenant?.name.orEmpty(),
                                className = activeAssignment?.className ?: displayedScores.firstOrNull()?.class_name.orEmpty(),
                                subjectName = activeAssignment?.subjectName ?: displayedScores.firstOrNull()?.subject.orEmpty(),
                                scores = displayedScores,
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("scores_export_csv_button"),
                    ) {
                        Icon(Icons.Outlined.Description, contentDescription = "Export Scores CSV", modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export CSV")
                    }
                }
            }
        }

        val pendingScoreDrafts = state.offlineDrafts.count { it.type == "score" }
        if (canEdit && pendingScoreDrafts > 0) {
            OfflineDraftBanner(
                count = pendingScoreDrafts,
                label = "score update(s)",
                isSyncing = state.isSyncingDrafts,
                onSync = onSyncDrafts,
            )
        }

        if (canEdit && state.scoreAssignments.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.scoreAssignments.forEach { assign ->
                    val selected = assign.classId == state.activeScoreClassId && assign.subjectId == state.activeScoreSubjectId
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectAssignment(assign.classId, assign.subjectId) },
                        label = { Text("${assign.className} · ${assign.subjectName}", style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    )
                }
            }
        }

        if (canEdit && state.scoreAssessments.isNotEmpty()) {
            val totalMax = state.scoreAssessments.sumOf { it.max }
            EduCoreCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            state.scoreTemplateName.takeIf { it.isNotBlank() } ?: "Assessment Template",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        CompactMetricPill(
                            text = "Max ${formatCompNum(totalMax)}",
                            containerColor = MidnightNavy.copy(alpha = 0.08f),
                            contentColor = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        state.scoreAssessments.forEach { comp ->
                            CompactMetricPill(text = "${abbreviateCompName(comp.name)} (${formatCompNum(comp.max)})")
                        }
                    }
                }
            }
        }

        if (isParent && availablePeriods.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("All").plus(availablePeriods).forEach { period ->
                    FilterChip(
                        selected = selectedPeriod == period,
                        onClick = { selectedPeriod = period },
                        label = { Text(period, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    )
                }
            }
        }

        EduCoreCard {
            if (displayedScores.isEmpty()) {
                HairlineListRow(
                    title = if (canEdit) "No scores recorded yet" else "No published results yet",
                    subtitle = if (canEdit && state.scoreAssessments.isEmpty()) {
                        "Select an assigned class & subject with an assessment template."
                    } else if (canEdit) {
                        "Tap Record to enter scores against the school's assessment template."
                    } else {
                        "Published term results for the selected term/session will appear here."
                    },
                    showDivider = false,
                )
            } else {
                displayedScores.forEachIndexed { idx, sc ->
                    val gradeBadge = sc.grade.grade_letter.takeIf { it.isNotBlank() }
                    val scoreBadgeText = if (gradeBadge != null) "${sc.total} · $gradeBadge" else "${sc.total}"
                    val badgeColor = if (sc.grade.is_pass_grade) Emerald else SoftRed
                    val chips = if (sc.breakdown.isNotEmpty()) {
                        sc.breakdown.map { "${abbreviateCompName(it.name)} ${formatCompNum(it.score)}/${formatCompNum(it.max)}" }
                    } else {
                        listOf("CA1 ${sc.ca1}", "CA2 ${sc.ca2}", "Exam ${sc.exam}")
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (canEdit && state.scoreAssessments.isNotEmpty()) {
                                    Modifier.clickable {
                                        editingStudentId = sc.student_id
                                        showAddDialog = true
                                    }
                                } else Modifier
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                Text(
                                    text = if (canEdit) sc.student_name else sc.subject,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = buildString {
                                        append(if (canEdit) "${sc.subject} · ${sc.class_name}" else "${sc.student_name} · ${sc.class_name}")
                                        sc.grade.remark.takeIf { it.isNotBlank() }?.let { append(" · $it") }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            StatusChipBadge(text = scoreBadgeText, color = badgeColor)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            chips.forEach { chip ->
                                CompactMetricPill(text = chip)
                            }
                        }
                    }
                    if (idx != displayedScores.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    }
                }
            }
        }

        if (scale.isNotEmpty()) {
            SectionHeader("School Grading Scale")
            EduCoreCard {
                scale.forEachIndexed { idx, g ->
                    HairlineListRow(
                        title = "${g.grade_letter} · ${g.remark}",
                        subtitle = "${g.min_score} – ${g.max_score}%",
                        leadingText = if (g.grade_point > 0) "P${g.grade_point}" else null,
                        trailingText = if (g.is_pass_grade) "Pass" else "Fail",
                        trailingColor = if (g.is_pass_grade) Emerald else SoftRed,
                        showDivider = idx != scale.lastIndex,
                    )
                }
            }
        }
    }

    if (showAddDialog && state.scoreAssessments.isNotEmpty() && entryStudents.isNotEmpty()) {
        var selectedStudentId by remember(editingStudentId) {
            mutableStateOf(editingStudentId ?: entryStudents.first().first)
        }
        var studentExpanded by remember { mutableStateOf(false) }
        val existingRecord: ScoreRecord? = state.scores.find { it.student_id == selectedStudentId }
        val inputValues = remember(selectedStudentId, state.activeScoreClassId, state.activeScoreSubjectId) {
            mutableStateMapOf<Long, String>().apply {
                state.scoreAssessments.forEach { meta ->
                    val existingComp = existingRecord?.breakdown?.find { it.assessmentId == meta.id }?.score
                    put(meta.id, existingComp?.let { formatCompNum(it) } ?: "")
                }
            }
        }

        val selectedStudentName = entryStudents.find { it.first == selectedStudentId }?.second ?: "Student"
        val rawSum = state.scoreAssessments.sumOf { meta ->
            (inputValues[meta.id]?.toDoubleOrNull() ?: 0.0).coerceIn(0.0, meta.max)
        }
        val maxSum = state.scoreAssessments.sumOf { it.max }.coerceAtLeast(1.0)
        val previewPercent = ((rawSum / maxSum) * 100.0).roundToInt().coerceIn(0, 100)
        val previewGrade = scale.find { previewPercent in it.min_score..it.max_score }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = {
                Text(
                    activeAssignment?.let { "${it.subjectName} · ${it.className}" } ?: "Record Assessment Score",
                    style = MaterialTheme.typography.titleMedium,
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ExposedDropdownMenuBox(
                        expanded = studentExpanded,
                        onExpandedChange = { studentExpanded = !studentExpanded },
                    ) {
                        OutlinedTextField(
                            value = selectedStudentName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Student") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = studentExpanded) },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth(),
                        )
                        ExposedDropdownMenu(
                            expanded = studentExpanded,
                            onDismissRequest = { studentExpanded = false },
                        ) {
                            entryStudents.forEach { (id, fullName) ->
                                DropdownMenuItem(
                                    text = { Text(fullName) },
                                    onClick = {
                                        selectedStudentId = id
                                        studentExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    state.scoreAssessments.forEach { meta ->
                        val currentText = inputValues[meta.id].orEmpty()
                        val parsedVal = currentText.toDoubleOrNull()
                        val exceedsMax = parsedVal != null && parsedVal > meta.max
                        OutlinedTextField(
                            value = currentText,
                            onValueChange = { raw ->
                                val filtered = raw.filter { it.isDigit() || it == '.' }
                                inputValues[meta.id] = filtered
                            },
                            isError = exceedsMax,
                            label = { Text("${meta.name} (Max ${formatCompNum(meta.max)})") },
                            supportingText = if (exceedsMax) {
                                { Text("Cannot exceed ${formatCompNum(meta.max)}") }
                            } else null,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    val hasInvalidInput = state.scoreAssessments.any { meta ->
                        val v = inputValues[meta.id]?.toDoubleOrNull()
                        v != null && (v < 0.0 || v > meta.max)
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "Total: ${formatCompNum(rawSum)} / ${formatCompNum(maxSum)} ($previewPercent%)",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (previewGrade?.is_pass_grade != false) Emerald else SoftRed,
                            )
                            previewGrade?.let {
                                Text(
                                    "Grade: ${it.grade_letter}${if (it.remark.isNotBlank()) " · ${it.remark}" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    if (hasInvalidInput) {
                        Text(
                            "Please enter valid scores within each component's maximum limit.",
                            style = MaterialTheme.typography.labelSmall,
                            color = SoftRed,
                        )
                    }
                }
            },
            confirmButton = {
                val hasInvalidInput = state.scoreAssessments.any { meta ->
                    val v = inputValues[meta.id]?.toDoubleOrNull()
                    v != null && (v < 0.0 || v > meta.max)
                }
                TextButton(
                    enabled = !hasInvalidInput,
                    onClick = {
                        val payload = state.scoreAssessments.associate { meta ->
                            val v = (inputValues[meta.id]?.toDoubleOrNull() ?: 0.0).coerceIn(0.0, meta.max)
                            meta.id to v
                        }
                        onRecordScore(selectedStudentId, payload)
                        showAddDialog = false
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showBulkDialog && state.scoreAssessments.isNotEmpty() && entryStudents.isNotEmpty()) {
        BulkScoreEntryDialog(
            title = activeAssignment?.let { "${it.className} · ${it.subjectName}" } ?: "Bulk Scorebook Entry",
            students = entryStudents,
            assessments = state.scoreAssessments,
            existingScores = state.scores,
            scale = scale,
            isSaving = state.isSavingBulkScores,
            onDismiss = { showBulkDialog = false },
            onSaveAll = { payload ->
                onRecordBulkScores(payload) { showBulkDialog = false }
            },
        )
    }
}

@Composable
private fun BulkScoreEntryDialog(
    title: String,
    students: List<Pair<Int, String>>,
    assessments: List<ng.educore.app.core.model.ScoreAssessmentMeta>,
    existingScores: List<ScoreRecord>,
    scale: List<ng.educore.app.core.model.WaecGradeScaleItem>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSaveAll: (Map<Int, Map<Long, Double>>) -> Unit,
) {
    var search by remember { mutableStateOf("") }
    val grid = remember(students, assessments, existingScores) {
        mutableStateMapOf<Int, MutableMap<Long, String>>().apply {
            students.forEach { (studentId, _) ->
                val rec = existingScores.find { it.student_id == studentId }
                val compMap = mutableStateMapOf<Long, String>()
                assessments.forEach { meta ->
                    val existing = rec?.breakdown?.find { it.assessmentId == meta.id }?.score
                    compMap[meta.id] = existing?.let { formatCompNum(it) } ?: ""
                }
                put(studentId, compMap)
            }
        }
    }
    val filteredStudents = remember(students, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) students else students.filter { it.second.lowercase().contains(q) }
    }
    val maxSum = remember(assessments) { assessments.sumOf { it.max }.coerceAtLeast(1.0) }
    val hasAnyInvalid = students.any { (sid, _) ->
        val row = grid[sid]
        assessments.any { meta ->
            val v = row?.get(meta.id)?.toDoubleOrNull()
            v != null && (v < 0.0 || v > meta.max)
        }
    }
    val modifiedStudentCount = students.count { (sid, _) ->
        val row = grid[sid]
        assessments.any { meta -> !row?.get(meta.id).isNullOrBlank() }
    }

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f)
                .padding(horizontal = 14.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Bulk Scorebook Grid", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { if (!isSaving) onDismiss() }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close bulk score grid")
                    }
                }

                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Filter student name") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(filteredStudents, key = { it.first }) { (sid, name) ->
                        val rowMap = grid.getOrPut(sid) { mutableStateMapOf() }
                        val sum = assessments.sumOf { meta ->
                            (rowMap[meta.id]?.toDoubleOrNull() ?: 0.0).coerceIn(0.0, meta.max)
                        }
                        val pct = ((sum / maxSum) * 100.0).roundToInt().coerceIn(0, 100)
                        val g = scale.find { pct in it.min_score..it.max_score }

                        EduCoreCard {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val badgeLabel = buildString {
                                        append(formatCompNum(sum))
                                        g?.grade_letter?.takeIf { it.isNotBlank() }?.let { append(" · $it") }
                                    }
                                    StatusChipBadge(
                                        text = badgeLabel,
                                        color = if (g?.is_pass_grade != false) Emerald else SoftRed,
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    assessments.forEach { meta ->
                                        val txt = rowMap[meta.id].orEmpty()
                                        val parsed = txt.toDoubleOrNull()
                                        val isErr = parsed != null && (parsed < 0.0 || parsed > meta.max)
                                        OutlinedTextField(
                                            value = txt,
                                            onValueChange = { raw ->
                                                rowMap[meta.id] = raw.filter { it.isDigit() || it == '.' }
                                            },
                                            label = { Text("${abbreviateCompName(meta.name)}/${formatCompNum(meta.max)}", maxLines = 1) },
                                            isError = isErr,
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            modifier = Modifier.width(104.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { if (!isSaving) onDismiss() },
                        enabled = !isSaving,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            val payload = linkedMapOf<Int, Map<Long, Double>>()
                            students.forEach { (sid, _) ->
                                val row = grid[sid] ?: return@forEach
                                if (assessments.any { !row[it.id].isNullOrBlank() }) {
                                    payload[sid] = assessments.associate { meta ->
                                        meta.id to (row[meta.id]?.toDoubleOrNull() ?: 0.0).coerceIn(0.0, meta.max)
                                    }
                                }
                            }
                            onSaveAll(payload)
                        },
                        enabled = !isSaving && !hasAnyInvalid && modifiedStudentCount > 0,
                        modifier = Modifier
                            .weight(1.4f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("bulk_score_save_button"),
                    ) {
                        Text(if (isSaving) "Saving..." else "Save All ($modifiedStudentCount)")
                    }
                }
            }
        }
    }
}

@Composable
fun FeesScreen(
    state: AppUiState,
    onPayInvoice: (invoiceId: Int, amount: Double, gateway: String, paidByName: String, paidByPhone: String) -> Unit,
    onVerifyPendingFee: () -> Unit = {},
    onClearPendingFee: () -> Unit = {},
    onCheckFeeInvoiceStatus: (Int) -> Unit = {},
    onSendInAppReminder: (InvoiceRecord) -> Unit = {},
    initialFilter: String = "all",
) {
    val context = LocalContext.current
    var selectedInvoice by remember { mutableStateOf<InvoiceRecord?>(null) }
    var reminderInvoice by remember { mutableStateOf<InvoiceRecord?>(null) }
    var feeFilter by remember(initialFilter) { mutableStateOf(initialFilter) }
    val roleGroup = state.user?.roleGroup()
    val isParentOrStudent = roleGroup == "parent" || roleGroup == "student"
    val availablePeriods = remember(state.fees, state.tenant?.current_term, state.tenant?.current_session) {
        val set = linkedSetOf<String>()
        val cur = listOfNotNull(
            state.tenant?.current_term?.takeIf { it.isNotBlank() },
            state.tenant?.current_session?.takeIf { it.isNotBlank() },
        ).joinToString(" · ")
        if (cur.isNotBlank()) set.add(cur)
        state.fees.forEach { inv ->
            val p = listOfNotNull(inv.term.takeIf { it.isNotBlank() }, inv.session.takeIf { it.isNotBlank() }).joinToString(" · ")
            if (p.isNotBlank()) set.add(p)
        }
        set.toList()
    }
    var selectedPeriod by remember(state.parentSelectedPeriod, availablePeriods) {
        mutableStateOf(
            state.parentSelectedPeriod.takeIf { it.isNotBlank() && it in availablePeriods } ?: "All"
        )
    }
    val displayedFees = remember(state.fees, feeFilter, isParentOrStudent, selectedPeriod) {
        val base = when (feeFilter) {
            "debtors" -> state.fees.filter { it.outstanding > 0.0 }
            else -> state.fees
        }
        if (!isParentOrStudent || selectedPeriod == "All") base
        else base.filter { inv ->
            val p = listOfNotNull(inv.term.takeIf { it.isNotBlank() }, inv.session.takeIf { it.isNotBlank() }).joinToString(" · ")
            p.equals(selectedPeriod, ignoreCase = true) || (inv.term.isNotBlank() && selectedPeriod.contains(inv.term, true))
        }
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
            Text(
                when (feeFilter) {
                    "debtors" -> "Fee debtors"
                    "payments" -> "Online payments"
                    else -> "Fees & invoices"
                },
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            if (displayedFees.isNotEmpty() || state.feeTransactions.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (!isParentOrStudent && displayedFees.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                CsvExportHelper.shareInvoicesCsv(
                                    context = context,
                                    schoolName = state.tenant?.name.orEmpty(),
                                    filterLabel = if (feeFilter == "debtors") "Debtors" else "Invoices",
                                    invoices = displayedFees,
                                )
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("fees_export_csv_button"),
                        ) {
                            Icon(Icons.Outlined.Description, contentDescription = "Export Fees CSV", modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("CSV", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            val activeChild = state.activeChildId?.let { cid -> state.students.find { it.id == cid } }
                                ?: state.students.firstOrNull()
                            val accountHolder = if (isParentOrStudent) {
                                activeChild?.let { "${it.first_name} ${it.last_name}".trim() } ?: state.user?.name.orEmpty()
                            } else {
                                state.tenant?.name.orEmpty().ifBlank { "School Fee Account" }
                            }
                            val classLabel = if (isParentOrStudent) activeChild?.class_name.orEmpty() else "All Classes"
                            val periodLine = if (isParentOrStudent && selectedPeriod != "All") {
                                selectedPeriod
                            } else {
                                listOfNotNull(
                                    state.tenant?.current_term?.takeIf { it.isNotBlank() },
                                    state.tenant?.current_session?.takeIf { it.isNotBlank() },
                                ).joinToString(" · ")
                            }
                            PdfExportHelper.shareFeeStatementPdf(
                                context = context,
                                schoolName = state.tenant?.name.orEmpty(),
                                studentName = accountHolder,
                                className = classLabel,
                                periodLabel = periodLine,
                                invoices = displayedFees,
                                transactions = state.feeTransactions,
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("fees_statement_pdf_button"),
                    ) {
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = "Share Fee Statement PDF", modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Statement", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        if (!isParentOrStudent) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    "all" to "Invoices (${state.fees.size})",
                    "debtors" to "Debtors (${state.fees.count { it.outstanding > 0.0 }})",
                    "payments" to "Payments (${state.feeTransactions.size})",
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = feeFilter == key,
                        onClick = { feeFilter = key },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("fee_filter_$key"),
                    )
                }
            }
        } else if (availablePeriods.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("All").plus(availablePeriods).forEach { period ->
                    FilterChip(
                        selected = selectedPeriod == period,
                        onClick = { selectedPeriod = period },
                        label = { Text(period, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    )
                }
            }
        }

        state.pendingFeeCheckout?.let { pending ->
            EduCoreCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pending online payment verification", style = MaterialTheme.typography.titleSmall, color = ChampagneGold)
                    Text(
                        "Reference: ${pending.reference}${if (pending.amount > 0) " · ${formatNaira(pending.amount)}" else ""}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onVerifyPendingFee,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) {
                            Text("Verify now", style = MaterialTheme.typography.labelMedium)
                        }
                        TextButton(onClick = onClearPendingFee) {
                            Text("Dismiss")
                        }
                    }
                }
            }
        }

        HeroSummaryCard(
            periodLabel = "Termly collection summary",
            badgeLabel = "${state.stats.collectionRate.toInt()}%",
            leftLabel = "Collected",
            leftValue = formatNaira(state.stats.totalCollected),
            rightLabel = "Outstanding",
            rightValue = formatNaira(state.stats.totalOutstanding),
            footerText = "Total invoiced: ${formatNaira(state.stats.totalInvoiced)}",
        )

        if (feeFilter == "payments" && !isParentOrStudent) {
            EduCoreCard {
                if (state.feeTransactions.isEmpty()) {
                    HairlineListRow("No payment transactions", "Confirmed student fee payments will appear here.", showDivider = false)
                } else {
                    state.feeTransactions.forEachIndexed { idx, tx ->
                        val meta = listOfNotNull(
                            tx.invoice_ref.takeIf { it.isNotBlank() },
                            tx.gateway.takeIf { it.isNotBlank() }?.replaceFirstChar { it.uppercase() },
                            tx.reference.takeIf { it.isNotBlank() },
                            tx.paid_at.takeIf { it.isNotBlank() }?.let { formatHumanDateTime(it) },
                        ).joinToString(" · ")
                        HairlineListRow(
                            title = tx.student_name.ifBlank { tx.paid_by_name.ifBlank { "Fee payment" } },
                            subtitle = meta,
                            trailingText = formatNaira(tx.amount),
                            trailingColor = Emerald,
                            showDivider = idx != state.feeTransactions.lastIndex,
                        )
                    }
                }
            }
        } else {
            EduCoreCard {
                if (displayedFees.isEmpty()) {
                    HairlineListRow(
                        if (feeFilter == "debtors") "No outstanding debtors" else "No invoices found",
                        if (feeFilter == "debtors") "All student invoices are currently paid in full." else "Invoices will appear here once issued.",
                        showDivider = false,
                    )
                } else {
                    displayedFees.forEachIndexed { idx, inv ->
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedInvoice = inv }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(inv.student_name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${inv.ref} · ${inv.class_name}${if (inv.due_date.isNotBlank()) " · Due ${inv.due_date}" else ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                StatusChipBadge(
                                    text = if (inv.outstanding > 0) formatNaira(inv.outstanding) else "Paid",
                                    color = if (inv.outstanding > 0) SoftRed else Emerald,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        if (inv.outstanding > 0) {
                                            if (isParentOrStudent) "Pay online" else "Record / Pay"
                                        } else "Tap for receipt",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (!isParentOrStudent && inv.outstanding > 0) {
                                        TextButton(
                                            onClick = { reminderInvoice = inv },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("fee_remind_${inv.id}"),
                                        ) {
                                            Text("Remind", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                            if (idx != displayedFees.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                            }
                        }
                    }
                }
            }
        }

        if (feeFilter != "payments" && state.feeTransactions.isNotEmpty()) {
            SectionHeader("Payment history & receipts")
            EduCoreCard {
                state.feeTransactions.forEachIndexed { idx, tx ->
                    HairlineListRow(
                        title = "${tx.reference.ifBlank { tx.invoice_ref }} · ${tx.gateway.ifBlank { tx.channel }.replace('_', ' ').uppercase()}",
                        subtitle = buildString {
                            if (tx.student_name.isNotBlank()) append(tx.student_name)
                            if (tx.paid_by_name.isNotBlank()) {
                                if (isNotEmpty()) append(" · ")
                                append("By ${tx.paid_by_name}")
                            }
                            if (tx.paid_at.isNotBlank()) {
                                if (isNotEmpty()) append(" · ")
                                append(formatHumanDateTime(tx.paid_at, includeTime = false))
                            }
                            append(" · Tap for PDF")
                        },
                        trailingText = formatNaira(tx.amount),
                        trailingColor = Emerald,
                        showDivider = idx != state.feeTransactions.lastIndex,
                        onClick = {
                            val matchingInv = state.fees.find {
                                (tx.invoice_id > 0 && it.id == tx.invoice_id) ||
                                    (tx.invoice_ref.isNotBlank() && it.ref.equals(tx.invoice_ref, true))
                            } ?: InvoiceRecord(
                                id = tx.invoice_id,
                                ref = tx.invoice_ref.ifBlank { tx.reference },
                                student_name = tx.student_name.ifBlank { tx.paid_by_name.ifBlank { "Student" } },
                                total_amount = tx.amount,
                                amount_paid = tx.amount,
                                outstanding = 0.0,
                                status = "paid",
                            )
                            PdfExportHelper.shareFeeReceiptPdf(
                                context = context,
                                schoolName = state.tenant?.name.orEmpty(),
                                invoice = matchingInv,
                                transactions = state.feeTransactions.filter {
                                    it.id == tx.id ||
                                        (matchingInv.id > 0 && it.invoice_id == matchingInv.id) ||
                                        (matchingInv.ref.isNotBlank() && it.invoice_ref.equals(matchingInv.ref, true))
                                },
                            )
                        },
                    )
                }
            }
        }
    }

    selectedInvoice?.let { inv ->
        if (inv.outstanding <= 0.0) {
            val matchingTx = remember(inv.id, inv.ref, state.feeTransactions) {
                state.feeTransactions.filter {
                    (inv.id > 0 && it.invoice_id == inv.id) ||
                        (inv.ref.isNotBlank() && it.invoice_ref.equals(inv.ref, true))
                }
            }
            AlertDialog(
                onDismissRequest = { selectedInvoice = null },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("Invoice ${inv.ref}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        StatusChipBadge(text = "Settled", color = Emerald)
                    }
                },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(inv.student_name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            listOfNotNull(
                                inv.class_name.takeIf { it.isNotBlank() },
                                inv.term.takeIf { it.isNotBlank() },
                                inv.session.takeIf { it.isNotBlank() },
                            ).joinToString(" · ").ifBlank { "Cleared school fee invoice" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Billed", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(formatNaira(inv.total_amount), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Amount Paid", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(formatNaira(inv.amount_paid), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = Emerald)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Outstanding", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(formatNaira(0.0), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        }
                        if (matchingTx.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                            Text("Payment Breakdown", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            matchingTx.take(4).forEach { tx ->
                                Text(
                                    "${tx.reference.ifBlank { tx.gateway.uppercase() }} · ${formatNaira(tx.amount)}${if (tx.paid_at.isNotBlank()) " · ${formatHumanDateTime(tx.paid_at, includeTime = false)}" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            PdfExportHelper.shareFeeReceiptPdf(
                                context = context,
                                schoolName = state.tenant?.name.orEmpty(),
                                invoice = inv,
                                transactions = matchingTx.ifEmpty { state.feeTransactions },
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("fee_settled_receipt_pdf_button"),
                    ) {
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Download Receipt PDF")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { selectedInvoice = null },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) { Text("Close") }
                },
            )
        } else if (isParentOrStudent) {
            var gateway by remember(inv.id) { mutableStateOf("paystack") }
            AlertDialog(
                onDismissRequest = { selectedInvoice = null },
                title = { Text("Pay ${inv.ref}", style = MaterialTheme.typography.titleMedium) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "${inv.student_name} · Total due: ${formatNaira(inv.outstanding)}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text("Select payment gateway", style = MaterialTheme.typography.labelMedium)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(
                                "paystack" to "Paystack",
                                "monnify" to "Monnify",
                                "flutterwave" to "Flutterwave",
                            ).forEach { (key, label) ->
                                FilterChip(
                                    selected = gateway == key,
                                    onClick = { gateway = key },
                                    label = { Text(label) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                )
                            }
                        }
                        Text(
                            "Hosted checkout charges the full invoice balance and returns automatically to confirm settlement.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = !state.isSubmittingPayment,
                        onClick = {
                            onPayInvoice(inv.id, inv.outstanding, gateway, "", "")
                            selectedInvoice = null
                        },
                    ) { Text("Launch online checkout") }
                },
                dismissButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        TextButton(
                            onClick = {
                                PdfExportHelper.shareFeeReceiptPdf(
                                    context = context,
                                    schoolName = state.tenant?.name.orEmpty(),
                                    invoice = inv,
                                    transactions = state.feeTransactions,
                                )
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) { Text("PDF") }
                        TextButton(onClick = { onCheckFeeInvoiceStatus(inv.id) }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("Status") }
                        TextButton(onClick = { selectedInvoice = null }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("Cancel") }
                    }
                },
            )
        } else {
            var amountInput by remember(inv.id) { mutableStateOf(inv.outstanding.toInt().toString()) }
            var method by remember(inv.id) { mutableStateOf("cash") }
            var payerName by remember(inv.id) { mutableStateOf("") }
            var payerPhone by remember(inv.id) { mutableStateOf("") }
            var errorText by remember(inv.id) { mutableStateOf<String?>(null) }

            AlertDialog(
                onDismissRequest = { selectedInvoice = null },
                title = { Text("Record ${inv.ref}", style = MaterialTheme.typography.titleMedium) },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("${inv.student_name} · Balance: ${formatNaira(inv.outstanding)}", style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(
                            value = amountInput,
                            onValueChange = {
                                amountInput = it.filter(Char::isDigit)
                                errorText = null
                            },
                            label = { Text("Amount (₦)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text("Payment channel", style = MaterialTheme.typography.labelMedium)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(
                                "cash" to "Cash",
                                "bank_transfer" to "Bank transfer",
                                "paystack" to "Paystack",
                                "monnify" to "Monnify",
                            ).forEach { (key, label) ->
                                FilterChip(
                                    selected = method == key,
                                    onClick = { method = key },
                                    label = { Text(label) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                )
                            }
                        }
                        OutlinedTextField(
                            value = payerName,
                            onValueChange = { payerName = it },
                            label = { Text("Paid by (guardian / payer name)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = payerPhone,
                            onValueChange = { payerPhone = it },
                            label = { Text("Payer phone (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        errorText?.let {
                            Text(it, style = MaterialTheme.typography.labelMedium, color = SoftRed)
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = !state.isSubmittingPayment,
                        onClick = {
                            val amt = amountInput.toDoubleOrNull() ?: 0.0
                            when {
                                amt <= 0 -> errorText = "Enter a valid amount greater than 0."
                                amt > inv.outstanding + 0.01 -> errorText = "Amount cannot exceed outstanding balance."
                                else -> {
                                    onPayInvoice(inv.id, amt, method, payerName, payerPhone)
                                    selectedInvoice = null
                                }
                            }
                        },
                    ) { Text("Record payment") }
                },
                dismissButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(
                            onClick = {
                                PdfExportHelper.shareFeeReceiptPdf(
                                    context = context,
                                    schoolName = state.tenant?.name.orEmpty(),
                                    invoice = inv,
                                    transactions = state.feeTransactions,
                                )
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) { Text("Receipt PDF") }
                        TextButton(onClick = { selectedInvoice = null }, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) { Text("Cancel") }
                    }
                },
            )
        }
    }

    reminderInvoice?.let { inv ->
        val schoolName = state.tenant?.name.orEmpty().ifBlank { "EduCoreNG School" }
        val dueClause = inv.due_date.takeIf { it.isNotBlank() }?.let { " (Due: $it)" }.orEmpty()
        val messageText = buildString {
            append("Hello Guardian,\n\n")
            append("This is a friendly fee reminder from $schoolName regarding ${inv.student_name}")
            if (inv.class_name.isNotBlank()) append(" (${inv.class_name})")
            append(".\n\n")
            append("Invoice Ref: ${inv.ref}\n")
            append("Outstanding Balance: ${formatNaira(inv.outstanding)}$dueClause\n\n")
            append("Kindly settle this balance at your earliest convenience or via the EduCoreNG Parent Portal. Thank you!")
        }
        AlertDialog(
            onDismissRequest = { reminderInvoice = null },
            title = { Text("Send Fee Reminder", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "${inv.student_name} · ${inv.ref} · ${formatNaira(inv.outstanding)} due",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    ) {
                        Text(
                            messageText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Fee Reminder • ${inv.ref}")
                            putExtra(Intent.EXTRA_TEXT, messageText)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Send reminder via WhatsApp / SMS"))
                        reminderInvoice = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("WhatsApp / SMS")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = {
                            onSendInAppReminder(inv)
                            reminderInvoice = null
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) {
                        Icon(Icons.Outlined.MailOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("In-App")
                    }
                    TextButton(
                        onClick = { reminderInvoice = null },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) { Text("Close") }
                }
            },
        )
    }
}

@Composable
private fun OfflineDraftBanner(
    count: Int,
    label: String,
    isSyncing: Boolean,
    onSync: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ChampagneGold.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Outlined.CloudOff, contentDescription = "Pending offline drafts", tint = ChampagneGold, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "$count pending $label",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "Saved on device · will auto-sync when online.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(
                onClick = onSync,
                enabled = !isSyncing,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("sync_offline_drafts_button"),
            ) {
                Text(if (isSyncing) "Syncing…" else "Sync now")
            }
        }
    }
}

@Composable
fun SchoolsAdmissionsScreen(
    state: AppUiState,
    onUpdateAdmissionStatus: (id: Int, status: String) -> Unit,
    onOpenAgentChat: (Int) -> Unit = {},
    onCreateAdmission: (applicantName: String, targetClass: String, guardianName: String, phone: String, email: String, onSuccess: () -> Unit) -> Unit = { _, _, _, _, _, _ -> },
) {
    val portalRole = state.user?.portalRole()
    val isSuperAdmin = portalRole == "super_admin"
    val canAddWalkIn = portalRole in listOf("admin", "admission_officer")
    var showAddAdmissionDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (isSuperAdmin) {
            SectionHeader("Registered schools")
            EduCoreCard {
                if (state.tenants.isEmpty()) {
                    HairlineListRow("No schools loaded", "Refresh to load tenant records.", showDivider = false)
                } else {
                    state.tenants.forEachIndexed { idx, t ->
                        HairlineListRow(
                            title = t.name,
                            subtitle = "${t.address}\n${t.current_term} ${t.current_session} · Cap ${t.students_capacity}",
                            trailingText = t.status.replaceFirstChar { it.uppercase() },
                            trailingColor = Emerald,
                            showDivider = idx != state.tenants.lastIndex,
                        )
                    }
                }
            }
            SectionHeader("Partner agents")
            EduCoreCard {
                if (state.platformAgents.isEmpty()) {
                    HairlineListRow("No partner agents found", "Registered partner agents appear here.", showDivider = false)
                } else {
                    state.platformAgents.forEachIndexed { idx, agent ->
                        val contactLine = listOfNotNull(
                            agent.email.takeIf { it.isNotBlank() },
                            agent.phone.takeIf { it.isNotBlank() },
                        ).joinToString(" · ")
                        val meta = buildString {
                            if (contactLine.isNotBlank()) append(contactLine)
                            if (isNotEmpty()) append("\n")
                            append("${agent.referrals} referral(s) · ")
                            append(if (agent.active) "Active" else "Inactive")
                        }
                        HairlineListRow(
                            title = agent.name.ifBlank { "Agent #${agent.id}" },
                            subtitle = meta,
                            trailingText = when {
                                agent.unread > 0 -> "${agent.unread} unread"
                                agent.active -> "Chat"
                                else -> "Inactive"
                            },
                            trailingColor = when {
                                agent.unread > 0 -> ChampagneGold
                                agent.active -> Emerald
                                else -> SoftRed
                            },
                            showDivider = idx != state.platformAgents.lastIndex,
                            onClick = if (agent.active) {
                                { onOpenAgentChat(agent.id) }
                            } else null,
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Admissions queue (${state.admissions.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (canAddWalkIn) {
                Button(
                    onClick = { showAddAdmissionDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("admissions_add_button"),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Application", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        EduCoreCard {
            if (state.admissions.isEmpty()) {
                HairlineListRow("No applications", "Incoming admissions appear here.", showDivider = false)
            } else {
                state.admissions.forEachIndexed { idx, adm ->
                    val feeLabel = adm.fee_status
                        .replace('_', ' ')
                        .replaceFirstChar { it.uppercase() }
                        .ifBlank { "Awaiting verification" }
                    val metaLine = buildString {
                        append(adm.guardian_name)
                        if (adm.phone.isNotBlank()) append(" · ${adm.phone}")
                        if (adm.application_date.isNotBlank()) append(" · ${adm.application_date}")
                    }
                    Column {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(adm.applicant_name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${adm.ref} · ${adm.target_class}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        metaLine,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        "Fee status: $feeLabel",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (adm.fee_status == "verified" || adm.fee_status == "paid") Emerald else ChampagneGold,
                                    )
                                }
                                Text(
                                    adm.status.replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = when (adm.status) {
                                        "admitted" -> Emerald
                                        "rejected" -> SoftRed
                                        else -> ChampagneGold
                                    },
                                )
                            }
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                listOf("pending", "shortlisted", "admitted", "rejected").forEach { st ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (adm.status == st) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                        ),
                                        color = if (adm.status == st) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clickable { onUpdateAdmissionStatus(adm.id, st) },
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = st.replaceFirstChar { it.uppercase() },
                                                style = MaterialTheme.typography.labelMedium,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (idx != state.admissions.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        }
                    }
                }
            }
        }
    }

    if (showAddAdmissionDialog && canAddWalkIn) {
        val defaultClass = state.classArmOptions.firstOrNull()?.name
            ?: state.classArms.firstOrNull()
            ?: ""
        var applicantName by remember { mutableStateOf("") }
        var targetClass by remember { mutableStateOf(defaultClass) }
        var guardianName by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { if (!state.isCreatingAdmission) showAddAdmissionDialog = false },
            title = { Text("Walk-In / Phone Admission", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = applicantName,
                        onValueChange = { applicantName = it },
                        label = { Text("Applicant full name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("walkin_applicant_name_input"),
                    )
                    OutlinedTextField(
                        value = targetClass,
                        onValueChange = { targetClass = it },
                        label = { Text("Target class (e.g. JSS 1)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("walkin_target_class_input"),
                    )
                    if (state.classArms.isNotEmpty()) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            state.classArms.take(10).forEach { arm ->
                                FilterChip(
                                    selected = targetClass.equals(arm, true),
                                    onClick = { targetClass = arm },
                                    label = { Text(arm, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = guardianName,
                        onValueChange = { guardianName = it },
                        label = { Text("Guardian full name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("walkin_guardian_name_input"),
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Guardian phone") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("walkin_phone_input"),
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email (optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateAdmission(applicantName, targetClass, guardianName, phone, email) {
                            showAddAdmissionDialog = false
                        }
                    },
                    enabled = applicantName.isNotBlank() && targetClass.isNotBlank() && guardianName.isNotBlank() && phone.isNotBlank() && !state.isCreatingAdmission,
                    colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("walkin_submit_button"),
                ) {
                    if (state.isCreatingAdmission) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = PureWhite)
                        Spacer(Modifier.width(6.dp))
                        Text("Saving…")
                    } else {
                        Text("Submit")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showAddAdmissionDialog = false },
                    enabled = !state.isCreatingAdmission,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) { Text("Cancel") }
            },
        )
    }
}
