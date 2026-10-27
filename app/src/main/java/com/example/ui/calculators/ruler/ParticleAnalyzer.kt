package com.example.ui.calculators.ruler

import android.graphics.Bitmap
import android.graphics.RectF
import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.MatOfInt
import org.opencv.core.MatOfPoint
import org.opencv.core.Point
import org.opencv.core.Scalar
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Data model representing an individual detected or manually lassoed nanoparticle.
 *
 * @param id Sequential identifier for the particle
 * @param x Centroid X coordinate in bitmap pixel space
 * @param y Centroid Y coordinate in bitmap pixel space
 * @param radiusPx Equivalent radius in bitmap pixels (`Equivalent Diameter / 2`)
 * @param diameterRealWorld Real-world Equivalent Diameter calculated from [pixelsPerUnit] (`2 * sqrt(Area_nm2 / PI)`)
 * @param isManual True if manually drawn via the Freehand Lasso tool or touch-placed by the user
 * @param areaPx Exact contour area in square pixels from `Imgproc.contourArea(contour)`
 * @param contourPoints Ordered irregular polygon outline vertices in bitmap pixel space
 * @param circularity Shape circularity (`4 * PI * Area / Perimeter^2`)
 * @param solidity Shape solidity (`Area / ConvexHullArea`)
 */
data class ParticleRecord(
    val id: Int,
    val x: Float,
    val y: Float,
    val radiusPx: Float,
    val diameterRealWorld: Float,
    val isManual: Boolean = false,
    val areaPx: Float = (PI * radiusPx * radiusPx).toFloat(),
    val contourPoints: List<Offset> = emptyList(),
    val circularity: Float = 1.0f,
    val solidity: Float = 1.0f
)

/**
 * Parameters for the ImageJ-style "Binary -> Fill Holes -> Distance Transform Watershed -> Analyze Particles" pipeline.
 */
data class ParticleDetectionParams(
    val minRadiusPx: Float = 4f,
    val maxRadiusPx: Float = 60f,
    val sensitivity: Float = 0.5f,           // 0.0 (strict/darker) to 1.0 (lenient/lighter)
    val separationFactor: Float = 0.55f,     // Cluster Separation slider (0.1f to 0.9f) for normalized Distance Transform threshold
    val circularityThreshold: Float = 0.35f, // Minimum Circularity filter (4 * PI * Area / Perimeter^2)
    val solidityThreshold: Float = 0.65f,    // Minimum Solidity filter (ContourArea / ConvexHullArea)
    val exclusionZones: List<RectF> = emptyList(), // Exclusion zones (e.g., scale bar / metadata overlays) in bitmap coordinates
    val darknessThreshold: Int? = null,      // Maps to adaptive threshold C offset when adjusted in UI
    val claheClipLimit: Double = 2.0,
    val adaptiveBlockSize: Int = 35,
    val adaptiveC: Double = 12.0
)

/**
 * Summary statistics for a nanoparticle detection session.
 */
data class ParticleAnalysisSummary(
    val particles: List<ParticleRecord>,
    val count: Int,
    val meanDiameter: Float,
    val stdDevDiameter: Float,
    val minDiameter: Float,
    val maxDiameter: Float,
    val unit: String,
    val pixelsPerUnit: Float
)

/**
 * ImageJ-Replicated OpenCV TEM/SEM Nanoparticle Analyzer:
 * 1. Binarize & Fill Holes: Adaptive thresholding + `MORPH_CLOSE` + contour hole-filling to produce solid particle blobs.
 * 2. ImageJ-Style Distance Transform & Local Maxima: `Imgproc.distanceTransform` -> `Core.normalize(0..1)` -> `Imgproc.threshold` tied to the Cluster Separation slider (`0.1f..0.9f`).
 * 3. Connected Components (Labeling): 8-bit `peaks` -> `Imgproc.connectedComponents` -> shift labels by +1 (background = 1) and mark unknown border region (`mask - peaks`) as 0.
 * 4. Watershed Separation: Convert to 3-channel BGR `Mat` (`CV_8UC3`) and run `Imgproc.watershed(colorImage, markers)` (borders become `-1`).
 * 5. Particle Extraction: Extract single-particle masks for each label, run `Imgproc.findContours`, filter by Circularity, Solidity, and Exclusion Zones, and compute calibrated `Area_nm2` and `Diameter_nm`.
 */
