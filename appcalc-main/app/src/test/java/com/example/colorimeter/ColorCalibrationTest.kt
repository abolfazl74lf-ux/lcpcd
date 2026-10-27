package com.example.colorimeter

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt

class ColorCalibrationTest {

    @Test
    fun testDefaultCorrectionFactors() {
        val defaultFactors = ColorCorrectionFactors()
        assertEquals(1.0, defaultFactors.factorR, 0.0001)
        assertEquals(1.0, defaultFactors.factorG, 0.0001)
        assertEquals(1.0, defaultFactors.factorB, 0.0001)
        assertFalse(defaultFactors.isCalibrated)

        // Raw input should equal calibrated output with default factors
        val (calR, calG, calB) = defaultFactors.calibrateRgb(150, 200, 50)
        assertEquals(150, calR)
        assertEquals(200, calG)
        assertEquals(50, calB)
    }

    @Test
    fun testMathematicalCorrectionFactorsCalculation() {
        // Assume phone sensor reads white reference (e.g. blank paper) as R=204, G=212, B=195
        val rRef = 204
        val gRef = 212
        val bRef = 195

        val factorR = 255.0 / rRef
        val factorG = 255.0 / gRef
        val factorB = 255.0 / bRef

        val factors = ColorCorrectionFactors(
            factorR = factorR,
            factorG = factorG,
            factorB = factorB,
            referenceR = rRef,
            referenceG = gRef,
            referenceB = bRef,
            isCalibrated = true,
            timestamp = System.currentTimeMillis()
        )

        assertTrue(factors.isCalibrated)
        assertEquals(1.25, factors.factorR, 0.01)
        assertEquals(1.2028, factors.factorG, 0.01)
        assertEquals(1.3076, factors.factorB, 0.01)

        // Verifying reference target normalizes exactly to 255, 255, 255
        val (refCalR, refCalG, refCalB) = factors.calibrateRgb(rRef, gRef, bRef)
        assertEquals(255, refCalR)
        assertEquals(255, refCalG)
        assertEquals(255, refCalB)

        // Verifying clamping at 255 for bright inputs
        val (clampR, clampG, clampB) = factors.calibrateRgb(250, 250, 250)
        assertEquals(255, clampR)
        assertEquals(255, clampG)
        assertEquals(255, clampB)

        // Verifying scaling on a mid-level sample pixel: R=100, G=120, B=80
        val (sampleCalR, sampleCalG, sampleCalB) = factors.calibrateRgb(100, 120, 80)
        assertEquals((100 * factorR).roundToInt(), sampleCalR)
        assertEquals((120 * factorG).roundToInt(), sampleCalG)
        assertEquals((80 * factorB).roundToInt(), sampleCalB)
    }

    @Test
    fun testCalibrateColorCompose() {
        // Reference target: R=200, G=200, B=200 -> factor = 255.0 / 200 = 1.275
        val factors = ColorCorrectionFactors(
            factorR = 255.0 / 200,
            factorG = 255.0 / 200,
            factorB = 255.0 / 200,
            referenceR = 200,
            referenceG = 200,
            referenceB = 200,
            isCalibrated = true
        )

        val rawColor = Color(100 / 255f, 100 / 255f, 100 / 255f, 1.0f)
        val calibratedColor = factors.calibrateColor(rawColor)

        val calR = (calibratedColor.red * 255f).roundToInt()
        val calG = (calibratedColor.green * 255f).roundToInt()
        val calB = (calibratedColor.blue * 255f).roundToInt()

        // 100 * 1.275 = 127.5 -> rounded to 128
        assertEquals(128, calR)
        assertEquals(128, calG)
        assertEquals(128, calB)
    }
}
