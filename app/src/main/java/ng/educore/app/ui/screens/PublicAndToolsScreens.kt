package ng.educore.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ng.educore.app.core.designsystem.components.EduCoreCard
import ng.educore.app.core.designsystem.components.HairlineListRow
import ng.educore.app.core.designsystem.theme.*
import ng.educore.app.ui.AppUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublicApplyScreen(
    state: AppUiState,
    onLoadClasses: () -> Unit,
    onSubmit: (childName: String, targetClass: String, guardianName: String, phone: String, email: String) -> Unit,
    onClearFeedback: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }
    LaunchedEffect(Unit) { onLoadClasses() }

    val classOptions = remember(state.classArms, state.classLevels) {
        state.classArms.ifEmpty {
            state.classLevels.map { it.name }.ifEmpty {
                listOf("JSS 1", "JSS 2", "JSS 3", "SSS 1", "SSS 2", "SSS 3")
            }
        }
    }
    var childName by remember { mutableStateOf("") }
    var targetClass by remember(classOptions) { mutableStateOf(classOptions.firstOrNull().orEmpty()) }
    var classExpanded by remember { mutableStateOf(false) }
    var guardianName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("apply_back_button")) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
            }
            Text("Online Admissions", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        state.publicApplyResult?.let { result ->
            EduCoreCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Application Submitted", style = MaterialTheme.typography.titleMedium, color = Emerald)
                    Text(
                        "Reference: ${result.ref} · ${result.applicant_name} (${result.target_class})",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    TextButton(onClick = onClearFeedback) { Text("Submit another application") }
                }
            }
        }

        state.publicFormError?.takeIf { it.isNotBlank() }?.let { err ->
            EduCoreCard {
                Text(
                    err,
                    style = MaterialTheme.typography.bodySmall,
                    color = SoftRed,
                    modifier = Modifier.padding(14.dp),
                )
            }
        }

        EduCoreCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = childName,
                    onValueChange = { childName = it },
                    label = { Text("Applicant full name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("apply_child_name_input"),
                )
                ExposedDropdownMenuBox(
                    expanded = classExpanded,
                    onExpandedChange = { classExpanded = !classExpanded },
                ) {
                    OutlinedTextField(
                        value = targetClass,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Target class") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = classExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = classExpanded,
                        onDismissRequest = { classExpanded = false },
                    ) {
                        classOptions.forEach { cls ->
                            DropdownMenuItem(
                                text = { Text(cls) },
                                onClick = {
                                    targetClass = cls
                                    classExpanded = false
                                },
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = guardianName,
                    onValueChange = { guardianName = it },
                    label = { Text("Parent / Guardian name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("apply_guardian_name_input"),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("apply_phone_input"),
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email address (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("apply_email_input"),
                )
                Button(
                    onClick = { onSubmit(childName.trim(), targetClass, guardianName.trim(), phone.trim(), email.trim()) },
                    enabled = childName.isNotBlank() && guardianName.isNotBlank() && phone.isNotBlank() && !state.publicSubmitting,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("apply_submit_button"),
                ) {
                    if (state.publicSubmitting) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = PureWhite)
                    } else {
                        Text("Submit Application")
                    }
                }
            }
        }
    }
}

@Composable
fun ContactInquiryScreen(
    state: AppUiState,
    onSubmit: (name: String, email: String, message: String) -> Unit,
    onClearFeedback: () -> Unit,
    onBack: () -> Unit,
    onOpenChat: (() -> Unit)? = null,
) {
    BackHandler { onBack() }

    var name by remember { mutableStateOf(state.user?.name.orEmpty()) }
    var email by remember { mutableStateOf(state.user?.email.orEmpty()) }
    var message by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("contact_back_button")) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
            }
            Text("Contact & Support", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        if (state.publicContactSent) {
            EduCoreCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Inquiry Sent", style = MaterialTheme.typography.titleMedium, color = Emerald)
                    Text("Our support team has received your message and will respond shortly.", style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = onClearFeedback) { Text("Send another inquiry") }
                }
            }
        }

        state.publicFormError?.takeIf { it.isNotBlank() }?.let { err ->
            EduCoreCard {
                Text(err, style = MaterialTheme.typography.bodySmall, color = SoftRed, modifier = Modifier.padding(14.dp))
            }
        }

        EduCoreCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Your name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("contact_name_input"),
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email address") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("contact_email_input"),
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("How can we help?") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("contact_message_input"),
                )
                Button(
                    onClick = { onSubmit(name.trim(), email.trim(), message.trim()) },
                    enabled = name.isNotBlank() && email.isNotBlank() && message.isNotBlank() && !state.publicSubmitting,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("contact_submit_button"),
                ) {
                    if (state.publicSubmitting) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = PureWhite)
                    } else {
                        Text("Send Inquiry")
                    }
                }
                if (onOpenChat != null) {
                    OutlinedButton(
                        onClick = onOpenChat,
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text("Open Live Support Chat")
                    }
                }
            }
        }
    }
}

@Composable
fun LegalInfoScreen(
    isTerms: Boolean,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }
    val title = if (isTerms) "Terms of Service" else "Privacy Policy"
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("legal_back_button")) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
            }
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
        EduCoreCard {
            if (isTerms) {
                HairlineListRow("Acceptable use", "EduCoreNG accounts are restricted to authorized schools, administrators, staff, parents, students, and verified partner agents.")
                HairlineListRow("Billing & plans", "Tenant subscriptions and invoices follow the active EduCoreNG pricing schedule agreed during school onboarding.")
                HairlineListRow("Availability", "Scheduled updates are performed outside peak school hours to keep attendance, results, and messaging accessible.", showDivider = false)
            } else {
                HairlineListRow("Data stewardship", "School, staff, parent, and student records are strictly scoped per tenant and protected in transit with HTTPS.")
                HairlineListRow("Device security", "Optional biometric sign-in encrypts credentials locally with Android Keystore and never exposes saved account info on the sign-in screen.")
                HairlineListRow("Camera & notifications", "Camera access is used only for attendance QR scanning and photo verification. Notifications can be adjusted anytime in Settings.", showDivider = false)
            }
        }
    }
}
