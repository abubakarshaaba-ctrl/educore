package online.educoreng.educore.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import online.educoreng.educore.core.network.EduCoreApi
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject

@HiltViewModel
class NativeSkillsViewModel @Inject constructor(private val api: EduCoreApi) : ViewModel() {
    suspend fun index() = withContext(Dispatchers.IO) { api.mobileSkills().use { JSONObject(it.string()) } }
    suspend fun sheet(classId: Long, termId: Long) = withContext(Dispatchers.IO) {
        api.mobileSkillsSheet(classId, termId).use { JSONObject(it.string()) }
    }
    suspend fun save(classId: Long, termId: Long, draft: Map<Pair<Long,Long>, Int?>) = withContext(Dispatchers.IO) {
        api.saveMobileSkillsSheet(skillMutation(classId, termId, draft).toString().toRequestBody("application/json".toMediaType())).use { JSONObject(it.string()) }
    }
}

internal fun skillMutation(classId: Long, termId: Long, draft: Map<Pair<Long,Long>, Int?>): JSONObject {
    require(classId > 0 && termId > 0 && draft.isNotEmpty())
    val ratings = JSONArray()
    draft.entries.groupBy { it.key.first }.forEach { (student, entries) ->
        require(student > 0)
        val skills = JSONArray()
        entries.forEach { (key, value) ->
            require(key.second > 0 && (value == null || value in 1..5))
            skills.put(JSONObject().put("skill_id", key.second).put("rating", value ?: JSONObject.NULL))
        }
        ratings.put(JSONObject().put("student_id", student).put("skills", skills))
    }
    return JSONObject().put("class_arm_id", classId).put("term_id", termId).put("ratings", ratings)
}

internal fun JSONObject.nativeRows(key: String): List<JSONObject> =
    getJSONArray(key).let { a -> List(a.length()) { a.getJSONObject(it) } }
internal fun JSONObject.nativeText(key: String, fallback: String = "—"): String =
    if (isNull(key)) fallback else optString(key).ifBlank { fallback }

