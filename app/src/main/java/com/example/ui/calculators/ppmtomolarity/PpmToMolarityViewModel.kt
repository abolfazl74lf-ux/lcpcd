package com.example.ui.calculators.ppmtomolarity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ui.calculators.normality.calculateMolarMass
import kotlinx.coroutines.flow.MutableStateFlow
import androidx.lifecycle.viewModelScope as scope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.Locale

class PpmToMolarityViewModel : ViewModel() {
    val inputState = MutableStateFlow(AdvPpmInput())

    fun updateInput(updater: (AdvPpmInput) -> AdvPpmInput) {
        inputState.value = updater(inputState.value)
    }

    /**
     * Parses the entered chemical formula in real time using [calculateMolarMass].
     * When a valid chemical formula is detected, automatically populates the
     * Molar Mass of Solute (mm) field and triggers recalculation of dependent concentrations.
     */
    fun onCompoundFormulaChanged(formula: String) {
        val parsedMw = calculateMolarMass(formula)
        if (parsedMw != null && parsedMw > 0.0) {
            val formattedMw = String.format(Locale.US, "%.3f", parsedMw)
                .trimEnd('0')
                .trimEnd('.')
            inputState.value = inputState.value.copy(
                compoundFormula = formula,
                mm = formattedMw
            )
        } else {
            inputState.value = inputState.value.copy(
                compoundFormula = formula
            )
        }
    }

    fun clearAll() {
        inputState.value = AdvPpmInput()
    }

