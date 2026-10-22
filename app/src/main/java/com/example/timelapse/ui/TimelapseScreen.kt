package com.example.timelapse.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import com.example.timelapse.camera.CameraFocusHelper
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.timelapse.model.TimelapseSession
import com.example.timelapse.ui.components.ActiveSessionCard
import com.example.timelapse.ui.components.BatteryOptimizationCard
import com.example.timelapse.ui.components.ConfigPanel
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val CyanPrimary = Color(0xFF0284C7)
private val GreenActive = Color(0xFF10B981)
private val AmberAccent = Color(0xFFF59E0B)
private val RedDanger = Color(0xFFEF4444)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelapseScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TimelapseViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val activeSession by viewModel.activeSession.collectAsStateWithLifecycle()
    val isServiceRunning by viewModel.isServiceRunning.collectAsStateWithLifecycle()
    val config by viewModel.config.collectAsStateWithLifecycle()
    val pastSessions by viewModel.pastSessions.collectAsStateWithLifecycle()
    val isBatteryOptimizationIgnored by viewModel.isBatteryOptimizationIgnored.collectAsStateWithLifecycle()
    val canScheduleExactAlarms by viewModel.canScheduleExactAlarms.collectAsStateWithLifecycle()
    val isBlackoutMode by viewModel.isBlackoutMode.collectAsStateWithLifecycle()
    val stitchingStatusMessage by viewModel.stitchingStatusMessage.collectAsStateWithLifecycle()
    val interruptedSession by viewModel.interruptedSession.collectAsStateWithLifecycle()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    var showFramingPreview by remember { mutableStateOf(false) }
    var manualFocusDistance by remember { mutableStateOf(0.5f) }
    var selectedFps by remember { mutableIntStateOf(30) }
    var enableTimestampOverlay by remember { mutableStateOf(true) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var sessionToDelete by remember { mutableStateOf<TimelapseSession?>(null) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) {
            Toast.makeText(context, "Camera permission is required for time-lapse capture", Toast.LENGTH_SHORT).show()
        }
    }

    val batterySettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.checkSystemSettings()
    }

    val exactAlarmSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.checkSystemSettings()
    }

    // Auto-refresh past sessions and system settings when screen resumes or becomes active
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.checkSystemSettings()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.checkSystemSettings()
        viewModel.loadPastSessions()
        viewModel.checkInterruptedSession()
        if (!hasCameraPermission) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasNotificationPermission = ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasNotificationPermission) {
                // Background notifications help keep service persistent
            }
        }
    }

    // OLED Blackout Screen Mode: full-screen black canvas to prevent burn-in & conserve battery on bench
    if (isBlackoutMode) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    viewModel.toggleBlackoutMode()
                }
                .testTag("timelapse_blackout_overlay"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(32.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(GreenActive.copy(alpha = 0.7f))
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "ChronoLens Active (Headless)",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${activeSession?.capturedCount ?: 0} frames captured",
                    color = Color.White.copy(alpha = 0.35f),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(28.dp))
                Text(
                    text = "Tap anywhere to exit blackout",
                    color = Color.White.copy(alpha = 0.25f),
                    fontSize = 11.sp
                )
            }
        }
        return
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "ChronoLens Time-Lapse",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isServiceRunning) "Status: Recording Headless" else "Status: Ready for Capture",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isServiceRunning) GreenActive else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("timelapse_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Navigate Back"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.loadPastSessions() },
                        modifier = Modifier.testTag("refresh_sessions_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh Sessions")
                    }
                    IconButton(
                        onClick = { showInfoDialog = true },
                        modifier = Modifier.testTag("timelapse_info_button")
                    ) {
                        Icon(Icons.Default.Info, contentDescription = "How it Works")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp)
        ) {
            // Camera Permission Notice
            if (!hasCameraPermission) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Camera Permission Required",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "ChronoLens requires camera access to capture time-lapse frames in the background.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) {
                                Text("Grant Permission")
                            }
                        }
                    }
                }
            }

            // Background Reliability & Battery Card (hidden when already exempted from battery optimization)
            if (!isBatteryOptimizationIgnored) {
                item {
                    BatteryOptimizationCard(
                        isIgnored = isBatteryOptimizationIgnored,
                        canScheduleExactAlarms = canScheduleExactAlarms,
                        onRequestIgnoreBattery = {
                            try {
                                batterySettingsLauncher.launch(viewModel.createRequestBatteryOptimizationIntent())
                            } catch (e: ActivityNotFoundException) {
                                try {
                                    batterySettingsLauncher.launch(viewModel.createFallbackBatteryOptimizationIntent())
                                } catch (fallbackEx: Exception) {
                                    Toast.makeText(context, "Could not open battery settings", Toast.LENGTH_SHORT).show()
                                }
                            } catch (e: Exception) {
                                try {
                                    batterySettingsLauncher.launch(viewModel.createFallbackBatteryOptimizationIntent())
                                } catch (fallbackEx: Exception) {
                                    Toast.makeText(context, "Could not open battery settings: ${e.message}", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        onRequestExactAlarms = {
                            try {
                                exactAlarmSettingsLauncher.launch(viewModel.createRequestExactAlarmIntent())
                            } catch (e: Exception) {
                                Toast.makeText(context, "Could not open alarm settings", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                }
            }

            // Stitching Status Banner
            if (stitchingStatusMessage != null) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = CyanPrimary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = stitchingStatusMessage ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Active Session Card OR Config Setup Panel
            if (isServiceRunning && activeSession != null) {
                item {
                    ActiveSessionCard(
                        session = activeSession!!,
                        onStopSession = { viewModel.stopTimelapseSession() },
                        onStitchVideo = { viewModel.stitchVideoForSession(activeSession!!, selectedFps) },
                        onToggleBlackout = { viewModel.toggleBlackoutMode() }
                    )
                }
            } else {
                // Live Viewfinder / Framing Preview Box (Optional framing check)
                item {
                    var previewCamera by remember { mutableStateOf<Camera?>(null) }

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Videocam,
                                    contentDescription = null,
                                    tint = CyanPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Lab Bench Framing Preview",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                Switch(
                                    checked = showFramingPreview,
                                    onCheckedChange = { showFramingPreview = it },
                                    modifier = Modifier.testTag("framing_preview_switch")
                                )
                            }

                            if (showFramingPreview && hasCameraPermission) {
                                Spacer(modifier = Modifier.height(12.dp))

                                LaunchedEffect(manualFocusDistance, previewCamera) {
                                    previewCamera?.let { cam ->
                                        CameraFocusHelper.applyManualFocusDistance(
                                            cameraControl = cam.cameraControl,
                                            cameraInfo = cam.cameraInfo,
                                            normalizedFocusDistance = manualFocusDistance
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(220.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.Black)
                                ) {
                                    key(config.lensFacing) {
                                        AndroidView(
                                            factory = { ctx ->
                                                val previewView = PreviewView(ctx).apply {
                                                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                                                }
                                                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                                                cameraProviderFuture.addListener({
                                                    val cameraProvider = cameraProviderFuture.get()
                                                    val preview = Preview.Builder().build().also {
                                                        it.setSurfaceProvider(previewView.surfaceProvider)
                                                    }
                                                    val cameraSelector = CameraSelector.Builder()
                                                        .requireLensFacing(config.lensFacing)
                                                        .build()
                                                    try {
                                                        cameraProvider.unbindAll()
                                                        val cam = cameraProvider.bindToLifecycle(lifecycleOwner, cameraSelector, preview)
                                                        previewCamera = cam
                                                        CameraFocusHelper.applyManualFocusDistance(
                                                            cameraControl = cam.cameraControl,
                                                            cameraInfo = cam.cameraInfo,
                                                            normalizedFocusDistance = manualFocusDistance
                                                        )
                                                    } catch (e: Exception) {
                                                        e.printStackTrace()
                                                    }
                                                }, ContextCompat.getMainExecutor(ctx))
                                                previewView
                                            },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Position your tripod or phone mount. Framing unbinds automatically when time-lapse starts.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Manual Focus Slider under the Viewfinder
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("manual_focus_section")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.CenterFocusStrong,
                                            contentDescription = null,
                                            tint = CyanPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Manual Focus Distance",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Text(
                                        text = "${(manualFocusDistance * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        color = CyanPrimary
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Infinity",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Slider(
                                        value = manualFocusDistance,
                                        onValueChange = { newValue ->
                                            manualFocusDistance = newValue
                                            previewCamera?.let { cam ->
                                                CameraFocusHelper.applyManualFocusDistance(
                                                    cameraControl = cam.cameraControl,
                                                    cameraInfo = cam.cameraInfo,
                                                    normalizedFocusDistance = newValue
                                                )
                                            }
                                        },
                                        valueRange = 0.0f..1.0f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = CyanPrimary,
                                            activeTrackColor = CyanPrimary
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("manual_focus_slider")
                                    )
                                    Text(
                                        text = "Macro",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Configuration Panel
                item {
                    ConfigPanel(
                        config = config,
                        selectedFps = selectedFps,
                        onFpsSelected = { fps ->
                            selectedFps = fps
                            viewModel.updateOutputFps(fps)
                        },
                        enableTimestampOverlay = enableTimestampOverlay,
                        onTimestampOverlayChanged = { enabled ->
                            enableTimestampOverlay = enabled
                            viewModel.setTimestampOverlayEnabled(enabled)
                        },
                        onIntervalSelected = { viewModel.updateInterval(it) },
                        onDurationSelected = { viewModel.updateDuration(it) },
                        onTitleChanged = { viewModel.updateTitle(it) },
                        onToggleLens = { viewModel.toggleLensFacing() },
                        onToggleFlash = { viewModel.toggleFlash() },
                        onStartSession = {
                            if (!hasCameraPermission) {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                return@ConfigPanel
                            }
                            showFramingPreview = false
                            // Pass selectedFps and enableTimestampOverlay to the background service payload.
                            // Inside HeadlessCameraManager's ImageCapture.OnImageSavedCallback,
                            // stampTimeOnBitmap(capturedBitmap, System.currentTimeMillis()) is called
                            // when enableTimestampOverlay is true before saving the frame for stitching.
                            viewModel.startTimelapseSession(
                                outputFps = selectedFps,
                                enableTimestampOverlay = enableTimestampOverlay
                            )
                        }
                    )
                }
            }

            // Past Time-Lapse Sessions Header
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Folder,
                        contentDescription = null,
                        tint = AmberAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Saved Time-Lapses (${pastSessions.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (pastSessions.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No past sessions yet",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Captured frames and stitched MP4 videos will be saved here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            } else {
                items(pastSessions, key = { it.id }) { session ->
                    PastSessionItem(
                        session = session,
                        selectedFps = selectedFps,
                        onStitchVideo = { viewModel.stitchVideoForSession(session, selectedFps) },
                        onDeleteSession = { sessionToDelete = session },
                        onPlayVideo = { videoPath ->
                            playVideoFile(context, File(videoPath))
                        },
                        onShareVideo = { videoPath ->
                            shareVideoFile(context, File(videoPath))
                        }
                    )
                }
            }
        }
    }

    // Crash & Shutdown Recovery Dialog
    if (interruptedSession != null) {
        val session = interruptedSession!!
        AlertDialog(
            onDismissRequest = { /* Require explicit action from user */ },
            icon = {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = AmberAccent,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = "Interrupted Session Found",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "An interrupted time-lapse session was found from \"${session.title}\".",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "The device may have rebooted, shut down, or the app process was terminated. We successfully preserved all ${session.actualFileCount} captured photos on persistent storage.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Would you like to stitch the recovered photos into an MP4 video or discard them?",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.stitchRecoveredSession(session, selectedFps) },
                    colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                    modifier = Modifier.testTag("stitch_recovered_button")
                ) {
                    Icon(Icons.Default.Movie, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Stitch Recovered Photos")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { viewModel.discardRecoveredSession(session) },
                    modifier = Modifier.testTag("discard_recovered_button")
                ) {
                    Text("Discard", color = RedDanger)
                }
            }
        )
    }

    // Delete Confirmation Dialog
    if (sessionToDelete != null) {
        val target = sessionToDelete!!
        AlertDialog(
            onDismissRequest = { sessionToDelete = null },
            title = { Text("Delete Time-Lapse?") },
            text = { Text("Permanently delete \"${target.title}\" and all ${target.capturedCount} captured images?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteSession(target)
                        sessionToDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = RedDanger)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { sessionToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Info Dialog
    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            title = { Text("About ChronoLens") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "ChronoLens is an industrial background time-lapse camera designed for laboratory incubations, crystal growth, and overnight reactions.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "• Headless CameraX: Releases camera sensor between intervals to conserve battery and avoid heat.\n" +
                                "• Exact AlarmManager: Wakes CPU exactly at configured intervals even under Android Doze.\n" +
                                "• Screen-Off Safe: You can lock the device or switch to other apps.\n" +
                                "• Offline MP4 Stitcher: Uses native hardware-accelerated MediaCodec to render high-resolution 30fps videos on-device.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showInfoDialog = false }) {
                    Text("Got It")
                }
            }
        )
    }
}

@Composable
private fun PastSessionItem(
    session: TimelapseSession,
    selectedFps: Int,
    onStitchVideo: () -> Unit,
    onDeleteSession: () -> Unit,
    onPlayVideo: (String) -> Unit,
    onShareVideo: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val dateStr = remember(session.createdAt) {
        val sdf = SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.getDefault())
        sdf.format(Date(session.createdAt))
    }

    val hasVideo = session.videoPath != null && File(session.videoPath).exists()

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("past_session_${session.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Thumbnail
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    if (session.lastCapturedImagePath != null && File(session.lastCapturedImagePath).exists()) {
                        AsyncImage(
                            model = File(session.lastCapturedImagePath),
                            contentDescription = "Session thumbnail",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Image,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = session.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = dateStr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${session.capturedCount} photos • ${String.format(Locale.US, "%.1fs video", session.capturedCount.toFloat() / selectedFps.toFloat())}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = CyanPrimary
                    )
                }

                IconButton(onClick = onDeleteSession) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete Session",
                        tint = MaterialTheme.colorScheme.outline
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Video actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (hasVideo) {
                    Button(
                        onClick = { onPlayVideo(session.videoPath!!) },
                        colors = ButtonDefaults.buttonColors(containerColor = CyanPrimary),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Play MP4", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { onShareVideo(session.videoPath!!) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Share", fontSize = 12.sp)
                    }
                } else {
                    OutlinedButton(
                        onClick = onStitchVideo,
                        enabled = session.capturedCount >= 2,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Movie, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (session.capturedCount >= 2) "Stitch into ${selectedFps}fps MP4" else "Not enough frames (<2)",
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

private fun getFileProviderUri(context: Context, file: File): Uri {
    return try {
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    } catch (e: Exception) {
        FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
    }
}

private fun playVideoFile(context: Context, videoFile: File) {
    try {
        val videoUri = getFileProviderUri(context, videoFile)
        val playIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(videoUri, "video/mp4")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(playIntent, "Play Time-Lapse Video").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "No video player found", Toast.LENGTH_SHORT).show()
    } catch (e: Exception) {
        Toast.makeText(context, "No video player available: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

private fun shareVideoFile(context: Context, videoFile: File) {
    try {
        val videoUri = getFileProviderUri(context, videoFile)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, videoUri)
            putExtra(Intent.EXTRA_SUBJECT, "ChronoLens Time-Lapse: ${videoFile.name}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Share Time-Lapse Video").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "No sharing app found", Toast.LENGTH_SHORT).show()
    } catch (e: Exception) {
        Toast.makeText(context, "Could not share video: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

/**
 * Stamps the real-world timestamp (HH:mm) onto the bottom-right corner of [originalBitmap]
 * using a native Android Canvas with both a black stroke/shadow and bold white text
 * so the watermark remains clearly legible over light or dark laboratory backgrounds.
 *
 * Called inside the camera capture callback (`HeadlessCameraManager.captureHeadlessPhoto`)
 * right before saving each frame to disk when `enableTimestampOverlay` is enabled.
 */
fun stampTimeOnBitmap(originalBitmap: Bitmap, timeInMillis: Long): Bitmap {
    val mutableBitmap = originalBitmap.copy(Bitmap.Config.ARGB_8888, true)
    val timeString = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timeInMillis))

    val canvas = android.graphics.Canvas(mutableBitmap)
    val dynamicTextSize = (mutableBitmap.height * 0.05f).coerceAtLeast(16f)
    val margin = (mutableBitmap.height * 0.03f).coerceAtLeast(12f)

    // Black stroke outline so timestamp is legible over bright backgrounds
    val strokePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.BLACK
        textSize = dynamicTextSize
        typeface = android.graphics.Typeface.create(
            android.graphics.Typeface.MONOSPACE,
            android.graphics.Typeface.BOLD
        )
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = (dynamicTextSize * 0.15f).coerceAtLeast(3f)
        strokeJoin = android.graphics.Paint.Join.ROUND
        textAlign = android.graphics.Paint.Align.RIGHT
    }

    // White bold fill with drop shadow so timestamp stands out over dark backgrounds
    val fillPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = dynamicTextSize
        typeface = android.graphics.Typeface.create(
            android.graphics.Typeface.MONOSPACE,
            android.graphics.Typeface.BOLD
        )
        style = android.graphics.Paint.Style.FILL
        textAlign = android.graphics.Paint.Align.RIGHT
        setShadowLayer(4f, 2f, 2f, android.graphics.Color.BLACK)
    }

    val x = mutableBitmap.width - margin
    val y = mutableBitmap.height - margin
    canvas.drawText(timeString, x, y, strokePaint)
    canvas.drawText(timeString, x, y, fillPaint)

    return mutableBitmap
}

