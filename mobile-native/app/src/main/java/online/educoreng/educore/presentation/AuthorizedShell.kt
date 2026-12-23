package online.educoreng.educore.presentation

import online.educoreng.educore.core.designsystem.component.EduCoreSecondaryButton

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch

import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.material.icons.filled.Menu
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import online.educoreng.educore.core.designsystem.component.EduCoreDashboardCard
import online.educoreng.educore.core.designsystem.component.EduCoreEmptyState
import online.educoreng.educore.core.designsystem.component.EduCoreModuleCard
import online.educoreng.educore.core.designsystem.component.EduCoreOfflineBanner
import online.educoreng.educore.core.designsystem.component.EduCorePrimaryButton
import online.educoreng.educore.core.designsystem.component.EduCoreSectionHeader
import online.educoreng.educore.core.designsystem.component.EduCoreTopAppBar
import online.educoreng.educore.core.designsystem.icon.EduCoreIcons
import online.educoreng.educore.core.designsystem.layout.EduCoreAdaptiveLayout
import online.educoreng.educore.core.designsystem.layout.EduCoreWindowWidth
import online.educoreng.educore.core.designsystem.layout.eduCoreScreenPadding
import online.educoreng.educore.core.designsystem.layout.eduCoreScaledLayoutWidth
import online.educoreng.educore.core.designsystem.theme.EduCoreColors
import online.educoreng.educore.core.designsystem.theme.EduCoreSpacing
import online.educoreng.educore.core.model.ModuleDescriptor
import online.educoreng.educore.core.model.SessionSnapshot
import online.educoreng.educore.core.model.SCORE_WORKSPACE_CONVENTIONAL
import online.educoreng.educore.notification.NotificationDeepLinkStore
import online.educoreng.educore.notification.SchoolPush

