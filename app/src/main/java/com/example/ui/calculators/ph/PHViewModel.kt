package com.example.ui.calculators.ph

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import kotlin.math.log10
import kotlin.math.pow

enum class PHTab(val title: String) {
    DIRECT_CONVERTER("4-Way Converter"),
    STRONG_SPECIES("Strong Acid / Base"),
    WEAK_SPECIES("Weak Electrolytes")
}

enum class StrongType {
    ACID,
    BASE
}

enum class WeakType {
    ACID,
    BASE
}

enum class ConcentrationUnit(val label: String, val multiplier: Double) {
    Molar("M", 1.0),
    Millimolar("mM", 1e-3),
    Micromolar("µM", 1e-6)
}

class PHViewModel : ViewModel() {

    // Tab state
    private val _selectedTab = MutableStateFlow(PHTab.DIRECT_CONVERTER)
    val selectedTab: StateFlow<PHTab> = _selectedTab.asStateFlow()

    fun selectTab(tab: PHTab) {
        _selectedTab.value = tab
        when (tab) {
            PHTab.DIRECT_CONVERTER -> {
                val currentPH = phInput.value.toDoubleOrNull() ?: 7.0
                syncFromPH(currentPH)
            }
            PHTab.STRONG_SPECIES -> calculateStrong()
            PHTab.WEAK_SPECIES -> calculateWeak()
        }
    }

    // --- Temperature State (0°C to 100°C) ---
    val temperatureC = MutableStateFlow("25.0")

    // --- Tab 1: 4-Way Direct Converter State ---
    val phInput = MutableStateFlow("7.00")
    val pohInput = MutableStateFlow("7.00")
    val hConcInput = MutableStateFlow("1.000e-7")
    val ohConcInput = MutableStateFlow("1.000e-7")

    // Flag to prevent recursive circular loops during live sync
    private var isUpdatingFromCode = false

    // Active pH for indicator bar & classification across all tabs
    private val _activePH = MutableStateFlow(7.0)
    val activePH: StateFlow<Double> = _activePH.asStateFlow()

    private val _activePOH = MutableStateFlow(7.0)
    val activePOH: StateFlow<Double> = _activePOH.asStateFlow()

    private val _activeHConc = MutableStateFlow(1.0e-7)
    val activeHConc: StateFlow<Double> = _activeHConc.asStateFlow()

    private val _activeOHConc = MutableStateFlow(1.0e-7)
    val activeOHConc: StateFlow<Double> = _activeOHConc.asStateFlow()

    private val _activePKw = MutableStateFlow(14.0)
    val activePKw: StateFlow<Double> = _activePKw.asStateFlow()

    // --- Tab 2: Strong Acid / Base ---
    val strongType = MutableStateFlow(StrongType.ACID)
    val strongProticity = MutableStateFlow(1) // 1 = monoprotic, 2 = diprotic, 3 = triprotic
    val strongConcInput = MutableStateFlow("0.01")
    val strongConcUnit = MutableStateFlow(ConcentrationUnit.Molar)

    // --- Tab 3: Weak Electrolytes ---
    val weakType = MutableStateFlow(WeakType.ACID)
    val selectedPreset = MutableStateFlow<WeakSpeciesPreset?>(COMMON_WEAK_PRESETS[0])
    val weakConcInput = MutableStateFlow("0.1")
    val weakConcUnit = MutableStateFlow(ConcentrationUnit.Molar)
    val isUsingPK = MutableStateFlow(true) // true for pKa/pKb, false for Ka/Kb
    val constantInput = MutableStateFlow("4.76")
    val ionizationPercent = MutableStateFlow(0.0)

    init {
        syncFromPH(7.00)
    }

    fun onTemperatureChanged(tempStr: String) {
        temperatureC.value = tempStr
        val t = tempStr.toDoubleOrNull() ?: 25.0
        val (_, pKw) = PHCalculatorEngine.getKwAtTemperature(t)
        _activePKw.value = pKw

        // Recalculate current tab
        when (_selectedTab.value) {
            PHTab.DIRECT_CONVERTER -> {
                val currentPH = phInput.value.toDoubleOrNull() ?: 7.0
                syncFromPH(currentPH)
            }
            PHTab.STRONG_SPECIES -> calculateStrong()
            PHTab.WEAK_SPECIES -> calculateWeak()
        }
    }

