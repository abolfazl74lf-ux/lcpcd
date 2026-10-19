package com.example.ui.calculators.carbonnmr

import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round

/**
 * High-precision calibration engine for 13C-NMR spectrum axes.
 * Handles left-to-right descending ppm scales (downfield e.g. 220.0 ppm to upfield 0.0 ppm TMS)
 * with 1 decimal place precision (0.1 ppm).
 */
object CarbonNmrCalibrationEngine {

    private const val EPSILON = 1e-6f

    fun calculatePpm(normalizedX: Float, calibration: CarbonNmrCalibrationAxis): Double {
        val clampedX = normalizedX.coerceIn(0f, 1f)
        val mid = calibration.midAnchor

        return if (mid != null) {
            calculatePpmThreePoint(clampedX, calibration.startAnchor, mid, calibration.endAnchor)
        } else {
            calculatePpmTwoPoint(clampedX, calibration.startAnchor, calibration.endAnchor)
        }
    }

    fun calculateNormalizedX(ppm: Double, calibration: CarbonNmrCalibrationAxis): Float {
        val mid = calibration.midAnchor

        return if (mid != null) {
            calculateNormalizedXThreePoint(ppm, calibration.startAnchor, mid, calibration.endAnchor)
        } else {
            calculateNormalizedXTwoPoint(ppm, calibration.startAnchor, calibration.endAnchor)
        }
    }

    fun createPeak(
        normalizedX: Float,
        calibration: CarbonNmrCalibrationAxis,
        carbonType: CarbonType = CarbonType.UNASSIGNED,
        isSelected: Boolean = true
    ): Carbon13Peak {
        val clampedX = normalizedX.coerceIn(0f, 1f)
        val ppm = calculatePpm(clampedX, calibration)
        return Carbon13Peak(
            id = UUID.randomUUID().toString(),
            ppm = ppm,
            carbonType = carbonType,
            normalizedX = clampedX,
            isSelected = isSelected
        )
    }

    fun updatePeakPosition(
        peak: Carbon13Peak,
        newNormalizedX: Float,
        calibration: CarbonNmrCalibrationAxis
    ): Carbon13Peak {
        val clampedX = newNormalizedX.coerceIn(0f, 1f)
        val ppm = calculatePpm(clampedX, calibration)
        return peak.copy(normalizedX = clampedX, ppm = ppm)
    }

    fun updatePeakPpm(
        peak: Carbon13Peak,
        calibration: CarbonNmrCalibrationAxis
    ): Carbon13Peak {
        val ppm = calculatePpm(peak.normalizedX, calibration)
        return peak.copy(ppm = ppm)
    }

    // --- Private Calculation Helpers ---

    private fun calculatePpmTwoPoint(
        clampedX: Float,
        start: CarbonNmrCalibrationAnchor,
        end: CarbonNmrCalibrationAnchor
    ): Double {
        val xDiff = end.normalizedX - start.normalizedX
        if (abs(xDiff) < EPSILON) {
            return roundToOneDecimal(start.ppm)
        }

        val t = ((clampedX - start.normalizedX) / xDiff).toDouble()
        val rawPpm = start.ppm + t * (end.ppm - start.ppm)

        val minP = min(start.ppm, end.ppm)
        val maxP = max(start.ppm, end.ppm)
        return roundToOneDecimal(rawPpm.coerceIn(minP, maxP))
    }

    private fun calculatePpmThreePoint(
        clampedX: Float,
        start: CarbonNmrCalibrationAnchor,
        mid: CarbonNmrCalibrationAnchor,
        end: CarbonNmrCalibrationAnchor
    ): Double {
        val inFirstSegment = clampedX <= mid.normalizedX

        return if (inFirstSegment) {
            val xDiff = mid.normalizedX - start.normalizedX
            if (abs(xDiff) < EPSILON) return roundToOneDecimal(start.ppm)

            val t = ((clampedX - start.normalizedX) / xDiff).toDouble()
            val rawP = start.ppm + t * (mid.ppm - start.ppm)
            val minP = min(start.ppm, mid.ppm)
            val maxP = max(start.ppm, mid.ppm)
            roundToOneDecimal(rawP.coerceIn(minP, maxP))
        } else {
            val xDiff = end.normalizedX - mid.normalizedX
            if (abs(xDiff) < EPSILON) return roundToOneDecimal(mid.ppm)

            val t = ((clampedX - mid.normalizedX) / xDiff).toDouble()
            val rawP = mid.ppm + t * (end.ppm - mid.ppm)
            val minP = min(mid.ppm, end.ppm)
            val maxP = max(mid.ppm, end.ppm)
            roundToOneDecimal(rawP.coerceIn(minP, maxP))
        }
    }

    private fun calculateNormalizedXTwoPoint(
        ppm: Double,
        start: CarbonNmrCalibrationAnchor,
        end: CarbonNmrCalibrationAnchor
    ): Float {
        val minP = min(start.ppm, end.ppm)
        val maxP = max(start.ppm, end.ppm)
        val clampedP = ppm.coerceIn(minP, maxP)

        val pDiff = end.ppm - start.ppm
        if (abs(pDiff) < EPSILON.toDouble()) {
            return start.normalizedX.coerceIn(0f, 1f)
        }

        val s = (clampedP - start.ppm) / pDiff
        val x = start.normalizedX + (s * (end.normalizedX - start.normalizedX)).toFloat()

        val minX = min(start.normalizedX, end.normalizedX)
        val maxX = max(start.normalizedX, end.normalizedX)
        return x.coerceIn(minX, maxX).coerceIn(0f, 1f)
    }

    private fun calculateNormalizedXThreePoint(
        ppm: Double,
        start: CarbonNmrCalibrationAnchor,
        mid: CarbonNmrCalibrationAnchor,
        end: CarbonNmrCalibrationAnchor
    ): Float {
        val minP = min(min(start.ppm, mid.ppm), end.ppm)
        val maxP = max(max(start.ppm, mid.ppm), end.ppm)
        val clampedP = ppm.coerceIn(minP, maxP)

        // For standard NMR, ppm is descending: start.ppm >= end.ppm
        val isDescendingP = start.ppm >= end.ppm

        val inFirstSegment = if (isDescendingP) {
            clampedP >= mid.ppm
        } else {
            clampedP <= mid.ppm
        }

        return if (inFirstSegment) {
            calculateNormalizedXTwoPoint(clampedP, start, mid)
        } else {
            calculateNormalizedXTwoPoint(clampedP, mid, end)
        }
    }

    fun roundToOneDecimal(value: Double): Double {
        return round(value * 10.0) / 10.0
    }
}
