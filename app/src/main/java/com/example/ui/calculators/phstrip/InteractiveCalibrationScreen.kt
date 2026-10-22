package com.example.ui.calculators.phstrip

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.TextDark
import java.util.Locale
import kotlin.math.roundToInt

val CALIB_ROW_NAMES = listOf("Row 1 (Red)", "Row 2 (Green)", "Row 3 (Blue)", "Row 4 (Pink)")
val CALIB_ROW_THEME_COLORS = listOf(
    Color(0xFFFF5722), // Row 0: Red
    Color(0xFF4CAF50), // Row 1: Green
    Color(0xFF2196F3), // Row 2: Blue
    Color(0xFFE91E63)  // Row 3: Pink
)

/**
 * Interactive Step-by-Step ROI Calibration Editor.
 * Extracts 4 pad colors from a reference chart photo for any custom pH value and saves
 * the resulting CalibrationPoint directly into activeProfile.calibrationPoints.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InteractiveCalibrationScreen(
    viewModel: PhAnalyzerViewModel,
    onBack: () -> Unit,
    activeProfile: PhStripProfile? = null,
    initialPhValue: Float? = null,
    onSaveCalibrationPoint: ((CalibrationPoint) -> Unit)? = null
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val bitmap by viewModel.calibrationBitmap.collectAsStateWithLifecycle()
    val targetPh by viewModel.calibrationTargetPh.collectAsStateWithLifecycle()

    var phInputText by remember(initialPhValue) {
        mutableStateOf(
            if (initialPhValue != null) {
                String.format(Locale.US, "%.1f", initialPhValue)
            } else {
                String.format(Locale.US, "%.1f", targetPh)
            }
        )
    }

    val roiCenters = remember { mutableStateListOf<Offset>() }
    var selectedRoiSize by remember { mutableIntStateOf(100) }

    LaunchedEffect(bitmap) {
        roiCenters.clear()
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val pickedBitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val source = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                        decoder.isMutableRequired = true
                    }
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                viewModel.setCalibrationBitmap(pickedBitmap)
            } catch (e: Exception) {
                // Ignore load error
            }
        }
    }

    // Live preview of extracted colors when 4 ROIs are placed
    val previewColors: List<RgbColor> = remember(bitmap, roiCenters.toList(), selectedRoiSize) {
        val bmp = bitmap
        if (bmp == null || roiCenters.size < 4) {
            emptyList()
        } else {
            val screenWidth = context.resources.displayMetrics.widthPixels - (32 * context.resources.displayMetrics.density)
            val screenHeight = 360 * context.resources.displayMetrics.density
            val scale = minOf(screenWidth / bmp.width.toFloat(), screenHeight / bmp.height.toFloat()).coerceAtLeast(0.01f)
            val roiHalf = (selectedRoiSize / 2f / scale)

            roiCenters.take(4).mapNotNull { center ->
                val left = (center.x - roiHalf).roundToInt().coerceIn(0, bmp.width - 1)
                val top = (center.y - roiHalf).roundToInt().coerceIn(0, bmp.height - 1)
                val right = (center.x + roiHalf).roundToInt().coerceIn(0, bmp.width - 1)
                val bottom = (center.y + roiHalf).roundToInt().coerceIn(0, bmp.height - 1)
                val rect = Rect(left, top, (right).coerceAtLeast(left + 1), (bottom).coerceAtLeast(top + 1))
                PhColorMath.extractAverageRgb(bmp, rect)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Interactive ROI Calibration Editor",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                        if (activeProfile != null) {
                            Text(
                                text = "Profile: ${activeProfile.name}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("calib_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(
                        onClick = { roiCenters.clear() },
                        modifier = Modifier.testTag("calib_reset_button")
                    ) {
                        Text("Clear ROIs", color = MaterialTheme.colorScheme.error)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        containerColor = BackgroundLight
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Reference Image Picker
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "1. Reference Chart Photo",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryPurple
                        )
                        if (bitmap != null) {
                            Text(
                                text = "${bitmap!!.width}×${bitmap!!.height} px",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("calib_pick_photo_button")
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pick Image", fontSize = 13.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                viewModel.loadDemoCalibrationChart()
                                roiCenters.clear()
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("calib_load_demo_chart_button")
                        ) {
                            Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Demo Chart", fontSize = 13.sp)
                        }
                    }
                }
            }

            // 2. Custom pH Input & Quick Presets
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "2. Enter Reference pH Value",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryPurple
                    )

                    OutlinedTextField(
                        value = phInputText,
                        onValueChange = { input ->
                            phInputText = input
                            input.toDoubleOrNull()?.let { parsed ->
                                if (parsed in 0.0..14.0) {
                                    viewModel.setCalibrationTargetPh(parsed)
                                }
                            }
                        },
                        label = { Text("Reference pH Value (e.g., 3.0, 5.5, 7.0)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calib_custom_ph_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(0f, 1f, 2f, 3f, 4f, 5f, 6f, 7f, 8f, 9f, 10f, 12f, 14f).forEach { phVal ->
                            val currentParsed = phInputText.toFloatOrNull()
                            FilterChip(
                                selected = currentParsed != null && kotlin.math.abs(currentParsed - phVal) < 0.01f,
                                onClick = {
                                    phInputText = String.format(Locale.US, "%.1f", phVal)
                                    viewModel.setCalibrationTargetPh(phVal.toDouble())
                                },
                                label = { Text("pH ${phVal.toInt()}", fontSize = 12.sp) },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.testTag("calib_chip_ph_${phVal.toInt()}")
                            )
                        }
                    }
                }
            }

            // 3. Step-by-Step ROI Placement
            val instructionText = when (roiCenters.size) {
                0 -> "👆 Tap Pad 0 (Red) on the chart"
                1 -> "👆 Tap Pad 1 (Green) on the chart"
                2 -> "👆 Tap Pad 2 (Blue) on the chart"
                3 -> "👆 Tap Pad 3 (Pink) on the chart"
                else -> "✅ All 4 Pad ROIs placed. Ready to Confirm & Save!"
            }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = instructionText,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (roiCenters.size == 4) Color(0xFF2E7D32) else PrimaryPurple,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { roiCenters.clear() },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("calib_reset_rois_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reset ROIs", modifier = Modifier.size(16.dp))
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("ROI Size: ", style = MaterialTheme.typography.labelMedium)
                        listOf(60, 100, 150).forEach { size ->
                            FilterChip(
                                selected = selectedRoiSize == size,
                                onClick = { selectedRoiSize = size },
                                label = {
                                    Text(
                                        when (size) {
                                            60 -> "Small (60px)"
                                            150 -> "Large (150px)"
                                            else -> "Medium (100px)"
                                        }
                                    )
                                }
                            )
                        }
                    }

                    PhStripRoiOverlay(
                        bitmap = bitmap,
                        roiCenters = roiCenters,
                        selectedRoiSize = selectedRoiSize,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(360.dp)
                    )

                    // Live Extracted Swatches Preview
                    if (previewColors.size == 4) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        Text(
                            text = "Extracted Pad Colors Preview:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = TextDark
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            previewColors.forEachIndexed { idx, c ->
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    color = BackgroundLight
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "R$idx",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = CALIB_ROW_THEME_COLORS[idx % CALIB_ROW_THEME_COLORS.size]
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(c.toComposeColor())
                                                .border(1.dp, Color.Black.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                                        )
                                        Text(
                                            text = "${c.r},${c.g},${c.b}",
                                            fontSize = 9.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Confirm & Save Calibration Point Button (Persists directly to activeProfile.calibrationPoints and returns)
            val parsedPhVal = phInputText.toFloatOrNull()
            val canSave = bitmap != null && roiCenters.size == 4 && parsedPhVal != null && parsedPhVal in 0f..14f

            Button(
                onClick = {
                    val bmp = bitmap ?: return@Button
                    val phFloat = phInputText.toFloatOrNull() ?: return@Button

                    val screenWidth = context.resources.displayMetrics.widthPixels - (32 * context.resources.displayMetrics.density)
                    val screenHeight = 360 * context.resources.displayMetrics.density
                    val scale = minOf(screenWidth / bmp.width.toFloat(), screenHeight / bmp.height.toFloat()).coerceAtLeast(0.01f)
                    val roiHalf = (selectedRoiSize / 2f / scale)

                    try {
                        val extractedColors = roiCenters.take(4).map { center ->
                            val left = (center.x - roiHalf).roundToInt().coerceIn(0, bmp.width - 1)
                            val top = (center.y - roiHalf).roundToInt().coerceIn(0, bmp.height - 1)
                            val right = (center.x + roiHalf).roundToInt().coerceIn(0, bmp.width - 1)
                            val bottom = (center.y + roiHalf).roundToInt().coerceIn(0, bmp.height - 1)
                            val rect = Rect(left, top, right.coerceAtLeast(left + 1), bottom.coerceAtLeast(top + 1))
                            PhColorMath.extractAverageRgb(bmp, rect) ?: throw IllegalArgumentException("ROI out of bounds")
                        }

                        val newPoint = CalibrationPoint(
                            phValue = phFloat,
                            r0 = extractedColors[0].toComposeColor(),
                            r1 = extractedColors[1].toComposeColor(),
                            r2 = extractedColors[2].toComposeColor(),
                            r3 = extractedColors[3].toComposeColor()
                        )

                        if (onSaveCalibrationPoint != null) {
                            onSaveCalibrationPoint(newPoint)
                        } else if (activeProfile != null) {
                            viewModel.upsertCalibrationPoint(activeProfile, newPoint)
                        } else {
                            viewModel.addReference(phFloat.toDouble(), extractedColors)
                        }

                        Toast.makeText(
                            context,
                            "Saved pH ${String.format(Locale.US, "%.1f", phFloat)} to calibration points!",
                            Toast.LENGTH_SHORT
                        ).show()

                        onBack()
                    } catch (e: Exception) {
                        Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                    }
                },
                enabled = canSave,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("calib_extract_color_button")
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (parsedPhVal != null) {
                        "Save / Confirm pH ${String.format(Locale.US, "%.1f", parsedPhVal)} Point"
                    } else {
                        "Enter Valid pH (0–14) & Place 4 ROIs"
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }
    }
}
