package online.educoreng.educore.presentation

import android.app.DatePickerDialog
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody
import online.educoreng.educore.core.network.EduCoreApi
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.HttpException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject

@HiltViewModel
class AdminStaffAttendanceViewModel @Inject constructor(private val api: EduCoreApi) : ViewModel() {
    private suspend fun decode(body: ResponseBody): JSONObject =
        withContext(Dispatchers.IO) { body.use { JSONObject(it.string()) } }
    private fun JSONObject.body() = toString().toRequestBody("application/json".toMediaType())
    suspend fun daily(date: String) = decode(api.adminStaffAttendance(date))
    suspend fun report(month: Int, year: Int) = decode(api.adminStaffAttendanceReport(month, year))
    suspend fun offline() = decode(api.adminOfflineAttendance())
    suspend fun proxy() = decode(api.adminProxyAttendanceReviews())
    suspend fun proxyPhoto(id: Long, kind: String): Bitmap = withContext(Dispatchers.IO) {
        api.adminProxyPhoto(id, kind).use { body ->
            val length = body.contentLength()
            check(length < 0 || length in 1..5L * 1024 * 1024)
            val bytes = body.byteStream().use { input ->
                val buffer = ByteArray(8192)
                val output = java.io.ByteArrayOutputStream()
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    check(output.size() + count <= 5 * 1024 * 1024)
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            }
            check(length < 0 || bytes.size.toLong() == length)
            val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            check(bounds.outWidth > 0 && bounds.outHeight > 0)
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1600) sample *= 2
            android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }) ?: error("Invalid photo")
        }
    }
    suspend fun reviewProxy(id: Long, action: String) = decode(api.decideAdminProxyAttendance(id, JSONObject().put("action", action).body()))
    suspend fun qr() = decode(api.adminStaffAttendanceQr())
    suspend fun saveRecord(payload: JSONObject) = decode(api.adminStaffAttendanceManual(payload.body()))
    suspend fun reviewOffline(id: Long, payload: JSONObject) = decode(api.processAdminOfflineAttendance(id, payload.body()))
    suspend fun resetQr() = decode(api.resetAdminStaffAttendanceQr())
    suspend fun saveSettings(payload: JSONObject) = decode(api.updateAdminStaffAttendanceSettings(payload.body()))
}

private enum class AttendanceAdminTab(val label: String) {
    DAILY("Daily"), REPORT("Reports"), QR("School QR"), OFFLINE("Offline reviews"), PROXY("Proxy reviews"), SETTINGS("Settings")
}

private fun lagosCalendar() = Calendar.getInstance(TimeZone.getTimeZone("Africa/Lagos"))
private fun dateFormat() = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
    timeZone = TimeZone.getTimeZone("Africa/Lagos")
    isLenient = false
}
private fun today() = dateFormat().format(Date())
internal fun validAttendanceTime(value: String): Boolean = Regex("(?:[01][0-9]|2[0-3]):[0-5][0-9]").matches(value)
internal fun validManualTimes(status: String, start: String, end: String): Boolean =
    if (status == "absent") start.isBlank() && end.isBlank()
    else status in setOf("early", "present", "late") && validAttendanceTime(start) &&
        (end.isBlank() || (validAttendanceTime(end) && end >= start))
private fun JSONObject.str(key: String): String = if (isNull(key)) "" else optString(key)
private fun JSONObject.rows(key: String): List<JSONObject> {
    val array = getJSONArray(key)
    return List(array.length()) { array.getJSONObject(it) }
}
private fun JSONObject.display(key: String): String = str(key).ifBlank { "—" }
private fun JSONObject.time(key: String): String = str(key).take(5)
private fun String.pretty() = replace('_', ' ').replaceFirstChar { it.uppercase() }
private fun nullableValue(value: String): Any = if (value.isBlank()) JSONObject.NULL else value
private fun failureMessage(error: Throwable): String = when (error) {
    is HttpException -> when (error.code()) {
        401, 403 -> "Your account is not authorized for this operation. Sign in again or check permissions."
        404 -> "This attendance feature or record is unavailable on the server."
        422 -> "The server rejected this change. Refresh the record and check the entered values and evidence."
        else -> "The server could not complete this operation (HTTP ${error.code()})."
    }
    else -> "Unable to complete this operation. Check your connection and refresh before retrying."
}

