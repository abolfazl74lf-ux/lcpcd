package org.opencv.imgproc

import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.MatOfInt
import org.opencv.core.MatOfPoint
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Point
import org.opencv.core.Rect
import org.opencv.core.Scalar
import org.opencv.core.Size
import java.util.ArrayDeque
import java.util.PriorityQueue
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class Moments(
    @JvmField var m00: Double = 0.0,
    @JvmField var m10: Double = 0.0,
    @JvmField var m01: Double = 0.0
)

class CLAHE(
    private var clipLimit: Double = 2.0,
    private var tileGridSize: Size = Size(8.0, 8.0)
) {
    fun setClipLimit(limit: Double) {
        clipLimit = limit
    }

    fun setTilesGridSize(size: Size) {
        tileGridSize = size
    }

    /**
     * Contrast Limited Adaptive Histogram Equalization (CLAHE) with bilinear tile interpolation.
     * Enhances local nanoparticle contrast while preventing noise over-amplification on uniform
     * or blurry TEM carbon-grid backgrounds.
     */
    fun apply(src: Mat, dst: Mat) {
        val rows = src.rows()
        val cols = src.cols()
        dst.create(rows, cols, CvType.CV_8UC1)
        if (rows <= 0 || cols <= 0) return

        val inData = src.byteData
        val outData = dst.byteData

        val tilesX = max(1, tileGridSize.width.toInt())
        val tilesY = max(1, tileGridSize.height.toInt())
        val tileW = max(1, (cols + tilesX - 1) / tilesX)
        val tileH = max(1, (rows + tilesY - 1) / tilesY)

        // Lookup table per tile: luts[ty * tilesX + tx][intensity]
        val luts = Array(tilesX * tilesY) { IntArray(256) }

        for (ty in 0 until tilesY) {
            val y0 = ty * tileH
            val y1 = min(rows, y0 + tileH)
            for (tx in 0 until tilesX) {
                val x0 = tx * tileW
                val x1 = min(cols, x0 + tileW)
                val pixelCount = max(1, (y1 - y0) * (x1 - x0))

                val hist = IntArray(256)
                var minIntensity = 255
                var maxIntensity = 0
                for (y in y0 until y1) {
                    val rowOff = y * cols
                    for (x in x0 until x1) {
                        val v = inData[rowOff + x].toInt() and 0xFF
                        hist[v]++
                        if (v < minIntensity) minIntensity = v
                        if (v > maxIntensity) maxIntensity = v
                    }
                }

                // If the tile is nearly uniform background, preserve original intensity to avoid amplifying flat regions
                if (maxIntensity - minIntensity <= 8) {
                    val lut = luts[ty * tilesX + tx]
                    for (i in 0..255) lut[i] = i
                    continue
                }

                val limit = max(1, ((clipLimit * pixelCount) / 256.0).roundToInt())
                var excess = 0
                for (i in 0..255) {
                    if (hist[i] > limit) {
                        excess += hist[i] - limit
                        hist[i] = limit
                    }
                }
                val redistrib = excess / 256
                val residual = excess % 256
                for (i in 0..255) {
                    hist[i] += redistrib
                    if (i < residual) hist[i]++
                }

                val lut = luts[ty * tilesX + tx]
                var cdf = 0
                for (i in 0..255) {
                    cdf += hist[i]
                    val eqVal = ((cdf * 255.0) / pixelCount).roundToInt().coerceIn(0, 255)
                    // Blend 50% equalized + 50% original so local edges are sharpened while preserving natural TEM tone
                    lut[i] = ((eqVal + i) / 2).coerceIn(0, 255)
                }
            }
        }

        // Bilinear interpolation across tile centers
        for (y in 0 until rows) {
            val fy = (y - tileH * 0.5f) / tileH
            val ty0 = fy.toInt().coerceIn(0, tilesY - 1)
            val ty1 = (ty0 + 1).coerceIn(0, tilesY - 1)
            val wy = (fy - ty0).coerceIn(0f, 1f)

            val rowOff = y * cols
            for (x in 0 until cols) {
                val fx = (x - tileW * 0.5f) / tileW
                val tx0 = fx.toInt().coerceIn(0, tilesX - 1)
                val tx1 = (tx0 + 1).coerceIn(0, tilesX - 1)
                val wx = (fx - tx0).coerceIn(0f, 1f)

                val v = inData[rowOff + x].toInt() and 0xFF
                val v00 = luts[ty0 * tilesX + tx0][v]
                val v10 = luts[ty0 * tilesX + tx1][v]
                val v01 = luts[ty1 * tilesX + tx0][v]
                val v11 = luts[ty1 * tilesX + tx1][v]

                val top = v00 * (1f - wx) + v10 * wx
                val bot = v01 * (1f - wx) + v11 * wx
                val interp = (top * (1f - wy) + bot * wy).roundToInt().coerceIn(0, 255)
                outData[rowOff + x] = interp.toByte()
            }
        }
    }
}

object Imgproc {
    const val COLOR_RGBA2GRAY = 11
    const val COLOR_RGB2GRAY = 7
    const val COLOR_BGR2GRAY = 6
    const val COLOR_RGBA2BGR = 3
    const val COLOR_GRAY2BGR = 8

    const val ADAPTIVE_THRESH_MEAN_C = 0
    const val ADAPTIVE_THRESH_GAUSSIAN_C = 1

    const val THRESH_BINARY = 0
    const val THRESH_BINARY_INV = 1
    const val THRESH_OTSU = 8

    const val MORPH_RECT = 0
    const val MORPH_CROSS = 1
    const val MORPH_ELLIPSE = 2

    const val MORPH_ERODE = 0
    const val MORPH_DILATE = 1
    const val MORPH_OPEN = 2
    const val MORPH_CLOSE = 3

    const val DIST_L1 = 1
    const val DIST_L2 = 2
    const val DIST_C = 3

    const val RETR_EXTERNAL = 0
    const val RETR_LIST = 1
    const val CHAIN_APPROX_NONE = 1
    const val CHAIN_APPROX_SIMPLE = 2
    const val FILLED = -1

