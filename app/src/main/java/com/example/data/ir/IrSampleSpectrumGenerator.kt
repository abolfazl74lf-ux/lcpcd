package com.example.data.ir

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Generates an authentic synthetic FT-IR spectrum image (Acetophenone / Phenyl Ketone model)
 * with grid lines, axis labels, and transmission dips.
 */
object IrSampleSpectrumGenerator {

    fun generateSampleSpectrumBitmap(width: Int = 1200, height: Int = 675): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Background
        canvas.drawColor(Color.WHITE)

        val paddingLeft = width * 0.08f
        val paddingRight = width * 0.05f
        val paddingTop = height * 0.08f
        val paddingBottom = height * 0.14f

        val plotWidth = width - paddingLeft - paddingRight
        val plotHeight = height - paddingTop - paddingBottom

        // Grid Paints
        val gridPaint = Paint().apply {
            color = Color.rgb(230, 235, 242)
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
            textSize = 24f
            isAntiAlias = true
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }

        val smallTextPaint = Paint().apply {
            color = Color.rgb(100, 110, 125)
            textSize = 18f
            isAntiAlias = true
        }

        // Draw Transmittance Grid Lines (0% to 100%)
        for (percent in 0..100 step 20) {
            val y = paddingTop + plotHeight * (1f - (percent / 100f))
            canvas.drawLine(paddingLeft, y, paddingLeft + plotWidth, y, gridPaint)
            val label = "$percent%"
            val textWidth = smallTextPaint.measureText(label)
            canvas.drawText(label, paddingLeft - textWidth - 10f, y + 6f, smallTextPaint)
        }

        // Calibration bounds for sample: 4000 cm⁻¹ (left) to 400 cm⁻¹ (right)
        val startWn = 4000f
        val endWn = 400f
        val wnTicks = listOf(4000, 3500, 3000, 2500, 2000, 1500, 1000, 500, 400)

        for (wn in wnTicks) {
            val t = (startWn - wn) / (startWn - endWn)
            val x = paddingLeft + t * plotWidth
            canvas.drawLine(x, paddingTop, x, paddingTop + plotHeight, gridPaint)
            val label = "$wn"
            val textWidth = smallTextPaint.measureText(label)
            canvas.drawText(label, x - textWidth / 2f, paddingTop + plotHeight + 26f, smallTextPaint)
        }

        // Plot Border
        val borderPaint = Paint().apply {
            color = Color.rgb(180, 190, 205)
            style = Paint.Style.STROKE
            strokeWidth = 2f
            isAntiAlias = true
        }
        canvas.drawRect(paddingLeft, paddingTop, paddingLeft + plotWidth, paddingTop + plotHeight, borderPaint)

        // Axis Titles
        val titleText = "Wavenumber (cm⁻¹)"
        val titleWidth = textPaint.measureText(titleText)
        canvas.drawText(titleText, paddingLeft + (plotWidth - titleWidth) / 2f, height - 16f, textPaint)

        val headerText = "Sample FTIR Spectrum: Acetophenone (Liquid Film)"
        canvas.drawText(headerText, paddingLeft + 12f, paddingTop - 16f, textPaint)

        // Generate Transmission Curve (Lorentzian/Gaussian peak model)
        // Acetophenone peaks:
        // ~3060 cm⁻¹ (Ar-H stretch)
        // ~2965 cm⁻¹ & 2925 cm⁻¹ (Aliphatic C-H)
        // ~1685 cm⁻¹ (Conjugated Ketone C=O, very deep)
        // ~1598 cm⁻¹ & 1582 cm⁻¹ (Aromatic C=C)
        // ~1449 cm⁻¹ (CH₃ bend / Ar)
        // ~1360 cm⁻¹ (Acetyl CH₃ bend)
        // ~1265 cm⁻¹ (C-C(=O)-C stretch)
        // ~760 cm⁻¹ & ~690 cm⁻¹ (Mono-substituted benzene out-of-plane)
        data class Peak(val center: Float, val width: Float, val depth: Float)

        val peaks = listOf(
            Peak(center = 3060f, width = 35f, depth = 0.35f),
            Peak(center = 2965f, width = 28f, depth = 0.30f),
            Peak(center = 2925f, width = 25f, depth = 0.28f),
            Peak(center = 1685f, width = 22f, depth = 0.82f), // Carbonyl
            Peak(center = 1598f, width = 16f, depth = 0.55f),
            Peak(center = 1582f, width = 16f, depth = 0.45f),
            Peak(center = 1449f, width = 18f, depth = 0.40f),
            Peak(center = 1360f, width = 20f, depth = 0.60f),
            Peak(center = 1265f, width = 24f, depth = 0.70f),
            Peak(center = 760f, width = 18f, depth = 0.75f),
            Peak(center = 690f, width = 18f, depth = 0.72f)
        )

        val spectrumPath = Path()
        var isFirst = true

        val steps = 800
        for (i in 0..steps) {
            val fraction = i / steps.toFloat()
            val x = paddingLeft + fraction * plotWidth
            val wn = startWn - fraction * (startWn - endWn)

            // Baseline transmission ~96% with slight tilt & small ripple
            var transmission = 0.96f - 0.04f * fraction + 0.005f * sin(fraction * 40f)

            // Calculate peak dips
            for (p in peaks) {
                val delta = (wn - p.center) / p.width
                val lorentzian = 1f / (1f + delta * delta)
                transmission -= p.depth * lorentzian
            }

            transmission = transmission.coerceIn(0.04f, 0.99f)
            val y = paddingTop + plotHeight * (1f - transmission)

            if (isFirst) {
                spectrumPath.moveTo(x, y)
                isFirst = false
            } else {
                spectrumPath.lineTo(x, y)
            }
        }

        // Draw Spectrum Stroke
        val curvePaint = Paint().apply {
            color = Color.rgb(20, 35, 90) // Deep Navy
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            isAntiAlias = true
        }
        canvas.drawPath(spectrumPath, curvePaint)

        return bitmap
    }
}
