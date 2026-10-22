package com.example.colorimeter

import android.content.Context
import android.graphics.Bitmap
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CaptureRequest
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.Executors
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.roundToInt

@OptIn(ExperimentalCamera2Interop::class)
@Composable
fun LiveCameraView(
    isPaused: Boolean,
    activeRoi: RoiConfiguration,
    onColorExtracted: (ColorAnalysisResult) -> Unit,
    modifier: Modifier = Modifier,
    viewportWidth: Float = 0f,
    viewportHeight: Float = 0f,
    calibration: CameraCalibrationSettings = CameraCalibrationSettings(),
    preferences: ColorimeterPreferences = ColorimeterPreferences(),
    onBitmapProvider: ((() -> Bitmap?) -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val isPausedState by rememberUpdatedState(isPaused)
    val activeRoiState by rememberUpdatedState(activeRoi)
    val onColorExtractedState by rememberUpdatedState(onColorExtracted)
    val viewportWidthState by rememberUpdatedState(viewportWidth)
    val viewportHeightState by rememberUpdatedState(viewportHeight)

    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var previewViewInstance by remember { mutableStateOf<PreviewView?>(null) }
    val executor = remember { Executors.newSingleThreadExecutor() }

    LaunchedEffect(previewViewInstance) {
        previewViewInstance?.let { pv ->
            onBitmapProvider?.invoke {
                try {
                    pv.bitmap
                } catch (e: Exception) {
                    null
                }
            }
        }
    }

    // Hardware settings binding (Torch, Exposure, Focus Mode, AE/AWB Lock) when preferences or lock state change
    LaunchedEffect(
        boundCamera,
        preferences.torchEnabled,
        preferences.exposureCompensationIndex,
        preferences.focusMode,
        calibration.isAeAwbLocked
    ) {
        boundCamera?.let { cam ->
            CameraHardwareApplier.applyPersistedHardwareSettings(
                camera = cam,
                preferences = preferences,
                lockAeAwb = calibration.isAeAwbLocked
            )
        }
    }

    // Exposure compensation hardware binding via CameraControl
    LaunchedEffect(boundCamera, calibration.brightness) {
        boundCamera?.let { cam ->
            try {
                val exposureState = cam.cameraInfo.exposureState
                if (exposureState.isExposureCompensationSupported) {
                    val step = exposureState.exposureCompensationStep.toFloat()
                    val targetIndex = if (step > 0f) {
                        (calibration.brightness / step).roundToInt()
                    } else {
                        0
                    }
                    val clampedIndex = targetIndex.coerceIn(
                        exposureState.exposureCompensationRange.lower,
                        exposureState.exposureCompensationRange.upper
                    )
                    cam.cameraControl.setExposureCompensationIndex(clampedIndex)
                }
            } catch (e: Exception) {
                // Ignore unsupported exposure on emulation/virtual camera
            }
        }
    }

    // Lens zoom ratio binding: supports Standard (1x) and Macro (1.5x)
    LaunchedEffect(boundCamera, calibration.selectedLens) {
        boundCamera?.let { cam ->
            try {
                val zoomState = cam.cameraInfo.zoomState.value
                val minZoom = zoomState?.minZoomRatio ?: 1f
                val maxZoom = zoomState?.maxZoomRatio ?: 1f

                when (calibration.selectedLens) {
                    CameraLensOption.BACK_WIDE -> {
                        val targetZoom = if (minZoom < 1.0f) minZoom else 1.0f
                        cam.cameraControl.setZoomRatio(targetZoom)
                    }
                    CameraLensOption.MACRO -> {
                        val targetZoom = (1.5f).coerceIn(minZoom, maxZoom)
                        cam.cameraControl.setZoomRatio(targetZoom)
                    }
                    CameraLensOption.BACK_STANDARD, CameraLensOption.FRONT -> {
                        cam.cameraControl.setZoomRatio(1.0f.coerceIn(minZoom, maxZoom))
                    }
                }
            } catch (e: Exception) {
                // Ignore unsupported zoom ratios
            }
        }
    }

    // Camera bind lifecycle effect
    LaunchedEffect(previewViewInstance, calibration.selectedLens, preferences.cameraFacing) {
        val pv = previewViewInstance ?: return@LaunchedEffect
        try {
            val cameraProvider = getProcessCameraProvider(context)
            cameraProvider.unbindAll()

            val previewBuilder = Preview.Builder().also { builder ->
                val camera2Extender = Camera2Interop.Extender(builder)
                camera2Extender.setCaptureRequestOption(
                    CaptureRequest.CONTROL_AWB_MODE,
                    CaptureRequest.CONTROL_AWB_MODE_AUTO
                )

                if (preferences.focusMode == ColorimeterFocusMode.MACRO || calibration.selectedLens == CameraLensOption.MACRO) {
                    camera2Extender.setCaptureRequestOption(
                        CaptureRequest.CONTROL_AF_MODE,
                        CaptureRequest.CONTROL_AF_MODE_MACRO
                    )
                } else if (preferences.focusMode == ColorimeterFocusMode.INFINITY) {
                    camera2Extender.setCaptureRequestOption(
                        CaptureRequest.CONTROL_AF_MODE,
                        CaptureRequest.CONTROL_AF_MODE_OFF
                    )
                    camera2Extender.setCaptureRequestOption(
                        CaptureRequest.LENS_FOCUS_DISTANCE,
                        0.0f
                    )
                }
            }
            val preview = previewBuilder.build()
            preview.setSurfaceProvider(pv.surfaceProvider)

            val imageAnalysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                .build()

            imageAnalysis.setAnalyzer(
                executor,
                RoiColorAnalyzer(
                    isPaused = { isPausedState },
                    activeRoi = { activeRoiState },
                    viewportSize = {
                        val vw = if (pv.width > 0) pv.width.toFloat() else viewportWidthState
                        val vh = if (pv.height > 0) pv.height.toFloat() else viewportHeightState
                        Pair(vw, vh)
                    },
                    onColorExtracted = { onColorExtractedState(it) }
                )
            )

            val cameraSelector = if (preferences.cameraFacing == CameraFacing.FRONT) {
                CameraSelector.DEFAULT_FRONT_CAMERA
            } else {
                selectCameraByLensOption(cameraProvider, calibration.selectedLens)
            }

            val useCaseGroup = androidx.camera.core.UseCaseGroup.Builder()
                .addUseCase(preview)
                .addUseCase(imageAnalysis)
                .build()

            val cam = if (cameraProvider.hasCamera(cameraSelector)) {
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    cameraSelector,
                    useCaseGroup
                )
            } else {
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    useCaseGroup
                )
            }

            boundCamera = cam

            CameraHardwareApplier.applyPersistedHardwareSettings(
                camera = cam,
                preferences = preferences,
                lockAeAwb = calibration.isAeAwbLocked
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    DisposableEffect(lifecycleOwner) {
        onDispose {
            try {
                boundCamera = null
                val future = ProcessCameraProvider.getInstance(context)
                if (future.isDone) {
                    future.get().unbindAll()
                }
            } catch (e: Exception) {
                // Ignore disposal errors
            }
            executor.shutdown()
        }
    }

    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { ctx ->
            PreviewView(ctx).apply {
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                scaleType = PreviewView.ScaleType.FILL_CENTER
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                previewViewInstance = this
            }
        }
    )
}

@OptIn(ExperimentalCamera2Interop::class)
private fun selectCameraByLensOption(
    cameraProvider: ProcessCameraProvider,
    lensOption: CameraLensOption
): CameraSelector {
    return when (lensOption) {
        CameraLensOption.FRONT -> CameraSelector.DEFAULT_FRONT_CAMERA
        CameraLensOption.BACK_STANDARD -> CameraSelector.DEFAULT_BACK_CAMERA
        CameraLensOption.BACK_WIDE -> {
            CameraSelector.Builder()
                .requireLensFacing(CameraSelector.LENS_FACING_BACK)
                .addCameraFilter { cameraInfos ->
                    val wideCamera = cameraInfos.minByOrNull { info ->
                        try {
                            val c2 = Camera2CameraInfo.from(info)
                            val focals = c2.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
                            focals?.minOrNull() ?: Float.MAX_VALUE
                        } catch (e: Exception) {
                            Float.MAX_VALUE
                        }
                    }
                    if (wideCamera != null) listOf(wideCamera) else cameraInfos
                }
                .build()
        }
        CameraLensOption.MACRO -> {
            CameraSelector.Builder()
                .requireLensFacing(CameraSelector.LENS_FACING_BACK)
                .addCameraFilter { cameraInfos ->
                    val macroCamera = cameraInfos.maxByOrNull { info ->
                        try {
                            val c2 = Camera2CameraInfo.from(info)
                            val minFocus = c2.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE)
                            minFocus ?: 0f
                        } catch (e: Exception) {
                            0f
                        }
                    }
                    if (macroCamera != null) listOf(macroCamera) else cameraInfos
                }
                .build()
        }
    }
}

private suspend fun getProcessCameraProvider(context: Context): ProcessCameraProvider =
    suspendCancellableCoroutine { continuation ->
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            try {
                continuation.resume(future.get())
            } catch (e: Exception) {
                continuation.resumeWithException(e)
            }
        }, ContextCompat.getMainExecutor(context))
    }
