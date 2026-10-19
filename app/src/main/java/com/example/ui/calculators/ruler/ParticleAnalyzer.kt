package com.example.ui.calculators.ruler

import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Data model representing an individual detected nanoparticle.
 *
 * @param id Sequential identifier for the particle
 * @param x Center X coordinate in bitmap pixel space
 * @param y Center Y coordinate in bitmap pixel space
 * @param radiusPx Measured radius in bitmap pixels
 * @param diameterRealWorld Real-world diameter calculated from [pixelsPerUnit] (e.g. in nm or um)
 * @param isManual True if manually placed or corrected by the user
 */
data class ParticleRecord(
    val id: Int,
    val x: Float,
    val y: Float,
    val radiusPx: Float,
    val diameterRealWorld: Float,
    val isManual: Boolean = false
)

/**
 * Parameters for the advanced cluster-separating particle detection pipeline.
 */
data class ParticleDetectionParams(
    val minRadiusPx: Float = 4f,
    val maxRadiusPx: Float = 60f,
    val sensitivity: Float = 0.5f,           // 0.0 (strict/darker) to 1.0 (lenient/lighter)
    val separationFactor: Float = 0.75f,     // Minimum center-to-center distance factor between touching particles
    val circularityThreshold: Float = 0.45f, // Minimum radial/perimeter circularity (0.1 to 1.0)
    val darknessThreshold: Int? = null       // Direct 0..255 binary cutoff (null = auto Otsu)
)

/**
 * Summary statistics for a particle auto-detection session.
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
 * Offline Particle Analysis Utility for TEM/SEM Nanoparticle Images.
 *
 * Employs an advanced Distance-Transform & Local-Maxima Peak Detection pipeline
 * capable of separating touching, clustered, and overlapping nanoparticles, while
 * rejecting background noise dots and non-circular artifacts.
 */
object ParticleAnalyzer {

    /**
     * Computes the optimal Otsu binary threshold (0..255) for a bitmap.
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
     * isolated particles, background noise dots, and a 50 nm calibration bar.
     */
    fun generateSampleTemBitmap(width: Int = 600, height: Int = 600): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        val bgPaint = android.graphics.Paint().apply {
            color = android.graphics.Color.rgb(228, 230, 232)
            style = android.graphics.Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Subtle background grain + tiny noise specks (to demonstrate diameter filter)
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
            canvas.drawCircle(nx, ny, 2.2f, noisePaint)
        }

