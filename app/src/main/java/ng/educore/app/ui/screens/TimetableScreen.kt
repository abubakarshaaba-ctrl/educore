package ng.educore.app.ui.screens

import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ng.educore.app.core.designsystem.components.EduCoreCard
import ng.educore.app.core.designsystem.components.HairlineListRow
import ng.educore.app.core.designsystem.components.SectionHeader
import ng.educore.app.core.designsystem.components.SegmentedTabBar
import ng.educore.app.core.designsystem.components.formatHumanDateTime
import ng.educore.app.core.designsystem.theme.ChampagneGold
import ng.educore.app.core.designsystem.theme.Emerald
import ng.educore.app.core.designsystem.theme.MidnightNavy
import ng.educore.app.core.designsystem.theme.PureWhite
import ng.educore.app.core.utils.PdfExportHelper
import ng.educore.app.ui.AppUiState
import ng.educore.app.ui.isFormTeacherRole
import ng.educore.app.ui.isSubjectTeacherRole
import ng.educore.app.ui.portalRole
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private fun parseIsoToMillis(dateStr: String, timeHint: String = "", defaultHour: Int = 9): Long? {
    val cleanDate = dateStr.trim().take(10)
    if (cleanDate.isBlank()) return null
    val cal = Calendar.getInstance()
    val parsedDate = runCatching { SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(cleanDate) }.getOrNull()
        ?: return null
    cal.time = parsedDate
    var hour = defaultHour
    var minute = 0
    val firstTime = Regex("(\\d{1,2}):(\\d{2})\\s*(am|pm)?", RegexOption.IGNORE_CASE).find(timeHint)
    if (firstTime != null) {
        var h = firstTime.groupValues[1].toIntOrNull() ?: defaultHour
        val m = firstTime.groupValues[2].toIntOrNull() ?: 0
        val amPm = firstTime.groupValues[3].lowercase(Locale.US)
        if (amPm == "pm" && h < 12) h += 12
        if (amPm == "am" && h == 12) h = 0
        hour = h.coerceIn(0, 23)
        minute = m.coerceIn(0, 59)
    }
    cal.set(Calendar.HOUR_OF_DAY, hour)
    cal.set(Calendar.MINUTE, minute)
    cal.set(Calendar.SECOND, 0)
    return cal.timeInMillis
}

