package online.educoreng.educore.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import online.educoreng.educore.core.data.local.EduCoreDatabase
import online.educoreng.educore.core.network.EduCoreApi
import online.educoreng.educore.core.model.SessionSnapshot
import org.json.JSONObject
import java.util.Calendar
import java.util.TimeZone
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class StaffSelfServiceViewModel @Inject constructor(private val api: EduCoreApi, private val database: EduCoreDatabase) : ViewModel() {
    suspend fun history(month: Int, year: Int) = api.staffAttendance(month, year)
    suspend fun duties() = withContext(Dispatchers.IO) { api.mobileExamDuties().use { JSONObject(it.string()) } }
    suspend fun leave() = withContext(Dispatchers.IO) { api.personalLeave().use { JSONObject(it.string()) } }
    suspend fun submit(payload: JSONObject) = withContext(Dispatchers.IO) {
        api.requestPersonalLeave(payload.toString().toRequestBody("application/json".toMediaType())).use { JSONObject(it.string()) }
    }
    suspend fun cancel(id: Long) = withContext(Dispatchers.IO) { api.cancelPersonalLeave(id).use { JSONObject(it.string()) } }
    suspend fun tasks() = withContext(Dispatchers.IO) { api.personalTasks().use { JSONObject(it.string()) } }
    fun pending(session: SessionSnapshot) = database.syncOperationDao().pendingCount(session.school.tenantKey, session.user.id)
}

private fun lagosNow() = Calendar.getInstance(TimeZone.getTimeZone("Africa/Lagos"))
@Composable
internal fun StaffHistoryScreen(onBack: () -> Unit, vm: StaffSelfServiceViewModel = hiltViewModel()) {
    var month by remember { mutableIntStateOf(lagosNow().get(Calendar.MONTH)+1) }
    var year by remember { mutableIntStateOf(lagosNow().get(Calendar.YEAR)) }
    var revision by remember { mutableIntStateOf(0) }
    var result by remember(month,year,revision) { mutableStateOf<online.educoreng.educore.core.network.dto.StaffAttendanceResponseDto?>(null) }
    var failed by remember(month,year,revision) { mutableStateOf(false) }
    LaunchedEffect(month,year,revision) {
        try { result = vm.history(month,year) }
        catch (e: CancellationException) { throw e } catch (_: Exception) { failed = true }
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Row { TextButton(onClick = onBack) { Text("Back") }; Spacer(Modifier.weight(1f)); TextButton(onClick = { revision++ }) { Text("Refresh") } }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                OutlinedButton(onClick = { if(month == 1) { month = 12; year-- } else month-- }) { Text("Previous") }
                Text(String.format(Locale.US,"%02d/%04d",month,year), Modifier.weight(1f))
                val now = lagosNow()
                OutlinedButton(enabled = year < now.get(Calendar.YEAR) || (year == now.get(Calendar.YEAR) && month < now.get(Calendar.MONTH)+1), onClick = { if(month == 12){month=1;year++}else month++ }) { Text("Next") }
            }
            if (failed) Text("Attendance history unavailable. Refresh to retry.", color = MaterialTheme.colorScheme.error)
            else if (result == null) CircularProgressIndicator()
        }
        result?.let { data ->
            item { Text("Early ${data.counts.early} · Present ${data.counts.present} · Late ${data.counts.late} · Absent ${data.counts.absent}", style = MaterialTheme.typography.titleMedium) }
            if(data.records.isEmpty()) item { Text("No recorded attendance for this month.") }
            items(data.records) { row ->
                OutlinedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(10.dp)) { Text("${row.date} · ${row.status}", style = MaterialTheme.typography.titleMedium); Text("In ${row.clockIn ?: "—"} · Out ${row.clockOut ?: "—"}"); row.method?.let { Text(it) } }
                }
            }
        }
    }
}

@Composable
internal fun StaffExamDutiesScreen(onBack: () -> Unit, vm: StaffSelfServiceViewModel = hiltViewModel()) {
    StaffJsonPage(onBack, vm::duties) { data ->
        val duties = data.nativeRows("duties")
        if (duties.isEmpty()) Text("No published examination supervision duties.")
        duties.sortedBy { it.nativeText("date") }.forEach { duty ->
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(duty.nativeText("subject"), style = MaterialTheme.typography.titleMedium)
                    Text("${duty.nativeText("date")} · ${duty.nativeText("start_time")} – ${duty.nativeText("end_time")}")
                    Text("${duty.nativeText("exam_title")} · ${duty.nativeText("class_level")}")
                    Text("Venue: ${duty.nativeText("venue")} · ${duty.nativeText("session")}")
                }
            }
        }
    }
}

