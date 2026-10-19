package com.example.ui.calculators.universalstoichiometry

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.dashboard.DashboardViewModel
import androidx.navigation.NavController
import androidx.compose.material.icons.filled.ReceiptLong
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UniversalStoichiometryScreen(
    viewModel: UniversalStoichiometryViewModel,
    dashboardViewModel: DashboardViewModel? = null,
    onBack: () -> Unit,
    importMode: Boolean = false,
    navController: NavController? = null,
    onSendToTape: ((stepLabel: String, formula: String) -> Unit)? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        viewModel.initStorage(context)
    }
    val clipboardManager = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val favorites = dashboardViewModel?.favorites?.collectAsStateWithLifecycle()?.value ?: emptySet()
    val isFavorite = favorites.contains("universal_stoichiometry")

    val sendToTapeAction = {
        val formula = when {
            state.molesText.isNotBlank() && state.molesText.toDoubleOrNull() != null -> state.molesText
            state.massText.isNotBlank() && state.massText.toDoubleOrNull() != null -> state.massText
            state.gasVolumeText.isNotBlank() && state.gasVolumeText.toDoubleOrNull() != null -> state.gasVolumeText
            else -> "1"
        }
        val label = if (state.molesText.isNotBlank()) "Stoichiometry (Moles: ${state.molesText})" else "Stoichiometry (Mass: ${state.massText} g)"
        if (navController?.previousBackStackEntry != null) {
            navController.previousBackStackEntry?.savedStateHandle?.set("importedFormula", formula)
            navController.previousBackStackEntry?.savedStateHandle?.set("importedLabel", label)
            navController.popBackStack()
        } else if (onSendToTape != null) {
            onSendToTape.invoke(label, formula)
        }
    }

    fun copyWithFeedback(text: String, label: String = "Value") {
        clipboardManager.setText(AnnotatedString(text))
        coroutineScope.launch {
            snackbarHostState.showSnackbar("Copied $label: $text", duration = SnackbarDuration.Short)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (importMode) "Stoichiometry (Tape Mode)" else "Universal Stoichiometry",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Live Omnidirectional Converter",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (importMode || onSendToTape != null) {
                        IconButton(
                            onClick = { sendToTapeAction() },
                            modifier = Modifier.testTag(if (importMode) "action_return_to_tape" else "action_send_to_tape")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ReceiptLong,
                                contentDescription = if (importMode) "Calculate & Return to Tape" else "Send to Tape",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Stoichiometry Conversion")
                                putExtra(Intent.EXTRA_TEXT, viewModel.getSummaryForSharing())
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Conversion Summary"))
                        },
                        modifier = Modifier.testTag("share_button")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Share Summary")
                    }
                    IconButton(
                        onClick = { viewModel.resetAll() },
                        modifier = Modifier.testTag("reset_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reset All")
                    }
                    dashboardViewModel?.let { dvm ->
                        IconButton(
                            onClick = { dvm.toggleFavorite("universal_stoichiometry") },
                            modifier = Modifier.testTag("favorite_button")
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                                contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                                tint = if (isFavorite) Color(0xFFFFC107) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp)
        ) {
            if (importMode || onSendToTape != null) {
                item {
                    Button(
                        onClick = { sendToTapeAction() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(if (importMode) "calculate_and_return_to_tape_button" else "button_send_to_tape"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.ReceiptLong, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (importMode) "Calculate & Return to Tape" else "Send Context to Smart Lab Tape")
                    }
                }
            }

            // 1. Substance / Formula Header Card
            item {
                SubstanceHeaderCard(
                    state = state,
                    onFormulaChanged = viewModel::onFormulaChanged,
                    onToggleManual = viewModel::onToggleManualMw,
                    onManualMwChanged = viewModel::onManualMwChanged,
                    onRecentSelected = viewModel::onRecentSelected,
                    onCopyMw = { copyWithFeedback(UniversalStoichiometryViewModel.formatValue(state.molarMass), "Molar Mass") }
                )
            }

            // 2. Mass Card
            item {
                ConverterCard(
                    title = "Mass",
                    icon = Icons.Default.Scale,
                    iconTint = Color(0xFF1E88E5),
                    subtitle = "m = n × Mw",
                    valueText = state.massText,
                    onValueChanged = viewModel::onMassChanged,
                    unitDropdown = {
                        UnitDropdownMenu(
                            currentUnitLabel = state.massUnit.label,
                            items = MassUnit.values().map { it to it.label },
                            onSelected = viewModel::onMassUnitChanged
                        )
                    },
                    onCopy = { copyWithFeedback("${state.massText} ${state.massUnit.label}", "Mass") },
                    testTag = "mass_card"
                )
            }

            // 3. Molar Quantity Card
            item {
                ConverterCard(
                    title = "Molar Amount",
                    icon = Icons.Default.Science,
                    iconTint = Color(0xFF7E57C2),
                    subtitle = "n = m / Mw",
                    valueText = state.molesText,
                    onValueChanged = viewModel::onMolesChanged,
                    unitDropdown = {
                        UnitDropdownMenu(
                            currentUnitLabel = state.molarUnit.label,
                            items = MolarUnit.values().map { it to it.label },
                            onSelected = viewModel::onMolarUnitChanged
                        )
                    },
                    onCopy = { copyWithFeedback("${state.molesText} ${state.molarUnit.label}", "Moles") },
                    testTag = "moles_card"
                )
            }

            // 4. Number of Particles Card
            item {
                ParticlesConverterCard(
                    state = state,
                    onValueChanged = viewModel::onParticlesChanged,
                    onModeChanged = viewModel::onParticleModeChanged,
                    onCopy = { copyWithFeedback(state.particlesText, "Particles") }
                )
            }

            // 5. Gas Volume Card (STP, RTP, Custom)
            item {
                GasVolumeCard(
                    state = state,
                    onVolumeChanged = viewModel::onGasVolumeChanged,
                    onConditionChanged = viewModel::onGasConditionChanged,
                    onUnitChanged = viewModel::onGasUnitChanged,
                    onCustomPressureChanged = viewModel::onCustomPressureChanged,
                    onPressureUnitChanged = viewModel::onPressureUnitChanged,
                    onCustomTempChanged = viewModel::onCustomTempChanged,
                    onTempUnitChanged = viewModel::onTempUnitChanged,
                    onToggleExpanded = viewModel::toggleGasVolumeExpanded,
                    onCopy = { copyWithFeedback("${state.gasVolumeText} ${state.gasUnit.label}", "Gas Volume") }
                )
            }

            // 6. Solution & Liquid Volume Card
            item {
                SolutionLiquidCard(
                    state = state,
                    onToggleExpanded = viewModel::toggleSolutionExpanded,
                    onModeChanged = viewModel::onSolutionModeChanged,
                    onSolutionMolarityChanged = viewModel::onSolutionMolarityChanged,
                    onMolarityUnitChanged = viewModel::onMolarityUnitChanged,
                    onSolutionVolumeChanged = viewModel::onSolutionVolumeChanged,
                    onSolutionVolumeUnitChanged = viewModel::onSolutionVolumeUnitChanged,
                    onLiquidVolumeChanged = viewModel::onLiquidVolumeChanged,
                    onLiquidDensityChanged = viewModel::onLiquidDensityChanged,
                    onCopy = { text, lbl -> copyWithFeedback(text, lbl) }
                )
            }

            // 7. Elemental & Atomic Composition Breakdown
            if (state.elementBreakdown.isNotEmpty()) {
                item {
                    ElementalBreakdownCard(
                        state = state,
                        onCopyAll = {
                            val breakdownSummary = state.elementBreakdown.joinToString("\n") {
                                "${it.symbol} (${it.name}): ${it.count}x, ${UniversalStoichiometryViewModel.formatValue(it.massPercentage)}%, ${UniversalStoichiometryViewModel.formatValue(it.massGrams)} g, ${UniversalStoichiometryViewModel.formatScientific(it.atomCount)} atoms"
                            }
                            copyWithFeedback(breakdownSummary, "Elemental Breakdown")
                        }
                    )
                }
            }
        }
    }
}

