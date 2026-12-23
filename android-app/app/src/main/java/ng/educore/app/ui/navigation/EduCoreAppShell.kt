package ng.educore.app.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ng.educore.app.core.designsystem.theme.*
import ng.educore.app.core.model.NotificationItem
import ng.educore.app.ui.AppUiState
import ng.educore.app.ui.portalRole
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
    onClockInStaff: (String) -> Unit,
    onClockOutStaff: () -> Unit,
    onLoadStaffAttendance: () -> Unit,
    onMarkAttendance: (Int, String) -> Unit,
    onMarkAllAttendance: (String) -> Unit,
    onLoadAttendanceClassDate: (Long, String) -> Unit,
    onLoadAttendanceDate: (String) -> Unit,
    onSelectAttendanceSession: (String) -> Unit,
    onSaveAttendance: () -> Unit,
    onEnrollStudent: (String, String, String, String, String, String) -> Unit,
    onSelectScoreAssignment: (Long, Long) -> Unit,
    onRecordScore: (Int, Map<Long, Double>) -> Unit,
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
    onMarkNoticeRead: (ng.educore.app.core.model.AnnouncementItem) -> Unit,
    onMarkAllNoticesRead: () -> Unit,
    onMarkMessageRead: (ng.educore.app.core.model.MessageItem) -> Unit,
    onMarkAllMessagesRead: () -> Unit,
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
    onSelectParentChild: (Int) -> Unit = {},
    onCheckFeeInvoiceStatus: (Int) -> Unit = {},
    onCheckSubscriptionInvoiceStatus: (Int) -> Unit = {},
    onCreateCalendarEvent: (String, String, String, String, String, String) -> Unit = { _, _, _, _, _, _ -> },
) {
    val user = state.user ?: return
    val portalRole = user.portalRole()
    val group = user.roleGroup()

    val tabs = remember(portalRole) {
        when (portalRole) {
            "super_admin" -> listOf(
                NavTab("home", "Overview", Icons.Outlined.Home),
                NavTab("schools", "Schools", Icons.Outlined.School),
                NavTab("billing", "Billing", Icons.Outlined.ReceiptLong),
                NavTab("inbox", "Messages", Icons.Outlined.MailOutline),
                NavTab("profile", "Profile", Icons.Outlined.PersonOutline),
            )
            "admin" -> listOf(
                NavTab("home", "Home", Icons.Outlined.Home),
                NavTab("classes", "Classes", Icons.Outlined.GridView),
                NavTab("attend", "Attend", Icons.Outlined.CheckBox),
                NavTab("inbox", "Inbox", Icons.Outlined.MailOutline),
                NavTab("profile", "Profile", Icons.Outlined.PersonOutline),
            )
            "accountant" -> listOf(
                NavTab("home", "Home", Icons.Outlined.Home),
                NavTab("payments", "Fees", Icons.Outlined.AccountBalanceWallet),
                NavTab("billing", "Billing", Icons.Outlined.ReceiptLong),
                NavTab("inbox", "Inbox", Icons.Outlined.MailOutline),
                NavTab("profile", "Profile", Icons.Outlined.PersonOutline),
            )
            "admission_officer" -> listOf(
                NavTab("home", "Home", Icons.Outlined.Home),
                NavTab("schools", "Admit", Icons.Outlined.School),
                NavTab("classes", "Students", Icons.Outlined.PeopleOutline),
                NavTab("inbox", "Inbox", Icons.Outlined.MailOutline),
                NavTab("profile", "Profile", Icons.Outlined.PersonOutline),
            )
            "teacher" -> listOf(
                NavTab("home", "Home", Icons.Outlined.Home),
                NavTab("classes", "Classes", Icons.Outlined.GridView),
                NavTab("attend", "Attend", Icons.Outlined.CheckBox),
                NavTab("scores", "Scores", Icons.Outlined.Grading),
                NavTab("profile", "Me", Icons.Outlined.PersonOutline),
            )
            "parent" -> listOf(
                NavTab("home", "Home", Icons.Outlined.Home),
                NavTab("scores", "Results", Icons.Outlined.Grading),
                NavTab("payments", "Fees", Icons.Outlined.AccountBalanceWallet),
                NavTab("inbox", "Inbox", Icons.Outlined.MailOutline),
                NavTab("profile", "Profile", Icons.Outlined.PersonOutline),
            )
            "student" -> listOf(
                NavTab("home", "Home", Icons.Outlined.Home),
                NavTab("classes", "Classes", Icons.Outlined.GridView),
                NavTab("scores", "Results", Icons.Outlined.Grading),
                NavTab("inbox", "Inbox", Icons.Outlined.MailOutline),
                NavTab("profile", "Me", Icons.Outlined.PersonOutline),
            )
            "agent" -> listOf(
                NavTab("home", "Home", Icons.Outlined.Home),
                NavTab("referrals", "Referrals", Icons.Outlined.PeopleOutline),
                NavTab("earnings", "Earnings", Icons.Outlined.AccountBalanceWallet),
                NavTab("chat", "Chat", Icons.Outlined.Chat),
                NavTab("profile", "Profile", Icons.Outlined.PersonOutline),
            )
            else -> listOf(
                NavTab("home", "Home", Icons.Outlined.Home),
                NavTab("inbox", "Inbox", Icons.Outlined.MailOutline),
                NavTab("profile", "Profile", Icons.Outlined.PersonOutline),
            )
        }
    }

    val unreadInboxCount = state.announcements.count { !it.isRead } + state.messages.count { !it.isRead }

    val drawerExtras = remember(portalRole, state.chatUnreadCount, unreadInboxCount) {
        when (portalRole) {
            "super_admin" -> listOf(
                NavTab("chat", if (state.chatUnreadCount > 0) "Partner chat (${state.chatUnreadCount})" else "Partner chat", Icons.Outlined.Chat),
                NavTab("payments", "Fee Ledger", Icons.Outlined.AccountBalanceWallet),
                NavTab("classes", "Classes & roster", Icons.Outlined.PeopleOutline),
                NavTab("attend", "Attendance register", Icons.Outlined.CheckBox),
                NavTab("scores", "Scorebook & Assessment", Icons.Outlined.Grading),
                NavTab("timetable", "Timetables & Calendar", Icons.Outlined.Schedule),
            )
            "admin" -> listOf(
                NavTab("staff_attendance", "Staff attendance", Icons.Outlined.Badge),
                NavTab("scores", "Scorebook & Assessment", Icons.Outlined.Grading),
                NavTab("timetable", "Timetables & Calendar", Icons.Outlined.Schedule),
                NavTab("payments", "Fees & Invoices", Icons.Outlined.AccountBalanceWallet),
                NavTab("schools", "Admissions", Icons.Outlined.School),
                NavTab("billing", "Subscription & Billing", Icons.Outlined.ReceiptLong),
            )
            "accountant" -> listOf(
                NavTab("staff_attendance", "My attendance", Icons.Outlined.Badge),
                NavTab("classes", "Student Ledger", Icons.Outlined.PeopleOutline),
            )
            "admission_officer" -> listOf(
                NavTab("staff_attendance", "My attendance", Icons.Outlined.Badge),
                NavTab("apply", "Online Apply Form", Icons.Outlined.Assignment),
            )
            "teacher" -> listOf(
                NavTab("staff_attendance", "Staff attendance", Icons.Outlined.Badge),
                NavTab("timetable", "Timetables & Calendar", Icons.Outlined.Schedule),
                NavTab("inbox", if (unreadInboxCount > 0) "Messages & notices ($unreadInboxCount)" else "Messages & notices", Icons.Outlined.MailOutline),
            )
            "parent" -> listOf(
                NavTab("timetable", "Timetables & Calendar", Icons.Outlined.Schedule),
                NavTab("classes", "My children", Icons.Outlined.PeopleOutline),
            )
            "student" -> listOf(
                NavTab("timetable", "Timetables & Calendar", Icons.Outlined.Schedule),
                NavTab("payments", "School Fees", Icons.Outlined.AccountBalanceWallet),
            )
            "agent" -> listOf(
                NavTab("inbox", if (unreadInboxCount > 0) "Partner notices ($unreadInboxCount)" else "Partner notices", Icons.Outlined.MailOutline),
            )
            else -> emptyList()
        }
    }

    var activeTab by remember(portalRole) { mutableStateOf("home") }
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

    val drawerItemColors = NavigationDrawerItemDefaults.colors(
        selectedContainerColor = if (darkTheme) NightSurfaceAlt else SoftBlue,
        unselectedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0f),
        selectedIconColor = if (darkTheme) ChampagneGold else MidnightNavy,
        selectedTextColor = if (darkTheme) ChampagneGold else MidnightNavy,
        unselectedIconColor = if (darkTheme) NightTextSecondary else SlateDark,
        unselectedTextColor = if (darkTheme) NightText else Charcoal,
    )

    val navBarItemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = if (darkTheme) ChampagneGold else MidnightNavy,
        selectedTextColor = if (darkTheme) ChampagneGold else MidnightNavy,
        indicatorColor = if (darkTheme) ChampagneGold.copy(alpha = 0.18f) else SoftBlue,
        unselectedIconColor = if (darkTheme) NightTextSecondary else SlateDark,
        unselectedTextColor = if (darkTheme) NightTextSecondary else SlateDark,
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(276.dp),
                drawerContainerColor = if (darkTheme) NightSurface else PureWhite,
                drawerContentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MidnightNavy)
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        user.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = PureWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        user.title ?: portalRole.replace('_', ' ').replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.bodySmall,
                        color = ChampagneGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    tabs.forEach { tab ->
                        val tabBadgeCount = when (tab.id) {
                            "inbox" -> unreadInboxCount
                            "chat" -> state.chatUnreadCount
                            else -> 0
                        }
                        NavigationDrawerItem(
                            label = {
                                Text(
                                    if (tabBadgeCount > 0) "${tab.label} ($tabBadgeCount)" else tab.label,
                                    fontWeight = if (activeTab == tab.id) FontWeight.SemiBold else FontWeight.Medium,
                                )
                            },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            selected = activeTab == tab.id,
                            colors = drawerItemColors,
                            onClick = {
                                activeTab = tab.id
                                scope.launch { drawerState.close() }
                            },
                            modifier = Modifier.padding(horizontal = 10.dp),
                        )
                    }
                    if (drawerExtras.isNotEmpty()) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 14.dp),
                        )
                        drawerExtras.forEach { item ->
                            NavigationDrawerItem(
                                label = {
                                    Text(
                                        item.label,
                                        fontWeight = if (activeTab == item.id) FontWeight.SemiBold else FontWeight.Medium,
                                    )
                                },
                                icon = { Icon(item.icon, contentDescription = null) },
                                selected = activeTab == item.id,
                                colors = drawerItemColors,
                                onClick = {
                                    activeTab = item.id
                                    scope.launch { drawerState.close() }
                                },
                                modifier = Modifier.padding(horizontal = 10.dp),
                            )
                        }
                    }
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                        modifier = Modifier.padding(vertical = 6.dp, horizontal = 14.dp),
                    )
                    NavigationDrawerItem(
                        label = { Text(if (state.unreadCount > 0) "Notifications (${state.unreadCount})" else "Notifications") },
                        icon = { Icon(Icons.Outlined.Notifications, contentDescription = null) },
                        selected = activeTab == "notifications",
                        colors = drawerItemColors,
                        onClick = {
                            activeTab = "notifications"
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(horizontal = 10.dp),
                    )
                    if (portalRole == "admin") {
                        NavigationDrawerItem(
                            label = { Text("Contact & support") },
                            icon = { Icon(Icons.Outlined.SupportAgent, contentDescription = null) },
                            selected = activeTab == "contact",
                            colors = drawerItemColors,
                            onClick = {
                                activeTab = "contact"
                                scope.launch { drawerState.close() }
                            },
                            modifier = Modifier.padding(horizontal = 10.dp),
                        )
                    }
                    NavigationDrawerItem(
                        label = { Text(if (darkTheme) "Light theme" else "Dark theme") },
                        icon = { Icon(if (darkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode, contentDescription = null) },
                        selected = false,
                        colors = drawerItemColors,
                        onClick = {
                            onToggleTheme()
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(horizontal = 10.dp),
                    )
                }
            }
        },
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = if (darkTheme) NightSurface else PureWhite,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                        navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                        actionIconContentColor = MaterialTheme.colorScheme.onSurface,
                    ),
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
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    NavigationBar(
                        containerColor = if (darkTheme) NightSurface else PureWhite,
                        tonalElevation = 0.dp,
                    ) {
                        tabs.forEach { tab ->
                            val isSelected = activeTab == tab.id
                            val badgeCount = when (tab.id) {
                                "inbox" -> unreadInboxCount
                                "chat" -> state.chatUnreadCount
                                else -> 0
                            }
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = { activeTab = tab.id },
                                alwaysShowLabel = true,
                                colors = navBarItemColors,
                                icon = {
                                    if (badgeCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge {
                                                    Text(if (badgeCount > 9) "9+" else badgeCount.toString())
                                                }
                                            },
                                        ) {
                                            Icon(tab.icon, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(tab.icon, contentDescription = tab.label)
                                    }
                                },
                                label = {
                                    Text(
                                        tab.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                            )
                        }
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
                        onMarkAll = onMarkAllAttendance,
                        onLoadClassDate = onLoadAttendanceClassDate,
                        onLoadDate = onLoadAttendanceDate,
                        onSelectSession = onSelectAttendanceSession,
                        onSave = onSaveAttendance,
                    )
                    "timetable" -> TimetableScreen(
                        state = state,
                        onCreateEvent = onCreateCalendarEvent,
                    )
                    "classes" -> ClassesRosterScreen(
                        state = state,
                        onEnrollStudent = onEnrollStudent,
                    )
                    "scores" -> ScoresScreen(
                        state = state,
                        onSelectAssignment = onSelectScoreAssignment,
                        onRecordScore = onRecordScore,
                    )
                    "payments" -> FeesScreen(
                        state = state,
                        onPayInvoice = onPayInvoice,
                        onVerifyPendingFee = onVerifyPendingFeePayment,
                        onClearPendingFee = onClearPendingFeeCheckout,
                        onCheckFeeInvoiceStatus = onCheckFeeInvoiceStatus,
                    )
                    "earnings" -> AgentEarningsScreen(state = state)
                    "billing" -> SubscriptionBillingScreen(
                        state = state,
                        onCreateInvoice = onCreateSubscriptionInvoice,
                        onCheckoutInvoice = onCheckoutSubscriptionInvoice,
                        onSubmitBankTransfer = onSubmitSubscriptionBankTransfer,
                        onVerifyPendingSubscription = onVerifyPendingSubscription,
                        onClearPendingSubscription = onClearPendingSubscription,
                        onEstimatePricing = onEstimatePricing,
                        onCheckInvoiceStatus = onCheckSubscriptionInvoiceStatus,
                    )
                    "schools" -> SchoolsAdmissionsScreen(
                        state = state,
                        onUpdateAdmissionStatus = onUpdateAdmissionStatus,
                        onOpenAgentChat = { agentId ->
                            onOpenChatThread(agentId)
                            activeTab = "chat"
                        },
                    )
                    "referrals" -> AgentReferralsScreen(
                        state = state,
                        onOpenChat = { activeTab = "chat" },
                    )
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
                        onMarkNoticeRead = onMarkNoticeRead,
                        onMarkAllNoticesRead = onMarkAllNoticesRead,
                        onMarkMessageRead = onMarkMessageRead,
                        onMarkAllMessagesRead = onMarkAllMessagesRead,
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
                    "apply" -> PublicApplyScreen(
                        state = state,
                        onLoadClasses = onLoadPublicClasses,
                        onSubmit = onSubmitPublicApplication,
                        onClearFeedback = onClearPublicFeedback,
                        onBack = { activeTab = "home" },
                    )
                    "staff_attendance" -> StaffAttendanceScreen(
                        state = state,
                        onClockInWithToken = onClockInStaff,
                        onClockOut = onClockOutStaff,
                        onRefresh = onLoadStaffAttendance,
                    )
                    "contact" -> if (portalRole == "admin") {
                        ContactInquiryScreen(
                            state = state,
                            onSubmit = onSubmitPublicContact,
                            onClearFeedback = onClearPublicFeedback,
                            onBack = { activeTab = "home" },
                            onOpenChat = null,
                        )
                    } else {
                        androidx.compose.runtime.LaunchedEffect(Unit) {
                            activeTab = "home"
                        }
                    }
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
                            onSelectChild = onSelectParentChild,
                            onCheckFeeInvoiceStatus = onCheckFeeInvoiceStatus,
                        )
                        "agent" -> AgentDashboardScreen(
                            state = state,
                            onOpenChat = { activeTab = "chat" },
                            onNavigateTab = { activeTab = it },
                        )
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
