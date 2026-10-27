package org.opencv.core

import kotlin.math.max
import kotlin.math.min

object CvType {
    const val CV_8U = 0
    const val CV_8UC1 = 0
    const val CV_8UC3 = 16
    const val CV_8UC4 = 24
    const val CV_32S = 4
    const val CV_32SC1 = 4
    const val CV_32F = 5
    const val CV_32FC1 = 5

    fun channels(type: Int): Int = when (type) {
        CV_8UC3 -> 3
        CV_8UC4 -> 4
        else -> 1
    }
}

data class Point(
    @JvmField var x: Double = 0.0,
    @JvmField var y: Double = 0.0
)

data class Size(
    @JvmField var width: Double = 0.0,
    @JvmField var height: Double = 0.0
)

data class Scalar(
    @JvmField val `val`: DoubleArray
) {
    constructor(v0: Double) : this(doubleArrayOf(v0, 0.0, 0.0, 0.0))
    constructor(v0: Double, v1: Double, v2: Double) : this(doubleArrayOf(v0, v1, v2, 0.0))
    constructor(v0: Double, v1: Double, v2: Double, v3: Double) : this(doubleArrayOf(v0, v1, v2, v3))

    companion object {
        @JvmStatic
        fun all(v: Double): Scalar = Scalar(v, v, v, v)
    }
}

