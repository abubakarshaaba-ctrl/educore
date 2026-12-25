package ng.educore.app.ui.screens

import android.content.Context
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ng.educore.app.core.designsystem.components.EduCoreCard
import ng.educore.app.core.designsystem.components.ExecutiveIconBox
import ng.educore.app.core.designsystem.components.HairlineListRow
import ng.educore.app.core.designsystem.components.SectionHeader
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
import ng.educore.app.core.model.MessageRecipientItem
import ng.educore.app.core.model.isAgentRecipient
import ng.educore.app.core.model.isParentRecipient
import ng.educore.app.core.model.isStaffGroupChannel
import ng.educore.app.core.model.isStaffDirectThreadForAdmin
import ng.educore.app.core.model.isStaffRoomThread
import ng.educore.app.core.model.isSuperAdminRecipient
import ng.educore.app.core.model.isSupportThread
import ng.educore.app.ui.AppUiState
import ng.educore.app.ui.DirectMessagePrefill
import ng.educore.app.ui.portalRole

private fun queryUriFileName(context: Context, uri: Uri): String {
    var name = "Selected attachment"
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) {
            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0) name = c.getString(idx)?.takeIf { it.isNotBlank() } ?: name
        }
    }
    return name
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessagingScreen(
    state: AppUiState,
    onPublish: (title: String, body: String, audience: String) -> Unit,
    onMarkNoticeRead: (AnnouncementItem) -> Unit = {},
    onMarkAllNoticesRead: () -> Unit = {},
    onMarkMessageRead: (MessageItem) -> Unit = {},
    onMarkAllMessagesRead: () -> Unit = {},
    onReplyMessage: (messageId: Int, body: String, onSuccess: () -> Unit) -> Unit = { _, _, _ -> },
    onSendReplyAttachment: (messageId: Int, body: String, fileUri: Uri, onSuccess: () -> Unit) -> Unit = { _, _, _, _ -> },
    onSendDirectMessage: (recipientId: Int, subject: String, body: String, onSuccess: () -> Unit) -> Unit = { _, _, _, _ -> },
    onSendDirectAttachment: (recipientId: Int, subject: String, body: String, fileUri: Uri, onSuccess: () -> Unit) -> Unit = { _, _, _, _, _ -> },
    onLoadRecipients: () -> Unit = {},
    onOpenChat: (() -> Unit)? = null,
    initialSection: String = "messages",
    initialThreadId: Int? = null,
    initialNoticeId: Int? = null,
    onConsumeInitialSelection: () -> Unit = {},
    initialDirectMessagePrefill: DirectMessagePrefill? = null,
    onConsumeDirectMessagePrefill: () -> Unit = {},
) {
    val context = LocalContext.current
    var showCompose by remember { mutableStateOf(false) }
    var showComposeMessage by remember { mutableStateOf(false) }
    var composePrefill by remember { mutableStateOf<DirectMessagePrefill?>(null) }
    var selectedNotice by remember { mutableStateOf<AnnouncementItem?>(null) }
    var activeThreadId by remember { mutableStateOf<Int?>(null) }
    val isNoticesMode = initialSection == "notices"
    val portalRole = state.user?.portalRole().orEmpty()
    val canPublish = portalRole in listOf("super_admin", "admin", "teacher", "accountant", "admission_officer", "health_officer")
    val isAgent = portalRole == "agent"
    val darkTheme = MaterialTheme.colorScheme.primary == ChampagneGold
    val directMessages = remember(state.messages, portalRole) {
        state.messages.filter { msg ->
            !msg.isStaffRoomThread() && (portalRole != "admin" || !msg.isStaffDirectThreadForAdmin())
        }
    }
    val unreadNotices = state.announcements.count { !it.isRead }
    val unreadMessages = directMessages.count { !it.isRead }

    LaunchedEffect(initialThreadId, directMessages) {
        val targetId = initialThreadId ?: return@LaunchedEffect
        val match = directMessages.find { it.id == targetId }
        activeThreadId = targetId
        if (match != null && !match.isRead) {
            onMarkMessageRead(match)
        }
        onConsumeInitialSelection()
    }

    LaunchedEffect(initialNoticeId, state.announcements) {
        val targetNoticeId = initialNoticeId ?: return@LaunchedEffect
        val match = state.announcements.find { it.id == targetNoticeId }
        if (match != null) {
            selectedNotice = match.copy(isRead = true)
            if (!match.isRead) {
                onMarkNoticeRead(match)
            }
        }
        onConsumeInitialSelection()
    }

    LaunchedEffect(initialDirectMessagePrefill) {
        val prefill = initialDirectMessagePrefill ?: return@LaunchedEffect
        composePrefill = prefill
        activeThreadId = null
        showComposeMessage = true
        if (state.messageRecipients.isEmpty()) {
            onLoadRecipients()
        }
        onConsumeDirectMessagePrefill()
    }

    val activeThread = remember(activeThreadId, directMessages) {
        if (isNoticesMode) null else activeThreadId?.let { id -> directMessages.find { it.id == id } }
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
        var pendingReplyUri by remember(activeThread.id) { mutableStateOf<Uri?>(null) }
        var pendingReplyName by remember(activeThread.id) { mutableStateOf("") }
        val replyFilePicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument(),
        ) { uri ->
            if (uri != null) {
                pendingReplyUri = uri
                pendingReplyName = queryUriFileName(context, uri)
            }
        }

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

            val threadListState = rememberLazyListState()
            LaunchedEffect(activeThread.id, activeThread.replies.size) {
                if (activeThread.replies.isNotEmpty()) {
                    threadListState.animateScrollToItem(activeThread.replies.size)
                }
            }

            val myId = state.user?.id ?: 0
            val myName = state.user?.name?.trim().orEmpty()
            val rootIsMine = activeThread.isMine ||
                (myId > 0 && activeThread.senderId == myId) ||
                (myName.isNotBlank() && activeThread.senderName.equals(myName, ignoreCase = true))
            val rootSender = if (rootIsMine) {
                activeThread.senderName.trim().ifBlank { myName }
                    .takeIf { it.isNotBlank() && !it.equals("You", ignoreCase = true) }
                    ?.let { "$it (You)" } ?: "You"
            } else {
                activeThread.senderName.ifBlank { "School Office" }
            }

            LazyColumn(
                state = threadListState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "root_${activeThread.id}") {
                    ThreadMessageBubble(
                        senderName = rootSender,
                        date = activeThread.date,
                        body = stripMarkdownText(activeThread.body),
                        isMine = rootIsMine,
                        darkTheme = darkTheme,
                        attachmentUrl = activeThread.attachmentUrl,
                        attachmentName = activeThread.attachmentName,
                        attachmentType = activeThread.attachmentType,
                    )
                }

                itemsIndexed(activeThread.replies, key = { idx, reply -> "${reply.id}_$idx" }) { _, reply ->
                    val replyIsMine = reply.isMine ||
                        (myName.isNotBlank() && reply.senderName.equals(myName, ignoreCase = true))
                    val displaySender = if (replyIsMine) {
                        reply.senderName.trim().ifBlank { myName }
                            .takeIf { it.isNotBlank() && !it.equals("You", ignoreCase = true) }
                            ?.let { "$it (You)" } ?: "You"
                    } else {
                        reply.senderName.trim().ifBlank { activeThread.senderName.ifBlank { "Staff" } }
                    }
                    ThreadMessageBubble(
                        senderName = displaySender,
                        date = reply.date,
                        body = stripMarkdownText(reply.body),
                        isMine = replyIsMine,
                        darkTheme = darkTheme,
                        attachmentUrl = reply.attachmentUrl,
                        attachmentName = reply.attachmentName,
                        attachmentType = reply.attachmentType,
                    )
                }
            }

            if (pendingReplyUri != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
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
                            Text(pendingReplyName, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(
                            onClick = {
                                pendingReplyUri = null
                                pendingReplyName = ""
                            },
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = "Remove attachment", modifier = Modifier.size(18.dp))
                        }
                    }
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
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(
                        onClick = { replyFilePicker.launch(arrayOf("*/*")) },
                        enabled = !state.isReplyingMessage,
                        modifier = Modifier.testTag("inbox_reply_attach_button"),
                    ) {
                        Icon(Icons.Outlined.AttachFile, contentDescription = "Attach file")
                    }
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
                            val attach = pendingReplyUri
                            if (attach != null) {
                                onSendReplyAttachment(activeThread.id, clean, attach) {
                                    replyText = ""
                                    pendingReplyUri = null
                                    pendingReplyName = ""
                                }
                            } else if (clean.isNotBlank()) {
                                onReplyMessage(activeThread.id, clean) {
                                    replyText = ""
                                }
                            }
                        },
                        enabled = (replyText.isNotBlank() || pendingReplyUri != null) && !state.isReplyingMessage,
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
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    when {
                        isNoticesMode && portalRole == "super_admin" -> "Platform Broadcasts"
                        isNoticesMode -> "Notices"
                        portalRole == "super_admin" -> "Support Inbox"
                        else -> "Messages"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                val summarySub = when {
                    isNoticesMode && portalRole == "super_admin" ->
                        if (unreadNotices > 0) "$unreadNotices unread broadcast(s)" else "${state.announcements.size} platform broadcast(s)"
                    isNoticesMode ->
                        if (unreadNotices > 0) "$unreadNotices unread notice(s)" else "${state.announcements.size} school notice(s)"
                    unreadMessages > 0 -> "$unreadMessages unread conversation(s)"
                    portalRole == "super_admin" -> "Support communication with school administrators"
                    portalRole == "admin" -> "Direct with parents & Super Admin support"
                    portalRole == "parent" -> "Direct with School Admin & Form Teacher"
                    else -> "Direct communication with parents & school office"
                }
                Text(
                    summarySub,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!isNoticesMode) {
                    Button(
                        onClick = {
                            onLoadRecipients()
                            showComposeMessage = true
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MidnightNavy,
                            contentColor = PureWhite,
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("inbox_compose_message_button"),
                    ) {
                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Message", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    }
                } else if (canPublish) {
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
                        Text(
                            if (portalRole == "super_admin") "Broadcast" else "Notice",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        SectionHeader(
            title = when {
                !isNoticesMode && portalRole == "super_admin" -> "School support threads"
                !isNoticesMode -> "Inbox conversations"
                portalRole == "super_admin" -> "Broadcast history"
                else -> "School notices"
            },
            actionLabel = if ((isNoticesMode && unreadNotices > 0) || (!isNoticesMode && unreadMessages > 0)) {
                "Mark all read"
            } else null,
            onActionClick = {
                if (isNoticesMode) onMarkAllNoticesRead() else onMarkAllMessagesRead()
            },
        )

        LazyColumn(modifier = Modifier.weight(1f)) {
            item {
                EduCoreCard {
                    if (!isNoticesMode) {
                        if (directMessages.isEmpty()) {
                            HairlineListRow(
                                "No conversations yet",
                                when (portalRole) {
                                    "super_admin" -> "Support threads between School Administrators and Super Admin appear here."
                                    "parent" -> "Direct messages between you, the School Admin, and your child's Form Teacher appear here."
                                    else -> "Direct parent communication and Super Admin support threads appear here."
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
                                            color = if (!msg.isRead) MidnightNavy else MaterialTheme.colorScheme.onSurfaceVariant,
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
                                                if (msg.isSupportThread()) "Support" else null,
                                                msg.context.takeIf { it.isNotBlank() && !it.equals("support", true) },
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

    if (showComposeMessage) {
        var recipientQuery by remember(composePrefill) { mutableStateOf(composePrefill?.recipientHint.orEmpty()) }
        var selectedRecipient by remember(composePrefill) { mutableStateOf<MessageRecipientItem?>(null) }
        var subject by remember(composePrefill) { mutableStateOf(composePrefill?.subject.orEmpty()) }
        var body by remember(composePrefill) { mutableStateOf(composePrefill?.body.orEmpty()) }
        var pendingComposeUri by remember(composePrefill) { mutableStateOf<Uri?>(null) }
        var pendingComposeName by remember(composePrefill) { mutableStateOf("") }
        val composeFilePicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument(),
        ) { uri ->
            if (uri != null) {
                pendingComposeUri = uri
                pendingComposeName = queryUriFileName(context, uri)
            }
        }

        LaunchedEffect(state.messageRecipients, composePrefill) {
            val hint = composePrefill?.recipientHint?.trim()?.lowercase().orEmpty()
            if (selectedRecipient == null && hint.isNotEmpty() && state.messageRecipients.isNotEmpty()) {
                selectedRecipient = state.messageRecipients.firstOrNull {
                    it.name.lowercase().contains(hint) || hint.contains(it.name.lowercase())
                }
            }
        }

        val scopedRecipients = remember(state.messageRecipients, portalRole) {
            when (portalRole) {
                "super_admin" -> state.messageRecipients.filterNot {
                    it.isAgentRecipient() || it.isStaffGroupChannel()
                }
                "admin" -> state.messageRecipients.filter {
                    it.isParentRecipient() || it.isSuperAdminRecipient()
                }
                else -> state.messageRecipients.filterNot { it.isStaffGroupChannel() }
            }
        }
        val filteredRecipients = remember(scopedRecipients, recipientQuery) {
            val q = recipientQuery.trim().lowercase()
            if (q.isEmpty()) scopedRecipients
            else scopedRecipients.filter {
                "${it.name} ${it.role} ${it.portal} ${it.email}".lowercase().contains(q)
            }
        }

        AlertDialog(
            onDismissRequest = {
                if (!state.isSendingMessage) {
                    showComposeMessage = false
                    composePrefill = null
                }
            },
            title = { Text("New Direct Message", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (portalRole == "admin") {
                        Text(
                            "Parents & Super Admin support only · Use Staff Chat Room to message staff.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    OutlinedTextField(
                        value = recipientQuery,
                        onValueChange = { recipientQuery = it },
                        label = { Text("Search recipient") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("compose_recipient_search"),
                    )
                    if (state.messageRecipients.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                "Loading recipients or no school contacts available yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 165.dp),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (filteredRecipients.isEmpty()) {
                                    Text(
                                        if (portalRole == "admin" && recipientQuery.isBlank()) {
                                            "No parent or support recipients available. Use Staff Chat Room to message staff."
                                        } else {
                                            "No matching recipient found."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(10.dp),
                                    )
                                } else {
                                    filteredRecipients.take(25).forEach { rec ->
                                        val isSelected = selectedRecipient?.id == rec.id
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isSelected) SoftBlue.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface,
                                            border = if (isSelected) BorderStroke(1.2.dp, MidnightNavy) else null,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 48.dp)
                                                .clickable { selectedRecipient = rec },
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        rec.name.ifBlank { "User #${rec.id}" },
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    val roleLine = listOfNotNull(
                                                        rec.role.replace('_', ' ').replaceFirstChar { it.uppercase() }.takeIf { it.isNotBlank() },
                                                        rec.email.takeIf { it.isNotBlank() },
                                                    ).joinToString(" · ")
                                                    if (roleLine.isNotBlank()) {
                                                        Text(
                                                            roleLine,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                }
                                                if (isSelected) {
                                                    Text(
                                                        "Selected",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MidnightNavy,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text("Subject") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("compose_message_subject"),
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Message") },
                        minLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("compose_message_body"),
                    )
                    if (pendingComposeUri != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Outlined.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text(pendingComposeName, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(
                                    onClick = {
                                        pendingComposeUri = null
                                        pendingComposeName = ""
                                    },
                                ) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Remove attachment", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = { composeFilePicker.launch(arrayOf("*/*")) },
                            enabled = !state.isSendingMessage,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("compose_message_attach_button"),
                        ) {
                            Icon(Icons.Outlined.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Attach file (PDF, image, document)")
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val rec = selectedRecipient ?: return@Button
                        val attach = pendingComposeUri
                        if (attach != null) {
                            onSendDirectAttachment(rec.id, subject, body, attach) {
                                showComposeMessage = false
                                composePrefill = null
                                pendingComposeUri = null
                                pendingComposeName = ""
                            }
                        } else {
                            onSendDirectMessage(rec.id, subject, body) {
                                showComposeMessage = false
                                composePrefill = null
                            }
                        }
                    },
                    enabled = selectedRecipient != null && subject.isNotBlank() && (body.isNotBlank() || pendingComposeUri != null) && !state.isSendingMessage,
                    colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("compose_message_send_button"),
                ) {
                    if (state.isSendingMessage) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = PureWhite)
                        Spacer(Modifier.width(6.dp))
                        Text("Sending…")
                    } else {
                        Text("Send")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showComposeMessage = false
                        composePrefill = null
                    },
                    enabled = !state.isSendingMessage,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) { Text("Cancel") }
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
    darkTheme: Boolean,
    attachmentUrl: String = "",
    attachmentName: String = "",
    attachmentType: String = "",
) {
    val context = LocalContext.current
    val initial = senderName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "U"
    val formattedDate = formatHumanDateTime(date)
    val bubbleBg = if (isMine) {
        if (darkTheme) MidnightNavy else SoftBlue.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val bubbleBorder = if (isMine) {
        if (darkTheme) ChampagneGold.copy(alpha = 0.28f) else MidnightNavy.copy(alpha = 0.16f)
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
    }
    val bubbleFg = if (isMine && darkTheme) PureWhite else MaterialTheme.colorScheme.onSurface
    val metaFg = if (isMine && darkTheme) PureWhite.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant
    val avatarBg = if (isMine && !darkTheme) MidnightNavy else ChampagneGold
    val avatarFg = if (isMine && !darkTheme) PureWhite else MidnightNavy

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
            color = bubbleBg,
            border = BorderStroke(1.dp, bubbleBorder),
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
                            .background(avatarBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            initial,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = avatarFg,
                        )
                    }
                    Column {
                        Text(
                            senderName,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isMine && darkTheme) ChampagneGold else bubbleFg,
                        )
                        if (formattedDate.isNotBlank()) {
                            Text(
                                formattedDate,
                                style = MaterialTheme.typography.labelSmall,
                                color = metaFg,
                            )
                        }
                    }
                }
                if (attachmentUrl.isNotBlank()) {
                    val isAudio = attachmentType.startsWith("audio/") ||
                        attachmentName.lowercase().endsWith(".ogg") ||
                        attachmentName.lowercase().endsWith(".mp3") ||
                        attachmentName.lowercase().endsWith(".m4a")
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.clickable {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(attachmentUrl))
                                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                )
                            }
                        },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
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
                                attachmentName.ifBlank { "Open attachment" },
                                style = MaterialTheme.typography.labelMedium,
                                color = bubbleFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                if (body.isNotBlank()) {
                    Text(body, style = MaterialTheme.typography.bodyMedium, color = bubbleFg)
                }
            }
        }
    }
}
