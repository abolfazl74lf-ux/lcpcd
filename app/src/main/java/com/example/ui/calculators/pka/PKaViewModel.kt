package com.example.ui.calculators.pka

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class PKaMethod(val title: String, val iconLabel: String) {
    POTENTIOMETRIC("Potentiometric & pH", "🧪"),
    SPECTROPHOTOMETRIC("UV-Vis Spectrophotometry", "🌈"),
    CONDUCTOMETRIC("Conductometric (Ostwald)", "⚡"),
    THERMODYNAMIC("Thermodynamics (ΔG°)", "🌡️")
}

enum class PotentiometricSubMode(val title: String) {
    DIRECT_EQUILIBRIUM("Direct pH & C₀"),
    TITRATION_HALF_POINT("Titration Half-Point (Veq/2)")
}

enum class PKaConcUnit(val label: String, val multiplier: Double) {
    Molar("M", 1.0),
    Millimolar("mM", 1e-3),
    Micromolar("µM", 1e-6)
}

class PKaViewModel : ViewModel() {

    // Method Selection
    private val _selectedMethod = MutableStateFlow(PKaMethod.POTENTIOMETRIC)
    val selectedMethod: StateFlow<PKaMethod> = _selectedMethod.asStateFlow()

    fun selectMethod(method: PKaMethod) {
        _selectedMethod.value = method
        recalculate()
    }

    // Global Temperature (°C)
    val temperatureC = MutableStateFlow("25.0")

    // --- Tab 1: Potentiometric & pH ---
    val potentiometricSubMode = MutableStateFlow(PotentiometricSubMode.DIRECT_EQUILIBRIUM)
    val directConc = MutableStateFlow("0.1")
    val directConcUnit = MutableStateFlow(PKaConcUnit.Molar)
    val directPH = MutableStateFlow("2.88") // Default acetic acid ~ 0.1 M -> pH 2.88

    // Titration inputs
    val vEquiv = MutableStateFlow("20.0") // mL
    val halfVPH = MutableStateFlow("4.76") // pH at Veq / 2

    // Tab 1 Results
    private val _directPHResult = MutableStateFlow<PKaDeterminationEngine.DirectPHResult?>(null)
    val directPHResult: StateFlow<PKaDeterminationEngine.DirectPHResult?> = _directPHResult.asStateFlow()

    private val _titrationResult = MutableStateFlow<PKaDeterminationEngine.TitrationHalfPointResult?>(null)
    val titrationResult: StateFlow<PKaDeterminationEngine.TitrationHalfPointResult?> = _titrationResult.asStateFlow()

    // --- Tab 2: UV-Vis Spectrophotometric ---
    val uvvisPH = MutableStateFlow("7.00")
    val uvvisAbsHA = MutableStateFlow("0.020")
    val uvvisAbsAminus = MutableStateFlow("0.850")
    val uvvisAbsIntermediate = MutableStateFlow("0.420")

    private val _uvvisResult = MutableStateFlow<PKaDeterminationEngine.UVVisResult?>(null)
    val uvvisResult: StateFlow<PKaDeterminationEngine.UVVisResult?> = _uvvisResult.asStateFlow()

    // --- Tab 3: Conductometric (Ostwald Law) ---
    val conductConc = MutableStateFlow("0.01")
    val conductConcUnit = MutableStateFlow(PKaConcUnit.Molar)
    val conductLambdaM = MutableStateFlow("16.3") // S*cm^2/mol
    val conductLambda0 = MutableStateFlow("390.6") // S*cm^2/mol

    private val _conductResult = MutableStateFlow<PKaDeterminationEngine.ConductometryResult?>(null)
    val conductResult: StateFlow<PKaDeterminationEngine.ConductometryResult?> = _conductResult.asStateFlow()

    // --- Tab 4: Thermodynamic (Gibbs Free Energy) ---
    val thermoDeltaG = MutableStateFlow("27.15") // kJ/mol (Acetic acid at 25°C)

    private val _thermoResult = MutableStateFlow<PKaDeterminationEngine.ThermodynamicResult?>(null)
    val thermoResult: StateFlow<PKaDeterminationEngine.ThermodynamicResult?> = _thermoResult.asStateFlow()

    // Active error message across methods
    private val _activeError = MutableStateFlow<String?>(null)
    val activeError: StateFlow<String?> = _activeError.asStateFlow()

    init {
        recalculate()
    }

    fun onTemperatureChanged(newTemp: String) {
        temperatureC.value = newTemp
        recalculate()
    }

    private fun String.parseDoubleSafe(): Double? =
        trim().replace(',', '.').toDoubleOrNull()

