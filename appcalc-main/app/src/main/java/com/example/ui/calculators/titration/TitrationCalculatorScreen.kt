package com.example.ui.calculators.titration

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.ShareAction
import com.example.ui.components.TitrationTheoryContent
import com.example.ui.dashboard.LocalDashboardViewModel
import com.example.ui.theme.OutlineColor
import com.example.ui.theme.PrimaryPurple

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TitrationCalculatorScreen(
    viewModel: TitrationViewModel,
    onBack: () -> Unit
) {
    val selectedMode by viewModel.selectedMode.collectAsStateWithLifecycle()
    val dashboardViewModel = LocalDashboardViewModel.current
    val favorites by dashboardViewModel.favorites.collectAsStateWithLifecycle()
    val isFavorite = favorites.contains("titration")

    var showTheorySheet by remember { mutableStateOf(false) }
    var showWorkingsSheet by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Titration & Assay Suite",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = selectedMode.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("titration_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showTheorySheet = true },
                        modifier = Modifier.testTag("titration_theory_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = "Theory & Guidelines")
                    }
                    IconButton(
                        onClick = {
                            when (selectedMode) {
                                TitrationMode.UNIVERSAL -> viewModel.resetModeA()
                                TitrationMode.ASSAY_PURITY -> viewModel.resetModeB()
                                TitrationMode.STANDARD_PRESETS -> viewModel.loadPreset(viewModel.activePreset.value)
                                TitrationMode.BACK_TITRATION -> viewModel.resetModeD()
                            }
                        },
                        modifier = Modifier.testTag("titration_reset_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reset Inputs")
                    }
                    ShareAction(text = viewModel.generateShareSummary())
                    IconButton(
                        onClick = { dashboardViewModel.toggleFavorite("titration") },
                        modifier = Modifier.testTag("titration_favorite_button")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                            contentDescription = "Favorite",
                            tint = if (isFavorite) Color(0xFFFFC107) else OutlineColor
                        )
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
            // Mode Navigation Tabs
            ScrollableTabRow(
                selectedTabIndex = selectedMode.ordinal,
                edgePadding = 16.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("titration_mode_tabs"),
                divider = { HorizontalDivider() }
            ) {
                TitrationMode.values().forEach { mode ->
                    Tab(
                        selected = selectedMode == mode,
                        onClick = { viewModel.setSelectedMode(mode) },
                        text = {
                            Text(
                                text = mode.shortTitle,
                                fontWeight = if (selectedMode == mode) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1
                            )
                        },
                        icon = {
                            val icon = when (mode) {
                                TitrationMode.UNIVERSAL -> Icons.Default.Science
                                TitrationMode.ASSAY_PURITY -> Icons.Default.Verified
                                TitrationMode.STANDARD_PRESETS -> Icons.Default.AutoAwesome
                                TitrationMode.BACK_TITRATION -> Icons.Default.CompareArrows
                            }
                            Icon(icon, contentDescription = mode.title, modifier = Modifier.size(18.dp))
                        },
                        modifier = Modifier.testTag("tab_${mode.name.lowercase()}")
                    )
                }
            }

            // Scrollable Content for active mode
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                when (selectedMode) {
                    TitrationMode.UNIVERSAL -> UniversalTitrationContent(
                        viewModel = viewModel,
                        onShowWorkings = { showWorkingsSheet = true }
                    )
                    TitrationMode.ASSAY_PURITY -> AssayPurityContent(
                        viewModel = viewModel,
                        onShowWorkings = { showWorkingsSheet = true }
                    )
                    TitrationMode.STANDARD_PRESETS -> StandardPresetsContent(
                        viewModel = viewModel,
                        onShowWorkings = { showWorkingsSheet = true }
                    )
                    TitrationMode.BACK_TITRATION -> BackTitrationContent(
                        viewModel = viewModel,
                        onShowWorkings = { showWorkingsSheet = true }
                    )
                }
            }
        }
    }

    // Theory Bottom Sheet
    if (showTheorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showTheorySheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            TitrationTheoryContent()
        }
    }

    // Mathematical Workings & Formula Bottom Sheet
    if (showWorkingsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showWorkingsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            TitrationWorkingsSheet(viewModel = viewModel, mode = selectedMode)
        }
    }
}

