package ng.educore.app.ui.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ng.educore.app.core.designsystem.theme.ChampagneGold
import ng.educore.app.ui.screens.*

private data class NavTab(val id: String, val label: String, val icon: ImageVector)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EduCoreAppShell(
    role: String,
    displayName: String,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onSignOut: () -> Unit,
) {
    val tabs = remember(role) {
        when (role) {
            "parent" -> listOf(
                NavTab("home", "Home", Icons.Outlined.Home),
                NavTab("children", "Children", Icons.Outlined.PeopleOutline),
                NavTab("payments", "Payments", Icons.Outlined.AccountBalanceWallet),
                NavTab("inbox", "Inbox", Icons.Outlined.MailOutline),
                NavTab("profile", "Profile", Icons.Outlined.PersonOutline),
            )
            "agent" -> listOf(
                NavTab("home", "Home", Icons.Outlined.Home),
                NavTab("referrals", "Referrals", Icons.Outlined.PeopleOutline),
                NavTab("earnings", "Earnings", Icons.Outlined.AccountBalanceWallet),
                NavTab("inbox", "Messages", Icons.Outlined.MailOutline),
                NavTab("profile", "Profile", Icons.Outlined.PersonOutline),
            )
            "super_admin" -> listOf(
                NavTab("home", "Overview", Icons.Outlined.Home),
                NavTab("schools", "Schools", Icons.Outlined.School),
                NavTab("analytics", "Analytics", Icons.Outlined.BarChart),
                NavTab("inbox", "Messages", Icons.Outlined.MailOutline),
                NavTab("profile", "More", Icons.Outlined.GridView),
            )
            else -> listOf(
                NavTab("home", "Home", Icons.Outlined.Home),
                NavTab("classes", "Classes", Icons.Outlined.GridView),
                NavTab("attend", "Attend", Icons.Outlined.CheckBox),
                NavTab("inbox", "Inbox", Icons.Outlined.MailOutline),
                NavTab("profile", "Me", Icons.Outlined.PersonOutline),
            )
        }
    }

    var activeTab by remember { mutableStateOf("home") }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(displayName, style = MaterialTheme.typography.titleMedium)
                    Text(
                        role.replace('_', ' ').replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                HorizontalDivider()
                Spacer(Modifier.height(8.dp))
                tabs.forEach { tab ->
                    NavigationDrawerItem(
                        label = { Text(tab.label) },
                        icon = { Icon(tab.icon, contentDescription = null) },
                        selected = activeTab == tab.id,
                        onClick = {
                            activeTab = tab.id
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }
                NavigationDrawerItem(
                    label = { Text(if (darkTheme) "Light theme" else "Dark theme") },
                    icon = { Icon(Icons.Outlined.DarkMode, contentDescription = null) },
                    selected = false,
                    onClick = {
                        onToggleTheme()
                        scope.launch { drawerState.close() }
                    },
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
            }
        },
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row {
                            Text("Edu", style = MaterialTheme.typography.titleLarge)
                            Text("CoreNG", style = MaterialTheme.typography.titleLarge, color = ChampagneGold)
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Outlined.Menu, contentDescription = "Open menu")
                        }
                    },
                    actions = {
                        IconButton(onClick = { activeTab = "inbox" }) {
                            Icon(Icons.Outlined.Notifications, contentDescription = "Notifications")
                        }
                    },
                )
            },
            bottomBar = {
                NavigationBar {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = activeTab == tab.id,
                            onClick = { activeTab = tab.id },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                        )
                    }
                }
            },
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                when (activeTab) {
                    "inbox" -> MessagingScreen()
                    "profile" -> ProfileSettingsScreen(
                        displayName = displayName,
                        roleLabel = role.replace('_', ' ').replaceFirstChar { it.uppercase() },
                        darkTheme = darkTheme,
                        onToggleTheme = onToggleTheme,
                        onSignOut = onSignOut,
                    )
                    else -> when (role) {
                        "parent" -> ParentDashboardScreen(onOpenInbox = { activeTab = "inbox" })
                        "agent" -> AgentDashboardScreen()
                        "super_admin" -> SuperAdminDashboardScreen()
                        else -> StaffDashboardScreen(onOpenInbox = { activeTab = "inbox" })
                    }
                }
            }
        }
    }
}
