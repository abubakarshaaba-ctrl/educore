package online.educoreng.educore.presentation

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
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
    onAttendance: () -> Unit,
) {
    item(key = "profile", span = { GridItemSpan(maxLineSpan) }) {
        val photoBitmap = remember(state.staffPhoto) {
            state.staffPhoto?.let { bytes ->
                runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
            }
        }
        EduCoreProfileHeader(
            name = "${timeGreeting(session.serverTime)}, ${session.user.name}",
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

    if (ShellNavigationPolicy.visibleModules(session).any { it.key in setOf("staff-attendance", "staff-attendance.self") }) {
        item(key = "staff-attendance-card", span = { GridItemSpan(maxLineSpan) }) {
            var now by remember { mutableStateOf(Date()) }
            LaunchedEffect(Unit) { while (true) { now = Date(); delay(1000L) } }
            val record = attendance.staffAttendance
            Surface(color = Color(0xFF0B1F3A), contentColor = Color.White, shape = MaterialTheme.shapes.large) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Staff Attendance", color = Color(0xFFD4A017), style = MaterialTheme.typography.titleMedium)
                    Text(DateFormat.getTimeInstance(DateFormat.MEDIUM).format(now), style = MaterialTheme.typography.headlineLarge)
                    Text(DateFormat.getDateInstance(DateFormat.FULL).format(now), style = MaterialTheme.typography.bodySmall)
                    Text(when {
                        record == null -> "Attendance status unavailable"
                        record.today?.clockOut != null -> "Completed for today"
                        record.today?.clockIn != null -> "Clocked in"
                        else -> "Not clocked in"
                    })
                    Button(onClick = onAttendance, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD4A017), contentColor = Color(0xFF0B1F3A)), modifier = Modifier.fillMaxWidth()) {
                        Text(when { record?.today?.clockOut != null -> "View attendance"; record?.today?.clockIn != null -> "Clock out"; else -> "Clock in / attendance" })
                    }
                }
            }
        }
        attendance.staffAttendance?.let { record ->
            item(key = "personal-attendance-counts", span = { GridItemSpan(maxLineSpan) }) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EduCoreMetricCard("Present", record.counts.present.toString(), Modifier.weight(1f), tone = EduCoreTone.Success)
                    EduCoreMetricCard("Late", record.counts.late.toString(), Modifier.weight(1f), tone = EduCoreTone.Warning)
                    EduCoreMetricCard("Absent", record.counts.absent.toString(), Modifier.weight(1f), tone = EduCoreTone.Danger)
                }
            }
        }
    }

    if (session.user.portal.equals("parent", true)) {
        item(key = "family-header", span = { GridItemSpan(maxLineSpan) }) {
            Surface(color = Color(0xFF0B1F3A), contentColor = Color.White, shape = MaterialTheme.shapes.large) {
                Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Parent workspace", color = Color(0xFFD4A017), style = MaterialTheme.typography.titleMedium)
                    Text(session.school.name.orEmpty(), style = MaterialTheme.typography.headlineSmall)
                    Text("Your children's school activity, attendance and updates.", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
    val snapshot = state.snapshot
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
    val visibleModules = ShellNavigationPolicy.visibleModules(session)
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