// =========================================================================
// MODE A: UNIVERSAL TITRATION
// =========================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UniversalTitrationContent(
    viewModel: TitrationViewModel,
    onShowWorkings: () -> Unit
) {
    val rA by viewModel.modeARatioA.collectAsStateWithLifecycle()
    val rB by viewModel.modeARatioB.collectAsStateWithLifecycle()
    val tConc by viewModel.modeATitrantConc.collectAsStateWithLifecycle()
    val tConcUnit by viewModel.modeATitrantConcUnit.collectAsStateWithLifecycle()
    val tVol by viewModel.modeATitrantVol.collectAsStateWithLifecycle()
    val tVolUnit by viewModel.modeATitrantVolUnit.collectAsStateWithLifecycle()
    val aVol by viewModel.modeAAnalyteVol.collectAsStateWithLifecycle()
    val aVolUnit by viewModel.modeAAnalyteVolUnit.collectAsStateWithLifecycle()
    val result by viewModel.modeAResult.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Stoichiometry Section
        ElevatedCard(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Scale, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Reaction Stoichiometry", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = rA,
                        onValueChange = { viewModel.modeARatioA.value = it },
                        label = { Text("Titrant [a]") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("modeA_ratio_a")
                    )
                    Text(":", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    OutlinedTextField(
                        value = rB,
                        onValueChange = { viewModel.modeARatioB.value = it },
                        label = { Text("Analyte [b]") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("modeA_ratio_b")
                    )
                }

                // Quick Ratio Chips
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(1.0 to 1.0, 1.0 to 2.0, 2.0 to 1.0, 2.0 to 5.0, 1.0 to 6.0).forEach { (a, b) ->
                        val isSelected = (rA == a.toInt().toString() && rB == b.toInt().toString())
                        FilterChip(
                            selected = isSelected,
                            onClick = { viewModel.setModeAQuickRatio(a, b) },
                            label = { Text("${a.toInt()}:${b.toInt()}") },
                            modifier = Modifier.testTag("modeA_chip_${a.toInt()}_${b.toInt()}")
                        )
                    }
                }
            }
        }

        // Titrant Parameters Card
        ElevatedCard(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.WaterDrop, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Titrant (Buret)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }

                UnitInputRow(
                    label = "Concentration",
                    value = tConc,
                    onValueChange = { viewModel.modeATitrantConc.value = it },
                    selectedUnit = tConcUnit.label,
                    units = ConcUnit.values().map { it.label },
                    onUnitSelected = { label ->
                        viewModel.modeATitrantConcUnit.value = ConcUnit.values().first { it.label == label }
                    },
                    testTagPrefix = "modeA_titrant_conc"
                )

                UnitInputRow(
                    label = "Delivered Volume",
                    value = tVol,
                    onValueChange = { viewModel.modeATitrantVol.value = it },
                    selectedUnit = tVolUnit.label,
                    units = VolUnit.values().map { it.label },
                    onUnitSelected = { label ->
                        viewModel.modeATitrantVolUnit.value = VolUnit.values().first { it.label == label }
                    },
                    testTagPrefix = "modeA_titrant_vol"
                )
            }
        }

        // Analyte Parameters Card
        ElevatedCard(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Biotech, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Analyte Sample (Flask)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }

                UnitInputRow(
                    label = "Sample Aliquot Volume",
                    value = aVol,
                    onValueChange = { viewModel.modeAAnalyteVol.value = it },
                    selectedUnit = aVolUnit.label,
                    units = VolUnit.values().map { it.label },
                    onUnitSelected = { label ->
                        viewModel.modeAAnalyteVolUnit.value = VolUnit.values().first { it.label == label }
                    },
                    testTagPrefix = "modeA_analyte_vol"
                )
            }
        }

        // Result Hero Card
        ResultHeroCard(
            primaryTitle = "Analyte Molarity",
            primaryValue = if (result.isValid) String.format("%.4f M", result.analyteMolarity) else "--",
            secondaryItems = listOf(
                "Normality (N)" to if (result.isValid) String.format("%.4f N", result.analyteNormality) else "--",
                "Titrant Reacted" to if (result.isValid) String.format("%.3f mmol", result.titrantMmol) else "--",
                "Analyte Reacted" to if (result.isValid) String.format("%.3f mmol", result.analyteMmol) else "--",
                "Equivalence Ratio" to "$rA : $rB"
            ),
            onShowWorkings = onShowWorkings,
            testTag = "modeA_result_card"
        )
    }
}

