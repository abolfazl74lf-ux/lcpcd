package com.example.ui.calculators.molality

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ui.calculators.normality.calculateMolarMass
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

data class RecentSolute(
    val formula: String,
    val molarMass: String
) {
    val displayLabel: String
        get() = "$formula ($molarMass)"
}

enum class SolventInputMode(val label: String) {
    Mass("Input by Mass"),
    Volume("Input by Volume")
}

enum class MassUnit(val label: String, val toGrams: Double) {
    Kilograms("kg", 1000.0),
    Grams("g", 1.0),
    Milligrams("mg", 1e-3),
    Micrograms("µg", 1e-6),
    Nanograms("ng", 1e-9);

    fun toKg(value: Double): Double = (value * toGrams) / 1000.0
}

enum class VolumeUnit(val label: String, val toMl: Double) {
    Liters("L", 1000.0),
    Milliliters("mL", 1.0),
    Microliters("µL", 0.001)
}

data class MolalityCalculationDetails(
    val molalityResult: String = "",
    val soluteMassGrams: Double? = null,
    val soluteMoles: Double? = null,
    val solventMassKg: Double? = null,
    val solventMassGrams: Double? = null,
    val isValid: Boolean = false,
    val errorMessage: String? = null
)

class MolalityViewModel : ViewModel() {
    val chemicalFormulaInput = MutableStateFlow("")
    val soluteMassInput = MutableStateFlow("")
    val soluteMassUnit = MutableStateFlow(MassUnit.Grams)
    val molarMassInput = MutableStateFlow("")

    val solventMode = MutableStateFlow(SolventInputMode.Mass)

    // Mass mode
    val solventMassInput = MutableStateFlow("")
    val solventMassUnit = MutableStateFlow(MassUnit.Kilograms)

    // Volume mode
    val solventVolumeInput = MutableStateFlow("")
    val solventVolumeUnit = MutableStateFlow(VolumeUnit.Milliliters)
    val solventDensityInput = MutableStateFlow("1.0")

    // Dynamic Recent Solutes (max 6 items, newest first)
    private val _recentSolutes = MutableStateFlow(DEFAULT_RECENT_SOLUTES)
    val recentSolutes: StateFlow<List<RecentSolute>> = _recentSolutes

    private var formulaDebounceJob: Job? = null

