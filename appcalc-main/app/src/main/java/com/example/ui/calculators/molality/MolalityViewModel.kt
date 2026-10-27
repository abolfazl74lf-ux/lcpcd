package com.example.ui.calculators.molality

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.Locale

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
        calculateMolality(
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
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MolalityCalculationDetails())

    val result: StateFlow<String> = calculationDetails.map {
        it.molalityResult
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    fun setSolventMode(mode: SolventInputMode) {
        solventMode.value = mode
    }

    companion object {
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