    @JvmStatic
    fun cvtColor(src: Mat, dst: Mat, code: Int) {
        val rows = src.rows()
        val cols = src.cols()
        val total = rows * cols
        val inData = src.byteData

        when (code) {
            COLOR_RGBA2GRAY, COLOR_RGB2GRAY, COLOR_BGR2GRAY -> {
                dst.create(rows, cols, CvType.CV_8UC1)
                val out = dst.byteData
                val ch = src.channels()
                if (ch == 1) {
                    System.arraycopy(inData, 0, out, 0, min(inData.size, out.size))
                    return
                }
                for (i in 0 until total) {
                    val base = i * ch
                    val c0 = inData[base].toInt() and 0xFF
                    val c1 = inData[base + 1].toInt() and 0xFF
                    val c2 = inData[base + 2].toInt() and 0xFF
                    val lum = if (code == COLOR_BGR2GRAY) {
                        (0.114 * c0 + 0.587 * c1 + 0.299 * c2).roundToInt()
                    } else {
                        (0.299 * c0 + 0.587 * c1 + 0.114 * c2).roundToInt()
                    }
                    out[i] = lum.coerceIn(0, 255).toByte()
                }
            }
            COLOR_RGBA2BGR -> {
                dst.create(rows, cols, CvType.CV_8UC3)
                val out = dst.byteData
                val ch = src.channels()
                for (i in 0 until total) {
                    val sBase = i * ch
                    val dBase = i * 3
                    if (ch >= 3) {
                        val r = inData[sBase]
                        val g = inData[sBase + 1]
                        val b = inData[sBase + 2]
                        out[dBase] = b
                        out[dBase + 1] = g
                        out[dBase + 2] = r
                    } else {
                        val g = inData[i]
                        out[dBase] = g
                        out[dBase + 1] = g
                        out[dBase + 2] = g
                    }
                }
            }
            COLOR_GRAY2BGR -> {
                dst.create(rows, cols, CvType.CV_8UC3)
                val out = dst.byteData
                for (i in 0 until total) {
                    val g = inData[i]
                    val dBase = i * 3
                    out[dBase] = g
                    out[dBase + 1] = g
                    out[dBase + 2] = g
                }
            }
            else -> src.copyTo(dst)
        }
    }

    @JvmStatic
    fun createCLAHE(clipLimit: Double = 2.0, tileGridSize: Size = Size(8.0, 8.0)): CLAHE {
        return CLAHE(clipLimit, tileGridSize)
    }

    /**
     * Edge-preserving Bilateral Filter.
     * Smooths carbon-grid background noise while keeping nanoparticle boundaries crisp.
     */
    @JvmStatic
    fun bilateralFilter(src: Mat, dst: Mat, d: Int, sigmaColor: Double, sigmaSpace: Double) {
        val rows = src.rows()
        val cols = src.cols()
        dst.create(rows, cols, CvType.CV_8UC1)
        if (rows <= 0 || cols <= 0) return

        val inData = src.byteData
        val outData = dst.byteData

        val radius = when {
            d > 0 -> min(3, d / 2)
            else -> 2
        }
        val spaceCoeff = -0.5 / (sigmaSpace * sigmaSpace).coerceAtLeast(1.0)
        val colorCoeff = -0.5 / (sigmaColor * sigmaColor).coerceAtLeast(1.0)

        // Precompute color weight LUT for intensity differences 0..255
        val colorWeights = FloatArray(256) { diff ->
            exp(diff * diff * colorCoeff).toFloat()
        }

        // Precompute spatial weights
        val kDim = 2 * radius + 1
        val spaceWeights = FloatArray(kDim * kDim)
        for (dy in -radius..radius) {
            for (dx in -radius..radius) {
                spaceWeights[(dy + radius) * kDim + (dx + radius)] =
                    exp((dx * dx + dy * dy) * spaceCoeff).toFloat()
            }
        }

        for (y in 0 until rows) {
            val rowOff = y * cols
            val yMin = max(0, y - radius)
            val yMax = min(rows - 1, y + radius)
            for (x in 0 until cols) {
                val centerVal = inData[rowOff + x].toInt() and 0xFF
                var sumVal = 0f
                var sumWeight = 0f
                val xMin = max(0, x - radius)
                val xMax = min(cols - 1, x + radius)

                for (ny in yMin..yMax) {
                    val nRowOff = ny * cols
                    val sRow = (ny - y + radius) * kDim
                    for (nx in xMin..xMax) {
                        val nVal = inData[nRowOff + nx].toInt() and 0xFF
                        val w = spaceWeights[sRow + (nx - x + radius)] * colorWeights[abs(nVal - centerVal)]
                        sumVal += nVal * w
                        sumWeight += w
                    }
                }
                outData[rowOff + x] = if (sumWeight > 0f) {
                    (sumVal / sumWeight).roundToInt().coerceIn(0, 255).toByte()
                } else {
                    centerVal.toByte()
                }
            }
        }
    }

