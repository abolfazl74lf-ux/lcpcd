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
    val resultLabel: String = "Calculated Result",
    val primaryValue: String = "",
    val primaryUnit: String = "",
    val secondaryValue: String = "",
    val formulaBreakdown: String = "",
    val rawResultNumber: Double = 0.0,
    val warning: String? = null
)

/**
 * Standard IUPAC atomic weights (g/mol) for chemical formula parsing.
 */
private val ATOMIC_WEIGHTS: Map<String, Double> = mapOf(
    "H" to 1.008, "He" to 4.0026,
    "Li" to 6.94, "Be" to 9.0122, "B" to 10.81, "C" to 12.011, "N" to 14.007, "O" to 15.999, "F" to 18.998, "Ne" to 20.180,
    "Na" to 22.990, "Mg" to 24.305, "Al" to 26.982, "Si" to 28.085, "P" to 30.974, "S" to 32.06, "Cl" to 35.45, "Ar" to 39.948,
    "K" to 39.098, "Ca" to 40.078, "Sc" to 44.956, "Ti" to 47.867, "V" to 50.942, "Cr" to 51.996, "Mn" to 54.938, "Fe" to 55.845,
    "Co" to 58.933, "Ni" to 58.693, "Cu" to 63.546, "Zn" to 65.38, "Ga" to 69.723, "Ge" to 72.630, "As" to 74.922, "Se" to 78.971,
    "Br" to 79.904, "Kr" to 83.798, "Rb" to 85.468, "Sr" to 87.62, "Y" to 88.906, "Zr" to 91.224, "Nb" to 92.906, "Mo" to 95.95,
    "Tc" to 98.0, "Ru" to 101.07, "Rh" to 102.91, "Pd" to 106.42, "Ag" to 107.868, "Cd" to 112.414, "In" to 114.818, "Sn" to 118.710,
    "Sb" to 121.760, "Te" to 127.60, "I" to 126.904, "Xe" to 131.293, "Cs" to 132.905, "Ba" to 137.327, "La" to 138.905, "Ce" to 140.116,
    "Pr" to 140.908, "Nd" to 144.242, "Sm" to 150.36, "Eu" to 151.964, "Gd" to 157.25, "Tb" to 158.925, "Dy" to 162.500, "Ho" to 164.930,
    "Er" to 167.259, "Tm" to 168.934, "Yb" to 173.045, "Lu" to 174.967, "Hf" to 178.49, "Ta" to 180.948, "W" to 183.84, "Re" to 186.207,
    "Os" to 190.23, "Ir" to 192.217, "Pt" to 195.084, "Au" to 196.967, "Hg" to 200.592, "Tl" to 204.38, "Pb" to 207.2, "Bi" to 208.980,
    "Th" to 232.038, "U" to 238.029
)

/**
 * Parses a chemical formula (including parentheses, brackets, and hydrates separated by `.`, `*`, `·`, or `•`)
 * and returns its exact Molar Mass (Mw) in g/mol, or null if the formula is invalid/incomplete.
 *
 * Examples:
 * - "H2SO4" -> 98.078
 * - "Ca(OH)2" -> 74.092
 * - "Al2(SO4)3" -> 342.15
 * - "CuSO4.5H2O" or "CuSO4*5H2O" -> 249.686
 */
fun calculateMolarMass(formula: String): Double? {
    val cleaned = formula.trim()
        .replace("·", ".")
        .replace("•", ".")
        .replace("*", ".")
        .replace(" ", "")
    if (cleaned.isEmpty()) return null

    val segments = cleaned.split(".")
    var totalMass = 0.0

    for (segment in segments) {
        if (segment.isEmpty()) return null

        // Parse optional leading hydrate/stoichiometric multiplier (e.g., "5H2O" or "0.5H2O")
        var idx = 0
        while (idx < segment.length && (segment[idx].isDigit() || segment[idx] == '.')) {
            idx++
        }
        val multiplier = if (idx > 0) {
            segment.substring(0, idx).toDoubleOrNull() ?: return null
        } else {
            1.0
        }
        if (multiplier <= 0.0) return null

        val coreFormula = segment.substring(idx)
        if (coreFormula.isEmpty()) return null

        val segmentMass = parseFormulaSegmentMass(coreFormula) ?: return null
        totalMass += multiplier * segmentMass
    }

    return if (totalMass > 0.0) totalMass else null
}