object ParticleAnalyzer {

    /**
     * Computes the optimal Otsu reference threshold (0..255) for initial slider calibration.
     */
    fun computeOtsuThreshold(bitmap: Bitmap): Int {
        val width = bitmap.width
        val height = bitmap.height
        val totalPixels = width * height
        if (totalPixels <= 0) return 128

        val pixels = IntArray(totalPixels)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        val histogram = IntArray(256)
        for (i in 0 until totalPixels) {
            val color = pixels[i]
            val r = (color shr 16) and 0xFF
            val g = (color shr 8) and 0xFF
            val b = color and 0xFF
            val lum = (0.299 * r + 0.587 * g + 0.114 * b).toInt().coerceIn(0, 255)
            histogram[lum]++
        }

        var sum = 0.0
        for (i in 0..255) sum += i * histogram[i]

        var sumB = 0.0
        var wB = 0
        var varMax = 0.0
        var tStart = 127
        var tEnd = 127

        for (t in 0..255) {
            wB += histogram[t]
            if (wB == 0) continue
            val wF = totalPixels - wB
            if (wF == 0) break

            sumB += (t * histogram[t]).toDouble()
            val mB = sumB / wB
            val mF = (sum - sumB) / wF

            val varBetween = wB.toDouble() * wF.toDouble() * (mB - mF) * (mB - mF)
            if (varBetween > varMax + 1e-4) {
                varMax = varBetween
                tStart = t
                tEnd = t
            } else if (kotlin.math.abs(varBetween - varMax) <= 1e-4 && varMax > 0.0) {
                tEnd = t
            }
        }
        return if (varMax > 0.0) ((tStart + tEnd) / 2).coerceIn(10, 245) else 128
    }