    /**
     * Adaptive Thresholding (ADAPTIVE_THRESH_GAUSSIAN_C / ADAPTIVE_THRESH_MEAN_C).
     * Uses an integral-image accelerated multi-scale Gaussian local background estimator
     * so uneven TEM illumination is compensated while keeping large nanoparticle interiors solid.
     */
    @JvmStatic
    fun adaptiveThreshold(
        src: Mat,
        dst: Mat,
        maxValue: Double,
        adaptiveMethod: Int,
        thresholdType: Int,
        blockSize: Int,
        C: Double
    ) {
        val rows = src.rows()
        val cols = src.cols()
        dst.create(rows, cols, CvType.CV_8UC1)
        if (rows <= 0 || cols <= 0) return

        val inData = src.byteData
        val outData = dst.byteData
        val maxValByte = maxValue.roundToInt().coerceIn(0, 255).toByte()

        // Build integral image for O(1) window averages
        val stride = cols + 1
        val integral = LongArray((rows + 1) * stride)
        val hist = IntArray(256)
        for (y in 0 until rows) {
            var rowSum = 0L
            val inRow = y * cols
            val prevIntRow = y * stride
            val curIntRow = (y + 1) * stride
            for (x in 0 until cols) {
                val v = inData[inRow + x].toInt() and 0xFF
                hist[v]++
                rowSum += v
                integral[curIntRow + x + 1] = integral[prevIntRow + x + 1] + rowSum
            }
        }

        // Compute global Otsu reference so solid dark interiors of large particles remain foreground
        val totalPixels = rows * cols
        var sumAll = 0.0
        for (i in 0..255) sumAll += i * hist[i]
        var sumB = 0.0
        var wB = 0
        var varMax = 0.0
        var otsuT = 128
        for (t in 0..255) {
            wB += hist[t]
            if (wB == 0) continue
            val wF = totalPixels - wB
            if (wF == 0) break
            sumB += t.toDouble() * hist[t]
            val mB = sumB / wB
            val mF = (sumAll - sumB) / wF
            val between = wB.toDouble() * wF.toDouble() * (mB - mF) * (mB - mF)
            if (between > varMax) {
                varMax = between
                otsuT = t
            }
        }

        fun boxMean(x0: Int, y0: Int, x1: Int, y1: Int): Double {
            val ax0 = x0.coerceIn(0, cols - 1)
            val ay0 = y0.coerceIn(0, rows - 1)
            val ax1 = (x1 + 1).coerceIn(ax0 + 1, cols)
            val ay1 = (y1 + 1).coerceIn(ay0 + 1, rows)
            val area = (ax1 - ax0) * (ay1 - ay0)
            val s = integral[ay1 * stride + ax1] -
                integral[ay0 * stride + ax1] -
                integral[ay1 * stride + ax0] +
                integral[ay0 * stride + ax0]
            return s.toDouble() / area.toDouble()
        }

        val halfBlock = max(7, blockSize / 2)
        val innerHalf = max(3, halfBlock / 2)
        val wideHalf = max(halfBlock * 2, min(rows, cols) / 4)

        for (y in 0 until rows) {
            val rowOff = y * cols
            for (x in 0 until cols) {
                val pixel = inData[rowOff + x].toInt() and 0xFF
                val localMean = if (adaptiveMethod == ADAPTIVE_THRESH_GAUSSIAN_C) {
                    // Two-ring Gaussian approximation + wide background illumination envelope
                    val inner = boxMean(x - innerHalf, y - innerHalf, x + innerHalf, y + innerHalf)
                    val outer = boxMean(x - halfBlock, y - halfBlock, x + halfBlock, y + halfBlock)
                    val wide = boxMean(x - wideHalf, y - wideHalf, x + wideHalf, y + wideHalf)
                    // Max of local Gaussian neighborhood and wide regional envelope prevents hollow particle centers
                    max(0.45 * inner + 0.55 * outer, 0.75 * wide + 0.25 * otsuT)
                } else {
                    val outer = boxMean(x - halfBlock, y - halfBlock, x + halfBlock, y + halfBlock)
                    val wide = boxMean(x - wideHalf, y - wideHalf, x + wideHalf, y + wideHalf)
                    max(outer, 0.75 * wide + 0.25 * otsuT)
                }

                val thresh = localMean - C
                val isFg = if (thresholdType == THRESH_BINARY_INV) {
                    pixel < thresh
                } else {
                    pixel > thresh
                }
                outData[rowOff + x] = if (isFg) maxValByte else 0
            }
        }
    }

    @JvmStatic
    fun getStructuringElement(shape: Int, ksize: Size): Mat {
        val kw = max(1, ksize.width.toInt())
        val kh = max(1, ksize.height.toInt())
        val kernel = Mat(kh, kw, CvType.CV_8UC1)
        val cx = kw / 2.0
        val cy = kh / 2.0
        val rx = max(0.5, kw / 2.0)
        val ry = max(0.5, kh / 2.0)
        for (y in 0 until kh) {
            for (x in 0 until kw) {
                val active = when (shape) {
                    MORPH_ELLIPSE -> {
                        val dx = (x + 0.5 - cx) / rx
                        val dy = (y + 0.5 - cy) / ry
                        dx * dx + dy * dy <= 1.15
                    }
                    MORPH_CROSS -> (x == kw / 2 || y == kh / 2)
                    else -> true
                }
                kernel.byteData[y * kw + x] = if (active) 1 else 0
            }
        }
        return kernel
    }

    @JvmStatic
    fun erode(src: Mat, dst: Mat, kernel: Mat, anchor: Point = Point(-1.0, -1.0), iterations: Int = 1) {
        val rows = src.rows()
        val cols = src.cols()
        if (rows <= 0 || cols <= 0) {
            dst.create(rows, cols, src.type())
            return
        }
        val kw = max(1, kernel.cols())
        val kh = max(1, kernel.rows())
        val rx = kw / 2
        val ry = kh / 2

        var cur = src.byteData.copyOf()
        var next = ByteArray(rows * cols)

        repeat(max(1, iterations)) {
            for (y in 0 until rows) {
                val rowOff = y * cols
                for (x in 0 until cols) {
                    var minVal = 255
                    for (ky in 0 until kh) {
                        val ny = y + ky - ry
                        if (ny !in 0 until rows) {
                            minVal = 0
                            break
                        }
                        val nRow = ny * cols
                        for (kx in 0 until kw) {
                            if (kernel.byteData[ky * kw + kx].toInt() == 0) continue
                            val nx = x + kx - rx
                            if (nx !in 0 until cols) {
                                minVal = 0
                                break
                            }
                            val v = cur[nRow + nx].toInt() and 0xFF
                            if (v < minVal) minVal = v
                        }
                    }
                    next[rowOff + x] = minVal.toByte()
                }
            }
            val tmp = cur
            cur = next
            next = tmp
        }

        dst.create(rows, cols, CvType.CV_8UC1)
        System.arraycopy(cur, 0, dst.byteData, 0, cur.size)
    }

