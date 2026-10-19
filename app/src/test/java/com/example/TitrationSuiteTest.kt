package com.example

import com.example.ui.calculators.titration.ConcUnit
import com.example.ui.calculators.titration.MassUnit
import com.example.ui.calculators.titration.SampleInputType
import com.example.ui.calculators.titration.TitrationMode
import com.example.ui.calculators.titration.TitrationReferenceData
import com.example.ui.calculators.titration.TitrationViewModel
import com.example.ui.calculators.titration.VolUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TitrationSuiteTest {

    private lateinit var viewModel: TitrationViewModel

    @Before
    fun setup() {
        viewModel = TitrationViewModel()
    }

    @Test
    fun testModeAUniversalTitrationEquivalence() {
        // 1:1 reaction (e.g. HCl + NaOH)
        // 0.1 M titrant, 20.0 mL titrant -> 2.0 mmol
        // 25.0 mL analyte -> C_analyte = 2.0 / 25.0 = 0.0800 M
        viewModel.setSelectedMode(TitrationMode.UNIVERSAL)
        viewModel.modeARatioA.value = "1"
        viewModel.modeARatioB.value = "1"
        viewModel.modeATitrantConc.value = "0.1"
        viewModel.modeATitrantConcUnit.value = ConcUnit.Molar
        viewModel.modeATitrantVol.value = "20.0"
        viewModel.modeATitrantVolUnit.value = VolUnit.Milliliters
        viewModel.modeAAnalyteVol.value = "25.0"
        viewModel.modeAAnalyteVolUnit.value = VolUnit.Milliliters

        val result = viewModel.computeModeA()
        assertTrue(result.isValid)
        assertEquals(2.0, result.titrantMmol, 0.001)
        assertEquals(2.0, result.analyteMmol, 0.001)
        assertEquals(0.08, result.analyteMolarity, 0.001)
    }

    @Test
    fun testModeAStoichiometricRatio2to1() {
        // 2 Titrant : 1 Analyte (e.g. 2 HCl + 1 Na2CO3)
        // Titrant: 0.1 M, 20.0 mL -> 2.0 mmol
        // Analyte mmol = 2.0 * (1 / 2) = 1.0 mmol
        // Analyte volume = 20.0 mL -> C_analyte = 1.0 / 20.0 = 0.05 M
        viewModel.setModeAQuickRatio(2.0, 1.0)
        viewModel.modeATitrantConc.value = "0.1"
        viewModel.modeATitrantVol.value = "20.0"
        viewModel.modeAAnalyteVol.value = "20.0"

        val result = viewModel.computeModeA()
        assertTrue(result.isValid)
        assertEquals(2.0, result.titrantMmol, 0.001)
        assertEquals(1.0, result.analyteMmol, 0.001)
        assertEquals(0.05, result.analyteMolarity, 0.001)
    }

    @Test
    fun testModeBAssayPuritySolidSample() {
        // Mode B: Solid sample (Aspirin C9H8O4, Mw = 180.157)
        // 0.1 M NaOH, 25.0 mL titrated -> 2.5 mmol
        // 1:1 ratio -> 2.5 mmol Aspirin
        // Pure mass = 2.5 * 180.157 = 450.3925 mg = 0.45039 g
        // Weighed tablet: 0.500 g
        // Purity % = (0.45039 / 0.500) * 100 = 90.08%
        viewModel.setSelectedMode(TitrationMode.ASSAY_PURITY)
        viewModel.modeBTitrantConc.value = "0.1"
        viewModel.modeBTitrantVol.value = "25.0"
        viewModel.modeBRatioA.value = "1"
        viewModel.modeBRatioB.value = "1"
        viewModel.modeBAnalyteMw.value = "180.157"
        viewModel.modeBSampleType.value = SampleInputType.SOLID_WEIGHT
        viewModel.modeBSampleAmount.value = "0.500"
        viewModel.modeBSampleMassUnit.value = MassUnit.Grams
        viewModel.modeBDilutionFactor.value = "1.0"

        val result = viewModel.computeModeB()
        assertTrue(result.isValid)
        assertEquals(2.5, result.titrantMmol, 0.001)
        assertEquals(450.3925, result.pureAnalyteMg, 0.01)
        assertEquals(0.45039, result.pureAnalyteGrams, 0.001)
        assertEquals(90.078, result.assayPercent, 0.05)
        assertFalse(result.isPurityOver100)
    }

    @Test
    fun testModeBAssayPurityWithDilutionFactor() {
        // Aliquot 25 mL taken from 250 mL volumetric flask -> Dilution factor = 10.0x
        // 0.1 M Titrant, 20.0 mL consumed -> 2.0 mmol in aliquot
        // Total in flask = 20.0 mmol
        // Mw = 60.052 (Acetic acid) -> 20.0 * 60.052 = 1201.04 mg = 1.201 g
        // Sample = 25.0 mL vinegar -> % w/v = (1.201 / 25.0) * 100 = 4.80%
        viewModel.setSelectedMode(TitrationMode.ASSAY_PURITY)
        viewModel.modeBTitrantConc.value = "0.1"
        viewModel.modeBTitrantVol.value = "20.0"
        viewModel.modeBRatioA.value = "1"
        viewModel.modeBRatioB.value = "1"
        viewModel.modeBAnalyteMw.value = "60.052"
        viewModel.modeBSampleType.value = SampleInputType.LIQUID_VOLUME
        viewModel.modeBSampleAmount.value = "25.0"
        viewModel.modeBSampleVolUnit.value = VolUnit.Milliliters
        viewModel.modeBDilutionFactor.value = "10.0"

        val result = viewModel.computeModeB()
        assertTrue(result.isValid)
        assertEquals(2.0, result.analyteMmolAliquot, 0.001)
        assertEquals(20.0, result.analyteMmolTotal, 0.001)
        assertEquals(1201.04, result.pureAnalyteMg, 0.1)
        assertEquals(4.804, result.assayPercent, 0.01)
    }

    @Test
    fun testModeCPresetH2O2Assay() {
        // H2O2 by KMnO4 (2 KMnO4 : 5 H2O2)
        val h2o2Preset = TitrationReferenceData.standardPresets.first { it.id == "h2o2_kmno4" }
        viewModel.loadPreset(h2o2Preset)
        viewModel.presetTitrantConc.value = "0.02" // 0.02 M KMnO4
        viewModel.presetTitrantVol.value = "20.0" // 20 mL
        viewModel.presetSampleAmount.value = "1.0" // 1 mL sample

        // KMnO4 mmol = 0.02 * 20 = 0.4 mmol
        // H2O2 mmol = 0.4 * (5 / 2) = 1.0 mmol
        // Pure H2O2 mass = 1.0 * 34.015 = 34.015 mg = 0.034015 g
        // % (w/v) = (0.034015 / 1.0) * 100 = 3.40%
        // Volume strength = M * 5.6 = 1.0 M * 5.6 = 5.6 Vol
        val res = viewModel.computePreset()
        assertTrue(res.isValid)
        assertEquals(0.4, res.titrantMmol, 0.001)
        assertEquals(1.0, res.analyteMmol, 0.001)
        assertEquals(34.015, res.pureAnalyteMg, 0.01)
        assertTrue(res.primaryMetricValue.contains("3.40"))
    }

    @Test
    fun testModeCPresetWaterHardness() {
        // Water Hardness by EDTA (1:1 with CaCO3 eq)
        val hardnessPreset = TitrationReferenceData.standardPresets.first { it.id == "water_hardness_edta" }
        viewModel.loadPreset(hardnessPreset)
        viewModel.presetTitrantConc.value = "0.01" // 0.01 M EDTA
        viewModel.presetTitrantVol.value = "10.0" // 10 mL
        viewModel.presetSampleAmount.value = "100.0" // 100 mL sample

        // EDTA mmol = 0.01 * 10 = 0.1 mmol
        // CaCO3 mass = 0.1 * 100.086 = 10.0086 mg
        // Sample L = 0.1 L -> ppm = 10.0086 / 0.1 = 100.086 ppm CaCO3
        val res = viewModel.computePreset()
        assertTrue(res.isValid)
        assertEquals(0.1, res.titrantMmol, 0.001)
        assertTrue(res.primaryMetricValue.contains("100.1 ppm"))
        assertEquals("Moderately Hard (60 - 120 ppm)", res.interpretation)
    }

    @Test
    fun testModeDBackTitrationCalculation() {
        // Back-Titration of CaCO3 (Mw = 100.086 g/mol)
        // Step 1: 50.0 mL of 0.2 M HCl added to sample -> Initial T1 = 10.0 mmol
        // Reaction 1: 2 HCl + 1 CaCO3 -> CaCl2 + H2O + CO2 (a1 = 2, b = 1)
        // Step 2: Excess HCl titrated with 0.1 M NaOH (a2 = 1, c = 1)
        // NaOH consumed: 20.0 mL -> Back T2 = 2.0 mmol
        // Unreacted Excess T1 = 2.0 * (1 / 1) = 2.0 mmol
        // Consumed T1 = 10.0 - 2.0 = 8.0 mmol HCl
        // Consumed CaCO3 = 8.0 * (1 / 2) = 4.0 mmol
        // Pure CaCO3 mass = 4.0 * 100.086 = 400.344 mg = 0.40034 g
        // Weighed sample: 0.500 g -> Assay % = (0.40034 / 0.500) * 100 = 80.07%
        viewModel.setSelectedMode(TitrationMode.BACK_TITRATION)
        viewModel.modeDInitialConcT1.value = "0.2"
        viewModel.modeDInitialVolT1.value = "50.0"
        viewModel.modeDBackConcT2.value = "0.1"
        viewModel.modeDBackVolT2.value = "20.0"
        viewModel.modeDStep1RatioA1.value = "2"
        viewModel.modeDStep1RatioB.value = "1"
        viewModel.modeDStep2RatioA2.value = "1"
        viewModel.modeDStep2RatioC.value = "1"
        viewModel.modeDAnalyteMw.value = "100.086"
        viewModel.modeDSampleAmount.value = "0.500"
        viewModel.modeDSampleMassUnit.value = MassUnit.Grams

        val res = viewModel.computeModeD()
        assertTrue(res.isValid)
        assertFalse(res.isExcessGreaterThanInitial)
        assertEquals(10.0, res.initialT1Mmol, 0.001)
        assertEquals(2.0, res.excessT1Mmol, 0.001)
        assertEquals(8.0, res.consumedT1Mmol, 0.001)
        assertEquals(4.0, res.consumedAnalyteMmol, 0.001)
        assertEquals(400.344, res.pureAnalyteMg, 0.01)
        assertEquals(0.400344, res.pureAnalyteGrams, 0.001)
        assertEquals(80.07, res.assayPercent, 0.05)
    }

    @Test
    fun testModeDExcessExceedsInitialError() {
        // If back-titration calculates excess > initial added, flag error
        viewModel.setSelectedMode(TitrationMode.BACK_TITRATION)
        viewModel.modeDInitialConcT1.value = "0.1"
        viewModel.modeDInitialVolT1.value = "10.0" // Initial = 1.0 mmol
        viewModel.modeDBackConcT2.value = "0.1"
        viewModel.modeDBackVolT2.value = "15.0" // Back = 1.5 mmol > 1.0 mmol

        val res = viewModel.computeModeD()
        assertFalse(res.isValid)
        assertTrue(res.isExcessGreaterThanInitial)
        assertNotNull(res.errorMessage)
    }

    @Test
    fun testShareSummaryFormatting() {
        val summary = viewModel.generateShareSummary()
        assertTrue(summary.contains("TITRATION & ASSAY SUITE REPORT"))
        assertTrue(summary.contains("Universal Titration"))
    }
}
