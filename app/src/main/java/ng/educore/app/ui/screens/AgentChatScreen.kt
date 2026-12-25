package ng.educore.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ng.educore.app.core.designsystem.components.EduCoreCard
import ng.educore.app.core.designsystem.components.ExecutiveIconBox
import ng.educore.app.core.designsystem.components.SegmentedTabBar
import ng.educore.app.core.designsystem.components.formatHumanDateTime
import ng.educore.app.core.designsystem.components.stripMarkdownText
import ng.educore.app.core.designsystem.theme.*
import ng.educore.app.core.model.ChatThread
import ng.educore.app.ui.AppUiState
import ng.educore.app.ui.portalRole

private val ReadTickBlue = Color(0xFF1D72E8)
private val OutgoingBubbleLight = Color(0xFFE6EEF8)

private val AmPmRegex = Regex("\\b(am|pm)\\b", RegexOption.IGNORE_CASE)

private fun formatChatTime(raw: String): String {
    val t = raw.trim()
    if (t.isEmpty()) return ""
    if (AmPmRegex.containsMatchIn(t)) {
        return t.substringAfterLast(", ").ifBlank { t }
    }
    return formatHumanDateTime(t, includeTime = true)
}

@Composable
fun AgentChatScreen(
    state: AppUiState,
    onOpenThread: (Int) -> Unit,
    onCloseThread: () -> Unit,
    onCreateThread: (threadId: Int?, title: String, message: String, onSuccess: () -> Unit) -> Unit,
    onSendMessage: (threadId: Int, body: String, onSuccess: () -> Unit) -> Unit,
    onSendAttachment: (threadId: Int, body: String, uri: Uri, onSuccess: () -> Unit) -> Unit = { _, _, _, _ -> },
) {
    val portalRole = state.user?.portalRole().orEmpty()
    val isAgent = portalRole == "agent"
    val darkTheme = MaterialTheme.colorScheme.primary == ChampagneGold
    var showNewDialog by remember { mutableStateOf(false) }

    LaunchedEffect(isAgent, state.chatThreads.size) {
        if (isAgent && state.activeChatThreadId == null && state.chatThreads.isNotEmpty()) {
            val initial = state.chatThreads.find { it.id == -1 } ?: state.chatThreads.first()
            onOpenThread(initial.id)
        }
    }

    val activeThread = state.chatThreads.find { it.id == state.activeChatThreadId }
        ?: if (isAgent) {
            state.chatThreads.find { it.id == state.activeChatThreadId }
                ?: state.chatThreads.find { it.id == -1 }
                ?: state.chatThreads.firstOrNull()
        } else null

    if (isAgent || activeThread != null) {
        val currentThread = activeThread ?: if (state.activeChatThreadId == -2) {
            ChatThread(
                id = -2,
                title = "Partner group chat",
                subtitle = "Agents community room",
                remotePath = "agent/portal/chat/group",
            )
        } else {
            ChatThread(
                id = -1,
                title = "Superadmin team",
                subtitle = "Private conversation",
                remotePath = "agent/portal/chat/private",
            )
        }
        ChatConversationPane(
            state = state,
            thread = currentThread,
            isAgent = isAgent,
            darkTheme = darkTheme,
            onSwitchThread = onOpenThread,
            onBack = onCloseThread,
            onSendMessage = onSendMessage,
            onSendAttachment = onSendAttachment,
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("Partner chats", style = MaterialTheme.typography.titleLarge)
                Text(
                    if (state.chatUnreadCount > 0) "${state.chatUnreadCount} unread message(s)"
                    else "Agent community & private threads",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(
                onClick = { showNewDialog = true },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("chat_new_button"),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("New", style = MaterialTheme.typography.labelMedium)
            }
        }

        if (state.chatThreads.isEmpty()) {
            EduCoreCard {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "No partner conversations yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            EduCoreCard {
                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                    itemsIndexed(state.chatThreads, key = { _, t -> t.id }) { index, thread ->
                        if (index > 0) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (thread.unread_count > 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)
                                    else MaterialTheme.colorScheme.surface,
                                )
                                .clickable { onOpenThread(thread.id) }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (thread.unread_count > 0) ChampagneGold
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                    ),
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(thread.title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        formatChatTime(thread.last_message_at),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    thread.last_message.ifBlank { thread.subtitle },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                )
                            }
                            if (thread.unread_count > 0) {
                                Badge { Text(thread.unread_count.toString()) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewDialog) {
        var selectedThreadId by remember(state.chatThreads) {
            mutableStateOf(
                state.chatThreads.firstOrNull { it.id > 0 }?.id
                    ?: state.chatThreads.firstOrNull()?.id,
            )
        }
        var threadMenuExpanded by remember { mutableStateOf(false) }
        var title by remember { mutableStateOf("") }
        var message by remember { mutableStateOf("") }
        val selectedThread = state.chatThreads.find { it.id == selectedThreadId }

        AlertDialog(
            onDismissRequest = { if (!state.isSendingChatMessage) showNewDialog = false },
            title = { Text("Start partner chat", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (state.chatThreads.isNotEmpty()) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = selectedThread?.title ?: "Select partner channel",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Partner / Channel") },
                                trailingIcon = {
                                    IconButton(onClick = { threadMenuExpanded = !threadMenuExpanded }) {
                                        Icon(Icons.Outlined.ArrowDropDown, contentDescription = "Choose channel")
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { threadMenuExpanded = true },
                            )
                            DropdownMenu(
                                expanded = threadMenuExpanded,
                                onDismissRequest = { threadMenuExpanded = false },
                            ) {
                                state.chatThreads.forEach { t ->
                                    DropdownMenuItem(
                                        text = { Text(t.title) },
                                        onClick = {
                                            selectedThreadId = t.id
                                            threadMenuExpanded = false
                                        },
                                    )
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Topic (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text("Message") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = selectedThreadId != null && message.isNotBlank() && !state.isSendingChatMessage,
                    onClick = {
                        onCreateThread(selectedThreadId, title.trim(), message.trim()) {
                            showNewDialog = false
                        }
                    },
                ) { Text(if (state.isSendingChatMessage) "Sending..." else "Start") }
            },
            dismissButton = {
                TextButton(
                    enabled = !state.isSendingChatMessage,
                    onClick = { showNewDialog = false },
                ) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun ChatConversationPane(
    state: AppUiState,
    thread: ChatThread,
    isAgent: Boolean,
    darkTheme: Boolean,
    onSwitchThread: (Int) -> Unit,
    onBack: () -> Unit,
    onSendMessage: (Int, String, () -> Unit) -> Unit,
    onSendAttachment: (Int, String, Uri, () -> Unit) -> Unit,
) {
    BackHandler(enabled = !isAgent) {
        onBack()
    }

    val context = LocalContext.current
    var draft by remember(thread.id) { mutableStateOf("") }
    var pendingUri by remember(thread.id) { mutableStateOf<Uri?>(null) }
    var pendingName by remember(thread.id) { mutableStateOf("") }
    val listState = rememberLazyListState()
    val isGroup = thread.id == -2 || thread.remotePath.contains("group")

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            pendingUri = uri
            var name = "Selected attachment"
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) name = c.getString(idx)?.takeIf { it.isNotBlank() } ?: name
                }
            }
            pendingName = name
        }
    }

    LaunchedEffect(state.chatMessages.size, thread.id) {
        if (state.chatMessages.isNotEmpty()) {
            listState.animateScrollToItem(state.chatMessages.lastIndex)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (isAgent) {
            val privateUnread = state.chatThreads.find { it.id == -1 }?.unread_count ?: 0
            val groupUnread = state.chatThreads.find { it.id == -2 }?.unread_count ?: 0
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                SegmentedTabBar(
                    options = listOf(
                        "-1" to if (privateUnread > 0) "Private Chat ($privateUnread)" else "Private Chat",
                        "-2" to if (groupUnread > 0) "Group Chat ($groupUnread)" else "Group Chat",
                    ),
                    selectedKey = thread.id.toString(),
                    onSelect = { key -> key.toIntOrNull()?.let(onSwitchThread) },
                )
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!isAgent) {
                    ExecutiveIconBox(
                        icon = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back to chats",
                        onClick = onBack,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MidnightNavy,
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (isGroup) Icons.Outlined.Groups else Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = ChampagneGold,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (isAgent && !isGroup) "Superadmin team"
                        else if (isAgent && isGroup) "Agent Community"
                        else thread.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        if (isGroup) "Group conversation" else "Private support thread",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (state.chatMessages.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "No messages yet. Start the conversation below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                items(state.chatMessages, key = { it.id }) { msg ->
                    val isMine = msg.is_mine || (state.user?.id != null && msg.sender_id == state.user.id)
                    val bubbleBg = if (isMine) {
                        if (darkTheme) MidnightNavy else OutgoingBubbleLight
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                    val bubbleFg = if (isMine && darkTheme) PureWhite else MaterialTheme.colorScheme.onSurface
                    val metaFg = if (isMine && darkTheme) PureWhite.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(
                                topStart = 14.dp,
                                topEnd = 14.dp,
                                bottomStart = if (isMine) 14.dp else 4.dp,
                                bottomEnd = if (isMine) 4.dp else 14.dp,
                            ),
                            color = bubbleBg,
                            border = BorderStroke(
                                1.dp,
                                if (isMine) {
                                    if (darkTheme) ChampagneGold.copy(alpha = 0.25f) else MidnightNavy.copy(alpha = 0.14f)
                                } else {
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                                },
                            ),
                            modifier = Modifier.widthIn(max = 285.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                val displaySender = if (isMine) {
                                    msg.sender_name.ifBlank { state.user?.name.orEmpty() }.ifBlank { "You" }
                                } else {
                                    msg.sender_name.ifBlank { "Sender" }
                                }
                                Text(
                                    text = if (isMine && !displaySender.equals("You", true)) "$displaySender (You)" else displaySender,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isMine) {
                                        if (darkTheme) ChampagneGold else MidnightNavy
                                    } else {
                                        ChampagneGold
                                    },
                                )
                                if (msg.attachmentUrl.isNotBlank()) {
                                    val isAudio = msg.attachmentType.startsWith("audio/") ||
                                        msg.attachmentName.lowercase().endsWith(".ogg") ||
                                        msg.attachmentName.lowercase().endsWith(".mp3") ||
                                        msg.attachmentName.lowercase().endsWith(".m4a") ||
                                        msg.attachmentName.lowercase().endsWith(".webm")
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                        modifier = Modifier.clickable {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse(msg.attachmentUrl))
                                                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                )
                                            }
                                        },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                if (isAudio) Icons.Outlined.GraphicEq else Icons.Outlined.AttachFile,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                                tint = if (darkTheme && isMine) ChampagneGold else MidnightNavy,
                                            )
                                            Text(
                                                if (isAudio) "Voice note" else msg.attachmentName.ifBlank { "Open attachment" },
                                                style = MaterialTheme.typography.labelMedium,
                                                color = bubbleFg,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                                if (msg.body.isNotBlank()) {
                                    Text(
                                        stripMarkdownText(msg.body),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = bubbleFg,
                                    )
                                }
                                Row(
                                    modifier = Modifier.align(Alignment.End),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    val timeText = formatChatTime(msg.created_at)
                                    if (timeText.isNotBlank()) {
                                        Text(
                                            timeText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = metaFg,
                                        )
                                    }
                                    if (isMine && msg.status.isNotBlank()) {
                                        val statusLow = msg.status.lowercase()
                                        val isRead = statusLow == "read" || statusLow == "seen"
                                        val isDelivered = statusLow == "delivered"
                                        Icon(
                                            imageVector = if (isRead || isDelivered) Icons.Outlined.DoneAll else Icons.Outlined.Done,
                                            contentDescription = msg.status,
                                            tint = if (isRead) ReadTickBlue else metaFg,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (pendingUri != null) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                shape = RoundedCornerShape(10.dp),
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(pendingName, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(
                        onClick = {
                            pendingUri = null
                            pendingName = ""
                        },
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = "Remove attachment", modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            IconButton(
                onClick = { filePicker.launch(arrayOf("*/*")) },
                enabled = !state.isSendingChatMessage,
                modifier = Modifier.testTag("chat_attach_button"),
            ) {
                Icon(Icons.Outlined.AttachFile, contentDescription = "Attach file")
            }
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("Write a message...") },
                singleLine = false,
                maxLines = 3,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_message_input"),
            )
            FilledIconButton(
                onClick = {
                    val text = draft.trim()
                    val attach = pendingUri
                    if (attach != null) {
                        onSendAttachment(thread.id, text, attach) {
                            pendingUri = null
                            pendingName = ""
                            draft = ""
                        }
                    } else if (text.isNotEmpty()) {
                        onSendMessage(thread.id, text) {
                            draft = ""
                        }
                    }
                },
                enabled = (draft.isNotBlank() || pendingUri != null) && !state.isSendingChatMessage,
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MidnightNavy,
                    contentColor = PureWhite,
                ),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("chat_send_button"),
            ) {
                if (state.isSendingChatMessage) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = PureWhite,
                    )
                } else {
                    Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "Send message")
                }
            }
        }
    }
}
