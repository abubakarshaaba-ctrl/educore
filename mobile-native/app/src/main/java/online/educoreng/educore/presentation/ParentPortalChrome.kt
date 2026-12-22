package online.educoreng.educore.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import online.educoreng.educore.core.designsystem.layout.eduCoreDrawerWidth
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import online.educoreng.educore.core.designsystem.icon.EduCoreIcons
import online.educoreng.educore.core.designsystem.theme.EduCoreColors
import online.educoreng.educore.core.model.ModuleDescriptor
import online.educoreng.educore.core.model.SessionSnapshot

internal data class ParentDestination(val key: String, val label: String, val icon: ImageVector)

internal val parentDestinations = listOf(
    ParentDestination("parent.dashboard", "Child overview", EduCoreIcons.Students),
    ParentDestination("parent.results", "Results", EduCoreIcons.Scores),
    ParentDestination("parent.attendance", "Attendance", EduCoreIcons.Attendance),
    ParentDestination("parent.timetable", "Timetable", EduCoreIcons.Schedule),
    ParentDestination("parent.fees", "Fees & receipts", EduCoreIcons.Payments),
    ParentDestination("parent.calendar", "School calendar", EduCoreIcons.Calendar),
)

private val DrawerText = Color(0xFFF1F5F9)
private val DrawerMuted = Color(0xFFBFCEE0)
private val DrawerLine = Color(0xFF46617E)
private val DrawerSelected = Color(0xFF233F60)
internal val ParentSwitchOnTrack = Color(0xFFF5B72E)
internal val ParentSwitchOnThumb = Color(0xFF0B1F3A)
internal val ParentSwitchOffTrack = Color(0xFF405975)
internal val ParentSwitchOffThumb = Color(0xFFFFFFFF)
internal val ParentSwitchOffBorder = Color(0xFFAEC4DC)

@Composable
internal fun WorkspaceNotificationControl(checked: Boolean, onToggle: (Boolean) -> Unit) {
    // A single accessible switch target, including the label and visual state.
    Surface(
        shape = MaterialTheme.shapes.small,
        color = Color(0xFF152F4C),
        border = BorderStroke(1.dp, DrawerLine),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.fillMaxWidth()
                .toggleable(value = checked, role = Role.Switch, onValueChange = onToggle)
                .heightIn(min = 48.dp).padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("School notifications", style = MaterialTheme.typography.titleSmall, color = DrawerText)
                Text(if (checked) "On" else "Off", style = MaterialTheme.typography.labelMedium,
                    color = if (checked) ParentSwitchOnTrack else DrawerMuted)
            }
            Switch(
                checked = checked,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(
                    checkedTrackColor = ParentSwitchOnTrack,
                    checkedThumbColor = ParentSwitchOnThumb,
                    checkedBorderColor = ParentSwitchOnTrack,
                    uncheckedTrackColor = ParentSwitchOffTrack,
                    uncheckedThumbColor = ParentSwitchOffThumb,
                    uncheckedBorderColor = ParentSwitchOffBorder,
                ),
            )
        }
    }
}

