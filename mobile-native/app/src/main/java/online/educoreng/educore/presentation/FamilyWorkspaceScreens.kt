package online.educoreng.educore.presentation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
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
    onPortal: () -> Unit,
    vm: FamilyScreensViewModel = hiltViewModel(),
) {
    var child by remember { mutableStateOf<Long?>(null) }
    FamilyWorkspace("Child overview", onBack, child, { id ->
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
            SummaryCard(selected.label("name"), selected.optJSONObject("class")?.label("name").orEmpty(), selected.label("admission_number"))
            val term = data.optJSONObject("current_term")?.label("name").orEmpty()
            val attendance = data.optJSONObject("attendance")
            val total = attendance?.optInt("total") ?: 0
            SummaryCard("Attendance", term, if (total == 0) "No attendance recorded for this term." else "${attendance?.optInt("present")} of $total sessions present")
            val result = data.optJSONObject("result")
            SummaryCard("Latest result", term, result?.label("average")?.takeIf(String::isNotBlank)?.let { "Average $it%" } ?: "No published result for this term.")
            data.rows("announcements").take(4).forEach { SummaryCard(it.label("title"), "", it.label("body")) }
            if (upcoming.isNotEmpty()) {
                Text("Upcoming dates", style = MaterialTheme.typography.titleLarge)
                upcoming.forEach { SummaryCard(it.title, it.startDate.take(10), "") }
            }
            onCalendar?.let { EduCoreSecondaryButton("School calendar", it, Modifier.fillMaxWidth()) }
            val id = selected.getLong("id")
            onFees?.let { open ->
                SummaryCard("Outstanding fees", "", amount(data.optDouble("outstanding_balance", 0.0)))
                EduCoreSecondaryButton("Fees & receipts", { open(id) }, Modifier.fillMaxWidth())
            }
            onReports?.let { open ->
                EduCoreSecondaryButton("All results & report PDFs", { open(id) }, Modifier.fillMaxWidth())
            }
            EduCoreSecondaryButton("Open full parent portal", onPortal, Modifier.fillMaxWidth())
        }
    }
}

@Composable
internal fun SchoolCalendarScreen(onBack: () -> Unit, vm: FamilyScreensViewModel = hiltViewModel()) {
    FamilyWorkspace("School calendar", onBack, Unit, { vm.events() }) { events ->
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
internal fun FeesReceiptsScreen(onBack: () -> Unit, initialChild: Long?, onCheckout: (Long) -> Unit, vm: FamilyScreensViewModel = hiltViewModel()) {
    var child by remember { mutableStateOf(initialChild) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<List<String>>(emptyList()) }
    var feedback by remember { mutableStateOf<String?>(null) }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        val lines = pending
        pending = emptyList()
        if (uri != null && lines.isNotEmpty()) scope.launch {
            feedback = try {
                withContext(Dispatchers.IO) {
                    val output = context.contentResolver.openOutputStream(uri) ?: error("Unavailable")
                    output.bufferedWriter().use { it.write(lines.joinToString("\n")) }
                }
                "Payment confirmation saved."
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                "Could not save the payment confirmation."
            }
        }
    }
    FamilyWorkspace("Fees & receipts", onBack, child, vm::fees) { data ->
        val selected = data.optLong("selected_child_id")
        val children = data.rows("children")
        val selectedName = children.firstOrNull { it.optLong("id") == selected }?.label("name").orEmpty()
        ChildChoices(children, selected) { child = it; feedback = null }
        val invoices = data.rows("invoices")
        if (invoices.isEmpty()) EduCoreEmptyState("No invoices", "There are no invoices for this child.")
        else {
            SummaryCard("Outstanding balance", "", amount(invoices.sumOf { it.optDouble("balance", 0.0) }))
            if (selected > 0 && invoices.any { it.optDouble("balance", 0.0) > 0 }) {
                EduCoreSecondaryButton("Review & pay fees online", { onCheckout(selected) }, Modifier.fillMaxWidth())
            }
            invoices.forEach { invoice ->
                val due = invoice.label("due_date")
                SummaryCard(
                    invoice.label("number"),
                    listOf(invoice.label("term"), invoice.label("status").replaceFirstChar { it.uppercase() }).filter(String::isNotBlank).joinToString(" · "),
                    "Balance ${amount(invoice.optDouble("balance", 0.0))}" + if (due.isBlank()) "" else " · Due $due",
                )
            }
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
                            pending = listOf("EduCore payment confirmation", "Student: $selectedName", "Amount: $total", "Date: $date", "Reference: $reference")
                            save.launch("EduCore-Payment-${payment.optLong("id")}.txt")
                        }, Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

@Composable
private fun ChildChoices(children: List<JSONObject>, selected: Long?, onSelect: (Long) -> Unit) {
    if (children.size < 2) return
    Text("Choose a child", style = MaterialTheme.typography.titleMedium)
    children.forEach { child ->
        val id = child.optLong("id")
        OutlinedButton(onClick = { onSelect(id) }, enabled = id > 0 && id != selected, modifier = Modifier.fillMaxWidth()) {
            Text(child.label("name") + if (id == selected) " · Selected" else "")
        }
    }
}

@Composable
private fun SummaryCard(title: String, subtitle: String, content: String) {
    EduCoreDashboardCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (subtitle.isNotBlank()) Text(subtitle, style = MaterialTheme.typography.bodySmall)
            if (content.isNotBlank()) Text(content, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun <Key, Data> FamilyWorkspace(
    title: String,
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
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { EduCorePageHeader(title, onBack = onBack) }
        if (data != null) item {
            EduCoreSecondaryButton("Refresh", { attempt++ }, Modifier.fillMaxWidth())
        }
        item {
            val loaded = data
            when {
                failed -> EduCoreErrorState("Could not load this page.", onRetry = { attempt++ })
                loaded != null -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { content(loaded) }
                else -> EduCoreLoadingState(message = "Loading…")
            }
        }
    }
}
