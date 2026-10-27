package com.example.ui.calculators.pka

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.ShareAction
import com.example.ui.dashboard.LocalDashboardViewModel
import com.example.ui.theme.OutlineColor
import java.util.Locale

// Dark slate palette with vibrant cyan and emerald accents
private val SlateDark = Color(0xFF0F172A)
private val SlateCard = Color(0xFF1E293B)
private val SlateSurface = Color(0xFF334155)
private val AccentCyan = Color(0xFF06B6D4)
private val AccentEmerald = Color(0xFF10B981)
private val AccentBlue = Color(0xFF38BDF8)
private val AccentAmber = Color(0xFFFBBF24)
private val AccentRose = Color(0xFFF43F5E)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PKaCalculatorScreen(
    viewModel: PKaViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val selectedMethod by viewModel.selectedMethod.collectAsStateWithLifecycle()
    val temperatureC by viewModel.temperatureC.collectAsStateWithLifecycle()
    val activeError by viewModel.activeError.collectAsStateWithLifecycle()

    val dashboardViewModel = LocalDashboardViewModel.current
    val favorites by dashboardViewModel.favorites.collectAsStateWithLifecycle()
    val isFavorite = favorites.contains("pka")

    var isExplanationExpanded by remember { mutableStateOf(true) }

    // Collect results
    val directPHResult by viewModel.directPHResult.collectAsStateWithLifecycle()
    val titrationResult by viewModel.titrationResult.collectAsStateWithLifecycle()
    val uvvisResult by viewModel.uvvisResult.collectAsStateWithLifecycle()
    val conductResult by viewModel.conductResult.collectAsStateWithLifecycle()
    val thermoResult by viewModel.thermoResult.collectAsStateWithLifecycle()
    val subMode by viewModel.potentiometricSubMode.collectAsStateWithLifecycle()

    // Determine currently displayed pKa and Ka for quick copy/share
    val currentPkaKa: Pair<Double?, Double?> = when (selectedMethod) {
        PKaMethod.POTENTIOMETRIC -> {
            if (subMode == PotentiometricSubMode.DIRECT_EQUILIBRIUM) {
                Pair(directPHResult?.pKa, directPHResult?.Ka)
            } else {
                Pair(titrationResult?.pKa, titrationResult?.Ka)
            }
        }
        PKaMethod.SPECTROPHOTOMETRIC -> Pair(uvvisResult?.pKa, uvvisResult?.Ka)
        PKaMethod.CONDUCTOMETRIC -> Pair(conductResult?.pKa, conductResult?.Ka)
        PKaMethod.THERMODYNAMIC -> Pair(thermoResult?.pKa, thermoResult?.Ka)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "pKa Determination Suite",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            "Experimental & Theoretical pKa / pKb",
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
                    val shareSummary = buildString {
                        appendLine("LabCalc Pro: pKa Determination Suite")
                        appendLine("Method: ${selectedMethod.title}")
                        appendLine("Temperature: $temperatureC °C")
                        currentPkaKa.first?.let { pKa ->
                            appendLine("Calculated pKa: ${String.format("%.3f", pKa)}")
                        }
                        currentPkaKa.second?.let { Ka ->
                            appendLine("Calculated Ka: ${PKaDeterminationEngine.formatScientific(Ka)}")
                        }
                    }
                    ShareAction(text = shareSummary)
                    IconButton(onClick = { dashboardViewModel.toggleFavorite("pka") }) {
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Method Tab Selector
            item {
                MethodSegmentedTabs(
                    selectedMethod = selectedMethod,
                    onMethodSelected = { viewModel.selectMethod(it) }
                )
            }

            // Temperature Controller Bar
            item {
                TemperatureBar(
                    temperatureC = temperatureC,
                    onTempChanged = { viewModel.onTemperatureChanged(it) }
                )
            }

            // Active Error Banner if any
            if (activeError != null) {
                item {
                    ErrorBanner(message = activeError ?: "")
                }
            }

            // Method-Specific Input Cards & Quick Presets
            item {
                when (selectedMethod) {
                    PKaMethod.POTENTIOMETRIC -> PotentiometricSection(viewModel = viewModel)
                    PKaMethod.SPECTROPHOTOMETRIC -> UVVisSection(viewModel = viewModel)
                    PKaMethod.CONDUCTOMETRIC -> ConductometricSection(viewModel = viewModel)
                    PKaMethod.THERMODYNAMIC -> ThermodynamicSection(viewModel = viewModel)
                }
            }

            // Primary Output Banner (Dark Slate Card with Cyan & Emerald Highlights)
            item {
                when (selectedMethod) {
                    PKaMethod.POTENTIOMETRIC -> {
                        if (subMode == PotentiometricSubMode.DIRECT_EQUILIBRIUM) {
                            directPHResult?.let { res ->
                                MethodResultCard(
                                    title = "Equilibrium Results (Direct pH)",
                                    pKa = res.pKa,
                                    Ka = res.Ka,
                                    pKb = res.pKb,
                                    extraMetrics = listOf(
                                        "Ionization Degree (α)" to "${String.format(Locale.US, "%.2f", res.ionizationDegreePct)} %",
                                        "[H⁺] Equilibrium" to "${PKaDeterminationEngine.formatScientific(res.hConc)} M",
                                        "pKw (at T)" to String.format(Locale.US, "%.2f", res.pKw)
                                    )
                                )
                            }
                        } else {
                            titrationResult?.let { res ->
                                MethodResultCard(
                                    title = "Titration Half-Point Results",
                                    pKa = res.pKa,
                                    Ka = res.Ka,
                                    pKb = res.pKb,
                                    extraMetrics = listOf(
                                        "V (half-neutralization)" to "${String.format(Locale.US, "%.2f", res.halfVolume)} mL",
                                        "Equilibrium Condition" to "[HA] = [A⁻]",
                                        "pKw (at T)" to String.format(Locale.US, "%.2f", res.pKw)
                                    )
                                )
                            }
                        }
                    }
                    PKaMethod.SPECTROPHOTOMETRIC -> {
                        uvvisResult?.let { res ->
                            MethodResultCard(
                                title = "UV-Vis Spectrophotometric Results",
                                pKa = res.pKa,
                                Ka = res.Ka,
                                pKb = res.pKb,
                                extraMetrics = listOf(
                                    "Deprotonated Fraction (α)" to "${String.format(Locale.US, "%.2f", res.alphaPct)} %",
                                    "log₁₀([A⁻]/[HA])" to String.format(Locale.US, "%.3f", res.logRatio),
                                    "pKw (at T)" to String.format(Locale.US, "%.2f", res.pKw)
                                )
                            )
                        }
                    }
                    PKaMethod.CONDUCTOMETRIC -> {
                        conductResult?.let { res ->
                            MethodResultCard(
                                title = "Conductometric (Ostwald Law) Results",
                                pKa = res.pKa,
                                Ka = res.Ka,
                                pKb = res.pKb,
                                extraMetrics = listOf(
                                    "Degree of Dissociation (α)" to "${String.format(Locale.US, "%.4f", res.alpha)} (${String.format(Locale.US, "%.2f", res.dissociationPercent)}%)",
                                    "Molar Ratio Λm / Λ₀" to String.format(Locale.US, "%.4f", res.alpha),
                                    "pKw (at T)" to String.format(Locale.US, "%.2f", res.pKw)
                                )
                            )
                        }
                    }
                    PKaMethod.THERMODYNAMIC -> {
                        thermoResult?.let { res ->
                            MethodResultCard(
                                title = "Thermodynamic Equilibrium Results",
                                pKa = res.pKa,
                                Ka = res.Ka,
                                pKb = res.pKb,
                                extraMetrics = listOf(
                                    "Temperature (Kelvin)" to "${String.format(Locale.US, "%.2f", res.tKelvin)} K",
                                    "ΔG° Equation" to "ΔG° = -RT ln Ka",
                                    "pKw (at T)" to String.format(Locale.US, "%.2f", res.pKw)
                                )
                            )
                        }
                    }
                }
            }

            // Collapsible Explanation & Formula Drawer
            item {
                CollapsibleExplanationCard(
                    isExpanded = isExplanationExpanded,
                    onToggle = { isExplanationExpanded = !isExplanationExpanded },
                    method = selectedMethod,
                    subMode = subMode
                )
            }

            // Reference Literature Benchmarks
            item {
                ReferencePresetsCard(
                    onSelectPreset = { preset ->
                        Toast.makeText(context, "Selected ${preset.name} (Lit. pKa ${preset.expectedPka})", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
    }
}

// -------------------------------------------------------------
// Component: Tab Bar
// -------------------------------------------------------------
@Composable
private fun MethodSegmentedTabs(
    selectedMethod: PKaMethod,
    onMethodSelected: (PKaMethod) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            PKaMethod.values().forEach { method ->
                val isSelected = selectedMethod == method
                Surface(
                    onClick = { onMethodSelected(method) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) SlateDark else Color.Transparent,
                    contentColor = if (isSelected) AccentCyan else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = method.iconLabel, fontSize = 16.sp)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = method.name.substring(0, 4),
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// Component: Temperature Bar
// -------------------------------------------------------------
@Composable
private fun TemperatureBar(
    temperatureC: String,
    onTempChanged: (String) -> Unit
) {
    val tempNum = temperatureC.trim().replace(',', '.').toDoubleOrNull() ?: 25.0
    val (_, pKw) = PKaDeterminationEngine.getKwAtTemperature(tempNum)

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SlateCard,
        border = BorderStroke(1.dp, SlateSurface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Thermostat,
                    contentDescription = null,
                    tint = AccentCyan,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "Cell Temperature:",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = temperatureC,
                    onValueChange = onTempChanged,
                    modifier = Modifier.width(68.dp),
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, color = Color.White),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                Spacer(Modifier.width(4.dp))
                Text("°C", color = Color(0xFF94A3B8), fontSize = 12.sp)
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = SlateSurface
                ) {
                    Text(
                        text = String.format(Locale.US, "pKw=%.2f", pKw),
                        fontSize = 10.sp,
                        color = AccentEmerald,
                        modifier = Modifier
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                            .testTag("pka_temperature_pkw_badge")
                    )
                }
            }
        }
    }
}

// -------------------------------------------------------------
// Error Banner
// -------------------------------------------------------------
@Composable
private fun ErrorBanner(message: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = AccentRose.copy(alpha = 0.15f),
        border = BorderStroke(1.dp, AccentRose.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Warning, contentDescription = null, tint = AccentRose, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(message, color = AccentRose, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        }
    }
}

// -------------------------------------------------------------
// Tab 1: Potentiometric / pH Section
// -------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PotentiometricSection(viewModel: PKaViewModel) {
    val subMode by viewModel.potentiometricSubMode.collectAsStateWithLifecycle()
    val directConc by viewModel.directConc.collectAsStateWithLifecycle()
    val directConcUnit by viewModel.directConcUnit.collectAsStateWithLifecycle()
    val directPH by viewModel.directPH.collectAsStateWithLifecycle()
    val vEquiv by viewModel.vEquiv.collectAsStateWithLifecycle()
    val halfVPH by viewModel.halfVPH.collectAsStateWithLifecycle()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Sub-mode pills: Direct vs Titration Half-Point
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = subMode == PotentiometricSubMode.DIRECT_EQUILIBRIUM,
                onClick = {
                    viewModel.potentiometricSubMode.value = PotentiometricSubMode.DIRECT_EQUILIBRIUM
                    viewModel.recalculate()
                },
                label = { Text("Direct pH & C₀ Method") },
                leadingIcon = { Icon(Icons.Default.Science, contentDescription = null) },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = subMode == PotentiometricSubMode.TITRATION_HALF_POINT,
                onClick = {
                    viewModel.potentiometricSubMode.value = PotentiometricSubMode.TITRATION_HALF_POINT
                    viewModel.recalculate()
                },
                label = { Text("Titration Half-Point") },
                leadingIcon = { Icon(Icons.Default.Timeline, contentDescription = null) },
                modifier = Modifier.weight(1f)
            )
        }

        if (subMode == PotentiometricSubMode.DIRECT_EQUILIBRIUM) {
            // Quick Presets
            Text(
                "Standard Acid Benchmark Presets:",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    PresetChip(label = "Acetic Acid (0.1M, pH 2.88)") {
                        viewModel.applyDirectPreset(0.1, 2.88)
                    }
                }
                item {
                    PresetChip(label = "Formic Acid (0.1M, pH 2.38)") {
                        viewModel.applyDirectPreset(0.1, 2.38)
                    }
                }
                item {
                    PresetChip(label = "Benzoic Acid (0.01M, pH 3.10)") {
                        viewModel.applyDirectPreset(0.01, 3.10)
                    }
                }
            }

            // Concentration input + Unit
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = directConc,
                    onValueChange = {
                        viewModel.directConc.value = it
                        viewModel.recalculate()
                    },
                    label = { Text("Initial Concentration (C₀)") },
                    placeholder = { Text("0.1") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )

                var unitExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = unitExpanded,
                    onExpandedChange = { unitExpanded = it },
                    modifier = Modifier.width(90.dp)
                ) {
                    OutlinedTextField(
                        value = directConcUnit.label,
                        onValueChange = {},
                        readOnly = true,
                        shape = RoundedCornerShape(12.dp),
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitExpanded) },
                        modifier = Modifier.menuAnchor()
                    )
                    ExposedDropdownMenu(
                        expanded = unitExpanded,
                        onDismissRequest = { unitExpanded = false }
                    ) {
                        PKaConcUnit.values().forEach { unit ->
                            DropdownMenuItem(
                                text = { Text(unit.label) },
                                onClick = {
                                    viewModel.directConcUnit.value = unit
                                    viewModel.recalculate()
                                    unitExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            // Measured pH
            OutlinedTextField(
                value = directPH,
                onValueChange = {
                    viewModel.directPH.value = it
                    viewModel.recalculate()
                },
                label = { Text("Measured Solution pH") },
                placeholder = { Text("e.g. 2.88") },
                supportingText = { Text("Formula: Ka = [H⁺]² / (C₀ - [H⁺])") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            // Titration Half-Point mode
            Text(
                "Titration Benchmark Presets:",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    PresetChip(label = "Acetic Acid Titration (Veq=20mL, pH=4.76)") {
                        viewModel.vEquiv.value = "20.0"
                        viewModel.halfVPH.value = "4.76"
                        viewModel.recalculate()
                    }
                }
                item {
                    PresetChip(label = "Aspirin Titration (Veq=15mL, pH=3.49)") {
                        viewModel.vEquiv.value = "15.0"
                        viewModel.halfVPH.value = "3.49"
                        viewModel.recalculate()
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = vEquiv,
                    onValueChange = {
                        viewModel.vEquiv.value = it
                        viewModel.recalculate()
                    },
                    label = { Text("Equivalence Volume (Veq)") },
                    placeholder = { Text("20.0") },
                    supportingText = { Text("in mL") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )

                OutlinedTextField(
                    value = halfVPH,
                    onValueChange = {
                        viewModel.halfVPH.value = it
                        viewModel.recalculate()
                    },
                    label = { Text("pH at Veq / 2") },
                    placeholder = { Text("4.76") },
                    supportingText = { Text("pKa = pH_half") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

// -------------------------------------------------------------
// Tab 2: UV-Vis Spectrophotometric Section
// -------------------------------------------------------------
@Composable
private fun UVVisSection(viewModel: PKaViewModel) {
    val uvvisPH by viewModel.uvvisPH.collectAsStateWithLifecycle()
    val aHA by viewModel.uvvisAbsHA.collectAsStateWithLifecycle()
    val aAminus by viewModel.uvvisAbsAminus.collectAsStateWithLifecycle()
    val aInter by viewModel.uvvisAbsIntermediate.collectAsStateWithLifecycle()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "UV-Vis Experimental Presets:",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item {
                PresetChip(label = "4-Nitrophenol (pH 7.0, A=0.420)") {
                    viewModel.applyUVVisPreset(7.00, 0.020, 0.850, 0.420)
                }
            }
            item {
                PresetChip(label = "Phenol Red (pH 7.80, A=0.650)") {
                    viewModel.applyUVVisPreset(7.80, 0.050, 1.200, 0.650)
                }
            }
            item {
                PresetChip(label = "Bromothymol Blue (pH 7.0, A=0.615)") {
                    viewModel.applyUVVisPreset(7.00, 0.080, 1.150, 0.615)
                }
            }
        }

        OutlinedTextField(
            value = uvvisPH,
            onValueChange = {
                viewModel.uvvisPH.value = it
                viewModel.recalculate()
            },
            label = { Text("Intermediate Buffer pH") },
            placeholder = { Text("7.00") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = aHA,
                onValueChange = {
                    viewModel.uvvisAbsHA.value = it
                    viewModel.recalculate()
                },
                label = { Text("A_HA (Pure un-ionized)") },
                placeholder = { Text("0.020") },
                supportingText = { Text("Low pH") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )

            OutlinedTextField(
                value = aAminus,
                onValueChange = {
                    viewModel.uvvisAbsAminus.value = it
                    viewModel.recalculate()
                },
                label = { Text("A_A⁻ (Pure ionized)") },
                placeholder = { Text("0.850") },
                supportingText = { Text("High pH") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
        }

        OutlinedTextField(
            value = aInter,
            onValueChange = {
                viewModel.uvvisAbsIntermediate.value = it
                viewModel.recalculate()
            },
            label = { Text("A (Measured Intermediate Absorbance)") },
            placeholder = { Text("0.420") },
            supportingText = { Text("Must lie strictly between A_HA and A_A⁻") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// -------------------------------------------------------------
// Tab 3: Conductometric Section
// -------------------------------------------------------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConductometricSection(viewModel: PKaViewModel) {
    val conc by viewModel.conductConc.collectAsStateWithLifecycle()
    val concUnit by viewModel.conductConcUnit.collectAsStateWithLifecycle()
    val lm by viewModel.conductLambdaM.collectAsStateWithLifecycle()
    val l0 by viewModel.conductLambda0.collectAsStateWithLifecycle()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "Conductometry Presets (Ostwald Dilution Law):",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item {
                PresetChip(label = "Acetic Acid 0.01M (Λm=16.3, Λ₀=390.6)") {
                    viewModel.applyConductivityPreset(0.01, 16.3, 390.6)
                }
            }
            item {
                PresetChip(label = "Chloroacetic Acid 0.01M (Λm=120.5, Λ₀=388.5)") {
                    viewModel.applyConductivityPreset(0.01, 120.5, 388.5)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = conc,
                onValueChange = {
                    viewModel.conductConc.value = it
                    viewModel.recalculate()
                },
                label = { Text("Molar Concentration (C)") },
                placeholder = { Text("0.01") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )

            var unitExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = unitExpanded,
                onExpandedChange = { unitExpanded = it },
                modifier = Modifier.width(90.dp)
            ) {
                OutlinedTextField(
                    value = concUnit.label,
                    onValueChange = {},
                    readOnly = true,
                    shape = RoundedCornerShape(12.dp),
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitExpanded) },
                    modifier = Modifier.menuAnchor()
                )
                ExposedDropdownMenu(
                    expanded = unitExpanded,
                    onDismissRequest = { unitExpanded = false }
                ) {
                    PKaConcUnit.values().forEach { unit ->
                        DropdownMenuItem(
                            text = { Text(unit.label) },
                            onClick = {
                                viewModel.conductConcUnit.value = unit
                                viewModel.recalculate()
                                unitExpanded = false
                            }
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = lm,
                onValueChange = {
                    viewModel.conductLambdaM.value = it
                    viewModel.recalculate()
                },
                label = { Text("Molar Cond. (Λm)") },
                placeholder = { Text("16.3") },
                supportingText = { Text("S·cm²/mol") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )

            OutlinedTextField(
                value = l0,
                onValueChange = {
                    viewModel.conductLambda0.value = it
                    viewModel.recalculate()
                },
                label = { Text("Limiting Cond. (Λ₀)") },
                placeholder = { Text("390.6") },
                supportingText = { Text("S·cm²/mol") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

// -------------------------------------------------------------
// Tab 4: Thermodynamic Section
// -------------------------------------------------------------
@Composable
private fun ThermodynamicSection(viewModel: PKaViewModel) {
    val deltaG by viewModel.thermoDeltaG.collectAsStateWithLifecycle()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "Standard Gibbs Free Energy Presets (25°C):",
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item {
                PresetChip(label = "Acetic Acid (ΔG°=27.15 kJ/mol)") {
                    viewModel.applyThermodynamicPreset(27.15, 25.0)
                }
            }
            item {
                PresetChip(label = "Formic Acid (ΔG°=21.41 kJ/mol)") {
                    viewModel.applyThermodynamicPreset(21.41, 25.0)
                }
            }
            item {
                PresetChip(label = "Benzoic Acid (ΔG°=23.97 kJ/mol)") {
                    viewModel.applyThermodynamicPreset(23.97, 25.0)
                }
            }
            item {
                PresetChip(label = "Phenol (ΔG°=56.80 kJ/mol)") {
                    viewModel.applyThermodynamicPreset(56.80, 25.0)
                }
            }
        }

        OutlinedTextField(
            value = deltaG,
            onValueChange = {
                viewModel.thermoDeltaG.value = it
                viewModel.recalculate()
            },
            label = { Text("Standard Gibbs Free Energy Change (ΔG°)") },
            placeholder = { Text("27.15") },
            supportingText = { Text("in kJ/mol (Formula: pKa = ΔG° / (2.303·R·T))") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

// -------------------------------------------------------------
// Master Output Card: Dark Slate Card with Cyan & Emerald
// -------------------------------------------------------------
@Composable
private fun MethodResultCard(
    title: String,
    pKa: Double,
    Ka: Double,
    pKb: Double,
    extraMetrics: List<Pair<String, String>>
) {
    val context = LocalContext.current

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SlateCard,
        border = BorderStroke(1.5.dp, AccentCyan.copy(alpha = 0.4f)),
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title.uppercase(),
                    color = AccentCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                IconButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val text = "pKa = ${String.format(Locale.US, "%.3f", pKa)}, Ka = ${PKaDeterminationEngine.formatScientific(Ka)}, pKb = ${String.format(Locale.US, "%.3f", pKb)}"
                        val clip = ClipData.newPlainText("pKa Output", text)
                        clipboard.setPrimaryClip(clip)
                        Toast.makeText(context, "Copied pKa results to clipboard", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        Icons.Default.ContentCopy,
                        contentDescription = "Copy",
                        tint = AccentCyan,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Primary pKa & Ka Highlights
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // pKa box
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SlateDark,
                    border = BorderStroke(1.dp, AccentEmerald.copy(alpha = 0.3f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Calculated pKa", color = Color(0xFF94A3B8), fontSize = 11.sp, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = String.format(Locale.US, "%.3f", pKa),
                            color = AccentEmerald,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Ka box
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SlateDark,
                    border = BorderStroke(1.dp, AccentCyan.copy(alpha = 0.3f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Equilibrium Ka", color = Color(0xFF94A3B8), fontSize = 11.sp, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = PKaDeterminationEngine.formatScientific(Ka),
                            color = AccentCyan,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Conjugate pKb Box
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = SlateSurface.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Conjugate Base pKb (pKw - pKa):", color = Color(0xFFE2E8F0), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    Text(
                        String.format(Locale.US, "%.3f", pKb),
                        color = AccentBlue,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Extra metrics grid
            if (extraMetrics.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    extraMetrics.forEach { (lbl, valStr) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(lbl, color = Color(0xFF94A3B8), fontSize = 11.sp)
                            Text(valStr, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// Collapsible Explanation & Formula Card
// -------------------------------------------------------------
@Composable
private fun CollapsibleExplanationCard(
    isExpanded: Boolean,
    onToggle: () -> Unit,
    method: PKaMethod,
    subMode: PotentiometricSubMode
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggle() }
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.MenuBook,
                        contentDescription = null,
                        tint = AccentCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Explanation & Formula Breakdown",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse" else "Expand"
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(8.dp))

                    val explanationText = when (method) {
                        PKaMethod.POTENTIOMETRIC -> {
                            if (subMode == PotentiometricSubMode.DIRECT_EQUILIBRIUM) {
                                """
                                • Reaction: HA(aq) ⇌ H⁺(aq) + A⁻(aq)
                                • [H⁺] = 10^(-pH)
                                • Equilibrium expression: Ka = [H⁺][A⁻] / [HA] = [H⁺]² / (C₀ - [H⁺])
                                • pKa = -log₁₀(Ka)
                                • Ionization degree: α = ([H⁺] / C₀) × 100%
                                • Valid for weak monoprotic acids where [H⁺] < C₀.
                                """.trimIndent()
                            } else {
                                """
                                • Titration Half-Neutralization Method:
                                • Titrating weak acid HA with strong base (e.g., NaOH).
                                • At V = Veq / 2, exactly 50% of HA is converted to A⁻.
                                • Henderson-Hasselbalch: pH = pKa + log₁₀([A⁻] / [HA])
                                • Since [A⁻] = [HA], log₁₀(1) = 0 ⟹ pH = pKa
                                • Ka = 10^(-pKa)
                                """.trimIndent()
                            }
                        }
                        PKaMethod.SPECTROPHOTOMETRIC -> {
                            """
                            • UV-Vis Spectrophotometric (Spectroscopic) Determination:
                            • Absorbing species: un-ionized HA and deprotonated A⁻ have distinct molar absorptivities.
                            • At any intermediate buffer pH:
                               A = A_HA × (1 - α) + A_A⁻ × α
                            • Derived relation:
                               [A⁻] / [HA] = (A - A_HA) / (A_A⁻ - A)
                            • Hence:
                               pKa = pH - log₁₀((A - A_HA) / (A_A⁻ - A))
                            • Condition: Intermediate absorbance A must lie strictly between A_HA and A_A⁻.
                            """.trimIndent()
                        }
                        PKaMethod.CONDUCTOMETRIC -> {
                            """
                            • Conductometric Determination (Ostwald's Dilution Law):
                            • Molar conductivity: Λm = κ / C
                            • Degree of dissociation: α = Λm / Λ₀
                               where Λ₀ is the limiting molar conductivity at infinite dilution.
                            • Dissociation equilibrium:
                               Ka = (C × α²) / (1 - α)
                            • pKa = -log₁₀(Ka)
                            • Highly sensitive for weak electrolytes in dilute aqueous solutions.
                            """.trimIndent()
                        }
                        PKaMethod.THERMODYNAMIC -> {
                            """
                            • Standard Gibbs Free Energy Method:
                            • Thermodynamic relation: ΔG° = -R × T × ln(Ka)
                            • Converting natural log to base-10 log:
                               ΔG° = 2.302585 × R × T × pKa
                            • Solving for pKa:
                               pKa = ΔG° / (2.302585 × R × T)
                            • Gas Constant R = 8.314462 × 10⁻³ kJ/(mol·K)
                            • T(Kelvin) = T(°C) + 273.15
                            """.trimIndent()
                        }
                    }

                    Text(
                        text = explanationText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

// -------------------------------------------------------------
// Reference Presets Drawer
// -------------------------------------------------------------
@Composable
private fun ReferencePresetsCard(
    onSelectPreset: (PKaPreset) -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Text(
                "Literature Reference pKa Values (25°C)",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(PKA_REFERENCE_PRESETS) { item ->
                    Surface(
                        onClick = { onSelectPreset(item) },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(item.name, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(item.formula, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "pKa ${item.expectedPka}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AccentCyan
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------
// Utility Chip
// -------------------------------------------------------------
@Composable
private fun PresetChip(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}
