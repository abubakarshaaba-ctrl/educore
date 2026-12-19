package online.educoreng.educore.presentation

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.media.MediaRecorder
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val LIMIT = 10 * 1024 * 1024

@Composable
internal fun AgentChatMedia(enabled: Boolean, onError: (String) -> Unit,
    send: (String, suspend () -> ByteArray) -> Unit) {
    val context = LocalContext.current
    val resolver = context.contentResolver
    var uri by remember { mutableStateOf<Uri?>(null) }
    var note by remember { mutableStateOf<File?>(null) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var menu by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    fun discard() {
        recorder?.release()
        recorder = null
        note?.delete()
        note = null
        uri = null
        name = ""
    }
    DisposableEffect(Unit) { onDispose { discard() } }
    fun picked(value: Uri?) {
        if (value == null) return
        discard()
        uri = value
        name = resolver.query(value, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        } ?: "attachment"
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
            device.setOutputFile(note!!.absolutePath)
            device.prepare()
            device.start()
            name = "voice-note.m4a"
        } catch (e: Exception) { discard(); onError("Could not start recording. Check microphone access.") }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) start() else onError("Allow microphone access in Android app settings to record a voice note.")
    }
    Row {
        Box {
            IconButton(enabled = enabled && recorder == null, onClick = { menu = true }) { Icon(Icons.Default.Add, "Attach a file") }
            DropdownMenu(menu, { menu = false }) {
                DropdownMenuItem(text = { Text("Gallery") }, onClick = {
                    menu = false
                    gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                })
                DropdownMenuItem(text = { Text("Document") }, onClick = { menu = false; file.launch(arrayOf("*/*")) })
            }
        }
        if (recorder == null) IconButton(enabled = enabled, onClick = {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) start()
            else permission.launch(Manifest.permission.RECORD_AUDIO)
        }) { Icon(Icons.Default.Mic, "Record voice note") }
        else TextButton(onClick = {
            try { recorder?.stop(); recorder?.release(); recorder = null }
            catch (e: RuntimeException) { discard(); onError("Recording was too short. Try again.") }
        }) { Text("Stop recording") }
    }
    if (name.isNotEmpty() && recorder == null) {
        Text(name)
        Row {
            TextButton(enabled = enabled, onClick = { discard() }) { Text("Remove") }
            TextButton(enabled = enabled, onClick = {
                val chosen = uri
                val recording = note
                send(name) {
                    withContext(Dispatchers.IO) {
                        val stream = chosen?.let { resolver.openInputStream(it) } ?: recording?.inputStream()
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
                    }
                }
            }) { Text("Send attachment") }
        }
    }
}

@Composable
internal fun AgentChatAttachment(client: AgentPortalClient, path: String, id: Long, name: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var message by remember(path, id) { mutableStateOf("") }
    var expanded by remember(path, id) { mutableStateOf(false) }
    val ext = name.substringAfterLast('.').lowercase()
    if (ext in setOf("jpg", "jpeg", "png", "webp")) {
        val bitmap by produceState<android.graphics.Bitmap?>(null, path, id) {
            try {
                val bytes = client.file(path, id)
                value = withContext(Dispatchers.Default) {
                    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
                    var sample = 1
                    while (maxOf(options.outWidth, options.outHeight) / sample > 1024) sample *= 2
                    options.inJustDecodeBounds = false
                    options.inSampleSize = sample
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
                }
            } catch (e: IOException) { message = "Preview unavailable." }
        }
        bitmap?.let {
            Image(it.asImageBitmap(), name, Modifier.fillMaxWidth().heightIn(max = 220.dp).clickable { expanded = true })
            if (expanded) Dialog(onDismissRequest = { expanded = false }) {
                Image(it.asImageBitmap(), name, Modifier.fillMaxWidth().clickable { expanded = false })
            }
        }
    }
    if (ext in setOf("m4a", "webm", "ogg")) {
        var player by remember(path, id) { mutableStateOf<android.media.MediaPlayer?>(null) }
        var loading by remember(path, id) { mutableStateOf(false) }
        DisposableEffect(path, id) { onDispose { player?.release() } }
        TextButton(enabled = !loading, onClick = {
            if (player != null) {
                player?.release()
                player = null
            } else scope.launch {
                loading = true
                try {
                    val bytes = client.file(path, id)
                    val audio = File.createTempFile("chat-", "." + ext, context.cacheDir)
                    try {
                        withContext(Dispatchers.IO) { audio.writeBytes(bytes) }
                        val instance = android.media.MediaPlayer()
                        player = instance
                        instance.setDataSource(audio.absolutePath)
                        instance.setOnPreparedListener { it.start() }
                        instance.setOnCompletionListener { it.release(); player = null }
                        instance.setOnErrorListener { media, _, _ -> media.release(); player = null; message = "Unable to play recording."; true }
                        instance.prepareAsync()
                    } finally { audio.delete() }
                } catch (e: java.util.concurrent.CancellationException) { throw e }
                catch (e: Exception) { player?.release(); player = null; message = "Unable to play recording." }
                finally { loading = false }
            }
        }) { Text(if (player == null) "Play voice note" else "Stop playback") }
    }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { target ->
        if (target != null) scope.launch {
            try {
                val bytes = client.file(path, id)
                withContext(Dispatchers.IO) {
                    val output = context.contentResolver.openOutputStream(target) ?: throw IOException()
                    output.use { it.write(bytes) }
                }
                message = "Saved."
            } catch (e: IOException) { message = "Could not save attachment." }
        }
    }
    TextButton(onClick = { save.launch(name) }) { Text("Save $name") }
    if (message.isNotEmpty()) Text(message)
}
