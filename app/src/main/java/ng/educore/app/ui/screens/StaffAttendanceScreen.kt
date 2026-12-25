package ng.educore.app.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.provider.Settings
import android.util.Base64
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.NotFoundException
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ng.educore.app.core.utils.CsvExportHelper
import ng.educore.app.core.utils.DeviceLocationFix
import ng.educore.app.core.utils.LocationHelper
import ng.educore.app.core.utils.PdfExportHelper
import ng.educore.app.core.utils.QrHelper
import ng.educore.app.core.designsystem.components.EduCoreCard
import ng.educore.app.core.designsystem.components.HairlineListRow
import ng.educore.app.core.designsystem.components.HeroSummaryCard
import ng.educore.app.core.designsystem.components.SectionHeader
import ng.educore.app.core.designsystem.theme.ChampagneGold
import ng.educore.app.core.designsystem.theme.Emerald
import ng.educore.app.core.designsystem.theme.MidnightNavy
import ng.educore.app.core.designsystem.theme.PureWhite
import ng.educore.app.core.designsystem.theme.SoftRed
import ng.educore.app.core.model.StaffAttendanceSettings
import ng.educore.app.core.model.StaffDirectoryItem
import ng.educore.app.ui.AppUiState
import ng.educore.app.ui.portalRole
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.roundToInt

private enum class FriendClockInStep {
    PICK_FRIEND,
    CAPTURE_PHOTO,
    SCAN_QR,
}

