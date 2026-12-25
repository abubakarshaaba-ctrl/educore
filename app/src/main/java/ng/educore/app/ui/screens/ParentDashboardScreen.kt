package ng.educore.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
                Column {
                    Text("Term attendance", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "${(attendanceRate * 0.5).toInt()} of 50 school days",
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

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Messages", actionLabel = "Open", onActionClick = { onNavigateTab("inbox") })
            EduCoreCard {
                if (state.messages.isEmpty()) {
                    HairlineListRow(
                        "No messages yet",
                        "Direct messages with School Admin & Form Teacher appear here.",
                        showDivider = false,
                    )
                } else {
                    state.messages.take(3).forEachIndexed { idx, msg ->
                        HairlineListRow(
                            title = msg.subject,
                            subtitle = "${msg.senderName} · ${formatHumanDateTime(msg.date, includeTime = false)}",
                            trailingText = if (!msg.isRead) "New" else "Read",
                            showDivider = idx != state.messages.take(3).lastIndex,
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
                        "Official school announcements appear here.",
                        showDivider = false,
                    )
                } else {
                    state.announcements.take(3).forEachIndexed { idx, notice ->
                        HairlineListRow(
                            title = notice.title,
                            subtitle = "${notice.audience} · ${formatHumanDateTime(notice.date, includeTime = false)}",
                            trailingText = if (!notice.isRead) "New" else "Notice",
                            showDivider = idx != state.announcements.take(3).lastIndex,
                            onClick = { onNavigateTab("notices") },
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
}
