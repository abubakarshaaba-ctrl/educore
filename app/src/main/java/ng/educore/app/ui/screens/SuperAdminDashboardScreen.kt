package ng.educore.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ng.educore.app.core.designsystem.components.EduCoreCard
import ng.educore.app.core.designsystem.components.HairlineListRow
import ng.educore.app.core.designsystem.components.SectionHeader
import ng.educore.app.core.designsystem.theme.*
import ng.educore.app.core.model.PlatformMetrics
import ng.educore.app.ui.AppUiState
import ng.educore.app.ui.formatNaira

@Composable
fun SuperAdminDashboardScreen(
    state: AppUiState,
    onNavigateTab: (String) -> Unit,
) {
    val isDark = MaterialTheme.colorScheme.background == NightCanvas
    val pm = state.platformMetrics ?: PlatformMetrics(
        totalRevenue = state.platformBillingOverview?.totalRevenue ?: state.stats.totalCollected,
        activeSchools = state.tenants.count { it.status.equals("active", true) },
        totalSchools = state.tenants.size,
        pendingSetup = state.tenants.count {
            it.status.equals("pending", true) || it.status.equals("pending_setup", true)
        },
        totalStudents = state.stats.activeStudents,
        staffAccounts = state.stats.totalStaff,
        suspendedSchools = state.tenants.count { it.status.equals("suspended", true) },
        expiredSubscriptions = state.tenants.count { it.status.equals("expired", true) },
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MidnightNavy,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(MidnightNavy, MidnightNavyElevated),
                            ),
                        )
                        .padding(horizontal = 20.dp, vertical = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        "Platform overview",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                    )
                    Text(
                        "Monitor schools, subscriptions and platform activity.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFCBD5E1),
                    )
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = { onNavigateTab("provision") },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChampagneGold,
                            contentColor = MidnightNavy,
                        ),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("superadmin_provision_button"),
                    ) {
                        Text("Provision school", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PlatformKpiCard(
                title = "Total Revenue",
                value = formatNaira(pm.totalRevenue),
                subtitle = "${formatNaira(pm.monthlyRevenue)} this month",
                valueColor = if (isDark) NightText else MidnightNavy,
                isDark = isDark,
                modifier = Modifier
                    .weight(1f)
                    .clickable { onNavigateTab("billing") },
            )
            PlatformKpiCard(
                title = "Active Schools",
                value = pm.activeSchools.toString(),
                subtitle = "${pm.totalSchools} total · ${pm.pendingSetup} pending setup",
                valueColor = Emerald,
                isDark = isDark,
                modifier = Modifier
                    .weight(1f)
                    .clickable { onNavigateTab("schools") },
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PlatformKpiCard(
                title = "Total Students",
                value = pm.totalStudents.toString(),
                subtitle = "${pm.staffAccounts} staff accounts",
                valueColor = if (isDark) NightText else MidnightNavy,
                isDark = isDark,
                modifier = Modifier
                    .weight(1f)
                    .clickable { onNavigateTab("platform_analytics") },
            )
            PlatformKpiCard(
                title = "Expired subscriptions",
                value = pm.expiredSubscriptions.toString(),
                subtitle = "${pm.suspendedSchools} suspended · ${pm.expiringSoon} expiring soon",
                valueColor = SoftRed,
                isDark = isDark,
                modifier = Modifier
                    .weight(1f)
                    .clickable { onNavigateTab("billing") },
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PlatformActionCard(
                title = "Manage Schools",
                subtitle = "Tenants, status and access",
                icon = Icons.Outlined.School,
                iconTint = Color(0xFFB45309),
                iconBg = if (isDark) NightSurfaceAlt else Color(0xFFFEF3C7),
                onClick = { onNavigateTab("schools") },
                modifier = Modifier.weight(1f).testTag("superadmin_action_schools"),
            )
            PlatformActionCard(
                title = "Send Broadcast",
                subtitle = "Platform communication",
                icon = Icons.Outlined.Campaign,
                iconTint = SoftRed,
                iconBg = if (isDark) NightSurfaceAlt else Color(0xFFFEE2E2),
                onClick = { onNavigateTab("broadcasts") },
                modifier = Modifier.weight(1f).testTag("superadmin_action_broadcasts"),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PlatformActionCard(
                title = "Support Inbox",
                subtitle = "School support",
                icon = Icons.Outlined.ChatBubbleOutline,
                iconTint = if (isDark) ChampagneGold else MidnightNavy,
                iconBg = if (isDark) NightSurfaceAlt else Color(0xFFEFF6FF),
                onClick = { onNavigateTab("inbox") },
                modifier = Modifier.weight(1f).testTag("superadmin_action_inbox"),
            )
            PlatformActionCard(
                title = "Platform Analytics",
                subtitle = "Usage and performance",
                icon = Icons.Outlined.ShowChart,
                iconTint = Emerald,
                iconBg = if (isDark) NightSurfaceAlt else Color(0xFFDCFCE7),
                onClick = { onNavigateTab("platform_analytics") },
                modifier = Modifier.weight(1f).testTag("superadmin_action_analytics"),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionHeader(
                title = "Registered schools (${state.tenants.size})",
                actionLabel = "All schools",
                onActionClick = { onNavigateTab("schools") },
            )
            EduCoreCard {
                if (state.tenants.isEmpty()) {
                    HairlineListRow(
                        title = "No schools loaded",
                        subtitle = "Pull down or tap refresh to load registered tenants.",
                        showDivider = false,
                    )
                } else {
                    val preview = state.tenants.take(5)
                    preview.forEachIndexed { idx, school ->
                        val termLine = listOfNotNull(
                            school.subdomain.takeIf { it.isNotBlank() }?.let { "$it.educoreng.online" },
                            "Cap ${school.students_capacity}",
                        ).joinToString(" · ")
                        val statusColor = when {
                            school.status.equals("active", true) -> Emerald
                            school.status.equals("suspended", true) || school.status.equals("expired", true) -> SoftRed
                            else -> ChampagneGold
                        }
                        HairlineListRow(
                            title = school.name,
                            subtitle = termLine,
                            trailingText = school.status.replaceFirstChar { it.uppercase() },
                            trailingColor = statusColor,
                            showDivider = idx != preview.lastIndex,
                            onClick = { onNavigateTab("schools") },
                        )
                    }
                }
            }
        }

        EduCoreCard {
            val activeAgents = state.platformAgents.count { it.active }
            val totalReferrals = state.platformAgents.sumOf { it.referrals }
            HairlineListRow(
                title = "Partner agents",
                subtitle = "$activeAgents active · $totalReferrals total referral(s)",
                trailingText = if (state.chatUnreadCount > 0) "${state.chatUnreadCount} unread" else "Open",
                trailingColor = if (state.chatUnreadCount > 0) ChampagneGold else Emerald,
                showDivider = false,
                onClick = { onNavigateTab("platform_agents") },
            )
        }
    }
}

@Composable
private fun PlatformKpiCard(
    title: String,
    value: String,
    subtitle: String,
    valueColor: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = if (isDark) NightSurface else PureWhite,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PlatformActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = MaterialTheme.colorScheme.background == NightCanvas
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (isDark) NightSurface else PureWhite,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun PlatformSchoolsScreen(
    state: AppUiState,
    onNavigateTab: (String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("all") }

    val filtered = remember(state.tenants, query, statusFilter) {
        val q = query.trim().lowercase()
        state.tenants.filter { t ->
            val matchStatus = when (statusFilter) {
                "all" -> true
                "pending" -> t.status.equals("pending", true) || t.status.equals("pending_setup", true)
                else -> t.status.equals(statusFilter, true)
            }
            val matchQ = q.isEmpty() ||
                t.name.lowercase().contains(q) ||
                t.subdomain.lowercase().contains(q) ||
                t.address.lowercase().contains(q)
            matchStatus && matchQ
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
            Column {
                Text("All Schools", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    "${filtered.size} of ${state.tenants.size} school tenant(s)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(
                onClick = { onNavigateTab("provision") },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold, contentColor = MidnightNavy),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("platform_schools_provision_button"),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Provision", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search school name, slug, or address") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("platform_schools_search_input"),
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("all" to "All", "active" to "Active", "pending" to "Pending", "suspended" to "Suspended").forEach { (key, label) ->
                FilterChip(
                    selected = statusFilter == key,
                    onClick = { statusFilter = key },
                    label = { Text(label) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                )
            }
        }

        EduCoreCard {
            if (filtered.isEmpty()) {
                HairlineListRow(
                    title = "No matching schools",
                    subtitle = if (state.tenants.isEmpty()) "Refresh to load registered tenants from the platform server." else "Try clearing your search or changing the status filter.",
                    showDivider = false,
                )
            } else {
                filtered.forEachIndexed { idx, school ->
                    val statusColor = when {
                        school.status.equals("active", true) -> Emerald
                        school.status.equals("suspended", true) || school.status.equals("expired", true) -> SoftRed
                        else -> ChampagneGold
                    }
                    val sub = buildString {
                        if (school.subdomain.isNotBlank()) append("${school.subdomain}.educoreng.online")
                        val sess = listOfNotNull(
                            school.current_term.takeIf { it.isNotBlank() },
                            school.current_session.takeIf { it.isNotBlank() },
                        ).joinToString(" · ")
                        if (sess.isNotBlank()) {
                            if (isNotEmpty()) append("\n")
                            append(sess)
                        }
                        if (school.students_capacity > 0) {
                            if (isNotEmpty()) append(" · ")
                            append("${school.students_capacity} students")
                        }
                        if (school.address.isNotBlank()) {
                            if (isNotEmpty()) append("\n")
                            append(school.address)
                        }
                    }
                    HairlineListRow(
                        title = school.name,
                        subtitle = sub.ifBlank { "Registered tenant" },
                        trailingText = school.status.replaceFirstChar { it.uppercase() },
                        trailingColor = statusColor,
                        showDivider = idx != filtered.lastIndex,
                    )
                }
            }
        }
    }
}

@Composable
fun PlatformAgentsScreen(
    state: AppUiState,
    onOpenAgentChat: (Int) -> Unit,
    onOpenGroupChat: () -> Unit,
    onCreateAgent: (name: String, email: String, phone: String, commissionRate: String, stateLocation: String, onSuccess: () -> Unit) -> Unit = { _, _, _, _, _, _ -> },
    onUpdateAgent: (agentId: Int, name: String?, phone: String?, active: Boolean?, commissionRate: String?, onSuccess: () -> Unit) -> Unit = { _, _, _, _, _, _ -> },
    onMarkPayout: (agentId: Int, status: String, note: String) -> Unit = { _, _, _ -> },
) {
    var query by remember { mutableStateOf("") }
    var filterStatus by remember { mutableStateOf("all") }
    var showCreateAgent by remember { mutableStateOf(false) }
    var selectedAgent by remember { mutableStateOf<ng.educore.app.core.model.PlatformAgentItem?>(null) }

    val filtered = remember(state.platformAgents, query, filterStatus) {
        val q = query.trim().lowercase()
        state.platformAgents.filter { agent ->
            val matchesFilter = when (filterStatus) {
                "active" -> agent.active
                "inactive" -> !agent.active
                else -> true
            }
            val matchesQuery = q.isEmpty() ||
                agent.name.lowercase().contains(q) ||
                agent.email.lowercase().contains(q) ||
                agent.phone.lowercase().contains(q) ||
                agent.referralCode.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }
    val activeCount = state.platformAgents.count { it.active }
    val inactiveCount = state.platformAgents.count { !it.active }
    val totalReferrals = state.platformAgents.sumOf { it.referrals }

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
                Text("Partner Agents", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    "Create, edit, activate/suspend & manage agent payouts",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(
                onClick = { showCreateAgent = true },
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("platform_add_agent_button"),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add Agent", style = MaterialTheme.typography.labelMedium)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            EduCoreCard(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Active agents", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("$activeCount", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Emerald)
                }
            }
            EduCoreCard(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Total referrals", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("$totalReferrals", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = ChampagneGold)
                }
            }
        }

        EduCoreCard {
            HairlineListRow(
                title = "Agent Community Group Chat",
                subtitle = "Message all active partner agents at once",
                trailingText = if (state.chatUnreadCount > 0) "${state.chatUnreadCount} unread" else "Open",
                trailingColor = if (state.chatUnreadCount > 0) ChampagneGold else Emerald,
                showDivider = false,
                onClick = onOpenGroupChat,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = filterStatus == "all",
                onClick = { filterStatus = "all" },
                label = { Text("All (${state.platformAgents.size})") },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            )
            FilterChip(
                selected = filterStatus == "active",
                onClick = { filterStatus = "active" },
                label = { Text("Active ($activeCount)") },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            )
            FilterChip(
                selected = filterStatus == "inactive",
                onClick = { filterStatus = "inactive" },
                label = { Text("Inactive ($inactiveCount)") },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            )
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search agent name, email, phone, or referral code") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("platform_agents_search_input"),
        )

        EduCoreCard {
            if (filtered.isEmpty()) {
                HairlineListRow(
                    title = "No partner agents found",
                    subtitle = "Tap Add Agent to register a new partner agent or adjust your filter.",
                    showDivider = false,
                )
            } else {
                filtered.forEachIndexed { idx, agent ->
                    val contactLine = listOfNotNull(
                        agent.email.takeIf { it.isNotBlank() },
                        agent.phone.takeIf { it.isNotBlank() },
                    ).joinToString(" · ")
                    val subtitle = buildString {
                        if (contactLine.isNotBlank()) append(contactLine)
                        if (isNotEmpty()) append("\n")
                        append("${agent.referrals} referral(s)")
                        if (agent.referralCode.isNotBlank()) append(" · Code: ${agent.referralCode}")
                        if (agent.commissionRate.isNotBlank()) append(" · ${agent.commissionRate}%")
                        if (agent.pendingPayout > 0.0) append("\nPending payout: ${formatNaira(agent.pendingPayout)}")
                    }
                    HairlineListRow(
                        title = agent.name.ifBlank { "Agent #${agent.id}" },
                        subtitle = subtitle,
                        trailingText = when {
                            agent.unread > 0 -> "${agent.unread} unread"
                            agent.active -> "Manage"
                            else -> "Inactive"
                        },
                        trailingColor = when {
                            agent.unread > 0 -> ChampagneGold
                            agent.active -> Emerald
                            else -> SoftRed
                        },
                        showDivider = idx != filtered.lastIndex,
                        onClick = { selectedAgent = agent },
                    )
                }
            }
        }
    }

    if (showCreateAgent) {
        var name by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var commission by remember { mutableStateOf("15") }
        var stateLoc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateAgent = false },
            title = { Text("Add Partner Agent", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = commission,
                            onValueChange = { commission = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text("Rate (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = stateLoc,
                            onValueChange = { stateLoc = it },
                            label = { Text("State") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateAgent(name.trim(), email.trim(), phone.trim(), commission.trim(), stateLoc.trim()) {
                            showCreateAgent = false
                        }
                    },
                    enabled = name.isNotBlank() && email.isNotBlank() && !state.isManagingPlatform,
                    colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                ) {
                    Text("Create Agent")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateAgent = false }) { Text("Cancel") }
            },
        )
    }

    selectedAgent?.let { agent ->
        var editName by remember(agent.id) { mutableStateOf(agent.name) }
        var editPhone by remember(agent.id) { mutableStateOf(agent.phone) }
        var editCommission by remember(agent.id) { mutableStateOf(agent.commissionRate) }
        var editActive by remember(agent.id) { mutableStateOf(agent.active) }

        AlertDialog(
            onDismissRequest = { selectedAgent = null },
            title = {
                Column {
                    Text(agent.name.ifBlank { "Agent #${agent.id}" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "${agent.email.ifBlank { "No email" }} · ${agent.referrals} referral(s)",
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
                    OutlinedTextField(value = editName, onValueChange = { editName = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = editPhone, onValueChange = { editPhone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = editCommission,
                        onValueChange = { editCommission = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Commission rate (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth().clickable { editActive = !editActive },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(if (editActive) "Agent is Active" else "Agent is Suspended", fontWeight = FontWeight.SemiBold)
                            Switch(checked = editActive, onCheckedChange = { editActive = it })
                        }
                    }
                    if (agent.pendingPayout > 0.0) {
                        Text(
                            "Pending payout: ${formatNaira(agent.pendingPayout)} (process payouts on the web admin portal)",
                            style = MaterialTheme.typography.bodySmall,
                            color = ChampagneGold,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            selectedAgent = null
                            onOpenAgentChat(agent.id)
                        },
                        enabled = agent.active,
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text("Open Private Chat")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateAgent(
                            agent.id,
                            editName.trim(),
                            editPhone.trim(),
                            editActive,
                            editCommission.trim().takeIf { it.isNotBlank() },
                        ) {
                            selectedAgent = null
                        }
                    },
                    enabled = !state.isManagingPlatform,
                    colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                ) {
                    Text("Save Changes")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedAgent = null }) { Text("Close") }
            },
        )
    }
}

@Composable
fun PlatformAnalyticsScreen(
    state: AppUiState,
    onNavigateTab: (String) -> Unit,
) {
    val pm = state.platformMetrics
    val pb = state.platformBillingOverview
    val active = state.tenants.count { it.status.equals("active", true) }
    val pending = state.tenants.count { it.status.equals("pending", true) || it.status.equals("pending_setup", true) }
    val suspended = state.tenants.count { it.status.equals("suspended", true) || it.status.equals("expired", true) }
    val topSchools = state.tenants.sortedByDescending { it.students_capacity }.take(8)
    val topAgents = state.platformAgents.sortedByDescending { it.referrals }.take(5)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Platform Analytics", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            EduCoreCard(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Total revenue", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatNaira(pm?.totalRevenue ?: pb?.totalRevenue ?: 0.0), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Emerald)
                }
            }
            EduCoreCard(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Confirmed payments", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${pb?.confirmedPayments ?: 0}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            EduCoreCard(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Pending transfers", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${pb?.pendingTransfers ?: 0}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = ChampagneGold)
                }
            }
            EduCoreCard(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Unpaid invoices", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${pb?.pendingInvoices ?: 0}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = SoftRed)
                }
            }
        }

        SectionHeader("Tenant status breakdown")
        EduCoreCard {
            val total = state.tenants.size.coerceAtLeast(1)
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                StatusBarRow("Active", active, total, Emerald)
                StatusBarRow("Pending setup", pending, total, ChampagneGold)
                StatusBarRow("Suspended / Expired", suspended, total, SoftRed)
            }
        }

        SectionHeader("Largest schools by student count", actionLabel = "All", onActionClick = { onNavigateTab("schools") })
        EduCoreCard {
            if (topSchools.isEmpty()) {
                HairlineListRow("No school data", "Refresh to load tenant enrolment metrics.", showDivider = false)
            } else {
                topSchools.forEachIndexed { idx, s ->
                    HairlineListRow(
                        title = s.name,
                        subtitle = "${s.subdomain}.educoreng.online",
                        trailingText = "${s.students_capacity}",
                        showDivider = idx != topSchools.lastIndex,
                        onClick = { onNavigateTab("schools") },
                    )
                }
            }
        }

        if (topAgents.isNotEmpty()) {
            SectionHeader("Top partner agents", actionLabel = "Agents", onActionClick = { onNavigateTab("platform_agents") })
            EduCoreCard {
                topAgents.forEachIndexed { idx, a ->
                    HairlineListRow(
                        title = a.name.ifBlank { "Agent #${a.id}" },
                        subtitle = a.email.ifBlank { "Partner agent" },
                        trailingText = "${a.referrals} ref",
                        trailingColor = ChampagneGold,
                        showDivider = idx != topAgents.lastIndex,
                        onClick = { onNavigateTab("platform_agents") },
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusBarRow(label: String, count: Int, total: Int, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text("$count", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = color)
        }
        LinearProgressIndicator(
            progress = { (count.toFloat() / total.toFloat()).coerceIn(0f, 1f) },
            color = color,
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
        )
    }
}

@Composable
fun PlatformPricingScreen(
    state: AppUiState,
    onEstimatePricing: (Int) -> Unit,
    onNavigateTab: (String) -> Unit,
) {
    var studentCountInput by remember { mutableStateOf("100") }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Subscription Pricing", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        EduCoreCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Calculate termly and annual platform subscription rates using live billing rules.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = studentCountInput,
                    onValueChange = { studentCountInput = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Number of students") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("platform_pricing_students_input"),
                )
                Button(
                    onClick = {
                        val count = studentCountInput.toIntOrNull() ?: 0
                        if (count > 0) onEstimatePricing(count)
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("platform_estimate_pricing_button"),
                ) {
                    Text("Estimate pricing")
                }
            }
        }

        state.pricingQuote?.let { q ->
            EduCoreCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Quote for ${q.students} students", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (q.isFree) {
                        Text("Free tier eligible", style = MaterialTheme.typography.bodyMedium, color = Emerald, fontWeight = FontWeight.SemiBold)
                    } else {
                        HairlineListRow("Termly rate", "Per academic term", trailingText = formatNaira(q.termlyNgn), trailingColor = ChampagneGold, showDivider = true)
                        HairlineListRow("Annual rate", "Full academic session", trailingText = formatNaira(q.annualNgn), trailingColor = Emerald, showDivider = false)
                    }
                }
            }
        }

        OutlinedButton(
            onClick = { onNavigateTab("billing") },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("platform_open_revenue_button"),
        ) {
            Text("Open Revenue & Payments")
        }
    }
}

