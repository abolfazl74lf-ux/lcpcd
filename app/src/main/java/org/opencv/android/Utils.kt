package org.opencv.android

import android.graphics.Bitmap
import org.opencv.core.CvType
import org.opencv.core.Mat

object Utils {
    @JvmStatic
    fun bitmapToMat(bmp: Bitmap, mat: Mat) {
        val width = bmp.width
        val height = bmp.height
        mat.create(height, width, CvType.CV_8UC4)
        val pixels = IntArray(width * height)
        bmp.getPixels(pixels, 0, width, 0, 0, width, height)
        val out = mat.byteData
        for (i in pixels.indices) {
            val c = pixels[i]
            val base = i * 4
            out[base] = ((c shr 16) and 0xFF).toByte()     // R
            out[base + 1] = ((c shr 8) and 0xFF).toByte()  // G
            out[base + 2] = (c and 0xFF).toByte()          // B
            out[base + 3] = ((c ushr 24) and 0xFF).toByte() // A
        }
    }

    @JvmStatic
    fun matToBitmap(mat: Mat, bmp: Bitmap) {
        val width = bmp.width
        val height = bmp.height
        if (mat.cols() != width || mat.rows() != height) return
        val pixels = IntArray(width * height)
        val ch = mat.channels()
        val data = mat.byteData
        for (i in pixels.indices) {
            if (ch == 1) {
                val g = data[i].toInt() and 0xFF
                pixels[i] = (0xFF shl 24) or (g shl 16) or (g shl 8) or g
            } else if (ch == 3) {
                val base = i * 3
                val r = data[base].toInt() and 0xFF
                val g = data[base + 1].toInt() and 0xFF
                val b = data[base + 2].toInt() and 0xFF
                pixels[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            } else {
                val base = i * 4
                val r = data[base].toInt() and 0xFF
                val g = data[base + 1].toInt() and 0xFF
                val b = data[base + 2].toInt() and 0xFF
                val a = data[base + 3].toInt() and 0xFF
                pixels[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        bmp.setPixels(pixels, 0, width, 0, 0, width, height)
    }
}
