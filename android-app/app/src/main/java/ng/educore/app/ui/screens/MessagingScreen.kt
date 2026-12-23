package ng.educore.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ng.educore.app.core.designsystem.components.EduCoreCard
import ng.educore.app.core.designsystem.components.HairlineListRow
import ng.educore.app.core.designsystem.theme.ChampagneGold
import ng.educore.app.core.model.AnnouncementItem
import ng.educore.app.core.model.MessageItem
import ng.educore.app.ui.AppUiState
import ng.educore.app.ui.portalRole

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessagingScreen(
    state: AppUiState,
    onPublish: (title: String, body: String, audience: String) -> Unit,
    onMarkNoticeRead: (AnnouncementItem) -> Unit = {},
    onMarkAllNoticesRead: () -> Unit = {},
    onMarkMessageRead: (MessageItem) -> Unit = {},
    onMarkAllMessagesRead: () -> Unit = {},
    onOpenChat: (() -> Unit)? = null,
) {
    var showCompose by remember { mutableStateOf(false) }
    var activeSection by remember { mutableStateOf("notices") }
    var selectedNotice by remember { mutableStateOf<AnnouncementItem?>(null) }
    var selectedMessage by remember { mutableStateOf<MessageItem?>(null) }
    val portalRole = state.user?.portalRole().orEmpty()
    val canPublish = portalRole in listOf("super_admin", "admin", "teacher", "accountant", "admission_officer")
    val unreadNotices = state.announcements.count { !it.isRead }
    val unreadMessages = state.messages.count { !it.isRead }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Messages & notices", style = MaterialTheme.typography.titleLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onOpenChat != null) {
                    OutlinedButton(
                        onClick = onOpenChat,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.height(36.dp),
                    ) {
                        Text(
                            if (state.chatUnreadCount > 0) "Chat (${state.chatUnreadCount})" else "Live chat",
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
                if (canPublish) {
                    Button(
                        onClick = { showCompose = true },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(36.dp),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // Segmented switcher between Notices (announcements) and Messages (inbox)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = activeSection == "notices",
                onClick = { activeSection = "notices" },
                label = {
                    Text(
                        if (unreadNotices > 0) "Notices ($unreadNotices new)" else "Notices (${state.announcements.size})",
                        style = MaterialTheme.typography.labelMedium,
                    )
                },
                modifier = Modifier.weight(1f),
            )
            FilterChip(
                selected = activeSection == "messages",
                onClick = { activeSection = "messages" },
                label = {
                    Text(
                        if (unreadMessages > 0) "Messages ($unreadMessages new)" else "Messages (${state.messages.size})",
                        style = MaterialTheme.typography.labelMedium,
                    )
                },
                modifier = Modifier.weight(1f),
            )
        }

        if ((activeSection == "notices" && unreadNotices > 0) || (activeSection == "messages" && unreadMessages > 0)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(
                    onClick = {
                        if (activeSection == "notices") onMarkAllNoticesRead() else onMarkAllMessagesRead()
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Icon(Icons.Outlined.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        if (activeSection == "notices") "Mark all notices read" else "Mark all messages read",
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }

        LazyColumn(modifier = Modifier.weight(1f)) {
            item {
                EduCoreCard {
                    if (activeSection == "notices") {
                        if (state.announcements.isEmpty()) {
                            HairlineListRow(
                                "No notices yet",
                                if (canPublish) "Tap New to publish an announcement." else "School notices and updates will appear here.",
                                showDivider = false,
                            )
                        } else {
                            state.announcements.forEachIndexed { idx, notice ->
                                val preview = notice.body.take(110).let {
                                    if (notice.body.length > 110) "$it…" else it
                                }
                                HairlineListRow(
                                    title = notice.title,
                                    subtitle = "$preview\n${notice.author} · ${notice.audience} · ${notice.date.take(10)}",
                                    trailingText = if (!notice.isRead) "New" else "Read",
                                    trailingColor = if (!notice.isRead) ChampagneGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    showDivider = idx != state.announcements.lastIndex,
                                    onClick = {
                                        selectedNotice = notice.copy(isRead = true)
                                        onMarkNoticeRead(notice)
                                    },
                                )
                            }
                        }
                    } else {
                        if (state.messages.isEmpty()) {
                            HairlineListRow(
                                "No messages yet",
                                "Direct messages and school inbox correspondence will appear here.",
                                showDivider = false,
                            )
                        } else {
                            state.messages.forEachIndexed { idx, msg ->
                                val meta = listOfNotNull(
                                    msg.senderName.takeIf { it.isNotBlank() },
                                    msg.date.take(16).takeIf { it.isNotBlank() },
                                ).joinToString(" · ")
                                val preview = msg.body.take(110).let {
                                    if (msg.body.length > 110) "$it…" else it
                                }
                                HairlineListRow(
                                    title = msg.subject,
                                    subtitle = if (meta.isNotBlank()) "$preview\n$meta" else preview,
                                    trailingText = if (!msg.isRead) "New" else "Read",
                                    trailingColor = if (!msg.isRead) ChampagneGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    showDivider = idx != state.messages.lastIndex,
                                    onClick = {
                                        selectedMessage = msg.copy(isRead = true)
                                        onMarkMessageRead(msg)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    selectedNotice?.let { notice ->
        AlertDialog(
            onDismissRequest = { selectedNotice = null },
            title = { Text(notice.title, style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "${notice.author} · ${notice.audience} · ${notice.date.take(10)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    Text(notice.body, style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedNotice = null }) { Text("Close") }
            },
        )
    }

    selectedMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { selectedMessage = null },
            title = { Text(msg.subject, style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val meta = listOfNotNull(
                        msg.senderName.takeIf { it.isNotBlank() },
                        msg.senderRole.takeIf { it.isNotBlank() }?.replace('_', ' '),
                        msg.date.take(16).takeIf { it.isNotBlank() },
                    ).joinToString(" · ")
                    if (meta.isNotBlank()) {
                        Text(
                            meta,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    Text(msg.body, style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedMessage = null }) { Text("Close") }
            },
        )
    }

    if (showCompose) {
        val audienceOptions = when (portalRole) {
            "super_admin" -> listOf(
                "All Schools",
                "School Administrators",
                "Partner Agents",
                "All Parents & Staff",
            )
            "teacher" -> listOf(
                "Parents",
                "Students",
                "Academic Staff",
            )
            else -> listOf(
                "All Parents & Staff",
                "Academic Staff",
                "Parents",
                "Students",
            )
        }
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var audience by remember { mutableStateOf(audienceOptions.first()) }
        var audienceExpanded by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showCompose = false },
            title = { Text("Send announcement", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Subject") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    ExposedDropdownMenuBox(
                        expanded = audienceExpanded,
                        onExpandedChange = { audienceExpanded = !audienceExpanded },
                    ) {
                        OutlinedTextField(
                            value = audience,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Audience") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = audienceExpanded) },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth(),
                        )
                        ExposedDropdownMenu(
                            expanded = audienceExpanded,
                            onDismissRequest = { audienceExpanded = false },
                        ) {
                            audienceOptions.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option) },
                                    onClick = {
                                        audience = option
                                        audienceExpanded = false
                                    },
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Message") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (title.isNotBlank() && body.isNotBlank()) {
                        onPublish(title, body, audience)
                        showCompose = false
                    }
                }) { Text("Publish") }
            },
            dismissButton = {
                TextButton(onClick = { showCompose = false }) { Text("Cancel") }
            },
        )
    }
}
