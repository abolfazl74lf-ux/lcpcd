package com.example

import com.example.data.ir.CalibrationAnchor
import com.example.data.ir.IrCalibrationAxis
import com.example.data.ir.IrCalibrationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IrCalibrationEngineTest {

    @Test
    fun testTwoPointLinearCalibrationForwardAndReverse() {
        val calibration = IrCalibrationAxis(
            startAnchor = CalibrationAnchor(normalizedX = 0.05f, wavenumber = 4000f),
            endAnchor = CalibrationAnchor(normalizedX = 0.95f, wavenumber = 400f),
            midAnchor = null,
            axisY = 0.90f
        )

        // Left boundary
        val wnLeft = IrCalibrationEngine.calculateWavenumber(0.05f, calibration)
        assertEquals(4000.0f, wnLeft, 0.1f)
        val xLeft = IrCalibrationEngine.calculateNormalizedX(4000f, calibration)
        assertEquals(0.05f, xLeft, 0.001f)

        // Right boundary
        val wnRight = IrCalibrationEngine.calculateWavenumber(0.95f, calibration)
        assertEquals(400.0f, wnRight, 0.1f)
        val xRight = IrCalibrationEngine.calculateNormalizedX(400f, calibration)
        assertEquals(0.95f, xRight, 0.001f)

        // Midpoint: x = 0.50 (dx = 0.45 out of 0.90 -> exactly 50% between 4000 and 400 = 2200)
        val wnMid = IrCalibrationEngine.calculateWavenumber(0.50f, calibration)
        assertEquals(2200.0f, wnMid, 0.1f)
        val xMid = IrCalibrationEngine.calculateNormalizedX(2200f, calibration)
        assertEquals(0.50f, xMid, 0.001f)

        // Quarter point: x = 0.275 (25% along axis -> 4000 - 900 = 3100)
        val wnQuarter = IrCalibrationEngine.calculateWavenumber(0.275f, calibration)
        assertEquals(3100.0f, wnQuarter, 0.1f)
        val xQuarter = IrCalibrationEngine.calculateNormalizedX(3100f, calibration)
        assertEquals(0.275f, xQuarter, 0.001f)
    }

    @Test
    fun testTwoPointClampingOutOfBounds() {
        val calibration = IrCalibrationAxis(
            startAnchor = CalibrationAnchor(0.10f, 4000f),
            endAnchor = CalibrationAnchor(0.90f, 400f)
        )

        // Under min X (< 0.10) clamps to start anchor 4000
        val wnUnder = IrCalibrationEngine.calculateWavenumber(0.02f, calibration)
        assertEquals(4000.0f, wnUnder, 0.1f)

        // Over max X (> 0.90) clamps to end anchor 400
        val wnOver = IrCalibrationEngine.calculateWavenumber(0.98f, calibration)
        assertEquals(400.0f, wnOver, 0.1f)

        // Wavenumber over max (4500) clamps to start X 0.10
        val xOverWn = IrCalibrationEngine.calculateNormalizedX(4500f, calibration)
        assertEquals(0.10f, xOverWn, 0.001f)

        // Wavenumber below min (200) clamps to end X 0.90
        val xUnderWn = IrCalibrationEngine.calculateNormalizedX(200f, calibration)
        assertEquals(0.90f, xUnderWn, 0.001f)
    }

    @Test
    fun testThreePointPiecewiseLinearCalibration() {
        // Classic split grating IR chart: 4000 cm⁻¹ on left, split at 2000 cm⁻¹ in center, 400 cm⁻¹ on right
        val calibration = IrCalibrationAxis(
            startAnchor = CalibrationAnchor(normalizedX = 0.05f, wavenumber = 4000f),
            midAnchor = CalibrationAnchor(normalizedX = 0.50f, wavenumber = 2000f),
            endAnchor = CalibrationAnchor(normalizedX = 0.95f, wavenumber = 400f)
        )

        // Segment 1 (Left to Mid): midpoint between 0.05 and 0.50 is 0.275 -> wavenumber is 3000 cm⁻¹
        val wnSeg1 = IrCalibrationEngine.calculateWavenumber(0.275f, calibration)
        assertEquals(3000.0f, wnSeg1, 0.1f)
        val xSeg1 = IrCalibrationEngine.calculateNormalizedX(3000f, calibration)
        assertEquals(0.275f, xSeg1, 0.001f)

        // Exact Mid Anchor boundary: x = 0.50 -> 2000 cm⁻¹
        val wnMid = IrCalibrationEngine.calculateWavenumber(0.50f, calibration)
        assertEquals(2000.0f, wnMid, 0.1f)
        val xMid = IrCalibrationEngine.calculateNormalizedX(2000f, calibration)
        assertEquals(0.50f, xMid, 0.001f)

        // Segment 2 (Mid to Right): midpoint between 0.50 and 0.95 is 0.725 -> wavenumber is 1200 cm⁻¹
        val wnSeg2 = IrCalibrationEngine.calculateWavenumber(0.725f, calibration)
        assertEquals(1200.0f, wnSeg2, 0.1f)
        val xSeg2 = IrCalibrationEngine.calculateNormalizedX(1200f, calibration)
        assertEquals(0.725f, xSeg2, 0.001f)

        // Characteristic Carbonyl C=O (~1720 cm⁻¹) is in Segment 2:
        // Between 2000 and 400 (diff = 1600). 2000 - 1720 = 280 -> s = 280 / 1600 = 0.175
        // x = 0.50 + 0.175 * 0.45 = 0.50 + 0.07875 = 0.57875
        val xCarbonyl = IrCalibrationEngine.calculateNormalizedX(1720f, calibration)
        assertEquals(0.57875f, xCarbonyl, 0.001f)
        val wnRecalc = IrCalibrationEngine.calculateWavenumber(xCarbonyl, calibration)
        assertEquals(1720.0f, wnRecalc, 0.1f)
    }

    @Test
    fun testMarkerCreationAndPositionUpdate() {
        val calibration = IrCalibrationAxis(
            startAnchor = CalibrationAnchor(0.0f, 4000f),
            endAnchor = CalibrationAnchor(1.0f, 400f)
        )

        val marker = IrCalibrationEngine.createMarker(0.25f, calibration, isSelected = true)
        assertEquals(0.25f, marker.normalizedX, 0.001f)
        assertEquals(3100.0f, marker.wavenumber, 0.1f)
        assertTrue(marker.isSelected)

        // Move marker
        val moved = IrCalibrationEngine.updateMarkerPosition(marker, 0.75f, calibration)
        assertEquals(0.75f, moved.normalizedX, 0.001f)
        assertEquals(1300.0f, moved.wavenumber, 0.1f)
        assertEquals(marker.id, moved.id)
    }

    @Test
    fun testDegenerateAnchorsSafety() {
        val degenerate = IrCalibrationAxis(
            startAnchor = CalibrationAnchor(0.5f, 2000f),
            endAnchor = CalibrationAnchor(0.5f, 2000f)
        )
        val wn = IrCalibrationEngine.calculateWavenumber(0.2f, degenerate)
        assertEquals(2000.0f, wn, 0.1f)

        val x = IrCalibrationEngine.calculateNormalizedX(2000f, degenerate)
        assertEquals(0.5f, x, 0.001f)
    }
}
