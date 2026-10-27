package com.example.ui.calculators.tontof

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.ui.dashboard.LocalDashboardViewModel
import com.example.ui.theme.OutlineColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TonTofCalculatorScreen(
    viewModel: TonTofViewModel,
    onBack: () -> Unit
) {
    val mode by viewModel.mode.collectAsStateWithLifecycle()
    val result by viewModel.result.collectAsStateWithLifecycle()

    // Simple mode states
    val simpleSubstrateAmount by viewModel.simpleSubstrateAmount.collectAsStateWithLifecycle()
    val simpleSubstrateUnit by viewModel.simpleSubstrateUnit.collectAsStateWithLifecycle()
    val simpleYieldPct by viewModel.simpleYieldPct.collectAsStateWithLifecycle()
    val simpleCatInputType by viewModel.simpleCatInputType.collectAsStateWithLifecycle()
    val simpleCatLoadingMolPct by viewModel.simpleCatLoadingMolPct.collectAsStateWithLifecycle()
    val simpleCatAmount by viewModel.simpleCatAmount.collectAsStateWithLifecycle()
    val simpleCatAmountUnit by viewModel.simpleCatAmountUnit.collectAsStateWithLifecycle()
    val simpleTimeValue by viewModel.simpleTimeValue.collectAsStateWithLifecycle()
    val simpleTimeUnit by viewModel.simpleTimeUnit.collectAsStateWithLifecycle()

    // Detailed mode states
    val detailedSubstrateMass by viewModel.detailedSubstrateMass.collectAsStateWithLifecycle()
    val detailedSubstrateMassUnit by viewModel.detailedSubstrateMassUnit.collectAsStateWithLifecycle()
    val detailedSubstrateMw by viewModel.detailedSubstrateMw.collectAsStateWithLifecycle()
    val detailedCatalystMass by viewModel.detailedCatalystMass.collectAsStateWithLifecycle()
    val detailedCatalystMassUnit by viewModel.detailedCatalystMassUnit.collectAsStateWithLifecycle()
    val detailedCatalystMw by viewModel.detailedCatalystMw.collectAsStateWithLifecycle()
    val detailedProductMode by viewModel.detailedProductMode.collectAsStateWithLifecycle()
    val detailedProductMass by viewModel.detailedProductMass.collectAsStateWithLifecycle()
    val detailedProductMassUnit by viewModel.detailedProductMassUnit.collectAsStateWithLifecycle()
    val detailedProductMw by viewModel.detailedProductMw.collectAsStateWithLifecycle()
    val detailedYieldPct by viewModel.detailedYieldPct.collectAsStateWithLifecycle()
    val detailedTimeValue by viewModel.detailedTimeValue.collectAsStateWithLifecycle()
    val detailedTimeUnit by viewModel.detailedTimeUnit.collectAsStateWithLifecycle()

    // Local UI states
    var tofUnitPerHour by remember { mutableStateOf(true) } // true: h⁻¹, false: s⁻¹
    var showPresetDialog by remember { mutableStateOf(false) }
    var showFormulaSheet by remember { mutableStateOf(false) }

    val dashboardViewModel = LocalDashboardViewModel.current
    val favorites by dashboardViewModel.favorites.collectAsStateWithLifecycle()
    val isFavorite = favorites.contains("/reactions/ton-tof") || favorites.contains("ton_tof")

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Catalyst TON & TOF",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("btn_back")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showPresetDialog = true },
                        modifier = Modifier.testTag("btn_presets")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = "Reaction Presets")
                    }
                    IconButton(
                        onClick = { showFormulaSheet = true },
                        modifier = Modifier.testTag("btn_formulas")
                    ) {
                        Icon(Icons.Default.Functions, contentDescription = "Formulas & Theory")
                    }
                    IconButton(
                        onClick = { viewModel.reset() },
                        modifier = Modifier.testTag("btn_reset")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reset Inputs")
                    }
                    ShareAction(text = viewModel.generateShareSummary())
                    IconButton(
                        onClick = { dashboardViewModel.toggleFavorite("/reactions/ton-tof") },
                        modifier = Modifier.testTag("btn_favorite")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                            contentDescription = "Favorite",
                            tint = if (isFavorite) Color(0xFFFFC107) else OutlineColor
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        val scrollState = rememberScrollState()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Intro Header
            TonTofHeaderCard(onShowFormulas = { showFormulaSheet = true })

            // Mode Selector: Simple vs Detailed Mass Mode
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mode_segmented_buttons")
            ) {
                SegmentedButton(
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    onClick = { viewModel.setMode(TonTofMode.SIMPLE) },
                    selected = mode == TonTofMode.SIMPLE,
                    icon = {
                        SegmentedButtonDefaults.Icon(active = mode == TonTofMode.SIMPLE) {
                            Icon(Icons.Default.FlashOn, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    },
                    modifier = Modifier.testTag("btn_mode_simple")
                ) {
                    Text("Simple Mode (Direct %)", fontWeight = if (mode == TonTofMode.SIMPLE) FontWeight.Bold else FontWeight.Normal)
                }
                SegmentedButton(
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    onClick = { viewModel.setMode(TonTofMode.DETAILED) },
                    selected = mode == TonTofMode.DETAILED,
                    icon = {
                        SegmentedButtonDefaults.Icon(active = mode == TonTofMode.DETAILED) {
                            Icon(Icons.Default.Scale, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    },
                    modifier = Modifier.testTag("btn_mode_detailed")
                ) {
                    Text("Detailed Mass Mode", fontWeight = if (mode == TonTofMode.DETAILED) FontWeight.Bold else FontWeight.Normal)
                }
            }

            // --- INPUT FIELDS SECTION ---
            if (mode == TonTofMode.SIMPLE) {
                SimpleModeInputSection(
                    substrateAmount = simpleSubstrateAmount,
                    substrateUnit = simpleSubstrateUnit,
                    yieldPct = simpleYieldPct,
                    catInputType = simpleCatInputType,
                    catLoadingMolPct = simpleCatLoadingMolPct,
                    catAmount = simpleCatAmount,
                    catAmountUnit = simpleCatAmountUnit,
                    timeValue = simpleTimeValue,
                    timeUnit = simpleTimeUnit,
                    onSubstrateAmountChange = { viewModel.setSimpleSubstrateAmount(it) },
                    onSubstrateUnitChange = { viewModel.setSimpleSubstrateUnit(it) },
                    onYieldChange = { viewModel.setSimpleYieldPct(it) },
                    onCatInputTypeChange = { viewModel.setSimpleCatInputType(it) },
                    onCatLoadingMolPctChange = { viewModel.setSimpleCatLoadingMolPct(it) },
                    onCatAmountChange = { viewModel.setSimpleCatAmount(it) },
                    onCatAmountUnitChange = { viewModel.setSimpleCatAmountUnit(it) },
                    onTimeValueChange = { viewModel.setSimpleTimeValue(it) },
                    onTimeUnitChange = { viewModel.setSimpleTimeUnit(it) }
                )
            } else {
                DetailedModeInputSection(
                    substrateMass = detailedSubstrateMass,
                    substrateMassUnit = detailedSubstrateMassUnit,
                    substrateMw = detailedSubstrateMw,
                    catalystMass = detailedCatalystMass,
                    catalystMassUnit = detailedCatalystMassUnit,
                    catalystMw = detailedCatalystMw,
                    productMode = detailedProductMode,
                    productMass = detailedProductMass,
                    productMassUnit = detailedProductMassUnit,
                    productMw = detailedProductMw,
                    yieldPct = detailedYieldPct,
                    timeValue = detailedTimeValue,
                    timeUnit = detailedTimeUnit,
                    onSubstrateMassChange = { viewModel.setDetailedSubstrateMass(it) },
                    onSubstrateMassUnitChange = { viewModel.setDetailedSubstrateMassUnit(it) },
                    onSubstrateMwChange = { viewModel.setDetailedSubstrateMw(it) },
                    onCatalystMassChange = { viewModel.setDetailedCatalystMass(it) },
                    onCatalystMassUnitChange = { viewModel.setDetailedCatalystMassUnit(it) },
                    onCatalystMwChange = { viewModel.setDetailedCatalystMw(it) },
                    onProductModeChange = { viewModel.setDetailedProductMode(it) },
                    onProductMassChange = { viewModel.setDetailedProductMass(it) },
                    onProductMassUnitChange = { viewModel.setDetailedProductMassUnit(it) },
                    onProductMwChange = { viewModel.setDetailedProductMw(it) },
                    onYieldPctChange = { viewModel.setDetailedYieldPct(it) },
                    onTimeValueChange = { viewModel.setDetailedTimeValue(it) },
                    onTimeUnitChange = { viewModel.setDetailedTimeUnit(it) }
                )
            }

            // Quick Preset Chips
            PresetChipsRow(
                presets = viewModel.presets,
                onSelectPreset = { viewModel.applyPreset(it) }
            )

            // --- RESULT DISPLAY CARDS ---
            Text(
                text = "CATALYTIC ACTIVITY & TURNOVER RESULTS",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 1.sp
            )

            if (result.isValid) {
                // Highlighted Result Cards: TON, TOF (with unit toggle), Catalyst Loading
                TonTofResultsDisplay(
                    result = result,
                    tofUnitPerHour = tofUnitPerHour,
                    onToggleTofUnit = { tofUnitPerHour = !tofUnitPerHour }
                )
            } else {
                // Incomplete input warning card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = result.errorMessage ?: "Enter substrate amount, catalyst loading, reaction yield, and time to view live TON & TOF metrics.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Presets Dialog
    if (showPresetDialog) {
        AlertDialog(
            onDismissRequest = { showPresetDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Catalyst Presets")
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    viewModel.presets.forEach { preset ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.applyPreset(preset)
                                    showPresetDialog = false
                                },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = preset.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = preset.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPresetDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    // Formulas & Theory BottomSheet
    if (showFormulaSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFormulaSheet = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Functions, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            "Catalytic Theory & Formulas",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "IUPAC definitions for catalytic productivity & efficiency",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider()

                FormulaExplainerCard(
                    symbol = "TON",
                    name = "Turnover Number (Dimensionless)",
                    formula = "TON = (Yield % / 100) × (n_substrate / n_catalyst) = n_product / n_catalyst",
                    description = "Reflects the total catalytic productivity and stability: how many cycles each catalyst molecule performs before deactivation. Industrial benchmarks often require TON > 10,000 to 1,000,000."
                )

                FormulaExplainerCard(
                    symbol = "TOF",
                    name = "Turnover Frequency (h⁻¹ or s⁻¹)",
                    formula = "TOF = TON / Reaction Time",
                    description = "Measures catalytic velocity / kinetic activity per active center. High TOF indicates a fast catalytic cycle and lower residence time required in batch or continuous-flow reactors."
                )

                FormulaExplainerCard(
                    symbol = "Cat Loading",
                    name = "Catalyst Loading (mol% and wt%)",
                    formula = "Loading (mol%) = (n_catalyst / n_substrate) × 100\nLoading (wt%) = [Mass_cat / (Mass_sub + Mass_cat)] × 100",
                    description = "Specifies the stoichiometric fraction of catalyst introduced relative to the limiting substrate."
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun TonTofHeaderCard(onShowFormulas: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.ElectricBolt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Catalyst Turnover & Velocity",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Compute Turnover Number (TON), Frequency (TOF), and catalyst loading in real-time.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onShowFormulas) {
                Icon(
                    Icons.Default.HelpOutline,
                    contentDescription = "Theory & Formulas",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun SimpleModeInputSection(
    substrateAmount: String,
    substrateUnit: SubstrateAmountUnit,
    yieldPct: String,
    catInputType: CatalystInputType,
    catLoadingMolPct: String,
    catAmount: String,
    catAmountUnit: CatalystAmountUnit,
    timeValue: String,
    timeUnit: TimeUnit,
    onSubstrateAmountChange: (String) -> Unit,
    onSubstrateUnitChange: (SubstrateAmountUnit) -> Unit,
    onYieldChange: (String) -> Unit,
    onCatInputTypeChange: (CatalystInputType) -> Unit,
    onCatLoadingMolPctChange: (String) -> Unit,
    onCatAmountChange: (String) -> Unit,
    onCatAmountUnitChange: (CatalystAmountUnit) -> Unit,
    onTimeValueChange: (String) -> Unit,
    onTimeUnitChange: (TimeUnit) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "1. REACTION PARAMETERS",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 1.sp
            )

            // Substrate Amount + Unit
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = substrateAmount,
                    onValueChange = onSubstrateAmountChange,
                    label = { Text("Substrate Initial Amount") },
                    placeholder = { Text("e.g. 1.0") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_simple_substrate_amount"),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                // Substrate Unit selector
                var expanded by remember { mutableStateOf(false) }
                Box {
                    OutlinedCard(
                        onClick = { expanded = true },
                        modifier = Modifier
                            .height(56.dp)
                            .width(96.dp)
                            .testTag("btn_substrate_unit"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    substrateUnit.label,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                            }
                        }
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        SubstrateAmountUnit.entries.forEach { unit ->
                            DropdownMenuItem(
                                text = { Text(unit.label) },
                                onClick = {
                                    onSubstrateUnitChange(unit)
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }

            // Catalyst Input selector: Loading (mol%) vs Catalyst Amount (mmol / µmol)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Catalyst Input Method",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = catInputType == CatalystInputType.MOL_PERCENT,
                        onClick = { onCatInputTypeChange(CatalystInputType.MOL_PERCENT) },
                        label = { Text("Catalyst Loading (mol%)") },
                        leadingIcon = if (catInputType == CatalystInputType.MOL_PERCENT) {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        modifier = Modifier.testTag("chip_cat_mol_pct")
                    )
                    FilterChip(
                        selected = catInputType == CatalystInputType.AMOUNT,
                        onClick = { onCatInputTypeChange(CatalystInputType.AMOUNT) },
                        label = { Text("Catalyst Amount") },
                        leadingIcon = if (catInputType == CatalystInputType.AMOUNT) {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else null,
                        modifier = Modifier.testTag("chip_cat_amount")
                    )
                }

                if (catInputType == CatalystInputType.MOL_PERCENT) {
                    OutlinedTextField(
                        value = catLoadingMolPct,
                        onValueChange = onCatLoadingMolPctChange,
                        label = { Text("Catalyst Loading") },
                        suffix = { Text("mol%") },
                        placeholder = { Text("e.g. 1.0") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_simple_cat_loading"),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = catAmount,
                            onValueChange = onCatAmountChange,
                            label = { Text("Catalyst Amount") },
                            placeholder = { Text("e.g. 10.0") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("input_simple_cat_amount"),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )

                        var expandedCatUnit by remember { mutableStateOf(false) }
                        Box {
                            OutlinedCard(
                                onClick = { expandedCatUnit = true },
                                modifier = Modifier
                                    .height(56.dp)
                                    .width(96.dp)
                                    .testTag("btn_cat_unit"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            catAmountUnit.label,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                                    }
                                }
                            }
                            DropdownMenu(expanded = expandedCatUnit, onDismissRequest = { expandedCatUnit = false }) {
                                CatalystAmountUnit.entries.forEach { unit ->
                                    DropdownMenuItem(
                                        text = { Text(unit.label) },
                                        onClick = {
                                            onCatAmountUnitChange(unit)
                                            expandedCatUnit = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Reaction Yield (%)
            OutlinedTextField(
                value = yieldPct,
                onValueChange = onYieldChange,
                label = { Text("Reaction Yield") },
                suffix = { Text("%") },
                placeholder = { Text("e.g. 95.0") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_simple_yield"),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            // Reaction Time + Unit
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = timeValue,
                    onValueChange = onTimeValueChange,
                    label = { Text("Reaction Time") },
                    placeholder = { Text("e.g. 24") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_simple_time_value"),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                var expandedTimeUnit by remember { mutableStateOf(false) }
                Box {
                    OutlinedCard(
                        onClick = { expandedTimeUnit = true },
                        modifier = Modifier
                            .height(56.dp)
                            .width(96.dp)
                            .testTag("btn_time_unit"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    timeUnit.label,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                            }
                        }
                    }
                    DropdownMenu(expanded = expandedTimeUnit, onDismissRequest = { expandedTimeUnit = false }) {
                        TimeUnit.entries.forEach { unit ->
                            DropdownMenuItem(
                                text = { Text(unit.label) },
                                onClick = {
                                    onTimeUnitChange(unit)
                                    expandedTimeUnit = false
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailedModeInputSection(
    substrateMass: String,
    substrateMassUnit: MassUnit,
    substrateMw: String,
    catalystMass: String,
    catalystMassUnit: MassUnit,
    catalystMw: String,
    productMode: ProductInputMode,
    productMass: String,
    productMassUnit: MassUnit,
    productMw: String,
    yieldPct: String,
    timeValue: String,
    timeUnit: TimeUnit,
    onSubstrateMassChange: (String) -> Unit,
    onSubstrateMassUnitChange: (MassUnit) -> Unit,
    onSubstrateMwChange: (String) -> Unit,
    onCatalystMassChange: (String) -> Unit,
    onCatalystMassUnitChange: (MassUnit) -> Unit,
    onCatalystMwChange: (String) -> Unit,
    onProductModeChange: (ProductInputMode) -> Unit,
    onProductMassChange: (String) -> Unit,
    onProductMassUnitChange: (MassUnit) -> Unit,
    onProductMwChange: (String) -> Unit,
    onYieldPctChange: (String) -> Unit,
    onTimeValueChange: (String) -> Unit,
    onTimeUnitChange: (TimeUnit) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Substrate Section
            Text(
                text = "1. SUBSTRATE",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 1.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = substrateMass,
                    onValueChange = onSubstrateMassChange,
                    label = { Text("Substrate Mass") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_detailed_sub_mass"),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                var expSubUnit by remember { mutableStateOf(false) }
                Box {
                    OutlinedCard(
                        onClick = { expSubUnit = true },
                        modifier = Modifier
                            .height(56.dp)
                            .width(80.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(substrateMassUnit.label, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    DropdownMenu(expanded = expSubUnit, onDismissRequest = { expSubUnit = false }) {
                        MassUnit.entries.forEach { u ->
                            DropdownMenuItem(text = { Text(u.label) }, onClick = { onSubstrateMassUnitChange(u); expSubUnit = false })
                        }
                    }
                }
            }

            OutlinedTextField(
                value = substrateMw,
                onValueChange = onSubstrateMwChange,
                label = { Text("Substrate Molecular Weight") },
                suffix = { Text("g/mol") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_detailed_sub_mw"),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            HorizontalDivider()

            // Catalyst Section
            Text(
                text = "2. CATALYST",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 1.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = catalystMass,
                    onValueChange = onCatalystMassChange,
                    label = { Text("Catalyst Mass") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_detailed_cat_mass"),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                var expCatUnit by remember { mutableStateOf(false) }
                Box {
                    OutlinedCard(
                        onClick = { expCatUnit = true },
                        modifier = Modifier
                            .height(56.dp)
                            .width(80.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(catalystMassUnit.label, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    DropdownMenu(expanded = expCatUnit, onDismissRequest = { expCatUnit = false }) {
                        MassUnit.entries.forEach { u ->
                            DropdownMenuItem(text = { Text(u.label) }, onClick = { onCatalystMassUnitChange(u); expCatUnit = false })
                        }
                    }
                }
            }

            OutlinedTextField(
                value = catalystMw,
                onValueChange = onCatalystMwChange,
                label = { Text("Catalyst Molecular Weight") },
                suffix = { Text("g/mol") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_detailed_cat_mw"),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            HorizontalDivider()

            // Product & Yield Section
            Text(
                text = "3. PRODUCT & REACTION TIME",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 1.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = productMode == ProductInputMode.YIELD_PERCENT,
                    onClick = { onProductModeChange(ProductInputMode.YIELD_PERCENT) },
                    label = { Text("Direct Yield (%)") },
                    leadingIcon = if (productMode == ProductInputMode.YIELD_PERCENT) {
                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null
                )
                FilterChip(
                    selected = productMode == ProductInputMode.ISOLATED_MASS,
                    onClick = { onProductModeChange(ProductInputMode.ISOLATED_MASS) },
                    label = { Text("Isolated Mass") },
                    leadingIcon = if (productMode == ProductInputMode.ISOLATED_MASS) {
                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null
                )
            }

            if (productMode == ProductInputMode.YIELD_PERCENT) {
                OutlinedTextField(
                    value = yieldPct,
                    onValueChange = onYieldPctChange,
                    label = { Text("Reaction Yield") },
                    suffix = { Text("%") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_detailed_yield"),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = productMass,
                        onValueChange = onProductMassChange,
                        label = { Text("Product Isolated Mass") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_detailed_prod_mass"),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    var expProdUnit by remember { mutableStateOf(false) }
                    Box {
                        OutlinedCard(
                            onClick = { expProdUnit = true },
                            modifier = Modifier
                                .height(56.dp)
                                .width(80.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(productMassUnit.label, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        DropdownMenu(expanded = expProdUnit, onDismissRequest = { expProdUnit = false }) {
                            MassUnit.entries.forEach { u ->
                                DropdownMenuItem(text = { Text(u.label) }, onClick = { onProductMassUnitChange(u); expProdUnit = false })
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = productMw,
                    onValueChange = onProductMwChange,
                    label = { Text("Product Molecular Weight") },
                    suffix = { Text("g/mol") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_detailed_prod_mw"),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
            }

            // Time
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = timeValue,
                    onValueChange = onTimeValueChange,
                    label = { Text("Reaction Time") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_detailed_time_value"),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                var expTimeUnit by remember { mutableStateOf(false) }
                Box {
                    OutlinedCard(
                        onClick = { expTimeUnit = true },
                        modifier = Modifier
                            .height(56.dp)
                            .width(80.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(timeUnit.label, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    DropdownMenu(expanded = expTimeUnit, onDismissRequest = { expTimeUnit = false }) {
                        TimeUnit.entries.forEach { u ->
                            DropdownMenuItem(text = { Text(u.label) }, onClick = { onTimeUnitChange(u); expTimeUnit = false })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetChipsRow(
    presets: List<TonTofPreset>,
    onSelectPreset: (TonTofPreset) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = "QUICK BENCHMARK PRESETS",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            letterSpacing = 0.5.sp
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presets.take(3).forEach { preset ->
                SuggestionChip(
                    onClick = { onSelectPreset(preset) },
                    label = {
                        Text(
                            preset.name.split(",").firstOrNull() ?: preset.name,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    icon = {
                        Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(14.dp))
                    }
                )
            }
        }
    }
}

@Composable
private fun TonTofResultsDisplay(
    result: TonTofResult,
    tofUnitPerHour: Boolean,
    onToggleTofUnit: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Hero TON Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_ton_result"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.EmojiEvents,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "TURNOVER NUMBER (TON)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 1.sp
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = "Yield: ${String.format("%.1f", result.yieldPct)}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Text(
                    text = TonTofViewModel.formatSciOrDec(result.ton),
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontFamily = FontFamily.SansSerif
                )

                Text(
                    text = "Total product molecules produced per active catalyst center across reaction lifetime.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                )
            }
        }

        // Highlighted TOF Card with Unit Toggle
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_tof_result"),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            )
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Speed,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "TURNOVER FREQUENCY (TOF)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary,
                            letterSpacing = 1.sp
                        )
                    }

                    // Toggle Button between [h⁻¹] and [s⁻¹]
                    FilledTonalButton(
                        onClick = onToggleTofUnit,
                        modifier = Modifier
                            .height(32.dp)
                            .testTag("btn_toggle_tof_unit"),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (tofUnitPerHour) "Show in [s⁻¹]" else "Show in [h⁻¹]",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                val currentTofValue = if (tofUnitPerHour) result.tofPerHour else result.tofPerSec
                val currentUnitLabel = if (tofUnitPerHour) "h⁻¹" else "s⁻¹"

                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = TonTofViewModel.formatSciOrDec(currentTofValue),
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontFamily = FontFamily.SansSerif
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = currentUnitLabel,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }

                // Dual unit sub-indicator
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "• ${TonTofViewModel.formatSciOrDec(result.tofPerHour)} h⁻¹",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (tofUnitPerHour) FontWeight.Bold else FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "• ${TonTofViewModel.formatSciOrDec(result.tofPerSec)} s⁻¹",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (!tofUnitPerHour) FontWeight.Bold else FontWeight.Normal,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        // Catalyst Loading & Reaction Metrics Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Loading Card
            Card(
                modifier = Modifier
                    .weight(1f)
                    .testTag("card_loading_result"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        "CATALYST LOADING",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${String.format("%.3f", result.catLoadingMolPct)} mol%",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (result.catLoadingWtPct != null) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${String.format("%.3f", result.catLoadingWtPct)} wt%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }

            // Molar Ratio (Substrate : Cat)
            val subCatRatio = if (result.catalystMmol > 0.0) result.substrateMmol / result.catalystMmol else 0.0
            Card(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        "SUBSTRATE / CAT RATIO",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${TonTofViewModel.formatSciOrDec(subCatRatio)} : 1",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${String.format("%.3g", result.substrateMmol)} : ${String.format("%.3g", result.catalystMmol)} mmol",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
        }
    }
}

@Composable
private fun FormulaExplainerCard(
    symbol: String,
    name: String,
    formula: String,
    description: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    Text(
                        text = symbol,
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = formula,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(8.dp)
                )
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
