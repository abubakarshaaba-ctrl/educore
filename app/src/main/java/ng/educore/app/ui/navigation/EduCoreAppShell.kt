package ng.educore.app.ui.navigation

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import ng.educore.app.core.designsystem.components.BrandCrestBox
import ng.educore.app.core.designsystem.components.EduCoreCard
import ng.educore.app.core.designsystem.components.ExecutiveIconBox
import ng.educore.app.core.designsystem.components.HairlineListRow
import ng.educore.app.core.designsystem.theme.*
import ng.educore.app.core.model.AnnouncementItem
import ng.educore.app.core.model.InvoiceRecord
import ng.educore.app.core.model.MessageItem
import ng.educore.app.core.model.NotificationItem
import ng.educore.app.core.model.StaffDirectoryItem
import ng.educore.app.core.model.isStaffDirectThreadForAdmin
import ng.educore.app.core.model.isStaffRoomThread
import ng.educore.app.ui.*
import ng.educore.app.ui.components.GlobalSearchDialog
import ng.educore.app.ui.screens.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class NavTab(val id: String, val label: String, val icon: ImageVector)
private data class DrawerSection(val heading: String, val items: List<NavTab>, val dotColor: Color? = null)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EduCoreAppShell(
    state: AppUiState,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onRefresh: () -> Unit,
    onRefreshQuietly: () -> Unit = onRefresh,
    onToggleClockIn: () -> Unit,
    onClockInStaff: (String, Double?, Double?) -> Unit,
    onClockInForFriend: (StaffDirectoryItem, String, String, Double?, Double?) -> Unit = { _, _, qr, lat, lng -> onClockInStaff(qr, lat, lng) },
    onClockOutStaff: (Double?, Double?) -> Unit,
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
    onMarkNoticeRead: (AnnouncementItem) -> Unit,
    onMarkAllNoticesRead: () -> Unit,
    onMarkMessageRead: (MessageItem) -> Unit,
    onMarkAllMessagesRead: () -> Unit,
    onReplyMessage: (Int, String, () -> Unit) -> Unit = { _, _, _ -> },
    onSendReplyAttachment: (Int, String, Uri, () -> Unit) -> Unit = { _, _, _, _ -> },
    onEstimatePricing: (Int) -> Unit,
    onMarkNotificationRead: (NotificationItem) -> Unit,
    onMarkAllNotificationsRead: () -> Unit,
    onOpenChatThread: (Int) -> Unit,
    onCloseChatThread: () -> Unit,
    onCreateChatThread: (Int?, String, String, () -> Unit) -> Unit,
    onSendChatMessage: (Int, String, () -> Unit) -> Unit,
    onLoadPublicClasses: () -> Unit,
    onSubmitPublicApplication: (String, String, String, String, String) -> Unit,
    onSubmitPublicContact: (String, String, String) -> Unit,
    onClearPublicFeedback: () -> Unit,
    onCheckServerHealth: () -> Unit,
    onConsumePendingTargetTab: () -> Unit,
    onNotificationPermissionGranted: () -> Unit = {},
    onClearToast: () -> Unit,
    onSignOut: () -> Unit,
    onSelectParentChild: (Int) -> Unit = {},
    onSelectParentPeriod: (String) -> Unit = {},
    onCheckFeeInvoiceStatus: (Int) -> Unit = {},
    onCheckSubscriptionInvoiceStatus: (Int) -> Unit = {},
    onCreateCalendarEvent: (String, String, String, String, String, String) -> Unit = { _, _, _, _, _, _ -> },
    onUpdateAgentProfile: (String, String, String, String, String) -> Unit = { _, _, _, _, _ -> },
    onUpdateAgentPassword: (String, String, String) -> Unit = { _, _, _ -> },
    onSendAgentChatAttachment: (Int, String, Uri, () -> Unit) -> Unit = { _, _, _, _ -> },
    hasSessionBiometricCredentials: Boolean = false,
    onEnrollBiometricFromSettings: () -> Unit = {},
    onVerifyAndEnrollBiometric: (String, String, () -> Unit) -> Unit = { _, _, _ -> },
    onDisableBiometric: () -> Unit = {},
    onClearBiometricPasswordError: () -> Unit = {},
    onConfirmBiometricPrompt: () -> Unit = {},
    onDismissBiometricPrompt: () -> Unit = {},
    onCreateAdminStaff: (String, String, String, String, String) -> Unit = { _, _, _, _, _ -> },
    onCreateAdminSubject: (String, String) -> Unit = { _, _ -> },
    onCreateAdminClass: (String, String) -> Unit = { _, _ -> },
    onSendStaffChatMessage: (Int?, String, String?, () -> Unit) -> Unit = { _, _, _, _ -> },
    onSendStaffChatAttachment: (Int?, String, String?, Uri, () -> Unit) -> Unit = { _, _, _, _, _ -> },
    onRefreshStaffChatRoom: () -> Unit = onRefreshQuietly,
    onSearchStaffColleagues: (String) -> Unit = {},
    onSaveStaffAttendanceSettings: (ng.educore.app.core.model.StaffAttendanceSettings, () -> Unit) -> Unit = { _, _ -> },
    onSubmitSupportTicket: (String, String, String, String, String) -> Unit = { _, _, _, _, _ -> },
    onCreatePlatformAgent: (String, String, String, String, String, () -> Unit) -> Unit = { _, _, _, _, _, _ -> },
    onUpdatePlatformAgent: (Int, String?, String?, Boolean?, String?, () -> Unit) -> Unit = { _, _, _, _, _, _ -> },
    onMarkPlatformAgentPayout: (Int, String, String) -> Unit = { _, _, _ -> },
    onCreatePlatformTenant: (String, String, String, Int, () -> Unit) -> Unit = { _, _, _, _, _ -> },
    onUpdatePlatformTenant: (Int, String?, Int?, String?, Int?, () -> Unit) -> Unit = { _, _, _, _, _, _ -> },
    onDeletePlatformTenant: (Int, () -> Unit) -> Unit = { _, _ -> },
    onUpdateAdminStudent: (Int, String, String, String, String, String, String) -> Unit = { _, _, _, _, _, _, _ -> },
    onUpdateAdminStaff: (Int, String, String, String, String, String) -> Unit = { _, _, _, _, _, _ -> },
    onUpdateAdminClass: (Long, String) -> Unit = { _, _ -> },
    onUpdateAdminSubject: (Int, String, String) -> Unit = { _, _, _ -> },
    onRefreshAttendanceQr: () -> Unit = onLoadStaffAttendance,
    onSyncOfflineDrafts: () -> Unit = {},
    onDismissUpdate: () -> Unit = {},
    onUpdateProfilePassword: (String, String, String, () -> Unit) -> Unit = { _, _, _, _ -> },
    onRefreshPayslips: () -> Unit = {},
    onRecordBulkScores: (Map<Int, Map<Long, Double>>, () -> Unit) -> Unit = { _, _ -> },
    onToggleTimetableReminders: (Boolean) -> Unit = {},
    onSendFeeReminder: (InvoiceRecord) -> Unit = {},
    onSendDirectMessage: (Int, String, String, () -> Unit) -> Unit = { _, _, _, _ -> },
    onSendDirectAttachment: (Int, String, String, Uri, () -> Unit) -> Unit = { _, _, _, _, _ -> },
    onLoadMessageRecipients: () -> Unit = {},
    onCreateAdmission: (String, String, String, String, String, () -> Unit) -> Unit = { _, _, _, _, _, _ -> },
) {
    val context = LocalContext.current
    val user = state.user ?: return
    val portalRole = user.portalRole()
    val group = user.roleGroup()
    val isFormTeacher = state.isFormTeacherRole()
    val isSubjectTeacher = state.isSubjectTeacherRole()
    val staffDisplayRole = state.staffRoleLabel()
    val unreadNoticesCount = state.announcements.count { !it.isRead }
    val unreadInboxCount = state.messages.count { msg ->
        !msg.isRead && !msg.isStaffRoomThread() && (portalRole != "admin" || !msg.isStaffDirectThreadForAdmin())
    }
    val unreadStaffChatCount = state.messages.count { it.isStaffRoomThread() && !it.isRead }

    val tabs = remember(portalRole, isFormTeacher, isSubjectTeacher) {
        when (portalRole) {
            "super_admin" -> listOf(
                NavTab("home", "Overview", Icons.Outlined.Home),
                NavTab("schools", "Schools", Icons.Outlined.School),
                NavTab("platform_analytics", "Analytics", Icons.Outlined.BarChart),
                NavTab("inbox", "Messages", Icons.Outlined.MailOutline),
                NavTab("profile", "More", Icons.Outlined.MoreHoriz),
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
                NavTab("payments", "Payments", Icons.Outlined.AccountBalanceWallet),
                NavTab("classes", "Classes", Icons.Outlined.GridView),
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
            "teacher" -> listOf(
                NavTab("home", "Home", Icons.Outlined.Home),
                NavTab("classes", "Classes", Icons.Outlined.GridView),
                NavTab("attend", "Attend", Icons.Outlined.CheckBox),
                NavTab("inbox", "Inbox", Icons.Outlined.MailOutline),
                NavTab("profile", "Me", Icons.Outlined.PersonOutline),
            )
            "parent" -> listOf(
                NavTab("home", "Home", Icons.Outlined.Home),
                NavTab("classes", "Children", Icons.Outlined.Face),
                NavTab("payments", "Payments", Icons.Outlined.AccountBalanceWallet),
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
                NavTab("referrals", "Referrals", Icons.Outlined.School),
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

    val drawerSections = remember(
        portalRole,
        isFormTeacher,
        isSubjectTeacher,
        state.chatUnreadCount,
        unreadInboxCount,
        unreadNoticesCount,
        unreadStaffChatCount,
        state.unreadCount,
    ) {
        val notifLabel = if (state.unreadCount > 0) "Notifications (${state.unreadCount})" else "Notifications"
        val msgLabel = if (unreadInboxCount > 0) "Messages ($unreadInboxCount)" else "Messages"
        val noticesLabel = if (unreadNoticesCount > 0) "Notices ($unreadNoticesCount)" else "Notices"
        val staffChatLabel = if (unreadStaffChatCount > 0) "Staff Chat Room ($unreadStaffChatCount)" else "Staff Chat Room"
        when (portalRole) {
            "agent" -> listOf(
                DrawerSection(
                    "MENU",
                    listOf(
                        NavTab("home", "Dashboard", Icons.Outlined.GridView),
                        NavTab("referrals", "My Schools", Icons.Outlined.School),
                        NavTab("earnings", "Earnings & Payouts", Icons.Outlined.Payments),
                        NavTab("notices", if (unreadNoticesCount > 0) "Announcements ($unreadNoticesCount)" else "Announcements", Icons.Outlined.Campaign),
                        NavTab("chat", if (state.chatUnreadCount > 0) "Chat (${state.chatUnreadCount})" else "Chat", Icons.Outlined.Chat),
                        NavTab("notifications", notifLabel, Icons.Outlined.Notifications),
                        NavTab("profile", "My Profile & Bank", Icons.Outlined.PersonOutline),
                    ),
                ),
            )
            "super_admin" -> listOf(
                DrawerSection("OPERATIONS", listOf(
                    NavTab("home", "Platform Dashboard", Icons.Outlined.GridView),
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
                    NavTab("broadcasts", if (unreadNoticesCount > 0) "Platform Broadcasts ($unreadNoticesCount)" else "Platform Broadcasts", Icons.Outlined.Campaign),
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
                    NavTab("staff_chat", staffChatLabel, Icons.Outlined.Groups),
                    NavTab("inbox", msgLabel, Icons.Outlined.ChatBubbleOutline),
                    NavTab("notices", noticesLabel, Icons.Outlined.Campaign),
                    NavTab("health", "Clinic & Sick Bay", Icons.Outlined.MedicalServices),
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
                    NavTab("staff_chat", staffChatLabel, Icons.Outlined.Groups),
                    NavTab("inbox", msgLabel, Icons.Outlined.ChatBubbleOutline),
                    NavTab("notices", noticesLabel, Icons.Outlined.Campaign),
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
                    NavTab("staff_chat", staffChatLabel, Icons.Outlined.Groups),
                    NavTab("inbox", msgLabel, Icons.Outlined.ChatBubbleOutline),
                    NavTab("notices", noticesLabel, Icons.Outlined.Campaign),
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
                    NavTab("staff_chat", staffChatLabel, Icons.Outlined.Groups),
                    NavTab("inbox", msgLabel, Icons.Outlined.ChatBubbleOutline),
                    NavTab("notices", noticesLabel, Icons.Outlined.Campaign),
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
                        NavTab("staff_chat", staffChatLabel, Icons.Outlined.Groups),
                        NavTab("inbox", msgLabel, Icons.Outlined.ChatBubbleOutline),
                        NavTab("notices", noticesLabel, Icons.Outlined.Campaign),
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
                    NavTab("notices", noticesLabel, Icons.Outlined.Campaign),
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
                    NavTab("notices", noticesLabel, Icons.Outlined.Campaign),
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
                    NavTab("notices", noticesLabel, Icons.Outlined.Campaign),
                )),
                DrawerSection("SETTINGS", listOf(
                    NavTab("notifications", notifLabel, Icons.Outlined.Notifications),
                    NavTab("profile", "My Profile", Icons.Outlined.PersonOutline),
                )),
            )
        }
    }

    var activeTab by remember(portalRole) { mutableStateOf("home") }
    var showGlobalSearch by remember { mutableStateOf(false) }
    var pendingInboxThreadId by remember { mutableStateOf<Int?>(null) }
    var pendingNoticeId by remember { mutableStateOf<Int?>(null) }
    var pendingDirectMessagePrefill by remember { mutableStateOf<DirectMessagePrefill?>(null) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.toastMessage) {
        state.toastMessage?.let {
            snackbarHostState.showSnackbar(it)
            onClearToast()
        }
    }

    LaunchedEffect(state.pendingTargetTab, state.pendingTargetThreadId) {
        val target = state.pendingTargetTab
        val threadId = state.pendingTargetThreadId
        if (target != null || threadId != null) {
            if (threadId != null) {
                onOpenChatThread(threadId)
            }
            if (target != null) {
                activeTab = target
            }
            onConsumePendingTargetTab()
        }
    }

    BackHandler(enabled = drawerState.isOpen || activeTab != "home") {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else {
            activeTab = "home"
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            EduCoreDrawerContent(
                user = user,
                tenantName = state.tenant?.name,
                referralCode = state.agentSummary?.referralCode,
                portalRole = portalRole,
                staffDisplayRole = staffDisplayRole,
                drawerSections = drawerSections,
                activeTab = activeTab,
                darkTheme = darkTheme,
                onSelectTab = { tabId ->
                    activeTab = tabId
                    scope.launch { drawerState.close() }
                },
                onToggleTheme = {
                    onToggleTheme()
                    scope.launch { drawerState.close() }
                },
                onSignOut = {
                    scope.launch { drawerState.close() }
                    onSignOut()
                },
            )
        },
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 840.dp
            val isFullScreenChat = activeTab == "staff_chat"
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = if (isFullScreenChat) WindowInsets(0, 0, 0, 0) else ScaffoldDefaults.contentWindowInsets,
                topBar = {
                    if (!isFullScreenChat) {
                        val allowGlobalSearch = portalRole in listOf("admin", "super_admin", "teacher", "accountant", "admission_officer", "health_officer") && activeTab == "home"
                        EduCoreTopBar(
                            title = resolveShellTitle(activeTab, portalRole),
                            unreadNotifications = state.unreadCount,
                            darkTheme = darkTheme,
                            showSearchOnHome = allowGlobalSearch,
                            onOpenMenu = { scope.launch { drawerState.open() } },
                            onSearchOrRefresh = {
                                if (allowGlobalSearch) {
                                    showGlobalSearch = true
                                } else {
                                    onRefresh()
                                }
                            },
                            onOpenNotifications = { activeTab = "notifications" },
                        )
                    }
                },
                bottomBar = {
                    if (!useRail && !isFullScreenChat) {
                        EduCoreBottomBar(
                            tabs = tabs,
                            activeTab = activeTab,
                            unreadInboxCount = unreadInboxCount,
                            chatUnreadCount = state.chatUnreadCount,
                            darkTheme = darkTheme,
                            onSelectTab = { activeTab = it },
                        )
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useRail) {
                        EduCoreNavRail(
                            tabs = tabs,
                            activeTab = activeTab,
                            unreadInboxCount = unreadInboxCount,
                            chatUnreadCount = state.chatUnreadCount,
                            darkTheme = darkTheme,
                            onSelectTab = { activeTab = it },
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    ) {
                        state.availableUpdate?.let { update ->
                            Surface(
                                color = MidnightNavy,
                                modifier = Modifier.fillMaxWidth().testTag("app_update_banner"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        Icons.Outlined.SystemUpdate,
                                        contentDescription = "App update available",
                                        tint = ChampagneGold,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "Update available: ${update.versionName}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = PureWhite,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (update.message.isNotBlank()) {
                                            Text(
                                                update.message,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = PureWhite.copy(alpha = 0.78f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    TextButton(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse(update.downloadUrl))
                                                )
                                            }
                                        },
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("app_update_download_button"),
                                    ) {
                                        Text("Update", color = ChampagneGold, fontWeight = FontWeight.Bold)
                                    }
                                    if (!update.forceUpdate) {
                                        IconButton(
                                            onClick = onDismissUpdate,
                                            modifier = Modifier.testTag("app_update_dismiss_button"),
                                        ) {
                                            Icon(Icons.Outlined.Close, contentDescription = "Dismiss update", tint = PureWhite.copy(alpha = 0.8f))
                                        }
                                    }
                                }
                            }
                        }
                        if (state.isOfflineMode) {
                            val syncedText = remember(state.lastSyncedAtMillis) {
                                state.lastSyncedAtMillis?.let { ts ->
                                    runCatching {
                                        "Last synced " + SimpleDateFormat("dd MMM, h:mm a", Locale.getDefault()).format(Date(ts))
                                    }.getOrNull()
                                } ?: "Showing last cached snapshot"
                            }
                            Surface(
                                color = ChampagneGold.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("offline_snapshot_banner"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        Icons.Outlined.CloudOff,
                                        contentDescription = "Offline mode",
                                        tint = ChampagneGold,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "Offline mode",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            syncedText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    TextButton(
                                        onClick = onRefresh,
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("offline_retry_button"),
                                    ) {
                                        Text("Retry", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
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
                                onSyncDrafts = onSyncOfflineDrafts,
                                onFollowUpGuardianInApp = { recipientHint, subject, body ->
                                    pendingDirectMessagePrefill = DirectMessagePrefill(recipientHint, subject, body)
                                    if (state.messageRecipients.isEmpty()) onLoadMessageRecipients()
                                    activeTab = "inbox"
                                },
                            )
                            "timetable" -> TimetableScreen(
                                state = state,
                                onCreateEvent = onCreateCalendarEvent,
                                onToggleReminders = onToggleTimetableReminders,
                            )
                            "classes" -> ClassesRosterScreen(
                                state = state,
                                onEnrollStudent = onEnrollStudent,
                                onUpdateStudent = onUpdateAdminStudent,
                            )
                            "scores" -> ScoresScreen(
                                state = state,
                                onSelectAssignment = onSelectScoreAssignment,
                                onRecordScore = onRecordScore,
                                onRecordBulkScores = onRecordBulkScores,
                                onSyncDrafts = onSyncOfflineDrafts,
                            )
                            "payments" -> FeesScreen(
                                state = state,
                                onPayInvoice = onPayInvoice,
                                onVerifyPendingFee = onVerifyPendingFeePayment,
                                onClearPendingFee = onClearPendingFeeCheckout,
                                onCheckFeeInvoiceStatus = onCheckFeeInvoiceStatus,
                                onSendInAppReminder = onSendFeeReminder,
                                initialFilter = "all",
                            )
                            "debtors" -> FeesScreen(
                                state = state,
                                onPayInvoice = onPayInvoice,
                                onVerifyPendingFee = onVerifyPendingFeePayment,
                                onClearPendingFee = onClearPendingFeeCheckout,
                                onCheckFeeInvoiceStatus = onCheckFeeInvoiceStatus,
                                onSendInAppReminder = onSendFeeReminder,
                                initialFilter = "debtors",
                            )
                            "online_payments" -> FeesScreen(
                                state = state,
                                onPayInvoice = onPayInvoice,
                                onVerifyPendingFee = onVerifyPendingFeePayment,
                                onClearPendingFee = onClearPendingFeeCheckout,
                                onCheckFeeInvoiceStatus = onCheckFeeInvoiceStatus,
                                onSendInAppReminder = onSendFeeReminder,
                                initialFilter = "payments",
                            )
                            "subjects" -> SchoolSubjectsScreen(
                                state = state,
                                onCreateSubject = onCreateAdminSubject,
                                onCreateClass = onCreateAdminClass,
                                onUpdateSubject = onUpdateAdminSubject,
                                onUpdateClass = onUpdateAdminClass,
                            )
                            "staff" -> SchoolStaffDirectoryScreen(
                                state = state,
                                onOpenAttendance = { activeTab = "staff_attendance" },
                                onCreateStaff = onCreateAdminStaff,
                                onUpdateStaff = onUpdateAdminStaff,
                            )
                            "analytics" -> SchoolAnalyticsScreen(
                                state = state,
                                onNavigateTab = { activeTab = it },
                            )
                            "school_settings" -> SchoolSettingsOverviewScreen(
                                state = state,
                                onNavigateTab = { activeTab = it },
                                onSaveAttendanceSettings = onSaveStaffAttendanceSettings,
                            )
                            "health" -> HealthOfficeScreen(
                                state = state,
                                onOpenStudentDirectory = { activeTab = "classes" },
                                onMessageGuardian = { guardianHint, subject, body ->
                                    pendingDirectMessagePrefill = DirectMessagePrefill(guardianHint, subject, body)
                                    if (state.messageRecipients.isEmpty()) onLoadMessageRecipients()
                                    activeTab = "inbox"
                                },
                            )
                            "earnings" -> AgentEarningsScreen(
                                state = state,
                                onNavigateTab = { activeTab = it },
                            )
                            "billing", "invoicing" -> if (portalRole == "super_admin") {
                                PlatformBillingScreen(
                                    state = state,
                                    onCreateTenant = onCreatePlatformTenant,
                                    onUpdateTenant = onUpdatePlatformTenant,
                                    onDeleteTenant = onDeletePlatformTenant,
                                    onEstimatePricing = onEstimatePricing,
                                    onRefresh = onRefresh,
                                )
                            } else {
                                SubscriptionBillingScreen(
                                    state = state,
                                    onCreateInvoice = onCreateSubscriptionInvoice,
                                    onCheckoutInvoice = onCheckoutSubscriptionInvoice,
                                    onSubmitBankTransfer = onSubmitSubscriptionBankTransfer,
                                    onVerifyPendingSubscription = onVerifyPendingSubscription,
                                    onClearPendingSubscription = onClearPendingSubscription,
                                    onEstimatePricing = onEstimatePricing,
                                    onCheckInvoiceStatus = onCheckSubscriptionInvoiceStatus,
                                )
                            }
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
                                onCreateAgent = onCreatePlatformAgent,
                                onUpdateAgent = onUpdatePlatformAgent,
                                onMarkPayout = onMarkPlatformAgentPayout,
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
                            "provision" -> PlatformProvisionNoticeScreen(
                                isSaving = state.isManagingPlatform,
                                onCreateTenant = onCreatePlatformTenant,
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
                                    onCreateAdmission = onCreateAdmission,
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
                            "staff_chat" -> StaffChatRoomScreen(
                                state = state,
                                onBack = { activeTab = "home" },
                                onSendToRoom = onSendStaffChatMessage,
                                onSendAttachmentToRoom = onSendStaffChatAttachment,
                                onRefreshRoom = onRefreshStaffChatRoom,
                            )
                            "notices", "broadcasts" -> MessagingScreen(
                                state = state,
                                onPublish = onPublishAnnouncement,
                                onMarkNoticeRead = onMarkNoticeRead,
                                onMarkAllNoticesRead = onMarkAllNoticesRead,
                                onMarkMessageRead = onMarkMessageRead,
                                onMarkAllMessagesRead = onMarkAllMessagesRead,
                                onReplyMessage = onReplyMessage,
                                onSendReplyAttachment = onSendReplyAttachment,
                                onSendDirectMessage = onSendDirectMessage,
                                onSendDirectAttachment = onSendDirectAttachment,
                                onLoadRecipients = onLoadMessageRecipients,
                                onOpenChat = null,
                                initialSection = "notices",
                                initialThreadId = null,
                                initialNoticeId = pendingNoticeId,
                                onConsumeInitialSelection = {
                                    pendingNoticeId = null
                                },
                                initialDirectMessagePrefill = null,
                                onConsumeDirectMessagePrefill = { pendingDirectMessagePrefill = null },
                            )
                            "inbox" -> MessagingScreen(
                                state = state,
                                onPublish = onPublishAnnouncement,
                                onMarkNoticeRead = onMarkNoticeRead,
                                onMarkAllNoticesRead = onMarkAllNoticesRead,
                                onMarkMessageRead = onMarkMessageRead,
                                onMarkAllMessagesRead = onMarkAllMessagesRead,
                                onReplyMessage = onReplyMessage,
                                onSendReplyAttachment = onSendReplyAttachment,
                                onSendDirectMessage = onSendDirectMessage,
                                onSendDirectAttachment = onSendDirectAttachment,
                                onLoadRecipients = onLoadMessageRecipients,
                                onOpenChat = null,
                                initialSection = "messages",
                                initialThreadId = pendingInboxThreadId,
                                initialNoticeId = null,
                                onConsumeInitialSelection = {
                                    pendingInboxThreadId = null
                                },
                                initialDirectMessagePrefill = pendingDirectMessagePrefill,
                                onConsumeDirectMessagePrefill = { pendingDirectMessagePrefill = null },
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
                                onPermissionGranted = onNotificationPermissionGranted,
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
                                onClockInForFriend = onClockInForFriend,
                                onClockOut = onClockOutStaff,
                                onRefresh = onLoadStaffAttendance,
                                onSearchColleagues = onSearchStaffColleagues,
                                onSaveSettings = onSaveStaffAttendanceSettings,
                                onRefreshQr = onRefreshAttendanceQr,
                            )
                            "contact" -> if (portalRole == "admin") {
                                ContactInquiryScreen(
                                    state = state,
                                    onSubmit = onSubmitPublicContact,
                                    onSubmitTicket = onSubmitSupportTicket,
                                    onClearFeedback = onClearPublicFeedback,
                                    onBack = { activeTab = "home" },
                                    onOpenChat = null,
                                    onOpenInbox = { activeTab = "inbox" },
                                )
                            } else {
                                LaunchedEffect(Unit) { activeTab = "home" }
                            }
                            "privacy" -> if (group in listOf("staff", "parent", "student")) {
                                LaunchedEffect(Unit) { activeTab = "profile" }
                            } else {
                                LegalInfoScreen(isTerms = false, onBack = { activeTab = "profile" })
                            }
                            "terms" -> if (group in listOf("staff", "parent", "student")) {
                                LaunchedEffect(Unit) { activeTab = "profile" }
                            } else {
                                LegalInfoScreen(isTerms = true, onBack = { activeTab = "profile" })
                            }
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
                                onUpdateProfilePassword = onUpdateProfilePassword,
                                hasSessionBiometricCredentials = hasSessionBiometricCredentials,
                                onEnrollBiometricFromSettings = onEnrollBiometricFromSettings,
                                onVerifyAndEnrollBiometric = onVerifyAndEnrollBiometric,
                                onDisableBiometric = onDisableBiometric,
                                onClearBiometricPasswordError = onClearBiometricPasswordError,
                                onNotificationPermissionGranted = onNotificationPermissionGranted,
                            )
                            else -> when (group) {
                                "parent", "student" -> ParentDashboardScreen(
                                    state = state,
                                    onPayInvoice = onPayInvoice,
                                    onNavigateTab = { activeTab = it },
                                    onVerifyPendingFee = onVerifyPendingFeePayment,
                                    onClearPendingFee = onClearPendingFeeCheckout,
                                    onSelectChild = onSelectParentChild,
                                    onSelectPeriod = onSelectParentPeriod,
                                    onCheckFeeInvoiceStatus = onCheckFeeInvoiceStatus,
                                    onOpenMessage = { msgId ->
                                        pendingInboxThreadId = msgId
                                        activeTab = "inbox"
                                    },
                                    onOpenNotice = { noticeId ->
                                        pendingNoticeId = noticeId
                                        activeTab = "notices"
                                    },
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
                                        onRefreshPayslips = onRefreshPayslips,
                                        onOpenMessage = { msgId ->
                                            pendingInboxThreadId = msgId
                                            activeTab = "inbox"
                                        },
                                        onOpenNotice = { noticeId ->
                                            pendingNoticeId = noticeId
                                            activeTab = "notices"
                                        },
                                    )
                                }
                            }
                        }
                        }
                    }
                }
            }
        }
    }

    if (state.showBiometricEnrollPrompt) {
        val roleDesc = when (group) {
            "student" -> "student"
            "parent" -> "parent"
            else -> "school"
        }
        AlertDialog(
            onDismissRequest = onDismissBiometricPrompt,
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Fingerprint,
                    contentDescription = null,
                    tint = if (darkTheme) ChampagneGold else MidnightNavy,
                )
            },
            title = {
                Text("Enable Biometric Sign In?", style = MaterialTheme.typography.titleMedium)
            },
            text = {
                Text(
                    "Use your fingerprint or device biometrics for quick $roleDesc portal sign-in. Your credentials are encrypted with Android Keystore.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                Button(
                    onClick = onConfirmBiometricPrompt,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MidnightNavy,
                        contentColor = PureWhite,
                    ),
                    modifier = Modifier.testTag("biometric_prompt_confirm_button"),
                ) {
                    Text("Enable Biometrics")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissBiometricPrompt,
                    modifier = Modifier.testTag("biometric_prompt_dismiss_button"),
                ) {
                    Text("Not now")
                }
            },
        )
    }

    if (showGlobalSearch) {
        GlobalSearchDialog(
            state = state,
            onNavigateTab = { activeTab = it },
            onOpenNotice = { noticeId ->
                pendingNoticeId = noticeId
                activeTab = "notices"
            },
            onOpenMessage = { msgId ->
                pendingInboxThreadId = msgId
                activeTab = "inbox"
            },
            onDismiss = { showGlobalSearch = false },
        )
    }
}