private fun parseFormulaSegmentMass(segment: String): Double? {
    val massStack = ArrayDeque<Double>()
    val openParenStack = ArrayDeque<Char>()
    massStack.addLast(0.0)

    var i = 0
    val n = segment.length

    while (i < n) {
        val ch = segment[i]
        when {
            ch == '(' || ch == '[' -> {
                massStack.addLast(0.0)
                openParenStack.addLast(ch)
                i++
            }
            ch == ')' || ch == ']' -> {
                if (openParenStack.isEmpty()) return null
                val expectedOpen = if (ch == ')') '(' else '['
                if (openParenStack.removeLast() != expectedOpen) return null

                i++
                val startNum = i
                while (i < n && (segment[i].isDigit() || segment[i] == '.')) {
                    i++
                }
                val mult = if (i > startNum) {
                    segment.substring(startNum, i).toDoubleOrNull() ?: return null
                } else {
                    1.0
                }
                if (mult <= 0.0) return null

                val groupMass = massStack.removeLast()
                val parentMass = massStack.removeLast()
                massStack.addLast(parentMass + groupMass * mult)
            }
            ch.isUpperCase() -> {
                val startElem = i
                i++
                while (i < n && segment[i].isLowerCase()) {
                    i++
                }
                val symbol = segment.substring(startElem, i)
                val atomicWeight = ATOMIC_WEIGHTS[symbol] ?: return null

                val startNum = i
                while (i < n && (segment[i].isDigit() || segment[i] == '.')) {
                    i++
                }
                val count = if (i > startNum) {
                    segment.substring(startNum, i).toDoubleOrNull() ?: return null
                } else {
                    1.0
                }
                if (count <= 0.0) return null

                val currentMass = massStack.removeLast()
                massStack.addLast(currentMass + atomicWeight * count)
            }
            else -> return null
        }
    }

    if (openParenStack.isNotEmpty() || massStack.size != 1) return null
    val finalMass = massStack.last()
    return if (finalMass > 0.0) finalMass else null
}

/**
 * Known analytical reagent exceptions and redox n-factors (valency / z).
 */
private val KNOWN_NFACTOR_REAGENTS: Map<String, Pair<Int, String>> = mapOf(
    "KMnO4" to (5 to "Auto-suggested: Acidic redox oxidant (z=5)"),
    "NaMnO4" to (5 to "Auto-suggested: Acidic redox oxidant (z=5)"),
    "K2Cr2O7" to (6 to "Auto-suggested: Dichromate redox oxidant (z=6)"),
    "Na2Cr2O7" to (6 to "Auto-suggested: Dichromate redox oxidant (z=6)"),
    "H3PO3" to (2 to "Auto-suggested: Diprotic phosphorous acid exception (z=2)"),
    "H3PO2" to (1 to "Auto-suggested: Monoprotic hypophosphorous acid exception (z=1)"),
    "H3BO3" to (1 to "Auto-suggested: Monoprotic boric acid (z=1)"),
    "CH3COOH" to (1 to "Auto-suggested: Monoprotic acetic acid (z=1)"),
    "HC2H3O2" to (1 to "Auto-suggested: Monoprotic acetic acid (z=1)"),
    "HCOOH" to (1 to "Auto-suggested: Monoprotic formic acid (z=1)"),
    "H2C2O4" to (2 to "Auto-suggested: Diprotic oxalic acid / redox (z=2)"),
    "C6H8O7" to (3 to "Auto-suggested: Triprotic citric acid (z=3)"),
    "H2O2" to (2 to "Auto-suggested: Peroxide redox factor (z=2)"),
    "Na2S2O3" to (1 to "Auto-suggested: Thiosulfate iodometric redox (z=1)"),
    "Na2CO3" to (2 to "Auto-suggested: Diprotic carbonate base / salt (z=2)"),
    "K2CO3" to (2 to "Auto-suggested: Diprotic carbonate base / salt (z=2)"),
    "NaHCO3" to (1 to "Auto-suggested: Monoprotic bicarbonate salt (z=1)"),
    "KHCO3" to (1 to "Auto-suggested: Monoprotic bicarbonate salt (z=1)"),
    "NH3" to (1 to "Auto-suggested: Monoprotic weak base (z=1)"),
    "NH4OH" to (1 to "Auto-suggested: Monobasic ammonium hydroxide (z=1)"),
    "Na2B4O7" to (2 to "Auto-suggested: Borax standardization base (z=2)")
)

