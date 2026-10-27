package com.example.colorimeter.difference

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColorDifferenceScreen(
    onBack: () -> Unit,
    onNavigateToColorimeter: (targetSlot: String) -> Unit,
    navController: NavController? = null,
    viewModel: ColorDifferenceViewModel = viewModel()
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val refState by viewModel.referenceState.collectAsStateWithLifecycle()
    val sampleState by viewModel.sampleState.collectAsStateWithLifecycle()
    val deltaEResult by viewModel.deltaEResult.collectAsStateWithLifecycle()
    val rgbDiff by viewModel.rgbDifference.collectAsStateWithLifecycle()
    val hsvDiff by viewModel.hsvDifference.collectAsStateWithLifecycle()
    val cmykDiff by viewModel.cmykDifference.collectAsStateWithLifecycle()
    val measurements by viewModel.savedMeasurements.collectAsStateWithLifecycle()

    var showPresetDialog by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var sampleTitle by remember { mutableStateOf("") }

    var editingMeasurement by remember { mutableStateOf<DeltaEMeasurement?>(null) }
    var tempRenameTitle by remember { mutableStateOf("") }

    // 1. Observe SavedStateHandle from Navigation backstack when returning from ColorimeterScreen
    val capturedHex by navController?.currentBackStackEntry
        ?.savedStateHandle
        ?.getStateFlow<String?>("captured_color_hex", null)
        ?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(null) }

    val captureTarget by navController?.currentBackStackEntry
        ?.savedStateHandle
        ?.getStateFlow<String?>("capture_target", null)
        ?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(null) }

    LaunchedEffect(capturedHex, captureTarget) {
        val hex = capturedHex ?: return@LaunchedEffect
        val target = captureTarget ?: return@LaunchedEffect
        if (target == "reference") {
            viewModel.updateReferenceHex(hex)
            Toast.makeText(context, "Captured Reference: $hex", Toast.LENGTH_SHORT).show()
        } else if (target == "sample") {
            viewModel.updateSampleHex(hex)
            Toast.makeText(context, "Captured Sample: $hex", Toast.LENGTH_SHORT).show()
        }
        navController?.currentBackStackEntry?.savedStateHandle?.remove<String>("captured_color_hex")
        navController?.currentBackStackEntry?.savedStateHandle?.remove<String>("capture_target")
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Color Difference (ΔE)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "CIELAB ΔE*ab Colorimetric Distance",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("color_diff_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.swapColors() },
                        modifier = Modifier.testTag("swap_colors_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapVert,
                            contentDescription = "Swap Reference and Sample"
                        )
                    }
                    IconButton(
                        onClick = { showPresetDialog = true },
                        modifier = Modifier.testTag("presets_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = "Standard Presets"
                        )
                    }
                    if (measurements.isNotEmpty()) {
                        var exportExpanded by remember { mutableStateOf(false) }
                        Box {
                            IconButton(
                                onClick = { exportExpanded = true },
                                modifier = Modifier.testTag("export_dropdown_button")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "Export")
                            }
                            DropdownMenu(
                                expanded = exportExpanded,
                                onDismissRequest = { exportExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Share as Text") },
                                    onClick = {
                                        exportExpanded = false
                                        val text = ColorDifferenceExporter.formatAsText(measurements)
                                        ColorDifferenceExporter.shareText(context, text)
                                    },
                                    modifier = Modifier.testTag("share_text_menu_item")
                                )
                                DropdownMenuItem(
                                    text = { Text("Export CSV") },
                                    onClick = {
                                        exportExpanded = false
                                        coroutineScope.launch {
                                            val result = ColorDifferenceExporter.generateCsvFile(context, measurements)
                                            result.onSuccess { file ->
                                                ColorDifferenceExporter.shareFile(context, file)
                                            }.onFailure {
                                                Toast.makeText(context, "Export failed: ${it.localizedMessage}", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                    modifier = Modifier.testTag("export_csv_menu_item")
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Split-Screen Visual Comparison Banner
            item {
                SplitComparisonBanner(
                    refColor = refState.color,
                    refHex = refState.hex,
                    sampleColor = sampleState.color,
                    sampleHex = sampleState.hex
                )
            }

            // 2. Reference Color (Before) Card with Precise Numeric Inputs
            item {
                PreciseColorInputCard(
                    title = "Reference Color (Before)",
                    slot = refState,
                    testTagPrefix = "reference",
                    onHexChanged = { viewModel.updateReferenceHex(it) },
                    onRgbChanged = { r, g, b -> viewModel.updateReferenceRgb(r, g, b) },
                    onCaptureClick = { onNavigateToColorimeter("reference") }
                )
            }

            // 3. Test Sample (After) Card with Precise Numeric Inputs
            item {
                PreciseColorInputCard(
                    title = "Test Sample (After)",
                    slot = sampleState,
                    testTagPrefix = "sample",
                    onHexChanged = { viewModel.updateSampleHex(it) },
                    onRgbChanged = { r, g, b -> viewModel.updateSampleRgb(r, g, b) },
                    onCaptureClick = { onNavigateToColorimeter("sample") }
                )
            }

            // 4. Calculated ΔE Result Card with Category Breakdown (LAB, RGB, HSV, CMYK)
            item {
                DeltaEResultCard(
                    result = deltaEResult,
                    rgbDiff = rgbDiff,
                    hsvDiff = hsvDiff,
                    cmykDiff = cmykDiff,
                    refSlot = refState,
                    sampleSlot = sampleState
                )
            }

            // 5. Large "Save Measurement" Button (matching Lux Meter UI)
            item {
                Button(
                    onClick = {
                        sampleTitle = "Sample ${measurements.size + 1}"
                        showSaveDialog = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_measurement_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Save,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Save Measurement",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // 6. Saved Measurements Section (LazyColumn items like Lux Meter)
            if (measurements.isNotEmpty()) {
                item {
                    Text(
                        text = "Saved Measurements (${measurements.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                items(measurements, key = { it.id }) { measurement ->
                    SavedMeasurementCardItem(
                        measurement = measurement,
                        onLoad = {
                            viewModel.loadMeasurementIntoCalculator(measurement)
                            Toast.makeText(context, "Loaded \"${measurement.title}\" into calculator", Toast.LENGTH_SHORT).show()
                        },
                        onRename = {
                            editingMeasurement = measurement
                            tempRenameTitle = measurement.title
                        },
                        onDelete = {
                            viewModel.deleteMeasurement(measurement.id)
                        }
                    )
                }
            }
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Measurement") },
            text = {
                OutlinedTextField(
                    value = sampleTitle,
                    onValueChange = { sampleTitle = it },
                    label = { Text("Sample Title") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_sample_title_input")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.saveCurrentReading(sampleTitle)
                        sampleTitle = ""
                        showSaveDialog = false
                        Toast.makeText(context, "Measurement saved", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.testTag("confirm_save_sample_button")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (editingMeasurement != null) {
        AlertDialog(
            onDismissRequest = { editingMeasurement = null },
            title = { Text("Rename Measurement") },
            text = {
                OutlinedTextField(
                    value = tempRenameTitle,
                    onValueChange = { tempRenameTitle = it },
                    label = { Text("Sample Title") },
                    placeholder = { Text("Enter sample title...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rename_sample_title_input")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val current = editingMeasurement
                        if (current != null && tempRenameTitle.isNotBlank()) {
                            viewModel.updateMeasurementTitle(current.id, tempRenameTitle)
                        }
                        editingMeasurement = null
                    },
                    enabled = tempRenameTitle.isNotBlank(),
                    modifier = Modifier.testTag("confirm_rename_button")
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingMeasurement = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showPresetDialog) {
        StandardPresetsDialog(
            onDismiss = { showPresetDialog = false },
            onSelectPreset = { ref, sample ->
                viewModel.applyPreset(ref, sample)
                showPresetDialog = false
            }
        )
    }
}

/**
 * Precise Color Input Card without sliders, using numeric OutlinedTextFields for R, G, B,
 * plus a direct validated HEX input field.
 */
@Composable
private fun PreciseColorInputCard(
    title: String,
    slot: ColorSlotState,
    testTagPrefix: String,
    onHexChanged: (String) -> Unit,
    onRgbChanged: (Int, Int, Int) -> Unit,
    onCaptureClick: () -> Unit
) {
    var hexInput by remember(slot.hex) { mutableStateOf(slot.hex) }
    var rInput by remember(slot.r) { mutableStateOf(slot.r.toString()) }
    var gInput by remember(slot.g) { mutableStateOf(slot.g.toString()) }
    var bInput by remember(slot.b) { mutableStateOf(slot.b.toString()) }
    var isHexError by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_card"),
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
            // Header Row: Card Title & Capture Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                FilledTonalButton(
                    onClick = onCaptureClick,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("${testTagPrefix}_capture_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Capture via Colorimeter",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            // Swatch & HEX Input Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    color = slot.color,
                    shadowElevation = 3.dp,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                ) {}

                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { input ->
                        hexInput = input
                        val valid = ColorDifferenceMath.hexToRgb(input)
                        if (valid != null) {
                            isHexError = false
                            onHexChanged(input)
                        } else {
                            isHexError = input.isNotEmpty() && input != "#"
                        }
                    },
                    label = { Text("HEX Code") },
                    isError = isHexError,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Ascii,
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Next
                    ),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${testTagPrefix}_hex_input")
                )
            }

            // Precise Numeric R, G, B Fields Row (Replacing Sliders)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = rInput,
                    onValueChange = { input ->
                        rInput = input
                        val value = input.toIntOrNull()
                        if (value != null && value in 0..255) {
                            onRgbChanged(value, slot.g, slot.b)
                        }
                    },
                    label = { Text("R (0-255)", color = Color(0xFFE53935), fontWeight = FontWeight.Bold, fontSize = 11.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${testTagPrefix}_r_input")
                )

                OutlinedTextField(
                    value = gInput,
                    onValueChange = { input ->
                        gInput = input
                        val value = input.toIntOrNull()
                        if (value != null && value in 0..255) {
                            onRgbChanged(slot.r, value, slot.b)
                        }
                    },
                    label = { Text("G (0-255)", color = Color(0xFF43A047), fontWeight = FontWeight.Bold, fontSize = 11.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${testTagPrefix}_g_input")
                )

                OutlinedTextField(
                    value = bInput,
                    onValueChange = { input ->
                        bInput = input
                        val value = input.toIntOrNull()
                        if (value != null && value in 0..255) {
                            onRgbChanged(slot.r, slot.g, value)
                        }
                    },
                    label = { Text("B (0-255)", color = Color(0xFF1E88E5), fontWeight = FontWeight.Bold, fontSize = 11.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${testTagPrefix}_b_input")
                )
            }

            // CIELAB Readouts Chip Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = String.format(Locale.US, "L*: %.1f", slot.lab.first),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = String.format(Locale.US, "a*: %+.1f", slot.lab.second),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = String.format(Locale.US, "b*: %+.1f", slot.lab.third),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SplitComparisonBanner(
    refColor: Color,
    refHex: String,
    sampleColor: Color,
    sampleHex: String
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("split_comparison_banner"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Side-by-Side Visual Boundary",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, Color.Black.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(refColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Reference\n$refHex",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark(refColor)) Color.White else Color.Black,
                        fontFamily = FontFamily.Monospace,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(sampleColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Sample\n$sampleHex",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark(sampleColor)) Color.White else Color.Black,
                        fontFamily = FontFamily.Monospace,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        }
    }
}

private enum class DeltaCategory(val displayName: String, val testTag: String) {
    LAB("LAB", "diff_tab_lab"),
    RGB("RGB", "diff_tab_rgb"),
    HSV("HSV", "diff_tab_hsv"),
    CMYK("CMYK", "diff_tab_cmyk")
}

@Composable
private fun DeltaEResultCard(
    result: ColorDifferenceMath.DeltaEResult,
    rgbDiff: ColorDifferenceMath.RgbChannelDifference,
    hsvDiff: ColorDifferenceMath.HsvChannelDifference,
    cmykDiff: ColorDifferenceMath.CmykChannelDifference,
    refSlot: ColorSlotState,
    sampleSlot: ColorSlotState
) {
    val toleranceColor = when (result.toleranceLevel) {
        ColorDifferenceMath.ToleranceLevel.EXCELLENT -> Color(0xFF2E7D32)
        ColorDifferenceMath.ToleranceLevel.GOOD -> Color(0xFF388E3C)
        ColorDifferenceMath.ToleranceLevel.ACCEPTABLE -> Color(0xFFF57C00)
        ColorDifferenceMath.ToleranceLevel.NOTICEABLE -> Color(0xFFE65100)
        ColorDifferenceMath.ToleranceLevel.SIGNIFICANT -> Color(0xFFC62828)
    }

    var selectedCategory by remember { mutableStateOf(DeltaCategory.LAB) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("delta_e_result_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        border = BorderStroke(1.dp, toleranceColor.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Total Color Difference",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = String.format(Locale.US, "ΔE*ab = %.2f", result.deltaE),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace,
                        color = toleranceColor
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = toleranceColor.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, toleranceColor)
                ) {
                    Text(
                        text = result.perceptionRating,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = toleranceColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Text(
                text = result.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

            // Categories Selector: [ LAB ] | [ RGB ] | [ HSV ] | [ CMYK ]
            ScrollableTabRow(
                selectedTabIndex = selectedCategory.ordinal,
                edgePadding = 4.dp,
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                contentColor = MaterialTheme.colorScheme.primary,
                divider = {},
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                    .testTag("color_difference_tab_row")
            ) {
                DeltaCategory.entries.forEach { category ->
                    Tab(
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = category },
                        text = {
                            Text(
                                text = category.displayName,
                                fontWeight = if (selectedCategory == category) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 13.sp
                            )
                        },
                        modifier = Modifier.testTag(category.testTag)
                    )
                }
            }

            // Category Delta Grid
            when (selectedCategory) {
                DeltaCategory.LAB -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DeltaMetricChip(
                                label = "ΔL* (Lightness)",
                                value = String.format(Locale.US, "%+.2f", result.deltaL),
                                sub = if (result.deltaL > 0) "Lighter" else if (result.deltaL < 0) "Darker" else "Identical",
                                detail = "Ref: ${String.format(Locale.US, "%.1f", refSlot.lab.first)} → ${String.format(Locale.US, "%.1f", sampleSlot.lab.first)}",
                                modifier = Modifier.weight(1f)
                            )
                            DeltaMetricChip(
                                label = "Δa* (Red/Green)",
                                value = String.format(Locale.US, "%+.2f", result.deltaA),
                                sub = if (result.deltaA > 0) "Redder" else if (result.deltaA < 0) "Greener" else "Identical",
                                detail = "Ref: ${String.format(Locale.US, "%+.1f", refSlot.lab.second)} → ${String.format(Locale.US, "%+.1f", sampleSlot.lab.second)}",
                                modifier = Modifier.weight(1f)
                            )
                            DeltaMetricChip(
                                label = "Δb* (Yellow/Blue)",
                                value = String.format(Locale.US, "%+.2f", result.deltaB),
                                sub = if (result.deltaB > 0) "Yellower" else if (result.deltaB < 0) "Bluer" else "Identical",
                                detail = "Ref: ${String.format(Locale.US, "%+.1f", refSlot.lab.third)} → ${String.format(Locale.US, "%+.1f", sampleSlot.lab.third)}",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DeltaMetricChip(
                                label = "ΔC* (Chroma)",
                                value = String.format(Locale.US, "%+.2f", result.deltaC),
                                sub = if (result.deltaC > 0) "More Vivid" else if (result.deltaC < 0) "More Muted" else "Identical",
                                detail = "Chroma divergence",
                                modifier = Modifier.weight(1f)
                            )
                            DeltaMetricChip(
                                label = "ΔH* (Metric Hue)",
                                value = String.format(Locale.US, "%.2f", result.deltaH),
                                sub = "Hue divergence",
                                detail = "Arc distance",
                                modifier = Modifier.weight(1f)
                            )
                            DeltaMetricChip(
                                label = "Formula",
                                value = "CIE 1976",
                                sub = "Standard LAB",
                                detail = "D65 Illuminant",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                DeltaCategory.RGB -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DeltaMetricChip(
                                label = "ΔR (Red Channel)",
                                value = String.format(Locale.US, "%+d", rgbDiff.deltaR),
                                sub = rgbDiff.helperTextR,
                                detail = "Ref: ${rgbDiff.refR} → ${rgbDiff.testR}",
                                modifier = Modifier.weight(1f)
                            )
                            DeltaMetricChip(
                                label = "ΔG (Green Channel)",
                                value = String.format(Locale.US, "%+d", rgbDiff.deltaG),
                                sub = rgbDiff.helperTextG,
                                detail = "Ref: ${rgbDiff.refG} → ${rgbDiff.testG}",
                                modifier = Modifier.weight(1f)
                            )
                            DeltaMetricChip(
                                label = "ΔB (Blue Channel)",
                                value = String.format(Locale.US, "%+d", rgbDiff.deltaB),
                                sub = rgbDiff.helperTextB,
                                detail = "Ref: ${rgbDiff.refB} → ${rgbDiff.testB}",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DeltaMetricChip(
                                label = "sRGB Distance (ΔE_rgb)",
                                value = String.format(Locale.US, "%.1f", rgbDiff.euclideanDistance),
                                sub = "Euclidean 3D Vector",
                                detail = "√(ΔR² + ΔG² + ΔB²)",
                                modifier = Modifier.weight(1.3f)
                            )
                            DeltaMetricChip(
                                label = "Sample Comparison",
                                value = "${refSlot.hex} vs ${sampleSlot.hex}",
                                sub = "Hexadecimal sRGB",
                                detail = "Raw 24-bit codes",
                                modifier = Modifier.weight(1.7f)
                            )
                        }
                    }
                }

                DeltaCategory.HSV -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DeltaMetricChip(
                                label = "ΔH (Hue)",
                                value = String.format(Locale.US, "%+.1f°", hsvDiff.deltaH),
                                sub = hsvDiff.helperTextH,
                                detail = "${String.format(Locale.US, "%.0f°", hsvDiff.refH)} → ${String.format(Locale.US, "%.0f°", hsvDiff.testH)}",
                                modifier = Modifier.weight(1f)
                            )
                            DeltaMetricChip(
                                label = "ΔS (Saturation)",
                                value = String.format(Locale.US, "%+.1f%%", hsvDiff.deltaS),
                                sub = hsvDiff.helperTextS,
                                detail = "${String.format(Locale.US, "%.0f%%", hsvDiff.refS)} → ${String.format(Locale.US, "%.0f%%", hsvDiff.testS)}",
                                modifier = Modifier.weight(1f)
                            )
                            DeltaMetricChip(
                                label = "ΔV (Brightness)",
                                value = String.format(Locale.US, "%+.1f%%", hsvDiff.deltaV),
                                sub = hsvDiff.helperTextV,
                                detail = "${String.format(Locale.US, "%.0f%%", hsvDiff.refV)} → ${String.format(Locale.US, "%.0f%%", hsvDiff.testV)}",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Color Wheel Geometry:",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 9.5.sp
                                )
                                Text(
                                    text = "ΔH calculates the shortest circular arc along the 360° color wheel (-180° to +180°).",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 9.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                DeltaCategory.CMYK -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DeltaMetricChip(
                                label = "ΔC (Cyan)",
                                value = String.format(Locale.US, "%+d%%", cmykDiff.deltaC),
                                sub = cmykDiff.helperTextC,
                                detail = "${cmykDiff.refC}% → ${cmykDiff.testC}%",
                                modifier = Modifier.weight(1f)
                            )
                            DeltaMetricChip(
                                label = "ΔM (Magenta)",
                                value = String.format(Locale.US, "%+d%%", cmykDiff.deltaM),
                                sub = cmykDiff.helperTextM,
                                detail = "${cmykDiff.refM}% → ${cmykDiff.testM}%",
                                modifier = Modifier.weight(1f)
                            )
                            DeltaMetricChip(
                                label = "ΔY (Yellow)",
                                value = String.format(Locale.US, "%+d%%", cmykDiff.deltaY),
                                sub = cmykDiff.helperTextY,
                                detail = "${cmykDiff.refY}% → ${cmykDiff.testY}%",
                                modifier = Modifier.weight(1f)
                            )
                            DeltaMetricChip(
                                label = "ΔK (Black)",
                                value = String.format(Locale.US, "%+d%%", cmykDiff.deltaK),
                                sub = cmykDiff.helperTextK,
                                detail = "${cmykDiff.refK}% → ${cmykDiff.testK}%",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Print Subtractive Separation:",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 9.5.sp
                                )
                                Text(
                                    text = "Cyan, Magenta, Yellow, Key/Black ink process separation differences.",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 9.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Saved Measurement Card Item in the LazyColumn, exactly matching the Lux Meter UI style.
 */
@Composable
private fun SavedMeasurementCardItem(
    measurement: DeltaEMeasurement,
    onLoad: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val refColor = remember(measurement.referenceColorHex) {
        try {
            Color(android.graphics.Color.parseColor(measurement.referenceColorHex))
        } catch (e: Exception) {
            Color.Gray
        }
    }
    val sampleColor = remember(measurement.sampleColorHex) {
        try {
            Color(android.graphics.Color.parseColor(measurement.sampleColorHex))
        } catch (e: Exception) {
            Color.Gray
        }
    }

    val formattedDate = remember(measurement.timestamp) {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        sdf.format(Date(measurement.timestamp))
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("saved_measurement_card_${measurement.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header: Title, Rename, Delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = measurement.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onRename() }
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onRename,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Rename",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Colors Comparison Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Reference swatch
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(refColor)
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), CircleShape)
                    )
                    Text(
                        text = "Ref: ${measurement.referenceColorHex}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Sample swatch
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(sampleColor)
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), CircleShape)
                    )
                    Text(
                        text = "Sample: ${measurement.sampleColorHex}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // ΔE Value & Date Footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = String.format(Locale.US, "ΔE*ab = %.2f", measurement.deltaEValue),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.primary
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    TextButton(
                        onClick = onLoad,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Load", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun DeltaMetricChip(
    label: String,
    value: String,
    sub: String,
    detail: String? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 9.5.sp,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
        Text(
            text = sub,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            fontSize = 9.sp,
            maxLines = 1
        )
        if (detail != null) {
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline,
                fontFamily = FontFamily.Monospace,
                fontSize = 8.sp,
                maxLines = 1
            )
        }
    }
}

private data class PresetColorPair(
    val title: String,
    val refHex: String,
    val sampleHex: String
)

@Composable
private fun StandardPresetsDialog(
    onDismiss: () -> Unit,
    onSelectPreset: (refHex: String, sampleHex: String) -> Unit
) {
    val presets = listOf(
        PresetColorPair("Industry Tolerance (Subtle)", "#4A90E2", "#4C95E8"),
        PresetColorPair("Textile Pass/Fail Standard", "#D32F2F", "#C62828"),
        PresetColorPair("Plastic Molding Variance", "#388E3C", "#43A047"),
        PresetColorPair("Coating Fading Simulation", "#FBC02D", "#FFF59D"),
        PresetColorPair("Complementary Opposites", "#1976D2", "#F57C00")
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Standard Color Pairs") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Select an industry reference pair to inspect CIELAB ΔE calculation behavior:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                presets.forEach { preset ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectPreset(preset.refHex, preset.sampleHex) },
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color(android.graphics.Color.parseColor(preset.refHex)))
                            )
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color(android.graphics.Color.parseColor(preset.sampleHex)))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = preset.title,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${preset.refHex} vs ${preset.sampleHex}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

private fun isDark(color: Color): Boolean {
    val luminance = 0.299 * color.red + 0.587 * color.green + 0.114 * color.blue
    return luminance < 0.5
}