private fun resolveShellTitle(activeTab: String, portalRole: String): String = when (activeTab) {
    "home" -> when (portalRole) {
        "super_admin" -> "Platform Dashboard"
        "agent" -> "Agent Dashboard"
        "parent", "student" -> "Overview"
        "admin" -> "Dashboard"
        else -> "My Dashboard"
    }
    "attend" -> "Attendance"
    "timetable" -> "Timetable & Duty"
    "classes" -> if (portalRole == "parent") "My Children" else "Classes & Roster"
    "scores" -> if (portalRole in listOf("parent", "student")) "Published Results" else "Scorebook"
    "payments" -> "Fees & Invoices"
    "debtors" -> "Fee Debtors"
    "online_payments" -> "Online Payments"
    "subjects" -> "Subjects"
    "staff" -> "Staff Directory"
    "staff_attendance" -> "Staff Attendance"
    "analytics" -> "Analytics & Report"
    "school_settings" -> "School Settings"
    "health" -> "Health Office"
    "referrals" -> "Referred Schools"
    "earnings" -> "Earnings & Payouts"
    "billing", "invoicing" -> if (portalRole == "super_admin") "Billing & Revenue" else "Subscription"
    "platform_agents" -> "Partner Agents"
    "platform_analytics" -> "Platform Analytics"
    "platform_pricing" -> "Pricing & Plans"
    "provision" -> "Provision School"
    "schools" -> when (portalRole) {
        "super_admin" -> "All Schools"
        else -> "Admissions"
    }
    "chat" -> "Partner Chat"
    "staff_chat" -> "Staff Chat Room"
    "inbox" -> if (portalRole == "super_admin") "Support Inbox" else "Messages"
    "notices" -> if (portalRole == "agent") "Announcements" else "Notices"
    "broadcasts" -> "Platform Broadcasts"
    "notifications" -> "Notifications"
    "apply" -> "Online Admissions"
    "contact" -> "Contact & Support"
    "privacy" -> "Privacy Policy"
    "terms" -> "Terms of Service"
    "profile" -> "Profile & Settings"
    else -> "EduCoreNG"
}

