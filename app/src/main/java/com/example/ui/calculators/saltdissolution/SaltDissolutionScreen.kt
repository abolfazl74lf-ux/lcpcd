package com.example.ui.calculators.saltdissolution

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.SaltDissolutionTheoryContent
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.PrimaryPurple
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SaltDissolutionScreen(
    viewModel: SaltDissolutionViewModel,
    onBack: () -> Unit
) {
    val inputs by viewModel.inputs.collectAsStateWithLifecycle()
    val result by viewModel.result.collectAsStateWithLifecycle()

    var showTheorySheet by remember { mutableStateOf(false) }

    if (showTheorySheet) {
        ModalBottomSheet(onDismissRequest = { showTheorySheet = false }) {
            SaltDissolutionTheoryContent()
        }
    }

    val isDark = isSystemInDarkTheme()
    val greenContainer = if (isDark) Color(0xFF1B4323) else Color(0xFFE8F5E9)
    val greenContent = if (isDark) Color(0xFFA5D6A7) else Color(0xFF1B5E20)
    val greenBorder = if (isDark) Color(0xFF2E7D32) else Color(0xFFA5D6A7)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Salt Formation & Dissolution",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showTheorySheet = true }, modifier = Modifier.testTag("theory_button")) {
                        Icon(Icons.Outlined.Info, contentDescription = "Theory")
                    }
                }
            )
        },
        containerColor = if (isDark) MaterialTheme.colorScheme.background else BackgroundLight
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Mode Toggle (Acid Dissolution vs Base Dissolution)
            TabRow(
                selectedTabIndex = if (inputs.mode == DissolutionMode.ACID) 0 else 1,
                containerColor = Color.Transparent,
                modifier = Modifier.testTag("mode_tab_row")
            ) {
                Tab(
                    selected = inputs.mode == DissolutionMode.ACID,
                    onClick = { viewModel.updateMode(DissolutionMode.ACID) },
                    text = { Text("Dissolve Acid") },
                    modifier = Modifier.testTag("tab_dissolve_acid")
                )
                Tab(
                    selected = inputs.mode == DissolutionMode.BASE,
                    onClick = { viewModel.updateMode(DissolutionMode.BASE) },
                    text = { Text("Dissolve Base") },
                    modifier = Modifier.testTag("tab_dissolve_base")
                )
            }

            // Section 1: Compound Properties
            Text(
                text = if (inputs.mode == DissolutionMode.ACID) "Acid Properties" else "Base Properties",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = PrimaryPurple
            )

            // Auto-fill Dropdown for Common Acids / Insoluble Bases
            if (inputs.mode == DissolutionMode.ACID) {
                var acidDropdownExpanded by remember { mutableStateOf(false) }
                val acidOptions = remember {
                    listOf("Custom") + SaltDissolutionPresets.commonAcids.map { it.name }
                }

                ExposedDropdownMenuBox(
                    expanded = acidDropdownExpanded,
                    onExpandedChange = { acidDropdownExpanded = it },
                    modifier = Modifier.fillMaxWidth().testTag("select_acid_dropdown")
                ) {
                    OutlinedTextField(
                        value = inputs.selectedAcid,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Select Acid") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = acidDropdownExpanded) },
                        colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = acidDropdownExpanded,
                        onDismissRequest = { acidDropdownExpanded = false }
                    ) {
                        acidOptions.forEach { optionName ->
                            val preset = SaltDissolutionPresets.commonAcids.find { it.name == optionName }
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(text = optionName, fontWeight = FontWeight.SemiBold)
                                        if (preset != null) {
                                            Text(
                                                text = "MM: ${preset.molarMass} g/mol • pKa: ${preset.pka} • n = ${preset.protons}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    viewModel.selectAcid(optionName)
                                    acidDropdownExpanded = false
                                },
                                modifier = Modifier.testTag("acid_option_$optionName")
                            )
                        }
                    }
                }
            } else {
                var baseDropdownExpanded by remember { mutableStateOf(false) }
                val insolubleBaseOptions = remember {
                    listOf("Custom") + SaltDissolutionPresets.commonInsolubleBases.map { it.name }
                }

                ExposedDropdownMenuBox(
                    expanded = baseDropdownExpanded,
                    onExpandedChange = { baseDropdownExpanded = it },
                    modifier = Modifier.fillMaxWidth().testTag("select_insoluble_base_dropdown")
                ) {
                    OutlinedTextField(
                        value = inputs.selectedInsolubleBase,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Select Base") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = baseDropdownExpanded) },
                        colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = baseDropdownExpanded,
                        onDismissRequest = { baseDropdownExpanded = false }
                    ) {
                        insolubleBaseOptions.forEach { optionName ->
                            val preset = SaltDissolutionPresets.commonInsolubleBases.find { it.name == optionName }
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(text = optionName, fontWeight = FontWeight.SemiBold)
                                        if (preset != null) {
                                            Text(
                                                text = "MM: ${preset.molarMass} g/mol • pKa: ${preset.pka} • n = ${preset.basicGroups}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    viewModel.selectInsolubleBase(optionName)
                                    baseDropdownExpanded = false
                                },
                                modifier = Modifier.testTag("insoluble_base_option_$optionName")
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = inputs.compoundMass,
                onValueChange = { viewModel.updateCompoundMass(it) },
                label = { Text(if (inputs.mode == DissolutionMode.ACID) "Acid Mass (g)" else "Base Mass (g)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("compound_mass_input")
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = inputs.compoundMolarMass,
                    onValueChange = { viewModel.updateCompoundMolarMass(it) },
                    label = { Text("Molar Mass (g/mol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("compound_molar_mass_input")
                )
                OutlinedTextField(
                    value = inputs.compoundPka,
                    onValueChange = { viewModel.updateCompoundPka(it) },
                    label = { Text("pKa") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).testTag("compound_pka_input")
                )
            }

            OutlinedTextField(
                value = inputs.equivalents,
                onValueChange = { viewModel.updateEquivalents(it) },
                label = {
                    Text(
                        if (inputs.mode == DissolutionMode.ACID)
                            "Number of Acidic Protons (n)"
                        else
                            "Number of Basic Groups (n)"
                    )
                },
                supportingText = {
                    Text(
                        if (inputs.mode == DissolutionMode.ACID)
                            "e.g. 1 for Salicylic/Benzoic, 3 for Citric Acid"
                        else
                            "e.g. 1 for Lidocaine, Diphenhydramine, Aniline"
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag(if (inputs.mode == DissolutionMode.ACID) "acidic_protons_input" else "basic_groups_input")
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Section 2: Neutralizing Agent
            Text(
                text = if (inputs.mode == DissolutionMode.ACID) "Neutralizing Agent (Base)" else "Neutralizing Agent (Acid)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = PrimaryPurple
            )

            // Auto-fill Dropdown for Neutralizing Agent (Common Bases for Acid / Common Acids for Base)
            if (inputs.mode == DissolutionMode.ACID) {
                var baseDropdownExpanded by remember { mutableStateOf(false) }
                val baseOptions = remember {
                    listOf("Custom") + SaltDissolutionPresets.commonBases.map { it.name }
                }

                ExposedDropdownMenuBox(
                    expanded = baseDropdownExpanded,
                    onExpandedChange = { baseDropdownExpanded = it },
                    modifier = Modifier.fillMaxWidth().testTag("select_base_dropdown")
                ) {
                    OutlinedTextField(
                        value = inputs.selectedBase,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Select Base") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = baseDropdownExpanded) },
                        colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = baseDropdownExpanded,
                        onDismissRequest = { baseDropdownExpanded = false }
                    ) {
                        baseOptions.forEach { optionName ->
                            val preset = SaltDissolutionPresets.commonBases.find { it.name == optionName }
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(text = optionName, fontWeight = FontWeight.SemiBold)
                                        if (preset != null) {
                                            Text(
                                                text = "${preset.molarMass} g/mol",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    viewModel.selectBase(optionName)
                                    baseDropdownExpanded = false
                                },
                                modifier = Modifier.testTag("base_option_$optionName")
                            )
                        }
                    }
                }
            } else {
                var neutralizingAcidDropdownExpanded by remember { mutableStateOf(false) }
                val acidOptions = remember {
                    listOf("Custom") + SaltDissolutionPresets.commonNeutralizingAcids.map { it.name }
                }

                ExposedDropdownMenuBox(
                    expanded = neutralizingAcidDropdownExpanded,
                    onExpandedChange = { neutralizingAcidDropdownExpanded = it },
                    modifier = Modifier.fillMaxWidth().testTag("select_neutralizing_acid_dropdown")
                ) {
                    OutlinedTextField(
                        value = inputs.selectedNeutralizingAcid,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Select Acid (Neutralizing Agent)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = neutralizingAcidDropdownExpanded) },
                        colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = neutralizingAcidDropdownExpanded,
                        onDismissRequest = { neutralizingAcidDropdownExpanded = false }
                    ) {
                        acidOptions.forEach { optionName ->
                            val preset = SaltDissolutionPresets.commonNeutralizingAcids.find { it.name == optionName }
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(text = optionName, fontWeight = FontWeight.SemiBold)
                                        if (preset != null) {
                                            Text(
                                                text = "${preset.molarMass} g/mol",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    viewModel.selectNeutralizingAcid(optionName)
                                    neutralizingAcidDropdownExpanded = false
                                },
                                modifier = Modifier.testTag("neutralizing_acid_option_$optionName")
                            )
                        }
                    }
                }
            }

            // Solid vs. Liquid Toggle
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (inputs.mode == DissolutionMode.ACID) "Base Physical State" else "Acid Physical State",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth().testTag("base_state_segmented_row")
                ) {
                    SegmentedButton(
                        selected = inputs.baseState == BasePhysicalState.SOLID,
                        onClick = { viewModel.updateBaseState(BasePhysicalState.SOLID) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Scale,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        label = { Text("Solid (g)") },
                        modifier = Modifier.testTag("base_state_solid_button")
                    )
                    SegmentedButton(
                        selected = inputs.baseState == BasePhysicalState.LIQUID,
                        onClick = { viewModel.updateBaseState(BasePhysicalState.LIQUID) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Opacity,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        label = { Text("Liquid (mL)") },
                        modifier = Modifier.testTag("base_state_liquid_button")
                    )
                }
            }

            // Agent Fields based on Solid vs Liquid
            if (inputs.baseState == BasePhysicalState.SOLID) {
                OutlinedTextField(
                    value = inputs.agentMolarMass,
                    onValueChange = { viewModel.updateAgentMolarMass(it) },
                    label = { Text(if (inputs.mode == DissolutionMode.ACID) "Base Molar Mass (g/mol)" else "Acid Molar Mass (g/mol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("agent_molar_mass_input")
                )
            } else {
                // Liquid Agent: Molarity (M) is mandatory!
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    val isMolarityBlank = inputs.agentConcentration.isBlank()
                    OutlinedTextField(
                        value = inputs.agentConcentration,
                        onValueChange = { viewModel.updateAgentConcentration(it) },
                        label = { Text("Molarity (M) *") },
                        supportingText = { Text("Required for liquid volume") },
                        isError = isMolarityBlank && inputs.compoundMass.isNotBlank(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("agent_molarity_input")
                    )
                    OutlinedTextField(
                        value = inputs.agentMolarMass,
                        onValueChange = { viewModel.updateAgentMolarMass(it) },
                        label = { Text(if (inputs.mode == DissolutionMode.ACID) "Base Molar Mass (g/mol)" else "Acid Molar Mass (g/mol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("agent_molar_mass_input")
                    )
                }
            }

            // Section 3: Final Solution Volume (for Final Concentration Calculation)
            Text(
                text = "Final Solution (Target Volume)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = PrimaryPurple
            )

            OutlinedTextField(
                value = inputs.finalVolumeMl,
                onValueChange = { viewModel.updateFinalVolume(it) },
                label = { Text("Final Target Volume (mL)") },
                supportingText = { Text("Used to calculate final salt % w/v and mg/mL") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("final_target_volume_input")
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Section 4: Results Section
            val showResults = result.mainResultText != null ||
                    result.isLiquidMolarityMissing ||
                    result.targetPh != null ||
                    result.saltPercentWv != null

            if (showResults) {
                Column(
                    modifier = Modifier.fillMaxWidth().testTag("results_section"),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Results",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryPurple
                    )

                    // 1. Highlighted Main Result in distinct colored card (Light Green Background)
                    if (result.mainResultText != null) {
                        Card(
                            modifier = Modifier.fillMaxWidth().testTag("main_result_card"),
                            colors = CardDefaults.cardColors(containerColor = greenContainer),
                            border = BorderStroke(1.5.dp, greenBorder),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = greenContent,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Text(
                                        text = "Neutralization Requirement",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = greenContent
                                    )
                                }

                                Text(
                                    text = result.mainResultText ?: "",
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontSize = 22.sp,
                                        lineHeight = 28.sp
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = greenContent,
                                    modifier = Modifier.testTag("main_result_text")
                                )
                            }
                        }
                    } else if (result.isLiquidMolarityMissing) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("missing_molarity_warning")
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WarningAmber,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "Molarity (M) is required to calculate liquid ${if (inputs.mode == DissolutionMode.ACID) "Base" else "Acid"} volume in mL.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }

                    // 2. Final Concentration Card (% w/v and mg/mL)
                    if (result.saltPercentWv != null && result.saltMgPerMl != null) {
                        Card(
                            modifier = Modifier.fillMaxWidth().testTag("concentration_result_card"),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Final Salt Concentration (${inputs.finalVolumeMl} mL Target)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryPurple
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = "% w/v",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = String.format(Locale.US, "%.3f %%", result.saltPercentWv),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    Column {
                                        Text(
                                            text = "mg/mL",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = String.format(Locale.US, "%.2f mg/mL", result.saltMgPerMl),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    if (result.saltMassGrams != null) {
                                        Column {
                                            Text(
                                                text = "Salt Mass",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = String.format(Locale.US, "%.4f g", result.saltMassGrams),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }

                                if (result.acidPercentWv != null && result.acidMgPerMl != null) {
                                    HorizontalDivider()
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = if (inputs.mode == DissolutionMode.ACID) "Active Acid Equivalent:" else "Active Base Equivalent:",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = String.format(
                                                Locale.US,
                                                "%.3f %% w/v  (%.2f mg/mL)",
                                                result.acidPercentWv,
                                                result.acidMgPerMl
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. Dynamic pH Warning: "For >99% solubility, ensure the final solution pH is ≥ {pKa + 2.0}"
                    if (result.targetPh != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("ph_warning_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WarningAmber,
                                    contentDescription = "Warning",
                                    tint = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                val targetPhFormatted = String.format(Locale.US, "%.2f", result.targetPh)
                                Text(
                                    text = if (inputs.mode == DissolutionMode.ACID) {
                                        "For >99% solubility, ensure the final solution pH is ≥ $targetPhFormatted"
                                    } else {
                                        "For >99% solubility, ensure the final solution pH is ≤ $targetPhFormatted"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.testTag("ph_warning_text")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

