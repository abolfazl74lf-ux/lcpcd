package com.example.timelapse.camera

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import android.view.Surface
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.example.timelapse.ui.stampTimeOnBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.Executor
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine

private const val TAG = "HeadlessCameraManager"

class HeadlessCameraManager(private val context: Context) {
    private val mainExecutor: Executor = ContextCompat.getMainExecutor(context)
    private var activeCamera: Camera? = null
    private var activeCameraProvider: ProcessCameraProvider? = null

    /**
     * Executes a headless image capture without binding any Preview use case.
     * If [isFlashEnabled] is true, enables the camera torch right before capture,
     * waits briefly for 3A (Auto-Exposure/Focus) to settle, takes the photo,
     * and IMMEDIATELY disables the torch and unbinds the camera in a finally block
     * to prevent overheating and battery drain while screen is off.
     */
    suspend fun captureHeadlessPhoto(
        lifecycleOwner: LifecycleOwner,
        lensFacing: Int = CameraSelector.LENS_FACING_BACK,
        outputFile: File,
        isFlashEnabled: Boolean = false,
        focusMode: com.example.timelapse.model.TimelapseFocusMode = com.example.timelapse.model.TimelapseFocusMode.AUTO,
        enableTimestampOverlay: Boolean = true
    ): Result<File> = withContext(Dispatchers.Main) {
        var cameraProvider: ProcessCameraProvider? = null
        var camera: Camera? = null
        var torchTurnedOn = false

        try {
            Log.d(TAG, "Initializing headless CameraX for capture (Flash: $isFlashEnabled, Focus: $focusMode)...")
            cameraProvider = getCameraProvider()
            activeCameraProvider = cameraProvider

            // Always ensure pristine state before binding
            cameraProvider.unbindAll()

            val cameraSelector = CameraSelector.Builder()
                .requireLensFacing(lensFacing)
                .build()

            if (!cameraProvider.hasCamera(cameraSelector)) {
                return@withContext Result.failure(
                    IllegalStateException("Requested lens facing ($lensFacing) is not available on this device")
                )
            }

            // Bind ONLY ImageCapture UseCase (No Preview)
            val imageCapture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                .setTargetRotation(Surface.ROTATION_0)
                .build()

            Log.d(TAG, "Binding ImageCapture directly to LifecycleOwner (Headless mode)")
            camera = cameraProvider.bindToLifecycle(lifecycleOwner, cameraSelector, imageCapture)
            activeCamera = camera

            // Apply Focus Mode (Macro, Infinity, Auto) via Camera2Interop
            CameraFocusHelper.applyFocusMode(
                cameraControl = camera.cameraControl,
                cameraInfo = camera.cameraInfo,
                focusMode = focusMode
            )

            // 1. Torch control: turn on torch if requested and supported
            val hasFlashUnit = camera.cameraInfo.hasFlashUnit()
            if (isFlashEnabled && hasFlashUnit) {
                try {
                    Log.d(TAG, "Enabling torch for flash assist...")
                    camera.cameraControl.enableTorch(true)
                    torchTurnedOn = true
                    // Wait briefly for sensor 3A (Auto-Exposure & Auto-Focus) to adjust under torch illumination
                    delay(350L)
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to enable torch: ${e.message}")
                }
            } else if (isFlashEnabled && !hasFlashUnit) {
                Log.w(TAG, "Flash/Torch requested, but selected camera lens does not have a flash unit.")
            } else if (focusMode != com.example.timelapse.model.TimelapseFocusMode.AUTO) {
                // Allow focus actuators 250ms to settle to macro/infinity distance
                delay(250L)
            }

            // Ensure destination directory exists
            outputFile.parentFile?.mkdirs()

            val outputOptions = ImageCapture.OutputFileOptions.Builder(outputFile).build()

            val savedFile = suspendCoroutine<File> { continuation ->
                imageCapture.takePicture(
                    outputOptions,
                    mainExecutor,
                    object : ImageCapture.OnImageSavedCallback {
                        override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                            // If Timestamp Overlay (Watermark) is enabled, call stampTimeOnBitmap
                            // inside the camera capture callback to burn HH:mm onto the frame before saving/stitching.
                            if (enableTimestampOverlay && outputFile.exists()) {
                                try {
                                    val originalBitmap = BitmapFactory.decodeFile(outputFile.absolutePath)
                                    if (originalBitmap != null) {
                                        val stampedBitmap = stampTimeOnBitmap(originalBitmap, System.currentTimeMillis())
                                        FileOutputStream(outputFile).use { fos ->
                                            stampedBitmap.compress(Bitmap.CompressFormat.JPEG, 95, fos)
                                        }
                                        if (stampedBitmap != originalBitmap) {
                                            originalBitmap.recycle()
                                        }
                                        stampedBitmap.recycle()
                                    }
                                } catch (e: Exception) {
                                    Log.w(TAG, "Failed to apply timestamp overlay watermark: ${e.message}")
                                }
                            }
                            Log.d(TAG, "Headless photo captured successfully: ${outputFile.absolutePath} (size: ${outputFile.length()} bytes)")
                            continuation.resume(outputFile)
                        }

                        override fun onError(exception: ImageCaptureException) {
                            Log.e(TAG, "Failed headless capture: ${exception.message}", exception)
                            continuation.resumeWithException(exception)
                        }
                    }
                )
            }
            Result.success(savedFile)
        } catch (e: Exception) {
            Log.e(TAG, "Exception during headless photo capture: ${e.message}", e)
            Result.failure(e)
        } finally {
            // CRITICAL STEP 1: Turn off torch IMMEDIATELY after capture or on failure
            if (torchTurnedOn && camera != null) {
                try {
                    camera.cameraControl.enableTorch(false)
                    Log.d(TAG, "Torch disabled immediately after capture attempt.")
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to turn off torch: ${e.message}")
                }
                torchTurnedOn = false
            }

            // CRITICAL STEP 2: Release camera hardware so sensor powers down while screen is off
            try {
                cameraProvider?.unbindAll()
                Log.d(TAG, "Headless camera unbindAll() completed. Camera sensor powered down.")
            } catch (e: Exception) {
                Log.w(TAG, "Error unbinding camera provider: ${e.message}")
            }
            activeCamera = null
            activeCameraProvider = null
        }
    }

    /**
     * Completely unbinds any active camera provider and ensures torch is turned off.
     * Called during session reset/stop to guarantee zero camera hardware leakage.
     */
    fun releaseResources() {
        try {
            activeCamera?.cameraControl?.enableTorch(false)
        } catch (e: Exception) {
            Log.w(TAG, "Error turning off torch during release: ${e.message}")
        }
        try {
            activeCameraProvider?.unbindAll()
        } catch (e: Exception) {
            Log.w(TAG, "Error unbinding camera provider during release: ${e.message}")
        }
        activeCamera = null
        activeCameraProvider = null
    }

    private suspend fun getCameraProvider(): ProcessCameraProvider =
        suspendCoroutine { continuation ->
            val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
            cameraProviderFuture.addListener({
                try {
                    continuation.resume(cameraProviderFuture.get())
                } catch (e: Exception) {
                    continuation.resumeWithException(e)
                }
            }, mainExecutor)
        }
}