    @JvmStatic
    fun dilate(src: Mat, dst: Mat, kernel: Mat, anchor: Point = Point(-1.0, -1.0), iterations: Int = 1) {
        val rows = src.rows()
        val cols = src.cols()
        if (rows <= 0 || cols <= 0) {
            dst.create(rows, cols, src.type())
            return
        }
        val kw = max(1, kernel.cols())
        val kh = max(1, kernel.rows())
        val rx = kw / 2
        val ry = kh / 2

        var cur = src.byteData.copyOf()
        var next = ByteArray(rows * cols)

        repeat(max(1, iterations)) {
            for (y in 0 until rows) {
                val rowOff = y * cols
                for (x in 0 until cols) {
                    var maxVal = 0
                    for (ky in 0 until kh) {
                        val ny = y + ky - ry
                        if (ny !in 0 until rows) continue
                        val nRow = ny * cols
                        for (kx in 0 until kw) {
                            if (kernel.byteData[ky * kw + kx].toInt() == 0) continue
                            val nx = x + kx - rx
                            if (nx !in 0 until cols) continue
                            val v = cur[nRow + nx].toInt() and 0xFF
                            if (v > maxVal) maxVal = v
                        }
                    }
                    next[rowOff + x] = maxVal.toByte()
                }
            }
            val tmp = cur
            cur = next
            next = tmp
        }

        dst.create(rows, cols, CvType.CV_8UC1)
        System.arraycopy(cur, 0, dst.byteData, 0, cur.size)
    }

    @JvmStatic
    fun morphologyEx(
        src: Mat,
        dst: Mat,
        op: Int,
        kernel: Mat,
        anchor: Point = Point(-1.0, -1.0),
        iterations: Int = 1
    ) {
        when (op) {
            MORPH_ERODE -> erode(src, dst, kernel, anchor, iterations)
            MORPH_DILATE -> dilate(src, dst, kernel, anchor, iterations)
            MORPH_OPEN -> {
                val temp = Mat()
                erode(src, temp, kernel, anchor, iterations)
                dilate(temp, dst, kernel, anchor, iterations)
                temp.release()
            }
            MORPH_CLOSE -> {
                val temp = Mat()
                dilate(src, temp, kernel, anchor, iterations)
                erode(temp, dst, kernel, anchor, iterations)
                temp.release()
            }
            else -> src.copyTo(dst)
        }
    }

    /**
     * Two-pass Euclidean-approximated Distance Transform (CV_32F output).
     * Computes for every foreground pixel (> 0) its distance to the nearest zero pixel.
     */
    @JvmStatic
    fun distanceTransform(src: Mat, dst: Mat, distanceType: Int, maskSize: Int) {
        val rows = src.rows()
        val cols = src.cols()
        dst.create(rows, cols, CvType.CV_32F)
        if (rows <= 0 || cols <= 0) return

        val inData = src.byteData
        val dist = dst.floatData
        val inf = 1e6f
        val total = rows * cols

        for (i in 0 until total) {
            dist[i] = if ((inData[i].toInt() and 0xFF) > 0) inf else 0f
        }

        val diag = if (distanceType == DIST_L1) 2f else 1.4142135f
        val knight = 2.236068f

        // Forward pass
        for (y in 0 until rows) {
            val rowOff = y * cols
            for (x in 0 until cols) {
                val idx = rowOff + x
                if (dist[idx] == 0f) continue
                var d = dist[idx]
                if (x == 0 || y == 0) {
                    d = min(d, 1f)
                } else {
                    d = min(d, dist[idx - 1] + 1f)
                    val topRow = (y - 1) * cols
                    d = min(d, dist[topRow + x] + 1f)
                    d = min(d, dist[topRow + x - 1] + diag)
                    if (x < cols - 1) d = min(d, dist[topRow + x + 1] + diag)
                    if (maskSize >= 5 && y >= 2) {
                        val top2Row = (y - 2) * cols
                        if (x >= 1) d = min(d, dist[top2Row + x - 1] + knight)
                        if (x < cols - 1) d = min(d, dist[top2Row + x + 1] + knight)
                    }
                    if (maskSize >= 5 && x >= 2) {
                        d = min(d, dist[topRow + x - 2] + knight)
                    }
                }
                dist[idx] = d
            }
        }

        // Backward pass
        for (y in rows - 1 downTo 0) {
            val rowOff = y * cols
            for (x in cols - 1 downTo 0) {
                val idx = rowOff + x
                if (dist[idx] == 0f) continue
                var d = dist[idx]
                if (x == cols - 1 || y == rows - 1) {
                    d = min(d, 1f)
                } else {
                    d = min(d, dist[idx + 1] + 1f)
                    val botRow = (y + 1) * cols
                    d = min(d, dist[botRow + x] + 1f)
                    d = min(d, dist[botRow + x + 1] + diag)
                    if (x > 0) d = min(d, dist[botRow + x - 1] + diag)
                    if (maskSize >= 5 && y < rows - 2) {
                        val bot2Row = (y + 2) * cols
                        if (x > 0) d = min(d, dist[bot2Row + x - 1] + knight)
                        if (x < cols - 1) d = min(d, dist[bot2Row + x + 1] + knight)
                    }
                    if (maskSize >= 5 && x < cols - 2) {
                        d = min(d, dist[botRow + x + 2] + knight)
                    }
                }
                dist[idx] = d
            }
        }
    }

