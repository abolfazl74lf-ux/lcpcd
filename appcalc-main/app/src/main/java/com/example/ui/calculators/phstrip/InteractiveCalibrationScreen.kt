package com.example.ui.calculators.phstrip

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.TextDark
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

val CALIB_ROW_NAMES = listOf("Row 1 (Red)", "Row 2 (Green)", "Row 3 (Blue)", "Row 4 (Pink)")
val CALIB_ROW_THEME_COLORS = listOf(
    Color(0xFFFF5722), // Row 0: Red
    Color(0xFF4CAF50), // Row 1: Green
    Color(0xFF2196F3), // Row 2: Blue
    Color(0xFFE91E63)  // Row 3: Pink
)

/**
 * Interactive Step-by-Step ROI Calibration Screen replicating the desktop Python tool.
 * Enables loading reference color charts, dragging a target bounding box over specific pads,
 * mapping coordinates back to the original bitmap, calculating average RGB/CIELAB colors,
 * and building custom calibration models.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InteractiveCalibrationScreen(
    viewModel: PhAnalyzerViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    val bitmap by viewModel.calibrationBitmap.collectAsStateWithLifecycle()
    val targetPh by viewModel.calibrationTargetPh.collectAsStateWithLifecycle()
    val currentRowIndex by viewModel.calibrationCurrentRowIndex.collectAsStateWithLifecycle()
    val rowColorsDraft by viewModel.calibrationRowColors.collectAsStateWithLifecycle()
    val lastExtractedColor by viewModel.lastExtractedColor.collectAsStateWithLifecycle()
    val calibrationMessage by viewModel.calibrationMessage.collectAsStateWithLifecycle()
    val references by viewModel.references.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val roiCenters = remember { mutableStateListOf<Offset>() }
    var selectedRoiSize by remember { mutableIntStateOf(100) }

    // Initialize or center ROI in Bitmap pixel space when bitmap is loaded or changes
    LaunchedEffect(bitmap) {
        roiCenters.clear()
    }

    // Quick pH Selection Presets
    val commonPhs = listOf(0.0, 1.0, 2.0, 3.0, 4.0, 5.0, 6.0, 7.0, 8.0, 9.0, 10.0, 11.0, 12.0, 13.0, 14.0)
    var showPhCustomDialog by remember { mutableStateOf(false) }
    var customPhInput by remember { mutableStateOf("") }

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

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Interactive Calibration (ROI Editor)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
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
                        onClick = { viewModel.resetCalibrationDraft() },
                        modifier = Modifier.testTag("calib_reset_button")
                    ) {
                        Text("Reset pH", color = MaterialTheme.colorScheme.error)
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header: Image Selection Actions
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
                            text = "Reference Image",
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

            // Target pH Selection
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
                            text = "Calibrating for: pH ${String.format(java.util.Locale.US, "%.1f", targetPh)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryPurple
                        )
                        OutlinedButton(
                            onClick = { showPhCustomDialog = true },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Custom pH", fontSize = 12.sp)
                        }
                    }

                    // Horizontal Quick-Pick pH Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(1.0, 4.0, 7.0, 10.0, 14.0).forEach { phVal ->
                            FilterChip(
                                selected = targetPh == phVal,
                                onClick = { viewModel.setCalibrationTargetPh(phVal) },
                                label = { Text("pH ${phVal.toInt()}", fontSize = 12.sp) },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.testTag("calib_chip_ph_${phVal.toInt()}")
                            )
                        }
                    }
                }
            }

            // Step-by-Step Instructions
            val instructionText = when (roiCenters.size) {
                0 -> "👆 Tap Row 0 (Red) on the image"
                1 -> "👆 Tap Row 1 (Green) on the image"
                2 -> "👆 Tap Row 2 (Blue) on the image"
                3 -> "👆 Tap Row 3 (Pink) on the image"
                else -> "✅ All 4 ROIs placed. Ready to Save."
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
                            color = if (roiCenters.size == 4) Color(0xFF2E7D32) else PrimaryPurple
                        )
                        OutlinedButton(
                            onClick = { roiCenters.clear() },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("calib_reset_rois_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reset ROIs", modifier = Modifier.size(16.dp))
                        }
                    }

                    if (calibrationMessage != null) {
                        Text(
                            text = calibrationMessage ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }


            // =================================================================
            // UNIFIED CANVAS ROI VIEWPORT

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
                        label = { Text(when(size) {
                            60 -> "Small (60px)"
                            150 -> "Large (150px)"
                            else -> "Medium (100px)"
                        }) }
                    )
                }
            }

            // =================================================================
            PhStripRoiOverlay(
                bitmap = bitmap,
                roiCenters = roiCenters,
                selectedRoiSize = selectedRoiSize,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(390.dp)
            )

            // 5. Pixel Extraction Button: 100% mathematical precision using Bitmap space Rect
            Button(
                onClick = {
                    val bmp = bitmap ?: return@Button

                    val screenWidth = context.resources.displayMetrics.widthPixels - (32 * context.resources.displayMetrics.density)
                    val screenHeight = 390 * context.resources.displayMetrics.density
                    val scale = minOf(screenWidth / bmp.width.toFloat(), screenHeight / bmp.height.toFloat())
                    val roiHalf = (selectedRoiSize / 2f / scale)

                    try {
                        val extractedColors = roiCenters.take(4).map { center ->
                            val left = (center.x - roiHalf).roundToInt().coerceIn(0, bmp.width - 1)
                            val top = (center.y - roiHalf).roundToInt().coerceIn(0, bmp.height - 1)
                            val right = (center.x + roiHalf).roundToInt().coerceIn(0, bmp.width - 1)
                            val bottom = (center.y + roiHalf).roundToInt().coerceIn(0, bmp.height - 1)
                            val rect = Rect(left, top, right, bottom)
                            PhColorMath.extractAverageRgb(bmp, rect) ?: throw IllegalArgumentException("ROI out of bounds")
                        }

                        viewModel.addReference(targetPh, extractedColors)
                        roiCenters.clear()
                        scope.launch {
                            snackbarHostState.showSnackbar("pH ${String.format(java.util.Locale.US, "%.1f", targetPh)} Calibrated! All 4 rows registered.")
                        }
                    } catch (e: Exception) {
                        scope.launch {
                            snackbarHostState.showSnackbar("Error: ${e.message}")
                        }
                    }
                },
                enabled = bitmap != null && roiCenters.size == 4,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryPurple
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("calib_extract_color_button")
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Save Calibration for pH ${String.format(java.util.Locale.US, "%.1f", targetPh)}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }

            // Summary of Calibrated References
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Calibrated Reference Points (${references.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryPurple
                    )
                    Text(
                        text = "Active references are saved to memory and used by the k-NN predictor on the 'Measure Sample' tab.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = onBack,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Done / Back to Analyzer")
                    }
                }
            }
        }
    }

    // Dialog for Entering Custom pH
    if (showPhCustomDialog) {
        AlertDialog(
            onDismissRequest = { showPhCustomDialog = false },
            title = { Text("Calibrate Custom pH") },
            text = {
                OutlinedTextField(
                    value = customPhInput,
                    onValueChange = { customPhInput = it },
                    label = { Text("Enter pH (e.g. 6.5, 7.2)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val parsed = customPhInput.toDoubleOrNull()
                        if (parsed != null && parsed in 0.0..14.0) {
                            viewModel.setCalibrationTargetPh(parsed)
                            showPhCustomDialog = false
                            customPhInput = ""
                        }
                    }
                ) {
                    Text("Set pH")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPhCustomDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
