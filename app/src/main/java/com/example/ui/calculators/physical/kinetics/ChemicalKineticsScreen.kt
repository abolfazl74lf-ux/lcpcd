package com.example.ui.calculators.physical.kinetics

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChemicalKineticsScreen(
    viewModel: ChemicalKineticsViewModel,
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
                            text = "Chemical Kinetics & Arrhenius",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Activation Energy, Rate Laws & Half-Life",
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
                        scope.launch {
                            snackbarHostState.showSnackbar("Values reset to default")
                        }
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
            // Tab Selector
            PrimaryTabRow(
                selectedTabIndex = state.selectedTab,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(
                    selected = state.selectedTab == 0,
                    onClick = { viewModel.setSelectedTab(0) },
                    text = { Text("Arrhenius & Ea", fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Default.Speed, contentDescription = null) }
                )
                Tab(
                    selected = state.selectedTab == 1,
                    onClick = { viewModel.setSelectedTab(1) },
                    text = { Text("Rate Laws & Half-Life", fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Default.Timeline, contentDescription = null) }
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
                    ArrheniusContent(
                        state = state,
                        viewModel = viewModel,
                        onCopy = { text, label ->
                            copyToClipboard(context, text, label)
                            scope.launch { snackbarHostState.showSnackbar("$label copied") }
                        }
                    )
                } else {
                    RateLawsContent(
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
private fun ArrheniusContent(
    state: ChemicalKineticsUiState,
    viewModel: ChemicalKineticsViewModel,
    onCopy: (String, String) -> Unit
) {
    // Mode Switcher Card
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Calculation Mode",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.arrheniusMode == ArrheniusMode.CALCULATE_EA,
                    onClick = { viewModel.setArrheniusMode(ArrheniusMode.CALCULATE_EA) },
                    label = { Text("Calculate Ea from (k₁, T₁) & (k₂, T₂)") },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = state.arrheniusMode == ArrheniusMode.PREDICT_K2,
                    onClick = { viewModel.setArrheniusMode(ArrheniusMode.PREDICT_K2) },
                    label = { Text("Predict k₂ at T₂ using known Ea") },
                    modifier = Modifier.weight(1f)
                )
            }

            // Temperature Unit Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Temperature Unit:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TempUnit.entries.forEach { unit ->
                        ElevatedFilterChip(
                            selected = state.tempUnit == unit,
                            onClick = { viewModel.setTempUnit(unit) },
                            label = { Text(unit.label) }
                        )
                    }
                }
            }
        }
    }

    // Reaction Presets Scrollable Row
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Common Reaction Presets",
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
                onClick = {
                    viewModel.loadArrheniusPreset("Cyclopropane isomerization", 272.0, 1.5e15, 470.0, 1.1e-4, 500.0)
                },
                label = { Text("Cyclopropane → Propene (Ea: 272 kJ/mol)") }
            )
            SuggestionChip(
                onClick = {
                    viewModel.loadArrheniusPreset("N2O5 Decomposition", 103.0, 4.3e13, 25.0, 3.46e-5, 45.0)
                },
                label = { Text("N₂O₅ Decomposition (Ea: 103 kJ/mol)") }
            )
            SuggestionChip(
                onClick = {
                    viewModel.loadArrheniusPreset("Sucrose Hydrolysis", 108.0, null, 25.0, 1.2e-4, 35.0)
                },
                label = { Text("Sucrose Inversion (Ea: 108 kJ/mol)") }
            )
            SuggestionChip(
                onClick = {
                    viewModel.loadArrheniusPreset("Catalase H2O2", 29.0, null, 20.0, 3.5e7, 37.0)
                },
                label = { Text("Catalase H₂O₂ (Ea: 29 kJ/mol)") }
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
                text = "Reaction Conditions",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            // State 1: T1 & k1
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = state.t1Text,
                    onValueChange = viewModel::onT1Changed,
                    label = { Text("Temp T₁ (${state.tempUnit.label})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = state.k1Text,
                    onValueChange = viewModel::onK1Changed,
                    label = { Text("Rate Const k₁") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            // State 2: T2 & (k2 or Ea)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = state.t2Text,
                    onValueChange = viewModel::onT2Changed,
                    label = { Text("Temp T₂ (${state.tempUnit.label})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )

                if (state.arrheniusMode == ArrheniusMode.CALCULATE_EA) {
                    OutlinedTextField(
                        value = state.k2Text,
                        onValueChange = viewModel::onK2Changed,
                        label = { Text("Rate Const k₂") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                } else {
                    OutlinedTextField(
                        value = state.eaInputText,
                        onValueChange = viewModel::onEaInputChanged,
                        label = { Text("Activation Ea (kJ/mol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
            }
        }
    }

    // Results Card
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Arrhenius Output",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Icon(Icons.Default.Speed, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }

            if (state.arrheniusMode == ArrheniusMode.CALCULATE_EA && state.calculatedEaKj != null) {
                ResultItemRow(
                    label = "Activation Energy (Ea)",
                    value = "%.2f kJ/mol (%.0f J/mol)".format(state.calculatedEaKj, state.calculatedEaJ),
                    onCopy = { onCopy("%.2f kJ/mol".format(state.calculatedEaKj), "Ea") }
                )
                if (state.calculatedA != null) {
                    ResultItemRow(
                        label = "Frequency Factor (A)",
                        value = "%.3e s⁻¹".format(state.calculatedA),
                        onCopy = { onCopy("%.3e".format(state.calculatedA), "Factor A") }
                    )
                }
            } else if (state.arrheniusMode == ArrheniusMode.PREDICT_K2 && state.predictedK2 != null) {
                ResultItemRow(
                    label = "Predicted Rate Constant k₂",
                    value = "%.4e".format(state.predictedK2),
                    onCopy = { onCopy("%.4e".format(state.predictedK2), "k2") }
                )
                if (state.calculatedA != null) {
                    ResultItemRow(
                        label = "Pre-Exponential Factor A",
                        value = "%.3e s⁻¹".format(state.calculatedA),
                        onCopy = { onCopy("%.3e".format(state.calculatedA), "Factor A") }
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f))

            Text(
                text = state.arrheniusExplanation,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RateLawsContent(
    state: ChemicalKineticsUiState,
    viewModel: ChemicalKineticsViewModel,
    onCopy: (String, String) -> Unit
) {
    // Reaction Order Selector
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Reaction Order",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ReactionOrder.entries.forEach { order ->
                    FilterChip(
                        selected = state.selectedOrder == order,
                        onClick = { viewModel.setSelectedOrder(order) },
                        label = { Text(order.label) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Integrated Rate Equation: ${state.selectedOrder.formula}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Rate constant k units: ${state.selectedOrder.kUnit}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
            }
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
                text = "Concentration & Time Parameters",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            OutlinedTextField(
                value = state.initialConcText,
                onValueChange = viewModel::onInitialConcChanged,
                label = { Text("Initial Concentration [A]₀ (M)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = state.rateConstantText,
                onValueChange = viewModel::onRateConstantChanged,
                label = { Text("Rate Constant k (${state.selectedOrder.kUnit})") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = state.elapsedTimeText,
                    onValueChange = viewModel::onElapsedTimeChanged,
                    label = { Text("Reaction Time t") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1.2f),
                    singleLine = true
                )

                // Time Unit Dropdown / Selector
                Column(modifier = Modifier.weight(1f)) {
                    Text("Time Unit", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(4.dp))
                    var expanded by remember { mutableStateOf(false) }
                    Box {
                        OutlinedButton(
                            onClick = { expanded = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(state.timeUnit.label.split(" ")[0])
                        }
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            TimeUnit.entries.forEach { u ->
                                DropdownMenuItem(
                                    text = { Text(u.label) },
                                    onClick = {
                                        viewModel.setTimeUnit(u)
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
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
                    text = "Kinetic Analysis Output",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
                Icon(Icons.Default.Timeline, contentDescription = null, tint = PrimaryPurple)
            }

            if (state.remainingConc != null) {
                ResultItemRow(
                    label = "Remaining Concentration [A]t",
                    value = "%.4e M".format(state.remainingConc),
                    onCopy = { onCopy("%.4e M".format(state.remainingConc), "[A]t") }
                )

                if (state.percentReacted != null) {
                    ResultItemRow(
                        label = "Percent Reacted / Consumed",
                        value = "%.2f%%".format(state.percentReacted),
                        onCopy = { onCopy("%.2f%%".format(state.percentReacted), "Percent reacted") }
                    )
                }

                ResultItemRow(
                    label = "Half-Life (t₁/₂)",
                    value = state.formattedHalfLife,
                    onCopy = { onCopy(state.formattedHalfLife, "Half-Life") }
                )

                ResultItemRow(
                    label = "Time to 90% Reaction",
                    value = state.formattedTimeTo90,
                    onCopy = { onCopy(state.formattedTimeTo90, "Time to 90%") }
                )
            }

            HorizontalDivider(color = TextDark.copy(alpha = 0.15f))

            Text(
                text = state.rateLawExplanation,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = TextDark.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
fun ResultItemRow(
    label: String,
    value: String,
    onCopy: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }
        IconButton(onClick = onCopy) {
            Icon(
                imageVector = Icons.Default.ContentCopy,
                contentDescription = "Copy $label",
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

private fun copyToClipboard(context: Context, text: String, label: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText(label, text)
    clipboard.setPrimaryClip(clip)
}