@Composable
internal fun AuthorizedShell(
    session: SessionSnapshot,
    dashboard: DashboardUiState,
    appearance: String,
    onAppearance: (String) -> Unit,
    online: Boolean,
    busy: Boolean,
    snackbarHostState: SnackbarHostState,
    onRefresh: () -> Unit,
    onRefreshDashboard: () -> Unit,
    onOpenWebModule: (String) -> Unit,
    onLogout: () -> Unit,
    onWorkspaceDrawerVisibility: (Boolean) -> Unit = {},
) {
    val isParentPortal = ShellNavigationPolicy.isParent(session)
    val accountKey = SchoolPush.key(session)
    val navController = rememberNavController()
    val classesViewModel: ClassesViewModel = hiltViewModel(key = "$accountKey:classesViewModel")
    val classesState by classesViewModel.uiState.collectAsStateWithLifecycle()
    val scoresViewModel: ScoresViewModel = hiltViewModel(key = "$accountKey:scoresViewModel")
    val scoresState by scoresViewModel.uiState.collectAsStateWithLifecycle()
    val parallelLifecycleViewModel: ParallelCurriculumLifecycleViewModel = hiltViewModel(key = "$accountKey:parallelLifecycleViewModel")
    val parallelLifecycleState by parallelLifecycleViewModel.uiState.collectAsStateWithLifecycle()
    val scheduleViewModel: ScheduleViewModel = hiltViewModel(key = "$accountKey:scheduleViewModel")
    val scheduleState by scheduleViewModel.uiState.collectAsStateWithLifecycle()
    val portalAttendanceViewModel: PortalAttendanceViewModel = hiltViewModel(key = "$accountKey:portalAttendanceViewModel")
    val portalAttendanceState by portalAttendanceViewModel.uiState.collectAsStateWithLifecycle()
    val academicContentViewModel: AcademicContentViewModel = hiltViewModel(key = "$accountKey:academicContentViewModel")
    val academicContentState by academicContentViewModel.uiState.collectAsStateWithLifecycle()
    val operationsViewModel: OperationsViewModel = hiltViewModel(key = "$accountKey:operationsViewModel")
    val operationsState by operationsViewModel.uiState.collectAsStateWithLifecycle()
    val communicationViewModel: CommunicationViewModel = hiltViewModel(key = "$accountKey:communicationViewModel")
    val communicationState by communicationViewModel.uiState.collectAsStateWithLifecycle()
    val pendingDeepLink by NotificationDeepLinkStore.pending.collectAsStateWithLifecycle()
    val communicationTabs = remember(session) { ShellNavigationPolicy.communicationTabs(session) }
    val visibleKeys = remember(session) { ShellNavigationPolicy.visibleModules(session).map { it.key }.toSet() }
    val tabs = remember(session) { ShellNavigationPolicy.tabs(session) }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ShellTabId.HOME.route
    val currentTab = tabs.firstOrNull { it.id.route == currentRoute } ?: tabs.first()
    val currentTitle = when {
        currentRoute == NativeRoute.CHILD_OVERVIEW -> "Child overview"
        currentRoute == NativeRoute.SCHOOL_CALENDAR -> "School calendar"
        currentRoute.startsWith(NativeRoute.PARENT_FEES) -> "Fees & receipts"
        currentRoute == NativeRoute.SKILLS -> "Skills rating"
        currentRoute == NativeRoute.STAFF_HISTORY -> "My attendance"
        currentRoute == NativeRoute.STAFF_LEAVE -> "Leave requests"
        currentRoute == NativeRoute.EXAM_DUTIES -> "Exam supervision"
        currentRoute == NativeRoute.ADMIN_STAFF_ATTENDANCE -> "Staff attendance"
        currentRoute == NativeRoute.PAYSLIPS -> "My payslips"
        currentRoute == NativeRoute.CLASSES -> "Classes"
        currentRoute == NativeRoute.CLASS_WORKSPACE -> "Class Workspace"
        currentRoute == NativeRoute.STUDENT_PROFILE -> "Student Profile"
        currentRoute == NativeRoute.ATTENDANCE -> "Student Attendance"
        currentRoute == NativeRoute.FRIEND_CLOCK_IN -> "Clock in for a friend"
        currentRoute == NativeRoute.SCORES -> "Score Entry"
        currentRoute == NativeRoute.SCORE_SHEET -> "Score Sheet"
        currentRoute == NativeRoute.RESULTS -> "Published Results"
        currentRoute == NativeRoute.PARALLEL_LIFECYCLE -> "Parallel Curriculum"
        currentRoute == NativeRoute.PARALLEL_OPERATIONS -> "Parallel Timetable & Attendance"
        currentRoute == NativeRoute.SCHEDULE -> "Schedule"
        currentRoute == NativeRoute.PORTAL_ATTENDANCE -> "Attendance"
        currentRoute == NativeRoute.REPOSITORY -> "Academic Repository"
        currentRoute == NativeRoute.REPOSITORY_RESOURCE -> "Repository Resource"
        currentRoute == NativeRoute.LESSON_PLANS -> "Lesson Planner"
        currentRoute == NativeRoute.LESSON_EDITOR -> "Lesson Plan"
        currentRoute == NativeRoute.MESSAGE_THREAD -> "Conversation"
        currentRoute == NativeRoute.COMPOSE_MESSAGE -> "New Message"
        currentRoute == NativeRoute.OPERATIONS -> operationsState.workspace?.module?.title ?: "School Operations"
        else -> currentTab.label
    }
    val selectedNavigationRoute = if (currentRoute.startsWith("native/communications/")) ShellTabId.INBOX.route else currentRoute

    LaunchedEffect(classesState.message) {
        classesState.message?.let { message ->
            snackbarHostState.showSnackbar(message)
            classesViewModel.consumeMessage()
        }
    }
    LaunchedEffect(scoresState.message) {
        scoresState.message?.let { message ->
            snackbarHostState.showSnackbar(message)
            scoresViewModel.consumeMessage()
        }
    }
    LaunchedEffect(parallelLifecycleState.message) {
        parallelLifecycleState.message?.let { message ->
            snackbarHostState.showSnackbar(message)
            parallelLifecycleViewModel.consumeMessage()
        }
    }
    LaunchedEffect(academicContentState.message) {
        academicContentState.message?.let { message ->
            snackbarHostState.showSnackbar(message)
            academicContentViewModel.consumeMessage()
        }
    }
    LaunchedEffect(communicationState.message) {
        communicationState.message?.let { message ->
            snackbarHostState.showSnackbar(message)
            communicationViewModel.consumeMessage()
        }
    }
    LaunchedEffect(accountKey, visibleKeys) {
        SchoolPush.updates.collect { type ->
            when (type) {
                "announcement" -> if (visibleKeys.any(NativeRoute.NOTIFICATION_MODULES::contains)) communicationViewModel.loadNotifications()
                "message_thread" -> if (visibleKeys.any(NativeRoute.MESSAGE_MODULES::contains)) communicationViewModel.loadMessages()
                "calendar_event" -> if (visibleKeys.any(NativeRoute.CALENDAR_MODULES::contains)) communicationViewModel.loadEvents()
                "attendance", "parent_fees", "parent_results" -> if (ShellNavigationPolicy.isParent(session)) onRefreshDashboard()
            }
        }
    }
    LaunchedEffect(pendingDeepLink, currentRoute, session.modules) {
        val target = pendingDeepLink ?: return@LaunchedEffect
        val moduleKeys = ShellNavigationPolicy.visibleModules(session).map(ModuleDescriptor::key).toSet()
        val handled = when (target.type) {
            "parent_fees", "parent_results" -> {
                val childId = target.id?.toLongOrNull()
                val fees = target.type == "parent_fees"
                val required = if (fees) "parent.fees" else "parent.results"
                if (childId == null || required !in moduleKeys) false else {
                    if (fees) navController.navigate("native/parent-fees?child=$childId")
                    else {
                        scoresViewModel.loadResults(childId)
                        navController.navigate(NativeRoute.RESULTS) { launchSingleTop = true }
                    }
                    true
                }
            }
            "attendance" -> {
                val childId = target.id?.toLongOrNull()
                val allowed = childId != null && "parent.attendance" in moduleKeys
                if (allowed) {
                    portalAttendanceViewModel.load(childId = childId, termId = null)
                    navController.navigate(NativeRoute.PORTAL_ATTENDANCE) { launchSingleTop = true }
                }
                allowed
            }
            "announcement" -> moduleKeys.any { it in NativeRoute.NOTIFICATION_MODULES }.also { allowed ->
                if (allowed) {
                    communicationViewModel.selectTab(CommunicationTab.NOTICES.ordinal)
                    navController.navigate(ShellTabId.INBOX.route) { launchSingleTop = true }
                }
            }
            "message_thread" -> moduleKeys.any { it in NativeRoute.MESSAGE_MODULES }.also { allowed ->
                val threadId = target.id?.toLongOrNull()
                if (allowed && threadId != null) {
                    communicationViewModel.openThread(threadId)
                    navController.navigate("native/communications/messages/$threadId") { launchSingleTop = true }
                }
            }
            "exam_supervision" -> {
                val module = ShellNavigationPolicy.visibleModules(session).firstOrNull {
                    it.key == "exam-timetable" || it.key.contains("exam-dut") || it.key.contains("supervision")
                }
                if (module != null && !isParentPortal) navController.navigate(NativeRoute.EXAM_DUTIES)
                module != null
            }
            "calendar_event" -> moduleKeys.any { it in NativeRoute.CALENDAR_MODULES }.also { allowed ->
                if (allowed) {
                    communicationViewModel.selectTab(CommunicationTab.EVENTS.ordinal)
                    navController.navigate(ShellTabId.INBOX.route) { launchSingleTop = true }
                }
            }
            else -> false
        }
        NotificationDeepLinkStore.consume()
        if (!handled) snackbarHostState.showSnackbar("This update is not available for your current account.")
    }

    fun navigate(tab: ShellTab) {
        navController.navigate(tab.id.route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val openModule: (ModuleDescriptor) -> Unit = open@{ module ->
                                            if (module.key !in visibleKeys) return@open
                                            when (module.key) {
                                                "parent.dashboard" -> navController.navigate(NativeRoute.CHILD_OVERVIEW) { launchSingleTop = true }
                                                "parent.fees" -> navController.navigate(NativeRoute.PARENT_FEES) { launchSingleTop = true }
                                                in NativeRoute.CALENDAR_MODULES -> navController.navigate(NativeRoute.SCHOOL_CALENDAR) { launchSingleTop = true }
                                                "profile", "settings" -> tabs.firstOrNull { it.id == ShellTabId.MORE }?.let(::navigate)
                                                "payslip", "payslips" -> navController.navigate(NativeRoute.PAYSLIPS) { launchSingleTop = true }
                                                "classes", "students", "attendance" -> {
                                                    classesViewModel.loadClasses()
                                                    navController.navigate(NativeRoute.CLASSES) { launchSingleTop = true }
                                                }
                                                "student.attendance", "parent.attendance" -> {
                                                    portalAttendanceViewModel.load()
                                                    navController.navigate(NativeRoute.PORTAL_ATTENDANCE) { launchSingleTop = true }
                                                }
                                                ShellNavigationPolicy.adminAttendanceKey -> navController.navigate(NativeRoute.ADMIN_STAFF_ATTENDANCE) { launchSingleTop = true }
                                                "skills" -> navController.navigate(NativeRoute.SKILLS) { launchSingleTop = true }
                                                "staff-attendance", "staff-attendance.self" -> navController.navigate(NativeRoute.STAFF_HISTORY) { launchSingleTop = true }
                                                "staff-leave.self" -> navController.navigate(NativeRoute.STAFF_LEAVE) { launchSingleTop = true }
                                                "exam-duties" -> navController.navigate(NativeRoute.EXAM_DUTIES) { launchSingleTop = true }
                                                "scores", "scores.entry" -> {
                                                    if (session.can("scores") || session.can("scores.entry")) {
                                                        scoresViewModel.loadAssignments()
                                                        navController.navigate(NativeRoute.SCORES) { launchSingleTop = true }
                                                    } else {
                                                        onOpenWebModule(module.path)
                                                    }
                                                }
                                                "parallel-curriculum" -> {
                                                    parallelLifecycleViewModel.load()
                                                    navController.navigate(NativeRoute.PARALLEL_LIFECYCLE) { launchSingleTop = true }
                                                }
                                                "parallel-timetable" -> {
                                                    navController.navigate(NativeRoute.PARALLEL_OPERATIONS) { launchSingleTop = true }
                                                }
                                                "student.results", "parent.results" -> {
                                                    scoresViewModel.loadResults()
                                                    navController.navigate(NativeRoute.RESULTS) { launchSingleTop = true }
                                                }
                                                "timetable", "student.timetable", "parent.timetable" -> {
                                                    scheduleViewModel.load()
                                                    navController.navigate("native/schedule/0") { launchSingleTop = true }
                                                }
                                                "academic-repository" -> {
                                                    academicContentViewModel.loadRepository()
                                                    navController.navigate(NativeRoute.REPOSITORY) { launchSingleTop = true }
                                                }
                                                "lesson-planner" -> {
                                                    academicContentViewModel.loadLessons()
                                                    navController.navigate(NativeRoute.LESSON_PLANS) { launchSingleTop = true }
                                                }
                                                in NativeRoute.COMMUNICATION_MODULES -> {
                                                    communicationViewModel.selectTab(
                                                        when {
                                                            module.key.contains("message") -> CommunicationTab.MESSAGES.ordinal
                                                            module.key.contains("calendar") -> CommunicationTab.EVENTS.ordinal
                                                            else -> CommunicationTab.NOTICES.ordinal
                                                        },
                                                    )
                                                    navController.navigate(ShellTabId.INBOX.route) { launchSingleTop = true }
                                                }
                                                in NativeRoute.OPERATIONS_MODULES -> {
                                                    operationsViewModel.load(module.key)
                                                    navController.navigate("native/operations/${module.key}") { launchSingleTop = true }
                                                }
                                                else -> if (!isParentPortal) onOpenWebModule(module.path)
                                            }
                                        }
    val drawerState = androidx.compose.material3.rememberDrawerState(androidx.compose.material3.DrawerValue.Closed)
    val drawerScope = rememberCoroutineScope()
    val drawerVisible = drawerState.currentValue == androidx.compose.material3.DrawerValue.Open ||
        drawerState.targetValue == androidx.compose.material3.DrawerValue.Open
    LaunchedEffect(drawerVisible) { onWorkspaceDrawerVisibility(drawerVisible) }
    val canUseStaffAttendance = visibleKeys.any(ShellNavigationPolicy.staffAttendanceKeys::contains)
    LaunchedEffect(session.user.id, session.school.id, currentRoute == ShellTabId.HOME.route, online, canUseStaffAttendance) {
        if (currentRoute == ShellTabId.HOME.route && online && canUseStaffAttendance) {
            classesViewModel.loadStaffAttendance()
        }
    }
    val scanClockIn = rememberStaffClockIn(
        geoEnabled = classesState.staffAttendance?.geoEnabled == true,
        onClockIn = classesViewModel::clockIn,
        onError = { drawerScope.launch { snackbarHostState.showSnackbar(it) } },
    )
    val homeScheduleViewModel: ScheduleViewModel = hiltViewModel(key = "$accountKey:home-schedule")
    val homeSchedule by homeScheduleViewModel.uiState.collectAsStateWithLifecycle()
    val canReadHomeSchedule = ShellNavigationPolicy.isStaffPortal(session) && "timetable" in visibleKeys
    val canReadHomeAnnouncements = ShellNavigationPolicy.allowsNativeSchoolSession(session) &&
        visibleKeys.any(NativeRoute.NOTIFICATION_MODULES::contains)
    LaunchedEffect(session, currentRoute == ShellTabId.HOME.route, dashboard.snapshot) {
        if (currentRoute == ShellTabId.HOME.route) {
            if (canReadHomeSchedule && dashboard.snapshot?.sections.orEmpty().none { it.key == "today" && it.items.isNotEmpty() }) {
                homeScheduleViewModel.load()
            }
            if (canReadHomeAnnouncements && dashboard.snapshot?.sections.orEmpty().none { it.key == "announcements" && it.items.isNotEmpty() }) {
                communicationViewModel.loadNotifications()
            }
        }
    }
    fun closeDrawer() {
        drawerScope.launch { drawerState.close() }
    }
    BackHandler(enabled = drawerState.isOpen) { closeDrawer() }
    androidx.compose.material3.ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            WorkspaceDrawer(
                session = session,
                homeSelected = currentRoute == ShellTabId.HOME.route,
                inboxSelected = selectedNavigationRoute == ShellTabId.INBOX.route,
                profileSelected = selectedNavigationRoute == ShellTabId.MORE.route,
                parentSelectedKey = when {
                    currentRoute == ShellTabId.HOME.route -> "home"
                    currentRoute == NativeRoute.CHILD_OVERVIEW -> "parent.dashboard"
                    currentRoute == NativeRoute.RESULTS -> "parent.results"
                    currentRoute == NativeRoute.PORTAL_ATTENDANCE -> "parent.attendance"
                    currentRoute == NativeRoute.SCHEDULE -> "parent.timetable"
                    currentRoute.startsWith(NativeRoute.PARENT_FEES) -> "parent.fees"
                    currentRoute == NativeRoute.SCHOOL_CALENDAR -> "parent.calendar"
                    selectedNavigationRoute == ShellTabId.INBOX.route -> "inbox"
                    else -> null
                },
                onInbox = tabs.firstOrNull { it.id == ShellTabId.INBOX }?.let { tab ->
                    { closeDrawer(); navigate(tab) }
                },
                onProfile = tabs.firstOrNull { it.id == ShellTabId.MORE }?.takeIf {
                    visibleKeys.any { key -> key == "profile" || key == "settings" }
                }?.let { tab -> { closeDrawer(); navigate(tab) } },
                onFriendClockIn = if (canUseStaffAttendance) {
                    {
                        closeDrawer()
                        classesViewModel.loadStaffAttendance()
                        classesViewModel.loadProxyColleagues()
                        navController.navigate(NativeRoute.FRIEND_CLOCK_IN) { launchSingleTop = true }
                    }
                } else null,
                onClose = ::closeDrawer,
                onHome = { closeDrawer(); navigate(tabs.first()) },
                onModule = { closeDrawer(); openModule(it) },
                iconForModule = ::moduleIcon,
                onSignOut = { closeDrawer(); onLogout() },
            )
        },
    ) {
    EduCoreAdaptiveLayout(Modifier.fillMaxSize()) { width ->
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                Column {
                    val isHome = currentRoute == ShellTabId.HOME.route
                    val openDrawer: () -> Unit = { drawerScope.launch { drawerState.open() } }
                    val actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
                            ShellNavigationPolicy.visibleModules(session)
                                .firstOrNull { it.key in NativeRoute.NOTIFICATION_MODULES }
                                ?.let { notifications ->
                                    IconButton(onClick = { openModule(notifications) }) {
                                        BadgedBox(badge = { if (communicationState.unreadNotifications > 0) Badge() }) { Icon(EduCoreIcons.Notices, contentDescription = "Notifications") }
                                    }
                                }
                            tabs.firstOrNull { it.id == ShellTabId.MORE && "profile" in visibleKeys }?.let { profile ->
                                IconButton(onClick = { navigate(profile) }) {
                                    val photo = remember(dashboard.staffPhoto) {
                                        dashboard.staffPhoto?.let { bytes ->
                                            runCatching { android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
                                        }
                                    }
                                    if (currentRoute == ShellTabId.HOME.route && photo != null) {
                                        val circle = androidx.compose.foundation.shape.CircleShape
                                        androidx.compose.foundation.Image(
                                            bitmap = photo.asImageBitmap(),
                                            contentDescription = "Profile",
                                            modifier = Modifier.size(34.dp).clip(circle).border(
                                                1.dp, EduCoreColors.Gold600, circle,
                                            ),
                                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                        )
                                    } else {
                                        Icon(tabIcon(ShellTabId.MORE), contentDescription = "Profile")
                                    }
                                }
                            }
                            if (currentRoute != ShellTabId.HOME.route) {
                                IconButton(onClick = onRefresh, enabled = !busy && online) {
                                    Icon(Icons.Default.Refresh, contentDescription = "Refresh workspace")
                                }
                            }
                    }
                    if (isParentPortal) {
                        ParentWorkspaceHeader(
                            title = when (currentRoute) {
                                ShellTabId.HOME.route -> "EduCoreNG"
                                NativeRoute.RESULTS -> "Results"
                                NativeRoute.SCHEDULE -> "Timetable"
                                else -> currentTitle
                            },
                            school = session.school.name,
                            onMenu = openDrawer,
                            actions = actions,
                        )
                    } else if (isHome) {
                        HomeWorkspaceHeader(
                            workspace = if (tabs.any { it.label == "Classes" }) "Teacher Workspace" else session.school.name ?: "Home",
                            onMenu = openDrawer,
                            actions = actions,
                        )
                    } else {
                        EduCoreTopAppBar(
                            title = currentTitle,
                            subtitle = listOfNotNull(session.school.name, session.academicPeriod.termName).joinToString(" · "),
                            navigationIcon = Icons.Default.Menu,
                            navigationDescription = "Open navigation menu",
                            onNavigationClick = openDrawer,
                            actions = actions,
                        )
                    }
                    if (!online) EduCoreOfflineBanner()
                }
            },
        ) { contentPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(contentPadding)) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    NavHost(
                        navController = navController,
                        startDestination = ShellTabId.HOME.route,
                        enterTransition = { androidx.compose.animation.EnterTransition.None },
                        exitTransition = { androidx.compose.animation.ExitTransition.None },
                        popEnterTransition = { androidx.compose.animation.EnterTransition.None },
                        popExitTransition = { androidx.compose.animation.ExitTransition.None },
                        modifier = Modifier.widthIn(max = 1180.dp).fillMaxSize(),
                    ) {
                        tabs.forEach { tab ->
                            composable(tab.id.route) {
                                if (tab.id == ShellTabId.INBOX) {
                                    LaunchedEffect(communicationTabs) {
                                        val selected = communicationState.selectedTab.takeIf { it in communicationTabs } ?: communicationTabs.firstOrNull()
                                        selected?.let { communicationViewModel.selectTab(it.ordinal) }
                                    }
                                    CommunicationCenterScreen(
                                        parentMode = isParentPortal,
                                        state = communicationState,
                                        tabs = communicationTabs,
                                        canCreateEvent = session.can("calendar"),
                                        onBack = { navigate(tabs.first()) },
                                        onTab = communicationViewModel::selectTab,
                                        onNoticeFilter = communicationViewModel::setNoticeFilter,
                                        onMarkRead = communicationViewModel::markRead,
                                        onMarkAllRead = communicationViewModel::markAllRead,
                                        onOpenThread = { threadId ->
                                            communicationViewModel.openThread(threadId)
                                            navController.navigate("native/communications/messages/$threadId")
                                        },
                                        onCompose = {
                                            communicationViewModel.prepareCompose()
                                            navController.navigate(NativeRoute.COMPOSE_MESSAGE)
                                        },
                                        onEventTitle = communicationViewModel::setEventTitle,
                                        onEventDescription = communicationViewModel::setEventDescription,
                                        onEventStartDate = communicationViewModel::setEventStartDate,
                                        onEventEndDate = communicationViewModel::setEventEndDate,
                                        onEventAudience = communicationViewModel::setEventAudience,
                                        onCreateEvent = communicationViewModel::createEvent,
                                        onRetry = { communicationViewModel.selectTab(communicationState.selectedTab.ordinal) },
                                    )
                                } else {
                                    ShellTabScreen(
                                        tab = tab,
                                        session = session,
                                        width = width,
                                        dashboard = dashboard,
                                        appearance = appearance,
                                        onAppearance = onAppearance,
                                        attendance = classesState,
                                        online = online,
                                        onClockIn = scanClockIn,
                                        onClockOut = classesViewModel::clockOut,
                                        onRefreshAttendance = classesViewModel::loadStaffAttendance,
                                                homeSchedule = homeSchedule,
                                        homeNotices = communicationState.notifications,
                                        onRefreshDashboard = onRefreshDashboard,
                                        onModuleClick = openModule,
                                        onLogout = onLogout,
                                    )
                                }
                            }
                        }

                        composable(NativeRoute.SKILLS) {
                            if ("skills" in visibleKeys) NativeSkillsScreen(navController::popBackStack, online)
                        }
                        composable(NativeRoute.STAFF_HISTORY) {
                            if (visibleKeys.any(ShellNavigationPolicy.staffAttendanceKeys::contains)) StaffHistoryScreen(navController::popBackStack)
                        }
                        composable(NativeRoute.STAFF_LEAVE) {
                            if ("staff-leave.self" in visibleKeys) StaffLeaveScreen(navController::popBackStack, online)
                        }
                        composable(NativeRoute.EXAM_DUTIES) {
                            if (!isParentPortal && ("exam-duties" in visibleKeys || "timetable" in visibleKeys)) StaffExamDutiesScreen(navController::popBackStack)
                        }
                        composable(NativeRoute.ADMIN_STAFF_ATTENDANCE) {
                            if (ShellNavigationPolicy.canManageStaffAttendance(session)) {
                                AdminStaffAttendanceScreen(
                                    accountKey = accountKey,
                                    online = online,
                                )
                            }
                        }
                        composable(NativeRoute.CLASSES) {
                            ClassesListScreen(
                                state = classesState,
                                width = width,
                                onSearch = classesViewModel::setClassSearch,
                                onOpenClass = { classId ->
                                    classesViewModel.openClass(classId)
                                    navController.navigate("native/classes/$classId")
                                },
                                onRetry = classesViewModel::loadClasses,
                            )
                        }
                        composable(
                            route = NativeRoute.CLASS_WORKSPACE,
                            arguments = listOf(navArgument("classId") { type = NavType.LongType }),
                        ) { entry ->
                            val classId = requireNotNull(entry.arguments).getLong("classId")
                            ClassWorkspaceScreen(
                                state = classesState,
                                showAttendance = "attendance" in visibleKeys,
                                showScores = visibleKeys.any { it in setOf("scores", "scores.entry") },
                                showSchedule = "timetable" in visibleKeys,
                                onBack = navController::popBackStack,
                                onStudentSearch = classesViewModel::setStudentSearch,
                                onLoadMoreStudents = classesViewModel::loadMoreStudents,
                                onOpenStudent = { selectedClassId, studentId ->
                                    classesViewModel.openStudent(selectedClassId, studentId)
                                    navController.navigate("native/classes/$selectedClassId/students/$studentId")
                                },
                                onOpenAttendance = { selectedClassId ->
                                    classesViewModel.openAttendance(selectedClassId)
                                    navController.navigate("native/classes/$selectedClassId/attendance")
                                },
                                onOpenScores = { selectedClassId, subjectId ->
                                    val termId = session.academicPeriod.termId
                                    scoresViewModel.openSheet(
                                        selectedClassId,
                                        subjectId,
                                        termId,
                                        SCORE_WORKSPACE_CONVENTIONAL,
                                    )
                                    navController.navigate(
                                        "native/scores/$SCORE_WORKSPACE_CONVENTIONAL/$selectedClassId/$subjectId/${termId ?: 0}"
                                    )
                                },
                                onOpenSchedule = { selectedClassId ->
                                    scheduleViewModel.load(classId = selectedClassId)
                                    navController.navigate("native/schedule/$selectedClassId")
                                },
                                onRetry = { classesViewModel.openClass(classId) },
                            )
                        }
                        composable(
                            route = NativeRoute.STUDENT_PROFILE,
                            arguments = listOf(
                                navArgument("classId") { type = NavType.LongType },
                                navArgument("studentId") { type = NavType.LongType },
                            ),
                        ) {
                            StudentProfileScreen(classesState, navController::popBackStack)
                        }
                        composable(
                            route = NativeRoute.ATTENDANCE,
                            arguments = listOf(navArgument("classId") { type = NavType.LongType }),
                        ) { entry ->
                            val attendanceClassId = requireNotNull(entry.arguments).getLong("classId")
                            AttendanceScreen(
                                onOpenDate = { date -> classesViewModel.openAttendance(attendanceClassId, date) },
                                state = classesState,
                                online = online,
                                onBack = navController::popBackStack,
                                onStatus = classesViewModel::updateAttendanceStatus,
                                onMarkAllPresent = classesViewModel::markAllPresent,
                                onDiscardDraft = classesViewModel::discardAttendanceDraft,
                                onSubmit = classesViewModel::submitAttendance,
                            )
                        }
                        composable(NativeRoute.CHILD_OVERVIEW) {
                            if ("parent.dashboard" !in visibleKeys) return@composable
                            ChildOverviewScreen(
                                onBack = navController::popBackStack,
                                onCalendar = if (visibleKeys.any(NativeRoute.CALENDAR_MODULES::contains)) {
                                    { navController.navigate(NativeRoute.SCHOOL_CALENDAR) }
                                } else null,
                                onReports = if ("parent.results" in visibleKeys) {
                                    { id -> scoresViewModel.loadResults(id); navController.navigate(NativeRoute.RESULTS) }
                                } else null,
                                onFees = if ("parent.fees" in visibleKeys) {
                                    { id -> navController.navigate("native/parent-fees?child=$id") }
                                } else null,
                            )
                        }
                        composable(NativeRoute.SCHOOL_CALENDAR) {
                            if (visibleKeys.any(NativeRoute.CALENDAR_MODULES::contains)) SchoolCalendarScreen(navController::popBackStack)
                        }
                        composable(
                            "native/parent-fees?child={child}",
                            arguments = listOf(navArgument("child") { type = NavType.LongType; defaultValue = 0L }),
                        ) { entry ->
                            if ("parent.fees" in visibleKeys) FeesReceiptsScreen(
                                onBack = navController::popBackStack,
                                initialChild = entry.arguments?.getLong("child")?.takeIf { it > 0 },
                            )
                        }
                        composable(NativeRoute.PAYSLIPS) {
                            if (visibleKeys.none(ShellNavigationPolicy.payslipKeys::contains)) return@composable
                            if (ShellNavigationPolicy.isStaffPortal(session)) {
                                androidx.compose.runtime.key(session.school.id, session.user.id) {
                                    PersonalPayslipScreen(onBack = { navController.popBackStack() })
                                }
                            }
                        }
                        composable(NativeRoute.FRIEND_CLOCK_IN) {
                            if (!canUseStaffAttendance) return@composable
                            FriendClockInScreen(
                                state = classesState,
                                online = online,
                                onBack = navController::popBackStack,
                                onRefresh = classesViewModel::loadStaffAttendance,
                                onProxySearch = classesViewModel::setProxySearch,
                                onProxyClockIn = classesViewModel::proxyClockIn,
                            )
                        }
                        composable(NativeRoute.SCORES) {
                            ScoreAssignmentsScreen(
                                state = scoresState,
                                onSearch = scoresViewModel::setSearch,
                                onOpen = { assignment, termId ->
                                    scoresViewModel.openSheet(
                                        assignment.classId,
                                        assignment.subjectId,
                                        termId,
                                        assignment.workspaceType,
                                    )
                                    navController.navigate(
                                        "native/scores/${assignment.workspaceType}/${assignment.classId}/${assignment.subjectId}/${termId ?: 0}"
                                    )
                                },
                                onRetry = scoresViewModel::loadAssignments,
                            )
                        }
                        composable(
                            route = NativeRoute.SCORE_SHEET,
                            arguments = listOf(
                                navArgument("workspaceType") { type = NavType.StringType },
                                navArgument("classId") { type = NavType.LongType },
                                navArgument("subjectId") { type = NavType.LongType },
                                navArgument("termId") { type = NavType.LongType },
                            ),
                        ) { entry ->
                            val arguments = requireNotNull(entry.arguments)
                            val workspaceType = arguments.getString("workspaceType") ?: SCORE_WORKSPACE_CONVENTIONAL
                            val classId = arguments.getLong("classId")
                            val subjectId = arguments.getLong("subjectId")
                            val termId = arguments.getLong("termId").takeIf { it > 0 }
                            ScoreSheetScreen(
                                state = scoresState,
                                onBack = navController::popBackStack,
                                onValue = scoresViewModel::updateScore,
                                onDiscard = scoresViewModel::discardDraft,
                                onSubmit = scoresViewModel::submit,
                                onRetry = { scoresViewModel.openSheet(classId, subjectId, termId, workspaceType) },
                            )
                        }
                        composable(NativeRoute.RESULTS) {
                            PublishedResultsScreen(
                                parentMode = isParentPortal,
                                state = scoresState,
                                onBack = navController::popBackStack,
                                onRetry = { scoresViewModel.retryResults() },
                                onChild = scoresViewModel::loadResults,
                            )
                        }
                        composable(NativeRoute.PARALLEL_LIFECYCLE) {
                            ParallelCurriculumLifecycleScreen(
                                state = parallelLifecycleState,
                                onRefresh = {
                                    parallelLifecycleViewModel.load(
                                        parallelLifecycleState.selectedCurriculumId,
                                        parallelLifecycleState.selectedSessionId,
                                    )
                                },
                                onSelectCurriculum = parallelLifecycleViewModel::selectCurriculum,
                                onSelectSession = parallelLifecycleViewModel::selectSession,
                                onSelectPromotionSessions = parallelLifecycleViewModel::selectPromotionSessions,
                                onPreviewPromotion = parallelLifecycleViewModel::previewPromotion,
                                onExecutePromotion = parallelLifecycleViewModel::executePromotion,
                                onCreateProgramme = parallelLifecycleViewModel::createProgramme,
                                onUpdateProgramme = parallelLifecycleViewModel::updateProgramme,
                                onCreateClass = parallelLifecycleViewModel::createClass,
                                onUpdateClass = parallelLifecycleViewModel::updateClass,
                                onCreateSubject = parallelLifecycleViewModel::createSubject,
                                onUpdateSubject = parallelLifecycleViewModel::updateSubject,
                                onSaveClassSubject = parallelLifecycleViewModel::saveClassSubject,
                                onRemoveClassSubject = parallelLifecycleViewModel::removeClassSubject,
                                onSaveProgrammeGrade = parallelLifecycleViewModel::saveProgrammeGrade,
                                onDeleteProgrammeGrade = parallelLifecycleViewModel::deleteProgrammeGrade,
                                onLoadResults = parallelLifecycleViewModel::loadResults,
                                onLoadStudentResult = parallelLifecycleViewModel::loadStudentResult,
                                onCloseStudentResult = parallelLifecycleViewModel::closeStudentResult,
                                onPublishResult = parallelLifecycleViewModel::publishResult,
                                onUnpublishResult = parallelLifecycleViewModel::unpublishResult,
                                onDownloadResultExport = parallelLifecycleViewModel::downloadResultExport,
                                onDownloadStudentResultPdf = parallelLifecycleViewModel::downloadStudentResultPdf,
                                onCreateArm = parallelLifecycleViewModel::createArm,
                                onUpdateArm = parallelLifecycleViewModel::updateArm,
                                onArchiveArm = parallelLifecycleViewModel::archiveArm,
                                onLoadStudents = parallelLifecycleViewModel::loadStudents,
                                onAssignStudents = parallelLifecycleViewModel::assignStudents,
                                onDownloadAssignmentTemplate = parallelLifecycleViewModel::downloadStudentAssignmentTemplate,
                                onImportAssignments = parallelLifecycleViewModel::importStudentAssignments,
                                onRemoveStudent = parallelLifecycleViewModel::removeStudent,
                                onSaveArmTeacher = parallelLifecycleViewModel::saveArmTeacher,
                                onSaveArmTeachingMode = parallelLifecycleViewModel::saveArmTeachingMode,
                                onSaveGrade = parallelLifecycleViewModel::saveGrade,
                                onDeleteGrade = parallelLifecycleViewModel::deleteGrade,
                                onLoadOperations = parallelLifecycleViewModel::loadOperations,
                                onCreateTimetablePeriod = parallelLifecycleViewModel::createTimetablePeriod,
                                onDeleteTimetablePeriod = parallelLifecycleViewModel::deleteTimetablePeriod,
                                onSaveParallelAttendance = parallelLifecycleViewModel::saveParallelAttendance,
                                onSaveWorkingDays = parallelLifecycleViewModel::saveWorkingDays,
                                onClockInParallelStaff = parallelLifecycleViewModel::clockInParallelStaff,
                                onClockOutParallelStaff = parallelLifecycleViewModel::clockOutParallelStaff,
                                onDownloadAttendanceExport = parallelLifecycleViewModel::downloadAttendanceExport,
                                onLoadSkills = parallelLifecycleViewModel::loadSkills,
                                onSaveSkills = parallelLifecycleViewModel::saveSkills,
                                onSavePromotionRule = parallelLifecycleViewModel::savePromotionRule,
                                onTransfer = parallelLifecycleViewModel::transfer,
                                onDocumentOpened = parallelLifecycleViewModel::consumeDocument,
                            )
                        }
                        composable(NativeRoute.PARALLEL_OPERATIONS) {
                            ParallelCurriculumOperationsScreen(
                                state = parallelLifecycleState,
                                onBack = navController::popBackStack,
                                onLoadContext = parallelLifecycleViewModel::loadOperationsContext,
                                onCreateTimetablePeriod = parallelLifecycleViewModel::createTimetablePeriod,
                                onDeleteTimetablePeriod = parallelLifecycleViewModel::deleteTimetablePeriod,
                                onSaveParallelAttendance = parallelLifecycleViewModel::saveParallelAttendance,
                                onSaveWorkingDays = parallelLifecycleViewModel::saveWorkingDays,
                                onClockInParallelStaff = parallelLifecycleViewModel::clockInParallelStaff,
                                onClockOutParallelStaff = parallelLifecycleViewModel::clockOutParallelStaff,
                                onDownloadAttendanceExport = parallelLifecycleViewModel::downloadAttendanceExport,
                                onDocumentOpened = parallelLifecycleViewModel::consumeDocument,
                            )
                        }
                        composable(
                            route = NativeRoute.SCHEDULE,
                            arguments = listOf(navArgument("classId") { type = NavType.LongType }),
                        ) { entry ->
                            val classId = requireNotNull(entry.arguments).getLong("classId").takeIf { it > 0 }
                            ScheduleScreen(
                                parentMode = isParentPortal,
                                state = scheduleState,
                                onBack = navController::popBackStack,
                                onSection = scheduleViewModel::selectSection,
                                onDay = scheduleViewModel::selectDay,
                                onChild = scheduleViewModel::selectChild,
                                onRetry = {
                                    scheduleViewModel.load(
                                        classId = classId,
                                        childId = scheduleState.workspace?.selectedChildId,
                                    )
                                },
                            )
                        }
                        composable(NativeRoute.PORTAL_ATTENDANCE) {
                            PortalAttendanceScreen(
                                parentMode = isParentPortal,
                                state = portalAttendanceState,
                                onBack = navController::popBackStack,
                                onChild = portalAttendanceViewModel::selectChild,
                                onTerm = portalAttendanceViewModel::selectTerm,
                                onRetry = { portalAttendanceViewModel.load() },
                            )
                        }
                        composable(NativeRoute.REPOSITORY) {
                            AcademicRepositoryScreen(
                                state = academicContentState,
                                onBack = navController::popBackStack,
                                onQuery = academicContentViewModel::setQuery,
                                onSearch = academicContentViewModel::submitSearch,
                                onClass = academicContentViewModel::selectClass,
                                onTerm = academicContentViewModel::selectTerm,
                                onSubject = academicContentViewModel::selectSubject,
                                onLoadMore = academicContentViewModel::loadMoreResources,
                                onOpen = { resourceId ->
                                    academicContentViewModel.openResource(resourceId)
                                    navController.navigate("native/repository/$resourceId")
                                },
                                onRetry = academicContentViewModel::loadRepository,
                                onDocumentOpened = academicContentViewModel::consumeDocument,
                            )
                        }
                        composable(
                            route = NativeRoute.REPOSITORY_RESOURCE,
                            arguments = listOf(navArgument("resourceId") { type = NavType.LongType }),
                        ) { entry ->
                            val resourceId = requireNotNull(entry.arguments).getLong("resourceId")
                            AcademicResourceDetailScreen(
                                state = academicContentState,
                                onBack = navController::popBackStack,
                                onDownload = academicContentViewModel::downloadResource,
                                onRetry = { academicContentViewModel.openResource(resourceId) },
                                onDocumentOpened = academicContentViewModel::consumeDocument,
                            )
                        }
                        composable(NativeRoute.LESSON_PLANS) {
                            LessonPlannerListScreen(
                                state = academicContentState,
                                onBack = navController::popBackStack,
                                onNew = {
                                    academicContentViewModel.newLesson()
                                    navController.navigate("native/lesson-plans/0")
                                },
                                onOpen = { planId ->
                                    academicContentViewModel.openLesson(planId)
                                    navController.navigate("native/lesson-plans/$planId")
                                },
                                onRetry = academicContentViewModel::loadLessons,
                            )
                        }
                        composable(
                            route = NativeRoute.LESSON_EDITOR,
                            arguments = listOf(navArgument("lessonPlanId") { type = NavType.LongType }),
                        ) {
                            LessonPlanEditorScreen(
                                state = academicContentState,
                                online = online,
                                onBack = {
                                    academicContentViewModel.loadLessons()
                                    navController.popBackStack()
                                },
                                onClass = academicContentViewModel::chooseClass,
                                onSubject = academicContentViewModel::chooseSubject,
                                onTerm = academicContentViewModel::chooseTerm,
                                onCurriculum = academicContentViewModel::chooseCurriculum,
                                onDelivery = academicContentViewModel::chooseDelivery,
                                onTopic = academicContentViewModel::updateTopic,
                                onSubtopic = academicContentViewModel::updateSubtopic,
                                onWeek = academicContentViewModel::updateWeek,
                                onDuration = academicContentViewModel::updateDuration,
                                onLessonNumber = academicContentViewModel::updateLessonNumber,
                                onLessonTime = academicContentViewModel::updateLessonTime,
                                onAverageAge = academicContentViewModel::updateAverageAge,
                                onSex = academicContentViewModel::updateSex,
                                onPlanDate = academicContentViewModel::updatePlanDate,
                                onSection = academicContentViewModel::updateSection,
                                onSave = academicContentViewModel::saveLesson,
                                onGenerate = academicContentViewModel::generateLesson,
                                onGenerateNote = { academicContentViewModel.generateNote() },
                                onUpdateNote = academicContentViewModel::updateNote,
                                onPublish = academicContentViewModel::publishLesson,
                                onDownloadPlan = { academicContentViewModel.downloadLesson(false) },
                                onDownloadNote = { academicContentViewModel.downloadLesson(true) },
                                onDocumentOpened = academicContentViewModel::consumeDocument,
                            )
                        }
                        composable(
                            route = NativeRoute.MESSAGE_THREAD,
                            arguments = listOf(navArgument("threadId") { type = NavType.LongType }),
                        ) { entry ->
                            val threadId = requireNotNull(entry.arguments).getLong("threadId")
                            MessageThreadScreen(
                                state = communicationState,
                                onBack = {
                                    communicationViewModel.loadMessages()
                                    navController.popBackStack()
                                },
                                onReplyChange = communicationViewModel::setReplyBody,
                                onReply = communicationViewModel::reply,
                                onAttachmentPicked = communicationViewModel::loadAttachment,
                                onClearAttachment = communicationViewModel::clearAttachment,
                                onDownload = communicationViewModel::download,
                                onRetry = { communicationViewModel.openThread(threadId) },
                                onDocumentOpened = communicationViewModel::consumeDocument,
                            )
                        }
                        composable(NativeRoute.COMPOSE_MESSAGE) {
                            ComposeMessageScreen(
                                state = communicationState,
                                onBack = navController::popBackStack,
                                onRecipient = communicationViewModel::selectRecipient,
                                onSubject = communicationViewModel::setComposeSubject,
                                onBody = communicationViewModel::setComposeBody,
                                onAttachmentPicked = communicationViewModel::loadAttachment,
                                onClearAttachment = communicationViewModel::clearAttachment,
                                onSend = communicationViewModel::compose,
                                onComposed = { threadId ->
                                    navController.navigate("native/communications/messages/$threadId") {
                                        popUpTo(NativeRoute.COMPOSE_MESSAGE) { inclusive = true }
                                    }
                                },
                                onRetry = communicationViewModel::prepareCompose,
                            )
                        }
                        composable(
                            route = NativeRoute.OPERATIONS,
                            arguments = listOf(navArgument("module") { type = NavType.StringType }),
                        ) { entry ->
                            val module = requireNotNull(entry.arguments).getString("module").orEmpty()
                            OperationsScreen(
                                state = operationsState,
                                width = width,
                                onBack = navController::popBackStack,
                                onQuery = operationsViewModel::setQuery,
                                onSection = operationsViewModel::selectSection,
                                onRetry = { operationsViewModel.load(module) },
                            )
                        }
                    }
                }
            }
        }
    }

    }


}

