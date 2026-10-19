package com.example.ui.calculators.physical.spectro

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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.calculators.physical.kinetics.ResultItemRow
import com.example.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BeerLambertScreen(
    viewModel: BeerLambertViewModel,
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
                            text = "Beer-Lambert & Spectrophotometry",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Absorbance, Transmittance (%T) & Concentration",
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Solve Target Chips
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Variable to Solve (A = ε · b · c)",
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
                        BeerLambertSolveTarget.entries.forEach { target ->
                            FilterChip(
                                selected = state.solveTarget == target,
                                onClick = { viewModel.setSolveTarget(target) },
                                label = { Text(target.label) }
                            )
                        }
                    }
                }
            }

            // Chromophore Presets
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Standard Chromophore / Analyte Presets",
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
                    COMMON_CHROMOPHORES.forEachIndexed { idx, chromo ->
                        SuggestionChip(
                            onClick = { viewModel.selectChromophore(idx) },
                            label = { Text("${chromo.name} (${chromo.wavelength})") }
                        )
                    }
                }
            }

            // Dual Absorbance / Transmittance Synced Inputs
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "Optical Measurements",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    if (state.solveTarget != BeerLambertSolveTarget.ABSORBANCE) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = state.absorbanceText,
                                onValueChange = viewModel::onAbsorbanceChanged,
                                label = { Text("Absorbance (A)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = state.transmittancePctText,
                                onValueChange = viewModel::onTransmittancePctChanged,
                                label = { Text("Transmittance (%T)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (state.solveTarget != BeerLambertSolveTarget.EPSILON) {
                            OutlinedTextField(
                                value = state.epsilonText,
                                onValueChange = viewModel::onEpsilonChanged,
                                label = { Text("ε (M⁻¹·cm⁻¹)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1.2f),
                                singleLine = true
                            )
                        }
                        if (state.solveTarget != BeerLambertSolveTarget.PATH_LENGTH) {
                            OutlinedTextField(
                                value = state.pathLengthCmText,
                                onValueChange = viewModel::onPathLengthChanged,
                                label = { Text("Path Length b (cm)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(0.8f),
                                singleLine = true
                            )
                        }
                    }

                    if (state.solveTarget != BeerLambertSolveTarget.CONCENTRATION) {
                        OutlinedTextField(
                            value = state.concentrationText,
                            onValueChange = viewModel::onConcentrationChanged,
                            label = { Text("Concentration c (M or mol/L)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                    }
                }
            }

            // Results & Dynamic Linear Range Assessment Card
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
                            text = "Spectrophotometric Analysis",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Icon(Icons.Default.LightMode, contentDescription = null, tint = PrimaryPurple)
                    }

                    if (state.solvedValue != null) {
                        when (state.solveTarget) {
                            BeerLambertSolveTarget.ABSORBANCE -> {
                                ResultItemRow(
                                    label = "Calculated Absorbance (A)",
                                    value = "%.4f".format(state.calculatedAbsorbance),
                                    onCopy = {
                                        copyToClipboard(context, "%.4f".format(state.calculatedAbsorbance), "Absorbance")
                                        scope.launch { snackbarHostState.showSnackbar("Absorbance copied") }
                                    }
                                )
                                ResultItemRow(
                                    label = "Transmittance (%T)",
                                    value = "%.2f%%".format(state.calculatedTransmittancePct),
                                    onCopy = {
                                        copyToClipboard(context, "%.2f%%".format(state.calculatedTransmittancePct), "%T")
                                        scope.launch { snackbarHostState.showSnackbar("%T copied") }
                                    }
                                )
                            }
                            BeerLambertSolveTarget.CONCENTRATION -> {
                                ResultItemRow(
                                    label = "Concentration (Molar)",
                                    value = "%.4e M".format(state.concentrationMolar),
                                    onCopy = {
                                        copyToClipboard(context, "%.4e M".format(state.concentrationMolar), "Concentration")
                                        scope.launch { snackbarHostState.showSnackbar("Concentration copied") }
                                    }
                                )
                                ResultItemRow(
                                    label = "Concentration (mM & µM)",
                                    value = "%.4f mM (%.2f µM)".format(state.concentrationMillimolar, state.concentrationMicromolar),
                                    onCopy = {
                                        copyToClipboard(context, "%.4f mM".format(state.concentrationMillimolar), "mM")
                                        scope.launch { snackbarHostState.showSnackbar("mM copied") }
                                    }
                                )
                            }
                            BeerLambertSolveTarget.EPSILON -> {
                                ResultItemRow(
                                    label = "Molar Absorptivity (ε)",
                                    value = "%.1f M⁻¹·cm⁻¹".format(state.solvedValue),
                                    onCopy = {
                                        copyToClipboard(context, "%.1f".format(state.solvedValue), "ε")
                                        scope.launch { snackbarHostState.showSnackbar("ε copied") }
                                    }
                                )
                            }
                            BeerLambertSolveTarget.PATH_LENGTH -> {
                                ResultItemRow(
                                    label = "Cuvette Path Length (b)",
                                    value = "%.4f cm (%.2f mm)".format(state.solvedValue, (state.solvedValue ?: 0.0) * 10.0),
                                    onCopy = {
                                        copyToClipboard(context, "%.4f cm".format(state.solvedValue), "Path Length")
                                        scope.launch { snackbarHostState.showSnackbar("Path length copied") }
                                    }
                                )
                            }
                        }
                    }

                    // Linear range status banner
                    if (state.linearRangeStatus.isNotBlank()) {
                        Surface(
                            color = Color(state.linearRangeColorHex).copy(alpha = 0.12f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = state.linearRangeStatus,
                                color = Color(state.linearRangeColorHex),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = TextDark.copy(alpha = 0.15f))

                    Text(
                        text = state.explanation,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = TextDark.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String, label: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText(label, text)
    clipboard.setPrimaryClip(clip)
}
