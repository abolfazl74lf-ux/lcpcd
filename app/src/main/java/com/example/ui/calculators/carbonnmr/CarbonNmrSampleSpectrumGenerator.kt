package com.example.ui.calculators.carbonnmr

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import kotlin.math.exp
import kotlin.random.Random

/**
 * Generates a realistic synthetic 13C-NMR spectrum chart (e.g. 1000 x 420 px).
 * Features:
 * - Clean white laboratory spectral chart background with subtle grid.
 * - Standard downfield-to-upfield 13C ppm baseline scale (220.0 ppm to 0.0 ppm).
 * - TMS reference sharp singlet at 0.0 ppm.
 * - Characteristic 1:1:1 CDCl₃ solvent triplet centered at 77.16 ppm.
 * - Characteristic organic signals (e.g. ethyl 4-methoxybenzoate / ethyl acetate):
 *   - Ester Carbonyl C=O: 171.2 ppm (sharp singlet)
 *   - Aromatic Carbons: 128.5 ppm (CH), 133.0 ppm (CH)
 *   - Methylene O-CH₂: 60.5 ppm
 *   - Methyl groups: 14.2 ppm and 21.0 ppm
 */
object CarbonNmrSampleSpectrumGenerator {

    fun generateSampleBitmap(
        width: Int = 1000,
        height: Int = 420,
        calibration: CarbonNmrCalibrationAxis = CarbonNmrCalibrationAxis()
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. Clean laboratory background
        canvas.drawColor(Color.rgb(250, 250, 252))

        val baselineY = calibration.axisY * height
        val startX = calibration.startAnchor.normalizedX * width
        val endX = calibration.endAnchor.normalizedX * width

        // 2. Subtle grid lines
        val gridPaint = Paint().apply {
            color = Color.rgb(230, 235, 243)
            strokeWidth = 1f
            style = Paint.Style.STROKE
            isAntiAlias = true
        }

        for (i in 1..4) {
            val y = baselineY * (i / 5f)
            canvas.drawLine(0f, y, width.toFloat(), y, gridPaint)
        }

        // 3. Baseline scale ticks and labels
        val tickPaint = Paint().apply {
            color = Color.rgb(100, 116, 139)
            strokeWidth = 1.5f
            isAntiAlias = true
        }

        val textPaint = Paint().apply {
            color = Color.rgb(71, 85, 105)
            textSize = 20f
            typeface = android.graphics.Typeface.MONOSPACE
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }

        // Major ppm ticks every 20 ppm from 220 to 0
        for (ppm in 220 downTo 0 step 20) {
            val normX = CarbonNmrCalibrationEngine.calculateNormalizedX(ppm.toDouble(), calibration)
            val x = normX * width
            if (x in startX..endX) {
                canvas.drawLine(x, baselineY, x, baselineY + 12f, tickPaint)
                canvas.drawText("$ppm", x, baselineY + 34f, textPaint)
            }
        }

        // Minor ticks every 10 ppm
        for (ppm in 210 downTo 10 step 20) {
            val normX = CarbonNmrCalibrationEngine.calculateNormalizedX(ppm.toDouble(), calibration)
            val x = normX * width
            if (x in startX..endX) {
                canvas.drawLine(x, baselineY, x, baselineY + 6f, tickPaint)
            }
        }

        // Axis units title
        val titlePaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 22f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.LEFT
            isAntiAlias = true
        }
        canvas.drawText("¹³C-NMR (100 MHz, CDCl₃)  δ / ppm", startX, 40f, titlePaint)

        // 4. Compute spectral curve with Lorentzian peaks and thermal baseline noise
        val spectrumPaint = Paint().apply {
            color = Color.rgb(24, 24, 27) // Dark slate black spectrum line
            strokeWidth = 2.0f
            style = Paint.Style.STROKE
            isAntiAlias = true
        }

        val rng = Random(42)
        val path = Path()

        // Synthetic peaks (ppm, amplitude in px, half-width sigma in ppm)
        data class SyntheticPeak(val ppm: Double, val height: Float, val sigma: Double = 0.25)
        val peaks = listOf(
            // TMS
            SyntheticPeak(0.0, 160f, 0.20),
            // Methyls
            SyntheticPeak(14.2, 190f, 0.25),
            SyntheticPeak(21.0, 175f, 0.25),
            // Methylene
            SyntheticPeak(60.5, 185f, 0.25),
            // CDCl3 Triplet centered at 77.16 (approx 76.8, 77.16, 77.48)
            SyntheticPeak(76.8, 120f, 0.18),
            SyntheticPeak(77.16, 120f, 0.18),
            SyntheticPeak(77.48, 120f, 0.18),
            // Aromatic carbons
            SyntheticPeak(128.5, 200f, 0.25),
            SyntheticPeak(133.0, 180f, 0.25),
            // Carbonyl
            SyntheticPeak(171.2, 220f, 0.28)
        )

        val stepPx = 1.0f
        var isFirst = true

        for (x in 0..width step stepPx.toInt()) {
            val normX = x / width.toFloat()
            val currentPpm = CarbonNmrCalibrationEngine.calculatePpm(normX, calibration)

            // Baseline noise
            val noise = (rng.nextFloat() - 0.5f) * 2.8f
            var signal = 0f

            for (p in peaks) {
                val diff = (currentPpm - p.ppm) / p.sigma
                signal += (p.height * exp(-0.5 * diff * diff)).toFloat()
            }

            val y = baselineY - signal + noise
            if (isFirst) {
                path.moveTo(x.toFloat(), y)
                isFirst = false
            } else {
                path.lineTo(x.toFloat(), y)
            }
        }

        canvas.drawPath(path, spectrumPaint)

        // Annotate CDCl3 solvent marker
        val cdcl3X = CarbonNmrCalibrationEngine.calculateNormalizedX(77.16, calibration) * width
        val cdcl3LabelPaint = Paint().apply {
            color = Color.rgb(100, 116, 139)
            textSize = 17f
            typeface = android.graphics.Typeface.DEFAULT
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        canvas.drawText("CDCl₃", cdcl3X, baselineY - 135f, cdcl3LabelPaint)

        return bitmap
    }
}
