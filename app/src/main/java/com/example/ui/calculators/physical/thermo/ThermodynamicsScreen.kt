package com.example.ui.calculators.physical.thermo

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.calculators.physical.kinetics.ResultItemRow
import com.example.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThermodynamicsScreen(
    viewModel: ThermodynamicsViewModel,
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
                            text = "Thermodynamics & Equilibrium",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Gibbs Energy, Enthalpy, Entropy & Van 't Hoff",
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
                    text = { Text("Gibbs Free Energy (ΔG)", fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Default.Thermostat, contentDescription = null) }
                )
                Tab(
                    selected = state.selectedTab == 1,
                    onClick = { viewModel.setSelectedTab(1) },
                    text = { Text("Equilibrium & Van 't Hoff", fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Default.Balance, contentDescription = null) }
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (state.selectedTab == 0) {
                    GibbsTabContent(
                        state = state,
                        viewModel = viewModel,
                        onCopy = { text, label ->
                            copyToClipboard(context, text, label)
                            scope.launch { snackbarHostState.showSnackbar("$label copied") }
                        }
                    )
                } else {
                    EquilibriumTabContent(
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
private fun GibbsTabContent(
    state: ThermodynamicsUiState,
    viewModel: ThermodynamicsViewModel,
    onCopy: (String, String) -> Unit
) {
    // Presets
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Thermodynamic Process Presets",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SuggestionChip(
                onClick = { viewModel.loadPreset("Haber Process", -92.2, -198.75, 298.15) },
                label = { Text("Haber Ammonia: N₂ + 3H₂ ⇌ 2NH₃") }
            )
            SuggestionChip(
                onClick = { viewModel.loadPreset("Water Evaporation", 44.0, 118.8, 298.15) },
                label = { Text("Water Evaporation: H₂O(l) → H₂O(g)") }
            )
            SuggestionChip(
                onClick = { viewModel.loadPreset("Limestone Decomposition", 178.3, 160.5, 298.15) },
                label = { Text("CaCO₃ Calcination: CaCO₃ ⇌ CaO + CO₂") }
            )
            SuggestionChip(
                onClick = { viewModel.loadPreset("ATP Hydrolysis", -20.5, 34.0, 310.15) },
                label = { Text("ATP Hydrolysis (37°C)") }
            )
        }
    }

    // Input Parameters Card
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                text = "State Function Parameters",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            OutlinedTextField(
                value = state.deltaHText,
                onValueChange = viewModel::onDeltaHChanged,
                label = { Text("Enthalpy Change ΔH° (kJ/mol)") },
                supportingText = { Text("Negative = Exothermic, Positive = Endothermic") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = state.deltaSText,
                onValueChange = viewModel::onDeltaSChanged,
                label = { Text("Entropy Change ΔS° (J / mol·K)") },
                supportingText = { Text("Positive = Disorder increases, Negative = Order increases") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = state.tempText,
                    onValueChange = viewModel::onTempChanged,
                    label = { Text("Temperature (${if (state.isTempKelvin) "K" else "°C"})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1.2f),
                    singleLine = true
                )

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .align(Alignment.CenterVertically),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = state.isTempKelvin,
                        onClick = { viewModel.setTempUnit(true) },
                        label = { Text("K") }
                    )
                    FilterChip(
                        selected = !state.isTempKelvin,
                        onClick = { viewModel.setTempUnit(false) },
                        label = { Text("°C") }
                    )
                }
            }
        }
    }

    // Results Card
    val statusColor = when (state.isSpontaneous) {
        true -> Color(0xFF2E7D32) // green
        false -> Color(0xFFC62828) // red
        null -> MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Gibbs Energy & Spontaneity",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    color = statusColor.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (state.isSpontaneous == true) "SPONTANEOUS" else if (state.isSpontaneous == false) "NON-SPONTANEOUS" else "EQUILIBRIUM",
                        color = statusColor,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (state.deltaGKj != null) {
                ResultItemRow(
                    label = "Gibbs Free Energy (ΔG)",
                    value = "%.2f kJ/mol".format(state.deltaGKj),
                    onCopy = { onCopy("%.2f kJ/mol".format(state.deltaGKj), "ΔG") }
                )

                ResultItemRow(
                    label = "Process Classification",
                    value = state.spontaneityText,
                    onCopy = { onCopy(state.spontaneityText, "Classification") }
                )

                ResultItemRow(
                    label = "Driving Force",
                    value = state.drivingForceText,
                    onCopy = { onCopy(state.drivingForceText, "Driving Force") }
                )

                if (state.transitionTempK != null) {
                    ResultItemRow(
                        label = "Crossover Temp (ΔG = 0)",
                        value = "%.1f K (%.1f °C)".format(state.transitionTempK, state.transitionTempC),
                        onCopy = { onCopy("%.1f K".format(state.transitionTempK), "Transition Temp") }
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f))

            Text(
                text = state.gibbsExplanation,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EquilibriumTabContent(
    state: ThermodynamicsUiState,
    viewModel: ThermodynamicsViewModel,
    onCopy: (String, String) -> Unit
) {
    // Sub-mode filter chips
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = state.kEqMode == 0,
            onClick = { viewModel.setKeqMode(0) },
            label = { Text("ΔG° ⇌ Keq Relation") },
            modifier = Modifier.weight(1f)
        )
        FilterChip(
            selected = state.kEqMode == 1,
            onClick = { viewModel.setKeqMode(1) },
            label = { Text("Van 't Hoff Equation") },
            modifier = Modifier.weight(1f)
        )
    }

    if (state.kEqMode == 0) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "Standard Free Energy & Equilibrium Constant",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedTextField(
                    value = state.inputDeltaGForKeq,
                    onValueChange = viewModel::onInputDeltaGForKeqChanged,
                    label = { Text("Standard Free Energy ΔG° (kJ/mol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = state.keqTempText,
                    onValueChange = viewModel::onKeqTempChanged,
                    label = { Text("Temperature (K)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Bento2),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Equilibrium Constant (Keq)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )

                if (state.calculatedKeq != null) {
                    ResultItemRow(
                        label = "Equilibrium Constant Keq",
                        value = "%.3e".format(state.calculatedKeq),
                        onCopy = { onCopy("%.3e".format(state.calculatedKeq), "Keq") }
                    )
                }

                HorizontalDivider(color = TextDark.copy(alpha = 0.2f))

                Text(
                    text = state.vanTHoffExplanation,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = TextDark.copy(alpha = 0.85f)
                )
            }
        }
    } else {
        // Van 't Hoff
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "Van 't Hoff Temperature Dependence",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedTextField(
                    value = state.deltaHVanTHoffText,
                    onValueChange = viewModel::onDeltaHVanTHoffChanged,
                    label = { Text("Standard Enthalpy ΔH° (kJ/mol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = state.t1Text,
                        onValueChange = viewModel::onT1Changed,
                        label = { Text("Initial Temp T₁ (K)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = state.k1Text,
                        onValueChange = viewModel::onK1Changed,
                        label = { Text("Initial K₁ at T₁") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                OutlinedTextField(
                    value = state.t2Text,
                    onValueChange = viewModel::onT2Changed,
                    label = { Text("Target Temp T₂ (K)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Bento2),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Predicted Equilibrium Constant K₂",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )

                if (state.calculatedK2 != null) {
                    ResultItemRow(
                        label = "Predicted K₂ at T₂",
                        value = "%.4e".format(state.calculatedK2),
                        onCopy = { onCopy("%.4e".format(state.calculatedK2), "K2") }
                    )
                }

                HorizontalDivider(color = TextDark.copy(alpha = 0.2f))

                Text(
                    text = state.vanTHoffExplanation,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = TextDark.copy(alpha = 0.85f)
                )
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String, label: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText(label, text)
    clipboard.setPrimaryClip(clip)
}
