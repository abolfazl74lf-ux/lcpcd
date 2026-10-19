package com.example.ui.calculators.raman

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import kotlin.math.sin

/**
 * Generates an authentic synthetic Raman spectrum chart (e.g., Graphene / Carbon Nanotube or Polystyrene model)
 * with Raman shift axis (0 to 3500 cm⁻¹), intensity grid lines, and positive Raman emission scattering peaks.
 */
object RamanSampleSpectrumGenerator {

    private data class Peak(val center: Float, val width: Float, val height: Float)

    fun generateSampleSpectrumBitmap(width: Int = 1200, height: Int = 675): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Clean lab background
        canvas.drawColor(Color.WHITE)

        val paddingLeft = width * 0.08f
        val paddingRight = width * 0.05f
        val paddingTop = height * 0.08f
        val paddingBottom = height * 0.14f

        val plotWidth = width - paddingLeft - paddingRight
        val plotHeight = height - paddingTop - paddingBottom

        // Grid Paints
        val gridPaint = Paint().apply {
            color = Color.rgb(235, 238, 245)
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

        val smallTextPaint = Paint().apply {
            color = Color.rgb(100, 110, 125)
            textSize = 18f
            isAntiAlias = true
        }

        // Horizontal Intensity Grid Lines (0% to 100% Relative Intensity)
        val numYDivisions = 5
        for (i in 0..numYDivisions) {
            val fraction = i / numYDivisions.toFloat()
            val y = paddingTop + plotHeight * (1f - fraction)
            canvas.drawLine(paddingLeft, y, paddingLeft + plotWidth, y, gridPaint)
            val pctLabel = "${(fraction * 100).toInt()}%"
            canvas.drawText(pctLabel, 10f, y + 7f, smallTextPaint)
        }

        // Vertical Wavenumber Grid Lines (0 to 3500 cm⁻¹)
        // 0 cm⁻¹ at left, 3500 cm⁻¹ at right (or traditional Raman display)
        val minWn = 0f
        val maxWn = 3500f
        val tickInterval = 500f
        var currentTick = minWn
        while (currentTick <= maxWn) {
            val fraction = (currentTick - minWn) / (maxWn - minWn)
            val x = paddingLeft + fraction * plotWidth
            canvas.drawLine(x, paddingTop, x, paddingTop + plotHeight, gridPaint)
            canvas.drawLine(x, paddingTop + plotHeight, x, paddingTop + plotHeight + 10f, axisPaint)

            val label = currentTick.toInt().toString()
            val textW = textPaint.measureText(label)
            canvas.drawText(label, x - textW / 2f, paddingTop + plotHeight + 35f, textPaint)
            currentTick += tickInterval
        }

        // Axis Titles
        val xTitle = "Raman Shift (cm⁻¹)"
        canvas.drawText(xTitle, paddingLeft + plotWidth / 2f - textPaint.measureText(xTitle) / 2f, height - 15f, textPaint)

        // Border Box around chart
        canvas.drawRect(paddingLeft, paddingTop, paddingLeft + plotWidth, paddingTop + plotHeight, axisPaint.apply {
            style = Paint.Style.STROKE
        })

        // Raman peaks (Emission peaks rising up from baseline):
        // Prominent features modeled:
        // Phenylalanine / Phenyl ring: 1000 cm⁻¹
        // Polystyrene / Carbon backbone C-C: 1050 cm⁻¹
        // Amide I / Alkene C=C: 1600 cm⁻¹
        // Nitrile C≡N or Alkyne: 2220 cm⁻¹
        // Aliphatic C-H stretch: 2920 cm⁻¹
        val peaks = listOf(
            Peak(center = 1002f, width = 14f, height = 0.88f), // Sharp Phenyl breathing
            Peak(center = 1030f, width = 20f, height = 0.35f),
            Peak(center = 1445f, width = 24f, height = 0.42f), // CH2 deformation
            Peak(center = 1602f, width = 18f, height = 0.78f), // Aromatic C=C
            Peak(center = 2920f, width = 35f, height = 0.82f), // C-H stretch
            Peak(center = 3054f, width = 25f, height = 0.50f)  // Aromatic C-H
        )

        val spectrumPath = Path()
        var isFirst = true

        val steps = 900
        for (i in 0..steps) {
            val fraction = i / steps.toFloat()
            val x = paddingLeft + fraction * plotWidth
            val wn = minWn + fraction * (maxWn - minWn)

            // Baseline relative intensity ~ 8% with minor background fluorescence curve
            var intensity = 0.08f + 0.04f * sin(fraction * 3.1415f)

            // Add Raman emission peaks (Lorentzian profiles)
            for (p in peaks) {
                val delta = (wn - p.center) / p.width
                val lorentzian = 1f / (1f + delta * delta)
                intensity += p.height * lorentzian
            }

            intensity = intensity.coerceIn(0.02f, 0.98f)
            val y = paddingTop + plotHeight * (1f - intensity)

            if (isFirst) {
                spectrumPath.moveTo(x, y)
                isFirst = false
            } else {
                spectrumPath.lineTo(x, y)
            }
        }

        // Draw Raman Spectrum Trace (Vibrant Violet / Indigo)
        val curvePaint = Paint().apply {
            color = Color.rgb(103, 80, 164) // Primary Purple / Raman Violet
            style = Paint.Style.STROKE
            strokeWidth = 2.8f
            isAntiAlias = true
        }
        canvas.drawPath(spectrumPath, curvePaint)

        return bitmap
    }
}