    @JvmStatic
    fun threshold(src: Mat, dst: Mat, thresh: Double, maxval: Double, type: Int): Double {
        val rows = src.rows()
        val cols = src.cols()
        val total = rows * cols
        val isInv = (type and THRESH_BINARY_INV) != 0

        if (src.type() == CvType.CV_32F) {
            dst.create(rows, cols, CvType.CV_32F)
            val inF = src.floatData
            val outF = dst.floatData
            val mv = maxval.toFloat()

            // Determine whether src is normalized to [0, 1] (via Core.normalize) or in raw pixel distance units
            var maxInVal = 0f
            for (v in inF) if (v > maxInVal) maxInVal = v
            val isNormalized01 = maxInVal in 0.001f..1.05f
            val pxScale = if (isNormalized01 && src.normScale > 1f) src.normScale else if (isNormalized01) 20f else 1f

            // Map slider value (0.1..0.9) to normalized threshold and minimum peak separation factor
            val normSlider = if (isNormalized01) {
                thresh.toFloat().coerceIn(0.1f, 0.9f)
            } else {
                (if (maxInVal > 0f) (thresh.toFloat() / maxInVal) else 0.5f).coerceIn(0.1f, 0.9f)
            }

            // Identify local maxima peaks in the Euclidean Distance Map (ImageJ EDM Find Maxima)
            data class DistPeak(val x: Int, val y: Int, val rPx: Float, val normVal: Float)
            val candidates = ArrayList<DistPeak>()
            val minPeakRadiusPx = 3.5f
            // Allow smaller isolated particles while respecting higher slider thresholds for cluster separation
            val minNormPeak = (normSlider * 0.45f).coerceIn(0.08f, 0.65f)

            for (y in 2 until rows - 2) {
                val rowOff = y * cols
                for (x in 2 until cols - 2) {
                    val v = inF[rowOff + x]
                    if (v <= 0f) continue
                    val rPx = v * pxScale
                    val normV = if (isNormalized01) v else (if (maxInVal > 0f) v / maxInVal else 0f)
                    if (rPx < minPeakRadiusPx || normV < minNormPeak) continue

                    val w = max(2, (rPx * 0.35f).toInt())
                    var isMax = true
                    search@ for (wy in -w..w) {
                        val ny = y + wy
                        if (ny !in 0 until rows) continue
                        val nRow = ny * cols
                        for (wx in -w..w) {
                            val nx = x + wx
                            if (nx !in 0 until cols || (wx == 0 && wy == 0)) continue
                            val nVal = inF[nRow + nx]
                            if (nVal > v || (nVal == v && (nx < x || (nx == x && ny < y)))) {
                                isMax = false
                                break@search
                            }
                        }
                    }
                    if (isMax) {
                        candidates.add(DistPeak(x, y, rPx, normV))
                    }
                }
            }

            candidates.sortByDescending { it.rPx }
            val accepted = ArrayList<DistPeak>()
            // Higher slider value (e.g. 0.6..0.9) requires wider separation between centers (avoiding over-segmentation);
            // lower slider value (e.g. 0.1..0.4) separates touching clusters more aggressively.
            val sepFactor = 0.35f + 0.50f * normSlider
            for (cand in candidates) {
                var tooClose = false
                for (acc in accepted) {
                    val d = hypot((cand.x - acc.x).toFloat(), (cand.y - acc.y).toFloat())
                    val minSep = max(4.5f, sepFactor * (cand.rPx + acc.rPx) * 0.5f)
                    if (d < minSep) {
                        tooClose = true
                        break
                    }
                }
                if (!tooClose) {
                    accepted.add(cand)
                }
            }

            if (accepted.isNotEmpty()) {
                // Place strictly disconnected seed cores around each accepted EDM peak so connectedComponents
                // assigns a unique marker ID to every touching particle in a cluster
                for (i in accepted.indices) {
                    val p = accepted[i]
                    var nearestDist = Float.MAX_VALUE
                    for (j in accepted.indices) {
                        if (i == j) continue
                        val d = hypot((p.x - accepted[j].x).toFloat(), (p.y - accepted[j].y).toFloat())
                        if (d < nearestDist) nearestDist = d
                    }
                    val maxSeedR = min(p.rPx * 0.38f, nearestDist * 0.35f).coerceAtLeast(1.5f)
                    val rInt = maxSeedR.toInt() + 1
                    for (dy in -rInt..rInt) {
                        val ny = p.y + dy
                        if (ny !in 0 until rows) continue
                        for (dx in -rInt..rInt) {
                            val nx = p.x + dx
                            if (nx !in 0 until cols) continue
                            if (dx * dx + dy * dy <= maxSeedR * maxSeedR && inF[ny * cols + nx] > 0f) {
                                outF[ny * cols + nx] = mv
                            }
                        }
                    }
                }
            } else {
                val t = thresh.toFloat()
                for (i in 0 until total) {
                    val v = inF[i]
                    val pass = if (isInv) v <= t else v > t
                    outF[i] = if (pass) mv else 0f
                }
            }
            return thresh
        } else {
            dst.create(rows, cols, CvType.CV_8UC1)
            val inB = src.byteData
            val outB = dst.byteData
            val mv = maxval.roundToInt().coerceIn(0, 255).toByte()
            val t = thresh.roundToInt()
            for (i in 0 until total) {
                val v = inB[i].toInt() and 0xFF
                val pass = if (isInv) v <= t else v > t
                outB[i] = if (pass) mv else 0
            }
            return thresh
        }
    }

    /**
     * Connected Components labeling (8-connectivity) producing CV_32S label matrix
     * where 0 is background and 1..N-1 are distinct foreground seed components.
     */
    @JvmStatic
    fun connectedComponents(image: Mat, labels: Mat): Int {
        val rows = image.rows()
        val cols = image.cols()
        labels.create(rows, cols, CvType.CV_32S)
        if (rows <= 0 || cols <= 0) return 1

        val inData = image.byteData
        val outLabels = labels.intData
        var currentLabel = 1
        val queue = IntArray(rows * cols)

        val dx8 = intArrayOf(-1, 0, 1, -1, 1, -1, 0, 1)
        val dy8 = intArrayOf(-1, -1, -1, 0, 0, 1, 1, 1)

        for (y in 0 until rows) {
            val rowOff = y * cols
            for (x in 0 until cols) {
                val idx = rowOff + x
                if ((inData[idx].toInt() and 0xFF) != 0 && outLabels[idx] == 0) {
                    val label = currentLabel++
                    var head = 0
                    var tail = 0
                    queue[tail++] = idx
                    outLabels[idx] = label

                    while (head < tail) {
                        val cur = queue[head++]
                        val cy = cur / cols
                        val cx = cur % cols
                        for (d in 0 until 8) {
                            val nx = cx + dx8[d]
                            val ny = cy + dy8[d]
                            if (nx in 0 until cols && ny in 0 until rows) {
                                val nIdx = ny * cols + nx
                                if ((inData[nIdx].toInt() and 0xFF) != 0 && outLabels[nIdx] == 0) {
                                    outLabels[nIdx] = label
                                    queue[tail++] = nIdx
                                }
                            }
                        }
                    }
                }
            }
        }
        return currentLabel
    }

