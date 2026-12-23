package online.educoreng.educore.presentation

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Surface
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import online.educoreng.educore.core.designsystem.layout.eduCoreScaledLayoutWidth
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import online.educoreng.educore.core.designsystem.component.EduCoreErrorBanner
import online.educoreng.educore.core.designsystem.component.EduCoreDashboardCard
import online.educoreng.educore.core.designsystem.component.EduCoreEmptyState
import online.educoreng.educore.core.designsystem.component.EduCoreErrorState
import online.educoreng.educore.core.designsystem.component.EduCoreLoadingState
import online.educoreng.educore.core.designsystem.component.EduCoreMetricCard
import online.educoreng.educore.core.designsystem.component.EduCoreProfileHeader
import online.educoreng.educore.core.designsystem.component.EduCoreQuickAction
import online.educoreng.educore.core.designsystem.component.EduCoreSectionHeader
import online.educoreng.educore.core.designsystem.component.EduCoreStatusBadge
import online.educoreng.educore.core.designsystem.component.EduCoreTone
import online.educoreng.educore.core.designsystem.component.EduCoreWarningBanner
import online.educoreng.educore.core.designsystem.icon.EduCoreIcons
import online.educoreng.educore.core.designsystem.layout.EduCoreWindowWidth
import online.educoreng.educore.core.designsystem.theme.EduCoreColors
import online.educoreng.educore.core.designsystem.theme.EduCoreSizes
import online.educoreng.educore.core.designsystem.theme.EduCoreSpacing
import online.educoreng.educore.core.model.DashboardItem
import online.educoreng.educore.core.model.DashboardMetric
import online.educoreng.educore.core.model.ModuleDescriptor
import online.educoreng.educore.core.model.SessionSnapshot

