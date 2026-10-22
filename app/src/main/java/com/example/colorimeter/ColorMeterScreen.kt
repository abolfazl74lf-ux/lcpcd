package com.example.colorimeter

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.colorimeter.export.ColorExporter
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColorMeterScreen(
    onBack: () -> Unit,
    captureTarget: String? = null,
    onColorSelected: ((hex: String, target: String) -> Unit)? = null,
    viewModel: ColorMeterViewModel = viewModel()
) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    var selectedTabIndex by remember { mutableIntStateOf(preferences.inputMode.tabIndex) }

    LaunchedEffect(preferences.inputMode) {
        selectedTabIndex = preferences.inputMode.tabIndex
    }

    var isPaused by remember { mutableStateOf(false) }
    var colorResult by remember { mutableStateOf<ColorAnalysisResult?>(null) }
    val activeRoi by viewModel.activeRoi.collectAsStateWithLifecycle()
    val calibration by viewModel.calibrationSettings.collectAsStateWithLifecycle()
    val sampleCounter by viewModel.sampleCounter.collectAsStateWithLifecycle()
    var showCalibrationScreen by remember { mutableStateOf(false) }

    // Bitmap Providers & Cropping State
    var cameraBitmapProvider by remember { mutableStateOf<(() -> Bitmap?)?>(null) }
    var pendingCropBitmap by remember { mutableStateOf<Bitmap?>(null) }

    // Image Mode State
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var loadedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    // Viewport Size Tracking
    var viewportWidth by remember { mutableFloatStateOf(0f) }
    var viewportHeight by remember { mutableFloatStateOf(0f) }

    val context = LocalContext.current

    val savedMeasurements by viewModel.savedMeasurements.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()

    var showSaveDialog by remember { mutableStateOf(false) }
    var sampleTitle by remember { mutableStateOf("") }
    var showHistorySheet by remember { mutableStateOf(false) }

    // Image Picker Launcher
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            imageUri = uri
            val bmp = loadBitmapFromUri(context, uri)
            loadedBitmap = bmp
            zoomScale = 1f
            panOffset = Offset.Zero
            if (bmp != null && viewportWidth > 0f && viewportHeight > 0f) {
                val raw = BitmapRoiColorExtractor.extractColor(
                    bitmap = bmp,
                    roi = activeRoi,
                    viewportWidth = viewportWidth,
                    viewportHeight = viewportHeight,
                    zoomScale = 1f,
                    panOffset = Offset.Zero
                )
                if (raw != null) {
                    viewModel.updateLatestRawColor(raw)
                    colorResult = viewModel.applyNormalizationIfEnabled(raw)
                } else {
                    colorResult = null
                }
            }
        }
    }

    // Camera Permission State
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Re-apply software normalization whenever calibration settings or latestRawColor change
    val latestRaw by viewModel.latestRawColor.collectAsStateWithLifecycle()
    LaunchedEffect(calibration, latestRaw) {
        if (latestRaw != null) {
            colorResult = viewModel.applyNormalizationIfEnabled(latestRaw!!)
        }
    }

    // Re-extract color from bitmap when in image mode whenever parameters change
    LaunchedEffect(selectedTabIndex, loadedBitmap, activeRoi, zoomScale, panOffset, viewportWidth, viewportHeight, calibration) {
        if (selectedTabIndex == 1 && loadedBitmap != null && viewportWidth > 0f && viewportHeight > 0f) {
            val raw = BitmapRoiColorExtractor.extractColor(
                bitmap = loadedBitmap!!,
                roi = activeRoi,
                viewportWidth = viewportWidth,
                viewportHeight = viewportHeight,
                zoomScale = zoomScale,
                panOffset = panOffset
            )
            if (raw != null) {
                viewModel.updateLatestRawColor(raw)
                colorResult = viewModel.applyNormalizationIfEnabled(raw)
            }
        }
    }

    if (showCalibrationScreen) {
        CameraCalibrationScreen(
            onBack = { showCalibrationScreen = false },
            viewModel = viewModel
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Colorimeter & Extractor",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (captureTarget != null && colorResult != null) {
                        Button(
                            onClick = {
                                onColorSelected?.invoke(colorResult!!.hex, captureTarget)
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("select_color_for_target_button")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (captureTarget == "reference") "Use as Reference" else "Use as Sample",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    val shareText = colorResult?.let { res ->
                        "Color Analysis\nHEX: ${res.hex}\nRGB: (${res.rgb.first}, ${res.rgb.second}, ${res.rgb.third})\nHSV: (${res.hsv.first.toInt()}°, ${res.hsv.second.toInt()}%, ${res.hsv.third.toInt()}%)\nCMYK: (${res.cmyk.first}%, ${res.cmyk.second}%, ${res.cmyk.third}%, ${res.cmyk.fourth}%)"
                    } ?: "Colorimeter & Extractor"

                    IconButton(
                        onClick = {
                            val sendIntent = android.content.Intent().apply {
                                action = android.content.Intent.ACTION_SEND
                                putExtra(android.content.Intent.EXTRA_TEXT, shareText)
                                type = "text/plain"
                            }
                            val shareIntent = android.content.Intent.createChooser(sendIntent, "Share Color Analysis")
                            context.startActivity(shareIntent)
                        },
                        modifier = Modifier.testTag("share_color_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share"
                        )
                    }

                    IconButton(
                        onClick = { showCalibrationScreen = true },
                        modifier = Modifier.testTag("camera_calibration_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Main Viewport Area (Camera preview or Image viewport)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onSizeChanged { size ->
                        viewportWidth = size.width.toFloat()
                        viewportHeight = size.height.toFloat()
                    }
            ) {
                // Layer 1: Viewport Content
                if (selectedTabIndex == 0) {
                    // Live Camera Mode
                    if (hasCameraPermission) {
                        LiveCameraView(
                            isPaused = isPaused,
                            activeRoi = activeRoi,
                            viewportWidth = viewportWidth,
                            viewportHeight = viewportHeight,
                            calibration = calibration,
                            preferences = preferences,
                            onBitmapProvider = { provider ->
                                cameraBitmapProvider = provider
                            },
                            onColorExtracted = { result ->
                                if (!isPaused) {
                                    viewModel.updateLatestRawColor(result)
                                    colorResult = viewModel.applyNormalizationIfEnabled(result)
                                }
                            }
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(24.dp)
                            ) {
                                Text(
                                    "Camera permission is required to analyze colors in real time.",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                                    Text("Grant Camera Permission")
                                }
                            }
                        }
                    }
                } else {
                    // From Image Mode
                    ImageColorView(
                        bitmap = loadedBitmap,
                        zoomScale = zoomScale,
                        panOffset = panOffset,
                        onZoomChange = { zoomScale = it },
                        onPanChange = { panOffset = it },
                        onOpenGallery = { galleryLauncher.launch("image/*") },
                        onChangeImage = { galleryLauncher.launch("image/*") }
                    )
                }

                // Layer 2: Interactive Reticle Overlay (Active when Camera is live OR when Image is loaded)
                val showReticle = (selectedTabIndex == 0 && hasCameraPermission) ||
                        (selectedTabIndex == 1 && loadedBitmap != null)

                if (showReticle) {
                    val activeBitmap = if (selectedTabIndex == 0) {
                        cameraBitmapProvider?.invoke()
                    } else {
                        loadedBitmap
                    }

                    InteractiveRoiOverlay(
                        roi = activeRoi,
                        onRoiUpdated = { newRoi ->
                            viewModel.updateRoi(newRoi)
                            if (selectedTabIndex == 1 && loadedBitmap != null && viewportWidth > 0f && viewportHeight > 0f) {
                                val raw = BitmapRoiColorExtractor.extractColor(
                                    bitmap = loadedBitmap!!,
                                    roi = newRoi,
                                    viewportWidth = viewportWidth,
                                    viewportHeight = viewportHeight,
                                    zoomScale = zoomScale,
                                    panOffset = panOffset
                                )
                                if (raw != null) {
                                    viewModel.updateLatestRawColor(raw)
                                    colorResult = viewModel.applyNormalizationIfEnabled(raw)
                                }
                            }
                        },
                        bitmap = activeBitmap,
                        contentScaleMode = if (selectedTabIndex == 0) ContentScaleMode.CROP else ContentScaleMode.FIT,
                        zoomScale = if (selectedTabIndex == 0) 1f else zoomScale,
                        panOffset = if (selectedTabIndex == 0) Offset.Zero else panOffset,
                        currentColor = colorResult?.color,
                        currentHex = colorResult?.hex
                    )
                }

                // Layer 3: Floating UI Controls (Placed AFTER Reticle Overlay to receive touch events first)
                // 3a. Top Floating ROI Toolbar
                TopFloatingRoiControls(
                    roi = activeRoi,
                    onRoiUpdated = { newRoi ->
                        viewModel.updateRoi(newRoi)
                        if (selectedTabIndex == 1 && loadedBitmap != null && viewportWidth > 0f && viewportHeight > 0f) {
                            val raw = BitmapRoiColorExtractor.extractColor(
                                bitmap = loadedBitmap!!,
                                roi = newRoi,
                                viewportWidth = viewportWidth,
                                viewportHeight = viewportHeight,
                                zoomScale = zoomScale,
                                panOffset = panOffset
                            )
                            if (raw != null) {
                                viewModel.updateLatestRawColor(raw)
                                colorResult = viewModel.applyNormalizationIfEnabled(raw)
                            }
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp, start = 12.dp, end = 12.dp)
                        .zIndex(2f)
                )

                // 3b. Floating Camera Quick Actions & Pause/Resume FAB (Rendered on top of camera preview)
                if (selectedTabIndex == 0 && hasCameraPermission) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp)
                            .zIndex(2f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalIconButton(
                            onClick = { viewModel.toggleTorch() },
                            modifier = Modifier.testTag("toggle_torch_button")
                        ) {
                            Icon(
                                imageVector = if (preferences.torchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                                contentDescription = if (preferences.torchEnabled) "Turn off torch" else "Turn on torch",
                                tint = if (preferences.torchEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalIconButton(
                            onClick = { viewModel.toggleCameraFacing() },
                            modifier = Modifier.testTag("flip_camera_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Cameraswitch,
                                contentDescription = "Switch front/rear camera"
                            )
                        }
                    }

                    FloatingActionButton(
                        onClick = { isPaused = !isPaused },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(16.dp)
                            .zIndex(2f)
                            .testTag("freeze_fab"),
                        containerColor = if (isPaused) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer,
                        contentColor = if (isPaused) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer
                    ) {
                        Icon(
                            imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = if (isPaused) "Resume" else "Freeze"
                        )
                    }
                }
            }

            // Bottom Color Controls Panel (Mode Switcher + Dominant Swatch + HEX/RGB/HSV/CMYK cards + Save)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            ColorMetricsPanel(
                result = colorResult,
                selectedMode = selectedTabIndex,
                onModeSelected = { mode ->
                    selectedTabIndex = mode
                    viewModel.updateInputMode(if (mode == 0) ColorimeterInputMode.LIVE_CAMERA else ColorimeterInputMode.FROM_IMAGE)
                    if (mode == 0) {
                        isPaused = false
                    }
                },
                onOpenGallery = {
                    galleryLauncher.launch("image/*")
                },
                isImageLoaded = loadedBitmap != null,
                onSaveClick = {
                    val sourceBitmap = if (selectedTabIndex == 0) {
                        cameraBitmapProvider?.invoke()
                    } else {
                        loadedBitmap
                    }

                    if (sourceBitmap != null && viewportWidth > 0f && viewportHeight > 0f) {
                        val (bmpCenter, sampleSizePx) = SampleImageManager.calculateCropCoordinates(
                            roi = activeRoi,
                            bitmap = sourceBitmap,
                            viewportWidth = viewportWidth,
                            viewportHeight = viewportHeight,
                            isCameraMode = (selectedTabIndex == 0),
                            zoomScale = zoomScale,
                            panOffset = panOffset
                        )
                        pendingCropBitmap = SampleImageManager.cropSampleArea(
                            originalBitmap = sourceBitmap,
                            center = bmpCenter,
                            sampleSizePx = sampleSizePx
                        )
                    } else {
                        pendingCropBitmap = null
                    }

                    sampleTitle = "Sample $sampleCounter"
                    showSaveDialog = true
                },
                savedCount = savedMeasurements.size,
                onHistoryClick = { showHistorySheet = true }
            )
        }
    }

    if (showSaveDialog && colorResult != null) {
        val currentResult = colorResult!!
        AlertDialog(
            onDismissRequest = {
                showSaveDialog = false
                pendingCropBitmap = null
            },
            title = { Text("Save Measurement") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (pendingCropBitmap != null) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                            ) {
                                Image(
                                    bitmap = pendingCropBitmap!!.asImageBitmap(),
                                    contentDescription = "Cropped Sample Preview",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(16.dp)
                                        .clip(RoundedCornerShape(topStart = 4.dp)),
                                    color = currentResult.color
                                ) {}
                            }
                        } else {
                            Surface(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                color = currentResult.color,
                                shadowElevation = 2.dp,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {}
                        }
                        Column {
                            Text(
                                text = currentResult.hex,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = "RGB(${currentResult.rgb.first}, ${currentResult.rgb.second}, ${currentResult.rgb.third})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "File: sample_$sampleCounter.jpg",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    OutlinedTextField(
                        value = sampleTitle,
                        onValueChange = { sampleTitle = it },
                        label = { Text("Sample Name") },
                        placeholder = { Text("e.g. Sample $sampleCounter") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sample_name_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val finalTitle = sampleTitle.trim().ifBlank { "Sample $sampleCounter" }
                        val savedFileName = viewModel.saveMeasurement(
                            sampleName = finalTitle,
                            result = currentResult,
                            croppedBitmap = pendingCropBitmap
                        )
                        sampleTitle = ""
                        pendingCropBitmap = null
                        showSaveDialog = false
                        Toast.makeText(context, "Saved measurement \"$finalTitle\" ($savedFileName)", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.testTag("confirm_save_button")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showSaveDialog = false
                    pendingCropBitmap = null
                }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showHistorySheet) {
        SavedColorMeasurementsSheet(
            measurements = savedMeasurements,
            onDismiss = { showHistorySheet = false },
            onDelete = { id -> viewModel.deleteMeasurement(id) },
            onClearAll = { viewModel.clearAllMeasurements() }
        )
    }
}

private fun loadBitmapFromUri(context: Context, uri: Uri): Bitmap? {
    return try {
        val loaded = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.isMutableRequired = true
            }
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
        loaded.copy(Bitmap.Config.ARGB_8888, true)
    } catch (e: Exception) {
        null
    }
}

// Alias for screen naming consistency
@Composable
fun ColorimeterScreen(
    onBack: () -> Unit,
    captureTarget: String? = null,
    onColorSelected: ((hex: String, target: String) -> Unit)? = null
) = ColorMeterScreen(onBack = onBack, captureTarget = captureTarget, onColorSelected = onColorSelected)