private fun launchAddToPhoneCalendar(
    context: Context,
    title: String,
    description: String,
    location: String,
    startDate: String,
    endDate: String = "",
    timeHint: String = "",
) {
    val startMillis = parseIsoToMillis(startDate, timeHint, 9) ?: System.currentTimeMillis()
    val endMillis = parseIsoToMillis(endDate.ifBlank { startDate }, "", 11)
        ?.takeIf { it > startMillis }
        ?: (startMillis + 2 * 60 * 60 * 1000L)

    val intent = Intent(Intent.ACTION_INSERT).apply {
        data = CalendarContract.Events.CONTENT_URI
        putExtra(CalendarContract.Events.TITLE, title)
        putExtra(CalendarContract.Events.DESCRIPTION, description)
        if (location.isNotBlank()) putExtra(CalendarContract.Events.EVENT_LOCATION, location)
        putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
        putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
    }
    runCatching {
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, "No calendar app found on this device.", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun TimetableScreen(
    state: AppUiState,
    onCreateEvent: (title: String, description: String, startDate: String, endDate: String, category: String, audience: String) -> Unit = { _, _, _, _, _, _ -> },
    onToggleReminders: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val portalRole = state.user?.portalRole().orEmpty()
    val isFormTeacher = state.isFormTeacherRole()
    val isSubjectTeacher = state.isSubjectTeacherRole()
    val showDualSwitcher = portalRole == "teacher" && isFormTeacher && isSubjectTeacher
    val showDutyTab = portalRole in listOf("super_admin", "admin", "teacher", "accountant", "admission_officer")
    val canCreateEvents = portalRole in listOf("super_admin", "admin")

    val tabs = remember(showDutyTab) {
        buildList {
            add("class" to "Schedule")
            add("exam" to "Exams")
            if (showDutyTab) add("duty" to "Duty")
            add("calendar" to "Events")
        }
    }
    var activeTab by remember { mutableStateOf("class") }
    var scheduleMode by remember(showDualSwitcher) {
        mutableStateOf(if (isFormTeacher) "class" else "subject")
    }
    var viewMode by remember { mutableStateOf("day") }
    val daysOfWeek = remember { listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday") }
    val todayDayName = remember {
        val raw = SimpleDateFormat("EEEE", Locale.US).format(Date())
        if (raw in daysOfWeek) raw else "Monday"
    }
    var selectedDay by remember { mutableStateOf(todayDayName) }
    var showEventDialog by remember { mutableStateOf(false) }

    val filteredLessons = remember(state.timetable, scheduleMode, showDualSwitcher) {
        if (!showDualSwitcher) {
            state.timetable
        } else {
            val tagged = state.timetable.filter { it.source.equals(scheduleMode, ignoreCase = true) }
            tagged.ifEmpty {
                if (scheduleMode == "class") state.timetable else emptyList()
            }
        }
    }

    val activeClassName = state.classArmOptions.firstOrNull { it.isFormTutor }?.name
        ?: state.classArmOptions.firstOrNull()?.name
        ?: state.scoreAssignments.firstOrNull()?.className
        ?: "Assigned Class"

    val sessionLabel = state.tenant?.current_session?.takeIf { it.isNotBlank() } ?: "Current Session"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Timetable", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                state.tenant?.let {
                    listOfNotNull(
                        it.current_term.takeIf { s -> s.isNotBlank() },
                        it.current_session.takeIf { s -> s.isNotBlank() },
                    ).joinToString(" · ")
                }.orEmpty().ifBlank { "Active school schedule" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SegmentedTabBar(
            options = tabs,
            selectedKey = activeTab,
            onSelect = { activeTab = it },
        )

        EduCoreCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    Icons.Outlined.NotificationsActive,
                    contentDescription = null,
                    tint = if (state.timetableRemindersEnabled) ChampagneGold else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Class & exam alerts",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        if (state.timetableRemindersEnabled) {
                            "Daily schedule & exam-day alerts enabled"
                        } else {
                            "Get notified on exam days and active school mornings"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = state.timetableRemindersEnabled,
                    onCheckedChange = onToggleReminders,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("timetable_reminders_switch"),
                )
            }
        }

        when (activeTab) {
            "class" -> {
                if (showDualSwitcher) {
                    SegmentedTabBar(
                        options = listOf(
                            "class" to "Class Timetable",
                            "subject" to "Subject Schedule",
                        ),
                        selectedKey = scheduleMode,
                        onSelect = { scheduleMode = it },
                    )
                }

                EduCoreCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    if (scheduleMode == "subject" && showDualSwitcher) {
                                        "Teaching Schedule"
                                    } else {
                                        activeClassName
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    if (filteredLessons.isEmpty()) "$sessionLabel · No periods placed"
                                    else "$sessionLabel · ${filteredLessons.size} periods",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            ) {
                                Row(modifier = Modifier.padding(3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    listOf("day" to "Day", "week" to "Week").forEach { (mode, label) ->
                                        val active = viewMode == mode
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 48.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (active) MidnightNavy else Color.Transparent)
                                                .clickable { viewMode = mode }
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                        ) {
                                            Text(
                                                label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (active) PureWhite else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (viewMode == "day") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                daysOfWeek.forEach { day ->
                                    val selected = selectedDay == day
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) ChampagneGold else MaterialTheme.colorScheme.surface,
                                        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clickable { selectedDay = day },
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 12.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                day.take(3),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) MidnightNavy else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (viewMode == "day") {
                    val dayEntries = filteredLessons.filter {
                        it.day.equals(selectedDay, ignoreCase = true) ||
                            it.day.startsWith(selectedDay.take(3), ignoreCase = true)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("$selectedDay periods", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (filteredLessons.isNotEmpty()) {
                            OutlinedButton(
                                onClick = {
                                    val titleLabel = if (scheduleMode == "subject" && showDualSwitcher) "Teaching Schedule" else activeClassName
                                    val periodLabel = state.tenant?.let {
                                        listOfNotNull(
                                            it.current_term.takeIf { s -> s.isNotBlank() },
                                            it.current_session.takeIf { s -> s.isNotBlank() },
                                        ).joinToString(" · ")
                                    }.orEmpty()
                                    PdfExportHelper.shareTimetablePdf(
                                        context = context,
                                        schoolName = state.tenant?.name.orEmpty(),
                                        scheduleTitle = titleLabel,
                                        termSession = periodLabel,
                                        entries = filteredLessons,
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("timetable_export_pdf_button"),
                            ) {
                                Icon(Icons.Outlined.PictureAsPdf, contentDescription = "Export Timetable PDF", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Timetable PDF", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    EduCoreCard {
                        if (dayEntries.isEmpty()) {
                            HairlineListRow(
                                title = "No periods on $selectedDay",
                                subtitle = "Lessons scheduled for $selectedDay will appear here.",
                                showDivider = false,
                            )
                        } else {
                            dayEntries.forEachIndexed { idx, entry ->
                                val sub = listOfNotNull(
                                    entry.class_name.takeIf { it.isNotBlank() },
                                    entry.room.takeIf { it.isNotBlank() },
                                    entry.teacher.takeIf { it.isNotBlank() },
                                ).joinToString(" · ")
                                HairlineListRow(
                                    title = entry.subject.ifBlank { "Lesson" },
                                    subtitle = sub,
                                    leadingText = entry.period.ifBlank { "P${idx + 1}" },
                                    showDivider = idx != dayEntries.lastIndex,
                                )
                            }
                        }
                    }
                } else {
                    SectionHeader(
                        title = "Weekly overview",
                        actionLabel = if (filteredLessons.isNotEmpty()) "Export PDF" else null,
                        onActionClick = {
                            val titleLabel = if (scheduleMode == "subject" && showDualSwitcher) "Teaching Schedule" else activeClassName
                            val periodLabel = state.tenant?.let {
                                listOfNotNull(
                                    it.current_term.takeIf { s -> s.isNotBlank() },
                                    it.current_session.takeIf { s -> s.isNotBlank() },
                                ).joinToString(" · ")
                            }.orEmpty()
                            PdfExportHelper.shareTimetablePdf(
                                context = context,
                                schoolName = state.tenant?.name.orEmpty(),
                                scheduleTitle = titleLabel,
                                termSession = periodLabel,
                                entries = filteredLessons,
                            )
                        },
                    )
                    EduCoreCard {
                        if (filteredLessons.isEmpty()) {
                            HairlineListRow(
                                "No class timetable published",
                                "Lesson periods from your school schedule will appear here.",
                                showDivider = false,
                            )
                        } else {
                            filteredLessons.forEachIndexed { idx, entry ->
                                val sub = listOfNotNull(
                                    entry.period.takeIf { it.isNotBlank() },
                                    entry.class_name.takeIf { it.isNotBlank() },
                                    entry.room.takeIf { it.isNotBlank() },
                                    entry.teacher.takeIf { it.isNotBlank() },
                                ).joinToString(" · ")
                                HairlineListRow(
                                    title = entry.subject.ifBlank { "Lesson" },
                                    subtitle = sub,
                                    leadingText = entry.day.take(3),
                                    showDivider = idx != filteredLessons.lastIndex,
                                )
                            }
                        }
                    }
                }
            }
            "exam" -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Exam timetable", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (state.examTimetable.isNotEmpty()) {
                        OutlinedButton(
                            onClick = {
                                val periodLabel = state.tenant?.let {
                                    listOfNotNull(
                                        it.current_term.takeIf { s -> s.isNotBlank() },
                                        it.current_session.takeIf { s -> s.isNotBlank() },
                                    ).joinToString(" · ")
                                }.orEmpty()
                                PdfExportHelper.shareExamTimetablePdf(
                                    context = context,
                                    schoolName = state.tenant?.name.orEmpty(),
                                    termSession = periodLabel,
                                    entries = state.examTimetable,
                                )
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("exam_timetable_export_pdf_button"),
                        ) {
                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = "Export Exam Timetable PDF", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Exam PDF", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                EduCoreCard {
                    if (state.examTimetable.isEmpty()) {
                        HairlineListRow(
                            "No exam timetable published",
                            "Exam dates, papers, venues, and invigilators appear here once published.",
                            showDivider = false,
                        )
                    } else {
                        state.examTimetable.forEachIndexed { idx, ex ->
                            val meta = listOfNotNull(
                                ex.time.takeIf { it.isNotBlank() },
                                ex.className.takeIf { it.isNotBlank() },
                                ex.venue.takeIf { it.isNotBlank() },
                                ex.invigilator.takeIf { it.isNotBlank() }?.let { "Invigilator: $it" },
                            ).joinToString(" · ")
                            val dateFmt = ex.date.takeIf { it.isNotBlank() }?.let { formatHumanDateTime(it, includeTime = false) }
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = ChampagneGold.copy(alpha = 0.14f),
                                        modifier = Modifier.defaultMinSize(minWidth = 48.dp),
                                    ) {
                                        Text(
                                            text = ex.date.takeLast(5).ifBlank { "TBA" },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = ChampagneGold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            ex.subject.ifBlank { "Paper" },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            listOfNotNull(dateFmt, meta.takeIf { it.isNotBlank() }).joinToString(" · "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val school = state.tenant?.name.orEmpty().ifBlank { "EduCoreNG School" }
                                            launchAddToPhoneCalendar(
                                                context = context,
                                                title = "Exam: ${ex.subject.ifBlank { "Paper" }}",
                                                description = listOfNotNull(
                                                    ex.className.takeIf { it.isNotBlank() }?.let { "Class: $it" },
                                                    ex.invigilator.takeIf { it.isNotBlank() }?.let { "Invigilator: $it" },
                                                    "School: $school",
                                                ).joinToString("\n"),
                                                location = ex.venue.ifBlank { school },
                                                startDate = ex.date,
                                                timeHint = ex.time,
                                            )
                                        },
                                        modifier = Modifier.testTag("exam_add_calendar_${ex.id}"),
                                    ) {
                                        Icon(
                                            Icons.Outlined.EventAvailable,
                                            contentDescription = "Add exam to phone calendar",
                                            tint = MidnightNavy,
                                        )
                                    }
                                }
                                if (idx != state.examTimetable.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                                }
                            }
                        }
                    }
                }
            }
            "duty" -> {
                SectionHeader("Duty roster")
                EduCoreCard {
                    if (state.dutyTimetable.isEmpty()) {
                        HairlineListRow(
                            "No duty roster published",
                            "Assigned staff duty schedules and shifts appear here.",
                            showDivider = false,
                        )
                    } else {
                        state.dutyTimetable.forEachIndexed { idx, d ->
                            val meta = listOfNotNull(
                                d.staffName.takeIf { it.isNotBlank() },
                                d.location.takeIf { it.isNotBlank() },
                                d.shift.takeIf { it.isNotBlank() },
                                d.date.takeIf { it.isNotBlank() }?.let { formatHumanDateTime(it, includeTime = false) },
                            ).joinToString(" · ")
                            HairlineListRow(
                                title = d.duty.ifBlank { "Duty assignment" },
                                subtitle = meta,
                                leadingText = d.day.take(3).ifBlank { "DUT" },
                                showDivider = idx != state.dutyTimetable.lastIndex,
                            )
                        }
                    }
                }
            }
            else -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SectionHeader("School calendar & events")
                    if (canCreateEvents) {
                        Button(
                            onClick = { showEventDialog = true },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("timetable_add_event_button"),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add event", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                EduCoreCard {
                    if (state.calendarEvents.isEmpty()) {
                        HairlineListRow(
                            "No calendar events scheduled",
                            "Academic dates, holidays, and school events will appear here.",
                            showDivider = false,
                        )
                    } else {
                        state.calendarEvents.forEachIndexed { idx, ev ->
                            val startFmt = ev.startDate.takeIf { it.isNotBlank() }?.let { formatHumanDateTime(it, includeTime = false) }
                            val endFmt = ev.endDate.takeIf { it.isNotBlank() && it.take(10) != ev.startDate.take(10) }?.let {
                                formatHumanDateTime(it, includeTime = false)
                            }
                            val dates = listOfNotNull(startFmt, endFmt).joinToString(" – ")
                            val sub = listOfNotNull(
                                ev.description.takeIf { it.isNotBlank() },
                                listOfNotNull(
                                    dates.takeIf { it.isNotBlank() },
                                    ev.audience.takeIf { it.isNotBlank() },
                                ).joinToString(" · ").takeIf { it.isNotBlank() },
                            ).joinToString("\n")
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text(
                                                ev.title.ifBlank { "Event" },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.weight(1f, fill = false),
                                            )
                                            if (ev.category.isNotBlank()) {
                                                Text(
                                                    ev.category.replaceFirstChar { it.uppercase() },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Emerald,
                                                )
                                            }
                                        }
                                        if (sub.isNotBlank()) {
                                            Text(
                                                sub,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            val school = state.tenant?.name.orEmpty().ifBlank { "EduCoreNG School" }
                                            launchAddToPhoneCalendar(
                                                context = context,
                                                title = ev.title.ifBlank { "School Event" },
                                                description = listOfNotNull(
                                                    ev.description.takeIf { it.isNotBlank() },
                                                    ev.audience.takeIf { it.isNotBlank() }?.let { "Audience: $it" },
                                                ).joinToString("\n"),
                                                location = school,
                                                startDate = ev.startDate,
                                                endDate = ev.endDate,
                                            )
                                        },
                                        modifier = Modifier.testTag("calendar_add_event_${ev.id}"),
                                    ) {
                                        Icon(
                                            Icons.Outlined.EventAvailable,
                                            contentDescription = "Add event to phone calendar",
                                            tint = MidnightNavy,
                                        )
                                    }
                                }
                                if (idx != state.calendarEvents.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEventDialog && canCreateEvents) {
        val todayIso = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
        var title by remember { mutableStateOf("") }
        var startDate by remember { mutableStateOf(todayIso) }
        var endDate by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("event") }
        var audience by remember { mutableStateOf("all") }
        var description by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showEventDialog = false },
            title = { Text("Add calendar event", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Event title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = startDate,
                        onValueChange = { startDate = it },
                        label = { Text("Start date (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = endDate,
                        onValueChange = { endDate = it },
                        label = { Text("End date (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text("Category", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("academic", "holiday", "exam", "event").forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.replaceFirstChar { it.uppercase() }) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            )
                        }
                    }
                    Text("Audience", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("all", "staff", "parents", "students").forEach { aud ->
                            FilterChip(
                                selected = audience == aud,
                                onClick = { audience = aud },
                                label = { Text(aud.replaceFirstChar { it.uppercase() }) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            )
                        }
                    }
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Description (optional)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = title.isNotBlank() && startDate.isNotBlank(),
                    onClick = {
                        onCreateEvent(
                            title.trim(),
                            description.trim(),
                            startDate.trim(),
                            endDate.trim(),
                            category,
                            audience,
                        )
                        showEventDialog = false
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEventDialog = false }) { Text("Cancel") }
            },
        )
    }
}