@Composable
internal fun NativeSkillsScreen(onBack: () -> Unit, online: Boolean, vm: NativeSkillsViewModel = hiltViewModel()) {
    var catalogue by remember { mutableStateOf<JSONObject?>(null) }
    var sheet by remember { mutableStateOf<JSONObject?>(null) }
    var classId by remember { mutableStateOf<Long?>(null) }
    var termId by remember { mutableStateOf<Long?>(null) }
    var studentId by remember { mutableStateOf<Long?>(null) }
    var draft by remember { mutableStateOf<Map<Pair<Long,Long>,Int?>>(emptyMap()) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var revision by remember { mutableIntStateOf(0) }
    var confirmLeave by remember { mutableStateOf<(() -> Unit)?>(null) }
    val scope = rememberCoroutineScope()
    fun change(action: () -> Unit) { if (draft.isNotEmpty()) confirmLeave = action else action() }
    BackHandler(draft.isNotEmpty() || busy) { if (!busy) change(onBack) }
    LaunchedEffect(online, revision) {
        if (!online) return@LaunchedEffect
        try {
            val item = vm.index()
            catalogue = item
            if (classId == null) classId = item.nativeRows("classes").firstOrNull()?.optLong("id")
            if (termId == null) termId = (item.nativeRows("terms").firstOrNull { it.optBoolean("current") } ?: item.nativeRows("terms").firstOrNull())?.optLong("id")
        } catch (e: CancellationException) { throw e } catch (_: Exception) { error = "Unable to load skills settings." }
    }
    LaunchedEffect(classId, termId, revision, online) {
        sheet = null; studentId = null
        val c = classId ?: return@LaunchedEffect
        val t = termId ?: return@LaunchedEffect
        if (!online) return@LaunchedEffect
        try {
            val value = vm.sheet(c,t)
            check(value.getJSONObject("class").getLong("id") == c && value.getJSONObject("term").getLong("id") == t)
            sheet = value
            studentId = value.nativeRows("students").firstOrNull()?.optLong("id")
            error = null
        } catch (e: CancellationException) { throw e } catch (_: Exception) { error = "Unable to load rating sheet." }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row { TextButton(onClick = { change(onBack) }, enabled = !busy) { Text("Back") }; Spacer(Modifier.weight(1f)); TextButton(onClick = { change { revision++; error = null } }, enabled = !busy && online) { Text("Refresh") } }
        Text("Skills rating", style = MaterialTheme.typography.titleLarge)
        if (!online) Text("Connect to the internet to load and save ratings.")
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        feedback?.let { Text(it) }
        val options = catalogue
        if (options != null) {
            ParentChoiceSelector("Class", options.nativeRows("classes").map { ParentChoice(it.getLong("id"),it.nativeText("name")) }, classId) { if (!busy) change { classId = it } }
            ParentChoiceSelector("Term", options.nativeRows("terms").map { ParentChoice(it.getLong("id"),"${it.nativeText("session")} · ${it.nativeText("name")}") }, termId) { if (!busy) change { termId = it } }
            if (classId == null || termId == null) Text("No classes or terms are available to this account.")
        } else if (online && error == null) CircularProgressIndicator()
        val loaded = sheet
        if (loaded != null) {
            val students = loaded.nativeRows("students")
            ParentChoiceSelector("Student", students.map { ParentChoice(it.getLong("id"),it.nativeText("name")) }, studentId) { if (!busy) studentId = it }
            val student = students.firstOrNull { it.optLong("id") == studentId }
            if (student == null) Text("No students assigned to this class.")
            else {
                val sid = student.getLong("id")
                val old = student.nativeRows("ratings").associate { it.getLong("skill_id") to it.optInt("rating") }
                val scale = loaded.nativeRows("rating_scale")
                loaded.nativeRows("skills").groupBy { it.nativeText("category") }.forEach { (category, skills) ->
                    Text(category.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.titleMedium)
                    skills.forEach { skill ->
                        val id = skill.getLong("id"); val key = sid to id
                        val selected = if (key in draft) draft[key] else old[id]
                        OutlinedCard(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(8.dp)) {
                                Text(skill.nativeText("name"), style = MaterialTheme.typography.bodyLarge)
                                Text(scale.firstOrNull { it.optInt("value") == selected }?.nativeText("label") ?: "Not rated", style = MaterialTheme.typography.bodySmall)
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    scale.sortedBy { it.optInt("value") }.forEach {
                                        val v = it.getInt("value")
                                        FilterChip(selected == v, onClick = { draft = draft + (key to v) }, label = { Text("$v") }, enabled = !busy && online)
                                    }
                                    FilterChip(selected == null, onClick = { draft = draft + (key to null) }, label = { Text("Clear") }, enabled = !busy && online)
                                }
                            }
                        }
                    }
                }
            }
            Button(enabled = online && !busy && draft.isNotEmpty(), onClick = {
                val c = classId ?: return@Button; val t = termId ?: return@Button
                val changes = draft
                busy = true; feedback = null; error = null
                scope.launch {
                    try {
                        val result = vm.save(c,t,changes)
                        draft = emptyMap(); feedback = result.nativeText("message","Skills ratings saved."); revision++
                    } catch (e: CancellationException) { throw e } catch (_: Exception) { error = "Ratings could not be saved. Your unsaved changes are retained." }
                    finally { busy = false }
                }
            }, modifier = Modifier.fillMaxWidth()) { Text(if (busy) "Saving…" else "Save ${draft.size} changes") }
        } else if (classId != null && termId != null && error == null && online) CircularProgressIndicator()
    }
    confirmLeave?.let { action ->
        AlertDialog(onDismissRequest = { confirmLeave = null }, title = { Text("Discard unsaved ratings?") },
            text = { Text("Your changes have not been saved.") }, confirmButton = { TextButton(onClick = { draft = emptyMap(); confirmLeave = null; action() }) { Text("Discard") } },
            dismissButton = { TextButton(onClick = { confirmLeave = null }) { Text("Keep editing") } })
    }
}
