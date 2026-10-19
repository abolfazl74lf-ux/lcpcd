package com.example.colorimeter.difference

import androidx.compose.ui.graphics.Color
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Scientific Colorimetric Mathematics for CIELAB (L*a*b*) conversions
 * and Delta E (ΔE*ab) color difference computation.
 */
object ColorDifferenceMath {

    data class DeltaEResult(
        val deltaE: Double,
        val deltaL: Double, // L2 - L1 (positive: lighter, negative: darker)
        val deltaA: Double, // a2 - a1 (positive: redder, negative: greener)
        val deltaB: Double, // b2 - b1 (positive: yellower, negative: bluer)
        val deltaC: Double, // Chroma difference (C2 - C1)
        val deltaH: Double, // Metric Hue difference
        val perceptionRating: String,
        val description: String,
        val toleranceLevel: ToleranceLevel
    )

    enum class ToleranceLevel {
        EXCELLENT,      // < 1.0
        GOOD,           // 1.0 - 2.0
        ACCEPTABLE,     // 2.0 - 5.0
        NOTICEABLE,     // 5.0 - 10.0
        SIGNIFICANT     // > 10.0
    }

    data class RgbChannelDifference(
        val deltaR: Int, // Test.r - Ref.r
        val deltaG: Int, // Test.g - Ref.g
        val deltaB: Int, // Test.b - Ref.b
        val refR: Int,
        val refG: Int,
        val refB: Int,
        val testR: Int,
        val testG: Int,
        val testB: Int
    ) {
        val helperTextR: String get() = when {
            deltaR > 0 -> "Redder"
            deltaR < 0 -> "Less Red / Cyan"
            else -> "Identical Red"
        }
        val helperTextG: String get() = when {
            deltaG > 0 -> "Greener"
            deltaG < 0 -> "Less Green / Magenta"
            else -> "Identical Green"
        }
        val helperTextB: String get() = when {
            deltaB > 0 -> "Bluer"
            deltaB < 0 -> "Less Blue / Yellow"
            else -> "Identical Blue"
        }
        val euclideanDistance: Double get() = sqrt(
            (deltaR.toDouble()).pow(2) + (deltaG.toDouble()).pow(2) + (deltaB.toDouble()).pow(2)
        )
    }

    data class HsvChannelDifference(
        val deltaH: Float, // Shortest angular distance on 360° color wheel (-180..+180)
        val deltaS: Float, // Test.s - Ref.s (-100..+100 %)
        val deltaV: Float, // Test.v - Ref.v (-100..+100 %)
        val refH: Float,
        val refS: Float,
        val refV: Float,
        val testH: Float,
        val testS: Float,
        val testV: Float
    ) {
        val helperTextH: String get() = when {
            deltaH > 0.05f -> "Clockwise Shift"
            deltaH < -0.05f -> "Counter-CW Shift"
            else -> "Identical Hue"
        }
        val helperTextS: String get() = when {
            deltaS > 0.05f -> "More Saturated"
            deltaS < -0.05f -> "Less Saturated / Muted"
            else -> "Identical Saturation"
        }
        val helperTextV: String get() = when {
            deltaV > 0.05f -> "Brighter"
            deltaV < -0.05f -> "Darker"
            else -> "Identical Brightness"
        }
    }

