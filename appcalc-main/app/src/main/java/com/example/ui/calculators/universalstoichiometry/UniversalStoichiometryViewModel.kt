package com.example.ui.calculators.universalstoichiometry

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import com.example.ui.calculators.molarmass.MolarMassViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.DecimalFormat
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

data class UniversalStoichiometryState(
    val formula: String = "H2O",
    val isManualMw: Boolean = false,
    val molarMass: Double = 18.015,
    val manualMwText: String = "18.015",
    val formulaError: String? = null,
    val totalAtomsInFormula: Int = 3,
    val elementBreakdown: List<ElementBreakdownItem> = emptyList(),
    val recentFormulas: List<String> = listOf("H2O", "NaCl", "EtOH", "H2SO4"),

    // Base moles anchor
    val baseMoles: Double? = 1.0,

    // Mass card
    val massText: String = "18.015",
    val massUnit: MassUnit = MassUnit.GRAMS,

    // Moles card
    val molesText: String = "1",
    val molarUnit: MolarUnit = MolarUnit.MOLES,

    // Particles card
    val particlesText: String = "6.022 × 10²³",
    val particleMode: ParticleMode = ParticleMode.MOLECULES,

    // Gas Volume card
    val isGasVolumeExpanded: Boolean = true,
    val gasVolumeText: String = "22.414",
    val gasCondition: GasCondition = GasCondition.STP,
    val gasUnit: GasVolumeUnit = GasVolumeUnit.LITERS,
    val customPressureText: String = "1.0",
    val pressureUnit: PressureUnit = PressureUnit.ATM,
    val customTempText: String = "0",
    val tempUnit: TemperatureUnit = TemperatureUnit.CELSIUS,

    // Solution & Liquid Volume card
    val isSolutionExpanded: Boolean = true,
    val solutionMode: SolutionCardMode = SolutionCardMode.SOLUTION_CONCENTRATION,
    val solutionMolarityText: String = "1.0",
    val molarityUnit: ConcentrationUnit = ConcentrationUnit.MOLAR,
    val solutionVolumeText: String = "1000",
    val solutionVolumeUnit: SolutionVolumeUnit = SolutionVolumeUnit.MILLILITERS,
    val liquidVolumeText: String = "18.015",
    val liquidDensityText: String = "1.0"
)

