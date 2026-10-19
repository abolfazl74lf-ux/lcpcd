package com.example.ui.calculators.ppmtomolarity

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
import androidx.compose.material.icons.filled.Refresh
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
fun PpmToMolarityCalculatorScreen(
    viewModel: PpmToMolarityViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    
    val dashboardViewModel = LocalDashboardViewModel.current
    val favorites by dashboardViewModel.favorites.collectAsStateWithLifecycle()
    val isFavorite = favorites.contains("ppm_molarity")
    
        var showTheorySheet by remember { mutableStateOf(false) }

    if (showTheorySheet) {
        @OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
        androidx.compose.material3.ModalBottomSheet(onDismissRequest = { showTheorySheet = false }) {
            PpmToMolarityTheoryContent()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Concentration Converter") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    val shareText = "Concentration Converter\n\nTrace (PPM): ${uiState.trace.text} ${uiState.traceUnit.label}\nMolarity: ${uiState.molarity.text} ${uiState.molarityUnit.label}\n% (w/w): ${uiState.ww.text} ${uiState.wwUnit.label}\n% (w/v): ${uiState.wv.text} ${uiState.wvUnit.label}\n% (v/v): ${uiState.vv.text} ${uiState.vvUnit.label}\nMolar Mass: ${uiState.mm.text} ${uiState.mmUnit.label}\nDensity Solution: ${uiState.ds.text} ${uiState.dsUnit.label}\nDensity Solute: ${uiState.dsolute.text} ${uiState.dsoluteUnit.label}"
                    ShareAction(text = shareText)
                    IconButton(onClick = { showTheorySheet = true }) {
                        Icon(androidx.compose.material.icons.Icons.Outlined.Info, contentDescription = "Theory")
                    }

                    IconButton(onClick = { dashboardViewModel.toggleFavorite("ppm_molarity") }) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                            contentDescription = "Favorite",
                            tint = if (isFavorite) Color(0xFFFFC107) else OutlineColor
                        )
                    }
                    IconButton(onClick = { viewModel.clearAll() }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Clear All")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Text(
                        text = "Omni-directional: Enter known values to instantly compute conversions. Auto-calculated fields appear in bold primary color.",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            item {
                Text(
                    "Concentrations",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            item {
                OmniInputRow(
                    label = "Trace Concentration",
                    fieldState = uiState.trace,
                    onValueChange = { v -> viewModel.updateInput { it.copy(trace = v) } },
                    selectedUnit = uiState.traceUnit,
                    units = TraceUnit.values(),
                    onUnitSelected = { u -> viewModel.updateInput { it.copy(traceUnit = u) } },
                    unitLabel = { it.label }
                )
            }

            item {
                OmniInputRow(
                    label = "Molarity",
                    fieldState = uiState.molarity,
                    onValueChange = { v -> viewModel.updateInput { it.copy(molarity = v) } },
                    selectedUnit = uiState.molarityUnit,
                    units = MolUnit.values(),
                    onUnitSelected = { u -> viewModel.updateInput { it.copy(molarityUnit = u) } },
                    unitLabel = { it.label }
                )
            }

            item {
                OmniInputRow(
                    label = "Mass/Volume Percent (w/v)",
                    fieldState = uiState.wv,
                    onValueChange = { v -> viewModel.updateInput { it.copy(wv = v) } },
                    selectedUnit = uiState.wvUnit,
                    units = PercentUnit.values(),
                    onUnitSelected = { u -> viewModel.updateInput { it.copy(wvUnit = u) } },
                    unitLabel = { it.label }
                )
            }
            
            item {
                OmniInputRow(
                    label = "Mass Percent (w/w)",
                    fieldState = uiState.ww,
                    onValueChange = { v -> viewModel.updateInput { it.copy(ww = v) } },
                    selectedUnit = uiState.wwUnit,
                    units = PercentUnit.values(),
                    onUnitSelected = { u -> viewModel.updateInput { it.copy(wwUnit = u) } },
                    unitLabel = { it.label }
                )
            }

            item {
                OmniInputRow(
                    label = "Volume Percent (v/v)",
                    fieldState = uiState.vv,
                    onValueChange = { v -> viewModel.updateInput { it.copy(vv = v) } },
                    selectedUnit = uiState.vvUnit,
                    units = PercentUnit.values(),
                    onUnitSelected = { u -> viewModel.updateInput { it.copy(vvUnit = u) } },
                    unitLabel = { it.label }
                )
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "Solute Properties (Constants)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            item {
                OmniInputRow(
                    label = "Molar Mass of Solute",
                    fieldState = uiState.mm,
                    onValueChange = { v -> viewModel.updateInput { it.copy(mm = v) } },
                    selectedUnit = uiState.mmUnit,
                    units = MwUnit.values(),
                    onUnitSelected = { u -> viewModel.updateInput { it.copy(mmUnit = u) } },
                    unitLabel = { it.label }
                )
            }
            
            item {
                OmniInputRow(
                    label = "Density of Solution",
                    fieldState = uiState.ds,
                    onValueChange = { v -> viewModel.updateInput { it.copy(ds = v) } },
                    selectedUnit = uiState.dsUnit,
                    units = DensityUnit.values(),
                    onUnitSelected = { u -> viewModel.updateInput { it.copy(dsUnit = u) } },
                    unitLabel = { it.label }
                )
            }

            item {
                OmniInputRow(
                    label = "Density of Solute",
                    fieldState = uiState.dsolute,
                    onValueChange = { v -> viewModel.updateInput { it.copy(dsolute = v) } },
                    selectedUnit = uiState.dsoluteUnit,
                    units = DensityUnit.values(),
                    onUnitSelected = { u -> viewModel.updateInput { it.copy(dsoluteUnit = u) } },
                    unitLabel = { it.label }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T : Enum<T>> OmniInputRow(
    label: String,
    fieldState: FieldState,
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
        val textColor = if (fieldState.isCalculated) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        val textWeight = if (fieldState.isCalculated) FontWeight.Bold else FontWeight.Normal

        OutlinedTextField(
            value = fieldState.text,
            onValueChange = onValueChange,
            label = { Text(label) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f),
            textStyle = LocalTextStyle.current.copy(
                color = textColor,
                fontWeight = textWeight
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = textColor,
                unfocusedTextColor = textColor,
            )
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
