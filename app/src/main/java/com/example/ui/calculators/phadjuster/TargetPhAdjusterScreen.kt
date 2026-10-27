package com.example.ui.calculators.phadjuster

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TargetPhAdjusterScreen(
    viewModel: TargetPhAdjusterViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()

    var showTheoryModal by remember { mutableStateOf(false) }

    if (showTheoryModal) {
        ModalBottomSheet(
            onDismissRequest = { showTheoryModal = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            TheoryBottomSheetContent()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Colorize,
                                    contentDescription = "Pipette Icon",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Target pH Adjuster",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (state.isBuffered) "Adjust buffered solution pH (buffer capacity)" else "Calculate stock volume to reach target pH",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("back_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Navigate Back"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showTheoryModal = true },
                        modifier = Modifier.testTag("theory_button")
                    ) {
                        Icon(
                            Icons.Outlined.Info,
                            contentDescription = "Calculation Theory"
                        )
                    }
                    IconButton(
                        onClick = { viewModel.resetDefaults() },
                        modifier = Modifier.testTag("reset_button")
                    ) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "Reset Inputs"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Buffer Name Banner if arriving from Buffer Screen
            if (state.isBuffered && !state.bufferName.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Science,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = state.bufferName ?: "Buffer",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "Parameters imported from Buffer Preparation",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }

            // Quick Presets Row
            PresetsSection(
                isBuffered = state.isBuffered,
                onSelectUnbufferedPreset = { initVol, initPh, targetPh, stockM ->
                    viewModel.applyPreset(initVol, initPh, targetPh, stockM)
                },
                onSelectBufferedPreset = { name, pKa, initPh, targetPh, bufM, initVol, stockM ->
                    viewModel.applyBufferPreset(name, pKa, initPh, targetPh, bufM, initVol, stockM)
                }
            )

            // Screen Layout & Inputs Card
            InputParametersCard(
                state = state,
                viewModel = viewModel
            )

            // Buffer Capacity Warning Card (Optimal Range Check)
            val result = state.result
            if (result != null && result.isBuffered && result.bufferCapacityWarning != null && result.errorMessage == null) {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDark) Color(0xFF3E2713) else Color(0xFFFFF4E5)
                    ),
                    border = BorderStroke(1.dp, if (isDark) Color(0xFF8C531D) else Color(0xFFFFCC80)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("buffer_range_warning_card")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = if (isDark) Color(0xFFFFB74D) else Color(0xFFE65100),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = result.bufferCapacityWarning,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = if (isDark) Color(0xFFFFE0B2) else Color(0xFFE65100)
                        )
                    }
                }
            }

            // Result Display
            if (result != null) {
                if (result.errorMessage != null) {
                    ErrorCard(errorMessage = result.errorMessage)
                } else {
                    HighlightedResultCard(
                        result = result,
                        context = context
                    )

                    // Empirical Stock Calibration (In-situ Standardization) Section
                    if (result.agentType != PhAdjustmentAgentType.NONE && result.volumeMl > 0.0) {
                        EmpiricalStockCalibrationCard(
                            state = state,
                            result = result,
                            viewModel = viewModel,
                            context = context
                        )
                    }

                    AdditionalDetailsCard(result = result)
                }
            } else if (state.initialVolumeError != null || state.initialPhError != null ||
                state.targetPhError != null || state.stockMolarityError != null ||
                state.bufferPkaError != null || state.bufferMolarityError != null
            ) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Please correct the input errors above to calculate required volume.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PresetsSection(
    isBuffered: Boolean,
    onSelectUnbufferedPreset: (Double, Double, Double, Double) -> Unit,
    onSelectBufferedPreset: (String, Double, Double, Double, Double, Double, Double) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = if (isBuffered) "Common Buffer Adjustments" else "Common Unbuffered Adjustments",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isBuffered) {
                SuggestionChip(
                    onClick = {
                        onSelectBufferedPreset("POPSO Buffer", 7.80, 7.80, 8.20, 0.10, 1000.0, 1.0)
                    },
                    label = { Text("POPSO (1L, 0.1M, pH 7.8 → 8.2)") },
                    modifier = Modifier.testTag("preset_popso_8_2")
                )
                SuggestionChip(
                    onClick = {
                        onSelectBufferedPreset("Phosphate Buffer (PBS)", 7.20, 7.20, 7.40, 0.05, 500.0, 1.0)
                    },
                    label = { Text("PBS (500mL, 0.05M, pH 7.2 → 7.4)") },
                    modifier = Modifier.testTag("preset_pbs_7_4")
                )
                SuggestionChip(
                    onClick = {
                        onSelectBufferedPreset("Tris Buffer", 8.06, 8.06, 7.50, 0.10, 500.0, 1.0)
                    },
                    label = { Text("Tris (500mL, 0.1M, pH 8.06 → 7.50)") },
                    modifier = Modifier.testTag("preset_tris_7_5")
                )
                SuggestionChip(
                    onClick = {
                        onSelectBufferedPreset("HEPES Buffer", 7.55, 7.55, 7.20, 0.05, 250.0, 0.5)
                    },
                    label = { Text("HEPES (250mL, 0.05M, pH 7.55 → 7.20)") },
                    modifier = Modifier.testTag("preset_hepes_7_2")
                )
            } else {
                SuggestionChip(
                    onClick = { onSelectUnbufferedPreset(100.0, 7.0, 4.0, 1.0) },
                    label = { Text("Water to pH 4.0 (1M HCl)") },
                    icon = {
                        Icon(
                            Icons.Default.ArrowDownward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("preset_water_to_4")
                )
                SuggestionChip(
                    onClick = { onSelectUnbufferedPreset(100.0, 7.0, 10.0, 1.0) },
                    label = { Text("Water to pH 10.0 (1M NaOH)") },
                    icon = {
                        Icon(
                            Icons.Default.ArrowUpward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("preset_water_to_10")
                )
                SuggestionChip(
                    onClick = { onSelectUnbufferedPreset(100.0, 12.0, 10.0, 1.0) },
                    label = { Text("Neutralize pH 12 → 10 (1M HCl)") },
                    modifier = Modifier.testTag("preset_neutralize_12_10")
                )
                SuggestionChip(
                    onClick = { onSelectUnbufferedPreset(500.0, 7.4, 2.0, 6.0) },
                    label = { Text("500 mL pH 7.4 → 2.0 (6M)") },
                    modifier = Modifier.testTag("preset_acidify_500")
                )
            }
        }
    }
}

@Composable
private fun InputParametersCard(
    state: TargetPhAdjusterUiState,
    viewModel: TargetPhAdjusterViewModel
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Mode Toggle Header
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Solution Type",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mode_segmented_button_row")
                ) {
                    SegmentedButton(
                        selected = !state.isBuffered,
                        onClick = { viewModel.onModeToggle(false) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("mode_unbuffered")
                    ) {
                        Text(
                            text = "Unbuffered Solution",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }

                    SegmentedButton(
                        selected = state.isBuffered,
                        onClick = { viewModel.onModeToggle(true) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("mode_buffered")
                    ) {
                        Text(
                            text = "Buffered Solution",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            // Buffer-Specific Inputs if Buffered Mode is Active
            if (state.isBuffered) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Buffer Properties (Buffer Capacity)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = state.bufferPkaInput,
                            onValueChange = { viewModel.onBufferPkaChange(it) },
                            label = { Text("Buffer pKa") },
                            placeholder = { Text("e.g. 7.80") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            isError = state.bufferPkaError != null,
                            supportingText = state.bufferPkaError?.let { { Text(it) } },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("input_buffer_pka")
                        )

                        OutlinedTextField(
                            value = state.bufferMolarityInput,
                            onValueChange = { viewModel.onBufferMolarityChange(it) },
                            label = { Text("Buffer Conc. (M)") },
                            placeholder = { Text("0.10") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            isError = state.bufferMolarityError != null,
                            supportingText = state.bufferMolarityError?.let { { Text(it) } },
                            trailingIcon = {
                                Text(
                                    text = "M",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(end = 12.dp)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("input_buffer_molarity")
                        )
                    }

                    // Common Buffer pKa Selector Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            Triple("POPSO", 7.80, "POPSO Buffer"),
                            Triple("Phosphate", 7.20, "Phosphate Buffer"),
                            Triple("Tris", 8.06, "Tris Buffer"),
                            Triple("HEPES", 7.55, "HEPES Buffer"),
                            Triple("Citrate", 3.13, "Citric Acid Buffer"),
                            Triple("Acetate", 4.76, "Acetate Buffer")
                        ).forEach { (label, pKaVal, _) ->
                            val isSelected = state.bufferPkaInput.trim() == String.format(Locale.US, "%.2f", pKaVal)
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    viewModel.onBufferPkaChange(String.format(Locale.US, "%.2f", pKaVal))
                                },
                                label = { Text("$label ($pKaVal)") },
                                modifier = Modifier.testTag("chip_pka_${label.lowercase()}")
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            }

            // Initial Volume
            OutlinedTextField(
                value = state.initialVolumeInput,
                onValueChange = { viewModel.onInitialVolumeChange(it) },
                label = { Text("Initial Volume of Solution (mL)") },
                placeholder = { Text("e.g. 100.0") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                isError = state.initialVolumeError != null,
                supportingText = state.initialVolumeError?.let { { Text(it) } },
                trailingIcon = {
                    Text(
                        text = "mL",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_initial_volume")
            )

            // Initial pH and Target pH in a Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = state.initialPhInput,
                    onValueChange = { viewModel.onInitialPhChange(it) },
                    label = { Text("Initial pH") },
                    placeholder = { Text("7.0") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = state.initialPhError != null,
                    supportingText = state.initialPhError?.let { { Text(it) } },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_initial_ph")
                )

                OutlinedTextField(
                    value = state.targetPhInput,
                    onValueChange = { viewModel.onTargetPhChange(it) },
                    label = { Text("Target pH") },
                    placeholder = { Text("4.0") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = state.targetPhError != null,
                    supportingText = state.targetPhError?.let { { Text(it) } },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_target_ph")
                )
            }

            // Stock Solution Concentration
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = state.stockMolarityInput,
                    onValueChange = { viewModel.onStockMolarityChange(it) },
                    label = { Text("Stock Solution Concentration (M)") },
                    placeholder = { Text("1.0") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = state.stockMolarityError != null,
                    supportingText = state.stockMolarityError?.let { { Text(it) } },
                    trailingIcon = {
                        Text(
                            text = "M (mol/L)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 12.dp)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_stock_molarity")
                )

                // Calibrated Stock Badge / Chip (In-situ Standardization Feedback)
                val calibInfo = state.calibrationInfo
                if (calibInfo != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calibrated_stock_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Verified,
                                    contentDescription = "Calibrated",
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = calibInfo.getFormattedBadgeText(),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                            IconButton(
                                onClick = { viewModel.resetStockCalibration() },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("reset_calibrated_stock_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Reset Calibrated Stock Concentration",
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Quick stock molarity chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("0.1", "0.5", "1.0", "2.0", "6.0", "12.0").forEach { stockVal ->
                        val isSelected = state.stockMolarityInput.trim() == stockVal && state.calibrationInfo == null
                        FilterChip(
                            selected = isSelected,
                            onClick = { viewModel.onStockMolarityChange(stockVal) },
                            label = { Text("$stockVal M") },
                            modifier = Modifier.testTag("chip_stock_$stockVal")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmpiricalStockCalibrationCard(
    state: TargetPhAdjusterUiState,
    result: TargetPhAdjustmentResult,
    viewModel: TargetPhAdjusterViewModel,
    context: Context
) {
    var expanded by remember { mutableStateOf(false) }
    val isOutputInUl = result.volumeMl < 1.0 && result.volumeMl > 0.0
    val unitLabel = if (isOutputInUl) "µL" else "mL"
    val expectedFormatted = if (isOutputInUl) {
        String.format(Locale.US, "%.2f µL", result.volumeUl)
    } else {
        String.format(Locale.US, "%.3f mL", result.volumeMl)
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("empirical_calibration_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Expandable Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("empirical_calibration_header"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Calibrate Stock Solution (Did you use a different volume?)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse Calibration" else "Expand Calibration",
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    Text(
                        text = "In-situ Standardization: Theoretical volume is $expectedFormatted. Enter the actual volume required on your pH meter to back-calculate the true molarity of your stock ${result.agentType.label.lowercase()}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                    )

                    OutlinedTextField(
                        value = state.actualVolumeUsedInput,
                        onValueChange = { viewModel.onActualVolumeUsedChange(it) },
                        label = { Text("Actual Volume Used ($unitLabel)") },
                        placeholder = { Text("e.g. $expectedFormatted") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        isError = state.actualVolumeError != null,
                        supportingText = state.actualVolumeError?.let { { Text(it) } },
                        trailingIcon = {
                            Text(
                                text = unitLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(end = 12.dp)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_actual_volume_used")
                    )

                    Button(
                        onClick = {
                            viewModel.calibrateStockMolarity(isInputInMicroliters = isOutputInUl)
                            val updatedCalib = viewModel.uiState.value.calibrationInfo
                            if (updatedCalib != null && viewModel.uiState.value.actualVolumeError == null) {
                                Toast.makeText(
                                    context,
                                    updatedCalib.getFormattedBadgeText(),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("update_stock_molarity_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Update Stock Molarity",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HighlightedResultCard(
    result: TargetPhAdjustmentResult,
    context: Context
) {
    val isDark = isSystemInDarkTheme()

    val (cardContainerColor, cardContentColor, borderColor, agentBadgeColor, agentBadgeContent) = when (result.agentType) {
        PhAdjustmentAgentType.ACID -> {
            if (isDark) {
                Tuple5(
                    Color(0xFF381E24),
                    Color(0xFFFFD8E4),
                    Color(0xFF8C1D40),
                    Color(0xFF8C1D40),
                    Color(0xFFFFD8E4)
                )
            } else {
                Tuple5(
                    Color(0xFFFFF0F4),
                    Color(0xFF3B0715),
                    Color(0xFFFFB2C9),
                    Color(0xFFFFD8E4),
                    Color(0xFF8C1D40)
                )
            }
        }
        PhAdjustmentAgentType.BASE -> {
            if (isDark) {
                Tuple5(
                    Color(0xFF13283E),
                    Color(0xFFD2E4FF),
                    Color(0xFF1B65A5),
                    Color(0xFF1B65A5),
                    Color(0xFFD2E4FF)
                )
            } else {
                Tuple5(
                    Color(0xFFF0F5FF),
                    Color(0xFF001D36),
                    Color(0xFFB5D4FF),
                    Color(0xFFD2E4FF),
                    Color(0xFF00497D)
                )
            }
        }
        PhAdjustmentAgentType.NONE -> {
            if (isDark) {
                Tuple5(
                    Color(0xFF1F2922),
                    Color(0xFFC7E8D2),
                    Color(0xFF2E6340),
                    Color(0xFF2E6340),
                    Color(0xFFC7E8D2)
                )
            } else {
                Tuple5(
                    Color(0xFFF1F8F3),
                    Color(0xFF0B2B16),
                    Color(0xFFA5D6A7),
                    Color(0xFFE8F5E9),
                    Color(0xFF1B5E20)
                )
            }
        }
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cardContainerColor),
        border = BorderStroke(1.5.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("result_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header with instruction and copy button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = String.format(
                            Locale.US,
                            "To adjust from pH %.2f to pH %.2f:",
                            result.initialPh,
                            result.targetPh
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = cardContentColor
                    )
                    if (result.isBuffered) {
                        Text(
                            text = result.bufferName?.let { "Buffered ($it, pKa ${result.bufferPka})" } ?: "Buffered Solution (pKa ${result.bufferPka})",
                            style = MaterialTheme.typography.labelSmall,
                            color = cardContentColor.copy(alpha = 0.85f)
                        )
                    }
                }

                IconButton(
                    onClick = {
                        val summaryText = buildString {
                            appendLine("Target pH Adjustment:")
                            if (result.isBuffered) {
                                appendLine("Mode: Buffered Solution (${result.bufferName ?: "Buffer"}, pKa ${result.bufferPka}, ${result.bufferMolarity} M)")
                            } else {
                                appendLine("Mode: Unbuffered Solution")
                            }
                            appendLine("Initial: ${result.initialVolumeMl} mL at pH ${String.format(Locale.US, "%.2f", result.initialPh)}")
                            appendLine("Target pH: ${String.format(Locale.US, "%.2f", result.targetPh)}")
                            if (result.agentType == PhAdjustmentAgentType.NONE) {
                                appendLine("No reagent needed (already at target pH).")
                            } else {
                                appendLine("Add ${result.getFormattedVolume()} of ${result.stockMolarity} M Stock ${result.agentType.label}")
                                if (result.isBuffered) {
                                    appendLine("Moles of Titrant Added: ${String.format(Locale.US, "%.4e mol", result.molesTitrantAdded)}")
                                }
                                appendLine("Final Total Volume: ${String.format(Locale.US, "%.3f", result.finalVolumeMl)} mL")
                            }
                        }
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("pH Adjustment", summaryText))
                        Toast.makeText(context, "Copied protocol to clipboard", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.testTag("copy_result_button")
                ) {
                    Icon(
                        Icons.Outlined.ContentCopy,
                        contentDescription = "Copy Protocol",
                        tint = cardContentColor
                    )
                }
            }

            // Big Volume Display
            if (result.agentType == PhAdjustmentAgentType.NONE) {
                Text(
                    text = "Solution is already at target pH (No reagent needed)",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = cardContentColor
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = agentBadgeColor,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Add Stock ${result.agentType.label}:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = agentBadgeContent
                        )
                        Text(
                            text = result.getFormattedVolume(),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = agentBadgeContent
                        )
                        Text(
                            text = "of ${result.stockMolarity} M Stock ${result.agentType.label} (e.g. ${if (result.agentType == PhAdjustmentAgentType.ACID) "HCl" else "NaOH"})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = agentBadgeContent
                        )
                    }
                }
            }

            // Metrics row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Final Total Volume",
                        style = MaterialTheme.typography.labelSmall,
                        color = cardContentColor.copy(alpha = 0.8f)
                    )
                    Text(
                        text = String.format(Locale.US, "%.3f mL", result.finalVolumeMl),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = cardContentColor
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (result.isBuffered) "Moles Added" else if (result.agentType == PhAdjustmentAgentType.ACID) "Target [H⁺]" else "Target [OH⁻]",
                        style = MaterialTheme.typography.labelSmall,
                        color = cardContentColor.copy(alpha = 0.8f)
                    )
                    Text(
                        text = if (result.isBuffered) {
                            String.format(Locale.US, "%.3e mol", result.molesTitrantAdded)
                        } else {
                            String.format(Locale.US, "%.2e M", result.targetIonConcentration)
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = cardContentColor
                    )
                }
            }
        }
    }
}

@Composable
private fun AdditionalDetailsCard(
    result: TargetPhAdjustmentResult
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (result.isBuffered) "Buffer Equilibrium & Capacity Breakdown" else "Calculation Breakdown & Stoichiometry",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            if (result.isBuffered) {
                result.bufferName?.let {
                    DetailRow(label = "Buffer System:", value = it)
                }
                result.bufferPka?.let {
                    DetailRow(label = "Buffer pKa:", value = String.format(Locale.US, "%.2f", it))
                    DetailRow(
                        label = "Optimal Buffering Range (pKa ± 1):",
                        value = String.format(Locale.US, "pH %.2f – %.2f", it - 1.0, it + 1.0)
                    )
                }
                result.bufferMolarity?.let {
                    DetailRow(label = "Buffer Molarity:", value = String.format(Locale.US, "%.3f M", it))
                    val totalMoles = it * (result.initialVolumeMl / 1000.0)
                    DetailRow(label = "Total Buffer Species:", value = String.format(Locale.US, "%.4e mol", totalMoles))
                }
                DetailRow(
                    label = "Initial Weak Acid [HA]:",
                    value = String.format(Locale.US, "%.4e mol", result.initialMolesHa)
                )
                DetailRow(
                    label = "Initial Conjugate Base [A⁻]:",
                    value = String.format(Locale.US, "%.4e mol", result.initialMolesA)
                )
                DetailRow(
                    label = "Titrant Moles Required:",
                    value = String.format(Locale.US, "%.4e mol", result.molesTitrantAdded)
                )
            }

            DetailRow(
                label = "Initial Solution Volume:",
                value = String.format(Locale.US, "%.2f mL", result.initialVolumeMl)
            )
            DetailRow(
                label = "Added Reagent Volume:",
                value = result.getFormattedVolume()
            )
            DetailRow(
                label = "Volume Expansion Ratio:",
                value = if (result.initialVolumeMl > 0) {
                    String.format(Locale.US, "+%.3f%%", (result.volumeMl / result.initialVolumeMl) * 100.0)
                } else "0.0%"
            )
            DetailRow(
                label = "Stock Reagent Molarity:",
                value = String.format(Locale.US, "%.3f M", result.stockMolarity)
            )
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ErrorCard(errorMessage: String) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}

@Composable
private fun TheoryBottomSheetContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Target pH Adjustment Theory",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "This tool calculates the volume of strong monoprotic acid (e.g., HCl) or strong monobasic base (e.g., NaOH) needed to shift either an unbuffered solution or a weak electrolyte buffer solution to an exact target pH.",
            style = MaterialTheme.typography.bodyMedium
        )

        // Section 1: Buffered Solution Theory
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
            )
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Buffered Solution (Buffer Capacity & Henderson-Hasselbalch):",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = "1. Initial moles: n_total = C_buf × V_init\n" +
                            "   ratio_init = 10^(pH_init - pKa)\n" +
                            "   n_HA_init = n_total / (1 + ratio_init)\n" +
                            "   n_A_init = n_total - n_HA_init\n\n" +
                            "2. Target ratio = 10^(pH_target - pKa)\n" +
                            "   If pH_target > pH_init (Add Base):\n" +
                            "   n_added = (ratio_target × n_HA_init - n_A_init) / (1 + ratio_target)\n" +
                            "   If pH_target < pH_init (Add Acid):\n" +
                            "   n_added = (n_A_init - ratio_target × n_HA_init) / (1 + ratio_target)\n\n" +
                            "3. Volume: V_added = n_added / C_stock",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        // Section 2: Unbuffered Solution Theory
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            )
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Unbuffered Solution (Charge / Mass Balance):",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Net Acidity = [H⁺] - [OH⁻]\n" +
                            "Acid: Numerator = ([H⁺]_target - [OH⁻]_target) - ([H⁺]_init - [OH⁻]_init)\n" +
                            "      Denominator = C_stock - ([H⁺]_target - [OH⁻]_target)\n\n" +
                            "Base: Numerator = ([OH⁻]_target - [H⁺]_target) - ([OH⁻]_init - [H⁺]_init)\n" +
                            "      Denominator = C_stock - ([OH⁻]_target - [H⁺]_target)\n\n" +
                            "V_added = V_init × (Numerator / Denominator)",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        // Section 3: Empirical Stock Calibration Theory
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)
            )
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Empirical Stock Calibration (In-situ Standardization):",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.tertiary
                )
                Text(
                    text = "Buffered Mode:\n" +
                            "C_actual = C_current × (V_calculated / V_actual)\n\n" +
                            "Unbuffered Mode:\n" +
                            "Acid: C_actual = (V_init / V_actual) × Δ([H⁺] - [OH⁻]) + ([H⁺]_target - [OH⁻]_target)\n" +
                            "Base: C_actual = (V_init / V_actual) × Δ([OH⁻] - [H⁺]) + ([OH⁻]_target - [H⁺]_target)",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

private data class Tuple5<A, B, C, D, E>(
    val a: A,
    val b: B,
    val c: C,
    val d: D,
    val e: E
)
