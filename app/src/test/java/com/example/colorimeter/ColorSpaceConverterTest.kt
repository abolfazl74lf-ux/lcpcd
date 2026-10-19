package com.example.colorimeter

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ColorSpaceConverterTest {

    @Test
    fun testFromRgbPureRed() {
        val result = ColorSpaceConverter.fromRgb(255, 0, 0)
        assertEquals("#FF0000", result.hex)
        assertEquals(255, result.rgb.first)
        assertEquals(0, result.rgb.second)
        assertEquals(0, result.rgb.third)
        // Red in HSV: H = 0, S = 100%, V = 100%
        assertEquals(0f, result.hsv.first, 1.0f)
        assertEquals(100f, result.hsv.second, 1.0f)
        assertEquals(100f, result.hsv.third, 1.0f)
        // Red in CMYK: C = 0%, M = 100%, Y = 100%, K = 0%
        assertEquals(0, result.cmyk.first)
        assertEquals(100, result.cmyk.second)
        assertEquals(100, result.cmyk.third)
        assertEquals(0, result.cmyk.fourth)
    }

    @Test
    fun testFromRgbCustomColor() {
        // Test color from prompt: #3F535F -> R: 63, G: 83, B: 95
        val result = ColorSpaceConverter.fromRgb(63, 83, 95)
        assertEquals("#3F535F", result.hex)
        assertEquals(63, result.rgb.first)
        assertEquals(83, result.rgb.second)
        assertEquals(95, result.rgb.third)

        // Verify CMYK roughly matches prompt: C: 34% M: 13% Y: 0% K: 63%
        assertTrue("K should be ~63%", result.cmyk.fourth in 60..65)
        assertTrue("C should be ~34%", result.cmyk.first in 30..36)
        assertTrue("M should be ~13%", result.cmyk.second in 10..15)
        assertTrue("Y should be 0%", result.cmyk.third in 0..2)
    }
}
