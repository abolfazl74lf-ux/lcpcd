package com.example.ui.audiologger

enum class DictationState {
    IDLE, PLAYING_LABEL, PAUSE_BETWEEN, PLAYING_DATA, PAUSE_AFTER_ROW, PAUSED
}

data class DictationStatus(
    val state: DictationState = DictationState.IDLE,
    val currentIndex: Int = 0,
    val currentLogId: Long? = null,
    val interStepDelayMs: Long = 1500L,
    val interRowDelayMs: Long = 3500L,
    val playbackSpeed: Float = 1.0f,
    val countdownMs: Long = 0L // Optional for UI updates during pause
)
