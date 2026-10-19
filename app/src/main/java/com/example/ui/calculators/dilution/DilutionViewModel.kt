package com.example.ui.calculators.dilution

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.util.Locale

class DilutionViewModel : ViewModel() {
    val c1Input = MutableStateFlow("")
    val v1Input = MutableStateFlow("")
    val c2Input = MutableStateFlow("")
    val v2Input = MutableStateFlow("")
    val molecularWeightInput = MutableStateFlow("")

    val c1Unit = MutableStateFlow(ConcentrationUnit.Molar)
    val c2Unit = MutableStateFlow(ConcentrationUnit.Molar)
    val v1Unit = MutableStateFlow(VolumeUnit.Milliliters)
    val v2Unit = MutableStateFlow(VolumeUnit.Milliliters)

    val isCrossUnit: StateFlow<Boolean> = combine(c1Unit, c2Unit) { u1, u2 ->
        u1.isMolarBased != u2.isMolarBased
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    private data class DilutionInputs(
        val c1: String,
        val v1: String,
        val c2: String,
        val v2: String
    )

    private data class DilutionUnits(
        val c1Unit: ConcentrationUnit,
        val c2Unit: ConcentrationUnit,
        val v1Unit: VolumeUnit,
        val v2Unit: VolumeUnit
    )

    private val inputsFlow = combine(c1Input, v1Input, c2Input, v2Input) { c1, v1, c2, v2 ->
        DilutionInputs(c1, v1, c2, v2)
    }

    private val unitsFlow = combine(c1Unit, c2Unit, v1Unit, v2Unit) { u1, u2, v1, v2 ->
        DilutionUnits(u1, u2, v1, v2)
    }

    val result: StateFlow<String> = combine(inputsFlow, unitsFlow, molecularWeightInput) { inputs, units, mw ->
        calculateDilution(
            c1Str = inputs.c1,
            v1Str = inputs.v1,
            c2Str = inputs.c2,
            v2Str = inputs.v2,
            c1Unit = units.c1Unit,
            c2Unit = units.c2Unit,
            v1Unit = units.v1Unit,
            v2Unit = units.v2Unit,
            mwStr = mw
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ""
    )

    fun clearAll() {
        c1Input.value = ""
        v1Input.value = ""
        c2Input.value = ""
        v2Input.value = ""
        molecularWeightInput.value = ""
    }

    fun calculateDilution(
        c1Str: String,
        v1Str: String,
        c2Str: String,
        v2Str: String,
        c1Unit: ConcentrationUnit,
        c2Unit: ConcentrationUnit,
        v1Unit: VolumeUnit,
        v2Unit: VolumeUnit,
        mwStr: String
    ): String {
        val c1 = c1Str.toDoubleOrNull()
        val v1 = v1Str.toDoubleOrNull()
        val c2 = c2Str.toDoubleOrNull()
        val v2 = v2Str.toDoubleOrNull()
        val mw = mwStr.toDoubleOrNull()

        val emptyCount = listOf(c1, v1, c2, v2).count { it == null }

        if (emptyCount == 0) {
            return "All fields are filled. Clear one to calculate."
        }
        if (emptyCount > 1) {
            return "Leave exactly one field empty to calculate"
        }

        val nonNullValues = listOfNotNull(c1, v1, c2, v2)
        if (nonNullValues.any { it <= 0.0 }) {
            return "Values must be greater than zero"
        }

        val isCross = c1Unit.isMolarBased != c2Unit.isMolarBased
        if (isCross && (mw == null || mw <= 0.0)) {
            return "Enter Molecular Weight (g/mol) for cross-unit calculation"
        }

        val effectiveMw = if (isCross) mw!! else (mw ?: 1.0)

        return when {
            c1 == null -> {
                val v1L = toLiters(v1!!, v1Unit)
                val v2L = toLiters(v2!!, v2Unit)
                if (v1L <= 0.0) return "Volume must be greater than zero"
                val c2Base = toBase(c2!!, c2Unit, effectiveMw)
                val c1Base = (c2Base * v2L) / v1L
                val c1Res = fromBase(c1Base, c1Unit, effectiveMw)
                "C1 = ${formatResult(c1Res)} ${c1Unit.label}"
            }
            v1 == null -> {
                val c1Base = toBase(c1!!, c1Unit, effectiveMw)
                val c2Base = toBase(c2!!, c2Unit, effectiveMw)
                val v2L = toLiters(v2!!, v2Unit)
                if (c1Base <= 0.0) return "Concentration must be greater than zero"
                val v1L = (c2Base * v2L) / c1Base
                val v1Res = fromLiters(v1L, v1Unit)
                "V1 = ${formatResult(v1Res)} ${v1Unit.label}"
            }
            c2 == null -> {
                val c1Base = toBase(c1!!, c1Unit, effectiveMw)
                val v1L = toLiters(v1!!, v1Unit)
                val v2L = toLiters(v2!!, v2Unit)
                if (v2L <= 0.0) return "Volume must be greater than zero"
                val c2Base = (c1Base * v1L) / v2L
                val c2Res = fromBase(c2Base, c2Unit, effectiveMw)
                "C2 = ${formatResult(c2Res)} ${c2Unit.label}"
            }
            v2 == null -> {
                val c1Base = toBase(c1!!, c1Unit, effectiveMw)
                val c2Base = toBase(c2!!, c2Unit, effectiveMw)
                val v1L = toLiters(v1!!, v1Unit)
                if (c2Base <= 0.0) return "Concentration must be greater than zero"
                val v2L = (c1Base * v1L) / c2Base
                val v2Res = fromLiters(v2L, v2Unit)
                "V2 = ${formatResult(v2Res)} ${v2Unit.label}"
            }
            else -> ""
        }
    }

    private fun toBase(c: Double, unit: ConcentrationUnit, mw: Double): Double {
        return when (unit) {
            ConcentrationUnit.Molar -> c * mw
            ConcentrationUnit.Millimolar -> (c * 1e-3) * mw
            ConcentrationUnit.Micromolar -> (c * 1e-6) * mw
            ConcentrationUnit.PercentWeightVolume -> c * 10.0
            ConcentrationUnit.GramsPerLiter -> c
            ConcentrationUnit.MilligramsPerLiter -> c * 1e-3
            ConcentrationUnit.PartsPerMillion -> c * 1e-3
        }
    }

    private fun fromBase(base: Double, targetUnit: ConcentrationUnit, mw: Double): Double {
        return when (targetUnit) {
            ConcentrationUnit.Molar -> base / mw
            ConcentrationUnit.Millimolar -> (base / mw) / 1e-3
            ConcentrationUnit.Micromolar -> (base / mw) / 1e-6
            ConcentrationUnit.PercentWeightVolume -> base / 10.0
            ConcentrationUnit.GramsPerLiter -> base
            ConcentrationUnit.MilligramsPerLiter -> base / 1e-3
            ConcentrationUnit.PartsPerMillion -> base / 1e-3
        }
    }

    private fun toLiters(v: Double, unit: VolumeUnit): Double {
        return when (unit) {
            VolumeUnit.Milliliters -> v * 0.001
            VolumeUnit.Liters -> v
        }
    }

    private fun fromLiters(liters: Double, unit: VolumeUnit): Double {
        return when (unit) {
            VolumeUnit.Milliliters -> liters * 1000.0
            VolumeUnit.Liters -> liters
        }
    }

    private fun formatResult(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return "Error"
        val absVal = kotlin.math.abs(value)
        return if (absVal != 0.0 && (absVal < 0.0001 || absVal >= 100_000.0)) {
            String.format(Locale.US, "%.4e", value)
        } else {
            val str = String.format(Locale.US, "%.4f", value)
            if (str.contains(".")) str.trimEnd('0').trimEnd('.') else str
        }
    }
}

enum class ConcentrationUnit(val label: String, val isMolarBased: Boolean) {
    Molar("M", isMolarBased = true),
    Millimolar("mM", isMolarBased = true),
    Micromolar("µM", isMolarBased = true),
    PercentWeightVolume("% (w/v)", isMolarBased = false),
    GramsPerLiter("g/L", isMolarBased = false),
    MilligramsPerLiter("mg/L", isMolarBased = false),
    PartsPerMillion("ppm", isMolarBased = false);

    companion object {
        fun fromLabel(label: String): ConcentrationUnit {
            return values().firstOrNull { it.label == label } ?: Molar
        }
    }
}

enum class VolumeUnit(val label: String) {
    Milliliters("mL"),
    Liters("L");

    companion object {
        fun fromLabel(label: String): VolumeUnit {
            return values().firstOrNull { it.label == label } ?: Milliliters
        }
    }
}
