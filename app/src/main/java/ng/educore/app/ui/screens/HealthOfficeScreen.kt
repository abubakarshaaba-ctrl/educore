package ng.educore.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ng.educore.app.core.designsystem.components.EduCoreCard
import ng.educore.app.core.designsystem.components.HairlineListRow
import ng.educore.app.core.designsystem.components.HeroSummaryCard
import ng.educore.app.core.designsystem.components.SectionHeader
import ng.educore.app.core.designsystem.components.StatusChipBadge
import ng.educore.app.core.designsystem.theme.*
import ng.educore.app.core.model.StudentRecord
import ng.educore.app.core.network.SessionStore
import ng.educore.app.core.utils.CsvExportHelper
import ng.educore.app.ui.AppUiState
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class ClinicVisitRecord(
    val id: Long,
    val studentId: Int,
    val studentName: String,
    val className: String,
    val guardianName: String,
    val guardianPhone: String,
    val complaint: String,
    val observation: String,
    val disposition: String,
    val loggedAt: String,
)

private fun parseClinicVisits(rawJson: String): List<ClinicVisitRecord> {
    if (rawJson.isBlank()) return emptyList()
    return runCatching {
        val arr = JSONArray(rawJson)
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                add(
                    ClinicVisitRecord(
                        id = obj.optLong("id", System.currentTimeMillis() + i),
                        studentId = obj.optInt("student_id", 0),
                        studentName = obj.optString("student_name", ""),
                        className = obj.optString("class_name", ""),
                        guardianName = obj.optString("guardian_name", ""),
                        guardianPhone = obj.optString("guardian_phone", ""),
                        complaint = obj.optString("complaint", ""),
                        observation = obj.optString("observation", ""),
                        disposition = obj.optString("disposition", "in_sick_bay"),
                        loggedAt = obj.optString("logged_at", ""),
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
}

private fun serializeClinicVisits(list: List<ClinicVisitRecord>): String {
    val arr = JSONArray()
    list.take(150).forEach { v ->
        arr.put(
            JSONObject().apply {
                put("id", v.id)
                put("student_id", v.studentId)
                put("student_name", v.studentName)
                put("class_name", v.className)
                put("guardian_name", v.guardianName)
                put("guardian_phone", v.guardianPhone)
                put("complaint", v.complaint)
                put("observation", v.observation)
                put("disposition", v.disposition)
                put("logged_at", v.loggedAt)
            }
        )
    }
    return arr.toString()
}

private fun dispositionLabel(code: String): String = when (code.lowercase()) {
    "in_sick_bay" -> "In Sick Bay"
    "returned" -> "Returned to Class"
    "picked_up" -> "Guardian Picked Up"
    else -> "In Sick Bay"
}

@Composable
fun HealthOfficeScreen(
    state: AppUiState,
    onOpenStudentDirectory: () -> Unit,
    onMessageGuardian: (guardianHint: String, subject: String, body: String) -> Unit,
) {
    val context = LocalContext.current
    val sessionStore = remember(context) { SessionStore(context) }
    val userKey = "${state.user?.id ?: 0}_${state.tenant?.id ?: 0}"

    var visits by remember(userKey) {
        mutableStateOf(parseClinicVisits(sessionStore.loadHealthVisitsJson(userKey)))
    }
    var filterMode by remember { mutableStateOf("all") }
    var showLogDialog by remember { mutableStateOf(false) }

    fun persistVisits(updated: List<ClinicVisitRecord>) {
        visits = updated
        sessionStore.saveHealthVisitsJson(userKey, serializeClinicVisits(updated))
    }

    val activeSickBayCount = visits.count { it.disposition == "in_sick_bay" }
    val clearedCount = visits.count { it.disposition != "in_sick_bay" }
    val filteredVisits = remember(visits, filterMode) {
        when (filterMode) {
            "active" -> visits.filter { it.disposition == "in_sick_bay" }
            "cleared" -> visits.filter { it.disposition != "in_sick_bay" }
            else -> visits
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        HeroSummaryCard(
            periodLabel = "School clinic & sick-bay desk",
            badgeLabel = "$activeSickBayCount active",
            leftLabel = "In Sick Bay",
            leftValue = "$activeSickBayCount",
            rightLabel = "Cleared / Discharged",
            rightValue = "$clearedCount",
            footerText = "${visits.size} logged clinic visit(s) on this device",
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = { showLogDialog = true },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("health_log_visit_button"),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Log Clinic Visit", fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(
                onClick = onOpenStudentDirectory,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("health_open_directory_button"),
            ) {
                Icon(Icons.Outlined.PeopleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Directory")
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                "all" to "All (${visits.size})",
                "active" to "In Sick Bay ($activeSickBayCount)",
                "cleared" to "Cleared ($clearedCount)",
            ).forEach { (key, label) ->
                FilterChip(
                    selected = filterMode == key,
                    onClick = { filterMode = key },
                    label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("health_filter_$key"),
                )
            }
        }

        SectionHeader(
            title = "Clinic visit logbook",
            actionLabel = if (filteredVisits.isNotEmpty()) "Export CSV" else null,
            onActionClick = {
                CsvExportHelper.shareHealthClinicCsv(
                    context = context,
                    schoolName = state.tenant?.name.orEmpty(),
                    rows = filteredVisits.map { v ->
                        arrayOf(
                            v.loggedAt,
                            v.studentName,
                            v.className,
                            v.complaint,
                            v.observation,
                            dispositionLabel(v.disposition),
                            v.guardianName,
                        )
                    },
                )
            },
        )

        if (filteredVisits.isEmpty()) {
            EduCoreCard {
                HairlineListRow(
                    title = if (visits.isEmpty()) "No clinic visits recorded" else "No matching clinic records",
                    subtitle = "Tap \"Log Clinic Visit\" above to record sick-bay admissions, observations, and guardian follow-ups.",
                    showDivider = false,
                )
            }
        } else {
            filteredVisits.forEach { visit ->
                val badgeColor = when (visit.disposition) {
                    "in_sick_bay" -> ChampagneGold
                    "picked_up" -> SoftBlue
                    else -> Emerald
                }
                EduCoreCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    visit.studentName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    listOfNotNull(
                                        visit.className.takeIf { it.isNotBlank() },
                                        visit.complaint,
                                        visit.loggedAt,
                                    ).joinToString(" · "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            StatusChipBadge(
                                text = dispositionLabel(visit.disposition),
                                color = badgeColor,
                            )
                        }

                        if (visit.observation.isNotBlank()) {
                            Text(
                                visit.observation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }

                        if (visit.guardianName.isNotBlank() || visit.guardianPhone.isNotBlank()) {
                            Text(
                                listOfNotNull(
                                    visit.guardianName.takeIf { it.isNotBlank() }?.let { "Guardian: $it" },
                                    visit.guardianPhone.takeIf { it.isNotBlank() },
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (visit.disposition == "in_sick_bay") {
                                OutlinedButton(
                                    onClick = {
                                        persistVisits(
                                            visits.map { if (it.id == visit.id) it.copy(disposition = "returned") else it }
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("health_mark_returned_${visit.id}"),
                                ) {
                                    Icon(Icons.Outlined.CheckCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Back to Class", style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = {
                                        persistVisits(
                                            visits.map { if (it.id == visit.id) it.copy(disposition = "picked_up") else it }
                                        )
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("health_mark_pickedup_${visit.id}"),
                                ) {
                                    Icon(Icons.Outlined.DirectionsWalk, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Picked Up", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            if (visit.guardianPhone.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${visit.guardianPhone}"))
                                        runCatching { context.startActivity(dialIntent) }.onFailure {
                                            Toast.makeText(context, "Unable to open phone dialer.", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("health_call_guardian_${visit.id}"),
                                ) {
                                    Icon(Icons.Outlined.Call, contentDescription = "Call Guardian", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Call", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    val school = state.tenant?.name.orEmpty().ifBlank { "EduCoreNG School" }
                                    val subj = "Clinic Update · ${visit.studentName}"
                                    val body = buildString {
                                        append("Hello${if (visit.guardianName.isNotBlank()) " ${visit.guardianName}" else " Guardian"},\n\n")
                                        append("This is a clinic update from $school regarding ${visit.studentName}")
                                        if (visit.className.isNotBlank()) append(" (${visit.className})")
                                        append(".\n")
                                        append("Reason: ${visit.complaint}\n")
                                        if (visit.observation.isNotBlank()) append("Notes: ${visit.observation}\n")
                                        append("Current Status: ${dispositionLabel(visit.disposition)}.\n\n")
                                        append("Kindly reach out or visit the school health office if pickup is needed.")
                                    }
                                    onMessageGuardian(visit.guardianName, subj, body)
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("health_dm_guardian_${visit.id}"),
                            ) {
                                Icon(Icons.Outlined.MailOutline, contentDescription = "Message Guardian", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Message", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLogDialog) {
        var studentQuery by remember { mutableStateOf("") }
        var selectedStudent by remember { mutableStateOf<StudentRecord?>(null) }
        var customStudentName by remember { mutableStateOf("") }
        var complaint by remember { mutableStateOf("Fever / Headache") }
        var observation by remember { mutableStateOf("") }
        var disposition by remember { mutableStateOf("in_sick_bay") }

        val matchingStudents = remember(state.students, studentQuery) {
            val q = studentQuery.trim().lowercase()
            if (q.isEmpty()) state.students.take(20)
            else state.students.filter {
                "${it.first_name} ${it.last_name} ${it.admission_no} ${it.class_name}".lowercase().contains(q)
            }.take(20)
        }

        AlertDialog(
            onDismissRequest = { showLogDialog = false },
            title = { Text("Log Clinic Visit", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (state.students.isNotEmpty()) {
                        OutlinedTextField(
                            value = studentQuery,
                            onValueChange = { studentQuery = it },
                            label = { Text("Search student") },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("health_student_search"),
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 140.dp),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (matchingStudents.isEmpty()) {
                                    Text(
                                        "No matching student found.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(8.dp),
                                    )
                                } else {
                                    matchingStudents.forEach { st ->
                                        val isSel = selectedStudent?.id == st.id
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isSel) SoftBlue.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface,
                                            border = if (isSel) BorderStroke(1.dp, MidnightNavy) else null,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 48.dp)
                                                .clickable { selectedStudent = st },
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        "${st.first_name} ${st.last_name}".trim(),
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Text(
                                                        listOfNotNull(
                                                            st.class_name.takeIf { it.isNotBlank() },
                                                            st.admission_no.takeIf { it.isNotBlank() },
                                                        ).joinToString(" · "),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                                if (isSel) {
                                                    Text("Selected", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MidnightNavy)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = customStudentName,
                            onValueChange = { customStudentName = it },
                            label = { Text("Student full name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    Text("Reason / Symptom", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(
                            "Fever / Headache",
                            "Stomach / Nausea",
                            "Minor Injury",
                            "Fatigue / Rest",
                            "Allergy",
                            "Other",
                        ).forEach { opt ->
                            FilterChip(
                                selected = complaint == opt,
                                onClick = { complaint = opt },
                                label = { Text(opt, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            )
                        }
                    }

                    OutlinedTextField(
                        value = observation,
                        onValueChange = { observation = it },
                        label = { Text("Observation & care given") },
                        placeholder = { Text("e.g. Temp checked, resting in sick bay, water given") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("health_observation_input"),
                    )

                    Text("Status", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(
                            "in_sick_bay" to "In Sick Bay",
                            "returned" to "Back to Class",
                            "picked_up" to "Picked Up",
                        ).forEach { (code, label) ->
                            FilterChip(
                                selected = disposition == code,
                                onClick = { disposition = code },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                val chosenName = selectedStudent?.let { "${it.first_name} ${it.last_name}".trim() }
                    ?: customStudentName.trim()
                Button(
                    enabled = chosenName.isNotBlank(),
                    onClick = {
                        val stamp = SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date())
                        val entry = ClinicVisitRecord(
                            id = System.currentTimeMillis(),
                            studentId = selectedStudent?.id ?: 0,
                            studentName = chosenName,
                            className = selectedStudent?.class_name.orEmpty(),
                            guardianName = selectedStudent?.guardian.orEmpty(),
                            guardianPhone = selectedStudent?.phone.orEmpty(),
                            complaint = complaint,
                            observation = observation.trim(),
                            disposition = disposition,
                            loggedAt = stamp,
                        )
                        persistVisits(listOf(entry) + visits)
                        showLogDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("health_save_visit_button"),
                ) {
                    Text("Save Visit")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showLogDialog = false },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) { Text("Cancel") }
            },
        )
    }
}
