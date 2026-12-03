package online.educoreng.educore.presentation

import androidx.compose.foundation.layout.*
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import online.educoreng.educore.core.network.EduCoreApi
import online.educoreng.educore.core.network.dto.PersonalPayslipDto
import online.educoreng.educore.core.network.dto.PersonalPayslipDetailDto
import online.educoreng.educore.core.designsystem.component.EduCorePageHeader
import online.educoreng.educore.core.designsystem.component.EduCoreDashboardCard
import java.text.NumberFormat
import java.util.Locale

@HiltViewModel
class PersonalPayslipViewModel @Inject constructor(private val api: EduCoreApi): ViewModel() {
    suspend fun list() = api.personalPayslips().payslips
    suspend fun detail(id: Long) = api.personalPayslip(id)
    suspend fun savePdf(id: Long, resolver: android.content.ContentResolver, uri: android.net.Uri) = withContext(Dispatchers.IO) {
        api.personalPayslipPdf(id).use { body ->
            val output = resolver.openOutputStream(uri, "wt") ?: error("Unable to open destination")
            output.use { target -> body.byteStream().use { source -> source.copyTo(target) } }
        }
    }
}

@HiltViewModel
class StaffIdDocumentViewModel @Inject constructor(private val api: EduCoreApi) : ViewModel() {
    suspend fun savePdf(resolver: android.content.ContentResolver, uri: android.net.Uri) =
        withContext(Dispatchers.IO) {
            api.mobileIdCardPdf().use { body ->
                val output = resolver.openOutputStream(uri, "wt") ?: error("Unable to open destination")
                output.use { target -> body.byteStream().copyTo(target) }
            }
        }
}

@Composable
internal fun StaffIdPdfButton(vm: StaffIdDocumentViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri == null) {
            busy = false
        } else {
            scope.launch {
                try {
                    vm.savePdf(context.contentResolver, uri)
                    message = "Official staff ID saved."
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    message = "Unable to save the staff ID PDF. The selected file may be incomplete."
                } finally {
                    busy = false
                }
            }
        }
    }
    FilledTonalButton(
        enabled = !busy,
        onClick = {
            busy = true
            message = null
            picker.launch("EduCore-Staff-ID.pdf")
        },
    ) { Text(if (busy) "Saving PDF…" else "Save official staff ID") }
    message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
}

private fun money(value: Double): String = NumberFormat.getCurrencyInstance(Locale("en", "NG")).format(value)

@Composable
internal fun PersonalPayslipScreen(onBack: () -> Unit, vm: PersonalPayslipViewModel = hiltViewModel()) {
    var records by remember { mutableStateOf<List<PersonalPayslipDto>>(emptyList()) }
    var selected by remember { mutableStateOf<Long?>(null) }
    var detail by remember { mutableStateOf<PersonalPayslipDetailDto?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf(false) }
    var retry by remember { mutableStateOf(0) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    var downloadMessage by remember { mutableStateOf<String?>(null) }
    var pendingId by remember { mutableStateOf<Long?>(null) }
    BackHandler(enabled = selected != null) {
        selected = null
        downloadMessage = null
    }
    val saveDocument = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val id = pendingId
        pendingId = null
        if (uri != null && id != null) scope.launch {
            saving = true
            downloadMessage = null
            try {
                vm.savePdf(id, context.contentResolver, uri)
                downloadMessage = "Official payslip saved."
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { downloadMessage = "Unable to save the PDF. The selected file may be incomplete." }
            finally { saving = false }
        }
    }
    LaunchedEffect(selected, retry) {
        loading = true
        error = false
        detail = null
        try {
            val id = selected
            if (id == null) records = vm.list() else detail = vm.detail(id)
        } catch (e: CancellationException) { throw e }
        catch (e: Exception) { error = true }
        finally { loading = false }
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { EduCorePageHeader(if (selected == null) "My payslips" else "Payslip details", "Personal salary records", onBack = { if (selected != null) selected = null else onBack() }) }
        when {
            loading -> item { CircularProgressIndicator() }
            error -> item { Text("Unable to load your payslip."); TextButton(onClick = { retry++ }) { Text("Retry") } }
            selected == null -> {
                if (records.isEmpty()) item { Text("No released payslips available.") }
                items(records, key = { it.id }) { record ->
                    Card(onClick = { selected = record.id }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(record.periodTitle ?: "Payslip", style = MaterialTheme.typography.titleMedium)
                            Text(money(record.netPay), style = MaterialTheme.typography.headlineSmall)
                            Text("Gross: " + money(record.grossPay))
                            record.status?.let { Text(it) }
                            Text("View details", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
            else -> detail?.let { slip ->
                item {
                    Surface(color = Color(0xFF0B1F3A), contentColor = Color.White, shape = MaterialTheme.shapes.large) {
                        Column(Modifier.fillMaxWidth().padding(20.dp)) {
                            Text(slip.periodTitle ?: "Payslip")
                            Text("Net pay", color = Color(0xFFD4A017))
                            Text(money(slip.netPay), style = MaterialTheme.typography.headlineMedium)
                            slip.status?.let { Text(it) }
                        }
                    }
                }
                item {
                    Button(enabled = !saving && pendingId == null, modifier = Modifier.fillMaxWidth(), onClick = {
                        pendingId = slip.id
                        saveDocument.launch("EduCore-Payslip-${slip.id}.pdf")
                    }) { Text(if (saving) "Saving PDF…" else "Save official PDF") }
                    downloadMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                }
                item { EduCoreDashboardCard(Modifier.fillMaxWidth()) {
                    Text("Earnings", style = MaterialTheme.typography.titleMedium)
                    slip.earnings.forEach { (key, value) -> PayLine(key, value) }
                } }
                item { EduCoreDashboardCard(Modifier.fillMaxWidth()) {
                    Text("Deductions", style = MaterialTheme.typography.titleMedium)
                    slip.deductions.forEach { (key, value) ->
                        if (value is Number) PayLine(key, value.toDouble())
                    }
                    (slip.deductions["breakdown"] as? List<*>)?.forEach { entry ->
                        val deduction = entry as? Map<*, *> ?: return@forEach
                        val label = deduction["label"] as? String ?: return@forEach
                        val amount = when (val value = deduction["amount"]) {
                            is Number -> value.toDouble()
                            is String -> value.toDoubleOrNull()
                            else -> null
                        }
                        if (amount != null) PayLine(label, amount)
                    }
                } }
            }
        }
    }
}

@Composable
private fun PayLine(key: String, value: Double) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(key.replace('_', ' ').replaceFirstChar { it.uppercase() }, modifier = Modifier.weight(1f))
        Text(money(value))
    }
}
