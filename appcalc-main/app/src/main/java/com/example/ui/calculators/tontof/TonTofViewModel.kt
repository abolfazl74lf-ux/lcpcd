package com.example.ui.calculators.tontof

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlin.math.pow
import kotlin.math.floor
import kotlin.math.log10

class TonTofViewModel : ViewModel() {

    // Mode: Simple vs Detailed
    private val _mode = MutableStateFlow(TonTofMode.SIMPLE)
    val mode: StateFlow<TonTofMode> = _mode.asStateFlow()

    // --- SIMPLE MODE STATE ---
    private val _simpleSubstrateAmount = MutableStateFlow("1.0")
    val simpleSubstrateAmount: StateFlow<String> = _simpleSubstrateAmount.asStateFlow()

    private val _simpleSubstrateUnit = MutableStateFlow(SubstrateAmountUnit.MMOL)
    val simpleSubstrateUnit: StateFlow<SubstrateAmountUnit> = _simpleSubstrateUnit.asStateFlow()

    private val _simpleYieldPct = MutableStateFlow("95.0")
    val simpleYieldPct: StateFlow<String> = _simpleYieldPct.asStateFlow()

    private val _simpleCatInputType = MutableStateFlow(CatalystInputType.MOL_PERCENT)
    val simpleCatInputType: StateFlow<CatalystInputType> = _simpleCatInputType.asStateFlow()

    private val _simpleCatLoadingMolPct = MutableStateFlow("1.0")
    val simpleCatLoadingMolPct: StateFlow<String> = _simpleCatLoadingMolPct.asStateFlow()

    private val _simpleCatAmount = MutableStateFlow("10.0")
    val simpleCatAmount: StateFlow<String> = _simpleCatAmount.asStateFlow()

    private val _simpleCatAmountUnit = MutableStateFlow(CatalystAmountUnit.UMOL)
    val simpleCatAmountUnit: StateFlow<CatalystAmountUnit> = _simpleCatAmountUnit.asStateFlow()

    private val _simpleTimeValue = MutableStateFlow("24")
    val simpleTimeValue: StateFlow<String> = _simpleTimeValue.asStateFlow()

    private val _simpleTimeUnit = MutableStateFlow(TimeUnit.HOURS)
    val simpleTimeUnit: StateFlow<TimeUnit> = _simpleTimeUnit.asStateFlow()

    // --- DETAILED MODE STATE ---
    private val _detailedSubstrateMass = MutableStateFlow("500.0")
    val detailedSubstrateMass: StateFlow<String> = _detailedSubstrateMass.asStateFlow()

    private val _detailedSubstrateMassUnit = MutableStateFlow(MassUnit.MG)
    val detailedSubstrateMassUnit: StateFlow<MassUnit> = _detailedSubstrateMassUnit.asStateFlow()

    private val _detailedSubstrateMw = MutableStateFlow("150.0")
    val detailedSubstrateMw: StateFlow<String> = _detailedSubstrateMw.asStateFlow()

    private val _detailedCatalystMass = MutableStateFlow("15.0")
    val detailedCatalystMass: StateFlow<String> = _detailedCatalystMass.asStateFlow()

    private val _detailedCatalystMassUnit = MutableStateFlow(MassUnit.MG)
    val detailedCatalystMassUnit: StateFlow<MassUnit> = _detailedCatalystMassUnit.asStateFlow()

    private val _detailedCatalystMw = MutableStateFlow("300.0")
    val detailedCatalystMw: StateFlow<String> = _detailedCatalystMw.asStateFlow()

    private val _detailedProductMode = MutableStateFlow(ProductInputMode.YIELD_PERCENT)
    val detailedProductMode: StateFlow<ProductInputMode> = _detailedProductMode.asStateFlow()

    private val _detailedProductMass = MutableStateFlow("450.0")
    val detailedProductMass: StateFlow<String> = _detailedProductMass.asStateFlow()

    private val _detailedProductMassUnit = MutableStateFlow(MassUnit.MG)
    val detailedProductMassUnit: StateFlow<MassUnit> = _detailedProductMassUnit.asStateFlow()

    private val _detailedProductMw = MutableStateFlow("150.0")
    val detailedProductMw: StateFlow<String> = _detailedProductMw.asStateFlow()

