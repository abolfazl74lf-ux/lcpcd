package com.example.ui.calculators.serialdilution

import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Info
import com.example.ui.components.*
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.graphics.Color

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import com.example.ui.components.ShareAction

import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SerialDilutionCalculatorScreen(
    viewModel: SerialDilutionViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val result by viewModel.result.collectAsStateWithLifecycle()

    var showTheorySheet by remember { mutableStateOf(false) }
    val startingConcentrationUnits = remember {
        listOf("M", "mM", "µM", "nM", "% (w/v)", "% (w/w)", "% (v/v)", "ppm", "ppb", "ppt")
    }
    var outputConcentrationUnit by remember { mutableStateOf("M") }
    val outputConcentrationUnits = remember { listOf("M", "mM", "µM", "nM") }

    if (showTheorySheet) {
        @OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
        androidx.compose.material3.ModalBottomSheet(onDismissRequest = { showTheorySheet = false }) {
            SerialDilutionTheoryContent()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Serial Dilution Calculator",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            viewModel.resetFields()
                            outputConcentrationUnit = "M"
                        },
                        modifier = Modifier.testTag("action_clear")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reset Fields")
                    }
                    val shareText = result?.let { res ->
                        val numberOfDilutions = res.steps.size
                        val formattedDiluentVolume = res.diluentVol
                        val formattedTransferVolume = res.transferVol
                        val displayUnit = if (res.isMolarUnit) outputConcentrationUnit else res.startUnitLabel
                        "Serial Dilution Result\n\n" +
                            "Dilution Factor: ${res.df}x\n" +
                            "Transfer Volume: $formattedTransferVolume\n" +
                            "Diluent Volume: $formattedDiluentVolume\n" +
                            "Total Volume: ${res.totalVol}\n\n" +
                            "Laboratory Protocol:\n" +
                            "1. Label $numberOfDilutions tubes (Tube 1 to Tube $numberOfDilutions).\n" +
                            "2. Pipette exactly $formattedDiluentVolume of diluent (solvent) into all tubes.\n" +
                            "3. Transfer $formattedTransferVolume of the ${state.startConc} ${res.startUnitLabel} starting stock solution into Tube 1 and mix thoroughly.\n" +
                            "4. Transfer $formattedTransferVolume from Tube 1 into Tube 2 and mix thoroughly.\n" +
                            "5. Repeat this transfer step serially for each subsequent tube up to Tube $numberOfDilutions.\n" +
                            "6. Discard $formattedTransferVolume from the final tube to ensure all tubes have an equal final volume of $formattedDiluentVolume.\n\n" +
                            "Step-by-Step Concentrations ($displayUnit):\n" +
                            res.steps.joinToString("\n") { step ->
                                val scaledConc = if (res.isMolarUnit) {
                                    convertFromMolar(step.concentrationMolar, outputConcentrationUnit)
                                } else {
                                    step.rawConcentration
                                }
                                val scaledErr = if (res.isMolarUnit) {
                                    convertFromMolar(step.errorBoundMolar, outputConcentrationUnit)
                                } else {
                                    step.rawErrorBound
                                }
                                "Tube ${step.stepNumber}: ${formatReadableConcentration(scaledConc)} $displayUnit (± ${formatReadableConcentration(scaledErr)} $displayUnit)"
                            }
                    } ?: "No calculation result"
                    ShareAction(text = shareText)
                    IconButton(onClick = { showTheorySheet = true }) {
                        Icon(Icons.Outlined.Info, contentDescription = "Theory")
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
            TabRow(selectedTabIndex = state.method) {
                Tab(
                    selected = state.method == 0,
                    onClick = { viewModel.updateState { it.copy(method = 0) } },
                    text = { Text("Dilution Factor") }
                )
                Tab(
                    selected = state.method == 1,
                    onClick = { viewModel.updateState { it.copy(method = 1) } },
                    text = { Text("Concentration Range") }
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = state.numDilutions,
                        onValueChange = { v -> viewModel.updateState { it.copy(numDilutions = v) } },
                        label = { Text("Number of Dilutions") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (state.method == 0) {
                    item {
                        OutlinedTextField(
                            value = state.df,
                            onValueChange = { v -> viewModel.updateState { it.copy(df = v) } },
                            label = { Text("Dilution Factor (e.g., 10 for 1:10)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                item {
                    SerialInputRow(
                        label = "Starting Concentration",
                        value = state.startConc,
                        onValueChange = { v -> viewModel.updateState { it.copy(startConc = v) } },
                        selectedUnit = state.startConcUnit,
                        units = ConcUnitAdvanced.values(),
                        onUnitSelected = { u ->
                            viewModel.updateState { it.copy(startConcUnit = u) }
                            if (u.isMolar && u.label in outputConcentrationUnits) {
                                outputConcentrationUnit = u.label
                            }
                        },
                        unitLabel = { it.label }
                    )
                }

                if (state.method == 1) {
                    item {
                        SerialInputRow(
                            label = "Target/End Concentration",
                            value = state.endConc,
                            onValueChange = { v -> viewModel.updateState { it.copy(endConc = v) } },
                            selectedUnit = state.endConcUnit,
                            units = ConcUnitAdvanced.values(),
                            onUnitSelected = { u -> viewModel.updateState { it.copy(endConcUnit = u) } },
                            unitLabel = { it.label }
                        )
                    }
                }

                item {
                    SerialInputRow(
                        label = "Aliquot Vol (per use)",
                        value = state.volPerUse,
                        onValueChange = { v -> viewModel.updateState { it.copy(volPerUse = v) } },
                        selectedUnit = state.volPerUseUnit,
                        units = VolUnitAdvanced.values(),
                        onUnitSelected = { u -> viewModel.updateState { it.copy(volPerUseUnit = u) } },
                        unitLabel = { it.label }
                    )
                }

                item {
                    OutlinedTextField(
                        value = state.replicates,
                        onValueChange = { v -> viewModel.updateState { it.copy(replicates = v) } },
                        label = { Text("Replicates/Uses per tube") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    SerialInputRow(
                        label = "Pipette Error Margin",
                        value = state.error,
                        onValueChange = { v -> viewModel.updateState { it.copy(error = v) } },
                        selectedUnit = state.errorUnit,
                        units = ErrorUnit.values(),
                        onUnitSelected = { u -> viewModel.updateState { it.copy(errorUnit = u) } },
                        unitLabel = { it.label }
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(24.dp)
                                .fillMaxWidth()
                        ) {
                            val currentResult = result
                            if (currentResult != null) {
                                val numberOfDilutions = currentResult.steps.size
                                val formattedDiluentVolume = currentResult.diluentVol
                                val formattedTransferVolume = currentResult.transferVol
                                val isMolarInput = currentResult.isMolarUnit
                                val activeDisplayUnit = if (isMolarInput) {
                                    outputConcentrationUnit
                                } else {
                                    currentResult.startUnitLabel
                                }

                                Text(
                                    text = "Protocol Parameters",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Calculated DF: ${currentResult.df}x", color = Color.White)
                                Text("Transfer Volume: $formattedTransferVolume", color = Color.White)
                                Text("Diluent Volume: $formattedDiluentVolume", color = Color.White)
                                Text("Total Vol per Tube: ${currentResult.totalVol}", color = Color.White)

                                Spacer(modifier = Modifier.height(16.dp))

                                // Highlighted Step-by-Step Laboratory Protocol Block
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.Black.copy(alpha = 0.20f),
                                    contentColor = Color.White
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "Laboratory Protocol",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )

                                        val protocolSteps = listOf(
                                            "Label ${numberOfDilutions} tubes (Tube 1 to Tube ${numberOfDilutions}).",
                                            "Pipette exactly ${formattedDiluentVolume} of diluent (solvent) into all tubes.",
                                            "Transfer ${formattedTransferVolume} of the ${state.startConc} ${currentResult.startUnitLabel} starting stock solution into Tube 1 and mix thoroughly.",
                                            "Transfer ${formattedTransferVolume} from Tube 1 into Tube 2 and mix thoroughly.",
                                            "Repeat this transfer step serially for each subsequent tube up to Tube ${numberOfDilutions}.",
                                            "Discard ${formattedTransferVolume} from the final tube to ensure all tubes have an equal final volume of ${formattedDiluentVolume}."
                                        )

                                        protocolSteps.forEachIndexed { index, stepText ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Text(
                                                    text = "${index + 1}. ",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White
                                                )
                                                Text(
                                                    text = stepText,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = Color.White.copy(alpha = 0.95f),
                                                    lineHeight = 20.sp
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))
                                HorizontalDivider(color = Color.White.copy(alpha = 0.25f))
                                Spacer(modifier = Modifier.height(16.dp))

                                Text(
                                    text = "Step-by-Step Concentrations",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                // Smart Output Concentration Unit Selector:
                                // Active only when a Molar base unit ("M", "mM", "µM", "nM") is selected.
                                if (isMolarInput) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        outputConcentrationUnits.forEach { unit ->
                                            val isSelected = outputConcentrationUnit == unit
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = { outputConcentrationUnit = unit },
                                                label = {
                                                    Text(
                                                        text = unit,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    containerColor = Color.Black.copy(alpha = 0.15f),
                                                    labelColor = Color.White.copy(alpha = 0.85f),
                                                    selectedContainerColor = Color.White,
                                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                                ),
                                                border = FilterChipDefaults.filterChipBorder(
                                                    enabled = true,
                                                    selected = isSelected,
                                                    borderColor = Color.White.copy(alpha = 0.3f),
                                                    selectedBorderColor = Color.White
                                                ),
                                                modifier = Modifier.testTag("output_unit_chip_$unit")
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                }

                                currentResult.steps.forEachIndexed { index, step ->
                                    val displayConcentration = if (isMolarInput) {
                                        convertFromMolar(step.concentrationMolar, activeDisplayUnit)
                                    } else {
                                        step.rawConcentration
                                    }
                                    val displayErrorBound = if (isMolarInput) {
                                        convertFromMolar(step.errorBoundMolar, activeDisplayUnit)
                                    } else {
                                        step.rawErrorBound
                                    }
                                    val formattedConcentration = "${formatReadableConcentration(displayConcentration)} $activeDisplayUnit"
                                    val formattedErrorBound = "± ${formatReadableConcentration(displayErrorBound)} $activeDisplayUnit"

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Tube ${step.stepNumber}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White.copy(alpha = 0.9f)
                                        )
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = formattedConcentration,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = Color.White.copy(alpha = 0.95f)
                                            )
                                            Text(
                                                text = formattedErrorBound,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.White.copy(alpha = 0.65f)
                                            )
                                        }
                                    }
                                    if (index < currentResult.steps.size - 1) {
                                        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                                    }
                                }
                            } else {
                                Text(
                                    "Enter valid inputs to calculate protocol...",
                                    color = Color.White
                                )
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
private fun <T : Enum<T>> SerialInputRow(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    selectedUnit: T,
    units: Array<T>,
    onUnitSelected: (T) -> Unit,
    unitLabel: (T) -> String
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
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f)
        )

        var expanded by remember { mutableStateOf(false) }

        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it },
            modifier = Modifier.weight(0.5f)
        ) {
            OutlinedTextField(
                value = unitLabel(selectedUnit),
                onValueChange = {},
                readOnly = true,
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                units.forEach { unit ->
                    DropdownMenuItem(
                        text = { Text(unitLabel(unit)) },
                        onClick = {
                            onUnitSelected(unit)
                            expanded = false
                        },
                        contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                    )
                }
            }
        }
    }

}
