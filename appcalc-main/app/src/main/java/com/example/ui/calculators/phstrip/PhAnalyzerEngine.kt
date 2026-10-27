package com.example.ui.calculators.phstrip

import android.graphics.Bitmap
import android.graphics.Rect
import androidx.annotation.ColorInt
import kotlin.math.round

/**
 * Pure Kotlin translation of the core business logic from Python's PHAnalyzer.
 *
 * Implements CIELAB Euclidean color distance and Weighted K-Nearest Neighbors (k=3)
 * to predict continuous pH values from multi-row indicator strip colors.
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
     * Predicts the pH value for a given list of sample strip row colors.
     *
     * Exact translation of Python's PHAnalyzer.predict(bgr_list, k=3):
     * 1. Converts each row sample color to CIELAB space.
     * 2. For each calibrated pH reference, calculates the average Euclidean distance (ΔE)
     *    across corresponding rows: d = sum(color_dist(sample[i], ref[i])) / n
     * 3. Sorts distances ascending.
     * 4. If exact match (d < 1e-6), returns that pH directly.
     * 5. Takes top k references, computes weights W_i = 1.0 / (d_i^2 + 1e-9).
     * 6. Returns weighted average: predictedPh = sum(W_i * ph_i) / sum(W_i), rounded to 2 decimals.
     *
     * @param sampleColors List of measured sample colors (one per row)
     * @param k Number of nearest neighbors to interpolate (default: 3)
     * @return PhPredictionResult containing predicted pH and sorted list of distances, or null if uncalibrated.
     */
    fun predict(sampleColors: List<RgbColor>, k: Int = 3): PhPredictionResult? {
        if (_references.isEmpty() || sampleColors.isEmpty()) {
            return null
        }

        val labSamples = sampleColors.map { it.toLab() }
        val distList = mutableListOf<DistanceResult>()

        for (ref in _references) {
            val n = minOf(labSamples.size, ref.rowColorsLab.size)
            if (n == 0) continue

            val d = (0 until n).sumOf { i ->
                PhColorMath.colorDist(labSamples[i], ref.rowColorsLab[i])
            } / n

            distList.add(DistanceResult(distance = d, phValue = ref.phValue))
        }

        if (distList.isEmpty()) {
            return null
        }

        distList.sortBy { it.distance }

        // Exact match short-circuit (< 1e-6)
        if (distList[0].distance < 1e-6) {
            return PhPredictionResult(
                predictedPh = distList[0].phValue,
                distances = distList
            )
        }

        val effectiveK = minOf(k, distList.size)
        val topK = distList.take(effectiveK)

        // Calculate weights: W = 1.0 / (d^2 + 1e-9)
        val weights = topK.map { 1.0 / (it.distance * it.distance + 1e-9) }
        val sumW = weights.sum()
        val weightedSumPh = weights.zip(topK).sumOf { (w, item) -> w * item.phValue }

        val calculatedPh = weightedSumPh / sumW
        val roundedPh = round(calculatedPh * 100.0) / 100.0

        return PhPredictionResult(
            predictedPh = roundedPh,
            distances = distList
        )
    }

    /**
     * Convenience overload for predict using packed ColorInt values.
     */
    fun predictFromInts(@ColorInt sampleColors: List<Int>, k: Int = 3): PhPredictionResult? {
        return predict(sampleColors.map { RgbColor.fromColorInt(it) }, k)
    }

    /**
     * Extracts average RGB colors from the specified ROIs on an Android Bitmap and performs prediction.
     */
    fun predictFromBitmap(bitmap: Bitmap, rois: List<Rect>, k: Int = 3): PhPredictionResult? {
        val sampleColors = rois.mapNotNull { rect ->
            PhColorMath.extractAverageRgb(bitmap, rect)
        }
        if (sampleColors.size < rois.size) {
            return null // One or more ROIs were out of bounds
        }
        return predict(sampleColors, k)
    }
}
