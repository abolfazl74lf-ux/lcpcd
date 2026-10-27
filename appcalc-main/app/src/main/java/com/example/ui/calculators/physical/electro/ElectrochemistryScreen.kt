package com.example.ui.calculators.physical.electro

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.calculators.physical.kinetics.ResultItemRow
import com.example.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ElectrochemistryScreen(
    viewModel: ElectrochemistryViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Electrochemistry & Nernst",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Cell Potentials, Nernst Equation & Faraday's Law",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        viewModel.resetInputs()
                        scope.launch { snackbarHostState.showSnackbar("Values reset to default") }
                    }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reset")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = BackgroundLight
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            PrimaryTabRow(
                selectedTabIndex = state.selectedTab,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(
                    selected = state.selectedTab == 0,
                    onClick = { viewModel.setSelectedTab(0) },
                    text = { Text("Nernst Eq", fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Default.Bolt, contentDescription = null) }
                )
                Tab(
                    selected = state.selectedTab == 1,
                    onClick = { viewModel.setSelectedTab(1) },
                    text = { Text("Cell Builder", fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Default.BatteryChargingFull, contentDescription = null) }
                )
                Tab(
                    selected = state.selectedTab == 2,
                    onClick = { viewModel.setSelectedTab(2) },
                    text = { Text("Faraday's Law", fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Default.ElectricMeter, contentDescription = null) }
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (state.selectedTab) {
                    0 -> NernstTabContent(
                        state = state,
                        viewModel = viewModel,
                        onCopy = { text, label ->
                            copyToClipboard(context, text, label)
                            scope.launch { snackbarHostState.showSnackbar("$label copied") }
                        }
                    )
                    1 -> CellBuilderTabContent(
                        state = state,
                        viewModel = viewModel,
                        onCopy = { text, label ->
                            copyToClipboard(context, text, label)
                            scope.launch { snackbarHostState.showSnackbar("$label copied") }
                        }
                    )
                    2 -> FaradayTabContent(
                        state = state,
                        viewModel = viewModel,
                        onCopy = { text, label ->
                            copyToClipboard(context, text, label)
                            scope.launch { snackbarHostState.showSnackbar("$label copied") }
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NernstTabContent(
    state: ElectrochemistryUiState,
    viewModel: ElectrochemistryViewModel,
    onCopy: (String, String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                text = "Nernst Non-Standard Parameters",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = state.standardE0Text,
                    onValueChange = viewModel::onStandardE0Changed,
                    label = { Text("Standard E°cell (V)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = state.electronsTransferredText,
                    onValueChange = viewModel::onElectronsTransferredChanged,
                    label = { Text("Moles e⁻ (n)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = state.reactionQuotientQText,
                    onValueChange = viewModel::onReactionQuotientQChanged,
                    label = { Text("Reaction Quotient Q") },
                    supportingText = { Text("e.g. [Products] / [Reactants]") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    modifier = Modifier.weight(1.2f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = state.nernstTempText,
                    onValueChange = viewModel::onNernstTempChanged,
                    label = { Text("Temp (°C)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(0.8f),
                    singleLine = true
                )
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Bento3),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Cell Potential & Free Energy",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
                Icon(Icons.Default.Bolt, contentDescription = null, tint = PrimaryPurple)
            }

            if (state.nonStandardECell != null) {
                ResultItemRow(
                    label = "Non-Standard Cell Potential (E_cell)",
                    value = "%.4f V".format(state.nonStandardECell),
                    onCopy = { onCopy("%.4f V".format(state.nonStandardECell), "E_cell") }
                )
                ResultItemRow(
                    label = "Free Energy (ΔG = -nFE)",
                    value = "%.2f kJ/mol".format(state.deltaGKj),
                    onCopy = { onCopy("%.2f kJ/mol".format(state.deltaGKj), "ΔG") }
                )
                ResultItemRow(
                    label = "Cell Operational State",
                    value = state.cellTypeStatus,
                    onCopy = { onCopy(state.cellTypeStatus, "State") }
                )
            }

            HorizontalDivider(color = TextDark.copy(alpha = 0.15f))

            Text(
                text = state.nernstExplanation,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = TextDark.copy(alpha = 0.85f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CellBuilderTabContent(
    state: ElectrochemistryUiState,
    viewModel: ElectrochemistryViewModel,
    onCopy: (String, String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                text = "Standard Reduction Half-Cells",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            // Cathode Selector
            var cathodeExpanded by remember { mutableStateOf(false) }
            val currentCathode = STANDARD_HALF_CELLS[state.cathodeIndex]
            Column {
                Text("Cathode (Reduction Half-Reaction):", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedButton(
                    onClick = { cathodeExpanded = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("${currentCathode.name}: ${currentCathode.reaction} (E° = ${currentCathode.standardPotential} V)")
                }
                DropdownMenu(expanded = cathodeExpanded, onDismissRequest = { cathodeExpanded = false }) {
                    STANDARD_HALF_CELLS.forEachIndexed { idx, cell ->
                        DropdownMenuItem(
                            text = { Text("${cell.name}: ${cell.reaction} (${cell.standardPotential} V)") },
                            onClick = {
                                viewModel.setCathodeIndex(idx)
                                cathodeExpanded = false
                            }
                        )
                    }
                }
            }

            // Anode Selector
            var anodeExpanded by remember { mutableStateOf(false) }
            val currentAnode = STANDARD_HALF_CELLS[state.anodeIndex]
            Column {
                Text("Anode (Oxidation Half-Reaction):", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedButton(
                    onClick = { anodeExpanded = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("${currentAnode.name}: ${currentAnode.reaction} (E° = ${currentAnode.standardPotential} V)")
                }
                DropdownMenu(expanded = anodeExpanded, onDismissRequest = { anodeExpanded = false }) {
                    STANDARD_HALF_CELLS.forEachIndexed { idx, cell ->
                        DropdownMenuItem(
                            text = { Text("${cell.name}: ${cell.reaction} (${cell.standardPotential} V)") },
                            onClick = {
                                viewModel.setAnodeIndex(idx)
                                anodeExpanded = false
                            }
                        )
                    }
                }
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Cell Synthesis",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            val currentCathode = STANDARD_HALF_CELLS[state.cathodeIndex]
            val currentAnode = STANDARD_HALF_CELLS[state.anodeIndex]

            ResultItemRow(
                label = "E°cell = E°cathode - E°anode",
                value = "%.3f V - (%.3f V) = %.3f V".format(currentCathode.standardPotential, currentAnode.standardPotential, state.builtE0Cell),
                onCopy = { onCopy("%.3f V".format(state.builtE0Cell), "E°cell") }
            )

            Button(
                onClick = { viewModel.transferBuiltCellToNernst() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.ArrowForward, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Load into Nernst Equation Calculator")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FaradayTabContent(
    state: ElectrochemistryUiState,
    viewModel: ElectrochemistryViewModel,
    onCopy: (String, String) -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = state.faradaySolveMode == 0,
            onClick = { viewModel.setFaradaySolveMode(0) },
            label = { Text("Mass Deposited") },
            modifier = Modifier.weight(1f)
        )
        FilterChip(
            selected = state.faradaySolveMode == 1,
            onClick = { viewModel.setFaradaySolveMode(1) },
            label = { Text("Time Required") },
            modifier = Modifier.weight(1f)
        )
        FilterChip(
            selected = state.faradaySolveMode == 2,
            onClick = { viewModel.setFaradaySolveMode(2) },
            label = { Text("Current Required") },
            modifier = Modifier.weight(1f)
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Metal Electrodeposition Presets",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                COMMON_PLATING_METALS.forEachIndexed { idx, metal ->
                    FilterChip(
                        selected = state.selectedMetalIndex == idx,
                        onClick = { viewModel.setPlatingMetal(idx) },
                        label = { Text(metal.name) }
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = state.metalMolarMassText,
                    onValueChange = viewModel::onMetalMolarMassChanged,
                    label = { Text("Molar Mass (g/mol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = state.metalElectronsText,
                    onValueChange = viewModel::onMetalElectronsChanged,
                    label = { Text("Valence (n e⁻)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            if (state.faradaySolveMode == 0) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = state.currentAmpsText,
                        onValueChange = viewModel::onCurrentAmpsChanged,
                        label = { Text("Current I (Amperes)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = state.timeMinutesText,
                        onValueChange = viewModel::onTimeMinutesChanged,
                        label = { Text("Time (minutes)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
            } else if (state.faradaySolveMode == 1) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = state.targetMassGramsText,
                        onValueChange = viewModel::onTargetMassGramsChanged,
                        label = { Text("Target Mass (grams)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = state.currentAmpsText,
                        onValueChange = viewModel::onCurrentAmpsChanged,
                        label = { Text("Current (Amperes)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = state.targetMassGramsText,
                        onValueChange = viewModel::onTargetMassGramsChanged,
                        label = { Text("Target Mass (grams)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = state.timeMinutesText,
                        onValueChange = viewModel::onTimeMinutesChanged,
                        label = { Text("Time (minutes)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Bento2),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Faraday's Law Output",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )

            if (state.faradaySolveMode == 0 && state.calculatedMassGrams != null) {
                ResultItemRow(
                    label = "Deposited Mass",
                    value = "%.4f g (%.1f mg)".format(state.calculatedMassGrams, state.calculatedMassGrams * 1000),
                    onCopy = { onCopy("%.4f g".format(state.calculatedMassGrams), "Mass") }
                )
            } else if (state.faradaySolveMode == 1 && state.calculatedTimeMinutes != null) {
                ResultItemRow(
                    label = "Required Electrolysis Time",
                    value = "%.2f min (%.2f hr)".format(state.calculatedTimeMinutes, state.calculatedTimeMinutes / 60.0),
                    onCopy = { onCopy("%.2f min".format(state.calculatedTimeMinutes), "Time") }
                )
            } else if (state.faradaySolveMode == 2 && state.calculatedCurrentAmps != null) {
                ResultItemRow(
                    label = "Required Current",
                    value = "%.3f A (%.1f mA)".format(state.calculatedCurrentAmps, state.calculatedCurrentAmps * 1000),
                    onCopy = { onCopy("%.3f A".format(state.calculatedCurrentAmps), "Current") }
                )
            }

            HorizontalDivider(color = TextDark.copy(alpha = 0.2f))

            Text(
                text = state.faradayExplanation,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = TextDark.copy(alpha = 0.85f)
            )
        }
    }
}

private fun copyToClipboard(context: Context, text: String, label: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText(label, text)
    clipboard.setPrimaryClip(clip)
}
