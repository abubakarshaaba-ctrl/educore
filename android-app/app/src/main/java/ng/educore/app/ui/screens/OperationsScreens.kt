package ng.educore.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ng.educore.app.core.designsystem.components.*
import ng.educore.app.core.designsystem.theme.*
import ng.educore.app.core.model.InvoiceRecord
import ng.educore.app.ui.AppUiState
import ng.educore.app.ui.formatNaira
import ng.educore.app.ui.roleGroup

@Composable
fun AttendanceScreen(
    state: AppUiState,
    onMarkStatus: (studentId: Int, status: String) -> Unit,
    onSave: () -> Unit,
) {
    val presentCount = state.attendanceRows.count { it.status == "present" }
    val lateCount = state.attendanceRows.count { it.status == "late" }
    val absentCount = state.attendanceRows.count { it.status == "absent" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Attendance register", style = MaterialTheme.typography.titleLarge)
            Text(state.attendanceDate, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    Text("Absent", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    Text("$absentCount", style = MaterialTheme.typography.headlineSmall, color = SoftRed)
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
                                listOf("present" to "P", "late" to "L", "absent" to "A").forEach { (status, short) ->
                                    val active = row.status == status
                                    val bg = when {
                                        active && status == "present" -> Emerald
                                        active && status == "late" -> ChampagneGold
                                        active && status == "absent" -> SoftRed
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
                                            .size(width = 34.dp, height = 34.dp)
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

@Composable
fun ClassesRosterScreen(
    state: AppUiState,
    onEnrollStudent: (first: String, last: String, gender: String, className: String, guardian: String, phone: String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var showEnrollDialog by remember { mutableStateOf(false) }
    val isStaff = state.user?.roleGroup() == "staff"

    val filtered = remember(state.students, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) state.students
        else state.students.filter {
            "${it.first_name} ${it.last_name} ${it.class_name} ${it.admission_no}".lowercase().contains(q)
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
            if (isStaff) {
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
            placeholder = { Text("Search name, class, or ID…") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
        )

        EduCoreCard {
            if (filtered.isEmpty()) {
                HairlineListRow("No matching students", "Try a different search term.", showDivider = false)
            } else {
                filtered.forEachIndexed { idx, s ->
                    HairlineListRow(
                        title = "${s.first_name} ${s.last_name}",
                        subtitle = "${s.class_name} · ${s.admission_no}",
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
        var first by remember { mutableStateOf("") }
        var last by remember { mutableStateOf("") }
        var gender by remember { mutableStateOf("Female") }
        var className by remember { mutableStateOf(state.classArms.firstOrNull() ?: "JSS 1 A") }
        var guardian by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showEnrollDialog = false },
            title = { Text("Enroll new student", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = first, onValueChange = { first = it }, label = { Text("First name") }, singleLine = true)
                    OutlinedTextField(value = last, onValueChange = { last = it }, label = { Text("Last name") }, singleLine = true)
                    OutlinedTextField(value = className, onValueChange = { className = it }, label = { Text("Class arm") }, singleLine = true)
                    OutlinedTextField(value = gender, onValueChange = { gender = it }, label = { Text("Gender (Female/Male)") }, singleLine = true)
                    OutlinedTextField(value = guardian, onValueChange = { guardian = it }, label = { Text("Guardian name") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone number") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (first.isNotBlank() && last.isNotBlank()) {
                        onEnrollStudent(first, last, if (gender.equals("Male", true)) "Male" else "Female", className, guardian, phone)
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

@Composable
fun ScoresScreen(
    state: AppUiState,
    onRecordScore: (studentId: Int, subject: String, ca1: Int, ca2: Int, exam: Int) -> Unit,
) {
    var showAddDialog by remember { mutableStateOf(false) }
    val isStaff = state.user?.roleGroup() == "staff"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("WAEC Scorebook", style = MaterialTheme.typography.titleLarge)
            if (isStaff && state.students.isNotEmpty()) {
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
                        subtitle = "${sc.student_name} · ${sc.class_name} (CA ${sc.ca1 + sc.ca2} · Exam ${sc.exam})",
                        trailingText = "${sc.total} · ${sc.grade.grade_letter}",
                        trailingColor = if (sc.grade.is_pass_grade) Emerald else SoftRed,
                        showDivider = idx != state.scores.lastIndex,
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        val defaultStudent = state.students.first()
        var studentId by remember { mutableIntStateOf(defaultStudent.id) }
        var subject by remember { mutableStateOf(state.subjects.firstOrNull()?.name ?: "Mathematics") }
        var ca1 by remember { mutableStateOf("15") }
        var ca2 by remember { mutableStateOf("16") }
        var exam by remember { mutableStateOf("48") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Record WAEC score", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text("Subject") },
                        singleLine = true,
                    )
                    Text("Student ID: $studentId (${state.students.find { it.id == studentId }?.first_name ?: ""})", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = ca1, onValueChange = { ca1 = it.filter(Char::isDigit) }, label = { Text("CA1") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = ca2, onValueChange = { ca2 = it.filter(Char::isDigit) }, label = { Text("CA2") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = exam, onValueChange = { exam = it.filter(Char::isDigit) }, label = { Text("Exam") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.students.take(3).forEach { st ->
                            FilterChip(
                                selected = studentId == st.id,
                                onClick = { studentId = st.id },
                                label = { Text(st.first_name, style = MaterialTheme.typography.labelMedium) },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onRecordScore(
                        studentId,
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
    onPayInvoice: (invoiceId: Int, amount: Double) -> Unit,
) {
    var selectedInvoice by remember { mutableStateOf<InvoiceRecord?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Fees & invoices", style = MaterialTheme.typography.titleLarge)

        HeroSummaryCard(
            periodLabel = "Termly collection summary",
            badgeLabel = "${state.stats.collectionRate}%",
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
                                    "${inv.ref} · ${inv.class_name} · Due ${inv.due_date}",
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
                                    if (inv.outstanding > 0) "Tap to pay" else "Cleared",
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
    }

    selectedInvoice?.let { inv ->
        var amountInput by remember(inv.id) { mutableStateOf(inv.outstanding.toInt().toString()) }
        AlertDialog(
            onDismissRequest = { selectedInvoice = null },
            title = { Text("Pay ${inv.ref}", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${inv.student_name} · Balance: ${formatNaira(inv.outstanding)}", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it.filter(Char::isDigit) },
                        label = { Text("Amount (₦)") },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val amt = amountInput.toDoubleOrNull() ?: 0.0
                    if (amt > 0) {
                        onPayInvoice(inv.id, amt)
                        selectedInvoice = null
                    }
                }) { Text("Record payment") }
            },
            dismissButton = {
                TextButton(onClick = { selectedInvoice = null }) { Text("Cancel") }
            },
        )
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
                                        "${adm.ref} · ${adm.target_class} · ${adm.guardian_name}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
