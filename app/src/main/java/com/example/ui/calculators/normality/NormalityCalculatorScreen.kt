package com.example.ui.calculators.normality

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.example.ui.components.ShareAction
import com.example.ui.dashboard.LocalDashboardViewModel
import com.example.ui.theme.OutlineColor

private val NavyPrimary = Color(0xFF1E3A8A) // Slate / Navy blue primary
private val NavyContainer = Color(0xFFE0E7FF)
private val BlueAccent = Color(0xFF2563EB)
private val EmeraldAccent = Color(0xFF059669)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NormalityCalculatorScreen(
    viewModel: NormalityViewModel,
    onBack: () -> Unit,
    importMode: Boolean = false,
    navController: NavController? = null,
    onSendToTape: ((stepLabel: String, formula: String) -> Unit)? = null
) {
    val context = LocalContext.current
    val selectedMode by viewModel.selectedMode.collectAsStateWithLifecycle()
    val selectedReagent by viewModel.selectedReagent.collectAsStateWithLifecycle()

    val massVolumeResult by viewModel.massVolumeResult.collectAsStateWithLifecycle()
    val converterResult by viewModel.converterResult.collectAsStateWithLifecycle()
    val stockResult by viewModel.stockResult.collectAsStateWithLifecycle()

    val currentResult = when (selectedMode) {
        NormalityMode.MASS_VOLUME -> massVolumeResult
        NormalityMode.MOLARITY_CONVERTER -> converterResult
        NormalityMode.CONCENTRATED_STOCK -> stockResult
    }

    var showReagentModal by remember { mutableStateOf(false) }
    var isBreakdownExpanded by remember { mutableStateOf(false) }

    val sendToTapeAction: () -> Unit = {
        val (formula, label) = viewModel.getExportFormula()
        if (navController?.previousBackStackEntry != null) {
            navController.previousBackStackEntry?.savedStateHandle?.set("importedFormula", formula)
            navController.previousBackStackEntry?.savedStateHandle?.set("importedLabel", label)
            navController.popBackStack()
        } else if (onSendToTape != null) {
            onSendToTape.invoke(label, formula)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (importMode) "Normality (Tape Mode)" else "Normality Calculator",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    val shareSummary = buildString {
                        appendLine("LabCalc Pro: Normality (${selectedMode.title})")
                        selectedReagent?.let {
                            appendLine("Reagent: ${it.name} [${it.formula}] (Mw: ${it.molarMass} g/mol, n=${it.nFactor}, EqW: ${it.equivalentWeight} g/eq)")
                        }
                        if (currentResult.isValid) {
                            appendLine("Result: ${currentResult.primaryValue} ${currentResult.primaryUnit}")
                            appendLine("Details: ${currentResult.secondaryValue}")
                        }
                    }
                    ShareAction(text = shareSummary)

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
                }
            )
        }
    ) { padding ->
        val modes = NormalityMode.values()
        val selectedTabIndex = selectedMode.ordinal

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Standard Material 3 TabRow matching Lux Meter
            TabRow(
                selectedTabIndex = selectedTabIndex,
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.primary,
                indicator = { tabPositions ->
                    if (selectedTabIndex in tabPositions.indices) {
                        with(TabRowDefaults) {
                            SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTabIndex]),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                divider = {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("normality_tab_row")
            ) {
                modes.forEachIndexed { index, mode ->
                    val isSelected = selectedTabIndex == index
                    Tab(
                        selected = isSelected,
                        onClick = { viewModel.selectMode(mode) },
                        selectedContentColor = MaterialTheme.colorScheme.primary,
                        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        text = {
                            Text(
                                text = mode.title,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        modifier = Modifier.testTag("normality_tab_$index")
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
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
                                        text = "Configure parameters and click 'Calculate & Return to Tape'.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }
                    }
                }

            // Quick Reagent Selector Banner
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (selectedReagent != null) NavyContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (selectedReagent != null) NavyPrimary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (selectedReagent != null) NavyPrimary else MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Science,
                                contentDescription = null,
                                tint = if (selectedReagent != null) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            if (selectedReagent != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        selectedReagent!!.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = BlueAccent.copy(alpha = 0.15f),
                                        contentColor = BlueAccent
                                    ) {
                                        Text(
                                            selectedReagent!!.formula,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    "Mw: ${selectedReagent!!.molarMass} g/mol | n = ${selectedReagent!!.nFactor} eq/mol | EqW = ${selectedReagent!!.equivalentWeight} g/eq",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                selectedReagent!!.reactionContext?.let {
                                    Text(
                                        it,
                                        fontSize = 10.sp,
                                        color = EmeraldAccent,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            } else {
                                Text(
                                    "Offline Reagent Database",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                                Text(
                                    "Select standard acids, bases, redox reagents & salts",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (selectedReagent != null) {
                            IconButton(onClick = { viewModel.clearSelectedReagent() }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear Reagent", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                        Button(
                            onClick = { showReagentModal = true },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
                        ) {
                            Text(
                                if (selectedReagent == null) "Select" else "Change",
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            // Mode-specific input fields
            item {
                when (selectedMode) {
                    NormalityMode.MASS_VOLUME -> MassVolumeModeInputs(viewModel = viewModel)
                    NormalityMode.MOLARITY_CONVERTER -> MolarityConverterInputs(viewModel = viewModel)
                    NormalityMode.CONCENTRATED_STOCK -> ConcentratedStockInputs(viewModel = viewModel)
                }
            }

            // Calculation Result Card with Real-time dynamic updates and copy-to-clipboard
            item {
                ResultDisplayCard(
                    result = currentResult,
                    onCopyResult = {
                        if (currentResult.isValid) {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText("Normality Result", "${currentResult.primaryValue} ${currentResult.primaryUnit}")
                            clipboard.setPrimaryClip(clip)
                            Toast.makeText(context, "Copied ${currentResult.primaryValue} ${currentResult.primaryUnit} to clipboard", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }

            // Interactive Step-by-Step Breakdown Accordion
            if (currentResult.isValid && currentResult.formulaBreakdown.isNotEmpty()) {
                item {
                    CalculationBreakdownAccordion(
                        isExpanded = isBreakdownExpanded,
                        onToggle = { isBreakdownExpanded = !isBreakdownExpanded },
                        breakdown = currentResult.formulaBreakdown
                    )
                }
            }

            if (importMode || onSendToTape != null) {
                item {
                    Button(
                        onClick = { sendToTapeAction() },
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
    }

    if (showReagentModal) {
        ReagentSelectionModal(
            onDismiss = { showReagentModal = false },
            onSelect = { reagent ->
                viewModel.selectReagent(reagent)
                showReagentModal = false
            }
        )
    }
}

@Composable
private fun MassVolumeModeInputs(viewModel: NormalityViewModel) {
    val context = LocalContext.current
    val chemicalFormulaInput by viewModel.chemicalFormulaInput.collectAsStateWithLifecycle()
    val nFactorSuggestionReason by viewModel.nFactorSuggestionReason.collectAsStateWithLifecycle()
    val massInput by viewModel.massInput.collectAsStateWithLifecycle()
    val massUnit by viewModel.massUnit.collectAsStateWithLifecycle()
    val molarMassInput by viewModel.molarMassInput.collectAsStateWithLifecycle()
    val nFactorInput by viewModel.nFactorInput.collectAsStateWithLifecycle()
    val volInput by viewModel.volInput.collectAsStateWithLifecycle()
    val volUnit by viewModel.volUnit.collectAsStateWithLifecycle()
    val targetNormalityInput by viewModel.targetNormalityInput.collectAsStateWithLifecycle()
    val selectedReagent by viewModel.selectedReagent.collectAsStateWithLifecycle()

    val computedEqWeight = remember(molarMassInput, nFactorInput) {
        val mw = molarMassInput.toDoubleOrNull()
        val nf = nFactorInput.toDoubleOrNull()
        if (mw != null && nf != null && mw > 0.0 && nf > 0.0) {
            mw / nf
        } else null
    }

    val parsedFormulaMw = remember(chemicalFormulaInput) {
        if (chemicalFormulaInput.isNotBlank()) calculateMolarMass(chemicalFormulaInput) else null
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Smart Chemical Formula Input Field at the top of the input section
        OutlinedTextField(
            value = chemicalFormulaInput,
            onValueChange = { viewModel.onChemicalFormulaChanged(it) },
            label = { Text("Chemical Formula (e.g., H2SO4, Ca(OH)2, CuSO4.5H2O)") },
            placeholder = { Text("Type formula to auto-fill Mw & n-factor") },
            leadingIcon = {
                Icon(
                    Icons.Default.Science,
                    contentDescription = null,
                    tint = NavyPrimary
                )
            },
            trailingIcon = {
                if (chemicalFormulaInput.isNotEmpty()) {
                    IconButton(onClick = { viewModel.onChemicalFormulaChanged("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear Formula")
                    }
                }
            },
            supportingText = {
                when {
                    chemicalFormulaInput.isBlank() -> {
                        Text("Supports parentheses & hydrates (. or *), e.g., Al2(SO4)3, Na2CO3*10H2O")
                    }
                    parsedFormulaMw != null -> {
                        Text(
                            text = "Parsed Mw = ${String.format(java.util.Locale.US, "%.3f", parsedFormulaMw)} g/mol" +
                                (computedEqWeight?.let { "  •  EqW = ${String.format(java.util.Locale.US, "%.2f", it)} g/eq" } ?: ""),
                            color = EmeraldAccent,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    else -> {
                        Text(
                            text = "Check capitalization/parentheses (e.g., H2SO4, Ca(OH)2)",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("normality_formula_input")
        )

        // 2. Molar Mass & n-factor Row (auto-populated from formula, manually editable)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = molarMassInput,
                onValueChange = { viewModel.molarMassInput.value = it },
                label = { Text("Molar Mass (Mw) in g/mol") },
                placeholder = { Text("e.g. 98.08") },
                supportingText = {
                    if (selectedReagent != null) {
                        Text("${selectedReagent!!.formula}: ${selectedReagent!!.molarMass} g/mol")
                    } else if (computedEqWeight != null) {
                        Text(
                            text = "EqW = ${String.format(java.util.Locale.US, "%.2f", computedEqWeight)} g/eq",
                            fontWeight = FontWeight.SemiBold,
                            color = NavyPrimary
                        )
                    } else {
                        Text("Molecular weight (g/mol)")
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("normality_mw_input")
            )

            OutlinedTextField(
                value = nFactorInput,
                onValueChange = {
                    viewModel.nFactorInput.value = it
                    if (it.isNotBlank()) {
                        viewModel.nFactorSuggestionReason.value = "Manual override (z=$it)"
                    } else {
                        viewModel.nFactorSuggestionReason.value = null
                    }
                },
                label = { Text("n-factor (Valency)") },
                placeholder = { Text("e.g. 2") },
                supportingText = {
                    if (!nFactorSuggestionReason.isNullOrBlank()) {
                        Text(
                            text = nFactorSuggestionReason!!,
                            fontWeight = FontWeight.Medium,
                            color = NavyPrimary
                        )
                    } else if (computedEqWeight != null) {
                        Text(
                            text = "EqW = ${String.format(java.util.Locale.US, "%.2f", computedEqWeight)} g/eq",
                            fontWeight = FontWeight.SemiBold,
                            color = NavyPrimary
                        )
                    } else {
                        Text("Equivalents / mol")
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("normality_nfactor_input")
            )
        }

        // 3. Dynamic Solve-for-X Variables: Mass, Volume, Target Normality
        UnitInputRow(
            label = "Mass of Solute",
            value = massInput,
            onValueChange = { viewModel.massInput.value = it },
            selectedUnit = massUnit.label,
            units = MassUnit.values().map { it.label },
            onUnitSelected = { label ->
                viewModel.massUnit.value = MassUnit.values().first { it.label == label }
            },
            placeholder = "Leave empty to calculate",
            testTag = "normality_mass_input"
        )

        UnitInputRow(
            label = "Solution Volume",
            value = volInput,
            onValueChange = { viewModel.volInput.value = it },
            selectedUnit = volUnit.label,
            units = VolUnit.values().map { it.label },
            onUnitSelected = { label ->
                viewModel.volUnit.value = VolUnit.values().first { it.label == label }
            },
            placeholder = "Leave empty to calculate",
            testTag = "normality_volume_input"
        )

        OutlinedTextField(
            value = targetNormalityInput,
            onValueChange = { viewModel.targetNormalityInput.value = it },
            label = { Text("Target Normality (N)") },
            placeholder = { Text("Leave empty to calculate") },
            trailingIcon = {
                if (targetNormalityInput.isNotEmpty()) {
                    IconButton(onClick = { viewModel.targetNormalityInput.value = "" }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear Target Normality")
                    }
                }
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("normality_target_n_input")
        )

        Button(
            onClick = {
                val mw = molarMassInput.toDoubleOrNull()
                val nf = nFactorInput.toDoubleOrNull()
                if (mw == null || mw <= 0.0 || nf == null || nf <= 0.0) {
                    Toast.makeText(
                        context,
                        "Please enter valid Molar Mass (Mw) and n-factor (> 0)",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@Button
                }

                val isMassEmpty = massInput.isBlank()
                val isVolEmpty = volInput.isBlank()
                val isNormEmpty = targetNormalityInput.isBlank()
                val emptyCount = listOf(isMassEmpty, isVolEmpty, isNormEmpty).count { it }

                if (emptyCount != 1) {
                    val message = if (emptyCount == 0) {
                        "All 3 fields are filled. Leave exactly ONE field (Mass, Volume, or Target Normality) empty to solve for it."
                    } else {
                        "Please fill in 2 fields and leave exactly ONE field empty to calculate."
                    }
                    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("normality_calculate_button"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
        ) {
            Icon(Icons.Default.Calculate, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Calculate", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun MolarityConverterInputs(viewModel: NormalityViewModel) {
    val direction by viewModel.conversionDirection.collectAsStateWithLifecycle()
    val inputVal by viewModel.converterInputVal.collectAsStateWithLifecycle()
    val nFactor by viewModel.converterNFactor.collectAsStateWithLifecycle()
    val selectedReagent by viewModel.selectedReagent.collectAsStateWithLifecycle()

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Toggle direction
        Surface(
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, NavyPrimary.copy(alpha = 0.3f)),
            color = NavyContainer.copy(alpha = 0.3f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (direction == MolarityConversionDirection.M_TO_N) "Mode: Molarity (M) ➔ Normality (N)" else "Mode: Normality (N) ➔ Molarity (M)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = NavyPrimary
                )
                IconButton(
                    onClick = {
                        viewModel.conversionDirection.value = if (direction == MolarityConversionDirection.M_TO_N) {
                            MolarityConversionDirection.N_TO_M
                        } else {
                            MolarityConversionDirection.M_TO_N
                        }
                    }
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.CompareArrows,
                        contentDescription = "Switch conversion direction",
                        tint = NavyPrimary
                    )
                }
            }
        }

        // Input value
        OutlinedTextField(
            value = inputVal,
            onValueChange = { viewModel.converterInputVal.value = it },
            label = {
                Text(if (direction == MolarityConversionDirection.M_TO_N) "Molarity (M or mol/L)" else "Normality (N or eq/L)")
            },
            placeholder = { Text("e.g. 0.100") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        // n-factor selector buttons
        Text(
            "Reaction Factor (n-factor / equivalents per mole):",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            (1..6).forEach { factor ->
                val isSelected = nFactor == factor
                Surface(
                    onClick = { viewModel.converterNFactor.value = factor },
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) NavyPrimary else Color.White,
                    contentColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) NavyPrimary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "n=$factor",
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        if (selectedReagent != null) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Loaded from ${selectedReagent!!.formula}: n = ${selectedReagent!!.nFactor} (${selectedReagent!!.category.label})",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(8.dp)
                )
            }
        }
    }
}

@Composable
private fun ConcentratedStockInputs(viewModel: NormalityViewModel) {
    val chemicalFormulaInput by viewModel.chemicalFormulaInput.collectAsStateWithLifecycle()
    val nFactorSuggestionReason by viewModel.nFactorSuggestionReason.collectAsStateWithLifecycle()
    val sg by viewModel.stockSpecificGravity.collectAsStateWithLifecycle()
    val purity by viewModel.stockPurityPercent.collectAsStateWithLifecycle()
    val targetN by viewModel.stockTargetNormality.collectAsStateWithLifecycle()
    val targetV by viewModel.stockTargetVolume.collectAsStateWithLifecycle()
    val targetVUnit by viewModel.stockTargetVolUnit.collectAsStateWithLifecycle()
    val molarMassInput by viewModel.molarMassInput.collectAsStateWithLifecycle()
    val nFactorInput by viewModel.nFactorInput.collectAsStateWithLifecycle()
    val selectedReagent by viewModel.selectedReagent.collectAsStateWithLifecycle()

    val computedEqWeight = remember(molarMassInput, nFactorInput) {
        val mw = molarMassInput.toDoubleOrNull()
        val nf = nFactorInput.toDoubleOrNull()
        if (mw != null && nf != null && mw > 0.0 && nf > 0.0) {
            mw / nf
        } else null
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = chemicalFormulaInput,
            onValueChange = { viewModel.onChemicalFormulaChanged(it) },
            label = { Text("Chemical Formula (e.g., H2SO4, HCl, HNO3)") },
            placeholder = { Text("Type formula to auto-fill Mw & n-factor") },
            leadingIcon = {
                Icon(
                    Icons.Default.Science,
                    contentDescription = null,
                    tint = NavyPrimary
                )
            },
            trailingIcon = {
                if (chemicalFormulaInput.isNotEmpty()) {
                    IconButton(onClick = { viewModel.onChemicalFormulaChanged("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear Formula")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("stock_formula_input")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = sg,
                onValueChange = { viewModel.stockSpecificGravity.value = it },
                label = { Text("Specific Gravity (d)") },
                placeholder = { Text("e.g. 1.84") },
                supportingText = { Text("Density (g/mL)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )

            OutlinedTextField(
                value = purity,
                onValueChange = { viewModel.stockPurityPercent.value = it },
                label = { Text("Purity / Assay (%)") },
                placeholder = { Text("e.g. 96.0") },
                supportingText = { Text("% w/w active") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = molarMassInput,
                onValueChange = { viewModel.molarMassInput.value = it },
                label = { Text("Molar Mass (Mw) in g/mol") },
                placeholder = { Text("e.g. 98.08") },
                supportingText = {
                    if (selectedReagent != null) {
                        Text("${selectedReagent!!.formula}: ${selectedReagent!!.molarMass} g/mol")
                    } else if (computedEqWeight != null) {
                        Text(
                            text = "EqW = ${String.format(java.util.Locale.US, "%.2f", computedEqWeight)} g/eq",
                            fontWeight = FontWeight.SemiBold,
                            color = NavyPrimary
                        )
                    } else {
                        Text("Molecular weight (g/mol)")
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("stock_mw_input")
            )

            OutlinedTextField(
                value = nFactorInput,
                onValueChange = {
                    viewModel.nFactorInput.value = it
                    if (it.isNotBlank()) {
                        viewModel.nFactorSuggestionReason.value = "Manual override (z=$it)"
                    } else {
                        viewModel.nFactorSuggestionReason.value = null
                    }
                },
                label = { Text("n-factor (Valency)") },
                placeholder = { Text("e.g. 2") },
                supportingText = {
                    if (!nFactorSuggestionReason.isNullOrBlank()) {
                        Text(
                            text = nFactorSuggestionReason!!,
                            fontWeight = FontWeight.Medium,
                            color = NavyPrimary
                        )
                    } else if (computedEqWeight != null) {
                        Text(
                            text = "EqW = ${String.format(java.util.Locale.US, "%.2f", computedEqWeight)} g/eq",
                            fontWeight = FontWeight.SemiBold,
                            color = NavyPrimary
                        )
                    } else {
                        Text("Equivalents / mol")
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("stock_nfactor_input")
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = targetN,
                onValueChange = { viewModel.stockTargetNormality.value = it },
                label = { Text("Target Normality (N)") },
                placeholder = { Text("e.g. 1.000") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )

            UnitInputRow(
                label = "Target Volume",
                value = targetV,
                onValueChange = { viewModel.stockTargetVolume.value = it },
                selectedUnit = targetVUnit.label,
                units = listOf(VolUnit.Milliliters.label, VolUnit.Liters.label),
                onUnitSelected = { label ->
                    viewModel.stockTargetVolUnit.value = if (label == VolUnit.Liters.label) VolUnit.Liters else VolUnit.Milliliters
                },
                modifier = Modifier.weight(1.3f)
            )
        }
    }
}

@Composable
private fun ResultDisplayCard(
    result: NormalityCalculationResult,
    onCopyResult: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = NavyPrimary,
            contentColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(20.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (result.isValid) result.resultLabel else "Calculated Result",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.8f),
                    fontWeight = FontWeight.SemiBold
                )
                if (result.isValid) {
                    IconButton(
                        onClick = onCopyResult,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            Icons.Default.ContentCopy,
                            contentDescription = "Copy result",
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (result.isValid) {
                Text(
                    text = "${result.resultLabel}: ${result.primaryValue} ${result.primaryUnit}",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                if (result.secondaryValue.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = result.secondaryValue,
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.85f),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Text(
                    text = result.warning ?: "Leave empty to calculate",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun CalculationBreakdownAccordion(
    isExpanded: Boolean,
    onToggle: () -> Unit,
    breakdown: String
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggle() }
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Calculate,
                        contentDescription = null,
                        tint = NavyPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Calculation Breakdown & Formula",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = breakdown,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReagentSelectionModal(
    onDismiss: () -> Unit,
    onSelect: (ReagentPreset) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ReagentCategory?>(null) }

    val filteredList = remember(searchQuery, selectedCategory) {
        ChemicalEquivalentDB.COMMON_REAGENTS.filter { reagent ->
            val matchesCategory = selectedCategory == null || reagent.category == selectedCategory
            val matchesSearch = searchQuery.isBlank() ||
                    reagent.name.contains(searchQuery, ignoreCase = true) ||
                    reagent.formula.contains(searchQuery, ignoreCase = true) ||
                    (reagent.reactionContext?.contains(searchQuery, ignoreCase = true) == true)
            matchesCategory && matchesSearch
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Standard Reagents & Equivalent Weights",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }

            Spacer(Modifier.height(8.dp))

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search reagent by name or formula...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))

            // Category Tabs
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All (${ChemicalEquivalentDB.COMMON_REAGENTS.size})") }
                    )
                }
                items(ReagentCategory.values()) { category ->
                    val count = ChemicalEquivalentDB.COMMON_REAGENTS.count { it.category == category }
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = category },
                        label = { Text("${category.label} ($count)") }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Reagent List
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (filteredList.isEmpty()) {
                    item {
                        Text(
                            "No reagents matching \"$searchQuery\"",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(filteredList, key = { it.id }) { reagent ->
                        ReagentListItem(
                            reagent = reagent,
                            onClick = { onSelect(reagent) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReagentListItem(
    reagent: ReagentPreset,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = reagent.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = BlueAccent.copy(alpha = 0.12f),
                    contentColor = BlueAccent
                ) {
                    Text(
                        text = reagent.formula,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "EqW = ${reagent.equivalentWeight} g/eq",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = NavyPrimary
                )
                Text(
                    text = "•",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.outline
                )
                Text(
                    text = "n = ${reagent.nFactor} eq/mol",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "•",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.outline
                )
                Text(
                    text = "Mw = ${reagent.molarMass}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            reagent.reactionContext?.let {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = it,
                    fontSize = 11.sp,
                    color = EmeraldAccent,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UnitInputRow(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    selectedUnit: String,
    units: List<String>,
    onUnitSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    testTag: String? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            placeholder = placeholder?.let { { Text(it) } },
            trailingIcon = if (placeholder != null && value.isNotEmpty()) {
                {
                    IconButton(onClick = { onValueChange("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear $label")
                    }
                }
            } else null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .weight(1f)
                .let { if (testTag != null) it.testTag(testTag) else it }
        )

        var expanded by remember { mutableStateOf(false) }

        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it },
            modifier = Modifier.width(96.dp)
        ) {
            OutlinedTextField(
                value = selectedUnit,
                onValueChange = {},
                readOnly = true,
                shape = RoundedCornerShape(12.dp),
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                modifier = Modifier.menuAnchor()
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
                        }
                    )
                }
            }
        }
    }
}
