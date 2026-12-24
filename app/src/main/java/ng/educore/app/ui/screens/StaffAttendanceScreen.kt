package ng.educore.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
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
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@Composable
fun StaffAttendanceScreen(
    state: AppUiState,
    onClockInWithToken: (token: String) -> Unit,
    onClockOut: () -> Unit,
    onRefresh: () -> Unit,
) {
    LaunchedEffect(Unit) { onRefresh() }

    val context = LocalContext.current
    val portalRole = state.user?.portalRole().orEmpty()
    val isAdmin = portalRole in listOf("admin", "super_admin", "staff")
    val today = state.staffAttendanceToday
    val activeClockIn = state.clockedInAt?.takeIf { it.isNotBlank() }
        ?: today?.takeIf { it.clockInTime.isNotBlank() && it.clockOutTime.isBlank() }?.clockInTime
    val isClockedIn = !activeClockIn.isNullOrBlank()
    val defaultToken = state.user?.qr_code?.takeIf { it.isNotBlank() }
        ?: state.user?.staff_id?.takeIf { it.isNotBlank() }
        .orEmpty()
    var tokenInput by remember(defaultToken) { mutableStateOf(defaultToken) }
    var showScanner by remember { mutableStateOf(false) }
    var showFriendDialog by remember { mutableStateOf(false) }
    var friendTokenInput by remember { mutableStateOf("") }
    var cameraPermissionDenied by remember { mutableStateOf(false) }
    val dateLabel = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date())

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            cameraPermissionDenied = false
            showScanner = true
        } else {
            cameraPermissionDenied = true
        }
    }

    fun launchQrScanner() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            cameraPermissionDenied = false
            showScanner = true
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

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
            IconButton(
                onClick = onRefresh,
                modifier = Modifier.testTag("staff_attendance_refresh_button"),
            ) {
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
                ?: "Scan the school display QR code or enter your Staff ID token.",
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
                        onClick = { launchQrScanner() },
                        enabled = !state.isClockingInOut,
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
                            if (state.isClockingInOut) "Clocking in..." else "Scan QR code to clock in",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    if (cameraPermissionDenied) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SoftRed.copy(alpha = 0.1f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                "Camera permission is required to scan QR codes. Enable Camera in Android App Settings, or enter the code manually below.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SoftRed,
                                modifier = Modifier.padding(10.dp),
                            )
                        }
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("staff_clock_out_button"),
                    ) {
                        Text(
                            if (state.isClockingInOut) "Clocking out..." else "Clock out",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }

                // Clock in for a friend feature button for staff and school admin
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 4.dp))
                OutlinedButton(
                    onClick = { showFriendDialog = true },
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

    if (showScanner) {
        QrScannerDialog(
            onDismiss = { showScanner = false },
            onQrDetected = { rawCode ->
                showScanner = false
                val trimmed = rawCode.trim()
                if (trimmed.isNotEmpty()) {
                    tokenInput = trimmed
                    onClockInWithToken(trimmed)
                }
            },
        )
    }

    if (showFriendDialog) {
        AlertDialog(
            onDismissRequest = { showFriendDialog = false },
            title = { Text("Clock in for a colleague", style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Enter your colleague's Staff ID or attendance token to clock them in for today.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedTextField(
                        value = friendTokenInput,
                        onValueChange = { friendTokenInput = it },
                        label = { Text("Colleague Staff ID / Token") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("staff_friend_token_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val token = friendTokenInput.trim()
                        if (token.isNotBlank()) {
                            showFriendDialog = false
                            friendTokenInput = ""
                            onClockInWithToken(token)
                        }
                    },
                    enabled = friendTokenInput.isNotBlank() && !state.isClockingInOut,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MidnightNavy, contentColor = PureWhite),
                    modifier = Modifier.testTag("staff_friend_submit_button"),
                ) {
                    Text("Clock in colleague")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFriendDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun QrScannerDialog(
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Scan attendance QR",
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
                        text = errorText
                            ?: "Align the school attendance QR code inside the frame. It will clock you in automatically.",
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
