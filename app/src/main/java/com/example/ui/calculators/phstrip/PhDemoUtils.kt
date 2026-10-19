package com.example.ui.calculators.phstrip

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF

/**
 * Utilities for generating realistic synthetic test strip and calibration card bitmaps for immediate demonstration and testing.
 */
object PhDemoUtils {

    /**
     * Standard reference colors per row for pH values from 0.0 to 14.0.
     * Rows represent:
     * 0: Orange-Red / Methyl Red pad
     * 1: Greenish / Bromothymol pad
     * 2: Blue-Green pad
     * 3: Violet-Pink pad
     */
    val UNIVERSAL_PRESETS: Map<Double, List<RgbColor>> = mapOf(
        0.0 to listOf(RgbColor(210, 45, 45), RgbColor(230, 120, 40), RgbColor(235, 190, 50), RgbColor(140, 180, 70)),
        1.0 to listOf(RgbColor(215, 55, 40), RgbColor(235, 130, 45), RgbColor(240, 200, 55), RgbColor(135, 185, 75)),
        2.0 to listOf(RgbColor(225, 70, 40), RgbColor(240, 145, 50), RgbColor(245, 210, 60), RgbColor(130, 190, 80)),
        3.0 to listOf(RgbColor(230, 90, 45), RgbColor(245, 160, 55), RgbColor(245, 215, 65), RgbColor(120, 190, 85)),
        4.0 to listOf(RgbColor(235, 115, 50), RgbColor(245, 175, 60), RgbColor(240, 220, 70), RgbColor(110, 190, 95)),
        5.0 to listOf(RgbColor(240, 140, 55), RgbColor(245, 190, 65), RgbColor(230, 220, 75), RgbColor(95, 185, 105)),
        6.0 to listOf(RgbColor(235, 165, 60), RgbColor(240, 205, 70), RgbColor(215, 215, 85), RgbColor(80, 180, 115)),
        7.0 to listOf(RgbColor(220, 185, 65), RgbColor(225, 210, 80), RgbColor(190, 205, 100), RgbColor(65, 170, 125)),
        8.0 to listOf(RgbColor(195, 195, 70), RgbColor(200, 210, 95), RgbColor(160, 195, 120), RgbColor(55, 155, 135)),
        9.0 to listOf(RgbColor(165, 195, 80), RgbColor(170, 205, 115), RgbColor(130, 180, 140), RgbColor(50, 140, 145)),
        10.0 to listOf(RgbColor(135, 190, 100), RgbColor(135, 195, 140), RgbColor(105, 165, 160), RgbColor(50, 120, 150)),
        11.0 to listOf(RgbColor(105, 180, 120), RgbColor(105, 180, 165), RgbColor(85, 145, 170), RgbColor(55, 100, 155)),
        12.0 to listOf(RgbColor(85, 165, 145), RgbColor(85, 160, 185), RgbColor(75, 125, 175), RgbColor(65, 80, 155)),
        13.0 to listOf(RgbColor(75, 145, 165), RgbColor(75, 135, 195), RgbColor(70, 105, 175), RgbColor(80, 65, 155)),
        14.0 to listOf(RgbColor(70, 125, 180), RgbColor(70, 115, 200), RgbColor(70, 85, 170), RgbColor(95, 50, 150))
    )

    /**
     * Interpolates RGB row colors for any intermediate pH value (e.g. pH 7.4).
     */
    fun getColorsForPh(ph: Double): List<RgbColor> {
        val clampedPh = ph.coerceIn(0.0, 14.0)
        val floorPh = kotlin.math.floor(clampedPh)
        val ceilPh = kotlin.math.ceil(clampedPh)

        val colorsFloor = UNIVERSAL_PRESETS[floorPh] ?: UNIVERSAL_PRESETS[7.0]!!
        val colorsCeil = UNIVERSAL_PRESETS[ceilPh] ?: UNIVERSAL_PRESETS[7.0]!!

        if (floorPh == ceilPh) return colorsFloor

        val fraction = (clampedPh - floorPh)
        return (0 until 4).map { i ->
            val c1 = colorsFloor[i]
            val c2 = colorsCeil[i]
            RgbColor(
                r = (c1.r + fraction * (c2.r - c1.r)).toInt().coerceIn(0, 255),
                g = (c1.g + fraction * (c2.g - c1.g)).toInt().coerceIn(0, 255),
                b = (c1.b + fraction * (c2.b - c1.b)).toInt().coerceIn(0, 255)
            )
        }
    }