    private val _detailedYieldPct = MutableStateFlow("90.0")
    val detailedYieldPct: StateFlow<String> = _detailedYieldPct.asStateFlow()

    private val _detailedTimeValue = MutableStateFlow("12")
    val detailedTimeValue: StateFlow<String> = _detailedTimeValue.asStateFlow()

    private val _detailedTimeUnit = MutableStateFlow(TimeUnit.HOURS)
    val detailedTimeUnit: StateFlow<TimeUnit> = _detailedTimeUnit.asStateFlow()

    // Internal data classes to cleanly bundle state
    private data class SimpleParams(
        val substrateAmount: String,
        val substrateUnit: SubstrateAmountUnit,
        val yieldPct: String,
        val catInputType: CatalystInputType,
        val catLoadingMolPct: String,
        val catAmount: String,
        val catAmountUnit: CatalystAmountUnit,
        val timeValue: String,
        val timeUnit: TimeUnit
    )

    private data class DetailedParams(
        val substrateMass: String,
        val substrateMassUnit: MassUnit,
        val substrateMw: String,
        val catalystMass: String,
        val catalystMassUnit: MassUnit,
        val catalystMw: String,
        val productMode: ProductInputMode,
        val productMass: String,
        val productMassUnit: MassUnit,
        val productMw: String,
        val yieldPct: String,
        val timeValue: String,
        val timeUnit: TimeUnit
    )

    private val simpleFlow = combine(
        combine(_simpleSubstrateAmount, _simpleSubstrateUnit, _simpleYieldPct, _simpleCatInputType, _simpleCatLoadingMolPct) { subAmt, subUnit, yield, catType, catLoad ->
            Tuple5(subAmt, subUnit, yield, catType, catLoad)
        },
        combine(_simpleCatAmount, _simpleCatAmountUnit, _simpleTimeValue, _simpleTimeUnit) { catAmt, catUnit, timeVal, timeUnit ->
            Tuple4(catAmt, catUnit, timeVal, timeUnit)
        }
    ) { t5, t4 ->
        SimpleParams(
            substrateAmount = t5.v1,
            substrateUnit = t5.v2,
            yieldPct = t5.v3,
            catInputType = t5.v4,
            catLoadingMolPct = t5.v5,
            catAmount = t4.v1,
            catAmountUnit = t4.v2,
            timeValue = t4.v3,
            timeUnit = t4.v4
        )
    }

    private val detailedFlow = combine(
        combine(_detailedSubstrateMass, _detailedSubstrateMassUnit, _detailedSubstrateMw, _detailedCatalystMass, _detailedCatalystMassUnit) { sMass, sUnit, sMw, cMass, cUnit ->
            Tuple5(sMass, sUnit, sMw, cMass, cUnit)
        },
        combine(_detailedCatalystMw, _detailedProductMode, _detailedProductMass, _detailedProductMassUnit) { cMw, pMode, pMass, pUnit ->
            Tuple4(cMw, pMode, pMass, pUnit)
        },
        combine(_detailedProductMw, _detailedYieldPct, _detailedTimeValue, _detailedTimeUnit) { pMw, yield, timeVal, timeUnit ->
            Tuple4(pMw, yield, timeVal, timeUnit)
        }
    ) { t1, t2, t3 ->
        DetailedParams(
            substrateMass = t1.v1,
            substrateMassUnit = t1.v2,
            substrateMw = t1.v3,
            catalystMass = t1.v4,
            catalystMassUnit = t1.v5,
            catalystMw = t2.v1,
            productMode = t2.v2,
            productMass = t2.v3,
            productMassUnit = t2.v4,
            productMw = t3.v1,
            yieldPct = t3.v2,
            timeValue = t3.v3,
            timeUnit = t3.v4
        )
    }

