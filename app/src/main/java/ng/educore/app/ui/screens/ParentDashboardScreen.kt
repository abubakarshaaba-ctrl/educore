package ng.educore.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import ng.educore.app.core.designsystem.components.*
import ng.educore.app.core.designsystem.theme.*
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
    onCheckFeeInvoiceStatus: (Int) -> Unit = {},
) {
    val children = state.students
    val active = state.activeChildId?.let { id -> children.find { it.id == id } } ?: children.firstOrNull()
    val childInvoice = active?.let { c -> state.fees.find { it.student_id == c.id } } ?: state.fees.firstOrNull()
    val childScores = active?.let { c -> state.scores.filter { it.student_id == c.id } }.orEmpty()
        .ifEmpty { state.scores }
        .take(3)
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
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .widthIn(min = 152.dp)
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable { onSelectChild(child.id) }
                            .testTag("parent_child_card_${child.id}"),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("${child.first_name} ${child.last_name}", style = MaterialTheme.typography.titleSmall, maxLines = 1)
                            Text(
                                child.class_name,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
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
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeader("Messages & notices", actionLabel = "View all", onActionClick = { onNavigateTab("inbox") })
            EduCoreCard {
                if (state.announcements.isEmpty() && state.messages.isEmpty()) {
                    HairlineListRow("No messages or notices yet", "School updates and direct messages appear here.", showDivider = false)
                } else {
                    val itemsShown = mutableListOf<Triple<String, String, String>>()
                    state.announcements.take(2).forEach { notice ->
                        itemsShown.add(Triple(notice.title, "${notice.audience} · ${formatHumanDateTime(notice.date, includeTime = false)}", if (!notice.isRead) "New" else "Notice"))
                    }
                    state.messages.take(2).forEach { msg ->
                        itemsShown.add(Triple(msg.subject, "${msg.senderName} · ${formatHumanDateTime(msg.date, includeTime = false)}", if (!msg.isRead) "New" else "Read"))
                    }
                    itemsShown.forEachIndexed { idx, (t, s, badge) ->
                        HairlineListRow(
                            title = t,
                            subtitle = s,
                            trailingText = badge,
                            showDivider = idx != itemsShown.lastIndex,
                            onClick = { onNavigateTab("inbox") },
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
