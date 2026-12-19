package online.educoreng.educore.presentation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessaging

@Composable
internal fun AgentFields(title: String, keys: List<String>, action: String, enabled: Boolean, submit: (Map<String, String>) -> Unit) {
    val values = remember { mutableStateMapOf<String, String>() }
    Text(title, style = MaterialTheme.typography.titleMedium)
    keys.forEach { key ->
        var visible by remember(key) { mutableStateOf(false) }
        val secret = "password" in key
        OutlinedTextField(values[key].orEmpty(), { values[key] = it }, enabled = enabled,
            singleLine = true, label = { Text(key.replace('_', ' ').replaceFirstChar { it.uppercase() }) },
            modifier = Modifier.fillMaxWidth(),
            visualTransformation = if (secret && !visible) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(keyboardType = when {
                secret -> KeyboardType.Password
                key == "email" -> KeyboardType.Email
                key == "phone" -> KeyboardType.Phone
                else -> KeyboardType.Text
            }),
            trailingIcon = if (secret) {
                { IconButton(onClick = { visible = !visible }) {
                    Icon(if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        if (visible) "Hide password" else "Show password")
                } }
            } else null)
    }
    PortalPrimaryButton(action, { submit(values.toMap()) }, enabled && keys.all { !values[it].isNullOrBlank() })
}

@Composable
internal fun AgentNotifications(enabled: Boolean, subscribed: Boolean, onError: (String) -> Unit,
                                register: (String) -> Unit, disable: () -> Unit) {
    val context = LocalContext.current
    val currentRegister by rememberUpdatedState(register)
    val currentError by rememberUpdatedState(onError)
    var requesting by remember { mutableStateOf(false) }
    var disposed by remember { mutableStateOf(false) }
    DisposableEffect(Unit) { onDispose { disposed = true } }
    fun subscribe() {
        if (requesting) return
        requesting = true
        runCatching {
            FirebaseMessaging.getInstance().token.addOnSuccessListener {
                if (!disposed) { requesting = false; currentRegister(it) }
            }.addOnFailureListener {
                if (!disposed) { requesting = false; currentError("Could not obtain a notification token. Check your connection and retry.") }
            }
        }.onFailure {
            requesting = false
            currentError("Notification services are unavailable on this device.")
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) subscribe() else currentError("Allow notifications in Android settings to receive agent alerts.")
    }
    Text(if (subscribed) "Enabled on this device" else "Get alerts for chats, announcements and earnings updates.",
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    if (subscribed) OutlinedButton(onClick = disable, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
        Text("Disable agent notifications")
    } else Button(enabled = enabled && !requesting, modifier = Modifier.fillMaxWidth(), onClick = {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else subscribe()
    }) { Text(if (requesting) "Connecting…" else "Enable agent notifications") }
}

