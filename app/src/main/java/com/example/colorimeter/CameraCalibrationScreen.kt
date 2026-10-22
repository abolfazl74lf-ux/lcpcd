package com.example.colorimeter

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min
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
                            text = "Software RGB blanking & compact hardware setup",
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
            // Card 1: Software White Balance (Blanking)
            SoftwareWhiteBalanceCard(
                calibration = calibration,
                preferences = preferences,
                latestRawColor = latestRawColor,
                onRawColorSampled = { viewModel.updateLatestRawColor(it) },
                onToggleNormalization = { viewModel.setSoftwareNormalization(it) },
                onToggleAeAwbLock = { viewModel.setAeAwbLocked(it) },
                onCaptureWhiteRef = {
                    viewModel.captureWhiteReferenceFromCurrent(Triple(224, 224, 224))
                },
                onCustomBlankEntered = { r, g, b ->
                    viewModel.captureWhiteReference(r, g, b)
                }
            )

            // Card 2: Compact Camera Hardware Setup
            CameraHardwareSetupCard(
                preferences = preferences,
                calibration = calibration,
                onFacingSelected = { facing ->
                    viewModel.updateCameraFacing(facing)
                    if (facing == CameraFacing.FRONT) {
                        viewModel.updateSelectedLens(CameraLensOption.FRONT)
                    } else if (calibration.selectedLens == CameraLensOption.FRONT) {
                        viewModel.updateSelectedLens(CameraLensOption.BACK_STANDARD)
                    }
                },
                onLensSelected = { lens ->
                    viewModel.updateSelectedLens(lens)
                    if (lens == CameraLensOption.MACRO) {
                        viewModel.updateFocusMode(ColorimeterFocusMode.MACRO)
                    }
                },
                onTorchToggled = { viewModel.updateTorchState(it) },
                onFocusModeSelected = { mode ->
                    viewModel.updateFocusMode(mode)
                },
                onExposureEvChanged = { ev ->
                    val index = (ev * 6f).roundToInt()
                    viewModel.updateBrightness(ev)
                    viewModel.updateExposureCompensationIndex(index, ev)
                }
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

/**
 * Card 1: Software White Balance (Blanking)
 * Reads raw R, G, B from the center of the camera preview, computes
 * R_factor = 255.0 / raw_R, G_factor = 255.0 / raw_G, B_factor = 255.0 / raw_B,
 * persists in SharedPreferences, and locks CameraX AE & AWB.
 */
@Composable
private fun SoftwareWhiteBalanceCard(
    calibration: CameraCalibrationSettings,
    preferences: ColorimeterPreferences,
    latestRawColor: ColorAnalysisResult?,
    onRawColorSampled: (ColorAnalysisResult) -> Unit,
    onToggleNormalization: (Boolean) -> Unit,
    onToggleAeAwbLock: (Boolean) -> Unit,
    onCaptureWhiteRef: () -> Unit,
    onCustomBlankEntered: (Int, Int, Int) -> Unit
) {
    val context = LocalContext.current
    val hasCameraPermission = remember {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }

    var previewWidth by remember { mutableFloatStateOf(0f) }
    var previewHeight by remember { mutableFloatStateOf(0f) }
    val centerPointRoi = remember {
        RoiConfiguration.Circle(center = Offset(0.5f, 0.5f), radius = 0.04f)
    }

    var showCustomDialog by remember { mutableStateOf(false) }

    if (showCustomDialog) {
        CustomBlankReferenceDialog(
            initialR = calibration.correctionFactors.referenceR,
            initialG = calibration.correctionFactors.referenceG,
            initialB = calibration.correctionFactors.referenceB,
            onDismiss = { showCustomDialog = false },
            onApply = { r, g, b ->
                onCustomBlankEntered(r, g, b)
                showCustomDialog = false
            }
        )
    }

    val rawR = latestRawColor?.rgb?.first ?: 224
    val rawG = latestRawColor?.rgb?.second ?: 224
    val rawB = latestRawColor?.rgb?.third ?: 224

    val factors = calibration.correctionFactors
    val finalR = if (calibration.applySoftwareNormalization && factors.isCalibrated) {
        min(255, (rawR * factors.factorR).roundToInt()).coerceAtLeast(0)
    } else rawR
    val finalG = if (calibration.applySoftwareNormalization && factors.isCalibrated) {
        min(255, (rawG * factors.factorG).roundToInt()).coerceAtLeast(0)
    } else rawG
    val finalB = if (calibration.applySoftwareNormalization && factors.isCalibrated) {
        min(255, (rawB * factors.factorB).roundToInt()).coerceAtLeast(0)
    } else rawB

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("software_white_balance_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card Header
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
                        text = "Software White Balance (Blanking)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Point at a white reference (paper/cuvette) & capture blank",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Live Center Sampling Preview (when camera permission is granted)
            if (hasCameraPermission) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                        .onSizeChanged {
                            previewWidth = it.width.toFloat()
                            previewHeight = it.height.toFloat()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    LiveCameraView(
                        isPaused = false,
                        activeRoi = centerPointRoi,
                        viewportWidth = previewWidth,
                        viewportHeight = previewHeight,
                        calibration = calibration,
                        preferences = preferences,
                        onColorExtracted = onRawColorSampled,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Center target reticle
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .border(2.dp, Color.White, CircleShape)
                            .background(Color.Black.copy(alpha = 0.2f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(Color.Red, CircleShape)
                        )
                    }
                }
            }

            // Live Raw vs Normalized RGB Readout Row
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Center Raw RGB: R:$rawR  G:$rawG  B:$rawB",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Normalized RGB: R:$finalR  G:$finalG  B:$finalB",
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Raw swatch
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(rawR / 255f, rawG / 255f, rawB / 255f))
                                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        )
                        // Normalized swatch
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(finalR / 255f, finalG / 255f, finalB / 255f))
                                .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                        )
                    }
                }
            }

            // Capture White Ref & Custom Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onCaptureWhiteRef,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("capture_white_reference_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Capture White Ref", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = { showCustomDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("custom_blank_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Custom")
                }
            }

            // Apply Software Normalization Toggle Switch
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Apply Software Normalization",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Final_RGB = min(255, Raw_RGB × Factor)",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = calibration.applySoftwareNormalization,
                        onCheckedChange = onToggleNormalization,
                        modifier = Modifier.testTag("software_normalization_switch")
                    )
                }
            }

            // CameraX AE & AWB Lock Status / Toggle
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (calibration.isAeAwbLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                            contentDescription = null,
                            tint = if (calibration.isAeAwbLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "Lock Auto-Exposure & AWB",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (calibration.isAeAwbLocked) "Locked on White Ref capture" else "Unlocked (dynamic AE/AWB)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = calibration.isAeAwbLocked,
                        onCheckedChange = onToggleAeAwbLock,
                        modifier = Modifier.testTag("ae_awb_lock_switch")
                    )
                }
            }

            // Correction Factors Summary Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FactorChip(
                    label = "R Factor",
                    factor = factors.factorR,
                    refValue = factors.referenceR,
                    color = Color(0xFFE53935),
                    modifier = Modifier.weight(1f)
                )
                FactorChip(
                    label = "G Factor",
                    factor = factors.factorG,
                    refValue = factors.referenceG,
                    color = Color(0xFF43A047),
                    modifier = Modifier.weight(1f)
                )
                FactorChip(
                    label = "B Factor",
                    factor = factors.factorB,
                    refValue = factors.referenceB,
                    color = Color(0xFF1E88E5),
                    modifier = Modifier.weight(1f)
                )
            }

            if (factors.isCalibrated && factors.timestamp > 0L) {
                val timeStr = remember(factors.timestamp) {
                    SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(factors.timestamp))
                }
                Text(
                    text = "Calibrated $timeStr · Stored in SharedPreferences",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun FactorChip(
    label: String,
    factor: Double,
    refValue: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = String.format(Locale.US, "%.3fx", factor),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = "Ref: $refValue",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Card 2: Compact Camera Hardware Setup
 * Groups Camera Facing (Back/Front), Lens (Standard/Macro),
 * Torch (Off/On), and Focus Mode (Auto/Macro) into a single dense card,
 * plus one simple Exposure EV slider.
 */
@Composable
private fun CameraHardwareSetupCard(
    preferences: ColorimeterPreferences,
    calibration: CameraCalibrationSettings,
    onFacingSelected: (CameraFacing) -> Unit,
    onLensSelected: (CameraLensOption) -> Unit,
    onTorchToggled: (Boolean) -> Unit,
    onFocusModeSelected: (ColorimeterFocusMode) -> Unit,
    onExposureEvChanged: (Float) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("camera_hardware_setup_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Camera Hardware Setup",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            // Row 1 of Grid: Camera Facing (Back / Front) & Lens (Standard / Macro)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. Camera Facing
                CompactHardwareCell(
                    title = "Camera Facing",
                    modifier = Modifier.weight(1f)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        CompactToggleChip(
                            text = "Back",
                            selected = preferences.cameraFacing == CameraFacing.BACK,
                            onClick = { onFacingSelected(CameraFacing.BACK) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hw_facing_back")
                        )
                        CompactToggleChip(
                            text = "Front",
                            selected = preferences.cameraFacing == CameraFacing.FRONT,
                            onClick = { onFacingSelected(CameraFacing.FRONT) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hw_facing_front")
                        )
                    }
                }

                // 2. Lens (Standard / Macro)
                CompactHardwareCell(
                    title = "Lens",
                    modifier = Modifier.weight(1f)
                ) {
                    val isMacroLens = calibration.selectedLens == CameraLensOption.MACRO
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        CompactToggleChip(
                            text = "Standard",
                            selected = !isMacroLens,
                            onClick = { onLensSelected(CameraLensOption.BACK_STANDARD) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hw_lens_standard")
                        )
                        CompactToggleChip(
                            text = "Macro",
                            selected = isMacroLens,
                            onClick = { onLensSelected(CameraLensOption.MACRO) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hw_lens_macro")
                        )
                    }
                }
            }

            // Row 2 of Grid: Torch (Off / On) & Focus Mode (Auto / Macro)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 3. Torch (On / Off)
                CompactHardwareCell(
                    title = "Torch",
                    modifier = Modifier.weight(1f)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        CompactToggleChip(
                            text = "Off",
                            selected = !preferences.torchEnabled,
                            onClick = { onTorchToggled(false) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hw_torch_off")
                        )
                        CompactToggleChip(
                            text = "On",
                            selected = preferences.torchEnabled,
                            onClick = { onTorchToggled(true) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hw_torch_on")
                        )
                    }
                }

                // 4. Focus Mode (Auto / Macro)
                CompactHardwareCell(
                    title = "Focus Mode",
                    modifier = Modifier.weight(1f)
                ) {
                    val isMacroFocus = preferences.focusMode == ColorimeterFocusMode.MACRO
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        CompactToggleChip(
                            text = "Auto",
                            selected = !isMacroFocus,
                            onClick = { onFocusModeSelected(ColorimeterFocusMode.AUTO) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hw_focus_auto")
                        )
                        CompactToggleChip(
                            text = "Macro",
                            selected = isMacroFocus,
                            onClick = { onFocusModeSelected(ColorimeterFocusMode.MACRO) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hw_focus_macro")
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            // Single Simple Exposure Compensation Slider
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Exposure Compensation",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = String.format(Locale.US, "%+.1f EV", calibration.brightness),
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = calibration.brightness,
                    onValueChange = onExposureEvChanged,
                    valueRange = -2.0f..2.0f,
                    steps = 7,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("single_exposure_slider")
                )
            }
        }
    }
}

@Composable
private fun CompactHardwareCell(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            content()
        }
    }
}

@Composable
private fun CompactToggleChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(34.dp),
        shape = RoundedCornerShape(8.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Custom Blank Reference RGB", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enter measured raw RGB values (1–255) of your white reference blank:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rText,
                        onValueChange = { rText = it.filter { c -> c.isDigit() }.take(3) },
                        label = { Text("R") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = gText,
                        onValueChange = { gText = it.filter { c -> c.isDigit() }.take(3) },
                        label = { Text("G") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = bText,
                        onValueChange = { bText = it.filter { c -> c.isDigit() }.take(3) },
                        label = { Text("B") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val r = (rText.toIntOrNull() ?: 255).coerceIn(1, 255)
                    val g = (gText.toIntOrNull() ?: 255).coerceIn(1, 255)
                    val b = (bText.toIntOrNull() ?: 255).coerceIn(1, 255)
                    onApply(r, g, b)
                }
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
