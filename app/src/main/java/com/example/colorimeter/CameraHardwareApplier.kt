package com.example.colorimeter

import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CaptureRequest
import android.util.Log
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera

object CameraHardwareApplier {

    private const val TAG = "CameraHardwareApplier"

    /**
     * Applies persisted camera hardware settings (Torch, Exposure, Focus Mode, and AE/AWB Lock)
     * immediately to the active CameraControl when camera is bound or updated.
     */
    @OptIn(ExperimentalCamera2Interop::class)
    fun applyPersistedHardwareSettings(
        camera: Camera,
        preferences: ColorimeterPreferences,
        lockAeAwb: Boolean = false
    ) {
        val control = camera.cameraControl
        val info = camera.cameraInfo

        // 1. Apply Torch / Flash State
        try {
            if (info.hasFlashUnit()) {
                control.enableTorch(preferences.torchEnabled)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to apply torch state", e)
        }

        // 2. Apply Exposure Compensation Index
        try {
            val exposureState = info.exposureState
            if (exposureState.isExposureCompensationSupported) {
                val clampedIndex = preferences.exposureCompensationIndex.coerceIn(
                    exposureState.exposureCompensationRange.lower,
                    exposureState.exposureCompensationRange.upper
                )
                control.setExposureCompensationIndex(clampedIndex)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to apply exposure compensation", e)
        }

        // 3. Apply Focus Mode (Auto / Macro / Infinity) & AE/AWB Lock via Camera2Interop
        try {
            val camera2Control = Camera2CameraControl.from(control)
            val builder = CaptureRequestOptions.Builder()

            when (preferences.focusMode) {
                ColorimeterFocusMode.AUTO -> {
                    builder.setCaptureRequestOption(
                        CaptureRequest.CONTROL_AF_MODE,
                        CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE
                    )
                }
                ColorimeterFocusMode.MACRO -> {
                    builder.setCaptureRequestOption(
                        CaptureRequest.CONTROL_AF_MODE,
                        CaptureRequest.CONTROL_AF_MODE_MACRO
                    )
                    try {
                        val camera2Info = Camera2CameraInfo.from(info)
                        val minFocus = camera2Info.getCameraCharacteristic(
                            CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE
                        )
                        if (minFocus != null && minFocus > 0f) {
                            builder.setCaptureRequestOption(
                                CaptureRequest.LENS_FOCUS_DISTANCE,
                                minFocus
                            )
                        }
                    } catch (_: Exception) {
                    }
                }
                ColorimeterFocusMode.INFINITY -> {
                    builder.setCaptureRequestOption(
                        CaptureRequest.CONTROL_AF_MODE,
                        CaptureRequest.CONTROL_AF_MODE_OFF
                    )
                    builder.setCaptureRequestOption(
                        CaptureRequest.LENS_FOCUS_DISTANCE,
                        0.0f
                    )
                }
            }

            // Lock or unlock Auto-Exposure (AE) and Auto-White Balance (AWB)
            builder.setCaptureRequestOption(CaptureRequest.CONTROL_AE_LOCK, lockAeAwb)
            builder.setCaptureRequestOption(CaptureRequest.CONTROL_AWB_LOCK, lockAeAwb)

            camera2Control.setCaptureRequestOptions(builder.build())
        } catch (e: Exception) {
            Log.w(TAG, "Failed to apply focus mode / AE-AWB lock via Camera2Interop", e)
        }
    }

    /**
     * Explicitly locks or unlocks Auto-Exposure (AE) and Auto-White Balance (AWB)
     * on the active CameraX instance to prevent dynamic color shifts after blanking.
     */
    @OptIn(ExperimentalCamera2Interop::class)
    fun setAeAwbLock(camera: Camera, locked: Boolean) {
        try {
            val camera2Control = Camera2CameraControl.from(camera.cameraControl)
            val options = CaptureRequestOptions.Builder()
                .setCaptureRequestOption(CaptureRequest.CONTROL_AE_LOCK, locked)
                .setCaptureRequestOption(CaptureRequest.CONTROL_AWB_LOCK, locked)
                .build()
            camera2Control.setCaptureRequestOptions(options)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to lock AE/AWB on CameraX", e)
        }
    }
}
