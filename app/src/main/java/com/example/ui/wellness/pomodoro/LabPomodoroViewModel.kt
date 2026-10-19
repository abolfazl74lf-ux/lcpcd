package com.example.ui.wellness.pomodoro

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PomodoroMode(val title: String, val defaultMinutes: Int) {
    FOCUS("Focus Session", 25),
    SHORT_BREAK("Short Break", 5),
    LONG_BREAK("Long Break", 15)
}

enum class TimerStatus {
    IDLE,
    RUNNING,
    PAUSED,
    COMPLETED
}

data class IncubationPreset(
    val id: String,
    val name: String,
    val durationMinutes: Int,
    val description: String
)

val INCUBATION_PRESETS = listOf(
    IncubationPreset("western_pri", "Primary Antibody (Western)", 120, "4°C overnight or 2h at RT"),
    IncubationPreset("western_sec", "Secondary Antibody (Western)", 60, "1h at room temperature"),
    IncubationPreset("membrane_block", "Membrane Blocking (BSA/Milk)", 60, "5% BSA or non-fat milk in TBST"),
    IncubationPreset("agarose_gel", "Agarose Gel Electrophoresis", 35, "100V in 1X TAE buffer"),
    IncubationPreset("pcr_run", "PCR Thermal Cycler Protocol", 90, "Standard 30-cycle amplification"),
    IncubationPreset("digest_react", "Restriction Enzyme Digest", 60, "37°C water bath or heating block"),
    IncubationPreset("ligation", "T4 DNA Ligation", 15, "Rapid ligation at room temp"),
    IncubationPreset("trypsin", "Cell Detachment (Trypsin-EDTA)", 4, "37°C incubator observation"),
    IncubationPreset("centrifuge", "Benchtop Centrifuge Spin", 10, "High-speed pellet separation")
)

data class PomodoroUiState(
    val currentMode: PomodoroMode = PomodoroMode.FOCUS,
    val timerStatus: TimerStatus = TimerStatus.IDLE,
    val totalSecondsRemaining: Int = 25 * 60,
    val initialTotalSeconds: Int = 25 * 60,
    val completedSessions: Int = 0,
    
    // Linked Incubation Timer
    val incubationEnabled: Boolean = false,
    val selectedIncubationName: String = "Primary Antibody (Western)",
    val incubationSecondsRemaining: Int = 120 * 60,
    val initialIncubationSeconds: Int = 120 * 60,
    val incubationStatus: TimerStatus = TimerStatus.IDLE,
    val incubationAlertMessage: String? = null
)

class LabPomodoroViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(PomodoroUiState())
    val uiState: StateFlow<PomodoroUiState> = _uiState.asStateFlow()

    private var pomodoroJob: Job? = null
    private var incubationJob: Job? = null

    fun selectMode(mode: PomodoroMode) {
        pausePomodoro()
        val seconds = mode.defaultMinutes * 60
        _uiState.update {
            it.copy(
                currentMode = mode,
                timerStatus = TimerStatus.IDLE,
                totalSecondsRemaining = seconds,
                initialTotalSeconds = seconds
            )
        }
    }

    fun startPomodoro() {
        if (_uiState.value.totalSecondsRemaining <= 0) {
            val seconds = _uiState.value.currentMode.defaultMinutes * 60
            _uiState.update { it.copy(totalSecondsRemaining = seconds, initialTotalSeconds = seconds) }
        }
        _uiState.update { it.copy(timerStatus = TimerStatus.RUNNING) }
        pomodoroJob?.cancel()
        pomodoroJob = viewModelScope.launch {
            while (_uiState.value.totalSecondsRemaining > 0 && _uiState.value.timerStatus == TimerStatus.RUNNING) {
                delay(1000L)
                _uiState.update { state ->
                    val next = state.totalSecondsRemaining - 1
                    if (next <= 0) {
                        val isFocus = state.currentMode == PomodoroMode.FOCUS
                        val newCompleted = if (isFocus) state.completedSessions + 1 else state.completedSessions
                        val nextMode = if (isFocus) {
                            if ((newCompleted % 4) == 0) PomodoroMode.LONG_BREAK else PomodoroMode.SHORT_BREAK
                        } else {
                            PomodoroMode.FOCUS
                        }
                        val nextSeconds = nextMode.defaultMinutes * 60
                        state.copy(
                            currentMode = nextMode,
                            timerStatus = TimerStatus.COMPLETED,
                            totalSecondsRemaining = nextSeconds,
                            initialTotalSeconds = nextSeconds,
                            completedSessions = newCompleted
                        )
                    } else {
                        state.copy(totalSecondsRemaining = next)
                    }
                }
            }
        }
    }

    fun pausePomodoro() {
        pomodoroJob?.cancel()
        _uiState.update { it.copy(timerStatus = TimerStatus.PAUSED) }
    }

    fun resetPomodoro() {
        pomodoroJob?.cancel()
        val seconds = _uiState.value.currentMode.defaultMinutes * 60
        _uiState.update {
            it.copy(
                timerStatus = TimerStatus.IDLE,
                totalSecondsRemaining = seconds,
                initialTotalSeconds = seconds
            )
        }
    }

    fun addFiveMinutes() {
        _uiState.update {
            val updated = it.totalSecondsRemaining + 300
            val updatedInitial = maxOf(it.initialTotalSeconds, updated)
            it.copy(totalSecondsRemaining = updated, initialTotalSeconds = updatedInitial)
        }
    }

    fun skipSession() {
        pomodoroJob?.cancel()
        val nextMode = if (_uiState.value.currentMode == PomodoroMode.FOCUS) {
            PomodoroMode.SHORT_BREAK
        } else {
            PomodoroMode.FOCUS
        }
        selectMode(nextMode)
    }

    // Incubation Sync Controls
    fun toggleIncubation(enabled: Boolean) {
        _uiState.update { it.copy(incubationEnabled = enabled) }
        if (!enabled) {
            pauseIncubation()
        }
    }

    fun setIncubationPreset(preset: IncubationPreset) {
        pauseIncubation()
        val seconds = preset.durationMinutes * 60
        _uiState.update {
            it.copy(
                selectedIncubationName = preset.name,
                incubationSecondsRemaining = seconds,
                initialIncubationSeconds = seconds,
                incubationStatus = TimerStatus.IDLE,
                incubationAlertMessage = null
            )
        }
    }

    fun setCustomIncubationMinutes(minutes: Int) {
        val safeMin = minutes.coerceIn(1, 1440)
        pauseIncubation()
        val seconds = safeMin * 60
        _uiState.update {
            it.copy(
                selectedIncubationName = "Custom Lab Incubation ($safeMin min)",
                incubationSecondsRemaining = seconds,
                initialIncubationSeconds = seconds,
                incubationStatus = TimerStatus.IDLE,
                incubationAlertMessage = null
            )
        }
    }

    fun startIncubation() {
        _uiState.update { it.copy(incubationStatus = TimerStatus.RUNNING, incubationAlertMessage = null) }
        incubationJob?.cancel()
        incubationJob = viewModelScope.launch {
            while (_uiState.value.incubationSecondsRemaining > 0 && _uiState.value.incubationStatus == TimerStatus.RUNNING) {
                delay(1000L)
                _uiState.update { state ->
                    val next = state.incubationSecondsRemaining - 1
                    if (next <= 0) {
                        state.copy(
                            incubationSecondsRemaining = 0,
                            incubationStatus = TimerStatus.COMPLETED,
                            incubationAlertMessage = "Incubation finished for ${state.selectedIncubationName}! Transfer or harvest your samples now."
                        )
                    } else {
                        state.copy(incubationSecondsRemaining = next)
                    }
                }
            }
        }
    }

    fun pauseIncubation() {
        incubationJob?.cancel()
        _uiState.update { it.copy(incubationStatus = TimerStatus.PAUSED) }
    }

    fun resetIncubation() {
        incubationJob?.cancel()
        _uiState.update {
            it.copy(
                incubationSecondsRemaining = it.initialIncubationSeconds,
                incubationStatus = TimerStatus.IDLE,
                incubationAlertMessage = null
            )
        }
    }

    fun dismissIncubationAlert() {
        _uiState.update { it.copy(incubationAlertMessage = null) }
    }

    override fun onCleared() {
        super.onCleared()
        pomodoroJob?.cancel()
        incubationJob?.cancel()
    }
}
