package com.example.ui.calculators.physical.colligative

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class SoluteType(val label: String, val vanTHoffFactor: Double) {
    NON_ELECTROLYTE("Non-electrolyte (Glucose, Urea)", 1.0),
    NACL("NaCl (i ≈ 1.9)", 1.9),
    CACL2("CaCl₂ (i ≈ 2.7)", 2.7),
    MGSO4("MgSO₄ (i ≈ 1.3)", 1.3),
    AL2SO43("Al₂(SO₄)₃ (i ≈ 4.2)", 4.2),
    CUSTOM("Custom i factor", 1.0)
}

data class SolventProperty(
    val name: String,
    val kf: Double, // °C * kg / mol
    val tf: Double, // °C normal freezing pt
    val kb: Double, // °C * kg / mol
    val tb: Double  // °C normal boiling pt
)

val COMMON_SOLVENTS = listOf(
    SolventProperty("Water (H₂O)", 1.853, 0.0, 0.512, 100.0),
    SolventProperty("Benzene (C₆H₆)", 5.12, 5.5, 2.53, 80.1),
    SolventProperty("Ethanol (C₂H₅OH)", 1.99, -114.1, 1.22, 78.4),
    SolventProperty("Chloroform (CHCl₃)", 4.68, -63.5, 3.63, 61.2),
    SolventProperty("Cyclohexane (C₆H₁₂)", 20.0, 6.5, 2.79, 80.7),
    SolventProperty("Acetic Acid (CH₃COOH)", 3.90, 16.6, 3.07, 117.9),
    SolventProperty("Camphor (C₁₀H₁₆O)", 39.7, 179.8, 5.61, 204.0)
)

data class ColligativeUiState(
    val selectedTab: Int = 0, // 0 = Osmotic Pressure, 1 = Freezing & Boiling, 2 = Raoult's Law

    // 1. Osmotic Pressure
    val soluteType: SoluteType = SoluteType.NACL,
    val customIFactorText: String = "2.0",
    val molarityText: String = "0.154", // Physiological saline
    val osmoticTempText: String = "37.0", // °C
    val osmoticPiAtm: Double? = null,
    val osmoticPiBar: Double? = null,
    val osmoticPiKpa: Double? = null,
    val osmoticPiMmhg: Double? = null,
    val osmolarity: Double? = null,
    val tonicityNotes: String = "",

    // 2. Freezing & Boiling
    val selectedSolventIndex: Int = 0,
    val fbMolalityText: String = "1.0", // mol/kg
    val fbCustomIFactorText: String = "1.0",
    val deltaTf: Double? = null,
    val newTf: Double? = null,
    val deltaTb: Double? = null,
    val newTb: Double? = null,
    val fbExplanation: String = "",

    // Molar Mass Determination sub-mode
    val isMwSolveMode: Boolean = false,
    val soluteMassGramsText: String = "5.0",
    val solventMassGramsText: String = "100.0",
    val measuredDeltaTText: String = "0.515", // °C
    val isFreezingForMw: Boolean = true,
    val solvedMw: Double? = null,

    // 3. Raoult's Law
    val raoultMode: Int = 0, // 0 = Non-volatile solute, 1 = Binary volatile mixture
    val pureVaporPressureText: String = "23.76", // mmHg (Water at 25°C)
    val soluteMoleFractionText: String = "0.05",
    val loweredVaporPressure: Double? = null,
    val solutionVaporPressure: Double? = null,

    // Binary Volatile
    val pA0Text: String = "100.0", // mmHg
    val pB0Text: String = "40.0",  // mmHg
    val xAText: String = "0.6",
    val totalVaporPressure: Double? = null,
    val yA: Double? = null,
    val yB: Double? = null,
    val raoultExplanation: String = ""
)

class ColligativePropertiesViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(ColligativeUiState())
    val uiState: StateFlow<ColligativeUiState> = _uiState.asStateFlow()

    private val rGasAtm = 0.082057338 // L * atm / (mol * K)

    init {
        recalculateOsmotic()
        recalculateFreezingBoiling()
        recalculateRaoult()
    }

    fun setSelectedTab(tab: Int) {
        _uiState.value = _uiState.value.copy(selectedTab = tab)
    }

    // --- OSMOTIC PRESSURE ---
    fun setSoluteType(type: SoluteType) {
        _uiState.value = _uiState.value.copy(
            soluteType = type,
            customIFactorText = type.vanTHoffFactor.toString()
        )
        recalculateOsmotic()
    }

    fun onCustomIFactorChanged(text: String) {
        _uiState.value = _uiState.value.copy(customIFactorText = text)
        recalculateOsmotic()
    }

    fun onMolarityChanged(text: String) {
        _uiState.value = _uiState.value.copy(molarityText = text)
        recalculateOsmotic()
    }

    fun onOsmoticTempChanged(text: String) {
        _uiState.value = _uiState.value.copy(osmoticTempText = text)
        recalculateOsmotic()
    }

    private fun recalculateOsmotic() {
        val state = _uiState.value
        val iFactor = parseDouble(state.customIFactorText)
        val m = parseDouble(state.molarityText)
        val tC = parseDouble(state.osmoticTempText)

        if (iFactor == null || m == null || tC == null || iFactor <= 0 || m < 0) {
            _uiState.value = state.copy(
                osmoticPiAtm = null,
                osmoticPiBar = null,
                osmoticPiKpa = null,
                osmoticPiMmhg = null,
                osmolarity = null,
                tonicityNotes = "Enter valid positive molarity, temperature, and van 't Hoff factor."
            )
            return
        }

        val tK = tC + 273.15
        val osm = iFactor * m // Osmol / L
        // Π = i * M * R * T (atm)
        val piAtm = osm * rGasAtm * tK
        val piBar = piAtm * 1.01325
        val piKpa = piAtm * 101.325
        val piMmhg = piAtm * 760.0

        val tonicity = when {
            kotlin.math.abs(osm - 0.29) < 0.03 -> "Isotonic relative to human blood plasma (approx. 280-300 mOsm/L)."
            osm < 0.26 -> "Hypotonic (can cause hemolysis/cell swelling in biological fluids)."
            else -> "Hypertonic (causes cell crenation/water efflux)."
        }

        _uiState.value = state.copy(
            osmoticPiAtm = piAtm,
            osmoticPiBar = piBar,
            osmoticPiKpa = piKpa,
            osmoticPiMmhg = piMmhg,
            osmolarity = osm,
            tonicityNotes = tonicity
        )
    }

    // --- FREEZING & BOILING ---
    fun setSelectedSolventIndex(idx: Int) {
        _uiState.value = _uiState.value.copy(selectedSolventIndex = idx)
        recalculateFreezingBoiling()
    }

    fun onFbMolalityChanged(text: String) {
        _uiState.value = _uiState.value.copy(fbMolalityText = text)
        recalculateFreezingBoiling()
    }

    fun onFbCustomIFactorChanged(text: String) {
        _uiState.value = _uiState.value.copy(fbCustomIFactorText = text)
        recalculateFreezingBoiling()
    }

    fun setMwSolveMode(isSolve: Boolean) {
        _uiState.value = _uiState.value.copy(isMwSolveMode = isSolve)
        recalculateFreezingBoiling()
    }

    fun onSoluteMassGramsChanged(text: String) {
        _uiState.value = _uiState.value.copy(soluteMassGramsText = text)
        recalculateFreezingBoiling()
    }

    fun onSolventMassGramsChanged(text: String) {
        _uiState.value = _uiState.value.copy(solventMassGramsText = text)
        recalculateFreezingBoiling()
    }

    fun onMeasuredDeltaTChanged(text: String) {
        _uiState.value = _uiState.value.copy(measuredDeltaTText = text)
        recalculateFreezingBoiling()
    }

    fun setIsFreezingForMw(isFreezing: Boolean) {
        _uiState.value = _uiState.value.copy(isFreezingForMw = isFreezing)
        recalculateFreezingBoiling()
    }

    private fun recalculateFreezingBoiling() {
        val state = _uiState.value
        val solvent = COMMON_SOLVENTS.getOrElse(state.selectedSolventIndex) { COMMON_SOLVENTS[0] }
        val iFactor = parseDouble(state.fbCustomIFactorText) ?: 1.0

        if (!state.isMwSolveMode) {
            val molality = parseDouble(state.fbMolalityText)
            if (molality == null || molality < 0 || iFactor <= 0) {
                _uiState.value = state.copy(
                    deltaTf = null, newTf = null, deltaTb = null, newTb = null,
                    fbExplanation = "Enter valid positive molality and van 't Hoff factor."
                )
                return
            }

            // ΔTf = i * Kf * m
            val dTf = iFactor * solvent.kf * molality
            val newTfVal = solvent.tf - dTf

            // ΔTb = i * Kb * m
            val dTb = iFactor * solvent.kb * molality
            val newTbVal = solvent.tb + dTb

            val expl = buildString {
                append("Solvent: ${solvent.name}\n")
                append("Kf = %.3f °C·kg/mol, Normal Tf = %.2f °C\n".format(solvent.kf, solvent.tf))
                append("Kb = %.3f °C·kg/mol, Normal Tb = %.2f °C\n".format(solvent.kb, solvent.tb))
                append("ΔTf = i · Kf · m = %.2f × %.3f × %.3f = %.3f °C\n".format(iFactor, solvent.kf, molality, dTf))
                append("New Freezing Point: %.3f °C\n".format(newTfVal))
                append("ΔTb = i · Kb · m = %.2f × %.3f × %.3f = %.3f °C\n".format(iFactor, solvent.kb, molality, dTb))
                append("New Boiling Point: %.3f °C".format(newTbVal))
            }

            _uiState.value = state.copy(
                deltaTf = dTf,
                newTf = newTfVal,
                deltaTb = dTb,
                newTb = newTbVal,
                fbExplanation = expl
            )
        } else {
            // Determine Mw of unknown solute
            val mSoluteG = parseDouble(state.soluteMassGramsText)
            val mSolventG = parseDouble(state.solventMassGramsText)
            val deltaT = parseDouble(state.measuredDeltaTText)

            if (mSoluteG == null || mSolventG == null || deltaT == null || mSoluteG <= 0 || mSolventG <= 0 || deltaT <= 0) {
                _uiState.value = state.copy(
                    solvedMw = null,
                    fbExplanation = "Enter positive solute mass, solvent mass, and measured temperature change."
                )
                return
            }

            val kConst = if (state.isFreezingForMw) solvent.kf else solvent.kb
            val mSolventKg = mSolventG / 1000.0

            // deltaT = i * K * (mSoluteG / Mw) / mSolventKg
            // Mw = (i * K * mSoluteG) / (deltaT * mSolventKg)
            val mw = (iFactor * kConst * mSoluteG) / (deltaT * mSolventKg)

            val expl = buildString {
                val propName = if (state.isFreezingForMw) "Freezing Depression (Kf = %.3f)".format(solvent.kf) else "Boiling Elevation (Kb = %.3f)".format(solvent.kb)
                append("Method: $propName\n")
                append("Solvent: %.1f g (%.4f kg)\n".format(mSolventG, mSolventKg))
                append("Solute: %.2f g, Measured |ΔT|: %.3f °C\n".format(mSoluteG, deltaT))
                append("Calculated Molar Mass Mw = %.2f g/mol".format(mw))
            }

            _uiState.value = state.copy(
                solvedMw = mw,
                fbExplanation = expl
            )
        }
    }

    // --- RAOULT'S LAW ---
    fun setRaoultMode(mode: Int) {
        _uiState.value = _uiState.value.copy(raoultMode = mode)
        recalculateRaoult()
    }

    fun onPureVaporPressureChanged(text: String) {
        _uiState.value = _uiState.value.copy(pureVaporPressureText = text)
        recalculateRaoult()
    }

    fun onSoluteMoleFractionChanged(text: String) {
        _uiState.value = _uiState.value.copy(soluteMoleFractionText = text)
        recalculateRaoult()
    }

    fun onPA0Changed(text: String) {
        _uiState.value = _uiState.value.copy(pA0Text = text)
        recalculateRaoult()
    }

    fun onPB0Changed(text: String) {
        _uiState.value = _uiState.value.copy(pB0Text = text)
        recalculateRaoult()
    }

    fun onXAChanged(text: String) {
        _uiState.value = _uiState.value.copy(xAText = text)
        recalculateRaoult()
    }

    private fun recalculateRaoult() {
        val state = _uiState.value
        if (state.raoultMode == 0) {
            // Non-volatile solute
            val p0 = parseDouble(state.pureVaporPressureText)
            val xSolute = parseDouble(state.soluteMoleFractionText)

            if (p0 == null || xSolute == null || p0 < 0 || xSolute < 0 || xSolute > 1.0) {
                _uiState.value = state.copy(
                    loweredVaporPressure = null,
                    solutionVaporPressure = null,
                    raoultExplanation = "Mole fraction must be between 0.0 and 1.0."
                )
                return
            }

            val deltaP = xSolute * p0
            val pSolution = p0 - deltaP

            val expl = buildString {
                append("Vapor Pressure Lowering: ΔP = χ_solute · P°\n")
                append("ΔP = %.4f × %.2f = %.3f\n".format(xSolute, p0, deltaP))
                append("Solution Vapor Pressure: P = P° - ΔP = %.3f".format(pSolution))
            }

            _uiState.value = state.copy(
                loweredVaporPressure = deltaP,
                solutionVaporPressure = pSolution,
                raoultExplanation = expl
            )
        } else {
            // Binary volatile mixture
            val pA0 = parseDouble(state.pA0Text)
            val pB0 = parseDouble(state.pB0Text)
            val xA = parseDouble(state.xAText)

            if (pA0 == null || pB0 == null || xA == null || pA0 < 0 || pB0 < 0 || xA < 0 || xA > 1.0) {
                _uiState.value = state.copy(
                    totalVaporPressure = null,
                    yA = null,
                    yB = null,
                    raoultExplanation = "Enter positive pure vapor pressures and liquid mole fraction xA between 0 and 1."
                )
                return
            }

            val xB = 1.0 - xA
            val pA = xA * pA0
            val pB = xB * pB0
            val pTotal = pA + pB

            val yAVal = if (pTotal > 0) pA / pTotal else 0.0
            val yBVal = if (pTotal > 0) pB / pTotal else 0.0

            val expl = buildString {
                append("Partial Pressures: P_A = %.2f, P_B = %.2f\n".format(pA, pB))
                append("Total Pressure: P_total = P_A + P_B = %.2f\n".format(pTotal))
                append("Vapor Mole Fractions: y_A = %.3f (%.1f%%), y_B = %.3f (%.1f%%)\n".format(yAVal, yAVal * 100, yBVal, yBVal * 100))
                if (pA0 > pB0) {
                    append("Vapor phase is enriched in more volatile component A.")
                } else if (pB0 > pA0) {
                    append("Vapor phase is enriched in more volatile component B.")
                }
            }

            _uiState.value = state.copy(
                totalVaporPressure = pTotal,
                yA = yAVal,
                yB = yBVal,
                raoultExplanation = expl
            )
        }
    }

    private fun parseDouble(text: String): Double? {
        return text.trim().replace(',', '.').toDoubleOrNull()
    }

    fun resetInputs() {
        _uiState.value = ColligativeUiState()
        recalculateOsmotic()
        recalculateFreezingBoiling()
        recalculateRaoult()
    }
}
