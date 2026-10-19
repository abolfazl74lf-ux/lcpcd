package com.example.ui.calculators.labtape

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Shared Dark Theme Colors
private val SurfaceDark = Color(0xFF171B26)
private val CardBgDark = Color(0xFF1E2430)
private val CardBgActive = Color(0xFF263042)
private val AccentCyan = Color(0xFF00D2D3)
private val TextPrimary = Color(0xFFF1F2F6)
private val TextSecondary = Color(0xFFA4B0BE)
private val TextMuted = Color(0xFF747D8C)

enum class DynamicStepTool(
    val title: String,
    val subtitle: String
) {
    FORMULA("Standard Formula", "Direct Math & Cascade"),
    MOLARITY("Molarity Calculator", "Mass, MW & Solution Volume"),
    DILUTION("Dilution (C1V1 = C2V2)", "Stock to working solution"),
    SPECIES_CONC_LIQUID("Species Conc (Liquid Stock)", "Pipette from liquid reagent"),
    SPECIES_CONC_SOLID("Species Conc (Solid Salt)", "Weigh pure solid salt"),
    NORMALITY("Normality Calculator", "Equivalent weight & n-factor"),
    CONCENTRATION_CONVERTER("Concentration Converter", "Molarity, % w/v, g/L"),
    SALT_DISSOLUTION("Salt Formation & Dissolution", "Acid/Base ion pairing & pH")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCalculationStepDropdown(
    selectedTool: DynamicStepTool,
    onToolSelected: (DynamicStepTool) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("add_step_tool_dropdown_surface"),
        color = SurfaceDark,
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x3300D2D3))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true }
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x2200D2D3)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.AddCircleOutline,
                    contentDescription = null,
                    tint = AccentCyan,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Add Step: ${selectedTool.title}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = selectedTool.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }

            IconButton(onClick = { expanded = true }) {
                Icon(
                    imageVector = if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = "Select Calculation Tool",
                    tint = AccentCyan
                )
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.background(SurfaceDark)
            ) {
                DynamicStepTool.values().forEach { tool ->
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(
                                    text = tool.title,
                                    color = if (tool == selectedTool) AccentCyan else TextPrimary,
                                    fontWeight = if (tool == selectedTool) FontWeight.Bold else FontWeight.Normal
                                )
                                Text(
                                    text = tool.subtitle,
                                    color = TextMuted,
                                    fontSize = 11.sp
                                )
                            }
                        },
                        leadingIcon = {
                            val icon = when (tool) {
                                DynamicStepTool.FORMULA -> Icons.Default.Calculate
                                DynamicStepTool.MOLARITY -> Icons.Default.Science
                                DynamicStepTool.DILUTION -> Icons.Default.WaterDrop
                                DynamicStepTool.SPECIES_CONC_LIQUID -> Icons.Default.Opacity
                                DynamicStepTool.SPECIES_CONC_SOLID -> Icons.Default.Scale
                                DynamicStepTool.NORMALITY -> Icons.Default.Biotech
                                DynamicStepTool.CONCENTRATION_CONVERTER -> Icons.Default.SyncAlt
                                DynamicStepTool.SALT_DISSOLUTION -> Icons.Default.BubbleChart
                            }
                            Icon(icon, contentDescription = null, tint = if (tool == selectedTool) AccentCyan else TextSecondary)
                        },
                        onClick = {
                            onToolSelected(tool)
                            expanded = false
                        },
                        modifier = Modifier.testTag("tool_option_${tool.name}")
                    )
                }
            }
        }
    }
}

/**
 * Reusable dynamic text input with synchronized keypad focus highlighting.
 */
