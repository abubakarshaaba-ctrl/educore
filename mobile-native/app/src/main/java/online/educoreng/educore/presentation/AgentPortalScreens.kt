package online.educoreng.educore.presentation

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.launch
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import online.educoreng.educore.core.designsystem.theme.EduCoreColors
import org.json.JSONObject
import java.text.NumberFormat
import java.util.Locale

private fun jsonRows(data: JSONObject, key: String): List<JSONObject> {
    val items = data.optJSONArray(key) ?: return emptyList()
    return (0 until items.length()).mapNotNull { items.optJSONObject(it) }
}

private fun money(value: String): String {
    val amount = value.replace(",", "").toBigDecimalOrNull() ?: return "—"
    return "₦" + NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }.format(amount)
}

@Composable
internal fun AgentDashboard(data: JSONObject, navigate: (String, String) -> Unit) {
    val name = data.optString("name").trim()
    PortalSectionTitle(if (name.isBlank()) "Welcome back" else "Welcome, " + name.substringBefore(" "),
        "Your agent workspace")
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = EduCoreColors.Navy900,
        contentColor = Color.White) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Total commission earned", style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = .86f), modifier = Modifier.weight(1f))
                Icon(Icons.Default.AccountBalanceWallet, null, tint = EduCoreColors.Gold400)
            }
            Text(money(data.optString("total_earned")), style = MaterialTheme.typography.headlineLarge)
            HorizontalDivider(color = Color.White.copy(alpha = .18f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Unpaid balance", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = .8f))
                    Text(money(data.optString("unpaid")), style = MaterialTheme.typography.titleLarge)
                }
                TextButton(onClick = { navigate("/earnings", "Earnings & payouts") }) {
                    Text("View earnings", color = EduCoreColors.Gold400)
                }
            }
        }
    }
    AgentMetricPair(
        first = { AgentMetric("Referred schools", data.optString("total_schools", "—"), Icons.Default.School, it) },
        second = { AgentMetric("Approved schools", data.optString("approved", "—"), Icons.Default.CheckCircle, it) },
    )
    AgentMetricPair(
        first = { AgentMetric("Other referrals", if (data.has("total_schools") && data.has("approved"))
            (data.optInt("total_schools") - data.optInt("approved")).coerceAtLeast(0).toString() else "—",
            Icons.Default.People, it) },
        second = { AgentMetric("Unread announcements", data.optString("unread", "—"), Icons.Default.Notifications, it) },
    )
    Text("Quick actions", style = MaterialTheme.typography.titleMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AgentShortcut("Schools", Icons.Default.School, Modifier.weight(1f)) { navigate("/schools", "My schools") }
        AgentShortcut("Chats", Icons.Default.Chat, Modifier.weight(1f)) { navigate("/chats", "Chats") }
        AgentShortcut("Notices", Icons.Default.Campaign, Modifier.weight(1f)) { navigate("/messages", "Announcements") }
    }
    val referral = data.optString("referral")
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var copied by remember(referral) { mutableStateOf(false) }
    PortalCard(Modifier.fillMaxWidth()) {
        Text("Your referral link", style = MaterialTheme.typography.titleMedium)
        Text("Share your link with schools interested in EduCoreNG.", color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium)
        Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()) {
            SelectionContainer { Text(referral.ifBlank { "No referral link available" }, Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodySmall) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(modifier = Modifier.weight(1f), enabled = referral.isNotBlank(), onClick = {
                clipboard.setText(AnnotatedString(referral)); copied = true
            }) {
                Icon(Icons.Default.ContentCopy, null, Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (copied) "Copied" else "Copy")
            }
            OutlinedButton(modifier = Modifier.weight(1f), enabled = referral.isNotBlank(), onClick = {
                context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"; putExtra(Intent.EXTRA_TEXT, referral)
                }, "Share referral link"))
            }) {
                Icon(Icons.Default.Share, null, Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp)); Text("Share")
            }
        }
    }
}

