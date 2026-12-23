package ng.educore.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import ng.educore.app.core.designsystem.components.EduCoreCard
import ng.educore.app.core.designsystem.theme.ChampagneGold
import ng.educore.app.core.model.NotificationItem
import ng.educore.app.core.notifications.NotificationHelper
import ng.educore.app.ui.AppUiState
import ng.educore.app.ui.portalRole

private fun channelLabel(channelId: String): String = when (channelId) {
    NotificationHelper.CHANNEL_ATTENDANCE -> "Attendance"
    NotificationHelper.CHANNEL_SCORES -> "Results"
    NotificationHelper.CHANNEL_FEES -> "Fees"
    NotificationHelper.CHANNEL_ADMISSIONS -> "Admissions"
    NotificationHelper.CHANNEL_AGENT -> "Agent"
    NotificationHelper.CHANNEL_AGENT_CHAT -> "Agent Chat"
    else -> "Notices"
}

private fun formatShortDate(iso: String): String {
    if (iso.length >= 16) {
        return "${iso.substring(0, 10)} · ${iso.substring(11, 16)}"
    }
    return iso.ifBlank { "Just now" }
}

@Composable
fun NotificationsScreen(
    state: AppUiState,
    onOpenNotification: (NotificationItem) -> Unit,
    onMarkAllRead: () -> Unit,
) {
    val activeRole = state.user?.portalRole().orEmpty()
    val visibleNotifications = state.notifications.filter {
        NotificationHelper.isChannelAllowedForRole(activeRole, it.channel)
    }
    val visibleUnread = visibleNotifications.count { !it.read }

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
                Text("Notifications", style = MaterialTheme.typography.titleLarge)
                Text(
                    if (visibleUnread > 0) "$visibleUnread unread update(s)" else "All caught up",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (visibleUnread > 0) {
                TextButton(onClick = onMarkAllRead) {
                    Text("Mark all read", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        if (visibleNotifications.isEmpty()) {
            EduCoreCard {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "No notifications for your account yet. Relevant updates will appear here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            EduCoreCard {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    itemsIndexed(visibleNotifications, key = { _, item -> item.id }) { index, item ->
                        if (index > 0) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (!item.read) MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)
                                    else MaterialTheme.colorScheme.surface
                                )
                                .clickable { onOpenNotification(item) }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 6.dp)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (!item.read) ChampagneGold
                                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                    )
                            )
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
                                        channelLabel(item.channel),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (!item.read) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        formatShortDate(item.created_at),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(item.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    item.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