internal object NativeRoute {
    const val CHILD_OVERVIEW = "native/child-overview"
    const val SCHOOL_CALENDAR = "native/school-calendar"
    const val PARENT_FEES = "native/parent-fees"
    const val SKILLS = "native/skills"
    const val STAFF_HISTORY = "native/staff-history"
    const val STAFF_LEAVE = "native/staff-leave"
    const val EXAM_DUTIES = "native/exam-duties"
    const val ADMIN_STAFF_ATTENDANCE = "native/admin-staff-attendance"
    const val PAYSLIPS = "native/payslips"
    const val CLASSES = "native/classes"
    const val CLASS_WORKSPACE = "native/classes/{classId}"
    const val STUDENT_PROFILE = "native/classes/{classId}/students/{studentId}"
    const val ATTENDANCE = "native/classes/{classId}/attendance"
    const val FRIEND_CLOCK_IN = "native/friend-clock-in"
    const val SCORES = "native/scores"
    const val SCORE_SHEET = "native/scores/{workspaceType}/{classId}/{subjectId}/{termId}"
    const val RESULTS = "native/results"
    const val PARALLEL_LIFECYCLE = "native/parallel-curriculum"
    const val PARALLEL_OPERATIONS = "native/parallel-timetable"
    const val SCHEDULE = "native/schedule/{classId}"
    const val PORTAL_ATTENDANCE = "native/portal-attendance"
    const val REPOSITORY = "native/repository"
    const val REPOSITORY_RESOURCE = "native/repository/{resourceId}"
    const val LESSON_PLANS = "native/lesson-plans"
    const val LESSON_EDITOR = "native/lesson-plans/{lessonPlanId}"
    const val MESSAGE_THREAD = "native/communications/messages/{threadId}"
    const val COMPOSE_MESSAGE = "native/communications/compose"
    const val OPERATIONS = "native/operations/{module}"
    val COMMUNICATION_MODULES = setOf(
        "messages", "parent.messages", "student.messages", "notifications.view",
        "parent.notifications", "student.notifications", "calendar.view", "parent.calendar",
        "student.calendar", "announcements",
    )
    val MESSAGE_MODULES = setOf("messages", "parent.messages", "student.messages")
    val NOTIFICATION_MODULES = setOf("notifications.view", "parent.notifications", "student.notifications", "announcements")
    val CALENDAR_MODULES = setOf("calendar.view", "parent.calendar", "student.calendar")
    val OPERATIONS_MODULES = setOf(
        "fees", "parent.fees", "expenses", "payroll", "admissions", "library", "transport",
        "health", "inventory", "hostels", "subjects", "curriculum", "academic-cycle",
    )
}

