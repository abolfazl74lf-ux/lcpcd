package com.example.colorimeter

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.Matrix
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

enum class ContentScaleMode {
    CROP, FIT
}

object BitmapRoiColorExtractor {

    /**
     * Correctly rotates a raw Bitmap (such as from CameraX ImageProxy)
     * by the specified rotationDegrees (e.g. 90° in portrait) BEFORE any color sampling.
     */
    fun rotateBitmap(
        bitmap: Bitmap,
        rotationDegrees: Int,
        recycleOriginal: Boolean = true
    ): Bitmap {
        val normalizedDegrees = ((rotationDegrees % 360) + 360) % 360
        if (normalizedDegrees == 0) return bitmap

        val matrix = Matrix().apply { postRotate(normalizedDegrees.toFloat()) }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (recycleOriginal && rotated !== bitmap && !bitmap.isRecycled) {
            bitmap.recycle()
        }
        return rotated
    }

    /**
     * Robust coordinate transformation function that accurately maps a UI screen Offset
     * to the exact (x, y) pixel coordinates on the underlying Bitmap.
     *
     * Correctly computes the scale factor and origin translations caused by ContentScale.Crop
     * (e.g. PreviewView FILL_CENTER) or ContentScale.Fit (e.g. Gallery Image View),
     * including user zoom and pan offsets.
     *
     * @param uiOffset The position in Compose UI coordinates (pixels).
     * @param containerSize The size of the Compose Canvas/Image container (width, height in px).
     * @param bitmapSize The dimensions of the actual Bitmap (width, height in px).
     * @param contentScaleMode Whether the image is scaled using CROP (PreviewView) or FIT (Gallery Image).
     * @param zoomScale Additional zoom factor applied to the view (default 1f).
     * @param panOffset Additional translation applied to the view (default Offset.Zero).
     * @return The mapped (x, y) coordinates clamped within the Bitmap bounds.
     */
    fun mapUiOffsetToBitmapCoordinates(
        uiOffset: Offset,
        containerSize: Size,
        bitmapSize: IntSize,
        contentScaleMode: ContentScaleMode = ContentScaleMode.CROP,
        zoomScale: Float = 1f,
        panOffset: Offset = Offset.Zero
    ): Offset {
        val containerWidth = containerSize.width
        val containerHeight = containerSize.height
        val bmpWidth = bitmapSize.width.toFloat()
        val bmpHeight = bitmapSize.height.toFloat()

        if (containerWidth <= 0f || containerHeight <= 0f || bmpWidth <= 0f || bmpHeight <= 0f) {
            return Offset.Zero
        }

        // 1. Calculate base scale factor based on ContentScale mode
        val baseScale = when (contentScaleMode) {
            ContentScaleMode.CROP -> maxOf(containerWidth / bmpWidth, containerHeight / bmpHeight)
            ContentScaleMode.FIT -> minOf(containerWidth / bmpWidth, containerHeight / bmpHeight)
        }

        // 2. Account for zoom
        val totalScale = (baseScale * zoomScale).coerceAtLeast(0.0001f)

        // 3. Compute displayed dimensions
        val displayedWidth = bmpWidth * totalScale
        val displayedHeight = bmpHeight * totalScale

        // 4. Compute top-left origin (translation) in container coordinates
        val originX = (containerWidth - displayedWidth) / 2f + panOffset.x
        val originY = (containerHeight - displayedHeight) / 2f + panOffset.y

        // 5. Invert transformation to find bitmap coordinates
        val bmpX = (uiOffset.x - originX) / totalScale
        val bmpY = (uiOffset.y - originY) / totalScale

        // 6. Clamp to valid bitmap boundaries
        val clampedX = bmpX.coerceIn(0f, (bmpWidth - 1f).coerceAtLeast(0f))
        val clampedY = bmpY.coerceIn(0f, (bmpHeight - 1f).coerceAtLeast(0f))

        return Offset(clampedX, clampedY)
    }

    /**
     * Maps a dimension (such as circle radius or box width/height) in UI pixels
     * to the corresponding dimension on the Bitmap.
     */
    fun mapUiDimensionToBitmapDimension(
        uiDimension: Float,
        containerSize: Size,
        bitmapSize: IntSize,
        contentScaleMode: ContentScaleMode = ContentScaleMode.CROP,
        zoomScale: Float = 1f
    ): Float {
        val containerWidth = containerSize.width
        val containerHeight = containerSize.height
        val bmpWidth = bitmapSize.width.toFloat()
        val bmpHeight = bitmapSize.height.toFloat()

        if (containerWidth <= 0f || containerHeight <= 0f || bmpWidth <= 0f || bmpHeight <= 0f) {
            return 0f
        }

        val baseScale = when (contentScaleMode) {
            ContentScaleMode.CROP -> maxOf(containerWidth / bmpWidth, containerHeight / bmpHeight)
            ContentScaleMode.FIT -> minOf(containerWidth / bmpWidth, containerHeight / bmpHeight)
        }
        val totalScale = (baseScale * zoomScale).coerceAtLeast(0.0001f)
        return uiDimension / totalScale
    }

