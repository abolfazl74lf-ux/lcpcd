package com.example.data.ir

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round

/**
 * Pure computational engine for IR spectroscopy wavenumber axis calibration.
 *
 * Implements:
 * 1. 2-Point Linear calibration (Modern FTIR spectrometers, Left 4000 cm⁻¹ -> Right 400 cm⁻¹).
 * 2. 3-Point Piecewise Linear calibration (Classic split grating charts, e.g. 4000 -> 2000 -> 400 cm⁻¹).
 *
 * Zero Android UI dependencies.
 */
object IrCalibrationEngine {

    private const val EPSILON = 1e-6f

    /**
     * Converts a normalized horizontal image coordinate (0.0 to 1.0) into spectroscopic wavenumber (cm⁻¹).
     * Automatically handles inverted wavenumber direction (higher on left, lower on right)
     * and piecewise linear segments when [IrCalibrationAxis.midAnchor] is configured.
     *
     * Result is clamped to calibrated wavenumber bounds and rounded to 1 decimal place.
     */
    fun calculateWavenumber(normalizedX: Float, calibration: IrCalibrationAxis): Float {
        val start = calibration.startAnchor
        val end = calibration.endAnchor
        val mid = calibration.midAnchor

        val minX = min(start.normalizedX, end.normalizedX)
        val maxX = max(start.normalizedX, end.normalizedX)
        val clampedX = normalizedX.coerceIn(minX, maxX)

        return if (mid == null) {
            calculateWavenumberTwoPoint(clampedX, start, end)
        } else {
            calculateWavenumberThreePoint(clampedX, start, mid, end)
        }
    }

    /**
     * Converts a spectroscopic wavenumber (cm⁻¹) back to normalized horizontal image coordinate (0.0 to 1.0).
     * Clamps within calibrated wavenumber bounds and image bounds [0.0f, 1.0f].
     */
    fun calculateNormalizedX(wavenumber: Float, calibration: IrCalibrationAxis): Float {
        val start = calibration.startAnchor
        val end = calibration.endAnchor
        val mid = calibration.midAnchor

        return if (mid == null) {
            calculateNormalizedXTwoPoint(wavenumber, start, end)
        } else {
            calculateNormalizedXThreePoint(wavenumber, start, mid, end)
        }
    }

    /**
     * Helper to create a new [IrMarker] at [normalizedX] with calculated wavenumber.
     */
    fun createMarker(
        normalizedX: Float,
        calibration: IrCalibrationAxis,
        isSelected: Boolean = false
    ): IrMarker {
        val wn = calculateWavenumber(normalizedX, calibration)
        return IrMarker(
            normalizedX = normalizedX.coerceIn(0f, 1f),
            wavenumber = wn,
            isSelected = isSelected
        )
    }

    /**
     * Updates an existing marker's wavenumber based on its current position and calibration.
     */
    fun updateMarkerWavenumber(marker: IrMarker, calibration: IrCalibrationAxis): IrMarker {
        val wn = calculateWavenumber(marker.normalizedX, calibration)
        return marker.copy(wavenumber = wn)
    }

    /**
     * Updates an existing marker's position and recalculates its wavenumber.
     */
    fun updateMarkerPosition(
        marker: IrMarker,
        newNormalizedX: Float,
        calibration: IrCalibrationAxis
    ): IrMarker {
        val clampedX = newNormalizedX.coerceIn(0f, 1f)
        val wn = calculateWavenumber(clampedX, calibration)
        return marker.copy(normalizedX = clampedX, wavenumber = wn)
    }

    // --- Private Calculation Helpers ---

    private fun calculateWavenumberTwoPoint(
        clampedX: Float,
        start: CalibrationAnchor,
        end: CalibrationAnchor
    ): Float {
        val xDiff = end.normalizedX - start.normalizedX
        if (abs(xDiff) < EPSILON) {
            return roundToOneDecimal(start.wavenumber)
        }

        val t = (clampedX - start.normalizedX) / xDiff
        val rawWavenumber = start.wavenumber + t * (end.wavenumber - start.wavenumber)

        val minW = min(start.wavenumber, end.wavenumber)
        val maxW = max(start.wavenumber, end.wavenumber)
        return roundToOneDecimal(rawWavenumber.coerceIn(minW, maxW))
    }

