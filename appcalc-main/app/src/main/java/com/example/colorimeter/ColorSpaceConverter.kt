package com.example.colorimeter

import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

object ColorSpaceConverter {

    fun fromRgb(rInput: Int, gInput: Int, bInput: Int): ColorAnalysisResult {
        // Clamp RGB values
        val r = rInput.coerceIn(0, 255)
        val g = gInput.coerceIn(0, 255)
        val b = bInput.coerceIn(0, 255)

        val composeColor = Color(r, g, b)
        val hex = String.format("#%02X%02X%02X", r, g, b)
        val rgb = Triple(r, g, b)

        // Calculate HSV
        val hsvArray = FloatArray(3)
        android.graphics.Color.RGBToHSV(r, g, b, hsvArray)
        val hsv = Triple(
            hsvArray[0], 
            hsvArray[1] * 100f, 
            hsvArray[2] * 100f
        )

        // Calculate CMYK
        val rPrime = r / 255.0
        val gPrime = g / 255.0
        val bPrime = b / 255.0
        
        val k = 1.0 - max(max(rPrime, gPrime), bPrime)
        var c = 0.0
        var m = 0.0
        var y = 0.0
        
        if (k < 1.0) {
            c = (1.0 - rPrime - k) / (1.0 - k)
            m = (1.0 - gPrime - k) / (1.0 - k)
            y = (1.0 - bPrime - k) / (1.0 - k)
        }
        
        val cmyk = Quad(
            (c * 100).roundToInt(),
            (m * 100).roundToInt(),
            (y * 100).roundToInt(),
            (k * 100).roundToInt()
        )

        // Calculate LAB
        val lab = rgbToLab(r, g, b)

        return ColorAnalysisResult(
            color = composeColor,
            hex = hex,
            rgb = rgb,
            hsv = hsv,
            cmyk = cmyk,
            lab = lab
        )
    }

    private fun rgbToLab(r: Int, g: Int, b: Int): Triple<Double, Double, Double> {
        var rLin = r / 255.0
        var gLin = g / 255.0
        var bLin = b / 255.0

        rLin = if (rLin > 0.04045) ((rLin + 0.055) / 1.055).pow(2.4) else rLin / 12.92
        gLin = if (gLin > 0.04045) ((gLin + 0.055) / 1.055).pow(2.4) else gLin / 12.92
        bLin = if (bLin > 0.04045) ((bLin + 0.055) / 1.055).pow(2.4) else bLin / 12.92

        rLin *= 100.0
        gLin *= 100.0
        bLin *= 100.0

        // Observer. = 2°, Illuminant = D65
        val x = rLin * 0.4124 + gLin * 0.3576 + bLin * 0.1805
        val y = rLin * 0.2126 + gLin * 0.7152 + bLin * 0.0722
        val z = rLin * 0.0193 + gLin * 0.1192 + bLin * 0.9505

        return xyzToLab(x, y, z)
    }

    private fun xyzToLab(x: Double, y: Double, z: Double): Triple<Double, Double, Double> {
        val xN = 95.047
        val yN = 100.000
        val zN = 108.883

        var xP = x / xN
        var yP = y / yN
        var zP = z / zN

        xP = if (xP > 0.008856) xP.pow(1.0 / 3.0) else (7.787 * xP) + (16.0 / 116.0)
        yP = if (yP > 0.008856) yP.pow(1.0 / 3.0) else (7.787 * yP) + (16.0 / 116.0)
        zP = if (zP > 0.008856) zP.pow(1.0 / 3.0) else (7.787 * zP) + (16.0 / 116.0)

        val l = (116.0 * yP) - 16.0
        val a = 500.0 * (xP - yP)
        val b = 200.0 * (yP - zP)

        return Triple(l, a, b)
    }
}