@Composable
private fun ShellTabScreen(
    tab: ShellTab,
    session: SessionSnapshot,
    width: EduCoreWindowWidth,
    dashboard: DashboardUiState,
    appearance: String,
    onAppearance: (String) -> Unit,
    attendance: ClassesUiState,
    online: Boolean,
    onClockIn: () -> Unit,
    onClockOut: () -> Unit,
    onRefreshAttendance: () -> Unit,
    homeSchedule: ScheduleUiState,
    homeNotices: List<online.educoreng.educore.core.model.NotificationItem>,
    onRefreshDashboard: () -> Unit,
    onModuleClick: (ModuleDescriptor) -> Unit,
    onLogout: () -> Unit,
) {
    val fontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
    val modules = ShellNavigationPolicy.modulesFor(tab.id, session)

    LazyVerticalGrid(
        columns = GridCells.Adaptive(eduCoreScaledLayoutWidth(if (ShellNavigationPolicy.isParent(session)) 146.dp else 150.dp, fontScale)),
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(eduCoreScreenPadding()),
        horizontalArrangement = Arrangement.spacedBy(EduCoreSpacing.Md),
        verticalArrangement = Arrangement.spacedBy(EduCoreSpacing.Md),
    ) {
        when (tab.id) {
            ShellTabId.HOME -> dashboardHomeContent(
                session = session,
                state = dashboard,
                width = width,
                onModuleClick = onModuleClick,
                onRetry = onRefreshDashboard,
                attendance = attendance,
                online = online,
                onClockIn = onClockIn,
                onClockOut = onClockOut,
                onRefreshAttendance = onRefreshAttendance,
                homeSchedule = homeSchedule,
                homeNotices = homeNotices,
            )
            ShellTabId.MORE -> {
                if (modules.any { it.key == "profile" }) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        NativeProfileCard(session, dashboard.staffPhoto)
                    }
                }
                if (modules.any { it.key in setOf("profile", "settings") }) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        EduCoreDashboardCard(Modifier.fillMaxWidth()) {
                            Text("Appearance", style = MaterialTheme.typography.titleMedium)
                            listOf("System", "Light", "Dark").forEach { mode ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    androidx.compose.material3.RadioButton(
                                        selected = appearance == mode,
                                        onClick = { onAppearance(mode) },
                                    )
                                    Text(mode)
                                }
                            }
                        }
                    }
                }
                if (modules.any { it.key in setOf("staff-id", "staff.id") } && session.user.staffId != null) {
                    item(span = { GridItemSpan(maxLineSpan) }) { StaffIdentityCard(session, dashboard) }
                }
                items(
                    items = modules.filterNot { it.key in setOf("profile", "settings", "staff-id", "staff.id") },
                    key = ModuleDescriptor::key,
                    span = { module ->
                        GridItemSpan(if (module.key in ShellNavigationPolicy.payslipKeys) maxLineSpan else 1)
                    },
                ) { module ->
                    ModuleCard(module, onModuleClick)
                }
                item(span = { GridItemSpan(maxLineSpan) }) { EduCorePrimaryButton(text = "Sign out", onClick = onLogout, modifier = Modifier.fillMaxWidth()) }
            }
            ShellTabId.PRIMARY -> {
                if (tab.label == "Staff ID" && session.user.staffId != null) {
                    item(span = { GridItemSpan(maxLineSpan) }) { StaffIdentityCard(session, dashboard) }
                }
                moduleSection(tab, modules, onModuleClick)
            }
            else -> moduleSection(tab, modules, onModuleClick)
        }
    }
}

