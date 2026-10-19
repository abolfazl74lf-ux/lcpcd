package com.example.ui.calculators.serialdilution

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlin.math.pow

class SerialDilutionViewModel : ViewModel() {
    val uiState = MutableStateFlow(AdvancedSerialState())

    fun updateState(updater: (AdvancedSerialState) -> AdvancedSerialState) {
        uiState.value = updater(uiState.value)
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
            val endCMolar = endC * state.endConcUnit.multiplier
            if (endCMolar >= startCMolar || endCMolar <= 0.0) return null
            // DF = (C_start / C_end) ^ (1 / numDilutions)
            df = (startCMolar / endCMolar).pow(1.0 / numDilutions)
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
        var currentC = startCMolar
        for (i in 1..numDilutions) {
            currentC /= df
            val currentError = currentC * (i * stepRelError)
            steps.add(StepResult(
                stepNumber = i,
                concentration = formatSci(currentC) + " M",
                errorBound = "± " + formatSci(currentError) + " M"
            ))
        }

        return SerialResult(
            df = String.format("%.4f", df),
            transferVol = formatVol(vTransferLiters),
            diluentVol = formatVol(vDiluentLiters),
            totalVol = formatVol(vTotalLiters),
            steps = steps
        )
    }

    private fun formatSci(value: Double): String {
        if (value == 0.0) return "0.000e0"
        return String.format("%.3e", value)
    }

    private fun formatVol(liters: Double): String {
        return when {
            liters >= 1.0 -> String.format("%.3f L", liters)
            liters >= 1e-3 -> String.format("%.3f mL", liters * 1e3)
            else -> String.format("%.3f µL", liters * 1e6)
        }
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

enum class ConcUnitAdvanced(val label: String, val multiplier: Double) {
    M("M", 1.0),
    mM("mM", 1e-3),
    uM("µM", 1e-6),
    nM("nM", 1e-9),
    pM("pM", 1e-12),
    fM("fM", 1e-15),
    aM("aM", 1e-18),
    zM("zM", 1e-21),
    yM("yM", 1e-24)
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
    val concentration: String,
    val errorBound: String
)

data class SerialResult(
    val df: String,
    val transferVol: String,
    val diluentVol: String,
    val totalVol: String,
    val steps: List<StepResult>
)
