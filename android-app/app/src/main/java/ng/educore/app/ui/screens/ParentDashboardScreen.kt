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
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ng.educore.app.core.designsystem.components.*
import ng.educore.app.core.designsystem.theme.ChampagneGold
import ng.educore.app.core.designsystem.theme.Emerald
import ng.educore.app.core.designsystem.theme.SoftRed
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
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            val firstName = state.user?.name?.split(" ")?.firstOrNull().orEmpty().ifBlank { "there" }
            Text("Good morning, $firstName", style = MaterialTheme.typography.titleLarge)
            Text(
                "${state.tenant?.name ?: "EduCoreNG"} · Family Portal",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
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
                        Button(onClick = onVerifyPendingFee, shape = RoundedCornerShape(10.dp)) {
                            Text("Verify now", style = MaterialTheme.typography.labelMedium)
                        }
                        TextButton(onClick = onClearPendingFee) {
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
                            .clickable { onSelectChild(child.id) },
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

        HeroSummaryCard(
            periodLabel = "Fee summary · ${active?.let { "${it.first_name} ${it.last_name}" } ?: "Account"}",
            badgeLabel = if (outstanding > 0) "Balance due" else "Cleared",
            leftLabel = "Outstanding",
            leftValue = formatNaira(outstanding),
            rightLabel = "Attendance",
            rightValue = "${attendanceRate}%",
            footerText = childInvoice?.ref ?: (state.tenant?.current_term ?: "Active term"),
            actionLabel = if (outstanding > 0 && childInvoice != null) "Pay now" else "History",
            onActionClick = {
                if (outstanding > 0 && childInvoice != null) showPayDialog = true
                else onNavigateTab("payments")
            },
        )

        EduCoreCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Attendance progress", style = MaterialTheme.typography.titleSmall)
                    Text("${attendanceRate}%", style = MaterialTheme.typography.titleSmall, color = Emerald)
                }
                LinearProgressIndicator(
                    progress = { (attendanceRate / 100.0).toFloat().coerceIn(0f, 1f) },
                    color = Emerald,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp),
                )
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
                        itemsShown.add(Triple(notice.title, "${notice.audience} · ${notice.date.take(10)}", if (!notice.isRead) "New" else "Notice"))
                    }
                    state.messages.take(2).forEach { msg ->
                        itemsShown.add(Triple(msg.subject, "${msg.senderName} · ${msg.date.take(10)}", if (!msg.isRead) "New" else "Read"))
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
                ) {
                    Text("Continue to checkout")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { onCheckFeeInvoiceStatus(childInvoice.id) }) { Text("Check status") }
                    TextButton(onClick = { showPayDialog = false }) { Text("Cancel") }
                }
            },
        )
    }
}