    /**
     * Generates a realistic synthetic bitmap of a 4-pad pH indicator test strip dipped in a solution of target pH.
     */
    fun createDemoStripBitmap(targetPh: Double = 7.2): Bitmap {
        val width = 480
        val height = 800
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Clean neutral lab bench background
        canvas.drawColor(Color.rgb(240, 242, 245))

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Bench shadow
        paint.color = Color.argb(30, 0, 0, 0)
        val shadowRect = RectF(164f, 74f, 324f, 734f)
        canvas.drawRoundRect(shadowRect, 16f, 16f, paint)

        // White plastic strip stick
        paint.color = Color.rgb(252, 252, 254)
        val stickRect = RectF(160f, 70f, 320f, 730f)
        canvas.drawRoundRect(stickRect, 14f, 14f, paint)

        // Subtle plastic border
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        paint.color = Color.rgb(215, 218, 224)
        canvas.drawRoundRect(stickRect, 14f, 14f, paint)

        // Draw 4 indicator reagent pads
        val padColors = getColorsForPh(targetPh)
        val padWidth = 110f
        val padHeight = 85f
        val padLeft = 185f
        val startY = 110f
        val spacingY = 115f

        paint.style = Paint.Style.FILL

        for (i in 0 until 4) {
            val top = startY + i * spacingY
            val bottom = top + padHeight
            val right = padLeft + padWidth
            val padRect = RectF(padLeft, top, right, bottom)

            // Pad shadow
            paint.color = Color.argb(40, 0, 0, 0)
            canvas.drawRoundRect(RectF(padLeft + 1, top + 2, right + 1, bottom + 2), 6f, 6f, paint)

            // Reagent pad color
            val c = padColors[i]
            paint.color = Color.rgb(c.r, c.g, c.b)
            canvas.drawRoundRect(padRect, 6f, 6f, paint)

            // Pad subtle border
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.5f
            paint.color = Color.argb(50, 0, 0, 0)
            canvas.drawRoundRect(padRect, 6f, 6f, paint)
            paint.style = Paint.Style.FILL
        }

        // Label at bottom of stick
        paint.color = Color.rgb(120, 125, 135)
        paint.textSize = 22f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("pH 0-14 UNIVERSAL", 240f, 660f, paint)
        paint.textSize = 18f
        paint.color = Color.rgb(160, 165, 175)
        canvas.drawText("Demo Sample", 240f, 690f, paint)

        return bitmap
    }

    /**
     * Generates a realistic synthetic pH indicator strip color comparison card / chart.
     * Shows multiple columns (e.g. pH 1, 4, 7, 10, 14) with 4 reference indicator pads per column,
     * allowing immediate testing of the interactive ROI calibration editor.
     */
    fun createDemoCalibrationChartBitmap(): Bitmap {
        val width = 960
        val height = 640
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Card background (clean lab reference card)
        canvas.drawColor(Color.rgb(250, 250, 252))

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Card header banner
        paint.color = Color.rgb(45, 55, 72)
        canvas.drawRect(0f, 0f, width.toFloat(), 90f, paint)

        paint.color = Color.WHITE
        paint.textSize = 28f
        paint.isFakeBoldText = true
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("UNIVERSAL pH INDICATOR COLOR REFERENCE CARD", (width / 2).toFloat(), 55f, paint)

        // Key pH columns to render on the chart
        val phValues = listOf(1.0, 4.0, 7.0, 10.0, 14.0)
        val numCols = phValues.size
        val colWidth = 140f
        val startX = 60f
        val colSpacing = 180f
        val startY = 170f
        val padHeight = 80f
        val padSpacing = 95f

        // Row names on the left margin
        paint.color = Color.rgb(100, 110, 125)
        paint.textSize = 18f
        paint.textAlign = Paint.Align.LEFT
        paint.isFakeBoldText = true
        val rowLabels = listOf("Row 1 (Red)", "Row 2 (Green)", "Row 3 (Blue)", "Row 4 (Pink)")
        for (r in 0 until 4) {
            val y = startY + r * padSpacing + 48f
            canvas.drawText(rowLabels[r], 20f, y, paint)
        }

        // Draw each pH column
        for (col in 0 until numCols) {
            val ph = phValues[col]
            val left = startX + 110f + col * (colWidth + 20f)
            val centerX = left + colWidth / 2f

            // pH Column Header pill
            paint.color = Color.rgb(230, 235, 245)
            val headerRect = RectF(left + 10f, 105f, left + colWidth - 10f, 145f)
            canvas.drawRoundRect(headerRect, 8f, 8f, paint)

            paint.color = Color.rgb(30, 40, 60)
            paint.textSize = 22f
            paint.textAlign = Paint.Align.CENTER
            paint.isFakeBoldText = true
            canvas.drawText("pH ${ph.toInt()}", centerX, 134f, paint)

            val padColors = UNIVERSAL_PRESETS[ph] ?: UNIVERSAL_PRESETS[7.0]!!

            for (row in 0 until 4) {
                val top = startY + row * padSpacing
                val padRect = RectF(left + 15f, top, left + colWidth - 15f, top + padHeight)

                // Pad shadow
                paint.color = Color.argb(30, 0, 0, 0)
                canvas.drawRoundRect(RectF(padRect.left + 2, padRect.top + 2, padRect.right + 2, padRect.bottom + 2), 6f, 6f, paint)

                // Color swatch
                val c = padColors[row]
                paint.color = Color.rgb(c.r, c.g, c.b)
                canvas.drawRoundRect(padRect, 6f, 6f, paint)

                // Stroke border
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 1.5f
                paint.color = Color.argb(40, 0, 0, 0)
                canvas.drawRoundRect(padRect, 6f, 6f, paint)
                paint.style = Paint.Style.FILL
            }
        }

        // Card footer text
        paint.color = Color.rgb(140, 150, 165)
        paint.textSize = 16f
        paint.textAlign = Paint.Align.CENTER
        paint.isFakeBoldText = false
        canvas.drawText("Standard Reference Chart • Position the ROI target over each pad to calibrate", (width / 2).toFloat(), 610f, paint)

        return bitmap
    }
}