private val CATION_OXIDATION_STATES: Map<String, Int> = mapOf(
    // +1 cations
    "Li" to 1, "Na" to 1, "K" to 1, "Rb" to 1, "Cs" to 1, "Ag" to 1, "Tl" to 1,
    // +2 cations
    "Be" to 2, "Mg" to 2, "Ca" to 2, "Sr" to 2, "Ba" to 2, "Zn" to 2, "Cd" to 2,
    "Cu" to 2, "Fe" to 2, "Mn" to 2, "Co" to 2, "Ni" to 2, "Pb" to 2, "Sn" to 2, "Hg" to 2,
    // +3 cations
    "Al" to 3, "Cr" to 3, "Bi" to 3, "Ga" to 3, "In" to 3, "Sc" to 3, "Y" to 3, "La" to 3,
    // +4 cations
    "Ti" to 4, "Zr" to 4, "Ce" to 4, "Th" to 4
)

/**
 * Predicts the Equivalence Factor (n-factor / z) from a chemical formula
 * and returns a pair of `(nFactor, explanationText)`, or null if the formula is invalid.
 */
fun suggestNFactorWithReason(formula: String): Pair<Int, String>? {
    // Only suggest when the formula itself is valid
    if (calculateMolarMass(formula) == null) return null

    val normalized = formula.trim()
        .replace("·", ".")
        .replace("•", ".")
        .replace("*", ".")
        .replace(" ", "")

    // Strip hydrate suffix (e.g., ".5H2O" or ".10H2O") to inspect the anhydrous active species
    val anhydrous = normalized.split(".").firstOrNull()?.let { firstPart ->
        var idx = 0
        while (idx < firstPart.length && (firstPart[idx].isDigit() || firstPart[idx] == '.')) {
            idx++
        }
        firstPart.substring(idx)
    } ?: return null

    if (anhydrous.isEmpty()) return null

    // 1. Check Known Exceptions & Redox Dictionary
    KNOWN_NFACTOR_REAGENTS[anhydrous]?.let { return it }
    KNOWN_NFACTOR_REAGENTS[normalized]?.let { return it }

    // Check organic carboxylic acids containing COOH groups (e.g. R-COOH)
    if (anhydrous.contains("COOH")) {
        val coohCount = Regex("COOH").findAll(anhydrous).count().coerceAtLeast(1)
        val label = when (coohCount) {
            1 -> "Monoprotic Carboxylic Acid"
            2 -> "Diprotic Carboxylic Acid"
            3 -> "Triprotic Carboxylic Acid"
            else -> "Polyprotic Carboxylic Acid"
        }
        return coohCount to "Auto-suggested: $label (z=$coohCount)"
    }

    // 2. Acids: Starts with H (and isn't H2O or H2O2)
    if (anhydrous.startsWith("H") && anhydrous != "H2O" && anhydrous != "H2O2") {
        val match = Regex("^H(\\d*)([A-Z(].*)$").find(anhydrous)
        if (match != null) {
            val hCount = match.groupValues[1].toIntOrNull() ?: 1
            val proticLabel = when (hCount) {
                1 -> "Monoprotic Acid"
                2 -> "Diprotic Acid"
                3 -> "Triprotic Acid"
                4 -> "Tetraprotic Acid"
                else -> "Polyprotic Acid"
            }
            return hCount to "Auto-suggested: $proticLabel (z=$hCount)"
        }
    }

    // 3. Bases (Hydroxides): Contains OH group(s) (e.g. NaOH, KOH, Ca(OH)2, Al(OH)3)
    val parenOhMatch = Regex("\\(OH\\)(\\d+)").find(anhydrous)
    if (parenOhMatch != null) {
        val ohCount = parenOhMatch.groupValues[1].toIntOrNull() ?: 1
        val baseLabel = when (ohCount) {
            1 -> "Monobasic Hydroxide"
            2 -> "Dibasic Hydroxide"
            3 -> "Tribasic Hydroxide"
            else -> "Hydroxide Base"
        }
        return ohCount to "Auto-suggested: $baseLabel (z=$ohCount)"
    }
    if (anhydrous.endsWith("OH") && anhydrous != "HOH") {
        return 1 to "Auto-suggested: Monobasic Hydroxide (z=1)"
    }

    // 4. Salts (Charge Balance): Estimate total positive charge of the cation
    // 4a. Check Ammonium salts: (NH4)2SO4, (NH4)3PO4, NH4Cl, NH4NO3
    val parenNh4Match = Regex("^\\(NH4\\)(\\d+)").find(anhydrous)
    if (parenNh4Match != null) {
        val nh4Count = parenNh4Match.groupValues[1].toIntOrNull() ?: 1
        return nh4Count to "Auto-suggested: Salt charge balance (z=$nh4Count)"
    }
    if (anhydrous.startsWith("NH4") && anhydrous.length > 3) {
        return 1 to "Auto-suggested: Salt charge balance (z=1)"
    }

    // 4b. Check Metal Cation at start of formula
    val cationMatch = Regex("^([A-Z][a-z]?)(\\d*)(.+)$").find(anhydrous)
    if (cationMatch != null) {
        val cationSymbol = cationMatch.groupValues[1]
        val cationSubscript = cationMatch.groupValues[2].toIntOrNull() ?: 1
        val remainder = cationMatch.groupValues[3]

        val baseOxidation = CATION_OXIDATION_STATES[cationSymbol]
        if (baseOxidation != null) {
            // Detect Fe(III) vs Fe(II) and Cu(I) vs Cu(II) from stoichiometry when clear
            val effectiveOxidation = when {
                cationSymbol == "Fe" && (
                    remainder == "Cl3" || remainder == "Br3" || remainder == "I3" ||
                    remainder == "(NO3)3" || remainder == "2(SO4)3" || remainder == "2O3" ||
                    remainder == "PO4"
                ) -> 3
                cationSymbol == "Cu" && (
                    (cationSubscript == 2 && (remainder == "O" || remainder == "S" || remainder == "SO4")) ||
                    (cationSubscript == 1 && (remainder == "Cl" || remainder == "Br" || remainder == "I" || remainder == "CN"))
                ) -> 1
                else -> baseOxidation
            }
            val totalCharge = cationSubscript * effectiveOxidation
            if (totalCharge > 0) {
                return totalCharge to "Auto-suggested: Salt charge balance (z=$totalCharge)"
            }
        }
    }

    // 5. Default fallback
    return 1 to "Auto-suggested: Default equivalence factor (z=1)"
}