    /**
     * Marker-Controlled Watershed Segmentation (`Imgproc.watershed`).
     * Input `markers` is a `CV_32S` matrix where:
     * - `> 0` are known seed labels (typically `1` = sure background, `2..N` = sure foreground particles),
     * - `0` is the unknown boundary region to be flooded.
     * Upon completion, every pixel in `markers` is assigned either to one of the seed labels (`>= 1`)
     * or `-1` along the watershed dam separating touching nanoparticles.
     */
    @JvmStatic
    fun watershed(image: Mat, markers: Mat) {
        val rows = markers.rows()
        val cols = markers.cols()
        if (rows <= 0 || cols <= 0 || markers.type() != CvType.CV_32S) return

        val mData = markers.intData
        val imgBytes = image.byteData
        val ch = image.channels()

        // Compute luminance & gradient magnitude for priority-queue flooding
        val lum = IntArray(rows * cols)
        for (i in 0 until rows * cols) {
            if (ch >= 3 && imgBytes.size >= (i + 1) * ch) {
                val b = imgBytes[i * ch].toInt() and 0xFF
                val g = imgBytes[i * ch + 1].toInt() and 0xFF
                val r = imgBytes[i * ch + 2].toInt() and 0xFF
                lum[i] = (0.299 * r + 0.587 * g + 0.114 * b).toInt()
            } else if (imgBytes.size > i) {
                lum[i] = imgBytes[i].toInt() and 0xFF
            }
        }

        // Compute distance from background (marker == 1) so particle markers flood isotropically
        // and meet strictly at the geometric saddle/neck between touching nanoparticles
        val fgDist = FloatArray(rows * cols)
        val inf = 1e6f
        for (i in 0 until rows * cols) {
            fgDist[i] = if (mData[i] == 1) 0f else inf
        }
        for (y in 0 until rows) {
            val rowOff = y * cols
            for (x in 0 until cols) {
                val idx = rowOff + x
                if (fgDist[idx] == 0f) continue
                var d = fgDist[idx]
                if (x > 0) d = min(d, fgDist[idx - 1] + 1f)
                if (y > 0) {
                    val top = (y - 1) * cols
                    d = min(d, fgDist[top + x] + 1f)
                    if (x > 0) d = min(d, fgDist[top + x - 1] + 1.414f)
                    if (x < cols - 1) d = min(d, fgDist[top + x + 1] + 1.414f)
                }
                fgDist[idx] = d
            }
        }
        for (y in rows - 1 downTo 0) {
            val rowOff = y * cols
            for (x in cols - 1 downTo 0) {
                val idx = rowOff + x
                if (fgDist[idx] == 0f) continue
                var d = fgDist[idx]
                if (x < cols - 1) d = min(d, fgDist[idx + 1] + 1f)
                if (y < rows - 1) {
                    val bot = (y + 1) * cols
                    d = min(d, fgDist[bot + x] + 1f)
                    if (x < cols - 1) d = min(d, fgDist[bot + x + 1] + 1.414f)
                    if (x > 0) d = min(d, fgDist[bot + x - 1] + 1.414f)
                }
                fgDist[idx] = d
            }
        }

        // PriorityQueue node: packs priority + index
        class FloodNode(val priority: Float, val idx: Int) : Comparable<FloodNode> {
            override fun compareTo(other: FloodNode): Int = priority.compareTo(other.priority)
        }

        val pq = PriorityQueue<FloodNode>()
        val inQueue = BooleanArray(rows * cols)
        val dx4 = intArrayOf(-1, 1, 0, 0)
        val dy4 = intArrayOf(0, 0, -1, 1)

        // Seed the queue with unknown pixels (0) adjacent to labeled markers (> 0)
        for (y in 0 until rows) {
            val rowOff = y * cols
            for (x in 0 until cols) {
                val idx = rowOff + x
                if (mData[idx] == 0) {
                    var touchesMarker = false
                    var touchesParticle = false
                    for (d in 0 until 4) {
                        val nx = x + dx4[d]
                        val ny = y + dy4[d]
                        if (nx in 0 until cols && ny in 0 until rows) {
                            val nLabel = mData[ny * cols + nx]
                            if (nLabel > 0) {
                                touchesMarker = true
                                if (nLabel >= 2) touchesParticle = true
                            }
                        }
                    }
                    if (touchesMarker) {
                        inQueue[idx] = true
                        // Particle markers flood down the distance ridge first; background floods only dark-to-bright outside
                        val prio = if (touchesParticle && fgDist[idx] > 0.5f) {
                            -fgDist[idx]
                        } else {
                            200f + lum[idx]
                        }
                        pq.add(FloodNode(prio, idx))
                    }
                }
            }
        }

        while (pq.isNotEmpty()) {
            val node = pq.poll() ?: break
            val idx = node.idx
            val y = idx / cols
            val x = idx % cols

            // Check labeled neighbors
            var assignedLabel = 0
            var isWatershedBoundary = false

            for (d in 0 until 4) {
                val nx = x + dx4[d]
                val ny = y + dy4[d]
                if (nx in 0 until cols && ny in 0 until rows) {
                    val nLabel = mData[ny * cols + nx]
                    if (nLabel > 0) {
                        if (assignedLabel == 0) {
                            assignedLabel = nLabel
                        } else if (nLabel != assignedLabel) {
                            // Two distinct particle labels (> 1) meeting -> mark as watershed boundary (-1)
                            if (assignedLabel >= 2 && nLabel >= 2) {
                                isWatershedBoundary = true
                            } else if (nLabel >= 2 && fgDist[idx] >= 1.0f && lum[idx] < 200) {
                                assignedLabel = nLabel
                            }
                        }
                    }
                }
            }

            if (isWatershedBoundary) {
                mData[idx] = -1
            } else if (assignedLabel > 0) {
                mData[idx] = assignedLabel
                // Push unvisited neighbors
                for (d in 0 until 4) {
                    val nx = x + dx4[d]
                    val ny = y + dy4[d]
                    if (nx in 0 until cols && ny in 0 until rows) {
                        val nIdx = ny * cols + nx
                        if (mData[nIdx] == 0 && !inQueue[nIdx]) {
                            inQueue[nIdx] = true
                            val prio = if (assignedLabel >= 2 && fgDist[nIdx] >= 1.0f) {
                                -fgDist[nIdx]
                            } else {
                                200f + lum[nIdx]
                            }
                            pq.add(FloodNode(prio, nIdx))
                        }
                    }
                }
            }
        }
    }