    /**
     * Extracts color from the bitmap using the transformed coordinates for
     * Point, Circle, Box, and Freehand sampling modes.
     */
    fun extractColor(
        bitmap: Bitmap,
        roi: RoiConfiguration,
        viewportWidth: Float,
        viewportHeight: Float,
        contentScale: ContentScaleMode = ContentScaleMode.FIT,
        zoomScale: Float = 1f,
        panOffset: Offset = Offset.Zero
    ): ColorAnalysisResult? {
        if (bitmap.isRecycled || viewportWidth <= 0f || viewportHeight <= 0f || bitmap.width <= 0 || bitmap.height <= 0) {
            return null
        }

        val containerSize = Size(viewportWidth, viewportHeight)
        val bitmapSize = IntSize(bitmap.width, bitmap.height)

        // Screen center of the ROI in UI pixel coordinates
        val screenCenter = Offset(
            x = roi.center.x * viewportWidth,
            y = roi.center.y * viewportHeight
        )

        // Exact corresponding bitmap coordinates for the center
        val bmpCenter = mapUiOffsetToBitmapCoordinates(
            uiOffset = screenCenter,
            containerSize = containerSize,
            bitmapSize = bitmapSize,
            contentScaleMode = contentScale,
            zoomScale = zoomScale,
            panOffset = panOffset
        )
        val bmpCx = bmpCenter.x
        val bmpCy = bmpCenter.y

        var sumR = 0L
        var sumG = 0L
        var sumB = 0L
        var count = 0

        when (roi) {
            is RoiConfiguration.Circle -> {
                val screenRadius = roi.radius * minOf(viewportWidth, viewportHeight)
                val bmpRadius = mapUiDimensionToBitmapDimension(
                    uiDimension = screenRadius,
                    containerSize = containerSize,
                    bitmapSize = bitmapSize,
                    contentScaleMode = contentScale,
                    zoomScale = zoomScale
                )

                // Point Mode / Tiny Reticle (radius <= 1.5 bitmap pixels or point preset)
                if (bmpRadius <= 1.5f || roi.radius <= 0.03f) {
                    val bx = bmpCx.roundToInt().coerceIn(0, bitmap.width - 1)
                    val by = bmpCy.roundToInt().coerceIn(0, bitmap.height - 1)

                    // 3x3 kernel around point for noise reduction & precision
                    for (dy in -1..1) {
                        for (dx in -1..1) {
                            val px = (bx + dx).coerceIn(0, bitmap.width - 1)
                            val py = (by + dy).coerceIn(0, bitmap.height - 1)
                            val pixel = bitmap.getPixel(px, py)
                            sumR += AndroidColor.red(pixel)
                            sumG += AndroidColor.green(pixel)
                            sumB += AndroidColor.blue(pixel)
                            count++
                        }
                    }
                } else {
                    // Circle Area Sampling
                    val startX = (bmpCx - bmpRadius).toInt().coerceIn(0, bitmap.width - 1)
                    val endX = (bmpCx + bmpRadius).toInt().coerceIn(0, bitmap.width - 1)
                    val startY = (bmpCy - bmpRadius).toInt().coerceIn(0, bitmap.height - 1)
                    val endY = (bmpCy + bmpRadius).toInt().coerceIn(0, bitmap.height - 1)
                    val rSq = bmpRadius * bmpRadius

                    for (y in startY..endY) {
                        for (x in startX..endX) {
                            val dx = x - bmpCx
                            val dy = y - bmpCy
                            if (dx * dx + dy * dy <= rSq) {
                                val pixel = bitmap.getPixel(x, y)
                                sumR += AndroidColor.red(pixel)
                                sumG += AndroidColor.green(pixel)
                                sumB += AndroidColor.blue(pixel)
                                count++
                            }
                        }
                    }
                }
            }
            is RoiConfiguration.Rectangle -> {
                // Box Mode Sampling
                val screenHalfW = (roi.dimensions.width * viewportWidth) / 2f
                val screenHalfH = (roi.dimensions.height * viewportHeight) / 2f

                val bmpHalfW = mapUiDimensionToBitmapDimension(
                    uiDimension = screenHalfW,
                    containerSize = containerSize,
                    bitmapSize = bitmapSize,
                    contentScaleMode = contentScale,
                    zoomScale = zoomScale
                )
                val bmpHalfH = mapUiDimensionToBitmapDimension(
                    uiDimension = screenHalfH,
                    containerSize = containerSize,
                    bitmapSize = bitmapSize,
                    contentScaleMode = contentScale,
                    zoomScale = zoomScale
                )

                val startX = (bmpCx - bmpHalfW).toInt().coerceIn(0, bitmap.width - 1)
                val endX = (bmpCx + bmpHalfW).toInt().coerceIn(0, bitmap.width - 1)
                val startY = (bmpCy - bmpHalfH).toInt().coerceIn(0, bitmap.height - 1)
                val endY = (bmpCy + bmpHalfH).toInt().coerceIn(0, bitmap.height - 1)

                for (y in startY..endY) {
                    for (x in startX..endX) {
                        val pixel = bitmap.getPixel(x, y)
                        sumR += AndroidColor.red(pixel)
                        sumG += AndroidColor.green(pixel)
                        sumB += AndroidColor.blue(pixel)
                        count++
                    }
                }
            }
            is RoiConfiguration.Freehand -> {
                if (roi.pathPoints.size >= 3 && roi.isClosed) {
                    val bmpPoints = roi.pathPoints.map { pt ->
                        val screenPt = Offset(pt.x * viewportWidth, pt.y * viewportHeight)
                        val mapped = mapUiOffsetToBitmapCoordinates(
                            uiOffset = screenPt,
                            containerSize = containerSize,
                            bitmapSize = bitmapSize,
                            contentScaleMode = contentScale,
                            zoomScale = zoomScale,
                            panOffset = panOffset
                        )
                        Pair(mapped.x, mapped.y)
                    }

                    var minX = bitmap.width.toFloat()
                    var maxX = 0f
                    var minY = bitmap.height.toFloat()
                    var maxY = 0f

                    for (p in bmpPoints) {
                        if (p.first < minX) minX = p.first
                        if (p.first > maxX) maxX = p.first
                        if (p.second < minY) minY = p.second
                        if (p.second > maxY) maxY = p.second
                    }

                    val startX = minX.toInt().coerceIn(0, bitmap.width - 1)
                    val endX = maxX.toInt().coerceIn(0, bitmap.width - 1)
                    val startY = minY.toInt().coerceIn(0, bitmap.height - 1)
                    val endY = maxY.toInt().coerceIn(0, bitmap.height - 1)

                    for (y in startY..endY) {
                        for (x in startX..endX) {
                            if (isPointInPolygon(x.toFloat(), y.toFloat(), bmpPoints)) {
                                val pixel = bitmap.getPixel(x, y)
                                sumR += AndroidColor.red(pixel)
                                sumG += AndroidColor.green(pixel)
                                sumB += AndroidColor.blue(pixel)
                                count++
                            }
                        }
                    }
                } else {
                    val bx = bmpCx.roundToInt().coerceIn(0, bitmap.width - 1)
                    val by = bmpCy.roundToInt().coerceIn(0, bitmap.height - 1)
                    val pixel = bitmap.getPixel(bx, by)
                    return ColorSpaceConverter.fromRgb(
                        AndroidColor.red(pixel),
                        AndroidColor.green(pixel),
                        AndroidColor.blue(pixel)
                    )
                }
            }
        }

        return if (count > 0) {
            val avgR = (sumR / count).toInt().coerceIn(0, 255)
            val avgG = (sumG / count).toInt().coerceIn(0, 255)
            val avgB = (sumB / count).toInt().coerceIn(0, 255)
            ColorSpaceConverter.fromRgb(avgR, avgG, avgB)
        } else {
            val bx = bmpCx.roundToInt().coerceIn(0, bitmap.width - 1)
            val by = bmpCy.roundToInt().coerceIn(0, bitmap.height - 1)
            val pixel = bitmap.getPixel(bx, by)
            ColorSpaceConverter.fromRgb(
                AndroidColor.red(pixel),
                AndroidColor.green(pixel),
                AndroidColor.blue(pixel)
            )
        }
    }

    private fun isPointInPolygon(x: Float, y: Float, polygon: List<Pair<Float, Float>>): Boolean {
        var isInside = false
        var j = polygon.size - 1
        for (i in polygon.indices) {
            val xi = polygon[i].first
            val yi = polygon[i].second
            val xj = polygon[j].first
            val yj = polygon[j].second

            val intersect = ((yi > y) != (yj > y)) && (x < (xj - xi) * (y - yi) / (yj - yi) + xi)
            if (intersect) isInside = !isInside
            j = i
        }
        return isInside
    }
}
