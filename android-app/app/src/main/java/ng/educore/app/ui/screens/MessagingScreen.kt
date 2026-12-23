package ng.educore.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ng.educore.app.core.designsystem.components.EduCoreCard
import ng.educore.app.core.designsystem.components.HairlineListRow
import ng.educore.app.ui.AppUiState
import ng.educore.app.ui.portalRole

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessagingScreen(
    state: AppUiState,
    onPublish: (title: String, body: String, audience: String) -> Unit,
    onOpenChat: (() -> Unit)? = null,
) {
    var showCompose by remember { mutableStateOf(false) }
    var activeSection by remember { mutableStateOf("notices") }
    val portalRole = state.user?.portalRole().orEmpty()
    val canPublish = portalRole in listOf("super_admin", "admin", "teacher", "accountant", "admission_officer")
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
                        "Notices (${state.announcements.size})",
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
                            state.announcements.forEachIndexed { idx, msg ->
                                HairlineListRow(
                                    title = msg.title,
                                    subtitle = "${msg.body}\n${msg.author} · ${msg.audience} · ${msg.date}",
                                    showDivider = idx != state.announcements.lastIndex,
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
                                HairlineListRow(
                                    title = msg.subject,
                                    subtitle = if (meta.isNotBlank()) "${msg.body}\n$meta" else msg.body,
                                    trailingText = if (!msg.isRead) "New" else null,
                                    showDivider = idx != state.messages.lastIndex,
                                )
                            }
                        }
                    }
                }
            }
        }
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