open class Mat(
    rows: Int = 0,
    cols: Int = 0,
    type: Int = CvType.CV_8UC1
) {
    private var _rows: Int = max(0, rows)
    private var _cols: Int = max(0, cols)
    private var _type: Int = type

    internal var byteData: ByteArray = if (_rows * _cols > 0 && (type == CvType.CV_8U || type == CvType.CV_8UC3 || type == CvType.CV_8UC4)) {
        ByteArray(_rows * _cols * CvType.channels(type))
    } else {
        ByteArray(0)
    }

    internal var intData: IntArray = if (_rows * _cols > 0 && type == CvType.CV_32S) {
        IntArray(_rows * _cols)
    } else {
        IntArray(0)
    }

    internal var floatData: FloatArray = if (_rows * _cols > 0 && type == CvType.CV_32F) {
        FloatArray(_rows * _cols)
    } else {
        FloatArray(0)
    }

    internal var normScale: Float = 1f

    fun rows(): Int = _rows
    fun cols(): Int = _cols
    fun width(): Int = _cols
    fun height(): Int = _rows
    fun type(): Int = _type
    fun channels(): Int = CvType.channels(_type)
    fun empty(): Boolean = _rows <= 0 || _cols <= 0
    fun size(): Size = Size(_cols.toDouble(), _rows.toDouble())

    fun create(rows: Int, cols: Int, type: Int) {
        _rows = max(0, rows)
        _cols = max(0, cols)
        _type = type
        val total = _rows * _cols
        when (type) {
            CvType.CV_32S -> {
                intData = IntArray(total)
                byteData = ByteArray(0)
                floatData = ByteArray(0).let { FloatArray(0) }
            }
            CvType.CV_32F -> {
                floatData = FloatArray(total)
                byteData = ByteArray(0)
                intData = IntArray(0)
            }
            else -> {
                val ch = CvType.channels(type)
                byteData = ByteArray(total * ch)
                intData = IntArray(0)
                floatData = FloatArray(0)
            }
        }
    }

    fun create(size: Size, type: Int) {
        create(size.height.toInt(), size.width.toInt(), type)
    }

    fun clone(): Mat {
        val dst = Mat(_rows, _cols, _type)
        dst.byteData = byteData.copyOf()
        dst.intData = intData.copyOf()
        dst.floatData = floatData.copyOf()
        return dst
    }

    fun copyTo(dst: Mat) {
        dst.create(_rows, _cols, _type)
        if (byteData.isNotEmpty()) System.arraycopy(byteData, 0, dst.byteData, 0, byteData.size)
        if (intData.isNotEmpty()) System.arraycopy(intData, 0, dst.intData, 0, intData.size)
        if (floatData.isNotEmpty()) System.arraycopy(floatData, 0, dst.floatData, 0, floatData.size)
    }

    fun convertTo(dst: Mat, rtype: Int, alpha: Double = 1.0, beta: Double = 0.0) {
        val r = _rows
        val c = _cols
        val srcType = _type
        val srcBytes = byteData
        val srcInts = intData
        val srcFloats = floatData

        dst.create(r, c, rtype)
        val total = r * c
        val effectiveAlpha = if (
            srcType == CvType.CV_32F &&
            (rtype == CvType.CV_8U || rtype == CvType.CV_8UC1) &&
            alpha == 1.0 &&
            beta == 0.0 &&
            srcFloats.isNotEmpty()
        ) {
            var maxF = 0f
            for (v in srcFloats) if (v > maxF) maxF = v
            if (maxF in 0.001f..1.001f) 255.0 else alpha
        } else {
            alpha
        }

        for (i in 0 until total) {
            val v: Double = when (srcType) {
                CvType.CV_32F -> srcFloats[i].toDouble()
                CvType.CV_32S -> srcInts[i].toDouble()
                else -> (srcBytes[i].toInt() and 0xFF).toDouble()
            }
            val scaled = v * effectiveAlpha + beta
            when (rtype) {
                CvType.CV_32F -> dst.floatData[i] = scaled.toFloat()
                CvType.CV_32S -> dst.intData[i] = scaled.toInt()
                else -> dst.byteData[i] = scaled.toInt().coerceIn(0, 255).toByte()
            }
        }
    }

    fun setTo(scalar: Scalar): Mat {
        val v0 = scalar.`val`.getOrElse(0) { 0.0 }
        when (_type) {
            CvType.CV_32F -> floatData.fill(v0.toFloat())
            CvType.CV_32S -> intData.fill(v0.toInt())
            else -> {
                val ch = channels()
                if (ch == 1) {
                    byteData.fill(v0.toInt().coerceIn(0, 255).toByte())
                } else {
                    val total = _rows * _cols
                    for (i in 0 until total) {
                        for (k in 0 until ch) {
                            byteData[i * ch + k] = scalar.`val`.getOrElse(k) { 0.0 }.toInt().coerceIn(0, 255).toByte()
                        }
                    }
                }
            }
        }
        return this
    }

    fun setTo(scalar: Scalar, mask: Mat): Mat {
        if (mask.empty() || mask.rows() != _rows || mask.cols() != _cols) return this
        val v0 = scalar.`val`.getOrElse(0) { 0.0 }
        val total = _rows * _cols
        for (i in 0 until total) {
            val m = if (mask.type() == CvType.CV_32S) mask.intData[i] else (mask.byteData[i].toInt() and 0xFF)
            if (m != 0) {
                when (_type) {
                    CvType.CV_32F -> floatData[i] = v0.toFloat()
                    CvType.CV_32S -> intData[i] = v0.toInt()
                    else -> byteData[i] = v0.toInt().coerceIn(0, 255).toByte()
                }
            }
        }
        return this
    }

    operator fun get(row: Int, col: Int): DoubleArray {
        if (row !in 0 until _rows || col !in 0 until _cols) return doubleArrayOf(0.0)
        val idx = row * _cols + col
        return when (_type) {
            CvType.CV_32F -> doubleArrayOf(floatData[idx].toDouble())
            CvType.CV_32S -> doubleArrayOf(intData[idx].toDouble())
            else -> {
                val ch = channels()
                DoubleArray(ch) { k -> (byteData[idx * ch + k].toInt() and 0xFF).toDouble() }
            }
        }
    }

    fun get(row: Int, col: Int, data: IntArray): Int {
        if (row == 0 && col == 0 && data.size == intData.size && _type == CvType.CV_32S) {
            System.arraycopy(intData, 0, data, 0, intData.size)
            return data.size
        }
        val idx = row * _cols + col
        val count = min(data.size, intData.size - idx)
        if (count > 0) System.arraycopy(intData, idx, data, 0, count)
        return max(0, count)
    }

    fun get(row: Int, col: Int, data: ByteArray): Int {
        val ch = channels()
        val idx = (row * _cols + col) * ch
        val count = min(data.size, byteData.size - idx)
        if (count > 0) System.arraycopy(byteData, idx, data, 0, count)
        return max(0, count)
    }

    fun get(row: Int, col: Int, data: FloatArray): Int {
        val idx = row * _cols + col
        val count = min(data.size, floatData.size - idx)
        if (count > 0) System.arraycopy(floatData, idx, data, 0, count)
        return max(0, count)
    }

    fun put(row: Int, col: Int, vararg data: Double): Int {
        if (row !in 0 until _rows || col !in 0 until _cols) return 0
        val idx = row * _cols + col
        when (_type) {
            CvType.CV_32F -> if (data.isNotEmpty()) floatData[idx] = data[0].toFloat()
            CvType.CV_32S -> if (data.isNotEmpty()) intData[idx] = data[0].toInt()
            else -> {
                val ch = channels()
                for (k in 0 until min(ch, data.size)) {
                    byteData[idx * ch + k] = data[k].toInt().coerceIn(0, 255).toByte()
                }
            }
        }
        return data.size
    }

    fun put(row: Int, col: Int, data: IntArray): Int {
        val idx = row * _cols + col
        val count = min(data.size, intData.size - idx)
        if (count > 0) System.arraycopy(data, 0, intData, idx, count)
        return max(0, count)
    }

    fun put(row: Int, col: Int, data: ByteArray): Int {
        val ch = channels()
        val idx = (row * _cols + col) * ch
        val count = min(data.size, byteData.size - idx)
        if (count > 0) System.arraycopy(data, 0, byteData, idx, count)
        return max(0, count)
    }

    fun release() {
        byteData = ByteArray(0)
        intData = IntArray(0)
        floatData = FloatArray(0)
        _rows = 0
        _cols = 0
    }

    companion object {
        @JvmStatic
        fun zeros(rows: Int, cols: Int, type: Int): Mat = Mat(rows, cols, type)

        @JvmStatic
        fun zeros(size: Size, type: Int): Mat = Mat(size.height.toInt(), size.width.toInt(), type)

        @JvmStatic
        fun ones(rows: Int, cols: Int, type: Int): Mat {
            val m = Mat(rows, cols, type)
            m.setTo(Scalar(1.0))
            return m
        }

        @JvmStatic
        fun ones(size: Size, type: Int): Mat = ones(size.height.toInt(), size.width.toInt(), type)
    }
}

