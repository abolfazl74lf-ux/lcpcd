package com.example.colorimeter

import android.graphics.Bitmap
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy

class RoiColorAnalyzer(
    private val isPaused: () -> Boolean,
    private val activeRoi: () -> RoiConfiguration,
    private val viewportSize: () -> Pair<Float, Float>,
    private val onColorExtracted: (ColorAnalysisResult) -> Unit
) : ImageAnalysis.Analyzer {

    override fun analyze(image: ImageProxy) {
        if (isPaused()) {
            image.close()
            return
        }

        try {
            val (vw, vh) = viewportSize()
            if (vw > 0f && vh > 0f) {
                // 1. Convert ImageProxy to Bitmap (with buffer fallback for safety)
                val rawBitmap = imageProxyToBitmap(image)
                val rotationDegrees = image.imageInfo.rotationDegrees

                // 2. Rotate Bitmap according to CameraX imageInfo.rotationDegrees (usually 90° for portrait)
                val rotatedBitmap = BitmapRoiColorExtractor.rotateBitmap(
                    bitmap = rawBitmap,
                    rotationDegrees = rotationDegrees,
                    recycleOriginal = true
                )

                // 3. Extract color using ContentScaleMode.CROP matching PreviewView FILL_CENTER
                val result = BitmapRoiColorExtractor.extractColor(
                    bitmap = rotatedBitmap,
                    roi = activeRoi(),
                    viewportWidth = vw,
                    viewportHeight = vh,
                    contentScale = ContentScaleMode.CROP,
                    zoomScale = 1f,
                    panOffset = androidx.compose.ui.geometry.Offset.Zero
                )

                if (!rotatedBitmap.isRecycled) {
                    rotatedBitmap.recycle()
                }

                result?.let { onColorExtracted(it) }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            image.close()
        }
    }

    private fun imageProxyToBitmap(image: ImageProxy): Bitmap {
        return try {
            image.toBitmap()
        } catch (e: Exception) {
            val plane = image.planes[0]
            val buffer = plane.buffer
            buffer.rewind()
            val bitmap = Bitmap.createBitmap(image.width, image.height, Bitmap.Config.ARGB_8888)
            bitmap.copyPixelsFromBuffer(buffer)
            bitmap
        }
    }
}
