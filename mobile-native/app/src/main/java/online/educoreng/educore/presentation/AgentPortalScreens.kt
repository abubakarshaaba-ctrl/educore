package online.educoreng.educore.presentation

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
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
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Total commission earned", style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = .86f), modifier = Modifier.weight(1f))
                Icon(Icons.Default.AccountBalanceWallet, null, tint = EduCoreColors.Gold400)
            }
            Text(money(data.optString("total_earned")), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.SemiBold)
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
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        AgentMetric("Referred schools", data.optString("total_schools", "—"), Icons.Default.School, Modifier.weight(1f))
        AgentMetric("Approved schools", data.optString("approved", "—"), Icons.Default.CheckCircle, Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        AgentMetric("Other referrals", if (data.has("total_schools") && data.has("approved"))
            (data.optInt("total_schools") - data.optInt("approved")).coerceAtLeast(0).toString() else "—",
            Icons.Default.People, Modifier.weight(1f))
        AgentMetric("Unread announcements", data.optString("unread", "—"), Icons.Default.Notifications, Modifier.weight(1f))
    }
    Text("Quick actions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AgentShortcut("Schools", Icons.Default.School, Modifier.weight(1f)) { navigate("/schools", "My schools") }
        AgentShortcut("Chats", Icons.Default.Chat, Modifier.weight(1f)) { navigate("/chat/private", "Chats") }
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
private fun AgentMetric(label: String, value: String, icon: ImageVector, modifier: Modifier = Modifier) {
    PortalCard(modifier) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AgentShortcut(label: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.padding(horizontal = 4.dp, vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelMedium)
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
        Text(status.replace('_', ' ').replaceFirstChar { it.uppercase() }, Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun AgentEmpty(title: String, detail: String, icon: ImageVector) {
    PortalCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(32.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(detail, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
internal fun AgentDirectory(data: JSONObject, busy: Boolean, onToggle: (JSONObject) -> Unit, onChat: (JSONObject) -> Unit) {
    val agents = jsonRows(data, "agents")
    var query by remember { mutableStateOf("") }
    val filtered = agents.filter { it.optString("name").contains(query, true) || it.optString("email").contains(query, true) }
    PortalSectionTitle("Agent management", "Manage registered agents and conversations.")
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        AgentMetric("Listed agents", agents.size.toString(), Icons.Default.People, Modifier.weight(1f))
        AgentMetric("Active", agents.count { it.optBoolean("active") }.toString(), Icons.Default.CheckCircle, Modifier.weight(1f))
    }
    OutlinedTextField(query, { query = it }, label = { Text("Search agents") }, singleLine = true,
        leadingIcon = { Icon(Icons.Default.Search, null) }, modifier = Modifier.fillMaxWidth())
    if (filtered.isEmpty()) AgentEmpty("No agents found", "Try another search.", Icons.Default.People)
    filtered.forEach { agent ->
        key(agent.optLong("id")) {
            val active = agent.optBoolean("active")
            PortalCard(Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(44.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(agent.optString("name").take(2).uppercase(), color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(agent.optString("name"), style = MaterialTheme.typography.titleMedium)
                        Text(agent.optString("email"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                AgentStatus(if (active) "Active" else "Inactive")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onToggle(agent) }, enabled = !busy) { Text(if (active) "Deactivate" else "Activate") }
                    if (active) Button(onClick = { onChat(agent) }, enabled = !busy) { Text("Chat") }
                }
            }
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
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Total commission earned", color = Color.White.copy(alpha = .85f),
                style = MaterialTheme.typography.labelMedium)
            Text(money(dashboard.optString("total_earned")), style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold)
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
internal fun AgentConversation(data: JSONObject, path: String, client: AgentPortalClient, busy: Boolean,
                               modifier: Modifier = Modifier, earlier: () -> Unit) {
    val messages = jsonRows(data, "items")
    val list = rememberLazyListState()
    val lastId = messages.lastOrNull()?.optLong("id")
    LaunchedEffect(path, lastId) {
        if (messages.isNotEmpty()) list.scrollToItem(messages.lastIndex + (if (data.isNull("older")) 0 else 1))
    }
    LazyColumn(modifier.fillMaxWidth(), state = list, contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)) {
        if (!data.isNull("older")) item(key = "earlier") {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TextButton(onClick = earlier, enabled = !busy) { Text("Load earlier messages") }
            }
        }
        if (messages.isEmpty()) item { AgentEmpty("No messages yet", "Start the conversation below.", Icons.Default.Chat) }
        items(messages, key = { it.getLong("id") }) { message ->
            // The existing API supplies names, not a sender identifier. Never infer message ownership
            // using a display name: each bubble explicitly shows the sender.
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                Surface(modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(.9f),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(topStart = 4.dp, topEnd = 14.dp, bottomStart = 14.dp, bottomEnd = 14.dp)) {
                    Column(Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(message.optString("title"), style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                        val body = if (message.isNull("detail")) "" else message.optString("detail")
                        if (body.isNotBlank()) Text(body, style = MaterialTheme.typography.bodyMedium)
                        if (!message.isNull("attachment")) AgentChatAttachment(client, path,
                            message.getLong("id"), message.getString("attachment"))
                        Text(message.optString("time"), style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.End))
                    }
                }
            }
        }
    }
}

@Composable
internal fun AgentPasswordHelp() {
    val context = LocalContext.current
    TextButton(onClick = {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://educoreng.online/agent/portal/login"))) }
    }) { Text("Forgot password? Open agent login on web") }
}
