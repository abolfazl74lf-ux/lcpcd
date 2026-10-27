package com.example.ui.calculators.molarity

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class MolarityViewModel : ViewModel() {
    val inputState = MutableStateFlow(MolarityInput())

    fun updateInput(updater: (MolarityInput) -> MolarityInput) {
        val prev = inputState.value
        val rawNext = updater(prev)
        inputState.value = normalizeInput(prev, rawNext)
    }

    fun updateField(field: MolarityField, rawValue: String) {
        val prev = inputState.value
        val updatedOrder = if (rawValue.isNotBlank()) {
            listOf(field) + prev.editOrder.filter { it != field }
        } else {
            prev.editOrder.filter { it != field }
        }
        val rawNext = when (field) {
            MolarityField.MASS -> prev.copy(mass = rawValue, editOrder = updatedOrder)
            MolarityField.MW -> prev.copy(mw = rawValue, editOrder = updatedOrder)
            MolarityField.VOLUME -> prev.copy(volume = rawValue, editOrder = updatedOrder)
            MolarityField.CONC -> prev.copy(conc = rawValue, editOrder = updatedOrder)
            MolarityField.MOLARITY -> prev.copy(molarity = rawValue, editOrder = updatedOrder)
        }
        inputState.value = pruneOverconstrainedInputs(rawNext)
    }

    private fun normalizeInput(prev: MolarityInput, next: MolarityInput): MolarityInput {
        val changedField = when {
            next.mass != prev.mass -> MolarityField.MASS to next.mass
            next.mw != prev.mw -> MolarityField.MW to next.mw
            next.volume != prev.volume -> MolarityField.VOLUME to next.volume
            next.conc != prev.conc -> MolarityField.CONC to next.conc
            next.molarity != prev.molarity -> MolarityField.MOLARITY to next.molarity
            else -> null
        }
        if (changedField != null) {
            val (field, value) = changedField
            val updatedOrder = if (value.isNotBlank()) {
                listOf(field) + next.editOrder.filter { it != field }
            } else {
                next.editOrder.filter { it != field }
            }
            return pruneOverconstrainedInputs(next.copy(editOrder = updatedOrder))
        }
        return pruneOverconstrainedInputs(next)
    }

    /**
     * Ensures at most 3 independent inputs are active at once, and at most 2 within
     * either coupled triangle ({MASS, VOLUME, CONC} or {CONC, MW, MOLARITY}), keeping
     * the most recently edited fields and clearing the oldest conflicting field so it
     * can be recalculated automatically.
     */
    private fun pruneOverconstrainedInputs(input: MolarityInput): MolarityInput {
        val mvcGroup = setOf(MolarityField.MASS, MolarityField.VOLUME, MolarityField.CONC)
        val cmmGroup = setOf(MolarityField.CONC, MolarityField.MW, MolarityField.MOLARITY)

        fun hasValue(field: MolarityField): Boolean = when (field) {
            MolarityField.MASS -> input.mass.isNotBlank()
            MolarityField.MW -> input.mw.isNotBlank()
            MolarityField.VOLUME -> input.volume.isNotBlank()
            MolarityField.CONC -> input.conc.isNotBlank()
            MolarityField.MOLARITY -> input.molarity.isNotBlank()
        }

        val orderedNonEmpty = (input.editOrder + MolarityField.entries)
            .distinct()
            .filter { hasValue(it) }

        val kept = mutableSetOf<MolarityField>()
        for (field in orderedNonEmpty) {
            val candidate = kept + field
            val mvcCount = candidate.count { it in mvcGroup }
            val cmmCount = candidate.count { it in cmmGroup }
            if (candidate.size <= 3 && mvcCount <= 2 && cmmCount <= 2) {
                kept.add(field)
            }
        }

        return input.copy(
            mass = if (MolarityField.MASS in kept) input.mass else "",
            mw = if (MolarityField.MW in kept) input.mw else "",
            volume = if (MolarityField.VOLUME in kept) input.volume else "",
            conc = if (MolarityField.CONC in kept) input.conc else "",
            molarity = if (MolarityField.MOLARITY in kept) input.molarity else "",
            editOrder = orderedNonEmpty.filter { it in kept }
        )
    }

    fun clearAll() {
        inputState.value = MolarityInput()
    }

    val uiState = inputState.map { input ->
        var m = input.mass.toDoubleOrNull()?.times(input.massUnit.multiplier)
        var mw = input.mw.toDoubleOrNull()?.times(input.mwUnit.multiplier)
        var v = input.volume.toDoubleOrNull()?.times(input.volUnit.multiplier)
        var c = input.conc.toDoubleOrNull()?.times(input.concUnit.multiplier)
        var mol = input.molarity.toDoubleOrNull()?.times(input.molarityUnit.multiplier)

        var changed = true
        var iterations = 0
        while (changed && iterations < 5) {
            changed = false
            iterations++

            if (c == null && m != null && v != null && v != 0.0) { c = m / v; changed = true }
            if (m == null && c != null && v != null) { m = c * v; changed = true }
            if (v == null && m != null && c != null && c != 0.0) { v = m / c; changed = true }

            if (c == null && mol != null && mw != null) { c = mol * mw; changed = true }
            if (mol == null && c != null && mw != null && mw != 0.0) { mol = c / mw; changed = true }
            if (mw == null && c != null && mol != null && mol != 0.0) { mw = c / mol; changed = true }
            
            if (m == null && mol != null && v != null && mw != null) { m = mol * v * mw; changed = true }
            if (mol == null && m != null && v != null && v != 0.0 && mw != null && mw != 0.0) { mol = (m / mw) / v; changed = true }
            if (v == null && m != null && mw != null && mw != 0.0 && mol != null && mol != 0.0) { v = (m / mw) / mol; changed = true }
            if (mw == null && m != null && v != null && v != 0.0 && mol != null && mol != 0.0) { mw = m / (mol * v); changed = true }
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

        MolarityUiState(
            mass = makeField(input.mass, m, input.massUnit.multiplier),
            massUnit = input.massUnit,
            mw = makeField(input.mw, mw, input.mwUnit.multiplier),
            mwUnit = input.mwUnit,
            volume = makeField(input.volume, v, input.volUnit.multiplier),
            volUnit = input.volUnit,
            conc = makeField(input.conc, c, input.concUnit.multiplier),
            concUnit = input.concUnit,
            molarity = makeField(input.molarity, mol, input.molarityUnit.multiplier),
            molarityUnit = input.molarityUnit
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MolarityUiState())

    private fun format(value: Double): String {
        if (value == 0.0) return "0"
        val abs = kotlin.math.abs(value)
        return if (abs < 1e-4 || abs > 1e6) {
            String.format(java.util.Locale.US, "%.4e", value)
        } else {
            String.format(java.util.Locale.US, "%.4f", value).trimEnd('0').trimEnd('.')
        }
    }

    /**
     * Dynamically constructs the mathematical formula and step label based on
     * which field in the omni-directional calculator was calculated/targeted.
     */
    fun getExportFormula(uiState: MolarityUiState): Pair<String, String> {
        fun toBase(rawText: String, multiplier: Double, defaultVal: Double): String {
            val num = rawText.toDoubleOrNull() ?: defaultVal
            val baseVal = num * multiplier
            return if (baseVal == 0.0) "0"
            else if (baseVal % 1.0 == 0.0 && kotlin.math.abs(baseVal) < 1e9) baseVal.toLong().toString()
            else {
                val s = String.format(java.util.Locale.US, "%.6g", baseVal)
                if (s.contains(".") && !s.contains("e", ignoreCase = true)) s.trimEnd('0').trimEnd('.') else s
            }
        }

        val massVal = toBase(uiState.mass.text, uiState.massUnit.multiplier, 1.0)
        val mwVal = toBase(uiState.mw.text, uiState.mwUnit.multiplier, 177.0)
        val volVal = toBase(uiState.volume.text, uiState.volUnit.multiplier, 1.0)
        val molVal = toBase(uiState.molarity.text, uiState.molarityUnit.multiplier, 1.0)

        return when {
            uiState.mass.isCalculated -> {
                "$molVal * $mwVal * $volVal" to "Mass (g)"
            }
            uiState.volume.isCalculated -> {
                "$massVal / ($mwVal * $molVal)" to "Volume (L)"
            }
            uiState.mw.isCalculated -> {
                "$massVal / ($molVal * $volVal)" to "Molar Mass (g/mol)"
            }
            uiState.conc.isCalculated && !uiState.molarity.isCalculated -> {
                "$massVal / $volVal" to "Concentration"
            }
            else -> {
                // Target is Molarity (or fallback)
                "$massVal / ($mwVal * $volVal)" to "Molarity (M)"
            }
        }
    }
}

enum class MolarityField {
    MASS, MW, VOLUME, CONC, MOLARITY
}

data class MolarityInput(
    val mass: String = "", val massUnit: MassUnit = MassUnit.g,
    val mw: String = "", val mwUnit: MwUnit = MwUnit.g_mol,
    val volume: String = "", val volUnit: VolUnit = VolUnit.L,
    val conc: String = "", val concUnit: ConcUnit = ConcUnit.g_L,
    val molarity: String = "", val molarityUnit: MolUnit = MolUnit.M,
    val editOrder: List<MolarityField> = emptyList()
)

data class FieldState(val text: String = "", val isCalculated: Boolean = false)

data class MolarityUiState(
    val mass: FieldState = FieldState(), val massUnit: MassUnit = MassUnit.g,
    val mw: FieldState = FieldState(), val mwUnit: MwUnit = MwUnit.g_mol,
    val volume: FieldState = FieldState(), val volUnit: VolUnit = VolUnit.L,
    val conc: FieldState = FieldState(), val concUnit: ConcUnit = ConcUnit.g_L,
    val molarity: FieldState = FieldState(), val molarityUnit: MolUnit = MolUnit.M
)

enum class MassUnit(val label: String, val multiplier: Double) {
    ug("µg", 1e-6), mg("mg", 1e-3), g("g", 1.0), kg("kg", 1e3)
}
enum class MwUnit(val label: String, val multiplier: Double) {
    g_mol("g/mol", 1.0),
    Da("Da", 1.0),
    kDa("kDa", 1e3),
    kg_mol("kg/mol", 1e3)
}
enum class VolUnit(val label: String, val multiplier: Double) {
    uL("µL", 1e-6), mL("mL", 1e-3), L("L", 1.0)
}
enum class ConcUnit(val label: String, val multiplier: Double) {
    ug_L("µg/L", 1e-6),
    mg_L("mg/L", 1e-3),
    g_L("g/L", 1.0),
    ng_mL("ng/mL", 1e-6),
    ug_mL("µg/mL", 1e-3),
    mg_mL("mg/mL", 1.0)
}
enum class MolUnit(val label: String, val multiplier: Double) {
    M("M", 1.0), mM("mM", 1e-3), uM("µM", 1e-6), nM("nM", 1e-9), pM("pM", 1e-12)
}
