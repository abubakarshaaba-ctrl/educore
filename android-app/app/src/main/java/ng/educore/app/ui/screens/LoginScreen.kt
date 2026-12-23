package ng.educore.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import ng.educore.app.core.designsystem.theme.ChampagneGold
import ng.educore.app.core.designsystem.theme.MidnightNavy

data class DemoRoleAccount(val label: String, val email: String, val password: String)

private val DemoRoles = listOf(
    DemoRoleAccount("Staff / Teacher", "teacher@greenfieldacademy.ng", "Teacher@2025!"),
    DemoRoleAccount("School Admin", "admin@greenfieldacademy.ng", "Admin@2025!"),
    DemoRoleAccount("Parent", "parent@greenfieldacademy.ng", "Parent@2025!"),
    DemoRoleAccount("Referral Agent", "agent@educore.ng", "Agent@2025!"),
    DemoRoleAccount("Super Admin", "super@educore.ng", "Super@2025!"),
)

@Composable
fun LoginScreen(
    onSignedIn: (role: String, name: String) -> Unit,
) {
    var email by remember { mutableStateOf(DemoRoles.first().email) }
    var password by remember { mutableStateOf(DemoRoles.first().password) }
    var showPassword by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row {
                Text("Edu", style = MaterialTheme.typography.headlineSmall, color = MidnightNavy)
                Text("CoreNG", style = MaterialTheme.typography.headlineSmall, color = ChampagneGold)
            }
            Text(
                "Sign in to your portal",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                "Access attendance, scorebooks, tuition, referrals, or platform analytics.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email address") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showPassword = !showPassword }) {
                        Icon(
                            imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = "Toggle password",
                        )
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    val matched = DemoRoles.find { it.email.equals(email.trim(), ignoreCase = true) }
                    val role = when {
                        email.contains("parent", true) -> "parent"
                        email.contains("agent", true) -> "agent"
                        email.contains("super", true) -> "super_admin"
                        else -> "staff"
                    }
                    onSignedIn(role, matched?.label ?: "EduCoreNG User")
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Text("Sign in", style = MaterialTheme.typography.labelLarge)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Demo accounts",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            DemoRoles.forEach { role ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            email = role.email
                            password = role.password
                        },
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Text(role.label, style = MaterialTheme.typography.titleSmall)
                        Text(
                            role.email,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