private fun LazyGridScope.moduleSection(
    tab: ShellTab,
    modules: List<ModuleDescriptor>,
    onModuleClick: (ModuleDescriptor) -> Unit,
) {
    item(span = { GridItemSpan(maxLineSpan) }) {
        EduCoreSectionHeader(
            title = tab.label,
        )
    }
    if (modules.isEmpty()) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            EduCoreEmptyState(
                title = "Nothing available here",
                message = "Your account does not currently have a module in this section.",
            )
        }
    } else {
        items(modules, key = ModuleDescriptor::key) { module -> ModuleCard(module, onModuleClick) }
    }
}

private fun LazyGridScope.moduleHubContent(
    session: SessionSnapshot,
    onModuleClick: (ModuleDescriptor) -> Unit,
    onLogout: () -> Unit,
) {
    item(span = { GridItemSpan(maxLineSpan) }) {
        EduCoreSectionHeader(
            title = "All modules",
            supportingText = "Organized from your current role and permissions",
        )
    }
    ShellNavigationPolicy.groupedModules(session).forEach { (group, modules) ->
        item(key = "header-${group.name}", span = { GridItemSpan(maxLineSpan) }) {
            EduCoreSectionHeader(group.label)
        }
        items(modules, key = ModuleDescriptor::key) { module -> ModuleCard(module, onModuleClick) }
    }
    item(span = { GridItemSpan(maxLineSpan) }) {
        EduCorePrimaryButton(
            text = "Sign out",
            onClick = onLogout,
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null) },
        )
    }
}

