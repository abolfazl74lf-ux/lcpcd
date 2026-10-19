package com.example.ui.calculators.physical.electro

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow

data class HalfCell(
    val name: String,
    val reaction: String,
    val standardPotential: Double, // V
    val electrons: Int
)

val STANDARD_HALF_CELLS = listOf(
    HalfCell("Fluorine", "F₂ + 2e⁻ → 2F⁻", 2.87, 2),
    HalfCell("Gold(III)", "Au³⁺ + 3e⁻ → Au", 1.50, 3),
    HalfCell("Chlorine", "Cl₂ + 2e⁻ → 2Cl⁻", 1.36, 2),
    HalfCell("Oxygen (Acid)", "O₂ + 4H⁺ + 4e⁻ → 2H₂O", 1.23, 4),
    HalfCell("Bromine", "Br₂ + 2e⁻ → 2Br⁻", 1.07, 2),
    HalfCell("Silver", "Ag⁺ + e⁻ → Ag", 0.80, 1),
    HalfCell("Iron(III) / Iron(II)", "Fe³⁺ + e⁻ → Fe²⁺", 0.77, 1),
    HalfCell("Iodine", "I₂ + 2e⁻ → 2I⁻", 0.54, 2),
    HalfCell("Copper(II)", "Cu²⁺ + 2e⁻ → Cu", 0.34, 2),
    HalfCell("Standard Hydrogen (SHE)", "2H⁺ + 2e⁻ → H₂", 0.00, 2),
    HalfCell("Lead(II)", "Pb²⁺ + 2e⁻ → Pb", -0.13, 2),
    HalfCell("Tin(II)", "Sn²⁺ + 2e⁻ → Sn", -0.14, 2),
    HalfCell("Nickel(II)", "Ni²⁺ + 2e⁻ → Ni", -0.26, 2),
    HalfCell("Cobalt(II)", "Co²⁺ + 2e⁻ → Co", -0.28, 2),
    HalfCell("Iron(II)", "Fe²⁺ + 2e⁻ → Fe", -0.44, 2),
    HalfCell("Chromium(III)", "Cr³⁺ + 3e⁻ → Cr", -0.74, 2),
    HalfCell("Zinc", "Zn²⁺ + 2e⁻ → Zn", -0.76, 2),
    HalfCell("Aluminum", "Al³⁺ + 3e⁻ → Al", -1.66, 3),
    HalfCell("Magnesium", "Mg²⁺ + 2e⁻ → Mg", -2.37, 2),
    HalfCell("Sodium", "Na⁺ + e⁻ → Na", -2.71, 1),
    HalfCell("Lithium", "Li⁺ + e⁻ → Li", -3.04, 1)
)

data class PlatingMetal(
    val name: String,
    val symbol: String,
    val molarMass: Double, // g/mol
    val electrons: Int
)

val COMMON_PLATING_METALS = listOf(
    PlatingMetal("Copper (Cu²⁺)", "Cu", 63.546, 2),
    PlatingMetal("Silver (Ag⁺)", "Ag", 107.868, 1),
    PlatingMetal("Gold (Au³⁺)", "Au", 196.967, 3),
    PlatingMetal("Nickel (Ni²⁺)", "Ni", 58.693, 2),
    PlatingMetal("Zinc (Zn²⁺)", "Zn", 65.380, 2),
    PlatingMetal("Chromium (Cr³⁺)", "Cr", 51.996, 3),
    PlatingMetal("Aluminum (Al³⁺)", "Al", 26.982, 3)
)