@Composable
internal fun AdminStaffAttendanceScreen(
    accountKey: String,
    online: Boolean,
    vm: AdminStaffAttendanceViewModel = hiltViewModel(key = "$accountKey:adminStaffAttendance"),
) {
    val scope = rememberCoroutineScope()
    var tab by remember(accountKey) { mutableStateOf(AttendanceAdminTab.DAILY) }
    var date by remember(accountKey) { mutableStateOf(today()) }
    var reportDate by remember(accountKey) { mutableStateOf(today()) }
    var revision by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var query by remember(tab, date, reportDate) { mutableStateOf("") }
    var data by remember(accountKey, tab, date, reportDate, revision, online) { mutableStateOf<JSONObject?>(null) }
    var error by remember(accountKey, tab, date, reportDate, revision, online) { mutableStateOf<String?>(null) }
    var roster by remember(accountKey, tab, date, revision) { mutableStateOf<List<JSONObject>?>(null) }
    var edit by remember(accountKey, tab, date, revision) { mutableStateOf<ManualTarget?>(null) }
    var review by remember(accountKey, tab, revision) { mutableStateOf<OfflineDecision?>(null) }
    var reset by remember(accountKey, tab, revision) { mutableStateOf(false) }
    var proxyEvidence by remember(accountKey, tab, revision) { mutableStateOf<JSONObject?>(null) }

    LaunchedEffect(accountKey, tab, date, reportDate, revision, online) {
        if (!online) { error = "Connect to the internet to retrieve protected attendance records."; return@LaunchedEffect }
        try {
            data = when (tab) {
                AttendanceAdminTab.DAILY -> vm.daily(date)
                AttendanceAdminTab.REPORT -> vm.report(reportDate.substring(5, 7).toInt(), reportDate.take(4).toInt())
                AttendanceAdminTab.QR -> vm.qr()
                AttendanceAdminTab.OFFLINE -> vm.offline()
                AttendanceAdminTab.PROXY -> vm.proxy()
                AttendanceAdminTab.SETTINGS -> vm.daily(today())
            }.also { result ->
                // Validate major response shapes rather than treating a malformed response as zero.
                when (tab) {
                    AttendanceAdminTab.DAILY -> { result.getJSONObject("summary"); result.getJSONArray("records") }
                    AttendanceAdminTab.REPORT -> { result.getJSONObject("summary"); result.getJSONArray("staff") }
                    AttendanceAdminTab.OFFLINE, AttendanceAdminTab.PROXY -> result.getJSONArray("records")
                    AttendanceAdminTab.QR -> check(result.getBoolean("ok") && result.getString("payload").isNotBlank())
                    AttendanceAdminTab.SETTINGS -> { result.getJSONObject("settings"); result.getJSONArray("working_days") }
                }
            }
        } catch (cancel: CancellationException) { throw cancel }
        catch (failure: Exception) { error = failureMessage(failure) }
    }

    fun mutate(operation: suspend () -> JSONObject) {
        if (!online || busy) return
        busy = true
        message = null
        scope.launch {
            try {
                val result = operation()
                message = result.str("message").ifBlank { "Saved. Records have been refreshed." }
            } catch (cancel: CancellationException) { throw cancel }
            catch (failure: Exception) { message = failureMessage(failure) }
            finally { busy = false; revision++ }
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AttendanceAdminTab.entries.forEach { current ->
                FilterChip(selected = current == tab, onClick = {
                    if (!busy && tab != current) { tab = current; message = null }
                }, enabled = !busy, label = { Text(current.label) })
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            when (tab) {
                AttendanceAdminTab.DAILY -> AdminDateButton(date, enabled = !busy) { date = it; message = null }
                AttendanceAdminTab.REPORT -> AdminDateButton(reportDate, monthOnly = true, enabled = !busy) { reportDate = it; message = null }
                else -> Text(tab.label, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { revision++; message = null }, enabled = online && !busy) { Text("Refresh") }
        }
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error); return@Column }
        val result = data
        if (result == null) { CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally)); return@Column }
        key(tab, date, reportDate, revision) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (tab) {
                    AttendanceAdminTab.DAILY -> {
                        val summary = result.getJSONObject("summary")
                        val records = result.rows("records")
                        if (result.optJSONObject("day_schedule")?.optBoolean("is_working", true) == false) {
                            Text("Non-working day", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        MetricRow("Eligible" to summary.display("eligible"), "Clocked in" to summary.display("clocked_in"), "Not clocked in" to summary.display("absent"))
                        MetricRow("Early" to summary.display("early"), "Present" to summary.display("present"), "Late" to summary.display("late"))
                        val pending = result.optJSONObject("pending")
                        if (pending != null) {
                            Text("Pending reviews: ${pending.display("offline")} offline · ${pending.display("proxy")} proxy", style = MaterialTheme.typography.bodySmall)
                        }
                        OutlinedButton(enabled = !busy && date <= today(), onClick = {
                            busy = true
                            scope.launch {
                                try {
                                    roster = vm.report(date.substring(5, 7).toInt(), date.take(4).toInt()).rows("staff")
                                } catch (cancel: CancellationException) { throw cancel }
                                catch (failure: Exception) { message = failureMessage(failure) }
                                finally { busy = false }
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text("Add / correct attendance") }
                        SearchAttendance(query) { query = it }
                        val visibleRecords = records.filter { it.matchesName(query, "staff") }
                        if (visibleRecords.isEmpty()) Text("No matching recorded attendance.")
                        visibleRecords.forEach { record ->
                            AttendanceCard {
                                Text(record.display("staff"), style = MaterialTheme.typography.titleMedium)
                                Text("${record.display("staff_id")} · ${record.display("status").pretty()}")
                                Text("In ${record.display("clock_in")}  •  Out ${record.display("clock_out")}", style = MaterialTheme.typography.bodySmall)
                                Text("Method: ${record.display("method").pretty()} · Location: ${if (record.optBoolean("geo_verified")) "verified" else "not verified"}", style = MaterialTheme.typography.bodySmall)
                                record.str("clocked_in_by").takeIf { it.isNotBlank() }?.let { Text("Clocked in by $it", style = MaterialTheme.typography.bodySmall) }
                                record.str("notes").takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                                val pendingProxy = record.str("proxy_review_status") == "pending"
                                if (pendingProxy) Text("Proxy evidence awaiting review", color = MaterialTheme.colorScheme.error)
                                TextButton(enabled = !busy && date <= today() && !pendingProxy && record.optLong("user_id") > 0, onClick = {
                                    edit = ManualTarget(record.getLong("user_id"), record.display("staff"), record)
                                }) { Text("Correct record") }
                            }
                        }
                    }
                    AttendanceAdminTab.REPORT -> {
                        val summary = result.getJSONObject("summary")
                        val staff = result.rows("staff")
                        MetricRow("Attended" to summary.display("attended"), "On time" to summary.display("on_time"), "Late" to summary.display("late"))
                        val punctuality = if (summary.optInt("attended") > 0) "${summary.display("punctuality_rate")}%" else "—"
                        Text("Punctuality among attended days: $punctuality")
                        Text("Monthly totals use the server's scheduled working days for the entire month; missing days can include upcoming dates. Individual punctuality uses all scheduled days.", style = MaterialTheme.typography.bodySmall)
                        SearchAttendance(query) { query = it }
                        val shown = staff.filter { it.matchesName(query, "name") }
                        if (shown.isEmpty()) Text("No matching staff records.")
                        shown.forEach { employee ->
                            var expanded by remember(employee.optLong("id")) { mutableStateOf(false) }
                            AttendanceCard {
                                Text(employee.display("name"), style = MaterialTheme.typography.titleMedium)
                                Text("${employee.display("staff_id")} · ${employee.display("days")} scheduled days", style = MaterialTheme.typography.bodySmall)
                                Text("Early ${employee.display("early")}  ·  Present ${employee.display("present")}  ·  Late ${employee.display("late")}")
                                Text("Unattended / outstanding days: ${employee.display("absent")} · Punctuality ${if (employee.optInt("days") > 0) employee.display("punctuality") + "%" else "—"}", style = MaterialTheme.typography.bodySmall)
                                TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "Hide daily history" else "View daily history") }
                                if (expanded) {
                                    val details = employee.rows("detail")
                                    if (details.isEmpty()) Text("No recorded days.")
                                    details.forEach { row ->
                                        HorizontalDivider()
                                        Text("${row.display("date")} · ${row.display("status").pretty()}")
                                        Text("In ${row.display("clock_in")} · Out ${row.display("clock_out")}", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                    AttendanceAdminTab.QR -> {
                        val payload = result.getString("payload")
                        val bitmap = remember(payload) { runCatching {
                            val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, 480, 480)
                            Bitmap.createBitmap(matrix.width, matrix.height, Bitmap.Config.ARGB_8888).apply {
                                val pixels = IntArray(matrix.width * matrix.height) { i ->
                                    if (matrix[i % matrix.width, i / matrix.width]) android.graphics.Color.BLACK else android.graphics.Color.WHITE
                                }
                                setPixels(pixels, 0, matrix.width, 0, 0, matrix.width, matrix.height)
                            }.asImageBitmap()
                        }.getOrNull() }
                        Text("School clock-in QR", style = MaterialTheme.typography.titleLarge)
                        Text("Display this code at school. It remains valid until reset; keep it within authorized school use.")
                        bitmap?.let { Image(it, "School attendance QR", Modifier.fillMaxWidth().aspectRatio(1f).padding(16.dp)) }
                            ?: Text("Unable to render the QR code.", color = MaterialTheme.colorScheme.error)
                        OutlinedButton(enabled = !busy, onClick = { reset = true }) { Text("Reset QR code") }
                    }
                    AttendanceAdminTab.OFFLINE -> {
                        val rows = result.rows("records")
                        Text("${rows.size} pending offline submissions")
                        if (rows.isEmpty()) Text("No pending submissions.")
                        rows.forEach { record ->
                            AttendanceCard {
                                Text(record.display("staff"), style = MaterialTheme.typography.titleMedium)
                                Text("${record.display("staff_id")} · ${record.display("attendance_date")} · ${record.display("clock_in")}")
                                Text("Submitted by ${record.display("clocked_by")}", style = MaterialTheme.typography.bodySmall)
                                val verified = record.optBoolean("verifiable")
                                Text(if (verified) "QR proof recognized" else record.str("verification_issue").ifBlank { "Verification unavailable" })
                                Text("Location evidence: " + if (!record.isNull("lat") && !record.isNull("lng")) "recorded; server checks apply" else "not recorded", style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TextButton(enabled = !busy && verified, onClick = {
                                        review = OfflineDecision(record.getLong("id"), record.display("staff"), "approve")
                                    }) { Text("Approve") }
                                    TextButton(enabled = !busy, onClick = { review = OfflineDecision(record.getLong("id"), record.display("staff"), "reject") }) { Text("Reject") }
                                }
                            }
                        }
                    }
                    AttendanceAdminTab.PROXY -> {
                        val rows = result.rows("records")
                        Text("${rows.size} pending proxy reviews")
                        Text("Compare the captured photo with the staff profile before deciding.")
                        if (rows.isEmpty()) Text("No pending proxy reviews.")
                        rows.forEach { record ->
                            AttendanceCard {
                                Text(record.display("staff"), style = MaterialTheme.typography.titleMedium)
                                Text("${record.display("staff_id")} · ${record.display("attendance_date")} · ${record.display("clock_in")}")
                                Text("Clocked in by ${record.display("clocked_in_by")}")
                                Text("Proxy photo: ${if (record.optBoolean("has_proxy_photo")) "available" else "missing"} · Profile photo: ${if (record.optBoolean("has_profile_photo")) "available" else "missing"}")
                                TextButton(enabled = !busy, onClick = { proxyEvidence = record }) { Text("Review evidence") }
                            }
                        }
                    }
                    AttendanceAdminTab.SETTINGS -> AdminAttendanceSettings(result, busy) { payload ->
                        mutate { vm.saveSettings(payload) }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
    proxyEvidence?.let { record ->
        val id = record.getLong("id")
        var captured by remember(id) { mutableStateOf<Bitmap?>(null) }
        var profile by remember(id) { mutableStateOf<Bitmap?>(null) }
        var loading by remember(id) { mutableStateOf(true) }
        var decision by remember(id) { mutableStateOf<String?>(null) }
        LaunchedEffect(id) {
            try {
                captured = try { vm.proxyPhoto(id, "proxy") } catch (e: CancellationException) { throw e } catch (_: Exception) { null }
                profile = try { vm.proxyPhoto(id, "profile") } catch (e: CancellationException) { throw e } catch (_: Exception) { null }
            } finally { loading = false }
        }
        AlertDialog(onDismissRequest = { proxyEvidence = null }, title = { Text(record.display("staff")) },
            text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (loading) CircularProgressIndicator() else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text("Captured photo")
                            captured?.let { Image(it.asImageBitmap(), "Captured proxy evidence", Modifier.fillMaxWidth().aspectRatio(0.8f)) } ?: Text("Unavailable")
                        }
                        Column(Modifier.weight(1f)) {
                            Text("Staff profile")
                            profile?.let { Image(it.asImageBitmap(), "Staff profile photo", Modifier.fillMaxWidth().aspectRatio(0.8f)) } ?: Text("Unavailable")
                        }
                    }
                    if (captured == null || profile == null) Text("Both photos are required for approval. If evidence is missing, reject or investigate.")
                    decision?.let { Text(if (it == "approve") "Confirm approval?" else "Confirm rejection?") }
                }
            } },
            confirmButton = {
                if (decision != null) TextButton(onClick = { val action = decision!!; proxyEvidence = null; mutate { vm.reviewProxy(id, action) } }) { Text("Confirm") }
                else TextButton(enabled = !loading && captured != null && profile != null, onClick = { decision = "approve" }) { Text("Approve") }
            }, dismissButton = {
                if (decision == null && !loading) TextButton(onClick = { decision = "reject" }) { Text("Reject") }
                else TextButton(onClick = { proxyEvidence = null }) { Text("Close") }
            })
    }
    roster?.let { members ->
        val records = data?.rows("records").orEmpty()
        StaffPicker(members, onDismiss = { roster = null }) { member ->
            val id = member.getLong("id")
            val record = records.firstOrNull { it.optLong("user_id") == id }
            roster = null
            if (record?.str("proxy_review_status") == "pending") {
                message = "Review this staff member's pending proxy evidence before correcting the record."
            } else edit = ManualTarget(id, member.display("name"), record)
        }
    }
    edit?.let { target ->
        ManualAttendanceDialog(target, date, { edit = null }) { payload ->
            edit = null
            mutate { vm.saveRecord(payload) }
        }
    }
    review?.let { decision ->
        OfflineReviewDialog(decision, { review = null }) { payload ->
            review = null
            mutate { vm.reviewOffline(decision.id, payload) }
        }
    }
    if (reset) AlertDialog(onDismissRequest = { reset = false }, title = { Text("Reset school QR?") },
        text = { Text("All previous QR copies will become invalid. Staff will need the new code.") },
        confirmButton = { Button(onClick = { reset = false; mutate { vm.resetQr() } }) { Text("Reset QR") } },
        dismissButton = { TextButton(onClick = { reset = false }) { Text("Cancel") } })
}

@Composable
private fun AdminDateButton(value: String, monthOnly: Boolean = false, enabled: Boolean = true, onChange: (String) -> Unit) {
    val context = LocalContext.current
    OutlinedButton(enabled = enabled, onClick = {
        val current = lagosCalendar().apply { time = dateFormat().parse(value) ?: Date() }
        DatePickerDialog(context, { _, year, month, day ->
            onChange(String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day))
        }, current.get(Calendar.YEAR), current.get(Calendar.MONTH), current.get(Calendar.DAY_OF_MONTH)).apply {
            datePicker.maxDate = System.currentTimeMillis()
        }.show()
    }) { Text(if (monthOnly) value.take(7) else value) }
}

@Composable
private fun MetricRow(vararg stats: Pair<String, String>) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        stats.forEach { (label, number) ->
            OutlinedCard(Modifier.weight(1f)) {
                Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(number, style = MaterialTheme.typography.titleLarge)
                    Text(label, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
@Composable
private fun AttendanceCard(content: @Composable ColumnScope.() -> Unit) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp), content = content)
    }
}
private fun JSONObject.matchesName(query: String, key: String) =
    str(key).contains(query.trim(), true) || str("staff_id").contains(query.trim(), true)

@Composable
private fun SearchAttendance(query: String, onChange: (String) -> Unit) {
    OutlinedTextField(query, onChange, label = { Text("Search name or staff ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
}
private data class ManualTarget(val id: Long, val name: String, val record: JSONObject?)
private data class OfflineDecision(val id: Long, val name: String, val action: String)
@Composable
private fun StaffPicker(members: List<JSONObject>, onDismiss: () -> Unit, onSelect: (JSONObject) -> Unit) {
    var query by remember { mutableStateOf("") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Choose staff member") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SearchAttendance(query) { query = it }
                val shown = members.filter { it.matchesName(query, "name") }
                Column(Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState())) {
                    if (shown.isEmpty()) Text("No matching staff members.")
                    shown.forEach { member ->
                        TextButton(onClick = { onSelect(member) }, modifier = Modifier.fillMaxWidth()) {
                            Text("${member.display("name")} · ${member.display("staff_id")}")
                        }
                    }
                }
            }
        }, confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } })
}
@Composable
private fun ManualAttendanceDialog(target: ManualTarget, date: String, onDismiss: () -> Unit, onSave: (JSONObject) -> Unit) {
    var status by remember { mutableStateOf(target.record?.str("status").orEmpty().takeIf { it in setOf("early", "present", "late", "absent") } ?: "present") }
    var start by remember { mutableStateOf(target.record?.time("clock_in").orEmpty()) }
    var end by remember { mutableStateOf(target.record?.time("clock_out").orEmpty()) }
    var reason by remember { mutableStateOf("") }
    val valid = validManualTimes(status, start, end) && reason.isNotBlank() && reason.length <= 1000
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Correct attendance") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${target.name} · $date")
                Text("Saving replaces the existing attendance status and clock times. The change is recorded as manual.")
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("early", "present", "late", "absent").forEach { value ->
                        FilterChip(status == value, onClick = { status = value; if (value == "absent") { start = ""; end = "" } }, label = { Text(value.pretty()) })
                    }
                }
                if (status != "absent") {
                    OutlinedTextField(start, { start = it }, label = { Text("Clock in (HH:mm)") }, singleLine = true)
                    OutlinedTextField(end, { end = it }, label = { Text("Clock out (optional, HH:mm)") }, singleLine = true)
                }
                OutlinedTextField(reason, { reason = it }, label = { Text("Reason for correction") }, modifier = Modifier.fillMaxWidth())
            }
        }, confirmButton = { Button(enabled = valid, onClick = {
            onSave(JSONObject().put("user_id", target.id).put("attendance_date", date).put("status", status)
                .put("clock_in_time", nullableValue(start)).put("clock_out_time", nullableValue(end)).put("notes", reason.trim()))
        }) { Text("Save correction") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}
@Composable
private fun OfflineReviewDialog(decision: OfflineDecision, onDismiss: () -> Unit, onSave: (JSONObject) -> Unit) {
    var reason by remember { mutableStateOf("") }
    val rejected = decision.action == "reject"
    AlertDialog(onDismissRequest = onDismiss, title = { Text(if (rejected) "Reject submission?" else "Approve submission?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(decision.name)
                Text(if (rejected) "The pending submission will be rejected." else "Approval may update an existing attendance record. The server will reject invalid QR or required location evidence. Approve only after checking the evidence.")
                OutlinedTextField(reason, { reason = it }, label = { Text("Reason (required)") })
            }
        }, confirmButton = { Button(enabled = reason.isNotBlank() && reason.length <= 1000, onClick = {
            onSave(JSONObject().put("action", decision.action).put("reason", nullableValue(reason.trim())))
        }) { Text(if (rejected) "Reject" else "Approve") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

private data class Workday(val day: String, val working: Boolean, val start: String, val end: String, val grace: String)
private val weekdays = listOf("monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday")
@Composable
private fun AdminAttendanceSettings(data: JSONObject, busy: Boolean, onSave: (JSONObject) -> Unit) {
    val settings = data.getJSONObject("settings")
    val schedule = data.rows("working_days")
    if (schedule.size != 7 || schedule.map { it.str("day_of_week") }.toSet() != weekdays.toSet() || !settings.has("geo_enabled")) {
        Text("The server did not return a complete workweek. Settings cannot be safely changed.", color = MaterialTheme.colorScheme.error)
        return
    }
    var days by remember(data) { mutableStateOf(weekdays.map { day ->
        val row = schedule.first { it.str("day_of_week") == day }
        Workday(day, row.optBoolean("is_working"), row.time("resumption_time"), row.time("closing_time"), row.str("grace_minutes"))
    }) }
    var geo by remember(data) { mutableStateOf(settings.optBoolean("geo_enabled")) }
    var lat by remember(data) { mutableStateOf(settings.str("geo_lat")) }
    var lng by remember(data) { mutableStateOf(settings.str("geo_lng")) }
    var radius by remember(data) { mutableStateOf(settings.str("geo_radius_meters")) }
    var confirm by remember { mutableStateOf(false) }
    var locating by remember { mutableStateOf(false) }
    var locationMessage by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val locationClient = remember(context) { LocationServices.getFusedLocationProviderClient(context) }
    fun captureLocation() {
        locating = true
        locationMessage = "Getting a fresh GPS reading…"
        currentLocation(locationClient) { latitude, longitude, error ->
            locating = false
            if (latitude != null && longitude != null && error == null) {
                lat = String.format(Locale.US, "%.6f", latitude)
                lng = String.format(Locale.US, "%.6f", longitude)
                locationMessage = "Location captured. Confirm you are at the school, then save settings."
            } else locationMessage = error ?: "Location unavailable."
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        if (grants[Manifest.permission.ACCESS_FINE_LOCATION] == true) captureLocation()
        else locationMessage = "Precise location permission is required to capture the school coordinates."
    }
    fun change(index: Int, value: Workday) { days = days.toMutableList().apply { set(index, value) } }
    Text("Conventional programme working days", style = MaterialTheme.typography.titleMedium)
    days.forEachIndexed { index, day ->
        AttendanceCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(day.day.pretty(), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Switch(checked = day.working, onCheckedChange = { change(index, day.copy(working = it)) }, enabled = !busy)
            }
            if (day.working) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(day.start, { change(index, day.copy(start = it)) }, label = { Text("Open HH:mm") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(day.end, { change(index, day.copy(end = it)) }, label = { Text("Close HH:mm") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                OutlinedTextField(day.grace, { change(index, day.copy(grace = it)) }, label = { Text("Grace minutes (0–180)") }, singleLine = true)
            }
        }
    }
    AttendanceCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Location verification", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Switch(geo, { geo = it }, enabled = !busy)
        }
        Text("At the school's attendance point, capture your current location or enter verified school coordinates.", style = MaterialTheme.typography.bodySmall)
        OutlinedButton(enabled = !busy && !locating, onClick = {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) captureLocation()
            else permission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        }, modifier = Modifier.fillMaxWidth()) { Text(if (locating) "Capturing location…" else "Use my current location") }
        locationMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        OutlinedTextField(lat, { lat = it }, label = { Text("Latitude") }, singleLine = true)
        OutlinedTextField(lng, { lng = it }, label = { Text("Longitude") }, singleLine = true)
        OutlinedTextField(radius, { radius = it }, label = { Text("Radius (metres, 10–2000)") }, singleLine = true)
    }
    val valid = days.all { d ->
        (!d.working || (validAttendanceTime(d.start) && validAttendanceTime(d.end) && d.end > d.start)) &&
            (d.grace.toIntOrNull()?.let { it in 0..180 } == true)
    } && (lat.isBlank() || lat.toDoubleOrNull()?.let { it in -90.0..90.0 } == true) &&
        (lng.isBlank() || lng.toDoubleOrNull()?.let { it in -180.0..180.0 } == true) &&
        (radius.isBlank() || radius.toIntOrNull()?.let { it in 10..2000 } == true) &&
        (!geo || (lat.isNotBlank() && lng.isNotBlank() && radius.isNotBlank()))
    Button(onClick = { confirm = true }, enabled = valid && !busy && !locating, modifier = Modifier.fillMaxWidth()) { Text("Save attendance settings") }
    if (!valid) Text("Check working hours, grace minutes and location values.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    if (confirm) AlertDialog(onDismissRequest = { confirm = false }, title = { Text("Update school attendance settings?") },
        text = { Text("These settings affect the school's attendance schedules and verification. Parallel programme settings are unchanged.") },
        confirmButton = { Button(onClick = {
            confirm = false
            val week = JSONArray()
            days.forEach { day ->
                week.put(JSONObject().put("day_of_week", day.day).put("is_working", day.working)
                    .put("resumption_time", if (day.working) day.start else JSONObject.NULL)
                    .put("closing_time", if (day.working) day.end else JSONObject.NULL)
                    .put("grace_minutes", day.grace.toInt()))
            }
            onSave(JSONObject().put("working_days", week).put("geo_enabled", geo)
                .put("geo_lat", lat.toDoubleOrNull() ?: JSONObject.NULL)
                .put("geo_lng", lng.toDoubleOrNull() ?: JSONObject.NULL)
                .put("geo_radius_meters", radius.toIntOrNull() ?: JSONObject.NULL))
        }) { Text("Save changes") } }, dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } })
}
