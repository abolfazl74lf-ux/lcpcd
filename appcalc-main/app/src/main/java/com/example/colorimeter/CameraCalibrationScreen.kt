package com.example.colorimeter

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraCalibrationScreen(
    onBack: () -> Unit,
    viewModel: ColorMeterViewModel
) {
    BackHandler { onBack() }

    val calibration by viewModel.calibrationSettings.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val latestRawColor by viewModel.latestRawColor.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Camera Calibration & Normalization",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Hardware sensor & device-agnostic blank calibration",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("calibration_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Colorimeter"
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = { viewModel.resetCalibration() },
                        modifier = Modifier.testTag("reset_calibration_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.RestartAlt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset All")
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
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Live Calibration Response Preview Card with Real-time RGB & Hex readouts
            CalibrationPreviewCard(calibration = calibration)

            // 2. Device-Agnostic Reference Normalization Card (The Math & Blank Reference)
            DeviceAgnosticNormalizationCard(
                calibration = calibration,
                latestRawColor = latestRawColor,
                onToggleNormalization = { viewModel.setSoftwareNormalization(it) },
                onCaptureWhiteReference = {
                    // Compute adjusted simulated white if no camera raw is present
                    val whiteSim = simulateColorAdjustment(
                        base = Color(0xFFE0E0E0),
                        brightness = calibration.brightness,
                        contrast = calibration.contrast,
                        colorTemp = calibration.colorTemperature
                    )
                    val rSim = (whiteSim.red * 255f).roundToInt().coerceIn(0, 255)
                    val gSim = (whiteSim.green * 255f).roundToInt().coerceIn(0, 255)
                    val bSim = (whiteSim.blue * 255f).roundToInt().coerceIn(0, 255)
                    viewModel.captureWhiteReferenceFromCurrent(Triple(rSim, gSim, bSim))
                },
                onCustomBlankEntered = { r, g, b ->
                    viewModel.captureWhiteReference(r, g, b)
                }
            )

            // 3. Camera Hardware Settings (Facing, Torch, Focus Mode, Exposure Index)
            CameraHardwareSettingsSection(
                preferences = preferences,
                onFacingSelected = { viewModel.updateCameraFacing(it) },
                onTorchToggled = { viewModel.updateTorchState(it) },
                onFocusModeSelected = { viewModel.updateFocusMode(it) },
                onExposureIndexChanged = { idx, ev -> viewModel.updateExposureCompensationIndex(idx, ev) }
            )

            // 4. Optical Sensor / Lens Selection
            LensSelectionSection(
                selectedLens = calibration.selectedLens,
                onLensSelected = { viewModel.updateSelectedLens(it) }
            )

            // 4. Sensor Brightness (Exposure Compensation EV)
            BrightnessCalibrationSection(
                brightness = calibration.brightness,
                onBrightnessChanged = { viewModel.updateBrightness(it) }
            )

            // 5. Tone Contrast
            ContrastCalibrationSection(
                contrast = calibration.contrast,
                onContrastChanged = { viewModel.updateContrast(it) }
            )

            // 6. White Balance & Color Temperature
            ColorTemperatureSection(
                colorTemperature = calibration.colorTemperature,
                onTemperatureChanged = { viewModel.updateColorTemperature(it) }
            )

            // Information notice
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Hardware parameters (Exposure EV, AWB) bind directly to CameraX camera actuators. Software Normalization multiplies raw sensor readings by reference calibration factors (255 / R_ref, 255 / G_ref, 255 / B_ref), ensuring laboratory consistency across any Android camera hardware.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

private data class TestSwatch(
    val name: String,
    val baseColor: Color,
    val isReferenceTarget: Boolean = false
)

@Composable
private fun CalibrationPreviewCard(calibration: CameraCalibrationSettings) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("calibration_preview_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Calibration Response Preview",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (calibration.applySoftwareNormalization && calibration.correctionFactors.isCalibrated) {
                            "Normalized response: (255 / R_ref) applied"
                        } else {
                            "Raw sensor response (Unnormalized)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (calibration.applySoftwareNormalization && calibration.correctionFactors.isCalibrated) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (calibration.applySoftwareNormalization && calibration.correctionFactors.isCalibrated) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                ) {
                    Text(
                        text = if (calibration.applySoftwareNormalization && calibration.correctionFactors.isCalibrated) "NORMALIZED" else "RAW SENSOR",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (calibration.applySoftwareNormalization && calibration.correctionFactors.isCalibrated) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Standard test swatches with real-time dynamic RGB and Hex display
            val testSwatches = listOf(
                TestSwatch("Gray", Color(0xFF808080)),
                TestSwatch("White (Ref)", Color(0xFFE0E0E0), isReferenceTarget = true),
                TestSwatch("Red", Color(0xFFE53935)),
                TestSwatch("Green", Color(0xFF43A047)),
                TestSwatch("Blue", Color(0xFF1E88E5)),
                TestSwatch("Yellow", Color(0xFFFDD835))
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                testSwatches.forEach { swatch ->
                    // 1. Calculate raw adjusted sensor color from hardware parameters
                    val rawAdjusted = simulateColorAdjustment(
                        base = swatch.baseColor,
                        brightness = calibration.brightness,
                        contrast = calibration.contrast,
                        colorTemp = calibration.colorTemperature
                    )

                    // 2. If software normalization is active, apply device-agnostic correction factors
                    val finalColor = if (calibration.applySoftwareNormalization && calibration.correctionFactors.isCalibrated) {
                        calibration.correctionFactors.calibrateColor(rawAdjusted)
                    } else {
                        rawAdjusted
                    }

                    val rInt = (finalColor.red * 255f).roundToInt().coerceIn(0, 255)
                    val gInt = (finalColor.green * 255f).roundToInt().coerceIn(0, 255)
                    val bInt = (finalColor.blue * 255f).roundToInt().coerceIn(0, 255)
                    val hexCode = String.format(Locale.US, "#%02X%02X%02X", rInt, gInt, bInt)

                    Column(
                        modifier = Modifier
                            .width(82.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(
                                width = if (swatch.isReferenceTarget) 1.5.dp else 1.dp,
                                color = if (swatch.isReferenceTarget) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Swatch Rectangle
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(finalColor)
                                .border(0.5.dp, Color.Black.copy(alpha = 0.15f), RoundedCornerShape(6.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (swatch.isReferenceTarget) {
                                Surface(
                                    color = Color.Black.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = "BLANK",
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Swatch Label
                        Text(
                            text = swatch.name,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        // Real-time Hex code readout
                        Text(
                            text = hexCode,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center
                        )

                        // Real-time (R, G, B) integer values readout
                        Text(
                            text = "($rInt, $gInt, $bInt)",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 8.5.sp,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Quick live readouts row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricChip(
                    label = "Exposure",
                    value = String.format(Locale.US, "%+.1f EV", calibration.brightness)
                )
                MetricChip(
                    label = "Contrast",
                    value = String.format(Locale.US, "%.2fx", calibration.contrast)
                )
                MetricChip(
                    label = "White Balance",
                    value = "${calibration.colorTemperature.roundToInt()} K"
                )
                MetricChip(
                    label = "Software Norm",
                    value = if (calibration.applySoftwareNormalization && calibration.correctionFactors.isCalibrated) "Active" else "Off"
                )
            }
        }
    }
}

@Composable
private fun DeviceAgnosticNormalizationCard(
    calibration: CameraCalibrationSettings,
    latestRawColor: ColorAnalysisResult?,
    onToggleNormalization: (Boolean) -> Unit,
    onCaptureWhiteReference: () -> Unit,
    onCustomBlankEntered: (Int, Int, Int) -> Unit
) {
    var showCustomBlankDialog by remember { mutableStateOf(false) }

    if (showCustomBlankDialog) {
        CustomBlankReferenceDialog(
            initialR = calibration.correctionFactors.referenceR,
            initialG = calibration.correctionFactors.referenceG,
            initialB = calibration.correctionFactors.referenceB,
            onDismiss = { showCustomBlankDialog = false },
            onApply = { r, g, b ->
                onCustomBlankEntered(r, g, b)
                showCustomBlankDialog = false
            }
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("device_normalization_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Science,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Device-Agnostic Normalization",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Calibrate against blank reference (paper or cuvette)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Normalization Toggle Switch
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Apply Software Normalization",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (calibration.applySoftwareNormalization) {
                                "Active: swatches & camera outputs use corrected RGB"
                            } else {
                                "Off: swatches & camera outputs use raw sensor values"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = calibration.applySoftwareNormalization,
                        onCheckedChange = onToggleNormalization,
                        modifier = Modifier.testTag("apply_normalization_switch")
                    )
                }
            }

            // Active Calibration Telemetry & Factors Display
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val factors = calibration.correctionFactors

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Correction Factors",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (factors.isCalibrated) "STATUS: CALIBRATED" else "STATUS: DEFAULT (1.0x)",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = if (factors.isCalibrated) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        )
                    }

                    // Equation display
                    Text(
                        text = "Formula: factor = 255.0 / R_ref  →  R_cal = clamp(R_raw × factor, 0, 255)",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        FactorItem(
                            channel = "R Factor",
                            factor = factors.factorR,
                            refVal = factors.referenceR,
                            tint = Color(0xFFE53935)
                        )
                        FactorItem(
                            channel = "G Factor",
                            factor = factors.factorG,
                            refVal = factors.referenceG,
                            tint = Color(0xFF43A047)
                        )
                        FactorItem(
                            channel = "B Factor",
                            factor = factors.factorB,
                            refVal = factors.referenceB,
                            tint = Color(0xFF1E88E5)
                        )
                    }

                    if (factors.isCalibrated && factors.timestamp > 0L) {
                        val dateFormatted = SimpleDateFormat("MMM dd, HH:mm", Locale.US).format(Date(factors.timestamp))
                        Text(
                            text = "Calibrated on $dateFormatted • Stored in device hardware preferences",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Target White Reference reading preview
            val currentTargetRgb = latestRawColor?.rgb ?: run {
                val sim = simulateColorAdjustment(
                    Color(0xFFE0E0E0),
                    calibration.brightness,
                    calibration.contrast,
                    calibration.colorTemperature
                )
                Triple(
                    (sim.red * 255f).roundToInt().coerceIn(0, 255),
                    (sim.green * 255f).roundToInt().coerceIn(0, 255),
                    (sim.blue * 255f).roundToInt().coerceIn(0, 255)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (latestRawColor != null) "Live Camera Target Reading:" else "Simulated Target Reading:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "R:${currentTargetRgb.first}  G:${currentTargetRgb.second}  B:${currentTargetRgb.third}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(currentTargetRgb.first, currentTargetRgb.second, currentTargetRgb.third))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                )
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onCaptureWhiteReference,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("capture_white_reference_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "CAPTURE WHITE REF",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }

                OutlinedButton(
                    onClick = { showCustomBlankDialog = true },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("custom_blank_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "Custom", fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun FactorItem(
    channel: String,
    factor: Double,
    refVal: Int,
    tint: Color
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = channel,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = tint,
            fontSize = 11.sp
        )
        Text(
            text = String.format(Locale.US, "%.3fx", factor),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "Ref: $refVal",
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CustomBlankReferenceDialog(
    initialR: Int,
    initialG: Int,
    initialB: Int,
    onDismiss: () -> Unit,
    onApply: (Int, Int, Int) -> Unit
) {
    var rText by remember { mutableStateOf(initialR.toString()) }
    var gText by remember { mutableStateOf(initialG.toString()) }
    var bText by remember { mutableStateOf(initialB.toString()) }

    val rVal = rText.toIntOrNull()
    val gVal = gText.toIntOrNull()
    val bVal = bText.toIntOrNull()

    val isValid = rVal != null && rVal in 1..255 &&
            gVal != null && gVal in 1..255 &&
            bVal != null && bVal in 1..255

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Set Custom Blank Reference", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enter raw (R, G, B) readings from a blank standard (paper, cuvette, or white tile). Correction factors will scale these to 255.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = rText,
                    onValueChange = { if (it.all { ch -> ch.isDigit() } && it.length <= 3) rText = it },
                    label = { Text("Red Reference (R_ref)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("custom_blank_r_input")
                )

                OutlinedTextField(
                    value = gText,
                    onValueChange = { if (it.all { ch -> ch.isDigit() } && it.length <= 3) gText = it },
                    label = { Text("Green Reference (G_ref)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("custom_blank_g_input")
                )

                OutlinedTextField(
                    value = bText,
                    onValueChange = { if (it.all { ch -> ch.isDigit() } && it.length <= 3) bText = it },
                    label = { Text("Blue Reference (B_ref)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("custom_blank_b_input")
                )

                if (isValid && rVal != null && gVal != null && bVal != null) {
                    val fR = String.format(Locale.US, "%.3fx", 255.0 / rVal)
                    val fG = String.format(Locale.US, "%.3fx", 255.0 / gVal)
                    val fB = String.format(Locale.US, "%.3fx", 255.0 / bVal)
                    Text(
                        text = "Resulting factors: R=$fR, G=$fG, B=$fB",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isValid && rVal != null && gVal != null && bVal != null) {
                        onApply(rVal, gVal, bVal)
                    }
                },
                enabled = isValid,
                modifier = Modifier.testTag("apply_custom_blank_button")
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun MetricChip(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 10.sp
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CameraHardwareSettingsSection(
    preferences: ColorimeterPreferences,
    onFacingSelected: (CameraFacing) -> Unit,
    onTorchToggled: (Boolean) -> Unit,
    onFocusModeSelected: (ColorimeterFocusMode) -> Unit,
    onExposureIndexChanged: (Int, Float) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("camera_hardware_settings_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Hardware Lens & Sensor Controls",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "DataStore Persisted",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = "Hardware parameters (Exposure, Torch, Focus Mode) bind directly to CameraX camera actuators and are saved in persistent storage.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))

            // 1. Camera Facing (Rear vs Front)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Camera Facing",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CameraFacing.entries.forEach { facing ->
                        val isSelected = preferences.cameraFacing == facing
                        FilterChip(
                            selected = isSelected,
                            onClick = { onFacingSelected(facing) },
                            label = { Text(facing.displayName, fontSize = 11.sp) },
                            leadingIcon = if (isSelected) {
                                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                            } else null,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("facing_${facing.name.lowercase()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }
            }

            // 2. Torch / Flash Illumination Switch
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (preferences.torchEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                            contentDescription = null,
                            tint = if (preferences.torchEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Torch / Flash Illumination",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Continuous white LED for sample wells & cuvettes",
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = preferences.torchEnabled,
                        onCheckedChange = onTorchToggled,
                        modifier = Modifier.testTag("torch_hardware_switch")
                    )
                }
            }

            // 3. Focus Mode (Auto, Macro, Infinity)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Focus Mode",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = preferences.focusMode.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ColorimeterFocusMode.entries.forEach { mode ->
                        val isSelected = preferences.focusMode == mode
                        FilterChip(
                            selected = isSelected,
                            onClick = { onFocusModeSelected(mode) },
                            label = {
                                Text(
                                    text = when (mode) {
                                        ColorimeterFocusMode.AUTO -> "Auto"
                                        ColorimeterFocusMode.MACRO -> "Macro"
                                        ColorimeterFocusMode.INFINITY -> "Infinity"
                                    },
                                    fontSize = 11.5.sp
                                )
                            },
                            leadingIcon = if (isSelected) {
                                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(13.dp)) }
                            } else null,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("focus_mode_${mode.name.lowercase()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }
                Text(
                    text = preferences.focusMode.description,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 4. Exposure Compensation Index
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Exposure Compensation Index",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = String.format(Locale.US, "Index: %+d (%+.2f EV)", preferences.exposureCompensationIndex, preferences.exposureCompensationEv),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = preferences.exposureCompensationIndex.toFloat(),
                    onValueChange = { newIdx ->
                        val idx = newIdx.roundToInt()
                        val ev = idx * 0.166667f
                        onExposureIndexChanged(idx, ev)
                    },
                    valueRange = -6f..6f,
                    steps = 11,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("exposure_compensation_slider")
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LensSelectionSection(
    selectedLens: CameraLensOption,
    onLensSelected: (CameraLensOption) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Camera Sensor / Lens",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = selectedLens.displayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            CameraLensOption.values().forEach { option ->
                val isSelected = option == selectedLens
                Surface(
                    onClick = { onLensSelected(option) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    },
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { onLensSelected(option) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = option.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                            Text(
                                text = option.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrightnessCalibrationSection(
    brightness: Float,
    onBrightnessChanged: (Float) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Exposure Compensation (EV)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = String.format(Locale.US, "%+.1f EV", brightness),
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Text(
                text = "Adjusts camera sensor light gathering. Negative values prevent saturation on bright reflective vials; positive values reveal dark suspensions.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Slider(
                value = brightness,
                onValueChange = onBrightnessChanged,
                valueRange = -2.0f..2.0f,
                steps = 7, // -2, -1.5, -1, -0.5, 0, +0.5, +1, +1.5, +2
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("brightness_calibration_slider")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("-2.0 EV (Darker)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = { onBrightnessChanged(0f) }) {
                    Text("Neutral 0 EV", fontSize = 11.sp)
                }
                Text("+2.0 EV (Brighter)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ContrastCalibrationSection(
    contrast: Float,
    onContrastChanged: (Float) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tone Contrast Scaling",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = String.format(Locale.US, "%.2fx", contrast),
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Text(
                text = "Scales the dynamic separation between light and dark chromatic components in sample regions.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Slider(
                value = contrast,
                onValueChange = onContrastChanged,
                valueRange = 0.5f..2.0f,
                steps = 14,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("contrast_calibration_slider")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("0.5x (Flat)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = { onContrastChanged(1.0f) }) {
                    Text("1.0x (Linear)", fontSize = 11.sp)
                }
                Text("2.0x (Punchy)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ColorTemperatureSection(
    colorTemperature: Float,
    onTemperatureChanged: (Float) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "White Balance & Temperature",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${colorTemperature.roundToInt()} K",
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Text(
                text = "Tunes auto white balance (AWB) to compensate for fluorescent overheads (4000K), tungsten lamps (3000K), or daylight (5500K).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Slider(
                value = colorTemperature,
                onValueChange = onTemperatureChanged,
                valueRange = 2500f..10000f,
                steps = 29, // 250K increments
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("temperature_calibration_slider")
            )

            // Preset Quick Buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val presets = listOf(
                    Pair(2800f, "Tungsten (2800K)"),
                    Pair(4000f, "Fluorescent (4000K)"),
                    Pair(5500f, "Daylight (5500K)"),
                    Pair(6500f, "Cloudy (6500K)"),
                    Pair(8000f, "Shade (8000K)")
                )

                presets.forEach { (temp, label) ->
                    val isSelected = (colorTemperature - temp) in -100f..100f
                    FilterChip(
                        selected = isSelected,
                        onClick = { onTemperatureChanged(temp) },
                        label = { Text(label, fontSize = 11.sp) },
                        leadingIcon = if (isSelected) {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                        } else null
                    )
                }
            }
        }
    }
}

/**
 * Simulates how the calibrated contrast, brightness, and color temperature
 * transform a baseline RGB color swatch in real time.
 */
private fun simulateColorAdjustment(
    base: Color,
    brightness: Float,
    contrast: Float,
    colorTemp: Float
): Color {
    // 1. Contrast adjustment around neutral 0.5
    var r = (base.red - 0.5f) * contrast + 0.5f
    var g = (base.green - 0.5f) * contrast + 0.5f
    var b = (base.blue - 0.5f) * contrast + 0.5f

    // 2. Brightness translation
    val bOffset = brightness * 0.12f
    r += bOffset
    g += bOffset
    b += bOffset

    // 3. Temperature shift (5500K neutral)
    val tempShift = ((colorTemp - 5500f) / 4500f).coerceIn(-1f, 1f)
    if (tempShift < 0) {
        // Warmer: boost red, suppress blue
        r += (-tempShift * 0.10f)
        b -= (-tempShift * 0.10f)
    } else {
        // Cooler: boost blue, suppress red
        b += (tempShift * 0.10f)
        r -= (tempShift * 0.10f)
    }

    return Color(
        red = r.coerceIn(0f, 1f),
        green = g.coerceIn(0f, 1f),
        blue = b.coerceIn(0f, 1f),
        alpha = base.alpha
    )
}
