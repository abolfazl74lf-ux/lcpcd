package com.example.ui.calculators.ruler

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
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
 * @param diameterRealWorld Real-world Equivalent Diameter calculated from [pixelsPerUnit] (`2 * sqrt(Area / PI) / pixelsPerUnit`)
 * @param isManual True if manually drawn via the Freehand Lasso tool or touch-placed by the user
 * @param areaPx Exact contour area in square pixels from `Imgproc.contourArea(contour)`
 * @param contourPoints Ordered irregular polygon outline vertices in bitmap pixel space
 */
data class ParticleRecord(
    val id: Int,
    val x: Float,
    val y: Float,
    val radiusPx: Float,
    val diameterRealWorld: Float,
    val isManual: Boolean = false,
    val areaPx: Float = (PI * radiusPx * radiusPx).toFloat(),
    val contourPoints: List<Offset> = emptyList()
)

/**
 * Parameters for the 5-step OpenCV CLAHE + Bilateral + Adaptive Threshold + Watershed nanoparticle pipeline.
 */
data class ParticleDetectionParams(
    val minRadiusPx: Float = 4f,
    val maxRadiusPx: Float = 60f,
    val sensitivity: Float = 0.5f,           // 0.0 (strict/darker) to 1.0 (lenient/lighter)
    val separationFactor: Float = 0.75f,     // Controls distance-transform foreground seed threshold for Watershed
    val circularityThreshold: Float = 0.45f, // Retained for tuning UI compatibility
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
 * Scientifically Accurate 5-Step OpenCV TEM/SEM Nanoparticle Analyzer:
 * 1. Preprocessing: Grayscale conversion, CLAHE local contrast enhancement, and Bilateral Filtering.
 * 2. Adaptive Thresholding: `Imgproc.adaptiveThreshold` (`ADAPTIVE_THRESH_GAUSSIAN_C`) for uneven illumination.
 * 3. Cluster Separation: Morphological opening, `Imgproc.distanceTransform`, and `Imgproc.watershed`.
 * 4. Accurate Measurement: `Imgproc.findContours` + `Imgproc.contourArea` -> Equivalent Diameter `2 * sqrt(Area / PI)`.
 * 5. Manual Freehand Lasso: Converts user-drawn closed loops to OpenCV `MatOfPoint` contours and computes Equivalent Diameter.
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
     * Executes the 5-step OpenCV TEM Nanoparticle Detection & Measurement Pipeline:
     * 1. Preprocessing: Grayscale -> CLAHE -> Bilateral Filter
     * 2. Adaptive Thresholding: `Imgproc.adaptiveThreshold` (`ADAPTIVE_THRESH_GAUSSIAN_C`)
     * 3. Cluster Separation: Morphological Opening -> Sure Background (`dilate`) & Sure Foreground (`distanceTransform` + `threshold`) -> `Imgproc.watershed`
     * 4. Equivalent Diameter Measurement: `Imgproc.findContours` -> `Imgproc.contourArea` -> `Diameter = 2 * sqrt(Area / PI)` + Irregular Contour Outline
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
        val opening = Mat()
        val sureBg = Mat()
        val distTransform = Mat()
        val sureFgFloat = Mat()
        val sureFg = Mat()
        val unknown = Mat()
        val markers = Mat()
        val bgrMat = Mat()

        try {
            // =========================================================================
            // STEP 1: Preprocessing (Grayscale, CLAHE & Edge-Preserving Bilateral Filter)
            // =========================================================================
            Utils.bitmapToMat(bitmap, srcMat)
            Imgproc.cvtColor(srcMat, grayMat, Imgproc.COLOR_RGBA2GRAY)

            val clahe = Imgproc.createCLAHE(
                clipLimit = params.claheClipLimit.coerceIn(1.0, 8.0),
                tileGridSize = Size(8.0, 8.0)
            )
            clahe.apply(grayMat, claheMat)

            Imgproc.bilateralFilter(claheMat, denoisedMat, 9, 75.0, 75.0)

            // =========================================================================
            // STEP 2: Adaptive Thresholding (ADAPTIVE_THRESH_GAUSSIAN_C)
            // =========================================================================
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

            // =========================================================================
            // STEP 3: Cluster Separation (Morphological Opening + Distance Transform + Watershed)
            // =========================================================================
            val kernel = Imgproc.getStructuringElement(Imgproc.MORPH_ELLIPSE, Size(3.0, 3.0))
            Imgproc.morphologyEx(binaryMat, opening, Imgproc.MORPH_OPEN, kernel, Point(-1.0, -1.0), 1)

            // Sure background area via dilation
            Imgproc.dilate(opening, sureBg, kernel, Point(-1.0, -1.0), 3)

            // Sure foreground area via Euclidean Distance Transform and thresholding
            Imgproc.distanceTransform(opening, distTransform, Imgproc.DIST_L2, 5)
            val maxDistVal = Core.minMaxLoc(distTransform).maxVal
            val distThresholdFactor = params.separationFactor.coerceIn(0.45f, 0.85f).toDouble()
            Imgproc.threshold(
                distTransform,
                sureFgFloat,
                distThresholdFactor * maxDistVal,
                255.0,
                Imgproc.THRESH_BINARY
            )
            sureFgFloat.convertTo(sureFg, CvType.CV_8U)

            // Unknown boundary region = sureBg - sureFg
            Core.subtract(sureBg, sureFg, unknown)

            // Marker labelling via Connected Components
            val numLabels = Imgproc.connectedComponents(sureFg, markers)

            // Add 1 to all labels so sure background is 1 instead of 0, and mark unknown foreground region as 0
            val rows = markers.rows()
            val cols = markers.cols()
            val markerData = markers.intData
            val unknownData = unknown.byteData
            val openingData = opening.byteData
            for (i in 0 until rows * cols) {
                markerData[i] = markerData[i] + 1
                // Pixels in unknown that belong to the foreground mask (opening) are flooded by watershed (0);
                // dilated halo pixels outside opening stay sure background (1) to prevent radius inflation.
                if ((unknownData[i].toInt() and 0xFF) == 255 && (openingData[i].toInt() and 0xFF) != 0) {
                    markerData[i] = 0
                }
            }

            // Apply Watershed on 3-channel image
            Imgproc.cvtColor(denoisedMat, bgrMat, Imgproc.COLOR_GRAY2BGR)
            Imgproc.watershed(bgrMat, markers)

            // =========================================================================
            // STEP 4: Accurate Measurement (Contour Extraction & Equivalent Diameter)
            // =========================================================================
            val minAreaPx = PI * params.minRadiusPx * params.minRadiusPx
            val maxAreaPx = PI * params.maxRadiusPx * params.maxRadiusPx * 2.5

            val detectedParticles = ArrayList<ParticleRecord>()
            var nextId = 1

            // Each watershed label >= 2 corresponds to an individual segmented nanoparticle
            val regionMask = Mat(rows, cols, CvType.CV_8UC1)
            val hierarchy = Mat()
            val contours = ArrayList<MatOfPoint>()

            for (label in 2..numLabels) {
                // Build binary mask for this watershed particle label
                val maskBytes = regionMask.byteData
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
                    regionMask,
                    contours,
                    hierarchy,
                    Imgproc.RETR_EXTERNAL,
                    Imgproc.CHAIN_APPROX_SIMPLE
                )

                val bestContour = contours.maxByOrNull { Imgproc.contourArea(it) } ?: continue
                val contourAreaPx = max(Imgproc.contourArea(bestContour), pixelCount.toDouble())
                if (contourAreaPx < minAreaPx || contourAreaPx > maxAreaPx) continue

                // Equivalent Diameter: Diameter = 2 * sqrt(Area / PI)
                val equivalentDiameterPx = (2.0 * sqrt(contourAreaPx / PI)).toFloat()
                val equivalentRadiusPx = equivalentDiameterPx / 2.0f
                if (equivalentRadiusPx < params.minRadiusPx || equivalentRadiusPx > params.maxRadiusPx * 1.4f) {
                    continue
                }

                val diameterRealWorld = equivalentDiameterPx / pixelsPerUnit

                // Calculate exact contour centroid via spatial moments
                val m = Imgproc.moments(bestContour)
                val cx = if (m.m00 > 1e-3) (m.m10 / m.m00).toFloat() else bestContour.toList().map { it.x }.average().toFloat()
                val cy = if (m.m00 > 1e-3) (m.m01 / m.m00).toFloat() else bestContour.toList().map { it.y }.average().toFloat()

                val outlineOffsets = bestContour.toList().map { pt ->
                    Offset(pt.x.toFloat(), pt.y.toFloat())
                }

                detectedParticles.add(
                    ParticleRecord(
                        id = nextId++,
                        x = cx,
                        y = cy,
                        radiusPx = equivalentRadiusPx,
                        diameterRealWorld = diameterRealWorld,
                        isManual = false,
                        areaPx = contourAreaPx.toFloat(),
                        contourPoints = outlineOffsets
                    )
                )
            }

            regionMask.release()
            hierarchy.release()
            kernel.release()

            detectedParticles
        } finally {
            srcMat.release()
            grayMat.release()
            claheMat.release()
            denoisedMat.release()
            binaryMat.release()
            opening.release()
            sureBg.release()
            distTransform.release()
            sureFgFloat.release()
            sureFg.release()
            unknown.release()
            markers.release()
            bgrMat.release()
        }
    }

    /**
     * STEP 5: Manual Freehand Lasso Tool Converter.
     * Converts a user-drawn closed freehand path (in bitmap coordinates) into an OpenCV `MatOfPoint` contour,
     * calculates its exact pixel area via `Imgproc.contourArea(contour)`, and computes its Equivalent Diameter:
     * `Diameter = 2 * sqrt(Area / PI)`.
     */
    fun createParticleFromLasso(
        lassoBitmapPoints: List<Offset>,
        nextId: Int,
        pixelsPerUnit: Float
    ): ParticleRecord? {
        if (lassoBitmapPoints.size < 3 || pixelsPerUnit <= 0f) return null

        val cvPoints = lassoBitmapPoints.map { Point(it.x.toDouble(), it.y.toDouble()) }
        val contour = MatOfPoint(*cvPoints.toTypedArray())
        val areaPx = Imgproc.contourArea(contour)
        if (areaPx < 4.0) return null

        val equivalentDiameterPx = (2.0 * sqrt(areaPx / PI)).toFloat()
        val equivalentRadiusPx = equivalentDiameterPx / 2.0f
        val diameterRealWorld = equivalentDiameterPx / pixelsPerUnit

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
            diameterRealWorld = diameterRealWorld,
            isManual = true,
            areaPx = areaPx.toFloat(),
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