    // Direct Converter live sync methods
    fun onSliderPHChanged(ph: Double) {
        val t = temperatureC.value.toDoubleOrNull() ?: 25.0
        val res = PHCalculatorEngine.fromPH(ph, t)
        applyConversionResult(res, skipPH = false)
    }

    fun onPHChanged(newPHStr: String) {
        phInput.value = newPHStr
        if (isUpdatingFromCode) return
        val ph = parseConcentration(newPHStr) ?: return
        val t = temperatureC.value.toDoubleOrNull() ?: 25.0
        val res = PHCalculatorEngine.fromPH(ph, t)
        applyConversionResult(res, skipPH = true)
    }

    fun onPOHChanged(newPOHStr: String) {
        pohInput.value = newPOHStr
        if (isUpdatingFromCode) return
        val poh = parseConcentration(newPOHStr) ?: return
        val t = temperatureC.value.toDoubleOrNull() ?: 25.0
        val res = PHCalculatorEngine.fromPOH(poh, t)
        applyConversionResult(res, skipPOH = true)
    }

    fun onHConcChanged(newHConcStr: String) {
        hConcInput.value = newHConcStr
        if (isUpdatingFromCode) return
        val h = parseConcentration(newHConcStr) ?: return
        val t = temperatureC.value.toDoubleOrNull() ?: 25.0
        val res = PHCalculatorEngine.fromHConcentration(h, t)
        applyConversionResult(res, skipH = true)
    }

    fun onOHConcChanged(newOHConcStr: String) {
        ohConcInput.value = newOHConcStr
        if (isUpdatingFromCode) return
        val oh = parseConcentration(newOHConcStr) ?: return
        val t = temperatureC.value.toDoubleOrNull() ?: 25.0
        val res = PHCalculatorEngine.fromOHConcentration(oh, t)
        applyConversionResult(res, skipOH = true)
    }

    fun applyBenchmark(benchmark: PHBenchmark) {
        val t = temperatureC.value.toDoubleOrNull() ?: 25.0
        val res = PHCalculatorEngine.fromPH(benchmark.pH, t)
        applyConversionResult(res, skipPH = false)
    }

    private fun syncFromPH(ph: Double, updateTextField: Boolean = true) {
        val t = temperatureC.value.toDoubleOrNull() ?: 25.0
        val res = PHCalculatorEngine.fromPH(ph, t)
        applyConversionResult(res, skipPH = !updateTextField)
    }

    private fun applyConversionResult(
        res: PHConversionResult,
        skipPH: Boolean = false,
        skipPOH: Boolean = false,
        skipH: Boolean = false,
        skipOH: Boolean = false
    ) {
        isUpdatingFromCode = true
        try {
            _activePH.value = res.pH
            _activePOH.value = res.pOH
            _activeHConc.value = res.hConcentration
            _activeOHConc.value = res.ohConcentration
            _activePKw.value = res.pKw

            if (!skipPH) phInput.value = String.format(Locale.US, "%.2f", res.pH)
            if (!skipPOH) pohInput.value = String.format(Locale.US, "%.2f", res.pOH)
            if (!skipH) hConcInput.value = PHCalculatorEngine.formatScientific(res.hConcentration)
            if (!skipOH) ohConcInput.value = PHCalculatorEngine.formatScientific(res.ohConcentration)
        } finally {
            isUpdatingFromCode = false
        }
    }

    // --- Tab 2: Strong Acid / Base computation ---
    fun calculateStrong() {
        val concRaw = strongConcInput.value.toDoubleOrNull() ?: return
        val conc = concRaw * strongConcUnit.value.multiplier
        val n = strongProticity.value
        val t = temperatureC.value.toDoubleOrNull() ?: 25.0

        val res = if (strongType.value == StrongType.ACID) {
            PHCalculatorEngine.calculateStrongAcid(conc, n, t)
        } else {
            PHCalculatorEngine.calculateStrongBase(conc, n, t)
        }

        _activePH.value = res.pH
        _activePOH.value = res.pOH
        _activeHConc.value = res.hConcentration
        _activeOHConc.value = res.ohConcentration
        _activePKw.value = res.pKw
    }

    // --- Tab 3: Weak Electrolytes computation ---
    fun selectWeakPreset(preset: WeakSpeciesPreset) {
        selectedPreset.value = preset
        weakType.value = if (preset.isAcid) WeakType.ACID else WeakType.BASE
        if (isUsingPK.value) {
            constantInput.value = preset.pKVal.toString()
        } else {
            constantInput.value = PHCalculatorEngine.formatScientific(preset.constantVal)
        }
        calculateWeak()
    }