        // Draw dark spherical nanoparticles (including touching dimers, trimers, and clusters)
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
     * Segments and auto-detects nanoparticles using:
     * 1. Grayscale luminance conversion and Otsu adaptive thresholding.
     * 2. Morphological noise suppression.
     * 3. 2D Chamfer (3-4) Distance Transform to isolate particle centers.
     * 4. Multi-scale Local Maxima (peak) detection to separate touching particle clusters.
     * 5. Minimum center-to-center distance (`minDist`) suppression.
     * 6. Strict radial circularity/symmetry validation.
     *
     * @param bitmap Source TEM/SEM or microscope image
     * @param pixelsPerUnit Scale bar calibration ratio (pixels per real-world unit, e.g. px/nm)
     * @param params Configurable tuning parameters
     */
    suspend fun autoDetectParticles(
        bitmap: Bitmap,
        pixelsPerUnit: Float,
        params: ParticleDetectionParams = ParticleDetectionParams()
    ): List<ParticleRecord> = withContext(Dispatchers.Default) {
        if (bitmap.width <= 0 || bitmap.height <= 0 || pixelsPerUnit <= 0f) {
            return@withContext emptyList()
        }

        val width = bitmap.width
        val height = bitmap.height
        val totalPixels = width * height

        // 1. Extract and convert to Grayscale
        val pixels = IntArray(totalPixels)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        val gray = IntArray(totalPixels)
        val histogram = IntArray(256)

        for (i in 0 until totalPixels) {
            val color = pixels[i]
            val r = (color shr 16) and 0xFF
            val g = (color shr 8) and 0xFF
            val b = color and 0xFF
            // Standard perceptual luminance formula
            val lum = (0.299 * r + 0.587 * g + 0.114 * b).toInt().coerceIn(0, 255)
            gray[i] = lum
            histogram[lum]++
        }

        // 2. Thresholding (User-specified Darkness Threshold or Otsu's Method with Plateau Midpoint)
        val effectiveThreshold = if (params.darknessThreshold != null) {
            params.darknessThreshold.coerceIn(0, 255)
        } else {
            var sum = 0.0
            for (i in 0..255) {
                sum += i * histogram[i]
            }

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

            val otsuThreshold = if (varMax > 0.0) (tStart + tEnd) / 2 else 127
            val thresholdMultiplier = 0.65f + params.sensitivity * 0.70f
            (otsuThreshold * thresholdMultiplier).roundToInt().coerceIn(5, 250)
        }

        // Nanoparticles in TEM/SEM are dark against a lighter substrate/matrix.
        val binary = BooleanArray(totalPixels)
        for (i in 0 until totalPixels) {
            binary[i] = gray[i] <= effectiveThreshold
        }

        // 3. Morphological Noise Reduction (removes isolated 1-2 px specks)
        val cleanedBinary = BooleanArray(totalPixels)
        var fgCount = 0
        for (y in 1 until height - 1) {
            val rowIdx = y * width
            for (x in 1 until width - 1) {
                val idx = rowIdx + x
                if (binary[idx]) {
                    var fgNeighbors = 0
                    if (binary[idx - 1]) fgNeighbors++
                    if (binary[idx + 1]) fgNeighbors++
                    if (binary[idx - width]) fgNeighbors++
                    if (binary[idx + width]) fgNeighbors++
                    if (binary[idx - width - 1]) fgNeighbors++
                    if (binary[idx - width + 1]) fgNeighbors++
                    if (binary[idx + width - 1]) fgNeighbors++
                    if (binary[idx + width + 1]) fgNeighbors++

                    // Keep pixel only if supported by neighbors
                    if (fgNeighbors >= 2) {
                        cleanedBinary[idx] = true
                        fgCount++
                    }
                }
            }
        }

        // 4. Two-Pass Chamfer (3-4) Distance Transform
        // Computes for every foreground pixel its Euclidean-approximated distance to the nearest boundary.
        val dist = FloatArray(totalPixels)
        val infDist = 999999f

        for (i in 0 until totalPixels) {
            dist[i] = if (cleanedBinary[i]) infDist else 0f
        }

        // Forward Pass: Top-left to bottom-right
        for (y in 0 until height) {
            val rowIdx = y * width
            for (x in 0 until width) {
                val idx = rowIdx + x
                if (!cleanedBinary[idx]) continue

                var d = dist[idx]
                if (x == 0 || y == 0) {
                    d = 1f
                } else {
                    d = min(d, dist[idx - 1] + 1f)
                    val topRow = (y - 1) * width
                    d = min(d, dist[topRow + x] + 1f)
                    d = min(d, dist[topRow + x - 1] + 1.4142f)
                    if (x < width - 1) d = min(d, dist[topRow + x + 1] + 1.4142f)
                }
                dist[idx] = d
            }
        }

        // Backward Pass: Bottom-right to top-left
        for (y in height - 1 downTo 0) {
            val rowIdx = y * width
            for (x in width - 1 downTo 0) {
                val idx = rowIdx + x
                if (!cleanedBinary[idx]) continue

                var d = dist[idx]
                if (x == width - 1 || y == height - 1) {
                    d = min(d, 1f)
                } else {
                    d = min(d, dist[idx + 1] + 1f)
                    val botRow = (y + 1) * width
                    d = min(d, dist[botRow + x] + 1f)
                    d = min(d, dist[botRow + x + 1] + 1.4142f)
                    if (x > 0) d = min(d, dist[botRow + x - 1] + 1.4142f)
                }
                dist[idx] = d
            }
        }

        // 5. Multi-Scale Local Maxima (Peak) Detection
        // Identifies centers of distinct particles even within touching clusters
        data class CandidatePeak(val x: Int, val y: Int, val r: Float)
        val candidates = mutableListOf<CandidatePeak>()

        val minR = params.minRadiusPx.coerceAtLeast(1.5f)
        val maxR = params.maxRadiusPx

        for (y in 2 until height - 2) {
            val rowIdx = y * width
            for (x in 2 until width - 2) {
                val idx = rowIdx + x
                val r = dist[idx]
                if (r < minR || r > maxR) continue

                // Dynamic window size based on radius to accurately localize peaks
                val w = max(2, (r * 0.35f).toInt())
                var isMax = true

                searchLoop@ for (wy in -w..w) {
                    val ny = y + wy
                    if (ny !in 0 until height) continue
                    val nRow = ny * width
                    for (wx in -w..w) {
                        val nx = x + wx
                        if (nx !in 0 until width) continue
                        if (wx == 0 && wy == 0) continue

                        val nVal = dist[nRow + nx]
                        if (nVal > r) {
                            isMax = false
                            break@searchLoop
                        } else if (nVal == r) {
                            // Coordinate tie-breaker to prevent plateau duplicates
                            if (nx < x || (nx == x && ny < y)) {
                                isMax = false
                                break@searchLoop
                            }
                        }
                    }
                }

                if (isMax) {
                    candidates.add(CandidatePeak(x, y, r))
                }
            }
        }

        // Sort candidates by distance peak value descending (most prominent particles first)
        candidates.sortByDescending { it.r }

        // 6. Cluster Separation via minDist Suppression & Circularity Filtering
        val accepted = mutableListOf<CandidatePeak>()
        val radialRays = 16
        val angles = DoubleArray(radialRays) { it * (2.0 * PI / radialRays) }

        for (cand in candidates) {
            // A. Enforce minimum center-to-center distance (minDist)
            var tooClose = false
            for (acc in accepted) {
                val d = hypot((cand.x - acc.x).toFloat(), (cand.y - acc.y).toFloat())
                val requiredMinDist = max(
                    minR * 1.5f,
                    params.separationFactor * (cand.r + acc.r) * 0.5f
                )
                if (d < requiredMinDist) {
                    tooClose = true
                    break
                }
            }
            if (tooClose) continue

            // B. Radial Circularity / Symmetry Validation
            // Checks if the candidate peak resembles a real spherical nanoparticle
            var interiorCount = 0
            val testRadius = cand.r * 0.70f

            for (angle in angles) {
                val sx = (cand.x + testRadius * cos(angle)).roundToInt()
                val sy = (cand.y + testRadius * sin(angle)).roundToInt()
                if (sx in 0 until width && sy in 0 until height) {
                    if (cleanedBinary[sy * width + sx]) {
                        interiorCount++
                    }
                }
            }

            val circularityScore = interiorCount.toFloat() / radialRays.toFloat()
            if (circularityScore >= params.circularityThreshold) {
                accepted.add(cand)
            }
        }

        // 7. Sub-pixel centroid refinement and real-world diameter computation
        val particles = ArrayList<ParticleRecord>(accepted.size)
        var idCounter = 1

        for (acc in accepted) {
            // Local neighborhood centroid
            val w = min(3, (acc.r * 0.4f).toInt())
            var sumW = 0f
            var sumX = 0f
            var sumY = 0f

            for (wy in -w..w) {
                val ny = acc.y + wy
                if (ny !in 0 until height) continue
                val nRow = ny * width
                for (wx in -w..w) {
                    val nx = acc.x + wx
                    if (nx !in 0 until width) continue
                    val weight = dist[nRow + nx]
                    sumW += weight
                    sumX += nx * weight
                    sumY += ny * weight
                }
            }

            val finalX = if (sumW > 0f) sumX / sumW else acc.x.toFloat()
            val finalY = if (sumW > 0f) sumY / sumW else acc.y.toFloat()
            val finalRadius = acc.r.coerceAtLeast(1.5f)
            val diameterRealWorld = (finalRadius * 2f) / pixelsPerUnit

            particles.add(
                ParticleRecord(
                    id = idCounter++,
                    x = finalX,
                    y = finalY,
                    radiusPx = finalRadius,
                    diameterRealWorld = diameterRealWorld,
                    isManual = false
                )
            )
        }

        particles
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
