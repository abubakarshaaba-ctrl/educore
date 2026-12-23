package online.educoreng.educore.presentation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.material3.Surface
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.Color
import online.educoreng.educore.core.designsystem.icon.EduCoreIcons
import online.educoreng.educore.core.designsystem.theme.EduCoreColors
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import online.educoreng.educore.core.common.AppResult
import online.educoreng.educore.core.data.repository.CommunicationRepository
import online.educoreng.educore.core.designsystem.component.EduCoreDashboardCard
import online.educoreng.educore.core.designsystem.component.EduCoreEmptyState
import online.educoreng.educore.core.designsystem.component.EduCoreErrorState
import online.educoreng.educore.core.designsystem.component.EduCoreLoadingState
import online.educoreng.educore.core.designsystem.component.EduCorePageHeader
import online.educoreng.educore.core.designsystem.component.EduCoreSecondaryButton
import online.educoreng.educore.core.designsystem.layout.eduCoreScreenPadding
import online.educoreng.educore.core.model.SchoolEvent
import online.educoreng.educore.core.network.EduCoreApi
import org.json.JSONObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import java.text.NumberFormat
import java.util.Currency

@HiltViewModel
class FamilyScreensViewModel @Inject constructor(
    private val api: EduCoreApi,
    private val communication: CommunicationRepository,
) : ViewModel() {
    suspend fun overview(child: Long?) = withContext(Dispatchers.IO) {
        api.parentDashboardRaw(child).use { JSONObject(it.string()) }
    }

    suspend fun fees(child: Long?) = withContext(Dispatchers.IO) {
        api.parentFeesRaw(child).use { JSONObject(it.string()) }
    }

    suspend fun invoice(id: Long) = withContext(Dispatchers.IO) {
        api.parentFeeInvoiceRaw(id).use { JSONObject(it.string()) }
    }

    suspend fun verify(reference: String) = withContext(Dispatchers.IO) {
        api.verifyParentFeeRaw(JSONObject().put("reference", reference).toString().toRequestBody("application/json".toMediaType())).use { JSONObject(it.string()) }
    }

    suspend fun saveReportPdf(child: Long, result: Long, parallel: Boolean, context: android.content.Context, uri: android.net.Uri) = withContext(Dispatchers.IO) {
        val temp = java.io.File.createTempFile("report-", ".pdf", context.cacheDir)
        try {
            api.parentReportPdf(result, child, parallel).use { body ->
                body.byteStream().use { input ->
                    temp.outputStream().use { output ->
                        val buffer = ByteArray(8192)
                        var total = 0L
                        while (true) {
                            val size = input.read(buffer)
                            if (size < 0) break
                            total += size
                            check(total <= 30L * 1024 * 1024) { "Report too large" }
                            output.write(buffer, 0, size)
                        }
                    }
                }
                check(body.contentLength() < 0 || temp.length() == body.contentLength()) { "Incomplete report" }
            }
            check(temp.length() > 5 && temp.inputStream().use { ByteArray(5).let { bytes -> if (it.read(bytes) == 5) bytes.decodeToString() else "" } } == "%PDF-") { "Invalid report" }
            (context.contentResolver.openOutputStream(uri) ?: error("Unavailable")).use { out -> temp.inputStream().use { it.copyTo(out) } }
        } finally { temp.delete() }
    }

    suspend fun events(): List<SchoolEvent> = when (val result = communication.events()) {
        is AppResult.Success -> result.value
        is AppResult.Failure -> error(result.error.userMessage)
    }
}

private fun JSONObject.rows(key: String): List<JSONObject> =
    optJSONArray(key)?.let { items -> (0 until items.length()).mapNotNull(items::optJSONObject) }.orEmpty()

private fun JSONObject.label(key: String): String =
    if (isNull(key)) "" else optString(key).trim()

private fun amount(value: Double, currency: String = "NGN"): String =
    NumberFormat.getCurrencyInstance().apply {
        this.currency = runCatching { Currency.getInstance(currency) }.getOrElse { Currency.getInstance("NGN") }
    }.format(value)

