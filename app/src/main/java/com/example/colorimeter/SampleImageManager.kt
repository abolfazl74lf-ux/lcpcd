package com.example.colorimeter

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.IntSize
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object SampleImageManager {

    /**
     * Crops the exact sample area centered at [center] with side length [sampleSizePx]
     * from [originalBitmap].
     *
     * Strict boundary checking guarantees the crop rectangle never exceeds the Bitmap's
     * actual dimensions (0, 0, width, height), completely preventing [IllegalArgumentException]
     * even if sampling near edges or corners.
     *
     * @param originalBitmap The source Bitmap to crop from.
     * @param center The (x, y) coordinates of the sample center on the Bitmap.
     * @param sampleSizePx The width and height in pixels of the sampling region.
     * @return A safely cropped Bitmap.
     */
    fun cropSampleArea(
        originalBitmap: Bitmap,
        center: Offset,
        sampleSizePx: Float
    ): Bitmap {
        val bmpWidth = originalBitmap.width
        val bmpHeight = originalBitmap.height

        if (bmpWidth <= 0 || bmpHeight <= 0 || originalBitmap.isRecycled) {
            return Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        }

        // Clamp the center strictly within the bitmap boundaries
        val cx = center.x.coerceIn(0f, (bmpWidth - 1).toFloat())
        val cy = center.y.coerceIn(0f, (bmpHeight - 1).toFloat())

        // Ensure sample size is at least 1 pixel
        val size = sampleSizePx.coerceAtLeast(1f)
        val halfSize = size / 2f

        // Calculate potential unconstrained bounds
        val rawLeft = (cx - halfSize).roundToInt()
        val rawTop = (cy - halfSize).roundToInt()
        val rawRight = (cx + halfSize).roundToInt()
        val rawBottom = (cy + halfSize).roundToInt()

        // Constrain left and top to valid indices
        val left = rawLeft.coerceIn(0, bmpWidth - 1)
        val top = rawTop.coerceIn(0, bmpHeight - 1)

        // Constrain right and bottom to valid boundaries
        val right = rawRight.coerceIn(left + 1, bmpWidth)
        val bottom = rawBottom.coerceIn(top + 1, bmpHeight)

        // Calculate final width and height with strict guarantees:
        // 1. width >= 1 and left + width <= bmpWidth
        // 2. height >= 1 and top + height <= bmpHeight
        val cropWidth = (right - left).coerceIn(1, bmpWidth - left)
        val cropHeight = (bottom - top).coerceIn(1, bmpHeight - top)

        return Bitmap.createBitmap(originalBitmap, left, top, cropWidth, cropHeight)
    }

    /**
     * Saves a cropped [Bitmap] directly to the user's device Gallery via [MediaStore].
     * Uses IS_PENDING on Android 10+ (API 29+) with RELATIVE_PATH "Pictures/LabCalcPro".
     *
     * @param context Application context.
     * @param bitmap The cropped Bitmap to save.
     * @param fileName Auto-incremented file name (e.g. "sample_1.jpg").
     * @param format Compression format (JPEG or PNG).
     * @param quality Compression quality 0-100 (default 95).
     * @return The MediaStore URI string (or fallback local path if MediaStore insertion fails).
     */
    fun saveBitmapToGalleryViaMediaStore(
        context: Context,
        bitmap: Bitmap,
        fileName: String,
        format: Bitmap.CompressFormat = Bitmap.CompressFormat.JPEG,
        quality: Int = 95
    ): String? {
        val resolver = context.contentResolver
        val contentValues = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/LabCalcPro")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }

        val uri: Uri? = try {
            resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }

        if (uri != null) {
            try {
                resolver.openOutputStream(uri)?.use { outStream ->
                    bitmap.compress(format, quality, outStream)
                    outStream.flush()
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    contentValues.clear()
                    contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, contentValues, null, null)
                }

                return uri.toString()
            } catch (e: Exception) {
                e.printStackTrace()
                resolver.delete(uri, null, null)
            }
        }

        // Fallback: save to internal storage if MediaStore insertion is unavailable
        val fallback = saveBitmapToFile(context, bitmap, fileName, format, quality)
        return fallback?.absolutePath
    }

    /**
     * Saves a cropped [Bitmap] to the app's local storage directory as a JPEG or PNG file.
     *
     * @param context Application context.
     * @param bitmap The cropped Bitmap to save.
     * @param fileName Auto-incremented file name (e.g. "sample_1.jpg").
     * @param format Compression format (JPEG or PNG).
     * @param quality Compression quality 0-100 (default 95).
     * @return The saved [File], or null if writing failed.
     */
    fun saveBitmapToFile(
        context: Context,
        bitmap: Bitmap,
        fileName: String,
        format: Bitmap.CompressFormat = Bitmap.CompressFormat.JPEG,
        quality: Int = 95
    ): File? {
        return try {
            val samplesDir = File(context.filesDir, "sample_crops").apply {
                if (!exists()) mkdirs()
            }
            val targetFile = File(samplesDir, fileName)
            FileOutputStream(targetFile).use { outStream ->
                bitmap.compress(format, quality, outStream)
                outStream.flush()
            }
            targetFile
        } catch (e: IOException) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Calculates the exact center [Offset] and sampling size in pixels mapped to the bitmap coordinate space,
     * taking into account viewport scaling, ContentScale modes, and ROI shape parameters.
     */
    fun calculateCropCoordinates(
        roi: RoiConfiguration,
        bitmap: Bitmap,
        viewportWidth: Float,
        viewportHeight: Float,
        isCameraMode: Boolean,
        zoomScale: Float = 1f,
        panOffset: Offset = Offset.Zero
    ): Pair<Offset, Float> {
        val containerSize = Size(viewportWidth.coerceAtLeast(1f), viewportHeight.coerceAtLeast(1f))
        val bitmapSize = IntSize(bitmap.width, bitmap.height)
        val scaleMode = if (isCameraMode) ContentScaleMode.CROP else ContentScaleMode.FIT

        val screenCenter = Offset(
            x = roi.center.x * viewportWidth,
            y = roi.center.y * viewportHeight
        )

        val bmpCenter = BitmapRoiColorExtractor.mapUiOffsetToBitmapCoordinates(
            uiOffset = screenCenter,
            containerSize = containerSize,
            bitmapSize = bitmapSize,
            contentScaleMode = scaleMode,
            zoomScale = zoomScale,
            panOffset = panOffset
        )

        val sampleSizePx: Float = when (roi) {
            is RoiConfiguration.Circle -> {
                val screenRadius = roi.radius * minOf(viewportWidth, viewportHeight)
                val bmpRadius = BitmapRoiColorExtractor.mapUiDimensionToBitmapDimension(
                    uiDimension = screenRadius,
                    containerSize = containerSize,
                    bitmapSize = bitmapSize,
                    contentScaleMode = scaleMode,
                    zoomScale = zoomScale
                )
                // Use diameter, minimum 32px for clear sample visibility
                max(bmpRadius * 2f, 32f)
            }
            is RoiConfiguration.Rectangle -> {
                val maxScreenDim = max(
                    roi.dimensions.width * viewportWidth,
                    roi.dimensions.height * viewportHeight
                )
                val bmpDim = BitmapRoiColorExtractor.mapUiDimensionToBitmapDimension(
                    uiDimension = maxScreenDim,
                    containerSize = containerSize,
                    bitmapSize = bitmapSize,
                    contentScaleMode = scaleMode,
                    zoomScale = zoomScale
                )
                max(bmpDim, 32f)
            }
            is RoiConfiguration.Freehand -> {
                max(min(bitmap.width, bitmap.height) * 0.12f, 32f)
            }
        }

        return Pair(bmpCenter, sampleSizePx)
    }
}
