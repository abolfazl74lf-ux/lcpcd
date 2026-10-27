package com.example.ui.calculators.normality

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

enum class MassUnit(val label: String, val toGrams: Double) {
    Micrograms("µg", 1e-6),
    Milligrams("mg", 1e-3),
    Grams("g", 1.0),
    Kilograms("kg", 1000.0)
}

enum class VolUnit(val label: String, val toLiters: Double) {
    Microliters("µL", 1e-6),
    Milliliters("mL", 1e-3),
    Liters("L", 1.0)
}

enum class NormalityMode(val title: String) {
    MASS_VOLUME("Mass & Volume"),
    MOLARITY_CONVERTER("Molarity ↔ Normality"),
    CONCENTRATED_STOCK("Stock Assay / Density")
}

enum class MolarityConversionDirection {
    M_TO_N, // N = M * n
    N_TO_M  // M = N / n
}

data class NormalityCalculationResult(
    val isValid: Boolean = false,
    val primaryValue: String = "",
    val primaryUnit: String = "",
    val secondaryValue: String = "",
    val formulaBreakdown: String = "",
    val rawResultNumber: Double = 0.0,
    val warning: String? = null
)

class NormalityViewModel : ViewModel() {

    // Current selected mode
    private val _selectedMode = MutableStateFlow(NormalityMode.MASS_VOLUME)
    val selectedMode: StateFlow<NormalityMode> = _selectedMode.asStateFlow()

    // Selected reagent from database (or null if custom)
    private val _selectedReagent = MutableStateFlow<ReagentPreset?>(null)
    val selectedReagent: StateFlow<ReagentPreset?> = _selectedReagent.asStateFlow()

    // Mode A: Mass & Volume
    val massInput = MutableStateFlow("")
    val massUnit = MutableStateFlow(MassUnit.Grams)
    val eqWeightInput = MutableStateFlow("")
    val volInput = MutableStateFlow("")
    val volUnit = MutableStateFlow(VolUnit.Milliliters)
    val customNFactor = MutableStateFlow("1")

    // Mode B: Molarity <-> Normality Converter
    val conversionDirection = MutableStateFlow(MolarityConversionDirection.M_TO_N)
    val converterInputVal = MutableStateFlow("")
    val converterNFactor = MutableStateFlow(1) // 1, 2, 3, 4, 5, 6

    // Mode C: Concentrated Stock Solution
    val stockSpecificGravity = MutableStateFlow("") // g/mL
    val stockPurityPercent = MutableStateFlow("") // % w/w
    val stockTargetNormality = MutableStateFlow("") // N
    val stockTargetVolume = MutableStateFlow("") // mL
    val stockTargetVolUnit = MutableStateFlow(VolUnit.Milliliters)

    fun selectMode(mode: NormalityMode) {
        _selectedMode.value = mode
    }

    fun selectReagent(reagent: ReagentPreset) {
        _selectedReagent.value = reagent
        eqWeightInput.value = if (reagent.equivalentWeight % 1.0 == 0.0) {
            reagent.equivalentWeight.toInt().toString()
        } else {
            String.format("%.4f", reagent.equivalentWeight).trimEnd('0').trimEnd('.')
        }
        customNFactor.value = reagent.nFactor.toString()
        converterNFactor.value = reagent.nFactor.coerceIn(1, 6)
    }

    fun clearSelectedReagent() {
        _selectedReagent.value = null
    }