@Composable
internal fun ChildOverviewScreen(
    onBack: () -> Unit,
    onCalendar: (() -> Unit)?,
    onFees: ((Long) -> Unit)?,
    onReports: ((Long) -> Unit)?,
    vm: FamilyScreensViewModel = hiltViewModel(),
) {
    var child by remember { mutableStateOf<Long?>(null) }
    FamilyWorkspace(onBack, child, { id ->
        val overview = vm.overview(id)
        val upcoming = if (onCalendar == null) emptyList() else try {
            val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
            vm.events().filter { it.endDate.orEmpty().ifBlank { it.startDate }.take(10) >= today }
                .sortedBy { it.startDate }.take(3)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
        overview to upcoming
    }) { (data, upcoming) ->
        ChildChoices(data.rows("children"), data.optJSONObject("selected_child")?.optLong("id")) { child = it }
        val selected = data.optJSONObject("selected_child")
        if (selected == null) {
            EduCoreEmptyState("No linked children", "Contact your school to link a child to your account.")
        } else {
            Surface(color = EduCoreColors.Navy900, contentColor = Color.White, shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(selected.label("name"), style = MaterialTheme.typography.headlineSmall)
                    Text(listOf(selected.optJSONObject("class")?.label("name").orEmpty(), selected.label("admission_number"))
                        .filter(String::isNotBlank).joinToString(" · "), style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD8E4F4))
                }
            }
            val term = data.optJSONObject("current_term")?.label("name").orEmpty()
            val attendance = data.optJSONObject("attendance")
            val total = attendance?.optInt("total") ?: 0
            Text(term.ifBlank { "Academic summary" }, style = MaterialTheme.typography.titleMedium)
            SummaryCard("Attendance", "", if (total == 0) "No attendance recorded for this term." else "${attendance?.optInt("present")} of $total sessions present",
                progress = attendance?.optInt("present", -1)?.takeIf { total > 0 && it in 0..total }?.let { it.toFloat() / total })
            val result = data.optJSONObject("result")
            SummaryCard("Latest result", "", result?.label("average")?.takeIf(String::isNotBlank)?.let { "Average $it%" } ?: "No published result for this term.")
            val id = selected.getLong("id")
            onFees?.let { open ->
                BalanceCard(amount(data.optDouble("outstanding_balance", 0.0)), "Outstanding fees")
                EduCoreSecondaryButton("Fees & receipts", { open(id) }, Modifier.fillMaxWidth())
            }
            onReports?.let { open ->
                EduCoreSecondaryButton("All results & report PDFs", { open(id) }, Modifier.fillMaxWidth())
            }
            val announcements = data.rows("announcements").take(4)
            if (announcements.isNotEmpty()) Text("School announcements", style = MaterialTheme.typography.titleMedium)
            announcements.forEach { SummaryCard(it.label("title"), "", it.label("body")) }
            if (upcoming.isNotEmpty()) {
                Text("Upcoming dates", style = MaterialTheme.typography.titleLarge)
                upcoming.forEach { SummaryCard(it.title, it.startDate.take(10), "") }
            }
            onCalendar?.let { EduCoreSecondaryButton("School calendar", it, Modifier.fillMaxWidth()) }
        }
    }
}

@Composable
internal fun SchoolCalendarScreen(onBack: () -> Unit, vm: FamilyScreensViewModel = hiltViewModel()) {
    FamilyWorkspace(onBack, Unit, { vm.events() }) { events ->
        if (events.isEmpty()) EduCoreEmptyState("No school events", "Upcoming events will appear here when published.")
        events.sortedBy { it.startDate }.forEach { event ->
            SummaryCard(
                event.title,
                listOf(event.startDate.take(10), event.endDate.orEmpty().take(10)).filter(String::isNotBlank).distinct().joinToString(" – "),
                event.description.orEmpty(),
            )
        }
    }
}

