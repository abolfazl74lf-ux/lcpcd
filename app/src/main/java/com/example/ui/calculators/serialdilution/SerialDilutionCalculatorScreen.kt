package com.example.ui.calculators.serialdilution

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SerialDilutionCalculatorScreen(
    viewModel: SerialDilutionViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val result by viewModel.result.collectAsStateWithLifecycle()

    
    val dashboardViewModel = LocalDashboardViewModel.current
    val favorites by dashboardViewModel.favorites.collectAsStateWithLifecycle()
    val isFavorite = favorites.contains("serial_dilution")
    
        var showTheorySheet by remember { mutableStateOf(false) }

    if (showTheorySheet) {
        @OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
        androidx.compose.material3.ModalBottomSheet(onDismissRequest = { showTheorySheet = false }) {
            SerialDilutionTheoryContent()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Advanced Serial Dilution") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    val shareText = result?.let { res -> "Serial Dilution Result\n\nDilution Factor: ${res.df}\nTransfer Volume: ${res.transferVol}\nDiluent Volume: ${res.diluentVol}\nTotal Volume: ${res.totalVol}\n\nSteps:\n" + res.steps.joinToString("\n") { step -> "Step ${step.stepNumber}: ${step.concentration}" } } ?: "No calculation result"
                    ShareAction(text = shareText)
                    IconButton(onClick = { showTheorySheet = true }) {
                        Icon(androidx.compose.material.icons.Icons.Outlined.Info, contentDescription = "Theory")
                    }

                    IconButton(onClick = { dashboardViewModel.toggleFavorite("serial_dilution") }) {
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
                        onUnitSelected = { u -> viewModel.updateState { it.copy(startConcUnit = u) } },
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
                            if (result != null) {
                                Text(
                                    "Protocol Parameters",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text("Calculated DF: ${result!!.df}x", color = Color.White)
                                Text("Transfer Volume: ${result!!.transferVol}", color = Color.White)
                                Text("Diluent Volume: ${result!!.diluentVol}", color = Color.White)
                                Text("Total Vol per Tube: ${result!!.totalVol}", color = Color.White)
                                
                                Spacer(modifier = Modifier.height(16.dp))
                                HorizontalDivider(color = Color.White.copy(alpha = 0.3f))
                                Spacer(modifier = Modifier.height(16.dp))
                                
                                Text(
                                    "Step-by-Step Concentrations",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                
                                result!!.steps.forEachIndexed { index, step ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Tube ${step.stepNumber}", fontWeight = FontWeight.Bold, color = Color.White)
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(step.concentration, color = Color.White)
                                            Text(
                                                step.errorBound,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.White.copy(alpha = 0.7f)
                                            )
                                        }
                                    }
                                    if (index < result!!.steps.size - 1) {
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
                        text = { Text(unitLabel(unit)) },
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
