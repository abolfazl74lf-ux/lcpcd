package com.example.ui.calculators.phstrip

import androidx.compose.material.icons.outlined.Info
import com.example.ui.components.*
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.*
import com.example.ui.components.ShareAction

import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import android.graphics.Rect
import kotlin.math.roundToInt
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.dashboard.DashboardViewModel
import com.example.ui.dashboard.LocalDashboardViewModel
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.TextDark

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhStripScreen(
    viewModel: PhAnalyzerViewModel,
    onBack: () -> Unit,
    dashboardViewModel: DashboardViewModel = LocalDashboardViewModel.current
) {
    val context = LocalContext.current
    val references by viewModel.references.collectAsStateWithLifecycle()
    val sampleColors by viewModel.sampleColors.collectAsStateWithLifecycle()
    val predictionResult by viewModel.predictionResult.collectAsStateWithLifecycle()
    val isCalibrated by viewModel.isCalibrated.collectAsStateWithLifecycle()
    val sampleBitmap by viewModel.sampleBitmap.collectAsStateWithLifecycle()
    val sampleRois by viewModel.sampleRois.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()

    val favorites by dashboardViewModel.favorites.collectAsStateWithLifecycle()
    val isFavorite = favorites.contains("ph_strip_analyzer")

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var demoMenuExpanded by remember { mutableStateOf(false) }
    var showInteractiveCalibration by remember { mutableStateOf(false) }

    var analysisMessage by remember { mutableStateOf<String?>(null) }
    val roiCenters = remember { mutableStateListOf<Offset>() }
    var selectedRoiSize by remember { mutableIntStateOf(100) }

    LaunchedEffect(sampleBitmap) {
        if (sampleBitmap != null) {
            roiCenters.clear()
            analysisMessage = null
        } else {
            roiCenters.clear()
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val source = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                        decoder.isMutableRequired = true
                    }
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                viewModel.setSampleBitmap(bitmap)
            } catch (e: Exception) {
                // Ignore or handled via errorMessage
            }
        }
    }

    if (showInteractiveCalibration) {
        InteractiveCalibrationScreen(
            viewModel = viewModel,
            onBack = { showInteractiveCalibration = false }
        )
        return
    }

        var showTheorySheet by remember { mutableStateOf(false) }

    if (showTheorySheet) {
        @OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
        androidx.compose.material3.ModalBottomSheet(onDismissRequest = { showTheorySheet = false }) {
            PhAnalyzerTheoryContent()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "4-Row pH Strip Analyzer",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("ph_analyzer_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    val shareText = predictionResult?.let { res -> "pH Strip Analysis Result\n\nEstimated pH: ${String.format("%.2f", res.predictedPh)}\nMethod: Euclidean Distance Interpolation" } ?: "No pH result calculated"
                    if (predictionResult != null) { ShareAction(text = shareText) }
                    IconButton(onClick = { showTheorySheet = true }) {
                        Icon(androidx.compose.material.icons.Icons.Outlined.Info, contentDescription = "Theory")
                    }

                    IconButton(
                        onClick = { showInteractiveCalibration = true },
                        modifier = Modifier.testTag("ph_analyzer_calib_action_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CropFree,
                            contentDescription = "Interactive Calibration (ROI Editor)",
                            tint = PrimaryPurple
                        )
                    }
                    IconButton(
                        onClick = { dashboardViewModel.toggleFavorite("ph_strip_analyzer") },
                        modifier = Modifier.testTag("ph_analyzer_favorite_button")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                            contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                            tint = if (isFavorite) Color(0xFFFFB300) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
        ) {
            // Top Mode Tabs (Measure Sample vs Calibration Card)
            PrimaryTabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(
                    selected = selectedTabIndex == 0,
                    onClick = { selectedTabIndex = 0 },
                    text = { Text("Measure Sample", fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Default.Science, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("tab_measure")
                )
                Tab(
                    selected = selectedTabIndex == 1,
                    onClick = { selectedTabIndex = 1 },
                    text = {
                        Text(
                            text = "Calibration (${references.size})",
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    icon = { Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    modifier = Modifier.testTag("tab_calibration")
                )
            }

            if (selectedTabIndex == 0) {
                // -------------------------------------------------------------
                // TAB 0: MEASURE SAMPLE
                // -------------------------------------------------------------
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Error message banner
                    if (errorMessage != null) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = errorMessage ?: "",
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }

                    // Toolbar actions: Load Image / Demo Strip / Reset
                    item {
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
                                        text = "Sample Image & Pad ROIs",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryPurple
                                    )
                                    Text(
                                        text = "${roiCenters.size}/4 ROIs Placed",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (roiCenters.size == 4) Color(0xFF2E7D32) else Color(0xFFE65100),
                                        fontWeight = FontWeight.Bold
                                    )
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
                                            .testTag("load_sample_photo_button")
                                    ) {
                                        Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Photo", fontSize = 13.sp)
                                    }

                                    Box(modifier = Modifier.weight(1f)) {
                                        OutlinedButton(
                                            onClick = { demoMenuExpanded = true },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("load_demo_sample_button")
                                        ) {
                                            Icon(Icons.Default.ColorLens, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Demo Strip", fontSize = 13.sp)
                                        }

                                        DropdownMenu(
                                            expanded = demoMenuExpanded,
                                            onDismissRequest = { demoMenuExpanded = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Acidic Demo (pH 3.0)") },
                                                onClick = {
                                                    viewModel.loadDemoSample(3.0)
                                                    demoMenuExpanded = false
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Weak Acid Demo (pH 5.5)") },
                                                onClick = {
                                                    viewModel.loadDemoSample(5.5)
                                                    demoMenuExpanded = false
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Neutral Demo (pH 7.4)") },
                                                onClick = {
                                                    viewModel.loadDemoSample(7.4)
                                                    demoMenuExpanded = false
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Alkaline Demo (pH 8.8)") },
                                                onClick = {
                                                    viewModel.loadDemoSample(8.8)
                                                    demoMenuExpanded = false
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Strong Base Demo (pH 11.0)") },
                                                onClick = {
                                                    viewModel.loadDemoSample(11.0)
                                                    demoMenuExpanded = false
                                                }
                                            )
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            viewModel.resetSampleRois()
                                            roiCenters.clear()
                                            analysisMessage = null
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.testTag("reset_rois_button")
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = "Reset ROIs", modifier = Modifier.size(16.dp))
                                    }
                                }

                                val instructionText = when (roiCenters.size) {
                                    0 -> "👆 Tap Row 0 (Red) on the image"
                                    1 -> "👆 Tap Row 1 (Green) on the image"
                                    2 -> "👆 Tap Row 2 (Blue) on the image"
                                    3 -> "👆 Tap Row 3 (Pink) on the image"
                                    else -> "✅ All 4 ROIs placed. Ready to Analyze."
                                }

                                Text(
                                    text = instructionText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (roiCenters.size == 4) Color(0xFF2E7D32) else PrimaryPurple
                                )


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

                                // Interactive ROI Canvas
                                PhStripRoiOverlay(
                                    bitmap = sampleBitmap,
                                    roiCenters = roiCenters,
                                    selectedRoiSize = selectedRoiSize,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(340.dp)
                                )

                                // Row Legend Indicators
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceAround
                                ) {
                                    ROW_NAMES.forEachIndexed { i, name ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .background(ROW_THEME_COLORS[i], CircleShape)
                                            )
                                            Text(text = name, fontSize = 11.sp, color = TextDark)
                                        }
                                    }
                                }

                                // Analyze Action Button
                                Button(
                                    onClick = { 
                                        if (!isCalibrated || references.isEmpty()) {
                                            analysisMessage = "Error: Calibration Database is empty. Please calibrate first!"
                                            return@Button
                                        }
                                        val bmp = sampleBitmap ?: return@Button
                                        // We must scale the UI selectedRoiSize into Bitmap coordinates based on how it's rendered.
                                        // The overlay uses modifier.fillMaxWidth().height(340.dp) to draw the bitmap with ContentScale.Fit.
                                        // Wait, the easiest way to scale is to calculate the scale factor:
                                        // But actually, we don't have the scale factor here. 
                                        // Let's pass the scale factor out? Or just calculate it locally based on standard sizes.
                                        // Wait, `PhStripRoiOverlay` knows the scale. Since we don't have the screen width here easily, we can use the same logic:
                                        val screenWidth = context.resources.displayMetrics.widthPixels - (32 * context.resources.displayMetrics.density)
                                        val screenHeight = 340 * context.resources.displayMetrics.density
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
                                            
                                            val result = viewModel.predict(extractedColors)
                                            if (result != null) {
                                                analysisMessage = "Calculated pH: ${String.format(java.util.Locale.US, "%.2f", result.predictedPh)}"
                                            } else {
                                                analysisMessage = "Error: Prediction failed."
                                            }
                                        } catch (e: Exception) {
                                            analysisMessage = "Error: ${e.message}"
                                        }
                                    },
                                    enabled = isCalibrated && roiCenters.size >= 4,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("analyze_ph_button")
                                ) {
                                    Icon(Icons.Default.AutoGraph, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Analyze pH (k=3 KNN)", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                }
                                
                                if (analysisMessage != null) {
                                    Card(
                                        shape = RoundedCornerShape(8.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (analysisMessage!!.startsWith("Error")) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = analysisMessage!!,
                                            modifier = Modifier.padding(12.dp),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (analysisMessage!!.startsWith("Error")) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Prediction Results Card
                    if (predictionResult != null) {
                        val result = predictionResult!!
                        val ph = result.predictedPh

                        // pH Classification Color
                        val phColor = when {
                            ph <= 3.0 -> Color(0xFFD32F2F)  // Strong Acid: Red
                            ph <= 5.5 -> Color(0xFFF57C00)  // Weak Acid: Orange
                            ph <= 7.5 -> Color(0xFF388E3C)  // Neutral: Green
                            ph <= 9.5 -> Color(0xFF0288D1)  // Mild Alkaline: Blue
                            else -> Color(0xFF7B1FA2)       // Strong Base: Violet
                        }

                        val classification = when {
                            ph < 3.0 -> "Strongly Acidic"
                            ph < 6.5 -> "Weakly Acidic"
                            ph in 6.5..7.5 -> "Neutral"
                            ph <= 9.0 -> "Mildly Alkaline"
                            ph <= 11.5 -> "Moderately Alkaline"
                            else -> "Strongly Alkaline"
                        }

                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                                modifier = Modifier.testTag("section_ph_results")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Text(
                                        text = "Predicted pH Result",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryPurple
                                    )

                                    // Hero result box
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = phColor.copy(alpha = 0.08f),
                                        border = androidx.compose.foundation.BorderStroke(1.5.dp, phColor.copy(alpha = 0.3f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "pH = ${String.format(java.util.Locale.US, "%.2f", ph)}",
                                                fontSize = 38.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = FontFamily.Monospace,
                                                color = phColor
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = phColor.copy(alpha = 0.18f)
                                            ) {
                                                Text(
                                                    text = classification,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = phColor,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }

                                    // Measured Strip Pad Swatches
                                    if (sampleColors.isNotEmpty()) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                        Text(
                                            text = "Extracted Pad Colors (Mean RGB):",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TextDark
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            sampleColors.forEachIndexed { idx, c ->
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
                                                            color = ROW_THEME_COLORS[idx % ROW_THEME_COLORS.size]
                                                        )
                                                        Box(
                                                            modifier = Modifier
                                                                .size(32.dp)
                                                                .clip(RoundedCornerShape(6.dp))
                                                                .background(Color(c.r, c.g, c.b))
                                                                .border(1.dp, Color.Black.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                                                        )
                                                        Text(
                                                            text = "${c.r},${c.g},${c.b}",
                                                            fontSize = 9.sp,
                                                            fontFamily = FontFamily.Monospace,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Nearest Reference Matches (Top 5)
                                    if (result.distances.isNotEmpty()) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                        Text(
                                            text = "Closest Calibration References (Euclidean ΔE):",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = TextDark
                                        )

                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            result.distances.take(5).forEachIndexed { i, entry ->
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(BackgroundLight)
                                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "#${i + 1}  pH ${String.format(java.util.Locale.US, "%.1f", entry.phValue)}",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp,
                                                        color = PrimaryPurple
                                                    )
                                                    Text(
                                                        text = "ΔE = ${String.format(java.util.Locale.US, "%.2f", entry.distance)}",
                                                        fontFamily = FontFamily.Monospace,
                                                        fontSize = 12.sp,
                                                        color = TextDark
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
            } else {
                // -------------------------------------------------------------
                // TAB 1: CALIBRATION CARD & PRESETS
                // -------------------------------------------------------------
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = PrimaryPurple.copy(alpha = 0.08f)),
                            border = androidx.compose.foundation.BorderStroke(1.5.dp, PrimaryPurple.copy(alpha = 0.35f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.CropFree, contentDescription = null, tint = PrimaryPurple)
                                    Text(
                                        text = "Interactive ROI Calibration Editor",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryPurple
                                    )
                                }
                                Text(
                                    text = "Replicate Python desktop workflow: load reference charts, drag target bounding boxes over individual color pads, calculate exact RGB/CIELAB coordinates, and calibrate step-by-step.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = { showInteractiveCalibration = true },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("launch_roi_calibration_editor_button")
                                ) {
                                    Icon(Icons.Default.OpenInFull, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Open Interactive ROI Calibration", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Calibration Database",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryPurple
                                )
                                Text(
                                    text = "The analyzer uses CIELAB color profiles for each row across calibrated pH values. You can load universal strip presets or calibrate custom indicators.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { viewModel.loadPresetUniversalStripCalibration() },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Universal Presets", fontSize = 12.sp)
                                    }

                                    OutlinedButton(
                                        onClick = { viewModel.clearReferences() },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                        modifier = Modifier.weight(0.7f)
                                    ) {
                                        Text("Clear All", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Calibrated Points (${references.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                    }

                    if (references.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "No calibration references stored",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(onClick = { viewModel.loadPresetUniversalStripCalibration() }) {
                                        Text("Load Standard Presets (pH 0-14)")
                                    }
                                }
                            }
                        }
                    } else {
                        items(references, key = { it.phValue }) { ref ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                shadowElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            color = PrimaryPurple.copy(alpha = 0.15f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = "pH ${String.format(java.util.Locale.US, "%.1f", ref.phValue)}",
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                fontWeight = FontWeight.Bold,
                                                color = PrimaryPurple,
                                                fontSize = 13.sp
                                            )
                                        }

                                        // Render Lab row colors representation
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            val rgbColors = PhDemoUtils.UNIVERSAL_PRESETS[ref.phValue]
                                            ref.rowColorsLab.forEachIndexed { i, lab ->
                                                val swatchColor = if (rgbColors != null && i < rgbColors.size) {
                                                    Color(rgbColors[i].r, rgbColors[i].g, rgbColors[i].b)
                                                } else {
                                                    // Fallback representation
                                                    val lNorm = (lab[0] / 100.0).toFloat().coerceIn(0f, 1f)
                                                    Color(lNorm, lNorm, lNorm)
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .size(20.dp)
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(swatchColor)
                                                        .border(0.5.dp, Color.Black.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
                                                )
                                            }
                                        }
                                    }

                                    IconButton(
                                        onClick = { viewModel.deleteReference(ref.phValue) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete reference",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp)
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

}
