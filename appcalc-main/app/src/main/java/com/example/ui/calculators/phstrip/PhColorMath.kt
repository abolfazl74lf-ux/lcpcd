package com.example.ui.calculators.phstrip

import android.graphics.Bitmap
import android.graphics.Rect
import androidx.annotation.ColorInt
import androidx.core.graphics.ColorUtils
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Mathematical and color processing utilities for pH strip indicator analysis.
 */
object PhColorMath {

    /**
     * Converts sRGB color components into CIELAB color coordinates [L*, a*, b*].
     * Equivalent to Python's cv2.cvtColor(px, cv2.COLOR_BGR2Lab).
     *
     * L* in range [0.0, 100.0]
     * a* in range [-128.0, 127.0]
     * b* in range [-128.0, 127.0]
     */
    fun rgbToLab(r: Int, g: Int, b: Int): DoubleArray {
        val outLab = DoubleArray(3)
        ColorUtils.RGBToLAB(
            r.coerceIn(0, 255),
            g.coerceIn(0, 255),
            b.coerceIn(0, 255),
            outLab
        )
        return outLab
    }

    /**
     * Converts an Android packed ARGB ColorInt into CIELAB coordinates.
     */
    fun colorToLab(@ColorInt color: Int): DoubleArray {
        val outLab = DoubleArray(3)
        ColorUtils.colorToLAB(color, outLab)
        return outLab
    }

    /**
     * Computes the Euclidean color distance (ΔE) between two CIELAB color vectors.
     * Equivalent to color_dist(a, b) in Python:
     * sqrt(sum((x - y) ** 2 for x, y in zip(a, b)))
     */
    fun colorDist(a: DoubleArray, b: DoubleArray): Double {
        val dl = a[0] - b[0]
        val da = a[1] - b[1]
        val db = a[2] - b[2]
        return sqrt(dl * dl + da * da + db * db)
    }

    /**
     * Extracts the average RGB color from the specified Region of Interest (ROI) in an Android Bitmap.
     * Equivalent to Python's NumPy operation: reg.mean(axis=(0, 1)).
     *
     * @param bitmap The source image bitmap
     * @param rect The bounding rectangle of the ROI
     * @return RgbColor with average (R, G, B), or null if the ROI is empty/out-of-bounds
     */
    fun extractAverageRgb(bitmap: Bitmap, rect: Rect): RgbColor? {
        val left = rect.left.coerceIn(0, bitmap.width)
        val right = rect.right.coerceIn(0, bitmap.width)
        val top = rect.top.coerceIn(0, bitmap.height)
        val bottom = rect.bottom.coerceIn(0, bitmap.height)

        val roiWidth = right - left
        val roiHeight = bottom - top

        if (roiWidth <= 0 || roiHeight <= 0) {
            return null
        }

        val totalPixels = roiWidth * roiHeight
        val pixels = IntArray(totalPixels)
        bitmap.getPixels(pixels, 0, roiWidth, left, top, roiWidth, roiHeight)

        var sumR = 0L
        var sumG = 0L
        var sumB = 0L

        for (pixel in pixels) {
            sumR += (pixel shr 16) and 0xFF
            sumG += (pixel shr 8) and 0xFF
            sumB += pixel and 0xFF
        }

        val avgR = (sumR.toDouble() / totalPixels).roundToInt().coerceIn(0, 255)
        val avgG = (sumG.toDouble() / totalPixels).roundToInt().coerceIn(0, 255)
        val avgB = (sumB.toDouble() / totalPixels).roundToInt().coerceIn(0, 255)

        return RgbColor(r = avgR, g = avgG, b = avgB)
    }
}
