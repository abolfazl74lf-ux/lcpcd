package com.example.timelapse.model

import androidx.camera.core.CameraSelector
import java.io.File

enum class SessionStatus {
    IDLE,
    RUNNING,
    CAPTURING,
    COMPLETED,
    STOPPED_MANUALLY,
    ERROR
}

data class TimelapseSession(
    val id: String,
    val title: String,
    val intervalSeconds: Int,
    val durationMinutes: Int,
    val targetPhotoCount: Int,
    val capturedCount: Int = 0,
    val status: SessionStatus = SessionStatus.IDLE,
    val lensFacing: Int = CameraSelector.LENS_FACING_BACK,
    val folderPath: String,
    val videoPath: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val lastCaptureAt: Long = 0L,
    val lastCapturedImagePath: String? = null,
    val errorMessage: String? = null,
    val isStitchingVideo: Boolean = false,
    val isFlashEnabled: Boolean = false,
    val focusMode: TimelapseFocusMode = TimelapseFocusMode.AUTO,
    val outputFps: Int = 30,
    val enableTimestampOverlay: Boolean = true
) {
    val directory: File
        get() = File(folderPath)

    val progressPercent: Float
        get() = if (targetPhotoCount > 0) {
            (capturedCount.toFloat() / targetPhotoCount.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    val estimatedRemainingSeconds: Long
        get() {
            val remainingPhotos = (targetPhotoCount - capturedCount).coerceAtLeast(0)
            return remainingPhotos.toLong() * intervalSeconds
        }
}