    private fun calculateWavenumberThreePoint(
        clampedX: Float,
        start: CalibrationAnchor,
        mid: CalibrationAnchor,
        end: CalibrationAnchor
    ): Float {
        val isAscendingX = start.normalizedX <= end.normalizedX

        val inFirstSegment = if (isAscendingX) {
            clampedX <= mid.normalizedX
        } else {
            clampedX >= mid.normalizedX
        }

        return if (inFirstSegment) {
            val xDiff = mid.normalizedX - start.normalizedX
            if (abs(xDiff) < EPSILON) return roundToOneDecimal(start.wavenumber)

            val t = (clampedX - start.normalizedX) / xDiff
            val rawW = start.wavenumber + t * (mid.wavenumber - start.wavenumber)
            val minW = min(start.wavenumber, mid.wavenumber)
            val maxW = max(start.wavenumber, mid.wavenumber)
            roundToOneDecimal(rawW.coerceIn(minW, maxW))
        } else {
            val xDiff = end.normalizedX - mid.normalizedX
            if (abs(xDiff) < EPSILON) return roundToOneDecimal(mid.wavenumber)

            val t = (clampedX - mid.normalizedX) / xDiff
            val rawW = mid.wavenumber + t * (end.wavenumber - mid.wavenumber)
            val minW = min(mid.wavenumber, end.wavenumber)
            val maxW = max(mid.wavenumber, end.wavenumber)
            roundToOneDecimal(rawW.coerceIn(minW, maxW))
        }
    }

    private fun calculateNormalizedXTwoPoint(
        wavenumber: Float,
        start: CalibrationAnchor,
        end: CalibrationAnchor
    ): Float {
        val minW = min(start.wavenumber, end.wavenumber)
        val maxW = max(start.wavenumber, end.wavenumber)
        val clampedW = wavenumber.coerceIn(minW, maxW)

        val wDiff = end.wavenumber - start.wavenumber
        if (abs(wDiff) < EPSILON) {
            return start.normalizedX.coerceIn(0f, 1f)
        }

        val s = (clampedW - start.wavenumber) / wDiff
        val x = start.normalizedX + s * (end.normalizedX - start.normalizedX)

        val minX = min(start.normalizedX, end.normalizedX)
        val maxX = max(start.normalizedX, end.normalizedX)
        return x.coerceIn(minX, maxX).coerceIn(0f, 1f)
    }

    private fun calculateNormalizedXThreePoint(
        wavenumber: Float,
        start: CalibrationAnchor,
        mid: CalibrationAnchor,
        end: CalibrationAnchor
    ): Float {
        val minW = min(min(start.wavenumber, mid.wavenumber), end.wavenumber)
        val maxW = max(max(start.wavenumber, mid.wavenumber), end.wavenumber)
        val clampedW = wavenumber.coerceIn(minW, maxW)

        val seg1MinW = min(start.wavenumber, mid.wavenumber)
        val seg1MaxW = max(start.wavenumber, mid.wavenumber)

        val inFirstSegment = clampedW in seg1MinW..seg1MaxW

        return if (inFirstSegment) {
            val wDiff = mid.wavenumber - start.wavenumber
            if (abs(wDiff) < EPSILON) return start.normalizedX.coerceIn(0f, 1f)

            val s = (clampedW - start.wavenumber) / wDiff
            val x = start.normalizedX + s * (mid.normalizedX - start.normalizedX)
            val minX = min(start.normalizedX, mid.normalizedX)
            val maxX = max(start.normalizedX, mid.normalizedX)
            x.coerceIn(minX, maxX).coerceIn(0f, 1f)
        } else {
            val wDiff = end.wavenumber - mid.wavenumber
            if (abs(wDiff) < EPSILON) return mid.normalizedX.coerceIn(0f, 1f)

            val s = (clampedW - mid.wavenumber) / wDiff
            val x = mid.normalizedX + s * (end.normalizedX - mid.normalizedX)
            val minX = min(mid.normalizedX, end.normalizedX)
            val maxX = max(mid.normalizedX, end.normalizedX)
            x.coerceIn(minX, maxX).coerceIn(0f, 1f)
        }
    }

    private fun roundToOneDecimal(value: Float): Float {
        return round(value * 10f) / 10f
    }
}