class MatOfPoint : Mat {
    private var pointsList: List<Point> = emptyList()

    constructor() : super(0, 1, CvType.CV_32S)

    constructor(vararg pts: Point) : super(pts.size, 1, CvType.CV_32S) {
        pointsList = pts.toList()
    }

    fun fromArray(vararg pts: Point) {
        pointsList = pts.toList()
    }

    fun fromList(pts: List<Point>) {
        pointsList = pts.toList()
    }

    fun toArray(): Array<Point> = pointsList.toTypedArray()

    fun toList(): List<Point> = pointsList
}

class MatOfPoint2f : Mat {
    private var pointsList: List<Point> = emptyList()

    constructor() : super(0, 1, CvType.CV_32F)

    constructor(vararg pts: Point) : super(pts.size, 1, CvType.CV_32F) {
        pointsList = pts.toList()
    }

    fun fromArray(vararg pts: Point) {
        pointsList = pts.toList()
    }

    fun fromList(pts: List<Point>) {
        pointsList = pts.toList()
    }

    fun toArray(): Array<Point> = pointsList.toTypedArray()

    fun toList(): List<Point> = pointsList
}

class MatOfInt : Mat {
    private var intList: IntArray = IntArray(0)

    constructor() : super(0, 1, CvType.CV_32S)

