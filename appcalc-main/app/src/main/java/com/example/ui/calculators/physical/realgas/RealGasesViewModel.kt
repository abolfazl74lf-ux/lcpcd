package com.example.ui.calculators.physical.realgas

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.exp
import kotlin.math.ln

data class VanDerWaalsGas(
    val name: String,
    val formula: String,
    val a: Double, // bar * L^2 / mol^2
    val b: Double  // L / mol
)

val COMMON_VDW_GASES = listOf(
    VanDerWaalsGas("Helium", "He", 0.0346, 0.0237),
    VanDerWaalsGas("Hydrogen", "H₂", 0.2476, 0.0266),
    VanDerWaalsGas("Nitrogen", "N₂", 1.370, 0.0387),
    VanDerWaalsGas("Oxygen", "O₂", 1.382, 0.0319),
    VanDerWaalsGas("Argon", "Ar", 1.355, 0.0320),
    VanDerWaalsGas("Carbon Dioxide", "CO₂", 3.658, 0.0429),
    VanDerWaalsGas("Methane", "CH₄", 2.303, 0.0431),
    VanDerWaalsGas("Ammonia", "NH₃", 4.225, 0.0371),
    VanDerWaalsGas("Water Vapor", "H₂O", 5.536, 0.0305),
    VanDerWaalsGas("Chlorine", "Cl₂", 6.579, 0.0562)
)

data class LiquidVaporProperty(
    val name: String,
    val deltaHvapKj: Double, // kJ/mol
    val normalTbC: Double    // °C at 1 atm (760 mmHg)
)

val COMMON_LIQUIDS_CC = listOf(
    LiquidVaporProperty("Water (H₂O)", 40.66, 100.0),
    LiquidVaporProperty("Ethanol (EtOH)", 38.56, 78.37),
    LiquidVaporProperty("Acetone", 29.10, 56.05),
    LiquidVaporProperty("Methanol (MeOH)", 35.21, 64.70),
    LiquidVaporProperty("Dichloromethane (DCM)", 28.06, 39.60),
    LiquidVaporProperty("Diethyl Ether", 26.52, 34.60),
    LiquidVaporProperty("Chloroform", 29.24, 61.15),
    LiquidVaporProperty("Isopropanol (IPA)", 39.85, 82.60)
)

data class RealGasesUiState(
    val selectedTab: Int = 0, // 0 = Van der Waals, 1 = Clausius-Clapeyron

    // Van der Waals Inputs
    val selectedGasIndex: Int = 5, // CO2
    val aConstantText: String = "3.658",
    val bConstantText: String = "0.0429",
    val molesNText: String = "1.0",
    val volumeLitersText: String = "1.0",
    val tempKelvinText: String = "300.0",

    // Van der Waals Outputs
    val pVdwBar: Double? = null,
    val pIdealBar: Double? = null,
    val pVdwAtm: Double? = null,
    val percentDeviation: Double? = null,
    val compressibilityZ: Double? = null,
    val vdwExplanation: String = "",

    // Clausius-Clapeyron Inputs
    val ccMode: Int = 0, // 0 = Calculate P2 at T2, 1 = Calculate boiling point T2 at P2
    val selectedLiquidIndex: Int = 0, // Water
    val deltaHvapText: String = "40.66", // kJ/mol
    val refP1Text: String = "760.0", // mmHg (1 atm)
    val refT1Text: String = "100.0", // °C
    val targetT2Text: String = "60.0", // °C
    val targetP2Text: String = "40.0", // mmHg (rotovap vacuum)

    // Outputs
    val calculatedP2: Double? = null,
    val calculatedT2C: Double? = null,
    val calculatedT2K: Double? = null,
    val ccExplanation: String = ""
)

class RealGasesViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(RealGasesUiState())
    val uiState: StateFlow<RealGasesUiState> = _uiState.asStateFlow()

    private val rGasBarL = 0.083144626 // bar * L / (mol * K)
    private val rGasJoule = 8.314462618 // J / (mol * K)

    init {
        recalculateVdw()
        recalculateCc()
    }

    fun setSelectedTab(tab: Int) {
        _uiState.value = _uiState.value.copy(selectedTab = tab)
    }

    // --- VDW ---
    fun selectGas(idx: Int) {
        val gas = COMMON_VDW_GASES.getOrElse(idx) { COMMON_VDW_GASES[0] }
        _uiState.value = _uiState.value.copy(
            selectedGasIndex = idx,
            aConstantText = gas.a.toString(),
            bConstantText = gas.b.toString()
        )
        recalculateVdw()
    }

    fun onAConstantChanged(text: String) {
        _uiState.value = _uiState.value.copy(aConstantText = text)
        recalculateVdw()
    }

    fun onBConstantChanged(text: String) {
        _uiState.value = _uiState.value.copy(bConstantText = text)
        recalculateVdw()
    }

    fun onMolesNChanged(text: String) {
        _uiState.value = _uiState.value.copy(molesNText = text)
        recalculateVdw()
    }

    fun onVolumeLitersChanged(text: String) {
        _uiState.value = _uiState.value.copy(volumeLitersText = text)
        recalculateVdw()
    }

    fun onTempKelvinChanged(text: String) {
        _uiState.value = _uiState.value.copy(tempKelvinText = text)
        recalculateVdw()
    }

    private fun recalculateVdw() {
        val state = _uiState.value
        val a = parseDouble(state.aConstantText)
        val b = parseDouble(state.bConstantText)
        val n = parseDouble(state.molesNText)
        val v = parseDouble(state.volumeLitersText)
        val t = parseDouble(state.tempKelvinText)

        if (a == null || b == null || n == null || v == null || t == null ||
            n <= 0 || v <= 0 || t <= 0 || a < 0 || b < 0) {
            _uiState.value = state.copy(
                pVdwBar = null, pIdealBar = null, pVdwAtm = null,
                percentDeviation = null, compressibilityZ = null,
                vdwExplanation = "Please enter valid positive values for n, V, T, and non-negative a, b."
            )
            return
        }

        // Check excluded volume
        val nb = n * b
        if (v <= nb) {
            _uiState.value = state.copy(
                pVdwBar = null, pIdealBar = null, pVdwAtm = null,
                percentDeviation = null, compressibilityZ = null,
                vdwExplanation = "Physical volume V (%.4f L) must be greater than molecular excluded volume n·b (%.4f L).".format(v, nb)
            )
            return
        }

        // P_vdw = [n * R * T / (V - n*b)] - [a * n^2 / V^2]
        val kineticTerm = (n * rGasBarL * t) / (v - nb)
        val attractionTerm = (a * n * n) / (v * v)
        val pVdw = kineticTerm - attractionTerm

        val pIdeal = (n * rGasBarL * t) / v
        val devPct = ((pVdw - pIdeal) / pIdeal) * 100.0

        // Z = (P * V) / (n * R * T)
        val z = (pVdw * v) / (n * rGasBarL * t)
        val pAtm = pVdw / 1.01325

        val zInterpretation = when {
            kotlin.math.abs(z - 1.0) < 0.02 -> "Ideal gas behavior (Z ≈ 1.00)."
            z < 1.0 -> "Z < 1: Intermolecular attractions dominate, reducing pressure below ideal gas value."
            else -> "Z > 1: Molecular volume repulsion dominates, increasing pressure above ideal gas value."
        }

        val expl = buildString {
            append("Van der Waals Equation: [P + a(n/V)²](V - nb) = nRT\n")
            append("Repulsive/Kinetic term: nRT/(V - nb) = %.2f bar\n".format(kineticTerm))
            append("Attractive correction: a(n/V)² = %.2f bar\n".format(attractionTerm))
            append("Real P_vdW = %.2f bar (%.2f atm)\n".format(pVdw, pAtm))
            append("Ideal P_ideal = %.2f bar\n".format(pIdeal))
            append("Deviation: %+.1f%%\n".format(devPct))
            append("Compressibility Factor Z = %.3f\n".format(z))
            append(zInterpretation)
        }

        _uiState.value = state.copy(
            pVdwBar = pVdw,
            pIdealBar = pIdeal,
            pVdwAtm = pAtm,
            percentDeviation = devPct,
            compressibilityZ = z,
            vdwExplanation = expl
        )
    }

    // --- CLAUSIUS-CLAPEYRON ---
    fun setCcMode(mode: Int) {
        _uiState.value = _uiState.value.copy(ccMode = mode)
        recalculateCc()
    }

    fun selectLiquid(idx: Int) {
        val liquid = COMMON_LIQUIDS_CC.getOrElse(idx) { COMMON_LIQUIDS_CC[0] }
        _uiState.value = _uiState.value.copy(
            selectedLiquidIndex = idx,
            deltaHvapText = liquid.deltaHvapKj.toString(),
            refP1Text = "760.0",
            refT1Text = liquid.normalTbC.toString()
        )
        recalculateCc()
    }

    fun onDeltaHvapChanged(text: String) {
        _uiState.value = _uiState.value.copy(deltaHvapText = text)
        recalculateCc()
    }

    fun onRefP1Changed(text: String) {
        _uiState.value = _uiState.value.copy(refP1Text = text)
        recalculateCc()
    }

    fun onRefT1Changed(text: String) {
        _uiState.value = _uiState.value.copy(refT1Text = text)
        recalculateCc()
    }

    fun onTargetT2Changed(text: String) {
        _uiState.value = _uiState.value.copy(targetT2Text = text)
        recalculateCc()
    }

    fun onTargetP2Changed(text: String) {
        _uiState.value = _uiState.value.copy(targetP2Text = text)
        recalculateCc()
    }

    private fun recalculateCc() {
        val state = _uiState.value
        val dHvapKj = parseDouble(state.deltaHvapText)
        val p1 = parseDouble(state.refP1Text)
        val t1C = parseDouble(state.refT1Text)

        if (dHvapKj == null || p1 == null || t1C == null || dHvapKj <= 0 || p1 <= 0) {
            _uiState.value = state.copy(
                calculatedP2 = null, calculatedT2C = null, calculatedT2K = null,
                ccExplanation = "Enter positive ΔHvap, reference pressure P₁, and reference temperature T₁."
            )
            return
        }

        val t1K = t1C + 273.15
        val dHvapJoules = dHvapKj * 1000.0

        if (state.ccMode == 0) {
            // Calculate P2 at T2
            val t2C = parseDouble(state.targetT2Text)
            if (t2C == null) return
            val t2K = t2C + 273.15
            if (t2K <= 0) return

            // ln(P2/P1) = -(ΔHvap / R) * (1/T2 - 1/T1)
            val deltaInvT = (1.0 / t2K) - (1.0 / t1K)
            val exponent = -(dHvapJoules / rGasJoule) * deltaInvT
            val p2 = p1 * exp(exponent)

            val expl = buildString {
                append("Clausius-Clapeyron Equation: ln(P₂/P₁) = -(ΔHvap / R) · (1/T₂ - 1/T₁)\n")
                append("Reference: P₁ = %.1f mmHg at %.1f °C (%.2f K)\n".format(p1, t1C, t1K))
                append("Target Temp: %.1f °C (%.2f K)\n".format(t2C, t2K))
                append("Vapor Pressure P₂ = %.2f mmHg (%.3f atm, %.2f mbar)".format(p2, p2 / 760.0, p2 * 1.33322))
            }

            _uiState.value = state.copy(
                calculatedP2 = p2,
                calculatedT2C = t2C,
                calculatedT2K = t2K,
                ccExplanation = expl
            )
        } else {
            // Calculate Boiling Point T2 at reduced pressure P2 (e.g. rotovap vacuum)
            val p2 = parseDouble(state.targetP2Text)
            if (p2 == null || p2 <= 0) return

            // ln(P2/P1) = -(ΔHvap / R) * (1/T2 - 1/T1)
            // 1/T2 - 1/T1 = - (R / ΔHvap) * ln(P2/P1)
            // 1/T2 = 1/T1 - (R / ΔHvap) * ln(P2/P1)
            val lnRatio = ln(p2 / p1)
            val invT2 = (1.0 / t1K) - ((rGasJoule / dHvapJoules) * lnRatio)
            if (invT2 <= 0) {
                _uiState.value = state.copy(
                    calculatedP2 = p2, calculatedT2C = null, calculatedT2K = null,
                    ccExplanation = "Pressure is outside physically meaningful bounds."
                )
                return
            }

            val t2K = 1.0 / invT2
            val t2C = t2K - 273.15

            val expl = buildString {
                append("Rotovap / Vacuum Boiling Point Calculation:\n")
                append("Normal Boiling Point: %.1f °C at %.1f mmHg\n".format(t1C, p1))
                append("Reduced Pressure: %.1f mmHg (%.1f mbar)\n".format(p2, p2 * 1.33322))
                append("Predicted Boiling Point: %.1f °C (%.1f K)\n".format(t2C, t2K))
                append("Boiling point lowered by %.1f °C under vacuum.".format(t1C - t2C))
            }

            _uiState.value = state.copy(
                calculatedP2 = p2,
                calculatedT2C = t2C,
                calculatedT2K = t2K,
                ccExplanation = expl
            )
        }
    }

    private fun parseDouble(text: String): Double? {
        return text.trim().replace(',', '.').toDoubleOrNull()
    }

    fun resetInputs() {
        _uiState.value = RealGasesUiState()
        recalculateVdw()
        recalculateCc()
    }
}
