package com.example.ui.calculators.physical.thermo

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.exp
import kotlin.math.ln

data class ThermodynamicsUiState(
    val selectedTab: Int = 0, // 0 = Gibbs Free Energy, 1 = Equilibrium & Van 't Hoff

    // Gibbs Inputs
    val deltaHText: String = "-92.2", // kJ/mol (e.g. Haber)
    val deltaSText: String = "-198.75", // J / (mol * K)
    val tempText: String = "298.15", // K
    val isTempKelvin: Boolean = true,

    // Gibbs Outputs
    val deltaGKj: Double? = null,
    val spontaneityText: String = "",
    val isSpontaneous: Boolean? = null,
    val drivingForceText: String = "",
    val transitionTempK: Double? = null,
    val transitionTempC: Double? = null,
    val gibbsExplanation: String = "",

    // Equilibrium & Van 't Hoff Inputs
    val kEqMode: Int = 0, // 0 = Delta G to Keq, 1 = Van 't Hoff
    val inputDeltaGForKeq: String = "-33.0", // kJ/mol
    val keqTempText: String = "298.15", // K
    val calculatedKeq: Double? = null,

    // Van 't Hoff Specific
    val t1Text: String = "298.15", // K
    val k1Text: String = "1.0e-14", // Kw at 25°C
    val t2Text: String = "373.15", // K (100°C)
    val deltaHVanTHoffText: String = "55.8", // kJ/mol for endothermic Kw
    val calculatedK2: Double? = null,
    val vanTHoffExplanation: String = ""
)

class ThermodynamicsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(ThermodynamicsUiState())
    val uiState: StateFlow<ThermodynamicsUiState> = _uiState.asStateFlow()

    private val rGas = 8.314462618 // J / (mol * K)

    init {
        recalculateGibbs()
        recalculateEquilibrium()
    }

    fun setSelectedTab(index: Int) {
        _uiState.value = _uiState.value.copy(selectedTab = index)
    }

    fun setKeqMode(mode: Int) {
        _uiState.value = _uiState.value.copy(kEqMode = mode)
        recalculateEquilibrium()
    }

    fun onDeltaHChanged(text: String) {
        _uiState.value = _uiState.value.copy(deltaHText = text)
        recalculateGibbs()
    }

    fun onDeltaSChanged(text: String) {
        _uiState.value = _uiState.value.copy(deltaSText = text)
        recalculateGibbs()
    }

    fun onTempChanged(text: String) {
        _uiState.value = _uiState.value.copy(tempText = text)
        recalculateGibbs()
    }

    fun setTempUnit(isKelvin: Boolean) {
        val currentTemp = parseDouble(_uiState.value.tempText)
        val newTempText = if (currentTemp != null) {
            if (isKelvin && !_uiState.value.isTempKelvin) {
                // °C to K
                "%.2f".format(currentTemp + 273.15)
            } else if (!isKelvin && _uiState.value.isTempKelvin) {
                // K to °C
                "%.2f".format(currentTemp - 273.15)
            } else {
                _uiState.value.tempText
            }
        } else {
            _uiState.value.tempText
        }

        _uiState.value = _uiState.value.copy(
            isTempKelvin = isKelvin,
            tempText = newTempText
        )
        recalculateGibbs()
    }

    fun onInputDeltaGForKeqChanged(text: String) {
        _uiState.value = _uiState.value.copy(inputDeltaGForKeq = text)
        recalculateEquilibrium()
    }

    fun onKeqTempChanged(text: String) {
        _uiState.value = _uiState.value.copy(keqTempText = text)
        recalculateEquilibrium()
    }

    fun onT1Changed(text: String) {
        _uiState.value = _uiState.value.copy(t1Text = text)
        recalculateEquilibrium()
    }

    fun onK1Changed(text: String) {
        _uiState.value = _uiState.value.copy(k1Text = text)
        recalculateEquilibrium()
    }

    fun onT2Changed(text: String) {
        _uiState.value = _uiState.value.copy(t2Text = text)
        recalculateEquilibrium()
    }

    fun onDeltaHVanTHoffChanged(text: String) {
        _uiState.value = _uiState.value.copy(deltaHVanTHoffText = text)
        recalculateEquilibrium()
    }

    fun loadPreset(name: String, dH: Double, dS: Double, tempK: Double) {
        _uiState.value = _uiState.value.copy(
            deltaHText = dH.toString(),
            deltaSText = dS.toString(),
            tempText = tempK.toString(),
            isTempKelvin = true,
            inputDeltaGForKeq = (dH - tempK * (dS / 1000.0)).toString(),
            keqTempText = tempK.toString(),
            deltaHVanTHoffText = dH.toString()
        )
        recalculateGibbs()
        recalculateEquilibrium()
    }

    private fun recalculateGibbs() {
        val state = _uiState.value
        val dH = parseDouble(state.deltaHText) // kJ/mol
        val dS = parseDouble(state.deltaSText) // J/(mol*K)
        val tempRaw = parseDouble(state.tempText)

        if (dH == null || dS == null || tempRaw == null) {
            _uiState.value = state.copy(
                deltaGKj = null,
                spontaneityText = "Please enter valid ΔH, ΔS, and Temperature.",
                isSpontaneous = null,
                drivingForceText = "",
                transitionTempK = null,
                transitionTempC = null,
                gibbsExplanation = ""
            )
            return
        }

        val tempK = if (state.isTempKelvin) tempRaw else tempRaw + 273.15
        if (tempK <= 0) {
            _uiState.value = state.copy(
                deltaGKj = null,
                spontaneityText = "Temperature must be above absolute zero (0 K).",
                isSpontaneous = null
            )
            return
        }

        // ΔG = ΔH - T * ΔS
        // Note: dH is in kJ/mol, dS is in J/(mol*K), so dS_kJ = dS / 1000.0
        val dSkJ = dS / 1000.0
        val dG = dH - (tempK * dSkJ)

        val isSpontaneous = dG < -1e-6
        val isEquilibrium = kotlin.math.abs(dG) <= 1e-6

        val status = when {
            isEquilibrium -> "At Dynamic Equilibrium (ΔG ≈ 0)"
            isSpontaneous -> "Spontaneous / Exergonic (ΔG < 0)"
            else -> "Non-Spontaneous / Endergonic (ΔG > 0)"
        }

        // Driving force analysis
        val drivingForce = when {
            dH < 0 && dS > 0 -> "Always Spontaneous (Enthalpically & Entropically favored)"
            dH > 0 && dS < 0 -> "Never Spontaneous (Enthalpically & Entropically disfavored)"
            dH < 0 && dS < 0 -> "Enthalpy Driven (Spontaneous only at low T where |ΔH| > |TΔS|)"
            else -> "Entropy Driven (Spontaneous only at high T where TΔS > ΔH)"
        }

        // Transition temperature T_eq = ΔH / ΔS (when ΔG = 0)
        var tEqK: Double? = null
        var tEqC: Double? = null
        if (kotlin.math.abs(dS) > 1e-6) {
            val calcT = (dH * 1000.0) / dS
            if (calcT > 0) {
                tEqK = calcT
                tEqC = calcT - 273.15
            }
        }

        val explanation = buildString {
            append("Temperature: %.2f K (%.2f °C)\n".format(tempK, tempK - 273.15))
            append("T · ΔS = %.2f K × (%.2f J/mol·K) = %.2f kJ/mol\n".format(tempK, dS, (tempK * dSkJ)))
            append("ΔG = ΔH - T·ΔS = %.2f - (%.2f) = %.2f kJ/mol\n".format(dH, (tempK * dSkJ), dG))
            if (tEqK != null) {
                append("Transition Temp (ΔG = 0): Teq = ΔH / ΔS = %.1f K (%.1f °C)".format(tEqK, tEqC))
            }
        }

        _uiState.value = state.copy(
            deltaGKj = dG,
            spontaneityText = status,
            isSpontaneous = isSpontaneous,
            drivingForceText = drivingForce,
            transitionTempK = tEqK,
            transitionTempC = tEqC,
            gibbsExplanation = explanation
        )
    }

    private fun recalculateEquilibrium() {
        val state = _uiState.value
        if (state.kEqMode == 0) {
            // ΔG° -> Keq
            val dG = parseDouble(state.inputDeltaGForKeq) // kJ/mol
            val tK = parseDouble(state.keqTempText) // K

            if (dG == null || tK == null || tK <= 0) {
                _uiState.value = state.copy(
                    calculatedKeq = null,
                    vanTHoffExplanation = "Enter valid ΔG° and Temperature."
                )
                return
            }

            // ΔG° = -R * T * ln(Keq) => ln(Keq) = -ΔG° / (R * T)
            val dG_Joules = dG * 1000.0
            val exponent = -dG_Joules / (rGas * tK)

            val keq = if (exponent > 700.0) Double.POSITIVE_INFINITY else if (exponent < -700.0) 0.0 else exp(exponent)

            val expl = buildString {
                append("ΔG° = -R·T·ln(Keq)  =>  Keq = exp(-ΔG° / RT)\n")
                append("RT = %.1f J/mol\n".format(rGas * tK))
                append("-ΔG° / RT = %.4f\n".format(exponent))
                append("Keq = %.3e\n".format(keq))
                if (keq > 1.0) {
                    append("Products favored at equilibrium (Keq > 1).")
                } else {
                    append("Reactants favored at equilibrium (Keq < 1).")
                }
            }

            _uiState.value = state.copy(
                calculatedKeq = keq,
                vanTHoffExplanation = expl
            )
        } else {
            // Van 't Hoff
            val t1 = parseDouble(state.t1Text)
            val k1 = parseDouble(state.k1Text)
            val t2 = parseDouble(state.t2Text)
            val dH = parseDouble(state.deltaHVanTHoffText) // kJ/mol

            if (t1 == null || k1 == null || t2 == null || dH == null || t1 <= 0 || t2 <= 0 || k1 <= 0) {
                _uiState.value = state.copy(
                    calculatedK2 = null,
                    vanTHoffExplanation = "Enter positive temperatures (K), positive initial K₁, and ΔH°."
                )
                return
            }

            // ln(K2/K1) = -(ΔH° / R) * (1/T2 - 1/T1)
            val dH_Joules = dH * 1000.0
            val deltaInvT = (1.0 / t2) - (1.0 / t1)
            val lnRatio = -(dH_Joules / rGas) * deltaInvT
            val k2 = k1 * exp(lnRatio)

            val expl = buildString {
                append("Van 't Hoff Equation: ln(K₂/K₁) = -(ΔH° / R) · (1/T₂ - 1/T₁)\n")
                append("ΔH° = %.2f kJ/mol, T₁ = %.1f K, T₂ = %.1f K\n".format(dH, t1, t2))
                append("ln(K₂/K₁) = %.4f  =>  K₂/K₁ = %.3e\n".format(lnRatio, k2 / k1))
                append("K₂ at %.1f K = %.3e\n".format(t2, k2))
                if (dH > 0) {
                    append("Endothermic reaction: Heating (increasing T) shifts equilibrium toward products (increases K).")
                } else {
                    append("Exothermic reaction: Heating (increasing T) shifts equilibrium toward reactants (decreases K).")
                }
            }

            _uiState.value = state.copy(
                calculatedK2 = k2,
                vanTHoffExplanation = expl
            )
        }
    }

    private fun parseDouble(text: String): Double? {
        return text.trim().replace(',', '.').toDoubleOrNull()
    }

    fun resetInputs() {
        _uiState.value = ThermodynamicsUiState()
        recalculateGibbs()
        recalculateEquilibrium()
    }
}
