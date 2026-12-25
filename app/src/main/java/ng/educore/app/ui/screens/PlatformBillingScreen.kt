package ng.educore.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ng.educore.app.core.designsystem.components.EduCoreCard
import ng.educore.app.core.designsystem.components.HairlineListRow
import ng.educore.app.core.designsystem.components.SectionHeader
import ng.educore.app.core.designsystem.components.SegmentedTabBar
import ng.educore.app.core.designsystem.theme.*
import ng.educore.app.core.model.TenantInfo
import ng.educore.app.ui.AppUiState
import ng.educore.app.ui.formatNaira

@Composable
fun PlatformBillingScreen(
    state: AppUiState,
    onCreateTenant: (name: String, slug: String, adminEmail: String, capacity: Int, onSuccess: () -> Unit) -> Unit = { _, _, _, _, _ -> },
    onUpdateTenant: (tenantId: Int, status: String?, capacity: Int?, planCode: String?, extendDays: Int?, onSuccess: () -> Unit) -> Unit = { _, _, _, _, _, _ -> },
    onDeleteTenant: (tenantId: Int, onSuccess: () -> Unit) -> Unit = { _, _ -> },
    onEstimatePricing: (Int) -> Unit = {},
    onRefresh: () -> Unit = {},
) {
    var section by remember { mutableStateOf("overview") }
    var searchQuery by remember { mutableStateOf("") }
    var selectedTenant by remember { mutableStateOf<TenantInfo?>(null) }
    var showCreateTenant by remember { mutableStateOf(false) }
    var tenantToDelete by remember { mutableStateOf<TenantInfo?>(null) }

    val pb = state.platformBillingOverview
    val pm = state.platformMetrics
    val totalRev = pb?.totalRevenue?.takeIf { it > 0.0 } ?: pm?.totalRevenue ?: 0.0
    val confirmedPayments = pb?.confirmedPayments ?: 0
    val pendingTransfers = pb?.pendingTransfers ?: 0
    val pendingInvoices = pb?.pendingInvoices ?: 0

    val filteredTenants = remember(state.tenants, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) state.tenants
        else state.tenants.filter {
            it.name.lowercase().contains(q) ||
                it.subdomain.lowercase().contains(q) ||
                it.status.lowercase().contains(q)
        }
    }
    val filteredInvoices = remember(state.subscriptionInvoices, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) state.subscriptionInvoices
        else state.subscriptionInvoices.filter {
            it.invoiceNumber.lowercase().contains(q) ||
                it.operation.lowercase().contains(q) ||
                it.status.lowercase().contains(q)
        }
    }
    val filteredAttempts = remember(state.subscriptionAttempts, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) state.subscriptionAttempts
        else state.subscriptionAttempts.filter {
            it.reference.lowercase().contains(q) ||
                it.transferReference.lowercase().contains(q) ||
                it.gateway.lowercase().contains(q) ||
                it.status.lowercase().contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Billing & Subscriptions", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    "Manage platform revenue, plans, invoices & school subscriptions",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = onRefresh,
                modifier = Modifier.testTag("platform_billing_refresh_button"),
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Refresh billing")
            }
        }

        // KPI Summary Grid
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            EduCoreCard(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Total revenue", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatNaira(totalRev), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Emerald)
                }
            }
            EduCoreCard(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Confirmed", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("$confirmedPayments", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            EduCoreCard(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Pending transfers", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("$pendingTransfers", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = ChampagneGold)
                }
            }
            EduCoreCard(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Unpaid invoices", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("$pendingInvoices", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = SoftRed)
                }
            }
        }

        SegmentedTabBar(
            options = listOf(
                "overview" to "Schools (${state.tenants.size})",
                "invoices" to "Invoices (${state.subscriptionInvoices.size})",
                "transfers" to "Transfers (${state.subscriptionAttempts.size})",
                "plans" to "Plans (${state.platformPlans.size})",
            ),
            selectedKey = section,
            onSelect = { section = it },
        )

        if (section != "plans") {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search school, invoice, reference, or status") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("platform_billing_search_input"),
            )
        }

        when (section) {
            "overview" -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SectionHeader("School subscriptions")
                    Button(
                        onClick = { showCreateTenant = true },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("platform_add_school_button"),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New School", style = MaterialTheme.typography.labelMedium)
                    }
                }
                EduCoreCard {
                    if (filteredTenants.isEmpty()) {
                        HairlineListRow(
                            "No schools found",
                            "Schools returned by the platform appear here. Tap to manage subscription status and student capacity.",
                            showDivider = false,
                        )
                    } else {
                        filteredTenants.forEachIndexed { idx, school ->
                            val statusColor = when (school.status.lowercase()) {
                                "active" -> Emerald
                                "pending", "pending_setup", "trial" -> ChampagneGold
                                "suspended", "expired" -> SoftRed
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            HairlineListRow(
                                title = school.name,
                                subtitle = buildString {
                                    append("${school.subdomain}.educoreng.online")
                                    if (school.students_capacity > 0) append(" · Cap: ${school.students_capacity}")
                                    if (school.current_term.isNotBlank()) append(" · ${school.current_term}")
                                },
                                trailingText = school.status.replace('_', ' ').replaceFirstChar { it.uppercase() },
                                trailingColor = statusColor,
                                showDivider = idx != filteredTenants.lastIndex,
                                onClick = { selectedTenant = school },
                            )
                        }
                    }
                }
            }

            "invoices" -> {
                SectionHeader("Platform subscription invoices")
                EduCoreCard {
                    if (filteredInvoices.isEmpty()) {
                        HairlineListRow(
                            "No subscription invoices",
                            "Invoices generated by schools for renewals and upgrades appear here.",
                            showDivider = false,
                        )
                    } else {
                        filteredInvoices.forEachIndexed { idx, inv ->
                            val color = when (inv.status.lowercase()) {
                                "paid", "confirmed" -> Emerald
                                "pending", "unpaid" -> ChampagneGold
                                "overdue", "failed", "cancelled" -> SoftRed
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            HairlineListRow(
                                title = "${inv.invoiceNumber.ifBlank { "INV #${inv.id}" }} · ${formatNaira(inv.amountNgn)}",
                                subtitle = buildString {
                                    append(inv.operation.replace('_', ' ').replaceFirstChar { it.uppercase() })
                                    if (inv.billingCycle.isNotBlank()) append(" · ${inv.billingCycle}")
                                    if (inv.studentCount > 0) append(" · ${inv.studentCount} students")
                                    if (inv.dueDate.isNotBlank()) append("\nDue: ${inv.dueDate}")
                                    if (inv.paidAt.isNotBlank()) append(" · Paid: ${inv.paidAt}")
                                },
                                trailingText = inv.status.replace('_', ' ').replaceFirstChar { it.uppercase() },
                                trailingColor = color,
                                showDivider = idx != filteredInvoices.lastIndex,
                            )
                        }
                    }
                }
            }

            "transfers" -> {
                SectionHeader("Payment attempts & bank transfers")
                EduCoreCard {
                    if (filteredAttempts.isEmpty()) {
                        HairlineListRow(
                            "No payment attempts found",
                            "Bank transfer proofs and gateway checkout attempts appear here.",
                            showDivider = false,
                        )
                    } else {
                        filteredAttempts.forEachIndexed { idx, att ->
                            val color = when (att.status.lowercase()) {
                                "paid", "success", "confirmed", "approved" -> Emerald
                                "pending", "submitted", "processing" -> ChampagneGold
                                "failed", "rejected" -> SoftRed
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            HairlineListRow(
                                title = "${att.reference.ifBlank { "ATT #${att.id}" }} · ${formatNaira(att.amountNgn)}",
                                subtitle = buildString {
                                    append(att.gateway.ifBlank { "Transfer" }.replaceFirstChar { it.uppercase() })
                                    if (att.transferReference.isNotBlank()) append(" · Ref: ${att.transferReference}")
                                    if (att.createdAt.isNotBlank()) append("\n${att.createdAt}")
                                },
                                trailingText = att.status.replace('_', ' ').replaceFirstChar { it.uppercase() },
                                trailingColor = color,
                                showDivider = idx != filteredAttempts.lastIndex,
                            )
                        }
                    }
                }
                Text(
                    "Note: Bank transfer approval endpoints are managed on the web admin portal if the mobile API does not expose direct transfer approval.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            "plans" -> {
                SectionHeader("Live subscription plans")
                EduCoreCard {
                    if (state.platformPlans.isEmpty()) {
                        HairlineListRow(
                            "Standard EduCoreNG pricing",
                            "Up to 50 students free · ₦300 per student per term · ₦900 per student annually",
                            trailingText = "Active",
                            trailingColor = Emerald,
                            showDivider = false,
                        )
                    } else {
                        state.platformPlans.forEachIndexed { idx, plan ->
                            HairlineListRow(
                                title = plan.name,
                                subtitle = buildString {
                                    if (plan.billingCycle.isNotBlank()) append(plan.billingCycle.replaceFirstChar { it.uppercase() })
                                    if (plan.maxStudents > 0) append(" · Up to ${plan.maxStudents} students")
                                    if (plan.description.isNotBlank()) append("\n${plan.description}")
                                },
                                trailingText = if (plan.priceNgn > 0) formatNaira(plan.priceNgn) else "Free",
                                trailingColor = if (plan.active) Emerald else SoftRed,
                                showDivider = idx != state.platformPlans.lastIndex,
                            )
                        }
                    }
                }

                // Inline quick pricing estimator
                var studentCount by remember { mutableStateOf("100") }
                EduCoreCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Quick fee quote", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = studentCount,
                                onValueChange = { studentCount = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Students") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                            )
                            Button(
                                onClick = { studentCount.toIntOrNull()?.takeIf { it > 0 }?.let(onEstimatePricing) },
                                colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            ) {
                                Text("Quote")
                            }
                        }
                        state.pricingQuote?.let { q ->
                            Text(
                                if (q.isFree) "Free tier eligible (≤ 50 students)"
                                else "Termly: ${formatNaira(q.termlyNgn)} · Annual: ${formatNaira(q.annualNgn)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Emerald,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }

    selectedTenant?.let { tenant ->
        ManageTenantSubscriptionDialog(
            tenant = tenant,
            plans = state.platformPlans.map { it.code.ifBlank { it.name } },
            isSaving = state.isManagingPlatform,
            onDismiss = { selectedTenant = null },
            onSave = { status, capacity, planCode, extendDays ->
                onUpdateTenant(tenant.id, status, capacity, planCode, extendDays) {
                    selectedTenant = null
                }
            },
            onRequestDelete = {
                selectedTenant = null
                tenantToDelete = tenant
            },
        )
    }

    if (showCreateTenant) {
        CreateTenantDialog(
            isSaving = state.isManagingPlatform,
            onDismiss = { showCreateTenant = false },
            onCreate = { name, slug, email, cap ->
                onCreateTenant(name, slug, email, cap) {
                    showCreateTenant = false
                }
            },
        )
    }

    tenantToDelete?.let { tenant ->
        AlertDialog(
            onDismissRequest = { tenantToDelete = null },
            title = { Text("Delete ${tenant.name}?") },
            text = {
                Text(
                    "This removes the tenant from the platform. Consider suspending the school instead to preserve its records.",
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteTenant(tenant.id) { tenantToDelete = null }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SoftRed, contentColor = PureWhite),
                    enabled = !state.isManagingPlatform,
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { tenantToDelete = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun ManageTenantSubscriptionDialog(
    tenant: TenantInfo,
    plans: List<String>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (status: String, capacity: Int?, planCode: String?, extendDays: Int?) -> Unit,
    onRequestDelete: () -> Unit,
) {
    var status by remember(tenant.id) { mutableStateOf(tenant.status.lowercase().ifBlank { "active" }) }
    var capacityInput by remember(tenant.id) { mutableStateOf(tenant.students_capacity.takeIf { it > 0 }?.toString().orEmpty()) }
    var extendDaysInput by remember(tenant.id) { mutableStateOf("") }
    var planInput by remember(tenant.id) { mutableStateOf("") }

    val statusOptions = listOf("active", "trial", "pending_setup", "suspended", "expired")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(tenant.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "${tenant.subdomain}.educoreng.online",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Subscription status", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    statusOptions.take(3).forEach { opt ->
                        FilterChip(
                            selected = status == opt,
                            onClick = { status = opt },
                            label = { Text(opt.replace('_', ' ').replaceFirstChar { it.uppercase() }) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    statusOptions.drop(3).forEach { opt ->
                        FilterChip(
                            selected = status == opt,
                            onClick = { status = opt },
                            label = { Text(opt.replaceFirstChar { it.uppercase() }) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        )
                    }
                }
                OutlinedTextField(
                    value = capacityInput,
                    onValueChange = { capacityInput = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Student capacity") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = extendDaysInput,
                    onValueChange = { extendDaysInput = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Extend subscription (days, optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (plans.isNotEmpty()) {
                    OutlinedTextField(
                        value = planInput,
                        onValueChange = { planInput = it },
                        label = { Text("Plan code (optional)") },
                        placeholder = { Text(plans.take(3).joinToString(", ")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                TextButton(
                    onClick = onRequestDelete,
                    colors = ButtonDefaults.textButtonColors(contentColor = SoftRed),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Delete school tenant")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        status,
                        capacityInput.toIntOrNull()?.takeIf { it > 0 },
                        planInput.trim().takeIf { it.isNotBlank() },
                        extendDaysInput.toIntOrNull()?.takeIf { it > 0 },
                    )
                },
                enabled = !isSaving,
                colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                modifier = Modifier.testTag("manage_tenant_save_button"),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = PureWhite)
                } else {
                    Text("Save changes")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun CreateTenantDialog(
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onCreate: (name: String, slug: String, adminEmail: String, capacity: Int) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var slug by remember { mutableStateOf("") }
    var adminEmail by remember { mutableStateOf("") }
    var capacity by remember { mutableStateOf("100") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Provision New School", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (slug.isBlank()) {
                            slug = it.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
                        }
                    },
                    label = { Text("School name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = slug,
                    onValueChange = { slug = it.lowercase().replace(" ", "-") },
                    label = { Text("Subdomain / slug") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = adminEmail,
                    onValueChange = { adminEmail = it },
                    label = { Text("School Admin email") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = capacity,
                    onValueChange = { capacity = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Student capacity") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onCreate(name.trim(), slug.trim(), adminEmail.trim(), capacity.toIntOrNull() ?: 100)
                },
                enabled = name.isNotBlank() && slug.isNotBlank() && adminEmail.isNotBlank() && !isSaving,
                colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = PureWhite)
                } else {
                    Text("Create School")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
