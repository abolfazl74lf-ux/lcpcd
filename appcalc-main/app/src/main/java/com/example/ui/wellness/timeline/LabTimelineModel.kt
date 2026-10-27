package com.example.ui.wellness.timeline

import org.json.JSONArray
import org.json.JSONObject

enum class TimelineTrack(val label: String, val defaultColor: String) {
    TRACK_A("Track A (Primary)", "#10B981"),
    TRACK_B("Track B (Parallel)", "#3B82F6"),
    TRACK_C("Track C (Background)", "#8B5CF6");

    companion object {
        fun fromLabel(label: String): TimelineTrack {
            return entries.find { it.label.equals(label, ignoreCase = true) } ?: TRACK_A
        }
    }
}

enum class TimelineSessionStatus {
    IDLE,
    RUNNING,
    PAUSED
}

enum class TimelineViewMode {
    GANTT_CHART,
    TASK_CARDS
}

enum class TaskState {
    UPCOMING,
    ACTIVE,
    COMPLETED
}

data class TimelineTask(
    val id: String,
    val title: String,
    val description: String? = null,
    val startMinute: Int,
    val durationMinutes: Int,
    val track: String = TimelineTrack.TRACK_A.label,
    val color: String = "#10B981"
) {
    val endMinute: Int
        get() = startMinute + maxOf(1, durationMinutes)

    fun getState(elapsedSeconds: Int): TaskState {
        val elapsedMin = elapsedSeconds / 60.0
        return when {
            elapsedMin < startMinute -> TaskState.UPCOMING
            elapsedMin >= endMinute -> TaskState.COMPLETED
            else -> TaskState.ACTIVE
        }
    }

    fun getProgress(elapsedSeconds: Int): Float {
        val elapsedMin = elapsedSeconds / 60.0
        if (elapsedMin <= startMinute) return 0f
        if (elapsedMin >= endMinute) return 1f
        val dur = maxOf(1, durationMinutes).toFloat()
        return ((elapsedMin - startMinute) / dur).toFloat().coerceIn(0f, 1f)
    }

    fun getRemainingSeconds(elapsedSeconds: Int): Int {
        val endSec = endMinute * 60
        return maxOf(0, endSec - elapsedSeconds)
    }

    fun getSecondsUntilStart(elapsedSeconds: Int): Int {
        val startSec = startMinute * 60
        return maxOf(0, startSec - elapsedSeconds)
    }

    fun toJson(): JSONObject {
        return JSONObject().apply {
            put("id", id)
            put("title", title)
            if (description != null) put("description", description)
            put("startMinute", startMinute)
            put("durationMinutes", durationMinutes)
            put("track", track)
            put("color", color)
        }
    }

    companion object {
        fun fromJson(json: JSONObject): TimelineTask {
            return TimelineTask(
                id = json.optString("id", "task_${System.currentTimeMillis()}"),
                title = json.optString("title", "Untitled Task"),
                description = if (json.has("description")) json.optString("description") else null,
                startMinute = json.optInt("startMinute", 0),
                durationMinutes = json.optInt("durationMinutes", 15),
                track = json.optString("track", TimelineTrack.TRACK_A.label),
                color = json.optString("color", "#10B981")
            )
        }
    }
}

data class LabTimelineRoutine(
    val id: String,
    val name: String,
    val description: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val tasks: List<TimelineTask> = emptyList()
) {
    val totalDurationMinutes: Int
        get() = tasks.maxOfOrNull { it.endMinute }?.let { maxOf(it, 30) } ?: 60

    fun toJson(): JSONObject {
        return JSONObject().apply {
            put("id", id)
            put("name", name)
            if (description != null) put("description", description)
            put("createdAt", createdAt)
            val arr = JSONArray()
            tasks.forEach { arr.put(it.toJson()) }
            put("tasks", arr)
        }
    }

    companion object {
        fun fromJson(json: JSONObject): LabTimelineRoutine {
            val taskList = mutableListOf<TimelineTask>()
            val arr = json.optJSONArray("tasks")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i)
                    if (item != null) {
                        taskList.add(TimelineTask.fromJson(item))
                    }
                }
            }
            return LabTimelineRoutine(
                id = json.optString("id", "routine_${System.currentTimeMillis()}"),
                name = json.optString("name", "Untitled Routine"),
                description = if (json.has("description")) json.optString("description") else null,
                createdAt = json.optLong("createdAt", System.currentTimeMillis()),
                tasks = taskList
            )
        }
    }
}

enum class TimelineAlertType {
    TASK_STARTED,
    TASK_COMPLETED
}

data class TimelineAlert(
    val id: String = "alert_${System.currentTimeMillis()}",
    val type: TimelineAlertType,
    val message: String,
    val taskTitle: String,
    val track: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class LabTimelineUiState(
    val routines: List<LabTimelineRoutine> = emptyList(),
    val selectedRoutineId: String = "",
    val sessionStatus: TimelineSessionStatus = TimelineSessionStatus.IDLE,
    val sessionStartTime: java.time.LocalTime = java.time.LocalTime.now(),
    val elapsedSeconds: Int = 0,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val activeAlert: TimelineAlert? = null,
    val viewMode: TimelineViewMode = TimelineViewMode.GANTT_CHART,
    val filterTrack: String? = null,
    val editingTask: TimelineTask? = null,
    val isAddingTask: Boolean = false,
    val editingRoutine: LabTimelineRoutine? = null,
    val isCreatingRoutine: Boolean = false
) {
    val currentRoutine: LabTimelineRoutine?
        get() = routines.find { it.id == selectedRoutineId } ?: routines.firstOrNull()
}

data class ActiveSessionState(
    val routineId: String,
    val isRunning: Boolean,
    val startTimestamp: Long,
    val accumulatedSeconds: Int,
    val notifiedEventIds: List<String> = emptyList(),
    val lastSavedAt: Long = System.currentTimeMillis()
) {
    fun calculateElapsedSeconds(): Int {
        return if (isRunning) {
            val deltaSec = maxOf(0L, (System.currentTimeMillis() - startTimestamp) / 1000L).toInt()
            accumulatedSeconds + deltaSec
        } else {
            accumulatedSeconds
        }
    }

    fun toJson(): JSONObject {
        return JSONObject().apply {
            put("routineId", routineId)
            put("isRunning", isRunning)
            put("startTimestamp", startTimestamp)
            put("accumulatedSeconds", accumulatedSeconds)
            val arr = JSONArray()
            notifiedEventIds.forEach { arr.put(it) }
            put("notifiedEventIds", arr)
            put("lastSavedAt", lastSavedAt)
        }
    }

    companion object {
        fun fromJson(json: JSONObject): ActiveSessionState {
            val eventsList = mutableListOf<String>()
            val arr = json.optJSONArray("notifiedEventIds")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    eventsList.add(arr.optString(i))
                }
            }
            return ActiveSessionState(
                routineId = json.optString("routineId"),
                isRunning = json.optBoolean("isRunning", false),
                startTimestamp = json.optLong("startTimestamp", System.currentTimeMillis()),
                accumulatedSeconds = json.optInt("accumulatedSeconds", 0),
                notifiedEventIds = eventsList,
                lastSavedAt = json.optLong("lastSavedAt", System.currentTimeMillis())
            )
        }
    }
}