@Composable
internal fun ParentWorkspaceDrawer(
    session: SessionSnapshot,
    selectedKey: String?,
    onHome: () -> Unit,
    onInbox: (() -> Unit)?,
    onModule: (ModuleDescriptor) -> Unit,
    onClose: () -> Unit,
    notificationsEnabled: Boolean,
    onNotificationsChanged: (Boolean) -> Unit,
    onSignOut: () -> Unit,
) {
    val modules = ShellNavigationPolicy.visibleModules(session).associateBy { it.key }
    ModalDrawerSheet(
        modifier = Modifier.width(eduCoreDrawerWidth(LocalConfiguration.current.screenWidthDp, LocalDensity.current.fontScale)),
        drawerShape = androidx.compose.foundation.shape.RoundedCornerShape(topEnd = 12.dp, bottomEnd = 12.dp),
        drawerContainerColor = EduCoreColors.Navy900,
        drawerContentColor = DrawerText,
        windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start),
    ) {
        // The scroll viewport stays within both system bars even at enlarged text sizes.
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("EduCoreNG", style = MaterialTheme.typography.titleMedium, color = ParentSwitchOnTrack)
                    Text(session.school.name.orEmpty(), style = MaterialTheme.typography.bodySmall, color = DrawerMuted)
                }
                IconButton(onClick = onClose) { Icon(Icons.Default.Close, "Close navigation menu", tint = DrawerText) }
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(shape = MaterialTheme.shapes.small, color = DrawerSelected, modifier = Modifier.size(32.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Person, null, Modifier.size(20.dp), tint = ParentSwitchOnTrack)
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(session.user.name, style = MaterialTheme.typography.titleSmall, color = DrawerText)
                    Text(session.user.roleLabel, style = MaterialTheme.typography.bodySmall, color = DrawerMuted)
                }
            }
            HorizontalDivider(color = DrawerLine)
            WorkspaceDrawerLink("Home", EduCoreIcons.Home, selectedKey == "home", onHome)
            fun labelFor(key: String) = parentDestinations.first { it.key == key }
            val academics = listOf("parent.dashboard", "parent.results", "parent.attendance", "parent.timetable").filter(modules::containsKey)
            if (academics.isNotEmpty()) {
                WorkspaceDrawerHeading("Children & academics")
                academics.forEach { key ->
                    val destination = labelFor(key)
                    WorkspaceDrawerLink(destination.label, destination.icon, key == selectedKey) { onModule(modules.getValue(key)) }
                }
            }
            modules["parent.fees"]?.let { module ->
                WorkspaceDrawerHeading("Finance")
                val destination = labelFor(module.key)
                WorkspaceDrawerLink(destination.label, destination.icon, module.key == selectedKey) { onModule(module) }
            }
            if (onInbox != null || "parent.calendar" in modules) {
                WorkspaceDrawerHeading("School updates")
                onInbox?.let { WorkspaceDrawerLink("Inbox", EduCoreIcons.Notices, selectedKey == "inbox", it) }
                modules["parent.calendar"]?.let { module ->
                    val destination = labelFor(module.key)
                    WorkspaceDrawerLink(destination.label, destination.icon, module.key == selectedKey) { onModule(module) }
                }
            }
            HorizontalDivider(Modifier.padding(vertical = 4.dp), color = DrawerLine)
            WorkspaceNotificationControl(notificationsEnabled, onNotificationsChanged)
            WorkspaceDrawerLink("Sign out", Icons.AutoMirrored.Filled.Logout, false, onSignOut)
        }
    }
}

@Composable
internal fun WorkspaceDrawerHeading(label: String) {
    Text(label, Modifier.padding(start = 8.dp, top = 5.dp, bottom = 1.dp),
        style = MaterialTheme.typography.labelMedium, color = DrawerMuted)
}

@Composable
internal fun WorkspaceDrawerLink(label: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = Modifier.fillMaxWidth().semantics { this.selected = selected }, shape = MaterialTheme.shapes.small,
        color = if (selected) DrawerSelected else Color.Transparent,
        contentColor = if (selected) ParentSwitchOnTrack else DrawerText,
        border = if (selected) BorderStroke(1.dp, DrawerLine) else null) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(icon, null, Modifier.size(20.dp))
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            if (selected) Icon(Icons.Default.Check, "Current page", Modifier.size(18.dp))
        }
    }
}

@Composable
internal fun ParentWorkspaceHeader(title: String, school: String?, onMenu: () -> Unit, actions: @Composable RowScope.() -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onMenu) { Icon(Icons.Default.Menu, "Open navigation menu") }
                Column(Modifier.weight(1f).padding(horizontal = 4.dp)) {
                    Text(title, style = MaterialTheme.typography.titleLarge)
                    school?.takeIf(String::isNotBlank)?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, content = actions)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

internal data class ParentChoice(val id: Long, val label: String)

@Composable
internal fun ParentChoiceSelector(label: String, options: List<ParentChoice>, selectedId: Long?, onSelect: (Long) -> Unit) {
    if (options.isEmpty()) return
    var expanded by remember { mutableStateOf(false) }
    val current = options.firstOrNull { it.id == selectedId }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Box(Modifier.fillMaxWidth()) {
            Surface(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline), color = MaterialTheme.colorScheme.surface) {
                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(current?.label ?: "Select", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Icon(Icons.Default.ExpandMore, "Choose ${label.lowercase()}", Modifier.size(20.dp))
                }
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.label, style = MaterialTheme.typography.bodyMedium) },
                        trailingIcon = if (option.id == selectedId) ({ Icon(Icons.Default.Check, "Selected") }) else null,
                        onClick = { expanded = false; if (option.id != selectedId) onSelect(option.id) },
                    )
                }
            }
        }
    }
}

@Composable
internal fun ParentPageContext(detail: String? = null, onBack: () -> Unit, onRefresh: (() -> Unit)? = null) {
    // The screen title is already visible in the fixed top bar.
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Go back") }
        Text(detail?.takeIf(String::isNotBlank) ?: "Back", Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        onRefresh?.let { refresh -> TextButton(onClick = refresh) { Text("Refresh") } }
    }
}

@Composable
internal fun ParentActionCard(label: String, icon: ImageVector, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface, border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer) {
                Icon(icon, null, Modifier.padding(5.dp).size(18.dp))
            }
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
        }
    }
}
