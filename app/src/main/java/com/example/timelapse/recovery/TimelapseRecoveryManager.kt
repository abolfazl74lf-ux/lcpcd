package com.example.timelapse.recovery

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.timelapse.model.TimelapseSession
import java.io.File

private const val TAG = "TimelapseRecovery"

object TimelapseRecoveryManager {
    private const val PREFS_NAME = "timelapse_crash_recovery_prefs"
    private const val KEY_IS_ACTIVE = "session_is_active"
    private const val KEY_SESSION_ID = "session_id"
    private const val KEY_SESSION_TITLE = "session_title"
    private const val KEY_TARGET_DIRECTORY = "target_directory"
    private const val KEY_CAPTURED_COUNT = "frames_captured_count"
    private const val KEY_INTERVAL_SECONDS = "interval_seconds"
    private const val KEY_DURATION_MINUTES = "duration_minutes"
    private const val KEY_TARGET_PHOTO_COUNT = "target_photo_count"
    private const val KEY_CREATED_AT = "created_at"
    private const val KEY_LAST_CAPTURE_AT = "last_capture_at"
    private const val KEY_FOCUS_MODE = "focus_mode"
    private const val KEY_OUTPUT_FPS = "output_fps"
    private const val KEY_TIMESTAMP_OVERLAY = "timestamp_overlay"

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    /**
     * Records session parameters and sets active flag.
     * Uses commit() for immediate synchronous disk write.
     */
    fun recordSessionStart(context: Context, session: TimelapseSession) {
        try {
            getPrefs(context).edit()
                .putBoolean(KEY_IS_ACTIVE, true)
                .putString(KEY_SESSION_ID, session.id)
                .putString(KEY_SESSION_TITLE, session.title)
                .putString(KEY_TARGET_DIRECTORY, session.folderPath)
                .putInt(KEY_CAPTURED_COUNT, session.capturedCount)
                .putInt(KEY_INTERVAL_SECONDS, session.intervalSeconds)
                .putInt(KEY_DURATION_MINUTES, session.durationMinutes)
                .putInt(KEY_TARGET_PHOTO_COUNT, session.targetPhotoCount)
                .putLong(KEY_CREATED_AT, session.createdAt)
                .putLong(KEY_LAST_CAPTURE_AT, session.lastCaptureAt)
                .putString(KEY_FOCUS_MODE, session.focusMode.name)
                .putInt(KEY_OUTPUT_FPS, session.outputFps)
                .putBoolean(KEY_TIMESTAMP_OVERLAY, session.enableTimestampOverlay)
                .commit()
            Log.d(TAG, "Recorded session start: ${session.id} at ${session.folderPath} (focus: ${session.focusMode}, fps: ${session.outputFps}, watermark: ${session.enableTimestampOverlay})")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to record session start: ${e.message}", e)
        }
    }

    /**
     * Records every frame count update immediately to SharedPreferences using commit().
     * Guarantees power-loss persistence even if phone dies milliseconds later.
     */
    fun recordFrameCaptured(context: Context, capturedCount: Int, lastImagePath: String?) {
        try {
            getPrefs(context).edit()
                .putInt(KEY_CAPTURED_COUNT, capturedCount)
                .putLong(KEY_LAST_CAPTURE_AT, System.currentTimeMillis())
                .commit()
            Log.d(TAG, "Updated recovery frame count to: $capturedCount")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to persist captured frame state: ${e.message}", e)
        }
    }

    /**
     * Clears active flag when session is intentionally stopped, completed, or discarded.
     */
    fun clearActiveSession(context: Context) {
        try {
            getPrefs(context).edit()
                .putBoolean(KEY_IS_ACTIVE, false)
                .commit()
            Log.d(TAG, "Cleared active session recovery flag.")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to clear active session flag: ${e.message}", e)
        }
    }

    data class RecoverableSession(
        val sessionId: String,
        val title: String,
        val folderPath: String,
        val capturedCount: Int,
        val intervalSeconds: Int,
        val durationMinutes: Int,
        val targetPhotoCount: Int,
        val createdAt: Long,
        val actualFileCount: Int,
        val focusMode: com.example.timelapse.model.TimelapseFocusMode = com.example.timelapse.model.TimelapseFocusMode.AUTO,
        val outputFps: Int = 30,
        val enableTimestampOverlay: Boolean = true
    )

    /**
     * Checks if an interrupted session exists (active flag was left true and directory has frames).
     */
    fun checkInterruptedSession(context: Context): RecoverableSession? {
        val prefs = getPrefs(context)
        val isActive = prefs.getBoolean(KEY_IS_ACTIVE, false)
        if (!isActive) return null

        val sessionId = prefs.getString(KEY_SESSION_ID, null) ?: return null
        val folderPath = prefs.getString(KEY_TARGET_DIRECTORY, null) ?: return null
        val dir = File(folderPath)

        if (!dir.exists() || !dir.isDirectory) {
            clearActiveSession(context)
            return null
        }

        val imageFiles = dir.listFiles { file ->
            file.name.matches(Regex("img_\\d{4}\\.jpg"))
        } ?: emptyArray()

        if (imageFiles.isEmpty()) {
            clearActiveSession(context)
            return null
        }

        val recordedCount = prefs.getInt(KEY_CAPTURED_COUNT, imageFiles.size)
        val actualCount = imageFiles.size
        val focusModeName = prefs.getString(KEY_FOCUS_MODE, null)
        val focusMode = focusModeName?.let {
            try {
                com.example.timelapse.model.TimelapseFocusMode.valueOf(it)
            } catch (e: Exception) {
                com.example.timelapse.model.TimelapseFocusMode.AUTO
            }
        } ?: com.example.timelapse.model.TimelapseFocusMode.AUTO

        return RecoverableSession(
            sessionId = sessionId,
            title = prefs.getString(KEY_SESSION_TITLE, "Interrupted Session") ?: "Interrupted Session",
            folderPath = folderPath,
            capturedCount = recordedCount.coerceAtLeast(actualCount),
            intervalSeconds = prefs.getInt(KEY_INTERVAL_SECONDS, 10),
            durationMinutes = prefs.getInt(KEY_DURATION_MINUTES, 60),
            targetPhotoCount = prefs.getInt(KEY_TARGET_PHOTO_COUNT, actualCount),
            createdAt = prefs.getLong(KEY_CREATED_AT, System.currentTimeMillis()),
            actualFileCount = actualCount,
            focusMode = focusMode,
            outputFps = prefs.getInt(KEY_OUTPUT_FPS, 30),
            enableTimestampOverlay = prefs.getBoolean(KEY_TIMESTAMP_OVERLAY, true)
        )
    }
}