@Composable
private fun ModuleCard(
    module: ModuleDescriptor,
    onModuleClick: (ModuleDescriptor) -> Unit,
) {
    EduCoreModuleCard(
        title = module.title,
        subtitle = null,
        icon = moduleIcon(module),
        onClick = { onModuleClick(module) },
        modifier = Modifier.fillMaxWidth(),
    )
}

private fun tabIcon(id: ShellTabId): ImageVector = when (id) {
    ShellTabId.HOME -> Icons.Default.Home
    ShellTabId.PRIMARY -> Icons.Default.School
    ShellTabId.SECONDARY -> Icons.Default.Schedule
    ShellTabId.INBOX -> Icons.Default.Notifications
    ShellTabId.MORE -> Icons.Default.MoreHoriz
}

private fun moduleIcon(module: ModuleDescriptor): ImageVector {
    val key = module.key.lowercase()
    return when {
        key.contains("student") -> EduCoreIcons.Students
        key.contains("class") -> EduCoreIcons.Classes
        key.contains("subject") || key.contains("curriculum") -> EduCoreIcons.Subjects
        key.contains("attendance") -> EduCoreIcons.Attendance
        key.contains("score") -> EduCoreIcons.Scores
        key.contains("timetable") || key.contains("schedule") -> EduCoreIcons.Schedule
        key.contains("lesson") -> EduCoreIcons.LessonPlan
        key.contains("repository") -> EduCoreIcons.Repository
        key.contains("payment") || key.contains("fee") || key.contains("billing") -> EduCoreIcons.Payments
        key.contains("notification") || key.contains("message") || key.contains("notice") -> EduCoreIcons.Notices
        key.contains("setting") -> EduCoreIcons.Settings
        else -> EduCoreIcons.Modules
    }
}