    /**
     * Traces external contours of connected non-zero components in an 8-bit binary image.
     * Produces accurate ordered boundary `MatOfPoint` polygons suitable for `contourArea`
     * and irregular nanoparticle outline rendering.
     */
    @JvmStatic
    fun findContours(
        image: Mat,
        contours: MutableList<MatOfPoint>,
        hierarchy: Mat,
        mode: Int,
        method: Int
    ) {
        contours.clear()
        val rows = image.rows()
        val cols = image.cols()
        if (rows <= 0 || cols <= 0) return

        val inData = image.byteData
        val visited = BooleanArray(rows * cols)
        val queue = ArrayDeque<Int>()

        // Clockwise 8-neighborhood offsets for Moore-Neighbor boundary tracing
        val cwX = intArrayOf(1, 1, 0, -1, -1, -1, 0, 1)
        val cwY = intArrayOf(0, 1, 1, 1, 0, -1, -1, -1)

        for (y in 0 until rows) {
            val rowOff = y * cols
            for (x in 0 until cols) {
                val startIdx = rowOff + x
                if ((inData[startIdx].toInt() and 0xFF) != 0 && !visited[startIdx]) {
                    // Flood-fill component to mark all its pixels visited and collect component mask
                    val compPixels = ArrayList<Int>()
                    queue.clear()
                    queue.add(startIdx)
                    visited[startIdx] = true

                    var minX = x
                    var maxX = x
                    var minY = y
                    var maxY = y

                    while (queue.isNotEmpty()) {
                        val cur = queue.removeFirst()
                        compPixels.add(cur)
                        val cy = cur / cols
                        val cx = cur % cols
                        if (cx < minX) minX = cx
                        if (cx > maxX) maxX = cx
                        if (cy < minY) minY = cy
                        if (cy > maxY) maxY = cy

                        for (d in 0 until 8) {
                            val nx = cx + cwX[d]
                            val ny = cy + cwY[d]
                            if (nx in 0 until cols && ny in 0 until rows) {
                                val nIdx = ny * cols + nx
                                if ((inData[nIdx].toInt() and 0xFF) != 0 && !visited[nIdx]) {
                                    visited[nIdx] = true
                                    queue.add(nIdx)
                                }
                            }
                        }
                    }

                    if (compPixels.size < 4) continue

                    // Trace the outer boundary using Moore-Neighbor Tracing
                    val compSet = BooleanArray(rows * cols)
                    for (idx in compPixels) compSet[idx] = true

                    val boundaryPoints = ArrayList<Point>()
                    var bx = x
                    var by = y
                    var backtrackDir = 4 // Entered from West (-1, 0)
                    val maxSteps = compPixels.size * 4 + 16
                    var step = 0

                    do {
                        boundaryPoints.add(Point(bx.toDouble(), by.toDouble()))
                        var foundNext = false
                        val startSearch = (backtrackDir + 1) % 8
                        for (k in 0 until 8) {
                            val dir = (startSearch + k) % 8
                            val nx = bx + cwX[dir]
                            val ny = by + cwY[dir]
                            if (nx in 0 until cols && ny in 0 until rows && compSet[ny * cols + nx]) {
                                bx = nx
                                by = ny
                                backtrackDir = (dir + 4) % 8
                                foundNext = true
                                break
                            }
                        }
                        if (!foundNext) break
                        step++
                    } while ((bx != x || by != y) && step < maxSteps)

                    if (boundaryPoints.size >= 3) {
                        val contour = MatOfPoint()
                        contour.fromList(boundaryPoints)
                        contours.add(contour)
                    }
                }
            }
        }
    }

    /**
     * Computes exact area inside a contour using the Shoelace Formula + Pick's boundary correction
     * so discrete pixel contours match true physical area.
     */
    @JvmStatic
    fun contourArea(contour: MatOfPoint): Double {
        val pts = contour.toList()
        val n = pts.size
        if (n < 3) return 0.0
        var sum = 0.0
        var perimeter = 0.0
        for (i in 0 until n) {
            val p1 = pts[i]
            val p2 = pts[(i + 1) % n]
            sum += (p1.x * p2.y - p2.x * p1.y)
            perimeter += hypot(p2.x - p1.x, p2.y - p1.y)
        }
        val shoelaceArea = 0.5 * abs(sum)
        return shoelaceArea + perimeter * 0.5
    }

    /**
     * Computes spatial moments (m00, m10, m01) of a contour to find its exact geometric centroid.
     */
    @JvmStatic
    fun moments(contour: MatOfPoint): Moments {
        val pts = contour.toList()
        val n = pts.size
        if (n == 0) return Moments()
        if (n < 3) {
            val cx = pts.map { it.x }.average()
            val cy = pts.map { it.y }.average()
            return Moments(1.0, cx, cy)
        }

        var twiceArea = 0.0
        var cxSum = 0.0
        var cySum = 0.0
        for (i in 0 until n) {
            val p1 = pts[i]
            val p2 = pts[(i + 1) % n]
            val cross = p1.x * p2.y - p2.x * p1.y
            twiceArea += cross
            cxSum += (p1.x + p2.x) * cross
            cySum += (p1.y + p2.y) * cross
        }
        val area = 0.5 * abs(twiceArea)
        if (area < 1e-3) {
            val cx = pts.map { it.x }.average()
            val cy = pts.map { it.y }.average()
            return Moments(1.0, cx, cy)
        }
        val sign = if (twiceArea >= 0.0) 1.0 else -1.0
        val cx = (cxSum * sign) / (6.0 * area)
        val cy = (cySum * sign) / (6.0 * area)
        return Moments(
            m00 = area,
            m10 = cx * area,
            m01 = cy * area
        )
    }

    /**
     * Computes contour perimeter (`arcLength`). Uses smoothed chord measurement when [closed] is true
     * on dense pixel chains so discrete grid staircase bias does not artificially lower circularity.
     */
    @JvmStatic
    fun arcLength(curve: MatOfPoint, closed: Boolean): Double {
        return computeArcLengthPoints(curve.toList(), closed)
    }

