package com.example.ui.calculators.nmr

import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round

/**
 * High-precision calibration engine for 1H-NMR spectrum axes.
 * Handles left-to-right descending ppm scales (downfield to upfield TMS)
 * with 2 decimal place precision (0.01 ppm).
 */
object NmrCalibrationEngine {

    private const val EPSILON = 1e-6f

    fun calculatePpm(normalizedX: Float, calibration: NmrCalibrationAxis): Double {
        val clampedX = normalizedX.coerceIn(0f, 1f)
        val mid = calibration.midAnchor

        return if (mid != null) {
            calculatePpmThreePoint(clampedX, calibration.startAnchor, mid, calibration.endAnchor)
        } else {
            calculatePpmTwoPoint(clampedX, calibration.startAnchor, calibration.endAnchor)
        }
    }

    fun calculateNormalizedX(ppm: Double, calibration: NmrCalibrationAxis): Float {
        val mid = calibration.midAnchor

        return if (mid != null) {
            calculateNormalizedXThreePoint(ppm, calibration.startAnchor, mid, calibration.endAnchor)
        } else {
            calculateNormalizedXTwoPoint(ppm, calibration.startAnchor, calibration.endAnchor)
        }
    }

    fun createPeak(
        normalizedX: Float,
        calibration: NmrCalibrationAxis,
        multiplicity: Multiplicity = Multiplicity.SINGLET,
        isSelected: Boolean = true
    ): NmrPeak {
        val clampedX = normalizedX.coerceIn(0f, 1f)
        val ppm = calculatePpm(clampedX, calibration)
        return NmrPeak(
            id = UUID.randomUUID().toString(),
            ppm = ppm,
            multiplicity = multiplicity,
            normalizedX = clampedX,
            isSelected = isSelected
        )
    }

    fun updatePeakPosition(
        peak: NmrPeak,
        newNormalizedX: Float,
        calibration: NmrCalibrationAxis
    ): NmrPeak {
        val clampedX = newNormalizedX.coerceIn(0f, 1f)
        val ppm = calculatePpm(clampedX, calibration)
        return peak.copy(normalizedX = clampedX, ppm = ppm)
    }

    fun updatePeakPpm(
        peak: NmrPeak,
        calibration: NmrCalibrationAxis
    ): NmrPeak {
        val ppm = calculatePpm(peak.normalizedX, calibration)
        return peak.copy(ppm = ppm)
    }

    // --- Private Calculation Helpers ---

    private fun calculatePpmTwoPoint(
        clampedX: Float,
        start: NmrCalibrationAnchor,
        end: NmrCalibrationAnchor
    ): Double {
        val xDiff = end.normalizedX - start.normalizedX
        if (abs(xDiff) < EPSILON) {
            return roundToTwoDecimals(start.ppm)
        }

        val t = ((clampedX - start.normalizedX) / xDiff).toDouble()
        val rawPpm = start.ppm + t * (end.ppm - start.ppm)

        val minP = min(start.ppm, end.ppm)
        val maxP = max(start.ppm, end.ppm)
        return roundToTwoDecimals(rawPpm.coerceIn(minP, maxP))
    }

    private fun calculatePpmThreePoint(
        clampedX: Float,
        start: NmrCalibrationAnchor,
        mid: NmrCalibrationAnchor,
        end: NmrCalibrationAnchor
    ): Double {
        val inFirstSegment = clampedX <= mid.normalizedX

        return if (inFirstSegment) {
            val xDiff = mid.normalizedX - start.normalizedX
            if (abs(xDiff) < EPSILON) return roundToTwoDecimals(start.ppm)

            val t = ((clampedX - start.normalizedX) / xDiff).toDouble()
            val rawP = start.ppm + t * (mid.ppm - start.ppm)
            val minP = min(start.ppm, mid.ppm)
            val maxP = max(start.ppm, mid.ppm)
            roundToTwoDecimals(rawP.coerceIn(minP, maxP))
        } else {
            val xDiff = end.normalizedX - mid.normalizedX
            if (abs(xDiff) < EPSILON) return roundToTwoDecimals(mid.ppm)

            val t = ((clampedX - mid.normalizedX) / xDiff).toDouble()
            val rawP = mid.ppm + t * (end.ppm - mid.ppm)
            val minP = min(mid.ppm, end.ppm)
            val maxP = max(mid.ppm, end.ppm)
            roundToTwoDecimals(rawP.coerceIn(minP, maxP))
        }
    }

    private fun calculateNormalizedXTwoPoint(
        ppm: Double,
        start: NmrCalibrationAnchor,
        end: NmrCalibrationAnchor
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
        start: NmrCalibrationAnchor,
        mid: NmrCalibrationAnchor,
        end: NmrCalibrationAnchor
    ): Float {
        val minP = min(min(start.ppm, mid.ppm), end.ppm)
        val maxP = max(max(start.ppm, mid.ppm), end.ppm)
        val clampedP = ppm.coerceIn(minP, maxP)

        // For standard NMR, ppm is descending: start.ppm > mid.ppm > end.ppm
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

    fun roundToTwoDecimals(value: Double): Double {
        return round(value * 100.0) / 100.0
    }
}
