package ng.educore.app.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ng.educore.app.core.designsystem.components.EduCoreCard
import ng.educore.app.core.designsystem.components.ExecutiveIconBox
import ng.educore.app.core.designsystem.components.HairlineListRow
import ng.educore.app.core.designsystem.components.SectionHeader
import ng.educore.app.core.designsystem.components.SegmentedTabBar
import ng.educore.app.core.designsystem.components.StatusChipBadge
import ng.educore.app.core.designsystem.components.formatHumanDateTime
import ng.educore.app.core.designsystem.components.stripMarkdownText
import ng.educore.app.core.designsystem.theme.ChampagneGold
import ng.educore.app.core.designsystem.theme.Emerald
import ng.educore.app.core.designsystem.theme.MidnightNavy
import ng.educore.app.core.designsystem.theme.PureWhite
import ng.educore.app.core.designsystem.theme.SoftBlue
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
    onReplyMessage: (messageId: Int, body: String) -> Unit = { _, _ -> },
    onOpenChat: (() -> Unit)? = null,
    initialSection: String = "messages",
) {
    var showCompose by remember { mutableStateOf(false) }
    var activeSection by remember(initialSection) { mutableStateOf(initialSection) }
    var selectedNotice by remember { mutableStateOf<AnnouncementItem?>(null) }
    var activeThreadId by remember { mutableStateOf<Int?>(null) }
    val portalRole = state.user?.portalRole().orEmpty()
    val canPublish = portalRole in listOf("super_admin", "admin", "teacher", "accountant", "admission_officer", "health_officer")
    val isAgent = portalRole == "agent"
    val directMessages = remember(state.messages) {
        state.messages.filter { m ->
            val subj = m.subject.lowercase()
            subj != "staff room" && !subj.contains("staff group chat")
        }
    }
    val unreadNotices = state.announcements.count { !it.isRead }
    val unreadMessages = directMessages.count { !it.isRead }

    val activeThread = remember(activeThreadId, directMessages) {
        activeThreadId?.let { id -> directMessages.find { it.id == id } }
    }

    if (isAgent) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SectionHeader(
                title = "Announcements",
                actionLabel = if (unreadNotices > 0) "Mark all read" else null,
                onActionClick = onMarkAllNoticesRead,
            )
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
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    )
                                    if (!notice.isRead) {
                                        StatusChipBadge(text = "New", color = ChampagneGold)
                                    }
                                }
                                if (notice.date.isNotBlank()) {
                                    Text(
                                        formatHumanDateTime(notice.date, includeTime = false),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    stripMarkdownText(notice.body),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (!notice.isRead) {
                                    TextButton(
                                        onClick = { onMarkNoticeRead(notice) },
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

    if (activeThread != null) {
        BackHandler {
            activeThreadId = null
        }

        var replyText by remember(activeThread.id) { mutableStateOf("") }

        Column(modifier = Modifier.fillMaxSize()) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ExecutiveIconBox(
                        icon = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back to messages",
                        onClick = { activeThreadId = null },
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            activeThread.subject,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            activeThread.senderName.ifBlank { "School Office" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    StatusChipBadge(
                        text = activeThread.status.ifBlank { "Open" },
                        color = Emerald,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ThreadMessageBubble(
                    senderName = activeThread.senderName.ifBlank { "School Office" },
                    date = activeThread.date,
                    body = stripMarkdownText(activeThread.body),
                    isMine = false,
                )

                activeThread.replies.forEach { reply ->
                    val myName = state.user?.name?.trim().orEmpty()
                    val displaySender = if (reply.isMine) {
                        reply.senderName.trim().ifBlank { myName }.takeIf { it.isNotBlank() }?.let { "$it (You)" } ?: "You"
                    } else {
                        reply.senderName.trim().ifBlank { activeThread.senderName.ifBlank { "Staff" } }
                    }
                    ThreadMessageBubble(
                        senderName = displaySender,
                        date = reply.date,
                        body = stripMarkdownText(reply.body),
                        isMine = reply.isMine,
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { replyText = it },
                        placeholder = { Text("Write a reply...") },
                        minLines = 1,
                        maxLines = 4,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("inbox_reply_input"),
                    )
                    FilledIconButton(
                        onClick = {
                            val clean = replyText.trim()
                            if (clean.isNotBlank()) {
                                onReplyMessage(activeThread.id, clean)
                                replyText = ""
                            }
                        },
                        enabled = replyText.isNotBlank() && !state.isReplyingMessage,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MidnightNavy,
                            contentColor = PureWhite,
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("inbox_reply_send_button"),
                    ) {
                        if (state.isReplyingMessage) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = PureWhite,
                            )
                        } else {
                            Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = "Send reply")
                        }
                    }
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
                Text(
                    if (activeSection == "notices") "Notices" else "Messages",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                val summarySub = when {
                    activeSection == "notices" -> if (unreadNotices > 0) "$unreadNotices unread notice(s)" else "${state.announcements.size} school notice(s)"
                    unreadMessages > 0 -> "$unreadMessages unread message(s)"
                    portalRole == "parent" -> "Direct with School Admin & Form Teacher"
                    else -> "${directMessages.size} parent & school conversation(s)"
                }
                Text(
                    summarySub,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (onOpenChat != null) {
                    ExecutiveIconBox(
                        icon = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = if (portalRole == "super_admin" || portalRole == "agent") "Partner chat" else "Staff group chat",
                        badgeCount = state.chatUnreadCount,
                        onClick = onOpenChat,
                    )
                }
                if (canPublish && activeSection == "notices") {
                    Button(
                        onClick = { showCompose = true },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MidnightNavy,
                            contentColor = PureWhite,
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("inbox_new_button"),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Notice", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        val isSchoolStaff = portalRole in listOf("admin", "teacher", "accountant", "admission_officer", "health_officer", "staff")
        if (isSchoolStaff && onOpenChat != null) {
            Surface(
                onClick = onOpenChat,
                shape = RoundedCornerShape(14.dp),
                color = MidnightNavy,
                border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("inbox_staff_chat_room_card"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(ChampagneGold),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, tint = MidnightNavy, modifier = Modifier.size(20.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "School Staff Chat Room",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                        )
                        Text(
                            "Staff-only group chat · Separate from parent messages & notices",
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite.copy(alpha = 0.80f),
                        )
                    }
                    Icon(
                        Icons.Outlined.Add,
                        contentDescription = "Open room",
                        tint = ChampagneGold,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        SegmentedTabBar(
            options = listOf(
                "messages" to if (unreadMessages > 0) "Messages ($unreadMessages)" else "Messages",
                "notices" to if (unreadNotices > 0) "Notices ($unreadNotices)" else "Notices",
            ),
            selectedKey = activeSection,
            onSelect = { activeSection = it },
        )

        SectionHeader(
            title = if (activeSection == "messages") "Conversations" else "School notices",
            actionLabel = if ((activeSection == "notices" && unreadNotices > 0) || (activeSection == "messages" && unreadMessages > 0)) {
                "Mark all read"
            } else null,
            onActionClick = {
                if (activeSection == "notices") onMarkAllNoticesRead() else onMarkAllMessagesRead()
            },
        )

        LazyColumn(modifier = Modifier.weight(1f)) {
            item {
                EduCoreCard {
                    if (activeSection == "messages") {
                        if (directMessages.isEmpty()) {
                            HairlineListRow(
                                "No conversations yet",
                                if (portalRole == "parent") {
                                    "Direct messages between you, the School Admin, and your child's Form Teacher appear here."
                                } else {
                                    "Direct parent and school correspondence appears here (separate from staff group chat & notices)."
                                },
                                showDivider = false,
                            )
                        } else {
                            directMessages.forEachIndexed { idx, msg ->
                                val cleanSubject = stripMarkdownText(msg.subject).ifBlank { "Message" }
                                val cleanBody = stripMarkdownText(msg.body).ifBlank { "Tap to view message" }
                                val senderDisplayName = msg.senderName.trim().ifBlank { "School Office" }
                                val initial = senderDisplayName.firstOrNull()?.uppercaseChar()?.toString() ?: "S"
                                val formattedDate = formatHumanDateTime(msg.date, includeTime = true)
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
                                            .background(if (!msg.isRead) SoftBlue else MaterialTheme.colorScheme.surfaceVariant),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            initial,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MidnightNavy,
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                cleanSubject,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f).padding(end = 8.dp),
                                            )
                                            if (formattedDate.isNotBlank()) {
                                                Text(
                                                    formattedDate,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (!msg.isRead) ChampagneGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    fontWeight = if (!msg.isRead) FontWeight.SemiBold else FontWeight.Normal,
                                                )
                                            }
                                        }
                                        Text(
                                            cleanBody,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            val senderMeta = listOfNotNull(
                                                senderDisplayName.takeIf { it.isNotBlank() },
                                                msg.context.takeIf { it.isNotBlank() },
                                            ).joinToString(" · ")
                                            Text(
                                                senderMeta.ifBlank { msg.status.ifBlank { "Open" } },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                    }
                                }

                                if (idx != directMessages.lastIndex) {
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
                                val preview = stripMarkdownText(notice.body).take(110).let {
                                    if (notice.body.length > 110) "$it…" else it
                                }
                                val dateStr = formatHumanDateTime(notice.date, includeTime = false)
                                HairlineListRow(
                                    title = notice.title,
                                    subtitle = "$preview\n${notice.author} · ${notice.audience}${if (dateStr.isNotBlank()) " · $dateStr" else ""}",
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
                        "${notice.author} · ${notice.audience} · ${formatHumanDateTime(notice.date, includeTime = false)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    Text(stripMarkdownText(notice.body), style = MaterialTheme.typography.bodyMedium)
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
    val formattedDate = formatHumanDateTime(date)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isMine) 16.dp else 4.dp,
                bottomEnd = if (isMine) 4.dp else 16.dp,
            ),
            color = if (isMine) SoftBlue.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                1.dp,
                if (isMine) MidnightNavy.copy(alpha = 0.16f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
            ),
            modifier = Modifier.widthIn(max = 310.dp),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(if (isMine) MidnightNavy else ChampagneGold),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            initial,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isMine) PureWhite else MidnightNavy,
                        )
                    }
                    Column {
                        Text(senderName, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        if (formattedDate.isNotBlank()) {
                            Text(
                                formattedDate,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                Text(body, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
