package online.educoreng.educore.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import online.educoreng.educore.core.designsystem.layout.eduCoreScreenPadding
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.app.NotificationManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import android.os.SystemClock
import org.json.JSONObject
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.messaging.FirebaseMessaging
import online.educoreng.educore.notification.NotificationDeepLinkStore
import online.educoreng.educore.notification.ChatRefreshSignal
import online.educoreng.educore.notification.NativePushBinding
import online.educoreng.educore.notification.ChatAlertDedup
import java.security.MessageDigest
import java.util.Locale

@Composable
internal fun AgentWorkspace(admin: Boolean, onExit: () -> Unit, appearance: String,
                            onAppearance: (String) -> Unit) {
    val homePath = if (admin) "/overview" else "/dashboard"
    val homeTitle = if (admin) "Overview" else "Dashboard"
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
    var path by remember { mutableStateOf(homePath) }
    var heading by remember { mutableStateOf(homeTitle) }
    var data by remember { mutableStateOf(JSONObject()) }
    var dashboardData by remember { mutableStateOf(JSONObject()) }
    val drafts = remember { mutableStateMapOf<String, String>() }
    val draft = drafts[path].orEmpty()
    val pendingMessages = remember { mutableStateMapOf<String, PendingChatMessage>() }
    val attachmentReaders = remember { mutableMapOf<String, suspend () -> ByteArray>() }
    var outbox by remember { mutableStateOf<OfflineChatOutbox?>(null) }
    val retryAt = remember { mutableStateMapOf<String, Long>() }
    val retryAttempts = remember { mutableMapOf<String, Int>() }
    val inFlight = remember { mutableSetOf<String>() }
    val historyCache = remember { mutableStateMapOf<String, JSONObject>() }
    var pollAfter by remember { mutableLongStateOf(0L) }
    val pollCursors = remember { mutableStateMapOf<String, Long>() }
    var jumpRequest by remember { mutableIntStateOf(0) }
    var loadingPage by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }
    var navigationJob by remember { mutableStateOf<Job?>(null) }
    var navigationSequence by remember { mutableIntStateOf(0) }
    val pageCache = remember { mutableMapOf<String, CachedAgentPage>() }
    var notificationEnabled by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val pushPreferences = remember(context) { context.getSharedPreferences("educoreng_agent_push", android.content.Context.MODE_PRIVATE) }
    // Keep only a hashed role/account key, never the email, password or token in preferences.
    fun preferenceKey(login: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest((admin.toString() + ":" + login.trim().lowercase(Locale.ROOT)).toByteArray())
        return digest.joinToString("") { "%02x".format(it.toInt() and 255) }
    }
    val notificationTarget by NotificationDeepLinkStore.pending.collectAsStateWithLifecycle()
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

    fun networkAvailable(): Boolean {
        val manager = context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        return manager.getNetworkCapabilities(manager.activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    }

    suspend fun registerChatNotifications(token: String) {
        val account = client.accountKey ?: throw java.io.IOException("Update the server and sign in again to enable notifications.")
        val binding = withContext(Dispatchers.IO) { NativePushBinding.activate(context, account) }
        if (client.accountKey != account) return
        client.notifications(token, binding.key)
    }

    fun clearNativeAlerts() {
        NativePushBinding.clear(context)
        ChatAlertDedup.clear(context)
        val manager = context.getSystemService(android.content.Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.activeNotifications.filter { it.tag?.startsWith("chat-") == true }.forEach { manager.cancel(it.tag, it.id) }
    }

    suspend fun disableChatNotifications() {
        val key = NativePushBinding.current(context)?.takeIf { it.account == client.accountKey }?.key
        clearNativeAlerts()
        pushPreferences.edit().remove(preferenceKey(email)).apply()
        notificationEnabled = false
        client.disableNotifications(key)
    }

    suspend fun logoutPortal() {
        val key = NativePushBinding.current(context)?.takeIf { it.account == client.accountKey }?.key
        clearNativeAlerts()
        client.logout(key)
    }

    fun updateConversationData(conversation: String, mutate: (JSONObject) -> Unit) {
        val current = historyCache[conversation] ?: if (path == conversation) data else JSONObject()
        val updated = JSONObject(current.toString())
        mutate(updated)
        historyCache[conversation] = updated
        if (path == conversation) data = updated
    }

    fun applyUnreadReply(conversation: String, idsRead: Int, reply: JSONObject) {
        val total = reply.optInt("chat_unread", -1)
        if (total < 0) return
        val group = reply.optInt("chat_group_unread", 0)
        val private = reply.optInt("chat_private_unread", 0)
        val nextDashboard = JSONObject(dashboardData.toString())
        nextDashboard.put("chat_unread", total)
        nextDashboard.put("chat_group_unread", group)
        nextDashboard.put("chat_private_unread", private)
        dashboardData = nextDashboard
        pageCache["/dashboard#1"]?.let { pageCache["/dashboard#1"] = CachedAgentPage(nextDashboard, SystemClock.elapsedRealtime()) }
        val nextDirectory = JSONObject(directoryData.toString())
        val chatObject = nextDirectory.optJSONObject("chat") ?: JSONObject()
        chatObject.put("unread", total)
        chatObject.put("group_unread", group)
        chatObject.put("private_unread", private)
        nextDirectory.put("chat", chatObject)
        if (admin && idsRead > 0 && conversation.startsWith("/chat/private/")) {
            val agentId = conversation.removePrefix("/chat/private/").toLongOrNull()
            val agents = nextDirectory.optJSONArray("agents")
            if (agentId != null && agents != null) {
                for (i in 0 until agents.length()) {
                    val row = agents.optJSONObject(i) ?: continue
                    if (row.optLong("id", -1) == agentId) {
                        row.put("unread", (row.optInt("unread", 0) - idsRead).coerceAtLeast(0))
                    }
                }
            }
        }
        directoryData = nextDirectory
        pageCache["#1"]?.let { pageCache["#1"] = CachedAgentPage(nextDirectory, SystemClock.elapsedRealtime()) }
        updateConversationData(conversation) { rows ->
            val unread = rows.optJSONObject("unread") ?: JSONObject()
            unread.put("total", total)
            unread.put("group", group)
            unread.put("private", private)
            rows.put("unread", unread)
        }
    }

    val syncReceipts: suspend (String, JSONObject) -> Unit = sync@{ conversation, snapshot ->
        if (!authenticated) return@sync
        val deliveredIds = pendingReceiptIds(snapshot, "delivered")
        val readIds = pendingReceiptIds(snapshot, "read")
        if (deliveredIds.isEmpty() && readIds.isEmpty()) return@sync
        try {
            // The API bounds a single acknowledgement to 100 ids. A long
            // unread backlog (after loading earlier pages) must be chunked so
            // receipts are not rejected wholesale.
            for (chunk in deliveredIds.chunked(100)) {
                val reply = client.acknowledge(conversation, chunk, "delivered")
                updateConversationData(conversation) { applyLocalReceiptState(it, chunk, "delivered") }
                applyUnreadReply(conversation, 0, reply)
            }
            for (chunk in readIds.chunked(100)) {
                // A response may finish after the user leaves or locks the app.
                if (path != conversation || !lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) break
                val reply = client.acknowledge(conversation, chunk, "read")
                updateConversationData(conversation) { applyLocalReceiptState(it, chunk, "read") }
                applyUnreadReply(conversation, chunk.size, reply)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: PortalSessionExpired) {
            throw e
        } catch (_: java.io.IOException) {
            // Keep receipt state and retry on the next poll or lifecycle resume.
        }
    }

    val deliverPending: suspend (PendingChatMessage) -> Unit = deliver@{ entry ->
        if (!authenticated || !inFlight.add(entry.clientId)) return@deliver
        val account = client.accountKey
        val queue = outbox
        var saved = false
        pendingMessages[entry.clientId] = entry.copy(state = "sending", error = "")
        try {
            if (queue == null || account == null) throw java.io.IOException("Secure offline queue unavailable. Update the server and sign in again.")
            // Save before making a network request. Retrying an uncertain HTTP
            // response uses exactly the same server idempotency key.
            withContext(Dispatchers.IO) { queue.save(entry) }
            saved = true
            if (!authenticated || client.accountKey != account) return@deliver
            if (!networkAvailable()) throw java.io.IOException("No network connection.")
            val response = if (entry.attachmentName != null) {
                val bytes = entry.bytes ?: attachmentReaders[entry.clientId]?.invoke()
                    ?: throw java.io.IOException("Attachment unavailable. Choose it again.")
                client.sendFile(entry.conversation, entry.body, entry.attachmentName, bytes, entry.clientId)
            } else {
                client.page(entry.conversation, mapOf("body" to entry.body, "client_message_id" to entry.clientId))
            }
            // A successful response is authoritative; remove the encrypted queue item
            // even if the portal has since navigated away. If removal fails, the
            // next same-ID retry is harmless.
            withContext(Dispatchers.IO) { runCatching { queue.remove(entry.clientId) } }
            if (!authenticated || client.accountKey != account) return@deliver
            pendingMessages.remove(entry.clientId)
            attachmentReaders.remove(entry.clientId)
            retryAt.remove(entry.clientId)
            retryAttempts.remove(entry.clientId)
            val item = response.optJSONObject("item")
            if (item != null) {
                val existing = historyCache[entry.conversation] ?: if (path == entry.conversation) data else JSONObject()
                val merged = appendChatMessage(existing, item)
                historyCache[entry.conversation] = merged
                // Do not move the incremental cursor to our own sent ID:
                // a recipient's concurrent message can have an earlier ID.
                if (path == entry.conversation) {
                    data = merged
                    jumpRequest++
                }
            } else {
                // The stable client ID was accepted; the next poll can refill history.
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: PortalSessionExpired) {
            if (client.accountKey == account) {
                client.clear()
                authenticated = false
                data = JSONObject()
                historyCache.clear()
                pageCache.clear()
                pollCursors.clear()
                notificationEnabled = false
                drafts.clear()
                pendingMessages.clear()
                attachmentReaders.clear()
                retryAt.clear()
                retryAttempts.clear()
                error = e.message.orEmpty()
            }
        } catch (e: Exception) {
            if (authenticated && client.accountKey == account && pendingMessages.containsKey(entry.clientId)) {
                val transient = saved && retryableChatSend(e)
                if (transient) {
                    val count = (retryAttempts[entry.clientId] ?: 0) + 1
                    retryAttempts[entry.clientId] = count
                    retryAt[entry.clientId] = SystemClock.elapsedRealtime() + offlineRetryDelay(count)
                } else {
                    retryAt.remove(entry.clientId)
                    if (saved) withContext(Dispatchers.IO) { runCatching { queue?.save(entry, autoRetry = false) } }
                }
                pendingMessages[entry.clientId] = entry.copy(state = "failed",
                    error = if (transient) "Queued. Will retry when connected." else e.localizedMessage ?: "Not sent. Tap retry.")
            }
        } finally {
            inFlight.remove(entry.clientId)
        }
    }

    // No permanent foreground service: retry while this authenticated portal
    // is resident, respecting Android lifecycle restrictions; durable entries
    // are restored after the same account signs in again.
    LaunchedEffect(authenticated, outbox) {
        if (!authenticated || outbox == null) return@LaunchedEffect
        while (authenticated) {
            if (retryAt.isEmpty()) {
                snapshotFlow { retryAt.isNotEmpty() }.first { it }
                continue
            }
            if (!busy && networkAvailable()) {
                val ready = pendingMessages.values.firstOrNull { entry ->
                    entry.clientId !in inFlight && (retryAt[entry.clientId] ?: Long.MAX_VALUE) <= SystemClock.elapsedRealtime()
                }
                if (ready != null) {
                    deliverPending(ready)
                    continue
                }
            }
            kotlinx.coroutines.delay(1500L)
        }
    }

    val run: (suspend () -> Unit) -> Unit = { action ->
        if (!busy) {
            navigationJob?.cancel()
            navigationSequence++
            refreshing = false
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
                    pageCache.clear()
                    notificationEnabled = false
                    pollCursors.clear()
                    drafts.clear()
                    pendingMessages.clear()
                    attachmentReaders.clear()
                    error = e.message.orEmpty()
                } catch (e: Exception) { error = e.localizedMessage ?: "Please try again." }
                finally { busy = false; loadingPage = false }
            }
        }
    }
    // Navigation reads are independent of mutations. Cancelling a navigation
    // and checking its generation prevents a slow response replacing a newer screen.
    val navigate: (String, String, Int) -> Unit = navigate@{ target, label, number ->
        if (busy) return@navigate
        keyboard?.hide()
        navigationJob?.cancel()
        val generation = ++navigationSequence
        val explicitRefresh = target == path && number == page
        val chatTarget = target.startsWith("/chat/")
        path = target
        heading = label
        page = number
        pageFailed = false
        error = ""
        feedback = ""
        loadingPage = false
        refreshing = false
        if (target == "/settings" || (!admin && target == "/chats")) {
            data = if (admin) directoryData else dashboardData
            return@navigate
        }
        val requestPath = if (admin && (target == "/overview" || target == "/chats")) "" else target
        val requestPage = if (target == "/overview") 1 else number
        val cacheKey = "$requestPath#$requestPage"
        val entry = pageCache[cacheKey]
        val cached = if (chatTarget) historyCache[target] else entry?.data
        data = cached ?: JSONObject()
        if (chatTarget && cached != null) {
            pollAfter = pollCursors[target] ?: latestChatId(cached)
        }
        // Most tab switches can display previously fetched data immediately.
        if (!chatTarget && !explicitRefresh && entry != null &&
            SystemClock.elapsedRealtime() - entry.fetchedAt < 30_000L) {
            if (admin && requestPath.isEmpty()) directoryData = entry.data
            return@navigate
        }
        loadingPage = cached == null
        refreshing = true
        navigationJob = scope.launch {
            val suffix = if (requestPage == 1) "" else if (requestPath == "/earnings") "?payouts_page=$requestPage" else "?page=$requestPage"
            try {
                val next = client.page(requestPath + suffix)
                if (generation != navigationSequence) return@launch
                if (chatTarget) {
                    data = if (cached != null) mergeChatHistory(cached, next) else next
                    historyCache[target] = data
                    pollAfter = if (cached == null) latestChatId(next) else pollCursors[target] ?: latestChatId(cached)
                    pollCursors[target] = pollAfter
                    syncReceipts(target, data)
                } else {
                    data = next
                    if (pageCache.size >= 12 && cacheKey !in pageCache) {
                        pageCache.minByOrNull { it.value.fetchedAt }?.key?.let { pageCache.remove(it) }
                    }
                    pageCache[cacheKey] = CachedAgentPage(next, SystemClock.elapsedRealtime())
                    if (target == "/dashboard") dashboardData = next
                    if (target == "/messages") pageCache.remove("/dashboard#1")
                    if (admin && requestPath.isEmpty()) directoryData = next
                }
            } catch (e: CancellationException) { throw e }
            catch (e: PortalSessionExpired) {
                if (generation == navigationSequence) {
                    client.clear(); authenticated = false; data = JSONObject()
                    historyCache.clear(); pageCache.clear(); pollCursors.clear(); drafts.clear()
                    pendingMessages.clear(); attachmentReaders.clear()
                    notificationEnabled = false; error = e.message.orEmpty()
                }
            } catch (e: Exception) {
                if (generation == navigationSequence) {
                    pageFailed = cached == null
                    error = e.localizedMessage ?: "Could not load this screen. Try again."
                }
            } finally {
                if (generation == navigationSequence) {
                    loadingPage = false
                    refreshing = false
                }
            }
        }
    }
    LaunchedEffect(authenticated, busy, notificationTarget) {
        if (!authenticated || busy) return@LaunchedEffect
        val target = notificationTarget ?: return@LaunchedEffect
        val destination = if (admin) when (target.type) {
            "admin_agent_group" -> "/chat/group" to "Group chat"
            "admin_agent_private" -> target.id?.toLongOrNull()?.let { "/chat/private/$it" to "Private chat" }
            else -> null
        } else when (target.type) {
            "agent_private" -> "/chat/private" to "Private chat"
            "agent_group" -> "/chat/group" to "Group chat"
            "agent_announcements" -> "/messages" to "Announcements"
            "agent_earnings" -> "/earnings" to "Earnings"
            else -> null
        }
        if (destination != null) {
            NotificationDeepLinkStore.consume()
            navigate(destination.first, destination.second, 1)
        }
    }
    val back: () -> Unit = back@{
        if (busy) return@back
        if (authenticated) {
            if (path.startsWith("/chat/")) navigate("/chats", "Chats", 1)
            else if (path != homePath) navigate(homePath, homeTitle, 1)
            else run { try { logoutPortal() } finally { historyCache.clear(); pageCache.clear(); pollCursors.clear(); drafts.clear(); pendingMessages.clear(); attachmentReaders.clear(); notificationEnabled = false; authenticated = false; onExit() } }
        } else if (recovering) {
            recovering = false; recoverySent = false; error = ""; feedback = ""
        } else if (registering) {
            registering = false; error = ""; feedback = ""
        } else onExit()
    }
    LaunchedEffect(path, authenticated, lifecycle) {
        if (!authenticated) return@LaunchedEffect
        val conversation = path
        val chatOpen = conversation.startsWith("/chat/")
        val inboxOpen = conversation == "/chats" || conversation == homePath || (admin && conversation.isEmpty())
        if (!chatOpen && !inboxOpen) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            // Immediate catch-up on resume and when the conversation changes.
            // FCM wakes this loop without opening screens or making it a
            // background polling service. Polling is a fallback for missing
            // push hints and for receipt status changes.
            while (true) {
                val observedRevision = ChatRefreshSignal.revision.value
                if (busy || pageFailed || loadingPage || refreshing) {
                    kotlinx.coroutines.delay(500)
                    continue
                }
                var more = false
                try {
                    if (chatOpen) {
                        val before = pollAfter
                        val newer = client.newerMessages(conversation, before)
                        val newest = latestChatId(newer)
                        if (!busy && !refreshing && path == conversation && before == pollAfter) {
                            if (newest > before || newer.has("statuses") || newer.has("unread")) {
                                data = mergeChatHistory(data, newer)
                                historyCache[conversation] = data
                            }
                            if (newest > before) {
                                pollAfter = newest
                                pollCursors[conversation] = newest
                                more = newer.optBoolean("has_more", false)
                            }
                            syncReceipts(conversation, historyCache[conversation] ?: data)
                        }
                    } else {
                        // Keep the active inbox and home unread badges fresh
                        // without changing navigation or showing a loading screen.
                        val requestPage = if (conversation == "/overview") 1 else page
                        val endpoint = if (admin) "" else homePath
                        val suffix = if (admin && requestPage > 1) "?page=$requestPage" else ""
                        val generation = navigationSequence
                        val latest = client.page(endpoint + suffix)
                        if (generation == navigationSequence && !busy && !refreshing && path == conversation) {
                            if (admin) {
                                directoryData = latest
                            } else {
                                dashboardData = latest
                            }
                            data = latest
                            pageCache["$endpoint#$requestPage"] = CachedAgentPage(latest, SystemClock.elapsedRealtime())
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: PortalSessionExpired) {
                    client.clear()
                    historyCache.clear()
                    pageCache.clear()
                    pollCursors.clear()
                    notificationEnabled = false
                    drafts.clear()
                    pendingMessages.clear()
                    attachmentReaders.clear()
                    authenticated = false
                    error = e.message.orEmpty()
                    return@repeatOnLifecycle
                } catch (_: java.io.IOException) { /* Retry on push, resume or fallback timer. */ }
                if (more) continue
                withTimeoutOrNull(if (chatOpen) 3500L else 15000L) {
                    ChatRefreshSignal.revision.first { it != observedRevision }
                }
            }
        }
    }
    val sendMessage: (String, String?, (suspend () -> ByteArray)?) -> Unit = { body, fileName, fileBytes ->
        if (!busy && !pageFailed && (body.isNotBlank() || fileName != null)) {
            val destination = path
            val clientId = java.util.UUID.randomUUID().toString()
            if (fileName != null && fileBytes != null) {
                attachmentReaders[clientId] = fileBytes
                scope.launch {
                    val bytes = try { fileBytes() }
                    catch (e: CancellationException) { throw e }
                    catch (e: Exception) {
                        attachmentReaders.remove(clientId)
                        error = e.localizedMessage ?: "Could not read the selected file. Try again."
                        return@launch
                    }
                    drafts[destination] = ""
                    attachmentGeneration++
                    val entry = PendingChatMessage(clientId, destination, body, fileName, bytes, "sending")
                    pendingMessages[clientId] = entry
                    deliverPending(entry)
                }
            } else {
                drafts[destination] = ""
                val entry = PendingChatMessage(clientId, destination, body, null, null, "sending")
                pendingMessages[clientId] = entry
                scope.launch { deliverPending(entry) }
            }
        }
    }
    val retryPending: (PendingChatMessage) -> Unit = { entry ->
        if (entry.state != "sending" && entry.clientId !in inFlight) scope.launch { deliverPending(entry) }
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
                        val signedInAccount = client.accountKey
                        val existingBinding = NativePushBinding.current(context)
                        if (existingBinding != null && existingBinding.account != signedInAccount) clearNativeAlerts()
                        outbox = signedInAccount?.let { OfflineChatOutbox(context, it) }
                        pendingMessages.clear()
                        retryAt.clear()
                        retryAttempts.clear()
                        val currentOutbox = outbox
                        val restored = withContext(Dispatchers.IO) { currentOutbox?.restore() }
                        restored?.items?.forEach { saved ->
                            pendingMessages[saved.entry.clientId] = saved.entry
                            if (saved.auto) retryAt[saved.entry.clientId] = SystemClock.elapsedRealtime()
                        }
                        if ((restored?.unreadable ?: 0) > 0) error = "Some encrypted queued messages could not be restored."
                        password = ""
                        path = homePath
                        heading = homeTitle
                        page = 1
                        authenticated = true
                        if (pushPreferences.getBoolean(preferenceKey(email), false) && NotificationManagerCompat.from(context).areNotificationsEnabled()) {
                            FirebaseMessaging.getInstance().token.addOnSuccessListener { current ->
                                scope.launch {
                                    if (authenticated && client.accountKey == signedInAccount) {
                                        try {
                                            registerChatNotifications(current)
                                            notificationEnabled = true
                                        } catch (e: CancellationException) { throw e }
                                        catch (_: Exception) { error = "Could not restore notifications. Enable them again." }
                                    }
                                }
                            }
                        }
                        loadingPage = true
                        pageFailed = false
                        try {
                            data = client.page(if (admin) "" else homePath)
                            if (!admin) dashboardData = data else directoryData = data
                            pageCache[(if (admin) "" else homePath) + "#1"] = CachedAgentPage(data, SystemClock.elapsedRealtime())
                        } catch (e: CancellationException) { throw e }
                        catch (e: Exception) { pageFailed = true; throw e }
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
            AgentNavItem("Home", "/overview", Icons.Default.Home),
            AgentNavItem("Agents", "", Icons.Default.People),
            AgentNavItem("Chats", "/chats", Icons.Default.Chat),
            AgentNavItem("Settings", "/settings", Icons.Default.Settings),
        ) else listOf(
            AgentNavItem("Home", "/dashboard", Icons.Default.Home),
            AgentNavItem("Schools", "/schools", Icons.Default.School),
            AgentNavItem("Chats", "/chats", Icons.Default.Chat),
            AgentNavItem("Earnings", "/earnings", Icons.Default.AccountBalanceWallet),
        )
        val open: (String, String) -> Unit = { target, title -> navigate(target, title, 1) }
        val selected = if (chat) "/chats" else path
        val navChatUnread = if (admin) directoryData.optJSONObject("chat")?.optInt("unread", 0) ?: 0
            else dashboardData.optInt("chat_unread", 0)
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing).imePadding()) {
            if (chat) {
                AgentConversationHeader(
                    title = heading, group = path == "/chat/group", onBack = back,
                    busy = busy, onRefresh = { navigate(path, heading, 1) }
                )
            } else {
            Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 8.dp, vertical = 2.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        EduCoreBrand()
                        Spacer(Modifier.weight(1f))
                        AppearanceMenu(appearance, onAppearance)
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
                                if (admin) DropdownMenuItem(text = { Text("Overview") }, onClick = { menu = false; open("/overview", "Overview") })
                                DropdownMenuItem(text = { Text("Sign out") }, enabled = !busy, onClick = {
                                    menu = false
                                    run { try { logoutPortal() } finally { pageCache.clear(); historyCache.clear(); pollCursors.clear(); drafts.clear(); pendingMessages.clear(); attachmentReaders.clear(); notificationEnabled = false; authenticated = false; onExit() } }
                                })
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        if (path != homePath && tabs.none { it.path == path } && path != "/profile") {
                            IconButton(onClick = back, enabled = !busy) { Icon(Icons.Default.ArrowBack, "Back to dashboard") }
                        }
                        Text(if (chat && !admin) "Chats" else heading,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (admin) Text("Super Admin", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            if (busy || refreshing) LinearProgressIndicator(Modifier.fillMaxWidth())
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
                            modifier = Modifier.weight(1f),
                            pending = pendingMessages.values.filter { it.conversation == path },
                            onRetry = retryPending, jumpRequest = jumpRequest,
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
            } else if (path == "/chats") {
                key(path, page) {
                    AgentChatInbox(admin, if (admin) directoryData else dashboardData, historyCache, page, busy, Modifier.weight(1f),
                        onPage = { navigate("/chats", "Chats", it) }, open = open)
                }
            } else if (admin && path.isEmpty()) {
                key(path, page) {
                    AgentDirectory(data, busy, page, Modifier.weight(1f),
                        onPage = { navigate("", "Agents", it) }, onToggle = { confirmAgent = it },
                        onChat = { open("/chat/private/" + it.getLong("id"), it.optString("name")) })
                }
            } else {
                key(path, page) {
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(eduCoreScreenPadding()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    when {
                        admin && path == "/overview" -> SuperAdminOverview(data, open)
                        path == "/dashboard" -> {
                            AgentDashboard(data, open)
                            PortalCard(Modifier.fillMaxWidth()) {
                                Text("Chat notifications", style = MaterialTheme.typography.titleMedium)
                                AgentNotifications(enabled = !busy, subscribed = notificationEnabled, onError = { error = it },
                                    register = { token -> run { registerChatNotifications(token); pushPreferences.edit().putBoolean(preferenceKey(email), true).apply(); notificationEnabled = true; feedback = "Agent notifications enabled." } },
                                    disable = { run { disableChatNotifications(); feedback = "Agent notifications disabled." } })
                            }
                        }
                        admin && path == "/settings" -> {
                            PortalCard(Modifier.fillMaxWidth()) {
                                Text("Account", style = MaterialTheme.typography.titleMedium)
                                Text(email, style = MaterialTheme.typography.bodyMedium)
                                Text("Super Admin", style = MaterialTheme.typography.labelMedium)
                            }
                            PortalCard(Modifier.fillMaxWidth()) {
                                Text("Chat notifications", style = MaterialTheme.typography.titleMedium)
                                AgentNotifications(enabled = !busy, subscribed = notificationEnabled, onError = { error = it },
                                    register = { token -> run { registerChatNotifications(token); pushPreferences.edit().putBoolean(preferenceKey(email), true).apply(); notificationEnabled = true; feedback = "Agent notifications enabled." } },
                                    disable = { run { disableChatNotifications(); feedback = "Agent notifications disabled." } })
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
                                    run { client.page(path, fields.toMap()); data = client.page(path); pageCache["/profile#1"] = CachedAgentPage(data, SystemClock.elapsedRealtime()); feedback = "Profile updated." }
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
            }
            if (!chat) {
                Surface(color = MaterialTheme.colorScheme.surface) {
                Row(Modifier.fillMaxWidth().selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
                    tabs.forEach { tab ->
                        CompactAgentNavItem(selected = selected == tab.path, enabled = !busy,
                            onClick = { if (selected != tab.path) open(tab.path, if (tab.path == homePath) homeTitle else tab.label) },
                            icon = {
                                if (tab.path == "/chats" && navChatUnread > 0) {
                                    BadgedBox(badge = { Badge { Text(if (navChatUnread > 99) "99+" else navChatUnread.toString()) } }) {
                                        Icon(tab.icon, null)
                                    }
                                } else Icon(tab.icon, null)
                            }, label = tab.label)
                    }
                    if (!admin) CompactAgentNavItem(selected = path == "/profile",
                        enabled = !busy, onClick = { open("/profile", "Profile & bank") },
                        icon = { Icon(Icons.Default.Person, null) }, label = "Profile")
                }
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
                    pageCache.clear()
                    data = client.page(if (page == 1) "" else "?page=$page")
                    directoryData = data
                    pageCache["#$page"] = CachedAgentPage(data, SystemClock.elapsedRealtime())
                }
            }) { Text(action) } },
            dismissButton = { TextButton(onClick = { confirmAgent = null }) { Text("Cancel") } })
    }
}


private data class AgentNavItem(val label: String, val path: String, val icon: ImageVector)



private data class CachedAgentPage(val data: JSONObject, val fetchedAt: Long)


@Composable
private fun RowScope.CompactAgentNavItem(
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    label: String,
) {
    Column(
        Modifier.weight(1f).heightIn(min = 60.dp)
            .selectable(selected = selected, enabled = enabled, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = if (selected) MaterialTheme.colorScheme.secondaryContainer else androidx.compose.ui.graphics.Color.Transparent,
            contentColor = if (!enabled) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .45f)
                else if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        ) {
            Box(Modifier.padding(horizontal = 10.dp, vertical = 2.dp), contentAlignment = Alignment.Center) { icon() }
        }
        Text(label, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center,
            color = if (selected && enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
