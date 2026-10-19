package com.example.ui.calculators.multitimer

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class TimerState {
    IDLE, RUNNING, PAUSED, FINISHED
}

@Entity(tableName = "lab_timers")
data class TimerEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val totalDurationMs: Long,
    val remainingDurationMs: Long,
    val targetEndTimeMs: Long? = null,
    val state: TimerState = TimerState.IDLE,
    val createdAt: Long = System.currentTimeMillis()
)
