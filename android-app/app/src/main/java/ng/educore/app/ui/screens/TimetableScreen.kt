package ng.educore.app.ui.screens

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
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ng.educore.app.core.designsystem.components.EduCoreCard
import ng.educore.app.core.designsystem.components.HairlineListRow
import ng.educore.app.core.designsystem.components.SectionHeader
import ng.educore.app.core.designsystem.theme.ChampagneGold
import ng.educore.app.core.designsystem.theme.Emerald
import ng.educore.app.core.designsystem.theme.MidnightNavy
import ng.educore.app.core.designsystem.theme.PureWhite
import ng.educore.app.ui.AppUiState
import ng.educore.app.ui.isFormTeacherRole
import ng.educore.app.ui.isSubjectTeacherRole
import ng.educore.app.ui.portalRole
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TimetableScreen(
    state: AppUiState,
    onCreateEvent: (title: String, description: String, startDate: String, endDate: String, category: String, audience: String) -> Unit = { _, _, _, _, _, _ -> },
) {
    val portalRole = state.user?.portalRole().orEmpty()
    val isFormTeacher = state.isFormTeacherRole()
    val isSubjectTeacher = state.isSubjectTeacherRole()
    val showDualSwitcher = portalRole == "teacher" && isFormTeacher && isSubjectTeacher
    val showDutyTab = portalRole in listOf("super_admin", "admin", "teacher", "accountant", "admission_officer")
    val canCreateEvents = portalRole in listOf("super_admin", "admin")

    val tabs = remember(showDutyTab) {
        buildList {
            add("class" to "Timetable")
            add("exam" to "Exams")
            if (showDutyTab) add("duty" to "Duty")
            add("calendar" to "Calendar")
        }
    }
    var activeTab by remember { mutableStateOf("class") }
    var scheduleMode by remember(showDualSwitcher) {
        mutableStateOf(if (isFormTeacher) "class" else "subject")
    }
    var viewMode by remember { mutableStateOf("day") } // "day" | "week"
    val daysOfWeek = remember { listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday") }
    val todayDayName = remember {
        val raw = SimpleDateFormat("EEEE", Locale.US).format(Date())
        if (raw in daysOfWeek) raw else "Monday"
    }
    var selectedDay by remember { mutableStateOf(todayDayName) }
    var dayDropdownExpanded by remember { mutableStateOf(false) }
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

        // Module tabs (Timetable, Exams, Duty, Calendar)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            tabs.forEach { (key, label) ->
                val count = when (key) {
                    "class" -> state.timetable.size
                    "exam" -> state.examTimetable.size
                    "duty" -> state.dutyTimetable.size
                    else -> state.calendarEvents.size
                }
                FilterChip(
                    selected = activeTab == key,
                    onClick = { activeTab = key },
                    label = {
                        Text(
                            if (count > 0) "$label ($count)" else label,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    },
                )
            }
        }

        when (activeTab) {
            "class" -> {
                // My Class Timetable / My Subject Schedule switcher (matches live web Screenshot 6)
                if (showDualSwitcher) {
                    EduCoreCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            listOf(
                                "class" to "My Class Timetable",
                                "subject" to "My Subject Schedule",
                            ).forEach { (mode, label) ->
                                val active = scheduleMode == mode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) ChampagneGold else Color.Transparent)
                                        .clickable { scheduleMode = mode }
                                        .padding(vertical = 10.dp, horizontal = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) MidnightNavy else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }

                // Active class / session summary card
                EduCoreCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            if (scheduleMode == "subject" && showDualSwitcher) {
                                "Subject Teaching Schedule — $sessionLabel"
                            } else {
                                "$activeClassName — $sessionLabel"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            if (filteredLessons.isEmpty()) "No school hours configured · 0 periods placed"
                            else "${filteredLessons.size} periods placed",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Day / Week toggle buttons
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("day" to "Day", "week" to "Week").forEach { (mode, label) ->
                        val active = viewMode == mode
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) MidnightNavy else MaterialTheme.colorScheme.surface,
                            border = if (active) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.clickable { viewMode = mode },
                        ) {
                            Text(
                                label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) PureWhite else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                            )
                        }
                    }
                }

                if (viewMode == "day") {
                    EduCoreCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    "Day of the week",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Box {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier.clickable { dayDropdownExpanded = true },
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(selectedDay, style = MaterialTheme.typography.bodyMedium)
                                            Icon(Icons.Outlined.ArrowDropDown, contentDescription = null, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    DropdownMenu(
                                        expanded = dayDropdownExpanded,
                                        onDismissRequest = { dayDropdownExpanded = false },
                                    ) {
                                        daysOfWeek.forEach { d ->
                                            DropdownMenuItem(
                                                text = { Text(d) },
                                                onClick = {
                                                    selectedDay = d
                                                    dayDropdownExpanded = false
                                                },
                                            )
                                        }
                                    }
                                }
                            }

                            val dayEntries = filteredLessons.filter {
                                it.day.equals(selectedDay, ignoreCase = true) ||
                                    it.day.startsWith(selectedDay.take(3), ignoreCase = true)
                            }
                            if (dayEntries.isEmpty()) {
                                Text(
                                    "No periods scheduled for $selectedDay.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    }
                } else {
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
                SectionHeader("Exam timetable")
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
                            HairlineListRow(
                                title = ex.subject.ifBlank { "Paper" },
                                subtitle = meta,
                                leadingText = ex.date.takeLast(5).ifBlank { "TBA" },
                                trailingText = ex.date.take(10).takeIf { it.isNotBlank() },
                                trailingColor = ChampagneGold,
                                showDivider = idx != state.examTimetable.lastIndex,
                            )
                        }
                    }
                }
            }
            "duty" -> {
                SectionHeader("Duty timetable")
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
                                d.date.take(10).takeIf { it.isNotBlank() },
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
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.height(34.dp),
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
                            val dates = listOfNotNull(
                                ev.startDate.take(10).takeIf { it.isNotBlank() },
                                ev.endDate.take(10).takeIf { it.isNotBlank() && it != ev.startDate.take(10) },
                            ).joinToString(" – ")
                            val sub = listOfNotNull(
                                ev.description.takeIf { it.isNotBlank() },
                                listOfNotNull(
                                    dates.takeIf { it.isNotBlank() },
                                    ev.audience.takeIf { it.isNotBlank() },
                                ).joinToString(" · ").takeIf { it.isNotBlank() },
                            ).joinToString("\n")
                            HairlineListRow(
                                title = ev.title.ifBlank { "Event" },
                                subtitle = sub,
                                trailingText = ev.category.takeIf { it.isNotBlank() }?.replaceFirstChar { it.uppercase() },
                                trailingColor = Emerald,
                                showDivider = idx != state.calendarEvents.lastIndex,
                            )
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