/**
 * Convenience function returning the suggested n-factor (valency) for a given chemical formula.
 */
fun suggestNFactor(formula: String): Int? = suggestNFactorWithReason(formula)?.first

class NormalityViewModel : ViewModel() {

    // Current selected mode
    private val _selectedMode = MutableStateFlow(NormalityMode.MASS_VOLUME)
    val selectedMode: StateFlow<NormalityMode> = _selectedMode.asStateFlow()

    // Selected reagent from database (or null if custom)
    private val _selectedReagent = MutableStateFlow<ReagentPreset?>(null)
    val selectedReagent: StateFlow<ReagentPreset?> = _selectedReagent.asStateFlow()

    // Chemical Formula smart input & n-factor auto-suggestion explanation
    val chemicalFormulaInput = MutableStateFlow("")
    val nFactorSuggestionReason = MutableStateFlow<String?>(null)

    // Mode A: Dynamic "Solve for X" (Mass, Volume, Target Normality)
    val massInput = MutableStateFlow("")
    val massUnit = MutableStateFlow(MassUnit.Grams)
    val volInput = MutableStateFlow("")
    val volUnit = MutableStateFlow(VolUnit.Milliliters)
    val targetNormalityInput = MutableStateFlow("") // Leave empty to calculate N, or enter N to solve for Mass/Volume
    val molarMassInput = MutableStateFlow("") // Molar Mass (Mw) in g/mol
    val nFactorInput = MutableStateFlow("1")  // n-factor (Valency / Equivalence factor)
    val eqWeightInput = MutableStateFlow("")  // Computed internally as Mw / n-factor (kept for legacy compatibility)
    val customNFactor = nFactorInput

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

    /**
     * Handles real-time updates to the Chemical Formula field, automatically computing
     * Molar Mass (Mw) and suggesting the Equivalence Factor (n-factor / z).
     */
    fun onChemicalFormulaChanged(formula: String) {
        chemicalFormulaInput.value = formula
        _selectedReagent.value = null

        if (formula.isBlank()) {
            nFactorSuggestionReason.value = null
            return
        }

        val parsedMw = calculateMolarMass(formula)
        if (parsedMw != null && parsedMw > 0.0) {
            molarMassInput.value = String.format(java.util.Locale.US, "%.3f", parsedMw)
                .trimEnd('0')
                .trimEnd('.')

            val suggestion = suggestNFactorWithReason(formula)
            if (suggestion != null) {
                val (suggestedZ, reason) = suggestion
                nFactorInput.value = suggestedZ.toString()
                nFactorSuggestionReason.value = reason
                converterNFactor.value = suggestedZ.coerceIn(1, 6)

                val computedEq = parsedMw / suggestedZ.toDouble().coerceAtLeast(1.0)
                eqWeightInput.value = String.format(java.util.Locale.US, "%.4f", computedEq)
                    .trimEnd('0')
                    .trimEnd('.')
            }
        } else {
            nFactorSuggestionReason.value = null
        }
    }

