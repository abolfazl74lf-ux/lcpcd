package com.example.ui.calculators.speciesconcentration

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

enum class PrecursorMode(val label: String, val actionLabel: String) {
    Solid("Solid Salt", "Weigh Mass"),
    Liquid("Liquid Stock", "Pipette Volume")
}

/**
 * Expanded concentration units for advanced analytical chemistry.
 */
enum class ConcentrationUnit(
    val label: String,
    val category: String,
    val description: String
) {
    PercentWV("% w/v", "Percentage", "g per 100 mL (1% = 10 g/L)"),
    GPerL("g/L", "Mass", "Grams per liter"),
    MgPerL("mg/L (ppm)", "Mass", "Milligrams per liter (parts per million)"),
    MicrogramPerMl("µg/mL (ppm)", "Mass", "Micrograms per milliliter"),
    Ppb("ppb (µg/L)", "Trace Analytical", "Parts per billion (µg/L)"),
    Ppt("ppt (ng/L)", "Trace Analytical", "Parts per trillion (ng/L)"),
    Molar("M (mol/L)", "Molar", "Moles per liter"),
    MilliMolar("mM (mmol/L)", "Molar", "Millimoles per liter (10⁻³ M)"),
    MicroMolar("µM (µmol/L)", "Molar", "Micromoles per liter (10⁻⁶ M)"),
    NanoMolar("nM (nmol/L)", "Molar", "Nanomoles per liter (10⁻⁹ M)");

    /**
     * Normalizes the user's input concentration value into base unit `g/L`.
     * Exact analytical conversion rules:
     * - % w/v -> multiply by 10 to get g/L
     * - g/L -> multiply by 1 to get g/L
     * - mg/L (ppm) or µg/mL -> multiply by 10^-3 to get g/L
     * - ppb (µg/L) -> multiply by 10^-6 to get g/L
     * - ppt (ng/L) -> multiply by 10^-9 to get g/L
     * - M (mol/L) -> multiply by (1.0 * Target Molar Mass) to get g/L
     * - mM (mmol/L) -> multiply by (10^-3 * Target Molar Mass) to get g/L
     * - µM (µmol/L) -> multiply by (10^-6 * Target Molar Mass) to get g/L
     * - nM (nmol/L) -> multiply by (10^-9 * Target Molar Mass) to get g/L
     */
    fun toGramsPerLiter(value: Double, targetMolarMass: Double): Double {
        return when (this) {
            PercentWV -> value * 10.0
            GPerL -> value
            MgPerL, MicrogramPerMl -> value * 1e-3
            Ppb -> value * 1e-6
            Ppt -> value * 1e-9
            Molar -> value * targetMolarMass
            MilliMolar -> value * 1e-3 * targetMolarMass
            MicroMolar -> value * 1e-6 * targetMolarMass
            NanoMolar -> value * 1e-9 * targetMolarMass
        }
    }
}

enum class VolumeUnit(val label: String, val toLiters: Double) {
    Milliliters("mL", 0.001),
    Liters("L", 1.0),
    Microliters("µL", 0.000001)
}

data class FormattedQuantity(
    val primaryValue: String,
    val primaryUnit: String,
    val secondaryDisplay: String
)

val DEFAULT_RECENT_PRECURSORS = listOf(
    "CuSO4",
    "(NH4)2SO4",
    "FeCl3",
    "KMnO4",
    "CaCl2.2H2O"
)

private const val MAX_RECENT_PRECURSORS = 5