@Composable
fun StaffAttendanceScreen(
    state: AppUiState,
    onClockInWithToken: (token: String, latitude: Double?, longitude: Double?) -> Unit,
    onClockInForFriend: (friend: StaffDirectoryItem, photoBase64: String, qrToken: String, latitude: Double?, longitude: Double?) -> Unit = { _, _, qr, lat, lng -> onClockInWithToken(qr, lat, lng) },
    onClockOut: (latitude: Double?, longitude: Double?) -> Unit,
    onRefresh: () -> Unit,
    onSearchColleagues: (String) -> Unit = {},
    onSaveSettings: (StaffAttendanceSettings, () -> Unit) -> Unit = { _, _ -> },
    onRefreshQr: () -> Unit = onRefresh,
) {
    LaunchedEffect(Unit) { onRefresh() }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val portalRole = state.user?.portalRole().orEmpty()
    val isAdmin = portalRole in listOf("admin", "super_admin")
    val today = state.staffAttendanceToday
    val activeClockIn = state.clockedInAt?.takeIf { it.isNotBlank() }
        ?: today?.takeIf { it.clockInTime.isNotBlank() && it.clockOutTime.isBlank() }?.clockInTime
    val isClockedIn = !activeClockIn.isNullOrBlank()
    var showScanner by remember { mutableStateOf(false) }
    var showFriendWizard by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showQrDisplayDialog by remember { mutableStateOf(false) }
    var pendingFriendCameraLaunch by remember { mutableStateOf(false) }
    var cameraPermissionDenied by remember { mutableStateOf(false) }

    val attCfg = state.staffAttendanceSettings
    val schoolLat = attCfg.latitude.toDoubleOrNull()
    val schoolLng = attCfg.longitude.toDoubleOrNull()
    val geofenceRadius = attCfg.geofenceRadiusMeters.coerceAtLeast(10)
    val geofenceActive = attCfg.geofenceEnabled && schoolLat != null && schoolLng != null

    var staffLocationFix by remember { mutableStateOf<DeviceLocationFix?>(null) }
    var isCheckingLocation by remember { mutableStateOf(false) }
    var locationError by remember { mutableStateOf<String?>(null) }
    var locationDisabledError by remember { mutableStateOf(false) }
    var pendingLocationAction by remember { mutableStateOf<String?>(null) }

    val dateLabel = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date())

    LaunchedEffect(geofenceActive) {
        if (geofenceActive && LocationHelper.hasAnyLocationPermission(context) && LocationHelper.isLocationEnabled(context)) {
            staffLocationFix = LocationHelper.getFreshLocation(context, timeoutMs = 8_000L)
        }
    }

    val colleagueList = remember(state.staffDirectory, state.staffAttendanceOverview, state.user?.id) {
        val merged = linkedMapOf<String, StaffDirectoryItem>()
        state.staffDirectory.forEach { st ->
            if (st.name.isNotBlank()) {
                val key = st.staffId.ifBlank { st.name.lowercase() }
                merged[key] = st
            }
        }
        state.staffAttendanceOverview.forEach { rec ->
            if (rec.staffName.isNotBlank()) {
                val key = rec.staffId.ifBlank { rec.staffName.lowercase() }
                if (key !in merged) {
                    merged[key] = StaffDirectoryItem(
                        id = rec.id,
                        name = rec.staffName,
                        staffId = rec.staffId,
                        role = "Staff",
                        status = rec.status,
                    )
                }
            }
        }
        merged.values.sortedBy { it.name.lowercase() }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            cameraPermissionDenied = false
            if (pendingFriendCameraLaunch) {
                pendingFriendCameraLaunch = false
                showFriendWizard = true
            } else {
                showScanner = true
            }
        } else {
            pendingFriendCameraLaunch = false
            cameraPermissionDenied = true
        }
    }

    fun ensureCameraThen(forFriend: Boolean) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            cameraPermissionDenied = false
            if (forFriend) showFriendWizard = true else showScanner = true
        } else {
            pendingFriendCameraLaunch = forFriend
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun executeGeofenceAction(action: String) {
        if (!geofenceActive && action != "check") {
            when (action) {
                "scan" -> ensureCameraThen(forFriend = false)
                "friend" -> {
                    onRefresh()
                    ensureCameraThen(forFriend = true)
                }
                "clock_out" -> onClockOut(staffLocationFix?.latitude, staffLocationFix?.longitude)
            }
            return
        }
        if (!LocationHelper.isLocationEnabled(context)) {
            locationDisabledError = true
            locationError = "Device GPS / Location is turned off. Enable Location to verify campus presence."
            return
        }
        coroutineScope.launch {
            isCheckingLocation = true
            locationError = null
            locationDisabledError = false
            val fix = LocationHelper.getFreshLocation(context, timeoutMs = 10_000L)
            isCheckingLocation = false
            if (fix == null) {
                locationError = "Could not obtain GPS location. Ensure GPS is turned on and retry."
                return@launch
            }
            staffLocationFix = fix
            if (geofenceActive && schoolLat != null && schoolLng != null) {
                val distMeters = LocationHelper.distanceMeters(fix.latitude, fix.longitude, schoolLat, schoolLng)
                if (distMeters > geofenceRadius && action != "check") {
                    locationError = "Outside school geofence: you are ${distMeters.roundToInt()}m from school (limit ${geofenceRadius}m)."
                    return@launch
                }
            }
            when (action) {
                "scan" -> ensureCameraThen(forFriend = false)
                "friend" -> {
                    onRefresh()
                    ensureCameraThen(forFriend = true)
                }
                "clock_out" -> onClockOut(fix.latitude, fix.longitude)
            }
        }
    }

    val staffLocationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        val pending = pendingLocationAction
        pendingLocationAction = null
        if (granted) {
            locationError = null
            locationDisabledError = false
            if (pending != null) executeGeofenceAction(pending)
        } else {
            locationError = "Location permission is required when school geofencing is enabled."
        }
    }

    fun runWithGeofenceCheck(action: String) {
        if (!geofenceActive && action != "check") {
            executeGeofenceAction(action)
            return
        }
        if (LocationHelper.hasAnyLocationPermission(context)) {
            executeGeofenceAction(action)
        } else {
            pendingLocationAction = action
            staffLocationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                )
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text("Staff attendance", style = MaterialTheme.typography.titleLarge)
            Text(
                dateLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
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
                ?: "Scan the school display QR code to clock in.",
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
                        "Scan the daily QR code displayed on your school's attendance screen to clock in instantly.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = { runWithGeofenceCheck("scan") },
                        enabled = !state.isClockingInOut && !isCheckingLocation,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("staff_scan_qr_button"),
                    ) {
                        Icon(
                            Icons.Outlined.QrCodeScanner,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            when {
                                isCheckingLocation -> "Checking GPS location..."
                                state.isClockingInOut -> "Clocking in..."
                                else -> "Scan QR code to clock in"
                            },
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
                        onClick = { runWithGeofenceCheck("clock_out") },
                        enabled = !state.isClockingInOut && !isCheckingLocation,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SoftRed, contentColor = PureWhite),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("staff_clock_out_button"),
                    ) {
                        Text(
                            when {
                                isCheckingLocation -> "Verifying GPS..."
                                state.isClockingInOut -> "Clocking out..."
                                else -> "Clock out"
                            },
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }

                if (geofenceActive) {
                    val distance = if (staffLocationFix != null && schoolLat != null && schoolLng != null) {
                        LocationHelper.distanceMeters(staffLocationFix!!.latitude, staffLocationFix!!.longitude, schoolLat, schoolLng)
                    } else null
                    val insideZone = distance != null && distance <= geofenceRadius
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = when {
                            distance == null -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            insideZone -> Emerald.copy(alpha = 0.10f)
                            else -> SoftRed.copy(alpha = 0.10f)
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                distance == null -> MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                                insideZone -> Emerald.copy(alpha = 0.45f)
                                else -> SoftRed.copy(alpha = 0.45f)
                            },
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                Icons.Outlined.MyLocation,
                                contentDescription = "Geofence status",
                                tint = when {
                                    distance == null -> MidnightNavy
                                    insideZone -> Emerald
                                    else -> SoftRed
                                },
                                modifier = Modifier.size(18.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Premises geofence (${geofenceRadius}m radius)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    when {
                                        isCheckingLocation -> "Acquiring GPS position..."
                                        distance != null && insideZone -> "Inside zone · ${distance.roundToInt()}m from school"
                                        distance != null -> "Outside zone · ${distance.roundToInt()}m from school"
                                        else -> "Tap Check GPS to verify distance"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when {
                                        distance == null -> MaterialTheme.colorScheme.onSurfaceVariant
                                        insideZone -> Emerald
                                        else -> SoftRed
                                    },
                                )
                            }
                            TextButton(
                                onClick = { runWithGeofenceCheck("check") },
                                enabled = !isCheckingLocation,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("staff_verify_gps_button"),
                            ) {
                                Text(if (isCheckingLocation) "Checking…" else "Check GPS")
                            }
                        }
                    }
                }

                if (locationError != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SoftRed.copy(alpha = 0.1f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                locationError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = SoftRed,
                            )
                            if (locationDisabledError) {
                                TextButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                        }
                                    },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                ) {
                                    Text("Open Location Settings", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                if (cameraPermissionDenied) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SoftRed.copy(alpha = 0.1f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            "Camera permission is required to capture your colleague's photo and scan the school QR code.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SoftRed,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                    modifier = Modifier.padding(vertical = 4.dp),
                )
                OutlinedButton(
                    onClick = { runWithGeofenceCheck("friend") },
                    enabled = !state.isClockingInOut && !isCheckingLocation,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("staff_clock_in_friend_trigger"),
                ) {
                    Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Clock in for a friend", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        if (isAdmin) {
            SectionHeader(
                title = "School attendance settings",
                actionLabel = "Configure",
                onActionClick = { showSettingsDialog = true },
            )
            EduCoreCard {
                val cfg = state.staffAttendanceSettings
                HairlineListRow(
                    title = "Attendance status",
                    subtitle = "Work hours ${cfg.workStartTime} – ${cfg.workEndTime} · Late after ${cfg.lateAfterTime}",
                    trailingText = if (cfg.enabled) "Enabled" else "Paused",
                    trailingColor = if (cfg.enabled) Emerald else SoftRed,
                    showDivider = true,
                    onClick = { showSettingsDialog = true },
                )
                HairlineListRow(
                    title = "Verification rules",
                    subtitle = buildString {
                        append(if (cfg.requireQrCode) "QR required" else "QR optional")
                        append(" · ")
                        append(if (cfg.allowFriendClockIn) "Friend clock-in ON" else "Friend clock-in OFF")
                        if (cfg.geofenceEnabled) append(" · Geofence ${cfg.geofenceRadiusMeters}m")
                    },
                    trailingText = "Edit",
                    trailingColor = ChampagneGold,
                    showDivider = state.staffAttendanceQrToken.isNotBlank(),
                    onClick = { showSettingsDialog = true },
                )
                if (state.staffAttendanceQrToken.isNotBlank()) {
                    HairlineListRow(
                        title = "Active display QR token",
                        subtitle = state.staffAttendanceQrToken,
                        trailingText = "Refresh",
                        trailingColor = Emerald,
                        showDivider = false,
                        onClick = onRefresh,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        onRefreshQr()
                        showQrDisplayDialog = true
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold, contentColor = MidnightNavy),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("staff_display_qr_button"),
                ) {
                    Icon(Icons.Outlined.QrCode2, contentDescription = "Display School QR", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Display QR", fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = { showSettingsDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("staff_attendance_settings_button"),
                ) {
                    Icon(Icons.Outlined.Settings, contentDescription = "Attendance Settings", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Settings")
                }
            }
        }

        if (state.staffAttendanceRecords.isNotEmpty()) {
            val totalLogs = state.staffAttendanceRecords.size
            val lateLogs = state.staffAttendanceRecords.count { it.status.contains("late", ignoreCase = true) }
            val absentLogs = state.staffAttendanceRecords.count { it.status.equals("absent", ignoreCase = true) }
            val onTimeLogs = (totalLogs - lateLogs - absentLogs).coerceAtLeast(0)
            val completedLogs = state.staffAttendanceRecords.count { it.clockOutTime.isNotBlank() }
            val punctualityPct = ((onTimeLogs.toDouble() / totalLogs.coerceAtLeast(1)) * 100.0).roundToInt()
            HeroSummaryCard(
                periodLabel = "Punctuality & attendance summary",
                badgeLabel = "$punctualityPct% on time",
                leftLabel = "On-Time Days",
                leftValue = "$onTimeLogs / $totalLogs",
                rightLabel = "Late / Completed",
                rightValue = "$lateLogs late · $completedLogs out",
                footerText = if (absentLogs > 0) "$absentLogs absent day(s) recorded" else "Based on $totalLogs recorded shift(s)",
            )
        }

        SectionHeader(
            title = "My attendance history",
            actionLabel = if (state.staffAttendanceRecords.isNotEmpty()) "Export CSV" else null,
            onActionClick = {
                CsvExportHelper.shareStaffAttendanceCsv(
                    context = context,
                    schoolName = state.tenant?.name.orEmpty(),
                    titleLabel = state.user?.name.orEmpty().ifBlank { "My_Attendance" },
                    records = state.staffAttendanceRecords,
                )
            },
        )
        if (state.staffAttendanceRecords.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        PdfExportHelper.shareStaffAttendancePdf(
                            context = context,
                            schoolName = state.tenant?.name.orEmpty(),
                            title = "Personal Staff Attendance Log",
                            subtitleMeta = state.user?.name.orEmpty().ifBlank { "Staff Member" },
                            records = state.staffAttendanceRecords,
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("staff_my_attendance_pdf_button"),
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export PDF", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = {
                        CsvExportHelper.shareStaffAttendanceCsv(
                            context = context,
                            schoolName = state.tenant?.name.orEmpty(),
                            titleLabel = state.user?.name.orEmpty().ifBlank { "My_Attendance" },
                            records = state.staffAttendanceRecords,
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("staff_my_attendance_csv_button"),
                ) {
                    Icon(Icons.Outlined.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export CSV", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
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
            val todayIso = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
            SectionHeader(
                title = "Staff overview (today)",
                actionLabel = "Export CSV",
                onActionClick = {
                    CsvExportHelper.shareStaffAttendanceCsv(
                        context = context,
                        schoolName = state.tenant?.name.orEmpty(),
                        titleLabel = "Overview_$todayIso",
                        records = state.staffAttendanceOverview,
                    )
                },
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        PdfExportHelper.shareStaffAttendancePdf(
                            context = context,
                            schoolName = state.tenant?.name.orEmpty(),
                            title = "Daily Staff Attendance Register",
                            subtitleMeta = todayIso,
                            records = state.staffAttendanceOverview,
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("staff_overview_pdf_button"),
                ) {
                    Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export PDF", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = {
                        CsvExportHelper.shareStaffAttendanceCsv(
                            context = context,
                            schoolName = state.tenant?.name.orEmpty(),
                            titleLabel = "Overview_$todayIso",
                            records = state.staffAttendanceOverview,
                        )
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("staff_overview_csv_button"),
                ) {
                    Icon(Icons.Outlined.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export CSV", style = MaterialTheme.typography.labelMedium)
                }
            }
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

    if (showQrDisplayDialog) {
        StaffQrDisplayDialog(
            schoolName = state.tenant?.name.orEmpty().ifBlank { "EduCoreNG School" },
            qrToken = state.staffAttendanceQrToken,
            expiryMinutes = state.staffAttendanceSettings.qrExpiryMinutes,
            onRefreshQr = onRefreshQr,
            onDismiss = { showQrDisplayDialog = false },
        )
    }

    if (showScanner) {
        QrScannerDialog(
            title = "Scan attendance QR",
            helperText = "Align the school attendance QR code inside the frame. It will clock you in automatically.",
            onDismiss = { showScanner = false },
            onQrDetected = { rawCode ->
                showScanner = false
                val trimmed = rawCode.trim()
                if (trimmed.isNotEmpty()) {
                    onClockInWithToken(trimmed, staffLocationFix?.latitude, staffLocationFix?.longitude)
                }
            },
        )
    }

    if (showFriendWizard) {
        ClockInForFriendDialog(
            colleagues = colleagueList,
            isLoading = state.isLoadingColleagues,
            onRefresh = onRefresh,
            onSearch = onSearchColleagues,
            onDismiss = { showFriendWizard = false },
            onComplete = { colleague, photoBase64, qrCode ->
                showFriendWizard = false
                onClockInForFriend(colleague, photoBase64, qrCode.trim(), staffLocationFix?.latitude, staffLocationFix?.longitude)
            },
        )
    }

    if (showSettingsDialog) {
        StaffAttendanceSettingsDialog(
            initial = state.staffAttendanceSettings,
            isSaving = state.isSavingAttendanceSettings,
            onDismiss = { showSettingsDialog = false },
            onSave = { updated ->
                onSaveSettings(updated) {
                    showSettingsDialog = false
                }
            },
        )
    }
}

@Composable
private fun ClockInForFriendDialog(
    colleagues: List<StaffDirectoryItem>,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onSearch: (String) -> Unit,
    onDismiss: () -> Unit,
    onComplete: (friend: StaffDirectoryItem, photoBase64: String, qrCode: String) -> Unit,
) {
    var step by remember { mutableStateOf(FriendClockInStep.PICK_FRIEND) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFriend by remember { mutableStateOf<StaffDirectoryItem?>(null) }
    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var capturedBase64 by remember { mutableStateOf("") }

    LaunchedEffect(searchQuery) {
        if (searchQuery.trim().length >= 2) {
            onSearch(searchQuery.trim())
        }
    }

    val filtered = remember(colleagues, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) colleagues
        else colleagues.filter {
            it.name.lowercase().contains(q) ||
                it.role.lowercase().contains(q) ||
                it.department.lowercase().contains(q)
        }
    }

    when (step) {
        FriendClockInStep.PICK_FRIEND -> {
            Dialog(
                onDismissRequest = onDismiss,
                properties = DialogProperties(usePlatformDefaultWidth = false),
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.88f)
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Step 1 of 3 · Find colleague",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChampagneGold,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    "Clock in for a friend",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("friend_wizard_close_button"),
                            ) {
                                Icon(Icons.Outlined.Close, contentDescription = "Close")
                            }
                        }

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search friend's name in staff directory") },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("staff_friend_search_input"),
                        )

                        if (filtered.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(horizontal = 24.dp),
                                ) {
                                    if (isLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(28.dp),
                                            strokeWidth = 2.5.dp,
                                            color = MidnightNavy,
                                        )
                                        Text(
                                            "Loading staff directory...",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    } else {
                                        Text(
                                            text = if (colleagues.isEmpty()) {
                                                "No staff names loaded yet. Tap Reload to fetch colleagues from the server."
                                            } else {
                                                "No colleague matches \"$searchQuery\"."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center,
                                        )
                                        OutlinedButton(
                                            onClick = onRefresh,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("friend_wizard_reload_button"),
                                        ) {
                                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Reload Staff List")
                                        }
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(filtered, key = { "${it.id}_${it.name}" }) { item ->
                                    val isSelected = selectedFriend?.name == item.name && selectedFriend?.id == item.id
                                    val initial = item.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "S"
                                    val subtitle = listOfNotNull(
                                        item.role.takeIf { it.isNotBlank() },
                                        item.department.takeIf { it.isNotBlank() },
                                    ).joinToString(" · ").ifBlank { "School staff member" }
                                    Surface(
                                        onClick = { selectedFriend = item },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isSelected) MidnightNavy.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                        border = BorderStroke(
                                            if (isSelected) 1.5.dp else 1.dp,
                                            if (isSelected) ChampagneGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("friend_directory_row_${item.id}"),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isSelected) MidnightNavy else ChampagneGold.copy(alpha = 0.25f)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    initial,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSelected) ChampagneGold else MidnightNavy,
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    item.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    subtitle,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            if (isSelected) {
                                                Icon(
                                                    Icons.Outlined.CheckCircle,
                                                    contentDescription = "Selected",
                                                    tint = Emerald,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = { step = FriendClockInStep.CAPTURE_PHOTO },
                            enabled = selectedFriend != null,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MidnightNavy,
                                contentColor = PureWhite,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("friend_next_capture_photo_button"),
                        ) {
                            Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Next: Snap friend's photo", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        FriendClockInStep.CAPTURE_PHOTO -> {
            val friend = selectedFriend ?: return
            FriendPhotoCaptureDialog(
                friendName = friend.name,
                previewBitmap = capturedBitmap,
                onBack = { step = FriendClockInStep.PICK_FRIEND },
                onDismiss = onDismiss,
                onCaptured = { bmp, b64 ->
                    capturedBitmap = bmp
                    capturedBase64 = b64
                },
                onRetake = {
                    capturedBitmap = null
                    capturedBase64 = ""
                },
                onConfirmPhoto = {
                    step = FriendClockInStep.SCAN_QR
                },
            )
        }

        FriendClockInStep.SCAN_QR -> {
            val friend = selectedFriend ?: return
            QrScannerDialog(
                title = "Step 3 of 3 · Scan school QR",
                helperText = "Scan the school attendance QR code to complete clock-in for ${friend.name}.",
                overlayBadge = {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.7f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            capturedBitmap?.let { bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = friend.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape),
                                )
                            }
                            Text(
                                text = "Verifying ${friend.name}",
                                style = MaterialTheme.typography.labelMedium,
                                color = PureWhite,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                },
                onDismiss = { step = FriendClockInStep.CAPTURE_PHOTO },
                onQrDetected = { rawCode ->
                    val trimmed = rawCode.trim()
                    if (trimmed.isNotEmpty()) {
                        onComplete(friend, capturedBase64, trimmed)
                    }
                },
            )
        }
    }
}

@Composable
private fun FriendPhotoCaptureDialog(
    friendName: String,
    previewBitmap: Bitmap?,
    onBack: () -> Unit,
    onDismiss: () -> Unit,
    onCaptured: (Bitmap, String) -> Unit,
    onRetake: () -> Unit,
    onConfirmPhoto: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var useFrontCamera by remember { mutableStateOf(false) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var isCapturing by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            if (previewBitmap != null) {
                Image(
                    bitmap = previewBitmap.asImageBitmap(),
                    contentDescription = "Captured photo of $friendName",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else if (errorText == null) {
                key(useFrontCamera) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            val previewView = PreviewView(ctx).apply {
                                scaleType = PreviewView.ScaleType.FILL_CENTER
                                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                            }
                            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                            cameraProviderFuture.addListener(
                                {
                                    runCatching {
                                        val cameraProvider = cameraProviderFuture.get()
                                        val preview = Preview.Builder().build().also {
                                            it.setSurfaceProvider(previewView.surfaceProvider)
                                        }
                                        val capture = ImageCapture.Builder()
                                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                                            .build()
                                        val selector = if (useFrontCamera) {
                                            CameraSelector.DEFAULT_FRONT_CAMERA
                                        } else {
                                            CameraSelector.DEFAULT_BACK_CAMERA
                                        }
                                        cameraProvider.unbindAll()
                                        cameraProvider.bindToLifecycle(
                                            lifecycleOwner,
                                            selector,
                                            preview,
                                            capture,
                                        )
                                        imageCapture = capture
                                    }.onFailure { err ->
                                        errorText = err.localizedMessage ?: "Unable to start camera."
                                    }
                                },
                                ContextCompat.getMainExecutor(ctx),
                            )
                            previewView
                        },
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black.copy(alpha = 0.55f))
                            .testTag("friend_photo_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = PureWhite)
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.65f),
                    ) {
                        Text(
                            text = "Step 2 of 3 · Snap $friendName",
                            style = MaterialTheme.typography.labelLarge,
                            color = PureWhite,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                    if (previewBitmap == null) {
                        IconButton(
                            onClick = { useFrontCamera = !useFrontCamera },
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.Black.copy(alpha = 0.55f))
                                .testTag("friend_photo_flip_camera"),
                        ) {
                            Icon(Icons.Outlined.Cameraswitch, contentDescription = "Switch camera", tint = ChampagneGold)
                        }
                    } else {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.Black.copy(alpha = 0.55f)),
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close", tint = PureWhite)
                        }
                    }
                }

                if (errorText != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Black.copy(alpha = 0.78f),
                    ) {
                        Text(
                            errorText.orEmpty(),
                            color = SoftRed,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }

                if (previewBitmap != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedButton(
                            onClick = onRetake,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, PureWhite),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color.Black.copy(alpha = 0.55f),
                                contentColor = PureWhite,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("friend_photo_retake_button"),
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Retake")
                        }
                        Button(
                            onClick = onConfirmPhoto,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ChampagneGold,
                                contentColor = MidnightNavy,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("friend_photo_use_button"),
                        ) {
                            Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Next: Scan QR", fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Black.copy(alpha = 0.65f),
                        ) {
                            Text(
                                "Take a clear photo of $friendName before scanning the school QR code.",
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            )
                        }
                        Surface(
                            onClick = {
                                val capture = imageCapture ?: return@Surface
                                if (isCapturing) return@Surface
                                isCapturing = true
                                capture.takePicture(
                                    ContextCompat.getMainExecutor(context),
                                    object : ImageCapture.OnImageCapturedCallback() {
                                        override fun onCaptureSuccess(image: ImageProxy) {
                                            val result = runCatching {
                                                val buffer = image.planes[0].buffer
                                                val bytes = ByteArray(buffer.remaining())
                                                buffer.get(bytes)
                                                val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                                val rotation = image.imageInfo.rotationDegrees.toFloat()
                                                val rotated = if (rotation != 0f || useFrontCamera) {
                                                    val m = Matrix().apply {
                                                        if (rotation != 0f) postRotate(rotation)
                                                        if (useFrontCamera) postScale(-1f, 1f)
                                                    }
                                                    Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true)
                                                } else raw
                                                val maxDim = 640f
                                                val ratio = minOf(maxDim / rotated.width, maxDim / rotated.height, 1f)
                                                val scaled = if (ratio < 1f) {
                                                    Bitmap.createScaledBitmap(
                                                        rotated,
                                                        (rotated.width * ratio).toInt().coerceAtLeast(1),
                                                        (rotated.height * ratio).toInt().coerceAtLeast(1),
                                                        true,
                                                    )
                                                } else rotated
                                                val out = ByteArrayOutputStream()
                                                scaled.compress(Bitmap.CompressFormat.JPEG, 72, out)
                                                val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                                                scaled to b64
                                            }.getOrNull()
                                            image.close()
                                            isCapturing = false
                                            if (result != null) {
                                                onCaptured(result.first, result.second)
                                            } else {
                                                errorText = "Could not process captured photo. Please try again."
                                            }
                                        }

                                        override fun onError(exception: ImageCaptureException) {
                                            isCapturing = false
                                            errorText = exception.localizedMessage ?: "Photo capture failed."
                                        }
                                    },
                                )
                            },
                            shape = CircleShape,
                            color = PureWhite,
                            border = BorderStroke(4.dp, ChampagneGold),
                            modifier = Modifier
                                .size(74.dp)
                                .testTag("friend_photo_shutter_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isCapturing) {
                                    CircularProgressIndicator(
                                        color = MidnightNavy,
                                        strokeWidth = 3.dp,
                                        modifier = Modifier.size(28.dp),
                                    )
                                } else {
                                    Icon(
                                        Icons.Outlined.PhotoCamera,
                                        contentDescription = "Capture photo",
                                        tint = MidnightNavy,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QrScannerDialog(
    title: String,
    helperText: String,
    overlayBadge: (@Composable () -> Unit)? = null,
    onDismiss: () -> Unit,
    onQrDetected: (String) -> Unit,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val hasDetected = remember { AtomicBoolean(false) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    var cameraRef by remember { mutableStateOf<Camera?>(null) }
    var torchEnabled by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { cameraRef?.cameraControl?.enableTorch(false) }
            analysisExecutor.shutdown()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            if (errorText == null) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        val previewView = PreviewView(ctx).apply {
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                        }
                        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                        cameraProviderFuture.addListener(
                            {
                                runCatching {
                                    val cameraProvider = cameraProviderFuture.get()
                                    val preview = Preview.Builder().build().also {
                                        it.setSurfaceProvider(previewView.surfaceProvider)
                                    }
                                    val reader = MultiFormatReader().apply {
                                        setHints(
                                            mapOf(
                                                DecodeHintType.POSSIBLE_FORMATS to listOf(
                                                    BarcodeFormat.QR_CODE,
                                                    BarcodeFormat.CODE_128,
                                                ),
                                                DecodeHintType.TRY_HARDER to true,
                                            )
                                        )
                                    }
                                    @Suppress("DEPRECATION")
                                    val analysis = ImageAnalysis.Builder()
                                        .setTargetResolution(Size(1280, 720))
                                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                        .build()
                                        .also { ia ->
                                            ia.setAnalyzer(analysisExecutor) { imageProxy ->
                                                val decoded = decodeQrFromProxy(reader, imageProxy)
                                                imageProxy.close()
                                                if (!decoded.isNullOrBlank() && hasDetected.compareAndSet(false, true)) {
                                                    ContextCompat.getMainExecutor(ctx).execute {
                                                        onQrDetected(decoded)
                                                    }
                                                }
                                            }
                                        }

                                    cameraProvider.unbindAll()
                                    val camera = cameraProvider.bindToLifecycle(
                                        lifecycleOwner,
                                        CameraSelector.DEFAULT_BACK_CAMERA,
                                        preview,
                                        analysis,
                                    )
                                    cameraRef = camera
                                }.onFailure { err ->
                                    errorText = err.localizedMessage ?: "Unable to start camera preview."
                                }
                            },
                            ContextCompat.getMainExecutor(ctx),
                        )
                        previewView
                    },
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            title,
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (cameraRef?.cameraInfo?.hasFlashUnit() == true) {
                                IconButton(
                                    onClick = {
                                        val next = !torchEnabled
                                        torchEnabled = next
                                        runCatching { cameraRef?.cameraControl?.enableTorch(next) }
                                    },
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White.copy(alpha = 0.16f))
                                        .testTag("staff_scanner_torch_button"),
                                ) {
                                    Icon(
                                        if (torchEnabled) Icons.Outlined.FlashOff else Icons.Outlined.FlashOn,
                                        contentDescription = "Toggle flash",
                                        tint = ChampagneGold,
                                    )
                                }
                            }
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White.copy(alpha = 0.16f))
                                    .testTag("staff_scanner_close_button"),
                            ) {
                                Icon(Icons.Outlined.Close, contentDescription = "Close scanner", tint = PureWhite)
                            }
                        }
                    }
                    overlayBadge?.invoke()
                }

                Box(
                    modifier = Modifier
                        .size(250.dp)
                        .border(
                            border = BorderStroke(3.dp, ChampagneGold),
                            shape = RoundedCornerShape(20.dp),
                        ),
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Black.copy(alpha = 0.65f),
                ) {
                    Text(
                        text = errorText ?: helperText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (errorText != null) SoftRed else PureWhite,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                }
            }
        }
    }
}

private fun decodeQrFromProxy(reader: MultiFormatReader, imageProxy: ImageProxy): String? {
    return try {
        val plane = imageProxy.planes.firstOrNull() ?: return null
        val buffer = plane.buffer
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        val width = imageProxy.width
        val height = imageProxy.height
        val rowStride = plane.rowStride.coerceAtLeast(width)
        val required = rowStride * height
        val padded = if (bytes.size >= required) bytes else bytes.copyOf(required)
        val source = PlanarYUVLuminanceSource(
            padded,
            rowStride,
            height,
            0,
            0,
            width,
            height,
            false,
        )
        val bitmap = BinaryBitmap(HybridBinarizer(source))
        reader.decodeWithState(bitmap).text
    } catch (_: NotFoundException) {
        null
    } catch (_: Throwable) {
        null
    } finally {
        reader.reset()
    }
}

@Composable
fun StaffAttendanceSettingsDialog(
    initial: StaffAttendanceSettings,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (StaffAttendanceSettings) -> Unit,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var enabled by remember(initial) { mutableStateOf(initial.enabled) }
    var workStart by remember(initial) { mutableStateOf(initial.workStartTime.ifBlank { "08:00" }) }
    var lateAfter by remember(initial) { mutableStateOf(initial.lateAfterTime.ifBlank { "08:15" }) }
    var workEnd by remember(initial) { mutableStateOf(initial.workEndTime.ifBlank { "16:00" }) }
    var allowFriend by remember(initial) { mutableStateOf(initial.allowFriendClockIn) }
    var requireQr by remember(initial) { mutableStateOf(initial.requireQrCode) }
    var requirePhoto by remember(initial) { mutableStateOf(initial.requirePhotoVerification) }
    var qrExpiry by remember(initial) { mutableStateOf(initial.qrExpiryMinutes.coerceAtLeast(1).toString()) }
    var geofenceEnabled by remember(initial) { mutableStateOf(initial.geofenceEnabled) }
    var geofenceRadius by remember(initial) { mutableStateOf(initial.geofenceRadiusMeters.coerceAtLeast(10).toString()) }
    var latitude by remember(initial) { mutableStateOf(initial.latitude) }
    var longitude by remember(initial) { mutableStateOf(initial.longitude) }
    var notes by remember(initial) { mutableStateOf(initial.notes) }

    var isCapturingGps by remember { mutableStateOf(false) }
    var gpsStatusText by remember { mutableStateOf<String?>(null) }
    var gpsIsError by remember { mutableStateOf(false) }
    var gpsServiceDisabled by remember { mutableStateOf(false) }
    var lastCapturedFix by remember { mutableStateOf<DeviceLocationFix?>(null) }
    var pendingGpsMode by remember { mutableStateOf("capture") }

    fun runLocationAction(mode: String) {
        if (!LocationHelper.isLocationEnabled(context)) {
            gpsServiceDisabled = true
            gpsIsError = true
            gpsStatusText = "Device GPS / Location is turned off. Enable Location services and try again."
            return
        }
        coroutineScope.launch {
            isCapturingGps = true
            gpsIsError = false
            gpsServiceDisabled = false
            gpsStatusText = if (mode == "test") "Checking live distance from school pin…" else "Locking onto phone GPS…"
            val fix = LocationHelper.getFreshLocation(context, timeoutMs = 12_000L)
            isCapturingGps = false
            if (fix != null) {
                lastCapturedFix = fix
                val accMeters = fix.accuracyMeters.roundToInt()
                val radiusMeters = geofenceRadius.toIntOrNull()?.coerceAtLeast(10) ?: 100
                if (mode == "capture") {
                    latitude = LocationHelper.formatCoord(fix.latitude)
                    longitude = LocationHelper.formatCoord(fix.longitude)
                    val precisionLabel = when {
                        fix.accuracyMeters <= 0f -> fix.provider.uppercase(Locale.US)
                        fix.accuracyMeters <= 35f -> "±${accMeters}m · High precision"
                        fix.accuracyMeters <= 100f -> "±${accMeters}m · Moderate precision"
                        else -> "±${accMeters}m · Approximate"
                    }
                    gpsIsError = false
                    gpsStatusText = if (fix.accuracyMeters > radiusMeters) {
                        "Captured ($precisionLabel). Tip: GPS accuracy (±${accMeters}m) exceeds ${radiusMeters}m radius."
                    } else {
                        "School location captured ($precisionLabel)"
                    }
                } else {
                    val targetLat = latitude.trim().toDoubleOrNull()
                    val targetLng = longitude.trim().toDoubleOrNull()
                    if (targetLat != null && targetLng != null) {
                        val distMeters = LocationHelper.distanceMeters(
                            fix.latitude,
                            fix.longitude,
                            targetLat,
                            targetLng,
                        ).roundToInt()
                        val inside = distMeters <= radiusMeters
                        gpsIsError = !inside
                        gpsStatusText = buildString {
                            append("Distance from school pin: ${distMeters}m (GPS ±${accMeters}m) · ")
                            append(if (inside) "Inside ${radiusMeters}m geofence" else "Outside ${radiusMeters}m geofence")
                            if (fix.accuracyMeters > radiusMeters) {
                                append(" · Consider widening radius above ±${accMeters}m")
                            }
                        }
                    }
                }
            } else {
                gpsIsError = true
                gpsStatusText = "Unable to capture GPS fix. Move near an open area or type coordinates manually."
            }
        }
    }

    val gpsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            runLocationAction(pendingGpsMode)
        } else {
            gpsIsError = true
            gpsStatusText = "Location permission denied. Allow precise location to capture school coordinates."
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.90f)
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Staff Attendance Settings",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "Configure work hours, QR expiry, proxy & geofencing",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close")
                    }
                }
                HorizontalDivider()
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SettingsToggleRow(
                        title = "Enable staff attendance",
                        subtitle = "Allow staff to clock in and out",
                        checked = enabled,
                        onCheckedChange = { enabled = it },
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = workStart,
                            onValueChange = { workStart = it },
                            label = { Text("Start (HH:mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = lateAfter,
                            onValueChange = { lateAfter = it },
                            label = { Text("Late after") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = workEnd,
                            onValueChange = { workEnd = it },
                            label = { Text("Close (HH:mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = qrExpiry,
                            onValueChange = { qrExpiry = it.filter { ch -> ch.isDigit() } },
                            label = { Text("QR expiry (min)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    SettingsToggleRow(
                        title = "Require school QR code",
                        subtitle = "Staff must scan the daily display QR",
                        checked = requireQr,
                        onCheckedChange = { requireQr = it },
                    )
                    SettingsToggleRow(
                        title = "Allow clock in for a friend",
                        subtitle = "Enable proxy clock-in from staff directory",
                        checked = allowFriend,
                        onCheckedChange = { allowFriend = it },
                    )
                    SettingsToggleRow(
                        title = "Require photo verification",
                        subtitle = "Capture friend's photo before QR scan",
                        checked = requirePhoto,
                        onCheckedChange = { requirePhoto = it },
                    )
                    SettingsToggleRow(
                        title = "Enable geofence restriction",
                        subtitle = "Restrict clock-ins to school premises",
                        checked = geofenceEnabled,
                        onCheckedChange = { geofenceEnabled = it },
                    )
                    if (geofenceEnabled) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    "School Campus Coordinates",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                Button(
                                    onClick = {
                                        pendingGpsMode = "capture"
                                        if (LocationHelper.hasAnyLocationPermission(context)) {
                                            runLocationAction("capture")
                                        } else {
                                            gpsPermissionLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                                )
                                            )
                                        }
                                    },
                                    enabled = !isCapturingGps,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MidnightNavy,
                                        contentColor = PureWhite,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("capture_geofence_gps_button"),
                                ) {
                                    if (isCapturingGps) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(17.dp),
                                            strokeWidth = 2.dp,
                                            color = PureWhite,
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text("Acquiring GPS fix…", style = MaterialTheme.typography.labelLarge)
                                    } else {
                                        Icon(
                                            Icons.Outlined.MyLocation,
                                            contentDescription = "Use current phone GPS",
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text("Use Current Phone GPS", style = MaterialTheme.typography.labelLarge)
                                    }
                                }

                                if (gpsStatusText != null) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (gpsIsError) SoftRed.copy(alpha = 0.12f) else Emerald.copy(alpha = 0.12f),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Text(
                                                gpsStatusText.orEmpty(),
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Medium,
                                                color = if (gpsIsError) SoftRed else Emerald,
                                            )
                                            if (gpsServiceDisabled) {
                                                TextButton(
                                                    onClick = {
                                                        runCatching {
                                                            context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                                        }
                                                    },
                                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                                ) {
                                                    Text("Open Location Settings")
                                                }
                                            }
                                        }
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = latitude,
                                        onValueChange = { latitude = it },
                                        label = { Text("Latitude") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("geofence_latitude_input"),
                                    )
                                    OutlinedTextField(
                                        value = longitude,
                                        onValueChange = { longitude = it },
                                        label = { Text("Longitude") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("geofence_longitude_input"),
                                    )
                                }

                                val parsedLat = latitude.trim().toDoubleOrNull()
                                val parsedLng = longitude.trim().toDoubleOrNull()
                                if (parsedLat != null && parsedLng != null) {
                                    val liveDistance = remember(lastCapturedFix, parsedLat, parsedLng) {
                                        lastCapturedFix?.let { fix ->
                                            LocationHelper.distanceMeters(fix.latitude, fix.longitude, parsedLat, parsedLng).roundToInt()
                                        }
                                    }
                                    val radiusMeters = geofenceRadius.toIntOrNull()?.coerceAtLeast(10) ?: 100
                                    if (liveDistance != null && lastCapturedFix != null) {
                                        val accMeters = lastCapturedFix!!.accuracyMeters.roundToInt()
                                        val inside = liveDistance <= radiusMeters
                                        Text(
                                            "Current check: ${liveDistance}m from pin (GPS ±${accMeters}m) · ${if (inside) "Inside ${radiusMeters}m" else "Outside ${radiusMeters}m"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Medium,
                                            color = if (inside) Emerald else SoftRed,
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        TextButton(
                                            onClick = {
                                                val mapUri = Uri.parse("geo:$parsedLat,$parsedLng?q=$parsedLat,$parsedLng(School Premises)")
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, mapUri))
                                                }
                                            },
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("geofence_preview_map_button"),
                                        ) {
                                            Icon(Icons.Outlined.Place, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Verify on Maps")
                                        }
                                        TextButton(
                                            enabled = !isCapturingGps,
                                            onClick = {
                                                pendingGpsMode = "test"
                                                if (LocationHelper.hasAnyLocationPermission(context)) {
                                                    runLocationAction("test")
                                                } else {
                                                    gpsPermissionLauncher.launch(
                                                        arrayOf(
                                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                                            Manifest.permission.ACCESS_COARSE_LOCATION,
                                                        )
                                                    )
                                                }
                                            },
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("geofence_test_distance_button"),
                                        ) {
                                            Icon(Icons.Outlined.Radar, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Test Distance")
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    listOf(50, 100, 200, 500).forEach { preset ->
                                        FilterChip(
                                            selected = geofenceRadius.toIntOrNull() == preset,
                                            onClick = { geofenceRadius = preset.toString() },
                                            label = { Text("${preset}m", style = MaterialTheme.typography.labelSmall) },
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = geofenceRadius,
                                    onValueChange = { geofenceRadius = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("Geofence radius (meters)") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("geofence_radius_input"),
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Policy notes (optional)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                HorizontalDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            onSave(
                                StaffAttendanceSettings(
                                    enabled = enabled,
                                    workStartTime = workStart.trim().ifBlank { "08:00" },
                                    lateAfterTime = lateAfter.trim().ifBlank { "08:15" },
                                    workEndTime = workEnd.trim().ifBlank { "16:00" },
                                    allowFriendClockIn = allowFriend,
                                    requireQrCode = requireQr,
                                    requirePhotoVerification = requirePhoto,
                                    qrExpiryMinutes = (qrExpiry.toIntOrNull() ?: 5).coerceIn(1, 1440),
                                    geofenceEnabled = geofenceEnabled,
                                    geofenceRadiusMeters = (geofenceRadius.toIntOrNull() ?: 200).coerceAtLeast(10),
                                    latitude = latitude.trim(),
                                    longitude = longitude.trim(),
                                    notes = notes.trim(),
                                )
                            )
                        },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("save_staff_attendance_settings_button"),
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = PureWhite)
                        } else {
                            Text("Save Settings")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
private fun StaffQrDisplayDialog(
    schoolName: String,
    qrToken: String,
    expiryMinutes: Int,
    onRefreshQr: () -> Unit,
    onDismiss: () -> Unit,
) {
    val view = LocalView.current
    DisposableEffect(Unit) {
        val prev = view.keepScreenOn
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = prev }
    }

    var secondsToRefresh by remember { mutableIntStateOf(60) }
    LaunchedEffect(Unit) {
        onRefreshQr()
        while (true) {
            delay(1000L)
            if (secondsToRefresh <= 1) {
                onRefreshQr()
                secondsToRefresh = 60
            } else {
                secondsToRefresh--
            }
        }
    }

    val qrBitmap = remember(qrToken) {
        QrHelper.generateQrBitmap(qrToken, 720)
    }
    val todayLabel = remember { SimpleDateFormat("EEEE, d MMM yyyy", Locale.getDefault()).format(Date()) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = MidnightNavy,
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Attendance Kiosk QR",
                        style = MaterialTheme.typography.titleMedium,
                        color = ChampagneGold,
                        fontWeight = FontWeight.Bold,
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_qr_display_button"),
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close QR display", tint = PureWhite)
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        schoolName,
                        style = MaterialTheme.typography.headlineSmall,
                        color = PureWhite,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        todayLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = PureWhite.copy(alpha = 0.78f),
                    )
                }

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = PureWhite,
                    modifier = Modifier
                        .size(290.dp)
                        .border(3.dp, ChampagneGold, RoundedCornerShape(24.dp)),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(18.dp)) {
                        if (qrBitmap != null) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "Live staff attendance QR code",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                CircularProgressIndicator(color = MidnightNavy)
                                Text(
                                    "Loading live QR token…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MidnightNavy,
                                )
                            }
                        }
                    }
                }

                Text(
                    "Scan this code from the EduCoreNG app to clock in.\nScreen stays awake automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PureWhite.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PureWhite.copy(alpha = 0.1f),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        if (qrToken.isNotBlank()) {
                            Text(
                                qrToken.take(28),
                                style = MaterialTheme.typography.labelLarge,
                                color = ChampagneGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            "Auto-refresh in ${secondsToRefresh}s · Token valid ${expiryMinutes}m",
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite.copy(alpha = 0.72f),
                        )
                    }
                }

                Button(
                    onClick = {
                        onRefreshQr()
                        secondsToRefresh = 60
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ChampagneGold, contentColor = MidnightNavy),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("refresh_qr_display_button"),
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Refresh QR Now", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
