package ng.educore.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ng.educore.app.core.designsystem.components.EduCoreCard
import ng.educore.app.core.designsystem.components.SectionHeader
import ng.educore.app.core.designsystem.theme.ChampagneGold
import ng.educore.app.core.designsystem.theme.Emerald
import ng.educore.app.core.designsystem.theme.MidnightNavy
import ng.educore.app.core.designsystem.theme.PureWhite
import ng.educore.app.core.designsystem.theme.SoftRed
import ng.educore.app.ui.AppUiState
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor

private fun fmtNum(value: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale("en", "NG"))
    nf.maximumFractionDigits = 2
    return nf.format(value)
}

@Composable
private fun SubScreenHeader(title: String, subtitle: String? = null, onBack: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = "Back")
            }
        }
        Column {
            Text(title, style = MaterialTheme.typography.titleLarge)
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private data class TimetableGridResult(
    val summary: String,
    val error: String? = null,
    val headers: List<String> = emptyList(),
    val rows: List<List<String>> = emptyList(),
)

private fun buildWeeklyTimetable(daysRaw: String, periodsRaw: String, text: String): TimetableGridResult {
    val days = daysRaw.toIntOrNull()
    val periods = periodsRaw.toIntOrNull()
    if (days == null || days !in 1..7 || periods == null || periods !in 1..16) {
        return TimetableGridResult("", error = "Use 1–7 days and 1–16 periods per day.")
    }
    val capacity = days * periods
    val lines = text.trim().lines().filter { it.isNotBlank() }
    if (lines.isEmpty()) return TimetableGridResult("", error = "Enter at least one subject and period count.")
    if (lines.size > capacity) return TimetableGridResult("", error = "Use up to $capacity lines.")

    val subjects = mutableListOf<Pair<String, Int>>()
    val seen = mutableSetOf<String>()
    lines.forEachIndexed { idx, line ->
        val parts = line.split(",").map { it.trim() }
        if (parts.size != 2 || parts[0].isEmpty() || parts[0].length > 48) {
            return TimetableGridResult("", error = "Check line ${idx + 1}. Format: Subject, Weekly Periods")
        }
        val key = parts[0].lowercase().replace(Regex("\\s+"), " ")
        if (!seen.add(key)) {
            return TimetableGridResult("", error = "Duplicate subject on line ${idx + 1}.")
        }
        val qty = parts[1].toIntOrNull()
        if (qty == null || qty !in 1..capacity) {
            return TimetableGridResult("", error = "Each subject needs 1–$capacity weekly periods.")
        }
        subjects.add(parts[0] to qty)
    }

    val total = subjects.sumOf { it.second }
    if (total > capacity) {
        return TimetableGridResult("", error = "Short by ${total - capacity} periods. Reduce allocations or add teaching time.")
    }

    val dayLabels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").take(days)
    val slots = Array(days) { mutableListOf<String>() }
    var cursor = 0
    for ((name, qty) in subjects) {
        repeat(qty) {
            slots[cursor++ % days].add(name)
        }
    }
    slots.forEachIndexed { i, dayList ->
        while (dayList.size < periods) dayList.add("—")
        val shift = i % periods
        if (shift > 0) {
            val rotated = dayList.drop(shift) + dayList.take(shift)
            dayList.clear()
            dayList.addAll(rotated)
        }
    }
    val headers = listOf("P") + dayLabels
    val rows = (0 until periods).map { p -> listOf("${p + 1}") + slots.map { it[p] } }
    return TimetableGridResult(
        summary = "$total lessons · ${capacity - total} open periods",
        headers = headers,
        rows = rows,
    )
}

@Composable
fun SchoolCalculatorsScreen(onBack: (() -> Unit)? = null) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SubScreenHeader(
            title = "School Calculators",
            subtitle = "Built-in planning & reconciliation utilities",
            onBack = onBack,
        )

        // 1. Weighted Exam Score Calculator
        var rawExam by remember { mutableStateOf("48") }
        var maxExam by remember { mutableStateOf("60") }
        var examWeight by remember { mutableStateOf("60") }
        var totalCa by remember { mutableStateOf("32") }
        val scoreResult = remember(rawExam, maxExam, examWeight, totalCa) {
            val a = rawExam.toDoubleOrNull()
            val b = maxExam.toDoubleOrNull()
            val c = examWeight.toDoubleOrNull()
            val d = totalCa.toDoubleOrNull()
            if (a == null || b == null || c == null || d == null || a < 0 || b <= 0 || c < 0 || d < 0) {
                "Enter non-negative numbers in every field."
            } else if (a > b || c > 100 || d > 100 - c) {
                "Check the totals and limits (raw ≤ max, CA ≤ 100 - weight)."
            } else {
                val contrib = a / b * c
                "Exam contribution ${fmtNum(contrib)} · Term total ${fmtNum(contrib + d)}/100"
            }
        }
        EduCoreCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Weighted Exam Score Calculator", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(rawExam, { rawExam = it }, label = { Text("Raw exam") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                    OutlinedTextField(maxExam, { maxExam = it }, label = { Text("Max exam") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(examWeight, { examWeight = it }, label = { Text("Weight (%)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(totalCa, { totalCa = it }, label = { Text("Total CA") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                }
                ResultStrip(scoreResult)
                TextButton(onClick = { rawExam = "48"; maxExam = "60"; examWeight = "60"; totalCa = "32" }) {
                    Text("Reset values", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // 2. School Fee Net Bill Calculator
        var feeTerm by remember { mutableStateOf("145000") }
        var feePrev by remember { mutableStateOf("20000") }
        var feeDiscount by remember { mutableStateOf("15000") }
        var feePaid by remember { mutableStateOf("100000") }
        val feeResult = remember(feeTerm, feePrev, feeDiscount, feePaid) {
            val a = feeTerm.toLongOrNull()
            val b = feePrev.toLongOrNull()
            val c = feeDiscount.toLongOrNull()
            val d = feePaid.toLongOrNull()
            if (a == null || b == null || c == null || d == null || a < 0 || b < 0 || c < 0 || d < 0) {
                "Use whole non-negative Naira amounts."
            } else if (c > a) {
                "Discount exceeds current charges."
            } else {
                val bill = a + b - c
                if (d > bill) "Net bill ₦${fmtNum(bill.toDouble())} · Credit ₦${fmtNum((d - bill).toDouble())}"
                else "Net bill ₦${fmtNum(bill.toDouble())} · Outstanding ₦${fmtNum((bill - d).toDouble())}"
            }
        }
        EduCoreCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("School Fee Net Bill Calculator", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(feeTerm, { feeTerm = it.filter(Char::isDigit) }, label = { Text("Current charges (₦)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(feePrev, { feePrev = it.filter(Char::isDigit) }, label = { Text("Prev. balance (₦)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(feeDiscount, { feeDiscount = it.filter(Char::isDigit) }, label = { Text("Discount (₦)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(feePaid, { feePaid = it.filter(Char::isDigit) }, label = { Text("Total paid (₦)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                ResultStrip(feeResult)
                TextButton(onClick = { feeTerm = "145000"; feePrev = "20000"; feeDiscount = "15000"; feePaid = "100000" }) {
                    Text("Reset values", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // 3. CBT Sitting Batch Planner
        var cbtCandidates by remember { mutableStateOf("180") }
        var cbtPcs by remember { mutableStateOf("40") }
        var cbtSpare by remember { mutableStateOf("4") }
        var cbtMins by remember { mutableStateOf("45") }
        var cbtBuffer by remember { mutableStateOf("15") }
        val cbtResult = remember(cbtCandidates, cbtPcs, cbtSpare, cbtMins, cbtBuffer) {
            val a = cbtCandidates.toIntOrNull()
            val b = cbtPcs.toIntOrNull()
            val c = cbtSpare.toIntOrNull()
            val d = cbtMins.toIntOrNull()
            val e = cbtBuffer.toIntOrNull()
            if (a == null || b == null || c == null || d == null || e == null || a <= 0 || b <= c || d <= 0 || e < 0) {
                "Check candidates, active PCs (lab > spare), and sitting duration."
            } else {
                val groups = ceil(a.toDouble() / (b - c).toDouble()).toInt()
                val mins = groups * d + (groups - 1) * e
                val hrs = floor(mins / 60.0).toInt()
                "$groups sittings · $hrs h ${mins % 60} min"
            }
        }
        EduCoreCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("CBT Sitting Batch Planner", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(cbtCandidates, { cbtCandidates = it.filter(Char::isDigit) }, label = { Text("Candidates") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(cbtPcs, { cbtPcs = it.filter(Char::isDigit) }, label = { Text("Lab PCs") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(cbtSpare, { cbtSpare = it.filter(Char::isDigit) }, label = { Text("Spare") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(cbtMins, { cbtMins = it.filter(Char::isDigit) }, label = { Text("Min / sitting") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(cbtBuffer, { cbtBuffer = it.filter(Char::isDigit) }, label = { Text("Buffer (min)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                ResultStrip(cbtResult)
                TextButton(onClick = { cbtCandidates = "180"; cbtPcs = "40"; cbtSpare = "4"; cbtMins = "45"; cbtBuffer = "15" }) {
                    Text("Reset values", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // 4. Admission Seat Capacity Checker
        var capTotal by remember { mutableStateOf("90") }
        var capReturning by remember { mutableStateOf("62") }
        var capOffers by remember { mutableStateOf("18") }
        val capResult = remember(capTotal, capReturning, capOffers) {
            val a = capTotal.toIntOrNull()
            val b = capReturning.toIntOrNull()
            val c = capOffers.toIntOrNull()
            if (a == null || b == null || c == null || a < 0 || b < 0 || c < 0) {
                "Enter whole non-negative counts."
            } else if (b + c <= a) {
                "${a - b - c} available places"
            } else {
                "Over capacity by ${b + c - a}"
            }
        }
        EduCoreCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Admission Seat Capacity Checker", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(capTotal, { capTotal = it.filter(Char::isDigit) }, label = { Text("Capacity") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(capReturning, { capReturning = it.filter(Char::isDigit) }, label = { Text("Returning") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(capOffers, { capOffers = it.filter(Char::isDigit) }, label = { Text("Accepted") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                ResultStrip(capResult)
                TextButton(onClick = { capTotal = "90"; capReturning = "62"; capOffers = "18" }) {
                    Text("Reset values", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // 5. Weekly Timetable Builder
        val defaultSubjects = "Mathematics, 5\nEnglish Language, 5\nBasic Science, 4\nCivic Education, 3\nComputer Studies, 3\nSocial Studies, 3"
        var ttDays by remember { mutableStateOf("5") }
        var ttPeriods by remember { mutableStateOf("6") }
        var ttSubjects by remember { mutableStateOf(defaultSubjects) }
        val ttResult = remember(ttDays, ttPeriods, ttSubjects) {
            buildWeeklyTimetable(ttDays, ttPeriods, ttSubjects)
        }
        EduCoreCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Weekly Timetable Builder", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(ttDays, { ttDays = it.filter(Char::isDigit) }, label = { Text("Days / week") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(ttPeriods, { ttPeriods = it.filter(Char::isDigit) }, label = { Text("Periods / day") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                OutlinedTextField(
                    value = ttSubjects,
                    onValueChange = { ttSubjects = it },
                    label = { Text("Subject, Weekly Periods (one per line)") },
                    minLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                )
                ResultStrip(ttResult.error ?: ttResult.summary, isError = ttResult.error != null)
                if (ttResult.rows.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .background(MidnightNavy, RoundedCornerShape(6.dp))
                                .padding(vertical = 6.dp, horizontal = 4.dp),
                        ) {
                            ttResult.headers.forEachIndexed { idx, h ->
                                Text(
                                    text = h,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ChampagneGold,
                                    modifier = Modifier.width(if (idx == 0) 32.dp else 104.dp).padding(horizontal = 4.dp),
                                )
                            }
                        }
                        ttResult.rows.forEach { cells ->
                            Row(modifier = Modifier.padding(vertical = 4.dp, horizontal = 4.dp)) {
                                cells.forEachIndexed { idx, value ->
                                    Text(
                                        text = value,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (idx == 0) FontWeight.Medium else FontWeight.Normal,
                                        maxLines = 1,
                                        modifier = Modifier.width(if (idx == 0) 32.dp else 104.dp).padding(horizontal = 4.dp),
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                        }
                    }
                }
                TextButton(onClick = { ttDays = "5"; ttPeriods = "6"; ttSubjects = defaultSubjects }) {
                    Text("Reset values", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun ResultStrip(text: String, isError: Boolean = false) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isError) SoftRed.copy(alpha = 0.12f) else Emerald.copy(alpha = 0.12f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = if (isError) SoftRed else Emerald,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublicApplyScreen(
    state: AppUiState,
    onLoadClasses: () -> Unit,
    onSubmit: (applicantName: String, targetClass: String, guardianName: String, phone: String, email: String) -> Unit,
    onClearFeedback: () -> Unit,
    onBack: () -> Unit,
) {
    LaunchedEffect(Unit) {
        onClearFeedback()
        onLoadClasses()
    }

    val classOptions = remember(state.classLevels) {
        if (state.classLevels.isNotEmpty()) state.classLevels.map { it.name }
        else listOf("JSS 1", "JSS 2", "JSS 3", "SSS 1", "SSS 2", "SSS 3")
    }
    var applicantName by remember { mutableStateOf("") }
    var targetClass by remember { mutableStateOf(classOptions.first()) }
    var classExpanded by remember { mutableStateOf(false) }
    var guardianName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SubScreenHeader(
            title = "Online Admissions",
            subtitle = state.tenant?.name ?: "Greenfield Academy",
            onBack = onBack,
        )

        state.publicApplyResult?.let { submitted ->
            EduCoreCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Application received", style = MaterialTheme.typography.titleMedium, color = Emerald)
                    Text("Reference: ${submitted.ref}", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "${submitted.applicant_name} has been queued for ${submitted.target_class}. Status: ${submitted.status.replaceFirstChar { it.uppercase() }}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = {
                            applicantName = ""
                            guardianName = ""
                            phone = ""
                            email = ""
                            onClearFeedback()
                        },
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text("Submit another application")
                    }
                }
            }
        } ?: EduCoreCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                state.publicFormError?.let { ResultStrip(it, isError = true) }
                OutlinedTextField(
                    value = applicantName,
                    onValueChange = { applicantName = it },
                    label = { Text("Applicant full name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                ExposedDropdownMenuBox(
                    expanded = classExpanded,
                    onExpandedChange = { classExpanded = !classExpanded },
                ) {
                    OutlinedTextField(
                        value = targetClass,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Target class *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = classExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = classExpanded,
                        onDismissRequest = { classExpanded = false },
                    ) {
                        classOptions.forEach { lvl ->
                            DropdownMenuItem(
                                text = { Text(lvl) },
                                onClick = {
                                    targetClass = lvl
                                    classExpanded = false
                                },
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = guardianName,
                    onValueChange = { guardianName = it },
                    label = { Text("Parent / Guardian name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Guardian phone *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Guardian email (optional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = { onSubmit(applicantName, targetClass, guardianName, phone, email) },
                    enabled = !state.publicSubmitting,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text(if (state.publicSubmitting) "Submitting..." else "Submit application", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun ContactInquiryScreen(
    state: AppUiState,
    onSubmit: (name: String, email: String, message: String) -> Unit,
    onClearFeedback: () -> Unit,
    onBack: () -> Unit,
) {
    LaunchedEffect(Unit) { onClearFeedback() }

    var name by remember { mutableStateOf(state.user?.name.orEmpty()) }
    var email by remember { mutableStateOf(state.user?.email.orEmpty()) }
    var message by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SubScreenHeader(
            title = "Contact & Support",
            subtitle = "Reach EduCoreNG onboarding or school office",
            onBack = onBack,
        )

        if (state.publicContactSent) {
            EduCoreCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Inquiry logged", style = MaterialTheme.typography.titleMedium, color = Emerald)
                    Text(
                        "Thank you. Your message has been sent to Greenfield Academy / EduCoreNG support.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = {
                            message = ""
                            onClearFeedback()
                        },
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text("Send another message")
                    }
                }
            }
        } else {
            EduCoreCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    state.publicFormError?.let { ResultStrip(it, isError = true) }
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Your name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email address") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text("How can we help?") },
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = { onSubmit(name, email, message) },
                        enabled = !state.publicSubmitting,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Text(if (state.publicSubmitting) "Sending..." else "Send inquiry", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
fun LegalInfoScreen(isTerms: Boolean, onBack: () -> Unit) {
    val sections = if (isTerms) {
        listOf(
            "Pricing & Capacity" to "EduCoreNG provides full feature access free of charge for schools with up to 50 active students. Above 50 active students, standard billing is ₦300 per active student per term.",
            "Acceptable Use" to "Authorized school users agree to protect login credentials, verify student records before publication, and use communication tools solely for legitimate school operations.",
        )
    } else {
        listOf(
            "Institutional Data Stewardship" to "Each school tenant on EduCoreNG owns its student, staff, attendance, assessment, and fee records. Role-based access controls limit visibility to authorized administrators, teachers, bursars, parents, and students.",
            "Runtime Environment Note" to "This migrated Node.js runtime stores demonstration data in memory for preview purposes. Records reset when the server restarts. Connect a persistent database to retain live institutional records.",
            "Contact" to "For privacy requests or institutional onboarding questions, submit a message using the Contact & Support form inside EduCoreNG.",
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SubScreenHeader(
            title = if (isTerms) "Terms of Service" else "Privacy Policy",
            subtitle = "Last updated: December 2026",
            onBack = onBack,
        )
        SectionHeader("EduCoreNG Policy")
        EduCoreCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                sections.forEachIndexed { idx, (heading, body) ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(heading, style = MaterialTheme.typography.titleSmall)
                        Text(
                            body,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (idx != sections.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    }
                }
            }
        }
    }
}
