package ng.educore.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ng.educore.app.core.designsystem.components.EduCoreCard
import ng.educore.app.core.designsystem.components.HairlineListRow
import ng.educore.app.core.designsystem.components.HeroSummaryCard
import ng.educore.app.core.designsystem.components.SectionHeader
import ng.educore.app.core.designsystem.theme.ChampagneGold
import ng.educore.app.core.designsystem.theme.Emerald
import ng.educore.app.core.designsystem.theme.MidnightNavy
import ng.educore.app.core.designsystem.theme.PureWhite
import ng.educore.app.core.designsystem.theme.SoftRed
import ng.educore.app.ui.AppUiState
import ng.educore.app.ui.portalRole
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StaffAttendanceScreen(
    state: AppUiState,
    onClockInWithToken: (token: String) -> Unit,
    onClockOut: () -> Unit,
    onRefresh: () -> Unit,
) {
    LaunchedEffect(Unit) { onRefresh() }

    val portalRole = state.user?.portalRole().orEmpty()
    val isAdmin = portalRole in listOf("admin", "super_admin")
    val today = state.staffAttendanceToday
    val activeClockIn = state.clockedInAt?.takeIf { it.isNotBlank() }
        ?: today?.takeIf { it.clockInTime.isNotBlank() && it.clockOutTime.isBlank() }?.clockInTime
    val isClockedIn = !activeClockIn.isNullOrBlank()
    val defaultToken = state.user?.qr_code?.takeIf { it.isNotBlank() }
        ?: state.user?.staff_id?.takeIf { it.isNotBlank() }
        .orEmpty()
    var tokenInput by remember(defaultToken) { mutableStateOf(defaultToken) }
    val dateLabel = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Staff attendance", style = MaterialTheme.typography.titleLarge)
                Text(
                    dateLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onRefresh) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Refresh staff attendance")
            }
        }

        HeroSummaryCard(
            periodLabel = state.tenant?.name?.ifBlank { "My Attendance" } ?: "My Attendance",
            badgeLabel = when {
                isClockedIn -> "Clocked in"
                today?.clockOutTime?.isNotBlank() == true -> "Completed"
                else -> "Pending"
            },
            leftLabel = "Clock in",
            leftValue = activeClockIn?.take(16)?.ifBlank { "—" } ?: (today?.clockInTime?.take(16)?.ifBlank { "—" } ?: "—"),
            rightLabel = "Clock out",
            rightValue = today?.clockOutTime?.take(16)?.ifBlank { "—" } ?: "—",
            footerText = state.user?.staff_id?.takeIf { it.isNotBlank() }?.let { "Staff ID: $it" }
                ?: "Use school display QR or Staff ID card code to verify clock-in.",
        )

        EduCoreCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    if (isClockedIn) "You are currently clocked in" else "Verify & clock in",
                    style = MaterialTheme.typography.titleSmall,
                )
                if (!isClockedIn) {
                    Text(
                        "Enter the daily QR token shown on your school's attendance display screen or your verified Staff ID card code.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = tokenInput,
                        onValueChange = { tokenInput = it },
                        label = { Text("QR token or Staff ID code") },
                        leadingIcon = { Icon(Icons.Outlined.Badge, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (defaultToken.isNotBlank() && tokenInput != defaultToken) {
                        TextButton(
                            onClick = { tokenInput = defaultToken },
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                        ) {
                            Text("Use my ID ($defaultToken)", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Button(
                        onClick = { onClockInWithToken(tokenInput) },
                        enabled = !state.isClockingInOut && tokenInput.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Text(
                            if (state.isClockingInOut) "Clocking in..." else "Clock in",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                } else {
                    Text(
                        "Tap Clock out when ending your duty for today.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = onClockOut,
                        enabled = !state.isClockingInOut,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SoftRed, contentColor = PureWhite),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Text(
                            if (state.isClockingInOut) "Clocking out..." else "Clock out",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }

        SectionHeader("My attendance history")
        EduCoreCard {
            if (state.staffAttendanceRecords.isEmpty()) {
                HairlineListRow(
                    title = "No attendance records yet",
                    subtitle = "Your daily clock-in and clock-out logs will appear here.",
                    showDivider = false,
                )
            } else {
                state.staffAttendanceRecords.forEachIndexed { idx, rec ->
                    val statusColor = when (rec.status.lowercase()) {
                        "present", "completed", "on_time" -> Emerald
                        "clocked_in", "late" -> ChampagneGold
                        "absent" -> SoftRed
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val details = buildString {
                        if (rec.clockInTime.isNotBlank()) append("In: ${rec.clockInTime}")
                        if (rec.clockOutTime.isNotBlank()) {
                            if (isNotEmpty()) append(" · ")
                            append("Out: ${rec.clockOutTime}")
                        }
                        if (rec.method.isNotBlank()) {
                            if (isNotEmpty()) append(" · ")
                            append(rec.method.uppercase())
                        }
                    }.ifBlank { "No timestamps recorded" }
                    HairlineListRow(
                        title = rec.date.ifBlank { "Record #${rec.id}" },
                        subtitle = details,
                        trailingText = rec.status.replace('_', ' ').replaceFirstChar { it.uppercase() },
                        trailingColor = statusColor,
                        showDivider = idx != state.staffAttendanceRecords.lastIndex,
                    )
                }
            }
        }

        if (isAdmin && state.staffAttendanceOverview.isNotEmpty()) {
            SectionHeader("Staff overview (today)")
            EduCoreCard {
                state.staffAttendanceOverview.forEachIndexed { idx, rec ->
                    val sub = buildString {
                        if (rec.staffId.isNotBlank()) append("${rec.staffId} · ")
                        append(
                            if (rec.clockInTime.isNotBlank()) "In ${rec.clockInTime}" else "Not clocked in"
                        )
                        if (rec.clockOutTime.isNotBlank()) append(" · Out ${rec.clockOutTime}")
                    }
                    HairlineListRow(
                        title = rec.staffName.ifBlank { "Staff #${rec.id}" },
                        subtitle = sub,
                        trailingText = rec.status.replace('_', ' ').replaceFirstChar { it.uppercase() },
                        trailingColor = if (rec.clockInTime.isNotBlank()) Emerald else SoftRed,
                        showDivider = idx != state.staffAttendanceOverview.lastIndex,
                    )
                }
            }
        }
    }
}
