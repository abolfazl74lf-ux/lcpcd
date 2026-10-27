package com.example.ui.calculators.titration

import java.util.Locale
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class TitrationViewModel : ViewModel() {

    // --- Active Mode ---
    private val _selectedMode = MutableStateFlow(TitrationMode.UNIVERSAL)
    val selectedMode: StateFlow<TitrationMode> = _selectedMode.asStateFlow()

    fun setSelectedMode(mode: TitrationMode) {
        _selectedMode.value = mode
    }

    // ==========================================
    // MODE A: UNIVERSAL STOICHIOMETRIC TITRATION
    // ==========================================
    val modeARatioA = MutableStateFlow("1")
    val modeARatioB = MutableStateFlow("1")
    val modeATitrantConc = MutableStateFlow("0.1")
    val modeATitrantConcUnit = MutableStateFlow(ConcUnit.Molar)
    val modeATitrantVol = MutableStateFlow("20.0")
    val modeATitrantVolUnit = MutableStateFlow(VolUnit.Milliliters)
    val modeAAnalyteVol = MutableStateFlow("25.0")
    val modeAAnalyteVolUnit = MutableStateFlow(VolUnit.Milliliters)

    // Legacy backwards-compatibility properties for any existing callers
    val titrantConcInput get() = modeATitrantConc
    val titrantVolInput get() = modeATitrantVol
    val titrantVolUnit get() = modeATitrantVolUnit
    val analyteVolInput get() = modeAAnalyteVol
    val analyteVolUnit get() = modeAAnalyteVolUnit

    data class ModeAResult(
        val titrantMmol: Double = 0.0,
        val analyteMmol: Double = 0.0,
        val analyteMolarity: Double = 0.0,
        val analyteNormality: Double = 0.0,
        val isValid: Boolean = false,
        val errorMessage: String? = null
    )

    fun computeModeA(): ModeAResult {
        val rA = modeARatioA.value.toDoubleOrNull()
        val rB = modeARatioB.value.toDoubleOrNull()
        val tConc = modeATitrantConc.value.toDoubleOrNull()
        val tConcUnit = modeATitrantConcUnit.value
        val tVol = modeATitrantVol.value.toDoubleOrNull()
        val tVolUnit = modeATitrantVolUnit.value
        val aVol = modeAAnalyteVol.value.toDoubleOrNull()
        val aVolUnit = modeAAnalyteVolUnit.value

        if (rA == null || rB == null || tConc == null || tVol == null || aVol == null) {
            return ModeAResult(isValid = false)
        }
        if (rA <= 0.0 || rB <= 0.0 || tConc <= 0.0 || tVol <= 0.0 || aVol <= 0.0) {
            return ModeAResult(isValid = false, errorMessage = "All values must be greater than zero")
        }

        // Convert volumes to mL
        val tVolMl = tVol * tVolUnit.toMilliLiters
        val aVolMl = aVol * aVolUnit.toMilliLiters

        // Convert titrant conc to M
        val tConcM = tConc * tConcUnit.toMolar

        // mmol titrant = Conc (M) * Vol (mL)
        val tMmol = tConcM * tVolMl

        // Reaction stoichiometry: a Titrant + b Analyte -> Products
        // n(Analyte) = n(Titrant) * (b / a)
        val aMmol = tMmol * (rB / rA)

        // Analyte Molarity = mmol Analyte / mL Analyte
        val aMolarity = aMmol / aVolMl

        // Normality = Molarity * (n-factor). In acid-base/redox, if ratio is a:b,
        // normality equivalence: N_titrant * V_titrant = N_analyte * V_analyte
        val tNormality = if (tConcUnit == ConcUnit.Normal) tConc else tConcM * (rB / rA)
        val aNormality = (tNormality * tVolMl) / aVolMl

        return ModeAResult(
            titrantMmol = tMmol,
            analyteMmol = aMmol,
            analyteMolarity = aMolarity,
            analyteNormality = aNormality,
            isValid = true
        )
    }

    val modeAResult: StateFlow<ModeAResult> = combine(
        modeARatioA, modeARatioB, modeATitrantConc, modeATitrantVol, modeAAnalyteVol
    ) { _, _, _, _, _ ->
        computeModeA()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, computeModeA())

    // Backwards-compatible legacy result string
    val result: StateFlow<String> = modeAResult.combine(modeAAnalyteVol) { res, _ ->
        if (res.isValid) {
            String.format("%.4f M", res.analyteMolarity)
        } else {
            ""
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, if (computeModeA().isValid) String.format("%.4f M", computeModeA().analyteMolarity) else "")

    fun setModeAQuickRatio(a: Double, b: Double) {
        modeARatioA.value = if (a % 1.0 == 0.0) a.toInt().toString() else a.toString()
        modeARatioB.value = if (b % 1.0 == 0.0) b.toInt().toString() else b.toString()
    }

    fun resetModeA() {
        modeARatioA.value = "1"
        modeARatioB.value = "1"
        modeATitrantConc.value = "0.1"
        modeATitrantConcUnit.value = ConcUnit.Molar
        modeATitrantVol.value = "20.0"
        modeATitrantVolUnit.value = VolUnit.Milliliters
        modeAAnalyteVol.value = "25.0"
        modeAAnalyteVolUnit.value = VolUnit.Milliliters
    }

    // ==========================================
    // MODE B: ASSAY & SAMPLE PURITY CALCULATOR
    // ==========================================
    val modeBTitrantConc = MutableStateFlow("0.1")
    val modeBTitrantConcUnit = MutableStateFlow(ConcUnit.Molar)
    val modeBTitrantVol = MutableStateFlow("22.5")
    val modeBTitrantVolUnit = MutableStateFlow(VolUnit.Milliliters)
    val modeBRatioA = MutableStateFlow("1")
    val modeBRatioB = MutableStateFlow("1")
    val modeBAnalyteMw = MutableStateFlow("60.052") // Default Acetic Acid
    val modeBCompoundSearch = MutableStateFlow("")
    val modeBSampleType = MutableStateFlow(SampleInputType.LIQUID_VOLUME)
    val modeBSampleAmount = MutableStateFlow("5.0") // 5 mL or 1.0 g
    val modeBSampleMassUnit = MutableStateFlow(MassUnit.Grams)
    val modeBSampleVolUnit = MutableStateFlow(VolUnit.Milliliters)
    val modeBDilutionFactor = MutableStateFlow("1.0") // 1x by default
    val modeBSampleDensity = MutableStateFlow("1.0") // 1.0 g/mL

    data class ModeBResult(
        val titrantMmol: Double = 0.0,
        val analyteMmolAliquot: Double = 0.0,
        val analyteMmolTotal: Double = 0.0,
        val pureAnalyteGrams: Double = 0.0,
        val pureAnalyteMg: Double = 0.0,
        val assayPercent: Double = 0.0, // % w/w or % w/v
        val concentrationPpm: Double = 0.0, // mg/L
        val concentrationGL: Double = 0.0, // g/L
        val concentrationMgMl: Double = 0.0,
        val isValid: Boolean = false,
        val isPurityOver100: Boolean = false,
        val errorMessage: String? = null
    )

    fun computeModeB(): ModeBResult {
        val tConc = modeBTitrantConc.value.toDoubleOrNull()
        val tConcUnit = modeBTitrantConcUnit.value
        val tVol = modeBTitrantVol.value.toDoubleOrNull()
        val tVolUnit = modeBTitrantVolUnit.value
        val rA = modeBRatioA.value.toDoubleOrNull()
        val rB = modeBRatioB.value.toDoubleOrNull()
        val mw = modeBAnalyteMw.value.toDoubleOrNull()
        val sampleType = modeBSampleType.value
        val sAmount = modeBSampleAmount.value.toDoubleOrNull()
        val massUnit = modeBSampleMassUnit.value
        val volUnit = modeBSampleVolUnit.value
        val dilution = modeBDilutionFactor.value.toDoubleOrNull() ?: 1.0

        if (tConc == null || tVol == null || rA == null || rB == null || mw == null || sAmount == null) {
            return ModeBResult(isValid = false)
        }
        if (tConc <= 0.0 || tVol <= 0.0 || rA <= 0.0 || rB <= 0.0 || mw <= 0.0 || sAmount <= 0.0 || dilution <= 0.0) {
            return ModeBResult(isValid = false, errorMessage = "Input values must be greater than zero")
        }

        // Titrant mmol in titrated aliquot
        val tVolMl = tVol * tVolUnit.toMilliLiters
        val tConcM = tConc * tConcUnit.toMolar
        val tMmol = tConcM * tVolMl

        // Analyte mmol in titrated aliquot
        val aMmolAliquot = tMmol * (rB / rA)

        // Total analyte mmol accounting for dilution factor
        val aMmolTotal = aMmolAliquot * dilution

        // Pure analyte mass
        val pureMg = aMmolTotal * mw
        val pureGrams = pureMg / 1000.0

        // Calculate Assay / Purity %
        val assayPercent: Double
        val ppm: Double
        val gL: Double
        val mgMl: Double

        when (sampleType) {
            SampleInputType.SOLID_WEIGHT -> {
                val sampleGrams = sAmount * massUnit.toGrams
                assayPercent = (pureGrams / sampleGrams) * 100.0
                ppm = (pureMg / sampleGrams) * 1000.0
                gL = 0.0
                mgMl = 0.0
            }
            SampleInputType.LIQUID_VOLUME -> {
                val sampleMl = sAmount * volUnit.toMilliLiters
                assayPercent = (pureGrams / sampleMl) * 100.0
                val sampleLiters = sampleMl / 1000.0
                ppm = pureMg / sampleLiters
                gL = pureGrams / sampleLiters
                mgMl = pureMg / sampleMl
            }
        }

        return ModeBResult(
            titrantMmol = tMmol,
            analyteMmolAliquot = aMmolAliquot,
            analyteMmolTotal = aMmolTotal,
            pureAnalyteGrams = pureGrams,
            pureAnalyteMg = pureMg,
            assayPercent = assayPercent,
            concentrationPpm = ppm,
            concentrationGL = gL,
            concentrationMgMl = mgMl,
            isValid = true,
            isPurityOver100 = assayPercent > 100.5
        )
    }

    val modeBResult: StateFlow<ModeBResult> = combine(
        modeBTitrantConc, modeBTitrantVol, modeBAnalyteMw, modeBSampleAmount, modeBDilutionFactor
    ) { _, _, _, _, _ ->
        computeModeB()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, computeModeB())

    fun selectCompoundPreset(compound: CompoundPreset) {
        modeBAnalyteMw.value = compound.molarMass.toString()
        modeBCompoundSearch.value = compound.name
    }

    fun setModeBQuickRatio(a: Double, b: Double) {
        modeBRatioA.value = if (a % 1.0 == 0.0) a.toInt().toString() else a.toString()
        modeBRatioB.value = if (b % 1.0 == 0.0) b.toInt().toString() else b.toString()
    }

    fun resetModeB() {
        modeBTitrantConc.value = "0.1"
        modeBTitrantConcUnit.value = ConcUnit.Molar
        modeBTitrantVol.value = "22.5"
        modeBTitrantVolUnit.value = VolUnit.Milliliters
        modeBRatioA.value = "1"
        modeBRatioB.value = "1"
        modeBAnalyteMw.value = "60.052"
        modeBCompoundSearch.value = ""
        modeBSampleType.value = SampleInputType.LIQUID_VOLUME
        modeBSampleAmount.value = "5.0"
        modeBSampleMassUnit.value = MassUnit.Grams
        modeBSampleVolUnit.value = VolUnit.Milliliters
        modeBDilutionFactor.value = "1.0"
        modeBSampleDensity.value = "1.0"
    }

    // ==========================================
    // MODE C: STANDARD LAB PRESETS
    // ==========================================
    val selectedPresetId = MutableStateFlow("h2o2_kmno4")
    val presetTitrantConc = MutableStateFlow("0.02")
    val presetTitrantVol = MutableStateFlow("18.5")
    val presetSampleAmount = MutableStateFlow("1.0")
    val presetDilutionFactor = MutableStateFlow("1.0")

    val activePreset: StateFlow<StandardLabPreset> = combine(selectedPresetId) { idArr ->
        TitrationReferenceData.standardPresets.firstOrNull { it.id == idArr[0] }
            ?: TitrationReferenceData.standardPresets.first()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, TitrationReferenceData.standardPresets.first())

    data class ModeCPresetResult(
        val titrantMmol: Double = 0.0,
        val analyteMmol: Double = 0.0,
        val pureAnalyteMg: Double = 0.0,
        val pureAnalyteGrams: Double = 0.0,
        val primaryMetricValue: String = "",
        val primaryMetricLabel: String = "",
        val secondaryMetrics: List<Pair<String, String>> = emptyList(),
        val interpretation: String = "",
        val isValid: Boolean = false
    )

    fun computePreset(): ModeCPresetResult {
        val currentPresetId = selectedPresetId.value
        val p = TitrationReferenceData.standardPresets.firstOrNull { it.id == currentPresetId }
            ?: activePreset.value
        val tConc = presetTitrantConc.value.toDoubleOrNull()
        val tVol = presetTitrantVol.value.toDoubleOrNull()
        val sAmt = presetSampleAmount.value.toDoubleOrNull()
        val dil = presetDilutionFactor.value.toDoubleOrNull() ?: 1.0

        if (tConc == null || tVol == null || sAmt == null || tConc <= 0.0 || tVol <= 0.0 || sAmt <= 0.0) {
            return ModeCPresetResult(isValid = false)
        }

        val tMmol = tConc * tVol
        val aMmolAliquot = tMmol * (p.ratioB / p.ratioA)
        val aMmolTotal = aMmolAliquot * dil

        val pureMg = aMmolTotal * p.analyteMw
        val pureG = pureMg / 1000.0

        return when (p.id) {
            "h2o2_kmno4" -> {
                val percentWv = (pureG / sAmt) * 100.0
                val molarity = aMmolTotal / sAmt
                val volStrength = molarity * 5.6
                val interpretation = when {
                    percentWv in 2.5..3.5 -> "3% Topical Peroxide (~10 Volume Equivalent)"
                    percentWv in 5.5..6.5 -> "6% Bleaching Peroxide (~20 Volume Equivalent)"
                    percentWv in 8.5..10.5 -> "9% - 10% Technical Grade (~30 Volume)"
                    percentWv in 25.0..35.0 -> "30% - 35% Industrial/Laboratory Grade"
                    else -> String.format(Locale.US, "%.2f%% (w/v) H₂O₂", percentWv)
                }

                ModeCPresetResult(
                    titrantMmol = tMmol,
                    analyteMmol = aMmolTotal,
                    pureAnalyteMg = pureMg,
                    pureAnalyteGrams = pureG,
                    primaryMetricValue = String.format(Locale.US, "%.2f %% (w/v)", percentWv),
                    primaryMetricLabel = "% (w/v) H₂O₂",
                    secondaryMetrics = listOf(
                        "Volume Strength" to String.format(Locale.US, "%.1f Vol", volStrength),
                        "Molarity of H₂O₂" to String.format(Locale.US, "%.3f M", molarity),
                        "Pure H₂O₂ Mass" to String.format(Locale.US, "%.4f g", pureG),
                        "Dilution Factor" to "${dil}x"
                    ),
                    interpretation = interpretation,
                    isValid = true
                )
            }
            "water_hardness_edta" -> {
                val sampleLiters = sAmt / 1000.0
                val ppmCaCO3 = pureMg / sampleLiters
                val dH = ppmCaCO3 / 17.848
                val gpg = ppmCaCO3 / 17.118

                val hardnessClass = when {
                    ppmCaCO3 < 60.0 -> "Soft Water (< 60 ppm)"
                    ppmCaCO3 <= 120.0 -> "Moderately Hard (60 - 120 ppm)"
                    ppmCaCO3 <= 180.0 -> "Hard Water (120 - 180 ppm)"
                    else -> "Very Hard Water (> 180 ppm)"
                }

                ModeCPresetResult(
                    titrantMmol = tMmol,
                    analyteMmol = aMmolTotal,
                    pureAnalyteMg = pureMg,
                    pureAnalyteGrams = pureG,
                    primaryMetricValue = String.format(Locale.US, "%.1f ppm", ppmCaCO3),
                    primaryMetricLabel = "Total Hardness (as CaCO₃)",
                    secondaryMetrics = listOf(
                        "German Degrees (°dH)" to String.format(Locale.US, "%.2f °dH", dH),
                        "Grains / Gallon" to String.format(Locale.US, "%.2f gpg", gpg),
                        "CaCO₃ Reacted" to String.format(Locale.US, "%.2f mg", pureMg),
                        "EDTA Consumed" to String.format(Locale.US, "%.3f mmol", tMmol)
                    ),
                    interpretation = hardnessClass,
                    isValid = true
                )
            }
            "vinegar_naoh" -> {
                val percentWv = (pureG / sAmt) * 100.0
                val acidityG100ml = percentWv
                val molarity = aMmolTotal / sAmt

                val compliance = if (percentWv >= 4.0) {
                    "Complies with Standard Table Vinegar (≥ 4.0% w/v)"
                } else {
                    "Sub-standard Acidity (< 4.0% w/v)"
                }

                ModeCPresetResult(
                    titrantMmol = tMmol,
                    analyteMmol = aMmolTotal,
                    pureAnalyteMg = pureMg,
                    pureAnalyteGrams = pureG,
                    primaryMetricValue = String.format("%.2f %% (w/v)", percentWv),
                    primaryMetricLabel = "Acetic Acid Assay",
                    secondaryMetrics = listOf(
                        "Acidity (g / 100 mL)" to String.format("%.2f g/100 mL", acidityG100ml),
                        "Acetic Acid Molarity" to String.format("%.3f M", molarity),
                        "Pure CH₃COOH Mass" to String.format("%.4f g", pureG),
                        "NaOH Consumed" to String.format("%.3f mmol", tMmol)
                    ),
                    interpretation = compliance,
                    isValid = true
                )
            }
            "vit_c_iodine" -> {
                val percentWw = if (sAmt > 0) (pureMg / sAmt) * 100.0 else 0.0
                val per100ml = (pureMg / sAmt) * 100.0

                ModeCPresetResult(
                    titrantMmol = tMmol,
                    analyteMmol = aMmolTotal,
                    pureAnalyteMg = pureMg,
                    pureAnalyteGrams = pureG,
                    primaryMetricValue = String.format("%.2f mg", pureMg),
                    primaryMetricLabel = "Ascorbic Acid Yield",
                    secondaryMetrics = listOf(
                        "Content per 100 units" to String.format("%.1f mg/100", per100ml),
                        "% (w/w) Vitamin C" to String.format("%.2f %%", percentWw),
                        "Ascorbic Acid mmol" to String.format("%.3f mmol", aMmolTotal),
                        "Iodine Consumed" to String.format("%.3f mmol", tMmol)
                    ),
                    interpretation = "Equivalent to ${String.format("%.1f", pureMg)} mg active Vitamin C",
                    isValid = true
                )
            }
            "chloride_argentometry" -> {
                val sampleLiters = sAmt / 1000.0
                val ppmCl = pureMg / sampleLiters
                val naclMg = aMmolTotal * 58.443
                val naclG = naclMg / 1000.0
                val naclPercentWv = (naclG / sAmt) * 100.0
                val naclGL = naclG / sampleLiters

                ModeCPresetResult(
                    titrantMmol = tMmol,
                    analyteMmol = aMmolTotal,
                    pureAnalyteMg = pureMg,
                    pureAnalyteGrams = pureG,
                    primaryMetricValue = String.format("%.1f ppm Cl⁻", ppmCl),
                    primaryMetricLabel = "Chloride Concentration",
                    secondaryMetrics = listOf(
                        "Equivalent NaCl % (w/v)" to String.format("%.3f %%", naclPercentWv),
                        "NaCl Concentration" to String.format("%.2f g/L", naclGL),
                        "Chloride Mass" to String.format("%.2f mg", pureMg),
                        "AgNO₃ Consumed" to String.format("%.3f mmol", tMmol)
                    ),
                    interpretation = if (naclPercentWv in 0.85..0.95) "Isotonic Saline Range (~0.9% NaCl)" else "Free Chloride Matrix",
                    isValid = true
                )
            }
            "iron_redox" -> {
                val sampleGrams = sAmt
                val percentFe = (pureG / sampleGrams) * 100.0
                val concMgL = pureMg / (sAmt / 1000.0)

                ModeCPresetResult(
                    titrantMmol = tMmol,
                    analyteMmol = aMmolTotal,
                    pureAnalyteMg = pureMg,
                    pureAnalyteGrams = pureG,
                    primaryMetricValue = String.format("%.2f %% (w/w) Fe", percentFe),
                    primaryMetricLabel = "Iron Purity / Assay",
                    secondaryMetrics = listOf(
                        "Pure Fe Mass" to String.format("%.2f mg (%.4f g)", pureMg, pureG),
                        "Equivalent Conc (mg/L)" to String.format("%.1f mg/L", concMgL),
                        "Fe Moles Reacted" to String.format("%.3f mmol", aMmolTotal),
                        "Titrant Consumed" to String.format("%.3f mmol", tMmol)
                    ),
                    interpretation = "Iron sample assayed at ${String.format("%.2f", percentFe)}% Fe content",
                    isValid = true
                )
            }
            else -> ModeCPresetResult(isValid = false)
        }
    }

    val presetResult: StateFlow<ModeCPresetResult> = combine(
        activePreset, presetTitrantConc, presetTitrantVol, presetSampleAmount, presetDilutionFactor
    ) { _ ->
        computePreset()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, computePreset())

    fun loadPreset(preset: StandardLabPreset) {
        selectedPresetId.value = preset.id
        presetTitrantConc.value = preset.defaultTitrantConc.toString()
        presetTitrantVol.value = preset.defaultTitrantVol.toString()
        presetSampleAmount.value = preset.defaultSampleAmount.toString()
        presetDilutionFactor.value = "1.0"
    }

    // ==========================================
    // MODE D: BACK-TITRATION CALCULATOR
    // ==========================================
    val modeDInitialConcT1 = MutableStateFlow("0.2")
    val modeDInitialConcUnitT1 = MutableStateFlow(ConcUnit.Molar)
    val modeDInitialVolT1 = MutableStateFlow("50.0")
    val modeDInitialVolUnitT1 = MutableStateFlow(VolUnit.Milliliters)

    val modeDBackConcT2 = MutableStateFlow("0.1")
    val modeDBackConcUnitT2 = MutableStateFlow(ConcUnit.Molar)
    val modeDBackVolT2 = MutableStateFlow("15.4")
    val modeDBackVolUnitT2 = MutableStateFlow(VolUnit.Milliliters)

    val modeDStep1RatioA1 = MutableStateFlow("2") // e.g. 2 HCl : 1 CaCO3
    val modeDStep1RatioB = MutableStateFlow("1")
    val modeDStep2RatioA2 = MutableStateFlow("1") // e.g. 1 HCl : 1 NaOH
    val modeDStep2RatioC = MutableStateFlow("1")

    val modeDAnalyteMw = MutableStateFlow("100.086") // CaCO3
    val modeDSampleAmount = MutableStateFlow("0.5") // 0.5 g sample
    val modeDSampleMassUnit = MutableStateFlow(MassUnit.Grams)

    data class ModeDResult(
        val initialT1Mmol: Double = 0.0,
        val backT2Mmol: Double = 0.0,
        val excessT1Mmol: Double = 0.0,
        val consumedT1Mmol: Double = 0.0,
        val consumedAnalyteMmol: Double = 0.0,
        val pureAnalyteMg: Double = 0.0,
        val pureAnalyteGrams: Double = 0.0,
        val assayPercent: Double = 0.0,
        val isValid: Boolean = false,
        val isExcessGreaterThanInitial: Boolean = false,
        val errorMessage: String? = null
    )

    fun computeModeD(): ModeDResult {
        val cT1 = modeDInitialConcT1.value.toDoubleOrNull()
        val cUnitT1 = modeDInitialConcUnitT1.value
        val vT1 = modeDInitialVolT1.value.toDoubleOrNull()
        val vUnitT1 = modeDInitialVolUnitT1.value

        val cT2 = modeDBackConcT2.value.toDoubleOrNull()
        val cUnitT2 = modeDBackConcUnitT2.value
        val vT2 = modeDBackVolT2.value.toDoubleOrNull()
        val vUnitT2 = modeDBackVolUnitT2.value

        val a1 = modeDStep1RatioA1.value.toDoubleOrNull()
        val b = modeDStep1RatioB.value.toDoubleOrNull()
        val a2 = modeDStep2RatioA2.value.toDoubleOrNull()
        val c = modeDStep2RatioC.value.toDoubleOrNull()

        val mw = modeDAnalyteMw.value.toDoubleOrNull()
        val sAmt = modeDSampleAmount.value.toDoubleOrNull()
        val massUnit = modeDSampleMassUnit.value

        if (cT1 == null || vT1 == null || cT2 == null || vT2 == null ||
            a1 == null || b == null || a2 == null || c == null || mw == null) {
            return ModeDResult(isValid = false)
        }
        if (cT1 <= 0.0 || vT1 <= 0.0 || cT2 <= 0.0 || vT2 <= 0.0 ||
            a1 <= 0.0 || b <= 0.0 || a2 <= 0.0 || c <= 0.0 || mw <= 0.0) {
            return ModeDResult(isValid = false, errorMessage = "Stoichiometric values and concentrations must be > 0")
        }

        // Initial Titrant 1 mmol
        val vT1Ml = vT1 * vUnitT1.toMilliLiters
        val cT1M = cT1 * cUnitT1.toMolar
        val initialT1Mmol = cT1M * vT1Ml

        // Secondary Titrant 2 mmol
        val vT2Ml = vT2 * vUnitT2.toMilliLiters
        val cT2M = cT2 * cUnitT2.toMolar
        val t2Mmol = cT2M * vT2Ml

        // Excess Titrant 1 unreacted: a2 T1 + c T2 -> Products
        val excessT1Mmol = t2Mmol * (a2 / c)

        if (excessT1Mmol > initialT1Mmol) {
            return ModeDResult(
                initialT1Mmol = initialT1Mmol,
                backT2Mmol = t2Mmol,
                excessT1Mmol = excessT1Mmol,
                isValid = false,
                isExcessGreaterThanInitial = true,
                errorMessage = "Excess Titrant 1 ($excessT1Mmol mmol) calculated from Titrant 2 exceeds initially added Titrant 1 ($initialT1Mmol mmol)!"
            )
        }

        val consumedT1Mmol = initialT1Mmol - excessT1Mmol
        val consumedAnalyteMmol = consumedT1Mmol * (b / a1)

        val pureMg = consumedAnalyteMmol * mw
        val pureGrams = pureMg / 1000.0

        val assayPercent = if (sAmt != null && sAmt > 0.0) {
            val sampleGrams = sAmt * massUnit.toGrams
            (pureGrams / sampleGrams) * 100.0
        } else 0.0

        return ModeDResult(
            initialT1Mmol = initialT1Mmol,
            backT2Mmol = t2Mmol,
            excessT1Mmol = excessT1Mmol,
            consumedT1Mmol = consumedT1Mmol,
            consumedAnalyteMmol = consumedAnalyteMmol,
            pureAnalyteMg = pureMg,
            pureAnalyteGrams = pureGrams,
            assayPercent = assayPercent,
            isValid = true
        )
    }

    val modeDResult: StateFlow<ModeDResult> = combine(
        modeDInitialConcT1, modeDInitialVolT1, modeDBackConcT2, modeDBackVolT2, modeDAnalyteMw
    ) { _, _, _, _, _ ->
        computeModeD()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, computeModeD())

    fun resetModeD() {
        modeDInitialConcT1.value = "0.2"
        modeDInitialConcUnitT1.value = ConcUnit.Molar
        modeDInitialVolT1.value = "50.0"
        modeDInitialVolUnitT1.value = VolUnit.Milliliters
        modeDBackConcT2.value = "0.1"
        modeDBackConcUnitT2.value = ConcUnit.Molar
        modeDBackVolT2.value = "15.4"
        modeDBackVolUnitT2.value = VolUnit.Milliliters
        modeDStep1RatioA1.value = "2"
        modeDStep1RatioB.value = "1"
        modeDStep2RatioA2.value = "1"
        modeDStep2RatioC.value = "1"
        modeDAnalyteMw.value = "100.086"
        modeDSampleAmount.value = "0.5"
        modeDSampleMassUnit.value = MassUnit.Grams
    }

    // ==========================================
    // SHARE SUMMARY GENERATOR
    // ==========================================
    fun generateShareSummary(): String {
        val mode = _selectedMode.value
        val sb = StringBuilder()
        sb.appendLine("TITRATION & ASSAY SUITE REPORT")
        sb.appendLine("==============================")
        sb.appendLine("Mode: ${mode.title}")
        sb.appendLine()

        when (mode) {
            TitrationMode.UNIVERSAL -> {
                val res = computeModeA()
                sb.appendLine("• Stoichiometry: ${modeARatioA.value} Titrant : ${modeARatioB.value} Analyte")
                sb.appendLine("• Titrant: ${modeATitrantConc.value} ${modeATitrantConcUnit.value.label}, ${modeATitrantVol.value} ${modeATitrantVolUnit.value.label}")
                sb.appendLine("• Analyte Volume: ${modeAAnalyteVol.value} ${modeAAnalyteVolUnit.value.label}")
                if (res.isValid) {
                    sb.appendLine("• Analyte Molarity: ${String.format("%.4f", res.analyteMolarity)} M")
                    sb.appendLine("• Analyte Normality: ${String.format("%.4f", res.analyteNormality)} N")
                    sb.appendLine("• Titrant Reacted: ${String.format("%.3f", res.titrantMmol)} mmol")
                    sb.appendLine("• Analyte Reacted: ${String.format("%.3f", res.analyteMmol)} mmol")
                }
            }
            TitrationMode.ASSAY_PURITY -> {
                val res = computeModeB()
                sb.appendLine("• Titrant: ${modeBTitrantConc.value} ${modeBTitrantConcUnit.value.label}, ${modeBTitrantVol.value} ${modeBTitrantVolUnit.value.label}")
                sb.appendLine("• Stoichiometry: ${modeBRatioA.value} : ${modeBRatioB.value}")
                sb.appendLine("• Analyte Molar Mass: ${modeBAnalyteMw.value} g/mol")
                sb.appendLine("• Sample: ${modeBSampleAmount.value} ${if (modeBSampleType.value == SampleInputType.SOLID_WEIGHT) modeBSampleMassUnit.value.label else modeBSampleVolUnit.value.label}")
                sb.appendLine("• Dilution Factor: ${modeBDilutionFactor.value}x")
                if (res.isValid) {
                    sb.appendLine("• Purity / Assay: ${String.format("%.2f", res.assayPercent)}%")
                    sb.appendLine("• Pure Analyte Mass: ${String.format("%.4f", res.pureAnalyteGrams)} g (${String.format("%.2f", res.pureAnalyteMg)} mg)")
                    if (res.concentrationPpm > 0) {
                        sb.appendLine("• Concentration: ${String.format("%.1f", res.concentrationPpm)} ppm (mg/L)")
                    }
                }
            }
            TitrationMode.STANDARD_PRESETS -> {
                val p = activePreset.value
                val res = computePreset()
                sb.appendLine("• Protocol: ${p.title} (${p.subtitle})")
                sb.appendLine("• Reaction: ${p.reactionEquation}")
                sb.appendLine("• Titrant: ${presetTitrantConc.value} M, ${presetTitrantVol.value} mL")
                sb.appendLine("• Sample Amount: ${presetSampleAmount.value}")
                if (res.isValid) {
                    sb.appendLine("• Primary Result: ${res.primaryMetricLabel} = ${res.primaryMetricValue}")
                    res.secondaryMetrics.forEach { (k, v) ->
                        sb.appendLine("• $k: $v")
                    }
                    if (res.interpretation.isNotBlank()) {
                        sb.appendLine("• Interpretation: ${res.interpretation}")
                    }
                }
            }
            TitrationMode.BACK_TITRATION -> {
                val res = computeModeD()
                sb.appendLine("• Step 1 Initial Titrant 1: ${modeDInitialConcT1.value} M, ${modeDInitialVolT1.value} mL (${String.format("%.2f", res.initialT1Mmol)} mmol)")
                sb.appendLine("• Step 2 Back Titrant 2: ${modeDBackConcT2.value} M, ${modeDBackVolT2.value} mL")
                if (res.isValid) {
                    sb.appendLine("• Excess Titrant 1: ${String.format("%.3f", res.excessT1Mmol)} mmol")
                    sb.appendLine("• Consumed Titrant 1: ${String.format("%.3f", res.consumedT1Mmol)} mmol")
                    sb.appendLine("• Analyte Reacted: ${String.format("%.3f", res.consumedAnalyteMmol)} mmol")
                    sb.appendLine("• Pure Analyte Mass: ${String.format("%.4f", res.pureAnalyteGrams)} g (${String.format("%.2f", res.pureAnalyteMg)} mg)")
                    if (res.assayPercent > 0) {
                        sb.appendLine("• Assay / Purity: ${String.format("%.2f", res.assayPercent)}%")
                    }
                }
            }
        }
        return sb.toString()
    }
}
