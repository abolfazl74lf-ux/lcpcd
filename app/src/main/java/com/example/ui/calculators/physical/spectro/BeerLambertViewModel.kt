package com.example.ui.calculators.physical.spectro

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.log10
import kotlin.math.pow

data class ChromophorePreset(
    val name: String,
    val wavelength: String,
    val epsilon: Double, // M^-1 * cm^-1
    val notes: String
)

val COMMON_CHROMOPHORES = listOf(
    ChromophorePreset("NADH", "340 nm", 6220.0, "Standard cofactor in enzymatic assays"),
    ChromophorePreset("BSA (Bovine Serum Albumin)", "280 nm", 43824.0, "A280 protein quantification (Mw ≈ 66.5 kDa)"),
    ChromophorePreset("p-Nitrophenol (Basic)", "405 nm", 18000.0, "Alkaline phosphatase product"),
    ChromophorePreset("Potassium Permanganate (KMnO₄)", "525 nm", 2400.0, "Oxidation / redox standard"),
    ChromophorePreset("Methylene Blue", "668 nm", 74000.0, "High extinction thiazine dye"),
    ChromophorePreset("Chlorophyll a", "665 nm", 86300.0, "Photosynthetic pigment in acetone/diethyl ether")
)

enum class BeerLambertSolveTarget(val label: String) {
    ABSORBANCE("Absorbance (A)"),
    CONCENTRATION("Concentration (c)"),
    EPSILON("Molar Absorptivity (ε)"),
    PATH_LENGTH("Path Length (b)")
}

data class BeerLambertUiState(
    val solveTarget: BeerLambertSolveTarget = BeerLambertSolveTarget.CONCENTRATION,
    val selectedChromophoreIndex: Int = 0,

    // Inputs
    val absorbanceText: String = "0.622",
    val transmittancePctText: String = "23.88",
    val epsilonText: String = "6220.0", // M^-1 * cm^-1
    val pathLengthCmText: String = "1.0", // cm
    val concentrationText: String = "1.0e-4", // M

    // Results
    val solvedValue: Double? = null,
    val calculatedAbsorbance: Double? = null,
    val calculatedTransmittancePct: Double? = null,
    val concentrationMolar: Double? = null,
    val concentrationMillimolar: Double? = null,
    val concentrationMicromolar: Double? = null,

    // Quality check
    val linearRangeStatus: String = "",
    val linearRangeColorHex: Long = 0xFF2E7D32,
    val explanation: String = ""
)

class BeerLambertViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(BeerLambertUiState())
    val uiState: StateFlow<BeerLambertUiState> = _uiState.asStateFlow()

    init {
        recalculate()
    }

    fun setSolveTarget(target: BeerLambertSolveTarget) {
        _uiState.value = _uiState.value.copy(solveTarget = target)
        recalculate()
    }

    fun selectChromophore(idx: Int) {
        val chromo = COMMON_CHROMOPHORES.getOrElse(idx) { COMMON_CHROMOPHORES[0] }
        _uiState.value = _uiState.value.copy(
            selectedChromophoreIndex = idx,
            epsilonText = chromo.epsilon.toString()
        )
        recalculate()
    }

    fun onAbsorbanceChanged(text: String) {
        val a = parseDouble(text)
        val newPct = if (a != null && a >= 0) {
            // %T = 100 * 10^(-A)
            "%.2f".format(100.0 * 10.0.pow(-a))
        } else {
            _uiState.value.transmittancePctText
        }

        _uiState.value = _uiState.value.copy(
            absorbanceText = text,
            transmittancePctText = newPct
        )
        recalculate()
    }

    fun onTransmittancePctChanged(text: String) {
        val pct = parseDouble(text)
        val newA = if (pct != null && pct > 0 && pct <= 100.0) {
            // A = 2 - log10(%T)
            "%.4f".format(2.0 - log10(pct))
        } else {
            _uiState.value.absorbanceText
        }

        _uiState.value = _uiState.value.copy(
            transmittancePctText = text,
            absorbanceText = newA
        )
        recalculate()
    }

    fun onEpsilonChanged(text: String) {
        _uiState.value = _uiState.value.copy(epsilonText = text)
        recalculate()
    }

    fun onPathLengthChanged(text: String) {
        _uiState.value = _uiState.value.copy(pathLengthCmText = text)
        recalculate()
    }

    fun onConcentrationChanged(text: String) {
        _uiState.value = _uiState.value.copy(concentrationText = text)
        recalculate()
    }

    private fun recalculate() {
        val state = _uiState.value
        val eps = parseDouble(state.epsilonText)
        val b = parseDouble(state.pathLengthCmText)

        when (state.solveTarget) {
            BeerLambertSolveTarget.ABSORBANCE -> {
                val c = parseDouble(state.concentrationText)
                if (eps == null || b == null || c == null || eps < 0 || b <= 0 || c < 0) {
                    setIncompleteState("Enter valid ε, path length b, and concentration c.")
                    return
                }

                // A = eps * b * c
                val a = eps * b * c
                val pctT = 100.0 * 10.0.pow(-a)

                updateResultState(
                    solved = a,
                    abs = a,
                    transPct = pctT,
                    cM = c,
                    explanation = "A = ε · b · c = %.2f × %.2f cm × %.3e M = %.4f".format(eps, b, c, a)
                )
            }
            BeerLambertSolveTarget.CONCENTRATION -> {
                val a = parseDouble(state.absorbanceText)
                if (a == null || eps == null || b == null || a < 0 || eps <= 0 || b <= 0) {
                    setIncompleteState("Enter valid positive Absorbance, ε, and path length b.")
                    return
                }

                // c = A / (eps * b)
                val c = a / (eps * b)
                val pctT = 100.0 * 10.0.pow(-a)

                updateResultState(
                    solved = c,
                    abs = a,
                    transPct = pctT,
                    cM = c,
                    explanation = "c = A / (ε · b) = %.4f / (%.2f × %.2f cm) = %.4e M".format(a, eps, b, c)
                )
            }
            BeerLambertSolveTarget.EPSILON -> {
                val a = parseDouble(state.absorbanceText)
                val c = parseDouble(state.concentrationText)
                if (a == null || b == null || c == null || a < 0 || b <= 0 || c <= 0) {
                    setIncompleteState("Enter valid Absorbance, path length b, and concentration c.")
                    return
                }

                // eps = A / (b * c)
                val calcEps = a / (b * c)
                val pctT = 100.0 * 10.0.pow(-a)

                updateResultState(
                    solved = calcEps,
                    abs = a,
                    transPct = pctT,
                    cM = c,
                    explanation = "ε = A / (b · c) = %.4f / (%.2f cm × %.3e M) = %.2f M⁻¹·cm⁻¹".format(a, b, c, calcEps)
                )
            }
            BeerLambertSolveTarget.PATH_LENGTH -> {
                val a = parseDouble(state.absorbanceText)
                val c = parseDouble(state.concentrationText)
                if (a == null || eps == null || c == null || a < 0 || eps <= 0 || c <= 0) {
                    setIncompleteState("Enter valid Absorbance, ε, and concentration c.")
                    return
                }

                // b = A / (eps * c)
                val calcB = a / (eps * c)
                val pctT = 100.0 * 10.0.pow(-a)

                updateResultState(
                    solved = calcB,
                    abs = a,
                    transPct = pctT,
                    cM = c,
                    explanation = "b = A / (ε · c) = %.4f / (%.2f × %.3e M) = %.4f cm (%.2f mm)".format(a, eps, c, calcB, calcB * 10.0)
                )
            }
        }
    }

    private fun updateResultState(
        solved: Double,
        abs: Double,
        transPct: Double,
        cM: Double?,
        explanation: String
    ) {
        val (qualityStatus, qualityColor) = when {
            abs < 0.10 -> Pair("Low Absorbance (A < 0.10): Signal-to-noise ratio is reduced; slight baseline drift may cause significant error.", 0xFF1976D2) // Blue
            abs in 0.10..1.00 -> Pair("Optimal Linear Range (0.10 ≤ A ≤ 1.00): High photometric precision conforming to Beer-Lambert Law.", 0xFF2E7D32) // Green
            abs in 1.01..1.50 -> Pair("Acceptable Range (1.00 < A ≤ 1.50): Valid, but monitor instrument stray light and cuvette matching.", 0xFFF57C00) // Orange
            else -> Pair("High Absorbance (A > 1.50, %T < 3.2%): Stray light distortion causes severe negative deviation. Sample dilution recommended!", 0xFFD32F2F) // Red
        }

        _uiState.value = _uiState.value.copy(
            solvedValue = solved,
            calculatedAbsorbance = abs,
            calculatedTransmittancePct = transPct,
            concentrationMolar = cM,
            concentrationMillimolar = cM?.times(1000.0),
            concentrationMicromolar = cM?.times(1000000.0),
            linearRangeStatus = qualityStatus,
            linearRangeColorHex = qualityColor,
            explanation = explanation
        )
    }

    private fun setIncompleteState(msg: String) {
        _uiState.value = _uiState.value.copy(
            solvedValue = null,
            calculatedAbsorbance = null,
            calculatedTransmittancePct = null,
            concentrationMolar = null,
            concentrationMillimolar = null,
            concentrationMicromolar = null,
            linearRangeStatus = "",
            explanation = msg
        )
    }

    private fun parseDouble(text: String): Double? {
        return text.trim().replace(',', '.').toDoubleOrNull()
    }

    fun resetInputs() {
        _uiState.value = BeerLambertUiState()
        recalculate()
    }
}
