package com.example.ui.calculators.serialdilution

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow

class SerialDilutionViewModel : ViewModel() {
    val uiState = MutableStateFlow(AdvancedSerialState())

    fun updateState(updater: (AdvancedSerialState) -> AdvancedSerialState) {
        uiState.value = updater(uiState.value)
    }

    fun resetFields() {
        uiState.value = AdvancedSerialState(
            method = uiState.value.method,
            numDilutions = "",
            df = "",
            startConc = "",
            startConcUnit = ConcUnitAdvanced.M,
            endConc = "",
            endConcUnit = ConcUnitAdvanced.uM,
            volPerUse = "",
            volPerUseUnit = VolUnitAdvanced.uL,
            replicates = "",
            error = "",
            errorUnit = ErrorUnit.Percent
        )
    }

    val result = uiState.map { state ->
        calculateSerialDilution(state)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private fun calculateSerialDilution(state: AdvancedSerialState): SerialResult? {
        val numDilutions = state.numDilutions.toIntOrNull() ?: return null
        if (numDilutions < 1 || numDilutions > 100) return null

        val startC = state.startConc.toDoubleOrNull() ?: return null
        val startCMolar = startC * state.startConcUnit.multiplier

        val df: Double
        if (state.method == 0) { // DF method
            df = state.df.toDoubleOrNull() ?: return null
            if (df <= 1.0) return null
        } else { // Range method
            val endC = state.endConc.toDoubleOrNull() ?: return null
            val endCMolar = if (state.startConcUnit.isMolar && state.endConcUnit.isMolar) {
                endC * state.endConcUnit.multiplier
            } else {
                endC
            }
            val startCForRange = if (state.startConcUnit.isMolar && state.endConcUnit.isMolar) {
                startCMolar
            } else {
                startC
            }
            if (endCMolar >= startCForRange || endCMolar <= 0.0) return null
            // DF = (C_start / C_end) ^ (1 / numDilutions)
            df = (startCForRange / endCMolar).pow(1.0 / numDilutions)
            if (df <= 1.0) return null
        }

        val volPerUse = state.volPerUse.toDoubleOrNull() ?: return null
        val volPerUseLiters = volPerUse * state.volPerUseUnit.multiplier
        val reps = state.replicates.toIntOrNull() ?: return null
        if (volPerUseLiters <= 0.0 || reps < 1) return null

        val errorVal = state.error.toDoubleOrNull() ?: 0.0
        
        // Volumes needed
        val vMinLiters = volPerUseLiters * reps
        val vTransferLiters = vMinLiters / (df - 1.0)
        val vDiluentLiters = vMinLiters
        val vTotalLiters = vTransferLiters + vDiluentLiters

        // Error propagation
        val stepRelError = if (state.errorUnit == ErrorUnit.Percent) {
            val p = errorVal / 100.0
            p + p // worst-case relative error bound per step
        } else {
            val eLiters = errorVal * state.errorUnit.multiplier
            val relEt = eLiters / vTransferLiters
            // e_t/V_t + (e_t+e_d)/(V_t+V_d)
            relEt + (eLiters + eLiters) / vTotalLiters
        }

        val steps = mutableListOf<StepResult>()
        var currentRawC = startC
        var currentMolarC = startCMolar
        val unitLabel = state.startConcUnit.label

        for (i in 1..numDilutions) {
            currentRawC /= df
            currentMolarC /= df
            val currentRawError = currentRawC * (i * stepRelError)
            val currentMolarError = currentMolarC * (i * stepRelError)
            steps.add(
                StepResult(
                    stepNumber = i,
                    rawConcentration = currentRawC,
                    rawErrorBound = currentRawError,
                    concentrationMolar = currentMolarC,
                    errorBoundMolar = currentMolarError,
                    unitLabel = unitLabel,
                    concentration = "${formatReadableConcentration(currentRawC)} $unitLabel",
                    errorBound = "± ${formatReadableConcentration(currentRawError)} $unitLabel"
                )
            )
        }

        return SerialResult(
            df = DecimalFormat("#.####", DecimalFormatSymbols(Locale.US)).format(df),
            transferVol = formatVol(vTransferLiters),
            diluentVol = formatVol(vDiluentLiters),
            totalVol = formatVol(vTotalLiters),
            startUnitLabel = unitLabel,
            isMolarUnit = state.startConcUnit.isMolar,
            steps = steps
        )
    }

    private fun formatVol(liters: Double): String {
        val df = DecimalFormat("#.###", DecimalFormatSymbols(Locale.US))
        return when {
            liters >= 1.0 -> "${df.format(liters)} L"
            liters >= 1e-3 -> "${df.format(liters * 1e3)} mL"
            else -> "${df.format(liters * 1e6)} µL"
        }
    }
}

fun formatReadableConcentration(value: Double): String {
    if (value == 0.0) return "0"
    val absVal = abs(value)
    return if (absVal < 0.000001 || absVal >= 1e7) {
        String.format(Locale.US, "%.3e", value)
    } else {
        val decimalFormat = DecimalFormat("#.######", DecimalFormatSymbols(Locale.US))
        decimalFormat.format(value)
    }
}

fun convertFromMolar(valueMolar: Double, targetUnit: String): Double {
    return when (targetUnit) {
        "M" -> valueMolar
        "mM" -> valueMolar * 1e3
        "µM" -> valueMolar * 1e6
        "nM" -> valueMolar * 1e9
        else -> valueMolar
    }
}

data class AdvancedSerialState(
    val method: Int = 0, // 0 = DF, 1 = Range
    val numDilutions: String = "5",
    val df: String = "10",
    val startConc: String = "1",
    val startConcUnit: ConcUnitAdvanced = ConcUnitAdvanced.M,
    val endConc: String = "1",
    val endConcUnit: ConcUnitAdvanced = ConcUnitAdvanced.uM,
    val volPerUse: String = "100",
    val volPerUseUnit: VolUnitAdvanced = VolUnitAdvanced.uL,
    val replicates: String = "3",
    val error: String = "1",
    val errorUnit: ErrorUnit = ErrorUnit.Percent
)

enum class ConcUnitAdvanced(
    val label: String,
    val multiplier: Double,
    val isMolar: Boolean
) {
    M("M", 1.0, true),
    mM("mM", 1e-3, true),
    uM("µM", 1e-6, true),
    nM("nM", 1e-9, true),
    PercentWV("% (w/v)", 1.0, false),
    PercentWW("% (w/w)", 1.0, false),
    PercentVV("% (v/v)", 1.0, false),
    PPM("ppm", 1.0, false),
    PPB("ppb", 1.0, false),
    PPT("ppt", 1.0, false)
}

enum class VolUnitAdvanced(val label: String, val multiplier: Double) {
    L("L", 1.0),
    mL("mL", 1e-3),
    uL("µL", 1e-6)
}

enum class ErrorUnit(val label: String, val multiplier: Double) {
    Percent("%", 1.0),
    L("L", 1.0),
    mL("mL", 1e-3),
    uL("µL", 1e-6)
}

data class StepResult(
    val stepNumber: Int,
    val rawConcentration: Double = 0.0,
    val rawErrorBound: Double = 0.0,
    val concentrationMolar: Double = 0.0,
    val errorBoundMolar: Double = 0.0,
    val unitLabel: String = "M",
    val concentration: String,
    val errorBound: String
)

data class SerialResult(
    val df: String,
    val transferVol: String,
    val diluentVol: String,
    val totalVol: String,
    val startUnitLabel: String = "M",
    val isMolarUnit: Boolean = true,
    val steps: List<StepResult>
)
