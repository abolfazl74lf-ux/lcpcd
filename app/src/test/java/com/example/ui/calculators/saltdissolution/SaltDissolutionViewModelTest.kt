package com.example.ui.calculators.saltdissolution

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SaltDissolutionViewModelTest {

    private lateinit var viewModel: SaltDissolutionViewModel

    @Before
    fun setUp() {
        viewModel = SaltDissolutionViewModel()
    }

    @Test
    fun testSelectAcidPresets_autoFillsPropertiesCorrectly() {
        viewModel.selectAcid("Salicylic Acid")
        var state = viewModel.inputs.value
        assertEquals("138.12", state.compoundMolarMass)
        assertEquals("2.97", state.compoundPka)
        assertEquals("1", state.equivalents)

        viewModel.selectAcid("Citric Acid")
        state = viewModel.inputs.value
        assertEquals("192.12", state.compoundMolarMass)
        assertEquals("3.13", state.compoundPka)
        assertEquals("3", state.equivalents)

        viewModel.selectAcid("Benzoic Acid")
        state = viewModel.inputs.value
        assertEquals("122.12", state.compoundMolarMass)
        assertEquals("4.2", state.compoundPka)
        assertEquals("1", state.equivalents)
    }

    @Test
    fun testSelectBasePresets_autoFillsMolarMass() {
        viewModel.selectBase("NaOH")
        assertEquals("40.0", viewModel.inputs.value.agentMolarMass)

        viewModel.selectBase("KOH")
        assertEquals("56.11", viewModel.inputs.value.agentMolarMass)

        viewModel.selectBase("TEA (Triethanolamine)")
        assertEquals("149.19", viewModel.inputs.value.agentMolarMass)
    }

    @Test
    fun testSolidBaseCalculation_calculatesGramsRequired() = runTest {
        viewModel.selectAcid("Salicylic Acid") // MM: 138.12, eq: 1, pKa: 2.97
        viewModel.selectBase("NaOH") // MM: 40.0
        viewModel.updateBaseState(BasePhysicalState.SOLID)
        viewModel.updateCompoundMass("1.3812") // 0.01 moles of acid

        // 0.01 mol acid * 1 eq * 40.0 g/mol = 0.4000 g of NaOH
        val res = viewModel.result.first { it.agentMassRequired != null }
        assertNotNull(res.agentMassRequired)
        assertEquals(0.40, res.agentMassRequired!!, 0.0001)
        assertTrue(res.mainResultText?.contains("0.4000 g of NaOH (Solid)") == true)
        assertEquals(4.97, res.targetPh ?: 0.0, 0.01)
    }

    @Test
    fun testLiquidBaseCalculation_requiresMolarityAndCalculatesMilliliters() = runTest {
        viewModel.selectAcid("Salicylic Acid") // MM: 138.12, eq: 1
        viewModel.selectBase("NaOH")
        viewModel.updateBaseState(BasePhysicalState.LIQUID)
        viewModel.updateCompoundMass("1.3812") // 0.01 moles

        // Without molarity, isLiquidMolarityMissing should be true
        val intermediate = viewModel.result.first { it.isLiquidMolarityMissing }
        assertTrue(intermediate.isLiquidMolarityMissing)

        // Set Molarity = 0.5 M
        // Volume (mL) = (0.01 * 1 * 1000) / 0.5 = 20.00 mL
        viewModel.updateAgentConcentration("0.5")
        val res = viewModel.result.first { it.agentVolumeRequired != null }
        assertEquals(20.0, res.agentVolumeRequired!!, 0.0001)
        assertTrue(res.mainResultText?.contains("20.00 mL of NaOH (Liquid)") == true)
    }

    @Test
    fun testFinalConcentrationCalculation_computesPercentWvAndMgPerMl() = runTest {
        viewModel.selectAcid("Benzoic Acid") // MM: 122.12, eq: 1
        viewModel.selectBase("KOH") // MM: 56.11
        viewModel.updateCompoundMass("1.2212") // 0.01 moles
        viewModel.updateFinalVolume("100") // 100 mL target

        val res = viewModel.result.first { it.saltPercentWv != null }
        assertNotNull(res.saltPercentWv)
        assertNotNull(res.saltMgPerMl)
        // Sodium/Potassium benzoate salt mass: 0.01 * (122.12 + 56.11 - 18.0153) = 0.01 * 160.2147 = 1.6021 g
        // In 100 mL: % w/v = 1.602 %, mg/mL = 16.02 mg/mL
        assertEquals(1.602, res.saltPercentWv!!, 0.05)
        assertEquals(16.02, res.saltMgPerMl!!, 0.5)
    }

    @Test
    fun testCitricAcidTriprotic_calculatesThreeEquivalents() = runTest {
        viewModel.selectAcid("Citric Acid") // MM: 192.12, n: 3
        viewModel.selectBase("NaOH") // MM: 40.0
        viewModel.updateBaseState(BasePhysicalState.SOLID)
        viewModel.updateCompoundMass("1.9212") // 0.01 moles

        // 0.01 mol * 3 eq * 40.0 g/mol = 1.2000 g of NaOH
        val res = viewModel.result.first { it.agentMassRequired != null }
        assertEquals(1.20, res.agentMassRequired!!, 0.0001)
        assertTrue(res.mainResultText?.contains("1.2000 g") == true)
        // pKa is 3.13, target pH = 3.13 + 2.0 = 5.13
        assertEquals(5.13, res.targetPh ?: 0.0, 0.01)
    }

    @Test
    fun testSelectInsolubleBasePresets_autoFillsPropertiesCorrectly() {
        viewModel.selectInsolubleBase("Lidocaine (Free Base)")
        var state = viewModel.inputs.value
        assertEquals("234.34", state.compoundMolarMass)
        assertEquals("7.9", state.compoundPka)
        assertEquals("1", state.equivalents)

        viewModel.selectInsolubleBase("Diphenhydramine")
        state = viewModel.inputs.value
        assertEquals("255.36", state.compoundMolarMass)
        assertEquals("9.0", state.compoundPka)
        assertEquals("1", state.equivalents)

        viewModel.selectInsolubleBase("Aniline")
        state = viewModel.inputs.value
        assertEquals("93.13", state.compoundMolarMass)
        assertEquals("4.6", state.compoundPka)
        assertEquals("1", state.equivalents)
    }

    @Test
    fun testSelectNeutralizingAcidPresets_autoFillsMolarMass() {
        viewModel.selectNeutralizingAcid("HCl (Hydrochloric Acid)")
        assertEquals("36.46", viewModel.inputs.value.agentMolarMass)

        viewModel.selectNeutralizingAcid("Citric Acid")
        assertEquals("192.12", viewModel.inputs.value.agentMolarMass)

        viewModel.selectNeutralizingAcid("Sulfuric Acid")
        assertEquals("98.08", viewModel.inputs.value.agentMolarMass)

        viewModel.selectNeutralizingAcid("Acetic Acid")
        assertEquals("60.05", viewModel.inputs.value.agentMolarMass)
    }

    @Test
    fun testDissolveBase_solidAndLiquidAcidCalculationsAndTargetPh() = runTest {
        viewModel.updateMode(DissolutionMode.BASE)
        viewModel.selectInsolubleBase("Lidocaine (Free Base)") // MM: 234.34, pKa: 7.90, basicGroups: 1
        viewModel.selectNeutralizingAcid("HCl (Hydrochloric Acid)") // MM: 36.46
        viewModel.updateCompoundMass("2.3434") // 0.01 moles
        viewModel.updateBaseState(BasePhysicalState.SOLID)

        // Solid acid calculation: 0.01 mol * 1 eq * 36.46 = 0.3646 g of HCl
        val solidRes = viewModel.result.first { it.agentMassRequired != null }
        assertNotNull(solidRes.agentMassRequired)
        assertEquals(0.3646, solidRes.agentMassRequired!!, 0.0001)
        assertTrue(solidRes.mainResultText?.contains("0.3646 g of HCl (Hydrochloric Acid) (Solid)") == true)
        // Reverse target pH for base: pKa - 2.0 = 7.90 - 2.0 = 5.90
        assertEquals(5.90, solidRes.targetPh ?: 0.0, 0.01)

        // Liquid acid calculation:
        viewModel.updateBaseState(BasePhysicalState.LIQUID)
        viewModel.updateAgentConcentration("1.0") // 1.0 M
        // Vol = (0.01 mol * 1 eq * 1000) / 1.0 M = 10.00 mL
        val liquidRes = viewModel.result.first { it.agentVolumeRequired != null }
        assertNotNull(liquidRes.agentVolumeRequired)
        assertEquals(10.0, liquidRes.agentVolumeRequired!!, 0.0001)
        assertTrue(liquidRes.mainResultText?.contains("10.00 mL of HCl (Hydrochloric Acid) (Liquid)") == true)
    }
}