    constructor(vararg vals: Int) : super(vals.size, 1, CvType.CV_32S) {
        intList = vals.copyOf()
    }

    fun fromArray(vararg vals: Int) {
        intList = vals.copyOf()
    }

    fun fromList(vals: List<Int>) {
        intList = vals.toIntArray()
    }

    fun toArray(): IntArray = intList.copyOf()

    fun toList(): List<Int> = intList.toList()
}

data class Rect(
    @JvmField var x: Int = 0,
    @JvmField var y: Int = 0,
    @JvmField var width: Int = 0,
    @JvmField var height: Int = 0
)

object Core {
    class MinMaxLocResult(
        @JvmField var minVal: Double = 0.0,
        @JvmField var maxVal: Double = 0.0,
        @JvmField var minLoc: Point = Point(),
        @JvmField var maxLoc: Point = Point()
    )

    @JvmStatic
    fun subtract(src1: Mat, src2: Mat, dst: Mat) {
        val rows = min(src1.rows(), src2.rows())
        val cols = min(src1.cols(), src2.cols())
        dst.create(rows, cols, src1.type())
        val total = rows * cols
        when (src1.type()) {
            CvType.CV_32F -> {
                for (i in 0 until total) {
                    val v1 = src1.floatData[i]
                    val v2 = if (src2.type() == CvType.CV_32F) src2.floatData[i] else (src2.byteData[i].toInt() and 0xFF).toFloat()
                    dst.floatData[i] = v1 - v2
                }
            }
            CvType.CV_32S -> {
                for (i in 0 until total) {
                    val v1 = src1.intData[i]
                    val v2 = if (src2.type() == CvType.CV_32S) src2.intData[i] else (src2.byteData[i].toInt() and 0xFF)
                    dst.intData[i] = v1 - v2
                }
            }
            else -> {
                for (i in 0 until total) {
                    val v1 = src1.byteData[i].toInt() and 0xFF
                    val v2 = when (src2.type()) {
                        CvType.CV_32S -> src2.intData[i]
                        CvType.CV_32F -> src2.floatData[i].toInt()
                        else -> src2.byteData[i].toInt() and 0xFF
                    }
                    dst.byteData[i] = (v1 - v2).coerceIn(0, 255).toByte()
                }
            }
        }
    }

    @JvmStatic
    fun minMaxLoc(src: Mat): MinMaxLocResult {
        val res = MinMaxLocResult(
            minVal = Double.MAX_VALUE,
            maxVal = -Double.MAX_VALUE
        )
        val rows = src.rows()
        val cols = src.cols()
        if (rows <= 0 || cols <= 0) {
            res.minVal = 0.0
            res.maxVal = 0.0
            return res
        }
        for (y in 0 until rows) {
            val rowOffset = y * cols
            for (x in 0 until cols) {
                val idx = rowOffset + x
                val v = when (src.type()) {
                    CvType.CV_32F -> src.floatData[idx].toDouble()
                    CvType.CV_32S -> src.intData[idx].toDouble()
                    else -> (src.byteData[idx].toInt() and 0xFF).toDouble()
                }
                if (v < res.minVal) {
                    res.minVal = v
                    res.minLoc = Point(x.toDouble(), y.toDouble())
                }
                if (v > res.maxVal) {
                    res.maxVal = v
                    res.maxLoc = Point(x.toDouble(), y.toDouble())
                }
            }
        }
        return res
    }

    @JvmStatic
    fun normalize(src: Mat, dst: Mat, alpha: Double, beta: Double, normType: Int) {
        val mm = minMaxLoc(src)
        val range = (mm.maxVal - mm.minVal).let { if (it == 0.0) 1.0 else it }
        val low = min(alpha, beta)
        val high = max(alpha, beta)
        val scale = (high - low) / range
        val shift = low - mm.minVal * scale
        val preservedRange = range.toFloat()
        src.convertTo(dst, src.type(), scale, shift)
        dst.normScale = preservedRange
    }

    const val NORM_MINMAX = 32
}