class UniversalStoichiometryViewModel @JvmOverloads constructor(
    application: Application? = null
) : ViewModel() {
    private val _uiState = MutableStateFlow(UniversalStoichiometryState())
    val uiState: StateFlow<UniversalStoichiometryState> = _uiState.asStateFlow()

    private var prefs: SharedPreferences? = application?.getSharedPreferences("stoichiometry_prefs", Context.MODE_PRIVATE)

    init {
        loadRecentFormulas()
        // Initialize with default H2O
        updateFormulaInternal("H2O", recalculateFromMoles = true)
    }

    fun initStorage(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences("stoichiometry_prefs", Context.MODE_PRIVATE)
            loadRecentFormulas()
        }
    }

    private fun loadRecentFormulas() {
        val saved = prefs?.getString("recent_formulas", null)
        if (!saved.isNullOrBlank()) {
            val list = saved.split(",").map { it.trim() }.filter { it.isNotBlank() }
            if (list.isNotEmpty()) {
                _uiState.value = _uiState.value.copy(recentFormulas = list.take(5))
            }
        }
    }

    private fun saveRecentFormulas(list: List<String>) {
        prefs?.edit()?.putString("recent_formulas", list.take(5).joinToString(","))?.apply()
    }

    fun addRecentFormula(formula: String) {
        val trimmed = formula.trim()
        if (trimmed.isBlank() || trimmed.length < 2) return
        val currentRecents = _uiState.value.recentFormulas
        val updated = (listOf(trimmed) + currentRecents.filterNot { it.equals(trimmed, ignoreCase = true) })
            .take(5)
        _uiState.value = _uiState.value.copy(recentFormulas = updated)
        saveRecentFormulas(updated)
    }

    fun onRecentSelected(formula: String) {
        _uiState.value = _uiState.value.copy(
            isManualMw = false,
            formula = formula
        )
        updateFormulaInternal(formula, recalculateFromMoles = true)
        addRecentFormula(formula)
    }

    // --- FORMULA & SUBSTANCE ---
    fun onFormulaChanged(newFormula: String) {
        val trimmed = newFormula.trim()
        updateFormulaInternal(trimmed, recalculateFromMoles = true)
    }

    fun onToggleManualMw(isManual: Boolean) {
        val current = _uiState.value
        if (isManual) {
            val mw = current.manualMwText.toDoubleOrNull() ?: current.molarMass
            _uiState.value = current.copy(
                isManualMw = true,
                molarMass = if (mw > 0) mw else 18.015,
                formulaError = null
            )
            refreshAllDerivedFields(current.baseMoles, source = EditSource.MOLES)
        } else {
            _uiState.value = current.copy(isManualMw = false)
            updateFormulaInternal(current.formula, recalculateFromMoles = true)
        }
    }

    fun onManualMwChanged(newMwText: String) {
        val current = _uiState.value
        val mw = newMwText.toDoubleOrNull()
        if (mw != null && mw > 0) {
            _uiState.value = current.copy(
                manualMwText = newMwText,
                molarMass = mw,
                formulaError = null
            )
            refreshAllDerivedFields(current.baseMoles, source = EditSource.MOLES)
        } else {
            _uiState.value = current.copy(
                manualMwText = newMwText,
                formulaError = if (newMwText.isNotBlank()) "Please enter a valid positive molecular weight" else null
            )
        }
    }

    fun applyPreset(preset: ChemicalPreset) {
        onRecentSelected(preset.formula)
    }

    // --- MASS CARD ---
    fun onMassChanged(newText: String) {
        val current = _uiState.value
        val parsedVal = parseScientific(newText)
        if (parsedVal != null && parsedVal >= 0 && current.molarMass > 0) {
            val grams = parsedVal * current.massUnit.factorToGrams
            val moles = grams / current.molarMass
            _uiState.value = current.copy(massText = newText, baseMoles = moles)
            refreshAllDerivedFields(moles, source = EditSource.MASS)
        } else {
            _uiState.value = current.copy(massText = newText, baseMoles = null)
            clearDerivedFields(except = EditSource.MASS)
        }
    }

    fun onMassUnitChanged(newUnit: MassUnit) {
        val current = _uiState.value
        _uiState.value = current.copy(massUnit = newUnit)
        if (current.baseMoles != null && current.molarMass > 0) {
            val grams = current.baseMoles * current.molarMass
            val inNewUnit = grams / newUnit.factorToGrams
            _uiState.value = _uiState.value.copy(massText = formatValue(inNewUnit))
        }
    }

    // --- MOLES CARD ---
    fun onMolesChanged(newText: String) {
        val current = _uiState.value
        val parsedVal = parseScientific(newText)
        if (parsedVal != null && parsedVal >= 0) {
            val moles = parsedVal * current.molarUnit.factorToMol
            _uiState.value = current.copy(molesText = newText, baseMoles = moles)
            refreshAllDerivedFields(moles, source = EditSource.MOLES)
        } else {
            _uiState.value = current.copy(molesText = newText, baseMoles = null)
            clearDerivedFields(except = EditSource.MOLES)
        }
    }

    fun onMolarUnitChanged(newUnit: MolarUnit) {
        val current = _uiState.value
        _uiState.value = current.copy(molarUnit = newUnit)
        if (current.baseMoles != null) {
            val inNewUnit = current.baseMoles / newUnit.factorToMol
            _uiState.value = _uiState.value.copy(molesText = formatValue(inNewUnit))
        }
    }

    // --- PARTICLES CARD ---
    fun onParticlesChanged(newText: String) {
        val current = _uiState.value
        val parsedVal = parseScientific(newText)
        if (parsedVal != null && parsedVal >= 0) {
            val atomsMultiplier = if (current.particleMode == ParticleMode.TOTAL_ATOMS && current.totalAtomsInFormula > 0) {
                current.totalAtomsInFormula.toDouble()
            } else {
                1.0
            }
            val molecules = parsedVal / atomsMultiplier
            val moles = molecules / UniversalStoichiometryData.AVOGADRO_CONSTANT
            _uiState.value = current.copy(particlesText = newText, baseMoles = moles)
            refreshAllDerivedFields(moles, source = EditSource.PARTICLES)
        } else {
            _uiState.value = current.copy(particlesText = newText, baseMoles = null)
            clearDerivedFields(except = EditSource.PARTICLES)
        }
    }

    fun onParticleModeChanged(newMode: ParticleMode) {
        val current = _uiState.value
        _uiState.value = current.copy(particleMode = newMode)
        if (current.baseMoles != null) {
            val totalParticles = calculateParticles(current.baseMoles, newMode, current.totalAtomsInFormula)
            _uiState.value = _uiState.value.copy(particlesText = formatScientific(totalParticles))
        }
    }

    // --- GAS VOLUME CARD ---
    fun toggleGasVolumeExpanded() {
        _uiState.value = _uiState.value.copy(isGasVolumeExpanded = !_uiState.value.isGasVolumeExpanded)
    }

    fun onGasVolumeChanged(newText: String) {
        val current = _uiState.value
        val parsedVal = parseScientific(newText)
        val vm = calculateMolarVolume(current)
        if (parsedVal != null && parsedVal >= 0 && vm > 0) {
            val liters = parsedVal * current.gasUnit.factorToLiters
            val moles = liters / vm
            _uiState.value = current.copy(gasVolumeText = newText, baseMoles = moles)
            refreshAllDerivedFields(moles, source = EditSource.GAS_VOLUME)
        } else {
            _uiState.value = current.copy(gasVolumeText = newText, baseMoles = null)
            clearDerivedFields(except = EditSource.GAS_VOLUME)
        }
    }

    fun onGasConditionChanged(newCondition: GasCondition) {
        val current = _uiState.value
        _uiState.value = current.copy(gasCondition = newCondition)
        val vm = calculateMolarVolume(_uiState.value)
        if (current.baseMoles != null && vm > 0) {
            val liters = current.baseMoles * vm
            val inUnit = liters / current.gasUnit.factorToLiters
            _uiState.value = _uiState.value.copy(gasVolumeText = formatValue(inUnit))
        }
    }

    fun onGasUnitChanged(newUnit: GasVolumeUnit) {
        val current = _uiState.value
        _uiState.value = current.copy(gasUnit = newUnit)
        val vm = calculateMolarVolume(current)
        if (current.baseMoles != null && vm > 0) {
            val liters = current.baseMoles * vm
            val inUnit = liters / newUnit.factorToLiters
            _uiState.value = _uiState.value.copy(gasVolumeText = formatValue(inUnit))
        }
    }

    fun onCustomPressureChanged(newP: String) {
        _uiState.value = _uiState.value.copy(customPressureText = newP)
        recomputeGasFromMoles()
    }

    fun onPressureUnitChanged(newUnit: PressureUnit) {
        _uiState.value = _uiState.value.copy(pressureUnit = newUnit)
        recomputeGasFromMoles()
    }

    fun onCustomTempChanged(newT: String) {
        _uiState.value = _uiState.value.copy(customTempText = newT)
        recomputeGasFromMoles()
    }

    fun onTempUnitChanged(newUnit: TemperatureUnit) {
        _uiState.value = _uiState.value.copy(tempUnit = newUnit)
        recomputeGasFromMoles()
    }

    private fun recomputeGasFromMoles() {
        val current = _uiState.value
        val vm = calculateMolarVolume(current)
        if (current.baseMoles != null && vm > 0) {
            val liters = current.baseMoles * vm
            val inUnit = liters / current.gasUnit.factorToLiters
            _uiState.value = current.copy(gasVolumeText = formatValue(inUnit))
        }
    }

    // --- SOLUTION & LIQUID CARD ---
    fun toggleSolutionExpanded() {
        _uiState.value = _uiState.value.copy(isSolutionExpanded = !_uiState.value.isSolutionExpanded)
    }

    fun onSolutionModeChanged(newMode: SolutionCardMode) {
        _uiState.value = _uiState.value.copy(solutionMode = newMode)
        refreshSolutionCardFromMoles(_uiState.value.baseMoles)
    }

    fun onSolutionMolarityChanged(newM: String) {
        val current = _uiState.value
        val molarityVal = parseScientific(newM)
        _uiState.value = current.copy(solutionMolarityText = newM)

        if (molarityVal != null && molarityVal > 0) {
            val c = molarityVal * current.molarityUnit.factorToMolar
            if (current.baseMoles != null) {
                // Adjust required solution volume for the current molar quantity
                val volLiters = current.baseMoles / c
                val inUnit = volLiters / current.solutionVolumeUnit.factorToLiters
                _uiState.value = _uiState.value.copy(solutionVolumeText = formatValue(inUnit))
            } else {
                val volVal = parseScientific(current.solutionVolumeText)
                if (volVal != null && volVal >= 0) {
                    val vL = volVal * current.solutionVolumeUnit.factorToLiters
                    val moles = c * vL
                    _uiState.value = _uiState.value.copy(baseMoles = moles)
                    refreshAllDerivedFields(moles, source = EditSource.SOLUTION)
                }
            }
        }
    }

    fun onMolarityUnitChanged(newUnit: ConcentrationUnit) {
        _uiState.value = _uiState.value.copy(molarityUnit = newUnit)
        refreshSolutionCardFromMoles(_uiState.value.baseMoles)
    }

    fun onSolutionVolumeChanged(newV: String) {
        val current = _uiState.value
        val molarityVal = parseScientific(current.solutionMolarityText)
        val volVal = parseScientific(newV)
        _uiState.value = current.copy(solutionVolumeText = newV)

        if (molarityVal != null && volVal != null && molarityVal > 0 && volVal >= 0) {
            val c = molarityVal * current.molarityUnit.factorToMolar
            val vL = volVal * current.solutionVolumeUnit.factorToLiters
            val moles = c * vL
            _uiState.value = _uiState.value.copy(baseMoles = moles)
            refreshAllDerivedFields(moles, source = EditSource.SOLUTION)
        }
    }

    fun onSolutionVolumeUnitChanged(newUnit: SolutionVolumeUnit) {
        _uiState.value = _uiState.value.copy(solutionVolumeUnit = newUnit)
        refreshSolutionCardFromMoles(_uiState.value.baseMoles)
    }

    fun onLiquidVolumeChanged(newV: String) {
        val current = _uiState.value
        val volMl = parseScientific(newV)
        val density = parseScientific(current.liquidDensityText)
        _uiState.value = current.copy(liquidVolumeText = newV)

        if (volMl != null && density != null && volMl >= 0 && density > 0 && current.molarMass > 0) {
            val massGrams = volMl * density
            val moles = massGrams / current.molarMass
            _uiState.value = _uiState.value.copy(baseMoles = moles)
            refreshAllDerivedFields(moles, source = EditSource.SOLUTION)
        }
    }

    fun onLiquidDensityChanged(newD: String) {
        val current = _uiState.value
        val density = parseScientific(newD)
        _uiState.value = current.copy(liquidDensityText = newD)

        if (density != null && density > 0 && current.molarMass > 0) {
            if (current.baseMoles != null) {
                val massGrams = current.baseMoles * current.molarMass
                val volMl = massGrams / density
                _uiState.value = _uiState.value.copy(liquidVolumeText = formatValue(volMl))
            } else {
                val volMl = parseScientific(current.liquidVolumeText)
                if (volMl != null && volMl >= 0) {
                    val massGrams = volMl * density
                    val moles = massGrams / current.molarMass
                    _uiState.value = _uiState.value.copy(baseMoles = moles)
                    refreshAllDerivedFields(moles, source = EditSource.SOLUTION)
                }
            }
        }
    }

    // --- RESET ---
    fun resetAll() {
        _uiState.value = UniversalStoichiometryState()
        updateFormulaInternal("H2O", recalculateFromMoles = true)
    }

    // --- INTERNAL UPDATES ---
    private fun updateFormulaInternal(formulaStr: String, recalculateFromMoles: Boolean) {
        if (formulaStr.isBlank()) {
            _uiState.value = _uiState.value.copy(
                formula = formulaStr,
                molarMass = 0.0,
                totalAtomsInFormula = 0,
                elementBreakdown = emptyList(),
                formulaError = "Formula is empty"
            )
            return
        }

        try {
            val counts = parseFormula(formulaStr)
            var totalMw = 0.0
            var totalAtoms = 0

            counts.forEach { (elem, count) ->
                val weight = MolarMassViewModel.PERIODIC_TABLE[elem] ?: 0.0
                totalMw += weight * count
                totalAtoms += count
            }

            if (totalMw <= 0.0) {
                _uiState.value = _uiState.value.copy(
                    formula = formulaStr,
                    formulaError = "Could not resolve molecular weight",
                    elementBreakdown = emptyList()
                )
                return
            }

            val baseM = _uiState.value.baseMoles ?: 1.0
            val breakdown = counts.map { (elem, count) ->
                val weight = MolarMassViewModel.PERIODIC_TABLE[elem] ?: 0.0
                val elemMass = weight * count
                val pct = if (totalMw > 0) (elemMass / totalMw) * 100.0 else 0.0
                val massInSample = (elemMass * baseM)
                val specificAtoms = count * baseM * UniversalStoichiometryData.AVOGADRO_CONSTANT

                ElementBreakdownItem(
                    symbol = elem,
                    name = MolarMassViewModel.ELEMENT_NAMES[elem] ?: elem,
                    count = count,
                    atomicWeight = weight,
                    massPercentage = pct,
                    massGrams = massInSample,
                    atomCount = specificAtoms
                )
            }.sortedByDescending { it.massPercentage }

            _uiState.value = _uiState.value.copy(
                formula = formulaStr,
                molarMass = totalMw,
                manualMwText = formatValue(totalMw),
                totalAtomsInFormula = totalAtoms,
                elementBreakdown = breakdown,
                formulaError = null
            )
            addRecentFormula(formulaStr)

            if (recalculateFromMoles) {
                refreshAllDerivedFields(_uiState.value.baseMoles, source = EditSource.MOLES)
            }
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(
                formula = formulaStr,
                formulaError = e.message ?: "Invalid chemical formula",
                elementBreakdown = emptyList()
            )
        }
    }

    private fun refreshAllDerivedFields(moles: Double?, source: EditSource) {
        if (moles == null || moles < 0) {
            clearDerivedFields(source)
            return
        }

        val current = _uiState.value
        val mw = current.molarMass

        // Update Mass
        val newMassText = if (source != EditSource.MASS) {
            val grams = moles * mw
            val inUnit = grams / current.massUnit.factorToGrams
            formatValue(inUnit)
        } else current.massText

        // Update Moles
        val newMolesText = if (source != EditSource.MOLES) {
            val inUnit = moles / current.molarUnit.factorToMol
            formatValue(inUnit)
        } else current.molesText

        // Update Particles
        val newParticlesText = if (source != EditSource.PARTICLES) {
            val totalParticles = calculateParticles(moles, current.particleMode, current.totalAtomsInFormula)
            formatScientific(totalParticles)
        } else current.particlesText

        // Update Gas Volume
        val vm = calculateMolarVolume(current)
        val newGasText = if (source != EditSource.GAS_VOLUME && vm > 0) {
            val liters = moles * vm
            val inUnit = liters / current.gasUnit.factorToLiters
            formatValue(inUnit)
        } else current.gasVolumeText

        // Update Solution Card
        var newSolMolarity = current.solutionMolarityText
        var newSolVol = current.solutionVolumeText
        var newLiquidVol = current.liquidVolumeText

        if (source != EditSource.SOLUTION) {
            if (current.solutionMode == SolutionCardMode.SOLUTION_CONCENTRATION) {
                val molarityVal = parseScientific(current.solutionMolarityText) ?: 1.0
                val c = molarityVal * current.molarityUnit.factorToMolar
                if (c > 0) {
                    val volLiters = moles / c
                    val inUnit = volLiters / current.solutionVolumeUnit.factorToLiters
                    newSolVol = formatValue(inUnit)
                }
            } else {
                val densityVal = parseScientific(current.liquidDensityText) ?: 1.0
                if (densityVal > 0 && mw > 0) {
                    val massGrams = moles * mw
                    val volMl = massGrams / densityVal
                    newLiquidVol = formatValue(volMl)
                }
            }
        }

        // Refresh element breakdown table with current moles
        val updatedBreakdown = current.elementBreakdown.map { item ->
            val elemMassSample = item.atomicWeight * item.count * moles
            val elemAtoms = item.count * moles * UniversalStoichiometryData.AVOGADRO_CONSTANT
            item.copy(massGrams = elemMassSample, atomCount = elemAtoms)
        }

        _uiState.value = current.copy(
            baseMoles = moles,
            massText = newMassText,
            molesText = newMolesText,
            particlesText = newParticlesText,
            gasVolumeText = newGasText,
            solutionMolarityText = newSolMolarity,
            solutionVolumeText = newSolVol,
            liquidVolumeText = newLiquidVol,
            elementBreakdown = updatedBreakdown
        )
    }

    private fun refreshSolutionCardFromMoles(moles: Double?) {
        if (moles == null || moles < 0) return
        val current = _uiState.value
        val mw = current.molarMass
        if (current.solutionMode == SolutionCardMode.SOLUTION_CONCENTRATION) {
            val molarityVal = parseScientific(current.solutionMolarityText) ?: 1.0
            val c = molarityVal * current.molarityUnit.factorToMolar
            if (c > 0) {
                val volLiters = moles / c
                val inUnit = volLiters / current.solutionVolumeUnit.factorToLiters
                _uiState.value = current.copy(solutionVolumeText = formatValue(inUnit))
            }
        } else {
            val densityVal = parseScientific(current.liquidDensityText) ?: 1.0
            if (densityVal > 0 && mw > 0) {
                val massGrams = moles * mw
                val volMl = massGrams / densityVal
                _uiState.value = current.copy(liquidVolumeText = formatValue(volMl))
            }
        }
    }

    private fun clearDerivedFields(except: EditSource) {
        val current = _uiState.value
        _uiState.value = current.copy(
            massText = if (except == EditSource.MASS) current.massText else "",
            molesText = if (except == EditSource.MOLES) current.molesText else "",
            particlesText = if (except == EditSource.PARTICLES) current.particlesText else "",
            gasVolumeText = if (except == EditSource.GAS_VOLUME) current.gasVolumeText else "",
            solutionVolumeText = if (except == EditSource.SOLUTION) current.solutionVolumeText else "",
            liquidVolumeText = if (except == EditSource.SOLUTION) current.liquidVolumeText else ""
        )
    }

    private fun calculateParticles(moles: Double, mode: ParticleMode, totalAtoms: Int): Double {
        val molecules = moles * UniversalStoichiometryData.AVOGADRO_CONSTANT
        return if (mode == ParticleMode.TOTAL_ATOMS && totalAtoms > 0) {
            molecules * totalAtoms
        } else {
            molecules
        }
    }

    private fun calculateMolarVolume(state: UniversalStoichiometryState): Double {
        return when (state.gasCondition) {
            GasCondition.STP -> 22.413962 // 0°C, 1 atm
            GasCondition.RTP -> 24.465403 // 25°C, 1 atm
            GasCondition.CUSTOM -> {
                val pRaw = parseScientific(state.customPressureText) ?: 1.0
                val pAtm = pRaw * state.pressureUnit.factorToAtm

                val tRaw = parseScientific(state.customTempText) ?: 25.0
                val tKelvin = if (state.tempUnit == TemperatureUnit.CELSIUS) tRaw + 273.15 else tRaw

                if (pAtm > 0 && tKelvin > 0) {
                    (UniversalStoichiometryData.GAS_CONSTANT_R * tKelvin) / pAtm
                } else {
                    22.414
                }
            }
        }
    }

    fun getSummaryForSharing(): String {
        val s = _uiState.value
        val name = if (s.isManualMw) "Custom Substance (Mw = ${formatValue(s.molarMass)} g/mol)" else s.formula
        val molesStr = s.baseMoles?.let { formatValue(it) + " mol" } ?: "N/A"
        val massStr = "${s.massText} ${s.massUnit.label}"
        val partStr = s.particlesText
        val gasStr = "${s.gasVolumeText} ${s.gasUnit.label} (${s.gasCondition.label})"

        val elementsStr = s.elementBreakdown.joinToString("\n") {
            "  • ${it.symbol} (${it.name}): ${it.count}x, ${formatValue(it.massPercentage)}%, ${formatValue(it.massGrams)} g, ${formatScientific(it.atomCount)} atoms"
        }

        return """
            Universal Stoichiometry Conversion Summary
            Substance: $name (Mw = ${formatValue(s.molarMass)} g/mol)
            • Amount: $molesStr
            • Mass: $massStr
            • Particles: $partStr (${s.particleMode.label})
            • Gas Volume: $gasStr
            
            Elemental Composition:
            $elementsStr
            
            Calculated via LabCalc Pro Universal Stoichiometry Suite
        """.trimIndent()
    }

    // --- FORMULA PARSER ---
    private fun parseFormula(formula: String): Map<String, Int> {
        val parts = formula.replace(" ", "").split('.', '*')
        val totalCounts = mutableMapOf<String, Int>()

        for (part in parts) {
            if (part.isEmpty()) continue

            var i = 0
            while (i < part.length && part[i].isDigit()) {
                i++
            }
            val leadingMultiplier = if (i > 0) part.substring(0, i).toInt() else 1
            val subFormula = part.substring(i)

            val stack = ArrayDeque<MutableMap<String, Int>>()
            stack.addLast(mutableMapOf())

            var j = 0
            while (j < subFormula.length) {
                val c = subFormula[j]
                when {
                    c == '(' || c == '[' || c == '{' -> {
                        stack.addLast(mutableMapOf())
                        j++
                    }
                    c == ')' || c == ']' || c == '}' -> {
                        if (stack.size < 2) throw IllegalArgumentException("Unbalanced brackets")
                        val topMap = stack.removeLast()
                        j++
                        var multStr = ""
                        while (j < subFormula.length && subFormula[j].isDigit()) {
                            multStr += subFormula[j]
                            j++
                        }
                        val mult = if (multStr.isNotEmpty()) multStr.toInt() else 1

                        val peekMap = stack.last()
                        for ((elem, count) in topMap) {
                            peekMap[elem] = peekMap.getOrDefault(elem, 0) + count * mult
                        }
                    }
                    c.isUpperCase() -> {
                        var elem = c.toString()
                        j++
                        while (j < subFormula.length && subFormula[j].isLowerCase()) {
                            elem += subFormula[j]
                            j++
                        }
                        var multStr = ""
                        while (j < subFormula.length && subFormula[j].isDigit()) {
                            multStr += subFormula[j]
                            j++
                        }
                        val mult = if (multStr.isNotEmpty()) multStr.toInt() else 1

                        if (!MolarMassViewModel.PERIODIC_TABLE.containsKey(elem)) {
                            throw IllegalArgumentException("Unknown chemical element: $elem")
                        }

                        val peekMap = stack.last()
                        peekMap[elem] = peekMap.getOrDefault(elem, 0) + mult
                    }
                    else -> {
                        throw IllegalArgumentException("Unexpected character in formula: $c")
                    }
                }
            }
            if (stack.size != 1) throw IllegalArgumentException("Unbalanced brackets in formula")

            val partMap = stack.removeLast()
            for ((elem, count) in partMap) {
                totalCounts[elem] = totalCounts.getOrDefault(elem, 0) + count * leadingMultiplier
            }
        }

        return totalCounts
    }

    companion object {
        private enum class EditSource {
            MASS, MOLES, PARTICLES, GAS_VOLUME, SOLUTION
        }

        fun parseScientific(text: String): Double? {
            val cleaned = text.trim()
                .replace(" ", "")
                .replace("⁰", "0").replace("¹", "1").replace("²", "2").replace("³", "3").replace("⁴", "4")
                .replace("⁵", "5").replace("⁶", "6").replace("⁷", "7").replace("⁸", "8").replace("⁹", "9")
                .replace("⁻", "-").replace("⁺", "+")
                .replace("×", "*").replace("X", "*").replace("x", "*")

            if (cleaned.isEmpty()) return null

            // Handle "A*10^B" or "A*10B"
            if (cleaned.contains("*10^") || cleaned.contains("*10")) {
                val parts = if (cleaned.contains("*10^")) cleaned.split("*10^") else cleaned.split("*10")
                if (parts.size == 2) {
                    val mantissa = parts[0].toDoubleOrNull()
                    val exponent = parts[1].replace("(", "").replace(")", "").toDoubleOrNull()
                    if (mantissa != null && exponent != null) {
                        return mantissa * 10.0.pow(exponent)
                    }
                }
            }

            return cleaned.toDoubleOrNull()
        }

        fun formatValue(value: Double): String {
            if (value.isNaN() || value.isInfinite()) return "0"
            val absVal = abs(value)
            return when {
                absVal == 0.0 -> "0"
                absVal >= 1e6 || absVal < 1e-4 -> {
                    val df = DecimalFormat("0.####E0")
                    val sci = df.format(value)
                    val parts = sci.split("E")
                    if (parts.size == 2) {
                        val exp = parts[1].toInt()
                        val superExp = toSuperScript(exp)
                        "${parts[0]} × 10$superExp"
                    } else sci
                }
                else -> {
                    val df = DecimalFormat("#,##0.####")
                    df.format(value)
                }
            }
        }

        fun formatScientific(value: Double): String {
            if (value.isNaN() || value.isInfinite()) return "0"
            if (value == 0.0) return "0"
            val df = DecimalFormat("0.####E0")
            val formatted = df.format(value)
            val parts = formatted.split("E")
            return if (parts.size == 2) {
                val exp = parts[1].toInt()
                val superExp = toSuperScript(exp)
                "${parts[0]} × 10$superExp"
            } else {
                formatted
            }
        }

        private fun toSuperScript(number: Int): String {
            val numStr = number.toString()
            val sb = java.lang.StringBuilder()
            for (ch in numStr) {
                when (ch) {
                    '-' -> sb.append('⁻')
                    '+' -> sb.append('⁺')
                    '0' -> sb.append('⁰')
                    '1' -> sb.append('¹')
                    '2' -> sb.append('²')
                    '3' -> sb.append('³')
                    '4' -> sb.append('⁴')
                    '5' -> sb.append('⁵')
                    '6' -> sb.append('⁶')
                    '7' -> sb.append('⁷')
                    '8' -> sb.append('⁸')
                    '9' -> sb.append('⁹')
                    else -> sb.append(ch)
                }
            }
            return sb.toString()
        }
    }
}
