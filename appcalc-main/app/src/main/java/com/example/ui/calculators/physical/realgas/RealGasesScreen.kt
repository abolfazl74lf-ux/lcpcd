package com.example.ui.calculators.physical.realgas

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
fun RealGasesScreen(
    viewModel: RealGasesViewModel,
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
                            text = "Real Gases & Phase Equilibria",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Van der Waals Real Gas & Clausius-Clapeyron Eq",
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
                    text = { Text("Van der Waals Eq", fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Default.Air, contentDescription = null) }
                )
                Tab(
                    selected = state.selectedTab == 1,
                    onClick = { viewModel.setSelectedTab(1) },
                    text = { Text("Clausius-Clapeyron", fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Default.ScatterPlot, contentDescription = null) }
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
                    VanDerWaalsTabContent(
                        state = state,
                        viewModel = viewModel,
                        onCopy = { text, label ->
                            copyToClipboard(context, text, label)
                            scope.launch { snackbarHostState.showSnackbar("$label copied") }
                        }
                    )
                } else {
                    ClausiusClapeyronTabContent(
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
private fun VanDerWaalsTabContent(
    state: RealGasesUiState,
    viewModel: RealGasesViewModel,
    onCopy: (String, String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Real Gas Presets (Constants a & b)",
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
                COMMON_VDW_GASES.forEachIndexed { idx, gas ->
                    FilterChip(
                        selected = state.selectedGasIndex == idx,
                        onClick = { viewModel.selectGas(idx) },
                        label = { Text("${gas.name} (${gas.formula})") }
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = state.aConstantText,
                    onValueChange = viewModel::onAConstantChanged,
                    label = { Text("Constant a (bar·L²/mol²)") },
                    supportingText = { Text("Molecular attraction") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = state.bConstantText,
                    onValueChange = viewModel::onBConstantChanged,
                    label = { Text("Constant b (L/mol)") },
                    supportingText = { Text("Molecular volume") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = state.molesNText,
                    onValueChange = viewModel::onMolesNChanged,
                    label = { Text("Moles (n)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = state.volumeLitersText,
                    onValueChange = viewModel::onVolumeLitersChanged,
                    label = { Text("Volume (Liters)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            OutlinedTextField(
                value = state.tempKelvinText,
                onValueChange = viewModel::onTempKelvinChanged,
                label = { Text("Temperature (K)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }
    }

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
                    text = "Real vs Ideal Gas Analysis",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
                Icon(Icons.Default.Air, contentDescription = null, tint = PrimaryPurple)
            }

            if (state.pVdwBar != null) {
                ResultItemRow(
                    label = "Real Pressure (Van der Waals)",
                    value = "%.3f bar (%.3f atm)".format(state.pVdwBar, state.pVdwAtm),
                    onCopy = { onCopy("%.3f bar".format(state.pVdwBar), "Real Pressure") }
                )
                ResultItemRow(
                    label = "Ideal Gas Pressure (P = nRT/V)",
                    value = "%.3f bar".format(state.pIdealBar),
                    onCopy = { onCopy("%.3f bar".format(state.pIdealBar), "Ideal Pressure") }
                )
                ResultItemRow(
                    label = "Deviation from Ideality",
                    value = "%+.2f%%".format(state.percentDeviation),
                    onCopy = { onCopy("%+.2f%%".format(state.percentDeviation), "Deviation") }
                )
                ResultItemRow(
                    label = "Compressibility Factor (Z)",
                    value = "%.3f".format(state.compressibilityZ),
                    onCopy = { onCopy("%.3f".format(state.compressibilityZ), "Z") }
                )
            }

            HorizontalDivider(color = TextDark.copy(alpha = 0.15f))

            Text(
                text = state.vdwExplanation,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = TextDark.copy(alpha = 0.85f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClausiusClapeyronTabContent(
    state: RealGasesUiState,
    viewModel: RealGasesViewModel,
    onCopy: (String, String) -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = state.ccMode == 0,
            onClick = { viewModel.setCcMode(0) },
            label = { Text("Calculate Vapor Pressure P₂") },
            modifier = Modifier.weight(1f)
        )
        FilterChip(
            selected = state.ccMode == 1,
            onClick = { viewModel.setCcMode(1) },
            label = { Text("Vacuum Boiling Point T₂") },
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
                text = "Pure Liquid Presets",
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
                COMMON_LIQUIDS_CC.forEachIndexed { idx, liquid ->
                    FilterChip(
                        selected = state.selectedLiquidIndex == idx,
                        onClick = { viewModel.selectLiquid(idx) },
                        label = { Text("${liquid.name} (ΔH: ${liquid.deltaHvapKj} kJ)") }
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = state.deltaHvapText,
                    onValueChange = viewModel::onDeltaHvapChanged,
                    label = { Text("ΔHvap (kJ/mol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = state.refP1Text,
                    onValueChange = viewModel::onRefP1Changed,
                    label = { Text("Ref P₁ (mmHg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            OutlinedTextField(
                value = state.refT1Text,
                onValueChange = viewModel::onRefT1Changed,
                label = { Text("Normal Boiling Point T₁ (°C)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            if (state.ccMode == 0) {
                OutlinedTextField(
                    value = state.targetT2Text,
                    onValueChange = viewModel::onTargetT2Changed,
                    label = { Text("Target Temperature T₂ (°C)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            } else {
                OutlinedTextField(
                    value = state.targetP2Text,
                    onValueChange = viewModel::onTargetP2Changed,
                    label = { Text("Vacuum / Reduced Pressure P₂ (mmHg)") },
                    supportingText = { Text("e.g. 40 mmHg ≈ 53 mbar for rotovap") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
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
                text = if (state.ccMode == 0) "Vapor Pressure Output" else "Predicted Boiling Point Under Vacuum",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )

            if (state.ccMode == 0 && state.calculatedP2 != null) {
                ResultItemRow(
                    label = "Vapor Pressure at T₂",
                    value = "%.2f mmHg (%.3f atm, %.1f mbar)".format(
                        state.calculatedP2,
                        (state.calculatedP2 ?: 0.0) / 760.0,
                        (state.calculatedP2 ?: 0.0) * 1.33322
                    ),
                    onCopy = { onCopy("%.2f mmHg".format(state.calculatedP2), "P2") }
                )
            } else if (state.ccMode == 1 && state.calculatedT2C != null) {
                ResultItemRow(
                    label = "Reduced Boiling Point T₂",
                    value = "%.1f °C (%.1f K)".format(state.calculatedT2C, state.calculatedT2K),
                    onCopy = { onCopy("%.1f °C".format(state.calculatedT2C), "T2") }
                )
            }

            HorizontalDivider(color = TextDark.copy(alpha = 0.2f))

            Text(
                text = state.ccExplanation,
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
