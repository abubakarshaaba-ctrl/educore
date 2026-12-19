package online.educoreng.educore.presentation

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val LIMIT = 10 * 1024 * 1024
private val imageExtensions = setOf("jpg", "jpeg", "png", "webp")
private val audioExtensions = setOf("m4a", "webm", "ogg", "mp3", "wav", "aac")
private fun clock(ms: Int): String = String.format(Locale.ROOT, "%d:%02d", ms / 60000, (ms / 1000) % 60)

private fun decodePreview(bytes: ByteArray): android.graphics.Bitmap? {
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    var sample = 1
    while (maxOf(options.outWidth, options.outHeight) / sample > 1600) sample *= 2
    options.inJustDecodeBounds = false
    options.inSampleSize = sample
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
}
private fun readAttachment(stream: java.io.InputStream?): ByteArray =
    stream?.use { input ->
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(16384)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            if (out.size() + n > LIMIT) throw IOException("Choose a file under 10 MB.")
            out.write(buffer, 0, n)
        }
        out.toByteArray()
    } ?: throw IOException("The selected file is unavailable.")

@Composable
internal fun AgentChatMedia(enabled: Boolean, draft: String, onDraftChange: (String) -> Unit,
    onError: (String) -> Unit, sendText: () -> Unit,
    send: (String, suspend () -> ByteArray) -> Unit) {
    val context = LocalContext.current
    val resolver = context.contentResolver
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var uri by remember { mutableStateOf<Uri?>(null) }
    var note by remember { mutableStateOf<File?>(null) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var menu by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var elapsed by remember { mutableIntStateOf(0) }
    var recordedDuration by remember { mutableIntStateOf(0) }
    fun discard() {
        runCatching { recorder?.release() }
        recorder = null
        note?.delete()
        note = null
        uri = null
        name = ""
        elapsed = 0
        recordedDuration = 0
    }
    fun stop() {
        try {
            recorder?.stop()
            recorder?.release()
            recorder = null
            recordedDuration = elapsed
        } catch (_: RuntimeException) {
            discard()
            onError("Recording was too short. Try again.")
        }
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && recorder != null) discard()
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); discard() }
    }
    LaunchedEffect(recorder) {
        val startTime = android.os.SystemClock.elapsedRealtime()
        while (recorder != null) {
            elapsed = (android.os.SystemClock.elapsedRealtime() - startTime).toInt()
            delay(200)
        }
    }
    fun picked(value: Uri?) {
        if (value == null) return
        discard()
        uri = value
        name = runCatching {
            resolver.query(value, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                if (it.moveToFirst()) it.getString(0) else null
            }
        }.getOrNull() ?: "attachment"
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { picked(it) }
    val file = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { picked(it) }
    fun start() {
        discard()
        try {
            note = File.createTempFile("voice-", ".m4a", context.cacheDir)
            @Suppress("DEPRECATION")
            val device = MediaRecorder()
            recorder = device
            device.setAudioSource(MediaRecorder.AudioSource.MIC)
            device.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            device.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            device.setAudioEncodingBitRate(64000)
            device.setMaxFileSize(LIMIT.toLong() - 65536)
            device.setOnInfoListener { _, what, _ ->
                if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_FILESIZE_REACHED) {
                    runCatching { recorder?.release() }
                    recorder = null
                    recordedDuration = elapsed
                }
            }
            device.setOutputFile(note!!.absolutePath)
            device.prepare()
            device.start()
            name = "voice-note.m4a"
        } catch (_: Exception) { discard(); onError("Could not start recording. Check microphone access.") }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) start() else onError("Allow microphone access in Android app settings to record a voice note.")
    }
    val ready = name.isNotEmpty() && recorder == null
    val hasContent = ready || draft.isNotBlank()
    Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)) {
            if (recorder != null) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = { discard() }) { Icon(Icons.Default.Close, "Cancel recording") }
                    Icon(Icons.Default.Mic, null, tint = MaterialTheme.colorScheme.error)
                    Text("Recording  " + clock(elapsed), Modifier.weight(1f), color = MaterialTheme.colorScheme.error)
                    FilledIconButton(onClick = { stop() }) { Icon(Icons.Default.Stop, "Finish recording") }
                }
            } else {
                if (ready) {
                    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(12.dp)) {
                        Row(Modifier.fillMaxWidth().padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                            val selectedUri = uri
                            val thumb by produceState<android.graphics.Bitmap?>(null, selectedUri) {
                                if (selectedUri != null && name.substringAfterLast('.').lowercase() in imageExtensions) {
                                    try { value = withContext(Dispatchers.IO) { decodePreview(readAttachment(resolver.openInputStream(selectedUri))) } }
                                    catch (e: CancellationException) { throw e }
                                    catch (_: Exception) { }
                                }
                            }
                            if (thumb != null) Image(thumb!!.asImageBitmap(), null, Modifier.size(38.dp).clip(RoundedCornerShape(6.dp)), contentScale = ContentScale.Crop)
                            else Icon(if (note != null) Icons.Default.Mic else Icons.Default.AttachFile, null)
                            Text(if (note != null) "Voice note · " + clock(recordedDuration) else name,
                                Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodySmall)
                            IconButton(onClick = { discard() }, enabled = enabled) { Icon(Icons.Default.Close, "Remove attachment") }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = draft, onValueChange = { if (it.length <= 4000) onDraftChange(it) },
                        modifier = Modifier.weight(1f), enabled = enabled, placeholder = { Text("Message") },
                        shape = RoundedCornerShape(24.dp), maxLines = 5,
                        leadingIcon = {
                            Box {
                                IconButton(enabled = enabled, onClick = { menu = true }) { Icon(Icons.Default.Add, "Attach a file") }
                                DropdownMenu(menu, { menu = false }) {
                                    DropdownMenuItem(text = { Text("Photo gallery") }, leadingIcon = { Icon(Icons.Default.Image, null) }, onClick = {
                                        menu = false
                                        gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    })
                                    DropdownMenuItem(text = { Text("Document") }, leadingIcon = { Icon(Icons.Default.Description, null) },
                                        onClick = { menu = false; file.launch(arrayOf("*/*")) })
                                }
                            }
                        })
                    FilledIconButton(modifier = Modifier.size(48.dp), enabled = enabled,
                        onClick = {
                            when {
                                ready -> {
                                    val chosen = uri; val recording = note
                                    send(name) { withContext(Dispatchers.IO) {
                                        readAttachment(chosen?.let { resolver.openInputStream(it) } ?: recording?.inputStream())
                                    } }
                                }
                                draft.isNotBlank() -> sendText()
                                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED -> start()
                                else -> permission.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }) { Icon(if (hasContent) Icons.Default.Send else Icons.Default.Mic, if (hasContent) "Send message" else "Record voice note") }
                }
            }
        }
    }
}

