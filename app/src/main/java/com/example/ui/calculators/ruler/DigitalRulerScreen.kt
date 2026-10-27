package com.example.ui.calculators.ruler

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import java.util.Locale
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.components.MeasurementCanvasView
import com.example.ui.components.MeasurementMode
import com.example.ui.utils.ShareUtils
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DigitalRulerScreen(
    onBack: () -> Unit,
    initialAutoMeasure: Boolean = false
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()

    val xdpi = context.resources.displayMetrics.xdpi
    fun pxToMm(px: Float): Float = (px / xdpi) * 25.4f
    fun pxAreaToMm2(pxArea: Float): Float = pxArea * ((25.4f / xdpi) * (25.4f / xdpi))

    var selectedMode by remember { mutableStateOf(MeasurementMode.LINE) }
    var currentLengthMm by remember { mutableStateOf<Float?>(null) }
    var currentAreaMm2 by remember { mutableStateOf<Float?>(null) }
    var resetMaskTrigger by remember { mutableIntStateOf(0) }

    var backgroundImageBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    val isImageLoaded = backgroundImageBitmap != null
    var canvasViewSize by remember { mutableStateOf(IntSize.Zero) }
    var customPixelsPerMm by remember { mutableStateOf<Float?>(null) }
    var showCalibrationDialog by remember { mutableStateOf(false) }
    var pendingCalibrationPixelDistance by remember { mutableStateOf(0f) }
    var calibrationInputValue by remember { mutableStateOf("") }

    var isAxisLocked by remember { mutableStateOf(false) }
    var isShiftModifierActive by remember { mutableStateOf(false) }
    var imageRotation by remember { mutableFloatStateOf(0f) }
    var selectedUnit by remember { mutableStateOf("nm") }

    // Particle detection and interactive tuning state
    var detectedParticles by remember { mutableStateOf<List<ParticleRecord>>(emptyList()) }
    var showParticleOverlay by remember { mutableStateOf(false) }
    var isAnalyzingParticles by remember { mutableStateOf(false) }
    var showParticleSummaryDialog by remember { mutableStateOf(false) }
    var showCalibrationRequiredDialog by remember { mutableStateOf(false) }
    var pendingCsvExport by remember { mutableStateOf("") }

    var tuningParams by remember {
        mutableStateOf(
            ParticleDetectionParams(
                minRadiusPx = 6f,
                maxRadiusPx = 55f,
                darknessThreshold = 128,
                separationFactor = 0.72f,
                circularityThreshold = 0.45f
            )
        )
    }
    var isTuningPanelExpanded by remember { mutableStateOf(initialAutoMeasure) }
    var isTouchFixActive by remember { mutableStateOf(true) }
    var isLassoModeActive by remember { mutableStateOf(false) }
    val lassoScreenPoints = remember { mutableStateListOf<Offset>() }

    fun loadSampleTemCluster() {
        val sampleBmp = ParticleAnalyzer.generateSampleTemBitmap()
        val otsu = ParticleAnalyzer.computeOtsuThreshold(sampleBmp)
        backgroundImageBitmap = sampleBmp
        customPixelsPerMm = 2.0f // 2 px per nm -> ~20-25 nm nanoparticles
        selectedUnit = "nm"
        tuningParams = tuningParams.copy(
            minRadiusPx = 6f,
            maxRadiusPx = 50f,
            darknessThreshold = otsu
        )
        showParticleOverlay = true
        isTuningPanelExpanded = true
        isTouchFixActive = true
    }

    LaunchedEffect(initialAutoMeasure) {
        if (initialAutoMeasure && backgroundImageBitmap == null) {
            loadSampleTemCluster()
        }
    }

    // Real-time re-detection whenever tuning sliders change while Auto Measure / Overlay is active
    LaunchedEffect(tuningParams, backgroundImageBitmap, customPixelsPerMm, showParticleOverlay) {
        val bmp = backgroundImageBitmap
        val ppu = customPixelsPerMm
        if (showParticleOverlay && bmp != null && ppu != null && ppu > 0f) {
            isAnalyzingParticles = true
            val autoResults = ParticleAnalyzer.autoDetectParticles(
                bitmap = bmp,
                pixelsPerUnit = ppu,
                params = tuningParams
            )
            val manualAdditions = detectedParticles.filter { it.isManual }.map { manual ->
                val areaNm2 = manual.areaPx.toDouble() / (ppu.toDouble() * ppu.toDouble())
                val diameterNm = (2.0 * sqrt(areaNm2 / PI)).toFloat()
                manual.copy(diameterRealWorld = diameterNm)
            }
            detectedParticles = autoResults + manualAdditions
            isAnalyzingParticles = false
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                try {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (e: Exception) {}

                val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                val argbBmp = bitmap.copy(android.graphics.Bitmap.Config.ARGB_8888, true)
                backgroundImageBitmap = argbBmp
                val otsu = ParticleAnalyzer.computeOtsuThreshold(argbBmp)
                tuningParams = tuningParams.copy(darknessThreshold = otsu)
                selectedMode = MeasurementMode.CALIBRATE
                // Reset particles for new image
                detectedParticles = emptyList()
                showParticleOverlay = false
            }
        }
    )

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        uri?.let { targetUri ->
            try {
                context.contentResolver.openOutputStream(targetUri)?.use { output ->
                    output.write(pendingCsvExport.toByteArray())
                }
                Toast.makeText(context, "CSV exported successfully", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Export failed: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun runAutoMeasure(showSummaryOnComplete: Boolean = true) {
        if (backgroundImageBitmap == null) {
            Toast.makeText(context, "Please load a TEM/SEM image", Toast.LENGTH_SHORT).show()
            return
        }
        val pixelsPerUnit = customPixelsPerMm
        if (pixelsPerUnit == null || pixelsPerUnit <= 0f) {
            showCalibrationRequiredDialog = true
            return
        }
        coroutineScope.launch {
            isAnalyzingParticles = true
            val results = ParticleAnalyzer.autoDetectParticles(
                bitmap = backgroundImageBitmap!!,
                pixelsPerUnit = pixelsPerUnit,
                params = tuningParams
            )
            detectedParticles = results
            showParticleOverlay = true
            isTuningPanelExpanded = true
            isTouchFixActive = true
            isAnalyzingParticles = false
            if (showSummaryOnComplete && results.isNotEmpty()) {
                showParticleSummaryDialog = true
            }
        }
    }

    // Calibration Dialog
    if (showCalibrationDialog) {
        AlertDialog(
            onDismissRequest = { showCalibrationDialog = false },
            title = { Text("Calibrate Image Scale Bar") },
            text = {
                Column {
                    Text("Enter the real-world length of the line drawn along the scale bar:")
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = calibrationInputValue,
                        onValueChange = { calibrationInputValue = it },
                        label = { Text("Scale Bar Length") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(16.dp))
                    Text("Select Physical Unit:")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("nm", "μm", "mm", "cm").forEach { unit ->
                            FilterChip(
                                selected = selectedUnit == unit,
                                onClick = { selectedUnit = unit },
                                label = { Text(unit) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val inputtedNanometers = calibrationInputValue.toFloatOrNull()
                    if (inputtedNanometers != null && inputtedNanometers > 0f) {
                        val screenLineLength = pendingCalibrationPixelDistance
                        val bitmap = backgroundImageBitmap
                        val imageScaleRatio = if (bitmap != null && canvasViewSize.width > 0 && canvasViewSize.height > 0) {
                            calculateImageScaleRatio(
                                bitmapWidth = bitmap.width,
                                bitmapHeight = bitmap.height,
                                canvasWidth = canvasViewSize.width.toFloat(),
                                canvasHeight = canvasViewSize.height.toFloat(),
                                imageRotation = imageRotation
                            )
                        } else {
                            1f
                        }

                        val trueBitmapLineLength = screenLineLength * imageScaleRatio
                        val pxPerNm = trueBitmapLineLength / inputtedNanometers
                        customPixelsPerMm = pxPerNm

                        if (detectedParticles.isNotEmpty()) {
                            detectedParticles = detectedParticles.map { p ->
                                val areaNm2 = p.areaPx.toDouble() / (pxPerNm.toDouble() * pxPerNm.toDouble())
                                val diameterNm = (2.0 * sqrt(areaNm2 / PI)).toFloat()
                                p.copy(diameterRealWorld = diameterNm)
                            }
                        }

                        showCalibrationDialog = false
                        selectedMode = MeasurementMode.LINE
                        Toast.makeText(
                            context,
                            "Calibrated: ${"%.2f".format(pxPerNm)} px/$selectedUnit",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }) { Text("Set Calibration") }
            },
            dismissButton = {
                TextButton(onClick = { showCalibrationDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Calibration Required Dialog
    if (showCalibrationRequiredDialog) {
        AlertDialog(
            onDismissRequest = { showCalibrationRequiredDialog = false },
            icon = { Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Scale Bar Calibration Required") },
            text = {
                Text(
                    "To accurately measure physical diameters in $selectedUnit and separate touching clusters, use the 'Calibrate' tool first: draw a line along the image scale bar and specify its real physical value."
                )
            },
            confirmButton = {
                Button(onClick = {
                    showCalibrationRequiredDialog = false
                    selectedMode = MeasurementMode.CALIBRATE
                }) {
                    Text("Calibrate Now")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCalibrationRequiredDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Summary Statistics Dialog
    if (showParticleSummaryDialog && detectedParticles.isNotEmpty()) {
        val summary = remember(detectedParticles, selectedUnit, customPixelsPerMm) {
            ParticleAnalyzer.computeSummary(
                particles = detectedParticles,
                unit = selectedUnit,
                pixelsPerUnit = customPixelsPerMm ?: 1f
            )
        }

        AlertDialog(
            onDismissRequest = { showParticleSummaryDialog = false },
            icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Nanoparticle Analysis Summary") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Detected: ${summary.count} particles (${detectedParticles.count { it.isManual }} manual)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Mean Diameter: ${"%.2f".format(summary.meanDiameter)} ${summary.unit}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Std Deviation: ±${"%.2f".format(summary.stdDevDiameter)} ${summary.unit}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                            Text(
                                text = "Diameter Range: ${"%.2f".format(summary.minDiameter)} – ${"%.2f".format(summary.maxDiameter)} ${summary.unit}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }

                    Text(
                        text = "• Touching particles are automatically split via 2D Distance Transform & Peak Detection.\n• Tap 'Touch Fix' below to add missing particles or tap to remove false detections.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            pendingCsvExport = ParticleAnalyzer.generateCsv(summary)
                            csvExportLauncher.launch("Nanoparticles_${System.currentTimeMillis()}.csv")
                        }
                    ) {
                        Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save CSV")
                    }

                    Button(
                        onClick = {
                            val report = buildString {
                                appendLine("--- Nanoparticle Analysis Report ---")
                                appendLine("Total Particles: ${summary.count}")
                                appendLine("Mean Diameter: ${"%.2f".format(summary.meanDiameter)} ${summary.unit}")
                                appendLine("Std Dev: ±${"%.2f".format(summary.stdDevDiameter)} ${summary.unit}")
                                appendLine("Range: ${"%.2f".format(summary.minDiameter)} – ${"%.2f".format(summary.maxDiameter)} ${summary.unit}")
                                appendLine("Calibration: ${"%.2f".format(summary.pixelsPerUnit)} px/${summary.unit}")
                            }
                            val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Nanoparticle Report", report))
                            Toast.makeText(context, "Copied report to clipboard!", Toast.LENGTH_SHORT).show()
                            showParticleSummaryDialog = false
                        }
                    ) {
                        Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy Tape")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showParticleSummaryDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Digital Ruler & CV") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        imagePickerLauncher.launch(
                            androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }) {
                        Icon(Icons.Default.AddAPhoto, contentDescription = "Load Image")
                    }
                    if (selectedMode == MeasurementMode.MASK_ERASER) {
                        IconButton(onClick = { resetMaskTrigger++ }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reset Mask")
                        }
                    }
                    var showExportMenu by remember { mutableStateOf(false) }

                    Box {
                        IconButton(
                            onClick = { showExportMenu = true },
                            modifier = Modifier.testTag("btn_export_share_menu")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Export and Share Options")
                        }

                        DropdownMenu(
                            expanded = showExportMenu,
                            onDismissRequest = { showExportMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Export Data to Excel (CSV)") },
                                onClick = {
                                    showExportMenu = false
                                    if (detectedParticles.isEmpty()) {
                                        Toast.makeText(context, "No detected particles to export", Toast.LENGTH_SHORT).show()
                                        return@DropdownMenuItem
                                    }
                                    val ppu = customPixelsPerMm ?: 1f
                                    val particlesList = detectedParticles.map { it.toParticle(ppu) }
                                    pendingCsvExport = generateCsvData(particlesList)
                                    csvExportLauncher.launch("Nanoparticles_Report.csv")
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.FileDownload, contentDescription = null)
                                },
                                modifier = Modifier.testTag("menu_export_csv")
                            )

                            DropdownMenuItem(
                                text = { Text("Save Annotated Image") },
                                onClick = {
                                    showExportMenu = false
                                    val base = backgroundImageBitmap
                                    if (base == null) {
                                        Toast.makeText(context, "No image loaded to annotate", Toast.LENGTH_SHORT).show()
                                        return@DropdownMenuItem
                                    }
                                    if (detectedParticles.isEmpty()) {
                                        Toast.makeText(context, "No detected particles to annotate", Toast.LENGTH_SHORT).show()
                                        return@DropdownMenuItem
                                    }
                                    val ppu = customPixelsPerMm ?: 1f
                                    val particlesList = detectedParticles.map { it.toParticle(ppu) }
                                    val annotated = generateAnnotatedBitmap(base, particlesList)
                                    val saved = saveAnnotatedBitmapToGallery(context, annotated, "Nanoparticles_Annotated")
                                    if (saved) {
                                        Toast.makeText(context, "Annotated image saved to Pictures/Gallery!", Toast.LENGTH_LONG).show()
                                    } else {
                                        Toast.makeText(context, "Failed to save annotated image", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.AddAPhoto, contentDescription = null)
                                },
                                modifier = Modifier.testTag("menu_save_annotated_image")
                            )

                            DropdownMenuItem(
                                text = { Text("Share Measurement Text") },
                                onClick = {
                                    showExportMenu = false
                                    ShareUtils.shareMeasurementResult(
                                        context = context,
                                        mode = selectedMode.name,
                                        lengthMm = currentLengthMm,
                                        areaMm2 = currentAreaMm2
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.Share, contentDescription = null)
                                }
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Mode and Quick Actions Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, top = 6.dp, end = 16.dp, bottom = 2.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (backgroundImageBitmap != null) {
                    FilterChip(
                        selected = false,
                        onClick = { imageRotation = (imageRotation + 90f) % 360f },
                        label = { Text("Rotate") },
                        leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = "Rotate", modifier = Modifier.size(18.dp)) }
                    )
                    FilterChip(
                        selected = selectedMode == MeasurementMode.CALIBRATE,
                        onClick = { selectedMode = MeasurementMode.CALIBRATE },
                        label = { Text("Calibrate") }
                    )
                    FilterChip(
                        selected = showParticleOverlay,
                        onClick = { runAutoMeasure(showSummaryOnComplete = true) },
                        label = { Text(if (isAnalyzingParticles) "Analyzing..." else "Auto Measure") },
                        leadingIcon = {
                            if (isAnalyzingParticles) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.AutoAwesome, contentDescription = "Auto Measure", modifier = Modifier.size(18.dp))
                            }
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            iconColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                    if (detectedParticles.isNotEmpty() || showParticleOverlay) {
                        FilterChip(
                            selected = showParticleOverlay,
                            onClick = { showParticleOverlay = !showParticleOverlay },
                            label = { Text("Overlay (${detectedParticles.size})") },
                            leadingIcon = {
                                Icon(
                                    if (showParticleOverlay) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = "Toggle Overlay",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        )
                        FilterChip(
                            selected = isTuningPanelExpanded,
                            onClick = { isTuningPanelExpanded = !isTuningPanelExpanded },
                            label = { Text("Tuning") },
                            leadingIcon = {
                                Icon(Icons.Default.Tune, contentDescription = "Tuning", modifier = Modifier.size(18.dp))
                            }
                        )
                        FilterChip(
                            selected = isTouchFixActive && !isLassoModeActive,
                            onClick = {
                                isTouchFixActive = !isTouchFixActive
                                if (isTouchFixActive) {
                                    isLassoModeActive = false
                                    showParticleOverlay = true
                                    Toast.makeText(context, "Touch Fix: Tap particle to delete • Tap empty to add", Toast.LENGTH_SHORT).show()
                                }
                            },
                            label = { Text("Touch Fix") },
                            leadingIcon = {
                                Icon(Icons.Default.TouchApp, contentDescription = "Touch Correction", modifier = Modifier.size(18.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        )
                        FilterChip(
                            selected = isLassoModeActive,
                            onClick = {
                                isLassoModeActive = !isLassoModeActive
                                if (isLassoModeActive) {
                                    isTouchFixActive = false
                                    showParticleOverlay = true
                                    Toast.makeText(context, "Freehand Lasso: Draw a closed loop around a nanoparticle", Toast.LENGTH_SHORT).show()
                                } else {
                                    lassoScreenPoints.clear()
                                }
                            },
                            label = { Text("Freehand Lasso") },
                            leadingIcon = {
                                Icon(Icons.Default.Gesture, contentDescription = "Freehand Lasso", modifier = Modifier.size(18.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            modifier = Modifier.testTag("freehand_lasso_chip")
                        )
                        FilterChip(
                            selected = false,
                            onClick = { showParticleSummaryDialog = true },
                            label = { Text("Summary") },
                            leadingIcon = {
                                Icon(Icons.Default.ReceiptLong, contentDescription = "Summary", modifier = Modifier.size(18.dp))
                            }
                        )
                    }
                }
                if (selectedMode == MeasurementMode.LINE) {
                    FilterChip(
                        selected = isAxisLocked,
                        onClick = { isAxisLocked = !isAxisLocked },
                        label = { Text("Lock Axis") },
                        leadingIcon = {
                            Icon(
                                imageVector = if (isAxisLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                                contentDescription = "Lock Axis",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                }
                FilterChip(
                    selected = selectedMode == MeasurementMode.LINE,
                    onClick = { selectedMode = MeasurementMode.LINE },
                    label = { Text("Line") }
                )
                FilterChip(
                    selected = selectedMode == MeasurementMode.CIRCLE,
                    onClick = { selectedMode = MeasurementMode.CIRCLE },
                    label = { Text("Circle") }
                )
                FilterChip(
                    selected = selectedMode == MeasurementMode.MASK_ERASER,
                    onClick = { selectedMode = MeasurementMode.MASK_ERASER },
                    label = { Text("Eraser") }
                )
            }

            // Mode hint text
            Text(
                text = when {
                    showParticleOverlay && isLassoModeActive -> "Freehand Lasso: Draw a closed loop around an irregular nanoparticle to measure its exact Equivalent Diameter."
                    showParticleOverlay && isTouchFixActive -> "Tap on an existing contour to remove it • Tap on an empty spot to add a particle."
                    selectedMode == MeasurementMode.CALIBRATE -> "Draw calibration line over the scale bar reference, then tap Done."
                    selectedMode == MeasurementMode.LINE -> if (isImageLoaded) {
                        if (isShiftModifierActive) "Shift ON: Line snaps to 45° increments (horizontal, vertical, diagonal)." else "Drag to measure distance/length • Shift FAB locks 45° angles."
                    } else {
                        if (isShiftModifierActive) "Physical Ruler (Shift ON): Snaps to 45° increments • Hardware Calibrated (${xdpi.roundToInt()} DPI)." else "Physical Screen Ruler: Place object (hydrogel, specimen) on screen & drag calipers to measure in mm/cm."
                    }
                    selectedMode == MeasurementMode.CIRCLE -> if (isImageLoaded) {
                        "Drag from center to measure radius and circular area."
                    } else {
                        "Physical Screen Caliper: Measure circular object diameter & area in mm² / cm²."
                    }
                    selectedMode == MeasurementMode.MASK_ERASER -> "Erase mask around nanoparticles."
                    else -> ""
                },
                style = MaterialTheme.typography.bodySmall,
                color = when {
                    showParticleOverlay && isLassoModeActive -> MaterialTheme.colorScheme.primary
                    showParticleOverlay && isTouchFixActive -> MaterialTheme.colorScheme.tertiary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )

            // Measurement Image View Area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Card(
                    modifier = Modifier.fillMaxSize(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    AndroidView(
                        factory = { ctx ->
                            MeasurementCanvasView(ctx).apply {
                                currentMode = selectedMode
                                measurementUnit = if (isImageLoaded) selectedUnit else "mm"
                                onMeasurementUpdated = { length, area ->
                                    currentLengthMm = length
                                    currentAreaMm2 = area
                                }
                                onCalibrationLineDrawn = { pixelDistance ->
                                    pendingCalibrationPixelDistance = pixelDistance
                                }
                            }
                        },
                        update = { view ->
                            view.currentMode = selectedMode
                            view.backgroundImage = backgroundImageBitmap
                            view.customPixelsPerUnit = if (isImageLoaded) customPixelsPerMm else null
                            view.measurementUnit = if (isImageLoaded) selectedUnit else "mm"
                            view.imageRotation = imageRotation
                            view.isAxisLocked = isAxisLocked
                            view.isShiftModifierActive = isShiftModifierActive
                            view.onMeasurementUpdated = { length, area ->
                                currentLengthMm = length
                                currentAreaMm2 = area
                            }
                            if (view.lastMaskResetTrigger != resetMaskTrigger) {
                                view.resetMaskArea()
                                view.lastMaskResetTrigger = resetMaskTrigger
                            }
                            view.invalidate()
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .onSizeChanged { canvasViewSize = it }
                    )
                }

                // Floating Banner for Physical Screen Ruler Mode
                if (!isImageLoaded && (currentLengthMm != null || currentAreaMm2 != null)) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 10.dp)
                            .testTag("physical_ruler_banner"),
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f),
                        shadowElevation = 4.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Straighten,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            val bannerText = when (selectedMode) {
                                MeasurementMode.LINE -> {
                                    val len = currentLengthMm ?: 0f
                                    if (len >= 10f) {
                                        "Screen Ruler: ${String.format(Locale.US, "%.1f mm (%.2f cm)", len, len / 10f)}"
                                    } else {
                                        "Screen Ruler: ${String.format(Locale.US, "%.1f mm", len)}"
                                    }
                                }
                                MeasurementMode.CIRCLE -> {
                                    val area = currentAreaMm2 ?: 0f
                                    if (area >= 100f) {
                                        "Screen Caliper Area: ${String.format(Locale.US, "%.1f mm² (%.2f cm²)", area, area / 100f)}"
                                    } else {
                                        "Screen Caliper Area: ${String.format(Locale.US, "%.1f mm²", area)}"
                                    }
                                }
                                else -> null
                            }
                            if (bannerText != null) {
                                Text(
                                    text = bannerText,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                // Interactive Particle Overlay with Irregular Contours, Manual Touch Correction & Freehand Lasso Tool
                if (showParticleOverlay && backgroundImageBitmap != null) {
                    val bmp = backgroundImageBitmap
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(isLassoModeActive, detectedParticles, imageRotation, customPixelsPerMm) {
                                if (!isLassoModeActive) return@pointerInput

                                detectDragGestures(
                                    onDragStart = { startOffset ->
                                        lassoScreenPoints.clear()
                                        lassoScreenPoints.add(startOffset)
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val last = lassoScreenPoints.lastOrNull()
                                        if (last == null || hypot(change.position.x - last.x, change.position.y - last.y) >= 2.5f) {
                                            lassoScreenPoints.add(change.position)
                                        }
                                    },
                                    onDragEnd = {
                                        if (bmp != null && bmp.width > 0 && bmp.height > 0 && lassoScreenPoints.size >= 3) {
                                            val viewWidth = size.width.toFloat()
                                            val viewHeight = size.height.toFloat()
                                            val bmpWidth = bmp.width.toFloat()
                                            val bmpHeight = bmp.height.toFloat()

                                            val rotatedBmpWidth = if (imageRotation % 180f != 0f) bmpHeight else bmpWidth
                                            val rotatedBmpHeight = if (imageRotation % 180f != 0f) bmpWidth else bmpHeight
                                            if (rotatedBmpWidth > 0f && rotatedBmpHeight > 0f) {
                                                val scale = min(viewWidth / rotatedBmpWidth, viewHeight / rotatedBmpHeight)
                                                val rotRad = Math.toRadians(imageRotation.toDouble())
                                                val cosRot = cos(rotRad).toFloat()
                                                val sinRot = sin(rotRad).toFloat()

                                                // Map screen lasso points to bitmap pixel coordinates
                                                val lassoBitmapPoints = lassoScreenPoints.map { pt ->
                                                    val rx = (pt.x - viewWidth / 2f) / scale
                                                    val ry = (pt.y - viewHeight / 2f) / scale
                                                    val dx0 = rx * cosRot + ry * sinRot
                                                    val dy0 = -rx * sinRot + ry * cosRot
                                                    Offset(
                                                        x = (dx0 + bmpWidth / 2f).coerceIn(0f, bmpWidth),
                                                        y = (dy0 + bmpHeight / 2f).coerceIn(0f, bmpHeight)
                                                    )
                                                }

                                                val ppu = customPixelsPerMm ?: 1f
                                                val newId = (detectedParticles.maxOfOrNull { it.id } ?: 0) + 1
                                                val lassoParticle = ParticleAnalyzer.createParticleFromLasso(
                                                    lassoBitmapPoints = lassoBitmapPoints,
                                                    nextId = newId,
                                                    pixelsPerUnit = ppu
                                                )
                                                if (lassoParticle != null) {
                                                    detectedParticles = detectedParticles + lassoParticle
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                }
                                            }
                                        }
                                        lassoScreenPoints.clear()
                                    },
                                    onDragCancel = {
                                        lassoScreenPoints.clear()
                                    }
                                )
                            }
                            .pointerInput(isTouchFixActive, isLassoModeActive, detectedParticles, imageRotation, customPixelsPerMm) {
                                if (!isTouchFixActive || isLassoModeActive) return@pointerInput

                                detectTapGestures { tapOffset ->
                                    if (bmp == null || bmp.width <= 0 || bmp.height <= 0) return@detectTapGestures
                                    val viewWidth = size.width.toFloat()
                                    val viewHeight = size.height.toFloat()
                                    val bmpWidth = bmp.width.toFloat()
                                    val bmpHeight = bmp.height.toFloat()

                                    val rotatedBmpWidth = if (imageRotation % 180f != 0f) bmpHeight else bmpWidth
                                    val rotatedBmpHeight = if (imageRotation % 180f != 0f) bmpWidth else bmpHeight
                                    if (rotatedBmpWidth <= 0f || rotatedBmpHeight <= 0f) return@detectTapGestures

                                    val scale = min(viewWidth / rotatedBmpWidth, viewHeight / rotatedBmpHeight)
                                    val rotRad = Math.toRadians(imageRotation.toDouble())
                                    val cosRot = cos(rotRad).toFloat()
                                    val sinRot = sin(rotRad).toFloat()

                                    // 1. Check if tap hits an existing particle
                                    var closestParticle: ParticleRecord? = null
                                    var minTouchDist = Float.MAX_VALUE

                                    for (p in detectedParticles) {
                                        val dx0 = p.x - bmpWidth / 2f
                                        val dy0 = p.y - bmpHeight / 2f
                                        val rx = dx0 * cosRot - dy0 * sinRot
                                        val ry = dx0 * sinRot + dy0 * cosRot
                                        val screenX = rx * scale + viewWidth / 2f
                                        val screenY = ry * scale + viewHeight / 2f
                                        val screenRadius = p.radiusPx * scale

                                        val touchDist = hypot(screenX - tapOffset.x, screenY - tapOffset.y)
                                        val hitTolerance = max(screenRadius + 14.dp.toPx(), 26.dp.toPx())
                                        if (touchDist <= hitTolerance && touchDist < minTouchDist) {
                                            minTouchDist = touchDist
                                            closestParticle = p
                                        }
                                    }

                                    if (closestParticle != null) {
                                        // Tap on existing particle contour -> Remove that false-positive particle and recalculate stats
                                        detectedParticles = detectedParticles.filter { it.id != closestParticle.id }
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    } else {
                                        // 2. Tap on empty spot -> Add a new particle using current average radius
                                        val rx = (tapOffset.x - viewWidth / 2f) / scale
                                        val ry = (tapOffset.y - viewHeight / 2f) / scale
                                        val dx0 = rx * cosRot + ry * sinRot
                                        val dy0 = -rx * sinRot + ry * cosRot
                                        val bmpX = dx0 + bmpWidth / 2f
                                        val bmpY = dy0 + bmpHeight / 2f

                                        if (bmpX in 0f..bmpWidth && bmpY in 0f..bmpHeight) {
                                            val defaultRadius = if (detectedParticles.isNotEmpty()) {
                                                detectedParticles.map { it.radiusPx }.average().toFloat()
                                                    .coerceIn(tuningParams.minRadiusPx, tuningParams.maxRadiusPx)
                                            } else {
                                                (tuningParams.minRadiusPx + tuningParams.maxRadiusPx) / 2f
                                            }
                                            val ppu = customPixelsPerMm ?: 1f
                                            val realWorldDia = (defaultRadius * 2f) / ppu
                                            val newId = (detectedParticles.maxOfOrNull { it.id } ?: 0) + 1

                                            val newParticle = ParticleRecord(
                                                id = newId,
                                                x = bmpX,
                                                y = bmpY,
                                                radiusPx = defaultRadius,
                                                diameterRealWorld = realWorldDia,
                                                isManual = true
                                            )
                                            detectedParticles = detectedParticles + newParticle
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                }
                            }
                    ) {
                        val currentBmp = bmp ?: return@Canvas
                        val viewWidth = size.width
                        val viewHeight = size.height
                        val bmpWidth = currentBmp.width.toFloat()
                        val bmpHeight = currentBmp.height.toFloat()

                        val rotatedBmpWidth = if (imageRotation % 180f != 0f) bmpHeight else bmpWidth
                        val rotatedBmpHeight = if (imageRotation % 180f != 0f) bmpWidth else bmpHeight
                        if (rotatedBmpWidth <= 0 || rotatedBmpHeight <= 0) return@Canvas

                        val scale = min(viewWidth / rotatedBmpWidth, viewHeight / rotatedBmpHeight)
                        val rotRad = Math.toRadians(imageRotation.toDouble())
                        val cosRot = cos(rotRad).toFloat()
                        val sinRot = sin(rotRad).toFloat()

                        fun bmpToScreen(bx: Float, by: Float): Offset {
                            val dx0 = bx - bmpWidth / 2f
                            val dy0 = by - bmpHeight / 2f
                            val rx = dx0 * cosRot - dy0 * sinRot
                            val ry = dx0 * sinRot + dy0 * cosRot
                            return Offset(
                                x = rx * scale + viewWidth / 2f,
                                y = ry * scale + viewHeight / 2f
                            )
                        }

                        val textPaint = android.graphics.Paint().apply {
                            color = android.graphics.Color.WHITE
                            textSize = 26f
                            isFakeBoldText = true
                            setShadowLayer(4f, 0f, 0f, android.graphics.Color.BLACK)
                        }

                        detectedParticles.forEach { particle ->
                            val centerScreen = bmpToScreen(particle.x, particle.y)
                            val screenRadius = particle.radiusPx * scale

                            val outlineColor = if (particle.isManual) Color(0xFF00E5FF) else Color(0xFF00E676)
                            val centerColor = if (particle.isManual) Color(0xFFFF5252) else Color(0xFFFFD600)

                            // Draw exact irregular OpenCV contour outline if available, otherwise fallback to circle
                            if (particle.contourPoints.size >= 3) {
                                val contourPath = Path().apply {
                                    val firstPt = bmpToScreen(particle.contourPoints[0].x, particle.contourPoints[0].y)
                                    moveTo(firstPt.x, firstPt.y)
                                    for (i in 1 until particle.contourPoints.size) {
                                        val pt = bmpToScreen(particle.contourPoints[i].x, particle.contourPoints[i].y)
                                        lineTo(pt.x, pt.y)
                                    }
                                    close()
                                }
                                drawPath(
                                    path = contourPath,
                                    color = outlineColor.copy(alpha = 0.16f),
                                    style = Fill
                                )
                                drawPath(
                                    path = contourPath,
                                    color = outlineColor,
                                    style = Stroke(
                                        width = 2.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round,
                                        pathEffect = if (particle.isManual) PathEffect.dashPathEffect(floatArrayOf(12f, 6f), 0f) else null
                                    )
                                )
                            } else {
                                drawCircle(
                                    color = outlineColor,
                                    center = centerScreen,
                                    radius = screenRadius,
                                    style = Stroke(
                                        width = 2.dp.toPx(),
                                        pathEffect = if (particle.isManual) PathEffect.dashPathEffect(floatArrayOf(12f, 6f), 0f) else null
                                    )
                                )
                            }

                            // Centroid dot
                            drawCircle(
                                color = centerColor,
                                center = centerScreen,
                                radius = 2.5.dp.toPx()
                            )

                            // Label
                            val labelText = if (particle.isManual) "#${particle.id}M" else "#${particle.id}"
                            drawContext.canvas.nativeCanvas.drawText(
                                labelText,
                                centerScreen.x + screenRadius + 4f,
                                centerScreen.y + 8f,
                                textPaint
                            )
                        }

                        // Draw active Freehand Lasso path while the user is dragging a closed loop
                        if (isLassoModeActive && lassoScreenPoints.size >= 2) {
                            val lassoPath = Path().apply {
                                moveTo(lassoScreenPoints.first().x, lassoScreenPoints.first().y)
                                for (i in 1 until lassoScreenPoints.size) {
                                    lineTo(lassoScreenPoints[i].x, lassoScreenPoints[i].y)
                                }
                                close()
                            }
                            drawPath(
                                path = lassoPath,
                                color = Color(0x3300E5FF),
                                style = Fill
                            )
                            drawPath(
                                path = lassoPath,
                                color = Color(0xFF00E5FF),
                                style = Stroke(
                                    width = 2.5.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 8f), 0f)
                                )
                            )
                        }
                    }
                }

                // Floating Banner when Freehand Lasso or Touch Correction is active
                if (showParticleOverlay && (isLassoModeActive || isTouchFixActive)) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 10.dp),
                        shape = MaterialTheme.shapes.small,
                        color = if (isLassoModeActive) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.95f)
                        } else {
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.95f)
                        },
                        shadowElevation = 4.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isLassoModeActive) Icons.Default.Gesture else Icons.Default.TouchApp,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (isLassoModeActive) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = if (isLassoModeActive) {
                                    "Freehand Lasso: Draw closed loop around particle"
                                } else {
                                    "Tap contour to delete • Tap empty spot to add"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isLassoModeActive) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }

                // Loading Indicator
                if (isAnalyzingParticles) {
                    Surface(
                        modifier = Modifier.align(Alignment.Center),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                        shadowElevation = 8.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                            Text("Splitting clusters & detecting...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                // Calibrate Done Action Button
                if (selectedMode == MeasurementMode.CALIBRATE) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            if (pendingCalibrationPixelDistance > 0) {
                                calibrationInputValue = ""
                                showCalibrationDialog = true
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 16.dp),
                        icon = { Icon(Icons.Default.Refresh, contentDescription = "Done") },
                        text = { Text("Done / Set Length") },
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                }

                // Shift / Orthogonal Lock Floating Action Button (snaps line drawing/dragging to 45° increments)
                FloatingActionButton(
                    onClick = { isShiftModifierActive = !isShiftModifierActive },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp)
                        .testTag("fab_shift_orthogonal_snap"),
                    containerColor = if (isShiftModifierActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (isShiftModifierActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                ) {
                    Icon(
                        imageVector = if (isShiftModifierActive) Icons.Default.Lock else Icons.Default.LockOpen,
                        contentDescription = if (isShiftModifierActive) "Shift Snap ON (45° Orthogonal Lock)" else "Shift Snap OFF",
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Interactive Real-Time Tuning Panel (Collapsible, below the image)
            if (backgroundImageBitmap != null && (detectedParticles.isNotEmpty() || showParticleOverlay || isTuningPanelExpanded)) {
                val liveSummary = remember(detectedParticles, selectedUnit, customPixelsPerMm) {
                    ParticleAnalyzer.computeSummary(
                        particles = detectedParticles,
                        unit = selectedUnit,
                        pixelsPerUnit = customPixelsPerMm ?: 1f
                    )
                }
                ParticleTuningPanel(
                    params = tuningParams,
                    onParamsChange = { updated ->
                        tuningParams = updated
                    },
                    onAutoOtsu = {
                        backgroundImageBitmap?.let { bmp ->
                            val otsu = ParticleAnalyzer.computeOtsuThreshold(bmp)
                            tuningParams = tuningParams.copy(darknessThreshold = otsu)
                        }
                    },
                    isExpanded = isTuningPanelExpanded,
                    onToggleExpand = { isTuningPanelExpanded = !isTuningPanelExpanded },
                    onReDetect = { runAutoMeasure(showSummaryOnComplete = false) },
                    onResetDefaults = {
                        val otsu = backgroundImageBitmap?.let { ParticleAnalyzer.computeOtsuThreshold(it) } ?: 128
                        tuningParams = ParticleDetectionParams(
                            minRadiusPx = 6f,
                            maxRadiusPx = 55f,
                            darknessThreshold = otsu,
                            separationFactor = 0.72f,
                            circularityThreshold = 0.45f
                        )
                    },
                    isTouchFixActive = isTouchFixActive,
                    onToggleTouchFix = {
                        isTouchFixActive = !isTouchFixActive
                        if (isTouchFixActive) showParticleOverlay = true
                    },
                    summary = liveSummary,
                    unit = selectedUnit,
                    pixelsPerUnit = customPixelsPerMm,
                    isAnalyzing = isAnalyzingParticles
                )
            }
        }
    }
}

/**
 * Compact, collapsible real-time parameter tuning panel for nanoparticle auto-detection.
 * Includes:
 * 1. Darkness Threshold (Slider: 0f..255f)
 * 2. Particle Diameter Filter (RangeSlider: Min to Max Size)
 * 3. Cluster Separation / Circularity (Slider: 0.1f..1.0f)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParticleTuningPanel(
    params: ParticleDetectionParams,
    onParamsChange: (ParticleDetectionParams) -> Unit,
    onAutoOtsu: () -> Unit,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onReDetect: () -> Unit,
    onResetDefaults: () -> Unit,
    isTouchFixActive: Boolean,
    onToggleTouchFix: () -> Unit,
    summary: ParticleAnalysisSummary,
    unit: String,
    pixelsPerUnit: Float?,
    isAnalyzing: Boolean
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            // Header Bar with Live Mean ± SD Statistics
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.Tune,
                            contentDescription = "Tuning",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Real-Time CV Tuning",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Badge(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ) {
                            Text("N = ${summary.count}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    if (summary.count > 0) {
                        Text(
                            text = "Mean: ${"%.2f".format(summary.meanDiameter)} ± ${"%.2f".format(summary.stdDevDiameter)} $unit",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onReDetect,
                        enabled = !isAnalyzing,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "Re-detect",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onToggleExpand,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = if (isExpanded) "Collapse" else "Expand",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Expandable Real-Time Sliders & Controls
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    // 1. Darkness Threshold (Slider: 0f..255f)
                    val currentDarkness = (params.darknessThreshold ?: 128).coerceIn(0, 255)
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Darkness Threshold: $currentDarkness / 255",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            TextButton(
                                onClick = onAutoOtsu,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier.height(26.dp)
                            ) {
                                Text("Auto Otsu", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Slider(
                            value = currentDarkness.toFloat(),
                            onValueChange = {
                                onParamsChange(params.copy(darknessThreshold = it.roundToInt().coerceIn(0, 255)))
                            },
                            valueRange = 0f..255f,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // 2. Particle Diameter Filter (RangeSlider: Min to Max Size)
                    val minDiaPx = (params.minRadiusPx * 2f).coerceIn(4f, 200f)
                    val maxDiaPx = (params.maxRadiusPx * 2f).coerceIn(minDiaPx + 2f, 240f)
                    val physicalRangeLabel = if (pixelsPerUnit != null && pixelsPerUnit > 0f) {
                        " (${"%.1f".format(minDiaPx / pixelsPerUnit)}–${"%.1f".format(maxDiaPx / pixelsPerUnit)} $unit)"
                    } else ""
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Particle Diameter: ${minDiaPx.toInt()}–${maxDiaPx.toInt()} px$physicalRangeLabel",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Min / Max Filter",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        RangeSlider(
                            value = minDiaPx..maxDiaPx,
                            onValueChange = { range ->
                                val newMinR = (range.start / 2f).coerceAtLeast(2f)
                                val newMaxR = (range.endInclusive / 2f).coerceAtLeast(newMinR + 1f)
                                onParamsChange(
                                    params.copy(
                                        minRadiusPx = newMinR,
                                        maxRadiusPx = newMaxR
                                    )
                                )
                            },
                            valueRange = 4f..240f,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // 3. Cluster Separation (ImageJ EDM Peak Threshold Slider: 0.1f..0.9f)
                    val clusterSeparationVal = params.separationFactor.coerceIn(0.1f, 0.9f)
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Cluster Separation: ${"%.2f".format(clusterSeparationVal)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "0.1 (Aggressive) – 0.9 (Strict)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Slider(
                            value = clusterSeparationVal,
                            onValueChange = { v ->
                                val coerced = v.coerceIn(0.1f, 0.9f)
                                onParamsChange(
                                    params.copy(
                                        separationFactor = coerced
                                    )
                                )
                            },
                            valueRange = 0.1f..0.9f,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Action buttons row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onResetDefaults,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Reset Defaults", style = MaterialTheme.typography.labelMedium)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = isTouchFixActive,
                                onClick = onToggleTouchFix,
                                label = { Text("Tap-to-Edit", fontSize = 12.sp) },
                                leadingIcon = {
                                    Icon(Icons.Default.TouchApp, contentDescription = null, modifier = Modifier.size(14.dp))
                                }
                            )

                            Button(
                                onClick = onReDetect,
                                enabled = !isAnalyzing,
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Re-detect", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Converts screen pixel distance to physical millimeters based on hardware display DPI.
 */
fun pxToMm(px: Float, xdpi: Float): Float = (px / xdpi) * 25.4f

/**
 * Converts screen pixel area to physical square millimeters based on hardware display DPI.
 */
fun pxAreaToMm2(pxArea: Float, xdpi: Float): Float = pxArea * ((25.4f / xdpi) * (25.4f / xdpi))

/**
 * Mathematically snaps the line endpoint from [start] to [current] to the nearest 45-degree angle
 * (horizontal, vertical, or perfect diagonals) while preserving the exact drag distance.
 *
 * @param start The fixed start point of the line or opposite handle
 * @param current The current raw touch position of the dragged endpoint
 * @return The 45-degree snapped endpoint [Offset]
 */
fun calculateSnappedEndPoint(start: Offset, current: Offset): Offset {
    val distance = hypot(current.x - start.x, current.y - start.y)
    val rawAngle = atan2(current.y - start.y, current.x - start.x)
    val snappedAngle = round(rawAngle / (PI / 4.0)) * (PI / 4.0)
    return Offset(
        x = start.x + distance * cos(snappedAngle).toFloat(),
        y = start.y + distance * sin(snappedAngle).toFloat()
    )
}

/**
 * Data model for nanoparticle measurement and statistical export.
 *
 * @param id Unique particle identifier
 * @param center 2D centroid offset in bitmap coordinate space
 * @param radius Fitted radius in pixel units
 * @param area Contour area in square pixels
 * @param diameterNm Scientifically calculated equivalent diameter in nanometers (or calibrated units)
 * @param areaNm2 Real-world cross-sectional area in square nanometers (or calibrated units squared)
 * @param contourPoints Irregular boundary vertices in bitmap space (if available from OpenCV contour tracing)
 */
data class Particle(
    val id: Int,
    val center: Offset,
    val radius: Float,
    val area: Float,
    val diameterNm: Float,
    val areaNm2: Float,
    val contourPoints: List<Offset> = emptyList()
)

/**
 * Calculates the scaling factor between the drawn Canvas image (using ContentScale.Fit) and the actual Bitmap:
 * `imageScaleRatio = bitmap.width.toFloat() / renderedImageWidth`
 */
fun calculateImageScaleRatio(
    bitmapWidth: Int,
    bitmapHeight: Int,
    canvasWidth: Float,
    canvasHeight: Float,
    imageRotation: Float = 0f
): Float {
    val effectiveBmpWidth = if (imageRotation % 180f != 0f) bitmapHeight.toFloat() else bitmapWidth.toFloat()
    val effectiveBmpHeight = if (imageRotation % 180f != 0f) bitmapWidth.toFloat() else bitmapHeight.toFloat()
    if (effectiveBmpWidth <= 0f || effectiveBmpHeight <= 0f || canvasWidth <= 0f || canvasHeight <= 0f) {
        return 1f
    }
    val fitScale = min(canvasWidth / effectiveBmpWidth, canvasHeight / effectiveBmpHeight)
    val renderedImageWidth = effectiveBmpWidth * fitScale
    return if (renderedImageWidth > 0f) effectiveBmpWidth / renderedImageWidth else 1f
}

/**
 * Converts a calibration line drawn in Screen/Canvas pixels to true Bitmap pixel length
 * and computes the calibration factor (`px/nm`).
 */
fun calculateBitmapCalibrationFactor(
    screenLineLength: Float,
    inputtedNanometers: Float,
    bitmapWidth: Int,
    bitmapHeight: Int,
    canvasWidth: Float,
    canvasHeight: Float,
    imageRotation: Float = 0f
): Float {
    if (inputtedNanometers <= 0f) return 1f
    val imageScaleRatio = calculateImageScaleRatio(
        bitmapWidth = bitmapWidth,
        bitmapHeight = bitmapHeight,
        canvasWidth = canvasWidth,
        canvasHeight = canvasHeight,
        imageRotation = imageRotation
    )
    val trueBitmapLineLength = screenLineLength * imageScaleRatio
    return trueBitmapLineLength / inputtedNanometers
}

/**
 * Converts a [ParticleRecord] to an export-ready [Particle] using the Bitmap-space scale calibration [pixelsPerUnit] (`pxPerNm`).
 * - `Area_nm2 = contourArea / (pxPerNm * pxPerNm)`
 * - `Diameter_nm = 2 * sqrt(Area_nm2 / PI)`
 */
fun ParticleRecord.toParticle(pixelsPerUnit: Float = 1f): Particle {
    val pxPerNm = if (pixelsPerUnit > 0f) pixelsPerUnit.toDouble() else 1.0
    val contourArea = areaPx.toDouble()
    val areaNm2 = (contourArea / (pxPerNm * pxPerNm)).toFloat()
    val diameterNm = (2.0 * sqrt(areaNm2.toDouble() / PI)).toFloat()
    return Particle(
        id = id,
        center = Offset(x, y),
        radius = radiusPx,
        area = areaPx,
        diameterNm = diameterNm,
        areaNm2 = areaNm2,
        contourPoints = contourPoints
    )
}

/**
 * Generates an Excel-compatible CSV string containing individual particle metrics:
 * ID, Diameter (nm), and Area (nm^2).
 */
fun generateCsvData(particles: List<Particle>): String {
    val sb = StringBuilder()
    sb.append("Particle ID,Diameter (nm),Area (nm^2)\n")
    for (p in particles) {
        sb.append("${p.id},${String.format(Locale.US, "%.2f", p.diameterNm)},${String.format(Locale.US, "%.2f", p.areaNm2)}\n")
    }
    return sb.toString()
}

/**
 * Generates an annotated high-resolution [Bitmap] copy of [baseBitmap] with green circles/contours,
 * center dots, and #ID text labels dynamically scaled proportional to image width.
 */
fun generateAnnotatedBitmap(
    baseBitmap: Bitmap,
    particles: List<Particle>
): Bitmap {
    val annotated = Bitmap.createBitmap(baseBitmap.width, baseBitmap.height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(annotated)
    canvas.drawBitmap(baseBitmap, 0f, 0f, null)

    val width = baseBitmap.width.toFloat()
    val height = baseBitmap.height.toFloat()
    val baseDim = min(width, height)
    val strokeWidth = max(2f, baseDim / 200f)
    val dotRadius = max(3f, baseDim / 150f)
    val textSize = max(14f, baseDim / 35f)
    val textOffset = textSize * 0.35f

    val contourPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#00E676") // High-contrast green
        style = android.graphics.Paint.Style.STROKE
        this.strokeWidth = strokeWidth
        strokeCap = android.graphics.Paint.Cap.ROUND
        strokeJoin = android.graphics.Paint.Join.ROUND
    }

    val dotPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#00E5FF") // High-contrast cyan
        style = android.graphics.Paint.Style.FILL
    }

    val textPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        this.textSize = textSize
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        setShadowLayer(4f, 1f, 1f, android.graphics.Color.BLACK)
    }

    for (p in particles) {
        if (p.contourPoints.size >= 3) {
            val path = android.graphics.Path()
            path.moveTo(p.contourPoints[0].x, p.contourPoints[0].y)
            for (i in 1 until p.contourPoints.size) {
                path.lineTo(p.contourPoints[i].x, p.contourPoints[i].y)
            }
            path.close()
            canvas.drawPath(path, contourPaint)
        } else {
            canvas.drawCircle(p.center.x, p.center.y, p.radius, contourPaint)
        }

        // Draw center dot
        canvas.drawCircle(p.center.x, p.center.y, dotRadius, dotPaint)

        // Draw #ID text label
        val label = "#${p.id}"
        canvas.drawText(label, p.center.x + p.radius + 6f, p.center.y + textOffset, textPaint)
    }

    return annotated
}

/**
 * Saves [bitmap] to the device's Pictures gallery using Android's MediaStore API (Android 10+ compatible).
 */
fun saveAnnotatedBitmapToGallery(
    context: Context,
    bitmap: Bitmap,
    filenamePrefix: String = "Nanoparticles_Annotated"
): Boolean {
    return try {
        val filename = "${filenamePrefix}_${System.currentTimeMillis()}.png"
        val resolver = context.contentResolver
        val contentValues = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, filename)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES)
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }

        val imageUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            ?: return false

        val compressedOk = resolver.openOutputStream(imageUri)?.use { outputStream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
        } ?: false

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            contentValues.clear()
            contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(imageUri, contentValues, null, null)
        }

        compressedOk
    } catch (e: Exception) {
        false
    }
}