    /**
     * Generates a synthetic TEM micrograph with clustered/touching nanoparticles,
     * non-spherical/elongated rods, isolated particles, background noise dots, and uneven carbon-grid shading.
     */
    fun generateSampleTemBitmap(width: Int = 600, height: Int = 600): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        val bgPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.rgb(228, 230, 232)
            style = android.graphics.Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Subtle background grain + tiny noise specks (filtered out by morphological opening & area filter)
        val noisePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(65, 65, 65)
            style = android.graphics.Paint.Style.FILL
        }
        val noiseCoords = listOf(
            45f to 60f, 120f to 40f, 520f to 80f, 490f to 220f,
            80f to 420f, 310f to 490f, 540f to 440f, 250f to 65f,
            410f to 130f, 60f to 290f, 550f to 310f, 190f to 510f
        )
        for ((nx, ny) in noiseCoords) {
            canvas.drawCircle(nx, ny, 2.0f, noisePaint)
        }

        // Draw dark TEM nanoparticles (including touching dimers, trimers, and clusters)
        val particlePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.rgb(32, 35, 38)
            style = android.graphics.Paint.Style.FILL
        }
        data class SynthParticle(val x: Float, val y: Float, val r: Float)
        val synthParticles = listOf(
            // Touching dimer 1
            SynthParticle(140f, 150f, 22f),
            SynthParticle(180f, 154f, 21f),
            // Touching trimer cluster
            SynthParticle(350f, 160f, 24f),
            SynthParticle(392f, 165f, 22f),
            SynthParticle(370f, 200f, 20f),
            // Touching 4-particle chain/cluster
            SynthParticle(160f, 320f, 23f),
            SynthParticle(202f, 325f, 22f),
            SynthParticle(242f, 318f, 20f),
            SynthParticle(182f, 360f, 21f),
            // Touching dimer 2
            SynthParticle(420f, 340f, 25f),
            SynthParticle(465f, 348f, 23f),
            // Well-separated single nanoparticles
            SynthParticle(100f, 240f, 19f),
            SynthParticle(280f, 250f, 24f),
            SynthParticle(480f, 190f, 21f),
            SynthParticle(290f, 410f, 22f),
            SynthParticle(120f, 460f, 20f),
            SynthParticle(440f, 450f, 23f)
        )
        for (p in synthParticles) {
            canvas.drawCircle(p.x, p.y, p.r, particlePaint)
        }

        return bitmap
    }

    /**
     * Executes the ImageJ-replicated "Binary -> Fill Holes -> Distance Transform Watershed -> Analyze Particles" pipeline:
     * 1. Binarize & Fill Holes (`adaptiveThreshold` + `MORPH_CLOSE` + contour hole filling)
     * 2. ImageJ-style Distance Transform & Local Maxima (`distanceTransform` -> `Core.normalize(0..1)` -> `threshold(clusterSeparationSliderValue)`)
     * 3. Connected Components Labeling (`peaks` -> 8-bit -> `connectedComponents` -> background = 1, unknown = 0)
     * 4. Watershed Separation (`watershed(colorImage, markers)`, setting boundaries between touching particles to `-1`)
     * 5. Particle Extraction (single-particle mask -> `findContours` -> Circularity, Solidity, and Exclusion Zone filters -> `Area_nm2` & `Diameter_nm`)
     */
    suspend fun autoDetectParticles(
        bitmap: Bitmap,
        pixelsPerUnit: Float,
        params: ParticleDetectionParams = ParticleDetectionParams()
    ): List<ParticleRecord> = withContext(Dispatchers.Default) {
        if (bitmap.width <= 0 || bitmap.height <= 0 || pixelsPerUnit <= 0f) {
            return@withContext emptyList()
        }

        val srcMat = Mat()
        val grayMat = Mat()
        val claheMat = Mat()
        val denoisedMat = Mat()
        val binaryMat = Mat()
        val openedMask = Mat()
        val mask = Mat()
        val dist = Mat()
        val peaks = Mat()
        val peaks8U = Mat()
        val unknown = Mat()
        val markers = Mat()
        val colorImage = Mat()

        try {
            // =========================================================================
            // STEP 1: Binarize & Fill Holes
            // =========================================================================
            Utils.bitmapToMat(bitmap, srcMat)
            Imgproc.cvtColor(srcMat, grayMat, Imgproc.COLOR_RGBA2GRAY)

            val clahe = Imgproc.createCLAHE(
                clipLimit = params.claheClipLimit.coerceIn(1.0, 8.0),
                tileGridSize = Size(8.0, 8.0)
            )
            clahe.apply(grayMat, claheMat)
            Imgproc.bilateralFilter(claheMat, denoisedMat, 9, 75.0, 75.0)

            // Ensure blockSize is odd and large enough to span across nanoparticles
            val dynamicBlock = max(params.adaptiveBlockSize, (params.maxRadiusPx.toInt() * 2) + 1)
            val blockSize = if (dynamicBlock % 2 == 1) dynamicBlock else dynamicBlock + 1

            // Map darknessThreshold / sensitivity to adaptive C offset
            val effectiveC = if (params.darknessThreshold != null) {
                val deltaFromMid = 128 - params.darknessThreshold.coerceIn(10, 245)
                (params.adaptiveC + deltaFromMid * 0.12).coerceIn(4.0, 45.0)
            } else {
                (18.0 - params.sensitivity * 12.0).coerceIn(4.0, 40.0)
            }

            Imgproc.adaptiveThreshold(
                denoisedMat,
                binaryMat,
                255.0,
                Imgproc.ADAPTIVE_THRESH_GAUSSIAN_C,
                Imgproc.THRESH_BINARY_INV,
                blockSize,
                effectiveC
            )

            val kernel = Imgproc.getStructuringElement(Imgproc.MORPH_ELLIPSE, Size(3.0, 3.0))
            // Remove isolated 1-2px background noise specks first
            Imgproc.morphologyEx(binaryMat, openedMask, Imgproc.MORPH_OPEN, kernel, Point(-1.0, -1.0), 1)
            // Morphological closing + contour fill to eliminate internal holes inside particles (solid blobs)
            Imgproc.morphologyEx(openedMask, mask, Imgproc.MORPH_CLOSE, kernel, Point(-1.0, -1.0), 1)

            val holeContours = ArrayList<MatOfPoint>()
            val holeHierarchy = Mat()
            Imgproc.findContours(mask, holeContours, holeHierarchy, Imgproc.RETR_EXTERNAL, Imgproc.CHAIN_APPROX_SIMPLE)
            if (holeContours.isNotEmpty()) {
                Imgproc.drawContours(mask, holeContours, -1, Scalar(255.0), Imgproc.FILLED)
            }
            holeHierarchy.release()

            // =========================================================================
            // STEP 2: ImageJ-style Distance Transform & Local Maxima (The Core Fix)
            // =========================================================================
            Imgproc.distanceTransform(mask, dist, Imgproc.DIST_L2, 5)
            Core.normalize(dist, dist, 0.0, 1.0, Core.NORM_MINMAX)

            val clusterSeparationSliderValue = params.separationFactor.coerceIn(0.1f, 0.9f).toDouble()
            Imgproc.threshold(dist, peaks, clusterSeparationSliderValue, 1.0, Imgproc.THRESH_BINARY)

            // =========================================================================
            // STEP 3: Connected Components (Labeling)
            // =========================================================================
            peaks.convertTo(peaks8U, CvType.CV_8U, 255.0)
            val numLabels = Imgproc.connectedComponents(peaks8U, markers)

            // Unknown region = border/interior of initial mask minus the peaks
            Core.subtract(mask, peaks8U, unknown)

            val rows = markers.rows()
            val cols = markers.cols()
            val markerData = markers.intData
            val unknownData = unknown.byteData
            for (i in 0 until rows * cols) {
                // Add 1 to all labels so sure background is 1
                markerData[i] = markerData[i] + 1
                // Set the unknown region (mask minus peaks) to 0 so Watershed floods it
                if ((unknownData[i].toInt() and 0xFF) == 255) {
                    markerData[i] = 0
                }
            }

            // =========================================================================
            // STEP 4: Watershed Separation
            // =========================================================================
            // Imgproc.watershed requires an 8-bit 3-channel (CV_8UC3) color image
            Imgproc.cvtColor(denoisedMat, colorImage, Imgproc.COLOR_GRAY2BGR)
            Imgproc.watershed(colorImage, markers)

            // =========================================================================
            // STEP 5: Particle Extraction, Shape Filters (Circularity & Solidity) & Exclusion Zones
            // =========================================================================
            val minAreaPx = PI * params.minRadiusPx * params.minRadiusPx
            val maxAreaPx = PI * params.maxRadiusPx * params.maxRadiusPx * 2.5
            val minCircularity = (params.circularityThreshold.coerceIn(0.1f, 0.95f) * 0.65f).toDouble()
            val minSolidity = params.solidityThreshold.coerceIn(0.3f, 0.95f).toDouble()

            val detectedParticles = ArrayList<ParticleRecord>()
            var nextId = 1

            val singleParticleMask = Mat(rows, cols, CvType.CV_8UC1)
            val hierarchy = Mat()
            val contours = ArrayList<MatOfPoint>()
            val hullIndices = MatOfInt()

            // Loop through unique labels in markers (excluding background 1 and watershed borders -1)
            for (label in 2..numLabels) {
                val maskBytes = singleParticleMask.byteData
                var pixelCount = 0
                for (i in 0 until rows * cols) {
                    if (markerData[i] == label) {
                        maskBytes[i] = 255.toByte()
                        pixelCount++
                    } else {
                        maskBytes[i] = 0
                    }
                }
                if (pixelCount < minAreaPx * 0.5) continue

                Imgproc.findContours(
                    singleParticleMask,
                    contours,
                    hierarchy,
                    Imgproc.RETR_EXTERNAL,
                    Imgproc.CHAIN_APPROX_SIMPLE
                )

                val bestContour = contours.maxByOrNull { Imgproc.contourArea(it) } ?: continue
                val contourAreaPx = max(Imgproc.contourArea(bestContour), pixelCount.toDouble())
                if (contourAreaPx < minAreaPx || contourAreaPx > maxAreaPx) continue

                // Equivalent Diameter in Bitmap Pixels: Diameter_px = 2 * sqrt(contourArea / PI)
                val equivalentDiameterPx = (2.0 * sqrt(contourAreaPx / PI)).toFloat()
                val equivalentRadiusPx = equivalentDiameterPx / 2.0f
                if (equivalentRadiusPx < params.minRadiusPx || equivalentRadiusPx > params.maxRadiusPx * 1.4f) {
                    continue
                }

                // Shape-Based Filter 1: Circularity = 4 * PI * Area / Perimeter^2
                val perimeter = Imgproc.arcLength(bestContour, true)
                val circularity = if (perimeter > 0.0) {
                    ((4.0 * PI * contourAreaPx) / (perimeter * perimeter)).coerceIn(0.0, 1.0)
                } else {
                    0.0
                }
                if (circularity < minCircularity) continue

                // Shape-Based Filter 2: Solidity = ContourArea / ConvexHullArea
                Imgproc.convexHull(bestContour, hullIndices)
                val contourPts = bestContour.toList()
                val hullPts = hullIndices.toList().mapNotNull { contourPts.getOrNull(it) }
                val hullArea = if (hullPts.size >= 3) {
                    max(Imgproc.contourArea(MatOfPoint(*hullPts.toTypedArray())), contourAreaPx)
                } else {
                    contourAreaPx
                }
                val solidity = if (hullArea > 0.0) (contourAreaPx / hullArea).coerceIn(0.0, 1.0) else 1.0
                if (solidity < minSolidity) continue

                // Calculate exact contour centroid via spatial moments
                val m = Imgproc.moments(bestContour)
                val cx = if (m.m00 > 1e-3) (m.m10 / m.m00).toFloat() else contourPts.map { it.x }.average().toFloat()
                val cy = if (m.m00 > 1e-3) (m.m01 / m.m00).toFloat() else contourPts.map { it.y }.average().toFloat()

                // Exclusion Zones Filter: Reject particles whose centroid or bounding box falls in an excluded region
                val bbox = Imgproc.boundingRect(bestContour)
                val particleRect = RectF(
                    bbox.x.toFloat(),
                    bbox.y.toFloat(),
                    (bbox.x + bbox.width).toFloat(),
                    (bbox.y + bbox.height).toFloat()
                )
                val isExcluded = params.exclusionZones.any { zone ->
                    zone.contains(cx, cy) || RectF.intersects(zone, particleRect)
                }
                if (isExcluded) continue

                // Real-world conversion using Bitmap-calibrated pxPerNm:
                // Area_nm2 = contourArea / (pxPerNm * pxPerNm)
                // Diameter_nm = 2 * sqrt(Area_nm2 / PI)
                val pxPerNm = pixelsPerUnit.toDouble()
                val areaNm2 = contourAreaPx / (pxPerNm * pxPerNm)
                val diameterNm = (2.0 * sqrt(areaNm2 / PI)).toFloat()

                val outlineOffsets = contourPts.map { pt ->
                    Offset(pt.x.toFloat(), pt.y.toFloat())
                }

                detectedParticles.add(
                    ParticleRecord(
                        id = nextId++,
                        x = cx,
                        y = cy,
                        radiusPx = equivalentRadiusPx,
                        diameterRealWorld = diameterNm,
                        isManual = false,
                        areaPx = contourAreaPx.toFloat(),
                        contourPoints = outlineOffsets,
                        circularity = circularity.toFloat(),
                        solidity = solidity.toFloat()
                    )
                )
            }

            singleParticleMask.release()
            hierarchy.release()
            kernel.release()

            detectedParticles
        } finally {
            srcMat.release()
            grayMat.release()
            claheMat.release()
            denoisedMat.release()
            binaryMat.release()
            openedMask.release()
            mask.release()
            dist.release()
            peaks.release()
            peaks8U.release()
            unknown.release()
            markers.release()
            colorImage.release()
        }
    }

    /**
     * STEP 5: Manual Freehand Lasso Tool Converter.
     * Converts a user-drawn closed freehand path (in bitmap coordinates) into an OpenCV `MatOfPoint` contour,
     * calculates its exact pixel area via `Imgproc.contourArea(contour)`, and computes its Equivalent Diameter:
     * `Area_nm2 = contourArea / (pxPerNm * pxPerNm)`
     * `Diameter_nm = 2 * sqrt(Area_nm2 / PI)`.
     */
    fun createParticleFromLasso(
        lassoBitmapPoints: List<Offset>,
        nextId: Int,
        pixelsPerUnit: Float
    ): ParticleRecord? {
        if (lassoBitmapPoints.size < 3 || pixelsPerUnit <= 0f) return null

        val cvPoints = lassoBitmapPoints.map { Point(it.x.toDouble(), it.y.toDouble()) }
        val contour = MatOfPoint(*cvPoints.toTypedArray())
        val contourArea = Imgproc.contourArea(contour)
        if (contourArea < 4.0) return null

        val equivalentDiameterPx = (2.0 * sqrt(contourArea / PI)).toFloat()
        val equivalentRadiusPx = equivalentDiameterPx / 2.0f

        val pxPerNm = pixelsPerUnit.toDouble()
        val areaNm2 = contourArea / (pxPerNm * pxPerNm)
        val diameterNm = (2.0 * sqrt(areaNm2 / PI)).toFloat()

        val moments = Imgproc.moments(contour)
        val cx = if (moments.m00 > 1e-3) {
            (moments.m10 / moments.m00).toFloat()
        } else {
            lassoBitmapPoints.map { it.x }.average().toFloat()
        }
        val cy = if (moments.m00 > 1e-3) {
            (moments.m01 / moments.m00).toFloat()
        } else {
            lassoBitmapPoints.map { it.y }.average().toFloat()
        }

        return ParticleRecord(
            id = nextId,
            x = cx,
            y = cy,
            radiusPx = equivalentRadiusPx,
            diameterRealWorld = diameterNm,
            isManual = true,
            areaPx = contourArea.toFloat(),
            contourPoints = lassoBitmapPoints.toList()
        )
    }

    /**
     * Computes statistics summary from a list of detected particles.
     */
    fun computeSummary(
        particles: List<ParticleRecord>,
        unit: String,
        pixelsPerUnit: Float
    ): ParticleAnalysisSummary {
        if (particles.isEmpty()) {
            return ParticleAnalysisSummary(
                particles = emptyList(),
                count = 0,
                meanDiameter = 0f,
                stdDevDiameter = 0f,
                minDiameter = 0f,
                maxDiameter = 0f,
                unit = unit,
                pixelsPerUnit = pixelsPerUnit
            )
        }

        val diameters = particles.map { it.diameterRealWorld }
        val mean = diameters.average().toFloat()
        val variance = diameters.map { (it - mean) * (it - mean) }.average()
        val stdDev = sqrt(variance).toFloat()
        val minD = diameters.minOrNull() ?: 0f
        val maxD = diameters.maxOrNull() ?: 0f

        return ParticleAnalysisSummary(
            particles = particles,
            count = particles.size,
            meanDiameter = mean,
            stdDevDiameter = stdDev,
            minDiameter = minD,
            maxDiameter = maxD,
            unit = unit,
            pixelsPerUnit = pixelsPerUnit
        )
    }

    /**
     * Generates a standard CSV report string for lab record export.
     */
    fun generateCsv(summary: ParticleAnalysisSummary): String {
        return buildString {
            appendLine("Particle_ID,Center_X_px,Center_Y_px,Radius_px,Diameter_${summary.unit},Type")
            summary.particles.forEach { p ->
                val typeStr = if (p.isManual) "Manual" else "Auto"
                appendLine("${p.id},${"%.1f".format(p.x)},${"%.1f".format(p.y)},${"%.2f".format(p.radiusPx)},${"%.3f".format(p.diameterRealWorld)},$typeStr")
            }
            appendLine()
            appendLine("# Summary Statistics")
            appendLine("# Total Count: ${summary.count}")
            appendLine("# Mean Diameter: ${"%.3f".format(summary.meanDiameter)} ${summary.unit}")
            appendLine("# Standard Deviation: ${"%.3f".format(summary.stdDevDiameter)} ${summary.unit}")
            appendLine("# Min Diameter: ${"%.3f".format(summary.minDiameter)} ${summary.unit}")
            appendLine("# Max Diameter: ${"%.3f".format(summary.maxDiameter)} ${summary.unit}")
            appendLine("# Calibration Factor: ${"%.4f".format(summary.pixelsPerUnit)} px/${summary.unit}")
        }
    }
}