@Composable
private fun AgentMetricPair(first: @Composable (Modifier) -> Unit, second: @Composable (Modifier) -> Unit) {
    val scale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth >= 300.dp * scale) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                first(Modifier.weight(1f)); second(Modifier.weight(1f))
            }
        } else {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                first(Modifier.fillMaxWidth()); second(Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun AgentMetric(label: String, value: String, icon: ImageVector, modifier: Modifier = Modifier) {
    PortalCard(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer) {
                Icon(icon, null, Modifier.padding(4.dp).size(18.dp))
            }
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(value, style = MaterialTheme.typography.headlineSmall)
    }
}

@Composable
private fun AgentShortcut(label: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.heightIn(min = 48.dp).padding(horizontal = 4.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun AgentStatus(status: String) {
    val normalized = status.lowercase()
    Surface(shape = RoundedCornerShape(6.dp),
        color = if (normalized in setOf("approved", "paid", "active")) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.secondaryContainer,
        contentColor = if (normalized in setOf("approved", "paid", "active")) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSecondaryContainer) {
        Text(status.replace('_', ' ').replaceFirstChar { it.uppercase() }, Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun AgentEmpty(title: String, detail: String, icon: ImageVector) {
    PortalCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(32.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(detail, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
internal fun SuperAdminOverview(data: JSONObject, open: (String, String) -> Unit) {
    val agents = remember(data) { jsonRows(data, "agents") }
    val summary = data.optJSONObject("summary")
    val total = summary?.optInt("total") ?: agents.size
    val active = summary?.optInt("active") ?: agents.count { it.optBoolean("active") }
    Surface(shape = RoundedCornerShape(18.dp), color = EduCoreColors.Navy900, contentColor = Color.White,
        modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Super Admin", style = MaterialTheme.typography.labelLarge, color = EduCoreColors.Gold400)
                    Text("Agent network", style = MaterialTheme.typography.headlineSmall)
                }
                Icon(Icons.Default.AdminPanelSettings, null, Modifier.size(32.dp), tint = EduCoreColors.Gold400)
            }
            Text(total.toString(), style = MaterialTheme.typography.displaySmall)
            Text(if (summary != null) "Registered agents" else "Agents on this page", style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = .78f))
            if (total > 0 && active in 0..total && (summary == null ||
                    (summary.has("total") && !summary.isNull("total") && summary.has("active") && !summary.isNull("active")))) {
                LinearProgressIndicator(
                    progress = { active.toFloat() / total },
                    modifier = Modifier.fillMaxWidth().height(6.dp),
                    color = EduCoreColors.Gold400,
                    trackColor = Color.White.copy(alpha = .20f),
                )
            }
            HorizontalDivider(color = Color.White.copy(alpha = .2f))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(active.toString(), style = MaterialTheme.typography.headlineSmall, color = Color.White)
                    Text("Active", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = .8f))
                }
                Column(Modifier.weight(1f)) {
                    Text((total - active).coerceAtLeast(0).toString(), style = MaterialTheme.typography.headlineSmall)
                    Text("Inactive", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = .8f))
                }
            }
        }
    }
    if (summary != null) {
        AgentMetricPair(
            first = { AgentMetric("Commission earned", money(summary.optString("earned")), Icons.Default.AccountBalanceWallet, it) },
            second = { AgentMetric("Commission paid", money(summary.optString("paid")), Icons.Default.Payments, it) },
        )
    }
    Text("Manage", style = MaterialTheme.typography.titleMedium)
    AdminActionRow("Agent directory", "Find agents and manage access", Icons.Default.People) { open("", "Agents") }
    AdminActionRow("Agent conversations", "Private and group chats", Icons.Default.Chat) { open("/chats", "Chats") }
    AdminActionRow("Settings", "Chat notifications and account", Icons.Default.Settings) { open("/settings", "Settings") }
}

@Composable
private fun AdminActionRow(title: String, subtitle: String, icon: ImageVector, onClick: () -> Unit) {
    Surface(onClick = onClick, color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Row(Modifier.heightIn(min = 48.dp).padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(34.dp)) {
                Box(contentAlignment = Alignment.Center) { Icon(icon, null, tint = MaterialTheme.colorScheme.onPrimaryContainer) }
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Default.ChevronRight, null)
        }
    }
}

