package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import com.example.model.ChemicalTool
import java.util.concurrent.ConcurrentHashMap

/**
 * Scans the pixels of a [Bitmap], finds the min/max X and Y of non-transparent pixels,
 * and returns a cropped Bitmap that tightly bounds the visible content.
 */
fun cropTransparentEdges(bitmap: Bitmap): Bitmap {
    val width = bitmap.width
    val height = bitmap.height
    if (width <= 0 || height <= 0) return bitmap

    var minX = width
    var minY = height
    var maxX = -1
    var maxY = -1

    val pixels = IntArray(width * height)
    bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

    for (y in 0 until height) {
        val rowOffset = y * width
        for (x in 0 until width) {
            val pixel = pixels[rowOffset + x]
            val alpha = (pixel ushr 24) and 0xFF
            if (alpha > 0) { // Non-transparent pixel found
                if (x < minX) minX = x
                if (x > maxX) maxX = x
                if (y < minY) minY = y
                if (y > maxY) maxY = y
            }
        }
    }

    // If completely transparent, return original bitmap safely
    if (maxX < minX || maxY < minY) {
        return bitmap
    }

    val cropWidth = maxX - minX + 1
    val cropHeight = maxY - minY + 1

    // If the bitmap already has no transparent borders, avoid allocation
    if (minX == 0 && minY == 0 && cropWidth == width && cropHeight == height) {
        return bitmap
    }

    return Bitmap.createBitmap(bitmap, minX, minY, cropWidth, cropHeight)
}

/**
 * Utility functions for bitmap caching and tight visual bounds calculation.
 */
object BitmapUtils {
    private val croppedImageCache = ConcurrentHashMap<Int, ImageBitmap>()
    private val croppedBitmapCache = ConcurrentHashMap<Int, Bitmap>()
    private val squareBitmapCache = ConcurrentHashMap<Int, Bitmap>()
    private val toolSquareBitmapCache = ConcurrentHashMap<String, Bitmap>()
    private val toolImageBitmapCache = ConcurrentHashMap<String, ImageBitmap>()
    private val aspectRatioCache = ConcurrentHashMap<Int, Float>()

    /**
     * Delegates to top-level [cropTransparentEdges].
     */
    fun cropTransparentEdges(bitmap: Bitmap): Bitmap = com.example.util.cropTransparentEdges(bitmap)