    // Live Calculated Result Flow
    val result: StateFlow<TonTofResult> = combine(_mode, simpleFlow, detailedFlow) { currentMode, simple, detailed ->
        if (currentMode == TonTofMode.SIMPLE) {
            computeSimple(simple)
        } else {
            computeDetailed(detailed)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TonTofResult())

    private data class Tuple5<A, B, C, D, E>(val v1: A, val v2: B, val v3: C, val v4: D, val v5: E)
    private data class Tuple4<A, B, C, D>(val v1: A, val v2: B, val v3: C, val v4: D)

    // --- State setters ---
    fun setMode(mode: TonTofMode) { _mode.value = mode }

    // Simple setters
    fun setSimpleSubstrateAmount(value: String) { _simpleSubstrateAmount.value = value }
    fun setSimpleSubstrateUnit(unit: SubstrateAmountUnit) { _simpleSubstrateUnit.value = unit }
    fun setSimpleYieldPct(value: String) { _simpleYieldPct.value = value }
    fun setSimpleCatInputType(type: CatalystInputType) { _simpleCatInputType.value = type }
    fun setSimpleCatLoadingMolPct(value: String) { _simpleCatLoadingMolPct.value = value }
    fun setSimpleCatAmount(value: String) { _simpleCatAmount.value = value }
    fun setSimpleCatAmountUnit(unit: CatalystAmountUnit) { _simpleCatAmountUnit.value = unit }
    fun setSimpleTimeValue(value: String) { _simpleTimeValue.value = value }
    fun setSimpleTimeUnit(unit: TimeUnit) { _simpleTimeUnit.value = unit }

    // Detailed setters
    fun setDetailedSubstrateMass(value: String) { _detailedSubstrateMass.value = value }
    fun setDetailedSubstrateMassUnit(unit: MassUnit) { _detailedSubstrateMassUnit.value = unit }
    fun setDetailedSubstrateMw(value: String) { _detailedSubstrateMw.value = value }
    fun setDetailedCatalystMass(value: String) { _detailedCatalystMass.value = value }
    fun setDetailedCatalystMassUnit(unit: MassUnit) { _detailedCatalystMassUnit.value = unit }
    fun setDetailedCatalystMw(value: String) { _detailedCatalystMw.value = value }
    fun setDetailedProductMode(mode: ProductInputMode) { _detailedProductMode.value = mode }
    fun setDetailedProductMass(value: String) { _detailedProductMass.value = value }
    fun setDetailedProductMassUnit(unit: MassUnit) { _detailedProductMassUnit.value = unit }
    fun setDetailedProductMw(value: String) { _detailedProductMw.value = value }
    fun setDetailedYieldPct(value: String) { _detailedYieldPct.value = value }
    fun setDetailedTimeValue(value: String) { _detailedTimeValue.value = value }
    fun setDetailedTimeUnit(unit: TimeUnit) { _detailedTimeUnit.value = unit }

    // Quick Presets
    val presets: List<TonTofPreset> = listOf(
        TonTofPreset(
            name = "1 mol% Cat, 24h, 95% Yield",
            description = "Standard organometallic cross-coupling benchmark (e.g., Suzuki-Miyaura)",
            mode = TonTofMode.SIMPLE,
            simpleSubstrateAmount = "1.0",
            simpleSubstrateUnit = SubstrateAmountUnit.MMOL,
            simpleYieldPct = "95.0",
            simpleCatInputType = CatalystInputType.MOL_PERCENT,
            simpleCatLoadingMolPct = "1.0",
            simpleTimeValue = "24",
            simpleTimeUnit = TimeUnit.HOURS
        ),
        TonTofPreset(
            name = "0.1 mol% Cat (High TON), 4h, 98% Yield",
            description = "Low-loading asymmetric hydrogenation (TON ≈ 980, TOF ≈ 245 h⁻¹)",
            mode = TonTofMode.SIMPLE,
            simpleSubstrateAmount = "5.0",
            simpleSubstrateUnit = SubstrateAmountUnit.MMOL,
            simpleYieldPct = "98.0",
            simpleCatInputType = CatalystInputType.MOL_PERCENT,
            simpleCatLoadingMolPct = "0.1",
            simpleTimeValue = "4",
            simpleTimeUnit = TimeUnit.HOURS
        ),
        TonTofPreset(
            name = "Industrial Bulk Catalyst (0.01 mol%), 2h",
            description = "High turnover industrial olefin metathesis (TON ≈ 9,500, TOF ≈ 4,750 h⁻¹)",
            mode = TonTofMode.SIMPLE,
            simpleSubstrateAmount = "10.0",
            simpleSubstrateUnit = SubstrateAmountUnit.MOL,
            simpleYieldPct = "95.0",
            simpleCatInputType = CatalystInputType.MOL_PERCENT,
            simpleCatLoadingMolPct = "0.01",
            simpleTimeValue = "2",
            simpleTimeUnit = TimeUnit.HOURS
        ),
        TonTofPreset(
            name = "Detailed: Pd-Catalyzed Coupling (500mg)",
            description = "Substrate (MW 150), 1 wt% Pd(PPh3)4 (MW 1155), isolated yield 92%, 16h",
            mode = TonTofMode.DETAILED,
            detailedSubstrateMass = "500.0",
            detailedSubstrateMassUnit = MassUnit.MG,
            detailedSubstrateMw = "150.0",
            detailedCatalystMass = "5.0",
            detailedCatalystMassUnit = MassUnit.MG,
            detailedCatalystMw = "1155.0",
            detailedProductMode = ProductInputMode.YIELD_PERCENT,
            detailedYieldPct = "92.0",
            detailedTimeValue = "16",
            detailedTimeUnit = TimeUnit.HOURS
        ),
        TonTofPreset(
            name = "Biocatalysis / Enzymatic (1h fast)",
            description = "Enzyme with high turnover rate in 10 minutes",
            mode = TonTofMode.SIMPLE,
            simpleSubstrateAmount = "100.0",
            simpleSubstrateUnit = SubstrateAmountUnit.UMOL,
            simpleYieldPct = "99.0",
            simpleCatInputType = CatalystInputType.AMOUNT,
            simpleCatAmount = "0.05",
            simpleCatAmountUnit = CatalystAmountUnit.UMOL,
            simpleTimeValue = "10",
            simpleTimeUnit = TimeUnit.MINUTES
        )
    )

    fun applyPreset(preset: TonTofPreset) {
        _mode.value = preset.mode
        if (preset.mode == TonTofMode.SIMPLE) {
            _simpleSubstrateAmount.value = preset.simpleSubstrateAmount
            _simpleSubstrateUnit.value = preset.simpleSubstrateUnit
            _simpleYieldPct.value = preset.simpleYieldPct
            _simpleCatInputType.value = preset.simpleCatInputType
            _simpleCatLoadingMolPct.value = preset.simpleCatLoadingMolPct
            _simpleCatAmount.value = preset.simpleCatAmount
            _simpleCatAmountUnit.value = preset.simpleCatAmountUnit
            _simpleTimeValue.value = preset.simpleTimeValue
            _simpleTimeUnit.value = preset.simpleTimeUnit
        } else {
            _detailedSubstrateMass.value = preset.detailedSubstrateMass
            _detailedSubstrateMassUnit.value = preset.detailedSubstrateMassUnit
            _detailedSubstrateMw.value = preset.detailedSubstrateMw
            _detailedCatalystMass.value = preset.detailedCatalystMass
            _detailedCatalystMassUnit.value = preset.detailedCatalystMassUnit
            _detailedCatalystMw.value = preset.detailedCatalystMw
            _detailedProductMode.value = preset.detailedProductMode
            _detailedProductMass.value = preset.detailedProductMass
            _detailedProductMassUnit.value = preset.detailedProductMassUnit
            _detailedProductMw.value = preset.detailedProductMw
            _detailedYieldPct.value = preset.detailedYieldPct
            _detailedTimeValue.value = preset.detailedTimeValue
            _detailedTimeUnit.value = preset.detailedTimeUnit
        }
    }

    fun reset() {
        if (_mode.value == TonTofMode.SIMPLE) {
            _simpleSubstrateAmount.value = "1.0"
            _simpleSubstrateUnit.value = SubstrateAmountUnit.MMOL
            _simpleYieldPct.value = "95.0"
            _simpleCatInputType.value = CatalystInputType.MOL_PERCENT
            _simpleCatLoadingMolPct.value = "1.0"
            _simpleCatAmount.value = "10.0"
            _simpleCatAmountUnit.value = CatalystAmountUnit.UMOL
            _simpleTimeValue.value = "24"
            _simpleTimeUnit.value = TimeUnit.HOURS
        } else {
            _detailedSubstrateMass.value = "500.0"
            _detailedSubstrateMassUnit.value = MassUnit.MG
            _detailedSubstrateMw.value = "150.0"
            _detailedCatalystMass.value = "15.0"
            _detailedCatalystMassUnit.value = MassUnit.MG
            _detailedCatalystMw.value = "300.0"
            _detailedProductMode.value = ProductInputMode.YIELD_PERCENT
            _detailedProductMass.value = "450.0"
            _detailedProductMassUnit.value = MassUnit.MG
            _detailedProductMw.value = "150.0"
            _detailedYieldPct.value = "90.0"
            _detailedTimeValue.value = "12"
            _detailedTimeUnit.value = TimeUnit.HOURS
        }
    }

    private fun computeSimple(p: SimpleParams): TonTofResult {
        val subAmt = p.substrateAmount.toDoubleOrNull()
        val yieldVal = p.yieldPct.toDoubleOrNull()
        val timeVal = p.timeValue.toDoubleOrNull()

        if (subAmt == null || subAmt <= 0.0) {
            return TonTofResult(isValid = false, errorMessage = "Please enter a positive substrate amount.")
        }
        if (yieldVal == null || yieldVal < 0.0) {
            return TonTofResult(isValid = false, errorMessage = "Please enter a valid reaction yield (0 - 100%).")
        }
        if (timeVal == null || timeVal <= 0.0) {
            return TonTofResult(isValid = false, errorMessage = "Reaction time must be greater than 0 to compute TOF.")
        }

        val nSubstrateMmol = subAmt * p.substrateUnit.toMmol
        val (nCatalystMmol, catLoadingMolPct) = if (p.catInputType == CatalystInputType.MOL_PERCENT) {
            val loading = p.catLoadingMolPct.toDoubleOrNull()
            if (loading == null || loading <= 0.0) {
                return TonTofResult(isValid = false, errorMessage = "Catalyst loading (mol%) must be greater than 0.")
            }
            val nCat = nSubstrateMmol * (loading / 100.0)
            Pair(nCat, loading)
        } else {
            val amt = p.catAmount.toDoubleOrNull()
            if (amt == null || amt <= 0.0) {
                return TonTofResult(isValid = false, errorMessage = "Catalyst amount must be greater than 0.")
            }
            val nCat = amt * p.catAmountUnit.toMmol
            val loading = (nCat / nSubstrateMmol) * 100.0
            Pair(nCat, loading)
        }

        if (nCatalystMmol <= 0.0) {
            return TonTofResult(isValid = false, errorMessage = "Catalyst amount must be greater than 0.")
        }

        val ton = (yieldVal / 100.0) * (nSubstrateMmol / nCatalystMmol)
        val timeInHours = timeVal * p.timeUnit.toHours
        val timeInSeconds = timeVal * p.timeUnit.toSeconds

        val tofPerHour = if (timeInHours > 0.0) ton / timeInHours else 0.0
        val tofPerSec = if (timeInSeconds > 0.0) ton / timeInSeconds else 0.0

        return TonTofResult(
            isValid = true,
            substrateMmol = nSubstrateMmol,
            catalystMmol = nCatalystMmol,
            catLoadingMolPct = catLoadingMolPct,
            catLoadingWtPct = null,
            yieldPct = yieldVal,
            ton = ton,
            tofPerHour = tofPerHour,
            tofPerSec = tofPerSec,
            timeInHours = timeInHours,
            timeInSeconds = timeInSeconds
        )
    }

    private fun computeDetailed(p: DetailedParams): TonTofResult {
        val subMassGrams = (p.substrateMass.toDoubleOrNull() ?: return TonTofResult(isValid = false, errorMessage = "Invalid substrate mass.")) * p.substrateMassUnit.toGrams
        val subMw = p.substrateMw.toDoubleOrNull() ?: return TonTofResult(isValid = false, errorMessage = "Invalid substrate MW.")
        val catMassGrams = (p.catalystMass.toDoubleOrNull() ?: return TonTofResult(isValid = false, errorMessage = "Invalid catalyst mass.")) * p.catalystMassUnit.toGrams
        val catMw = p.catalystMw.toDoubleOrNull() ?: return TonTofResult(isValid = false, errorMessage = "Invalid catalyst MW.")
        val timeVal = p.timeValue.toDoubleOrNull() ?: return TonTofResult(isValid = false, errorMessage = "Reaction time must be greater than 0.")

        if (subMassGrams <= 0.0 || subMw <= 0.0) {
            return TonTofResult(isValid = false, errorMessage = "Substrate mass and MW must be > 0.")
        }
        if (catMassGrams <= 0.0 || catMw <= 0.0) {
            return TonTofResult(isValid = false, errorMessage = "Catalyst mass and MW must be > 0.")
        }
        if (timeVal <= 0.0) {
            return TonTofResult(isValid = false, errorMessage = "Reaction time must be > 0.")
        }

        val nSubstrateMmol = (subMassGrams / subMw) * 1000.0
        val nCatalystMmol = (catMassGrams / catMw) * 1000.0

        if (nCatalystMmol <= 0.0) {
            return TonTofResult(isValid = false, errorMessage = "Catalyst molar amount cannot be zero.")
        }

        val catLoadingMolPct = (nCatalystMmol / nSubstrateMmol) * 100.0
        val catLoadingWtPct = (catMassGrams / (subMassGrams + catMassGrams)) * 100.0

        val computedYieldPct = if (p.productMode == ProductInputMode.YIELD_PERCENT) {
            p.yieldPct.toDoubleOrNull() ?: 0.0
        } else {
            val prodMassGrams = (p.productMass.toDoubleOrNull() ?: 0.0) * p.productMassUnit.toGrams
            val prodMw = p.productMw.toDoubleOrNull() ?: subMw
            if (prodMw <= 0.0 || subMw <= 0.0) {
                0.0
            } else {
                val nProductMmol = (prodMassGrams / prodMw) * 1000.0
                (nProductMmol / nSubstrateMmol) * 100.0
            }
        }

        val ton = (computedYieldPct / 100.0) * (nSubstrateMmol / nCatalystMmol)
        val timeInHours = timeVal * p.timeUnit.toHours
        val timeInSeconds = timeVal * p.timeUnit.toSeconds

        val tofPerHour = if (timeInHours > 0.0) ton / timeInHours else 0.0
        val tofPerSec = if (timeInSeconds > 0.0) ton / timeInSeconds else 0.0

        return TonTofResult(
            isValid = true,
            substrateMmol = nSubstrateMmol,
            catalystMmol = nCatalystMmol,
            catLoadingMolPct = catLoadingMolPct,
            catLoadingWtPct = catLoadingWtPct,
            yieldPct = computedYieldPct,
            ton = ton,
            tofPerHour = tofPerHour,
            tofPerSec = tofPerSec,
            timeInHours = timeInHours,
            timeInSeconds = timeInSeconds
        )
    }

    fun generateShareSummary(): String {
        val res = result.value
        if (!res.isValid) return "Catalyst TON & TOF Calculator - LabCalc Pro"

        val tonStr = formatSciOrDec(res.ton)
        val tofHStr = formatSciOrDec(res.tofPerHour)
        val tofSStr = formatSciOrDec(res.tofPerSec)

        return buildString {
            appendLine("⚗️ Catalyst TON & TOF Calculation (LabCalc Pro)")
            appendLine("--------------------------------------------")
            appendLine("Mode: ${_mode.value.name}")
            appendLine("Substrate: ${String.format("%.4g", res.substrateMmol)} mmol")
            appendLine("Catalyst: ${String.format("%.4g", res.catalystMmol)} mmol")
            appendLine("Catalyst Loading: ${String.format("%.3f", res.catLoadingMolPct)} mol%")
            if (res.catLoadingWtPct != null) {
                appendLine("Catalyst Loading (wt%): ${String.format("%.3f", res.catLoadingWtPct)} wt%")
            }
            appendLine("Reaction Yield: ${String.format("%.2f", res.yieldPct)}%")
            appendLine("Reaction Time: ${String.format("%.2f", res.timeInHours)} hours (${String.format("%.1f", res.timeInSeconds)} s)")
            appendLine("--------------------------------------------")
            appendLine("🏆 Turnover Number (TON): $tonStr")
            appendLine("⚡ Turnover Frequency (TOF):")
            appendLine("   • $tofHStr h⁻¹")
            appendLine("   • $tofSStr s⁻¹")
        }
    }

    companion object {
        fun formatSciOrDec(value: Double): String {
            if (value.isNaN() || value.isInfinite()) return "0"
            return if (value >= 10000.0 || (value > 0.0 && value < 0.001)) {
                val exponent = kotlin.math.floor(kotlin.math.log10(value)).toInt()
                val mantissa = value / Math.pow(10.0, exponent.toDouble())
                String.format("%.2f × 10^%d", mantissa, exponent)
            } else {
                String.format("%.2f", value)
            }
        }
    }
}
