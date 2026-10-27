package com.example.ui.calculators.molarmassgas

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class MolarMassGasViewModel : ViewModel() {
    val massInput = MutableStateFlow("")
    val tempInput = MutableStateFlow("")
    val tempUnit = MutableStateFlow(TempUnit.Celsius)
    val pressureInput = MutableStateFlow("")
    val volInput = MutableStateFlow("")
    val volUnit = MutableStateFlow(VolUnit.Liters)

    val result: StateFlow<String> = combine<Any, String>(
        massInput, tempInput, tempUnit, pressureInput, volInput, volUnit
    ) { inputs ->
        val m = (inputs[0] as String).toDoubleOrNull() ?: return@combine ""
        val tStr = inputs[1] as String
        val tUnit = inputs[2] as TempUnit
        val pStr = inputs[3] as String
        val vStr = inputs[4] as String
        val vUnit = inputs[5] as VolUnit

        val t = tStr.toDoubleOrNull() ?: return@combine ""
        val p = pStr.toDoubleOrNull() ?: return@combine ""
        val v = vStr.toDoubleOrNull() ?: return@combine ""

        if (m <= 0.0 || p <= 0.0 || v <= 0.0) return@combine "Invalid input"

        val tKelvin = if (tUnit == TempUnit.Celsius) t + 273.15 else t
        val vLiters = if (vUnit == VolUnit.Milliliters) v / 1000.0 else v

        // M = (mRT) / (PV) -> Ideal Gas Law
        val r = 0.08206 // L*atm/(mol*K)
        val molarMass = (m * r * tKelvin) / (p * vLiters)

        String.format("%.4f g/mol", molarMass)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")
}

enum class TempUnit(val label: String) { Celsius("°C"), Kelvin("K") }
enum class VolUnit(val label: String) { Milliliters("mL"), Liters("L") }
