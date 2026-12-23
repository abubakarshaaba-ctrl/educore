package ng.educore.app.ui.screens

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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import ng.educore.app.core.designsystem.components.EduCoreCard
import ng.educore.app.core.designsystem.theme.ChampagneGold
import ng.educore.app.core.designsystem.theme.MidnightNavy
import ng.educore.app.core.designsystem.theme.PureWhite
import ng.educore.app.ui.AppUiState

private fun shortChatTime(iso: String): String {
    if (iso.length >= 16) return iso.substring(11, 16)
    return ""
}

@Composable
fun AgentChatScreen(
    state: AppUiState,
    onOpenThread: (Int) -> Unit,
    onCloseThread: () -> Unit,
    onCreateThread: (title: String, message: String) -> Unit,
    onSendMessage: (threadId: Int, body: String) -> Unit,
) {
    val activeThreadId = state.activeChatThreadId
    val activeThread = state.chatThreads.find { it.id == activeThreadId }
    var showNewDialog by remember { mutableStateOf(false) }

    if (activeThread != null) {
        var draft by remember { mutableStateOf("") }
        val listState = rememberLazyListState()

        LaunchedEffect(state.chatMessages.size) {
            if (state.chatMessages.isNotEmpty()) {
                listState.animateScrollToItem(state.chatMessages.lastIndex)
            }
        }

        Column(modifier = Modifier.fillMaxSize()) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onCloseThread) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back to chats")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(activeThread.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            activeThread.subtitle.ifBlank { "Live partner support" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (state.chatMessages.isEmpty()) {
                    item {
                        Text(
                            "No messages yet. Start the conversation below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                } else {
                    items(state.chatMessages, key = { it.id }) { msg ->
                        val isMine = msg.is_mine || (state.user?.id != null && msg.sender_id == state.user.id)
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
                                color = if (isMine) MidnightNavy else MaterialTheme.colorScheme.surface,
                                tonalElevation = if (isMine) 0.dp else 1.dp,
                                border = if (isMine) null else androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                                ),
                                modifier = Modifier.widthIn(max = 290.dp),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    if (!isMine) {
                                        Text(
                                            msg.sender_name,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ChampagneGold,
                                        )
                                    }
                                    Text(
                                        msg.body,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isMine) PureWhite else MaterialTheme.colorScheme.onSurface,
                                    )
                                    val receiptLabel = if (isMine && msg.status.isNotBlank()) {
                                        when (msg.status.lowercase()) {
                                            "read", "seen" -> "Read"
                                            "delivered" -> "Delivered"
                                            else -> "Sent"
                                        }
                                    } else ""
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        val timeText = shortChatTime(msg.created_at)
                                        if (timeText.isNotBlank()) {
                                            Text(
                                                timeText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isMine) PureWhite.copy(alpha = 0.72f)
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        if (receiptLabel.isNotBlank()) {
                                            Text(
                                                receiptLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (receiptLabel == "Read") ChampagneGold else PureWhite.copy(alpha = 0.72f),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Write a message…") },
                    singleLine = false,
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f),
                )
                FilledIconButton(
                    onClick = {
                        val text = draft.trim()
                        if (text.isNotEmpty()) {
                            onSendMessage(activeThread.id, text)
                            draft = ""
                        }
                    },
                    enabled = draft.isNotBlank(),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "Send message")
                }
            }
        }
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
                Text("Partner chat", style = MaterialTheme.typography.titleLarge)
                Text(
                    if (state.chatUnreadCount > 0) "${state.chatUnreadCount} unread message(s)"
                    else "Direct support with EduCoreNG",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(
                onClick = { showNewDialog = true },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.height(36.dp),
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
                        "No conversations yet. Tap New to message the Onboarding Desk.",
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
                                    else MaterialTheme.colorScheme.surface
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
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                    )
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
                                        shortChatTime(thread.last_message_at),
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
                                Badge {
                                    Text(thread.unread_count.toString())
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewDialog) {
        var title by remember { mutableStateOf("") }
        var message by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewDialog = false },
            title = { Text("Start partner chat", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Topic or school name") },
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
                TextButton(onClick = {
                    if (title.isNotBlank()) {
                        onCreateThread(title.trim(), message.trim())
                        showNewDialog = false
                    }
                }) { Text("Start") }
            },
            dismissButton = {
                TextButton(onClick = { showNewDialog = false }) { Text("Cancel") }
            },
        )
    }
}