@Composable
internal fun AgentDirectory(data: JSONObject, busy: Boolean, page: Int, modifier: Modifier = Modifier,
                            onPage: (Int) -> Unit, onToggle: (JSONObject) -> Unit, onChat: (JSONObject) -> Unit) {
    val agents = remember(data) { jsonRows(data, "agents") }
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("All") }
    val filtered = remember(agents, query, filter) {
        agents.filter { (filter == "All" || it.optBoolean("active") == (filter == "Active")) &&
            (it.optString("name").contains(query, true) || it.optString("email").contains(query, true)) }
    }
    Column(modifier.fillMaxWidth().padding(horizontal = 10.dp)) {
        OutlinedTextField(query, { query = it }, placeholder = { Text("Search this page") }, singleLine = true,
            leadingIcon = { Icon(Icons.Default.Search, null) }, modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            trailingIcon = { if (query.isNotBlank()) IconButton(onClick = { query = "" }) { Icon(Icons.Default.Close, "Clear search") } },
            shape = RoundedCornerShape(12.dp))
        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf("All", "Active", "Inactive").forEach { status ->
                FilterChip(selected = filter == status, onClick = { filter = status }, label = { Text(status) })
            }
        }
        Text("${filtered.size} shown", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp))
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            if (filtered.isEmpty()) item { AgentEmpty("No agents found", "Change the filter or search another page.", Icons.Default.People) }
            items(filtered, key = { it.getLong("id") }) { agent ->
                val active = agent.optBoolean("active")
                var expanded by remember { mutableStateOf(false) }
                Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp)) {
                    Row(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        val initials = agent.optString("name").trim().split(Regex("\\s+")).take(2)
                            .mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("")
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(34.dp)) {
                            Box(contentAlignment = Alignment.Center) { Text(initials, style = MaterialTheme.typography.labelLarge) }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(agent.optString("name"), style = MaterialTheme.typography.titleSmall,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(agent.optString("email"), style = MaterialTheme.typography.bodySmall, maxLines = 1,
                                overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(if (active) "Active · ${agent.optInt("referrals")} referrals" else "Inactive",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (active) IconButton(onClick = { onChat(agent) }, enabled = !busy) { Icon(Icons.Default.Chat, "Chat with agent") }
                        Box {
                            IconButton(onClick = { expanded = true }, enabled = !busy) { Icon(Icons.Default.MoreVert, "Agent actions") }
                            DropdownMenu(expanded, { expanded = false }) {
                                DropdownMenuItem(text = { Text(if (active) "Deactivate" else "Activate") },
                                    onClick = { expanded = false; onToggle(agent) })
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
        if (page > 1 || data.optBoolean("more")) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { onPage(page - 1) }, enabled = !busy && page > 1) { Text("Previous") }
            Text("Page $page", style = MaterialTheme.typography.labelMedium)
            TextButton(onClick = { onPage(page + 1) }, enabled = !busy && data.optBoolean("more")) { Text("Next") }
        }
    }
}

@Composable
internal fun AgentRecords(data: JSONObject, path: String, dashboard: JSONObject) {
    val records = jsonRows(data, "items")
    var query by remember(path) { mutableStateOf("") }
    val schools = path == "/schools"
    val earnings = path == "/earnings"
    val title = when { schools -> "My schools"; earnings -> "Payout history"; else -> "Announcements" }
    PortalSectionTitle(title, when {
        schools -> "Track your school referrals."
        earnings -> "Review commission payout records."
        else -> "Updates from the EduCoreNG team."
    })
    if (earnings) Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
        color = EduCoreColors.Navy900, contentColor = Color.White) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Total commission earned", color = Color.White.copy(alpha = .85f),
                style = MaterialTheme.typography.labelMedium)
            Text(money(dashboard.optString("total_earned")), style = MaterialTheme.typography.headlineMedium)
            HorizontalDivider(color = Color.White.copy(alpha = .2f))
            Text("Unpaid balance", color = Color.White.copy(alpha = .85f), style = MaterialTheme.typography.labelMedium)
            Text(money(dashboard.optString("unpaid")), style = MaterialTheme.typography.titleLarge)
        }
    }
    if (schools) OutlinedTextField(query, { query = it }, label = { Text("Search this page") }, singleLine = true,
        leadingIcon = { Icon(Icons.Default.Search, null) }, modifier = Modifier.fillMaxWidth())
    val filtered = records.filter { !schools || it.optString("title").contains(query, true) || it.optString("detail").contains(query, true) }
    if (filtered.isEmpty()) AgentEmpty(if (query.isNotBlank()) "No matching schools" else "Nothing here yet",
        if (query.isNotBlank()) "Try a different school name." else "New records will appear here.",
        if (schools) Icons.Default.School else if (earnings) Icons.Default.AccountBalanceWallet else Icons.Default.Campaign)
    filtered.forEach { record ->
        PortalCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                    Icon(if (schools) Icons.Default.School else if (earnings) Icons.Default.AccountBalanceWallet else Icons.Default.Campaign,
                        null, Modifier.padding(9.dp).size(22.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                Text(record.optString("title"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            }
            if (schools || earnings) AgentStatus(record.optString("detail", "Unknown"))
            else Text(record.optString("detail"), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
internal fun AgentProfileField(field: String, data: JSONObject, fields: MutableMap<String, String>, enabled: Boolean) {
    val label = field.replace('_', ' ').replaceFirstChar { it.uppercase() }
    val value = fields[field] ?: if (data.isNull(field)) "" else data.optString(field)
    OutlinedTextField(value, { fields[field] = it }, singleLine = true, enabled = enabled,
        label = { Text(label) }, modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = when (field) {
            "phone" -> KeyboardType.Phone; "bank_account_number" -> KeyboardType.Number; else -> KeyboardType.Text
        }))
}

@Composable
internal fun AgentConversationHeader(title: String, group: Boolean, onBack: () -> Unit, busy: Boolean, onRefresh: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            IconButton(onClick = onBack, enabled = !busy) { Icon(Icons.Default.ArrowBack, "Back to chats") }
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(34.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(if (group) Icons.Default.Groups else Icons.Default.Person, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (group) "Agent community" else "Private conversation", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onRefresh, enabled = !busy) { Icon(Icons.Default.Refresh, "Refresh conversation") }
        }
    }
}

@Composable
internal fun AgentChatInbox(admin: Boolean, directory: JSONObject, history: Map<String, JSONObject>,
                            page: Int, busy: Boolean, modifier: Modifier = Modifier,
                            onPage: (Int) -> Unit, open: (String, String) -> Unit) {
    var group by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val agents = remember(directory, query) {
        jsonRows(directory, "agents").filter { it.optBoolean("active") &&
            (it.optString("name").contains(query, true) || it.optString("email").contains(query, true)) }
    }
    val chatCounts = remember(directory) {
        if (admin) directory.optJSONObject("chat") ?: JSONObject()
        else JSONObject().put("group_unread", directory.optInt("chat_group_unread", 0))
            .put("private_unread", directory.optInt("chat_private_unread", 0))
    }
    Column(modifier.fillMaxWidth().padding(horizontal = 10.dp)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !group, onClick = { group = false }, label = {
                val unread = chatCounts.optInt("private_unread", 0)
                Text(if (unread > 0) "Private chat ($unread)" else "Private chat")
            }, modifier = Modifier.weight(1f))
            FilterChip(selected = group, onClick = { group = true }, label = {
                val unread = chatCounts.optInt("group_unread", 0)
                Text(if (unread > 0) "Group chat ($unread)" else "Group chat")
            }, modifier = Modifier.weight(1f))
        }
        if (!group && admin) OutlinedTextField(query, { query = it }, placeholder = { Text("Search this page") }, singleLine = true,
            leadingIcon = { Icon(Icons.Default.Search, null) }, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            shape = RoundedCornerShape(12.dp))
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (group) item {
                ConversationPreview("Agent community", "/chat/group", true, history, open,
                    unread = chatCounts.optInt("group_unread", 0))
            }
            else if (admin) {
                if (agents.isEmpty()) item { AgentEmpty("No agents found", "Active agents are listed here.", Icons.Default.People) }
                items(agents, key = { it.getLong("id") }) { agent ->
                    ConversationPreview(agent.optString("name"), "/chat/private/" + agent.getLong("id"), false, history, open,
                        unread = agent.optInt("unread", 0))
                }
            } else item {
                ConversationPreview("Super Admin", "/chat/private", false, history, open,
                    unread = chatCounts.optInt("private_unread", 0))
            }
        }
        if (!group && admin && (page > 1 || directory.optBoolean("more"))) Row(Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { onPage(page - 1) }, enabled = !busy && page > 1) { Text("Previous") }
            Text("Page $page", style = MaterialTheme.typography.labelMedium)
            TextButton(onClick = { onPage(page + 1) }, enabled = !busy && directory.optBoolean("more")) { Text("Next") }
        }
    }
}

