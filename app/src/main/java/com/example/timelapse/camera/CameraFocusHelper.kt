package com.example.timelapse.camera

import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CaptureRequest
import android.util.Log
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.CameraControl
import androidx.camera.core.CameraInfo
import com.example.timelapse.model.TimelapseFocusMode

private const val TAG = "CameraFocusHelper"

object CameraFocusHelper {

    /**
     * Applies the requested [TimelapseFocusMode] to the CameraX [cameraControl] instance using Camera2Interop.
     *
     * - [TimelapseFocusMode.MACRO]: Sets AF mode to CONTROL_AF_MODE_MACRO. If the device exposes a
     *   LENS_INFO_MINIMUM_FOCUS_DISTANCE, sets LENS_FOCUS_DISTANCE to that value to lock physical focus
     *   on close-up laboratory samples (crystals, petri dishes, microfluidics).
     * - [TimelapseFocusMode.INFINITY]: Sets AF mode to CONTROL_AF_MODE_OFF and locks LENS_FOCUS_DISTANCE to 0.0f.
     * - [TimelapseFocusMode.AUTO]: Sets AF mode to CONTROL_AF_MODE_CONTINUOUS_PICTURE for general observations.
     */
    @OptIn(ExperimentalCamera2Interop::class)
    fun applyFocusMode(
        cameraControl: CameraControl,
        cameraInfo: CameraInfo? = null,
        focusMode: TimelapseFocusMode
    ) {
        try {
            val camera2Control = Camera2CameraControl.from(cameraControl)
            val builder = CaptureRequestOptions.Builder()

            when (focusMode) {
                TimelapseFocusMode.MACRO -> {
                    builder.setCaptureRequestOption(
                        CaptureRequest.CONTROL_AF_MODE,
                        CaptureRequest.CONTROL_AF_MODE_MACRO
                    )
                    if (cameraInfo != null) {
                        try {
                            val camera2Info = Camera2CameraInfo.from(cameraInfo)
                            val minFocusDistance = camera2Info.getCameraCharacteristic(
                                CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE
                            )
                            if (minFocusDistance != null && minFocusDistance > 0f) {
                                builder.setCaptureRequestOption(
                                    CaptureRequest.LENS_FOCUS_DISTANCE,
                                    minFocusDistance
                                )
                                Log.d(TAG, "Applied locked macro focus distance: $minFocusDistance diopters")
                            }
                        } catch (e: Exception) {
                            Log.w(TAG, "Unable to query minimum focus distance: ${e.message}")
                        }
                    }
                    Log.i(TAG, "Applied Focus Mode: MACRO")
                }
                TimelapseFocusMode.INFINITY -> {
                    builder.setCaptureRequestOption(
                        CaptureRequest.CONTROL_AF_MODE,
                        CaptureRequest.CONTROL_AF_MODE_OFF
                    )
                    builder.setCaptureRequestOption(
                        CaptureRequest.LENS_FOCUS_DISTANCE,
                        0.0f
                    )
                    Log.i(TAG, "Applied Focus Mode: INFINITY (distance = 0.0f)")
                }
                TimelapseFocusMode.AUTO -> {
                    builder.setCaptureRequestOption(
                        CaptureRequest.CONTROL_AF_MODE,
                        CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE
                    )
                    Log.i(TAG, "Applied Focus Mode: AUTO (Continuous Picture)")
                }
            }

            camera2Control.setCaptureRequestOptions(builder.build())
        } catch (e: Exception) {
            Log.e(TAG, "Failed to apply focus mode $focusMode: ${e.message}", e)
        }
    }

    /**
     * Applies a normalized manual focus distance in `[0.0f, 1.0f]` to the CameraX [cameraControl],
     * where `0.0f` corresponds to Infinity focus (`0.0` diopters) and `1.0f` corresponds to
     * Closest Macro focus (`LENS_INFO_MINIMUM_FOCUS_DISTANCE` diopters).
     */
    @OptIn(ExperimentalCamera2Interop::class)
    fun applyManualFocusDistance(
        cameraControl: CameraControl,
        cameraInfo: CameraInfo? = null,
        normalizedFocusDistance: Float
    ) {
        try {
            val clamped = normalizedFocusDistance.coerceIn(0.0f, 1.0f)
            val camera2Control = Camera2CameraControl.from(cameraControl)
            val builder = CaptureRequestOptions.Builder()

            builder.setCaptureRequestOption(
                CaptureRequest.CONTROL_AF_MODE,
                CaptureRequest.CONTROL_AF_MODE_OFF
            )

            var maxDiopters = 10.0f
            if (cameraInfo != null) {
                try {
                    val camera2Info = Camera2CameraInfo.from(cameraInfo)
                    val minFocusDistance = camera2Info.getCameraCharacteristic(
                        CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE
                    )
                    if (minFocusDistance != null && minFocusDistance > 0f) {
                        maxDiopters = minFocusDistance
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Unable to query minimum focus distance: ${e.message}")
                }
            }

            val focusDiopters = clamped * maxDiopters
            builder.setCaptureRequestOption(
                CaptureRequest.LENS_FOCUS_DISTANCE,
                focusDiopters
            )

            camera2Control.setCaptureRequestOptions(builder.build())
            Log.d(TAG, "Applied manual focus distance: $clamped ($focusDiopters diopters)")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to apply manual focus distance $normalizedFocusDistance: ${e.message}", e)
        }
    }
}