@Composable
private fun StaffIdentityCard(session: SessionSnapshot, dashboard: DashboardUiState) {
    val photo = remember(dashboard.staffPhoto) {
        dashboard.staffPhoto?.let { bytes -> runCatching { android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull() }
    }
    androidx.compose.material3.Surface(
        modifier = Modifier.fillMaxWidth(),
        color = androidx.compose.ui.graphics.Color(0xFF0B1F3A),
        contentColor = androidx.compose.ui.graphics.Color.White,
        shape = MaterialTheme.shapes.large,
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("EduCore  /  Staff identity", color = androidx.compose.ui.graphics.Color(0xFFD4A017), style = MaterialTheme.typography.titleMedium)
            Text(session.school.name.orEmpty(), style = MaterialTheme.typography.bodyMedium)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (photo != null) {
                    androidx.compose.foundation.Image(bitmap = photo.asImageBitmap(), contentDescription = "Staff photograph", modifier = Modifier.size(72.dp), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                }
                Column(Modifier.weight(1f)) {
                    Text(session.user.name, style = MaterialTheme.typography.titleLarge)
                    Text(session.user.roleLabel, style = MaterialTheme.typography.bodyMedium)
                    Text("Staff ID: ${session.user.staffId.orEmpty()}", color = androidx.compose.ui.graphics.Color(0xFFD4A017))
                }
            }
            androidx.compose.runtime.key(session.school.id, session.user.id) {
                StaffIdPdfButton()
            }
        }
    }
}


