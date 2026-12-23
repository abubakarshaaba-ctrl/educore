package ng.educore.app.ui.navigation

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import ng.educore.app.core.designsystem.components.EduCoreCard
import ng.educore.app.core.designsystem.components.HairlineListRow
import ng.educore.app.core.designsystem.theme.*
import ng.educore.app.core.model.NotificationItem
import ng.educore.app.ui.*
import ng.educore.app.ui.screens.*

private data class NavTab(val id: String, val label: String, val icon: ImageVector)
private data class DrawerSection(val heading: String, val items: List<NavTab>, val dotColor: Color? = null)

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
    onMarkAttendanceSession: (Int, String, String) -> Unit = { id, _, s -> onMarkAttendance(id, s) },
    onMarkAllAttendance: (String) -> Unit,
    onMarkAllAttendanceSession: (String, String) -> Unit = { _, s -> onMarkAllAttendance(s) },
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
    onReplyMessage: (Int, String) -> Unit = { _, _ -> },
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
    onUpdateAgentProfile: (String, String, String, String, String) -> Unit = { _, _, _, _, _ -> },
    onUpdateAgentPassword: (String, String, String) -> Unit = { _, _, _ -> },
    onSendAgentChatAttachment: (Int, String, Uri) -> Unit = { _, _, _ -> },
) {
    val user = state.user ?: return
    val portalRole = user.portalRole()
    val group = user.roleGroup()
    val isFormTeacher = state.isFormTeacherRole()
    val isSubjectTeacher = state.isSubjectTeacherRole()
    val staffDisplayRole = state.staffRoleLabel()
    val unreadInboxCount = state.announcements.count { !it.isRead } + state.messages.count { !it.isRead }

    val tabs = remember(portalRole, isFormTeacher, isSubjectTeacher) {
        when (portalRole) {
            "super_admin" -> listOf(
                NavTab("home", "Overview", Icons.Outlined.Home),
                NavTab("schools", "Schools", Icons.Outlined.School),
                NavTab("billing", "Billing", Icons.Outlined.ReceiptLong),
                NavTab("platform_agents", "Agents", Icons.Outlined.PeopleOutline),
                NavTab("inbox", "Inbox", Icons.Outlined.MailOutline),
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
                NavTab("classes", "Students", Icons.Outlined.PeopleOutline),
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
            "health_officer" -> listOf(
                NavTab("home", "Home", Icons.Outlined.Home),
                NavTab("health", "Clinic", Icons.Outlined.MedicalServices),
                NavTab("staff_attendance", "Staff Att.", Icons.Outlined.Badge),
                NavTab("inbox", "Inbox", Icons.Outlined.MailOutline),
                NavTab("profile", "Profile", Icons.Outlined.PersonOutline),
            )
            "teacher" -> when {
                isFormTeacher && isSubjectTeacher -> listOf(
                    NavTab("home", "Home", Icons.Outlined.Home),
                    NavTab("attend", "Attend", Icons.Outlined.CheckBox),
                    NavTab("scores", "Scores", Icons.Outlined.Grading),
                    NavTab("inbox", "Messages", Icons.Outlined.MailOutline),
                    NavTab("profile", "Me", Icons.Outlined.PersonOutline),
                )
                isFormTeacher -> listOf(
                    NavTab("home", "Home", Icons.Outlined.Home),
                    NavTab("attend", "Attend", Icons.Outlined.CheckBox),
                    NavTab("timetable", "Timetable", Icons.Outlined.Schedule),
                    NavTab("inbox", "Messages", Icons.Outlined.MailOutline),
                    NavTab("profile", "Me", Icons.Outlined.PersonOutline),
                )
                else -> listOf(
                    NavTab("home", "Home", Icons.Outlined.Home),
                    NavTab("scores", "Scores", Icons.Outlined.Grading),
                    NavTab("timetable", "Timetable", Icons.Outlined.Schedule),
                    NavTab("inbox", "Messages", Icons.Outlined.MailOutline),
                    NavTab("profile", "Me", Icons.Outlined.PersonOutline),
                )
            }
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
                NavTab("referrals", "Schools", Icons.Outlined.School),
                NavTab("earnings", "Earnings", Icons.Outlined.AccountBalanceWallet),
                NavTab("chat", "Chats", Icons.Outlined.Chat),
                NavTab("profile", "Profile", Icons.Outlined.PersonOutline),
            )
            else -> listOf(
                NavTab("home", "Home", Icons.Outlined.Home),
                NavTab("inbox", "Inbox", Icons.Outlined.MailOutline),
                NavTab("profile", "Profile", Icons.Outlined.PersonOutline),
            )
        }
    }

    // Role-specific grouped drawer sections (matches live EduCoreNG navy + gold section headers)
    val drawerSections = remember(portalRole, isFormTeacher, isSubjectTeacher, state.chatUnreadCount, unreadInboxCount, state.unreadCount) {
        val notifLabel = if (state.unreadCount > 0) "Notifications (${state.unreadCount})" else "Notifications"
        val msgLabel = if (unreadInboxCount > 0) "Messages ($unreadInboxCount)" else "Messages"
        when (portalRole) {
            "agent" -> listOf(
                DrawerSection(
                    "MENU",
                    listOf(
                        NavTab("home", "Dashboard", Icons.Outlined.GridView),
                        NavTab("referrals", "My Schools", Icons.Outlined.School),
                        NavTab("earnings", "Earnings & Payouts", Icons.Outlined.Payments),
                        NavTab("inbox", if (unreadInboxCount > 0) "Announcements ($unreadInboxCount)" else "Announcements", Icons.Outlined.Campaign),
                        NavTab("chat", if (state.chatUnreadCount > 0) "Chats (${state.chatUnreadCount})" else "Chats", Icons.Outlined.Chat),
                        NavTab("profile", "My Profile & Bank", Icons.Outlined.PersonOutline),
                    ),
                ),
            )
            "super_admin" -> listOf(
                DrawerSection("OPERATIONS", listOf(
                    NavTab("home", "Platform Dashboard", Icons.Outlined.GridView),
                    NavTab("platform_health", "System Health", Icons.Outlined.MonitorHeart),
                ), dotColor = Color(0xFF3B82F6)),
                DrawerSection("SCHOOLS", listOf(
                    NavTab("schools", "All Schools", Icons.Outlined.Business),
                    NavTab("provision", "Provision School", Icons.Outlined.Add),
                ), dotColor = Emerald),
                DrawerSection("BILLING", listOf(
                    NavTab("platform_pricing", "Pricing", Icons.Outlined.Description),
                    NavTab("billing", "Revenue & Payments", Icons.Outlined.AttachMoney),
                    NavTab("invoicing", "Invoicing", Icons.Outlined.ReceiptLong),
                ), dotColor = ChampagneGold),
                DrawerSection("PLATFORM TOOLS", listOf(
                    NavTab("platform_analytics", "Platform Analytics", Icons.Outlined.BarChart),
                    NavTab("platform_agents", "Agents", Icons.Outlined.PeopleOutline),
                    NavTab("inbox", if (unreadInboxCount > 0) "Support Inbox ($unreadInboxCount)" else "Support Inbox", Icons.Outlined.SupportAgent),
                    NavTab("chat", if (state.chatUnreadCount > 0) "Partner Chat (${state.chatUnreadCount})" else "Partner Chat", Icons.Outlined.Chat),
                    NavTab("broadcasts", "Platform Broadcasts", Icons.Outlined.Campaign),
                    NavTab("notifications", notifLabel, Icons.Outlined.Notifications),
                    NavTab("profile", "My Profile", Icons.Outlined.PersonOutline),
                ), dotColor = Color(0xFFA78BFA)),
            )
            "admin" -> listOf(
                DrawerSection("CORE", listOf(
                    NavTab("home", "Dashboard", Icons.Outlined.GridView),
                )),
                DrawerSection("ACADEMICS", listOf(
                    NavTab("classes", "Students & Classes", Icons.Outlined.PeopleOutline),
                    NavTab("subjects", "Subjects", Icons.Outlined.MenuBook),
                    NavTab("attend", "Student Attendance", Icons.Outlined.CalendarToday),
                    NavTab("timetable", "Timetable", Icons.Outlined.Schedule),
                )),
                DrawerSection("HUMAN RESOURCE", listOf(
                    NavTab("staff", "Staff", Icons.Outlined.PersonOutline),
                    NavTab("staff_attendance", "Staff Attendance", Icons.Outlined.Badge),
                )),
                DrawerSection("ASSESSMENTS", listOf(
                    NavTab("scores", "Scores", Icons.Outlined.Grading),
                    NavTab("timetable", "Exam Timetables", Icons.Outlined.EventNote),
                )),
                DrawerSection("ADMISSIONS", listOf(
                    NavTab("schools", "Applications", Icons.Outlined.TaskAlt),
                    NavTab("apply", "Online Portal", Icons.Outlined.Language),
                )),
                DrawerSection("FINANCE", listOf(
                    NavTab("payments", "Invoices & Payments", Icons.Outlined.CreditCard),
                    NavTab("debtors", "Fee Debtors", Icons.Outlined.MoneyOff),
                    NavTab("online_payments", "Online Payments", Icons.Outlined.Payments),
                )),
                DrawerSection("OPERATIONS", listOf(
                    NavTab("inbox", msgLabel, Icons.Outlined.ChatBubbleOutline),
                    NavTab("contact", "Support", Icons.Outlined.HelpOutline),
                    NavTab("notifications", notifLabel, Icons.Outlined.Notifications),
                )),
                DrawerSection("REPORTING", listOf(
                    NavTab("analytics", "Analytics & Financial", Icons.Outlined.BarChart),
                )),
                DrawerSection("SETTINGS", listOf(
                    NavTab("profile", "My Profile", Icons.Outlined.PersonOutline),
                    NavTab("billing", "Subscription", Icons.Outlined.CreditCard),
                    NavTab("school_settings", "School Settings", Icons.Outlined.Settings),
                )),
            )
            "accountant" -> listOf(
                DrawerSection("CORE", listOf(
                    NavTab("home", "Dashboard", Icons.Outlined.GridView),
                    NavTab("inbox", msgLabel, Icons.Outlined.ChatBubbleOutline),
                )),
                DrawerSection("FINANCE", listOf(
                    NavTab("payments", "Fees & Invoices", Icons.Outlined.AccountBalanceWallet),
                    NavTab("classes", "Student Ledger", Icons.Outlined.PeopleOutline),
                )),
                DrawerSection("HUMAN RESOURCE", listOf(
                    NavTab("staff_attendance", "Staff Attendance", Icons.Outlined.Badge),
                )),
                DrawerSection("OPERATIONS", listOf(
                    NavTab("timetable", "Calendar & Duty", Icons.Outlined.Schedule),
                    NavTab("notifications", notifLabel, Icons.Outlined.Notifications),
                )),
                DrawerSection("SETTINGS", listOf(
                    NavTab("profile", "My Profile", Icons.Outlined.PersonOutline),
                )),
            )
            "admission_officer" -> listOf(
                DrawerSection("CORE", listOf(
                    NavTab("home", "Dashboard", Icons.Outlined.GridView),
                    NavTab("inbox", msgLabel, Icons.Outlined.ChatBubbleOutline),
                )),
                DrawerSection("ADMISSIONS", listOf(
                    NavTab("schools", "Admissions Queue", Icons.Outlined.School),
                    NavTab("classes", "Students", Icons.Outlined.PeopleOutline),
                    NavTab("apply", "Online Apply Form", Icons.Outlined.Assignment),
                )),
                DrawerSection("HUMAN RESOURCE", listOf(
                    NavTab("staff_attendance", "Staff Attendance", Icons.Outlined.Badge),
                )),
                DrawerSection("OPERATIONS", listOf(
                    NavTab("timetable", "Calendar & Duty", Icons.Outlined.Schedule),
                    NavTab("notifications", notifLabel, Icons.Outlined.Notifications),
                )),
                DrawerSection("SETTINGS", listOf(
                    NavTab("profile", "My Profile", Icons.Outlined.PersonOutline),
                )),
            )
            "health_officer" -> listOf(
                DrawerSection("CORE", listOf(
                    NavTab("home", "Dashboard", Icons.Outlined.GridView),
                    NavTab("inbox", msgLabel, Icons.Outlined.ChatBubbleOutline),
                )),
                DrawerSection("HEALTH OFFICE", listOf(
                    NavTab("health", "Clinic Records", Icons.Outlined.MedicalServices),
                    NavTab("classes", "Student Directory", Icons.Outlined.PeopleOutline),
                )),
                DrawerSection("HUMAN RESOURCE", listOf(
                    NavTab("staff_attendance", "Staff Attendance", Icons.Outlined.Badge),
                )),
                DrawerSection("OPERATIONS", listOf(
                    NavTab("timetable", "Calendar", Icons.Outlined.Schedule),
                    NavTab("notifications", notifLabel, Icons.Outlined.Notifications),
                )),
                DrawerSection("SETTINGS", listOf(
                    NavTab("profile", "My Profile", Icons.Outlined.PersonOutline),
                )),
            )
            "teacher" -> buildList {
                add(
                    DrawerSection("CORE", listOf(
                        NavTab("home", "Dashboard", Icons.Outlined.GridView),
                        NavTab("inbox", msgLabel, Icons.Outlined.ChatBubbleOutline),
                    ))
                )
                val academics = buildList {
                    if (isFormTeacher) add(NavTab("attend", "Student Attendance", Icons.Outlined.CalendarToday))
                    add(NavTab("timetable", "Timetable", Icons.Outlined.Schedule))
                    if (isFormTeacher) add(NavTab("classes", "My Class Roster", Icons.Outlined.PeopleOutline))
                }
                add(DrawerSection("ACADEMICS", academics))
                add(
                    DrawerSection("HUMAN RESOURCE", listOf(
                        NavTab("staff_attendance", "Staff Attendance", Icons.Outlined.Badge),
                    ))
                )
                if (isSubjectTeacher) {
                    add(
                        DrawerSection("ASSESSMENTS", listOf(
                            NavTab("scores", "Scores", Icons.Outlined.Grading),
                        ))
                    )
                }
                add(
                    DrawerSection("OPERATIONS", listOf(
                        NavTab("timetable", "Calendar", Icons.Outlined.CalendarMonth),
                        NavTab("notifications", notifLabel, Icons.Outlined.Notifications),
                    ))
                )
                add(
                    DrawerSection("SETTINGS", listOf(
                        NavTab("profile", "My Profile", Icons.Outlined.PersonOutline),
                    ))
                )
            }
            "parent" -> listOf(
                DrawerSection("CORE", listOf(
                    NavTab("home", "Overview", Icons.Outlined.GridView),
                    NavTab("inbox", msgLabel, Icons.Outlined.ChatBubbleOutline),
                )),
                DrawerSection("ACADEMICS", listOf(
                    NavTab("classes", "My children", Icons.Outlined.PeopleOutline),
                    NavTab("scores", "Results", Icons.Outlined.Grading),
                    NavTab("timetable", "Timetables & Calendar", Icons.Outlined.Schedule),
                )),
                DrawerSection("FINANCE", listOf(
                    NavTab("payments", "School Fees", Icons.Outlined.AccountBalanceWallet),
                )),
                DrawerSection("SETTINGS", listOf(
                    NavTab("notifications", notifLabel, Icons.Outlined.Notifications),
                    NavTab("profile", "My Profile", Icons.Outlined.PersonOutline),
                )),
            )
            "student" -> listOf(
                DrawerSection("CORE", listOf(
                    NavTab("home", "Overview", Icons.Outlined.GridView),
                    NavTab("inbox", msgLabel, Icons.Outlined.ChatBubbleOutline),
                )),
                DrawerSection("ACADEMICS", listOf(
                    NavTab("classes", "Classes", Icons.Outlined.GridView),
                    NavTab("scores", "Results", Icons.Outlined.Grading),
                    NavTab("timetable", "Timetables & Calendar", Icons.Outlined.Schedule),
                )),
                DrawerSection("FINANCE", listOf(
                    NavTab("payments", "School Fees", Icons.Outlined.AccountBalanceWallet),
                )),
                DrawerSection("SETTINGS", listOf(
                    NavTab("notifications", notifLabel, Icons.Outlined.Notifications),
                    NavTab("profile", "My Profile", Icons.Outlined.PersonOutline),
                )),
            )
            else -> listOf(
                DrawerSection("CORE", listOf(
                    NavTab("home", "Dashboard", Icons.Outlined.GridView),
                    NavTab("inbox", msgLabel, Icons.Outlined.ChatBubbleOutline),
                )),
                DrawerSection("SETTINGS", listOf(
                    NavTab("notifications", notifLabel, Icons.Outlined.Notifications),
                    NavTab("profile", "My Profile", Icons.Outlined.PersonOutline),
                )),
            )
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

    // Crisp high-contrast bottom navigation bar colors
    val navBarItemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = if (darkTheme) ChampagneGold else MidnightNavy,
        selectedTextColor = if (darkTheme) ChampagneGold else MidnightNavy,
        indicatorColor = if (darkTheme) ChampagneGold.copy(alpha = 0.22f) else SoftBlue,
        unselectedIconColor = if (darkTheme) Color(0xFFB8C4D4) else Color(0xFF475569),
        unselectedTextColor = if (darkTheme) Color(0xFFB8C4D4) else Color(0xFF475569),
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(268.dp),
                drawerContainerColor = MidnightNavy,
                drawerContentColor = PureWhite,
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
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
                        Text(
                            user.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "E",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MidnightNavy,
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            when (portalRole) {
                                "super_admin" -> "EduCoreNG"
                                "admin" -> state.tenant?.name?.ifBlank { user.name } ?: user.name
                                else -> user.name
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val subtitleText = when (portalRole) {
                            "super_admin" -> "Platform Control"
                            "agent" -> state.agentSummary?.referralCode?.takeIf { it.isNotBlank() }
                                ?: user.referral_code?.takeIf { it.isNotBlank() }
                                ?: "Agent Portal"
                            "admin" -> "SCHOOL ERP"
                            else -> staffDisplayRole
                        }
                        Text(
                            subtitleText,
                            style = MaterialTheme.typography.bodySmall,
                            color = ChampagneGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                // Navy grouped menu with gold section headers (matches live web Screenshot 1)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    drawerSections.forEachIndexed { sIdx, section ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(
                                start = 12.dp,
                                top = if (sIdx == 0) 4.dp else 14.dp,
                                bottom = 6.dp,
                            ),
                        ) {
                            if (section.dotColor != null) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(section.dotColor),
                                )
                            }
                            Text(
                                section.heading,
                                style = MaterialTheme.typography.labelSmall,
                                letterSpacing = 1.sp,
                                fontWeight = FontWeight.Bold,
                                color = section.dotColor ?: ChampagneGold,
                            )
                        }
                        section.items.forEach { item ->
                            val isSelected = activeTab == item.id &&
                                item.label !in listOf("Calendar", "Exam Timetables")
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isSelected) Color.White.copy(alpha = 0.12f)
                                        else Color.Transparent
                                    )
                                    .clickable {
                                        activeTab = item.id
                                        scope.launch { drawerState.close() }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    item.icon,
                                    contentDescription = null,
                                    tint = if (isSelected) ChampagneGold else Color(0xFFCBD5E1),
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    item.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isSelected) PureWhite else Color(0xFFE2E8F0),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                onToggleTheme()
                                scope.launch { drawerState.close() }
                            }
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            if (darkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                            contentDescription = null,
                            tint = Color(0xFFCBD5E1),
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            if (darkTheme) "Light theme" else "Dark theme",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFE2E8F0),
                        )
                    }
                }

                // Bottom Sign Out button
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                        .clickable {
                            scope.launch { drawerState.close() }
                            onSignOut()
                        },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 11.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Outlined.Logout,
                            contentDescription = null,
                            tint = Color(0xFFB91C1C),
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "SIGN OUT",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFB91C1C),
                        )
                    }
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
                        if (portalRole == "super_admin" && activeTab == "home") {
                            Text("Platform Dashboard", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        } else {
                            Row {
                                Text("Edu", style = MaterialTheme.typography.titleLarge)
                                Text("CoreNG", style = MaterialTheme.typography.titleLarge, color = ChampagneGold)
                            }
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
                        onMarkSessionStatus = onMarkAttendanceSession,
                        onMarkAll = onMarkAllAttendance,
                        onMarkAllSession = onMarkAllAttendanceSession,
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
                        initialFilter = "all",
                    )
                    "debtors" -> FeesScreen(
                        state = state,
                        onPayInvoice = onPayInvoice,
                        onVerifyPendingFee = onVerifyPendingFeePayment,
                        onClearPendingFee = onClearPendingFeeCheckout,
                        onCheckFeeInvoiceStatus = onCheckFeeInvoiceStatus,
                        initialFilter = "debtors",
                    )
                    "online_payments" -> FeesScreen(
                        state = state,
                        onPayInvoice = onPayInvoice,
                        onVerifyPendingFee = onVerifyPendingFeePayment,
                        onClearPendingFee = onClearPendingFeeCheckout,
                        onCheckFeeInvoiceStatus = onCheckFeeInvoiceStatus,
                        initialFilter = "payments",
                    )
                    "subjects" -> SchoolSubjectsScreen(state = state)
                    "staff" -> SchoolStaffDirectoryScreen(
                        state = state,
                        onOpenAttendance = { activeTab = "staff_attendance" },
                    )
                    "analytics" -> SchoolAnalyticsScreen(
                        state = state,
                        onNavigateTab = { activeTab = it },
                    )
                    "school_settings" -> SchoolSettingsOverviewScreen(
                        state = state,
                        onNavigateTab = { activeTab = it },
                    )
                    "health" -> Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Text("Health Office", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        EduCoreCard {
                            HairlineListRow(
                                title = "Clinic records API not yet enabled",
                                subtitle = "Student medical logs, sick bay visits, and immunization records are not yet exposed on the mobile API v1 endpoint. Please view full clinic records on the web portal.",
                                showDivider = false,
                            )
                        }
                        Button(
                            onClick = { activeTab = "classes" },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Open Student Directory")
                        }
                    }
                    "earnings" -> AgentEarningsScreen(
                        state = state,
                        onNavigateTab = { activeTab = it },
                    )
                    "billing", "invoicing" -> SubscriptionBillingScreen(
                        state = state,
                        onCreateInvoice = onCreateSubscriptionInvoice,
                        onCheckoutInvoice = onCheckoutSubscriptionInvoice,
                        onSubmitBankTransfer = onSubmitSubscriptionBankTransfer,
                        onVerifyPendingSubscription = onVerifyPendingSubscription,
                        onClearPendingSubscription = onClearPendingSubscription,
                        onEstimatePricing = onEstimatePricing,
                        onCheckInvoiceStatus = onCheckSubscriptionInvoiceStatus,
                    )
                    "platform_agents" -> PlatformAgentsScreen(
                        state = state,
                        onOpenAgentChat = { agentId ->
                            onOpenChatThread(agentId)
                            activeTab = "chat"
                        },
                        onOpenGroupChat = {
                            onOpenChatThread(-2)
                            activeTab = "chat"
                        },
                    )
                    "platform_analytics" -> PlatformAnalyticsScreen(
                        state = state,
                        onNavigateTab = { activeTab = it },
                    )
                    "platform_pricing" -> PlatformPricingScreen(
                        state = state,
                        onEstimatePricing = onEstimatePricing,
                        onNavigateTab = { activeTab = it },
                    )
                    "platform_health" -> PlatformSystemHealthScreen(
                        state = state,
                        onCheckHealth = onCheckServerHealth,
                    )
                    "provision" -> PlatformProvisionNoticeScreen(
                        onNavigateTab = { activeTab = it },
                    )
                    "schools" -> if (portalRole == "super_admin") {
                        PlatformSchoolsScreen(
                            state = state,
                            onNavigateTab = { activeTab = it },
                        )
                    } else {
                        SchoolsAdmissionsScreen(
                            state = state,
                            onUpdateAdmissionStatus = onUpdateAdmissionStatus,
                            onOpenAgentChat = { agentId ->
                                onOpenChatThread(agentId)
                                activeTab = "chat"
                            },
                        )
                    }
                    "referrals" -> AgentReferralsScreen(
                        state = state,
                        onOpenChat = { activeTab = "chat" },
                        onNavigateTab = { activeTab = it },
                    )
                    "chat" -> AgentChatScreen(
                        state = state,
                        onOpenThread = onOpenChatThread,
                        onCloseThread = onCloseChatThread,
                        onCreateThread = onCreateChatThread,
                        onSendMessage = onSendChatMessage,
                        onSendAttachment = onSendAgentChatAttachment,
                    )
                    "inbox", "broadcasts" -> MessagingScreen(
                        state = state,
                        onPublish = onPublishAnnouncement,
                        onMarkNoticeRead = onMarkNoticeRead,
                        onMarkAllNoticesRead = onMarkAllNoticesRead,
                        onMarkMessageRead = onMarkMessageRead,
                        onMarkAllMessagesRead = onMarkAllMessagesRead,
                        onReplyMessage = onReplyMessage,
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
                        LaunchedEffect(Unit) { activeTab = "home" }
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
                        onUpdateAgentProfile = onUpdateAgentProfile,
                        onUpdateAgentPassword = onUpdateAgentPassword,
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
                        else -> if (portalRole == "admin") {
                            SchoolAdminDashboardScreen(
                                state = state,
                                onNavigateTab = { activeTab = it },
                            )
                        } else {
                            StaffDashboardScreen(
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
}
