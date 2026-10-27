package com.example.timelapse.data

import android.content.Context
import android.os.Environment
import com.example.timelapse.model.SessionStatus
import com.example.timelapse.model.TimelapseSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File

class TimelapseRepository(private val context: Context) {
    private val _pastSessions = MutableStateFlow<List<TimelapseSession>>(emptyList())
    val pastSessions: StateFlow<List<TimelapseSession>> = _pastSessions.asStateFlow()

    suspend fun refreshSessions() = withContext(Dispatchers.IO) {
        val baseDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir
        val parentFolder = File(baseDir, "timelapse_sessions")
        if (!parentFolder.exists()) {
            parentFolder.mkdirs()
        }
        val sessionDirs = parentFolder.listFiles { f -> f.isDirectory } ?: emptyArray()

        val sessions = sessionDirs.mapNotNull { dir ->
            val images = dir.listFiles { file ->
                file.name.matches(Regex("img_\\d{4}\\.jpg"))
            }?.sortedBy { it.name } ?: emptyList()

            val videoFile = dir.listFiles { file ->
                file.name.endsWith(".mp4")
            }?.maxByOrNull { it.lastModified() }

            if (images.isNotEmpty() || videoFile != null) {
                val formattedTitle = if (dir.name.startsWith("TimeLapse_")) {
                    val raw = dir.name.removePrefix("TimeLapse_")
                    if (raw.length == 15 && raw[8] == '_') {
                        "${raw.substring(0, 4)}-${raw.substring(4, 6)}-${raw.substring(6, 8)} ${raw.substring(9, 11)}:${raw.substring(11, 13)}"
                    } else {
                        dir.name.replace("_", " ")
                    }
                } else {
                    dir.name.replace("session_", "Session ")
                }

                TimelapseSession(
                    id = dir.name,
                    title = formattedTitle,
                    intervalSeconds = 60,
                    durationMinutes = 60,
                    targetPhotoCount = images.size,
                    capturedCount = images.size,
                    status = SessionStatus.COMPLETED,
                    folderPath = dir.absolutePath,
                    videoPath = videoFile?.absolutePath,
                    createdAt = dir.lastModified(),
                    lastCapturedImagePath = images.lastOrNull()?.absolutePath
                )
            } else {
                null
            }
        }.sortedByDescending { it.createdAt }

        _pastSessions.value = sessions
    }

    suspend fun deleteSession(session: TimelapseSession) = withContext(Dispatchers.IO) {
        val dir = File(session.folderPath)
        if (dir.exists()) {
            dir.deleteRecursively()
        }
        refreshSessions()
    }
}
