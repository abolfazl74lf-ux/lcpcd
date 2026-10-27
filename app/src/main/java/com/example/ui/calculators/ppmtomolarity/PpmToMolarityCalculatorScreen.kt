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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.*
import com.example.ui.calculators.normality.calculateMolarMass
import com.example.ui.components.ShareAction

import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PpmToMolarityCalculatorScreen(
    viewModel: PpmToMolarityViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current

    var showTheorySheet by remember { mutableStateOf(false) }

    if (showTheorySheet) {
        @OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
        androidx.compose.material3.ModalBottomSheet(onDismissRequest = { showTheorySheet = false }) {
            PpmToMolarityTheoryContent()
        }
    }

    val parsedFormulaMw = remember(uiState.compoundFormula) {
        if (uiState.compoundFormula.isNotBlank()) calculateMolarMass(uiState.compoundFormula) else null
    }

    val shareText = remember(uiState, parsedFormulaMw) {
        val mwDisplay = uiState.mm.text.ifBlank {
            parsedFormulaMw?.let { String.format(Locale.US, "%.2f", it) } ?: ""
        }
        val compoundHeader = if (uiState.compoundFormula.isNotBlank()) {
            if (mwDisplay.isNotBlank()) {
                "Compound: ${uiState.compoundFormula.trim()} (Mw: $mwDisplay ${uiState.mmUnit.label})"
            } else {
                "Compound: ${uiState.compoundFormula.trim()}"
            }
        } else {
            "Compound: Unspecified"
        }
        buildString {
            appendLine(compoundHeader)
            appendLine("--- Concentration Conversions ---")
            appendLine("Trace (PPM): ${uiState.trace.text} ${uiState.traceUnit.label}")
            appendLine("Molarity: ${uiState.molarity.text} ${uiState.molarityUnit.label}")
            appendLine("% (w/w): ${uiState.ww.text} ${uiState.wwUnit.label}")
            appendLine("% (w/v): ${uiState.wv.text} ${uiState.wvUnit.label}")
            appendLine("% (v/v): ${uiState.vv.text} ${uiState.vvUnit.label}")
            appendLine("Molar Mass: ${uiState.mm.text} ${uiState.mmUnit.label}")
            appendLine("Density Solution: ${uiState.ds.text} ${uiState.dsUnit.label}")
            append("Density Solute: ${uiState.dsolute.text} ${uiState.dsoluteUnit.label}")
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Concentration Converter",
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
                    ShareAction(text = shareText)
                    IconButton(onClick = { showTheorySheet = true }) {
                        Icon(androidx.compose.material.icons.Icons.Outlined.Info, contentDescription = "Theory")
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
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Top Input Field: Chemical Formula / Compound
            item {
                OutlinedTextField(
                    value = uiState.compoundFormula,
                    onValueChange = { formula ->
                        viewModel.onCompoundFormulaChanged(formula)
                    },
                    label = {
                        Text("Chemical Formula / Compound (e.g., NaCl, H2SO4, CuSO4.5H2O)")
                    },
                    placeholder = {
                        Text("Type formula to auto-calculate Molar Mass")
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Science,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        if (uiState.compoundFormula.isNotEmpty()) {
                            IconButton(onClick = { viewModel.onCompoundFormulaChanged("") }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear Formula")
                            }
                        }
                    },
                    supportingText = {
                        if (parsedFormulaMw != null) {
                            Text(
                                text = "Auto-calculated Molar Mass: ${String.format(Locale.US, "%.3f", parsedFormulaMw).trimEnd('0').trimEnd('.')} g/mol",
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium
                            )
                        } else if (uiState.compoundFormula.isNotBlank()) {
                            Text("Custom compound label (enter Molar Mass manually below if needed)")
                        } else {
                            Text("Auto-populates Molar Mass of Solute & updates Molarity conversions")
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Next
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) }
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("concentration_converter_formula_input")
                )
            }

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
                    unitLabel = { it.label },
                    imeAction = ImeAction.Next,
                    onImeAction = { focusManager.moveFocus(FocusDirection.Down) }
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
                    unitLabel = { it.label },
                    imeAction = ImeAction.Next,
                    onImeAction = { focusManager.moveFocus(FocusDirection.Down) }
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
                    unitLabel = { it.label },
                    imeAction = ImeAction.Next,
                    onImeAction = { focusManager.moveFocus(FocusDirection.Down) }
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
                    unitLabel = { it.label },
                    imeAction = ImeAction.Next,
                    onImeAction = { focusManager.moveFocus(FocusDirection.Down) }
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
                    unitLabel = { it.label },
                    imeAction = ImeAction.Next,
                    onImeAction = { focusManager.moveFocus(FocusDirection.Down) }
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
                    unitLabel = { it.label },
                    imeAction = ImeAction.Next,
                    onImeAction = { focusManager.moveFocus(FocusDirection.Down) }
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
                    unitLabel = { it.label },
                    imeAction = ImeAction.Next,
                    onImeAction = { focusManager.moveFocus(FocusDirection.Down) }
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
                    unitLabel = { it.label },
                    imeAction = ImeAction.Done,
                    onImeAction = { focusManager.clearFocus() }
                )
            }

            item {
                Spacer(modifier = Modifier.height(120.dp))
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
    unitLabel: (T) -> String,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: () -> Unit = {}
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
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = imeAction
            ),
            keyboardActions = KeyboardActions(
                onNext = { onImeAction() },
                onDone = { onImeAction() }
            ),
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
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                modifier = Modifier
                    .menuAnchor()
                    .focusProperties { canFocus = false }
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