// ---------------- SUBSTANCE SELECTOR CARD ----------------
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubstanceHeaderCard(
    state: UniversalStoichiometryState,
    onFormulaChanged: (String) -> Unit,
    onToggleManual: (Boolean) -> Unit,
    onManualMwChanged: (String) -> Unit,
    onRecentSelected: (String) -> Unit,
    onCopyMw: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("substance_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header row with Mode Selector: space-between, center-aligned, 8.dp gap
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Science,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Substance",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Switch between Formula and Manual Mw (flex-shrink: 0, white-space: nowrap, padding: 6px 12px)
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.wrapContentWidth()
                ) {
                    SegmentedButton(
                        selected = !state.isManualMw,
                        onClick = { onToggleManual(false) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) {
                        Text(
                            text = "Formula",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                    SegmentedButton(
                        selected = state.isManualMw,
                        onClick = { onToggleManual(true) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) {
                        Text(
                            text = "Manual Mw",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (!state.isManualMw) {
                // Chemical Formula Input
                OutlinedTextField(
                    value = state.formula,
                    onValueChange = onFormulaChanged,
                    label = { Text("Chemical Formula (e.g. H2SO4, C6H12O6, NaCl)") },
                    placeholder = { Text("e.g. H2SO4") },
                    singleLine = true,
                    isError = state.formulaError != null,
                    supportingText = {
                        if (state.formulaError != null) {
                            Text(state.formulaError, color = MaterialTheme.colorScheme.error)
                        } else {
                            Text("Standard formula parser supports brackets and hydrates (e.g. CuSO4*5H2O)")
                        }
                    },
                    trailingIcon = {
                        if (state.formula.isNotEmpty()) {
                            IconButton(onClick = { onFormulaChanged("") }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear formula")
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("formula_input")
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Recent Compounds Dynamic History Row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp, bottom = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = "Recent History",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Recent:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.width(8.dp))

                    val recents = if (state.recentFormulas.isNotEmpty()) {
                        state.recentFormulas
                    } else {
                        listOf("H2O", "NaCl", "EtOH")
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        contentPadding = PaddingValues(end = 4.dp)
                    ) {
                        items(recents) { formulaItem ->
                            val isSelected = state.formula.equals(formulaItem, ignoreCase = true)
                            Surface(
                                onClick = { onRecentSelected(formulaItem) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                ),
                                modifier = Modifier.testTag("recent_chip_$formulaItem")
                            ) {
                                Text(
                                    text = formulaItem,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                // Manual Molecular Weight Input
                OutlinedTextField(
                    value = state.manualMwText,
                    onValueChange = onManualMwChanged,
                    label = { Text("Molecular Weight (Mw)") },
                    suffix = { Text("g/mol") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = state.formulaError != null,
                    supportingText = {
                        state.formulaError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_mw_input")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Molecular Weight KPI Badge
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Molar Mass (Mw)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "${UniversalStoichiometryViewModel.formatValue(state.molarMass)} g/mol",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    IconButton(
                        onClick = onCopyMw,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy Molar Mass",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

// ---------------- STANDARD CONVERTER CARD (MASS, MOLES) ----------------
@Composable
private fun ConverterCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    subtitle: String,
    valueText: String,
    onValueChanged: (String) -> Unit,
    unitDropdown: @Composable () -> Unit,
    onCopy: () -> Unit,
    testTag: String
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Card Title Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(iconTint.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(onClick = onCopy, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy $title",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Input Row with Dropdown
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = valueText,
                    onValueChange = onValueChanged,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("${testTag}_input"),
                    placeholder = { Text("0.0") }
                )

                unitDropdown()
            }
        }
    }
}

// ---------------- PARTICLES CARD ----------------
@Composable
private fun ParticlesConverterCard(
    state: UniversalStoichiometryState,
    onValueChanged: (String) -> Unit,
    onModeChanged: (ParticleMode) -> Unit,
    onCopy: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("particles_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Card Title Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE91E63).copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Grain,
                            contentDescription = null,
                            tint = Color(0xFFE91E63),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Number of Particles",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "N = n × NA (6.022 × 10²³)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                IconButton(onClick = onCopy, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy Particles",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Mode Selector: Molecules vs Total Atoms
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = state.particleMode == ParticleMode.MOLECULES,
                    onClick = { onModeChanged(ParticleMode.MOLECULES) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) {
                    Text("Formula Units / Molecules", fontSize = 12.sp)
                }
                SegmentedButton(
                    selected = state.particleMode == ParticleMode.TOTAL_ATOMS,
                    onClick = { onModeChanged(ParticleMode.TOTAL_ATOMS) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) {
                    Text(
                        "Total Atoms (${state.totalAtomsInFormula}x)",
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Particles Input with Scientific Notation Support
            OutlinedTextField(
                value = state.particlesText,
                onValueChange = onValueChanged,
                label = { Text("Particles Count (e.g. 6.022e23, 1.5*10^22)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("particles_input"),
                trailingIcon = {
                    Text(
                        text = if (state.particleMode == ParticleMode.TOTAL_ATOMS) "atoms" else "molecules",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                }
            )
        }
    }
}

// ---------------- GAS VOLUME CARD ----------------
@Composable
private fun GasVolumeCard(
    state: UniversalStoichiometryState,
    onVolumeChanged: (String) -> Unit,
    onConditionChanged: (GasCondition) -> Unit,
    onUnitChanged: (GasVolumeUnit) -> Unit,
    onCustomPressureChanged: (String) -> Unit,
    onPressureUnitChanged: (PressureUnit) -> Unit,
    onCustomTempChanged: (String) -> Unit,
    onTempUnitChanged: (TemperatureUnit) -> Unit,
    onToggleExpanded: () -> Unit,
    onCopy: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("gas_volume_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Row with Expand / Collapse
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpanded() },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF00ACC1).copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Air,
                            contentDescription = null,
                            tint = Color(0xFF00ACC1),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Gas Volume (Ideal Gas)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "V = n × Vm (Ideal Gas Law PV = nRT)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onCopy, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy Gas Volume",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Icon(
                        imageVector = if (state.isGasVolumeExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = "Toggle Gas Section"
                    )
                }
            }

            AnimatedVisibility(
                visible = state.isGasVolumeExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    // Condition Chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GasCondition.values().forEach { cond ->
                            FilterChip(
                                selected = state.gasCondition == cond,
                                onClick = { onConditionChanged(cond) },
                                label = { Text(cond.label, fontSize = 11.sp) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Custom Condition Inputs (P and T)
                    if (state.gasCondition == GasCondition.CUSTOM) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Pressure
                            OutlinedTextField(
                                value = state.customPressureText,
                                onValueChange = onCustomPressureChanged,
                                label = { Text("Pressure P") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f),
                                trailingIcon = {
                                    UnitDropdownMenu(
                                        currentUnitLabel = state.pressureUnit.label,
                                        items = PressureUnit.values().map { it to it.label },
                                        onSelected = onPressureUnitChanged
                                    )
                                }
                            )

                            // Temperature
                            OutlinedTextField(
                                value = state.customTempText,
                                onValueChange = onCustomTempChanged,
                                label = { Text("Temp T") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f),
                                trailingIcon = {
                                    UnitDropdownMenu(
                                        currentUnitLabel = state.tempUnit.label,
                                        items = TemperatureUnit.values().map { it to it.label },
                                        onSelected = onTempUnitChanged
                                    )
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Volume Input + Unit Dropdown
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = state.gasVolumeText,
                            onValueChange = onVolumeChanged,
                            label = { Text("Gas Volume") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("gas_volume_input")
                        )

                        UnitDropdownMenu(
                            currentUnitLabel = state.gasUnit.label,
                            items = GasVolumeUnit.values().map { it to it.label },
                            onSelected = onUnitChanged
                        )
                    }
                }
            }
        }
    }
}

// ---------------- SOLUTION & LIQUID CARD ----------------
@Composable
private fun SolutionLiquidCard(
    state: UniversalStoichiometryState,
    onToggleExpanded: () -> Unit,
    onModeChanged: (SolutionCardMode) -> Unit,
    onSolutionMolarityChanged: (String) -> Unit,
    onMolarityUnitChanged: (ConcentrationUnit) -> Unit,
    onSolutionVolumeChanged: (String) -> Unit,
    onSolutionVolumeUnitChanged: (SolutionVolumeUnit) -> Unit,
    onLiquidVolumeChanged: (String) -> Unit,
    onLiquidDensityChanged: (String) -> Unit,
    onCopy: (String, String) -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("solution_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpanded() },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF43A047).copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.WaterDrop,
                            contentDescription = null,
                            tint = Color(0xFF43A047),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Liquid & Solution Volume",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Concentration (n = C×V) or Pure Liquid (m = V×ρ)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Icon(
                    imageVector = if (state.isSolutionExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = "Toggle Solution Section"
                )
            }

            AnimatedVisibility(
                visible = state.isSolutionExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    // Segmented control: Solution Molarity vs Pure Liquid
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = state.solutionMode == SolutionCardMode.SOLUTION_CONCENTRATION,
                            onClick = { onModeChanged(SolutionCardMode.SOLUTION_CONCENTRATION) },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                        ) {
                            Text("Solution Molarity", fontSize = 12.sp)
                        }
                        SegmentedButton(
                            selected = state.solutionMode == SolutionCardMode.PURE_LIQUID,
                            onClick = { onModeChanged(SolutionCardMode.PURE_LIQUID) },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                        ) {
                            Text("Pure Liquid Density", fontSize = 12.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (state.solutionMode == SolutionCardMode.SOLUTION_CONCENTRATION) {
                        // Molarity + Solution Volume
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = state.solutionMolarityText,
                                onValueChange = onSolutionMolarityChanged,
                                label = { Text("Concentration") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f),
                                trailingIcon = {
                                    UnitDropdownMenu(
                                        currentUnitLabel = state.molarityUnit.label,
                                        items = ConcentrationUnit.values().map { it to it.label },
                                        onSelected = onMolarityUnitChanged
                                    )
                                }
                            )

                            OutlinedTextField(
                                value = state.solutionVolumeText,
                                onValueChange = onSolutionVolumeChanged,
                                label = { Text("Volume") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f),
                                trailingIcon = {
                                    UnitDropdownMenu(
                                        currentUnitLabel = state.solutionVolumeUnit.label,
                                        items = SolutionVolumeUnit.values().map { it to it.label },
                                        onSelected = onSolutionVolumeUnitChanged
                                    )
                                }
                            )
                        }
                    } else {
                        // Liquid Volume + Density
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = state.liquidVolumeText,
                                onValueChange = onLiquidVolumeChanged,
                                label = { Text("Volume") },
                                suffix = { Text("mL") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )

                            OutlinedTextField(
                                value = state.liquidDensityText,
                                onValueChange = onLiquidDensityChanged,
                                label = { Text("Density") },
                                suffix = { Text("g/mL") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------- ELEMENTAL BREAKDOWN CARD ----------------
@Composable
private fun ElementalBreakdownCard(
    state: UniversalStoichiometryState,
    onCopyAll: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("elemental_breakdown_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Title Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Elemental & Atomic Breakdown",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Sample Mass & Atom Count per Element",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(onClick = onCopyAll) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Copy Elemental Breakdown",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Elements List
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                state.elementBreakdown.forEach { item ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = item.symbol,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "${item.name} (${item.count}x)",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${item.atomicWeight} g/mol",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${UniversalStoichiometryViewModel.formatValue(item.massPercentage)}%",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "${UniversalStoichiometryViewModel.formatValue(item.massGrams)} g",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            // Progress bar for mass percentage
                            LinearProgressIndicator(
                                progress = { (item.massPercentage / 100.0).toFloat().coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            // Individual atom count in sample
                            Text(
                                text = "Atoms in sample: ${UniversalStoichiometryViewModel.formatScientific(item.atomCount)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------- REUSABLE GENERIC UNIT DROPDOWN ----------------
@Composable
private fun <T> UnitDropdownMenu(
    currentUnitLabel: String,
    items: List<Pair<T, String>>,
    onSelected: (T) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
            modifier = Modifier
                .clickable { expanded = true }
                .padding(vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = currentUnitLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Select unit",
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            items.forEach { (item, label) ->
                DropdownMenuItem(
                    text = { Text(label, fontSize = 13.sp) },
                    onClick = {
                        onSelected(item)
                        expanded = false
                    },
                    leadingIcon = if (label == currentUnitLabel) {
                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null
                )
            }
        }
    }
}
