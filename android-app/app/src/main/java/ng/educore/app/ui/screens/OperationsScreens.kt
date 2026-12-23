package ng.educore.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ng.educore.app.core.designsystem.components.*
import ng.educore.app.core.designsystem.theme.*
import ng.educore.app.core.model.InvoiceRecord
import ng.educore.app.core.model.WaecGradeScaleItem
import ng.educore.app.ui.AppUiState
import ng.educore.app.ui.formatNaira
import ng.educore.app.ui.roleGroup
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private fun shiftIsoDate(isoDate: String, daysDelta: Int): String {
    return runCatching {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        fmt.parse(isoDate)?.let { cal.time = it }
        cal.add(Calendar.DAY_OF_MONTH, daysDelta)
        fmt.format(cal.time)
    }.getOrDefault(isoDate)
}

@Composable
fun AttendanceScreen(
    state: AppUiState,
    onMarkStatus: (studentId: Int, status: String) -> Unit,
    onLoadDate: (date: String) -> Unit,
    onSave: () -> Unit,
) {
    val presentCount = state.attendanceRows.count { it.status == "present" }
    val lateCount = state.attendanceRows.count { it.status == "late" }
    val absentCount = state.attendanceRows.count { it.status == "absent" }
    val excusedCount = state.attendanceRows.count { it.status == "excused" }
    var dateInput by remember(state.attendanceDate) { mutableStateOf(state.attendanceDate) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Attendance register", style = MaterialTheme.typography.titleLarge)

        EduCoreCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IconButton(
                    onClick = {
                        val base = dateInput.ifBlank { state.attendanceDate }
                        if (base.isNotBlank()) {
                            val prev = shiftIsoDate(base, -1)
                            dateInput = prev
                            onLoadDate(prev)
                        }
                    },
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous day")
                }
                OutlinedTextField(
                    value = dateInput,
                    onValueChange = { dateInput = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = {
                        val base = dateInput.ifBlank { state.attendanceDate }
                        if (base.isNotBlank()) {
                            val next = shiftIsoDate(base, 1)
                            dateInput = next
                            onLoadDate(next)
                        }
                    },
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(Icons.Outlined.ChevronRight, contentDescription = "Next day")
                }
                TextButton(
                    onClick = { onLoadDate(dateInput) },
                    contentPadding = PaddingValues(horizontal = 8.dp),
                ) {
                    Text("Load", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            EduCoreCard(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Present / Late", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Text("$presentCount / $lateCount", style = MaterialTheme.typography.headlineSmall, color = Emerald)
                }
            }
            EduCoreCard(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Absent / Excused", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Text("$absentCount / $excusedCount", style = MaterialTheme.typography.headlineSmall, color = SoftRed)
                }
            }
        }

        EduCoreCard {
            if (state.attendanceRows.isEmpty()) {
                HairlineListRow("No students found", "Add students to begin marking attendance.", showDivider = false)
            } else {
                state.attendanceRows.forEachIndexed { idx, row ->
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${row.first_name} ${row.last_name}", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${row.class_name} · ${row.admission_no}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(
                                    "present" to "P",
                                    "late" to "L",
                                    "absent" to "A",
                                    "excused" to "E",
                                ).forEach { (status, short) ->
                                    val active = row.status == status
                                    val bg = when {
                                        active && status == "present" -> Emerald
                                        active && status == "late" -> ChampagneGold
                                        active && status == "absent" -> SoftRed
                                        active && status == "excused" -> MidnightNavy
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    }
                                    val fg = when {
                                        active && status == "late" -> MidnightNavy
                                        active -> PureWhite
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = bg,
                                        modifier = Modifier
                                            .size(width = 32.dp, height = 34.dp)
                                            .clickable { onMarkStatus(row.id, status) },
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(short, style = MaterialTheme.typography.labelMedium, color = fg)
                                        }
                                    }
                                }
                            }
                        }
                        if (idx != state.attendanceRows.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        }
                    }
                }
            }
        }

        Text(
            "P = Present · L = Late · A = Absent · E = Excused",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Button(
            onClick = onSave,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
            modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
            Text("Save roll call", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClassesRosterScreen(
    state: AppUiState,
    onEnrollStudent: (first: String, last: String, gender: String, className: String, guardian: String, phone: String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var selectedArm by remember { mutableStateOf("All") }
    var showEnrollDialog by remember { mutableStateOf(false) }
    val roleGroup = state.user?.roleGroup()
    val canEnroll = roleGroup == "staff" || roleGroup == "super_admin"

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
            Text("Classes & roster", style = MaterialTheme.typography.titleLarge)
            if (canEnroll) {
                Button(
                    onClick = { showEnrollDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.height(36.dp),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Enroll", style = MaterialTheme.typography.labelMedium)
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
            modifier = Modifier.fillMaxWidth(),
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
                    )
                }
            }
        }

        EduCoreCard {
            if (filtered.isEmpty()) {
                HairlineListRow("No matching students", "Try a different search term or class filter.", showDivider = false)
            } else {
                filtered.forEachIndexed { idx, s ->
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
                            "${s.class_name} · ${s.admission_no}\n$guardianLine"
                        } else {
                            "${s.class_name} · ${s.admission_no}"
                        },
                        trailingText = s.status.replaceFirstChar { it.uppercase() },
                        trailingColor = Emerald,
                        showDivider = idx != filtered.lastIndex,
                    )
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
}

private val defaultWaecScale = listOf(
    WaecGradeScaleItem("A1", 75, 100, "Excellent", true, 1),
    WaecGradeScaleItem("B2", 70, 74, "Very Good", true, 2),
    WaecGradeScaleItem("B3", 65, 69, "Good", true, 3),
    WaecGradeScaleItem("C4", 60, 64, "Credit", true, 4),
    WaecGradeScaleItem("C5", 55, 59, "Credit", true, 5),
    WaecGradeScaleItem("C6", 50, 54, "Credit", true, 6),
    WaecGradeScaleItem("D7", 45, 49, "Pass", true, 7),
    WaecGradeScaleItem("E8", 40, 44, "Pass", true, 8),
    WaecGradeScaleItem("F9", 0, 39, "Fail", false, 9),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScoresScreen(
    state: AppUiState,
    onRecordScore: (studentId: Int, subject: String, ca1: Int, ca2: Int, exam: Int) -> Unit,
) {
    var showAddDialog by remember { mutableStateOf(false) }
    val roleGroup = state.user?.roleGroup()
    val canAdd = roleGroup == "staff" || roleGroup == "super_admin"
    val scale = state.waecScale.ifEmpty { defaultWaecScale }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("WAEC Scorebook", style = MaterialTheme.typography.titleLarge)
            if (canAdd && state.students.isNotEmpty()) {
                Button(
                    onClick = { showAddDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.height(36.dp),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        EduCoreCard {
            if (state.scores.isEmpty()) {
                HairlineListRow("No scores recorded", "Add CA and exam scores to compute WAEC grades.", showDivider = false)
            } else {
                state.scores.forEachIndexed { idx, sc ->
                    HairlineListRow(
                        title = sc.subject,
                        subtitle = "${sc.student_name} · ${sc.class_name}\nCA1 ${sc.ca1} · CA2 ${sc.ca2} · Exam ${sc.exam} · ${sc.grade.remark}",
                        trailingText = "${sc.total} · ${sc.grade.grade_letter}",
                        trailingColor = if (sc.grade.is_pass_grade) Emerald else SoftRed,
                        showDivider = idx != state.scores.lastIndex,
                    )
                }
            }
        }

        SectionHeader("Nigerian WAEC Grading Scale")
        EduCoreCard {
            scale.forEachIndexed { idx, g ->
                HairlineListRow(
                    title = "${g.grade_letter} · ${g.remark}",
                    subtitle = "${g.min_score} – ${g.max_score}%",
                    leadingText = "P${g.grade_point}",
                    trailingText = if (g.is_pass_grade) "Pass" else "Fail",
                    trailingColor = if (g.is_pass_grade) Emerald else SoftRed,
                    showDivider = idx != scale.lastIndex,
                )
            }
        }
    }

    if (showAddDialog) {
        val subjectOptions = remember(state.subjects) {
            if (state.subjects.isNotEmpty()) state.subjects.map { it.name }
            else listOf("Mathematics", "English Language", "Physics", "Chemistry", "Biology", "Civic Education", "Computer Studies", "Economics")
        }
        var selectedStudent by remember { mutableStateOf(state.students.first()) }
        var studentExpanded by remember { mutableStateOf(false) }
        var subject by remember { mutableStateOf(subjectOptions.first()) }
        var subjectExpanded by remember { mutableStateOf(false) }
        var ca1 by remember { mutableStateOf("15") }
        var ca2 by remember { mutableStateOf("16") }
        var exam by remember { mutableStateOf("48") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Record WAEC score", style = MaterialTheme.typography.titleMedium) },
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
                            value = "${selectedStudent.first_name} ${selectedStudent.last_name} (${selectedStudent.class_name})",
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
                            state.students.forEach { st ->
                                DropdownMenuItem(
                                    text = { Text("${st.first_name} ${st.last_name} · ${st.class_name}") },
                                    onClick = {
                                        selectedStudent = st
                                        studentExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    ExposedDropdownMenuBox(
                        expanded = subjectExpanded,
                        onExpandedChange = { subjectExpanded = !subjectExpanded },
                    ) {
                        OutlinedTextField(
                            value = subject,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Subject") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = subjectExpanded) },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth(),
                        )
                        ExposedDropdownMenu(
                            expanded = subjectExpanded,
                            onDismissRequest = { subjectExpanded = false },
                        ) {
                            subjectOptions.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option) },
                                    onClick = {
                                        subject = option
                                        subjectExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = ca1, onValueChange = { ca1 = it.filter(Char::isDigit) }, label = { Text("CA1 (20)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = ca2, onValueChange = { ca2 = it.filter(Char::isDigit) }, label = { Text("CA2 (20)") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = exam, onValueChange = { exam = it.filter(Char::isDigit) }, label = { Text("Exam (60)") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    val previewTotal = (ca1.toIntOrNull() ?: 0).coerceIn(0, 20) +
                        (ca2.toIntOrNull() ?: 0).coerceIn(0, 20) +
                        (exam.toIntOrNull() ?: 0).coerceIn(0, 60)
                    val previewGrade = scale.find { previewTotal in it.min_score..it.max_score }
                    Text(
                        "Preview: $previewTotal / 100${previewGrade?.let { " · ${it.grade_letter} (${it.remark})" }.orEmpty()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (previewGrade?.is_pass_grade != false) Emerald else SoftRed,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onRecordScore(
                        selectedStudent.id,
                        subject.trim(),
                        (ca1.toIntOrNull() ?: 0).coerceIn(0, 20),
                        (ca2.toIntOrNull() ?: 0).coerceIn(0, 20),
                        (exam.toIntOrNull() ?: 0).coerceIn(0, 60),
                    )
                    showAddDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
fun FeesScreen(
    state: AppUiState,
    onPayInvoice: (invoiceId: Int, amount: Double, gateway: String, paidByName: String, paidByPhone: String) -> Unit,
    onVerifyPendingFee: () -> Unit = {},
    onClearPendingFee: () -> Unit = {},
) {
    var selectedInvoice by remember { mutableStateOf<InvoiceRecord?>(null) }
    val roleGroup = state.user?.roleGroup()
    val isParentOrStudent = roleGroup == "parent" || roleGroup == "student"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Fees & invoices", style = MaterialTheme.typography.titleLarge)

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

        EduCoreCard {
            if (state.fees.isEmpty()) {
                HairlineListRow("No invoices found", "Invoices will appear here once issued.", showDivider = false)
            } else {
                state.fees.forEachIndexed { idx, inv ->
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = inv.outstanding > 0) { selectedInvoice = inv }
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
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    if (inv.outstanding > 0) formatNaira(inv.outstanding) else "Paid",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (inv.outstanding > 0) SoftRed else Emerald,
                                )
                                Text(
                                    if (inv.outstanding > 0) {
                                        if (isParentOrStudent) "Pay online" else "Record / Pay"
                                    } else "Cleared",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (idx != state.fees.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        }
                    }
                }
            }
        }

        if (state.feeTransactions.isNotEmpty()) {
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
                                append(tx.paid_at.take(10))
                            }
                        },
                        trailingText = formatNaira(tx.amount),
                        trailingColor = Emerald,
                        showDivider = idx != state.feeTransactions.lastIndex,
                    )
                }
            }
        }
    }

    selectedInvoice?.let { inv ->
        if (isParentOrStudent) {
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
                    TextButton(onClick = { selectedInvoice = null }) { Text("Cancel") }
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
                    TextButton(onClick = { selectedInvoice = null }) { Text("Cancel") }
                },
            )
        }
    }
}

@Composable
fun SchoolsAdmissionsScreen(
    state: AppUiState,
    onUpdateAdmissionStatus: (id: Int, status: String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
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

        SectionHeader("Admissions queue")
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
                                        modifier = Modifier.clickable { onUpdateAdmissionStatus(adm.id, st) },
                                    ) {
                                        Text(
                                            text = st.replaceFirstChar { it.uppercase() },
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        )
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
}
