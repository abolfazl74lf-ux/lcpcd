package com.example.timelapse.video

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.util.Log
import android.view.Surface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

private const val TAG = "VideoStitcher"

object VideoStitcher {

    data class StitchResult(
        val success: Boolean,
        val outputFile: File?,
        val frameCount: Int,
        val logs: String
    )

    /**
     * Stitches sequentially named JPEG images (img_0001.jpg, ...)
     * inside [sessionDir] into a 30fps .mp4 video using native Android MediaCodec & MediaMuxer.
     */
    suspend fun stitchImagesToVideo(
        context: Context,
        sessionDir: File,
        frameRate: Int = 30,
        onProgress: ((String) -> Unit)? = null
    ): StitchResult = withContext(Dispatchers.IO) {
        val imageFiles = sessionDir.listFiles { file ->
            file.name.matches(Regex("img_\\d{4}\\.jpg"))
        }?.sortedBy { it.name } ?: emptyList()

        if (imageFiles.isEmpty()) {
            return@withContext StitchResult(
                success = false,
                outputFile = null,
                frameCount = 0,
                logs = "No sequential images (img_0001.jpg, ...) found in ${sessionDir.absolutePath}"
            )
        }

        val outputVideoFile = File(sessionDir, "timelapse_stitched_${System.currentTimeMillis()}.mp4")
        onProgress?.invoke("Initializing video encoding for ${imageFiles.size} frames at ${frameRate}fps...")

        var firstBitmap: Bitmap? = null
        try {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(imageFiles.first().absolutePath, options)
            var width = options.outWidth
            var height = options.outHeight

            if (width <= 0 || height <= 0) {
                return@withContext StitchResult(
                    success = false,
                    outputFile = null,
                    frameCount = imageFiles.size,
                    logs = "Invalid dimensions for first image: ${width}x${height}"
                )
            }

            // Ensure even dimensions for H.264
            width = (width / 2) * 2
            height = (height / 2) * 2

            // Cap dimensions to standard 1080p if oversized to prevent encoder failures on low-end hardware
            if (width > 1920 || height > 1080) {
                val scale = minOf(1920.0 / width, 1080.0 / height)
                width = ((width * scale).toInt() / 2) * 2
                height = ((height * scale).toInt() / 2) * 2
            }

            val mimeType = MediaFormat.MIMETYPE_VIDEO_AVC
            val format = MediaFormat.createVideoFormat(mimeType, width, height).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
                setInteger(MediaFormat.KEY_BIT_RATE, width * height * 4)
                setInteger(MediaFormat.KEY_FRAME_RATE, frameRate)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

            val encoder = MediaCodec.createEncoderByType(mimeType)
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface: Surface = encoder.createInputSurface()
            encoder.start()

            val muxer = MediaMuxer(outputVideoFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var videoTrackIndex = -1
            var muxerStarted = false
            val bufferInfo = MediaCodec.BufferInfo()

            val frameDurationUs = (1_000_000L / frameRate)
            var currentPtsUs = 0L

            val paint = Paint(Paint.FILTER_BITMAP_FLAG)

            for ((index, file) in imageFiles.withIndex()) {
                val bitmap = BitmapFactory.decodeFile(file.absolutePath) ?: continue
                val scaledBitmap = if (bitmap.width != width || bitmap.height != height) {
                    Bitmap.createScaledBitmap(bitmap, width, height, true).also {
                        if (it != bitmap) bitmap.recycle()
                    }
                } else {
                    bitmap
                }

                // Render frame to input surface
                val canvas = inputSurface.lockCanvas(null)
                canvas.drawBitmap(scaledBitmap, 0f, 0f, paint)
                inputSurface.unlockCanvasAndPost(canvas)
                scaledBitmap.recycle()

                currentPtsUs += frameDurationUs
                onProgress?.invoke("Encoding frame ${index + 1}/${imageFiles.size}...")

                // Drain encoder
                while (true) {
                    val outputBufferIndex = encoder.dequeueOutputBuffer(bufferInfo, 0)
                    if (outputBufferIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        if (muxerStarted) {
                            throw RuntimeException("Output format changed twice")
                        }
                        videoTrackIndex = muxer.addTrack(encoder.outputFormat)
                        muxer.start()
                        muxerStarted = true
                    } else if (outputBufferIndex >= 0) {
                        val outputBuffer = encoder.getOutputBuffer(outputBufferIndex)
                        if (outputBuffer != null && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                            if (muxerStarted && bufferInfo.size > 0) {
                                outputBuffer.position(bufferInfo.offset)
                                outputBuffer.limit(bufferInfo.offset + bufferInfo.size)
                                bufferInfo.presentationTimeUs = currentPtsUs
                                muxer.writeSampleData(videoTrackIndex, outputBuffer, bufferInfo)
                            }
                        }
                        encoder.releaseOutputBuffer(outputBufferIndex, false)
                    } else {
                        break
                    }
                }
            }

            // Signal end of stream
            encoder.signalEndOfInputStream()

            // Drain remaining frames
            var done = false
            while (!done) {
                val outputBufferIndex = encoder.dequeueOutputBuffer(bufferInfo, 10_000)
                if (outputBufferIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    if (!muxerStarted) {
                        videoTrackIndex = muxer.addTrack(encoder.outputFormat)
                        muxer.start()
                        muxerStarted = true
                    }
                } else if (outputBufferIndex >= 0) {
                    val outputBuffer = encoder.getOutputBuffer(outputBufferIndex)
                    if (outputBuffer != null && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                        if (muxerStarted && bufferInfo.size > 0) {
                            outputBuffer.position(bufferInfo.offset)
                            outputBuffer.limit(bufferInfo.offset + bufferInfo.size)
                            muxer.writeSampleData(videoTrackIndex, outputBuffer, bufferInfo)
                        }
                    }
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        done = true
                    }
                    encoder.releaseOutputBuffer(outputBufferIndex, false)
                } else if (outputBufferIndex == MediaCodec.INFO_TRY_AGAIN_LATER) {
                    done = true
                }
            }

            try {
                encoder.stop()
                encoder.release()
                inputSurface.release()
            } catch (e: Exception) {
                Log.w(TAG, "Error cleaning up encoder", e)
            }

            try {
                if (muxerStarted) {
                    muxer.stop()
                }
                muxer.release()
            } catch (e: Exception) {
                Log.w(TAG, "Error stopping muxer", e)
            }

            Log.i(TAG, "Native video stitching SUCCEEDED! Video saved at: ${outputVideoFile.absolutePath}")
            return@withContext StitchResult(
                success = true,
                outputFile = outputVideoFile,
                frameCount = imageFiles.size,
                logs = "Successfully stitched ${imageFiles.size} frames at ${frameRate}fps."
            )
        } catch (t: Throwable) {
            Log.e(TAG, "Video stitching failed: ${t.message}", t)
            return@withContext StitchResult(
                success = false,
                outputFile = null,
                frameCount = imageFiles.size,
                logs = "Encoding failed: ${t.message}"
            )
        }
    }
}
