package com.example

import com.example.ui.calculators.percentyield.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PercentYieldTest {

    private lateinit var viewModel: PercentYieldViewModel

    @Before
    fun setup() {
        viewModel = PercentYieldViewModel()
    }

    @Test
    fun testLimitingReagentAndTheoreticalYieldOneToOne() {
        // Reaction: A + B -> C
        // A: Mw = 100.0 g/mol, 10.0 g -> 100.0 mmol (coeff = 1) -> S = 100
        // B: Mw = 50.0 g/mol, 3.0 g -> 60.0 mmol (coeff = 1) -> S = 60
        // B is limiting reagent!
        // C: Mw = 120.0 g/mol, coeff = 1
        // Theoretical yield of C = 60.0 mmol = 60.0 * 120 / 1000 = 7.200 g
        // Actual isolated: 5.400 g -> Percent Yield = 5.400 / 7.200 = 75.0 %

        val rA = ReactantItemState(
            id = "rA",
            name = "Reactant A",
            stoichCoeff = "1",
            molarMass = "100.0",
            quantityType = ReactantQuantityType.MASS,
            massValue = "10.0",
            massUnit = MassUnit.GRAMS
        )
        val rB = ReactantItemState(
            id = "rB",
            name = "Reactant B",
            stoichCoeff = "1",
            molarMass = "50.0",
            quantityType = ReactantQuantityType.MASS,
            massValue = "3.0",
            massUnit = MassUnit.GRAMS
        )
        val prod = ProductItemState(
            name = "Product C",
            stoichCoeff = "1",
            molarMass = "120.0",
            actualYieldValue = "5.40",
            actualYieldUnit = ActualYieldUnit.GRAMS
        )

        val result = viewModel.calculateYield(listOf(rA, rB), prod)
        assertTrue(result.isValid)
        assertEquals("Reactant B", result.limitingReactantName)
        assertEquals(60.0, result.limitingStoichMmol, 0.001)
        assertEquals(60.0, result.theoreticalYieldMmol, 0.001)
        assertEquals(7.20, result.theoreticalYieldGrams, 0.001)
        assertEquals(5.40, result.actualYieldGrams, 0.001)
        assertEquals(75.0, result.percentYield, 0.01)
        assertEquals(YieldStatus.OPTIMAL, result.yieldStatus)

        // Verify excess reagent analysis for A
        val excessA = result.excessAnalysis.find { it.reactantId == "rA" }!!
        assertFalse(excessA.isLimiting)
        assertEquals(100.0, excessA.initialMmol, 0.001)
        assertEquals(60.0, excessA.consumedMmol, 0.001)
        assertEquals(40.0, excessA.remainingMmol, 0.001)
        assertEquals(4.00, excessA.remainingGrams, 0.001)

        // Verify limiting reagent analysis for B
        val limB = result.excessAnalysis.find { it.reactantId == "rB" }!!
        assertTrue(limB.isLimiting)
        assertEquals(60.0, limB.consumedMmol, 0.001)
        assertEquals(0.0, limB.remainingMmol, 0.001)
    }

    @Test
    fun testNonOneToOneStoichiometry() {
        // Reaction: 2 A + 3 B -> 1 C
        // A: Mw = 40.0, 8.0 g -> 200 mmol (coeff = 2) -> S_A = 200 / 2 = 100 mmol
        // B: Mw = 30.0, 6.0 g -> 200 mmol (coeff = 3) -> S_B = 200 / 3 = 66.667 mmol
        // B is limiting reagent!
        // Theoretical yield of C = S_B * 1 = 66.667 mmol
        // Mw_C = 170.0 -> m_theo = (66.6667 * 170) / 1000 = 11.3333 g

        val rA = ReactantItemState(
            id = "rA",
            name = "Reactant A",
            stoichCoeff = "2",
            molarMass = "40.0",
            quantityType = ReactantQuantityType.MASS,
            massValue = "8.0",
            massUnit = MassUnit.GRAMS
        )
        val rB = ReactantItemState(
            id = "rB",
            name = "Reactant B",
            stoichCoeff = "3",
            molarMass = "30.0",
            quantityType = ReactantQuantityType.MASS,
            massValue = "6.0",
            massUnit = MassUnit.GRAMS
        )
        val prod = ProductItemState(
            name = "Product C",
            stoichCoeff = "1",
            molarMass = "170.0",
            actualYieldValue = "10.20",
            actualYieldUnit = ActualYieldUnit.GRAMS
        )

        val result = viewModel.calculateYield(listOf(rA, rB), prod)
        assertTrue(result.isValid)
        assertEquals("Reactant B", result.limitingReactantName)
        assertEquals(66.667, result.limitingStoichMmol, 0.05)
        assertEquals(11.333, result.theoreticalYieldGrams, 0.05)

        // Actual 10.20 g -> % yield = 10.20 / 11.333 = 90.0%
        assertEquals(90.0, result.percentYield, 0.2)
        assertEquals(YieldStatus.OPTIMAL, result.yieldStatus)

        // Excess A consumed: S_B * 2 = 133.33 mmol -> Remaining A = 200 - 133.33 = 66.67 mmol
        val excessA = result.excessAnalysis.find { it.reactantId == "rA" }!!
        assertEquals(133.333, excessA.consumedMmol, 0.05)
        assertEquals(66.667, excessA.remainingMmol, 0.05)
    }

    @Test
    fun testLiquidVolumeAndDensityAndPurity() {
        // Reactant A: Liquid Volume = 10.0 mL, Density = 1.05 g/mL, Purity = 95.0%
        // Crude mass = 10.5 g
        // Pure mass = 10.5 * 0.95 = 9.975 g
        // Mw = 60.0 g/mol -> mmol = 9.975 * 1000 / 60 = 166.25 mmol

        val rLiquid = ReactantItemState(
            id = "rLiq",
            name = "Liquid A",
            stoichCoeff = "1",
            molarMass = "60.0",
            quantityType = ReactantQuantityType.VOLUME,
            volumeValue = "10.0",
            densityValue = "1.05",
            purityValue = "95.0"
        )

        val calculatedMmol = viewModel.calculateMmol(rLiquid)
        val calculatedGrams = viewModel.calculateMassGrams(rLiquid)

        assertEquals(9.975, calculatedGrams!!, 0.001)
        assertEquals(166.25, calculatedMmol!!, 0.01)
    }

    @Test
    fun testYieldExceeding100PercentFlaggedWithWarning() {
        // Theoretical: 5.00 g, Actual: 5.50 g -> Yield = 110%
        val rA = ReactantItemState(
            id = "rA",
            name = "Reactant A",
            stoichCoeff = "1",
            molarMass = "100.0",
            quantityType = ReactantQuantityType.MASS,
            massValue = "5.0",
            massUnit = MassUnit.GRAMS
        )
        val prod = ProductItemState(
            name = "Product",
            stoichCoeff = "1",
            molarMass = "100.0",
            actualYieldValue = "5.50",
            actualYieldUnit = ActualYieldUnit.GRAMS
        )

        val result = viewModel.calculateYield(listOf(rA), prod)
        assertTrue(result.isValid)
        assertEquals(110.0, result.percentYield, 0.01)
        assertEquals(YieldStatus.EXCEEDS_100, result.yieldStatus)
        assertTrue(result.diagnosticTip.contains("exceeds 100%"))
    }

    @Test
    fun testGreenChemistryMetrics() {
        // A (100 g/mol, coeff 1) + B (50 g/mol, coeff 1) -> C (120 g/mol, coeff 1) + Waste (30 g/mol)
        // Atom Economy = 120 / (100 + 50) = 120 / 150 = 80.0%
        val rA = ReactantItemState(
            id = "rA",
            name = "A",
            stoichCoeff = "1",
            molarMass = "100.0",
            quantityType = ReactantQuantityType.MASS,
            massValue = "10.0",
            massUnit = MassUnit.GRAMS
        )
        val rB = ReactantItemState(
            id = "rB",
            name = "B",
            stoichCoeff = "1",
            molarMass = "50.0",
            quantityType = ReactantQuantityType.MASS,
            massValue = "5.0",
            massUnit = MassUnit.GRAMS
        )
        val prod = ProductItemState(
            name = "C",
            stoichCoeff = "1",
            molarMass = "120.0",
            actualYieldValue = "6.0",
            actualYieldUnit = ActualYieldUnit.GRAMS
        )

        val result = viewModel.calculateYield(listOf(rA, rB), prod)
        assertTrue(result.isValid)
        assertEquals(80.0, result.atomEconomyPercent, 0.01)

        // Total reactants = 10.0 + 5.0 = 15.0 g
        // Actual product = 6.0 g
        // RME = 6.0 / 15.0 = 40.0%
        assertEquals(40.0, result.reactionMassEfficiencyPercent, 0.01)

        // E-factor = (15.0 - 6.0) / 6.0 = 9.0 / 6.0 = 1.5
        assertEquals(1.5, result.eFactor, 0.01)
    }

    @Test
    fun testPresetsLoading() {
        val aspirinPreset = ReactionPresetsData.presets.first { it.id == "aspirin" }
        viewModel.loadPreset(aspirinPreset)

        val rList = viewModel.reactants.value
        val prod = viewModel.product.value

        assertEquals(2, rList.size)
        assertEquals("Salicylic Acid", rList[0].name)
        assertEquals("Acetylsalicylic Acid (Aspirin)", prod.name)

        val result = viewModel.calculateYield(rList, prod)
        assertTrue(result.isValid)
        assertEquals("Salicylic Acid", result.limitingReactantName)
        assertTrue(result.percentYield > 80.0)
    }

    @Test
    fun testInvalidInputsDoNotCrash() {
        val rInvalid = ReactantItemState(
            id = "r1",
            name = "Reactant",
            stoichCoeff = "0", // Invalid coeff
            molarMass = "0",   // Invalid Mw
            massValue = "abc"  // Non-numeric
        )
        val prod = ProductItemState(stoichCoeff = "0", molarMass = "0")

        val result = viewModel.calculateYield(listOf(rInvalid), prod)
        assertFalse(result.isValid)
    }
}
