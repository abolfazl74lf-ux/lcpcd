package com.example.ui.calculators.physical.colligative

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
fun ColligativePropertiesScreen(
    viewModel: ColligativePropertiesViewModel,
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
                            text = "Colligative Properties Suite",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Osmotic Pressure, Freezing, Boiling & Raoult",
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
                    text = { Text("Osmotic Pressure", fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Default.Opacity, contentDescription = null) }
                )
                Tab(
                    selected = state.selectedTab == 1,
                    onClick = { viewModel.setSelectedTab(1) },
                    text = { Text("Freezing & Boiling", fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Default.DeviceThermostat, contentDescription = null) }
                )
                Tab(
                    selected = state.selectedTab == 2,
                    onClick = { viewModel.setSelectedTab(2) },
                    text = { Text("Raoult's Law", fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Default.Air, contentDescription = null) }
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
                    0 -> OsmoticTabContent(
                        state = state,
                        viewModel = viewModel,
                        onCopy = { text, label ->
                            copyToClipboard(context, text, label)
                            scope.launch { snackbarHostState.showSnackbar("$label copied") }
                        }
                    )
                    1 -> FreezingBoilingTabContent(
                        state = state,
                        viewModel = viewModel,
                        onCopy = { text, label ->
                            copyToClipboard(context, text, label)
                            scope.launch { snackbarHostState.showSnackbar("$label copied") }
                        }
                    )
                    2 -> RaoultTabContent(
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
private fun OsmoticTabContent(
    state: ColligativeUiState,
    viewModel: ColligativePropertiesViewModel,
    onCopy: (String, String) -> Unit
) {
    // Solute Selection
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Solute & van 't Hoff Factor (i)",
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
                SoluteType.entries.forEach { type ->
                    FilterChip(
                        selected = state.soluteType == type,
                        onClick = { viewModel.setSoluteType(type) },
                        label = { Text(type.label) }
                    )
                }
            }

            OutlinedTextField(
                value = state.customIFactorText,
                onValueChange = viewModel::onCustomIFactorChanged,
                label = { Text("van 't Hoff Factor i") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = state.molarityText,
                onValueChange = viewModel::onMolarityChanged,
                label = { Text("Solute Molarity M (mol/L)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = state.osmoticTempText,
                onValueChange = viewModel::onOsmoticTempChanged,
                label = { Text("Solution Temperature (°C)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }
    }

    // Results Card
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Bento1),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Osmotic Pressure Output (Π = iMRT)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
                Icon(Icons.Default.Opacity, contentDescription = null, tint = PrimaryPurple)
            }

            if (state.osmoticPiAtm != null) {
                ResultItemRow(
                    label = "Osmotic Pressure (atm)",
                    value = "%.3f atm".format(state.osmoticPiAtm),
                    onCopy = { onCopy("%.3f atm".format(state.osmoticPiAtm), "Osmotic Pressure") }
                )
                ResultItemRow(
                    label = "Osmotic Pressure (bar & kPa)",
                    value = "%.3f bar (%.1f kPa)".format(state.osmoticPiBar, state.osmoticPiKpa),
                    onCopy = { onCopy("%.3f bar".format(state.osmoticPiBar), "Osmotic Pressure Bar") }
                )
                ResultItemRow(
                    label = "Osmotic Pressure (mmHg / Torr)",
                    value = "%.1f mmHg".format(state.osmoticPiMmhg),
                    onCopy = { onCopy("%.1f mmHg".format(state.osmoticPiMmhg), "Osmotic Pressure mmHg") }
                )
                ResultItemRow(
                    label = "Total Effective Osmolarity",
                    value = "%.3f Osm/L (%.1f mOsm/L)".format(state.osmolarity, (state.osmolarity ?: 0.0) * 1000),
                    onCopy = { onCopy("%.3f Osm/L".format(state.osmolarity), "Osmolarity") }
                )
            }

            HorizontalDivider(color = TextDark.copy(alpha = 0.15f))

            Text(
                text = "Tonicity Assessment: ${state.tonicityNotes}",
                style = MaterialTheme.typography.bodySmall,
                color = TextDark.copy(alpha = 0.85f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FreezingBoilingTabContent(
    state: ColligativeUiState,
    viewModel: ColligativePropertiesViewModel,
    onCopy: (String, String) -> Unit
) {
    // Sub-mode switch
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = !state.isMwSolveMode,
            onClick = { viewModel.setMwSolveMode(false) },
            label = { Text("Calculate ΔTf & ΔTb") },
            modifier = Modifier.weight(1f)
        )
        FilterChip(
            selected = state.isMwSolveMode,
            onClick = { viewModel.setMwSolveMode(true) },
            label = { Text("Determine Solute Mw") },
            modifier = Modifier.weight(1f)
        )
    }

    // Solvent Selector Card
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Solvent Selection",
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
                COMMON_SOLVENTS.forEachIndexed { index, solvent ->
                    FilterChip(
                        selected = state.selectedSolventIndex == index,
                        onClick = { viewModel.setSelectedSolventIndex(index) },
                        label = { Text(solvent.name) }
                    )
                }
            }

            if (!state.isMwSolveMode) {
                OutlinedTextField(
                    value = state.fbMolalityText,
                    onValueChange = viewModel::onFbMolalityChanged,
                    label = { Text("Molality m (mol solute / kg solvent)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = state.fbCustomIFactorText,
                    onValueChange = viewModel::onFbCustomIFactorChanged,
                    label = { Text("van 't Hoff Factor i (default: 1.0)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.isFreezingForMw,
                        onClick = { viewModel.setIsFreezingForMw(true) },
                        label = { Text("Using Freezing Depression") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = !state.isFreezingForMw,
                        onClick = { viewModel.setIsFreezingForMw(false) },
                        label = { Text("Using Boiling Elevation") },
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = state.soluteMassGramsText,
                    onValueChange = viewModel::onSoluteMassGramsChanged,
                    label = { Text("Solute Mass (grams)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = state.solventMassGramsText,
                    onValueChange = viewModel::onSolventMassGramsChanged,
                    label = { Text("Solvent Mass (grams)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = state.measuredDeltaTText,
                    onValueChange = viewModel::onMeasuredDeltaTChanged,
                    label = { Text("Measured |ΔT| (°C)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        }
    }

    // Results Card
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = if (!state.isMwSolveMode) "Phase Change Calculations" else "Unknown Solute Molar Mass",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (!state.isMwSolveMode && state.deltaTf != null) {
                ResultItemRow(
                    label = "Freezing Point Depression (ΔTf)",
                    value = "%.3f °C (New Tf: %.3f °C)".format(state.deltaTf, state.newTf),
                    onCopy = { onCopy("%.3f °C".format(state.newTf), "New Tf") }
                )
                ResultItemRow(
                    label = "Boiling Point Elevation (ΔTb)",
                    value = "%.3f °C (New Tb: %.3f °C)".format(state.deltaTb, state.newTb),
                    onCopy = { onCopy("%.3f °C".format(state.newTb), "New Tb") }
                )
            } else if (state.isMwSolveMode && state.solvedMw != null) {
                ResultItemRow(
                    label = "Calculated Molar Mass (Mw)",
                    value = "%.2f g/mol".format(state.solvedMw),
                    onCopy = { onCopy("%.2f g/mol".format(state.solvedMw), "Solute Mw") }
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f))

            Text(
                text = state.fbExplanation,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RaoultTabContent(
    state: ColligativeUiState,
    viewModel: ColligativePropertiesViewModel,
    onCopy: (String, String) -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = state.raoultMode == 0,
            onClick = { viewModel.setRaoultMode(0) },
            label = { Text("Non-volatile Solute") },
            modifier = Modifier.weight(1f)
        )
        FilterChip(
            selected = state.raoultMode == 1,
            onClick = { viewModel.setRaoultMode(1) },
            label = { Text("Binary Volatile Mixture") },
            modifier = Modifier.weight(1f)
        )
    }

    if (state.raoultMode == 0) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "Vapor Pressure Lowering (Non-volatile Solute)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedTextField(
                    value = state.pureVaporPressureText,
                    onValueChange = viewModel::onPureVaporPressureChanged,
                    label = { Text("Pure Solvent Vapor Pressure P° (e.g. mmHg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = state.soluteMoleFractionText,
                    onValueChange = viewModel::onSoluteMoleFractionChanged,
                    label = { Text("Solute Mole Fraction (χ_solute, 0 to 1)") },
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
                    text = "Lowered Vapor Pressure Results",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )

                if (state.loweredVaporPressure != null) {
                    ResultItemRow(
                        label = "Vapor Pressure Drop (ΔP)",
                        value = "%.3f".format(state.loweredVaporPressure),
                        onCopy = { onCopy("%.3f".format(state.loweredVaporPressure), "ΔP") }
                    )
                    ResultItemRow(
                        label = "Solution Vapor Pressure (P)",
                        value = "%.3f".format(state.solutionVaporPressure),
                        onCopy = { onCopy("%.3f".format(state.solutionVaporPressure), "Solution P") }
                    )
                }

                HorizontalDivider(color = TextDark.copy(alpha = 0.2f))

                Text(
                    text = state.raoultExplanation,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = TextDark.copy(alpha = 0.85f)
                )
            }
        }
    } else {
        // Binary volatile
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "Binary Ideal Solution (Raoult's Law)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = state.pA0Text,
                        onValueChange = viewModel::onPA0Changed,
                        label = { Text("P_A° (Pure A)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = state.pB0Text,
                        onValueChange = viewModel::onPB0Changed,
                        label = { Text("P_B° (Pure B)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                OutlinedTextField(
                    value = state.xAText,
                    onValueChange = viewModel::onXAChanged,
                    label = { Text("Liquid Mole Fraction of A (x_A)") },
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
                    text = "Equilibrium Vapor Composition",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )

                if (state.totalVaporPressure != null) {
                    ResultItemRow(
                        label = "Total Vapor Pressure (P_total)",
                        value = "%.2f".format(state.totalVaporPressure),
                        onCopy = { onCopy("%.2f".format(state.totalVaporPressure), "P_total") }
                    )
                    ResultItemRow(
                        label = "Vapor Mole Fraction y_A",
                        value = "%.3f (%.1f%%)".format(state.yA, (state.yA ?: 0.0) * 100),
                        onCopy = { onCopy("%.3f".format(state.yA), "y_A") }
                    )
                    ResultItemRow(
                        label = "Vapor Mole Fraction y_B",
                        value = "%.3f (%.1f%%)".format(state.yB, (state.yB ?: 0.0) * 100),
                        onCopy = { onCopy("%.3f".format(state.yB), "y_B") }
                    )
                }

                HorizontalDivider(color = TextDark.copy(alpha = 0.2f))

                Text(
                    text = state.raoultExplanation,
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