// =========================================================================
// MODE B: ASSAY & SAMPLE PURITY
// =========================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AssayPurityContent(
    viewModel: TitrationViewModel,
    onShowWorkings: () -> Unit
) {
    val tConc by viewModel.modeBTitrantConc.collectAsStateWithLifecycle()
    val tConcUnit by viewModel.modeBTitrantConcUnit.collectAsStateWithLifecycle()
    val tVol by viewModel.modeBTitrantVol.collectAsStateWithLifecycle()
    val tVolUnit by viewModel.modeBTitrantVolUnit.collectAsStateWithLifecycle()
    val rA by viewModel.modeBRatioA.collectAsStateWithLifecycle()
    val rB by viewModel.modeBRatioB.collectAsStateWithLifecycle()
    val mw by viewModel.modeBAnalyteMw.collectAsStateWithLifecycle()
    val compoundSearch by viewModel.modeBCompoundSearch.collectAsStateWithLifecycle()
    val sampleType by viewModel.modeBSampleType.collectAsStateWithLifecycle()
    val sAmount by viewModel.modeBSampleAmount.collectAsStateWithLifecycle()
    val massUnit by viewModel.modeBSampleMassUnit.collectAsStateWithLifecycle()
    val volUnit by viewModel.modeBSampleVolUnit.collectAsStateWithLifecycle()
    val dilution by viewModel.modeBDilutionFactor.collectAsStateWithLifecycle()
    val result by viewModel.modeBResult.collectAsStateWithLifecycle()

    var showCompoundPicker by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Titrant & Reaction Details
        ElevatedCard(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Titrant & Stoichiometry", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                UnitInputRow(
                    label = "Titrant Concentration",
                    value = tConc,
                    onValueChange = { viewModel.modeBTitrantConc.value = it },
                    selectedUnit = tConcUnit.label,
                    units = ConcUnit.values().map { it.label },
                    onUnitSelected = { label ->
                        viewModel.modeBTitrantConcUnit.value = ConcUnit.values().first { it.label == label }
                    },
                    testTagPrefix = "modeB_titrant_conc"
                )

                UnitInputRow(
                    label = "Titrant Volume Consumed",
                    value = tVol,
                    onValueChange = { viewModel.modeBTitrantVol.value = it },
                    selectedUnit = tVolUnit.label,
                    units = VolUnit.values().map { it.label },
                    onUnitSelected = { label ->
                        viewModel.modeBTitrantVolUnit.value = VolUnit.values().first { it.label == label }
                    },
                    testTagPrefix = "modeB_titrant_vol"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = rA,
                        onValueChange = { viewModel.modeBRatioA.value = it },
                        label = { Text("Titrant [a]") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("modeB_ratio_a")
                    )
                    Text(":", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    OutlinedTextField(
                        value = rB,
                        onValueChange = { viewModel.modeBRatioB.value = it },
                        label = { Text("Analyte [b]") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("modeB_ratio_b")
                    )
                }
            }
        }

        // Analyte Identity & Molar Mass
        ElevatedCard(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Analyte Molar Mass (Mw)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    TextButton(
                        onClick = { showCompoundPicker = true },
                        modifier = Modifier.testTag("modeB_compound_library_button")
                    ) {
                        Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Compound Library")
                    }
                }

                if (compoundSearch.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Selected: $compoundSearch",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                            Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                OutlinedTextField(
                    value = mw,
                    onValueChange = { viewModel.modeBAnalyteMw.value = it },
                    label = { Text("Molecular Weight (g/mol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("modeB_mw_input")
                )
            }
        }

        // Sample Matrix & Dilution Factor
        ElevatedCard(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Sample Formulation & Matrix", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                // Sample Type Switch
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = sampleType == SampleInputType.SOLID_WEIGHT,
                        onClick = { viewModel.modeBSampleType.value = SampleInputType.SOLID_WEIGHT },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("modeB_toggle_solid")
                    ) {
                        Text("Solid (g/mg)")
                    }
                    SegmentedButton(
                        selected = sampleType == SampleInputType.LIQUID_VOLUME,
                        onClick = { viewModel.modeBSampleType.value = SampleInputType.LIQUID_VOLUME },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("modeB_toggle_liquid")
                    ) {
                        Text("Liquid (mL)")
                    }
                }

                if (sampleType == SampleInputType.SOLID_WEIGHT) {
                    UnitInputRow(
                        label = "Sample Weight",
                        value = sAmount,
                        onValueChange = { viewModel.modeBSampleAmount.value = it },
                        selectedUnit = massUnit.label,
                        units = MassUnit.values().map { it.label },
                        onUnitSelected = { label ->
                            viewModel.modeBSampleMassUnit.value = MassUnit.values().first { it.label == label }
                        },
                        testTagPrefix = "modeB_sample_mass"
                    )
                } else {
                    UnitInputRow(
                        label = "Sample Liquid Volume",
                        value = sAmount,
                        onValueChange = { viewModel.modeBSampleAmount.value = it },
                        selectedUnit = volUnit.label,
                        units = VolUnit.values().map { it.label },
                        onUnitSelected = { label ->
                            viewModel.modeBSampleVolUnit.value = VolUnit.values().first { it.label == label }
                        },
                        testTagPrefix = "modeB_sample_vol"
                    )
                }

                OutlinedTextField(
                    value = dilution,
                    onValueChange = { viewModel.modeBDilutionFactor.value = it },
                    label = { Text("Dilution Factor (e.g. 10 for 25 mL from 250 mL)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("modeB_dilution_factor")
                )
            }
        }

        // Result Hero Card
        val metricLabel = if (sampleType == SampleInputType.SOLID_WEIGHT) "Assay (% w/w)" else "Assay (% w/v)"
        ResultHeroCard(
            primaryTitle = metricLabel,
            primaryValue = if (result.isValid) String.format("%.2f %%", result.assayPercent) else "--",
            secondaryItems = listOf(
                "Pure Analyte Mass" to if (result.isValid) String.format("%.4f g (%.2f mg)", result.pureAnalyteGrams, result.pureAnalyteMg) else "--",
                "Analyte in Aliquot" to if (result.isValid) String.format("%.3f mmol", result.analyteMmolAliquot) else "--",
                "Total in Sample" to if (result.isValid) String.format("%.3f mmol", result.analyteMmolTotal) else "--",
                "Concentration (ppm)" to if (result.isValid && result.concentrationPpm > 0) String.format("%.1f mg/L", result.concentrationPpm) else "N/A"
            ),
            warningMessage = if (result.isPurityOver100) "Calculated purity exceeds 100%. Verify moisture content or possible over-titration endpoint." else null,
            onShowWorkings = onShowWorkings,
            testTag = "modeB_result_card"
        )
    }

    // Compound Library Dialog
    if (showCompoundPicker) {
        AlertDialog(
            onDismissRequest = { showCompoundPicker = false },
            title = { Text("Select Reference Compound") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TitrationReferenceData.commonCompounds.forEach { comp ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.selectCompoundPreset(comp)
                                    showCompoundPicker = false
                                }
                                .padding(vertical = 4.dp)
                                .testTag("compound_${comp.formula}")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(comp.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                    Text(comp.formula, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("${comp.molarMass} g/mol", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCompoundPicker = false }) {
                    Text("Close")
                }
            }
        )
    }
}