@Composable
fun DynamicLabInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    isActive: Boolean,
    onFocus: () -> Unit,
    modifier: Modifier = Modifier,
    unit: String? = null,
    units: List<String> = emptyList(),
    onUnitSelected: ((String) -> Unit)? = null,
    testTag: String = ""
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onFocus() },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {
                onValueChange(it)
                onFocus()
            },
            label = { Text(label, fontSize = 12.sp) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(10.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedBorderColor = AccentCyan,
                unfocusedBorderColor = if (isActive) AccentCyan else Color(0x33FFFFFF),
                focusedContainerColor = if (isActive) Color(0x1500D2D3) else CardBgDark,
                unfocusedContainerColor = if (isActive) Color(0x1500D2D3) else CardBgDark
            ),
            modifier = Modifier
                .weight(1f)
                .onFocusChanged { focusState ->
                    if (focusState.isFocused) {
                        onFocus()
                    }
                }
                .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
        )

        if (unit != null) {
            if (units.isNotEmpty() && onUnitSelected != null) {
                var menuExpanded by remember { mutableStateOf(false) }
                Box {
                    Surface(
                        onClick = { menuExpanded = true },
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0x2200D2D3),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0x4400D2D3)),
                        modifier = Modifier
                            .height(54.dp)
                            .padding(top = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        ) {
                            Text(
                                text = unit,
                                color = AccentCyan,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Icon(
                                Icons.Default.ArrowDropDown,
                                contentDescription = null,
                                tint = AccentCyan,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        modifier = Modifier.background(SurfaceDark)
                    ) {
                        units.forEach { u ->
                            DropdownMenuItem(
                                text = { Text(u, color = if (u == unit) AccentCyan else TextPrimary) },
                                onClick = {
                                    onUnitSelected(u)
                                    menuExpanded = false
                                }
                            )
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0x1A00D2D3),
                    modifier = Modifier
                        .height(54.dp)
                        .padding(top = 8.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Text(text = unit, color = AccentCyan, fontWeight = FontWeight.Medium, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

/**
 * Tool: Molarity Calculator Sub-Screen
 */
@Composable
fun MolarityInputPanel(
    mass: String,
    onMassChange: (String) -> Unit,
    massUnit: String,
    onMassUnitChange: (String) -> Unit,
    molarWeight: String,
    onMolarWeightChange: (String) -> Unit,
    volume: String,
    onVolumeChange: (String) -> Unit,
    volUnit: String,
    onVolUnitChange: (String) -> Unit,
    activeField: String,
    onFieldFocus: (String) -> Unit,
    onAddStep: () -> Unit
) {
    val massUnits = listOf("g", "mg", "kg")
    val volUnits = listOf("mL", "L", "µL")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DynamicLabInputField(
                label = "Solute Mass",
                value = mass,
                onValueChange = onMassChange,
                isActive = activeField == "molarity_mass",
                onFocus = { onFieldFocus("molarity_mass") },
                unit = massUnit,
                units = massUnits,
                onUnitSelected = onMassUnitChange,
                modifier = Modifier.weight(1f),
                testTag = "tape_molarity_mass"
            )

            DynamicLabInputField(
                label = "Molar Mass (MW)",
                value = molarWeight,
                onValueChange = onMolarWeightChange,
                isActive = activeField == "molarity_mw",
                onFocus = { onFieldFocus("molarity_mw") },
                unit = "g/mol",
                modifier = Modifier.weight(1f),
                testTag = "tape_molarity_mw"
            )
        }

        DynamicLabInputField(
            label = "Solution Volume",
            value = volume,
            onValueChange = onVolumeChange,
            isActive = activeField == "molarity_volume",
            onFocus = { onFieldFocus("molarity_volume") },
            unit = volUnit,
            units = volUnits,
            onUnitSelected = onVolUnitChange,
            testTag = "tape_molarity_volume"
        )

        Button(
            onClick = onAddStep,
            colors = ButtonDefaults.buttonColors(containerColor = AccentCyan),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp)
                .testTag("add_molarity_step_button")
        ) {
            Icon(Icons.Default.Add, contentDescription = null, tint = Color(0xFF0F131D), modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Calculate Molarity & Add Step", color = Color(0xFF0F131D), fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }
}

/**
 * Tool 1: Dilution Calculator Sub-Screen (C1V1 = C2V2)
 */
@Composable
fun DilutionInputPanel(
    c1: String,
    onC1Change: (String) -> Unit,
    c1Unit: String,
    onC1UnitChange: (String) -> Unit,
    v1: String,
    onV1Change: (String) -> Unit,
    v1Unit: String,
    onV1UnitChange: (String) -> Unit,
    c2: String,
    onC2Change: (String) -> Unit,
    c2Unit: String,
    onC2UnitChange: (String) -> Unit,
    v2: String,
    onV2Change: (String) -> Unit,
    v2Unit: String,
    onV2UnitChange: (String) -> Unit,
    mw: String,
    onMwChange: (String) -> Unit,
    isCrossUnit: Boolean,
    activeField: String,
    onFieldFocus: (String) -> Unit,
    onAddStep: () -> Unit
) {
    val concUnits = listOf("M", "mM", "µM", "% (w/v)", "g/L", "mg/L", "ppm")
    val volUnits = listOf("mL", "L")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (isCrossUnit) {
            DynamicLabInputField(
                label = "Molecular Weight (g/mol)",
                value = mw,
                onValueChange = onMwChange,
                isActive = activeField == "dilution_mw",
                onFocus = { onFieldFocus("dilution_mw") },
                unit = "g/mol",
                testTag = "tape_dilution_mw"
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DynamicLabInputField(
                label = "Stock Conc (C1)",
                value = c1,
                onValueChange = onC1Change,
                isActive = activeField == "dilution_c1",
                onFocus = { onFieldFocus("dilution_c1") },
                unit = c1Unit,
                units = concUnits,
                onUnitSelected = onC1UnitChange,
                modifier = Modifier.weight(1f),
                testTag = "tape_dilution_c1"
            )

            DynamicLabInputField(
                label = "Stock Vol (V1)",
                value = v1,
                onValueChange = onV1Change,
                isActive = activeField == "dilution_v1",
                onFocus = { onFieldFocus("dilution_v1") },
                unit = v1Unit,
                units = volUnits,
                onUnitSelected = onV1UnitChange,
                modifier = Modifier.weight(1f),
                testTag = "tape_dilution_v1"
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DynamicLabInputField(
                label = "Final Conc (C2)",
                value = c2,
                onValueChange = onC2Change,
                isActive = activeField == "dilution_c2",
                onFocus = { onFieldFocus("dilution_c2") },
                unit = c2Unit,
                units = concUnits,
                onUnitSelected = onC2UnitChange,
                modifier = Modifier.weight(1f),
                testTag = "tape_dilution_c2"
            )

            DynamicLabInputField(
                label = "Final Vol (V2)",
                value = v2,
                onValueChange = onV2Change,
                isActive = activeField == "dilution_v2",
                onFocus = { onFieldFocus("dilution_v2") },
                unit = v2Unit,
                units = volUnits,
                onUnitSelected = onV2UnitChange,
                modifier = Modifier.weight(1f),
                testTag = "tape_dilution_v2"
            )
        }

        Button(
            onClick = onAddStep,
            colors = ButtonDefaults.buttonColors(containerColor = AccentCyan),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp)
                .testTag("add_dilution_step_button")
        ) {
            Icon(Icons.Default.Add, contentDescription = null, tint = Color(0xFF0F131D), modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Calculate & Add Dilution Step", color = Color(0xFF0F131D), fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }
}

/**
 * Tool 2: Species Concentration Calculator (Liquid Stock)
 */
@Composable
fun SpeciesConcLiquidInputPanel(
    formula: String,
    onFormulaChange: (String) -> Unit,
    targetElement: String,
    onTargetElementChange: (String) -> Unit,
    targetConc: String,
    onTargetConcChange: (String) -> Unit,
    targetConcUnit: String,
    onTargetConcUnitChange: (String) -> Unit,
    targetVol: String,
    onTargetVolChange: (String) -> Unit,
    targetVolUnit: String,
    onTargetVolUnitChange: (String) -> Unit,
    stockPercent: String,
    onStockPercentChange: (String) -> Unit,
    stockDensity: String,
    onStockDensityChange: (String) -> Unit,
    activeField: String,
    onFieldFocus: (String) -> Unit,
    onAddStep: () -> Unit
) {
    val concUnits = listOf("mg/L (ppm)", "g/L", "µg/mL", "% w/v", "mM", "µM", "M")
    val volUnits = listOf("mL", "L", "µL")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DynamicLabInputField(
                label = "Formula",
                value = formula,
                onValueChange = onFormulaChange,
                isActive = activeField == "specliq_formula",
                onFocus = { onFieldFocus("specliq_formula") },
                modifier = Modifier.weight(1.2f),
                testTag = "tape_specliq_formula"
            )

            DynamicLabInputField(
                label = "Target Atom",
                value = targetElement,
                onValueChange = onTargetElementChange,
                isActive = activeField == "specliq_element",
                onFocus = { onFieldFocus("specliq_element") },
                modifier = Modifier.weight(0.8f),
                testTag = "tape_specliq_element"
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DynamicLabInputField(
                label = "Target Conc",
                value = targetConc,
                onValueChange = onTargetConcChange,
                isActive = activeField == "specliq_targetconc",
                onFocus = { onFieldFocus("specliq_targetconc") },
                unit = targetConcUnit,
                units = concUnits,
                onUnitSelected = onTargetConcUnitChange,
                modifier = Modifier.weight(1.1f),
                testTag = "tape_specliq_targetconc"
            )

            DynamicLabInputField(
                label = "Volume",
                value = targetVol,
                onValueChange = onTargetVolChange,
                isActive = activeField == "specliq_targetvol",
                onFocus = { onFieldFocus("specliq_targetvol") },
                unit = targetVolUnit,
                units = volUnits,
                onUnitSelected = onTargetVolUnitChange,
                modifier = Modifier.weight(0.9f),
                testTag = "tape_specliq_targetvol"
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DynamicLabInputField(
                label = "Stock Conc",
                value = stockPercent,
                onValueChange = onStockPercentChange,
                isActive = activeField == "specliq_stockpercent",
                onFocus = { onFieldFocus("specliq_stockpercent") },
                unit = "%",
                modifier = Modifier.weight(1f),
                testTag = "tape_specliq_stockpercent"
            )

            DynamicLabInputField(
                label = "Stock Density",
                value = stockDensity,
                onValueChange = onStockDensityChange,
                isActive = activeField == "specliq_density",
                onFocus = { onFieldFocus("specliq_density") },
                unit = "g/mL",
                modifier = Modifier.weight(1f),
                testTag = "tape_specliq_density"
            )
        }

        Button(
            onClick = onAddStep,
            colors = ButtonDefaults.buttonColors(containerColor = AccentCyan),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp)
                .testTag("add_species_liq_step_button")
        ) {
            Icon(Icons.Default.Add, contentDescription = null, tint = Color(0xFF0F131D), modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Calculate Pipette Volume & Add Step", color = Color(0xFF0F131D), fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }
}

/**
 * Tool 3: Species Concentration Calculator (Solid Salt)
 */
@Composable
fun SpeciesConcSolidInputPanel(
    formula: String,
    onFormulaChange: (String) -> Unit,
    targetElement: String,
    onTargetElementChange: (String) -> Unit,
    targetConc: String,
    onTargetConcChange: (String) -> Unit,
    targetConcUnit: String,
    onTargetConcUnitChange: (String) -> Unit,
    targetVol: String,
    onTargetVolChange: (String) -> Unit,
    targetVolUnit: String,
    onTargetVolUnitChange: (String) -> Unit,
    activeField: String,
    onFieldFocus: (String) -> Unit,
    onAddStep: () -> Unit
) {
    val concUnits = listOf("mg/L (ppm)", "g/L", "µg/mL", "% w/v", "mM", "µM", "M")
    val volUnits = listOf("mL", "L", "µL")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DynamicLabInputField(
                label = "Solid Salt Formula",
                value = formula,
                onValueChange = onFormulaChange,
                isActive = activeField == "specsol_formula",
                onFocus = { onFieldFocus("specsol_formula") },
                modifier = Modifier.weight(1.3f),
                testTag = "tape_specsol_formula"
            )

            DynamicLabInputField(
                label = "Target Atom",
                value = targetElement,
                onValueChange = onTargetElementChange,
                isActive = activeField == "specsol_element",
                onFocus = { onFieldFocus("specsol_element") },
                modifier = Modifier.weight(0.7f),
                testTag = "tape_specsol_element"
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DynamicLabInputField(
                label = "Target Conc",
                value = targetConc,
                onValueChange = onTargetConcChange,
                isActive = activeField == "specsol_targetconc",
                onFocus = { onFieldFocus("specsol_targetconc") },
                unit = targetConcUnit,
                units = concUnits,
                onUnitSelected = onTargetConcUnitChange,
                modifier = Modifier.weight(1.1f),
                testTag = "tape_specsol_targetconc"
            )

            DynamicLabInputField(
                label = "Volume",
                value = targetVol,
                onValueChange = onTargetVolChange,
                isActive = activeField == "specsol_targetvol",
                onFocus = { onFieldFocus("specsol_targetvol") },
                unit = targetVolUnit,
                units = volUnits,
                onUnitSelected = onTargetVolUnitChange,
                modifier = Modifier.weight(0.9f),
                testTag = "tape_specsol_targetvol"
            )
        }

        Button(
            onClick = onAddStep,
            colors = ButtonDefaults.buttonColors(containerColor = AccentCyan),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp)
                .testTag("add_species_solid_step_button")
        ) {
            Icon(Icons.Default.Add, contentDescription = null, tint = Color(0xFF0F131D), modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Calculate Required Mass & Add Step", color = Color(0xFF0F131D), fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }
}

/**
 * Tool 4: Normality Calculator Sub-Screen
 */
@Composable
fun NormalityInputPanel(
    mass: String,
    onMassChange: (String) -> Unit,
    massUnit: String,
    onMassUnitChange: (String) -> Unit,
    eqWeight: String,
    onEqWeightChange: (String) -> Unit,
    volume: String,
    onVolumeChange: (String) -> Unit,
    volUnit: String,
    onVolUnitChange: (String) -> Unit,
    reagentName: String,
    onReagentSelect: (String, Double) -> Unit,
    activeField: String,
    onFieldFocus: (String) -> Unit,
    onAddStep: () -> Unit
) {
    val massUnits = listOf("g", "mg", "kg")
    val volUnits = listOf("mL", "L")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Quick Presets Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                Triple("H₂SO₄", 49.04, "H2SO4"),
                Triple("HCl", 36.46, "HCl"),
                Triple("NaOH", 40.00, "NaOH"),
                Triple("KMnO₄", 31.61, "KMnO4")
            ).forEach { (display, eqW, name) ->
                Surface(
                    onClick = { onReagentSelect(name, eqW) },
                    shape = RoundedCornerShape(6.dp),
                    color = if (reagentName == name) Color(0x3300D2D3) else CardBgDark,
                    border = androidx.compose.foundation.BorderStroke(1.dp, if (reagentName == name) AccentCyan else Color(0x22FFFFFF)),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 4.dp)) {
                        Text(display, color = if (reagentName == name) AccentCyan else TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DynamicLabInputField(
                label = "Solute Mass",
                value = mass,
                onValueChange = onMassChange,
                isActive = activeField == "norm_mass",
                onFocus = { onFieldFocus("norm_mass") },
                unit = massUnit,
                units = massUnits,
                onUnitSelected = onMassUnitChange,
                modifier = Modifier.weight(1f),
                testTag = "tape_norm_mass"
            )

            DynamicLabInputField(
                label = "Equivalent Wt",
                value = eqWeight,
                onValueChange = onEqWeightChange,
                isActive = activeField == "norm_eqweight",
                onFocus = { onFieldFocus("norm_eqweight") },
                unit = "g/eq",
                modifier = Modifier.weight(1f),
                testTag = "tape_norm_eqweight"
            )
        }

        DynamicLabInputField(
            label = "Solution Volume",
            value = volume,
            onValueChange = onVolumeChange,
            isActive = activeField == "norm_volume",
            onFocus = { onFieldFocus("norm_volume") },
            unit = volUnit,
            units = volUnits,
            onUnitSelected = onVolUnitChange,
            testTag = "tape_norm_volume"
        )

        Button(
            onClick = onAddStep,
            colors = ButtonDefaults.buttonColors(containerColor = AccentCyan),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp)
                .testTag("add_normality_step_button")
        ) {
            Icon(Icons.Default.Add, contentDescription = null, tint = Color(0xFF0F131D), modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Calculate Normality & Add Step", color = Color(0xFF0F131D), fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }
}

/**
 * Tool 5: Concentration Converter Sub-Screen (Omni-directional)
 */
@Composable
fun ConcentrationConverterInputPanel(
    mass: String,
    onMassChange: (String) -> Unit,
    massUnit: String,
    onMassUnitChange: (String) -> Unit,
    volume: String,
    onVolumeChange: (String) -> Unit,
    volUnit: String,
    onVolUnitChange: (String) -> Unit,
    molarMass: String,
    onMolarMassChange: (String) -> Unit,
    targetUnit: String,
    onTargetUnitChange: (String) -> Unit,
    activeField: String,
    onFieldFocus: (String) -> Unit,
    onAddStep: () -> Unit
) {
    val massUnits = listOf("g", "mg")
    val volUnits = listOf("mL", "L")
    val targetUnits = listOf("M", "% (w/v)", "g/L", "mg/L", "mM")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DynamicLabInputField(
                label = "Solute Mass",
                value = mass,
                onValueChange = onMassChange,
                isActive = activeField == "conv_mass",
                onFocus = { onFieldFocus("conv_mass") },
                unit = massUnit,
                units = massUnits,
                onUnitSelected = onMassUnitChange,
                modifier = Modifier.weight(1f),
                testTag = "tape_conv_mass"
            )

            DynamicLabInputField(
                label = "Volume",
                value = volume,
                onValueChange = onVolumeChange,
                isActive = activeField == "conv_volume",
                onFocus = { onFieldFocus("conv_volume") },
                unit = volUnit,
                units = volUnits,
                onUnitSelected = onVolUnitChange,
                modifier = Modifier.weight(1f),
                testTag = "tape_conv_volume"
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DynamicLabInputField(
                label = "Molar Mass (MW)",
                value = molarMass,
                onValueChange = onMolarMassChange,
                isActive = activeField == "conv_mw",
                onFocus = { onFieldFocus("conv_mw") },
                unit = "g/mol",
                modifier = Modifier.weight(1.1f),
                testTag = "tape_conv_mw"
            )

            DynamicLabInputField(
                label = "Target Conc Unit",
                value = "",
                onValueChange = {},
                isActive = false,
                onFocus = {},
                unit = targetUnit,
                units = targetUnits,
                onUnitSelected = onTargetUnitChange,
                modifier = Modifier.weight(0.9f),
                testTag = "tape_conv_target_unit"
            )
        }

        // Omni-directional live conversion preview
        val massG = (mass.toDoubleOrNull() ?: 0.0) * if (massUnit == "mg") 1e-3 else 1.0
        val volL = (volume.toDoubleOrNull() ?: 0.0) * if (volUnit == "mL") 1e-3 else 1.0
        val mwVal = molarMass.toDoubleOrNull() ?: 1.0
        if (massG > 0.0 && volL > 0.0) {
            val liveM = if (mwVal > 0) massG / (mwVal * volL) else 0.0
            val liveWv = (massG / (volL * 1000.0)) * 100.0
            val liveGPerL = massG / volL
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x1500D2D3))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Live: ${String.format(java.util.Locale.US, "%.3f", liveM)} M",
                    color = AccentCyan,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${String.format(java.util.Locale.US, "%.2f", liveWv)}% (w/v)",
                    color = TextPrimary,
                    fontSize = 11.sp
                )
                Text(
                    text = "${String.format(java.util.Locale.US, "%.2f", liveGPerL)} g/L",
                    color = TextSecondary,
                    fontSize = 11.sp
                )
            }
        }

        Button(
            onClick = onAddStep,
            colors = ButtonDefaults.buttonColors(containerColor = AccentCyan),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp)
                .testTag("add_conv_step_button")
        ) {
            Icon(Icons.Default.Add, contentDescription = null, tint = Color(0xFF0F131D), modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Convert & Add Concentration Step", color = Color(0xFF0F131D), fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }
}

/**
 * Tool 6: Salt Formation & Dissolution Sub-Screen (Acid/Base Tabs)
 */
@Composable
fun SaltDissolutionInputPanel(
    mode: String, // "ACID" or "BASE"
    onModeChange: (String) -> Unit,
    compoundMass: String,
    onCompoundMassChange: (String) -> Unit,
    compoundMassUnit: String,
    onCompoundMassUnitChange: (String) -> Unit,
    molarMass: String,
    onMolarMassChange: (String) -> Unit,
    pka: String,
    onPkaChange: (String) -> Unit,
    equivalents: String,
    onEquivalentsChange: (String) -> Unit,
    agentConcentration: String,
    onAgentConcentrationChange: (String) -> Unit,
    activeField: String,
    onFieldFocus: (String) -> Unit,
    onAddStep: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Acid / Base Mode Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(CardBgDark)
                .padding(2.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Surface(
                onClick = { onModeChange("ACID") },
                color = if (mode == "ACID") AccentCyan else Color.Transparent,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 6.dp)) {
                    Text(
                        "Dissolve Acid (with NaOH)",
                        color = if (mode == "ACID") Color(0xFF0F131D) else TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Surface(
                onClick = { onModeChange("BASE") },
                color = if (mode == "BASE") AccentCyan else Color.Transparent,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 6.dp)) {
                    Text(
                        "Dissolve Base (with HCl)",
                        color = if (mode == "BASE") Color(0xFF0F131D) else TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DynamicLabInputField(
                label = "Compound Mass",
                value = compoundMass,
                onValueChange = onCompoundMassChange,
                isActive = activeField == "salt_mass",
                onFocus = { onFieldFocus("salt_mass") },
                unit = compoundMassUnit,
                units = listOf("mg", "g"),
                onUnitSelected = onCompoundMassUnitChange,
                modifier = Modifier.weight(1f),
                testTag = "tape_salt_mass"
            )

            DynamicLabInputField(
                label = "Molar Mass",
                value = molarMass,
                onValueChange = onMolarMassChange,
                isActive = activeField == "salt_mm",
                onFocus = { onFieldFocus("salt_mm") },
                unit = "g/mol",
                modifier = Modifier.weight(1f),
                testTag = "tape_salt_mm"
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DynamicLabInputField(
                label = "Compound pKa",
                value = pka,
                onValueChange = onPkaChange,
                isActive = activeField == "salt_pka",
                onFocus = { onFieldFocus("salt_pka") },
                modifier = Modifier.weight(0.9f),
                testTag = "tape_salt_pka"
            )

            DynamicLabInputField(
                label = "Equivalents",
                value = equivalents,
                onValueChange = onEquivalentsChange,
                isActive = activeField == "salt_eq",
                onFocus = { onFieldFocus("salt_eq") },
                unit = "eq",
                modifier = Modifier.weight(1.1f),
                testTag = "tape_salt_eq"
            )

            DynamicLabInputField(
                label = "Agent Conc",
                value = agentConcentration,
                onValueChange = onAgentConcentrationChange,
                isActive = activeField == "salt_conc",
                onFocus = { onFieldFocus("salt_conc") },
                unit = "M",
                modifier = Modifier.weight(1f),
                testTag = "tape_salt_conc"
            )
        }

        Button(
            onClick = onAddStep,
            colors = ButtonDefaults.buttonColors(containerColor = AccentCyan),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp)
                .testTag("add_salt_step_button")
        ) {
            Icon(Icons.Default.Add, contentDescription = null, tint = Color(0xFF0F131D), modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Calculate Agent Volume & Add Step", color = Color(0xFF0F131D), fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }
}