    fun selectReagent(reagent: ReagentPreset) {
        _selectedReagent.value = reagent
        chemicalFormulaInput.value = reagent.formula
        molarMassInput.value = if (reagent.molarMass % 1.0 == 0.0) {
            reagent.molarMass.toInt().toString()
        } else {
            String.format(java.util.Locale.US, "%.4f", reagent.molarMass).trimEnd('0').trimEnd('.')
        }
        nFactorInput.value = reagent.nFactor.toString()
        nFactorSuggestionReason.value = suggestNFactorWithReason(reagent.formula)?.second
            ?: "Auto-suggested: ${reagent.category.label} (z=${reagent.nFactor})"
        val computedEq = reagent.molarMass / reagent.nFactor.toDouble().coerceAtLeast(1.0)
        eqWeightInput.value = if (computedEq % 1.0 == 0.0) {
            computedEq.toInt().toString()
        } else {
            String.format(java.util.Locale.US, "%.4f", computedEq).trimEnd('0').trimEnd('.')
        }
        converterNFactor.value = reagent.nFactor.coerceIn(1, 6)
    }

    fun clearSelectedReagent() {
        _selectedReagent.value = null
        chemicalFormulaInput.value = ""
        nFactorSuggestionReason.value = null
    }

    private fun resolveEquivalentWeight(mwStr: String, nfStr: String, legacyEqStr: String): Double? {
        val mw = mwStr.toDoubleOrNull()
        val nf = nfStr.toDoubleOrNull()
        return if (mw != null && nf != null && mw > 0.0 && nf > 0.0) {
            mw / nf
        } else {
            legacyEqStr.toDoubleOrNull()
        }
    }

