package com.example.ui.calculators.pka

import com.example.ui.dashboard.categories
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PKaDeterminationEngineTest {

    @Test
    fun testCategoryMigration_SolutionsHas12Tools_SpectroscopyHas10Tools() {
        val solutionsCategory = categories.find { it.name == "Solution / Analytical Chem" }
        val spectroscopyCategory = categories.find { it.name == "Spectroscopy & Analysis" }

        assertNotNull(solutionsCategory)
        assertNotNull(spectroscopyCategory)

        // 1. Solution / Analytical Chem has 12 tools, first item is Target pH Adjuster, and pKa Calculator is removed
        assertEquals(12, solutionsCategory!!.calculators.size)
        assertEquals("Target pH Adjuster", solutionsCategory.calculators.first().name)
        assertEquals("target_ph_adjuster", solutionsCategory.calculators.first().route)
        assertFalse(solutionsCategory.calculators.any { it.route == "pka" || it.name == "pKa Calculator" })

        // 2. Spectroscopy & Analysis has 10 tools and includes pKa Calculator
        assertEquals(10, spectroscopyCategory!!.calculators.size)
        val pkaItem = spectroscopyCategory.calculators.find { it.route == "pka" }
        assertNotNull(pkaItem)
        assertEquals("pKa Calculator", pkaItem!!.name)
        assertEquals("Acid dissociation constants Ka and pKa", pkaItem.subtitle)
    }

    @Test
    fun testGetKwAtTemperature_25CelsiusIsStrictly14() {
        val (kw, pKw) = PKaDeterminationEngine.getKwAtTemperature(25.0)
        assertEquals(14.00, pKw, 0.0001)
        assertEquals(1.0e-14, kw, 1.0e-18)
    }

    @Test
    fun testAllDeterminationMethods_usePKw14ForPKbAt25C() {
        // 1. Direct pH method (0.1 M Acetic Acid, pH 2.88)
        val directRes = PKaDeterminationEngine.calcPkaFromPH(0.1, 2.88, 25.0).getOrThrow()
        assertEquals(14.00, directRes.pKw, 0.0001)
        assertEquals(14.00 - directRes.pKa, directRes.pKb, 0.0001)

        // 2. Titration Half-Point method (Veq = 20 mL, pH_half = 4.76)
        val titrationRes = PKaDeterminationEngine.calcPkaFromTitrationHalfPoint(20.0, 4.76, 25.0).getOrThrow()
        assertEquals(4.76, titrationRes.pKa, 0.0001)
        assertEquals(14.00, titrationRes.pKw, 0.0001)
        assertEquals(9.24, titrationRes.pKb, 0.0001)

        // 3. UV-Vis Spectrophotometry method
        val uvRes = PKaDeterminationEngine.calcPkaFromSpectrophotometry(7.00, 0.020, 0.850, 0.420, 25.0).getOrThrow()
        assertEquals(14.00, uvRes.pKw, 0.0001)
        assertEquals(14.00 - uvRes.pKa, uvRes.pKb, 0.0001)

        // 4. Conductometric method
        val condRes = PKaDeterminationEngine.calcPkaFromConductivity(0.01, 16.3, 390.6, 25.0).getOrThrow()
        assertEquals(14.00, condRes.pKw, 0.0001)
        assertEquals(14.00 - condRes.pKa, condRes.pKb, 0.0001)

        // 5. Thermodynamic method
        val thermoRes = PKaDeterminationEngine.calcPkaFromThermodynamics(27.15, 25.0).getOrThrow()
        assertEquals(14.00, thermoRes.pKw, 0.0001)
        assertEquals(14.00 - thermoRes.pKa, thermoRes.pKb, 0.0001)
    }
}