    /**
     * Retrieves or renders a natural 1:1 square [Bitmap] for a given [ChemicalTool].
     */
    fun getToolSquareBitmap(context: Context, tool: ChemicalTool): Bitmap {
        return toolSquareBitmapCache.getOrPut(tool.id) {
            if (tool.iconRes != null) {
                getSquareBitmap(context, tool.iconRes)
            } else if (LabApparatusRenderer.hasCustomRenderer(tool.id)) {
                LabApparatusRenderer.renderApparatusBitmap(tool.id, 240)
            } else {
                Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888)
            }
        }
    }

    /**
     * Retrieves or renders a cached Compose [ImageBitmap] for a given [ChemicalTool].
     */
    fun getToolImageBitmap(context: Context, tool: ChemicalTool): ImageBitmap {
        return toolImageBitmapCache.getOrPut(tool.id) {
            getToolSquareBitmap(context, tool).asImageBitmap()
        }
    }

    /**
     * Retrieves or decodes a drawable resource into a natural 1:1 square [Bitmap],
     * ensuring width equals height with no stretching or distortion.
     */
    fun getSquareBitmap(context: Context, resId: Int): Bitmap {
        return squareBitmapCache.getOrPut(resId) {
            val drawable = ContextCompat.getDrawable(context, resId)
                ?: return@getOrPut Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
            val intrinsicW = drawable.intrinsicWidth.takeIf { it > 0 } ?: 200
            val intrinsicH = drawable.intrinsicHeight.takeIf { it > 0 } ?: 200
            val squareDimension = maxOf(intrinsicW, intrinsicH).coerceAtLeast(200)
            val bmp = Bitmap.createBitmap(squareDimension, squareDimension, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val left = (squareDimension - intrinsicW) / 2
            val top = (squareDimension - intrinsicH) / 2
            drawable.setBounds(left, top, left + intrinsicW, top + intrinsicH)
            drawable.draw(canvas)
            bmp
        }
    }

    /**
     * Retrieves or decodes and crops a drawable resource, caching the result as a Compose [ImageBitmap].
     */
    fun getCroppedImageBitmap(context: Context, resId: Int): ImageBitmap {
        return croppedImageCache.getOrPut(resId) {
            val cropped = getCroppedBitmap(context, resId)
            cropped.asImageBitmap()
        }
    }

    /**
     * Retrieves or decodes and crops a drawable resource, caching the result as an Android [Bitmap].
     */
    fun getCroppedBitmap(context: Context, resId: Int): Bitmap {
        return croppedBitmapCache.getOrPut(resId) {
            val drawable = ContextCompat.getDrawable(context, resId)
                ?: return@getOrPut Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)

            val rawBitmap = when (drawable) {
                is BitmapDrawable -> {
                    drawable.bitmap.copy(Bitmap.Config.ARGB_8888, true)
                }
                else -> {
                    val w = drawable.intrinsicWidth.takeIf { it > 0 } ?: 200
                    val h = drawable.intrinsicHeight.takeIf { it > 0 } ?: 200
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bmp)
                    drawable.setBounds(0, 0, w, h)
                    drawable.draw(canvas)
                    bmp
                }
            }

            com.example.util.cropTransparentEdges(rawBitmap)
        }
    }

    /**
     * Returns the aspect ratio (width / height) of the cropped content for the given resource.
     */
    fun getContentAspectRatio(context: Context, resId: Int): Float {
        return aspectRatioCache.getOrPut(resId) {
            val bmp = getCroppedBitmap(context, resId)
            if (bmp.height > 0) bmp.width.toFloat() / bmp.height.toFloat() else 1f
        }
    }

    /**
     * Returns standard width and height in dp for chemical tools wrapping the full bounds.
     * For custom molecule bitmaps, strictly preserves the bitmap's intrinsic aspect ratio.
     */
    fun getToolDimensionsDp(
        context: Context,
        tool: ChemicalTool,
        baseSizeDp: Float = 120f,
        customText: String? = null,
        arrowLength: Float = 140f,
        curvature: Float = 50f,
        customBitmap: ImageBitmap? = null
    ): Pair<Float, Float> {
        return when {
            customBitmap != null && customBitmap.width > 0 && customBitmap.height > 0 -> {
                val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
                val rawW = customBitmap.width / density
                val rawH = customBitmap.height / density
                val maxDim = maxOf(rawW, rawH).coerceAtLeast(1f)
                val targetMaxDp = maxDim.coerceIn(80f, 280f)
                val ratio = targetMaxDp / maxDim
                Pair(rawW * ratio, rawH * ratio)
            }
            tool is ChemicalTool.TextFormula -> {
                val text = if (!customText.isNullOrBlank()) customText else (tool.defaultText ?: "Formula")
                val normalized = FormulaUtils.normalizeChemicalFormulaDigits(text)
                val width = (normalized.length * 15f + 36f).coerceIn(80f, 800f)
                Pair(width, 52f)
            }
            tool == ChemicalTool.ArrowRight || tool.id == "arrow_right" -> {
                val width = arrowLength.coerceIn(50f, 800f)
                Pair(width, 44f)
            }
            tool == ChemicalTool.CurvedArrow || tool.id == "curved_arrow" -> {
                val width = arrowLength.coerceIn(60f, 800f)
                val height = (kotlin.math.abs(curvature) + 40f).coerceIn(60f, 400f)
                Pair(width, height)
            }
            else -> {
                Pair(baseSizeDp, baseSizeDp)
            }
        }
    }
}
