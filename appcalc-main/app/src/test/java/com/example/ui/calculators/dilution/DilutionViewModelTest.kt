package com.example.ui.calculators.dilution

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DilutionViewModelTest {

    private lateinit var viewModel: DilutionViewModel

    @Before
    fun setUp() {
        viewModel = DilutionViewModel()
    }

    @Test
    fun testSameUnitMolarDilution() {
        // C1 = 2 M, V1 = ?, C2 = 0.2 M, V2 = 500 mL => V1 = (0.2 * 500) / 2 = 50 mL
        val res = viewModel.calculateDilution(
            c1Str = "2",
            v1Str = "",
            c2Str = "0.2",
            v2Str = "500",
            c1Unit = ConcentrationUnit.Molar,
            c2Unit = ConcentrationUnit.Molar,
            v1Unit = VolumeUnit.Milliliters,
            v2Unit = VolumeUnit.Milliliters,
            mwStr = ""
        )
        assertTrue("Expected 50 mL, got: $res", res.contains("50") && res.contains("mL"))
    }

    @Test
    fun testMolarToMillimolarDilution() {
        // C1 = 1 M, V1 = 10 mL, C2 = ?, V2 = 100 mL => C2 = (1 * 10) / 100 = 0.1 M = 100 mM
        val res = viewModel.calculateDilution(
            c1Str = "1",
            v1Str = "10",
            c2Str = "",
            v2Str = "100",
            c1Unit = ConcentrationUnit.Molar,
            c2Unit = ConcentrationUnit.Millimolar,
            v1Unit = VolumeUnit.Milliliters,
            v2Unit = VolumeUnit.Milliliters,
            mwStr = ""
        )
        assertTrue("Expected 100 mM, got: $res", res.contains("100") && res.contains("mM"))
    }

    @Test
    fun testMassBasedDilution_PercentToGramsPerLiter() {
        // C1 = 10 % (w/v) (= 100 g/L), V1 = 25 mL, C2 = ?, V2 = 500 mL
        // C2 in g/L = (100 * 25) / 500 = 5 g/L
        val res = viewModel.calculateDilution(
            c1Str = "10",
            v1Str = "25",
            c2Str = "",
            v2Str = "500",
            c1Unit = ConcentrationUnit.PercentWeightVolume,
            c2Unit = ConcentrationUnit.GramsPerLiter,
            v1Unit = VolumeUnit.Milliliters,
            v2Unit = VolumeUnit.Milliliters,
            mwStr = ""
        )
        assertTrue("Expected 5 g/L, got: $res", res.contains("5") && res.contains("g/L"))
    }

    @Test
    fun testCrossUnitRequiresMolecularWeight() {
        // C1 in M, C2 in % (w/v)
        val res = viewModel.calculateDilution(
            c1Str = "1",
            v1Str = "10",
            c2Str = "",
            v2Str = "100",
            c1Unit = ConcentrationUnit.Molar,
            c2Unit = ConcentrationUnit.PercentWeightVolume,
            v1Unit = VolumeUnit.Milliliters,
            v2Unit = VolumeUnit.Milliliters,
            mwStr = ""
        )
        assertEquals("Enter Molecular Weight (g/mol) for cross-unit calculation", res)
    }

    @Test
    fun testCrossUnitDilutionWithMolecularWeight() {
        // 5 M NaCl (MW = 58.44 g/mol) diluted from V1 = 10 mL to V2 = 1000 mL.
        // Target C2 in % (w/v).
        // 5 M = 5 * 58.44 = 292.2 g/L = 29.22% (w/v).
        // Diluted 100x => 0.2922 % (w/v).
        val res = viewModel.calculateDilution(
            c1Str = "5",
            v1Str = "10",
            c2Str = "",
            v2Str = "1000",
            c1Unit = ConcentrationUnit.Molar,
            c2Unit = ConcentrationUnit.PercentWeightVolume,
            v1Unit = VolumeUnit.Milliliters,
            v2Unit = VolumeUnit.Milliliters,
            mwStr = "58.44"
        )
        assertTrue("Expected 0.2922 % (w/v), got: $res", res.contains("0.2922") && res.contains("% (w/v)"))
    }

    @Test
    fun testCrossUnitSolveForVolume() {
        // Stock C1 = 10 % (w/v) Glucose (MW = 180.16 g/mol)
        // Target C2 = 50 mM, V2 = 500 mL
        // 10% = 100 g/L
        // 50 mM = 0.05 mol/L * 180.16 = 9.008 g/L
        // V1 = (9.008 * 500) / 100 = 45.04 mL
        val res = viewModel.calculateDilution(
            c1Str = "10",
            v1Str = "",
            c2Str = "50",
            v2Str = "500",
            c1Unit = ConcentrationUnit.PercentWeightVolume,
            c2Unit = ConcentrationUnit.Millimolar,
            v1Unit = VolumeUnit.Milliliters,
            v2Unit = VolumeUnit.Milliliters,
            mwStr = "180.16"
        )
        assertTrue("Expected ~45.04 mL, got: $res", res.contains("45.04") && res.contains("mL"))
    }

    @Test
    fun testPpmToMgPerLiterDilution() {
        // 1000 ppm stock, V1 = ?, C2 = 50 mg/L, V2 = 200 mL
        // Both mass-based: 1 ppm = 1 mg/L = 0.001 g/L
        // V1 = (50 * 200) / 1000 = 10 mL
        val res = viewModel.calculateDilution(
            c1Str = "1000",
            v1Str = "",
            c2Str = "50",
            v2Str = "200",
            c1Unit = ConcentrationUnit.PartsPerMillion,
            c2Unit = ConcentrationUnit.MilligramsPerLiter,
            v1Unit = VolumeUnit.Milliliters,
            v2Unit = VolumeUnit.Milliliters,
            mwStr = ""
        )
        assertTrue("Expected 10 mL, got: $res", res.contains("10") && res.contains("mL"))
    }

    @Test
    fun testGuidanceMessages() {
        // All empty
        val res1 = viewModel.calculateDilution(
            c1Str = "", v1Str = "", c2Str = "", v2Str = "",
            c1Unit = ConcentrationUnit.Molar, c2Unit = ConcentrationUnit.Molar,
            v1Unit = VolumeUnit.Milliliters, v2Unit = VolumeUnit.Milliliters,
            mwStr = ""
        )
        assertEquals("Leave exactly one field empty to calculate", res1)

        // All filled
        val res2 = viewModel.calculateDilution(
            c1Str = "1", v1Str = "2", c2Str = "3", v2Str = "4",
            c1Unit = ConcentrationUnit.Molar, c2Unit = ConcentrationUnit.Molar,
            v1Unit = VolumeUnit.Milliliters, v2Unit = VolumeUnit.Milliliters,
            mwStr = ""
        )
        assertEquals("All fields are filled. Clear one to calculate.", res2)
    }

    @Test
    fun testClearAll() {
        viewModel.c1Input.value = "1"
        viewModel.v1Input.value = "2"
        viewModel.c2Input.value = "3"
        viewModel.v2Input.value = "4"
        viewModel.molecularWeightInput.value = "58.44"

        viewModel.clearAll()

        assertEquals("", viewModel.c1Input.value)
        assertEquals("", viewModel.v1Input.value)
        assertEquals("", viewModel.c2Input.value)
        assertEquals("", viewModel.v2Input.value)
        assertEquals("", viewModel.molecularWeightInput.value)
    }
}
