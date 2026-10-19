package com.example

import com.example.ui.calculators.nmr.Multiplicity
import com.example.ui.calculators.nmr.NmrCalibrationAnchor
import com.example.ui.calculators.nmr.NmrCalibrationAxis
import com.example.ui.calculators.nmr.NmrCalibrationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NmrCalibrationEngineTest {

    @Test
    fun testTwoPointDescendingCalibrationForwardAndReverse() {
        val calibration = NmrCalibrationAxis(
            startAnchor = NmrCalibrationAnchor(normalizedX = 0.08f, ppm = 12.0),
            endAnchor = NmrCalibrationAnchor(normalizedX = 0.95f, ppm = 0.0),
            midAnchor = null,
            axisY = 0.86f
        )

        // Left Anchor (Downfield, 12.0 ppm)
        val ppmLeft = NmrCalibrationEngine.calculatePpm(0.08f, calibration)
        assertEquals(12.0, ppmLeft, 0.01)
        val xLeft = NmrCalibrationEngine.calculateNormalizedX(12.0, calibration)
        assertEquals(0.08f, xLeft, 0.002f)

        // Right Anchor (TMS Reference, 0.0 ppm)
        val ppmRight = NmrCalibrationEngine.calculatePpm(0.95f, calibration)
        assertEquals(0.0, ppmRight, 0.01)
        val xRight = NmrCalibrationEngine.calculateNormalizedX(0.0, calibration)
        assertEquals(0.95f, xRight, 0.002f)

        // Midpoint: normalizedX = (0.08 + 0.95) / 2 = 0.515 -> exactly 6.0 ppm
        val ppmMid = NmrCalibrationEngine.calculatePpm(0.515f, calibration)
        assertEquals(6.0, ppmMid, 0.02)
        val xMid = NmrCalibrationEngine.calculateNormalizedX(6.0, calibration)
        assertEquals(0.515f, xMid, 0.002f)

        // Typical aromatic shift: 7.26 ppm (CDCl3)
        val xAromatic = NmrCalibrationEngine.calculateNormalizedX(7.26, calibration)
        val ppmAromatic = NmrCalibrationEngine.calculatePpm(xAromatic, calibration)
        assertEquals(7.26, ppmAromatic, 0.01)

        // Typical alkyl methyl shift: 1.25 ppm (t)
        val xAlkyl = NmrCalibrationEngine.calculateNormalizedX(1.25, calibration)
        val ppmAlkyl = NmrCalibrationEngine.calculatePpm(xAlkyl, calibration)
        assertEquals(1.25, ppmAlkyl, 0.01)
    }

    @Test
    fun testThreePointPiecewiseCalibration() {
        val calibration = NmrCalibrationAxis(
            startAnchor = NmrCalibrationAnchor(normalizedX = 0.05f, ppm = 14.0),
            midAnchor = NmrCalibrationAnchor(normalizedX = 0.50f, ppm = 5.0),
            endAnchor = NmrCalibrationAnchor(normalizedX = 0.95f, ppm = 0.0)
        )

        // Left boundary
        val ppmLeft = NmrCalibrationEngine.calculatePpm(0.05f, calibration)
        assertEquals(14.0, ppmLeft, 0.01)

        // Mid boundary
        val ppmMid = NmrCalibrationEngine.calculatePpm(0.50f, calibration)
        assertEquals(5.0, ppmMid, 0.01)

        // Right boundary
        val ppmRight = NmrCalibrationEngine.calculatePpm(0.95f, calibration)
        assertEquals(0.0, ppmRight, 0.01)

        // Point in segment 1 (e.g., 9.5 ppm halfway between 14.0 and 5.0)
        val xQuarter = NmrCalibrationEngine.calculateNormalizedX(9.5, calibration)
        assertEquals(0.275f, xQuarter, 0.005f)
        val ppmQuarter = NmrCalibrationEngine.calculatePpm(xQuarter, calibration)
        assertEquals(9.5, ppmQuarter, 0.01)

        // Point in segment 2 (e.g., 2.5 ppm halfway between 5.0 and 0.0)
        val xThreeQuarter = NmrCalibrationEngine.calculateNormalizedX(2.5, calibration)
        assertEquals(0.725f, xThreeQuarter, 0.005f)
        val ppmThreeQuarter = NmrCalibrationEngine.calculatePpm(xThreeQuarter, calibration)
        assertEquals(2.5, ppmThreeQuarter, 0.01)
    }

    @Test
    fun testClampingOutOfBounds() {
        val calibration = NmrCalibrationAxis(
            startAnchor = NmrCalibrationAnchor(normalizedX = 0.10f, ppm = 10.0),
            endAnchor = NmrCalibrationAnchor(normalizedX = 0.90f, ppm = 0.0)
        )

        // Under min X (< 0.10) clamps to 10.0
        val ppmUnder = NmrCalibrationEngine.calculatePpm(0.01f, calibration)
        assertEquals(10.0, ppmUnder, 0.01)

        // Over max X (> 0.90) clamps to 0.0
        val ppmOver = NmrCalibrationEngine.calculatePpm(0.99f, calibration)
        assertEquals(0.0, ppmOver, 0.01)
    }

    @Test
    fun testPeakCreationAndPositionUpdate() {
        val calibration = NmrCalibrationAxis(
            startAnchor = NmrCalibrationAnchor(normalizedX = 0.08f, ppm = 12.0),
            endAnchor = NmrCalibrationAnchor(normalizedX = 0.95f, ppm = 0.0)
        )

        val peak = NmrCalibrationEngine.createPeak(
            normalizedX = 0.515f,
            calibration = calibration,
            multiplicity = Multiplicity.TRIPLET
        )

        assertEquals(6.0, peak.ppm, 0.02)
        assertEquals(Multiplicity.TRIPLET, peak.multiplicity)
        assertTrue(peak.isSelected)

        // Update peak position
        val movedPeak = NmrCalibrationEngine.updatePeakPosition(peak, 0.08f, calibration)
        assertEquals(12.0, movedPeak.ppm, 0.01)
        assertEquals(0.08f, movedPeak.normalizedX, 0.001f)
        assertEquals(Multiplicity.TRIPLET, movedPeak.multiplicity)
    }
}
