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
internal fun AgentNotifications(enabled: Boolean, onError: (String) -> Unit, register: (String) -> Unit) {
    val context = LocalContext.current
    fun subscribe() {
        FirebaseMessaging.getInstance().token.addOnSuccessListener { register(it) }
            .addOnFailureListener { onError("Could not register for notifications. Try again.") }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) subscribe() else onError("Allow notifications in Android settings to receive chat alerts.")
    }
    TextButton(enabled = enabled, onClick = {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else subscribe()
    }) { Text("Enable chat notifications") }
}

