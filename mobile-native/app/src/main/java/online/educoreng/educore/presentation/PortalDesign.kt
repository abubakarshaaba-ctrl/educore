package online.educoreng.educore.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import online.educoreng.educore.R
import online.educoreng.educore.core.designsystem.theme.EduCoreColors

@Composable
internal fun EduCoreBrand(onDark: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Surface(shape = RoundedCornerShape(10.dp), color = EduCoreColors.Navy900,
            modifier = Modifier.size(38.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = .18f))) {
            Image(painterResource(R.drawable.ic_educore_mark), null, Modifier.padding(5.dp))
        }
        Text("EduCoreNG", style = MaterialTheme.typography.titleLarge,
            color = if (onDark) Color.White else MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold)
    }
}

@Composable
internal fun AppearanceMenu(value: String, onChange: (String) -> Unit, onDark: Boolean = false) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Default.Brightness6, "Appearance", tint = if (onDark) Color.White else MaterialTheme.colorScheme.onSurface)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            listOf("System", "Light", "Dark").forEach { mode ->
                DropdownMenuItem(text = { Text(if (value == mode) "$mode ✓" else mode) },
                    onClick = { expanded = false; onChange(mode) })
            }
        }
    }
}

@Composable
internal fun PortalPrimaryButton(label: String, action: () -> Unit, enabled: Boolean = true) {
    Button(onClick = action, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = EduCoreColors.Gold400,
            contentColor = EduCoreColors.Navy900)) {
        Text(label, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
internal fun PortalCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier = modifier, shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

@Composable
internal fun PortalSectionTitle(title: String, detail: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        detail?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable
internal fun PortalNotice(message: String, error: Boolean = false) {
    if (message.isBlank()) return
    Surface(color = if (error) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer,
        contentColor = if (error) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer,
        shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
        Text(message, Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
    }
}