    data class CmykChannelDifference(
        val deltaC: Int, // Test.c - Ref.c (-100..+100 %)
        val deltaM: Int, // Test.m - Ref.m (-100..+100 %)
        val deltaY: Int, // Test.y - Ref.y (-100..+100 %)
        val deltaK: Int, // Test.k - Ref.k (-100..+100 %)
        val refC: Int,
        val refM: Int,
        val refY: Int,
        val refK: Int,
        val testC: Int,
        val testM: Int,
        val testY: Int,
        val testK: Int
    ) {
        val helperTextC: String get() = when {
            deltaC > 0 -> "More Cyan"
            deltaC < 0 -> "Less Cyan"
            else -> "Identical Cyan"
        }
        val helperTextM: String get() = when {
            deltaM > 0 -> "More Magenta"
            deltaM < 0 -> "Less Magenta"
            else -> "Identical Magenta"
        }
        val helperTextY: String get() = when {
            deltaY > 0 -> "More Yellow"
            deltaY < 0 -> "Less Yellow"
            else -> "Identical Yellow"
        }
        val helperTextK: String get() = when {
            deltaK > 0 -> "Darker / More Black"
            deltaK < 0 -> "Lighter / Less Black"
            else -> "Identical Black"
        }
    }

    /**
     * Converts sRGB (0-255) to HSV components:
     * Hue: 0.0f - 360.0f degrees
     * Saturation: 0.0f - 100.0f %
     * Value: 0.0f - 100.0f %
     */
    fun rgbToHsv(rInput: Int, gInput: Int, bInput: Int): Triple<Float, Float, Float> {
        val r = rInput.coerceIn(0, 255)
        val g = gInput.coerceIn(0, 255)
        val b = bInput.coerceIn(0, 255)
        val hsvArray = FloatArray(3)
        android.graphics.Color.RGBToHSV(r, g, b, hsvArray)
        return Triple(
            hsvArray[0],
            (hsvArray[1] * 100f).coerceIn(0f, 100f),
            (hsvArray[2] * 100f).coerceIn(0f, 100f)
        )
    }

    /**
     * Converts sRGB (0-255) to standard CMYK percentages (0-100%):
     * C: Cyan (0-100%)
     * M: Magenta (0-100%)
     * Y: Yellow (0-100%)
     * K: Key/Black (0-100%)
     */
    fun rgbToCmyk(rInput: Int, gInput: Int, bInput: Int): com.example.colorimeter.Quad<Int, Int, Int, Int> {
        val r = rInput.coerceIn(0, 255)
        val g = gInput.coerceIn(0, 255)
        val b = bInput.coerceIn(0, 255)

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

        return com.example.colorimeter.Quad(
            (c * 100).roundToInt().coerceIn(0, 100),
            (m * 100).roundToInt().coerceIn(0, 100),
            (y * 100).roundToInt().coerceIn(0, 100),
            (k * 100).roundToInt().coerceIn(0, 100)
        )
    }

    /**
     * Calculates the shortest angular distance on the 360-degree color wheel:
     * e.g., if Ref=350° and Test=10°, ΔH is +20° (not -340°).
     * If Ref=10° and Test=350°, ΔH is -20°.
     * Result is strictly in (-180°, +180°].
     */
    fun calculateShortestHueDiff(refHue: Float, testHue: Float): Float {
        var diff = (testHue - refHue) % 360f
        while (diff <= -180f) diff += 360f
        while (diff > 180f) diff -= 360f
        return diff
    }

    /**
     * Calculates the channel differences for RGB (Test - Reference).
     */
    fun calculateRgbDifference(
        refRgb: Triple<Int, Int, Int>,
        testRgb: Triple<Int, Int, Int>
    ): RgbChannelDifference {
        return RgbChannelDifference(
            deltaR = testRgb.first - refRgb.first,
            deltaG = testRgb.second - refRgb.second,
            deltaB = testRgb.third - refRgb.third,
            refR = refRgb.first,
            refG = refRgb.second,
            refB = refRgb.third,
            testR = testRgb.first,
            testG = testRgb.second,
            testB = testRgb.third
        )
    }

