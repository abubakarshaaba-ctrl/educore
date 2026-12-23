package ng.educore.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ng.educore.app.core.designsystem.components.EduCoreCard
import ng.educore.app.core.designsystem.components.HairlineListRow
import ng.educore.app.core.designsystem.theme.ChampagneGold
import ng.educore.app.core.designsystem.theme.Emerald
import ng.educore.app.core.designsystem.theme.MidnightNavy
import ng.educore.app.core.designsystem.theme.PureWhite
import ng.educore.app.core.designsystem.theme.SoftBlue
import ng.educore.app.core.model.AnnouncementItem
import ng.educore.app.core.model.MessageItem
import ng.educore.app.ui.AppUiState
import ng.educore.app.ui.portalRole

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MessagingScreen(
    state: AppUiState,
    onPublish: (title: String, body: String, audience: String) -> Unit,
    onMarkNoticeRead: (AnnouncementItem) -> Unit = {},
    onMarkAllNoticesRead: () -> Unit = {},
    onMarkMessageRead: (MessageItem) -> Unit = {},
    onMarkAllMessagesRead: () -> Unit = {},
    onReplyMessage: (messageId: Int, body: String) -> Unit = { _, _ -> },
    onOpenChat: (() -> Unit)? = null,
) {
    var showCompose by remember { mutableStateOf(false) }
    var activeSection by remember { mutableStateOf("messages") }
    var selectedNotice by remember { mutableStateOf<AnnouncementItem?>(null) }
    var activeThreadId by remember { mutableStateOf<Int?>(null) }
    val portalRole = state.user?.portalRole().orEmpty()
    val canPublish = portalRole in listOf("super_admin", "admin", "teacher", "accountant", "admission_officer", "health_officer")
    val isAgent = portalRole == "agent"
    val unreadNotices = state.announcements.count { !it.isRead }
    val unreadMessages = state.messages.count { !it.isRead }

    val activeThread = remember(activeThreadId, state.messages) {
        activeThreadId?.let { id -> state.messages.find { it.id == id } }
    }

    if (isAgent) {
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
                Text("Announcements", style = MaterialTheme.typography.headlineSmall)
                if (unreadNotices > 0) {
                    TextButton(
                        onClick = onMarkAllNoticesRead,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Icon(Icons.Outlined.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Mark all read", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (state.announcements.isEmpty()) {
                    item {
                        EduCoreCard {
                            HairlineListRow(
                                "No announcements yet",
                                "Partner updates from EduCoreNG will appear here.",
                                showDivider = false,
                            )
                        }
                    }
                } else {
                    items(state.announcements.size) { idx ->
                        val notice = state.announcements[idx]
                        EduCoreCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Text(
                                        notice.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    )
                                    if (!notice.isRead) {
                                        Text(
                                            "New",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ChampagneGold,
                                        )
                                    }
                                }
                                if (notice.date.isNotBlank()) {
                                    Text(
                                        notice.date,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    notice.body,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (!notice.isRead) {
                                    TextButton(
                                        onClick = { onMarkNoticeRead(notice) },
                                        contentPadding = PaddingValues(0.dp),
                                    ) {
                                        Text("Mark as read", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        return
    }

    // Message thread detail view (matches live web Screenshot 3)
    if (activeThread != null) {
        var replyText by remember(activeThread.id) { mutableStateOf("") }
        fun appendSnippet(snippet: String) {
            replyText = if (replyText.isBlank()) snippet else "$replyText $snippet"
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clickable { activeThreadId = null }
                    .padding(vertical = 4.dp),
            ) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = "Back", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Messages", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }

            EduCoreCard {
                // Navy thread title header with gold bottom underline
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MidnightNavy)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            activeThread.subject,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                        )
                        Text(
                            activeThread.status.ifBlank { "Open" },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Emerald,
                        )
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(ChampagneGold))
                }

                // Opening message
                ThreadMessageBubble(
                    senderName = activeThread.senderName.ifBlank { "School Office" },
                    date = activeThread.date,
                    body = activeThread.body,
                    isMine = false,
                )

                // Replies
                activeThread.replies.forEach { reply ->
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    ThreadMessageBubble(
                        senderName = if (reply.isMine) "You" else reply.senderName.ifBlank { "Staff" },
                        date = reply.date,
                        body = reply.body,
                        isMine = reply.isMine,
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                // Rich formatting toolbar & composer
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    ) {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(
                                "B" to "**bold**",
                                "/" to "*italic*",
                                "H1" to "\n# ",
                                "H2" to "\n## ",
                                "H3" to "\n### ",
                                "• List" to "\n• ",
                                "1. List" to "\n1. ",
                                "Link" to "[text](https://)",
                            ).forEach { (label, snippet) ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.clickable { appendSnippet(snippet) },
                                ) {
                                    Text(
                                        label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (label == "B") FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        "Use H1/H2/H3 for section hierarchy. Formatting is preserved in EduCoreNG web and mobile messages.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { replyText = it },
                        placeholder = { Text("Type your reply...") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Button(
                        onClick = {
                            val clean = replyText.trim()
                            if (clean.isNotBlank()) {
                                onReplyMessage(activeThread.id, clean)
                                replyText = ""
                            }
                        },
                        enabled = replyText.isNotBlank() && !state.isReplyingMessage,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChampagneGold,
                            contentColor = MidnightNavy,
                        ),
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                    ) {
                        Text(
                            if (state.isReplyingMessage) "Sending…" else "Send Reply",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
        return
    }

    // Messages Conversations + Notices list view (matches live web Screenshot 4)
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Messages", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MidnightNavy,
                ) {
                    Text(
                        "${state.messages.size}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
            }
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

        // Segmented switcher between Messages (Conversations) and Notices (Announcements)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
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
                    if (activeSection == "messages") {
                        // Navy Conversations header with gold bottom underline
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MidnightNavy)
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                            ) {
                                Text(
                                    "Conversations",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = PureWhite,
                                )
                            }
                            Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(ChampagneGold))
                        }

                        if (state.messages.isEmpty()) {
                            HairlineListRow(
                                "No conversations yet",
                                "Direct messages and school inbox correspondence will appear here.",
                                showDivider = false,
                            )
                        } else {
                            state.messages.forEachIndexed { idx, msg ->
                                val initial = msg.senderName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "S"
                                val metaLine = listOfNotNull(
                                    msg.context.takeIf { it.isNotBlank() },
                                    msg.status.takeIf { it.isNotBlank() },
                                ).joinToString(" · ")
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            activeThreadId = msg.id
                                            onMarkMessageRead(msg)
                                        }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(if (!msg.isRead) ChampagneGold else MidnightNavy),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            initial,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (!msg.isRead) MidnightNavy else PureWhite,
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                msg.subject,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            if (!msg.isRead) {
                                                Text(
                                                    "New",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ChampagneGold,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                        }
                                        Text(
                                            msg.body,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (metaLine.isNotBlank()) {
                                            Text(
                                                metaLine,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        if (msg.date.isNotBlank()) {
                                            Text(
                                                msg.date.take(16),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                                if (idx != state.messages.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                                }
                            }
                        }
                    } else {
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

@Composable
private fun ThreadMessageBubble(
    senderName: String,
    date: String,
    body: String,
    isMine: Boolean,
) {
    val initial = senderName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "U"
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isMine) SoftBlue.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(if (isMine) MidnightNavy else ChampagneGold),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    initial,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isMine) PureWhite else MidnightNavy,
                )
            }
            Column {
                Text(senderName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                if (date.isNotBlank()) {
                    Text(
                        date.take(16),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Text(body, style = MaterialTheme.typography.bodyMedium)
    }
}
