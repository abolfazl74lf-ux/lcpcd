package com.example.ui.calculators.phadjuster

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class TargetPhAdjusterEngineTest {

    @Test
    fun testAcidAdjustment_HighPh_12To10() {
        // Critical neutralization test:
        // Lowering pH from 12.0 to 10.0 in 100 mL unbuffered solution requires neutralizing existing [OH-]
        // [OH-] initial = 1e-2 M = 0.01 M
        // [OH-] target = 1e-4 M = 0.0001 M
        // Using 1.0 M stock acid (HCl)
        // With previous flawed equation this returned 0.00 mL
        // With charge balance: V_added ~ 0.9899 mL ~ 989.9 µL
        val result = TargetPhAdjusterEngine.calculateAdjustment(
            initialVolumeMl = 100.0,
            initialPh = 12.0,
            targetPh = 10.0,
            stockMolarity = 1.0
        )

        assertNotNull(result)
        assertEquals(PhAdjustmentAgentType.ACID, result!!.agentType)
        assertNull(result.errorMessage)

        assertTrue(
            "Volume in mL should be approximately 0.99 mL (was previously returning ~0.00 mL)",
            abs(result.volumeMl - 0.9899) < 0.01
        )
        assertTrue(
            "Volume in µL should be approximately 989.9 µL",
            abs(result.volumeUl - 989.9) < 10.0
        )
    }

    @Test
    fun testBaseAdjustment_LowPh_2To4() {
        // Neutralization test for raising pH:
        // Raising pH from 2.0 to 4.0 in 100 mL unbuffered solution requires neutralizing existing [H+]
        // [H+] initial = 1e-2 M = 0.01 M
        // [H+] target = 1e-4 M = 0.0001 M
        // Using 1.0 M stock base (NaOH)
        // With charge balance: V_added ~ 0.9899 mL ~ 989.9 µL
        val result = TargetPhAdjusterEngine.calculateAdjustment(
            initialVolumeMl = 100.0,
            initialPh = 2.0,
            targetPh = 4.0,
            stockMolarity = 1.0
        )

        assertNotNull(result)
        assertEquals(PhAdjustmentAgentType.BASE, result!!.agentType)
        assertNull(result.errorMessage)

        assertTrue(
            "Volume in mL should be approximately 0.99 mL",
            abs(result.volumeMl - 0.9899) < 0.01
        )
    }

    @Test
    fun testAcidAdjustment_WaterToPh4() {
        // 100 mL of water (pH 7.0) adjusted to pH 4.0 using 1.0 M stock acid
        val result = TargetPhAdjusterEngine.calculateAdjustment(
            initialVolumeMl = 100.0,
            initialPh = 7.0,
            targetPh = 4.0,
            stockMolarity = 1.0
        )

        assertNotNull(result)
        assertEquals(PhAdjustmentAgentType.ACID, result!!.agentType)
        assertNull(result.errorMessage)

        // Target [H+] = 10^-4 = 0.0001 M, [OH-] = 1e-10 M
        // Initial [H+] = 1e-7 M, [OH-] = 1e-7 M
        // V_added ~ 9.991 µL
        assertTrue("Volume in mL should be approx 0.01 mL", abs(result.volumeMl - 0.009991) < 0.001)
        assertTrue("Volume in µL should be approx 9.99 µL", abs(result.volumeUl - 9.991) < 0.1)

        val formatted = result.getFormattedVolume()
        assertTrue("Formatted string should contain µL", formatted.contains("µL"))
        assertTrue("Formatted string should contain mL equivalent in parentheses", formatted.contains("mL"))
    }

    @Test
    fun testBaseAdjustment_WaterToPh10() {
        // 100 mL of water (pH 7.0) adjusted to pH 10.0 using 1.0 M stock base
        val result = TargetPhAdjusterEngine.calculateAdjustment(
            initialVolumeMl = 100.0,
            initialPh = 7.0,
            targetPh = 10.0,
            stockMolarity = 1.0
        )

        assertNotNull(result)
        assertEquals(PhAdjustmentAgentType.BASE, result!!.agentType)
        assertNull(result.errorMessage)

        // Target [OH-] = 10^-4 = 0.0001 M
        assertTrue("Volume in µL should be approx 9.99 µL", abs(result.volumeUl - 9.991) < 0.1)
    }

    @Test
    fun testZeroAdjustment_SamePh() {
        val result = TargetPhAdjusterEngine.calculateAdjustment(
            initialVolumeMl = 250.0,
            initialPh = 7.0,
            targetPh = 7.0,
            stockMolarity = 1.0
        )

        assertNotNull(result)
        assertEquals(PhAdjustmentAgentType.NONE, result!!.agentType)
        assertEquals(0.0, result.volumeMl, 1e-9)
        assertEquals(250.0, result.finalVolumeMl, 1e-9)
    }

    @Test
    fun testMacroVolume_AcidAdjustment() {
        // Large volume change: 1000 mL at pH 7.0 to pH 1.0 with 2.0 M stock acid
        // Target [H+] = 0.1 M, C_stock = 2.0 M
        val result = TargetPhAdjusterEngine.calculateAdjustment(
            initialVolumeMl = 1000.0,
            initialPh = 7.0,
            targetPh = 1.0,
            stockMolarity = 2.0
        )

        assertNotNull(result)
        assertEquals(PhAdjustmentAgentType.ACID, result!!.agentType)
        assertTrue("Volume in mL should be approx 52.63 mL", abs(result.volumeMl - 52.63) < 0.1)
        assertTrue("Formatted should be in mL", result.getFormattedVolume().endsWith("mL"))
    }

    @Test
    fun testStockConcentrationTooLow() {
        // Target pH 1.0 requires net acidity = 0.1 M, but stock is only 0.05 M
        val result = TargetPhAdjusterEngine.calculateAdjustment(
            initialVolumeMl = 100.0,
            initialPh = 7.0,
            targetPh = 1.0,
            stockMolarity = 0.05
        )

        assertNotNull(result)
        assertNotNull(result!!.errorMessage)
        assertTrue(result.errorMessage!!.contains("insufficient"))
    }

    @Test
    fun testBufferedAdjustment_POPSO_RaisePh() {
        // 1000 mL POPSO buffer (pKa 7.80, 0.10 M), initial pH 7.80 -> target pH 8.20 using 1.0 M NaOH
        // n_total = 0.10 mol, n_HA_init = 0.05 mol, n_A_init = 0.05 mol
        // ratio_target = 10^(8.20 - 7.80) = 10^0.40 ~ 2.5119
        // n_added = (2.5119 * 0.05 - 0.05) / (1 + 2.5119) ~ 0.021525 mol
        // V_added = 0.021525 / 1.0 = 0.021525 L = 21.525 mL
        val result = TargetPhAdjusterEngine.calculateBufferedAdjustment(
            initialVolumeMl = 1000.0,
            initialPh = 7.80,
            targetPh = 8.20,
            stockMolarity = 1.0,
            bufferPka = 7.80,
            bufferMolarity = 0.10,
            bufferName = "POPSO Buffer"
        )

        assertNotNull(result)
        assertEquals(PhAdjustmentAgentType.BASE, result!!.agentType)
        assertTrue(result.isBuffered)
        assertEquals("POPSO Buffer", result.bufferName)
        assertNull(result.errorMessage)
        assertFalse(result.isOutsideOptimalBufferingRange)
        assertNull(result.bufferCapacityWarning)

        assertTrue(
            "Required base volume should be approximately 21.5 mL",
            abs(result.volumeMl - 21.525) < 0.2
        )
    }

    @Test
    fun testBufferedAdjustment_LowerPh_PBS() {
        // 500 mL Phosphate buffer (pKa 7.20, 0.05 M), initial pH 7.40 -> target pH 7.00 using 1.0 M HCl
        val result = TargetPhAdjusterEngine.calculateBufferedAdjustment(
            initialVolumeMl = 500.0,
            initialPh = 7.40,
            targetPh = 7.00,
            stockMolarity = 1.0,
            bufferPka = 7.20,
            bufferMolarity = 0.05,
            bufferName = "Phosphate Buffer"
        )

        assertNotNull(result)
        assertEquals(PhAdjustmentAgentType.ACID, result!!.agentType)
        assertTrue(result.isBuffered)
        assertNull(result.errorMessage)
        assertFalse(result.isOutsideOptimalBufferingRange)
        assertTrue("Required acid volume should be positive", result.volumeMl > 0.0)
    }

    @Test
    fun testBufferedAdjustment_ExceedsCapacity() {
        // Target pH 13.0 with buffer pKa 7.0 (exceeds total weak acid moles)
        val result = TargetPhAdjusterEngine.calculateBufferedAdjustment(
            initialVolumeMl = 100.0,
            initialPh = 7.0,
            targetPh = 13.0,
            stockMolarity = 1.0,
            bufferPka = 7.0,
            bufferMolarity = 0.10
        )

        assertNotNull(result)
        assertNotNull(result!!.errorMessage)
        assertTrue(result.errorMessage!!.contains("buffer capacity"))
    }

    @Test
    fun testBufferedAdjustment_OutsideOptimalRange() {
        // Target pH 8.5 with buffer pKa 7.0 (outside pKa ± 1.0)
        val result = TargetPhAdjusterEngine.calculateBufferedAdjustment(
            initialVolumeMl = 100.0,
            initialPh = 7.0,
            targetPh = 8.5,
            stockMolarity = 1.0,
            bufferPka = 7.0,
            bufferMolarity = 0.10
        )

        assertNotNull(result)
        assertTrue(result!!.isOutsideOptimalBufferingRange)
        assertNotNull(result.bufferCapacityWarning)
        assertTrue(result.bufferCapacityWarning!!.contains("outside the optimal buffering range"))
    }

    @Test
    fun testEmpiricalCalibration_BufferedMode() {
        val initialResult = TargetPhAdjusterEngine.calculateBufferedAdjustment(
            initialVolumeMl = 1000.0,
            initialPh = 7.80,
            targetPh = 8.20,
            stockMolarity = 1.0,
            bufferPka = 7.80,
            bufferMolarity = 0.10,
            bufferName = "POPSO Buffer"
        )
        assertNotNull(initialResult)

        // User used 1.5x the calculated volume to reach pH 8.20
        val actualVolumeUsedMl = initialResult!!.volumeMl * 1.5
        val calibration = TargetPhAdjusterEngine.calculateEmpiricalStockCalibration(
            currentResult = initialResult,
            actualVolumeMl = actualVolumeUsedMl
        )

        assertNotNull(calibration)
        assertEquals(0.6667, calibration!!.calibratedMolarity, 0.001)
        assertEquals(0.6667, calibration.correctionFactor, 0.001)
        assertEquals("Calibrated (Actual: 0.667 M | Factor: 0.67x)", calibration.getFormattedBadgeText())
    }

    @Test
    fun testEmpiricalCalibration_UnbufferedAcid_RoundTrip() {
        val initialResult = TargetPhAdjusterEngine.calculateAdjustment(
            initialVolumeMl = 100.0,
            initialPh = 12.0,
            targetPh = 10.0,
            stockMolarity = 1.0
        )
        assertNotNull(initialResult)

        // Suppose the user experimentally needed 1.50 mL instead of ~0.99 mL
        val actualVolumeMl = 1.50
        val calibration = TargetPhAdjusterEngine.calculateEmpiricalStockCalibration(
            currentResult = initialResult!!,
            actualVolumeMl = actualVolumeMl
        )
        assertNotNull(calibration)

        // Verify round-trip: recalculating with calibratedMolarity yields exactly actualVolumeMl
        val recalculated = TargetPhAdjusterEngine.calculateAdjustment(
            initialVolumeMl = 100.0,
            initialPh = 12.0,
            targetPh = 10.0,
            stockMolarity = calibration!!.calibratedMolarity
        )
        assertNotNull(recalculated)
        assertEquals(actualVolumeMl, recalculated!!.volumeMl, 1e-6)
    }

    @Test
    fun testEmpiricalCalibration_UnbufferedBase_RoundTrip() {
        val initialResult = TargetPhAdjusterEngine.calculateAdjustment(
            initialVolumeMl = 100.0,
            initialPh = 2.0,
            targetPh = 4.0,
            stockMolarity = 1.0
        )
        assertNotNull(initialResult)

        // Suppose the user experimentally needed 1.45 mL of degraded NaOH stock
        val actualVolumeMl = 1.45
        val calibration = TargetPhAdjusterEngine.calculateEmpiricalStockCalibration(
            currentResult = initialResult!!,
            actualVolumeMl = actualVolumeMl
        )
        assertNotNull(calibration)

        // Verify round-trip: recalculating with calibratedMolarity yields actualVolumeMl
        val recalculated = TargetPhAdjusterEngine.calculateAdjustment(
            initialVolumeMl = 100.0,
            initialPh = 2.0,
            targetPh = 4.0,
            stockMolarity = calibration!!.calibratedMolarity
        )
        assertNotNull(recalculated)
        assertEquals(actualVolumeMl, recalculated!!.volumeMl, 1e-6)
    }
}