    /**
     * Calculates the channel differences for HSV (Test - Reference).
     * ΔH computes the shortest circular angular difference on the color wheel.
     */
    fun calculateHsvDifference(
        refHsv: Triple<Float, Float, Float>,
        testHsv: Triple<Float, Float, Float>
    ): HsvChannelDifference {
        return HsvChannelDifference(
            deltaH = calculateShortestHueDiff(refHsv.first, testHsv.first),
            deltaS = testHsv.second - refHsv.second,
            deltaV = testHsv.third - refHsv.third,
            refH = refHsv.first,
            refS = refHsv.second,
            refV = refHsv.third,
            testH = testHsv.first,
            testS = testHsv.second,
            testV = testHsv.third
        )
    }

    /**
     * Calculates the channel differences for CMYK (Test - Reference).
     */
    fun calculateCmykDifference(
        refCmyk: com.example.colorimeter.Quad<Int, Int, Int, Int>,
        testCmyk: com.example.colorimeter.Quad<Int, Int, Int, Int>
    ): CmykChannelDifference {
        return CmykChannelDifference(
            deltaC = testCmyk.first - refCmyk.first,
            deltaM = testCmyk.second - refCmyk.second,
            deltaY = testCmyk.third - refCmyk.third,
            deltaK = testCmyk.fourth - refCmyk.fourth,
            refC = refCmyk.first,
            refM = refCmyk.second,
            refY = refCmyk.third,
            refK = refCmyk.fourth,
            testC = testCmyk.first,
            testM = testCmyk.second,
            testY = testCmyk.third,
            testK = testCmyk.fourth
        )
    }

    /**
     * Converts sRGB (0-255) to CIE XYZ under standard CIE D65 illuminant (2° standard observer).
     */
    fun rgbToXyz(rInput: Int, gInput: Int, bInput: Int): Triple<Double, Double, Double> {
        val r = rInput.coerceIn(0, 255)
        val g = gInput.coerceIn(0, 255)
        val b = bInput.coerceIn(0, 255)

        // 1. Linearize sRGB with gamma companding inversion
        var rLin = r / 255.0
        var gLin = g / 255.0
        var bLin = b / 255.0

        rLin = if (rLin > 0.04045) ((rLin + 0.055) / 1.055).pow(2.4) else rLin / 12.92
        gLin = if (gLin > 0.04045) ((gLin + 0.055) / 1.055).pow(2.4) else gLin / 12.92
        bLin = if (bLin > 0.04045) ((bLin + 0.055) / 1.055).pow(2.4) else bLin / 12.92

        rLin *= 100.0
        gLin *= 100.0
        bLin *= 100.0

        // 2. Transform linear RGB to CIE XYZ (D65, 2° observer)
        val x = rLin * 0.4124 + gLin * 0.3576 + bLin * 0.1805
        val y = rLin * 0.2126 + gLin * 0.7152 + bLin * 0.0722
        val z = rLin * 0.0193 + gLin * 0.1192 + bLin * 0.9505

        return Triple(x, y, z)
    }

    /**
     * Converts CIE XYZ to CIELAB (L*a*b*) using standard D65 reference white.
     */
    fun xyzToLab(x: Double, y: Double, z: Double): Triple<Double, Double, Double> {
        // Standard D65 white point references (Xn, Yn, Zn)
        val xN = 95.047
        val yN = 100.000
        val zN = 108.883

        var xP = x / xN
        var yP = y / yN
        var zP = z / zN

        val epsilon = 0.008856 // (216/24389)
        val kappa = 903.3      // (24389/27)

        xP = if (xP > epsilon) xP.pow(1.0 / 3.0) else (7.787 * xP) + (16.0 / 116.0)
        yP = if (yP > epsilon) yP.pow(1.0 / 3.0) else (7.787 * yP) + (16.0 / 116.0)
        zP = if (zP > epsilon) zP.pow(1.0 / 3.0) else (7.787 * zP) + (16.0 / 116.0)

        val l = (116.0 * yP) - 16.0
        val a = 500.0 * (xP - yP)
        val b = 200.0 * (yP - zP)

        return Triple(l, a, b)
    }