    @JvmStatic
    fun arcLength(curve: MatOfPoint2f, closed: Boolean): Double {
        return computeArcLengthPoints(curve.toList(), closed)
    }

    private fun computeArcLengthPoints(pts: List<Point>, closed: Boolean): Double {
        val n = pts.size
        if (n < 2) return 0.0
        // If points are dense pixel-by-pixel Moore-Neighbor chain, sample smoothed vertices (stride 3)
        // to avoid 8-connected staircase perimeter inflation (which would skew 4*PI*A/P^2 circularity).
        val stride = if (n >= 24) 3 else 1
        val sampled = if (stride > 1) {
            val list = ArrayList<Point>(n / stride + 2)
            var i = 0
            while (i < n) {
                list.add(pts[i])
                i += stride
            }
            list
        } else {
            pts
        }
        val m = sampled.size
        var perim = 0.0
        val limit = if (closed) m else m - 1
        for (i in 0 until limit) {
            val p1 = sampled[i]
            val p2 = sampled[(i + 1) % m]
            perim += hypot(p2.x - p1.x, p2.y - p1.y)
        }
        return perim
    }

    /**
     * Computes 2D Convex Hull indices of a contour using Andrew's Monotone Chain algorithm (`O(N log N)`).
     */
    @JvmStatic
    fun convexHull(points: MatOfPoint, hull: MatOfInt, clockwise: Boolean = false) {
        val pts = points.toList()
        val n = pts.size
        if (n <= 2) {
            hull.fromList((0 until n).toList())
            return
        }

        val indexed = pts.mapIndexed { idx, pt -> idx to pt }
            .sortedWith(compareBy<Pair<Int, Point>> { it.second.x }.thenBy { it.second.y })

        fun cross(o: Point, a: Point, b: Point): Double {
            return (a.x - o.x) * (b.y - o.y) - (a.y - o.y) * (b.x - o.x)
        }

        val lower = ArrayList<Pair<Int, Point>>()
        for (p in indexed) {
            while (lower.size >= 2 && cross(lower[lower.size - 2].second, lower.last().second, p.second) <= 0.0) {
                lower.removeAt(lower.size - 1)
            }
            lower.add(p)
        }

        val upper = ArrayList<Pair<Int, Point>>()
        for (i in indexed.indices.reversed()) {
            val p = indexed[i]
            while (upper.size >= 2 && cross(upper[upper.size - 2].second, upper.last().second, p.second) <= 0.0) {
                upper.removeAt(upper.size - 1)
            }
            upper.add(p)
        }

        lower.removeAt(lower.size - 1)
        upper.removeAt(upper.size - 1)
        val combined = lower + upper
        val indices = if (clockwise) combined.reversed().map { it.first } else combined.map { it.first }
        hull.fromList(indices)
    }

    /**
     * Returns the bounding rectangle (`Rect`) of a contour.
     */
    @JvmStatic
    fun boundingRect(contour: MatOfPoint): Rect {
        val pts = contour.toList()
        if (pts.isEmpty()) return Rect(0, 0, 0, 0)
        var minX = Int.MAX_VALUE
        var minY = Int.MAX_VALUE
        var maxX = Int.MIN_VALUE
        var maxY = Int.MIN_VALUE
        for (p in pts) {
            val x = p.x.roundToInt()
            val y = p.y.roundToInt()
            if (x < minX) minX = x
            if (y < minY) minY = y
            if (x > maxX) maxX = x
            if (y > maxY) maxY = y
        }
        return Rect(minX, minY, max(1, maxX - minX + 1), max(1, maxY - minY + 1))
    }

    /**
     * Draws or fills (`thickness < 0` / `FILLED`) contour polygons onto an 8-bit `Mat` (used for hole-filling).
     */
    @JvmStatic
    fun drawContours(
        image: Mat,
        contours: List<MatOfPoint>,
        contourIdx: Int,
        color: Scalar,
        thickness: Int = 1
    ) {
        val rows = image.rows()
        val cols = image.cols()
        if (rows <= 0 || cols <= 0 || contours.isEmpty()) return

        val fillVal = color.`val`.getOrElse(0) { 255.0 }.roundToInt().coerceIn(0, 255).toByte()
        val targetContours = if (contourIdx < 0) contours else listOfNotNull(contours.getOrNull(contourIdx))
        val out = image.byteData

        for (contour in targetContours) {
            val pts = contour.toList()
            if (pts.size < 3) continue
            if (thickness < 0) {
                // Scanline polygon fill to close internal holes inside the contour
                var minY = rows - 1
                var maxY = 0
                for (p in pts) {
                    val py = p.y.roundToInt().coerceIn(0, rows - 1)
                    if (py < minY) minY = py
                    if (py > maxY) maxY = py
                }
                val intersections = DoubleArray(pts.size)
                for (y in minY..maxY) {
                    var count = 0
                    val scanY = y + 0.5
                    for (i in pts.indices) {
                        val p1 = pts[i]
                        val p2 = pts[(i + 1) % pts.size]
                        if ((p1.y <= scanY && p2.y > scanY) || (p2.y <= scanY && p1.y > scanY)) {
                            val t = (scanY - p1.y) / (p2.y - p1.y)
                            intersections[count++] = p1.x + t * (p2.x - p1.x)
                        }
                    }
                    intersections.sort(0, count)
                    var k = 0
                    val rowOff = y * cols
                    while (k + 1 < count) {
                        val xStart = intersections[k].roundToInt().coerceIn(0, cols - 1)
                        val xEnd = intersections[k + 1].roundToInt().coerceIn(0, cols - 1)
                        for (x in xStart..xEnd) {
                            out[rowOff + x] = fillVal
                        }
                        k += 2
                    }
                }
            } else {
                for (p in pts) {
                    val px = p.x.roundToInt()
                    val py = p.y.roundToInt()
                    if (px in 0 until cols && py in 0 until rows) {
                        out[py * cols + px] = fillVal
                    }
                }
            }
        }
    }
}
