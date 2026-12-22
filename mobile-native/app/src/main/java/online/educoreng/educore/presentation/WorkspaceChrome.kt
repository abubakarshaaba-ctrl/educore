package online.educoreng.educore.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import online.educoreng.educore.core.designsystem.layout.eduCoreDrawerWidth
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
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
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
    ModalDrawerSheet(
        modifier = Modifier.width(eduCoreDrawerWidth(LocalConfiguration.current.screenWidthDp, LocalDensity.current.fontScale)),
        drawerShape = androidx.compose.foundation.shape.RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp),
        drawerContainerColor = EduCoreColors.Navy900,
        drawerContentColor = drawerText,
        windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start),
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(start = 8.dp)) {
                    WorkspaceWordmark(Color.White)
                    session.school.name?.takeIf(String::isNotBlank)?.let { school ->
                        Text(school, style = MaterialTheme.typography.bodySmall, color = Color(0xFFBFCEE0))
                    }
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, "Close navigation menu", tint = Color.White)
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier.size(32.dp).background(EduCoreColors.Gold400, MaterialTheme.shapes.small),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Person, null, Modifier.size(20.dp), tint = EduCoreColors.Navy900)
                }
                Column(Modifier.weight(1f)) {
                    Text(session.user.name, color = Color.White, style = MaterialTheme.typography.titleSmall)
                    Text(session.user.roleLabel, color = EduCoreColors.Gold100, style = MaterialTheme.typography.bodySmall)
                }
            }
            HorizontalDivider(color = drawerLine)
            WorkspaceDrawerLink("Home", Icons.Default.Home, homeSelected, onHome)
            onFriendClockIn?.let { open ->
                WorkspaceDrawerLink("Clock in for a friend", online.educoreng.educore.core.designsystem.icon.EduCoreIcons.Attendance, false, open)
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
                    WorkspaceDrawerHeading(group.label)
                    if (inbox != null) WorkspaceDrawerLink("Inbox", online.educoreng.educore.core.designsystem.icon.EduCoreIcons.Notices, inboxSelected, inbox)
                    if (profile != null) WorkspaceDrawerLink("Profile", Icons.Default.Person, profileSelected, profile)
                    links.forEach { module ->
                        WorkspaceDrawerLink(
                            label = when {
                                module.key == "parent.dashboard" -> "Child overview"
                                module.key == "parent.fees" -> "Fees & receipts"
                                module.key in NativeRoute.CALENDAR_MODULES -> "School calendar"
                                else -> module.title
                            },
                            icon = iconForModule(module),
                            selected = false,
                            onClick = { onModule(module) },
                        )
                    }
                }
            }
            HorizontalDivider(Modifier.padding(vertical = 4.dp), color = drawerLine)
            WorkspaceNotificationControl(alerts.value, changeAlerts)
            WorkspaceDrawerLink("Sign out", Icons.AutoMirrored.Filled.Logout, false, onSignOut)
        }
    }
}

@Composable
private fun WorkspaceWordmark(foreground: Color) {
    val style = MaterialTheme.typography.titleMedium
    val gold = if (foreground.luminance() > 0.5f) EduCoreColors.Gold400 else EduCoreColors.Warning700
    Text(
        text = androidx.compose.ui.text.buildAnnotatedString {
            append("Edu")
            pushStyle(androidx.compose.ui.text.SpanStyle(color = gold))
            append("CoreNG")
            pop()
        },
        color = foreground,
        style = style,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
