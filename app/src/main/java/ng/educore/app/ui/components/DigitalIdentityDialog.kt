package ng.educore.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import ng.educore.app.core.designsystem.theme.ChampagneGold
import ng.educore.app.core.designsystem.theme.Emerald
import ng.educore.app.core.designsystem.theme.MidnightNavy
import ng.educore.app.core.designsystem.theme.PureWhite
import ng.educore.app.core.model.StudentRecord
import ng.educore.app.core.utils.QrHelper
import ng.educore.app.ui.AppUiState
import ng.educore.app.ui.portalRole

@Composable
fun DigitalIdentityCardDialog(
    state: AppUiState,
    onDismiss: () -> Unit,
    studentOverride: StudentRecord? = null,
) {
    val user = state.user ?: return
    val portalRole = user.portalRole()
    val effectiveName = studentOverride?.let {
        listOf(it.first_name, it.last_name).filter { p -> p.isNotBlank() }.joinToString(" ").ifBlank { user.name }
    } ?: user.name
    val effectiveRole = if (studentOverride != null) {
        studentOverride.class_name.takeIf { it.isNotBlank() } ?: "Student"
    } else {
        user.title?.takeIf { it.isNotBlank() }
            ?: user.role.replace('_', ' ').replaceFirstChar { it.uppercase() }
    }
    val idLabel = when {
        studentOverride != null || portalRole == "student" -> "Admission No."
        portalRole == "agent" -> "Referral Code"
        portalRole == "parent" -> "Guardian ID"
        else -> "Staff ID"
    }
    val realIdValue = when {
        studentOverride != null -> studentOverride.admission_no.takeIf { it.isNotBlank() } ?: "Not assigned"
        portalRole == "student" -> user.admission_number?.takeIf { it.isNotBlank() }
            ?: user.staff_id?.takeIf { it.isNotBlank() }
            ?: "Not assigned"
        portalRole == "agent" -> state.agentSummary?.referralCode?.takeIf { it.isNotBlank() }
            ?: user.referral_code?.takeIf { it.isNotBlank() }
            ?: "Not assigned"
        else -> user.staff_id?.takeIf { it.isNotBlank() }
            ?: user.admission_number?.takeIf { it.isNotBlank() }
            ?: "Not assigned"
    }
    val initials = effectiveName
        .trim()
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifBlank { "EC" }
    val verifyToken = when {
        studentOverride != null -> studentOverride.admission_no.takeIf { it.isNotBlank() } ?: "STU-${studentOverride.id}"
        else -> user.qr_code?.takeIf { it.isNotBlank() }
            ?: realIdValue.takeIf { it != "Not assigned" }
            ?: "EDU-${user.id}"
    }
    val qrBitmap = remember(verifyToken) {
        QrHelper.generateQrBitmap(verifyToken, 440)
    }
    val periodText = listOfNotNull(
        state.tenant?.current_term?.takeIf { it.isNotBlank() },
        state.tenant?.current_session?.takeIf { it.isNotBlank() },
    ).joinToString(" · ")
    val rawStatus = studentOverride?.status ?: user.status
    val statusLabel = rawStatus.replace('_', ' ').replaceFirstChar { it.uppercase() }.ifBlank { "Active" }
    val photoUrl = if (studentOverride == null) user.photo_url?.takeIf { it.isNotBlank() } else null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (studentOverride != null) "Student Digital ID" else "Digital Identity Card",
                style = MaterialTheme.typography.titleMedium,
            )
        },
        text = {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MidnightNavy,
                contentColor = PureWhite,
                border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("digital_identity_card"),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                state.tenant?.name?.ifBlank { "EduCoreNG Platform" } ?: "EduCoreNG Platform",
                                style = MaterialTheme.typography.labelLarge,
                                color = ChampagneGold,
                            )
                            if (periodText.isNotBlank()) {
                                Text(
                                    periodText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PureWhite.copy(alpha = 0.7f),
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Emerald.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, Emerald.copy(alpha = 0.6f)),
                        ) {
                            Text(
                                statusLabel.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Emerald,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }

                    HorizontalDivider(color = PureWhite.copy(alpha = 0.14f))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(ChampagneGold.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                initials,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ChampagneGold,
                            )
                            if (photoUrl != null) {
                                AsyncImage(
                                    model = photoUrl,
                                    contentDescription = "$effectiveName profile photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(effectiveName, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            Text(
                                effectiveRole,
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite.copy(alpha = 0.8f),
                            )
                            if (studentOverride == null && !user.department.isNullOrBlank()) {
                                Text(
                                    user.department,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChampagneGold.copy(alpha = 0.9f),
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = PureWhite.copy(alpha = 0.08f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(idLabel, style = MaterialTheme.typography.labelSmall, color = PureWhite.copy(alpha = 0.7f))
                                Text(
                                    realIdValue,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = FontFamily.Monospace,
                                    color = ChampagneGold,
                                )
                            }
                            if (studentOverride == null && !user.employment_type.isNullOrBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text("Type", style = MaterialTheme.typography.labelSmall, color = PureWhite.copy(alpha = 0.7f))
                                    Text(
                                        user.employment_type.replace('_', ' ').replaceFirstChar { it.uppercase() },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PureWhite,
                                    )
                                }
                            }
                            if (studentOverride == null && !user.phone.isNullOrBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text("Phone", style = MaterialTheme.typography.labelSmall, color = PureWhite.copy(alpha = 0.7f))
                                    Text(user.phone, style = MaterialTheme.typography.labelSmall, color = PureWhite)
                                }
                            }
                            if (studentOverride == null && user.email.isNotBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text("Email", style = MaterialTheme.typography.labelSmall, color = PureWhite.copy(alpha = 0.7f))
                                    Text(user.email, style = MaterialTheme.typography.labelSmall, color = PureWhite.copy(alpha = 0.9f))
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = PureWhite,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (qrBitmap != null) {
                                Image(
                                    bitmap = qrBitmap.asImageBitmap(),
                                    contentDescription = "Scannable identity QR code",
                                    modifier = Modifier
                                        .size(136.dp)
                                        .testTag("digital_id_qr_image"),
                                )
                            }
                            Text(
                                verifyToken,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MidnightNavy,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("digital_id_close_button"),
            ) {
                Text("Close")
            }
        },
    )
}
