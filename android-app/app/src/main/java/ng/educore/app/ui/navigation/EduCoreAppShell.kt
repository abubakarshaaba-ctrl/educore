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
import ng.educore.app.core.model.NotificationItem
import ng.educore.app.ui.AppUiState
import ng.educore.app.ui.roleGroup
import ng.educore.app.ui.screens.*

private data class NavTab(val id: String, val label: String, val icon: ImageVector)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EduCoreAppShell(
    state: AppUiState,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onRefresh: () -> Unit,
    onToggleClockIn: () -> Unit,
    onMarkAttendance: (Int, String) -> Unit,
    onLoadAttendanceDate: (String) -> Unit,
    onSaveAttendance: () -> Unit,
    onEnrollStudent: (String, String, String, String, String, String) -> Unit,
    onRecordScore: (Int, String, Int, Int, Int) -> Unit,
    onPayInvoice: (Int, Double, String, String, String) -> Unit,
    onVerifyPendingFeePayment: () -> Unit,
    onClearPendingFeeCheckout: () -> Unit,
    onCreateSubscriptionInvoice: (String, String, Int) -> Unit,
    onCheckoutSubscriptionInvoice: (Int, String) -> Unit,
    onSubmitSubscriptionBankTransfer: (Int, String) -> Unit,
    onVerifyPendingSubscription: () -> Unit,
    onClearPendingSubscription: () -> Unit,
    onUpdateAdmissionStatus: (Int, String) -> Unit,
    onPublishAnnouncement: (String, String, String) -> Unit,
    onEstimatePricing: (Int) -> Unit,
    onMarkNotificationRead: (NotificationItem) -> Unit,
    onMarkAllNotificationsRead: () -> Unit,
    onOpenChatThread: (Int) -> Unit,
    onCloseChatThread: () -> Unit,
    onCreateChatThread: (String, String) -> Unit,
    onSendChatMessage: (Int, String) -> Unit,
    onLoadPublicClasses: () -> Unit,
    onSubmitPublicApplication: (String, String, String, String, String) -> Unit,
    onSubmitPublicContact: (String, String, String) -> Unit,
    onClearPublicFeedback: () -> Unit,
    onCheckServerHealth: () -> Unit,
    onConsumePendingTargetTab: () -> Unit,
    onClearToast: () -> Unit,
    onSignOut: () -> Unit,
) {
    val user = state.user ?: return
    val group = user.roleGroup()

    val tabs = remember(group) {
        when (group) {
            "parent" -> listOf(
                NavTab("home", "Home", Icons.Outlined.Home),
                NavTab("scores", "Results", Icons.Outlined.Grading),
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
                NavTab("payments", "Finance", Icons.Outlined.BarChart),
                NavTab("inbox", "Messages", Icons.Outlined.MailOutline),
                NavTab("profile", "More", Icons.Outlined.GridView),
            )
            "student" -> listOf(
                NavTab("home", "Home", Icons.Outlined.Home),
                NavTab("classes", "Classes", Icons.Outlined.GridView),
                NavTab("scores", "Results", Icons.Outlined.Grading),
                NavTab("inbox", "Inbox", Icons.Outlined.MailOutline),
                NavTab("profile", "Me", Icons.Outlined.PersonOutline),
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
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.toastMessage) {
        state.toastMessage?.let {
            snackbarHostState.showSnackbar(it)
            onClearToast()
        }
    }

    LaunchedEffect(state.pendingTargetTab) {
        state.pendingTargetTab?.let { target ->
            activeTab = target
            onConsumePendingTargetTab()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(user.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        user.title ?: user.role.replace('_', ' ').replaceFirstChar { it.uppercase() },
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
                if (group == "staff" || group == "super_admin") {
                    if (group == "super_admin") {
                        NavigationDrawerItem(
                            label = { Text("Classes & roster") },
                            icon = { Icon(Icons.Outlined.PeopleOutline, contentDescription = null) },
                            selected = activeTab == "classes",
                            onClick = {
                                activeTab = "classes"
                                scope.launch { drawerState.close() }
                            },
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                        NavigationDrawerItem(
                            label = { Text("Attendance register") },
                            icon = { Icon(Icons.Outlined.CheckBox, contentDescription = null) },
                            selected = activeTab == "attend",
                            onClick = {
                                activeTab = "attend"
                                scope.launch { drawerState.close() }
                            },
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                    }
                    NavigationDrawerItem(
                        label = { Text("Scorebook & WAEC") },
                        icon = { Icon(Icons.Outlined.Grading, contentDescription = null) },
                        selected = activeTab == "scores",
                        onClick = {
                            activeTab = "scores"
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                    if (group == "staff") {
                        NavigationDrawerItem(
                            label = { Text("Fees & Invoices") },
                            icon = { Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null) },
                            selected = activeTab == "payments",
                            onClick = {
                                activeTab = "payments"
                                scope.launch { drawerState.close() }
                            },
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                        NavigationDrawerItem(
                            label = { Text("Admissions & Schools") },
                            icon = { Icon(Icons.Outlined.School, contentDescription = null) },
                            selected = activeTab == "schools",
                            onClick = {
                                activeTab = "schools"
                                scope.launch { drawerState.close() }
                            },
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                    }
                    NavigationDrawerItem(
                        label = { Text("Subscription & Billing") },
                        icon = { Icon(Icons.Outlined.ReceiptLong, contentDescription = null) },
                        selected = activeTab == "billing",
                        onClick = {
                            activeTab = "billing"
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }
                if (group == "agent" || group == "super_admin") {
                    NavigationDrawerItem(
                        label = { Text(if (state.chatUnreadCount > 0) "Partner chat (${state.chatUnreadCount})" else "Partner chat") },
                        icon = { Icon(Icons.Outlined.Chat, contentDescription = null) },
                        selected = activeTab == "chat",
                        onClick = {
                            activeTab = "chat"
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }
                NavigationDrawerItem(
                    label = { Text("School calculators") },
                    icon = { Icon(Icons.Outlined.Calculate, contentDescription = null) },
                    selected = activeTab == "tools",
                    onClick = {
                        activeTab = "tools"
                        scope.launch { drawerState.close() }
                    },
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
                NavigationDrawerItem(
                    label = { Text("Contact & support") },
                    icon = { Icon(Icons.Outlined.SupportAgent, contentDescription = null) },
                    selected = activeTab == "contact",
                    onClick = {
                        activeTab = "contact"
                        scope.launch { drawerState.close() }
                    },
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
                NavigationDrawerItem(
                    label = { Text(if (state.unreadCount > 0) "Notifications (${state.unreadCount})" else "Notifications") },
                    icon = { Icon(Icons.Outlined.Notifications, contentDescription = null) },
                    selected = activeTab == "notifications",
                    onClick = {
                        activeTab = "notifications"
                        scope.launch { drawerState.close() }
                    },
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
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
            snackbarHost = { SnackbarHost(snackbarHostState) },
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
                        IconButton(onClick = onRefresh) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "Refresh")
                        }
                        IconButton(onClick = { activeTab = "notifications" }) {
                            BadgedBox(
                                badge = {
                                    if (state.unreadCount > 0) {
                                        Badge {
                                            Text(if (state.unreadCount > 9) "9+" else state.unreadCount.toString())
                                        }
                                    }
                                }
                            ) {
                                Icon(Icons.Outlined.Notifications, contentDescription = "Notifications")
                            }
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
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                when (activeTab) {
                    "attend" -> AttendanceScreen(
                        state = state,
                        onMarkStatus = onMarkAttendance,
                        onLoadDate = onLoadAttendanceDate,
                        onSave = onSaveAttendance,
                    )
                    "classes" -> ClassesRosterScreen(
                        state = state,
                        onEnrollStudent = onEnrollStudent,
                    )
                    "scores" -> ScoresScreen(
                        state = state,
                        onRecordScore = onRecordScore,
                    )
                    "payments", "earnings" -> if (group == "agent") {
                        AgentDashboardScreen(state = state, onOpenChat = { activeTab = "chat" })
                    } else {
                        FeesScreen(
                            state = state,
                            onPayInvoice = onPayInvoice,
                            onVerifyPendingFee = onVerifyPendingFeePayment,
                            onClearPendingFee = onClearPendingFeeCheckout,
                        )
                    }
                    "billing" -> SubscriptionBillingScreen(
                        state = state,
                        onCreateInvoice = onCreateSubscriptionInvoice,
                        onCheckoutInvoice = onCheckoutSubscriptionInvoice,
                        onSubmitBankTransfer = onSubmitSubscriptionBankTransfer,
                        onVerifyPendingSubscription = onVerifyPendingSubscription,
                        onClearPendingSubscription = onClearPendingSubscription,
                    )
                    "schools" -> SchoolsAdmissionsScreen(
                        state = state,
                        onUpdateAdmissionStatus = onUpdateAdmissionStatus,
                    )
                    "referrals" -> AgentDashboardScreen(state = state, onOpenChat = { activeTab = "chat" })
                    "chat" -> AgentChatScreen(
                        state = state,
                        onOpenThread = onOpenChatThread,
                        onCloseThread = onCloseChatThread,
                        onCreateThread = onCreateChatThread,
                        onSendMessage = onSendChatMessage,
                    )
                    "inbox" -> MessagingScreen(
                        state = state,
                        onPublish = onPublishAnnouncement,
                        onOpenChat = if (group == "agent" || group == "super_admin") {
                            { activeTab = "chat" }
                        } else null,
                    )
                    "notifications" -> NotificationsScreen(
                        state = state,
                        onOpenNotification = { item ->
                            onMarkNotificationRead(item)
                            if (item.target_tab.isNotBlank() && item.target_tab != "notifications") {
                                activeTab = item.target_tab
                            }
                        },
                        onMarkAllRead = onMarkAllNotificationsRead,
                    )
                    "tools" -> SchoolCalculatorsScreen(onBack = { activeTab = "home" })
                    "apply" -> PublicApplyScreen(
                        state = state,
                        onLoadClasses = onLoadPublicClasses,
                        onSubmit = onSubmitPublicApplication,
                        onClearFeedback = onClearPublicFeedback,
                        onBack = { activeTab = "home" },
                    )
                    "contact" -> ContactInquiryScreen(
                        state = state,
                        onSubmit = onSubmitPublicContact,
                        onClearFeedback = onClearPublicFeedback,
                        onBack = { activeTab = "home" },
                    )
                    "privacy" -> LegalInfoScreen(isTerms = false, onBack = { activeTab = "profile" })
                    "terms" -> LegalInfoScreen(isTerms = true, onBack = { activeTab = "profile" })
                    "profile" -> ProfileSettingsScreen(
                        state = state,
                        darkTheme = darkTheme,
                        onToggleTheme = onToggleTheme,
                        onEstimatePricing = onEstimatePricing,
                        onRefresh = onRefresh,
                        onSignOut = onSignOut,
                        onNavigateTab = { activeTab = it },
                        onCheckHealth = onCheckServerHealth,
                    )
                    else -> when (group) {
                        "parent", "student" -> ParentDashboardScreen(
                            state = state,
                            onPayInvoice = onPayInvoice,
                            onNavigateTab = { activeTab = it },
                            onVerifyPendingFee = onVerifyPendingFeePayment,
                            onClearPendingFee = onClearPendingFeeCheckout,
                        )
                        "agent" -> AgentDashboardScreen(state = state, onOpenChat = { activeTab = "chat" })
                        "super_admin" -> SuperAdminDashboardScreen(
                            state = state,
                            onNavigateTab = { activeTab = it },
                        )
                        else -> StaffDashboardScreen(
                            state = state,
                            onToggleClockIn = onToggleClockIn,
                            onNavigateTab = { activeTab = it },
                        )
                    }
                }
            }
        }
    }
}
