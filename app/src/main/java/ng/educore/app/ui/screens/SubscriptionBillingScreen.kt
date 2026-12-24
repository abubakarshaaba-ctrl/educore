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
import androidx.compose.ui.unit.dp
import ng.educore.app.core.designsystem.components.*
import ng.educore.app.core.designsystem.theme.*
import ng.educore.app.core.model.SubscriptionInvoiceRecord
import ng.educore.app.ui.AppUiState
import ng.educore.app.ui.formatNaira
import ng.educore.app.ui.roleGroup

@Composable
fun SubscriptionBillingScreen(
    state: AppUiState,
    onCreateInvoice: (operation: String, billingCycle: String, anticipatedEnrollment: Int) -> Unit,
    onCheckoutInvoice: (invoiceId: Int, gateway: String) -> Unit,
    onSubmitBankTransfer: (invoiceId: Int, transferReference: String) -> Unit,
    onVerifyPendingSubscription: () -> Unit,
    onClearPendingSubscription: () -> Unit,
    onEstimatePricing: (Int) -> Unit = {},
    onCheckInvoiceStatus: (Int) -> Unit = {},
) {
    val sub = state.subscriptionSummary
    val roleGroup = state.user?.roleGroup()
    val canManageTenantSub = roleGroup != "parent" && roleGroup != "student" && roleGroup != "agent"
    var showCreateDialog by remember { mutableStateOf(false) }
    var selectedInvoiceForPay by remember { mutableStateOf<SubscriptionInvoiceRecord?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Subscription & billing", style = MaterialTheme.typography.titleLarge)

        state.pendingSubscriptionCheckout?.let { pending ->
            EduCoreCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pending subscription verification", style = MaterialTheme.typography.titleSmall, color = ChampagneGold)
                    Text(
                        "Reference: ${pending.reference}${if (pending.amount > 0) " · ${formatNaira(pending.amount)}" else ""}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onVerifyPendingSubscription,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("subscription_verify_button"),
                        ) {
                            Text("Verify payment", style = MaterialTheme.typography.labelMedium)
                        }
                        TextButton(onClick = onClearPendingSubscription) {
                            Text("Dismiss")
                        }
                    }
                }
            }
        }

        if (state.platformBillingOverview != null) {
            val pb = state.platformBillingOverview
            HeroSummaryCard(
                periodLabel = "Platform billing revenue",
                badgeLabel = "${pb.confirmedPayments} confirmed",
                leftLabel = "Total revenue",
                leftValue = formatNaira(pb.totalRevenue),
                rightLabel = "Pending transfers",
                rightValue = pb.pendingTransfers.toString(),
                footerText = "${pb.pendingInvoices} unpaid tenant invoice(s)",
            )
        }

        if (sub != null) {
            HeroSummaryCard(
                periodLabel = "Tenant subscription status",
                badgeLabel = sub.state.uppercase(),
                leftLabel = "Capacity",
                leftValue = "${sub.activeStudents} / ${sub.capacity}",
                rightLabel = "Remaining",
                rightValue = "${sub.remainingSlots} slots",
                footerText = if (sub.expiresAt.isNotBlank()) "Expires: ${sub.expiresAt}" else "Free tier (up to 50 students)",
                actionLabel = if (canManageTenantSub) "New invoice" else null,
                onActionClick = { if (canManageTenantSub) showCreateDialog = true },
            )
        } else if (canManageTenantSub) {
            Button(
                onClick = { showCreateDialog = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("subscription_create_button"),
            ) {
                Text("Generate subscription invoice")
            }
        }

        if (sub != null && sub.bankAccountNumber.isNotBlank()) {
            EduCoreCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Platform Bank Transfer Account", style = MaterialTheme.typography.titleSmall)
                    Text("${sub.bankName} · ${sub.bankAccountNumber}", style = MaterialTheme.typography.bodyMedium, color = Emerald)
                    Text(sub.bankAccountName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        SectionHeader("Subscription invoices")
        EduCoreCard {
            if (state.subscriptionInvoices.isEmpty()) {
                HairlineListRow("No subscription invoices", "Generate a renewal or capacity top-up invoice above.", showDivider = false)
            } else {
                state.subscriptionInvoices.forEachIndexed { idx, inv ->
                    val isPending = inv.status.equals("pending", ignoreCase = true) || inv.status.equals("unpaid", ignoreCase = true)
                    HairlineListRow(
                        title = "${inv.invoiceNumber} · ${inv.operation.replace('_', ' ')}",
                        subtitle = "${inv.billingCycle} · ${inv.studentCount} student slots${if (inv.dueDate.isNotBlank()) " · Due ${inv.dueDate}" else ""}",
                        trailingText = "${formatNaira(inv.amountNgn)} · ${inv.status}",
                        trailingColor = if (inv.status == "paid") Emerald else ChampagneGold,
                        showDivider = idx != state.subscriptionInvoices.lastIndex,
                        onClick = if (isPending && canManageTenantSub) { { selectedInvoiceForPay = inv } } else null,
                    )
                }
            }
        }

        if (state.subscriptionAttempts.isNotEmpty()) {
            SectionHeader("Payment attempts & verification log")
            EduCoreCard {
                state.subscriptionAttempts.forEachIndexed { idx, att ->
                    HairlineListRow(
                        title = "${att.reference} · ${att.gateway.uppercase()}",
                        subtitle = buildString {
                            append(att.status.uppercase())
                            if (att.transferReference.isNotBlank()) append(" · Ref ${att.transferReference}")
                            if (att.createdAt.isNotBlank()) append(" · ${formatHumanDateTime(att.createdAt, includeTime = false)}")
                        },
                        trailingText = formatNaira(att.amountNgn),
                        trailingColor = if (att.status == "applied") Emerald else if (att.status == "failed" || att.status == "reversed") SoftRed else ChampagneGold,
                        showDivider = idx != state.subscriptionAttempts.lastIndex,
                    )
                }
            }
        }
    }

    if (showCreateDialog) {
        var operation by remember { mutableStateOf("renewal") }
        var cycle by remember { mutableStateOf("termly") }
        var enrollment by remember { mutableStateOf((sub?.capacity ?: 120).coerceAtLeast(51).toString()) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create subscription invoice", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Operation", style = MaterialTheme.typography.labelMedium)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("renewal" to "Renewal", "top_up" to "Top-up", "initial" to "Initial").forEach { (key, label) ->
                            FilterChip(selected = operation == key, onClick = { operation = key }, label = { Text(label) })
                        }
                    }
                    Text("Billing cycle", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("termly" to "Termly (₦300)", "annual" to "Annual (₦900)").forEach { (key, label) ->
                            FilterChip(selected = cycle == key, onClick = { cycle = key }, label = { Text(label) })
                        }
                    }
                    OutlinedTextField(
                        value = enrollment,
                        onValueChange = { enrollment = it.filter(Char::isDigit) },
                        label = { Text("Target student capacity") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedButton(
                        onClick = {
                            val cap = enrollment.toIntOrNull() ?: 51
                            onEstimatePricing(cap)
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text("Preview quote", style = MaterialTheme.typography.labelMedium)
                    }
                    state.pricingQuote?.let { q ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    if (q.isFree) "Free tier (${q.students} students)"
                                    else "Estimate for ${q.students} students",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Emerald,
                                )
                                Text(
                                    "Termly: ${formatNaira(q.termlyNgn)} · Annual: ${formatNaira(q.annualNgn)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !state.isSubmittingPayment,
                    onClick = {
                        val cap = enrollment.toIntOrNull() ?: 51
                        onCreateInvoice(operation, cycle, cap)
                        showCreateDialog = false
                    },
                ) { Text("Generate") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            },
        )
    }

    selectedInvoiceForPay?.let { inv ->
        val gateways = state.subscriptionGateways.ifEmpty {
            listOf(
                ng.educore.app.core.model.SubscriptionGatewayOption("paystack", "Paystack"),
                ng.educore.app.core.model.SubscriptionGatewayOption("monnify", "Monnify"),
            )
        }
        var chosenGateway by remember(inv.id) { mutableStateOf(gateways.first().key) }
        var transferRef by remember(inv.id) { mutableStateOf("") }
        var useBankTransfer by remember(inv.id) { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { selectedInvoiceForPay = null },
            title = { Text("Pay ${inv.invoiceNumber}", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Amount: ${formatNaira(inv.amountNgn)} · ${inv.billingCycle} (${inv.studentCount} students)",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !useBankTransfer,
                            onClick = { useBankTransfer = false },
                            label = { Text("Online checkout") },
                        )
                        FilterChip(
                            selected = useBankTransfer,
                            onClick = { useBankTransfer = true },
                            label = { Text("Bank transfer") },
                        )
                    }
                    if (!useBankTransfer) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            gateways.forEach { gw ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(
                                        1.dp,
                                        if (chosenGateway == gw.key) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    ),
                                    color = if (chosenGateway == gw.key) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clickable { chosenGateway = gw.key },
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            gw.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        if (sub != null && sub.bankAccountNumber.isNotBlank()) {
                            Text(
                                "Transfer ${formatNaira(inv.amountNgn)} to ${sub.bankName} · ${sub.bankAccountNumber}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        OutlinedTextField(
                            value = transferRef,
                            onValueChange = { transferRef = it },
                            label = { Text("NIP / Teller Reference") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !state.isSubmittingPayment,
                    onClick = {
                        if (useBankTransfer) {
                            if (transferRef.isNotBlank()) {
                                onSubmitBankTransfer(inv.id, transferRef)
                                selectedInvoiceForPay = null
                            }
                        } else {
                            onCheckoutInvoice(inv.id, chosenGateway)
                            selectedInvoiceForPay = null
                        }
                    },
                ) {
                    Text(if (useBankTransfer) "Submit transfer" else "Launch checkout")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { onCheckInvoiceStatus(inv.id) }) { Text("Check status") }
                    TextButton(onClick = { selectedInvoiceForPay = null }) { Text("Cancel") }
                }
            },
        )
    }
}
