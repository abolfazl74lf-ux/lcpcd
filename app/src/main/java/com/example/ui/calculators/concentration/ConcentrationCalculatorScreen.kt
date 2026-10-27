package com.example.ui.calculators.concentration

import androidx.compose.material.icons.outlined.Info
import com.example.ui.components.*
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember

import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.dashboard.LocalDashboardViewModel
import com.example.ui.theme.OutlineColor
import androidx.compose.ui.graphics.Color

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import com.example.ui.components.ShareAction

import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConcentrationCalculatorScreen(
    viewModel: ConcentrationViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val result by viewModel.result.collectAsStateWithLifecycle()

    var showTheorySheet by remember { mutableStateOf(false) }

    if (showTheorySheet) {
        @OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
        androidx.compose.material3.ModalBottomSheet(onDismissRequest = { showTheorySheet = false }) {
            ConcentrationTheoryContent()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Concentration Calculator",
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
                    val shareText = "Concentration Calculator\n\n" + result.calculatedFields.joinToString("\n") { "${it.first}: ${it.second}" }
                    if (result.calculatedFields.isNotEmpty()) { ShareAction(text = shareText) }
                    IconButton(onClick = { showTheorySheet = true }) {
                        Icon(androidx.compose.material.icons.Icons.Outlined.Info, contentDescription = "Theory")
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
            // Method Selector
            Box(modifier = Modifier.padding(16.dp)) {
                var expanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = it }
                ) {
                    OutlinedTextField(
                        value = state.method.title,
                        onValueChange = {},
                        readOnly = true,
                        singleLine = true,
                        label = { Text("Calculation Method") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        AdvCalcMethod.entries.forEach { method ->
                            DropdownMenuItem(
                                text = { Text(method.title) },
                                onClick = {
                                    viewModel.updateState { it.copy(method = method) }
                                    expanded = false
                                },
                                contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                            )
                        }
                    }
                }
            }

            HorizontalDivider()

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Inputs based on method
                when (state.method) {
                    AdvCalcMethod.MassVolPercent -> {
                        item {
                            AdvInputRow(
                                label = "Mass of Solute", value = state.massSolute,
                                onValueChange = { v -> viewModel.updateState { it.copy(massSolute = v) } },
                                selectedUnit = state.massSoluteUnit, units = AdvMassUnit.values(),
                                onUnitSelected = { u -> viewModel.updateState { it.copy(massSoluteUnit = u) } },
                                unitLabel = { it.label }
                            )
                        }
                        item {
                            AdvInputRow(
                                label = "Volume of Solution", value = state.volSolution,
                                onValueChange = { v -> viewModel.updateState { it.copy(volSolution = v) } },
                                selectedUnit = state.volSolutionUnit, units = AdvVolUnit.values(),
                                onUnitSelected = { u -> viewModel.updateState { it.copy(volSolutionUnit = u) } },
                                unitLabel = { it.label }
                            )
                        }
                        item {
                            OutlinedTextField(
                                value = state.concPercentWv,
                                onValueChange = { v -> viewModel.updateState { it.copy(concPercentWv = v) } },
                                label = { Text("Concentration (m/v %)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    AdvCalcMethod.MassPercent -> {
                        item {
                            AdvInputRow(
                                label = "Mass of Solute", value = state.massSolute,
                                onValueChange = { v -> viewModel.updateState { it.copy(massSolute = v) } },
                                selectedUnit = state.massSoluteUnit, units = AdvMassUnit.values(),
                                onUnitSelected = { u -> viewModel.updateState { it.copy(massSoluteUnit = u) } },
                                unitLabel = { it.label }
                            )
                        }
                        item {
                            AdvInputRow(
                                label = "Mass of Solution", value = state.massSolution,
                                onValueChange = { v -> viewModel.updateState { it.copy(massSolution = v) } },
                                selectedUnit = state.massSolutionUnit, units = AdvMassUnit.values(),
                                onUnitSelected = { u -> viewModel.updateState { it.copy(massSolutionUnit = u) } },
                                unitLabel = { it.label }
                            )
                        }
                        item {
                            OutlinedTextField(
                                value = state.concPercentWw,
                                onValueChange = { v -> viewModel.updateState { it.copy(concPercentWw = v) } },
                                label = { Text("Concentration (w/w %)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    AdvCalcMethod.Molarity -> {
                        item {
                            AdvInputRow(
                                label = "Mass of Solute", value = state.massSolute,
                                onValueChange = { v -> viewModel.updateState { it.copy(massSolute = v) } },
                                selectedUnit = state.massSoluteUnit, units = AdvMassUnit.values(),
                                onUnitSelected = { u -> viewModel.updateState { it.copy(massSoluteUnit = u) } },
                                unitLabel = { it.label }
                            )
                        }
                        item {
                            OutlinedTextField(
                                value = state.molarMass,
                                onValueChange = { v -> viewModel.updateState { it.copy(molarMass = v) } },
                                label = { Text("Molar Mass of Solute (g/mol)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        item {
                            AdvInputRow(
                                label = "Volume of Solution", value = state.volSolution,
                                onValueChange = { v -> viewModel.updateState { it.copy(volSolution = v) } },
                                selectedUnit = state.volSolutionUnit, units = AdvVolUnit.values(),
                                onUnitSelected = { u -> viewModel.updateState { it.copy(volSolutionUnit = u) } },
                                unitLabel = { it.label }
                            )
                        }
                        item {
                            AdvInputRow(
                                label = "Molarity", value = state.molarity,
                                onValueChange = { v -> viewModel.updateState { it.copy(molarity = v) } },
                                selectedUnit = state.molarityUnit, units = AdvMolUnit.values(),
                                onUnitSelected = { u -> viewModel.updateState { it.copy(molarityUnit = u) } },
                                unitLabel = { it.label }
                            )
                        }
                    }

                    AdvCalcMethod.Dilution -> {
                        item {
                            AdvInputRow(
                                label = "Initial Concentration (C1)", value = state.c1,
                                onValueChange = { v -> viewModel.updateState { it.copy(c1 = v) } },
                                selectedUnit = state.c1Unit, units = AdvMolUnit.values(),
                                onUnitSelected = { u -> viewModel.updateState { it.copy(c1Unit = u) } },
                                unitLabel = { it.label }
                            )
                        }
                        item {
                            AdvInputRow(
                                label = "Initial Volume (V1)", value = state.v1,
                                onValueChange = { v -> viewModel.updateState { it.copy(v1 = v) } },
                                selectedUnit = state.v1Unit, units = AdvVolUnit.values(),
                                onUnitSelected = { u -> viewModel.updateState { it.copy(v1Unit = u) } },
                                unitLabel = { it.label }
                            )
                        }
                        item {
                            AdvInputRow(
                                label = "Desired Concentration (C2)", value = state.c2,
                                onValueChange = { v -> viewModel.updateState { it.copy(c2 = v) } },
                                selectedUnit = state.c2Unit, units = AdvMolUnit.values(),
                                onUnitSelected = { u -> viewModel.updateState { it.copy(c2Unit = u) } },
                                unitLabel = { it.label }
                            )
                        }
                        item {
                            AdvInputRow(
                                label = "Required Volume (V2)", value = state.v2,
                                onValueChange = { v -> viewModel.updateState { it.copy(v2 = v) } },
                                selectedUnit = state.v2Unit, units = AdvVolUnit.values(),
                                onUnitSelected = { u -> viewModel.updateState { it.copy(v2Unit = u) } },
                                unitLabel = { it.label }
                            )
                        }
                    }

                    AdvCalcMethod.Density -> {
                        item {
                            AdvInputRow(
                                label = "Density", value = state.density,
                                onValueChange = { v -> viewModel.updateState { it.copy(density = v) } },
                                selectedUnit = state.densityUnit, units = AdvDensityUnit.values(),
                                onUnitSelected = { u -> viewModel.updateState { it.copy(densityUnit = u) } },
                                unitLabel = { it.label }
                            )
                        }
                        item {
                            OutlinedTextField(
                                value = state.molarMass,
                                onValueChange = { v -> viewModel.updateState { it.copy(molarMass = v) } },
                                label = { Text("Molar Mass (g/mol)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        item {
                            AdvInputRow(
                                label = "Molarity", value = state.molarity,
                                onValueChange = { v -> viewModel.updateState { it.copy(molarity = v) } },
                                selectedUnit = state.molarityUnit, units = AdvMolUnit.values(),
                                onUnitSelected = { u -> viewModel.updateState { it.copy(molarityUnit = u) } },
                                unitLabel = { it.label }
                            )
                        }
                        item {
                            OutlinedTextField(
                                value = state.concPercentWw,
                                onValueChange = { v -> viewModel.updateState { it.copy(concPercentWw = v) } },
                                label = { Text("Percentage by Mass (w/w %)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        item {
                            OutlinedTextField(
                                value = state.massPer100g,
                                onValueChange = { v -> viewModel.updateState { it.copy(massPer100g = v) } },
                                label = { Text("Mass per 100g H₂O (g)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Results Info Card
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
                            modifier = Modifier.padding(24.dp).fillMaxWidth()
                        ) {
                            Text(
                                "Auto-Calculated Results",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            if (result.calculatedFields.isNotEmpty()) {
                                result.calculatedFields.forEachIndexed { index, pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(pair.first, color = Color.White.copy(alpha = 0.8f))
                                        Text(pair.second, fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                    if (index < result.calculatedFields.size - 1) {
                                        HorizontalDivider(color = Color.White.copy(alpha = 0.2f))
                                    }
                                }
                            } else {
                                Text(
                                    "Leave a field blank to auto-calculate it.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.8f)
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
private fun <T : Enum<T>> AdvInputRow(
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
