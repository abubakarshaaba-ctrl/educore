package ng.educore.app.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import ng.educore.app.core.designsystem.components.formatHumanDateTime
import ng.educore.app.core.designsystem.components.stripMarkdownText
import ng.educore.app.core.designsystem.theme.*
import ng.educore.app.core.network.SessionStore
import ng.educore.app.ui.AppUiState
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class StaffRoomMessage(
    val id: Int,
    val threadId: Int?,
    val senderName: String,
    val senderRole: String,
    val body: String,
    val timestampRaw: String,
    val dateGroup: String,
    val isMine: Boolean,
    val isRead: Boolean,
    val isAnnouncement: Boolean = false,
    val quoteSender: String? = null,
    val quoteSnippet: String? = null,
    val imageUri: String? = null,
)

private val WhatsAppLightBg = Color(0xFFEFEAE2)
private val WhatsAppDarkBg = Color(0xFF0B141A)
private val WhatsAppOutgoingLight = Color(0xFFDCEBFF)
private val WhatsAppOutgoingDark = Color(0xFF134E4A)
private val WhatsAppIncomingDark = Color(0xFF1B2735)
private val ReadBlue = Color(0xFF2593EB)

private val SenderPalette = listOf(
    Color(0xFF0B6E4F),
    Color(0xFF1D4ED8),
    Color(0xFFB45309),
    Color(0xFF7C3AED),
    Color(0xFFBE123C),
    Color(0xFF0F766E),
)

private val QuickEmojis = listOf("👍", "❤️", "😂", "👏", "🙏", "✅", "😊", "📚", "⏰", "🔥")
private val ReactionChoices = listOf("👍", "❤️", "😂", "👏", "🙏", "✅")

private fun senderColorFor(name: String): Color {
    val idx = (name.hashCode() and 0x7FFFFFFF) % SenderPalette.size
    return SenderPalette[idx]
}

private fun formatDateDivider(raw: String): String {
    val clean = raw.trim()
    if (clean.isBlank()) return "Today"
    val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    val datePart = clean.take(10)
    if (datePart == today) return "Today"
    return formatHumanDateTime(clean, includeTime = false).ifBlank { "Recent" }
}

private fun formatBubbleTime(raw: String): String {
    val clean = raw.trim()
    if (clean.isBlank()) return ""
    val timePart = formatHumanDateTime(clean, includeTime = true)
    return if (timePart.contains(",")) timePart.substringAfterLast(",").trim() else timePart
}