@Composable
internal fun StaffLeaveScreen(onBack: () -> Unit, online: Boolean, vm: StaffSelfServiceViewModel = hiltViewModel()) {
    var revision by remember { mutableIntStateOf(0) }
    var submitting by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var create by remember { mutableStateOf(false) }
    var cancelId by remember { mutableStateOf<Long?>(null) }
    val scope = rememberCoroutineScope()
    fun submit(action: suspend () -> JSONObject) {
        if (!online || submitting) return
        submitting = true; feedback = null
        scope.launch {
            try { feedback = action().nativeText("message","Request updated."); revision++ }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { feedback = "Unable to update your leave request. Refresh and check the dates before retrying." }
            finally { submitting = false }
        }
    }
    StaffJsonPage(onBack, vm::leave, revision) { data ->
        feedback?.let { Text(it) }
        Button(enabled = online && !submitting, onClick = { create = true }, modifier = Modifier.fillMaxWidth()) { Text("Request leave") }
        if (submitting) LinearProgressIndicator(Modifier.fillMaxWidth())
        val rows = data.nativeRows("requests")
        if (rows.isEmpty()) Text("No leave requests.")
        rows.forEach { row ->
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${row.nativeText("leave_type").replaceFirstChar { it.uppercase() }} · ${row.nativeText("status")}", style = MaterialTheme.typography.titleMedium)
                    Text("${row.nativeText("start_date")} – ${row.nativeText("end_date")} · ${row.nativeText("days_requested")} days")
                    if (!row.isNull("reason")) Text(row.nativeText("reason"))
                    if (!row.isNull("review_notes")) Text("Review: ${row.nativeText("review_notes")}")
                    if (row.optString("status") == "pending") TextButton(enabled = online && !submitting, onClick = { cancelId = row.getLong("id") }) { Text("Cancel request") }
                }
            }
        }
    }
    if (create) {
        var type by remember { mutableStateOf("annual") }; var start by remember { mutableStateOf("") }; var end by remember { mutableStateOf("") }; var reason by remember { mutableStateOf("") }
        val types = listOf("annual","sick","maternity","paternity","compassionate","unpaid","other")
        AlertDialog(onDismissRequest = { create = false }, title = { Text("Request leave") }, text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) { types.forEach { t -> FilterChip(selected = t == type, onClick = { type = t }, label = { Text(t) }) } }
                OutlinedTextField(start,{start=it},label={Text("Start date (YYYY-MM-DD)")},singleLine=true)
                OutlinedTextField(end,{end=it},label={Text("End date (YYYY-MM-DD)")},singleLine=true)
                OutlinedTextField(reason,{reason=it},label={Text("Reason (optional)")})
            }
        }, confirmButton = { Button(enabled = validLeaveDates(start,end) && reason.length <= 1000, onClick = { create = false; submit { vm.submit(JSONObject().put("leave_type",type).put("start_date",start).put("end_date",end).put("reason",reason)) } }) { Text("Submit request") } }, dismissButton = { TextButton(onClick={create=false}) { Text("Cancel") } })
    }
    cancelId?.let { id -> AlertDialog(onDismissRequest={cancelId=null}, title={Text("Cancel pending leave?")}, text={Text("This will withdraw your request.")}, confirmButton={Button(onClick={cancelId=null;submit {vm.cancel(id)}}){Text("Withdraw")}}, dismissButton={TextButton(onClick={cancelId=null}){Text("Keep request")}}) }
}
internal fun validLeaveDates(start: String, end: String): Boolean {
    val formatter = java.text.SimpleDateFormat("yyyy-MM-dd",Locale.US).apply { isLenient = false }
    return Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}").matches(start) && Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}").matches(end) &&
        runCatching { formatter.format(formatter.parse(start)!!) == start && formatter.format(formatter.parse(end)!!) == end && end >= start }.getOrDefault(false)
}

@Composable
private fun StaffJsonPage(onBack: () -> Unit, load: suspend () -> JSONObject, revision: Int = 0, body: @Composable (JSONObject) -> Unit) {
    var refresh by remember { mutableIntStateOf(0) }
    var data by remember(refresh,revision) { mutableStateOf<JSONObject?>(null) }
    var error by remember(refresh,revision) { mutableStateOf(false) }
    LaunchedEffect(refresh,revision) {
        try { data = load() } catch (e: CancellationException) { throw e } catch (_: Exception) { error = true }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row { TextButton(onClick=onBack){Text("Back")}; Spacer(Modifier.weight(1f)); TextButton(onClick={refresh++}) {Text("Refresh")} }
        if(error) Text("Unable to load this workspace. Refresh to try again.",color=MaterialTheme.colorScheme.error)
        else data?.let { body(it) } ?: CircularProgressIndicator()
    }
}

@Composable
internal fun StaffWorkdayTasks(session: SessionSnapshot, online: Boolean, onAttendance: (() -> Unit)?, onScores: (() -> Unit)?, vm: StaffSelfServiceViewModel = hiltViewModel(key = "staff-tasks:${session.school.id}:${session.user.id}")) {
    val pending by remember(session.school.id,session.user.id) { vm.pending(session) }.collectAsStateWithLifecycle(initialValue = -1)
    var tasks by remember(online,session.user.id) { mutableStateOf<JSONObject?>(null) }
    var failure by remember(online) { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }
    LaunchedEffect(online,attempt,session.user.id) {
        tasks = null; failure = false
        if (online && (onAttendance != null || onScores != null)) try { tasks = vm.tasks() }
        catch(e:CancellationException){throw e}catch(_:Exception){failure=true}
    }
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(10.dp), verticalArrangement=Arrangement.spacedBy(4.dp)) {
            Text("Workday tasks",style=MaterialTheme.typography.titleMedium)
            val count = pending
            Text(if (count < 0) "Sync status loading…" else if (count > 0) "$count local changes awaiting sync or retry" else if (online) "No queued local changes" else "Offline · no queued local changes")
            if (onAttendance != null) {
                val value = tasks?.nativeText("pending_registers")
                TextButton(onClick=onAttendance) { Text("Student registers · ${value?.takeUnless { it == "—" } ?: if(failure || !online || tasks != null) "unavailable" else "loading"}") }
            }
            if (onScores != null) {
                val value = tasks?.nativeText("unrecorded_score_cells")
                TextButton(onClick=onScores) { Text("Score entry · ${value?.takeUnless { it == "—" } ?: if(failure || !online || tasks != null) "unavailable" else "loading"} unrecorded cells") }
            }
            if (failure) TextButton(onClick={attempt++}) { Text("Retry task counts") }
            if(tasks != null) Text("Conventional programme only. Unrecorded score cells are not necessarily overdue.",style=MaterialTheme.typography.bodySmall)
        }
    }
}
