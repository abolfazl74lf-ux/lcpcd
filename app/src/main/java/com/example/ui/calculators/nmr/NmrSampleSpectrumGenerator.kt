package com.example.ui.calculators.nmr

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path

/**
 * Generates an authentic synthetic 1H-NMR spectrum chart (400 MHz, CDCl₃ Ethylbenzene model)
 * with descending chemical shift axis (12.0 ppm to 0.0 ppm TMS reference),
 * realistic multiplet peaks (triplet, quartet, aromatic multiplet, TMS singlet),
 * and clean lab chart grid lines.
 */
object NmrSampleSpectrumGenerator {

    private data class PeakComponent(val centerPpm: Double, val widthPpm: Double, val height: Float)

    fun generateSampleSpectrumBitmap(width: Int = 1200, height: Int = 675): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Clean white background
        canvas.drawColor(Color.WHITE)

        val paddingLeft = width * 0.08f
        val paddingRight = width * 0.05f
        val paddingTop = height * 0.10f
        val paddingBottom = height * 0.14f

        val plotWidth = width - paddingLeft - paddingRight
        val plotHeight = height - paddingTop - paddingBottom

        // Paints
        val gridPaint = Paint().apply {
            color = Color.rgb(238, 242, 248)
            strokeWidth = 1.5f
            isAntiAlias = true
        }

        val axisPaint = Paint().apply {
            color = Color.rgb(50, 60, 75)
            strokeWidth = 2.5f
            isAntiAlias = true
        }

        val textPaint = Paint().apply {
            color = Color.rgb(70, 80, 95)
            textSize = 22f
            isAntiAlias = true
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }

        val titlePaint = Paint().apply {
            color = Color.rgb(40, 50, 70)
            textSize = 24f
            isAntiAlias = true
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }

        // Title
        canvas.drawText("1H-NMR Spectrum (400 MHz, CDCl₃)", paddingLeft + 10f, paddingTop - 25f, titlePaint)

        // Baseline (along bottom)
        val baselineY = paddingTop + plotHeight
        canvas.drawLine(paddingLeft, baselineY, paddingLeft + plotWidth, baselineY, axisPaint)

        // Wavenumber / Shift range: 12.0 ppm down to 0.0 ppm (left-to-right)
        val startPpm = 12.0
        val endPpm = 0.0
        val tickStep = 2.0 // Ticks at 12, 10, 8, 6, 4, 2, 0 ppm
        val subTickStep = 0.5

        var currentPpm = startPpm
        while (currentPpm >= endPpm - 0.001) {
            val fraction = ((startPpm - currentPpm) / (startPpm - endPpm)).toFloat()
            val x = paddingLeft + fraction * plotWidth

            // Major grid line
            canvas.drawLine(x, paddingTop, x, baselineY, gridPaint)
            // Major tick mark
            canvas.drawLine(x, baselineY, x, baselineY + 12f, axisPaint)

            val label = String.format("%.0f", currentPpm)
            val textW = textPaint.measureText(label)
            canvas.drawText(label, x - textW / 2f, baselineY + 36f, textPaint)

            currentPpm -= tickStep
        }

        // Sub-ticks
        var subPpm = startPpm
        while (subPpm >= endPpm - 0.001) {
            val fraction = ((startPpm - subPpm) / (startPpm - endPpm)).toFloat()
            val x = paddingLeft + fraction * plotWidth
            canvas.drawLine(x, baselineY, x, baselineY + 6f, axisPaint)
            subPpm -= subTickStep
        }

        // Axis Label
        val xTitle = "Chemical Shift δ (ppm)"
        val xTitleW = textPaint.measureText(xTitle)
        canvas.drawText(xTitle, paddingLeft + plotWidth / 2f - xTitleW / 2f, height - 12f, textPaint)

        // Boundary Frame
        canvas.drawRect(paddingLeft, paddingTop, paddingLeft + plotWidth, baselineY, axisPaint.apply {
            style = Paint.Style.STROKE
        })