    /**
     * Loads persisted recent solutes from SharedPreferences if available,
     * falling back to [DEFAULT_RECENT_SOLUTES] if empty.
     */
    fun loadRecentSolutes(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_RECENT_SOLUTES, null) ?: return
        val loaded = raw.split(";")
            .mapNotNull { entry ->
                val parts = entry.split("|")
                if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                    RecentSolute(formula = parts[0], molarMass = parts[1])
                } else {
                    null
                }
            }
            .take(MAX_RECENT_SOLUTES)
        if (loaded.isNotEmpty()) {
            _recentSolutes.value = loaded
        }
    }

    /**
     * Persists the current recent solutes list to SharedPreferences.
     */
    fun saveRecentSolutes(context: Context, list: List<RecentSolute> = _recentSolutes.value) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val serialized = list.take(MAX_RECENT_SOLUTES)
            .joinToString(";") { "${it.formula}|${it.molarMass}" }
        prefs.edit().putString(KEY_RECENT_SOLUTES, serialized).apply()
    }

    /**
     * Adds or promotes a valid chemical formula and its molar mass to the front of [recentSolutes],
     * avoiding duplicates and capping the list at [MAX_RECENT_SOLUTES] items.
     */
    fun addRecentSolute(formula: String, molarMass: String) {
        val cleanFormula = formula.trim()
        val cleanMw = molarMass.trim()
        if (cleanFormula.isEmpty() || cleanMw.isEmpty()) return

        // Ensure the formula is a valid chemical formula and Mw is positive
        val parsedMw = calculateMolarMass(cleanFormula) ?: return
        val mwValue = cleanMw.toDoubleOrNull() ?: parsedMw
        if (mwValue <= 0.0) return

        val formattedMw = String.format(Locale.US, "%.2f", mwValue)
        val newEntry = RecentSolute(formula = cleanFormula, molarMass = formattedMw)

        val updated = buildList {
            add(newEntry)
            _recentSolutes.value.forEach { existing ->
                if (!existing.formula.equals(cleanFormula, ignoreCase = true)) {
                    add(existing)
                }
            }
        }.take(MAX_RECENT_SOLUTES)

        _recentSolutes.value = updated
    }

    /**
     * Populates both the Chemical Formula field and the Molar Mass field when a recent chip is tapped,
     * and moves the selected solute to the front of the recent list.
     */
    fun onSelectRecentSolute(solute: RecentSolute) {
        formulaDebounceJob?.cancel()
        chemicalFormulaInput.value = solute.formula
        molarMassInput.value = solute.molarMass
        addRecentSolute(solute.formula, solute.molarMass)
    }

    /**
     * Immediately commits the current formula to the recent solutes list (e.g. on keyboard Done/Next).
     */
    fun commitCurrentFormulaToRecent() {
        formulaDebounceJob?.cancel()
        val formula = chemicalFormulaInput.value.trim()
        val mw = molarMassInput.value.trim()
        if (formula.isNotEmpty() && mw.isNotEmpty()) {
            addRecentSolute(formula, mw)
        }
    }

    /**
     * Updates [chemicalFormulaInput] and automatically computes & populates [molarMassInput]
     * in real-time when a valid chemical formula is entered. Also schedules an auto-add to
     * [recentSolutes] once the user finishes typing a valid formula.
     */
    fun onChemicalFormulaChanged(formula: String) {
        chemicalFormulaInput.value = formula
        formulaDebounceJob?.cancel()
        if (formula.isBlank()) return

        val parsedMw = calculateMolarMass(formula)
        if (parsedMw != null && parsedMw > 0.0) {
            val formattedMw = String.format(Locale.US, "%.3f", parsedMw)
                .trimEnd('0')
                .trimEnd('.')
            molarMassInput.value = formattedMw

            formulaDebounceJob = viewModelScope.launch {
                delay(700L)
                addRecentSolute(formula.trim(), formattedMw)
            }
        }
    }

    fun resetAll() {
        formulaDebounceJob?.cancel()
        chemicalFormulaInput.value = ""
        soluteMassInput.value = ""
        soluteMassUnit.value = MassUnit.Grams
        molarMassInput.value = ""
        solventMassInput.value = ""
        solventMassUnit.value = MassUnit.Kilograms
        solventVolumeInput.value = ""
        solventVolumeUnit.value = VolumeUnit.Milliliters
        solventDensityInput.value = "1.0"
    }

    val calculationDetails: StateFlow<MolalityCalculationDetails> = combine(
        combine(soluteMassInput, soluteMassUnit, molarMassInput) { sMass, sUnit, mm ->
            Triple(sMass, sUnit, mm)
        },
        solventMode,
        combine(solventMassInput, solventMassUnit) { mass, unit ->
            Pair(mass, unit)
        },
        combine(solventVolumeInput, solventVolumeUnit, solventDensityInput) { vol, unit, density ->
            Triple(vol, unit, density)
        }
    ) { (solStr, solUnit, mmStr), mode, (solvMassStr, solvMassUnit), (solvVolStr, solvVolUnit, densityStr) ->
        val details = calculateMolality(
            solStr = solStr,
            solUnit = solUnit,
            mmStr = mmStr,
            mode = mode,
            solvMassStr = solvMassStr,
            solvMassUnit = solvMassUnit,
            solvVolStr = solvVolStr,
            solvVolUnit = solvVolUnit,
            densityStr = densityStr
        )
        if (details.isValid && chemicalFormulaInput.value.isNotBlank()) {
            addRecentSolute(chemicalFormulaInput.value, mmStr)
        }
        details
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MolalityCalculationDetails())

    val result: StateFlow<String> = calculationDetails.map {
        it.molalityResult
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    fun setSolventMode(mode: SolventInputMode) {
        solventMode.value = mode
    }

    companion object {
        const val MAX_RECENT_SOLUTES = 6
        private const val PREFS_NAME = "molality_recent_solutes_prefs"
        private const val KEY_RECENT_SOLUTES = "recent_solutes_v1"

        val DEFAULT_RECENT_SOLUTES = listOf(
            RecentSolute(formula = "NaCl", molarMass = "58.44"),
            RecentSolute(formula = "C6H12O6", molarMass = "180.16"),
            RecentSolute(formula = "H2SO4", molarMass = "98.08"),
            RecentSolute(formula = "C12H22O11", molarMass = "342.30"),
            RecentSolute(formula = "KCl", molarMass = "74.55"),
            RecentSolute(formula = "CH4N2O", molarMass = "60.06")
        )

        fun calculateMolality(
            solStr: String,
            solUnit: MassUnit,
            mmStr: String,
            mode: SolventInputMode,
            solvMassStr: String,
            solvMassUnit: MassUnit,
            solvVolStr: String,
            solvVolUnit: VolumeUnit,
            densityStr: String
        ): MolalityCalculationDetails {
            val sol = solStr.toDoubleOrNull() ?: return MolalityCalculationDetails()
            val mm = mmStr.toDoubleOrNull() ?: return MolalityCalculationDetails()

            if (sol <= 0.0 || mm <= 0.0) {
                return MolalityCalculationDetails(
                    molalityResult = "Invalid solute input",
                    errorMessage = "Solute mass and molar mass must be greater than zero."
                )
            }

            // Step 1: Normalize solute mass to grams
            val solGrams = sol * solUnit.toGrams
            val moles = solGrams / mm

            // Step 2: Determine solvent mass in kg
            val solvKg: Double
            if (mode == SolventInputMode.Mass) {
                val solv = solvMassStr.toDoubleOrNull() ?: return MolalityCalculationDetails()
                if (solv <= 0.0) {
                    return MolalityCalculationDetails(
                        molalityResult = "Invalid solvent mass",
                        errorMessage = "Solvent mass must be greater than zero."
                    )
                }
                solvKg = solvMassUnit.toKg(solv)
            } else {
                val vol = solvVolStr.toDoubleOrNull() ?: return MolalityCalculationDetails()
                val density = densityStr.toDoubleOrNull() ?: return MolalityCalculationDetails()

                if (vol <= 0.0 || density <= 0.0) {
                    return MolalityCalculationDetails(
                        molalityResult = "Invalid solvent volume/density",
                        errorMessage = "Volume and density must be greater than zero."
                    )
                }
                // Normalize volume to mL, then Solvent Mass (kg) = (Volume in mL * Density in g/mL) / 1000
                val volMl = vol * solvVolUnit.toMl
                solvKg = (volMl * density) / 1000.0
            }

            if (solvKg <= 0.0) {
                return MolalityCalculationDetails(
                    molalityResult = "Invalid solvent mass",
                    errorMessage = "Calculated solvent mass must be positive."
                )
            }

            // Step 3: Compute final Molality (m) = (Solute Mass in g / Solute Molar Mass) / Solvent Mass in kg
            val molality = moles / solvKg

            val formatted = String.format(Locale.US, "%.4f m (mol/kg)", molality)
            return MolalityCalculationDetails(
                molalityResult = formatted,
                soluteMassGrams = solGrams,
                soluteMoles = moles,
                solventMassKg = solvKg,
                solventMassGrams = solvKg * 1000.0,
                isValid = true
            )
        }
    }
}