@Composable
internal fun AgentChatAttachment(client: AgentPortalClient, path: String, id: Long, name: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var message by remember(path, id) { mutableStateOf("") }
    var expanded by remember(path, id) { mutableStateOf(false) }
    var saving by remember(path, id) { mutableStateOf(false) }
    val ext = name.substringAfterLast('.').lowercase()
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { target ->
        if (target != null) scope.launch {
            saving = true
            try {
                val bytes = client.file(path, id)
                withContext(Dispatchers.IO) {
                    val output = context.contentResolver.openOutputStream(target) ?: throw IOException()
                    output.use { it.write(bytes) }
                }
                message = "Saved."
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { message = "Could not save attachment." }
            finally { saving = false }
        }
    }
    val download: () -> Unit = { save.launch(name) }
    if (ext in imageExtensions) {
        val bitmap by produceState<android.graphics.Bitmap?>(null, path, id) {
            try {
                val bytes = client.file(path, id)
                value = withContext(Dispatchers.Default) { decodePreview(bytes) }
                if (value == null) message = "Preview unavailable."
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { message = "Preview unavailable." }
        }
        if (bitmap == null && message.isEmpty()) LinearProgressIndicator(Modifier.width(120.dp))
        bitmap?.let {
            Image(it.asImageBitmap(), "Open image", Modifier.widthIn(max = 280.dp).fillMaxWidth().heightIn(max = 250.dp)
                .clip(RoundedCornerShape(8.dp)).clickable { expanded = true }, contentScale = ContentScale.Fit)
            if (expanded) Dialog(onDismissRequest = { expanded = false }) {
                Surface(shape = RoundedCornerShape(12.dp)) {
                    Column {
                        Image(it.asImageBitmap(), name, Modifier.fillMaxWidth().heightIn(max = 500.dp), contentScale = ContentScale.Fit)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = download, enabled = !saving) { Text("Save image") }
                            TextButton(onClick = { expanded = false }) { Text("Close") }
                        }
                    }
                }
            }
        }
        if (bitmap == null && message.isNotEmpty()) TextButton(onClick = download, enabled = !saving) { Text("Save image") }
    } else if (ext in audioExtensions) {
        AgentVoicePlayer(client, path, id, ext, onError = { message = it }, download = download, saving = saving)
    } else {
        Row(Modifier.widthIn(max = 280.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Default.Description, null, Modifier.size(27.dp))
            Text(name, Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
            IconButton(onClick = download, enabled = !saving) { Icon(Icons.Default.Download, "Save document") }
        }
    }
    if (saving) LinearProgressIndicator(Modifier.fillMaxWidth())
    if (message.isNotEmpty()) Text(message, style = MaterialTheme.typography.labelSmall)
}

@Composable
private fun AgentVoicePlayer(client: AgentPortalClient, path: String, id: Long, ext: String,
                             onError: (String) -> Unit, download: () -> Unit, saving: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var player by remember(path, id) { mutableStateOf<MediaPlayer?>(null) }
    var audio by remember(path, id) { mutableStateOf<File?>(null) }
    var loading by remember(path, id) { mutableStateOf(false) }
    var playing by remember(path, id) { mutableStateOf(false) }
    var duration by remember(path, id) { mutableIntStateOf(0) }
    var position by remember(path, id) { mutableIntStateOf(0) }
    fun release() {
        runCatching { player?.release() }
        player = null
        audio?.delete()
        audio = null
        playing = false
        loading = false
        position = 0
    }
    DisposableEffect(path, id, lifecycle) {
        val listener = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                runCatching { if (playing) player?.pause() }
                playing = false
            }
        }
        lifecycle.addObserver(listener)
        onDispose { lifecycle.removeObserver(listener); release() }
    }
    LaunchedEffect(playing, player) {
        while (playing) {
            position = runCatching { player?.currentPosition ?: 0 }.getOrDefault(0)
            delay(200)
        }
    }
    Row(Modifier.widthIn(max = 280.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        IconButton(enabled = !loading, onClick = {
            val existing = player
            if (existing != null) {
                try {
                    if (playing) existing.pause() else existing.start()
                    playing = !playing
                } catch (_: Exception) { release(); onError("Unable to play recording.") }
            } else scope.launch {
                loading = true
                try {
                    val bytes = client.file(path, id)
                    audio = File.createTempFile("chat-", "." + ext, context.cacheDir)
                    withContext(Dispatchers.IO) { audio!!.writeBytes(bytes) }
                    val instance = MediaPlayer()
                    player = instance
                    instance.setDataSource(audio!!.absolutePath)
                    instance.setOnPreparedListener {
                        duration = it.duration.coerceAtLeast(0)
                        loading = false
                        if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) { it.start(); playing = true }
                    }
                    instance.setOnCompletionListener { playing = false; position = 0; it.seekTo(0) }
                    instance.setOnErrorListener { _, _, _ -> release(); onError("Unable to play recording."); true }
                    instance.prepareAsync()
                } catch (e: CancellationException) { release(); throw e }
                catch (_: Exception) { release(); onError("Unable to play recording.") }
            }
        }) {
            if (loading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            else Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, if (playing) "Pause voice note" else "Play voice note")
        }
        Column(Modifier.weight(1f)) {
            Text("Voice note", style = MaterialTheme.typography.labelMedium)
            LinearProgressIndicator(progress = { if (duration > 0) position.toFloat().div(duration).coerceIn(0f, 1f) else 0f }, modifier = Modifier.fillMaxWidth())
            Text(clock(position) + if (duration > 0) " / " + clock(duration) else "", style = MaterialTheme.typography.labelSmall)
        }
        IconButton(onClick = download, enabled = !saving) { Icon(Icons.Default.Download, "Save voice note") }
    }
}