@Composable
internal fun FeesReceiptsScreen(onBack: () -> Unit, initialChild: Long?, vm: FamilyScreensViewModel = hiltViewModel()) {
    var child by remember { mutableStateOf(initialChild) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<List<String>>(emptyList()) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var revision by remember { mutableIntStateOf(0) }
    var invoiceDetail by remember(child) { mutableStateOf<JSONObject?>(null) }
    var referenceInput by remember(child) { mutableStateOf("") }
    var busy by remember(child) { mutableStateOf(false) }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val lines = pending
        pending = emptyList()
        if (uri != null && lines.isNotEmpty()) scope.launch {
            feedback = try {
                withContext(Dispatchers.IO) {
                    val pdf = android.graphics.pdf.PdfDocument()
                    try {
                        val page = pdf.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(595, 842, 1).create())
                        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { textSize = 14f; color = android.graphics.Color.BLACK }
                        var y = 60f
                        lines.forEach { line ->
                            val layout = android.text.StaticLayout.Builder.obtain(line, 0, line.length, android.text.TextPaint(paint), 495).build()
                            page.canvas.save()
                            page.canvas.translate(50f, y)
                            layout.draw(page.canvas)
                            page.canvas.restore()
                            y += layout.height + 14f
                        }
                        pdf.finishPage(page)
                        (context.contentResolver.openOutputStream(uri) ?: error("Unavailable")).use { pdf.writeTo(it) }
                    } finally { pdf.close() }
                }
                "Payment confirmation saved."
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                "Could not save the payment confirmation."
            }
        }
    }
    FamilyWorkspace(onBack, child to revision, { (id, _) -> vm.fees(id) }) { data ->
        val selected = data.optLong("selected_child_id")
        val children = data.rows("children")
        val selectedName = children.firstOrNull { it.optLong("id") == selected }?.label("name").orEmpty()
        ChildChoices(children, selected) { if (!busy) { child = it; feedback = null } }
        val invoices = data.rows("invoices")
        if (invoices.isEmpty()) EduCoreEmptyState("No invoices", "There are no invoices for this child.")
        else {
            BalanceCard(amount(invoices.sumOf { it.optDouble("balance", 0.0) }), "Outstanding balance")
            Text("Invoices", style = MaterialTheme.typography.titleMedium)
            if (selected > 0 && invoices.any { it.optDouble("balance", 0.0) > 0 }) {
                Text("Contact the school for payment instructions. You can verify an existing online payment below without leaving the app.", style = MaterialTheme.typography.bodySmall)
            }
            invoices.forEach { invoice ->
                val due = invoice.label("due_date")
                EduCoreDashboardCard(Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(invoice.label("number"), style = MaterialTheme.typography.titleMedium)
                        Text(listOf(invoice.label("session"), invoice.label("term"), invoice.label("status")).filter(String::isNotBlank).joinToString(" · "))
                        Text("Total ${amount(invoice.optDouble("total_amount", 0.0))} · Paid ${amount(invoice.optDouble("amount_paid", 0.0))}")
                        Text("Balance ${amount(invoice.optDouble("balance", 0.0))}" + if (due.isBlank()) "" else " · Due $due")
                        TextButton(enabled = !busy, onClick = {
                            val id = invoice.optLong("id")
                            if (id > 0) {
                                busy = true
                                scope.launch {
                                    try { invoiceDetail = vm.invoice(id) }
                                    catch (e: CancellationException) { throw e }
                                    catch (_: Exception) { feedback = "Unable to load invoice details." }
                                    finally { busy = false }
                                }
                            }
                        }) { Text("View invoice details") }
                    }
                }
            }
        }
        if (selected > 0) {
            Text("Verify online payment", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(referenceInput, { referenceInput = it }, label = { Text("Payment reference") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            TextButton(enabled = !busy && referenceInput.isNotBlank() && referenceInput.length <= 120, onClick = {
                busy = true
                scope.launch {
                    try {
                        val result = vm.verify(referenceInput.trim())
                        feedback = result.label("message").ifBlank { "Verification response received. Check the updated payment history for status." }
                        revision++
                    } catch (e: CancellationException) { throw e }
                    catch (_: Exception) { feedback = "Payment could not be verified. Check the reference or contact your school." }
                    finally { busy = false }
                }
            }) { Text(if (busy) "Please wait…" else "Verify reference") }
        }
        Text("Payment history", style = MaterialTheme.typography.titleLarge)
        feedback?.let { Text(it) }
        val payments = data.rows("payments").filter { it.optLong("student_id") == selected }
        if (payments.isEmpty()) Text("No payments recorded.")
        payments.forEach { payment ->
            val reference = payment.label("reference")
            val currency = payment.label("currency").ifBlank { "NGN" }
            val total = amount(payment.optDouble("amount", 0.0), currency)
            val status = payment.label("status")
            val date = payment.label("paid_at").take(10)
            EduCoreDashboardCard(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(total, style = MaterialTheme.typography.titleMedium)
                    Text(listOf(status, date, reference).filter(String::isNotBlank).joinToString(" · "))
                    if (date.isNotBlank() && status.lowercase() in setOf("success", "successful", "paid", "completed", "verified")) {
                        EduCoreSecondaryButton("Download payment confirmation", {
                            pending = listOf("EduCoreNG — recorded payment confirmation", "Student: $selectedName", "Amount: $total", "Date: $date", "Reference: $reference", "Status: $status", "This is a record of the payment, not an official school receipt.")
                            save.launch("EduCoreNG-Payment-${payment.optLong("id")}.pdf")
                        }, Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
    invoiceDetail?.let { response ->
        val row = response.optJSONObject("invoice") ?: response
        AlertDialog(onDismissRequest = { invoiceDetail = null }, title = { Text(row.label("number").ifBlank { "Invoice details" }) },
            text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Total: ${amount(row.optDouble("total_amount", 0.0))}")
                Text("Paid: ${amount(row.optDouble("amount_paid", 0.0))}")
                Text("Balance: ${amount(row.optDouble("balance", 0.0))}")
                Text("Status: ${row.label("status")}")
                row.rows("items").forEach { item -> Text("${item.label("description").ifBlank { item.label("name") }} — ${amount(item.optDouble("amount", 0.0))}") }
                if (row.rows("installments").isNotEmpty()) Text("Payment plan", style = MaterialTheme.typography.titleMedium)
                row.rows("installments").forEach { item ->
                    Text("Installment ${item.label("number")} · Due ${item.label("due_date")} · ${item.label("status")}")
                    Text("Due ${amount(item.optDouble("amount_due", 0.0))} · Paid ${amount(item.optDouble("amount_paid", 0.0))} · Balance ${amount(item.optDouble("balance", 0.0))}")
                }
            } }, confirmButton = { TextButton(onClick = { invoiceDetail = null }) { Text("Close") } })
    }
}

@Composable
private fun ChildChoices(children: List<JSONObject>, selected: Long?, onSelect: (Long) -> Unit) {
    if (children.size < 2) return
    ParentChoiceSelector("Child", children.mapNotNull { child ->
        child.optLong("id").takeIf { it > 0 }?.let { ParentChoice(it, child.label("name")) }
    }, selected, onSelect)
}

@Composable
private fun BalanceCard(value: String, label: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer, shape = MaterialTheme.shapes.medium,
    ) {
        Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(EduCoreIcons.Payments, null, Modifier.size(26.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(label, style = MaterialTheme.typography.bodySmall)
                Text(value, style = MaterialTheme.typography.headlineMedium)
            }
        }
    }
}

@Composable
private fun SummaryCard(title: String, subtitle: String, content: String, progress: Float? = null) {
    EduCoreDashboardCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (content.isNotBlank()) Text(content, style = MaterialTheme.typography.bodyMedium)
            progress?.let {
                androidx.compose.material3.LinearProgressIndicator(progress = { it },
                    modifier = Modifier.fillMaxWidth().height(6.dp))
            }
        }
    }
}

@Composable
private fun <Key, Data> FamilyWorkspace(
    onBack: () -> Unit,
    requestKey: Key,
    load: suspend (Key) -> Data,
    content: @Composable (Data) -> Unit,
) {
    var attempt by remember { mutableIntStateOf(0) }
    var data by remember(requestKey, attempt) { mutableStateOf<Data?>(null) }
    var failed by remember(requestKey, attempt) { mutableStateOf(false) }
    LaunchedEffect(requestKey, attempt) {
        try {
            data = load(requestKey)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            failed = true
        }
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(eduCoreScreenPadding()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { ParentPageContext(null, onBack, onRefresh = if (data != null) ({ attempt++ }) else null) }
        item {
            val loaded = data
            when {
                failed -> EduCoreErrorState("Could not load this page.", onRetry = { attempt++ })
                loaded != null -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { content(loaded) }
                else -> EduCoreLoadingState(message = "Loading…")
            }
        }
    }
}
