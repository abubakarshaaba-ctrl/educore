package online.educoreng.educore.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalContext
import online.educoreng.educore.notification.SchoolPush
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import online.educoreng.educore.core.designsystem.theme.EduCoreColors
import online.educoreng.educore.core.model.ModuleDescriptor
import online.educoreng.educore.core.model.SessionSnapshot

@Composable
internal fun HomeWorkspaceHeader(
    workspace: String,
    onMenu: () -> Unit,
    actions: @Composable RowScope.() -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(
            Modifier.fillMaxWidth().windowInsetsPadding(
                WindowInsets.statusBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
            ),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    IconButton(onClick = onMenu) {
                        Icon(Icons.Default.Menu, contentDescription = "Open navigation menu")
                    }
                }
                Row(
                    Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column {
                        WorkspaceWordmark(MaterialTheme.colorScheme.onSurface)
                        Text(
                            workspace,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, content = actions)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
internal fun WorkspaceDrawer(
    session: SessionSnapshot,
    homeSelected: Boolean,
    inboxSelected: Boolean,
    profileSelected: Boolean,
    parentSelectedKey: String? = null,
    onInbox: (() -> Unit)?,
    onProfile: (() -> Unit)?,
    onFriendClockIn: (() -> Unit)?,
    onClose: () -> Unit,
    onHome: () -> Unit,
    onModule: (ModuleDescriptor) -> Unit,
    iconForModule: (ModuleDescriptor) -> ImageVector,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val recipient = SchoolPush.key(session)
    val alerts = remember(recipient) { mutableStateOf(SchoolPush.enabled(context, recipient)) }
    val changeAlerts: (Boolean) -> Unit = { enabled ->
        alerts.value = enabled
        SchoolPush.setEnabled(context, session, enabled)
        if (enabled && !androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            val settings = android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                android.net.Uri.parse("package:${context.packageName}"))
            runCatching { context.startActivity(settings) }
        }
    }
    if (ShellNavigationPolicy.isParent(session)) {
        ParentWorkspaceDrawer(
            session = session,
            selectedKey = parentSelectedKey,
            onHome = onHome,
            onInbox = onInbox,
            onModule = onModule,
            onClose = onClose,
            notificationsEnabled = alerts.value,
            onNotificationsChanged = changeAlerts,
            onSignOut = onSignOut,
        )
        return
    }
    val drawerText = Color(0xFFF3F6FC)
    val drawerLine = Color(0xFF36506B)
    val itemColors = NavigationDrawerItemDefaults.colors(
        selectedContainerColor = Color(0xFF1C3855),
        selectedIconColor = EduCoreColors.Gold400,
        selectedTextColor = Color.White,
        unselectedIconColor = drawerText,
        unselectedTextColor = drawerText,
    )
    ModalDrawerSheet(
        modifier = Modifier.width((LocalConfiguration.current.screenWidthDp * 0.86f).coerceAtMost(340f).dp),
        drawerContainerColor = EduCoreColors.Navy900,
        drawerContentColor = drawerText,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(shape = MaterialTheme.shapes.large, color = EduCoreColors.Navy900) {
                Column(
                    Modifier.fillMaxWidth()
                        .padding(start = 16.dp, top = 8.dp, end = 8.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            WorkspaceWordmark(Color.White)
                            session.school.name?.takeIf(String::isNotBlank)?.let { school ->
                                Text(school, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        IconButton(onClick = onClose) {
                            Icon(Icons.Default.Close, "Close navigation menu", tint = Color.White)
                        }
                    }
                    HorizontalDivider(Modifier.padding(end = 8.dp), color = Color.White.copy(alpha = 0.24f))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            Modifier.size(38.dp).background(EduCoreColors.Gold400, MaterialTheme.shapes.small),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Default.Person, null, tint = EduCoreColors.Navy900)
                        }
                        Column {
                            Text(session.user.name, color = Color.White, style = MaterialTheme.typography.titleMedium)
                            Text(session.user.roleLabel, color = EduCoreColors.Gold100, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            NavigationDrawerItem(
                label = { Text("Home") },
                icon = { Icon(Icons.Default.Home, null) },
                selected = homeSelected,
                onClick = onHome,
                colors = itemColors,
            )
            onFriendClockIn?.let { open ->
                NavigationDrawerItem(
                    label = { Text("Clock in for a friend") },
                    icon = { Icon(online.educoreng.educore.core.designsystem.icon.EduCoreIcons.Attendance, null) },
                    selected = false,
                    onClick = open,
                    colors = itemColors,
                )
            }
            ShellNavigationPolicy.groupedModules(session).forEach { (group, modules) ->
                val links = modules.filterNot {
                    it.key in ShellNavigationPolicy.staffAttendanceKeys ||
                        (onInbox != null && it.key in NativeRoute.COMMUNICATION_MODULES && it.key !in NativeRoute.CALENDAR_MODULES) ||
                        (onProfile != null && it.key in setOf("profile", "settings"))
                }
                val inbox = onInbox.takeIf { group == ModuleGroup.COMMUNICATION }
                val profile = onProfile.takeIf { group == ModuleGroup.ACCOUNT }
                if (links.isNotEmpty() || inbox != null || profile != null) {
                    HorizontalDivider(color = drawerLine)
                    Text(
                        group.label,
                        modifier = Modifier.padding(start = 14.dp, top = 6.dp),
                        color = Color(0xFFB7C7DA),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    if (inbox != null) {
                        NavigationDrawerItem(
                            label = { Text("Inbox") },
                            icon = { Icon(online.educoreng.educore.core.designsystem.icon.EduCoreIcons.Notices, null) },
                            selected = inboxSelected,
                            onClick = inbox,
                            colors = itemColors,
                        )
                    }
                    if (profile != null) {
                        NavigationDrawerItem(
                            label = { Text("Profile") },
                            icon = { Icon(Icons.Default.Person, null) },
                            selected = profileSelected,
                            onClick = profile,
                            colors = itemColors,
                        )
                    }
                    links.forEach { module ->
                        NavigationDrawerItem(
                            label = { Text(when {
                                module.key == "parent.dashboard" -> "Child overview"
                                module.key == "parent.fees" -> "Fees & receipts"
                                module.key in NativeRoute.CALENDAR_MODULES -> "School calendar"
                                else -> module.title
                            }) },
                            icon = { Icon(iconForModule(module), null) },
                            selected = false,
                            onClick = { onModule(module) },
                            colors = itemColors,
                        )
                    }
                }
            }
            HorizontalDivider(color = drawerLine)
            NavigationDrawerItem(
                label = { Text("School notifications") },
                badge = { androidx.compose.material3.Switch(checked = alerts.value, onCheckedChange = null) },
                selected = false,
                onClick = { changeAlerts(!alerts.value) },
                colors = itemColors,
            )
            NavigationDrawerItem(
                label = { Text("Sign out") },
                icon = { Icon(Icons.AutoMirrored.Filled.Logout, null) },
                selected = false,
                onClick = onSignOut,
                colors = itemColors,
            )
        }
    }
}

@Composable
private fun WorkspaceWordmark(foreground: Color) {
    val style = MaterialTheme.typography.titleLarge
    val gold = if (foreground.luminance() > 0.5f) EduCoreColors.Gold400 else EduCoreColors.Warning700
    Text(
        text = androidx.compose.ui.text.buildAnnotatedString {
            append("Edu")
            pushStyle(androidx.compose.ui.text.SpanStyle(color = gold))
            append("Core")
            pop()
        },
        color = foreground,
        style = style,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
