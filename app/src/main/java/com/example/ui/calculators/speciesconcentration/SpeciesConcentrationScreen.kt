package com.example.ui.calculators.speciesconcentration

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.example.ui.components.ShareAction
import java.util.Locale

private val CyanPrimary = Color(0xFF0284C7)
private val EmeraldGreen = Color(0xFF059669)
private val AmberWarn = Color(0xFFD97706)
private val PurpleLiquid = Color(0xFF7C3AED)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeciesConcentrationScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    importMode: Boolean = false,
    navController: NavController? = null,
    onSendToTape: ((stepLabel: String, formula: String) -> Unit)? = null,
    viewModel: SpeciesConcentrationViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showTheoryDialog by remember { mutableStateOf(false) }

    val sendToTapeAction: () -> Unit = {
        val (formula, label) = viewModel.getExportFormula(state)
        if (navController?.previousBackStackEntry != null) {
            navController.previousBackStackEntry?.savedStateHandle?.set("importedFormula", formula)
            navController.previousBackStackEntry?.savedStateHandle?.set("importedLabel", label)
            navController.popBackStack()
        } else if (onSendToTape != null) {
            onSendToTape.invoke(label, formula)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (importMode) "Species Conc. (Tape Mode)" else "Species Concentration Calculator",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (state.precursorMode == PrecursorMode.Solid)
                                "Solid Salt Precursor • Multi-Element / Polyatomic"
                            else
                                "Liquid Stock Solution • Multi-Element / Polyatomic",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (state.precursorMode == PrecursorMode.Solid) EmeraldGreen else PurpleLiquid
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("species_concentration_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Navigate Back"
                        )
                    }
                },
                actions = {
                    // Send to Smart Lab Tape action
                    if (importMode || onSendToTape != null) {
                        IconButton(
                            onClick = { sendToTapeAction() },
                            modifier = Modifier.testTag(if (importMode) "action_return_to_tape" else "action_send_to_tape")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ReceiptLong,
                                contentDescription = if (importMode) "Calculate & Return to Tape" else "Send to Tape",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    IconButton(onClick = { showTheoryDialog = true }) {
                        Icon(Icons.Default.Info, contentDescription = "Stoichiometry Theory")
                    }
                    if (state.requiredCompoundMassGrams != null || state.requiredPipetteVolumeMl != null) {
                        ShareAction(text = viewModel.getPreparationProtocol())
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        SpeciesConcentrationContent(
            viewModel = viewModel,
            importMode = importMode,
            onSendToTapeAction = sendToTapeAction,
            modifier = Modifier.padding(innerPadding)
        )
    }

    // Theory & Math Dialog
    if (showTheoryDialog) {
        AlertDialog(
            onDismissRequest = { showTheoryDialog = false },
            title = { Text("Species Concentration Stoichiometry") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Calculates the exact amount of precursor compound required to deliver a desired elemental ion or polyatomic species concentration (e.g. Sulfate SO₄²⁻, Phosphate PO₄³⁻, Ammonium NH₄⁺, Cu²⁺, or Cl⁻).",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Polyatomic & Combined Species Math:\n" +
                                "• Combined Target Mass = Σ (Atomic Weight × Count in formula)\n" +
                                "• Mass Fraction = Combined Target Mass / Total Compound Molar Mass\n" +
                                "• Solid Precursor Mass = Target Species Mass / Mass Fraction\n" +
                                "• Liquid Pipette Vol = Target Species Mass / (Stock% × 10 × Density × Mass Fraction)",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showTheoryDialog = false }) {
                    Text("Understood")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeciesConcentrationContent(
    modifier: Modifier = Modifier,
    importMode: Boolean = false,
    onSendToTapeAction: (() -> Unit)? = null,
    viewModel: SpeciesConcentrationViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current

    var concUnitDropdownExpanded by remember { mutableStateOf(false) }
    var volUnitDropdownExpanded by remember { mutableStateOf(false) }

    val liquidPresets = listOf(
        Triple("NaOCl", setOf("Cl"), "200") to Pair("12.5", "1.08"),  // Commercial bleach
        Triple("H2O2", setOf("O"), "500") to Pair("30.0", "1.11"),   // Hydrogen peroxide
        Triple("H3PO4", setOf("P", "O"), "100") to Pair("85.0", "1.685"), // Phosphoric acid -> Phosphate
        Triple("HNO3", setOf("N", "O"), "100") to Pair("68.0", "1.41"),   // Nitric acid -> Nitrate
        Triple("HCl", setOf("Cl"), "350") to Pair("37.0", "1.19"),   // Hydrochloric acid -> Chloride
        Triple("H2SO4", setOf("S", "O"), "250") to Pair("96.0", "1.84")   // Sulfuric acid -> Sulfate
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp)
    ) {
        if (importMode) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tape_import_mode_banner"),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Smart Lab Tape Mode",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Configure target species and click 'Calculate & Return to Tape'.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
        }

        // Mode Selector: Solid Salt vs Liquid Stock
        item {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("precursor_mode_segmented_button")
            ) {
                SegmentedButton(
                    selected = state.precursorMode == PrecursorMode.Solid,
                    onClick = { viewModel.setPrecursorMode(PrecursorMode.Solid) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Scale,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                ) {
                    Text(
                        text = "Solid Salt (Weigh)",
                        fontWeight = if (state.precursorMode == PrecursorMode.Solid) FontWeight.Bold else FontWeight.Normal
                    )
                }

                SegmentedButton(
                    selected = state.precursorMode == PrecursorMode.Liquid,
                    onClick = { viewModel.setPrecursorMode(PrecursorMode.Liquid) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Science,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                ) {
                    Text(
                        text = "Liquid Stock (Pipette)",
                        fontWeight = if (state.precursorMode == PrecursorMode.Liquid) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        // Section 1: Chemical Precursor Formula & Stock Properties
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("section_formula_input_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (state.precursorMode == PrecursorMode.Solid) EmeraldGreen.copy(alpha = 0.15f) else PurpleLiquid.copy(alpha = 0.15f),
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    "1",
                                    fontWeight = FontWeight.Bold,
                                    color = if (state.precursorMode == PrecursorMode.Solid) EmeraldGreen else PurpleLiquid,
                                    fontSize = 14.sp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (state.precursorMode == PrecursorMode.Solid) "Precursor Salt Formula" else "Stock Solution Formula & Grade",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Chemical Formula Input Field
                    OutlinedTextField(
                        value = state.formulaInput,
                        onValueChange = { viewModel.updateFormula(it) },
                        label = { Text("Chemical Formula") },
                        placeholder = { Text("Chemical Formula") },
                        singleLine = true,
                        isError = state.errorMessage != null && state.formulaInput.isNotEmpty(),
                        supportingText = {
                            if (state.errorMessage != null && state.formulaInput.isNotEmpty()) {
                                Text(state.errorMessage ?: "", color = MaterialTheme.colorScheme.error)
                            } else {
                                Text("Parentheses & hydrates supported (e.g., (NH4)2SO4, Fe(NO3)3, CuSO4.5H2O)")
                            }
                        },
                        trailingIcon = {
                            if (state.formulaInput.isNotEmpty()) {
                                IconButton(onClick = { viewModel.updateFormula("") }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear Formula")
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                viewModel.commitCurrentPrecursorToRecent()
                                focusManager.clearFocus()
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chemical_formula_text_field")
                    )

                    // Liquid Stock Specific Fields (Stock % and Density)
                    AnimatedVisibility(
                        visible = state.precursorMode == PrecursorMode.Liquid,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Column {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = state.stockConcentrationPercent,
                                    onValueChange = { viewModel.updateStockConcentrationPercent(it) },
                                    label = { Text("Stock Conc (%)") },
                                    placeholder = { Text("12.5") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    trailingIcon = { Text("%", modifier = Modifier.padding(end = 12.dp)) },
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .testTag("stock_concentration_percent_input")
                                )

                                OutlinedTextField(
                                    value = state.stockDensity,
                                    onValueChange = { viewModel.updateStockDensity(it) },
                                    label = { Text("Density (g/mL)") },
                                    placeholder = { Text("1.0") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    supportingText = { Text("Aqueous ~1.0") },
                                    modifier = Modifier
                                        .weight(1.0f)
                                        .testTag("stock_density_input")
                                )
                            }
                        }
                    }

                    // Dynamic Recent Precursors / Stock Presets
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (state.precursorMode == PrecursorMode.Solid) "Recent Precursors:" else "Common Liquid Stocks (Bleach, Acids):",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    if (state.precursorMode == PrecursorMode.Solid) {
                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("recent_precursors_row"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(
                                items = state.recentPrecursors,
                                key = { it }
                            ) { formula ->
                                AssistChip(
                                    onClick = {
                                        viewModel.selectRecentPrecursor(formula)
                                    },
                                    label = { Text(formula) },
                                    modifier = Modifier.testTag("recent_precursor_chip_$formula")
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            liquidPresets.forEach { (triple, pair) ->
                                val (formula, targets, conc) = triple
                                val (percent, density) = pair
                                AssistChip(
                                    onClick = {
                                        viewModel.applyPreset(
                                            formula = formula,
                                            targetElems = targets,
                                            conc = conc,
                                            unit = ConcentrationUnit.MgPerL,
                                            mode = PrecursorMode.Liquid,
                                            stockPercent = percent
                                        )
                                        viewModel.updateStockDensity(density)
                                    },
                                    label = {
                                        val targetStr = targets.joinToString("+")
                                        Text("$formula $percent% ($targetStr)")
                                    }
                                )
                            }
                        }
                    }

                    // Molar Mass Readout (Single-line layout)
                    if (state.isFormulaValid && state.totalMolarMass > 0.0) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Molar Mass:",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = String.format(Locale.US, "%.3f g/mol", state.totalMolarMass),
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section 2: Multi-Select Target Active Species (Polyatomic Ions)
        item {
            AnimatedVisibility(
                visible = state.isFormulaValid && state.parsedElements.isNotEmpty(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("section_target_species_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = CyanPrimary.copy(alpha = 0.15f),
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("2", fontWeight = FontWeight.Bold, color = CyanPrimary, fontSize = 14.sp)
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Select Target Species / Polyatomic Ions",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Tap one or multiple elements to define your target active species. Select multiple elements to calculate polyatomic ions (e.g., S + O = Sulfate SO₄, P + O = Phosphate PO₄):",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Multi-select toggle chips for constituent elements
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.parsedElements.forEach { elementSymbol ->
                                val isSelected = state.selectedTargetElements.contains(elementSymbol)
                                val count = state.elementCounts[elementSymbol] ?: 1
                                val atomicWeight = ChemicalFormulaParser.PERIODIC_TABLE[elementSymbol] ?: 0.0
                                val elementFullName = ChemicalFormulaParser.ELEMENT_FULL_NAMES[elementSymbol] ?: ""

                                FilterChip(
                                    selected = isSelected,
                                    onClick = { viewModel.toggleTargetElement(elementSymbol) },
                                    label = {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.padding(vertical = 4.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = if (count > 1) "$elementSymbol$count" else elementSymbol,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 15.sp
                                                )
                                                if (isSelected) {
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = String.format(Locale.US, "%.2f u", atomicWeight * count),
                                                fontSize = 11.sp,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (elementFullName.isNotEmpty()) {
                                                Text(
                                                    text = elementFullName,
                                                    fontSize = 9.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    },
                                    modifier = Modifier.testTag("element_chip_$elementSymbol")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (state.selectedTargetElements.isEmpty()) {
                            // Empty selection prompt
                            Surface(
                                color = AmberWarn.copy(alpha = 0.1f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, AmberWarn.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.TouchApp,
                                        contentDescription = null,
                                        tint = AmberWarn,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Please select at least one element above (e.g. S and O for Sulfate).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AmberWarn
                                    )
                                }
                            }
                        } else {
                            // Combined Species Summary Card
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, CyanPrimary.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Active Target Species:",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = state.combinedTargetFormula.ifEmpty { state.selectedTargetElements.joinToString(", ") },
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = FontFamily.Monospace,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = state.selectedTargetElements.mapNotNull { ChemicalFormulaParser.ELEMENT_FULL_NAMES[it] }.joinToString(" + "),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        // Combined Mass Badge
                                        Surface(
                                            color = CyanPrimary,
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                horizontalAlignment = Alignment.End
                                            ) {
                                                Text(
                                                    text = String.format(Locale.US, "%.2f%%", state.massFraction * 100),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 16.sp,
                                                    color = Color.White
                                                )
                                                Text(
                                                    text = "Mass Fraction",
                                                    fontSize = 9.sp,
                                                    color = Color.White.copy(alpha = 0.8f)
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                    Spacer(modifier = Modifier.height(8.dp))

                                    // Mathematical Breakdown details
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Combined Target Molar Mass:",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${String.format(Locale.US, "%.3f", state.combinedTargetMolarMass)} g/mol",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = FontFamily.Monospace,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    if (state.precursorMode == PrecursorMode.Liquid && state.effectiveStockSpeciesConcMgPerL != null) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "Effective Stock Concentration:",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = String.format(Locale.US, "%.1f mg/L (%.3f g/L)", state.effectiveStockSpeciesConcMgPerL ?: 0.0, state.effectiveStockSpeciesConcGPerL ?: 0.0),
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                fontFamily = FontFamily.Monospace,
                                                color = PurpleLiquid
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

        // Section 3: Desired Target Concentration & Volume
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("section_target_specs_card"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = AmberWarn.copy(alpha = 0.15f),
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("3", fontWeight = FontWeight.Bold, color = AmberWarn, fontSize = 14.sp)
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Desired Solution Target Specs",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Concentration Row with Unit Dropdown
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = state.targetConcentration,
                            onValueChange = { viewModel.updateTargetConcentration(it) },
                            label = { Text("Target [${state.selectedTargetElementDisplay.ifEmpty { "Species" }}]") },
                            placeholder = { Text("100") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.5f)
                                .testTag("target_concentration_input")
                        )

                        ExposedDropdownMenuBox(
                            expanded = concUnitDropdownExpanded,
                            onExpandedChange = { concUnitDropdownExpanded = it },
                            modifier = Modifier.weight(1.3f)
                        ) {
                            OutlinedTextField(
                                value = state.concentrationUnit.label,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Unit") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = concUnitDropdownExpanded) },
                                modifier = Modifier
                                    .menuAnchor()
                                    .fillMaxWidth()
                                    .testTag("concentration_unit_selector")
                            )
                            ExposedDropdownMenu(
                                expanded = concUnitDropdownExpanded,
                                onDismissRequest = { concUnitDropdownExpanded = false }
                            ) {
                                ConcentrationUnit.values().forEach { unit ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(unit.label, fontWeight = FontWeight.SemiBold)
                                                Text(unit.description, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        },
                                        onClick = {
                                            viewModel.updateConcentrationUnit(unit)
                                            concUnitDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Target Volume Row with Unit Dropdown
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = state.targetVolume,
                            onValueChange = { viewModel.updateTargetVolume(it) },
                            label = { Text("Total Solution Volume") },
                            placeholder = { Text("500") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.5f)
                                .testTag("target_volume_input")
                        )

                        ExposedDropdownMenuBox(
                            expanded = volUnitDropdownExpanded,
                            onExpandedChange = { volUnitDropdownExpanded = it },
                            modifier = Modifier.weight(1.3f)
                        ) {
                            OutlinedTextField(
                                value = state.volumeUnit.label,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Unit") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = volUnitDropdownExpanded) },
                                modifier = Modifier
                                    .menuAnchor()
                                    .fillMaxWidth()
                                    .testTag("volume_unit_selector")
                            )
                            ExposedDropdownMenu(
                                expanded = volUnitDropdownExpanded,
                                onDismissRequest = { volUnitDropdownExpanded = false }
                            ) {
                                VolumeUnit.values().forEach { unit ->
                                    DropdownMenuItem(
                                        text = { Text(unit.label) },
                                        onClick = {
                                            viewModel.updateVolumeUnit(unit)
                                            volUnitDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 4: Result Card (Solid Mass vs Liquid Pipette Volume)
        item {
            var outputMassUnit by remember { mutableStateOf("mg") }
            var outputMassMenuExpanded by remember { mutableStateOf(false) }
            val outputMassUnits = listOf("mg", "g", "kg")

            fun formatMassForUnit(grams: Double, unit: String): String {
                val converted = when (unit) {
                    "mg" -> grams * 1000.0
                    "kg" -> grams / 1000.0
                    else -> grams // "g"
                }
                if (converted == 0.0) return "0.000"
                val absVal = kotlin.math.abs(converted)
                return when {
                    absVal < 0.0001 || absVal >= 1_000_000.0 -> String.format(Locale.US, "%.3e", converted)
                    absVal < 0.01 -> String.format(Locale.US, "%.5f", converted)
                    else -> String.format(Locale.US, "%.3f", converted)
                }
            }

            if (state.precursorMode == PrecursorMode.Solid) {
                // SOLID PRECURSOR RESULT CARD
                AnimatedVisibility(
                    visible = state.requiredCompoundMassGrams != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    state.requiredCompoundMassGrams?.let { compoundGrams ->
                        val formattedPrimaryMass = formatMassForUnit(compoundGrams, outputMassUnit)
                        val formattedTargetSpeciesMass = formatMassForUnit(
                            state.targetElementMassGrams ?: 0.0,
                            outputMassUnit
                        )

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("result_mass_card"),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.5.dp, EmeraldGreen.copy(alpha = 0.6f))
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(EmeraldGreen)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "REQUIRED PRECURSOR MASS",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp,
                                        color = EmeraldGreen
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Single Result Readout with Clickable Output Unit Selector ("mg", "g", "kg")
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = formattedPrimaryMass,
                                        style = MaterialTheme.typography.displayMedium,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )

                                    Box {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = EmeraldGreen.copy(alpha = 0.12f),
                                            border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.4f)),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { outputMassMenuExpanded = true }
                                                .testTag("output_mass_unit_selector")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = outputMassUnit,
                                                    style = MaterialTheme.typography.titleLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = EmeraldGreen
                                                )
                                                Spacer(modifier = Modifier.width(2.dp))
                                                Icon(
                                                    imageVector = Icons.Default.ArrowDropDown,
                                                    contentDescription = "Select Output Mass Unit",
                                                    tint = EmeraldGreen,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }

                                        DropdownMenu(
                                            expanded = outputMassMenuExpanded,
                                            onDismissRequest = { outputMassMenuExpanded = false }
                                        ) {
                                            outputMassUnits.forEach { unit ->
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            text = unit,
                                                            fontWeight = if (unit == outputMassUnit) FontWeight.Bold else FontWeight.Normal,
                                                            color = if (unit == outputMassUnit) EmeraldGreen else MaterialTheme.colorScheme.onSurface
                                                        )
                                                    },
                                                    onClick = {
                                                        outputMassUnit = unit
                                                        outputMassMenuExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = "Mass of pure ${state.formulaInput.trim()} needed to achieve ${state.targetConcentration} ${state.concentrationUnit.label} of ${state.selectedTargetElementDisplay} in ${state.targetVolume} ${state.volumeUnit.label}.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Spacer(modifier = Modifier.height(14.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                Spacer(modifier = Modifier.height(12.dp))

                                // Stoichiometry Breakdown Details (Single-Unit Target Species Mass)
                                Text(
                                    text = "Stoichiometric Breakdown:",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(6.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Target Species Mass (${state.selectedTargetElementDisplay}):",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "$formattedTargetSpeciesMass $outputMassUnit",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = FontFamily.Monospace,
                                        color = CyanPrimary
                                    )
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Moles of ${state.selectedTargetElementDisplay}:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.5e mol", state.targetElementMoles ?: 0.0),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Elemental Mass Fraction:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.2f%%", state.massFraction * 100),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = AmberWarn
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // Preparation Steps Card (Dynamic outputMassUnit)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "Laboratory Prep Protocol:",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        val massLabel = "$formattedPrimaryMass $outputMassUnit"
                                        Text(
                                            text = "1. Weigh exactly $massLabel of ${state.formulaInput.trim()} on an analytical balance.\n" +
                                                    "2. Dissolve in ~80% of solvent (${state.volumeUnit.label}) with stirring.\n" +
                                                    "3. Transfer to volumetric flask and dilute to final volume of ${state.targetVolume} ${state.volumeUnit.label}.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 12.sp,
                                            lineHeight = 16.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // LIQUID PRECURSOR RESULT CARD (PIPETTE VOLUME)
                AnimatedVisibility(
                    visible = state.requiredPipetteVolumeMl != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    state.requiredPipetteVolumeMl?.let { pipetteMl ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("result_pipette_card"),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.5.dp, PurpleLiquid.copy(alpha = 0.6f))
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(PurpleLiquid)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "REQUIRED VOLUME TO PIPETTE",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp,
                                        color = PurpleLiquid
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // Prominent Pipette Readout with Adaptive Scaling
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    val formattedVol = state.formattedPipetteVolume
                                    val valStr = formattedVol?.primaryValue ?: if (pipetteMl < 1.0)
                                        String.format(Locale.US, "%.2f", state.requiredPipetteVolumeMicroL ?: (pipetteMl * 1000.0))
                                    else
                                        String.format(Locale.US, "%.3f", pipetteMl)
                                    val unitStr = formattedVol?.primaryUnit ?: if (pipetteMl < 1.0) "µL" else "mL"
                                    val secStr = formattedVol?.secondaryDisplay ?: if (pipetteMl < 1.0)
                                        "(${String.format(Locale.US, "%.4f mL", pipetteMl)})"
                                    else
                                        "(${String.format(Locale.US, "%.1f µL", pipetteMl * 1000.0)})"

                                    Text(
                                        text = valStr,
                                        style = MaterialTheme.typography.displayMedium,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = " $unitStr",
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = PurpleLiquid,
                                        modifier = Modifier.padding(bottom = 6.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = secStr,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(bottom = 8.dp)
                                    )
                                }

                                Text(
                                    text = "Volume of ${state.stockConcentrationPercent}% ${state.formulaInput.trim()} stock solution needed to achieve ${state.targetConcentration} ${state.concentrationUnit.label} of ${state.selectedTargetElementDisplay} in ${state.targetVolume} ${state.volumeUnit.label}.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Spacer(modifier = Modifier.height(14.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                Spacer(modifier = Modifier.height(12.dp))

                                // Liquid Stoichiometric Breakdown Details
                                Text(
                                    text = "Stock Solution & Species Breakdown:",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(6.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Effective [${state.selectedTargetElementDisplay}] in Stock:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.1f mg/L (%.3f g/L)", state.effectiveStockSpeciesConcMgPerL ?: 0.0, state.effectiveStockSpeciesConcGPerL ?: 0.0),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = FontFamily.Monospace,
                                        color = PurpleLiquid
                                    )
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Target Species Mass Required:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.4f g (%.1f mg)", state.targetElementMassGrams ?: 0.0, (state.targetElementMassGrams ?: 0.0) * 1000),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = FontFamily.Monospace,
                                        color = CyanPrimary
                                    )
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Mass Fraction in Compound:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.2f%%", state.massFraction * 100),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = AmberWarn
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // Liquid Prep Protocol Card
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "Laboratory Pipetting Protocol:",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        val displayVol = if (pipetteMl < 1.0)
                                            String.format(Locale.US, "%.1f µL", state.requiredPipetteVolumeMicroL ?: (pipetteMl * 1000.0))
                                        else
                                            String.format(Locale.US, "%.3f mL", pipetteMl)

                                        Text(
                                            text = "1. Fill volumetric flask with ~50% of the solvent (${state.volumeUnit.label}).\n" +
                                                    "2. Using a calibrated pipette, draw exactly $displayVol of ${state.stockConcentrationPercent}% ${state.formulaInput.trim()} stock solution.\n" +
                                                    "3. Dispense aliquot into flask and dilute with solvent up to the ${state.targetVolume} ${state.volumeUnit.label} meniscus line.\n" +
                                                    "4. Invert repeatedly to ensure homogeneous solution mixing.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 12.sp,
                                            lineHeight = 16.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (importMode || onSendToTapeAction != null) {
            item {
                Button(
                    onClick = { onSendToTapeAction?.invoke() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(if (importMode) "calculate_and_return_to_tape_button" else "button_send_to_tape"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(Icons.Default.ReceiptLong, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (importMode) "Calculate & Return to Tape" else "Send Context to Smart Lab Tape")
                }
            }
        }
    }
}
