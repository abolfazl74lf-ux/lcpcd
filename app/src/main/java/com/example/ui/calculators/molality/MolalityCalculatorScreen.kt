package com.example.ui.calculators.molality

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.calculators.normality.calculateMolarMass
import com.example.ui.components.MolalityTheoryContent
import com.example.ui.components.ShareAction
import java.util.Locale

private val PrimaryTeal = Color(0xFF0D9488)
private val DarkTeal = Color(0xFF115E59)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MolalityCalculatorScreen(
    viewModel: MolalityViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    val chemicalFormulaInput by viewModel.chemicalFormulaInput.collectAsStateWithLifecycle()
    val soluteMassInput by viewModel.soluteMassInput.collectAsStateWithLifecycle()
    val soluteMassUnit by viewModel.soluteMassUnit.collectAsStateWithLifecycle()
    val molarMassInput by viewModel.molarMassInput.collectAsStateWithLifecycle()
    val recentSolutes by viewModel.recentSolutes.collectAsStateWithLifecycle()

    val solventMode by viewModel.solventMode.collectAsStateWithLifecycle()
    val solventMassInput by viewModel.solventMassInput.collectAsStateWithLifecycle()
    val solventMassUnit by viewModel.solventMassUnit.collectAsStateWithLifecycle()

    val solventVolumeInput by viewModel.solventVolumeInput.collectAsStateWithLifecycle()
    val solventVolumeUnit by viewModel.solventVolumeUnit.collectAsStateWithLifecycle()
    val solventDensityInput by viewModel.solventDensityInput.collectAsStateWithLifecycle()

    val details by viewModel.calculationDetails.collectAsStateWithLifecycle()
    val result by viewModel.result.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.loadRecentSolutes(context)
    }

    LaunchedEffect(recentSolutes) {
        viewModel.saveRecentSolutes(context, recentSolutes)
    }

    val parsedFormulaMw = remember(chemicalFormulaInput) {
        if (chemicalFormulaInput.isNotBlank()) calculateMolarMass(chemicalFormulaInput) else null
    }

    var showTheorySheet by remember { mutableStateOf(false) }

    if (showTheorySheet) {
        ModalBottomSheet(onDismissRequest = { showTheorySheet = false }) {
            MolalityTheoryContent()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Molality Calculator",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        maxLines = 1
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("molality_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    val compoundLine = if (chemicalFormulaInput.isNotBlank()) {
                        if (molarMassInput.isNotBlank()) {
                            "Compound: ${chemicalFormulaInput.trim()} (Mw: $molarMassInput g/mol)"
                        } else {
                            "Compound: ${chemicalFormulaInput.trim()}"
                        }
                    } else {
                        "Compound: Unspecified" + (if (molarMassInput.isNotBlank()) " (Mw: $molarMassInput g/mol)" else "")
                    }

                    val shareText = if (solventMode == SolventInputMode.Mass) {
                        "Molality Calculator (m)\n" +
                                "$compoundLine\n\n" +
                                "Solute Mass: $soluteMassInput ${soluteMassUnit.label}\n" +
                                "Molar Mass: $molarMassInput g/mol\n" +
                                "Solvent Mass: $solventMassInput ${solventMassUnit.label}\n\n" +
                                "Molality: $result"
                    } else {
                        val solventMassStr = details.solventMassKg?.let { String.format(Locale.US, "%.4f kg", it) } ?: ""
                        "Molality Calculator (m)\n" +
                                "$compoundLine\n\n" +
                                "Solute Mass: $soluteMassInput ${soluteMassUnit.label}\n" +
                                "Molar Mass: $molarMassInput g/mol\n" +
                                "Solvent Volume: $solventVolumeInput ${solventVolumeUnit.label} (Density: $solventDensityInput g/mL)\n" +
                                "Equivalent Solvent Mass: $solventMassStr\n\n" +
                                "Molality: $result"
                    }
                    ShareAction(text = shareText)

                    IconButton(
                        onClick = { showTheorySheet = true },
                        modifier = Modifier.testTag("molality_theory_button")
                    ) {
                        Icon(Icons.Outlined.Info, contentDescription = "Theory")
                    }

                    IconButton(
                        onClick = { viewModel.resetAll() },
                        modifier = Modifier.testTag("molality_reset_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reset")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp)
        ) {
            // Section 1: Solute Inputs Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("section_solute_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "1",
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Solute Properties",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Chemical Formula Input at the top of Solute Properties
                        OutlinedTextField(
                            value = chemicalFormulaInput,
                            onValueChange = { viewModel.onChemicalFormulaChanged(it) },
                            label = { Text("Chemical Formula (e.g., NaCl, C6H12O6)") },
                            placeholder = { Text("Type formula to auto-calculate Molar Mass") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Science,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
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
                                        Text("Auto-calculates Molar Mass of Solute in real-time")
                                    }
                                    parsedFormulaMw != null -> {
                                        Text(
                                            text = "Auto-calculated Mw = ${String.format(Locale.US, "%.3f", parsedFormulaMw).trimEnd('0').trimEnd('.')} g/mol",
                                            color = PrimaryTeal,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    else -> {
                                        Text("Custom solute name (enter Molar Mass manually below)")
                                    }
                                }
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Text,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = KeyboardActions(
                                onNext = {
                                    viewModel.commitCurrentFormulaToRecent()
                                    focusManager.moveFocus(FocusDirection.Down)
                                },
                                onDone = {
                                    viewModel.commitCurrentFormulaToRecent()
                                    focusManager.clearFocus()
                                }
                            ),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("solute_formula_input")
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Solute Mass Input Row with expanded units
                        MassInputRow(
                            label = "Mass of Solute",
                            value = soluteMassInput,
                            onValueChange = { viewModel.soluteMassInput.value = it },
                            selectedUnit = soluteMassUnit,
                            onUnitSelected = { viewModel.soluteMassUnit.value = it },
                            testTagPrefix = "solute_mass"
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Molar Mass of Solute
                        OutlinedTextField(
                            value = molarMassInput,
                            onValueChange = { viewModel.molarMassInput.value = it },
                            label = { Text("Molar Mass of Solute (g/mol)") },
                            placeholder = { Text("58.44 (NaCl)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("solute_molar_mass_input")
                        )

                        // Dynamic Recent Solutes / History Bar
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Recent Solutes:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("recent_solutes_lazy_row"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(
                                items = recentSolutes,
                                key = { it.formula }
                            ) { solute ->
                                AssistChip(
                                    onClick = {
                                        viewModel.onSelectRecentSolute(solute)
                                    },
                                    label = { Text(solute.displayLabel) },
                                    modifier = Modifier.testTag("recent_solute_${solute.formula}")
                                )
                            }
                        }
                    }
                }
            }

            // Section 2: Solvent Inputs Card with Mode Toggle
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("section_solvent_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = PrimaryTeal.copy(alpha = 0.15f),
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "2",
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryTeal,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Solvent Measurement",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Solvent Input Mode Toggle (Mass vs Volume)
                        SingleChoiceSegmentedButtonRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("solvent_input_mode_segmented_button")
                        ) {
                            SegmentedButton(
                                selected = solventMode == SolventInputMode.Mass,
                                onClick = { viewModel.setSolventMode(SolventInputMode.Mass) },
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
                                    text = "Input by Mass",
                                    fontWeight = if (solventMode == SolventInputMode.Mass) FontWeight.Bold else FontWeight.Normal
                                )
                            }

                            SegmentedButton(
                                selected = solventMode == SolventInputMode.Volume,
                                onClick = { viewModel.setSolventMode(SolventInputMode.Volume) },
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
                                    text = "Input by Volume",
                                    fontWeight = if (solventMode == SolventInputMode.Volume) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (solventMode == SolventInputMode.Mass) {
                            // Mass Mode: Standard Mass of Solvent input with expanded units
                            MassInputRow(
                                label = "Mass of Solvent",
                                value = solventMassInput,
                                onValueChange = { viewModel.solventMassInput.value = it },
                                selectedUnit = solventMassUnit,
                                onUnitSelected = { viewModel.solventMassUnit.value = it },
                                testTagPrefix = "solvent_mass"
                            )
                        } else {
                            // Volume Mode: Volume of Solvent & Density
                            VolumeInputRow(
                                label = "Volume of Solvent",
                                value = solventVolumeInput,
                                onValueChange = { viewModel.solventVolumeInput.value = it },
                                selectedUnit = solventVolumeUnit,
                                onUnitSelected = { viewModel.solventVolumeUnit.value = it },
                                testTagPrefix = "solvent_volume"
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            OutlinedTextField(
                                value = solventDensityInput,
                                onValueChange = { viewModel.solventDensityInput.value = it },
                                label = { Text("Solvent Density (g/mL)") },
                                placeholder = { Text("1.000 (Pure Water)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(12.dp),
                                singleLine = true,
                                supportingText = { Text("Used to convert volume to mass: m = V × ρ") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("solvent_density_input")
                            )

                            // Quick Solvent Density Presets
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Common Solvent Densities (g/mL at 20°C):",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val solvents = listOf(
                                    "Water" to "1.000",
                                    "Ethanol" to "0.789",
                                    "Methanol" to "0.792",
                                    "Acetone" to "0.784",
                                    "DMSO" to "1.100",
                                    "Isopropanol" to "0.786",
                                    "Chloroform" to "1.489"
                                )
                                solvents.forEach { (name, density) ->
                                    AssistChip(
                                        onClick = { viewModel.solventDensityInput.value = density },
                                        label = { Text("$name ($density)") }
                                    )
                                }
                            }

                            // Dynamic Calculated Solvent Mass Callout
                            details.solventMassKg?.let { kg ->
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    color = PrimaryTeal.copy(alpha = 0.1f),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, PrimaryTeal.copy(alpha = 0.3f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Calculated Solvent Mass:",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            color = DarkTeal
                                        )
                                        Text(
                                            text = String.format(Locale.US, "%.4f kg (%.2f g)", kg, kg * 1000.0),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace,
                                            color = DarkTeal
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Section 3: Result Card
            item {
                AnimatedVisibility(
                    visible = details.isValid || result.isNotEmpty(),
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("molality_result_card"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "CALCULATED MOLALITY",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = result.ifEmpty { "Enter values" },
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )

                            if (details.isValid) {
                                Spacer(modifier = Modifier.height(12.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                Spacer(modifier = Modifier.height(10.dp))

                                // Stoichiometric Breakdown Details
                                Text(
                                    text = "Calculation Breakdown:",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Solute Compound / Molar Mass:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (chemicalFormulaInput.isNotBlank()) {
                                            "${chemicalFormulaInput.trim()} ($molarMassInput g/mol)"
                                        } else {
                                            "$molarMassInput g/mol"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Moles of Solute (n):",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.5e mol (%.4f mol)", details.soluteMoles ?: 0.0, details.soluteMoles ?: 0.0),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Normalized Solute Mass:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.4f g", details.soluteMassGrams ?: 0.0),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Solvent Mass in Kilograms:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.5f kg (%.2f g)", details.solventMassKg ?: 0.0, details.solventMassGrams ?: 0.0),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFamily = FontFamily.Monospace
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MassInputRow(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    selectedUnit: MassUnit,
    onUnitSelected: (MassUnit) -> Unit,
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
            singleLine = true,
            modifier = Modifier
                .weight(1.4f)
                .testTag("${testTagPrefix}_input")
        )

        var expanded by remember { mutableStateOf(false) }

        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it },
            modifier = Modifier.weight(0.9f)
        ) {
            OutlinedTextField(
                value = selectedUnit.label,
                onValueChange = {},
                readOnly = true,
                label = { Text("Unit") },
                shape = RoundedCornerShape(12.dp),
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier
                    .menuAnchor()
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_unit_selector")
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                MassUnit.values().forEach { unit ->
                    DropdownMenuItem(
                        text = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(unit.label, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = unit.name,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VolumeInputRow(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    selectedUnit: VolumeUnit,
    onUnitSelected: (VolumeUnit) -> Unit,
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
            singleLine = true,
            modifier = Modifier
                .weight(1.4f)
                .testTag("${testTagPrefix}_input")
        )

        var expanded by remember { mutableStateOf(false) }

        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it },
            modifier = Modifier.weight(0.9f)
        ) {
            OutlinedTextField(
                value = selectedUnit.label,
                onValueChange = {},
                readOnly = true,
                label = { Text("Unit") },
                shape = RoundedCornerShape(12.dp),
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier
                    .menuAnchor()
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_unit_selector")
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                VolumeUnit.values().forEach { unit ->
                    DropdownMenuItem(
                        text = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(unit.label, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = unit.name,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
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