@Composable
fun PlatformSystemHealthScreen(
    state: AppUiState,
    onCheckHealth: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("System Health", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        EduCoreCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    state.healthStatus ?: "Tap Check Server Health to verify connectivity with educoreng.online.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Button(
                    onClick = onCheckHealth,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("platform_check_health_button"),
                ) {
                    Text("Check Server Health")
                }
            }
        }
    }
}

@Composable
fun PlatformProvisionNoticeScreen(
    isSaving: Boolean = false,
    onCreateTenant: (name: String, slug: String, adminEmail: String, capacity: Int, onSuccess: () -> Unit) -> Unit = { _, _, _, _, _ -> },
    onNavigateTab: (String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var slug by remember { mutableStateOf("") }
    var slugManuallyEdited by remember { mutableStateOf(false) }
    var adminEmail by remember { mutableStateOf("") }
    var capacity by remember { mutableStateOf("100") }

    val canSubmit = name.isNotBlank() && slug.isNotBlank() && adminEmail.isNotBlank() && !isSaving

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Provision New School", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                "Create a live school tenant, generate its portal subdomain, and assign the founding School Administrator.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        EduCoreCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { input ->
                        name = input
                        if (!slugManuallyEdited) {
                            slug = input.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
                        }
                    },
                    label = { Text("School name") },
                    placeholder = { Text("e.g., Crestfield International Academy") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("provision_school_name_input"),
                )

                OutlinedTextField(
                    value = slug,
                    onValueChange = {
                        slugManuallyEdited = true
                        slug = it.lowercase().replace(Regex("[^a-z0-9-]"), "")
                    },
                    label = { Text("Subdomain / portal slug") },
                    supportingText = {
                        val preview = slug.ifBlank { "yourschool" }
                        Text("Portal URL: https://$preview.educoreng.online")
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("provision_school_slug_input"),
                )

                OutlinedTextField(
                    value = adminEmail,
                    onValueChange = { adminEmail = it },
                    label = { Text("School Admin email") },
                    placeholder = { Text("admin@school.edu.ng") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("provision_school_email_input"),
                )

                OutlinedTextField(
                    value = capacity,
                    onValueChange = { capacity = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Initial student capacity") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("provision_school_capacity_input"),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(50, 100, 250, 500, 1000).forEach { preset ->
                        FilterChip(
                            selected = capacity.toIntOrNull() == preset,
                            onClick = { capacity = preset.toString() },
                            label = { Text("$preset seats") },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        )
                    }
                }

                Button(
                    onClick = {
                        val cap = (capacity.toIntOrNull() ?: 100).coerceAtLeast(10)
                        onCreateTenant(name.trim(), slug.trim(), adminEmail.trim(), cap) {
                            name = ""
                            slug = ""
                            slugManuallyEdited = false
                            adminEmail = ""
                            capacity = "100"
                            onNavigateTab("schools")
                        }
                    },
                    enabled = canSubmit,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("platform_provision_create_button"),
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = PureWhite)
                        Spacer(Modifier.width(8.dp))
                        Text("Provisioning school...")
                    } else {
                        Icon(Icons.Outlined.AddBusiness, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Create School", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        OutlinedButton(
            onClick = { onNavigateTab("schools") },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("platform_provision_view_schools_button"),
        ) {
            Text("View All Schools")
        }
    }
}