    fun recalculate() {
        _activeError.value = null
        val temp = temperatureC.value.parseDoubleSafe() ?: 25.0

        when (_selectedMethod.value) {
            PKaMethod.POTENTIOMETRIC -> {
                if (potentiometricSubMode.value == PotentiometricSubMode.DIRECT_EQUILIBRIUM) {
                    val cRaw = directConc.value.parseDoubleSafe()
                    val ph = directPH.value.parseDoubleSafe()
                    if (cRaw != null && ph != null) {
                        val c = cRaw * directConcUnit.value.multiplier
                        val res = PKaDeterminationEngine.calcPkaFromPH(c, ph, temp)
                        res.onSuccess {
                            _directPHResult.value = it
                            _activeError.value = null
                        }.onFailure {
                            _directPHResult.value = null
                            _activeError.value = it.message
                        }
                    } else {
                        _directPHResult.value = null
                    }
                } else {
                    val veq = vEquiv.value.parseDoubleSafe()
                    val phHalf = halfVPH.value.parseDoubleSafe()
                    if (veq != null && phHalf != null) {
                        val res = PKaDeterminationEngine.calcPkaFromTitrationHalfPoint(veq, phHalf, temp)
                        res.onSuccess {
                            _titrationResult.value = it
                            _activeError.value = null
                        }.onFailure {
                            _titrationResult.value = null
                            _activeError.value = it.message
                        }
                    } else {
                        _titrationResult.value = null
                    }
                }
            }

            PKaMethod.SPECTROPHOTOMETRIC -> {
                val ph = uvvisPH.value.parseDoubleSafe()
                val aHA = uvvisAbsHA.value.parseDoubleSafe()
                val aA = uvvisAbsAminus.value.parseDoubleSafe()
                val a = uvvisAbsIntermediate.value.parseDoubleSafe()
                if (ph != null && aHA != null && aA != null && a != null) {
                    val res = PKaDeterminationEngine.calcPkaFromSpectrophotometry(ph, aHA, aA, a, temp)
                    res.onSuccess {
                        _uvvisResult.value = it
                        _activeError.value = null
                    }.onFailure {
                        _uvvisResult.value = null
                        _activeError.value = it.message
                    }
                } else {
                    _uvvisResult.value = null
                }
            }

            PKaMethod.CONDUCTOMETRIC -> {
                val cRaw = conductConc.value.parseDoubleSafe()
                val lm = conductLambdaM.value.parseDoubleSafe()
                val l0 = conductLambda0.value.parseDoubleSafe()
                if (cRaw != null && lm != null && l0 != null) {
                    val c = cRaw * conductConcUnit.value.multiplier
                    val res = PKaDeterminationEngine.calcPkaFromConductivity(c, lm, l0, temp)
                    res.onSuccess {
                        _conductResult.value = it
                        _activeError.value = null
                    }.onFailure {
                        _conductResult.value = null
                        _activeError.value = it.message
                    }
                } else {
                    _conductResult.value = null
                }
            }

            PKaMethod.THERMODYNAMIC -> {
                val deltaG = thermoDeltaG.value.parseDoubleSafe()
                if (deltaG != null) {
                    val res = PKaDeterminationEngine.calcPkaFromThermodynamics(deltaG, temp)
                    res.onSuccess {
                        _thermoResult.value = it
                        _activeError.value = null
                    }.onFailure {
                        _thermoResult.value = null
                        _activeError.value = it.message
                    }
                } else {
                    _thermoResult.value = null
                }
            }
        }
    }

    // Preset applicators
    fun applyDirectPreset(c: Double, ph: Double) {
        directConc.value = c.toString()
        directConcUnit.value = PKaConcUnit.Molar
        directPH.value = ph.toString()
        recalculate()
    }

    fun applyUVVisPreset(ph: Double, aha: Double, aAminus: Double, a: Double) {
        uvvisPH.value = ph.toString()
        uvvisAbsHA.value = aha.toString()
        uvvisAbsAminus.value = aAminus.toString()
        uvvisAbsIntermediate.value = a.toString()
        recalculate()
    }

    fun applyConductivityPreset(c: Double, lm: Double, l0: Double) {
        conductConc.value = c.toString()
        conductConcUnit.value = PKaConcUnit.Molar
        conductLambdaM.value = lm.toString()
        conductLambda0.value = l0.toString()
        recalculate()
    }

    fun applyThermodynamicPreset(dg: Double, temp: Double = 25.0) {
        thermoDeltaG.value = dg.toString()
        temperatureC.value = temp.toString()
        recalculate()
    }
}
