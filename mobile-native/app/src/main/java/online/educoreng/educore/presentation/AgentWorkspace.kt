package online.educoreng.educore.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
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
    var recovering by remember { mutableStateOf(false) }
    var recoveryEmail by remember { mutableStateOf("") }
    var recoverySent by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    var authenticated by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var path by remember { mutableStateOf(if (admin) "" else "/dashboard") }
    var heading by remember { mutableStateOf(if (admin) "Agent management" else "Dashboard") }
    var data by remember { mutableStateOf(JSONObject()) }
    var dashboardData by remember { mutableStateOf(JSONObject()) }
    val drafts = remember { mutableStateMapOf<String, String>() }
    val draft = drafts[path].orEmpty()
    val historyCache = remember { mutableStateMapOf<String, JSONObject>() }
    var pollAfter by remember { mutableLongStateOf(0L) }
    val pollCursors = remember { mutableStateMapOf<String, Long>() }
    var sendPending by remember { mutableStateOf<String?>(null) }
    var jumpRequest by remember { mutableIntStateOf(0) }
    var loadingPage by remember { mutableStateOf(false) }
    var pageFailed by remember { mutableStateOf(false) }
    var directoryData by remember { mutableStateOf(JSONObject()) }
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
                    historyCache.clear()
                    pollCursors.clear()
                    drafts.clear()
                    error = e.message.orEmpty()
                } catch (e: Exception) { error = e.localizedMessage ?: "Please try again." }
                finally { busy = false; loadingPage = false; sendPending = null }
            }
        }
    }
    val homePath = if (admin) "" else "/dashboard"
    val navigate: (String, String, Int) -> Unit = navigate@{ target, label, number ->
        if (busy) return@navigate
        keyboard?.hide()
        // Replace navigation state before issuing the network request. The keyed
        // destination below starts at its own top instead of rolling the old page.
        path = target
        heading = label
        page = number
        pageFailed = false
        error = ""
        feedback = ""
        if (target == "/chats") {
            data = if (admin) directoryData else dashboardData
            return@navigate
        }
        val cached = if (target.startsWith("/chat/")) historyCache[target] else null
        data = cached ?: JSONObject()
        loadingPage = cached == null
        run {
            val suffix = if (number == 1) "" else if (target == "/earnings") "?payouts_page=$number" else "?page=$number"
            try {
                val next = client.page(target + suffix)
                data = if (cached != null) mergeChatHistory(cached, next) else next
                if (target == "/dashboard") dashboardData = next
                if (admin && target.isEmpty()) directoryData = next
                if (target.startsWith("/chat/")) {
                    historyCache[target] = data
                    // On first open the newest page forms the initial poll cursor.
                    pollAfter = if (cached == null) latestChatId(next) else pollCursors[target] ?: latestChatId(cached)
                    pollCursors[target] = pollAfter
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { pageFailed = cached == null; throw e }
        }
    }
    val back: () -> Unit = back@{
        if (busy) return@back
        if (authenticated) {
            if (path.startsWith("/chat/")) navigate("/chats", "Chats", 1)
            else if (path != homePath) navigate(homePath, if (admin) "Agent management" else "Dashboard", 1)
            else run { try { client.logout() } finally { historyCache.clear(); pollCursors.clear(); drafts.clear(); authenticated = false; onExit() } }
        } else if (recovering) {
            recovering = false; recoverySent = false; error = ""; feedback = ""
        } else if (registering) {
            registering = false; error = ""; feedback = ""
        } else onExit()
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(path, authenticated, lifecycle) {
        if (!authenticated || !path.startsWith("/chat/")) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                kotlinx.coroutines.delay(3500)
                if (!busy && !pageFailed && !loadingPage) {
                    val before = pollAfter
                    try {
                        val newer = client.newerMessages(path, before)
                        val newest = latestChatId(newer)
                        if (!busy && before == pollAfter) {
                            data = mergeChatHistory(data, newer)
                            historyCache[path] = data
                            if (newest > before) { pollAfter = newest; pollCursors[path] = newest }
                        }
                    } catch (e: PortalSessionExpired) {
                        client.clear()
                        historyCache.clear()
                        drafts.clear()
                        authenticated = false
                        error = e.message.orEmpty()
                    } catch (_: java.io.IOException) { /* Keep conversation and retry on next poll. */ }
                }
            }
        }
    }
    val sendMessage: (String, String?, (suspend () -> ByteArray)?) -> Unit = { body, fileName, fileBytes ->
        if (!busy && !pageFailed && (body.isNotBlank() || fileName != null)) {
            val destination = path
            sendPending = if (fileName == null) body else if (body.isBlank()) fileName else "$body · $fileName"
            run {
                val response = if (fileName != null && fileBytes != null) client.sendFile(destination, body, fileName, fileBytes())
                    else client.page(destination, mapOf("body" to body))
                // The server has accepted the message. Clear the composer even if subsequent refresh fails.
                drafts[destination] = ""
                if (fileName != null) attachmentGeneration++
                val item = response.optJSONObject("item")
                if (item != null) {
                    data = appendChatMessage(data, item)
                    historyCache[destination] = data
                } else {
                    // Compatibility with an older server; never represent an unacknowledged message as sent.
                    try {
                        data = mergeChatHistory(data, client.page(destination))
                        historyCache[destination] = data
                    } catch (_: java.io.IOException) { feedback = "Message sent. Conversation will refresh shortly." }
                }
                jumpRequest++
            }
        }
    }
    BackHandler(onBack = back)
    if (!authenticated) {
        PortalAuthFrame(appearance, onAppearance, screenKey = if (recovering) "recovery" else if (registering) "register" else "agent-login") {
            TextButton(onClick = back, enabled = !busy) {
                Icon(Icons.Default.ArrowBack, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (registering || recovering) "Back to sign-in" else "Back to accounts")
            }
            if (recovering) {
                PortalSectionTitle(if (recoverySent) "Check your email" else "Reset your password",
                    if (recoverySent) null else "Enter the email address associated with your agent account.")
                if (!recoverySent) {
                    val reset: () -> Unit = {
                        keyboard?.hide()
                        run {
                            feedback = client.requestPasswordReset(recoveryEmail)
                            recoverySent = true
                        }
                    }
                    OutlinedTextField(recoveryEmail, { recoveryEmail = it }, label = { Text("Agent email address") },
                        modifier = Modifier.fillMaxWidth(), singleLine = true, enabled = !busy,
                        leadingIcon = { Icon(Icons.Default.Email, null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { if (!busy && recoveryEmail.isNotBlank()) reset() }))
                    PortalPrimaryButton(if (busy) "Requesting…" else "Send reset link", reset, !busy && recoveryEmail.isNotBlank())
                } else {
                    PortalNotice(feedback)
                    Text("Follow the link in your email to choose a new password, then return here to sign in.",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    PortalPrimaryButton("Return to sign-in", back, !busy)
                }
            } else if (registering) {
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
                        if (!admin) dashboardData = data else directoryData = data
                        page = 1
                        authenticated = true
                    }
                }, !busy && email.isNotBlank() && password.isNotEmpty())
                if (!admin) {
                    TextButton(enabled = !busy, onClick = { registering = true; error = ""; feedback = "" }) {
                        Text("New to EduCoreNG? Register as an agent")
                    }
                    TextButton(enabled = !busy, onClick = {
                        recoveryEmail = email; recovering = true; recoverySent = false; feedback = ""; error = ""
                    }) { Text("Forgot password?") }
                }
            }
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            PortalNotice(error, error = true)
            if (!recoverySent) PortalNotice(feedback)
        }
    } else {
        val chat = path.startsWith("/chat/")
        val tabs = if (admin) listOf(
            AgentNavItem("Agents", "", Icons.Default.People),
            AgentNavItem("Chats", "/chats", Icons.Default.Chat),
        ) else listOf(
            AgentNavItem("Home", "/dashboard", Icons.Default.Home),
            AgentNavItem("Schools", "/schools", Icons.Default.School),
            AgentNavItem("Chats", "/chats", Icons.Default.Chat),
            AgentNavItem("Earnings", "/earnings", Icons.Default.AccountBalanceWallet),
        )
        val open: (String, String) -> Unit = { target, title -> navigate(target, title, 1) }
        val selected = if (chat) "/chats" else path
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing).imePadding()) {
            if (chat) {
                AgentConversationHeader(
                    title = heading, group = path == "/chat/group", onBack = back,
                    busy = busy, onRefresh = { navigate(path, heading, 1) }
                )
            } else {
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
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (error.isNotBlank() || feedback.isNotBlank()) Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                PortalNotice(error, error = true)
                PortalNotice(feedback)
            }
            if (loadingPage) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(28.dp))
                }
            } else if (pageFailed) {
                Column(Modifier.weight(1f).fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Could not load this screen", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = { navigate(path, heading, page) }, enabled = !busy) { Text("Try again") }
                    TextButton(onClick = back, enabled = !busy) { Text("Go back") }
                }
            } else if (chat) {
                key(path) {
                    Column(Modifier.weight(1f).fillMaxWidth()) {
                        AgentConversation(data, path, client, busy,
                            modifier = Modifier.weight(1f), pending = sendPending, jumpRequest = jumpRequest,
                            earlier = {
                                run {
                                    val cursor = java.net.URLEncoder.encode(data.getString("older"), "UTF-8")
                                    val previous = client.page(path + "?cursor=" + cursor)
                                    data = mergeChatHistory(data, previous, olderPage = true)
                                    historyCache[path] = data
                                }
                            })
                        key(attachmentGeneration) {
                            AgentChatMedia(enabled = !busy, draft = draft,
                                onDraftChange = { drafts[path] = it }, onError = { error = it },
                                sendText = { sendMessage(draft.trim(), null, null) },
                                send = { name, read -> sendMessage(draft.trim(), name, read) })
                        }
                    }
                }
            } else {
                val pageScroll = key(path, page) { rememberScrollState() }
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(pageScroll).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    when {
                        path == "/chats" -> AgentChatInbox(admin, directoryData, historyCache, open)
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

            }
            if (!chat) {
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
                    directoryData = data
                }
            }) { Text(action) } },
            dismissButton = { TextButton(onClick = { confirmAgent = null }) { Text("Cancel") } })
    }
}


private data class AgentNavItem(val label: String, val path: String, val icon: ImageVector)