@Composable
private fun EduCoreTopBar(
    title: String,
    unreadNotifications: Int,
    darkTheme: Boolean,
    showSearchOnHome: Boolean,
    onOpenMenu: () -> Unit,
    onSearchOrRefresh: () -> Unit,
    onOpenNotifications: () -> Unit,
) {
    Surface(
        color = if (darkTheme) NightSurface else PureWhite,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ExecutiveIconBox(
                    icon = Icons.Outlined.Menu,
                    contentDescription = "Open menu",
                    onClick = onOpenMenu,
                    modifier = Modifier.testTag("topbar_menu_button"),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                ExecutiveIconBox(
                    icon = if (showSearchOnHome) Icons.Outlined.Search else Icons.Outlined.Refresh,
                    contentDescription = if (showSearchOnHome) "Search classes and students" else "Refresh",
                    onClick = onSearchOrRefresh,
                    modifier = Modifier.testTag("topbar_action_button"),
                )
                ExecutiveIconBox(
                    icon = Icons.Outlined.Notifications,
                    contentDescription = "Notifications",
                    badgeCount = unreadNotifications,
                    onClick = onOpenNotifications,
                    modifier = Modifier.testTag("topbar_notifications_button"),
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        }
    }
}

@Composable
private fun EduCoreBottomBar(
    tabs: List<NavTab>,
    activeTab: String,
    unreadInboxCount: Int,
    chatUnreadCount: Int,
    darkTheme: Boolean,
    onSelectTab: (String) -> Unit,
) {
    val activeColor = if (darkTheme) ChampagneGold else MidnightNavy
    val inactiveColor = if (darkTheme) DarkTextSecondary else SlateGrey
    val activePillBg = if (darkTheme) ChampagneGold.copy(alpha = 0.16f) else SoftBlue

    Surface(
        color = if (darkTheme) DarkSurface else PureWhite,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .defaultMinSize(minHeight = 64.dp)
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab ->
                    val isSelected = activeTab == tab.id
                    val badgeCount = when (tab.id) {
                        "inbox" -> unreadInboxCount
                        "chat" -> chatUnreadCount
                        else -> 0
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 56.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectTab(tab.id) }
                            .testTag("bottom_tab_${tab.id}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(44.dp)
                                .height(26.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(if (isSelected) activePillBg else Color.Transparent),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = if (isSelected) activeColor else inactiveColor,
                                modifier = Modifier.size(19.dp),
                            )
                            if (badgeCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 6.dp, y = (-4).dp)
                                        .defaultMinSize(minWidth = 15.dp, minHeight = 15.dp)
                                        .clip(CircleShape)
                                        .background(SoftRed)
                                        .padding(horizontal = 3.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = if (badgeCount > 9) "9+" else badgeCount.toString(),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = PureWhite,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = tab.label,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                            color = if (isSelected) activeColor else inactiveColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EduCoreNavRail(
    tabs: List<NavTab>,
    activeTab: String,
    unreadInboxCount: Int,
    chatUnreadCount: Int,
    darkTheme: Boolean,
    onSelectTab: (String) -> Unit,
) {
    val activeColor = if (darkTheme) ChampagneGold else MidnightNavy
    val inactiveColor = if (darkTheme) DarkTextSecondary else SlateGrey
    NavigationRail(
        containerColor = if (darkTheme) DarkSurface else PureWhite,
    ) {
        tabs.forEach { tab ->
            val isSelected = activeTab == tab.id
            val badgeCount = when (tab.id) {
                "inbox" -> unreadInboxCount
                "chat" -> chatUnreadCount
                else -> 0
            }
            NavigationRailItem(
                selected = isSelected,
                onClick = { onSelectTab(tab.id) },
                icon = {
                    if (badgeCount > 0) {
                        BadgedBox(badge = { Badge { Text(if (badgeCount > 9) "9+" else badgeCount.toString()) } }) {
                            Icon(tab.icon, contentDescription = tab.label)
                        }
                    } else {
                        Icon(tab.icon, contentDescription = tab.label)
                    }
                },
                label = { Text(tab.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = activeColor,
                    selectedTextColor = activeColor,
                    unselectedIconColor = inactiveColor,
                    unselectedTextColor = inactiveColor,
                ),
                modifier = Modifier.testTag("rail_tab_${tab.id}"),
            )
        }
    }
}

@Composable
private fun EduCoreDrawerContent(
    user: ng.educore.app.core.model.UserProfile,
    tenantName: String?,
    referralCode: String?,
    portalRole: String,
    staffDisplayRole: String,
    drawerSections: List<DrawerSection>,
    activeTab: String,
    darkTheme: Boolean,
    onSelectTab: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onSignOut: () -> Unit,
) {
    val activeInk = if (darkTheme) ChampagneGold else MidnightNavy
    val inactiveInk = if (darkTheme) DarkTextSecondary else SlateGrey
    val activeBg = if (darkTheme) ChampagneGold.copy(alpha = 0.16f) else SoftBlue

    ModalDrawerSheet(
        modifier = Modifier.width(280.dp),
        drawerContainerColor = if (darkTheme) DarkSurface else PureWhite,
        drawerContentColor = if (darkTheme) DarkTextPrimary else Charcoal,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BrandCrestBox(size = 42.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    when (portalRole) {
                        "super_admin" -> "EduCoreNG"
                        "admin" -> tenantName?.takeIf { it.isNotBlank() } ?: user.name
                        else -> user.name
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    color = if (darkTheme) DarkTextPrimary else MidnightNavy,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val subtitleText = when (portalRole) {
                    "super_admin" -> "Platform Overview"
                    "agent" -> referralCode?.takeIf { it.isNotBlank() }
                        ?: user.referral_code?.takeIf { it.isNotBlank() }
                        ?: "Agent Partner"
                    "admin" -> "School Overview"
                    else -> staffDisplayRole
                }
                Text(
                    subtitleText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (darkTheme) DarkTextSecondary else SlateGrey,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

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
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(section.dotColor),
                        )
                    }
                    Text(
                        section.heading,
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 0.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (darkTheme) DarkTextSecondary else SlateGrey,
                    )
                }
                section.items.forEach { item ->
                    val isSelected = activeTab == item.id &&
                        item.label !in listOf("Calendar", "Exam Timetables")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) activeBg else Color.Transparent)
                            .clickable { onSelectTab(item.id) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("drawer_item_${item.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            item.icon,
                            contentDescription = null,
                            tint = if (isSelected) activeInk else inactiveInk,
                            modifier = Modifier.size(19.dp),
                        )
                        Text(
                            item.label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                            color = if (isSelected) activeInk else (if (darkTheme) DarkTextPrimary else Charcoal),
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
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onToggleTheme)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .testTag("drawer_theme_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    if (darkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                    contentDescription = null,
                    tint = inactiveInk,
                    modifier = Modifier.size(19.dp),
                )
                Text(
                    if (darkTheme) "Light appearance" else "Dark appearance",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (darkTheme) DarkTextPrimary else Charcoal,
                )
            }
        }

        Surface(
            onClick = onSignOut,
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SoftRed.copy(alpha = 0.4f)),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 14.dp)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("drawer_signout_button"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Sign out",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = SoftRed,
                )
            }
        }
    }
}
