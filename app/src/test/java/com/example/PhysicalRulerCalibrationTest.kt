package com.example

import com.example.ui.calculators.ruler.pxAreaToMm2
import com.example.ui.calculators.ruler.pxToMm
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class PhysicalRulerCalibrationTest {

    @Test
    fun testPxToMmStandardDpi() {
        // At 254 DPI: 1 inch = 25.4 mm, so 254 px = 25.4 mm (1 px = 0.1 mm)
        val xdpi = 254f
        val pixelDist = 100f
        val mm = pxToMm(pixelDist, xdpi)
        assertEquals(10.0f, mm, 0.001f)

        // At 160 DPI (mdpi baseline): 160 px = 25.4 mm
        val xdpi160 = 160f
        val mm160 = pxToMm(160f, xdpi160)
        assertEquals(25.4f, mm160, 0.001f)
    }

    @Test
    fun testPxAreaToMm2StandardDpi() {
        // At 254 DPI: 1 px = 0.1 mm, so 1 px^2 = 0.01 mm^2. 10000 px^2 = 100 mm^2 (1 cm^2)
        val xdpi = 254f
        val pixelArea = 10000f
        val areaMm2 = pxAreaToMm2(pixelArea, xdpi)
        assertEquals(100.0f, areaMm2, 0.001f)
    }

    @Test
    fun testLineModeUnitFormatting() {
        val xdpi = 254f // 1 px = 0.1 mm

        // Case 1: Under 10 mm (e.g., 50 px = 5.0 mm)
        val shortPx = 50f
        val shortMm = pxToMm(shortPx, xdpi)
        val shortFormatted = if (shortMm >= 10f) {
            String.format(Locale.US, "%.1f mm (%.2f cm)", shortMm, shortMm / 10f)
        } else {
            String.format(Locale.US, "%.1f mm", shortMm)
        }
        assertEquals("5.0 mm", shortFormatted)

        // Case 2: 10 mm or greater (e.g., 142 px = 14.2 mm = 1.42 cm)
        val longPx = 142f
        val longMm = pxToMm(longPx, xdpi)
        val longFormatted = if (longMm >= 10f) {
            String.format(Locale.US, "%.1f mm (%.2f cm)", longMm, longMm / 10f)
        } else {
            String.format(Locale.US, "%.1f mm", longMm)
        }
        assertEquals("14.2 mm (1.42 cm)", longFormatted)
    }

    @Test
    fun testCircleModeUnitFormatting() {
        val xdpi = 254f // 1 px = 0.1 mm
        val radiusPx = 150f // 15.0 mm = 1.50 cm
        val radiusMm = pxToMm(radiusPx, xdpi)
        val areaMm2 = (Math.PI * radiusMm * radiusMm).toFloat()

        val radiusFormatted = if (radiusMm >= 10f) {
            String.format(Locale.US, "Radius: %.1f mm (%.2f cm)", radiusMm, radiusMm / 10f)
        } else {
            String.format(Locale.US, "Radius: %.1f mm", radiusMm)
        }
        assertEquals("Radius: 15.0 mm (1.50 cm)", radiusFormatted)

        val areaFormatted = if (areaMm2 >= 100f) {
            String.format(Locale.US, "Area: %.1f mm² (%.2f cm²)", areaMm2, areaMm2 / 100f)
        } else {
            String.format(Locale.US, "Area: %.1f mm²", areaMm2)
        }
        assertEquals("Area: 706.9 mm² (7.07 cm²)", areaFormatted)
    }
}
