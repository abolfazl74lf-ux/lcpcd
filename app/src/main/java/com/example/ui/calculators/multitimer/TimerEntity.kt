package com.example.ui.calculators.multitimer

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class TimerState {
    IDLE, RUNNING, PAUSED, RINGING, FINISHED
}

enum class TimerDisplayUnit(
    val label: String,
    val suffix: String,
    val toMillisFactor: Double
) {
    HOURS("Hours (h)", "h", 3_600_000.0),
    MINUTES("Minutes (m)", "m", 60_000.0),
    SECONDS("Seconds (s)", "s", 1_000.0)
}

@Entity(tableName = "lab_timers")
data class TimerEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val totalDurationMs: Long,
    val remainingDurationMs: Long,
    val displayUnit: TimerDisplayUnit = TimerDisplayUnit.SECONDS,
    val targetEndTimeMs: Long? = null,
    val state: TimerState = TimerState.IDLE,
    val isRinging: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