// =========================================================================
// MODE C: STANDARD LAB PRESETS
// =========================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StandardPresetsContent(
    viewModel: TitrationViewModel,
    onShowWorkings: () -> Unit
) {
    val activePreset by viewModel.activePreset.collectAsStateWithLifecycle()
    val tConc by viewModel.presetTitrantConc.collectAsStateWithLifecycle()
    val tVol by viewModel.presetTitrantVol.collectAsStateWithLifecycle()
    val sAmt by viewModel.presetSampleAmount.collectAsStateWithLifecycle()
    val dil by viewModel.presetDilutionFactor.collectAsStateWithLifecycle()
    val result by viewModel.presetResult.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Preset Horizontal Selector
        Text("Standard Analytical Methods", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().testTag("preset_chips_row")
        ) {
            items(TitrationReferenceData.standardPresets) { preset ->
                val isSelected = preset.id == activePreset.id
                FilterChip(
                    selected = isSelected,
                    onClick = { viewModel.loadPreset(preset) },
                    label = { Text(preset.title) },
                    leadingIcon = if (isSelected) {
                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null,
                    modifier = Modifier.testTag("preset_chip_${preset.id}")
                )
            }
        }

        // Active Protocol Detail Card
        ElevatedCard(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(activePreset.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = activePreset.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = activePreset.reactionEquation,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Indicator: ${activePreset.indicator}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Inputs Card for Active Protocol
        ElevatedCard(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Titration Readings", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                OutlinedTextField(
                    value = tConc,
                    onValueChange = { viewModel.presetTitrantConc.value = it },
                    label = { Text("${activePreset.titrantName} Conc (M)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("preset_titrant_conc")
                )

                OutlinedTextField(
                    value = tVol,
                    onValueChange = { viewModel.presetTitrantVol.value = it },
                    label = { Text("Delivered Titrant Volume (mL)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("preset_titrant_vol")
                )

                val sampleUnitLabel = if (activePreset.defaultSampleType == SampleInputType.LIQUID_VOLUME) "mL" else "g/mg"
                OutlinedTextField(
                    value = sAmt,
                    onValueChange = { viewModel.presetSampleAmount.value = it },
                    label = { Text("Sample Amount (${sampleUnitLabel})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("preset_sample_amount")
                )

                OutlinedTextField(
                    value = dil,
                    onValueChange = { viewModel.presetDilutionFactor.value = it },
                    label = { Text("Dilution Factor (1.0 = direct)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("preset_dilution_factor")
                )
            }
        }

        // Output Card
        ResultHeroCard(
            primaryTitle = if (result.isValid) result.primaryMetricLabel else "Assay Result",
            primaryValue = if (result.isValid) result.primaryMetricValue else "--",
            secondaryItems = if (result.isValid) result.secondaryMetrics else emptyList(),
            badgeText = if (result.isValid && result.interpretation.isNotBlank()) result.interpretation else null,
            onShowWorkings = onShowWorkings,
            testTag = "preset_result_card"
        )
    }
}

// =========================================================================
// MODE D: BACK-TITRATION
// =========================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BackTitrationContent(
    viewModel: TitrationViewModel,
    onShowWorkings: () -> Unit
) {
    val cT1 by viewModel.modeDInitialConcT1.collectAsStateWithLifecycle()
    val cUnitT1 by viewModel.modeDInitialConcUnitT1.collectAsStateWithLifecycle()
    val vT1 by viewModel.modeDInitialVolT1.collectAsStateWithLifecycle()
    val vUnitT1 by viewModel.modeDInitialVolUnitT1.collectAsStateWithLifecycle()

    val cT2 by viewModel.modeDBackConcT2.collectAsStateWithLifecycle()
    val cUnitT2 by viewModel.modeDBackConcUnitT2.collectAsStateWithLifecycle()
    val vT2 by viewModel.modeDBackVolT2.collectAsStateWithLifecycle()
    val vUnitT2 by viewModel.modeDBackVolUnitT2.collectAsStateWithLifecycle()

    val a1 by viewModel.modeDStep1RatioA1.collectAsStateWithLifecycle()
    val b by viewModel.modeDStep1RatioB.collectAsStateWithLifecycle()
    val a2 by viewModel.modeDStep2RatioA2.collectAsStateWithLifecycle()
    val c by viewModel.modeDStep2RatioC.collectAsStateWithLifecycle()

    val mw by viewModel.modeDAnalyteMw.collectAsStateWithLifecycle()
    val sAmt by viewModel.modeDSampleAmount.collectAsStateWithLifecycle()
    val massUnit by viewModel.modeDSampleMassUnit.collectAsStateWithLifecycle()
    val result by viewModel.modeDResult.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Step 1 Card
        ElevatedCard(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("1", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Initial Added Excess (Reagent 1)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }

                UnitInputRow(
                    label = "Reagent 1 Concentration",
                    value = cT1,
                    onValueChange = { viewModel.modeDInitialConcT1.value = it },
                    selectedUnit = cUnitT1.label,
                    units = ConcUnit.values().map { it.label },
                    onUnitSelected = { label ->
                        viewModel.modeDInitialConcUnitT1.value = ConcUnit.values().first { it.label == label }
                    },
                    testTagPrefix = "modeD_t1_conc"
                )

                UnitInputRow(
                    label = "Reagent 1 Volume Added",
                    value = vT1,
                    onValueChange = { viewModel.modeDInitialVolT1.value = it },
                    selectedUnit = vUnitT1.label,
                    units = VolUnit.values().map { it.label },
                    onUnitSelected = { label ->
                        viewModel.modeDInitialVolUnitT1.value = VolUnit.values().first { it.label == label }
                    },
                    testTagPrefix = "modeD_t1_vol"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = a1,
                        onValueChange = { viewModel.modeDStep1RatioA1.value = it },
                        label = { Text("Reagent 1 [a₁]") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("modeD_step1_a1")
                    )
                    Text(":", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    OutlinedTextField(
                        value = b,
                        onValueChange = { viewModel.modeDStep1RatioB.value = it },
                        label = { Text("Analyte [b]") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("modeD_step1_b")
                    )
                }
            }
        }

        // Step 2 Card
        ElevatedCard(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondary,
                        shape = CircleShape,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("2", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Back-Titration (Reagent 2 Titrant)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }

                UnitInputRow(
                    label = "Reagent 2 Concentration",
                    value = cT2,
                    onValueChange = { viewModel.modeDBackConcT2.value = it },
                    selectedUnit = cUnitT2.label,
                    units = ConcUnit.values().map { it.label },
                    onUnitSelected = { label ->
                        viewModel.modeDBackConcUnitT2.value = ConcUnit.values().first { it.label == label }
                    },
                    testTagPrefix = "modeD_t2_conc"
                )

                UnitInputRow(
                    label = "Reagent 2 Titrated Volume",
                    value = vT2,
                    onValueChange = { viewModel.modeDBackVolT2.value = it },
                    selectedUnit = vUnitT2.label,
                    units = VolUnit.values().map { it.label },
                    onUnitSelected = { label ->
                        viewModel.modeDBackVolUnitT2.value = VolUnit.values().first { it.label == label }
                    },
                    testTagPrefix = "modeD_t2_vol"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = a2,
                        onValueChange = { viewModel.modeDStep2RatioA2.value = it },
                        label = { Text("Reagent 1 [a₂]") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("modeD_step2_a2")
                    )
                    Text(":", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    OutlinedTextField(
                        value = c,
                        onValueChange = { viewModel.modeDStep2RatioC.value = it },
                        label = { Text("Reagent 2 [c]") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("modeD_step2_c")
                    )
                }
            }
        }

        // Analyte & Sample Card
        ElevatedCard(
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Sample Information", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                OutlinedTextField(
                    value = mw,
                    onValueChange = { viewModel.modeDAnalyteMw.value = it },
                    label = { Text("Analyte Molecular Weight (g/mol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("modeD_mw_input")
                )

                UnitInputRow(
                    label = "Sample Weighed Mass",
                    value = sAmt,
                    onValueChange = { viewModel.modeDSampleAmount.value = it },
                    selectedUnit = massUnit.label,
                    units = MassUnit.values().map { it.label },
                    onUnitSelected = { label ->
                        viewModel.modeDSampleMassUnit.value = MassUnit.values().first { it.label == label }
                    },
                    testTagPrefix = "modeD_sample_mass"
                )
            }
        }

        // Back-Titration Molar Balance Visual Card
        if (result.isValid) {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Stoichiometric Molar Balance", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Initial Reagent 1: ${String.format("%.3f", result.initialT1Mmol)} mmol\n" +
                                "  - Unreacted Excess: ${String.format("%.3f", result.excessT1Mmol)} mmol\n" +
                                "  = Consumed with Analyte: ${String.format("%.3f", result.consumedT1Mmol)} mmol",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        // Result Card
        ResultHeroCard(
            primaryTitle = "Net Pure Analyte",
            primaryValue = if (result.isValid) String.format("%.4f g", result.pureAnalyteGrams) else "--",
            secondaryItems = listOf(
                "Pure Mass (mg)" to if (result.isValid) String.format("%.2f mg", result.pureAnalyteMg) else "--",
                "Assay / Purity" to if (result.isValid && result.assayPercent > 0) String.format("%.2f %%", result.assayPercent) else "N/A",
                "Analyte Consumed" to if (result.isValid) String.format("%.3f mmol", result.consumedAnalyteMmol) else "--",
                "Excess T1 Consumed" to if (result.isValid) String.format("%.3f mmol", result.excessT1Mmol) else "--"
            ),
            warningMessage = if (result.isExcessGreaterThanInitial) result.errorMessage else null,
            onShowWorkings = onShowWorkings,
            testTag = "modeD_result_card"
        )
    }
}

// =========================================================================
// REUSABLE COMPONENTS
// =========================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UnitInputRow(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    selectedUnit: String,
    units: List<String>,
    onUnitSelected: (String) -> Unit,
    testTagPrefix: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .weight(1f)
                .testTag("${testTagPrefix}_input")
        )

        var expanded by remember { mutableStateOf(false) }

        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it },
            modifier = Modifier.weight(0.45f)
        ) {
            OutlinedTextField(
                value = selectedUnit,
                onValueChange = {},
                readOnly = true,
                shape = RoundedCornerShape(12.dp),
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                modifier = Modifier
                    .menuAnchor()
                    .testTag("${testTagPrefix}_unit_dropdown")
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                units.forEach { unit ->
                    DropdownMenuItem(
                        text = { Text(unit) },
                        onClick = {
                            onUnitSelected(unit)
                            expanded = false
                        },
                        modifier = Modifier.testTag("${testTagPrefix}_unit_$unit")
                    )
                }
            }
        }
    }
}

@Composable
private fun ResultHeroCard(
    primaryTitle: String,
    primaryValue: String,
    secondaryItems: List<Pair<String, String>>,
    badgeText: String? = null,
    warningMessage: String? = null,
    onShowWorkings: () -> Unit,
    testTag: String
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = primaryTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )

                TextButton(
                    onClick = onShowWorkings,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.testTag("${testTag}_workings_button")
                ) {
                    Icon(Icons.Default.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Show Workings", style = MaterialTheme.typography.labelMedium)
                }
            }

            Text(
                text = primaryValue,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )

            if (badgeText != null) {
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = badgeText,
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (warningMessage != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = warningMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            if (secondaryItems.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.15f))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    secondaryItems.chunked(2).forEach { rowPairs ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            rowPairs.forEach { (label, value) ->
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                                    )
                                    Text(
                                        text = value,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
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

// =========================================================================
// STEP-BY-STEP MATHEMATICAL WORKINGS BOTTOM SHEET
// =========================================================================
@Composable
private fun TitrationWorkingsSheet(
    viewModel: TitrationViewModel,
    mode: TitrationMode
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Calculate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Formula & Mathematical Workings",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        when (mode) {
            TitrationMode.UNIVERSAL -> {
                val res = viewModel.modeAResult.collectAsStateWithLifecycle().value
                val rA = viewModel.modeARatioA.collectAsStateWithLifecycle().value
                val rB = viewModel.modeARatioB.collectAsStateWithLifecycle().value
                val tC = viewModel.modeATitrantConc.collectAsStateWithLifecycle().value
                val tV = viewModel.modeATitrantVol.collectAsStateWithLifecycle().value
                val aV = viewModel.modeAAnalyteVol.collectAsStateWithLifecycle().value

                Text(
                    text = "Reaction Stoichiometry Formula:\n" +
                            "  a Titrant + b Analyte → Products\n" +
                            "  n(Analyte) = n(Titrant) × (b / a)",
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)).padding(12.dp).fillMaxWidth()
                )

                Text("Step 1: Calculate Titrant Millimoles", fontWeight = FontWeight.Bold)
                Text("mmol(Titrant) = C_titrant × V_titrant(mL) = $tC M × $tV mL = ${String.format("%.4f", res.titrantMmol)} mmol")

                Text("Step 2: Apply Stoichiometric Factor ($rA : $rB)", fontWeight = FontWeight.Bold)
                Text("mmol(Analyte) = mmol(Titrant) × ($rB / $rA) = ${String.format("%.4f", res.titrantMmol)} × ($rB / $rA) = ${String.format("%.4f", res.analyteMmol)} mmol")

                Text("Step 3: Solve for Analyte Concentration", fontWeight = FontWeight.Bold)
                Text("C(Analyte) = mmol(Analyte) / V_analyte(mL) = ${String.format("%.4f", res.analyteMmol)} / $aV mL = ${String.format("%.4f", res.analyteMolarity)} M")
            }
            TitrationMode.ASSAY_PURITY -> {
                val res = viewModel.modeBResult.collectAsStateWithLifecycle().value
                val rA = viewModel.modeBRatioA.collectAsStateWithLifecycle().value
                val rB = viewModel.modeBRatioB.collectAsStateWithLifecycle().value
                val mw = viewModel.modeBAnalyteMw.collectAsStateWithLifecycle().value
                val dil = viewModel.modeBDilutionFactor.collectAsStateWithLifecycle().value

                Text(
                    text = "Assay Percentage Formula:\n" +
                            "  Pure Mass (mg) = mmol(Analyte, aliquot) × DilutionFactor × Mw\n" +
                            "  % Assay = [Pure Mass (g) / Sample Taken] × 100%",
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)).padding(12.dp).fillMaxWidth()
                )

                Text("Step 1: Consumed Analyte in Titrated Aliquot", fontWeight = FontWeight.Bold)
                Text("mmol(Analyte) = mmol(Titrant) × ($rB / $rA) = ${String.format("%.4f", res.analyteMmolAliquot)} mmol")

                Text("Step 2: Total Analyte in Original Flask (${dil}x Dilution)", fontWeight = FontWeight.Bold)
                Text("Total mmol = ${String.format("%.4f", res.analyteMmolAliquot)} × $dil = ${String.format("%.4f", res.analyteMmolTotal)} mmol")

                Text("Step 3: Pure Analyte Mass by Molar Weight (Mw = $mw g/mol)", fontWeight = FontWeight.Bold)
                Text("Pure Mass = ${String.format("%.4f", res.analyteMmolTotal)} mmol × $mw g/mol = ${String.format("%.2f", res.pureAnalyteMg)} mg (${String.format("%.4f", res.pureAnalyteGrams)} g)")

                Text("Step 4: Assay Percentage", fontWeight = FontWeight.Bold)
                Text("Assay % = ${String.format("%.2f", res.assayPercent)}%")
            }
            TitrationMode.STANDARD_PRESETS -> {
                val p = viewModel.activePreset.collectAsStateWithLifecycle().value
                val res = viewModel.presetResult.collectAsStateWithLifecycle().value

                Text(
                    text = "Standard Method: ${p.title}\n" +
                            "Reaction: ${p.reactionEquation}\n" +
                            "Stoichiometric Ratio: ${p.ratioA} Titrant : ${p.ratioB} Analyte\n" +
                            "Analyte Mw: ${p.analyteMw} g/mol",
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)).padding(12.dp).fillMaxWidth()
                )

                Text("Mathematical Derivation", fontWeight = FontWeight.Bold)
                Text("• Titrant Consumed: ${String.format("%.4f", res.titrantMmol)} mmol")
                Text("• Analyte Reacted: ${String.format("%.4f", res.analyteMmol)} mmol")
                Text("• Pure Analyte Yield: ${String.format("%.2f", res.pureAnalyteMg)} mg (${String.format("%.4f", res.pureAnalyteGrams)} g)")
                Text("• Primary Metric (${res.primaryMetricLabel}): ${res.primaryMetricValue}")
            }
            TitrationMode.BACK_TITRATION -> {
                val res = viewModel.modeDResult.collectAsStateWithLifecycle().value
                val a1 = viewModel.modeDStep1RatioA1.collectAsStateWithLifecycle().value
                val b = viewModel.modeDStep1RatioB.collectAsStateWithLifecycle().value
                val a2 = viewModel.modeDStep2RatioA2.collectAsStateWithLifecycle().value
                val c = viewModel.modeDStep2RatioC.collectAsStateWithLifecycle().value
                val mw = viewModel.modeDAnalyteMw.collectAsStateWithLifecycle().value

                Text(
                    text = "Back-Titration Balance Equations:\n" +
                            "  Total T1 Added = C₁ × V₁\n" +
                            "  Excess Unreacted T1 = n(T2) × (a₂ / c)\n" +
                            "  Consumed T1 = Total T1 Added - Excess T1\n" +
                            "  Analyte Consumed = Consumed T1 × (b / a₁)",
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)).padding(12.dp).fillMaxWidth()
                )

                Text("Step 1: Total Initial Reagent 1 Added", fontWeight = FontWeight.Bold)
                Text("Total T1 = ${String.format("%.4f", res.initialT1Mmol)} mmol")

                Text("Step 2: Unreacted Reagent 1 from Reagent 2 Back-Titration", fontWeight = FontWeight.Bold)
                Text("Excess T1 = ${String.format("%.4f", res.backT2Mmol)} mmol × ($a2 / $c) = ${String.format("%.4f", res.excessT1Mmol)} mmol")

                Text("Step 3: Reacted Reagent 1 with Analyte", fontWeight = FontWeight.Bold)
                Text("Reacted T1 = ${String.format("%.4f", res.initialT1Mmol)} - ${String.format("%.4f", res.excessT1Mmol)} = ${String.format("%.4f", res.consumedT1Mmol)} mmol")

                Text("Step 4: Analyte Quantified & Pure Mass", fontWeight = FontWeight.Bold)
                Text("Analyte mmol = ${String.format("%.4f", res.consumedT1Mmol)} × ($b / $a1) = ${String.format("%.4f", res.consumedAnalyteMmol)} mmol\n" +
                        "Pure Mass = ${String.format("%.4f", res.consumedAnalyteMmol)} × $mw = ${String.format("%.2f", res.pureAnalyteMg)} mg (${String.format("%.4f", res.pureAnalyteGrams)} g)")
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}
