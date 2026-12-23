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
import ng.educore.app.core.designsystem.theme.Emerald
import ng.educore.app.core.designsystem.theme.SoftRed
import ng.educore.app.ui.AppUiState
import ng.educore.app.ui.formatNaira

@Composable
fun ParentDashboardScreen(
    state: AppUiState,
    onPayInvoice: (invoiceId: Int, amount: Double) -> Unit,
    onNavigateTab: (String) -> Unit,
) {
    val children = state.students
    var selectedIdx by remember { mutableIntStateOf(0) }
    val active = children.getOrNull(selectedIdx) ?: children.firstOrNull()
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

        if (children.isNotEmpty()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
            ) {
                children.forEachIndexed { idx, child ->
                    val isSelected = idx == selectedIdx
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .widthIn(min = 152.dp)
                            .clickable { selectedIdx = idx },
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
                    HairlineListRow("No scores recorded yet", "Published WAEC results appear here.", showDivider = false)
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
    }

    if (showPayDialog && childInvoice != null) {
        var amountInput by remember { mutableStateOf(childInvoice.outstanding.toInt().toString()) }
        AlertDialog(
            onDismissRequest = { showPayDialog = false },
            title = { Text("Pay ${childInvoice.ref}", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "${childInvoice.student_name} · Outstanding: ${formatNaira(childInvoice.outstanding)}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Amount (₦)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val value = amountInput.toDoubleOrNull() ?: 0.0
                    if (value > 0) {
                        onPayInvoice(childInvoice.id, value)
                        showPayDialog = false
                    }
                }) {
                    Text("Record payment")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPayDialog = false }) { Text("Cancel") }
            },
        )
    }
}