    // Calculation result for Mode A (Combine 6 flows using Flow<Array<Any?>>)
    val massVolumeResult: StateFlow<NormalityCalculationResult> = combine(
        listOf(massInput, massUnit, eqWeightInput, volInput, volUnit, selectedReagent)
    ) { args ->
        val mStr = args[0] as String
        val mUnit = args[1] as MassUnit
        val eqStr = args[2] as String
        val vStr = args[3] as String
        val vUnit = args[4] as VolUnit
        val reagent = args[5] as? ReagentPreset

        val m = mStr.toDoubleOrNull()
        val eq = eqStr.toDoubleOrNull()
        val v = vStr.toDoubleOrNull()

        if (m == null || eq == null || v == null) {
            return@combine NormalityCalculationResult(isValid = false)
        }
        if (m <= 0.0 || eq <= 0.0 || v <= 0.0) {
            return@combine NormalityCalculationResult(isValid = false, warning = "Values must be greater than zero")
        }

        val massG = m * mUnit.toGrams
        val volL = v * vUnit.toLiters

        // Normality = (mass in g) / (Eq. Wt * Volume in L)
        val normality = massG / (eq * volL)
        val totalMilliEquivalents = normality * (volL * 1000.0) // mEq = N * mL

        val reagentInfo = if (reagent != null) "for ${reagent.name} (${reagent.formula})" else ""
        val breakdown = buildString {
            appendLine("1. Mass in grams (m) = $m ${mUnit.label} = ${String.format("%.6g", massG)} g")
            appendLine("2. Volume in Liters (V) = $v ${vUnit.label} = ${String.format("%.6g", volL)} L")
            appendLine("3. Equivalent Weight (EqW) = $eq g/eq")
            if (reagent != null) {
                appendLine("   • Molar Mass (Mw) = ${reagent.molarMass} g/mol, n-factor = ${reagent.nFactor}")
                appendLine("   • EqW = Mw / n = ${reagent.molarMass} / ${reagent.nFactor} = ${reagent.equivalentWeight} g/eq")
            }
            appendLine("4. N = m / (EqW × V) = ${String.format("%.6g", massG)} / ($eq × ${String.format("%.6g", volL)})")
            appendLine("   = ${String.format("%.5f", normality)} N (eq/L)")
            append("5. Total Equivalents = ${String.format("%.4f", normality * volL)} eq (${String.format("%.2f", totalMilliEquivalents)} mEq)")
        }

        NormalityCalculationResult(
            isValid = true,
            primaryValue = String.format("%.4f", normality),
            primaryUnit = "N",
            secondaryValue = "${String.format("%.2f", totalMilliEquivalents)} mEq total solute $reagentInfo".trim(),
            formulaBreakdown = breakdown,
            rawResultNumber = normality
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NormalityCalculationResult())

    // Calculation result for Mode B
    val converterResult: StateFlow<NormalityCalculationResult> = combine(
        conversionDirection, converterInputVal, converterNFactor, selectedReagent
    ) { direction, inputStr, nFactor, reagent ->
        val input = inputStr.toDoubleOrNull()
        if (input == null || input <= 0.0) {
            return@combine NormalityCalculationResult(isValid = false)
        }

        if (direction == MolarityConversionDirection.M_TO_N) {
            // N = M * n
            val normality = input * nFactor
            val breakdown = buildString {
                appendLine("Formula: Normality (N) = Molarity (M) × n-factor")
                appendLine("• Input Molarity = $input M (mol/L)")
                appendLine("• Reaction n-factor (z) = $nFactor eq/mol")
                if (reagent != null) {
                    appendLine("• Reagent: ${reagent.name} [${reagent.formula}]")
                    reagent.reactionContext?.let { appendLine("  Reaction: $it") }
                }
                append("• Calculation: $input × $nFactor = ${String.format("%.5f", normality)} N")
            }
            NormalityCalculationResult(
                isValid = true,
                primaryValue = String.format("%.4f", normality),
                primaryUnit = "N",
                secondaryValue = "Molarity: $input M × $nFactor eq/mol",
                formulaBreakdown = breakdown,
                rawResultNumber = normality
            )
        } else {
            // M = N / n
            val molarity = input / nFactor.toDouble()
            val breakdown = buildString {
                appendLine("Formula: Molarity (M) = Normality (N) / n-factor")
                appendLine("• Input Normality = $input N (eq/L)")
                appendLine("• Reaction n-factor (z) = $nFactor eq/mol")
                if (reagent != null) {
                    appendLine("• Reagent: ${reagent.name} [${reagent.formula}]")
                    reagent.reactionContext?.let { appendLine("  Reaction: $it") }
                }
                append("• Calculation: $input / $nFactor = ${String.format("%.5f", molarity)} M")
            }
            NormalityCalculationResult(
                isValid = true,
                primaryValue = String.format("%.4f", molarity),
                primaryUnit = "M",
                secondaryValue = "Normality: $input N ÷ $nFactor eq/mol",
                formulaBreakdown = breakdown,
                rawResultNumber = molarity
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NormalityCalculationResult())

    // Calculation result for Mode C: Concentrated Liquid Stock (Assay & Density)
    val stockResult: StateFlow<NormalityCalculationResult> = combine(
        listOf(stockSpecificGravity, stockPurityPercent, stockTargetNormality, stockTargetVolume, stockTargetVolUnit, eqWeightInput, selectedReagent)
    ) { args ->
        val sgStr = args[0] as String
        val purityStr = args[1] as String
        val targetNStr = args[2] as String
        val targetVStr = args[3] as String
        val targetVUnit = args[4] as VolUnit
        val eqStr = args[5] as String
        val reagent = args[6] as? ReagentPreset

        val sg = sgStr.toDoubleOrNull() // g/mL
        val purity = purityStr.toDoubleOrNull() // %
        val targetN = targetNStr.toDoubleOrNull() // N
        val targetV = targetVStr.toDoubleOrNull()
        val eq = eqStr.toDoubleOrNull()

        if (sg == null || purity == null || targetN == null || targetV == null || eq == null) {
            return@combine NormalityCalculationResult(isValid = false)
        }
        if (sg <= 0.0 || purity <= 0.0 || targetN <= 0.0 || targetV <= 0.0 || eq <= 0.0) {
            return@combine NormalityCalculationResult(isValid = false, warning = "All parameters must be positive numbers")
        }
        if (purity > 100.0) {
            return@combine NormalityCalculationResult(isValid = false, warning = "Purity cannot exceed 100%")
        }

        val targetVLiters = targetV * targetVUnit.toLiters

        // 1. Stock Normality = (Specific Gravity in g/mL * 1000 mL/L * (Purity / 100)) / Equivalent Weight
        val stockDensityGL = sg * 1000.0 // g/L
        val activeGramsPerLiter = stockDensityGL * (purity / 100.0) // g/L pure solute
        val stockNormality = activeGramsPerLiter / eq // eq/L = N

        // 2. Volume of stock required: N1 * V1 = N2 * V2  =>  V1 = (N2 * V2) / N1
        val reqStockLiters = (targetN * targetVLiters) / stockNormality
        val reqStockMl = reqStockLiters * 1000.0

        val breakdown = buildString {
            appendLine("1. Stock Reagent Active Concentration:")
            appendLine("   • Specific Gravity (d) = $sg g/mL = ${String.format("%.1f", stockDensityGL)} g/L")
            appendLine("   • Assay Purity (w/w) = $purity%")
            appendLine("   • Active Solute Concentration = ${String.format("%.1f", stockDensityGL)} × ($purity / 100) = ${String.format("%.2f", activeGramsPerLiter)} g/L")
            appendLine("   • Equivalent Weight (EqW) = $eq g/eq")
            if (reagent != null) {
                appendLine("   • Reagent: ${reagent.name} (${reagent.formula})")
            }
            appendLine("   • Stock Solution Normality (N₁) = ${String.format("%.2f", activeGramsPerLiter)} / $eq = ${String.format("%.4f", stockNormality)} N")
            appendLine("2. Dilution Formula (N₁ × V₁ = N₂ × V₂):")
            appendLine("   • Target Solution (N₂ × V₂) = $targetN N × ${String.format("%.4g", targetVLiters)} L = ${String.format("%.4g", targetN * targetVLiters)} eq")
            append("   • V₁ = (N₂ × V₂) / N₁ = ${String.format("%.4g", targetN * targetVLiters)} / ${String.format("%.4f", stockNormality)} = ${String.format("%.4f", reqStockMl)} mL")
        }

        NormalityCalculationResult(
            isValid = true,
            primaryValue = String.format("%.4f", reqStockMl),
            primaryUnit = "mL",
            secondaryValue = "Pipette into ~${String.format("%.1f", (targetVLiters * 1000.0) - reqStockMl)} mL diluent (Stock N₁ = ${String.format("%.2f", stockNormality)} N)",
            formulaBreakdown = breakdown,
            rawResultNumber = reqStockMl
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NormalityCalculationResult())

    // Legacy backwards compatibility helper for sharing string
    val result: StateFlow<String> = combine(massVolumeResult, selectedMode) { res, _ ->
        if (res.isValid) "${res.primaryValue} ${res.primaryUnit}" else ""
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    /**
     * Dynamically constructs the mathematical formula and step label for tape import
     * based on the active mode (Mass & Volume, Molarity Converter, or Concentrated Stock).
     */
    fun getExportFormula(): Pair<String, String> {
        fun formatNum(value: Double): String {
            return if (value == 0.0) "0"
            else if (value % 1.0 == 0.0 && kotlin.math.abs(value) < 1e9) value.toLong().toString()
            else {
                val s = String.format(java.util.Locale.US, "%.6g", value)
                if (s.contains(".") && !s.contains("e", ignoreCase = true)) s.trimEnd('0').trimEnd('.') else s
            }
        }

        val reagent = _selectedReagent.value

        return when (_selectedMode.value) {
            NormalityMode.MASS_VOLUME -> {
                val mVal = massInput.value.toDoubleOrNull() ?: 1.0
                val massG = mVal * massUnit.value.toGrams
                val eqVal = eqWeightInput.value.toDoubleOrNull() ?: reagent?.equivalentWeight ?: 1.0
                val vVal = volInput.value.toDoubleOrNull() ?: 1000.0
                val volL = vVal * volUnit.value.toLiters

                val fMass = formatNum(massG)
                val fEq = formatNum(eqVal)
                val fVol = formatNum(volL)

                // N = Mass(g) / (EqW * Volume(L))
                val formula = "$fMass / ($fEq * $fVol)"
                val label = if (reagent != null) "Normality of ${reagent.formula} (N)" else "Normality (N)"
                formula to label
            }
            NormalityMode.MOLARITY_CONVERTER -> {
                val inputVal = converterInputVal.value.toDoubleOrNull() ?: 1.0
                val nFactor = converterNFactor.value
                val fInput = formatNum(inputVal)
                if (conversionDirection.value == MolarityConversionDirection.M_TO_N) {
                    // N = M * n
                    val formula = "$fInput * $nFactor"
                    val label = if (reagent != null) "Normality of ${reagent.formula} (N)" else "Normality from Molarity (N)"
                    formula to label
                } else {
                    // M = N / n
                    val formula = "$fInput / $nFactor"
                    val label = if (reagent != null) "Molarity of ${reagent.formula} (M)" else "Molarity from Normality (M)"
                    formula to label
                }
            }
            NormalityMode.CONCENTRATED_STOCK -> {
                val sg = stockSpecificGravity.value.toDoubleOrNull() ?: 1.19
                val purity = stockPurityPercent.value.toDoubleOrNull() ?: 37.0
                val targetN = stockTargetNormality.value.toDoubleOrNull() ?: 1.0
                val targetV = stockTargetVolume.value.toDoubleOrNull() ?: 1000.0
                val targetVL = targetV * stockTargetVolUnit.value.toLiters
                val eq = eqWeightInput.value.toDoubleOrNull() ?: reagent?.equivalentWeight ?: 1.0

                val fTargetN = formatNum(targetN)
                val fTargetVL = formatNum(targetVL)
                val fEq = formatNum(eq)
                val fSg = formatNum(sg)
                val fPurity = formatNum(purity)

                // V1(mL) = (targetN * targetVL * 1000 * eq) / (sg * 10 * purity)
                val formula = "($fTargetN * $fTargetVL * 1000 * $fEq) / ($fSg * 10 * $fPurity)"
                val label = if (reagent != null) "Stock Vol of ${reagent.formula} for $fTargetN N (mL)" else "Stock Vol for $fTargetN N (mL)"
                formula to label
            }
        }
    }
}