    /**
     * Evaluates the dynamic "Solve for X" equation for Mass, Volume, and Target Normality.
     * Exactly ONE of [massInput], [volInput], or [targetNormalityInput] must be left empty.
     * Core formula: EqWeight = Mw / nFactor  ->  Normality = (Mass / EqWeight) / VolumeInLiters
     */
    fun evaluateMassVolumeSolveForX(
        mStr: String = massInput.value,
        mUnit: MassUnit = massUnit.value,
        vStr: String = volInput.value,
        vUnit: VolUnit = volUnit.value,
        nStr: String = targetNormalityInput.value,
        mwStr: String = molarMassInput.value,
        nfStr: String = nFactorInput.value,
        legacyEqStr: String = eqWeightInput.value,
        reagent: ReagentPreset? = _selectedReagent.value
    ): NormalityCalculationResult {
        val mw = mwStr.trim().toDoubleOrNull()
        val nf = nfStr.trim().toDoubleOrNull()
        val eq = resolveEquivalentWeight(mwStr.trim(), nfStr.trim(), legacyEqStr.trim())

        val isMassEmpty = mStr.isBlank()
        val isVolEmpty = vStr.isBlank()
        val isNormalityEmpty = nStr.isBlank()
        val emptyCount = listOf(isMassEmpty, isVolEmpty, isNormalityEmpty).count { it }

        if (emptyCount == 3) {
            return NormalityCalculationResult(
                isValid = false,
                warning = "Leave 1 field empty (Mass, Volume, or Target Normality) to solve for it"
            )
        }
        if (emptyCount > 1) {
            return NormalityCalculationResult(
                isValid = false,
                warning = "Please fill in any two of Mass, Volume, or Target Normality and leave only ONE empty"
            )
        }
        if (emptyCount == 0) {
            return NormalityCalculationResult(
                isValid = false,
                warning = "All 3 fields are filled. Leave Mass, Volume, or Target Normality empty to solve for X"
            )
        }
        if (eq == null || eq <= 0.0 || (mw != null && mw <= 0.0) || (nf != null && nf <= 0.0)) {
            return NormalityCalculationResult(
                isValid = false,
                warning = "Enter positive Molar Mass (Mw) and n-factor"
            )
        }

        val eqFormatted = String.format(java.util.Locale.US, "%.4f", eq).trimEnd('0').trimEnd('.')
        val reagentInfo = if (reagent != null) "for ${reagent.name} (${reagent.formula})" else ""

        // Case 1 (Missing Normality): Calculate N = (Mass / EqWeight) / V
        if (isNormalityEmpty) {
            val m = mStr.trim().toDoubleOrNull()
            val v = vStr.trim().toDoubleOrNull()
            if (m == null || v == null || m <= 0.0 || v <= 0.0) {
                return NormalityCalculationResult(isValid = false, warning = "Mass and Volume must be positive numbers")
            }

            val massG = m * mUnit.toGrams
            val volL = v * vUnit.toLiters
            val normality = (massG / eq) / volL
            val totalMilliEquivalents = normality * (volL * 1000.0)

            val breakdown = buildString {
                appendLine("Solve for: Resulting Normality (N)")
                appendLine("1. Equivalent Weight (EqW = Mw / n-factor) = $eqFormatted g/eq")
                appendLine("2. Mass in grams (m) = $m ${mUnit.label} = ${String.format(java.util.Locale.US, "%.6g", massG)} g")
                appendLine("3. Volume in Liters (V) = $v ${vUnit.label} = ${String.format(java.util.Locale.US, "%.6g", volL)} L")
                appendLine("4. N = (Mass / EqW) / V = (${String.format(java.util.Locale.US, "%.6g", massG)} / $eqFormatted) / ${String.format(java.util.Locale.US, "%.6g", volL)}")
                append("   = ${String.format(java.util.Locale.US, "%.5f", normality)} N (eq/L)")
            }

            return NormalityCalculationResult(
                isValid = true,
                resultLabel = "Resulting Normality",
                primaryValue = String.format(java.util.Locale.US, "%.4f", normality),
                primaryUnit = "N",
                secondaryValue = "EqW = $eqFormatted g/eq  •  ${String.format(java.util.Locale.US, "%.2f", totalMilliEquivalents)} mEq $reagentInfo".trim(),
                formulaBreakdown = breakdown,
                rawResultNumber = normality
            )
        }

        // Case 2 (Missing Mass): Calculate Required Mass = N * EqWeight * V
        if (isMassEmpty) {
            val targetN = nStr.trim().toDoubleOrNull()
            val v = vStr.trim().toDoubleOrNull()
            if (targetN == null || v == null || targetN <= 0.0 || v <= 0.0) {
                return NormalityCalculationResult(isValid = false, warning = "Target Normality and Volume must be positive numbers")
            }

            val volL = v * vUnit.toLiters
            val requiredMassG = targetN * eq * volL
            val requiredMassInSelectedUnit = requiredMassG / mUnit.toGrams

            val breakdown = buildString {
                appendLine("Solve for: Required Mass (${mUnit.label})")
                appendLine("1. Equivalent Weight (EqW = Mw / n-factor) = $eqFormatted g/eq")
                appendLine("2. Volume in Liters (V) = $v ${vUnit.label} = ${String.format(java.util.Locale.US, "%.6g", volL)} L")
                appendLine("3. Mass (g) = N × EqW × V = $targetN × $eqFormatted × ${String.format(java.util.Locale.US, "%.6g", volL)}")
                append("   = ${String.format(java.util.Locale.US, "%.5f", requiredMassG)} g (${String.format(java.util.Locale.US, "%.4f", requiredMassInSelectedUnit)} ${mUnit.label})")
            }

            return NormalityCalculationResult(
                isValid = true,
                resultLabel = "Required Mass",
                primaryValue = String.format(java.util.Locale.US, "%.4f", requiredMassInSelectedUnit),
                primaryUnit = mUnit.label,
                secondaryValue = "EqW = $eqFormatted g/eq  •  For $targetN N in $v ${vUnit.label} $reagentInfo".trim(),
                formulaBreakdown = breakdown,
                rawResultNumber = requiredMassInSelectedUnit
            )
        }

        // Case 3 (Missing Volume): Calculate Required Volume = (Mass / EqWeight) / N
        val m = mStr.trim().toDoubleOrNull()
        val targetN = nStr.trim().toDoubleOrNull()
        if (m == null || targetN == null || m <= 0.0 || targetN <= 0.0) {
            return NormalityCalculationResult(isValid = false, warning = "Mass and Target Normality must be positive numbers")
        }

        val massG = m * mUnit.toGrams
        val requiredVolL = (massG / eq) / targetN
        val requiredVolInSelectedUnit = requiredVolL / vUnit.toLiters

        val breakdown = buildString {
            appendLine("Solve for: Required Volume (${vUnit.label})")
            appendLine("1. Equivalent Weight (EqW = Mw / n-factor) = $eqFormatted g/eq")
            appendLine("2. Mass in grams (m) = $m ${mUnit.label} = ${String.format(java.util.Locale.US, "%.6g", massG)} g")
            appendLine("3. Volume (L) = (Mass / EqW) / N = (${String.format(java.util.Locale.US, "%.6g", massG)} / $eqFormatted) / $targetN")
            append("   = ${String.format(java.util.Locale.US, "%.5f", requiredVolL)} L (${String.format(java.util.Locale.US, "%.4f", requiredVolInSelectedUnit)} ${vUnit.label})")
        }

        return NormalityCalculationResult(
            isValid = true,
            resultLabel = "Required Volume",
            primaryValue = String.format(java.util.Locale.US, "%.4f", requiredVolInSelectedUnit),
            primaryUnit = vUnit.label,
            secondaryValue = "EqW = $eqFormatted g/eq  •  For $m ${mUnit.label} at $targetN N $reagentInfo".trim(),
            formulaBreakdown = breakdown,
            rawResultNumber = requiredVolInSelectedUnit
        )
    }