data class ElectrochemistryUiState(
    val selectedTab: Int = 0, // 0 = Nernst Equation, 1 = Standard Potentials, 2 = Faraday's Electrolysis

    // 1. Nernst Inputs
    val standardE0Text: String = "1.10", // e.g. Daniell Cell (Cu/Zn)
    val electronsTransferredText: String = "2",
    val reactionQuotientQText: String = "0.01", // Q = [Zn2+] / [Cu2+]
    val nernstTempText: String = "25.0", // °C
    // Outputs
    val nonStandardECell: Double? = null,
    val deltaGJoules: Double? = null,
    val deltaGKj: Double? = null,
    val equilibriumK: Double? = null,
    val cellTypeStatus: String = "",
    val nernstExplanation: String = "",

    // 2. Cell Builder
    val cathodeIndex: Int = 8, // Cu2+/Cu
    val anodeIndex: Int = 16,  // Zn2+/Zn
    val builtE0Cell: Double? = null,

    // 3. Faraday's Law
    val faradaySolveMode: Int = 0, // 0 = Mass deposited, 1 = Time required, 2 = Current required
    val selectedMetalIndex: Int = 0,
    val metalMolarMassText: String = "63.546",
    val metalElectronsText: String = "2",
    val currentAmpsText: String = "5.0", // A
    val timeMinutesText: String = "30.0", // min
    val targetMassGramsText: String = "2.96",
    // Outputs
    val calculatedMassGrams: Double? = null,
    val calculatedTimeMinutes: Double? = null,
    val calculatedCurrentAmps: Double? = null,
    val totalChargeCoulombs: Double? = null,
    val molesOfElectrons: Double? = null,
    val faradayExplanation: String = ""
)

class ElectrochemistryViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(ElectrochemistryUiState())
    val uiState: StateFlow<ElectrochemistryUiState> = _uiState.asStateFlow()

    private val rGas = 8.314462618 // J / (mol * K)
    private val faradayConstant = 96485.33212 // C / mol e-

    init {
        recalculateNernst()
        recalculateBuiltCell()
        recalculateFaraday()
    }

    fun setSelectedTab(tab: Int) {
        _uiState.value = _uiState.value.copy(selectedTab = tab)
    }

    // --- NERNST ---
    fun onStandardE0Changed(text: String) {
        _uiState.value = _uiState.value.copy(standardE0Text = text)
        recalculateNernst()
    }

    fun onElectronsTransferredChanged(text: String) {
        _uiState.value = _uiState.value.copy(electronsTransferredText = text)
        recalculateNernst()
    }

    fun onReactionQuotientQChanged(text: String) {
        _uiState.value = _uiState.value.copy(reactionQuotientQText = text)
        recalculateNernst()
    }

    fun onNernstTempChanged(text: String) {
        _uiState.value = _uiState.value.copy(nernstTempText = text)
        recalculateNernst()
    }

    private fun recalculateNernst() {
        val state = _uiState.value
        val e0 = parseDouble(state.standardE0Text)
        val n = parseDouble(state.electronsTransferredText)
        val q = parseDouble(state.reactionQuotientQText)
        val tC = parseDouble(state.nernstTempText)

        if (e0 == null || n == null || q == null || tC == null || n <= 0 || q <= 0) {
            _uiState.value = state.copy(
                nonStandardECell = null,
                deltaGJoules = null,
                deltaGKj = null,
                equilibriumK = null,
                cellTypeStatus = "Enter valid E°cell, positive electrons n, and reaction quotient Q > 0.",
                nernstExplanation = ""
            )
            return
        }

        val tK = tC + 273.15
        // E_cell = E° - (RT / nF) * ln(Q)
        val nernstSlope = (rGas * tK) / (n * faradayConstant)
        val deltaV = nernstSlope * ln(q)
        val eCell = e0 - deltaV

        // ΔG = -n * F * E_cell
        val dG_Joules = -n * faradayConstant * eCell
        val dG_kJ = dG_Joules / 1000.0

        // Keq at 25°C: log10(K) = (n * E°) / 0.05916
        val logK = (n * e0 * faradayConstant) / (rGas * tK * ln(10.0))
        val keq = if (logK in -300.0..300.0) 10.0.pow(logK) else null

        val cellStatus = when {
            eCell > 0.001 -> "Galvanic / Voltaic Cell (Spontaneous, Generates Voltage)"
            eCell < -0.001 -> "Electrolytic Cell (Non-Spontaneous, Requires External Power)"
            else -> "Dead Battery / Dynamic Equilibrium (E_cell = 0 V)"
        }

        val expl = buildString {
            append("Temperature: %.2f K (%.1f °C)\n".format(tK, tC))
            append("RT / nF = (8.314 × %.1f) / (%.0f × 96485) = %.4f V\n".format(tK, n, nernstSlope))
            append("Correction term: (RT/nF)·ln(Q) = %.4f V\n".format(deltaV))
            append("E_cell = %.3f - (%.4f) = %.4f V\n".format(e0, deltaV, eCell))
            append("ΔG = -n·F·E_cell = %.2f kJ/mol\n".format(dG_kJ))
            if (keq != null) {
                append("Standard Equilibrium Constant K = %.2e".format(keq))
            }
        }

        _uiState.value = state.copy(
            nonStandardECell = eCell,
            deltaGJoules = dG_Joules,
            deltaGKj = dG_kJ,
            equilibriumK = keq,
            cellTypeStatus = cellStatus,
            nernstExplanation = expl
        )
    }

    // --- CELL BUILDER ---
    fun setCathodeIndex(idx: Int) {
        _uiState.value = _uiState.value.copy(cathodeIndex = idx)
        recalculateBuiltCell()
    }

    fun setAnodeIndex(idx: Int) {
        _uiState.value = _uiState.value.copy(anodeIndex = idx)
        recalculateBuiltCell()
    }

    private fun recalculateBuiltCell() {
        val state = _uiState.value
        val cathode = STANDARD_HALF_CELLS.getOrElse(state.cathodeIndex) { STANDARD_HALF_CELLS[0] }
        val anode = STANDARD_HALF_CELLS.getOrElse(state.anodeIndex) { STANDARD_HALF_CELLS[0] }

        // E°cell = E°cathode - E°anode
        val e0Cell = cathode.standardPotential - anode.standardPotential
        _uiState.value = state.copy(builtE0Cell = e0Cell)
    }

    fun transferBuiltCellToNernst() {
        val state = _uiState.value
        val cathode = STANDARD_HALF_CELLS.getOrElse(state.cathodeIndex) { STANDARD_HALF_CELLS[0] }
        val anode = STANDARD_HALF_CELLS.getOrElse(state.anodeIndex) { STANDARD_HALF_CELLS[0] }
        val nElectrons = kotlin.math.max(cathode.electrons, anode.electrons)

        _uiState.value = state.copy(
            selectedTab = 0,
            standardE0Text = "%.3f".format(state.builtE0Cell ?: 1.10),
            electronsTransferredText = nElectrons.toString()
        )
        recalculateNernst()
    }

    // --- FARADAY'S LAW ---
    fun setFaradaySolveMode(mode: Int) {
        _uiState.value = _uiState.value.copy(faradaySolveMode = mode)
        recalculateFaraday()
    }

    fun setPlatingMetal(idx: Int) {
        val metal = COMMON_PLATING_METALS.getOrElse(idx) { COMMON_PLATING_METALS[0] }
        _uiState.value = _uiState.value.copy(
            selectedMetalIndex = idx,
            metalMolarMassText = metal.molarMass.toString(),
            metalElectronsText = metal.electrons.toString()
        )
        recalculateFaraday()
    }

    fun onMetalMolarMassChanged(text: String) {
        _uiState.value = _uiState.value.copy(metalMolarMassText = text)
        recalculateFaraday()
    }

    fun onMetalElectronsChanged(text: String) {
        _uiState.value = _uiState.value.copy(metalElectronsText = text)
        recalculateFaraday()
    }

    fun onCurrentAmpsChanged(text: String) {
        _uiState.value = _uiState.value.copy(currentAmpsText = text)
        recalculateFaraday()
    }

    fun onTimeMinutesChanged(text: String) {
        _uiState.value = _uiState.value.copy(timeMinutesText = text)
        recalculateFaraday()
    }

    fun onTargetMassGramsChanged(text: String) {
        _uiState.value = _uiState.value.copy(targetMassGramsText = text)
        recalculateFaraday()
    }

    private fun recalculateFaraday() {
        val state = _uiState.value
        val mw = parseDouble(state.metalMolarMassText)
        val n = parseDouble(state.metalElectronsText)

        if (mw == null || n == null || mw <= 0 || n <= 0) {
            _uiState.value = state.copy(
                calculatedMassGrams = null,
                calculatedTimeMinutes = null,
                calculatedCurrentAmps = null,
                faradayExplanation = "Enter valid positive molar mass and electron transfer number."
            )
            return
        }

        when (state.faradaySolveMode) {
            0 -> {
                // Calculate Mass: m = (Mw * I * t) / (n * F)
                val currentA = parseDouble(state.currentAmpsText)
                val timeMin = parseDouble(state.timeMinutesText)
                if (currentA == null || timeMin == null || currentA < 0 || timeMin < 0) return

                val timeSec = timeMin * 60.0
                val qCoulombs = currentA * timeSec
                val molesE = qCoulombs / faradayConstant
                val massGrams = (mw * currentA * timeSec) / (n * faradayConstant)

                val expl = buildString {
                    append("Faraday's Law: m = (Mw · I · t) / (n · F)\n")
                    append("Total Charge Q = I · t = %.2f A × %.0f s = %.1f C\n".format(currentA, timeSec, qCoulombs))
                    append("Moles of electrons = Q / F = %.4f mol e⁻\n".format(molesE))
                    append("Deposited Mass = %.4f g (%.1f mg)".format(massGrams, massGrams * 1000))
                }

                _uiState.value = state.copy(
                    calculatedMassGrams = massGrams,
                    totalChargeCoulombs = qCoulombs,
                    molesOfElectrons = molesE,
                    faradayExplanation = expl
                )
            }
            1 -> {
                // Calculate Time: t = (m * n * F) / (Mw * I)
                val massG = parseDouble(state.targetMassGramsText)
                val currentA = parseDouble(state.currentAmpsText)
                if (massG == null || currentA == null || massG <= 0 || currentA <= 0) return

                val timeSec = (massG * n * faradayConstant) / (mw * currentA)
                val timeMin = timeSec / 60.0
                val qCoulombs = currentA * timeSec
                val molesE = qCoulombs / faradayConstant

                val expl = buildString {
                    append("Time required: t = (m · n · F) / (Mw · I)\n")
                    append("Total Charge Needed: Q = %.1f C\n".format(qCoulombs))
                    append("Required Time: %.2f minutes (%.1f seconds / %.2f hours)".format(timeMin, timeSec, timeMin / 60.0))
                }

                _uiState.value = state.copy(
                    calculatedTimeMinutes = timeMin,
                    totalChargeCoulombs = qCoulombs,
                    molesOfElectrons = molesE,
                    faradayExplanation = expl
                )
            }
            2 -> {
                // Calculate Current: I = (m * n * F) / (Mw * t)
                val massG = parseDouble(state.targetMassGramsText)
                val timeMin = parseDouble(state.timeMinutesText)
                if (massG == null || timeMin == null || massG <= 0 || timeMin <= 0) return

                val timeSec = timeMin * 60.0
                val currentA = (massG * n * faradayConstant) / (mw * timeSec)
                val qCoulombs = currentA * timeSec
                val molesE = qCoulombs / faradayConstant

                val expl = buildString {
                    append("Current required: I = (m · n · F) / (Mw · t)\n")
                    append("Total Charge Q = %.1f C\n".format(qCoulombs))
                    append("Required Current: %.3f A (%.1f mA)".format(currentA, currentA * 1000))
                }

                _uiState.value = state.copy(
                    calculatedCurrentAmps = currentA,
                    totalChargeCoulombs = qCoulombs,
                    molesOfElectrons = molesE,
                    faradayExplanation = expl
                )
            }
        }
    }

    private fun parseDouble(text: String): Double? {
        return text.trim().replace(',', '.').toDoubleOrNull()
    }

    fun resetInputs() {
        _uiState.value = ElectrochemistryUiState()
        recalculateNernst()
        recalculateBuiltCell()
        recalculateFaraday()
    }
}