    /**
     * Direct conversion from sRGB components to CIELAB (L*a*b*).
     */
    fun rgbToLab(r: Int, g: Int, b: Int): Triple<Double, Double, Double> {
        val (x, y, z) = rgbToXyz(r, g, b)
        return xyzToLab(x, y, z)
    }

    /**
     * Parses a hex color string (e.g. "#FF5722", "FF5722", "#F00") to RGB components.
     * Returns null if invalid.
     */
    fun hexToRgb(hexString: String): Triple<Int, Int, Int>? {
        var clean = hexString.trim().removePrefix("#")
        if (clean.length == 3) {
            clean = "${clean[0]}${clean[0]}${clean[1]}${clean[1]}${clean[2]}${clean[2]}"
        }
        if (clean.length != 6) return null

        return try {
            val r = clean.substring(0, 2).toInt(16)
            val g = clean.substring(2, 4).toInt(16)
            val b = clean.substring(4, 6).toInt(16)
            Triple(r, g, b)
        } catch (_: NumberFormatException) {
            null
        }
    }

    /**
     * Formats RGB components into standard "#RRGGBB" uppercase string.
     */
    fun rgbToHex(r: Int, g: Int, b: Int): String {
        return String.format("#%02X%02X%02X", r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))
    }

    /**
     * Calculates the standard CIE 1976 Delta E (ΔE*ab) Euclidean distance between two CIELAB colors:
     * ΔE*ab = sqrt( (ΔL*)^2 + (Δa*)^2 + (Δb*)^2 )
     */
    fun calculateDeltaE76(
        lab1: Triple<Double, Double, Double>,
        lab2: Triple<Double, Double, Double>
    ): DeltaEResult {
        val (l1, a1, b1) = lab1
        val (l2, a2, b2) = lab2

        val deltaL = l2 - l1
        val deltaA = a2 - a1
        val deltaB = b2 - b1

        val deltaE = sqrt(deltaL.pow(2) + deltaA.pow(2) + deltaB.pow(2))

        // Chroma computation
        val c1 = sqrt(a1.pow(2) + b1.pow(2))
        val c2 = sqrt(a2.pow(2) + b2.pow(2))
        val deltaC = c2 - c1

        // Metric hue difference: ΔH* = sqrt(max(0, (ΔE*)^2 - (ΔL*)^2 - (ΔC*)^2))
        val deltaHRaw = deltaE.pow(2) - deltaL.pow(2) - deltaC.pow(2)
        val deltaH = sqrt(max(0.0, deltaHRaw))

        val (rating, desc, tolerance) = when {
            deltaE < 1.0 -> Triple(
                "Imperceptible",
                "Color difference is not perceptible by the human eye. Passes strict ISO/DIN color reproduction tolerances.",
                ToleranceLevel.EXCELLENT
            )
            deltaE < 2.0 -> Triple(
                "Perceptible (Close Look)",
                "Difference is perceptible only through close side-by-side observation. Acceptable commercial match in textile and paint.",
                ToleranceLevel.GOOD
            )
            deltaE < 5.0 -> Triple(
                "Perceptible at a Glance",
                "Color difference is noticeable at a glance. Standard industrial printing and plastics commercial tolerance limit.",
                ToleranceLevel.ACCEPTABLE
            )
            deltaE < 10.0 -> Triple(
                "Significant Difference",
                "Noticeable difference across observation conditions. Colors appear distinctly non-identical.",
                ToleranceLevel.NOTICEABLE
            )
            else -> Triple(
                "Completely Different",
                "Large color divergence. The two samples represent completely different color shades or opposite hues.",
                ToleranceLevel.SIGNIFICANT
            )
        }

        return DeltaEResult(
            deltaE = deltaE,
            deltaL = deltaL,
            deltaA = deltaA,
            deltaB = deltaB,
            deltaC = deltaC,
            deltaH = deltaH,
            perceptionRating = rating,
            description = desc,
            toleranceLevel = tolerance
        )
    }
}