    // Reactive calculation result for Mode A (Dynamic "Solve for X")
    val massVolumeResult: StateFlow<NormalityCalculationResult> = combine(
        listOf(
            massInput,
            massUnit,
            volInput,
            volUnit,
            targetNormalityInput,
            molarMassInput,
            nFactorInput,
            eqWeightInput,
            selectedReagent
        )
    ) { args ->
        evaluateMassVolumeSolveForX(
            mStr = args[0] as String,
            mUnit = args[1] as MassUnit,
            vStr = args[2] as String,
            vUnit = args[3] as VolUnit,
            nStr = args[4] as String,
            mwStr = args[5] as String,
            nfStr = args[6] as String,
            legacyEqStr = args[7] as String,
            reagent = args[8] as? ReagentPreset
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
                append("• Calculation: $input × $nFactor = ${String.format(java.util.Locale.US, "%.5f", normality)} N")
            }
            NormalityCalculationResult(
                isValid = true,
                primaryValue = String.format(java.util.Locale.US, "%.4f", normality),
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
                append("• Calculation: $input / $nFactor = ${String.format(java.util.Locale.US, "%.5f", molarity)} M")
            }
            NormalityCalculationResult(
                isValid = true,
                primaryValue = String.format(java.util.Locale.US, "%.4f", molarity),
                primaryUnit = "M",
                secondaryValue = "Normality: $input N ÷ $nFactor eq/mol",
                formulaBreakdown = breakdown,
                rawResultNumber = molarity
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NormalityCalculationResult())

    // Calculation result for Mode C: Concentrated Liquid Stock (Assay & Density)
    val stockResult: StateFlow<NormalityCalculationResult> = combine(
        listOf(
            stockSpecificGravity,
            stockPurityPercent,
            stockTargetNormality,
            stockTargetVolume,
            stockTargetVolUnit,
            molarMassInput,
            nFactorInput,
            eqWeightInput,
            selectedReagent
        )
    ) { args ->
        val sgStr = args[0] as String
        val purityStr = args[1] as String
        val targetNStr = args[2] as String
        val targetVStr = args[3] as String
        val targetVUnit = args[4] as VolUnit
        val mwStr = args[5] as String
        val nfStr = args[6] as String
        val legacyEqStr = args[7] as String
        val reagent = args[8] as? ReagentPreset

        val sg = sgStr.toDoubleOrNull() // g/mL
        val purity = purityStr.toDoubleOrNull() // %
        val targetN = targetNStr.toDoubleOrNull() // N
        val targetV = targetVStr.toDoubleOrNull()
        val mw = mwStr.toDoubleOrNull()
        val nf = nfStr.toDoubleOrNull()
        val eq = resolveEquivalentWeight(mwStr, nfStr, legacyEqStr)

        if (sg == null || purity == null || targetN == null || targetV == null || eq == null) {
            return@combine NormalityCalculationResult(isValid = false)
        }
        if (sg <= 0.0 || purity <= 0.0 || targetN <= 0.0 || targetV <= 0.0 || eq <= 0.0 || (mw != null && mw <= 0.0) || (nf != null && nf <= 0.0)) {
            return@combine NormalityCalculationResult(isValid = false, warning = "All parameters must be positive numbers")
        }
        if (purity > 100.0) {
            return@combine NormalityCalculationResult(isValid = false, warning = "Purity cannot exceed 100%")
        }

        val targetVLiters = targetV * targetVUnit.toLiters

        // 1. Stock Normality = (Specific Gravity in g/mL * 1000 mL/L * (Purity / 100)) / (Mw / n-factor)
        val stockDensityGL = sg * 1000.0 // g/L
        val activeGramsPerLiter = stockDensityGL * (purity / 100.0) // g/L pure solute
        val stockNormality = activeGramsPerLiter / eq // eq/L = N

        // 2. Volume of stock required: N1 * V1 = N2 * V2  =>  V1 = (N2 * V2) / N1
        val reqStockLiters = (targetN * targetVLiters) / stockNormality
        val reqStockMl = reqStockLiters * 1000.0
        val eqFormatted = String.format(java.util.Locale.US, "%.4f", eq).trimEnd('0').trimEnd('.')

        val breakdown = buildString {
            appendLine("1. Stock Reagent Active Concentration:")
            appendLine("   • Specific Gravity (d) = $sg g/mL = ${String.format(java.util.Locale.US, "%.1f", stockDensityGL)} g/L")
            appendLine("   • Assay Purity (w/w) = $purity%")
            appendLine("   • Active Solute Concentration = ${String.format(java.util.Locale.US, "%.1f", stockDensityGL)} × ($purity / 100) = ${String.format(java.util.Locale.US, "%.2f", activeGramsPerLiter)} g/L")
            if (mw != null && nf != null) {
                appendLine("   • Equivalent Weight (EqW = Mw / n-factor) = $mw / $nf = $eqFormatted g/eq")
            } else {
                appendLine("   • Equivalent Weight (EqW) = $eqFormatted g/eq")
            }
            if (reagent != null) {
                appendLine("   • Reagent: ${reagent.name} (${reagent.formula})")
            }
            appendLine("   • Stock Solution Normality (N₁) = ${String.format(java.util.Locale.US, "%.2f", activeGramsPerLiter)} / $eqFormatted = ${String.format(java.util.Locale.US, "%.4f", stockNormality)} N")
            appendLine("2. Dilution Formula (N₁ × V₁ = N₂ × V₂):")
            appendLine("   • Target Solution (N₂ × V₂) = $targetN N × ${String.format(java.util.Locale.US, "%.4g", targetVLiters)} L = ${String.format(java.util.Locale.US, "%.4g", targetN * targetVLiters)} eq")
            append("   • V₁ = (N₂ × V₂) / N₁ = ${String.format(java.util.Locale.US, "%.4g", targetN * targetVLiters)} / ${String.format(java.util.Locale.US, "%.4f", stockNormality)} = ${String.format(java.util.Locale.US, "%.4f", reqStockMl)} mL")
        }

        NormalityCalculationResult(
            isValid = true,
            primaryValue = String.format(java.util.Locale.US, "%.4f", reqStockMl),
            primaryUnit = "mL",
            secondaryValue = "Eq. Weight = $eqFormatted g/eq  •  Stock N₁ = ${String.format(java.util.Locale.US, "%.2f", stockNormality)} N",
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
        val resolvedEq = resolveEquivalentWeight(molarMassInput.value, nFactorInput.value, eqWeightInput.value)
            ?: reagent?.equivalentWeight
            ?: 1.0

        return when (_selectedMode.value) {
            NormalityMode.MASS_VOLUME -> {
                val fEq = formatNum(resolvedEq)
                when {
                    massInput.value.isBlank() && targetNormalityInput.value.isNotBlank() && volInput.value.isNotBlank() -> {
                        val nVal = targetNormalityInput.value.toDoubleOrNull() ?: 1.0
                        val vVal = volInput.value.toDoubleOrNull() ?: 1000.0
                        val volL = vVal * volUnit.value.toLiters
                        val formula = "${formatNum(nVal)} * $fEq * ${formatNum(volL)}"
                        val label = if (reagent != null) "Required Mass of ${reagent.formula} (g)" else "Required Mass (g)"
                        formula to label
                    }
                    volInput.value.isBlank() && massInput.value.isNotBlank() && targetNormalityInput.value.isNotBlank() -> {
                        val mVal = massInput.value.toDoubleOrNull() ?: 1.0
                        val massG = mVal * massUnit.value.toGrams
                        val nVal = targetNormalityInput.value.toDoubleOrNull() ?: 1.0
                        val formula = "(${formatNum(massG)} / $fEq) / ${formatNum(nVal)}"
                        val label = if (reagent != null) "Required Volume of ${reagent.formula} (L)" else "Required Volume (L)"
                        formula to label
                    }
                    else -> {
                        val mVal = massInput.value.toDoubleOrNull() ?: 1.0
                        val massG = mVal * massUnit.value.toGrams
                        val vVal = volInput.value.toDoubleOrNull() ?: 1000.0
                        val volL = vVal * volUnit.value.toLiters
                        val fMass = formatNum(massG)
                        val fVol = formatNum(volL)
                        // N = Mass(g) / (EqW * Volume(L))
                        val formula = "$fMass / ($fEq * $fVol)"
                        val label = if (reagent != null) "Normality of ${reagent.formula} (N)" else "Normality (N)"
                        formula to label
                    }
                }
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

                val fTargetN = formatNum(targetN)
                val fTargetVL = formatNum(targetVL)
                val fEq = formatNum(resolvedEq)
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
