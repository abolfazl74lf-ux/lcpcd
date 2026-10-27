package com.example.ui.calculators.concentration

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*

class ConcentrationViewModel : ViewModel() {
    val uiState = MutableStateFlow(AdvConcentrationState())

    fun updateState(updater: (AdvConcentrationState) -> AdvConcentrationState) {
        uiState.value = updater(uiState.value)
    }

    val result = uiState.map { calculate(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AdvConcentrationResult())

    private fun calculate(state: AdvConcentrationState): AdvConcentrationResult {
        val results = mutableListOf<Pair<String, String>>()

        when (state.method) {
            AdvCalcMethod.MassVolPercent -> {
                var m = state.massSolute.toDoubleOrNull()?.times(state.massSoluteUnit.toGrams)
                var v = state.volSolution.toDoubleOrNull()?.times(state.volSolutionUnit.toLiters)?.times(1000.0) // to mL
                var c = state.concPercentWv.toDoubleOrNull()

                if (m != null && v != null && v != 0.0 && c == null) {
                    c = (m / v) * 100
                } else if (m != null && c != null && c != 0.0 && v == null) {
                    v = (m / c) * 100
                } else if (v != null && c != null && m == null) {
                    m = (c * v) / 100
                }

                if (state.massSolute.toDoubleOrNull() == null && m != null) results.add("Mass of Solute" to format(m / state.massSoluteUnit.toGrams) + " " + state.massSoluteUnit.label)
                if (state.volSolution.toDoubleOrNull() == null && v != null) results.add("Volume of Solution" to format(v / (state.volSolutionUnit.toLiters * 1000.0)) + " " + state.volSolutionUnit.label)
                if (state.concPercentWv.toDoubleOrNull() == null && c != null) results.add("Concentration" to format(c) + " % (m/v)")
            }

            AdvCalcMethod.MassPercent -> {
                var mSolute = state.massSolute.toDoubleOrNull()?.times(state.massSoluteUnit.toGrams)
                var mSolution = state.massSolution.toDoubleOrNull()?.times(state.massSolutionUnit.toGrams)
                var c = state.concPercentWw.toDoubleOrNull()

                if (mSolute != null && mSolution != null && mSolution != 0.0 && c == null) {
                    c = (mSolute / mSolution) * 100
                } else if (mSolute != null && c != null && c != 0.0 && mSolution == null) {
                    mSolution = (mSolute / c) * 100
                } else if (mSolution != null && c != null && mSolute == null) {
                    mSolute = (c * mSolution) / 100
                }

                if (state.massSolute.toDoubleOrNull() == null && mSolute != null) results.add("Mass of Solute" to format(mSolute / state.massSoluteUnit.toGrams) + " " + state.massSoluteUnit.label)
                if (state.massSolution.toDoubleOrNull() == null && mSolution != null) results.add("Mass of Solution" to format(mSolution / state.massSolutionUnit.toGrams) + " " + state.massSolutionUnit.label)
                if (state.concPercentWw.toDoubleOrNull() == null && c != null) results.add("Concentration" to format(c) + " % (w/w)")
            }

            AdvCalcMethod.Molarity -> {
                var m = state.massSolute.toDoubleOrNull()?.times(state.massSoluteUnit.toGrams)
                var mm = state.molarMass.toDoubleOrNull()
                var n: Double? = null // Moles is strictly a calculated intermediate value
                var v = state.volSolution.toDoubleOrNull()?.times(state.volSolutionUnit.toLiters)
                var c = state.molarity.toDoubleOrNull()?.times(state.molarityUnit.toMolar)

                var changed = true
                var iterations = 0
                while (changed && iterations < 10) {
                    changed = false
                    iterations++
                    // Priority 1: Calculate intermediate moles if we have C and V
                    if (c != null && v != null && n == null) { n = c * v; changed = true }
                    // Priority 2: Calculate intermediate moles if we have M and MM
                    if (m != null && mm != null && mm != 0.0 && n == null) { n = m / mm; changed = true }
                    
                    if (n != null && mm != null && m == null) { m = n * mm; changed = true }
                    if (m != null && n != null && n != 0.0 && mm == null) { mm = m / n; changed = true }
                    
                    if (n != null && v != null && v != 0.0 && c == null) { c = n / v; changed = true }
                    if (c != null && n != null && c != 0.0 && v == null) { v = n / c; changed = true }
                }

                if (state.massSolute.toDoubleOrNull() == null && m != null) results.add("Mass of Solute" to format(m / state.massSoluteUnit.toGrams) + " " + state.massSoluteUnit.label)
                if (state.molarMass.toDoubleOrNull() == null && mm != null) results.add("Molar Mass" to format(mm) + " g/mol")
                if (n != null) results.add("Moles of Solute" to format(n) + " mol")
                if (state.volSolution.toDoubleOrNull() == null && v != null) results.add("Volume of Solution" to format(v / state.volSolutionUnit.toLiters) + " " + state.volSolutionUnit.label)
                if (state.molarity.toDoubleOrNull() == null && c != null) results.add("Molarity" to format(c / state.molarityUnit.toMolar) + " " + state.molarityUnit.label)
            }

            AdvCalcMethod.Dilution -> {
                var c1 = state.c1.toDoubleOrNull()?.times(state.c1Unit.toMolar)
                var v1 = state.v1.toDoubleOrNull()?.times(state.v1Unit.toLiters)
                var c2 = state.c2.toDoubleOrNull()?.times(state.c2Unit.toMolar)
                var v2 = state.v2.toDoubleOrNull()?.times(state.v2Unit.toLiters)

                if (c1 != null && v1 != null && c2 != null && c2 != 0.0 && v2 == null) { v2 = (c1 * v1) / c2 }
                else if (c1 != null && v1 != null && v2 != null && v2 != 0.0 && c2 == null) { c2 = (c1 * v1) / v2 }
                else if (c2 != null && v2 != null && c1 != null && c1 != 0.0 && v1 == null) { v1 = (c2 * v2) / c1 }
                else if (c2 != null && v2 != null && v1 != null && v1 != 0.0 && c1 == null) { c1 = (c2 * v2) / v1 }

                if (state.c1.toDoubleOrNull() == null && c1 != null) results.add("Initial Concentration" to format(c1 / state.c1Unit.toMolar) + " " + state.c1Unit.label)
                if (state.v1.toDoubleOrNull() == null && v1 != null) results.add("Initial Volume" to format(v1 / state.v1Unit.toLiters) + " " + state.v1Unit.label)
                if (state.c2.toDoubleOrNull() == null && c2 != null) results.add("Desired Concentration" to format(c2 / state.c2Unit.toMolar) + " " + state.c2Unit.label)
                if (state.v2.toDoubleOrNull() == null && v2 != null) results.add("Required Volume" to format(v2 / state.v2Unit.toLiters) + " " + state.v2Unit.label)
            }

            AdvCalcMethod.Density -> {
                var d = state.density.toDoubleOrNull()?.times(state.densityUnit.toGperML)
                var mm = state.molarMass.toDoubleOrNull()
                var c = state.molarity.toDoubleOrNull()?.times(state.molarityUnit.toMolar)
                var p = state.concPercentWw.toDoubleOrNull()
                var s = state.massPer100g.toDoubleOrNull()

                var changed = true
                var iterations = 0
                while (changed && iterations < 10) {
                    changed = false
                    iterations++
                    if (p != null && p != 100.0 && s == null) { s = (100 * p) / (100 - p); changed = true }
                    if (s != null && s != -100.0 && p == null) { p = (100 * s) / (100 + s); changed = true }

                    if (p != null && d != null && mm != null && mm != 0.0 && c == null) { c = (p * d * 10) / mm; changed = true }
                    if (c != null && mm != null && d != null && d != 0.0 && p == null) { p = (c * mm) / (d * 10); changed = true }
                    if (c != null && mm != null && p != null && p != 0.0 && d == null) { d = (c * mm) / (p * 10); changed = true }
                    if (p != null && d != null && c != null && c != 0.0 && mm == null) { mm = (p * d * 10) / c; changed = true }
                }

                if (state.density.toDoubleOrNull() == null && d != null) results.add("Density" to format(d / state.densityUnit.toGperML) + " " + state.densityUnit.label)
                if (state.molarMass.toDoubleOrNull() == null && mm != null) results.add("Molar Mass" to format(mm) + " g/mol")
                if (state.molarity.toDoubleOrNull() == null && c != null) results.add("Molarity" to format(c / state.molarityUnit.toMolar) + " " + state.molarityUnit.label)
                if (state.concPercentWw.toDoubleOrNull() == null && p != null) results.add("Percentage (w/w %)" to format(p) + " %")
                if (state.massPer100g.toDoubleOrNull() == null && s != null) results.add("Mass / 100g water" to format(s) + " g / 100g H₂O")
            }
        }

        return AdvConcentrationResult(calculatedFields = results)
    }

    private fun format(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return "N/A"
        if (value == 0.0) return "0.0000"
        val abs = kotlin.math.abs(value)
        return if (abs < 1e-3 || abs > 1e4) String.format("%.4e", value)
        else String.format("%.4f", value)
    }
}

enum class AdvCalcMethod(val title: String) {
    MassVolPercent("Mass volume percent (w/v%)"),
    MassPercent("Mass percent (w/w%)"),
    Molarity("Molarity concentration"),
    Dilution("Solution dilution"),
    Density("Concentration from density")
}

enum class AdvMassUnit(val label: String, val toGrams: Double) {
    ug("µg", 1e-6), mg("mg", 1e-3), g("g", 1.0), kg("kg", 1e3),
    oz("oz", 28.3495), lb("lb", 453.592)
}
enum class AdvVolUnit(val label: String, val toLiters: Double) {
    uL("µL", 1e-6), mL("mL", 1e-3), L("L", 1.0)
}
enum class AdvMolUnit(val label: String, val toMolar: Double) {
    M("M", 1.0), mM("mM", 1e-3), uM("µM", 1e-6), nM("nM", 1e-9), pM("pM", 1e-12), fM("fM", 1e-15)
}
enum class AdvDensityUnit(val label: String, val toGperML: Double) {
    g_cm3("g/cm³", 1.0), kg_L("kg/L", 1.0)
}

data class AdvConcentrationState(
    val method: AdvCalcMethod = AdvCalcMethod.MassVolPercent,
    val massSolute: String = "", val massSoluteUnit: AdvMassUnit = AdvMassUnit.g,
    val volSolution: String = "", val volSolutionUnit: AdvVolUnit = AdvVolUnit.mL,
    val concPercentWv: String = "",
    val massSolution: String = "", val massSolutionUnit: AdvMassUnit = AdvMassUnit.g,
    val concPercentWw: String = "",
    val molarMass: String = "",
    val moles: String = "",
    val molarity: String = "", val molarityUnit: AdvMolUnit = AdvMolUnit.M,
    val c1: String = "", val c1Unit: AdvMolUnit = AdvMolUnit.M,
    val v1: String = "", val v1Unit: AdvVolUnit = AdvVolUnit.mL,
    val c2: String = "", val c2Unit: AdvMolUnit = AdvMolUnit.M,
    val v2: String = "", val v2Unit: AdvVolUnit = AdvVolUnit.mL,
    val density: String = "", val densityUnit: AdvDensityUnit = AdvDensityUnit.g_cm3,
    val massPer100g: String = ""
)

data class AdvConcentrationResult(
    val calculatedFields: List<Pair<String, String>> = emptyList()
)