data class SpeciesConcentrationState(
    val precursorMode: PrecursorMode = PrecursorMode.Solid,
    val formulaInput: String = "CuSO4",
    val recentPrecursors: List<String> = DEFAULT_RECENT_PRECURSORS,
    val parsedElements: List<String> = emptyList(),
    val elementCounts: Map<String, Int> = emptyMap(),
    val totalMolarMass: Double = 0.0,
    val selectedTargetElements: Set<String> = setOf("Cu"),
    val combinedTargetFormula: String = "Cu",
    val combinedTargetMolarMass: Double = 63.546,
    val massFraction: Double = 0.0,
    val stockConcentrationPercent: String = "12.5",
    val stockDensity: String = "1.0",
    val targetConcentration: String = "100",
    val concentrationUnit: ConcentrationUnit = ConcentrationUnit.MgPerL,
    val targetVolume: String = "500",
    val volumeUnit: VolumeUnit = VolumeUnit.Milliliters,
    // Solid precursor outputs
    val requiredCompoundMassGrams: Double? = null,
    val requiredCompoundMassMg: Double? = null,
    val formattedCompoundMass: FormattedQuantity? = null,
    // Liquid stock precursor outputs
    val requiredPipetteVolumeMl: Double? = null,
    val requiredPipetteVolumeMicroL: Double? = null,
    val formattedPipetteVolume: FormattedQuantity? = null,
    val effectiveStockSpeciesConcMgPerL: Double? = null,
    val effectiveStockSpeciesConcGPerL: Double? = null,
    val effectiveStockMolarity: Double? = null,
    // Target species outputs
    val targetElementMassGrams: Double? = null,
    val targetElementMoles: Double? = null,
    val targetElementConcGPerL: Double? = null,
    val errorMessage: String? = null,
    val isFormulaValid: Boolean = false
) {
    val selectedTargetElementDisplay: String
        get() = if (combinedTargetFormula.isNotEmpty()) combinedTargetFormula else selectedTargetElements.joinToString(", ")
}

class SpeciesConcentrationViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(SpeciesConcentrationState())
    val uiState: StateFlow<SpeciesConcentrationState> = _uiState.asStateFlow()

    private var recentPrecursorDebounceJob: Job? = null

    init {
        // Initialize with default formula "CuSO4"
        updateFormula("CuSO4")
    }

    /**
     * Adds a valid chemical formula to the front of [SpeciesConcentrationState.recentPrecursors],
     * deduplicating and capping at [MAX_RECENT_PRECURSORS] (5 items).
     */
    fun addRecentPrecursor(formula: String) {
        val clean = formula.trim()
        if (clean.isEmpty()) return
        val counts = try {
            ChemicalFormulaParser.parseFormula(clean)
        } catch (_: Exception) {
            emptyMap()
        }
        if (counts.isEmpty() || !ChemicalFormulaParser.isValidFormula(counts)) return

        val updatedList = buildList {
            add(clean)
            _uiState.value.recentPrecursors.forEach { existing ->
                if (!existing.equals(clean, ignoreCase = true)) {
                    add(existing)
                }
            }
        }.take(MAX_RECENT_PRECURSORS)

        _uiState.value = _uiState.value.copy(recentPrecursors = updatedList)
    }

    /**
     * Called when a user taps a chip in the "Recent Precursors:" row.
     * Auto-fills the formula field and moves the selected formula to the front of recent history.
     */
    fun selectRecentPrecursor(formula: String) {
        recentPrecursorDebounceJob?.cancel()
        updateFormula(formula)
        addRecentPrecursor(formula)
    }

    /**
     * Immediately commits the current valid formula to the recent precursors list (e.g., on keyboard Done/Next).
     */
    fun commitCurrentPrecursorToRecent() {
        recentPrecursorDebounceJob?.cancel()
        val current = _uiState.value
        if (current.isFormulaValid && current.formulaInput.isNotBlank()) {
            addRecentPrecursor(current.formulaInput)
        }
    }

    fun setPrecursorMode(mode: PrecursorMode) {
        val updated = _uiState.value.copy(precursorMode = mode)
        val finalState = if (mode == PrecursorMode.Liquid && updated.formulaInput == "CuSO4") {
            updated.copy(
                formulaInput = "NaOCl",
                stockConcentrationPercent = "12.5",
                targetConcentration = "200"
            )
        } else if (mode == PrecursorMode.Solid && updated.formulaInput == "NaOCl") {
            updated.copy(
                formulaInput = "CuSO4",
                targetConcentration = "100"
            )
        } else {
            updated
        }
        _uiState.value = finalState
        updateFormula(finalState.formulaInput)
    }

    fun updateFormula(newFormula: String) {
        recentPrecursorDebounceJob?.cancel()
        val trimmed = newFormula.trim()
        if (trimmed.isEmpty()) {
            _uiState.value = _uiState.value.copy(
                formulaInput = newFormula,
                parsedElements = emptyList(),
                elementCounts = emptyMap(),
                totalMolarMass = 0.0,
                selectedTargetElements = emptySet(),
                combinedTargetFormula = "",
                combinedTargetMolarMass = 0.0,
                massFraction = 0.0,
                requiredCompoundMassGrams = null,
                requiredCompoundMassMg = null,
                formattedCompoundMass = null,
                requiredPipetteVolumeMl = null,
                requiredPipetteVolumeMicroL = null,
                formattedPipetteVolume = null,
                targetElementMassGrams = null,
                targetElementMoles = null,
                targetElementConcGPerL = null,
                errorMessage = null,
                isFormulaValid = false
            )
            return
        }

        try {
            val counts = ChemicalFormulaParser.parseFormula(trimmed)
            if (counts.isEmpty()) {
                _uiState.value = _uiState.value.copy(
                    formulaInput = newFormula,
                    parsedElements = emptyList(),
                    elementCounts = emptyMap(),
                    totalMolarMass = 0.0,
                    selectedTargetElements = emptySet(),
                    combinedTargetFormula = "",
                    combinedTargetMolarMass = 0.0,
                    massFraction = 0.0,
                    requiredCompoundMassGrams = null,
                    requiredCompoundMassMg = null,
                    formattedCompoundMass = null,
                    requiredPipetteVolumeMl = null,
                    requiredPipetteVolumeMicroL = null,
                    formattedPipetteVolume = null,
                    errorMessage = "Could not parse chemical formula",
                    isFormulaValid = false
                )
                return
            }

            val isValid = ChemicalFormulaParser.isValidFormula(counts)
            if (!isValid) {
                val unknown = counts.keys.filter { !ChemicalFormulaParser.PERIODIC_TABLE.containsKey(it) }
                _uiState.value = _uiState.value.copy(
                    formulaInput = newFormula,
                    parsedElements = emptyList(),
                    elementCounts = emptyMap(),
                    totalMolarMass = 0.0,
                    selectedTargetElements = emptySet(),
                    combinedTargetFormula = "",
                    combinedTargetMolarMass = 0.0,
                    massFraction = 0.0,
                    requiredCompoundMassGrams = null,
                    requiredCompoundMassMg = null,
                    formattedCompoundMass = null,
                    requiredPipetteVolumeMl = null,
                    requiredPipetteVolumeMicroL = null,
                    formattedPipetteVolume = null,
                    errorMessage = "Unrecognized element(s): ${unknown.joinToString(", ")}",
                    isFormulaValid = false
                )
                return
            }

            val molarMass = ChemicalFormulaParser.calculateMolarMass(counts)
            val elements = counts.keys.toList()

            // Retain currently selected elements that still exist in the new formula
            val currentSelected = _uiState.value.selectedTargetElements.filter { elements.contains(it) }.toSet()
            val newSelected = if (currentSelected.isNotEmpty()) {
                currentSelected
            } else {
                val defaultElem = elements.firstOrNull { it != "O" && it != "H" } ?: elements.firstOrNull()
                if (defaultElem != null) setOf(defaultElem) else emptySet()
            }

            val combinedFormula = ChemicalFormulaParser.formatCombinedFormula(newSelected, counts)
            val combinedMass = ChemicalFormulaParser.calculateCombinedTargetMass(newSelected, counts)
            val fraction = if (molarMass > 0.0) combinedMass / molarMass else 0.0

            val updated = _uiState.value.copy(
                formulaInput = newFormula,
                parsedElements = elements,
                elementCounts = counts,
                totalMolarMass = molarMass,
                selectedTargetElements = newSelected,
                combinedTargetFormula = combinedFormula,
                combinedTargetMolarMass = combinedMass,
                massFraction = fraction,
                errorMessage = null,
                isFormulaValid = true
            )

            _uiState.value = calculateRequiredQuantities(updated)

            // Auto-save valid formula to Recent Precursors after brief typing pause
            recentPrecursorDebounceJob = viewModelScope.launch {
                delay(700L)
                addRecentPrecursor(trimmed)
            }
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(
                formulaInput = newFormula,
                errorMessage = e.message ?: "Invalid formula syntax",
                isFormulaValid = false
            )
        }
    }

    fun toggleTargetElement(element: String) {
        val current = _uiState.value
        if (!current.parsedElements.contains(element)) return

        val newSelection = if (current.selectedTargetElements.contains(element)) {
            current.selectedTargetElements - element
        } else {
            current.selectedTargetElements + element
        }

        applyElementSelection(newSelection)
    }

    fun selectTargetElements(elements: Set<String>) {
        val current = _uiState.value
        val validElements = elements.filter { current.parsedElements.contains(it) }.toSet()
        applyElementSelection(validElements)
    }

    private fun applyElementSelection(selection: Set<String>) {
        val current = _uiState.value
        val combinedFormula = ChemicalFormulaParser.formatCombinedFormula(selection, current.elementCounts)
        val combinedMass = ChemicalFormulaParser.calculateCombinedTargetMass(selection, current.elementCounts)
        val fraction = if (current.totalMolarMass > 0.0) combinedMass / current.totalMolarMass else 0.0

        val updated = current.copy(
            selectedTargetElements = selection,
            combinedTargetFormula = combinedFormula,
            combinedTargetMolarMass = combinedMass,
            massFraction = fraction
        )
        _uiState.value = calculateRequiredQuantities(updated)
    }

    fun updateStockConcentrationPercent(percent: String) {
        val updated = _uiState.value.copy(stockConcentrationPercent = percent)
        _uiState.value = calculateRequiredQuantities(updated)
    }

    fun updateStockDensity(density: String) {
        val updated = _uiState.value.copy(stockDensity = density)
        _uiState.value = calculateRequiredQuantities(updated)
    }

    fun updateTargetConcentration(concStr: String) {
        val updated = _uiState.value.copy(targetConcentration = concStr)
        _uiState.value = calculateRequiredQuantities(updated)
    }

    fun updateConcentrationUnit(unit: ConcentrationUnit) {
        val updated = _uiState.value.copy(concentrationUnit = unit)
        _uiState.value = calculateRequiredQuantities(updated)
    }

    fun updateTargetVolume(volStr: String) {
        val updated = _uiState.value.copy(targetVolume = volStr)
        _uiState.value = calculateRequiredQuantities(updated)
    }

    fun updateVolumeUnit(unit: VolumeUnit) {
        val updated = _uiState.value.copy(volumeUnit = unit)
        _uiState.value = calculateRequiredQuantities(updated)
    }

    fun applyPreset(
        formula: String,
        targetElems: Set<String>,
        conc: String,
        unit: ConcentrationUnit,
        mode: PrecursorMode = PrecursorMode.Solid,
        stockPercent: String = "12.5"
    ) {
        _uiState.value = _uiState.value.copy(
            precursorMode = mode,
            stockConcentrationPercent = stockPercent,
            targetConcentration = conc,
            concentrationUnit = unit
        )
        updateFormula(formula)
        selectTargetElements(targetElems)
    }

    /**
     * Normalized stoichiometric mass & volume calculation with auto-unit scaling.
     */
    private fun calculateRequiredQuantities(state: SpeciesConcentrationState): SpeciesConcentrationState {
        val concVal = state.targetConcentration.toDoubleOrNull()
        val volVal = state.targetVolume.toDoubleOrNull()

        if (concVal == null || volVal == null || concVal <= 0.0 || volVal <= 0.0 ||
            state.selectedTargetElements.isEmpty() || state.massFraction <= 0.0 || state.totalMolarMass <= 0.0
        ) {
            return state.copy(
                requiredCompoundMassGrams = null,
                requiredCompoundMassMg = null,
                formattedCompoundMass = null,
                requiredPipetteVolumeMl = null,
                requiredPipetteVolumeMicroL = null,
                formattedPipetteVolume = null,
                effectiveStockSpeciesConcMgPerL = null,
                effectiveStockSpeciesConcGPerL = null,
                effectiveStockMolarity = null,
                targetElementMassGrams = null,
                targetElementMoles = null,
                targetElementConcGPerL = null
            )
        }

        val volumeInLiters = volVal * state.volumeUnit.toLiters
        val targetSpeciesMolarMass = state.combinedTargetMolarMass

        // STEP 1: Normalize target concentration to standard base unit: g/L
        val targetConcGPerL = state.concentrationUnit.toGramsPerLiter(concVal, targetSpeciesMolarMass)

        // STEP 2: Compute absolute mass of target species needed in solution
        val targetElementMassGrams = targetConcGPerL * volumeInLiters
        val targetElementMoles = if (targetSpeciesMolarMass > 0) targetElementMassGrams / targetSpeciesMolarMass else 0.0

        // STEP 3: Solid Precursor Mass (grams) = Target Mass (grams) / Mass Fraction
        val compoundMassGrams = targetElementMassGrams / state.massFraction
        val compoundMassMg = compoundMassGrams * 1000.0
        val formattedMass = calculateMass(
            targetConcentration = concVal,
            concentrationUnit = state.concentrationUnit,
            targetVolumeLiters = volumeInLiters,
            targetSpeciesMolarMass = targetSpeciesMolarMass,
            compoundMassFraction = state.massFraction
        )

        // STEP 4: Liquid Precursor Volume via C1V1 = C2V2
        val stockPercentVal = state.stockConcentrationPercent.toDoubleOrNull()
        val stockDensityVal = state.stockDensity.toDoubleOrNull()?.coerceAtLeast(0.01) ?: 1.0

        val effectiveStockSpeciesConcGPerL: Double?
        val effectiveStockSpeciesConcMgPerL: Double?
        val effectiveStockMolarity: Double?
        val requiredPipetteVolumeMl: Double?
        val requiredPipetteVolumeMicroL: Double?
        val formattedVolume: FormattedQuantity?

        if (stockPercentVal != null && stockPercentVal > 0.0) {
            // Stock compound concentration in g/L = stock% * 10 * density
            val stockCompoundConcGPerL = stockPercentVal * 10.0 * stockDensityVal
            val speciesGPerL = stockCompoundConcGPerL * state.massFraction
            effectiveStockSpeciesConcGPerL = speciesGPerL
            effectiveStockSpeciesConcMgPerL = speciesGPerL * 1000.0
            effectiveStockMolarity = if (targetSpeciesMolarMass > 0) speciesGPerL / targetSpeciesMolarMass else null

            // Pipette volume in Liters = targetElementMassGrams / effectiveStockSpeciesConcGPerL
            val pipetteLiters = if (speciesGPerL > 0) targetElementMassGrams / speciesGPerL else null
            requiredPipetteVolumeMl = pipetteLiters?.times(1000.0)
            requiredPipetteVolumeMicroL = requiredPipetteVolumeMl?.times(1000.0)
            formattedVolume = requiredPipetteVolumeMl?.let { formatVolumeAuto(it) }
        } else {
            effectiveStockSpeciesConcGPerL = null
            effectiveStockSpeciesConcMgPerL = null
            effectiveStockMolarity = null
            requiredPipetteVolumeMl = null
            requiredPipetteVolumeMicroL = null
            formattedVolume = null
        }

        return state.copy(
            requiredCompoundMassGrams = compoundMassGrams,
            requiredCompoundMassMg = compoundMassMg,
            formattedCompoundMass = formattedMass,
            requiredPipetteVolumeMl = requiredPipetteVolumeMl,
            requiredPipetteVolumeMicroL = requiredPipetteVolumeMicroL,
            formattedPipetteVolume = formattedVolume,
            effectiveStockSpeciesConcGPerL = effectiveStockSpeciesConcGPerL,
            effectiveStockSpeciesConcMgPerL = effectiveStockSpeciesConcMgPerL,
            effectiveStockMolarity = effectiveStockMolarity,
            targetElementMassGrams = targetElementMassGrams,
            targetElementMoles = targetElementMoles,
            targetElementConcGPerL = targetConcGPerL
        )
    }

    /**
     * Dynamically constructs the mathematical formula and step label for tape import.
     */
    fun getExportFormula(state: SpeciesConcentrationState): Pair<String, String> {
        fun formatNum(value: Double): String {
            return if (value == 0.0) "0"
            else if (value % 1.0 == 0.0 && kotlin.math.abs(value) < 1e9) value.toLong().toString()
            else {
                val s = String.format(Locale.US, "%.6g", value)
                if (s.contains(".") && !s.contains("e", ignoreCase = true)) s.trimEnd('0').trimEnd('.') else s
            }
        }

        val concVal = state.targetConcentration.toDoubleOrNull() ?: 100.0
        val volVal = state.targetVolume.toDoubleOrNull() ?: 500.0
        val volumeInLiters = volVal * state.volumeUnit.toLiters
        val targetSpeciesMolarMass = if (state.combinedTargetMolarMass > 0) state.combinedTargetMolarMass else 1.0
        val targetConcGPerL = state.concentrationUnit.toGramsPerLiter(concVal, targetSpeciesMolarMass)
        val fraction = if (state.massFraction > 0.0) state.massFraction else 1.0

        val targetFormula = state.formulaInput.trim().ifEmpty { "Species" }
        val targetElem = state.selectedTargetElementDisplay.ifEmpty { "Target" }

        return if (state.precursorMode == PrecursorMode.Solid) {
            // Solid Salt: Mass (g) = (TargetConc_g_L * Volume_L) / MassFraction
            val fConc = formatNum(targetConcGPerL)
            val fVol = formatNum(volumeInLiters)
            val fFraction = formatNum(fraction)
            val formula = "($fConc * $fVol) / $fFraction"
            val label = "Mass of $targetFormula for [$targetElem] (g)"
            formula to label
        } else {
            // Liquid Stock: Pipette Vol (mL) = (Target Mass (g) * 1000) / Stock Conc (g/L)
            val stockPercentVal = state.stockConcentrationPercent.toDoubleOrNull() ?: 12.5
            val stockDensityVal = state.stockDensity.toDoubleOrNull()?.coerceAtLeast(0.01) ?: 1.0
            val stockCompoundConcGPerL = stockPercentVal * 10.0 * stockDensityVal
            val speciesGPerL = stockCompoundConcGPerL * fraction

            val fConc = formatNum(targetConcGPerL)
            val fVol = formatNum(volumeInLiters)
            val fSpeciesGPerL = formatNum(if (speciesGPerL > 0) speciesGPerL else 1.0)

            val formula = "($fConc * $fVol * 1000) / $fSpeciesGPerL"
            val label = "Pipette Vol of $targetFormula for [$targetElem] (mL)"
            formula to label
        }
    }

    /**
     * Adaptive Pipette Volume auto-unit scaling:
     * - If volume < 0.001 mL (1 µL): display as nL (multiply by 1,000,000)
     * - If volume < 1 mL: display as µL (multiply by 1,000)
     * - Otherwise: display as mL
     */
    private fun formatVolumeAuto(ml: Double): FormattedQuantity {
        return when {
            ml < 0.001 -> {
                val nl = ml * 1e6
                FormattedQuantity(
                    primaryValue = String.format(Locale.US, "%.2f", nl),
                    primaryUnit = "nL",
                    secondaryDisplay = String.format(Locale.US, "(%.4f µL)", ml * 1000.0)
                )
            }
            ml < 1.0 -> {
                val ul = ml * 1e3
                FormattedQuantity(
                    primaryValue = String.format(Locale.US, "%.2f", ul),
                    primaryUnit = "µL",
                    secondaryDisplay = String.format(Locale.US, "(%.4f mL)", ml)
                )
            }
            ml < 1000.0 -> {
                FormattedQuantity(
                    primaryValue = String.format(Locale.US, "%.3f", ml),
                    primaryUnit = "mL",
                    secondaryDisplay = String.format(Locale.US, "(%.1f µL)", ml * 1000.0)
                )
            }
            else -> {
                FormattedQuantity(
                    primaryValue = String.format(Locale.US, "%.3f", ml / 1000.0),
                    primaryUnit = "L",
                    secondaryDisplay = String.format(Locale.US, "(%.0f mL)", ml)
                )
            }
        }
    }

    fun getPreparationProtocol(): String {
        val state = _uiState.value
        val speciesDisplay = state.selectedTargetElementDisplay
        val formula = state.formulaInput.trim()
        val conc = "${state.targetConcentration} ${state.concentrationUnit.label}"
        val vol = "${state.targetVolume} ${state.volumeUnit.label}"

        return if (state.precursorMode == PrecursorMode.Solid) {
            val formatted = state.formattedCompoundMass ?: return ""
            val massStr = "${formatted.primaryValue} ${formatted.primaryUnit} ${formatted.secondaryDisplay}"

            """
                Species Concentration Preparation Protocol (Solid Salt):
                -------------------------------------------------------
                • Target Species: $speciesDisplay at $conc
                • Desired Solution Volume: $vol
                • Precursor Salt: $formula (Molar Mass: ${String.format(Locale.US, "%.3f", state.totalMolarMass)} g/mol)
                • Elemental Mass Fraction of $speciesDisplay: ${String.format(Locale.US, "%.2f%%", state.massFraction * 100)}

                Procedure:
                1. Accurately weigh $massStr of high-purity $formula on an analytical balance.
                2. Transfer quantitatively into a volumetric flask.
                3. Dissolve in ~80% of solvent (${state.volumeUnit.label}) with stirring.
                4. Dilute up to the calibration mark of $vol and mix thoroughly.
            """.trimIndent()
        } else {
            val formatted = state.formattedPipetteVolume ?: return ""
            val pipetteStr = "${formatted.primaryValue} ${formatted.primaryUnit} ${formatted.secondaryDisplay}"

            """
                Species Concentration Preparation Protocol (Liquid Stock):
                ---------------------------------------------------------
                • Target Species: $speciesDisplay at $conc
                • Desired Solution Volume: $vol
                • Stock Solution: $formula at ${state.stockConcentrationPercent}% (Density: ${state.stockDensity} g/mL)
                • Effective Concentration of $speciesDisplay in Stock: ${String.format(Locale.US, "%.1f mg/L (ppm)", state.effectiveStockSpeciesConcMgPerL ?: 0.0)}
                • Required Stock Volume to Pipette: $pipetteStr

                Procedure:
                1. Fill volumetric flask with approximately half of the solvent (${state.volumeUnit.label}).
                2. Using a calibrated micropipette, draw exactly $pipetteStr of ${state.stockConcentrationPercent}% $formula stock solution.
                3. Transfer the aliquot carefully into the flask.
                4. Fill with solvent up to the $vol calibration meniscus line and invert repeatedly to ensure homogeneous mixing.
            """.trimIndent()
        }
    }

    companion object {
        /**
         * Normalized Stoichiometric Calculation & Dynamic Output Scaling:
         *
         * Conversion rules to standard base unit (g/L):
         * - % w/v -> multiply by 10 to get g/L
         * - µM -> multiply by (10^-6 * Target Molar Mass) to get g/L
         * - nM -> multiply by (10^-9 * Target Molar Mass) to get g/L
         * - ppb (µg/L) -> multiply by 10^-6 to get g/L
         * - ppt (ng/L) -> multiply by 10^-9 to get g/L
         *
         * Dynamic Output Scaling:
         * - If mass < 0.001 g: display as µg (multiply by 1,000,000)
         * - If mass is between 0.001 g and 1 g: display as mg (multiply by 1,000)
         * - Otherwise: display as g
         */
        fun calculateMass(
            targetConcentration: Double,
            concentrationUnit: ConcentrationUnit,
            targetVolumeLiters: Double,
            targetSpeciesMolarMass: Double,
            compoundMassFraction: Double
        ): FormattedQuantity {
            // STEP 1: Normalize target concentration to standard base unit: g/L
            val targetConcGPerL = concentrationUnit.toGramsPerLiter(targetConcentration, targetSpeciesMolarMass)

            // STEP 2: Compute absolute mass of target species needed in solution (grams)
            val targetElementMassGrams = targetConcGPerL * targetVolumeLiters

            // STEP 3: Solid Precursor Mass (grams) = Target Mass (grams) / Mass Fraction
            val compoundMassGrams = if (compoundMassFraction > 0.0) targetElementMassGrams / compoundMassFraction else 0.0

            // STEP 4: Dynamic Output Scaling (Auto-Unit Formatting)
            return when {
                compoundMassGrams < 0.001 -> {
                    val ug = compoundMassGrams * 1_000_000.0
                    FormattedQuantity(
                        primaryValue = String.format(Locale.US, "%.2f", ug),
                        primaryUnit = "µg",
                        secondaryDisplay = String.format(Locale.US, "(%.6f g)", compoundMassGrams)
                    )
                }
                compoundMassGrams < 1.0 -> {
                    val mg = compoundMassGrams * 1000.0
                    FormattedQuantity(
                        primaryValue = String.format(Locale.US, "%.3f", mg),
                        primaryUnit = "mg",
                        secondaryDisplay = String.format(Locale.US, "(%.5f g)", compoundMassGrams)
                    )
                }
                else -> {
                    FormattedQuantity(
                        primaryValue = String.format(Locale.US, "%.4f", compoundMassGrams),
                        primaryUnit = "g",
                        secondaryDisplay = String.format(Locale.US, "(%.1f mg)", compoundMassGrams * 1000.0)
                    )
                }
            }
        }
    }
}