internal fun LazyGridScope.dashboardHomeContent(
    session: SessionSnapshot,
    state: DashboardUiState,
    width: EduCoreWindowWidth,
    onModuleClick: (ModuleDescriptor) -> Unit,
    onRetry: () -> Unit,
    attendance: ClassesUiState,
    online: Boolean,
    onClockIn: () -> Unit,
    onClockOut: () -> Unit,
    onRefreshAttendance: () -> Unit,
    homeSchedule: ScheduleUiState,
    homeNotices: List<online.educoreng.educore.core.model.NotificationItem>,
) {
    val staffHome = ShellNavigationPolicy.isStaffPortal(session)
    val visibleModules = ShellNavigationPolicy.visibleModules(session)
    if (ShellNavigationPolicy.isParent(session)) {
        parentDashboardContent(session, state, visibleModules, onModuleClick, onRetry)
        return
    }
    item(key = "profile", span = { GridItemSpan(maxLineSpan) }) {
        if (staffHome) {
            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    firstNameGreeting(timeGreeting(session.serverTime), session.user.name),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(EduCoreIcons.Calendar, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        DateFormat.getDateInstance(DateFormat.FULL).format(Date()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
        val photoBitmap = remember(state.staffPhoto) {
            state.staffPhoto?.let { bytes ->
                runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
            }
        }
        EduCoreProfileHeader(
            name = firstNameGreeting(timeGreeting(session.serverTime), session.user.name),
            role = session.user.roleLabel,
            identifier = session.user.staffId ?: session.user.email,
            modifier = Modifier.fillMaxWidth(),
            avatar = photoBitmap?.let { bitmap ->
                {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "${session.user.name} profile photo",
                        modifier = Modifier
                            .size(EduCoreSizes.LargeAvatar)
                            .clip(MaterialTheme.shapes.large),
                        contentScale = ContentScale.Crop,
                    )
                }
            },
        )
        }
    }

    visibleModules.firstOrNull { it.key == ShellNavigationPolicy.adminAttendanceKey }?.let { module ->
        item(key = "admin-staff-attendance", span = { GridItemSpan(maxLineSpan) }) {
            ParentActionCard("Manage staff attendance", EduCoreIcons.Attendance) { onModuleClick(module) }
        }
    }

    if (visibleModules.any { it.key in ShellNavigationPolicy.staffAttendanceKeys }) {
        item(key = "staff-attendance-card", span = { GridItemSpan(maxLineSpan) }) {
            var now by remember { mutableStateOf(Date()) }
            LaunchedEffect(Unit) { while (true) { now = Date(); delay(1000L) } }
            val record = attendance.staffAttendance
            val clockedIn = record?.today?.clockIn != null
            val clockedOut = record?.today?.clockOut != null
            Surface(color = EduCoreColors.Navy900, contentColor = Color.White, shape = RoundedCornerShape(16.dp)) {
                Column(
                    Modifier.fillMaxWidth().padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val status = when {
                        record == null -> "Attendance status unavailable"
                        clockedOut -> "Completed today"
                        clockedIn -> "Clocked in"
                        else -> "Not clocked in"
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Icon(EduCoreIcons.Attendance, null, Modifier.size(19.dp), tint = EduCoreColors.Gold400)
                        Text("Staff Attendance", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        Surface(color = Color.Transparent, contentColor = EduCoreColors.Gold400, shape = RoundedCornerShape(20.dp), border = androidx.compose.foundation.BorderStroke(1.dp, EduCoreColors.Gold400)) {
                            Text(status, Modifier.padding(horizontal = 7.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Text(
                        DateFormat.getTimeInstance(DateFormat.SHORT).format(now),
                        style = MaterialTheme.typography.headlineLarge,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onClockIn, enabled = online && record != null && !attendance.isSaving && !clockedIn && !clockedOut, colors = ButtonDefaults.buttonColors(containerColor = EduCoreColors.Gold400, contentColor = EduCoreColors.Navy900), modifier = Modifier.weight(1f)) {
                            Text("Clock In")
                        }
                        androidx.compose.material3.OutlinedButton(
                            onClick = onClockOut,
                            enabled = online && !attendance.isSaving && clockedIn && !clockedOut,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White, disabledContentColor = Color.White.copy(alpha = 0.55f)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = if (clockedIn && !clockedOut) 0.9f else 0.4f)),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Clock Out")
                        }
                    }
                    if (record == null && online && !attendance.isLoadingWorkspace) {
                        TextButton(onClick = onRefreshAttendance) {
                            Text("Reload attendance", color = EduCoreColors.Gold400)
                        }
                    }
                    record?.let {
                        androidx.compose.material3.HorizontalDivider(color = Color.White.copy(alpha = 0.24f))
                        Text("This month", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.8f))
                        Row(Modifier.fillMaxWidth()) {
                            AttendanceCount("Present", it.counts.present + it.counts.early, Modifier.weight(1f))
                            AttendanceCount("Late", it.counts.late, Modifier.weight(1f))
                            AttendanceCount("Absent", it.counts.absent, Modifier.weight(1f))
                        }
                    }
                }
            }
        }

    }

    if (visibleModules.any { it.key in ShellNavigationPolicy.staffAttendanceKeys }) {
        attendance.errorMessage?.let { error ->
            item(key = "home-attendance-error", span = { GridItemSpan(maxLineSpan) }) {
                EduCoreErrorBanner(error)
            }
        }
    }

    val snapshot = state.snapshot
    if (staffHome) {
        val staffSections = snapshot?.sections.orEmpty()
        val scheduleModule = visibleModules.firstOrNull { it.key == "timetable" }
        val classesModule = visibleModules.firstOrNull { it.key == "classes" }
        val announcementModule = visibleModules.firstOrNull { it.key in NativeRoute.NOTIFICATION_MODULES }
        val dayName = java.text.SimpleDateFormat("EEEE", java.util.Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("Africa/Lagos") }.format(Date())
        val periods = homeSchedule.workspace?.week.orEmpty()
            .firstOrNull { it.day.equals(dayName, ignoreCase = true) }?.periods.orEmpty()
        val now = java.text.SimpleDateFormat("HH:mm", java.util.Locale.US).apply { timeZone = java.util.TimeZone.getTimeZone("Africa/Lagos") }.format(Date())
        val nextPeriod = periods.filter { period ->
            val start = period.startTime.orEmpty().take(5)
            val end = period.endTime.orEmpty().take(5)
            Regex("[0-9]{2}:[0-9]{2}").matches(start) && Regex("[0-9]{2}:[0-9]{2}").matches(end) && end > now
        }.minByOrNull { it.startTime.orEmpty() }
        if (online && nextPeriod != null && scheduleModule != null) {
            item(key = "staff-next-lesson", span = { GridItemSpan(maxLineSpan) }) {
                StaffHomeSection("today", listOf(DashboardItem(
                    id = nextPeriod.id.toString(), title = if (nextPeriod.startTime.orEmpty().take(5) <= now) "Lesson in progress: ${nextPeriod.subject}" else "Next lesson: ${nextPeriod.subject}",
                    subtitle = nextPeriod.className, supportingText = listOfNotNull(nextPeriod.startTime, nextPeriod.endTime, nextPeriod.venue).joinToString(" · "),
                    status = null, timestamp = null, moduleKey = "timetable"
                )), onOpen = { onModuleClick(scheduleModule) })
            }
        }
        val attendanceModule = visibleModules.firstOrNull { it.key == "attendance" }
        val scoresModule = visibleModules.firstOrNull { it.key in setOf("scores", "scores.entry") && (session.can("scores") || session.can("scores.entry")) }
        item(key = "staff-workday-tasks", span = { GridItemSpan(maxLineSpan) }) {
            StaffWorkdayTasks(session, online, attendanceModule?.let { { onModuleClick(it) } }, scoresModule?.let { { onModuleClick(it) } })
        }
        val shortcuts = visibleModules.filter { it.key in setOf("skills", "staff-attendance.self", "staff-leave.self", "exam-duties", "payslip", "payslips") }
        if (shortcuts.isNotEmpty()) {
            item(key = "staff-shortcuts-heading", span = { GridItemSpan(maxLineSpan) }) { Text("My tools", style = MaterialTheme.typography.titleMedium) }
            shortcuts.forEach { module ->
                item(key = "staff-shortcut-${module.key}") { ParentActionCard(module.title, moduleIconForDashboard(module)) { onModuleClick(module) } }
            }
        }
        val schedule = staffSections.firstOrNull { it.key == "today" }?.items.orEmpty().ifEmpty {
            periods.map { period ->
                DashboardItem(
                    id = period.id.toString(),
                    title = period.subject,
                    subtitle = period.className,
                    supportingText = listOfNotNull(period.startTime, period.endTime).joinToString("–") +
                        period.venue?.let { " $it" }.orEmpty(),
                    status = null,
                    timestamp = null,
                    moduleKey = "timetable",
                )
            }
        }
        val announcements = staffSections.firstOrNull { it.key == "announcements" }?.items.orEmpty().ifEmpty {
            homeNotices.filter { it.deepLink.type == "announcement" }.map {
                DashboardItem(it.id.toString(), it.title, null, it.body, null, it.publishedAt, announcementModule?.key)
            }
        }
        scheduleModule?.let { module ->
            item(key = "staff-section-today", span = { GridItemSpan(maxLineSpan) }) {
                StaffHomeSection("today", schedule, onOpen = { onModuleClick(module) }, emptyMessage = when {
                    homeSchedule.isLoading || state.isLoading -> "Loading today’s schedule…"
                    homeSchedule.errorMessage != null -> "Today’s schedule is currently unavailable."
                    else -> "No lessons scheduled for today."
                })
            }
        }
        classesModule?.let { module ->
            val classes = staffSections.firstOrNull { it.key == "classes" }?.items.orEmpty()
            if (classes.isNotEmpty()) item(key = "staff-section-classes", span = { GridItemSpan(maxLineSpan) }) {
                StaffHomeSection("classes", classes, onOpen = { onModuleClick(module) })
            }
        }
        announcementModule?.let { module ->
            item(key = "staff-section-announcements", span = { GridItemSpan(maxLineSpan) }) {
                StaffHomeSection("announcements", announcements, onOpen = { onModuleClick(module) },
                    emptyMessage = if (state.isLoading) "Loading announcements…" else "No announcements to show.",
                )
            }
        }
    }
    if (snapshot == null) {
        val dashboardError = state.errorMessage
        item(key = "dashboard-state", span = { GridItemSpan(maxLineSpan) }) {
            when {
                state.isLoading -> EduCoreLoadingState(message = "Loading your workspace")
                dashboardError != null -> EduCoreErrorState(
                    message = dashboardError,
                    title = "Dashboard unavailable",
                    onRetry = onRetry,
                )
                else -> EduCoreEmptyState(
                    title = "No dashboard data",
                    message = "Refresh to load your current EduCore workspace.",
                    actionLabel = "Refresh",
                    onAction = onRetry,
                )
            }
        }
        return
    }

    if (snapshot.isFromCache) {
        item(key = "cached-dashboard", span = { GridItemSpan(maxLineSpan) }) {
            EduCoreWarningBanner(
                title = "Saved dashboard",
                message = snapshot.cachedAtEpochMs?.let { "Last updated ${formatCacheTime(it)}" }
                    ?: "Live data could not be reached; saved information is shown.",
            )
        }
    }

    val restricted = session.user.portal.lowercase() in setOf("admin", "platform", "student") || session.user.roleKey.lowercase() in setOf("accountant", "finance_officer", "bursar")
    if (staffHome) {
        val compactSections = listOf("today", "classes", "announcements")
        if (!restricted) {
            snapshot.sections.filterNot { it.key in compactSections }.forEach { section ->
                item(key = "section-${section.key}", span = { GridItemSpan(maxLineSpan) }) {
                    DashboardSectionCard(section.title, section.items, visibleModules, onModuleClick, width == EduCoreWindowWidth.Compact)
                }
            }
        }
        return
    }
    if (restricted) {
        if (ShellNavigationPolicy.isStaffPortal(session) &&
            visibleModules.any { it.key in setOf("announcements", "notifications.view") }
        ) {
            snapshot.sections.firstOrNull { it.key == "announcements" }?.let { section ->
                item(key = "section-announcements", span = { GridItemSpan(maxLineSpan) }) {
                    DashboardSectionCard(
                        title = section.title,
                        items = section.items,
                        modules = visibleModules,
                        onModuleClick = onModuleClick,
                        compact = width == EduCoreWindowWidth.Compact,
                    )
                }
            }
        }
        return
    }

    item(key = "overview-header", span = { GridItemSpan(maxLineSpan) }) {
        val copy = dashboardOverviewCopy(session)
        EduCoreSectionHeader(
            title = copy.first,
            supportingText = "${copy.second} · Updated ${sourceTime(snapshot.generatedAt)}",
        )
    }
    items(snapshot.metrics, key = DashboardMetric::key) { metric ->
        EduCoreMetricCard(
            label = metric.label,
            value = metric.displayValue,
            icon = metricIcon(metric),
            tone = metric.tone.toEduCoreTone(),
            modifier = Modifier.fillMaxWidth(),
        )
    }

    snapshot.sections.forEach { section ->
        item(key = "section-${section.key}", span = { GridItemSpan(maxLineSpan) }) {
            DashboardSectionCard(
                title = section.title,
                items = section.items,
                modules = visibleModules,
                onModuleClick = onModuleClick,
                compact = width == EduCoreWindowWidth.Compact,
            )
        }
    }
}

private fun LazyGridScope.parentDashboardContent(
    session: SessionSnapshot,
    state: DashboardUiState,
    modules: List<ModuleDescriptor>,
    onModuleClick: (ModuleDescriptor) -> Unit,
    onRetry: () -> Unit,
) {
    item(key = "parent-welcome", span = { GridItemSpan(maxLineSpan) }) {
        Surface(
            color = EduCoreColors.Navy900, contentColor = Color.White,
            shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Parent portal", style = MaterialTheme.typography.labelLarge, color = EduCoreColors.Gold400)
                Text(firstNameGreeting(timeGreeting(session.serverTime), session.user.name), style = MaterialTheme.typography.headlineSmall)
                session.academicPeriod.termName?.takeIf(String::isNotBlank)?.let { term ->
                    Text(term, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFD8E4F4))
                }
            }
        }
    }
    val permitted = modules.associateBy { it.key }
    val destinations = parentDestinations.filter { it.key in permitted }
    val inbox = modules.firstOrNull { it.key == "parent.notifications" }
        ?: modules.firstOrNull { it.key == "parent.messages" }
    if (destinations.isNotEmpty() || inbox != null) {
        item(key = "parent-actions-heading", span = { GridItemSpan(maxLineSpan) }) {
            Text("Quick access", style = MaterialTheme.typography.titleMedium)
        }
        items(destinations, key = { "action:${it.key}" }) { destination ->
            ParentActionCard(destination.label, destination.icon) { onModuleClick(permitted.getValue(destination.key)) }
        }
        inbox?.let { module ->
            item(key = "action:inbox") {
                ParentActionCard("Inbox", EduCoreIcons.Notices) { onModuleClick(module) }
            }
        }
    }
    val snapshot = state.snapshot
    if (snapshot == null) {
        item(key = "parent-dashboard-state", span = { GridItemSpan(maxLineSpan) }) {
            when {
                state.isLoading -> EduCoreLoadingState(message = "Loading family overview")
                state.errorMessage != null -> EduCoreErrorState(state.errorMessage, title = "Family overview unavailable", onRetry = onRetry)
                else -> EduCoreEmptyState("No dashboard data", "Refresh to load your school updates.", actionLabel = "Refresh", onAction = onRetry)
            }
        }
        return
    }
    if (snapshot.isFromCache) item(key = "parent-cached", span = { GridItemSpan(maxLineSpan) }) {
        EduCoreWarningBanner(title = "Saved dashboard", message = "Live data could not be reached; saved information is shown.")
    }
    if (snapshot.metrics.isNotEmpty()) {
        item(key = "parent-overview-heading", span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Family overview", style = MaterialTheme.typography.titleMedium)
                Text("Updated ${sourceTime(snapshot.generatedAt)}", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        items(snapshot.metrics, key = { "parent-metric:${it.key}" }) { metric ->
            EduCoreDashboardCard(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(metric.displayValue, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text(metric.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
    snapshot.sections.forEach { section ->
        item(key = "parent-section:${section.key}", span = { GridItemSpan(maxLineSpan) }) {
            DashboardSectionCard(section.title, section.items, modules, onModuleClick, compact = false)
        }
    }
}

private fun dashboardOverviewCopy(session: SessionSnapshot): Pair<String, String> {
    val portal = session.user.portal.lowercase()
    val role = session.user.roleKey.lowercase()

    return when {
        portal == "platform" -> "Platform pulse" to "Schools, subscriptions and platform activity"
        portal == "parent" -> "Family overview" to "Your child's school activity at a glance"
        portal == "student" -> "My progress" to "Academics, attendance and upcoming work"
        role in setOf("accountant", "finance_officer", "bursar") ->
            "Financial overview" to "Collections, balances and finance operations"
        portal == "admin" -> "School pulse" to "Priority academic and operational indicators"
        role.contains("teacher") || role in setOf("hod", "head_of_department", "director_of_studies") ->
            "Today at a glance" to "Teaching, classes and tasks that need attention"
        else -> "Today at a glance" to "Your school updates"
    }
}

private fun quickActionsSupportingText(session: SessionSnapshot): String {
    val portal = session.user.portal.lowercase()
    val role = session.user.roleKey.lowercase()

    return when {
        portal == "platform" -> "Priority platform operations"
        portal == "parent" -> "Common family tasks"
        portal == "student" -> "Your most-used school tasks"
        role in setOf("accountant", "finance_officer", "bursar") -> "Priority finance tasks"
        portal == "admin" -> "Priority school operations"
        role.contains("teacher") || role in setOf("hod", "head_of_department", "director_of_studies") ->
            "Most common teaching tasks"
        else -> "Shortcuts for your responsibilities"
    }
}

@Composable
private fun SubscriptionCountdownTile(session: SessionSnapshot) {
    val access = session.access
    val state = access.state.lowercase()
    val expiryEpochMs = parseIsoEpoch(access.expiresAt)
    val referenceEpochMs = parseIsoEpoch(session.serverTime) ?: System.currentTimeMillis()
    val remainingMs = expiryEpochMs?.minus(referenceEpochMs)
    val dayMs = 86_400_000.0

    val statusLabel = when (state) {
        "free" -> "Free plan"
        "expiring_soon" -> "Expiring soon"
        "grace" -> "Grace period"
        "expired" -> "Expired"
        "suspended" -> "Suspended"
        "inactive", "missing" -> "Unavailable"
        else -> "Active"
    }

    val tone = when (state) {
        "free", "allowed", "trial" -> EduCoreTone.Success
        "expiring_soon", "grace" -> EduCoreTone.Warning
        "expired", "suspended", "inactive", "missing" -> EduCoreTone.Danger
        else -> EduCoreTone.Neutral
    }

    val countdown = when {
        state == "free" -> "No expiry"
        expiryEpochMs == null -> statusLabel
        state == "grace" && remainingMs != null && remainingMs > 0 -> {
            val days = ceil(remainingMs / dayMs).toLong().coerceAtLeast(1L)
            if (days == 1L) "1 day grace remaining" else "$days days grace remaining"
        }
        remainingMs != null && remainingMs > 0 -> {
            val days = ceil(remainingMs / dayMs).toLong()
            if (days == 1L) "1 day remaining" else "$days days remaining"
        }
        remainingMs != null && remainingMs == 0L -> if (state == "grace") "Grace ends today" else "Expires today"
        else -> "Expired"
    }

    val dateLine = expiryEpochMs?.let {
        val label = if (state == "grace") "Grace ends" else "Expiry date"
        "$label: ${DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(it))}"
    } ?: when (state) {
        "free" -> "Your school currently has no subscription expiry date."
        else -> "Subscription expiry date is not available."
    }

    EduCoreDashboardCard(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(EduCoreSpacing.Sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(EduCoreSpacing.Md),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(EduCoreSpacing.Xs),
                ) {
                    Text(
                        text = "Subscription status",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = countdown,
                        style = MaterialTheme.typography.headlineSmall,
                    )
                }
                EduCoreStatusBadge(statusLabel, tone)
            }
            Text(
                text = dateLine,
                style = MaterialTheme.typography.bodySmall,
                color = EduCoreColors.Muted500,
            )
            if (access.message.isNotBlank() && state in setOf("expiring_soon", "grace", "expired")) {
                Text(
                    text = access.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AttendanceCount(label: String, value: Int, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.8f))
        Text(value.toString(), style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun StaffHomeSection(key: String, items: List<DashboardItem>, onOpen: () -> Unit, emptyMessage: String = "") {
    val (title, action, icon) = when (key) {
        "today" -> Triple("Today’s Schedule", "View Timetable", EduCoreIcons.Calendar)
        "classes" -> Triple("My Classes (${items.size})", "Manage Classes", EduCoreIcons.Classes)
        else -> Triple("Announcements", "View All", EduCoreIcons.Notices)
    }
    val twoClassWidth = eduCoreScaledLayoutWidth(360.dp, LocalDensity.current.fontScale)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val classColumns = if (key == "classes" && maxWidth >= twoClassWidth) 2 else 1
        Column {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(icon, null, Modifier.size(19.dp), tint = MaterialTheme.colorScheme.primary)
                Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onOpen) { Text(action, style = MaterialTheme.typography.labelMedium) }
            }
            if (items.isEmpty() && emptyMessage.isNotBlank()) {
                EduCoreDashboardCard(Modifier.fillMaxWidth()) {
                    Text(emptyMessage, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            val groups = items.chunked(classColumns)
            groups.forEach { group ->
                Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    group.forEach { entry ->
                        Surface(onClick = onOpen, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp), border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
                            Row(Modifier.padding(9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val schedule = entry.supportingText.orEmpty()
                                if (key == "today") Text(schedule.substringBefore(' '), style = MaterialTheme.typography.labelMedium)
                                else Icon(if (key == "classes") EduCoreIcons.Students else icon, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                Column(Modifier.weight(1f)) {
                                    Text(listOfNotNull(entry.title, entry.subtitle.takeIf { key == "today" }).joinToString(" – "), style = MaterialTheme.typography.titleSmall)
                                    val detail = if (key == "today") schedule.substringAfter(' ', "") else listOfNotNull(entry.supportingText, entry.subtitle.takeIf { key == "announcements" }).joinToString(" · ")
                                    if (detail.isNotBlank()) Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("›", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                    if (classColumns == 2 && group.size == 1) Box(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun DashboardSectionCard(
    title: String,
    items: List<DashboardItem>,
    modules: List<ModuleDescriptor>,
    onModuleClick: (ModuleDescriptor) -> Unit,
    compact: Boolean,
) {
    EduCoreDashboardCard(Modifier.fillMaxWidth()) {
        EduCoreSectionHeader(title = title, actionLabel = null)
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = EduCoreSpacing.Sm),
            verticalArrangement = Arrangement.spacedBy(EduCoreSpacing.Md),
        ) {
            items.forEachIndexed { index, item ->
                val module = item.moduleKey?.let { key -> modules.firstOrNull { it.key == key } }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(EduCoreSpacing.Xs),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(EduCoreSpacing.Sm),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall)
                            item.subtitle?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            item.supportingText?.let {
                                Text(it, style = MaterialTheme.typography.labelSmall, color = EduCoreColors.Muted500)
                            }
                            item.timestamp?.let {
                                Text(sourceTime(it), style = MaterialTheme.typography.labelSmall, color = EduCoreColors.Muted500)
                            }
                        }
                        item.status?.let { status -> EduCoreStatusBadge(status, status.toStatusTone()) }
                    }
                    if (module != null && !compact) {
                        EduCoreQuickAction(
                            label = "Open ${module.title}",
                            icon = moduleIconForDashboard(module),
                            onClick = { onModuleClick(module) },
                        )
                    }
                }
                if (index != items.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}

private fun DashboardMetric.toIconKey(): String = moduleKey ?: key

private fun metricIcon(metric: DashboardMetric): ImageVector {
    val key = metric.toIconKey().lowercase()
    return when {
        key.contains("student") -> EduCoreIcons.Students
        key.contains("staff") || key.contains("school") -> EduCoreIcons.Teacher
        key.contains("attendance") -> EduCoreIcons.Attendance
        key.contains("revenue") || key.contains("billed") || key.contains("outstanding") || key.contains("expense") -> EduCoreIcons.Payments
        key.contains("exam") || key.contains("dut") -> EduCoreIcons.ExamDuties
        key.contains("class") -> EduCoreIcons.Classes
        key.contains("route") || key.contains("bus") -> EduCoreIcons.Schedule
        key.contains("alert") || key.contains("medication") -> EduCoreIcons.Notices
        key.contains("average") || key.contains("position") -> EduCoreIcons.Scores
        else -> EduCoreIcons.Dashboard
    }
}

private fun moduleIconForDashboard(module: ModuleDescriptor): ImageVector {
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

private fun String.toEduCoreTone(): EduCoreTone = when (lowercase()) {
    "brand" -> EduCoreTone.Brand
    "accent" -> EduCoreTone.Accent
    "success" -> EduCoreTone.Success
    "warning" -> EduCoreTone.Warning
    "danger" -> EduCoreTone.Danger
    "info" -> EduCoreTone.Info
    "purple" -> EduCoreTone.Purple
    else -> EduCoreTone.Neutral
}

private fun String.toStatusTone(): EduCoreTone = when (lowercase()) {
    "active", "published", "present", "paid" -> EduCoreTone.Success
    "inactive", "failed", "suspended", "attention" -> EduCoreTone.Danger
    "pending", "review", "duty", "late" -> EduCoreTone.Warning
    else -> EduCoreTone.Neutral
}

private fun timeGreeting(serverTime: String?): String {
    val calendar = Calendar.getInstance()
    parseIsoEpoch(serverTime)?.let { calendar.timeInMillis = it }
    return when (calendar.get(Calendar.HOUR_OF_DAY)) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        else -> "Good evening"
    }
}

private fun parseIsoEpoch(value: String?): Long? {
    if (value.isNullOrBlank()) return null

    val withoutFraction = value.trim().replace(
        Regex("\\.\\d+(?=(Z|[+-]\\d{2}:\\d{2})$)"),
        "",
    )
    val normalized = when {
        withoutFraction.endsWith("Z") -> withoutFraction.dropLast(1) + "+0000"
        Regex("[+-]\\d{2}:\\d{2}$").containsMatchIn(withoutFraction) ->
            withoutFraction.dropLast(3) + withoutFraction.takeLast(2)
        else -> withoutFraction
    }

    return runCatching {
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US).apply {
            isLenient = false
        }.parse(normalized)?.time
    }.getOrNull()
}

private fun formatCacheTime(epochMs: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(epochMs))

private fun sourceTime(value: String): String = value
    .replace('T', ' ')
    .substringBefore('+')
    .removeSuffix("Z")
    .take(19)
