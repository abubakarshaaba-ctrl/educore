package online.educoreng.educore.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.json.JSONObject

@Composable
internal fun AgentWorkspace(admin: Boolean, onExit: () -> Unit) {
    val client = remember(admin) { AgentPortalClient(admin) }
    DisposableEffect(client) { onDispose { client.clear() } }
    val scope = rememberCoroutineScope()
    var authenticated by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var path by remember { mutableStateOf(if (admin) "" else "/dashboard") }
    var heading by remember { mutableStateOf(if (admin) "Agent management" else "Dashboard") }
    var data by remember { mutableStateOf(JSONObject()) }
    var draft by remember(path) { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var page by remember { mutableIntStateOf(1) }
    var attachmentGeneration by remember { mutableIntStateOf(0) }
    var menu by remember { mutableStateOf(false) }
    val run: (suspend () -> Unit) -> Unit = { action ->
        if (!busy) {
            busy = true
            error = ""
            scope.launch {
                try { action() }
                catch (e: CancellationException) { throw e }
                catch (e: PortalSessionExpired) {
                    client.clear()
                    authenticated = false
                    data = JSONObject()
                    error = e.message.orEmpty()
                } catch (e: Exception) { error = e.localizedMessage ?: "Please try again." }
                finally { busy = false }
            }
        }
    }
    val navigate: (String, String, Int) -> Unit = { target, label, number ->
        run {
            val suffix = if (number == 1) "" else if (target == "/earnings") "?payouts_page=$number" else "?page=$number"
            val next = client.page(target + suffix)
            path = target
            heading = label
            page = number
            data = next
        }
    }
    val back: () -> Unit = {
        if (!busy) {
            if (authenticated && path != (if (admin) "" else "/dashboard")) {
                navigate(if (admin) "" else "/dashboard", if (admin) "Agent management" else "Dashboard", 1)
            } else if (authenticated) {
                run { try { client.logout() } finally { authenticated = false; onExit() } }
            } else onExit()
        }
    }
    BackHandler(onBack = back)
    if (!authenticated) {
        Text(if (admin) "Superadmin sign-in" else "Agent sign-in", style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(email, { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(password, { password = it }, label = { Text("Password") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
        Button(enabled = !busy && email.isNotBlank() && password.isNotEmpty(), onClick = {
            run {
                client.login(email.trim(), password)
                password = ""
                path = if (admin) "" else "/dashboard"
                heading = if (admin) "Agent management" else "Dashboard"
                data = client.page(path)
                page = 1
                authenticated = true
            }
        }) { Text("Sign in") }
        TextButton(onClick = back, enabled = !busy) { Text("Back to accounts") }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box {
                OutlinedButton(onClick = { menu = true }, enabled = !busy) { Text("Menu") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    val pages = if (admin) listOf("Agent management" to "", "Group Chat" to "/chat/group")
                        else listOf("Dashboard" to "/dashboard", "My Schools" to "/schools",
                            "Earnings & Payouts" to "/earnings", "Announcements" to "/messages",
                            "Chats" to "/chat/private", "Profile & Bank" to "/profile")
                    pages.forEach { (label, target) ->
                        DropdownMenuItem(text = { Text(label) }, onClick = {
                            menu = false
                            navigate(target, label, 1)
                        })
                    }
                }
            }
            TextButton(onClick = { navigate(path, heading, page) }, enabled = !busy) { Text("Refresh") }
            TextButton(onClick = { run { try { client.logout() } finally { authenticated = false; onExit() } } }, enabled = !busy) { Text("Sign out") }
        }
        Text(heading, style = MaterialTheme.typography.headlineSmall)
        when {
            path == "/dashboard" -> {
                Text(data.optString("name"), style = MaterialTheme.typography.titleMedium)
                Text("Schools: " + data.optInt("total_schools") + " · Approved: " + data.optInt("approved"))
                Text("Total earned: ₦" + data.optString("total_earned") + " · Unpaid: ₦" + data.optString("unpaid"))
                Text("Unread announcements: " + data.optInt("unread"))
                SelectionContainer { Text(data.optString("referral")) }
            }
            admin && path.isEmpty() -> {
                val agents = data.optJSONArray("agents")
                for (i in 0 until (agents?.length() ?: 0)) {
                    val agent = agents!!.getJSONObject(i)
                    Text(agent.optString("name") + " · " + agent.optString("email"))
                    if (agent.optBoolean("active")) TextButton(enabled = !busy, onClick = {
                        navigate("/chat/private/" + agent.getLong("id"), agent.optString("name"), 1)
                    }) { Text("Private Chat") }
                }
            }
            path == "/profile" -> {
                val fields = remember(data) { mutableStateMapOf<String, String>() }
                listOf("phone", "state", "bank_name", "bank_account_number", "bank_account_name").forEach { field ->
                    val value = fields[field] ?: if (data.isNull(field)) "" else data.optString(field)
                    OutlinedTextField(value, { fields[field] = it }, singleLine = true,
                        label = { Text(field.replace('_', ' ')) }, modifier = Modifier.fillMaxWidth())
                }
                Button(onClick = { run { client.page(path, fields.toMap()); data = client.page(path) } }, enabled = !busy && fields.isNotEmpty()) { Text("Save changes") }
            }
            else -> {
                val chat = path.startsWith("/chat/")
                if (chat && !admin) Row {
                    listOf("Private Chat" to "/chat/private", "Group Chat" to "/chat/group").forEach { (label, target) ->
                        FilterChip(selected = path == target, enabled = !busy, onClick = { navigate(target, "Chats", 1) }, label = { Text(label) })
                    }
                }
                val rows = data.optJSONArray("items")
                if (rows?.length() == 0) Text(if (chat) "No messages yet." else "No entries yet.")
                for (i in 0 until (rows?.length() ?: 0)) {
                    val item = rows!!.getJSONObject(i)
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Text(item.optString("title"), style = MaterialTheme.typography.titleSmall)
                            Text(item.optString("detail"))
                            if (!item.isNull("attachment")) AgentChatAttachment(client, path, item.getLong("id"), item.getString("attachment"))
                            if (chat) Text(item.optString("time"), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                if (chat) {
                    OutlinedTextField(draft, { draft = it }, label = { Text("Message") }, modifier = Modifier.fillMaxWidth())
                    key(path, attachmentGeneration) {
                        AgentChatMedia(enabled = !busy, onError = { error = it }, send = { name, read ->
                            run { client.sendFile(path, draft.trim(), name, read()); attachmentGeneration++; draft = ""; data = client.page(path) }
                        })
                    }
                    Button(enabled = !busy && draft.isNotBlank(), onClick = {
                        run { client.page(path, mapOf("body" to draft.trim())); draft = ""; data = client.page(path) }
                    }) { Text("Send") }
                } else Row {
                    if (page > 1) TextButton(onClick = { navigate(path, heading, page - 1) }, enabled = !busy) { Text("Previous") }
                    if (data.optBoolean("more")) TextButton(onClick = { navigate(path, heading, page + 1) }, enabled = !busy) { Text("Next") }
                }
            }
        }
    }
    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
}