private fun parseQuotedBody(raw: String): Triple<String?, String?, String> {
    val trimmed = raw.trim()
    if (trimmed.startsWith("> ")) {
        val newline = trimmed.indexOf('\n')
        if (newline > 2) {
            val header = trimmed.substring(2, newline)
            val rest = trimmed.substring(newline + 1).trim()
            val sep = header.indexOf(": ")
            if (sep > 0) {
                return Triple(
                    header.substring(0, sep).trim(),
                    header.substring(sep + 2).trim(),
                    rest,
                )
            }
        }
    }
    return Triple(null, null, trimmed)
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun StaffChatRoomScreen(
    state: AppUiState,
    onBack: () -> Unit,
    onSendToRoom: (threadId: Int?, body: String, quotePrefix: String?) -> Unit,
    onRefreshRoom: () -> Unit,
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val sessionStore = remember(context) { SessionStore(context) }
    val userKey = "${state.user?.id ?: 0}_${state.tenant?.id ?: 0}"
    val darkTheme = MaterialTheme.colorScheme.background == DarkCanvas

    var messageInput by remember { mutableStateOf("") }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showEmojiBar by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var replyingTo by remember { mutableStateOf<StaffRoomMessage?>(null) }
    var actionTarget by remember { mutableStateOf<StaffRoomMessage?>(null) }
    var pendingImageUri by remember { mutableStateOf<Uri?>(null) }
    var pinnedId by remember(userKey) { mutableStateOf(sessionStore.getStaffChatPin(userKey)) }
    val reactionsMap = remember(userKey) {
        mutableStateMapOf<Int, MutableList<String>>().apply {
            val raw = sessionStore.getStaffChatReactions(userKey)
            if (raw.isNotBlank()) {
                runCatching {
                    val obj = JSONObject(raw)
                    obj.keys().forEach { key ->
                        val id = key.toIntOrNull() ?: return@forEach
                        val arr = obj.optJSONArray(key) ?: return@forEach
                        val list = mutableListOf<String>()
                        for (i in 0 until arr.length()) {
                            arr.optString(i).takeIf { it.isNotBlank() }?.let { list.add(it) }
                        }
                        if (list.isNotEmpty()) put(id, list)
                    }
                }
            }
        }
    }

    fun persistReactions() {
        val obj = JSONObject()
        reactionsMap.forEach { (id, list) ->
            if (list.isNotEmpty()) obj.put(id.toString(), JSONArray(list))
        }
        sessionStore.saveStaffChatReactions(userKey, obj.toString())
    }

    fun toggleReaction(messageId: Int, emoji: String) {
        val current = reactionsMap[messageId]?.toMutableList() ?: mutableListOf()
        if (emoji in current) current.remove(emoji) else current.add(emoji)
        if (current.isEmpty()) reactionsMap.remove(messageId) else reactionsMap[messageId] = current
        persistReactions()
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) pendingImageUri = uri
    }

    LaunchedEffect(Unit) { onRefreshRoom() }

    val roomMessages = remember(state.messages, state.announcements, state.user?.name) {
        val myName = state.user?.name.orEmpty()
        val combined = mutableListOf<StaffRoomMessage>()
        state.messages.forEach { m ->
            val (qs, qsnip, cleanBody) = parseQuotedBody(stripMarkdownText(m.body))
            combined.add(
                StaffRoomMessage(
                    id = m.id,
                    threadId = m.id,
                    senderName = m.senderName.ifBlank { "School Office" },
                    senderRole = m.senderRole.ifBlank { "Staff" },
                    body = cleanBody.ifBlank { m.subject },
                    timestampRaw = m.date,
                    dateGroup = formatDateDivider(m.date),
                    isMine = m.senderName.equals(myName, ignoreCase = true),
                    isRead = m.isRead,
                    quoteSender = qs,
                    quoteSnippet = qsnip,
                )
            )
            m.replies.forEachIndexed { rIdx, r ->
                val (rqs, rqsnip, rClean) = parseQuotedBody(stripMarkdownText(r.body))
                combined.add(
                    StaffRoomMessage(
                        id = m.id * 10000 + r.id + rIdx + 1,
                        threadId = m.id,
                        senderName = if (r.isMine) "You" else r.senderName.ifBlank { "Staff" },
                        senderRole = r.senderRole.ifBlank { "Staff" },
                        body = rClean,
                        timestampRaw = r.date,
                        dateGroup = formatDateDivider(r.date),
                        isMine = r.isMine,
                        isRead = true,
                        quoteSender = rqs,
                        quoteSnippet = rqsnip,
                    )
                )
            }
        }
        state.announcements
            .filter {
                val aud = it.audience.lowercase()
                aud.contains("staff") || aud.contains("all") || aud.contains("school") || aud.isBlank()
            }
            .forEach { a ->
                val (qs, qsnip, cleanBody) = parseQuotedBody(stripMarkdownText(a.body))
                val fullText = if (a.title.isNotBlank() && !cleanBody.startsWith(a.title, true)) {
                    "${a.title}\n$cleanBody"
                } else cleanBody
                combined.add(
                    StaffRoomMessage(
                        id = 1_000_000 + a.id,
                        threadId = null,
                        senderName = a.author.ifBlank { "School Admin" },
                        senderRole = "Announcement",
                        body = fullText,
                        timestampRaw = a.date,
                        dateGroup = formatDateDivider(a.date),
                        isMine = a.author.equals(myName, ignoreCase = true),
                        isRead = a.isRead,
                        isAnnouncement = true,
                        quoteSender = qs,
                        quoteSnippet = qsnip,
                    )
                )
            }
        combined.sortedBy { it.timestampRaw }
    }

    val visibleMessages = remember(roomMessages, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) roomMessages
        else roomMessages.filter {
            it.body.lowercase().contains(q) || it.senderName.lowercase().contains(q)
        }
    }

    val pinnedMessage = remember(pinnedId, roomMessages) {
        if (pinnedId > 0) roomMessages.find { it.id == pinnedId } else null
    }
    val listState = rememberLazyListState()
    LaunchedEffect(visibleMessages.size) {
        if (visibleMessages.isNotEmpty() && searchQuery.isBlank()) {
            listState.scrollToItem(visibleMessages.lastIndex)
        }
    }

    val memberCount = state.staffDirectory.size.takeIf { it > 0 } ?: state.stats.totalStaff.takeIf { it > 0 } ?: 1
    val defaultReplyThreadId = state.messages.firstOrNull()?.id

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (darkTheme) WhatsAppDarkBg else WhatsAppLightBg),
    ) {
        // WhatsApp-style Navy Header Bar
        Surface(
            color = MidnightNavy,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("staff_chat_back_button"),
                ) {
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        tint = PureWhite,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(ChampagneGold),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Outlined.Groups,
                        contentDescription = null,
                        tint = MidnightNavy,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showInfoDialog = true }
                        .padding(horizontal = 6.dp),
                ) {
                    Text(
                        text = "${state.tenant?.name?.ifBlank { "School" } ?: "School"} Staff Room",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "$memberCount staff member${if (memberCount == 1) "" else "s"} · Live sync",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGold.copy(alpha = 0.9f),
                        maxLines = 1,
                    )
                }
                IconButton(
                    onClick = {
                        searchOpen = !searchOpen
                        if (!searchOpen) searchQuery = ""
                    },
                    modifier = Modifier.testTag("staff_chat_search_toggle"),
                ) {
                    Icon(
                        if (searchOpen) Icons.Outlined.Close else Icons.Outlined.Search,
                        contentDescription = "Search messages",
                        tint = PureWhite,
                    )
                }
                IconButton(
                    onClick = { showInfoDialog = true },
                    modifier = Modifier.testTag("staff_chat_info_button"),
                ) {
                    Icon(
                        Icons.Outlined.MoreVert,
                        contentDescription = "Room info",
                        tint = PureWhite,
                    )
                }
            }
        }

        // In-room Search Bar
        AnimatedVisibility(visible = searchOpen) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search messages or staff name...") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("staff_chat_search_input"),
                )
            }
        }

        // Pinned Notice Banner
        if (pinnedMessage != null) {
            Surface(
                color = if (darkTheme) Color(0xFF1F2C34) else PureWhite,
                border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        Icons.Outlined.PushPin,
                        contentDescription = "Pinned",
                        tint = ChampagneGold,
                        modifier = Modifier.size(18.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Pinned · ${pinnedMessage.senderName}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = ChampagneGold,
                        )
                        Text(
                            pinnedMessage.body,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = {
                            pinnedId = -1
                            sessionStore.setStaffChatPin(userKey, -1)
                        },
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = "Unpin message", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Messages List
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (visibleMessages.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp, horizontal = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (darkTheme) WhatsAppIncomingDark else PureWhite.copy(alpha = 0.92f),
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.Forum,
                                    contentDescription = null,
                                    tint = ChampagneGold,
                                    modifier = Modifier.size(32.dp),
                                )
                                Text(
                                    if (searchQuery.isNotBlank()) "No messages match your search"
                                    else "Welcome to your School Staff Room",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    "Send a message below to coordinate with fellow teachers and administrators. Updates sync with the school inbox.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(visibleMessages, key = { _, m -> m.id }) { idx, msg ->
                    val showDateDivider = idx == 0 || visibleMessages[idx - 1].dateGroup != msg.dateGroup
                    if (showDateDivider) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (darkTheme) Color(0xFF1F2C34) else Color(0xFFE1F2FB),
                            ) {
                                Text(
                                    text = msg.dateGroup,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (darkTheme) Color(0xFFE2E8F0) else MidnightNavy,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }

                    val bubbleColor = when {
                        msg.isMine && darkTheme -> WhatsAppOutgoingDark
                        msg.isMine -> WhatsAppOutgoingLight
                        darkTheme -> WhatsAppIncomingDark
                        else -> PureWhite
                    }
                    val senderAccent = senderColorFor(msg.senderName)
                    val reactions = reactionsMap[msg.id].orEmpty()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.isMine) Arrangement.End else Arrangement.Start,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        if (!msg.isMine) {
                            Box(
                                modifier = Modifier
                                    .padding(end = 6.dp, bottom = 2.dp)
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(senderAccent),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = msg.senderName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "S",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PureWhite,
                                )
                            }
                        }

                        Column(
                            horizontalAlignment = if (msg.isMine) Alignment.End else Alignment.Start,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(
                                    topStart = if (msg.isMine) 14.dp else 4.dp,
                                    topEnd = if (msg.isMine) 4.dp else 14.dp,
                                    bottomStart = 14.dp,
                                    bottomEnd = 14.dp,
                                ),
                                color = bubbleColor,
                                shadowElevation = 1.dp,
                                modifier = Modifier
                                    .widthIn(max = 290.dp)
                                    .combinedClickable(
                                        onClick = { actionTarget = msg },
                                        onLongClick = { actionTarget = msg },
                                    )
                                    .testTag("staff_chat_bubble_${msg.id}"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    if (!msg.isMine) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = msg.senderName,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (darkTheme) ChampagneGold else senderAccent,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (msg.isAnnouncement) {
                                                Surface(
                                                    shape = RoundedCornerShape(4.dp),
                                                    color = ChampagneGold.copy(alpha = 0.22f),
                                                ) {
                                                    Text(
                                                        "Notice",
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (darkTheme) ChampagneGold else MidnightNavy,
                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (!msg.quoteSender.isNullOrBlank() && !msg.quoteSnippet.isNullOrBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = (if (darkTheme) Color.White else MidnightNavy).copy(alpha = 0.08f),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                                                Box(
                                                    modifier = Modifier
                                                        .width(3.dp)
                                                        .fillMaxHeight()
                                                        .background(ChampagneGold),
                                                )
                                                Column(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                ) {
                                                    Text(
                                                        msg.quoteSender,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = ChampagneGold,
                                                        maxLines = 1,
                                                    )
                                                    Text(
                                                        msg.quoteSnippet,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    msg.imageUri?.let { uriStr ->
                                        AsyncImage(
                                            model = uriStr,
                                            contentDescription = "Shared photo",
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(max = 180.dp)
                                                .clip(RoundedCornerShape(8.dp)),
                                        )
                                    }

                                    Text(
                                        text = msg.body,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (darkTheme) PureWhite else Color(0xFF111B21),
                                    )

                                    Row(
                                        modifier = Modifier.align(Alignment.End),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Text(
                                            text = formatBubbleTime(msg.timestampRaw),
                                            fontSize = 10.sp,
                                            color = if (darkTheme) Color(0xFFB0BEC5) else Color(0xFF667781),
                                        )
                                        if (msg.isMine) {
                                            Icon(
                                                imageVector = if (msg.isRead) Icons.Outlined.DoneAll else Icons.Outlined.Done,
                                                contentDescription = if (msg.isRead) "Read" else "Sent",
                                                tint = if (msg.isRead) ReadBlue else if (darkTheme) Color(0xFFB0BEC5) else Color(0xFF667781),
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            if (reactions.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    reactions.forEach { emoji ->
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (darkTheme) Color(0xFF1F2C34) else PureWhite,
                                            shadowElevation = 1.dp,
                                            modifier = Modifier.clickable { toggleReaction(msg.id, emoji) },
                                        ) {
                                            Text(
                                                text = emoji,
                                                fontSize = 12.sp,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Emoji Bar
        AnimatedVisibility(visible = showEmojiBar) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    QuickEmojis.forEach { emoji ->
                        TextButton(
                            onClick = { messageInput += emoji },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                        ) {
                            Text(emoji, fontSize = 20.sp)
                        }
                    }
                }
            }
        }

        // Quoted Reply Preview Bar
        replyingTo?.let { target ->
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(34.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(ChampagneGold),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Replying to ${target.senderName}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = ChampagneGold,
                        )
                        Text(
                            target.body,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = { replyingTo = null }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Cancel reply")
                    }
                }
            }
        }

        // Pending Photo Attachment Strip
        pendingImageUri?.let { uri ->
            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AsyncImage(
                        model = uri,
                        contentDescription = "Selected photo",
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(8.dp)),
                    )
                    Text(
                        "Photo selected (caption below)",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { pendingImageUri = null }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Remove photo")
                    }
                }
            }
        }

        // WhatsApp-style Bottom Composer Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp,
                modifier = Modifier.weight(1f),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { showEmojiBar = !showEmojiBar },
                        modifier = Modifier.testTag("staff_chat_emoji_toggle"),
                    ) {
                        Icon(
                            if (showEmojiBar) Icons.Outlined.Keyboard else Icons.Outlined.SentimentSatisfied,
                            contentDescription = "Toggle emojis",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextField(
                        value = messageInput,
                        onValueChange = { messageInput = it },
                        placeholder = { Text("Message staff room...") },
                        maxLines = 4,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("staff_chat_input"),
                    )
                    IconButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.testTag("staff_chat_attach_button"),
                    ) {
                        Icon(
                            Icons.Outlined.AttachFile,
                            contentDescription = "Attach photo",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            FilledIconButton(
                onClick = {
                    val clean = messageInput.trim()
                    if (clean.isBlank() && pendingImageUri == null) return@FilledIconButton
                    val quotePrefix = replyingTo?.let {
                        "> ${it.senderName}: ${it.body.replace('\n', ' ').take(90)}"
                    }
                    val targetThread = replyingTo?.threadId ?: defaultReplyThreadId
                    val finalText = clean.ifBlank { "Shared a photo" }
                    onSendToRoom(targetThread, finalText, quotePrefix)
                    messageInput = ""
                    replyingTo = null
                    pendingImageUri = null
                    showEmojiBar = false
                },
                enabled = (messageInput.isNotBlank() || pendingImageUri != null) && !state.isReplyingMessage,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MidnightNavy,
                    contentColor = ChampagneGold,
                ),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("staff_chat_send_button"),
            ) {
                if (state.isReplyingMessage) {
                    CircularProgressIndicator(
                        color = ChampagneGold,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp),
                    )
                } else {
                    Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "Send message")
                }
            }
        }
    }

    // Message Action Dialog (Reply, React, Pin, Copy)
    actionTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { actionTarget = null },
            title = {
                Text(
                    target.senderName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        ReactionChoices.forEach { emoji ->
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(40.dp)
                                    .clickable {
                                        toggleReaction(target.id, emoji)
                                        actionTarget = null
                                    },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(emoji, fontSize = 18.sp)
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    TextButton(
                        onClick = {
                            replyingTo = target
                            actionTarget = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.Reply, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Reply", modifier = Modifier.weight(1f))
                    }
                    TextButton(
                        onClick = {
                            val nextPin = if (pinnedId == target.id) -1 else target.id
                            pinnedId = nextPin
                            sessionStore.setStaffChatPin(userKey, nextPin)
                            actionTarget = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.PushPin, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (pinnedId == target.id) "Unpin message" else "Pin message", modifier = Modifier.weight(1f))
                    }
                    TextButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(target.body))
                            actionTarget = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Copy text", modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { actionTarget = null }) { Text("Close") }
            },
        )
    }

    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            title = { Text("Staff Room Info", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "${state.tenant?.name ?: "EduCoreNG"} internal staff room.",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "$memberCount active staff member(s). Messages posted here sync automatically with school inbox threads and staff announcements.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (state.staffDirectory.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                        Text("Members", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        state.staffDirectory.take(8).forEach { st ->
                            Text(
                                "${st.name}${st.role.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showInfoDialog = false }) { Text("Done") }
            },
        )
    }
}
