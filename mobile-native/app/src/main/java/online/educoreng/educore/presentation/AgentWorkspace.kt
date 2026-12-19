package online.educoreng.educore.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.json.JSONObject

@Composable
internal fun AgentWorkspace(admin: Boolean, onExit: () -> Unit, appearance: String,
                            onAppearance: (String) -> Unit) {
    val client = remember(admin) { AgentPortalClient(admin) }
    DisposableEffect(client) { onDispose { client.clear() } }
    val scope = rememberCoroutineScope()
    var registering by remember { mutableStateOf(false) }
    var authenticated by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var path by remember { mutableStateOf(if (admin) "" else "/dashboard") }
    var heading by remember { mutableStateOf(if (admin) "Agent management" else "Dashboard") }
    var data by remember { mutableStateOf(JSONObject()) }
    var dashboardData by remember { mutableStateOf(JSONObject()) }
    var draft by remember(path) { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var page by remember { mutableIntStateOf(1) }
    var attachmentGeneration by remember { mutableIntStateOf(0) }
    var confirmAgent by remember { mutableStateOf<JSONObject?>(null) }
    var menu by remember { mutableStateOf(false) }
    val run: (suspend () -> Unit) -> Unit = { action ->
        if (!busy) {
            busy = true
            error = ""
            feedback = ""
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
            if (target == "/dashboard") dashboardData = next
        }
    }
    val back: () -> Unit = {
        if (!busy) {
            if (authenticated && path != (if (admin) "" else "/dashboard")) {
                navigate(if (admin) "" else "/dashboard", if (admin) "Agent management" else "Dashboard", 1)
            } else if (authenticated) {
                run { try { client.logout() } finally { authenticated = false; onExit() } }
            } else if (registering) registering = false else onExit()
        }
    }
    LaunchedEffect(path, authenticated) {
        while (authenticated && path.startsWith("/chat/")) {
            kotlinx.coroutines.delay(15000)
            if (!busy && page == 1 && data.optJSONArray("items")?.length()?.let { it <= 40 } == true) {
                val before = data
                try {
                    val latest = client.page(path)
                    if (!busy && before === data) data = latest
                } catch (e: PortalSessionExpired) {
                    client.clear()
                    authenticated = false
                    error = e.message.orEmpty()
                } catch (_: java.io.IOException) { /* Manual refresh shows connection errors. */ }
            }
        }
    }
    BackHandler(onBack = back)
    if (!authenticated) {
        PortalAuthFrame(appearance, onAppearance) {
            TextButton(onClick = back, enabled = !busy) {
                Icon(Icons.Default.ArrowBack, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (registering) "Back to sign-in" else "Back to accounts")
            }
            if (registering) {
                PortalSectionTitle("Become an agent", "Join the EduCoreNG school partnership programme.")
                AgentFields("Your details", listOf("name", "email", "phone", "state", "password", "password_confirmation"),
                    "Submit application", !busy) {
                    run { feedback = client.register(it); registering = false }
                }
            } else {
                PortalSectionTitle(if (admin) "Super Admin sign-in" else "Agent sign-in",
                    if (admin) "Manage your EduCoreNG agent network." else "Manage referrals, commission and conversations.")
                OutlinedTextField(email, { email = it }, label = { Text("Email address") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(), enabled = !busy,
                    leadingIcon = { Icon(Icons.Default.Email, null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
                OutlinedTextField(password, { password = it }, label = { Text("Password") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(), enabled = !busy,
                    leadingIcon = { Icon(Icons.Default.Lock, null) },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = { IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            if (passwordVisible) "Hide password" else "Show password")
                    } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                PortalPrimaryButton(if (busy) "Signing in…" else "Sign in", {
                    run {
                        client.login(email.trim(), password)
                        password = ""
                        path = if (admin) "" else "/dashboard"
                        heading = if (admin) "Agent management" else "Dashboard"
                        data = client.page(path)
                        if (!admin) dashboardData = data
                        page = 1
                        authenticated = true
                    }
                }, !busy && email.isNotBlank() && password.isNotEmpty())
                if (!admin) {
                    TextButton(enabled = !busy, onClick = { registering = true; error = ""; feedback = "" }) {
                        Text("New to EduCoreNG? Register as an agent")
                    }
                    AgentPasswordHelp()
                }
            }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            PortalNotice(error, error = true)
            PortalNotice(feedback)
        }
    } else {
        val chat = path.startsWith("/chat/")
        val tabs = if (admin) listOf(
            AgentNavItem("Agents", "", Icons.Default.People),
            AgentNavItem("Group chat", "/chat/group", Icons.Default.Chat),
        ) else listOf(
            AgentNavItem("Home", "/dashboard", Icons.Default.Home),
            AgentNavItem("Schools", "/schools", Icons.Default.School),
            AgentNavItem("Chats", "/chat/private", Icons.Default.Chat),
            AgentNavItem("Earnings", "/earnings", Icons.Default.AccountBalanceWallet),
        )
        val open: (String, String) -> Unit = { target, title -> navigate(target, title, 1) }
        val selected = if (chat && !admin) "/chat/private" else path
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing).imePadding()) {
            Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        EduCoreBrand()
                        Spacer(Modifier.weight(1f))
                        if (!admin) IconButton(enabled = !busy, onClick = { open("/messages", "Announcements") }) {
                            Icon(Icons.Default.Notifications, "Announcements")
                        }
                        Box {
                            IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "More options") }
                            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                if (!admin) {
                                    DropdownMenuItem(text = { Text("Announcements") }, onClick = { menu = false; open("/messages", "Announcements") })
                                    DropdownMenuItem(text = { Text("Profile & bank") }, onClick = { menu = false; open("/profile", "Profile & bank") })
                                }
                                DropdownMenuItem(text = { Text("Refresh") }, enabled = !busy,
                                    onClick = { menu = false; navigate(path, heading, page) })
                                if (admin) DropdownMenuItem(text = { Text("Agent management") }, onClick = { menu = false; open("", "Agent management") })
                                DropdownMenuItem(text = { Text("Sign out") }, enabled = !busy, onClick = {
                                    menu = false
                                    run { try { client.logout() } finally { authenticated = false; onExit() } }
                                })
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        if (path != (if (admin) "" else "/dashboard")) {
                            IconButton(onClick = back, enabled = !busy) { Icon(Icons.Default.ArrowBack, "Back to dashboard") }
                        }
                        Text(if (chat && !admin) "Chats" else heading,
                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        AppearanceMenu(appearance, onAppearance)
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (error.isNotBlank() || feedback.isNotBlank()) Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                PortalNotice(error, error = true)
                PortalNotice(feedback)
            }
            if (chat) {
                Column(Modifier.weight(1f).fillMaxWidth()) {
                    if (!admin) Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Private chat" to "/chat/private", "Group chat" to "/chat/group").forEach { (label, target) ->
                            FilterChip(selected = path == target, enabled = !busy, onClick = { open(target, "Chats") },
                                modifier = Modifier.weight(1f), label = { Text(label) })
                        }
                    }
                    AgentConversation(
                        data = data, path = path, client = client, busy = busy,
                        modifier = Modifier.weight(1f),
                        earlier = {
                            run {
                                val cursor = java.net.URLEncoder.encode(data.getString("older"), "UTF-8")
                                val older = client.page(path + "?cursor=" + cursor)
                                val merged = older.getJSONArray("items")
                                val current = data.getJSONArray("items")
                                for (index in 0 until current.length()) merged.put(current.get(index))
                                data = older
                            }
                        },
                    )
                    Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(draft, { draft = it }, placeholder = { Text("Write a message") },
                                    modifier = Modifier.weight(1f), enabled = !busy, maxLines = 4,
                                    shape = RoundedCornerShape(20.dp))
                                FilledIconButton(enabled = !busy && draft.isNotBlank(), onClick = {
                                    run { client.page(path, mapOf("body" to draft.trim())); draft = ""; data = client.page(path) }
                                }) { Icon(Icons.Default.Send, "Send message") }
                            }
                            key(path, attachmentGeneration) {
                                AgentChatMedia(enabled = !busy, onError = { error = it }, send = { name, read ->
                                    run { client.sendFile(path, draft.trim(), name, read()); attachmentGeneration++; draft = ""; data = client.page(path) }
                                })
                            }
                        }
                    }
                }
            } else {
                val pageScroll = key(path) { rememberScrollState() }
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(pageScroll).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    when {
                        path == "/dashboard" -> {
                            AgentDashboard(data, open)
                            PortalCard(Modifier.fillMaxWidth()) {
                                Text("Chat notifications", style = MaterialTheme.typography.titleMedium)
                                Text("Receive alerts when a new message arrives.", style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                AgentNotifications(enabled = !busy, onError = { error = it }) { token ->
                                    run { client.notifications(token); feedback = "Chat notifications enabled." }
                                }
                            }
                        }
                        admin && path.isEmpty() -> {
                            AgentDirectory(data, busy, onToggle = { confirmAgent = it },
                                onChat = { open("/chat/private/" + it.getLong("id"), it.optString("name")) })
                            PortalCard(Modifier.fillMaxWidth()) {
                                Text("Chat notifications", style = MaterialTheme.typography.titleMedium)
                                AgentNotifications(enabled = !busy, onError = { error = it }) { token ->
                                    run { client.notifications(token); feedback = "Chat notifications enabled." }
                                }
                            }
                        }
                        path == "/profile" -> {
                            val fields = remember(data) { mutableStateMapOf<String, String>() }
                            PortalSectionTitle("Profile & bank", "Keep your contact and payout details current.")
                            PortalCard(Modifier.fillMaxWidth()) {
                                Text("Contact details", style = MaterialTheme.typography.titleMedium)
                                listOf("phone", "state").forEach { field ->
                                    AgentProfileField(field, data, fields, !busy)
                                }
                            }
                            PortalCard(Modifier.fillMaxWidth()) {
                                Text("Bank details", style = MaterialTheme.typography.titleMedium)
                                listOf("bank_name", "bank_account_number", "bank_account_name").forEach { field ->
                                    AgentProfileField(field, data, fields, !busy)
                                }
                                PortalPrimaryButton("Save changes", {
                                    run { client.page(path, fields.toMap()); data = client.page(path); feedback = "Profile updated." }
                                }, !busy && fields.isNotEmpty())
                            }
                            PortalCard(Modifier.fillMaxWidth()) {
                                AgentFields("Change password", listOf("current_password", "password", "password_confirmation"),
                                    "Change password", !busy) { values -> run { client.updatePassword(values); feedback = "Password changed." } }
                            }
                        }
                        else -> {
                            AgentRecords(data, path, dashboardData)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                if (page > 1) TextButton(onClick = { navigate(path, heading, page - 1) }, enabled = !busy) { Text("Previous") }
                                if (data.optBoolean("more")) TextButton(onClick = { navigate(path, heading, page + 1) }, enabled = !busy) { Text("Next") }
                            }
                        }
                    }
                }
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface, windowInsets = WindowInsets(0, 0, 0, 0)) {
                    tabs.forEach { tab ->
                        NavigationBarItem(selected = selected == tab.path, enabled = !busy,
                            onClick = { open(tab.path, if (tab.path == "/dashboard") "Dashboard" else tab.label) },
                            icon = { Icon(tab.icon, null) }, label = { Text(tab.label) })
                    }
                    if (!admin) NavigationBarItem(selected = path == "/profile",
                        enabled = !busy, onClick = { open("/profile", "Profile & bank") },
                        icon = { Icon(Icons.Default.Person, null) }, label = { Text("Profile") })
                }
            }
        }
    }
    confirmAgent?.let { agent ->
        val activate = !agent.optBoolean("active")
        val action = if (activate) "Activate" else "Deactivate"
        AlertDialog(onDismissRequest = { confirmAgent = null },
            title = { Text(action + " " + agent.optString("name") + "?") },
            confirmButton = { TextButton(onClick = {
                confirmAgent = null
                run {
                    client.page("/" + agent.getLong("id"), mapOf("_method" to "PATCH", "is_active" to if (activate) "1" else "0"))
                    data = client.page("")
                }
            }) { Text(action) } },
            dismissButton = { TextButton(onClick = { confirmAgent = null }) { Text("Cancel") } })
    }
}


private data class AgentNavItem(val label: String, val path: String, val icon: ImageVector)
