package com.example.ui.calculators.physical.kinetics

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.exp
import kotlin.math.ln

enum class ArrheniusMode {
    CALCULATE_EA,
    PREDICT_K2
}

enum class TempUnit(val label: String) {
    CELSIUS("°C"),
    KELVIN("K");

    fun toKelvin(value: Double): Double = when (this) {
        CELSIUS -> value + 273.15
        KELVIN -> value
    }

    fun fromKelvin(kelvin: Double): Double = when (this) {
        CELSIUS -> kelvin - 273.15
        KELVIN -> kelvin
    }
}

enum class ReactionOrder(val label: String, val formula: String, val kUnit: String) {
    ZERO("0th Order", "[A] = [A]₀ - k·t", "M·s⁻¹"),
    FIRST("1st Order", "[A] = [A]₀·e^(-k·t)", "s⁻¹"),
    SECOND("2nd Order", "1/[A] = 1/[A]₀ + k·t", "M⁻¹·s⁻¹")
}

enum class TimeUnit(val label: String, val factorToSeconds: Double) {
    SECONDS("seconds (s)", 1.0),
    MINUTES("minutes (min)", 60.0),
    HOURS("hours (hr)", 3600.0),
    DAYS("days (d)", 86400.0)
}

data class ChemicalKineticsUiState(
    val selectedTab: Int = 0, // 0 = Arrhenius, 1 = Integrated Rate Laws

    // Arrhenius State
    val arrheniusMode: ArrheniusMode = ArrheniusMode.CALCULATE_EA,
    val tempUnit: TempUnit = TempUnit.CELSIUS,
    val t1Text: String = "25.0",
    val k1Text: String = "1.2e-4",
    val t2Text: String = "45.0",
    val k2Text: String = "4.8e-4",
    val eaInputText: String = "75.0", // for predict mode (kJ/mol)

    // Arrhenius Results
    val calculatedEaKj: Double? = null,
    val calculatedEaJ: Double? = null,
    val calculatedA: Double? = null,
    val predictedK2: Double? = null,
    val arrheniusExplanation: String = "",

    // Rate Law State
    val selectedOrder: ReactionOrder = ReactionOrder.FIRST,
    val initialConcText: String = "1.0",
    val rateConstantText: String = "0.05",
    val elapsedTimeText: String = "10.0",
    val timeUnit: TimeUnit = TimeUnit.SECONDS,

    // Rate Law Results
    val remainingConc: Double? = null,
    val percentReacted: Double? = null,
    val halfLifeSeconds: Double? = null,
    val formattedHalfLife: String = "",
    val timeTo90PercentSeconds: Double? = null,
    val formattedTimeTo90: String = "",
    val rateLawExplanation: String = "",

    val errorMessage: String? = null
)

class ChemicalKineticsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(ChemicalKineticsUiState())
    val uiState: StateFlow<ChemicalKineticsUiState> = _uiState.asStateFlow()

    private val gasConstantR = 8.314462618 // J / (mol * K)

    init {
        recalculateArrhenius()
        recalculateRateLaw()
    }

    fun setSelectedTab(index: Int) {
        _uiState.value = _uiState.value.copy(selectedTab = index)
    }

    fun setArrheniusMode(mode: ArrheniusMode) {
        _uiState.value = _uiState.value.copy(arrheniusMode = mode)
        recalculateArrhenius()
    }

    fun setTempUnit(unit: TempUnit) {
        _uiState.value = _uiState.value.copy(tempUnit = unit)
        recalculateArrhenius()
    }

    fun onT1Changed(text: String) {
        _uiState.value = _uiState.value.copy(t1Text = text)
        recalculateArrhenius()
    }

    fun onK1Changed(text: String) {
        _uiState.value = _uiState.value.copy(k1Text = text)
        recalculateArrhenius()
    }

    fun onT2Changed(text: String) {
        _uiState.value = _uiState.value.copy(t2Text = text)
        recalculateArrhenius()
    }

    fun onK2Changed(text: String) {
        _uiState.value = _uiState.value.copy(k2Text = text)
        recalculateArrhenius()
    }

    fun onEaInputChanged(text: String) {
        _uiState.value = _uiState.value.copy(eaInputText = text)
        recalculateArrhenius()
    }

    fun loadArrheniusPreset(name: String, eaKj: Double, aVal: Double?, t1: Double, k1: Double, t2: Double) {
        _uiState.value = _uiState.value.copy(
            t1Text = t1.toString(),
            t2Text = t2.toString(),
            k1Text = formatScientific(k1),
            eaInputText = eaKj.toString(),
            tempUnit = TempUnit.CELSIUS
        )
        if (aVal != null) {
            // compute k2 at t2
            val t1K = t1 + 273.15
            val t2K = t2 + 273.15
            val k2 = k1 * exp(-(eaKj * 1000.0 / gasConstantR) * (1.0 / t2K - 1.0 / t1K))
            _uiState.value = _uiState.value.copy(k2Text = formatScientific(k2))
        }
        recalculateArrhenius()
    }

    private fun recalculateArrhenius() {
        val state = _uiState.value
        val t1 = parseDouble(state.t1Text)
        val t2 = parseDouble(state.t2Text)
        val k1 = parseDouble(state.k1Text)

        if (t1 == null || t2 == null || k1 == null || k1 <= 0) {
            _uiState.value = state.copy(
                calculatedEaKj = null,
                calculatedEaJ = null,
                calculatedA = null,
                predictedK2 = null,
                arrheniusExplanation = "Please enter valid positive temperatures and rate constants."
            )
            return
        }

        val t1K = state.tempUnit.toKelvin(t1)
        val t2K = state.tempUnit.toKelvin(t2)

        if (t1K <= 0 || t2K <= 0) {
            _uiState.value = state.copy(
                calculatedEaKj = null,
                calculatedEaJ = null,
                calculatedA = null,
                predictedK2 = null,
                arrheniusExplanation = "Temperatures must be above absolute zero (0 K)."
            )
            return
        }

        if (state.arrheniusMode == ArrheniusMode.CALCULATE_EA) {
            val k2 = parseDouble(state.k2Text)
            if (k2 == null || k2 <= 0) {
                _uiState.value = state.copy(
                    calculatedEaKj = null,
                    calculatedEaJ = null,
                    calculatedA = null,
                    predictedK2 = null,
                    arrheniusExplanation = "Please enter a valid positive rate constant k₂."
                )
                return
            }

            if (kotlin.math.abs(t1K - t2K) < 1e-6) {
                _uiState.value = state.copy(
                    calculatedEaKj = null,
                    calculatedEaJ = null,
                    calculatedA = null,
                    predictedK2 = null,
                    arrheniusExplanation = "Temperatures T₁ and T₂ must be distinct to calculate activation energy."
                )
                return
            }

            // ln(k2/k1) = -(Ea/R) * (1/T2 - 1/T1)
            // Ea = -R * ln(k2/k1) / (1/T2 - 1/T1)
            val deltaInvT = (1.0 / t2K) - (1.0 / t1K)
            val lnRatio = ln(k2 / k1)
            val eaJoule = -gasConstantR * (lnRatio / deltaInvT)
            val eaKj = eaJoule / 1000.0

            // A = k1 / exp(-Ea / (R * T1)) = k1 * exp(Ea / (R * T1))
            val preExpA = k1 * exp(eaJoule / (gasConstantR * t1K))

            val explanation = buildString {
                append("T₁ = %.2f K, T₂ = %.2f K\n".format(t1K, t2K))
                append("ln(k₂/k₁) = ln(%.3e / %.3e) = %.4f\n".format(k2, k1, lnRatio))
                append("1/T₂ - 1/T₁ = %.6e K⁻¹\n".format(deltaInvT))
                append("Ea = -R · [ln(k₂/k₁) / (1/T₂ - 1/T₁)]\n")
                append("Ea = %.2f kJ/mol (%.0f J/mol)\n".format(eaKj, eaJoule))
                append("Frequency Factor A = %.3e s⁻¹".format(preExpA))
            }

            _uiState.value = state.copy(
                calculatedEaKj = eaKj,
                calculatedEaJ = eaJoule,
                calculatedA = preExpA,
                predictedK2 = null,
                arrheniusExplanation = explanation,
                errorMessage = null
            )
        } else {
            // Predict k2
            val eaInputKj = parseDouble(state.eaInputText)
            if (eaInputKj == null) {
                _uiState.value = state.copy(
                    calculatedEaKj = null,
                    calculatedEaJ = null,
                    calculatedA = null,
                    predictedK2 = null,
                    arrheniusExplanation = "Please enter a valid Activation Energy Ea."
                )
                return
            }

            val eaJoule = eaInputKj * 1000.0
            val deltaInvT = (1.0 / t2K) - (1.0 / t1K)
            val exponent = -(eaJoule / gasConstantR) * deltaInvT
            val k2 = k1 * exp(exponent)
            val preExpA = k1 * exp(eaJoule / (gasConstantR * t1K))

            val explanation = buildString {
                append("T₁ = %.2f K, T₂ = %.2f K\n".format(t1K, t2K))
                append("Ea = %.2f kJ/mol\n".format(eaInputKj))
                append("k₂ = k₁ · exp[ -(Ea/R) · (1/T₂ - 1/T₁) ]\n")
                append("k₂ = %.3e\n".format(k2))
                val ratio = k2 / k1
                if (ratio >= 1.0) {
                    append("Rate constant increases by %.2fx at higher temperature.".format(ratio))
                } else {
                    append("Rate constant decreases to %.2fx at lower temperature.".format(ratio))
                }
            }

            _uiState.value = state.copy(
                calculatedEaKj = eaInputKj,
                calculatedEaJ = eaJoule,
                calculatedA = preExpA,
                predictedK2 = k2,
                arrheniusExplanation = explanation,
                errorMessage = null
            )
        }
    }

    // --- INTEGRATED RATE LAWS ---
    fun setSelectedOrder(order: ReactionOrder) {
        _uiState.value = _uiState.value.copy(selectedOrder = order)
        recalculateRateLaw()
    }

    fun onInitialConcChanged(text: String) {
        _uiState.value = _uiState.value.copy(initialConcText = text)
        recalculateRateLaw()
    }

    fun onRateConstantChanged(text: String) {
        _uiState.value = _uiState.value.copy(rateConstantText = text)
        recalculateRateLaw()
    }

    fun onElapsedTimeChanged(text: String) {
        _uiState.value = _uiState.value.copy(elapsedTimeText = text)
        recalculateRateLaw()
    }

    fun setTimeUnit(unit: TimeUnit) {
        _uiState.value = _uiState.value.copy(timeUnit = unit)
        recalculateRateLaw()
    }

    private fun recalculateRateLaw() {
        val state = _uiState.value
        val a0 = parseDouble(state.initialConcText)
        val k = parseDouble(state.rateConstantText)
        val tInput = parseDouble(state.elapsedTimeText)

        if (a0 == null || a0 <= 0 || k == null || k <= 0 || tInput == null || tInput < 0) {
            _uiState.value = state.copy(
                remainingConc = null,
                percentReacted = null,
                halfLifeSeconds = null,
                formattedHalfLife = "--",
                timeTo90PercentSeconds = null,
                formattedTimeTo90 = "--",
                rateLawExplanation = "Please enter positive initial concentration [A]₀, rate constant k, and non-negative time t."
            )
            return
        }

        val tSeconds = tInput * state.timeUnit.factorToSeconds

        val at: Double
        val tHalf: Double
        val t90: Double
        val explanation: String

        when (state.selectedOrder) {
            ReactionOrder.ZERO -> {
                // [A]t = [A]0 - k*t
                at = kotlin.math.max(0.0, a0 - (k * tSeconds))
                tHalf = a0 / (2.0 * k)
                t90 = (0.9 * a0) / k
                explanation = buildString {
                    append("Zero-Order Kinetics (Rate = k):\n")
                    append("[A]t = [A]₀ - k·t = %.4f - (%.4e × %.2f s) = %.4e M\n".format(a0, k, tSeconds, at))
                    append("Half-Life: t₁/₂ = [A]₀ / (2k) = %.2f s\n".format(tHalf))
                    if (at == 0.0) {
                        append("⚠️ Reactant is completely exhausted (t > [A]₀/k).")
                    }
                }
            }
            ReactionOrder.FIRST -> {
                // [A]t = [A]0 * exp(-k*t)
                at = a0 * exp(-k * tSeconds)
                tHalf = ln(2.0) / k
                t90 = ln(10.0) / k
                explanation = buildString {
                    append("First-Order Kinetics (Rate = k[A]):\n")
                    append("[A]t = [A]₀ · e^(-k·t) = %.4f · e^(-%.4e × %.2f s) = %.4e M\n".format(a0, k, tSeconds, at))
                    append("Half-Life: t₁/₂ = ln(2)/k = 0.69315 / %.4e = %.2f s\n".format(k, tHalf))
                    append("Independent of initial concentration [A]₀.")
                }
            }
            ReactionOrder.SECOND -> {
                // 1/[A]t = 1/[A]0 + k*t => [A]t = [A]0 / (1 + k*t*[A]0)
                at = a0 / (1.0 + (k * tSeconds * a0))
                tHalf = 1.0 / (k * a0)
                t90 = 9.0 / (k * a0)
                explanation = buildString {
                    append("Second-Order Kinetics (Rate = k[A]²):\n")
                    append("1/[A]t = 1/[A]₀ + k·t\n")
                    append("[A]t = [A]₀ / (1 + k·t·[A]₀) = %.4e M\n".format(at))
                    append("Half-Life: t₁/₂ = 1 / (k·[A]₀) = %.2f s\n".format(tHalf))
                    append("Half-life doubles with each subsequent half-life as [A] drops.")
                }
            }
        }

        val pctReacted = ((a0 - at) / a0) * 100.0

        _uiState.value = state.copy(
            remainingConc = at,
            percentReacted = pctReacted,
            halfLifeSeconds = tHalf,
            formattedHalfLife = formatTime(tHalf),
            timeTo90PercentSeconds = t90,
            formattedTimeTo90 = formatTime(t90),
            rateLawExplanation = explanation,
            errorMessage = null
        )
    }

    private fun formatTime(seconds: Double): String {
        return when {
            seconds < 60.0 -> "%.2f s".format(seconds)
            seconds < 3600.0 -> "%.2f min (%.1f s)".format(seconds / 60.0, seconds)
            seconds < 86400.0 -> "%.2f hr (%.1f min)".format(seconds / 3600.0, seconds / 60.0)
            else -> "%.2f days (%.1f hr)".format(seconds / 86400.0, seconds / 3600.0)
        }
    }

    private fun parseDouble(text: String): Double? {
        return text.trim().replace(',', '.').toDoubleOrNull()
    }

    private fun formatScientific(v: Double): String {
        return if (v in 0.001..10000.0) "%.4f".format(v) else "%.3e".format(v)
    }

    fun resetInputs() {
        _uiState.value = ChemicalKineticsUiState()
        recalculateArrhenius()
        recalculateRateLaw()
    }
}
