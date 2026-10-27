package com.example.ui.calculators.phstrip

import android.graphics.Bitmap
import android.graphics.Rect
import androidx.annotation.ColorInt
import kotlin.math.round

/**
 * Core business logic for multi-pad pH strip colorimetric analysis.
 *
 * Implements CIELAB total Euclidean color distance (ΔE) and Strict Adjacent Neighbor
 * Interpolation (Bounded k=2 Inverse Distance Weighting) to prevent color-space aliasing
 * across non-adjacent pH levels.
 */
class PhAnalyzerEngine(
    val numRows: Int = 4
) {
    private val _references = mutableListOf<PhReference>()
    val references: List<PhReference> get() = _references.toList()

    /**
     * Adds a reference calibration point for a known pH value.
     *
     * @param ph Known pH value (e.g. 1.0, 7.0)
     * @param rowRgbList List of row colors (one RGB color per row/pad)
     */
    fun addReference(ph: Double, rowRgbList: List<RgbColor>) {
        val labList = rowRgbList.map { it.toLab() }
        // Replace existing reference with same pH if present, otherwise append
        _references.removeAll { it.phValue == ph }
        _references.add(PhReference(phValue = ph, rowColorsLab = labList))
        _references.sortBy { it.phValue }
    }

    /**
     * Adds a reference calibration point from packed ColorInt values.
     */
    fun addReferenceFromInts(ph: Double, @ColorInt rowColors: List<Int>) {
        addReference(ph, rowColors.map { RgbColor.fromColorInt(it) })
    }

    /**
     * Clears all stored calibration references.
     */
    fun clearReferences() {
        _references.clear()
    }

    /**
     * Sets the complete list of references.
     */
    fun setReferences(refs: List<PhReference>) {
        _references.clear()
        _references.addAll(refs)
        _references.sortBy { it.phValue }
    }

    /**
     * Predicts the pH value for a given list of sample strip pad colors using
     * Strict Adjacent Neighbor Interpolation (Bounded k=2 IDW):
     *
     * 1. Calculate Distances:
     *    - Converts all RGB values to CIELAB color space for perceptual accuracy.
     *    - Calculates the total Euclidean distance (ΔE) across all 4 pads between the
     *      Sample and EVERY Calibration Point in the active profile.
     * 2. Find Absolute Closest Match (Ref1):
     *    - Sorts the calibration points by ΔE and picks the closest match (Ref1).
     * 3. Find the Closest ADJACENT Match (Ref2):
     *    - Examines ONLY the calibration points strictly adjacent to Ref1 in pH order
     *      (the next lower calibrated pH and the next higher calibrated pH).
     *    - Compares their ΔE values and selects the one with the smaller ΔE (Ref2).
     * 4. Bounded Interpolation (IDW):
     *    - Computes Inverse Distance Weighting strictly between Ref1 and Ref2:
     *      w1 = 1.0 / dist1, w2 = 1.0 / dist2
     *      finalPh = (w1 * Ref1.phValue + w2 * Ref2.phValue) / (w1 + w2)
     *    - If dist1 == 0.0 (perfect match), returns Ref1.phValue directly.
     */
    fun predict(sampleColors: List<RgbColor>, k: Int = 2): PhPredictionResult? {
        if (_references.isEmpty() || sampleColors.isEmpty()) {
            return null
        }

        // 1. Convert sample RGB values to CIELAB and calculate total ΔE across all 4 pads
        val labSamples = sampleColors.map { it.toLab() }
        val sortedRefsByPh = _references.sortedBy { it.phValue }
        val distancesByPhOrder = mutableListOf<DistanceResult>()

        for (ref in sortedRefsByPh) {
            val n = minOf(labSamples.size, ref.rowColorsLab.size)
            if (n == 0) continue

            val totalDeltaE = (0 until n).sumOf { i ->
                PhColorMath.colorDist(labSamples[i], ref.rowColorsLab[i])
            }

            distancesByPhOrder.add(DistanceResult(distance = totalDeltaE, phValue = ref.phValue))
        }

        if (distancesByPhOrder.isEmpty()) {
            return null
        }

        // 2. Sort calibration points by ΔE and pick the absolute closest match (Ref1)
        val sortedByDeltaE = distancesByPhOrder.sortedBy { it.distance }
        val ref1 = sortedByDeltaE.first()
        val dist1 = ref1.distance

        // 3. Find the closest ADJACENT match in pH order (next lower pH and next higher pH)
        val ref1PhIndex = distancesByPhOrder.indexOfFirst { it.phValue == ref1.phValue }
        val lowerAdjacent = if (ref1PhIndex > 0) distancesByPhOrder[ref1PhIndex - 1] else null
        val higherAdjacent = if (ref1PhIndex < distancesByPhOrder.lastIndex) distancesByPhOrder[ref1PhIndex + 1] else null

        val ref2 = listOfNotNull(lowerAdjacent, higherAdjacent).minByOrNull { it.distance }

        // 4. Bounded Interpolation (IDW)
        if (dist1 == 0.0 || dist1 < 1e-9 || ref2 == null) {
            return PhPredictionResult(
                predictedPh = ref1.phValue,
                distances = sortedByDeltaE,
                ref1 = ref1,
                ref2 = ref2,
                weight1 = 1.0,
                weight2 = 0.0
            )
        }

        val dist2 = ref2.distance
        if (dist2 == 0.0 || dist2 < 1e-9) {
            return PhPredictionResult(
                predictedPh = ref2.phValue,
                distances = sortedByDeltaE,
                ref1 = ref1,
                ref2 = ref2,
                weight1 = 0.0,
                weight2 = 1.0
            )
        }

        val w1 = 1.0 / dist1
        val w2 = 1.0 / dist2
        val finalPh = (w1 * ref1.phValue + w2 * ref2.phValue) / (w1 + w2)
        val roundedPh = round(finalPh * 100.0) / 100.0

        val normW1 = w1 / (w1 + w2)
        val normW2 = w2 / (w1 + w2)

        return PhPredictionResult(
            predictedPh = roundedPh,
            distances = sortedByDeltaE,
            ref1 = ref1,
            ref2 = ref2,
            weight1 = normW1,
            weight2 = normW2
        )
    }

    /**
     * Convenience overload for predict using packed ColorInt values.
     */
    fun predictFromInts(@ColorInt sampleColors: List<Int>, k: Int = 2): PhPredictionResult? {
        return predict(sampleColors.map { RgbColor.fromColorInt(it) }, k)
    }

    /**
     * Extracts average RGB colors from the specified ROIs on an Android Bitmap and performs prediction.
     */
    fun predictFromBitmap(bitmap: Bitmap, rois: List<Rect>, k: Int = 2): PhPredictionResult? {
        val sampleColors = rois.mapNotNull { rect ->
            PhColorMath.extractAverageRgb(bitmap, rect)
        }
        if (sampleColors.size < rois.size) {
            return null // One or more ROIs were out of bounds
        }
        return predict(sampleColors, k)
    }
}