@Composable
private fun ConversationPreview(name: String, path: String, group: Boolean, history: Map<String, JSONObject>,
                                open: (String, String) -> Unit, unread: Int = 0) {
    val last = history[path]?.optJSONArray("items")?.let { it.optJSONObject(it.length() - 1) }
    val preview = last?.let { if (!it.isNull("attachment") && it.optString("detail").isBlank()) "Attachment" else it.optString("detail") }
        ?: "Open conversation"
    Surface(onClick = { open(path, name) }, modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Row(Modifier.heightIn(min = 48.dp).padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(48.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(if (group) Icons.Default.Groups else Icons.Default.Person, null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(name, style = MaterialTheme.typography.titleMedium)
                Text(preview, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Column(horizontalAlignment = Alignment.End) {
                last?.let { Text(chatTime(it.optString("time")), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant) }
                if (unread > 0) Badge(containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary) {
                    Text(if (unread > 99) "99+" else unread.toString(), Modifier.semantics {
                        contentDescription = "$unread unread messages"
                    })
                } else Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun chatTime(raw: String): String =
    if (raw.length >= 16) raw.substring(11, 16) else raw
private fun chatDate(raw: String): String = raw.take(10)

@Composable
internal fun AgentConversation(data: JSONObject, path: String, client: AgentPortalClient, busy: Boolean,
                               modifier: Modifier = Modifier, pending: List<PendingChatMessage> = emptyList(),
                               onRetry: (PendingChatMessage) -> Unit = {}, jumpRequest: Int = 0,
                               earlier: () -> Unit) {
    val messages = remember(data) { jsonRows(data, "items") }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val awayFromLatest by remember { derivedStateOf { list.firstVisibleItemIndex > 1 } }
    val lastId = messages.lastOrNull()?.optLong("id")
    var lastObserved by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(lastId) {
        // Incoming updates do not drag the reader out of earlier history.
        if (lastId != lastObserved && !awayFromLatest && messages.isNotEmpty()) list.scrollToItem(0)
        lastObserved = lastId
    }
    LaunchedEffect(jumpRequest, pending.size) {
        if (jumpRequest > 0 || pending.isNotEmpty()) list.scrollToItem(0)
    }
    Box(modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow)) {
        LazyColumn(Modifier.fillMaxSize(), state = list, reverseLayout = true,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)) {
            pending.asReversed().forEach { entry ->
                item(key = "pending-" + entry.clientId) {
                    val body = listOfNotNull(
                        entry.body.takeIf { it.isNotBlank() },
                        entry.attachmentName?.takeIf { it.isNotBlank() }?.let { "Attachment: $it" },
                    ).joinToString("\n")
                    ChatBubble(
                        body = body, sender = "", time = when {
                            entry.state == "sending" -> "Sending…"
                            entry.error.startsWith("Queued.") -> "Queued"
                            else -> "Not sent"
                        },
                        mine = true, sending = entry.state == "sending", failed = entry.state == "failed",
                        status = if (entry.state == "failed") "failed" else "pending",
                        onRetry = { onRetry(entry) },
                    )
                }
            }
            items(messages.indices.reversed().toList(), key = { messages[it].getLong("id") }) { index ->
                val message = messages[index]
                val mine = message.optBoolean("mine", false)
                val date = chatDate(message.optString("time"))
                val newDate = index == 0 || chatDate(messages[index - 1].optString("time")) != date
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (newDate && date.isNotBlank()) Box(Modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                        Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                            Text(date, Modifier.padding(horizontal = 11.dp, vertical = 5.dp), style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    val body = if (message.isNull("detail")) "" else message.optString("detail")
                    ChatBubble(body, if (mine || path != "/chat/group") "" else message.optString("title"),
                        chatTime(message.optString("time")), mine,
                        status = if (mine) message.optString("status", "sent") else null) {
                        if (!message.isNull("attachment")) AgentChatAttachment(client, path, message.getLong("id"), message.getString("attachment"))
                    }
                }
            }
            if (!data.isNull("older")) item(key = "earlier") {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TextButton(onClick = earlier, enabled = !busy) { Text("Load earlier messages") }
                }
            }
            if (messages.isEmpty() && pending.isEmpty()) item(key = "empty") {
                AgentEmpty("No messages yet", "Start a conversation below.", Icons.Default.Chat)
            }
        }
        if (awayFromLatest) SmallFloatingActionButton(onClick = { scope.launch { list.scrollToItem(0) } },
            modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer) {
            Icon(Icons.Default.KeyboardArrowDown, "Jump to latest messages")
        }
    }
}

@Composable
private fun ChatBubble(body: String, sender: String, time: String, mine: Boolean, sending: Boolean = false,
                       failed: Boolean = false, status: String? = null, onRetry: (() -> Unit)? = null,
                       attachment: @Composable ColumnScope.() -> Unit = {}) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val bubbleWidth = minOf(maxWidth * .84f, 420.dp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
        Surface(modifier = Modifier.widthIn(max = bubbleWidth),
            color = if (mine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
            contentColor = if (mine) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
            shape = if (mine) RoundedCornerShape(14.dp, 4.dp, 14.dp, 14.dp) else RoundedCornerShape(4.dp, 14.dp, 14.dp, 14.dp),
            border = if (mine) {
                if (failed) BorderStroke(1.dp, MaterialTheme.colorScheme.error) else null
            } else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Column(Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (sender.isNotBlank()) Text(sender, style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary)
                attachment()
                if (body.isNotBlank()) {
                    var expanded by remember(body) { mutableStateOf(false) }
                    val long = body.length > 650 || body.count { it == '\n' } > 12
                    val visibleText = if (long && !expanded) body.take(650).lineSequence().take(12).joinToString("\n") + "…" else body
                    SelectionContainer { Text(visibleText, style = MaterialTheme.typography.bodyMedium) }
                    if (long) TextButton(onClick = { expanded = !expanded }, contentPadding = PaddingValues(0.dp)) {
                        Text(if (expanded) "Show less" else "Read more")
                    }
                }
                Row(Modifier.align(Alignment.End), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (failed && onRetry != null) {
                        TextButton(onClick = onRetry, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                            modifier = Modifier.heightIn(min = 28.dp)) { Text("Retry", style = MaterialTheme.typography.labelSmall) }
                    }
                    Text(time, style = MaterialTheme.typography.labelSmall,
                        color = if (mine) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = .75f)
                            else MaterialTheme.colorScheme.onSurfaceVariant)
                    if (mine && !sending) {
                        when (status ?: "sent") {
                            "read" -> Icon(Icons.Default.DoneAll, "Read", Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.primary)
                            "delivered" -> Icon(Icons.Default.DoneAll, "Delivered", Modifier.size(14.dp))
                            "failed" -> Unit
                            else -> Icon(Icons.Default.Check, "Sent to server", Modifier.size(13.dp))
                        }
                    }
                }
            }
        }
    }
}
}