        // Synthetic 1H-NMR Peaks (Lorentzian Profiles):
        // 1. TMS Reference (Singlet at 0.00 ppm, height 0.65)
        // 2. Primary Methyl -CH3 (Triplet at 1.25 ppm, J = 7.6 Hz ~ 0.019 ppm, 1:2:1 ratio: 1.231, 1.250, 1.269)
        // 3. Methylene -CH2- (Quartet at 2.65 ppm, J = 7.6 Hz, 1:3:3:1 ratio: 2.622, 2.641, 2.659, 2.678)
        // 4. Solvent Residual Peak (Singlet at 7.26 ppm CDCl3, height 0.20)
        // 5. Aromatic Protons Ar-H (Multiplet around 7.15 - 7.30 ppm, heights 0.55 - 0.70)
        val jCoupling = 0.019 // ~7.6 Hz at 400 MHz (400 Hz = 1.0 ppm -> 7.6 Hz = 0.019 ppm)
        val peakComponents = mutableListOf<PeakComponent>()

        // TMS (0.00 ppm)
        peakComponents.add(PeakComponent(centerPpm = 0.00, widthPpm = 0.012, height = 0.55f))

        // Triplet at 1.25 ppm (3H, -CH3): 1:2:1 intensity ratio
        val tCenter = 1.25
        val tScale = 0.85f
        peakComponents.add(PeakComponent(centerPpm = tCenter - jCoupling, widthPpm = 0.010, height = 0.25f * tScale))
        peakComponents.add(PeakComponent(centerPpm = tCenter, widthPpm = 0.010, height = 0.50f * tScale))
        peakComponents.add(PeakComponent(centerPpm = tCenter + jCoupling, widthPpm = 0.010, height = 0.25f * tScale))

        // Quartet at 2.65 ppm (2H, -CH2-): 1:3:3:1 intensity ratio
        val qCenter = 2.65
        val qScale = 0.70f
        peakComponents.add(PeakComponent(centerPpm = qCenter - 1.5 * jCoupling, widthPpm = 0.010, height = 0.125f * qScale))
        peakComponents.add(PeakComponent(centerPpm = qCenter - 0.5 * jCoupling, widthPpm = 0.010, height = 0.375f * qScale))
        peakComponents.add(PeakComponent(centerPpm = qCenter + 0.5 * jCoupling, widthPpm = 0.010, height = 0.375f * qScale))
        peakComponents.add(PeakComponent(centerPpm = qCenter + 1.5 * jCoupling, widthPpm = 0.010, height = 0.125f * qScale))

        // Solvent CDCl3 residual singlet at 7.26 ppm
        peakComponents.add(PeakComponent(centerPpm = 7.26, widthPpm = 0.012, height = 0.25f))

        // Aromatic Ar-H multiplet (5H) at 7.18 - 7.32 ppm
        peakComponents.add(PeakComponent(centerPpm = 7.17, widthPpm = 0.014, height = 0.45f))
        peakComponents.add(PeakComponent(centerPpm = 7.20, widthPpm = 0.014, height = 0.65f))
        peakComponents.add(PeakComponent(centerPpm = 7.24, widthPpm = 0.014, height = 0.58f))
        peakComponents.add(PeakComponent(centerPpm = 7.29, widthPpm = 0.014, height = 0.72f))

        // Render the NMR spectral line
        val spectrumPath = Path()
        var isFirst = true
        val steps = 1400

        for (i in 0..steps) {
            val fraction = i / steps.toFloat()
            val x = paddingLeft + fraction * plotWidth
            val ppm = startPpm - fraction * (startPpm - endPpm)

            // Baseline relative height ~ 0.02 with slight noise
            var signal = 0.015f

            for (c in peakComponents) {
                val delta = (ppm - c.centerPpm) / c.widthPpm
                val lorentzian = 1f / (1f + (delta * delta).toFloat())
                signal += c.height * lorentzian
            }

            signal = signal.coerceIn(0.005f, 0.98f)
            val y = baselineY - (signal * plotHeight * 0.90f)

            if (isFirst) {
                spectrumPath.moveTo(x, y)
                isFirst = false
            } else {
                spectrumPath.lineTo(x, y)
            }
        }

        // Draw Spectrum Curve (Deep Royal Blue / Indigo)
        val curvePaint = Paint().apply {
            color = Color.rgb(20, 45, 115)
            style = Paint.Style.STROKE
            strokeWidth = 2.4f
            isAntiAlias = true
        }
        canvas.drawPath(spectrumPath, curvePaint)

        return bitmap
    }
}
