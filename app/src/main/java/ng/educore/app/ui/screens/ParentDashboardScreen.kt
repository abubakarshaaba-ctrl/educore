package ng.educore.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import ng.educore.app.core.designsystem.components.*
import ng.educore.app.core.designsystem.theme.*
import ng.educore.app.core.utils.PdfExportHelper
import ng.educore.app.ui.AppUiState
import ng.educore.app.ui.components.DigitalIdentityCardDialog
import ng.educore.app.ui.formatNaira

@Composable
fun ParentDashboardScreen(
    state: AppUiState,
    onPayInvoice: (invoiceId: Int, amount: Double, gateway: String, paidByName: String, paidByPhone: String) -> Unit,
    onNavigateTab: (String) -> Unit,
    onVerifyPendingFee: () -> Unit = {},
    onClearPendingFee: () -> Unit = {},
    onSelectChild: (Int) -> Unit = {},
    onSelectPeriod: (String) -> Unit = {},
    onCheckFeeInvoiceStatus: (Int) -> Unit = {},
    onOpenMessage: (Int) -> Unit = { onNavigateTab("inbox") },
    onOpenNotice: (Int) -> Unit = { onNavigateTab("notices") },
) {
    val context = LocalContext.current
    val children = state.students
    val active = state.activeChildId?.let { id -> children.find { it.id == id } } ?: children.firstOrNull()
    val currentSchoolPeriod = remember(state.tenant?.current_term, state.tenant?.current_session) {
        listOfNotNull(
            state.tenant?.current_term?.takeIf { it.isNotBlank() },
            state.tenant?.current_session?.takeIf { it.isNotBlank() },
        ).joinToString(" · ")
    }
    val availablePeriods = remember(state.scores, state.fees, currentSchoolPeriod) {
        val set = linkedSetOf<String>()
        if (currentSchoolPeriod.isNotBlank()) set.add(currentSchoolPeriod)
        state.scores.forEach { sc ->
            val p = listOfNotNull(sc.term.takeIf { it.isNotBlank() }, sc.session.takeIf { it.isNotBlank() }).joinToString(" · ")
            if (p.isNotBlank()) set.add(p)
        }
        state.fees.forEach { inv ->
            val p = listOfNotNull(inv.term.takeIf { it.isNotBlank() }, inv.session.takeIf { it.isNotBlank() }).joinToString(" · ")
            if (p.isNotBlank()) set.add(p)
        }
        set.toList()
    }
    val selectedPeriod = state.parentSelectedPeriod.takeIf { it.isNotBlank() && it in availablePeriods } ?: "All"
    val filteredFees = remember(state.fees, active, selectedPeriod) {
        val byChild = active?.let { c -> state.fees.filter { it.student_id == c.id || it.student_id == 0 } } ?: state.fees
        if (selectedPeriod == "All") byChild
        else byChild.filter { inv ->
            val p = listOfNotNull(inv.term.takeIf { it.isNotBlank() }, inv.session.takeIf { it.isNotBlank() }).joinToString(" · ")
            p.equals(selectedPeriod, ignoreCase = true) || (inv.term.isNotBlank() && selectedPeriod.contains(inv.term, true))
        }
    }
    val childInvoice = filteredFees.firstOrNull()
    val childScores = remember(state.scores, active, selectedPeriod) {
        val byChild = active?.let { c -> state.scores.filter { it.student_id == c.id } }.orEmpty().ifEmpty { state.scores }
        val byPeriod = if (selectedPeriod == "All") byChild
        else byChild.filter { sc ->
            val p = listOfNotNull(sc.term.takeIf { it.isNotBlank() }, sc.session.takeIf { it.isNotBlank() }).joinToString(" · ")
            p.equals(selectedPeriod, ignoreCase = true) || (sc.term.isNotBlank() && selectedPeriod.contains(sc.term, true))
        }
        byPeriod.take(4)
    }
    var showPayDialog by remember { mutableStateOf(false) }
    var showDigitalIdDialog by remember { mutableStateOf(false) }

    val outstanding = childInvoice?.outstanding ?: 0.0
    val attendanceRate = state.stats.attendanceRate

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        val isDark = MaterialTheme.colorScheme.background == NightCanvas
        EduCoreCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val firstName = state.user?.name?.split(" ")?.firstOrNull().orEmpty().ifBlank { "Parent" }
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = if (isDark) NightText else MidnightNavy, fontWeight = FontWeight.Bold)) {
                            append("Welcome back, ")
                        }
                        withStyle(SpanStyle(color = ChampagneGold, fontWeight = FontWeight.Bold)) {
                            append(firstName)
                        }
                    },
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    "${state.tenant?.name ?: "EduCoreNG"} · Family Portal",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val termInfo = listOfNotNull(
                    state.tenant?.current_term?.takeIf { it.isNotBlank() },
                    state.tenant?.current_session?.takeIf { it.isNotBlank() },
                ).joinToString(" · ")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (termInfo.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MidnightNavy,
                        ) {
                            Text(
                                termInfo,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = PureWhite,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            )
                        }
                    }
                    Surface(
                        onClick = { showDigitalIdDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        color = ChampagneGold.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("parent_digital_id_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                Icons.Outlined.Badge,
                                contentDescription = "View Digital ID",
                                tint = ChampagneGold,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                if (active != null) "Student ID" else "Digital ID",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDark) PureWhite else MidnightNavy,
                            )
                        }
                    }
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
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("parent_verify_fee_button"),
                        ) {
                            Text("Verify now", style = MaterialTheme.typography.labelMedium)
                        }
                        TextButton(
                            onClick = onClearPendingFee,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) {
                            Text("Dismiss")
                        }
                    }
                }
            }
        }

        if (children.isNotEmpty()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            ) {
                children.forEach { child ->
                    val isSelected = active?.id == child.id
                    val displayName = listOf(child.first_name, child.last_name)
                        .filter { it.isNotBlank() }
                        .joinToString(" ")
                        .ifBlank { "Student" }
                    val cleanClass = child.class_name.takeIf { it.isNotBlank() && !it.trimStart().startsWith("{") }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .widthIn(min = 172.dp)
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable { onSelectChild(child.id) }
                            .testTag("parent_child_card_${child.id}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            if (child.admission_no.isNotBlank()) {
                                Text(
                                    child.admission_no,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                            if (!cleanClass.isNullOrBlank()) {
                                Text(
                                    cleanClass,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (availablePeriods.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Term & session history",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                ) {
                    listOf("All").plus(availablePeriods).forEach { period ->
                        FilterChip(
                            selected = selectedPeriod == period,
                            onClick = { onSelectPeriod(if (period == "All") "" else period) },
                            label = { Text(period, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("parent_period_chip_${period.replace(" ", "_")}"),
                        )
                    }
                }
            }
        }

        // Fee Balance Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        "Outstanding fees · ${active?.first_name ?: "Student"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        formatNaira(outstanding),
                        style = FinancialFigureStyle,
                        color = if (outstanding > 0) SoftRed else Emerald,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (outstanding > 0) (childInvoice?.ref ?: "Term tuition due") else "Cleared · No balance due",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (outstanding > 0 && childInvoice != null) {
                    Button(
                        onClick = { showPayDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChampagneGold,
                            contentColor = MidnightNavy,
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("parent_pay_now_button"),
                    ) {
                        Text("Pay now", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    Text(
                        "Paid",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Emerald,
                    )
                }
            }
        }

        if (filteredFees.isNotEmpty() || state.feeTransactions.isNotEmpty()) {
            OutlinedButton(
                onClick = {
                    val fullName = active?.let { "${it.first_name} ${it.last_name}".trim() }
                        ?: state.user?.name.orEmpty()
                    val activeTx = active?.let { c ->
                        val full = "${c.first_name} ${c.last_name}".trim()
                        state.feeTransactions.filter {
                            it.student_name.isBlank() || it.student_name.equals(full, ignoreCase = true)
                        }
                    } ?: state.feeTransactions
                    PdfExportHelper.shareFeeStatementPdf(
                        context = context,
                        schoolName = state.tenant?.name.orEmpty(),
                        studentName = fullName,
                        className = active?.class_name.orEmpty(),
                        periodLabel = if (selectedPeriod != "All") selectedPeriod else currentSchoolPeriod,
                        invoices = filteredFees,
                        transactions = activeTx,
                    )
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("parent_share_fee_statement_pdf_button"),
            ) {
                Icon(Icons.Outlined.PictureAsPdf, contentDescription = "Share Fee Statement PDF", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Download Fee Statement (PDF)")
            }
        }

        // Attendance radial ring card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Box(
                    modifier = Modifier.size(56.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        progress = { (attendanceRate / 100.0).toFloat().coerceIn(0f, 1f) },
                        color = Emerald,
                        trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        strokeWidth = 5.dp,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Text(
                        "${attendanceRate.toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                val childAttendanceLogs = remember(state.studentAttendanceLog, active) {
                    val filtered = active?.let { c ->
                        state.studentAttendanceLog.filter { it.childId == c.id || it.childId == 0 }
                    } ?: state.studentAttendanceLog
                    filtered.ifEmpty { state.studentAttendanceLog }
                }
                val attendedDaysCount = remember(childAttendanceLogs) {
                    childAttendanceLogs.count {
                        it.status.equals("present", ignoreCase = true) ||
                            it.status.equals("late", ignoreCase = true) ||
                            it.status.equals("excused", ignoreCase = true)
                    }
                }
                Column {
                    Text("Term attendance", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        when {
                            childAttendanceLogs.isNotEmpty() -> "$attendedDaysCount present of ${childAttendanceLogs.size} recorded day(s)"
                            attendanceRate > 0.0 -> "${attendanceRate.toInt()}% recorded term attendance"
                            else -> "No roll calls recorded yet"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (state.studentAttendanceLog.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader("Recent attendance")
                EduCoreCard {
                    val entries = remember(state.studentAttendanceLog, active) {
                        val filtered = active?.let { c ->
                            state.studentAttendanceLog.filter { it.childId == c.id || it.childId == 0 }
                        } ?: state.studentAttendanceLog
                        filtered.ifEmpty { state.studentAttendanceLog }.take(7)
                    }
                    entries.forEachIndexed { idx, entry ->
                        val stColor = when (entry.status.lowercase()) {
                            "present", "excused" -> Emerald
                            "late" -> ChampagneGold
                            "absent" -> SoftRed
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        val sub = listOfNotNull(
                            entry.session.takeIf { it.isNotBlank() }?.replaceFirstChar { it.uppercase() },
                            entry.note.takeIf { it.isNotBlank() },
                        ).joinToString(" · ").ifBlank { "Recorded roll call" }
                        HairlineListRow(
                            title = entry.date,
                            subtitle = sub,
                            trailingText = entry.status.replaceFirstChar { it.uppercase() },
                            trailingColor = stColor,
                            showDivider = idx != entries.lastIndex,
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Latest performance", actionLabel = "Full results", onActionClick = { onNavigateTab("scores") })
            EduCoreCard {
                if (childScores.isEmpty()) {
                    HairlineListRow("No scores recorded yet", "Published term results appear here.", showDivider = false)
                } else {
                    childScores.forEachIndexed { idx, sc ->
                        HairlineListRow(
                            title = sc.subject,
                            subtitle = "CA ${sc.ca1 + sc.ca2} · Exam ${sc.exam}",
                            trailingText = "${sc.total} · ${sc.grade.grade_letter}",
                            trailingColor = if (sc.grade.is_pass_grade) Emerald else SoftRed,
                            showDivider = idx != childScores.lastIndex,
                        )
                    }
                }
            }
            if (childScores.isNotEmpty()) {
                OutlinedButton(
                    onClick = {
                        val allChildScores = active?.let { c ->
                            state.scores.filter { it.student_id == c.id }.ifEmpty { state.scores }
                        } ?: state.scores
                        val fullName = active?.let { "${it.first_name} ${it.last_name}".trim() }
                            ?: state.user?.name.orEmpty()
                        val termLine = listOfNotNull(
                            state.tenant?.current_term?.takeIf { it.isNotBlank() },
                            state.tenant?.current_session?.takeIf { it.isNotBlank() },
                        ).joinToString(" · ")
                        PdfExportHelper.shareReportCardPdf(
                            context = context,
                            schoolName = state.tenant?.name.orEmpty(),
                            termSession = termLine,
                            studentName = fullName,
                            studentNumber = active?.admission_no.orEmpty(),
                            className = active?.class_name.orEmpty(),
                            scores = allChildScores,
                            attendanceRate = attendanceRate,
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("parent_share_report_pdf_button"),
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = "Share Report Card PDF", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Download & Share Report Card (PDF)")
                }
            }
        }

        if (state.timetable.isNotEmpty() || state.examTimetable.isNotEmpty()) {
            val countdown = remember(state.timetable, state.examTimetable) {
                val cal = java.util.Calendar.getInstance()
                val todayName = java.text.SimpleDateFormat("EEEE", java.util.Locale.US).format(cal.time)
                val todayShort = todayName.take(3)
                val nowMinutes = cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)
                fun startMinutes(period: String): Int {
                    val m = Regex("(\\d{1,2}):(\\d{2})\\s*(am|pm)?", RegexOption.IGNORE_CASE).find(period) ?: return 24 * 60
                    var h = m.groupValues[1].toIntOrNull() ?: 9
                    val min = m.groupValues[2].toIntOrNull() ?: 0
                    val amPm = m.groupValues[3].lowercase(java.util.Locale.US)
                    if (amPm == "pm" && h < 12) h += 12
                    if (amPm == "am" && h == 12) h = 0
                    return h * 60 + min
                }
                val todayLessons = state.timetable.filter {
                    it.day.equals(todayName, true) || it.day.startsWith(todayShort, true)
                }.sortedBy { startMinutes(it.period) }
                val nextLesson = todayLessons.firstOrNull { startMinutes(it.period) >= nowMinutes - 15 }
                    ?: todayLessons.firstOrNull()
                    ?: state.timetable.firstOrNull()

                val todayMidnight = java.util.Calendar.getInstance().apply {
                    set(java.util.Calendar.HOUR_OF_DAY, 0)
                    set(java.util.Calendar.MINUTE, 0)
                    set(java.util.Calendar.SECOND, 0)
                    set(java.util.Calendar.MILLISECOND, 0)
                }.timeInMillis
                val isoFmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                val upcomingExam = state.examTimetable.mapNotNull { ex ->
                    val parsed = runCatching { isoFmt.parse(ex.date.take(10)) }.getOrNull() ?: return@mapNotNull null
                    val days = ((parsed.time - todayMidnight) / 86_400_000L).toInt()
                    if (days >= 0) ex to days else null
                }.minByOrNull { it.second }
                nextLesson to upcomingExam
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader("Schedule & exam countdown", actionLabel = "Timetable", onActionClick = { onNavigateTab("timetable") })
                EduCoreCard(modifier = Modifier.clickable { onNavigateTab("timetable") }) {
                    val (nextLesson, upcomingExam) = countdown
                    if (nextLesson != null) {
                        HairlineListRow(
                            title = "Next class: ${nextLesson.subject}",
                            subtitle = listOfNotNull(
                                nextLesson.day.takeIf { it.isNotBlank() },
                                nextLesson.period.takeIf { it.isNotBlank() },
                                nextLesson.room.takeIf { it.isNotBlank() },
                            ).joinToString(" · "),
                            trailingText = nextLesson.class_name.ifBlank { "Class" },
                            trailingColor = Emerald,
                            showDivider = upcomingExam != null,
                            onClick = { onNavigateTab("timetable") },
                        )
                    }
                    upcomingExam?.let { (exam, daysUntil) ->
                        val countdownLabel = when (daysUntil) {
                            0 -> "Today"
                            1 -> "Tomorrow"
                            else -> "In $daysUntil days"
                        }
                        HairlineListRow(
                            title = "Upcoming exam: ${exam.subject}",
                            subtitle = listOfNotNull(
                                exam.date.takeIf { it.isNotBlank() },
                                exam.time.takeIf { it.isNotBlank() },
                                exam.venue.takeIf { it.isNotBlank() },
                            ).joinToString(" · "),
                            trailingText = countdownLabel,
                            trailingColor = if (daysUntil <= 3) ChampagneGold else MidnightNavy,
                            showDivider = false,
                            onClick = { onNavigateTab("timetable") },
                        )
                    }
                }
            }
        }

        val directMessages = remember(state.messages) {
            state.messages.filterNot { m ->
                val subj = m.subject.lowercase()
                val ctx = m.context.lowercase()
                subj == "staff room" || subj.contains("staff group chat") || subj.contains("staff room") || ctx.contains("staff room")
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Messages", actionLabel = "Open", onActionClick = { onNavigateTab("inbox") })
            EduCoreCard {
                if (directMessages.isEmpty()) {
                    HairlineListRow(
                        "No messages yet",
                        "Direct messages with School Admin & Form Teacher appear here.",
                        showDivider = false,
                    )
                } else {
                    directMessages.take(3).forEachIndexed { idx, msg ->
                        HairlineListRow(
                            title = msg.subject,
                            subtitle = "${msg.senderName} · ${formatHumanDateTime(msg.date, includeTime = false)}",
                            trailingText = if (!msg.isRead) "New" else "Read",
                            trailingColor = if (!msg.isRead) ChampagneGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            showDivider = idx != directMessages.take(3).lastIndex,
                            onClick = { onOpenMessage(msg.id) },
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
                        "Official school announcements appear here.",
                        showDivider = false,
                    )
                } else {
                    state.announcements.take(3).forEachIndexed { idx, notice ->
                        HairlineListRow(
                            title = notice.title,
                            subtitle = "${notice.audience} · ${formatHumanDateTime(notice.date, includeTime = false)}",
                            trailingText = if (!notice.isRead) "New" else "Notice",
                            trailingColor = if (!notice.isRead) ChampagneGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            showDivider = idx != state.announcements.take(3).lastIndex,
                            onClick = { onOpenNotice(notice.id) },
                        )
                    }
                }
            }
        }
    }

    if (showPayDialog && childInvoice != null) {
        var gateway by remember(childInvoice.id) { mutableStateOf("paystack") }
        AlertDialog(
            onDismissRequest = { showPayDialog = false },
            title = { Text("Pay ${childInvoice.ref}", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "${childInvoice.student_name} · Total balance: ${formatNaira(childInvoice.outstanding)}",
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
                        "You will be redirected to secure checkout to pay the full outstanding balance.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !state.isSubmittingPayment,
                    onClick = {
                        onPayInvoice(childInvoice.id, childInvoice.outstanding, gateway, "", "")
                        showPayDialog = false
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Text("Continue to checkout")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = { onCheckFeeInvoiceStatus(childInvoice.id) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) { Text("Check status") }
                    TextButton(
                        onClick = { showPayDialog = false },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) { Text("Cancel") }
                }
            },
        )
    }

    if (showDigitalIdDialog) {
        DigitalIdentityCardDialog(
            state = state,
            studentOverride = active,
            onDismiss = { showDigitalIdDialog = false },
        )
    }
}
