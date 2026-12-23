package ng.educore.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ng.educore.app.core.designsystem.components.EduCoreCard
import ng.educore.app.core.designsystem.components.SectionHeader
import ng.educore.app.core.designsystem.theme.Emerald
import ng.educore.app.core.designsystem.theme.MidnightNavy
import ng.educore.app.core.designsystem.theme.PureWhite
import ng.educore.app.core.designsystem.theme.SoftRed
import ng.educore.app.ui.AppUiState
import ng.educore.app.ui.portalRole

@Composable
private fun SubScreenHeader(title: String, subtitle: String? = null, onBack: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack, modifier = Modifier.size(38.dp)) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = "Back")
            }
        }
        Column {
            Text(title, style = MaterialTheme.typography.titleLarge)
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ResultStrip(text: String, isError: Boolean = false) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isError) SoftRed.copy(alpha = 0.12f) else Emerald.copy(alpha = 0.12f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = if (isError) SoftRed else Emerald,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublicApplyScreen(
    state: AppUiState,
    onLoadClasses: () -> Unit,
    onSubmit: (applicantName: String, targetClass: String, guardianName: String, phone: String, email: String) -> Unit,
    onClearFeedback: () -> Unit,
    onBack: () -> Unit,
) {
    LaunchedEffect(Unit) {
        onClearFeedback()
        onLoadClasses()
    }

    val classOptions = remember(state.classLevels) {
        if (state.classLevels.isNotEmpty()) state.classLevels.map { it.name }
        else listOf("JSS 1", "JSS 2", "JSS 3", "SSS 1", "SSS 2", "SSS 3")
    }
    var applicantName by remember { mutableStateOf("") }
    var targetClass by remember { mutableStateOf(classOptions.first()) }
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
        SubScreenHeader(
            title = "Online Admissions",
            subtitle = state.tenant?.name ?: "Greenfield Academy",
            onBack = onBack,
        )

        state.publicApplyResult?.let { submitted ->
            EduCoreCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Application received", style = MaterialTheme.typography.titleMedium, color = Emerald)
                    Text("Reference: ${submitted.ref}", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "${submitted.applicant_name} has been queued for ${submitted.target_class}. Status: ${submitted.status.replaceFirstChar { it.uppercase() }}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = {
                            applicantName = ""
                            guardianName = ""
                            phone = ""
                            email = ""
                            onClearFeedback()
                        },
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text("Submit another application")
                    }
                }
            }
        } ?: EduCoreCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                state.publicFormError?.let { ResultStrip(it, isError = true) }
                OutlinedTextField(
                    value = applicantName,
                    onValueChange = { applicantName = it },
                    label = { Text("Applicant full name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                ExposedDropdownMenuBox(
                    expanded = classExpanded,
                    onExpandedChange = { classExpanded = !classExpanded },
                ) {
                    OutlinedTextField(
                        value = targetClass,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Target class *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = classExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                    )
                    ExposedDropdownMenu(
                        expanded = classExpanded,
                        onDismissRequest = { classExpanded = false },
                    ) {
                        classOptions.forEach { lvl ->
                            DropdownMenuItem(
                                text = { Text(lvl) },
                                onClick = {
                                    targetClass = lvl
                                    classExpanded = false
                                },
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = guardianName,
                    onValueChange = { guardianName = it },
                    label = { Text("Parent / Guardian name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Guardian phone *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Guardian email (optional)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = { onSubmit(applicantName, targetClass, guardianName, phone, email) },
                    enabled = !state.publicSubmitting,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text(if (state.publicSubmitting) "Submitting..." else "Submit application", style = MaterialTheme.typography.labelLarge)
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
    LaunchedEffect(Unit) { onClearFeedback() }

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val portalRole = state.user?.portalRole().orEmpty()
    var name by remember(state.user?.name) { mutableStateOf(state.user?.name.orEmpty()) }
    var email by remember(state.user?.email) { mutableStateOf(state.user?.email.orEmpty()) }
    var message by remember { mutableStateOf("") }
    var copiedNotice by remember { mutableStateOf(false) }
    val supportEmail = "support@educoreng.online"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SubScreenHeader(
            title = "Contact & Support",
            subtitle = "Reach EduCoreNG onboarding or school office",
            onBack = onBack,
        )

        if (state.publicContactSent) {
            EduCoreCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Inquiry logged", style = MaterialTheme.typography.titleMedium, color = Emerald)
                    Text(
                        "Thank you. Your message has been sent to EduCoreNG support.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = {
                            message = ""
                            onClearFeedback()
                        },
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text("Send another message")
                    }
                }
            }
        } else {
            EduCoreCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    state.publicFormError?.let { ResultStrip(it, isError = true) }
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Your name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email address") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text("How can we help?") },
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = { onSubmit(name, email, message) },
                        enabled = !state.publicSubmitting,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Text(if (state.publicSubmitting) "Sending..." else "Send inquiry", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        SectionHeader("Direct support channels")
        EduCoreCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Need immediate help? Email EduCoreNG support directly with your message pre-filled.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            val schoolSuffix = state.tenant?.name?.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                            val subject = Uri.encode("EduCoreNG Support Request$schoolSuffix")
                            val bodyText = buildString {
                                if (message.isNotBlank()) append(message.trim())
                                append("\n\n---\nName: ${name.ifBlank { state.user?.name.orEmpty() }}")
                                if (email.isNotBlank()) append("\nReply-to: $email")
                                state.user?.portalRole()?.takeIf { it.isNotBlank() }?.let { append("\nRole: $it") }
                            }
                            val intent = Intent(Intent.ACTION_SENDTO).apply {
                                data = Uri.parse("mailto:$supportEmail?subject=$subject&body=${Uri.encode(bodyText)}")
                            }
                            runCatching { context.startActivity(intent) }
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Send via Email", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(supportEmail))
                            copiedNotice = true
                        },
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(if (copiedNotice) "Copied" else "Copy email", style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (onOpenChat != null && portalRole in listOf("agent", "super_admin")) {
                    OutlinedButton(
                        onClick = onOpenChat,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Open Partner Support Chat", style = MaterialTheme.typography.labelMedium)
                    }
                }
                Text(
                    supportEmail,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
fun LegalInfoScreen(isTerms: Boolean, onBack: () -> Unit) {
    val sections = if (isTerms) {
        listOf(
            "Pricing & Capacity" to "EduCoreNG provides full feature access free of charge for schools with up to 50 active students. Above 50 active students, standard billing is ₦300 per active student per term.",
            "Acceptable Use" to "Authorized school users agree to protect login credentials, verify student records before publication, and use communication tools solely for legitimate school operations.",
        )
    } else {
        listOf(
            "Institutional Data Stewardship" to "Each school tenant on EduCoreNG owns its student, staff, attendance, assessment, and fee records. Role-based access controls limit visibility to authorized administrators, teachers, bursars, parents, and students.",
            "Runtime Environment Note" to "This migrated Node.js runtime stores demonstration data in memory for preview purposes. Records reset when the server restarts. Connect a persistent database to retain live institutional records.",
            "Contact" to "For privacy requests or institutional onboarding questions, submit a message using the Contact & Support form inside EduCoreNG.",
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SubScreenHeader(
            title = if (isTerms) "Terms of Service" else "Privacy Policy",
            subtitle = "Last updated: December 2026",
            onBack = onBack,
        )
        SectionHeader("EduCoreNG Policy")
        EduCoreCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                sections.forEachIndexed { idx, (heading, body) ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(heading, style = MaterialTheme.typography.titleSmall)
                        Text(
                            body,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (idx != sections.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                    }
                }
            }
        }
    }
}