    fun calculateWeak() {
        val concRaw = weakConcInput.value.toDoubleOrNull() ?: return
        val conc = concRaw * weakConcUnit.value.multiplier
        val t = temperatureC.value.toDoubleOrNull() ?: 25.0

        val constantStr = constantInput.value
        val kVal = if (isUsingPK.value) {
            val pK = constantStr.toDoubleOrNull() ?: return
            10.0.pow(-pK)
        } else {
            parseConcentration(constantStr) ?: return
        }

        val res = if (weakType.value == WeakType.ACID) {
            PHCalculatorEngine.calculateWeakAcid(kVal, conc, t)
        } else {
            PHCalculatorEngine.calculateWeakBase(kVal, conc, t)
        }

        _activePH.value = res.pH
        _activePOH.value = res.pOH
        _activeHConc.value = res.hConc
        _activeOHConc.value = res.ohConc
        _activePKw.value = res.pKw
        ionizationPercent.value = res.degreeOfIonizationPercent
    }

    // --- Embedded Tool 1: Strong Acid/Base Adjust to Target pH ---
    val strongTargetPhInput = MutableStateFlow("3.00")
    val strongTargetVolumeInput = MutableStateFlow("1000") // mL
    val strongStockMolarityInput = MutableStateFlow("1.0") // M

    // --- Embedded Tool 2: Weak Electrolytes Buffer Builder ---
    val bufferTargetPhInput = MutableStateFlow("5.00")
    val bufferTargetVolumeInput = MutableStateFlow("1000") // mL
    val bufferConcentrationInput = MutableStateFlow("0.1") // M
    val bufferStockAcidMolarityInput = MutableStateFlow("1.0") // M
    val bufferStockBaseMolarityInput = MutableStateFlow("1.0") // M

    fun calculateStrongTargetAdjustment(): StrongTargetPhResult? {
        val targetPh = strongTargetPhInput.value.toDoubleOrNull() ?: return null
        val targetVol = strongTargetVolumeInput.value.toDoubleOrNull() ?: return null
        val stockM = strongStockMolarityInput.value.toDoubleOrNull() ?: return null
        val proticity = strongProticity.value
        val isAcid = strongType.value == StrongType.ACID
        val temp = temperatureC.value.toDoubleOrNull() ?: 25.0

        return PHCalculatorEngine.calculateStrongTargetAdjustment(
            targetPh = targetPh,
            targetVolumeMl = targetVol,
            stockMolarity = stockM,
            proticity = proticity,
            isAcid = isAcid,
            tempC = temp
        )
    }

    fun getEffectivePKa(): Double {
        val temp = temperatureC.value.toDoubleOrNull() ?: 25.0
        val (_, pKw) = PHCalculatorEngine.getKwAtTemperature(temp)
        val constantStr = constantInput.value
        val pK = if (isUsingPK.value) {
            constantStr.toDoubleOrNull() ?: 4.76
        } else {
            val k = parseConcentration(constantStr) ?: 1.75e-5
            if (k > 0.0) -log10(k) else 4.76
        }
        return if (weakType.value == WeakType.ACID) {
            pK
        } else {
            pKw - pK
        }
    }

    fun calculateBufferBuilder(): BufferBuilderResult? {
        val targetPh = bufferTargetPhInput.value.toDoubleOrNull() ?: return null
        val targetVol = bufferTargetVolumeInput.value.toDoubleOrNull() ?: return null
        val bufferConc = bufferConcentrationInput.value.toDoubleOrNull() ?: return null
        val stockAcid = bufferStockAcidMolarityInput.value.toDoubleOrNull() ?: return null
        val stockBase = bufferStockBaseMolarityInput.value.toDoubleOrNull() ?: return null
        val pKa = getEffectivePKa()

        return PHCalculatorEngine.calculateBufferBuilder(
            targetPh = targetPh,
            pKa = pKa,
            targetVolumeMl = targetVol,
            bufferConcentrationM = bufferConc,
            stockAcidMolarity = stockAcid,
            stockBaseMolarity = stockBase
        )
    }

    private fun parseConcentration(input: String): Double? {
        val clean = input.trim().replace(',', '.')
        return clean.toDoubleOrNull()
    }
}
