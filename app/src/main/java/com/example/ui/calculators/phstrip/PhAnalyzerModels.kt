package com.example.ui.calculators.phstrip

import androidx.annotation.ColorInt
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

/**
 * Profile-based data model representing a single pH calibration point with 4 pad colors.
 */
data class CalibrationPoint(
    val phValue: Float,
    val r0: Color,
    val r1: Color,
    val r2: Color,
    val r3: Color
) {
    fun toRgbColors(): List<RgbColor> = listOf(
        RgbColor.fromColorInt(r0.toArgb()),
        RgbColor.fromColorInt(r1.toArgb()),
        RgbColor.fromColorInt(r2.toArgb()),
        RgbColor.fromColorInt(r3.toArgb())
    )
}

/**
 * Profile-based data model holding a strip brand/configuration, its dynamic N-point
 * calibration references, and saved sample pH measurements.
 */
data class PhStripProfile(
    val id: String,
    var name: String,
    val calibrationPoints: MutableList<CalibrationPoint>,
    val savedMeasurements: MutableList<Float>
)

/**
 * Stores the CIELAB color calibration data for a specific pH value across multiple strip rows (typically 4 rows).
 *
 * @param phValue The known pH reference value (e.g., 4.0, 7.0)
 * @param rowColorsLab The list of CIELAB color coordinates [L*, a*, b*] for each row/pad on the strip.
 */
data class PhReference(
    val phValue: Double,
    val rowColorsLab: List<DoubleArray>
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as PhReference
        if (phValue != other.phValue) return false
        if (rowColorsLab.size != other.rowColorsLab.size) return false
        for (i in rowColorsLab.indices) {
            if (!rowColorsLab[i].contentEquals(other.rowColorsLab[i])) return false
        }
        return true
    }

    override fun hashCode(): Int {
        var result = phValue.hashCode()
        for (lab in rowColorsLab) {
            result = 31 * result + lab.contentHashCode()
        }
        return result
    }
}

/**
 * Represents an RGB color with components in range [0, 255].
 */
data class RgbColor(
    val r: Int,
    val g: Int,
    val b: Int
) {
    @ColorInt
    fun toColorInt(): Int = android.graphics.Color.rgb(
        r.coerceIn(0, 255),
        g.coerceIn(0, 255),
        b.coerceIn(0, 255)
    )

    fun toComposeColor(): Color = Color(
        red = r.coerceIn(0, 255),
        green = g.coerceIn(0, 255),
        blue = b.coerceIn(0, 255)
    )

    fun toLab(): DoubleArray = PhColorMath.rgbToLab(r, g, b)

    companion object {
        fun fromColorInt(@ColorInt color: Int): RgbColor {
            return RgbColor(
                r = (color shr 16) and 0xFF,
                g = (color shr 8) and 0xFF,
                b = color and 0xFF
            )
        }
    }
}

/**
 * Result entry of Euclidean color distance (ΔE) to a reference pH.
 */
data class DistanceResult(
    val distance: Double,
    val phValue: Double
) : Comparable<DistanceResult> {
    override fun compareTo(other: DistanceResult): Int = distance.compareTo(other.distance)
}

/**
 * Result of the Strict Adjacent Neighbor Interpolation (Bounded k=2 IDW) pH prediction algorithm.
 */
data class PhPredictionResult(
    val predictedPh: Double,
    val distances: List<DistanceResult>,
    val ref1: DistanceResult? = distances.firstOrNull(),
    val ref2: DistanceResult? = distances.getOrNull(1),
    val weight1: Double = 1.0,
    val weight2: Double = 0.0
)

