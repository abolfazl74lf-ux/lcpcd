package com.example.colorimeter

import com.example.colorimeter.difference.ColorDifferenceMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ColorDifferenceMathTest {

    @Test
    fun testRgbToHsvPureRed() {
        val (h, s, v) = ColorDifferenceMath.rgbToHsv(255, 0, 0)
        assertEquals(0f, h, 0.5f)
        assertEquals(100f, s, 0.5f)
        assertEquals(100f, v, 0.5f)
    }

    @Test
    fun testRgbToHsvPureGreen() {
        val (h, s, v) = ColorDifferenceMath.rgbToHsv(0, 255, 0)
        assertEquals(120f, h, 0.5f)
        assertEquals(100f, s, 0.5f)
        assertEquals(100f, v, 0.5f)
    }

    @Test
    fun testRgbToCmykPureCyan() {
        // Pure Cyan is (0, 255, 255)
        val cmyk = ColorDifferenceMath.rgbToCmyk(0, 255, 255)
        assertEquals(100, cmyk.first)  // C = 100%
        assertEquals(0, cmyk.second)   // M = 0%
        assertEquals(0, cmyk.third)    // Y = 0%
        assertEquals(0, cmyk.fourth)   // K = 0%
    }

    @Test
    fun testRgbToCmykPureBlack() {
        val cmyk = ColorDifferenceMath.rgbToCmyk(0, 0, 0)
        assertEquals(0, cmyk.first)
        assertEquals(0, cmyk.second)
        assertEquals(0, cmyk.third)
        assertEquals(100, cmyk.fourth) // K = 100%
    }

    @Test
    fun testRgbToCmykPureWhite() {
        val cmyk = ColorDifferenceMath.rgbToCmyk(255, 255, 255)
        assertEquals(0, cmyk.first)
        assertEquals(0, cmyk.second)
        assertEquals(0, cmyk.third)
        assertEquals(0, cmyk.fourth)
    }

    @Test
    fun testShortestHueDiffWrappingClockwise() {
        // Prompt specific test case: Ref=350° and Test=10° -> should be +20°, not -340°
        val diff = ColorDifferenceMath.calculateShortestHueDiff(350f, 10f)
        assertEquals(20f, diff, 0.01f)
    }

    @Test
    fun testShortestHueDiffWrappingCounterClockwise() {
        // Inverse test case: Ref=10° and Test=350° -> should be -20°
        val diff = ColorDifferenceMath.calculateShortestHueDiff(10f, 350f)
        assertEquals(-20f, diff, 0.01f)
    }

    @Test
    fun testShortestHueDiffStandardAngles() {
        // Ref=45°, Test=90° -> +45°
        assertEquals(45f, ColorDifferenceMath.calculateShortestHueDiff(45f, 90f), 0.01f)
        // Ref=90°, Test=45° -> -45°
        assertEquals(-45f, ColorDifferenceMath.calculateShortestHueDiff(90f, 45f), 0.01f)
        // Exact opposite (180°)
        assertEquals(180f, ColorDifferenceMath.calculateShortestHueDiff(0f, 180f), 0.01f)
    }

    @Test
    fun testRgbChannelDifference() {
        val ref = Triple(100, 150, 200)
        val test = Triple(120, 140, 230)
        val diff = ColorDifferenceMath.calculateRgbDifference(ref, test)

        assertEquals(20, diff.deltaR)
        assertEquals(-10, diff.deltaG)
        assertEquals(30, diff.deltaB)

        assertEquals("Redder", diff.helperTextR)
        assertEquals("Less Green / Magenta", diff.helperTextG)
        assertEquals("Bluer", diff.helperTextB)
    }

    @Test
    fun testHsvChannelDifference() {
        // Ref: H=350, S=80, V=90
        // Test: H=10, S=90, V=85
        val refHsv = Triple(350f, 80f, 90f)
        val testHsv = Triple(10f, 90f, 85f)
        val diff = ColorDifferenceMath.calculateHsvDifference(refHsv, testHsv)

        assertEquals(20f, diff.deltaH, 0.01f)
        assertEquals(10f, diff.deltaS, 0.01f)
        assertEquals(-5f, diff.deltaV, 0.01f)

        assertEquals("Clockwise Shift", diff.helperTextH)
        assertEquals("More Saturated", diff.helperTextS)
        assertEquals("Darker", diff.helperTextV)
    }

    @Test
    fun testCmykChannelDifference() {
        val refCmyk = Quad(20, 30, 40, 10)
        val testCmyk = Quad(35, 20, 40, 25)
        val diff = ColorDifferenceMath.calculateCmykDifference(refCmyk, testCmyk)

        assertEquals(15, diff.deltaC)
        assertEquals(-10, diff.deltaM)
        assertEquals(0, diff.deltaY)
        assertEquals(15, diff.deltaK)

        assertEquals("More Cyan", diff.helperTextC)
        assertEquals("Less Magenta", diff.helperTextM)
        assertEquals("Identical Yellow", diff.helperTextY)
        assertEquals("Darker / More Black", diff.helperTextK)
    }
}