    val uiState = inputState.map { input ->
        var trace = input.trace.toDoubleOrNull()?.times(input.traceUnit.multiplier) // ppm
        var mol = input.molarity.toDoubleOrNull()?.times(input.molarityUnit.multiplier) // M
        var ww = input.ww.toDoubleOrNull()?.times(input.wwUnit.multiplier) // %
        var wv = input.wv.toDoubleOrNull()?.times(input.wvUnit.multiplier) // %
        var vv = input.vv.toDoubleOrNull()?.times(input.vvUnit.multiplier) // %
        
        var mm = input.mm.toDoubleOrNull()?.times(input.mmUnit.multiplier) // g/mol
        var ds = input.ds.toDoubleOrNull()?.times(input.dsUnit.multiplier) // g/mL
        var dsolute = input.dsolute.toDoubleOrNull()?.times(input.dsoluteUnit.multiplier) // g/mL

        var changed = true
        var iterations = 0
        while (changed && iterations < 10) {
            changed = false
            iterations++

            // wv <-> ppm (wv% = ppm / 10000)
            if (wv == null && trace != null) { wv = trace / 10000.0; changed = true }
            if (trace == null && wv != null) { trace = wv * 10000.0; changed = true }

            // trace <-> molarity (ppm = M * MM * 1000)
            if (trace == null && mol != null && mm != null && mm != 0.0) { trace = mol * mm * 1000.0; changed = true }
            if (mol == null && trace != null && mm != null && mm != 0.0) { mol = trace / (mm * 1000.0); changed = true }
            if (mm == null && trace != null && mol != null && mol != 0.0) { mm = trace / (mol * 1000.0); changed = true }

            // wv <-> ww (wv = ww * ds)
            if (wv == null && ww != null && ds != null) { wv = ww * ds; changed = true }
            if (ww == null && wv != null && ds != null && ds != 0.0) { ww = wv / ds; changed = true }
            if (ds == null && wv != null && ww != null && ww != 0.0) { ds = wv / ww; changed = true }

            // wv <-> vv (wv = vv * dsolute)
            if (wv == null && vv != null && dsolute != null) { wv = vv * dsolute; changed = true }
            if (vv == null && wv != null && dsolute != null && dsolute != 0.0) { vv = wv / dsolute; changed = true }
            if (dsolute == null && wv != null && vv != null && vv != 0.0) { dsolute = wv / vv; changed = true }
        }

        fun makeField(raw: String, calcVal: Double?, divider: Double): FieldState {
            return if (raw.isNotEmpty()) {
                FieldState(raw, false)
            } else if (calcVal != null && !calcVal.isNaN() && !calcVal.isInfinite()) {
                FieldState(format(calcVal / divider), true)
            } else {
                FieldState("", false)
            }
        }

        AdvPpmUiState(
            compoundFormula = input.compoundFormula,
            trace = makeField(input.trace, trace, input.traceUnit.multiplier), traceUnit = input.traceUnit,
            molarity = makeField(input.molarity, mol, input.molarityUnit.multiplier), molarityUnit = input.molarityUnit,
            ww = makeField(input.ww, ww, input.wwUnit.multiplier), wwUnit = input.wwUnit,
            wv = makeField(input.wv, wv, input.wvUnit.multiplier), wvUnit = input.wvUnit,
            vv = makeField(input.vv, vv, input.vvUnit.multiplier), vvUnit = input.vvUnit,
            mm = makeField(input.mm, mm, input.mmUnit.multiplier), mmUnit = input.mmUnit,
            ds = makeField(input.ds, ds, input.dsUnit.multiplier), dsUnit = input.dsUnit,
            dsolute = makeField(input.dsolute, dsolute, input.dsoluteUnit.multiplier), dsoluteUnit = input.dsoluteUnit
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AdvPpmUiState())

    private fun format(value: Double): String {
        if (value == 0.0) return "0"
        val abs = kotlin.math.abs(value)
        return if (abs < 1e-4 || abs > 1e6) {
            String.format(Locale.US, "%.4e", value)
        } else {
            String.format(Locale.US, "%.5f", value).trimEnd('0').trimEnd('.')
        }
    }
}

data class AdvPpmInput(
    val compoundFormula: String = "",
    val trace: String = "", val traceUnit: TraceUnit = TraceUnit.ppm,
    val molarity: String = "", val molarityUnit: MolUnit = MolUnit.M,
    val ww: String = "", val wwUnit: PercentUnit = PercentUnit.Percent,
    val wv: String = "", val wvUnit: PercentUnit = PercentUnit.Percent,
    val vv: String = "", val vvUnit: PercentUnit = PercentUnit.Percent,
    val mm: String = "", val mmUnit: MwUnit = MwUnit.g_mol,
    val ds: String = "", val dsUnit: DensityUnit = DensityUnit.g_mL,
    val dsolute: String = "", val dsoluteUnit: DensityUnit = DensityUnit.g_mL
)

data class FieldState(val text: String = "", val isCalculated: Boolean = false)

data class AdvPpmUiState(
    val compoundFormula: String = "",
    val trace: FieldState = FieldState(), val traceUnit: TraceUnit = TraceUnit.ppm,
    val molarity: FieldState = FieldState(), val molarityUnit: MolUnit = MolUnit.M,
    val ww: FieldState = FieldState(), val wwUnit: PercentUnit = PercentUnit.Percent,
    val wv: FieldState = FieldState(), val wvUnit: PercentUnit = PercentUnit.Percent,
    val vv: FieldState = FieldState(), val vvUnit: PercentUnit = PercentUnit.Percent,
    val mm: FieldState = FieldState(), val mmUnit: MwUnit = MwUnit.g_mol,
    val ds: FieldState = FieldState(), val dsUnit: DensityUnit = DensityUnit.g_mL,
    val dsolute: FieldState = FieldState(), val dsoluteUnit: DensityUnit = DensityUnit.g_mL
)

enum class TraceUnit(val label: String, val multiplier: Double) {
    ppm("ppm", 1.0), ppb("ppb", 0.001)
}
enum class MolUnit(val label: String, val multiplier: Double) {
    M("M", 1.0), mM("mM", 1e-3), uM("µM", 1e-6), nM("nM", 1e-9)
}
enum class PercentUnit(val label: String, val multiplier: Double) {
    Percent("%", 1.0)
}
enum class MwUnit(val label: String, val multiplier: Double) {
    g_mol("g/mol", 1.0)
}
enum class DensityUnit(val label: String, val multiplier: Double) {
    g_mL("g/mL", 1.0), g_cm3("g/cm³", 1.0), kg_L("kg/L", 1.0)
}
