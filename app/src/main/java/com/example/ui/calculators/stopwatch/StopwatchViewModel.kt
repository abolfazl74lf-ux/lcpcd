package com.example.ui.calculators.stopwatch

import android.app.Application
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale

val Context.stopwatchDataStore: DataStore<Preferences> by preferencesDataStore(name = "stopwatch_prefs")

data class SubTimer(
    val id: Int,
    val name: String,
    val isRunning: Boolean = true,
    val accumulatedTime: Long = 0L,
    val lastStartTime: Long = 0L
)

class StopwatchViewModel(application: Application) : AndroidViewModel(application) {
    private val dataStore = application.stopwatchDataStore
    private val gson = Gson()

    companion object {
        val IS_RUNNING = booleanPreferencesKey("is_running")
        val START_TIME = longPreferencesKey("start_time")
        val ACCUMULATED_TIME = longPreferencesKey("accumulated_time")
        val SUB_TIMERS = stringPreferencesKey("sub_timers")
        val NEXT_ID = intPreferencesKey("next_id")
    }

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    private val _mainElapsedTime = MutableStateFlow(0L)
    val mainElapsedTime: StateFlow<Long> = _mainElapsedTime.asStateFlow()

    private val _subTimers = MutableStateFlow<List<SubTimer>>(emptyList())
    val subTimers: StateFlow<List<SubTimer>> = _subTimers.asStateFlow()

    private val _globalTick = MutableStateFlow(System.currentTimeMillis())
    val globalTick: StateFlow<Long> = _globalTick.asStateFlow()

    private var tickerJob: Job? = null
    private var startTime = 0L
    private var accumulatedTime = 0L
    private var nextId = 1

    init {
        viewModelScope.launch {
            val prefs = dataStore.data.first()
            val savedIsRunning = prefs[IS_RUNNING] ?: false
            startTime = prefs[START_TIME] ?: 0L
            accumulatedTime = prefs[ACCUMULATED_TIME] ?: 0L
            nextId = prefs[NEXT_ID] ?: 1

            val savedSubTimersJson = prefs[SUB_TIMERS]
            if (!savedSubTimersJson.isNullOrEmpty()) {
                val listType = object : TypeToken<List<SubTimer>>() {}.type
                try {
                    val timers: List<SubTimer> = gson.fromJson(savedSubTimersJson, listType)
                    _subTimers.value = timers
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            if (savedIsRunning || _subTimers.value.any { it.isRunning }) {
                _isRunning.value = savedIsRunning
                ensureTicker()
            } else {
                _isRunning.value = false
                _mainElapsedTime.value = accumulatedTime
            }
        }
    }

    private fun ensureTicker() {
        if (tickerJob?.isActive == true) return
        tickerJob = viewModelScope.launch {
            while (true) {
                val now = System.currentTimeMillis()
                if (_isRunning.value) {
                    _mainElapsedTime.value = accumulatedTime + (now - startTime)
                }
                _globalTick.value = now

                if (!_isRunning.value && _subTimers.value.none { it.isRunning }) {
                    tickerJob?.cancel()
                    tickerJob = null
                    break
                }
                delay(10)
            }
        }
    }

    fun start() {
        if (_isRunning.value) return
        startTime = System.currentTimeMillis()
        _isRunning.value = true
        ensureTicker()
        saveState()
    }

    fun pause() {
        if (!_isRunning.value) return
        accumulatedTime += System.currentTimeMillis() - startTime
        _mainElapsedTime.value = accumulatedTime
        _isRunning.value = false
        // ensureTicker will automatically terminate itself in its next loop if no sub-timers are running
        saveState()
    }

    fun reset() {
        pause()
        accumulatedTime = 0L
        _mainElapsedTime.value = 0L
        _subTimers.value = emptyList()
        nextId = 1
        saveState()
    }

    fun addLap() {
        if (_subTimers.value.size >= 45) return
        
        val newTimer = SubTimer(
            id = nextId++,
            name = "Sample ${_subTimers.value.size + 1}",
            isRunning = true,
            accumulatedTime = 0L,
            lastStartTime = System.currentTimeMillis()
        )
        
        _subTimers.value = listOf(newTimer) + _subTimers.value
        ensureTicker()
        saveState()
    }

    fun toggleSubTimer(id: Int) {
        val now = System.currentTimeMillis()
        _subTimers.value = _subTimers.value.map {
            if (it.id == id) {
                if (it.isRunning) {
                    it.copy(isRunning = false, accumulatedTime = it.accumulatedTime + (now - it.lastStartTime))
                } else {
                    it.copy(isRunning = true, lastStartTime = now)
                }
            } else {
                it
            }
        }
        ensureTicker()
        saveState()
    }

    fun removeSubTimer(id: Int) {
        _subTimers.value = _subTimers.value.filter { it.id != id }
        saveState()
    }

    fun updateSubTimerName(id: Int, newName: String) {
        _subTimers.value = _subTimers.value.map {
            if (it.id == id) it.copy(name = newName) else it
        }
        saveState()
    }

    private fun saveState() {
        viewModelScope.launch {
            dataStore.edit { prefs ->
                prefs[IS_RUNNING] = _isRunning.value
                prefs[START_TIME] = startTime
                prefs[ACCUMULATED_TIME] = accumulatedTime
                prefs[SUB_TIMERS] = gson.toJson(_subTimers.value)
                prefs[NEXT_ID] = nextId
            }
        }
    }

    // Helper for UI to format time (MM:SS or HH:MM:SS if it exceeds an hour)
    fun formatTime(millis: Long): String {
        val totalSeconds = millis / 1000
        val h = totalSeconds / 3600
        val m = (totalSeconds % 3600) / 60
        val s = totalSeconds % 60
        return if (h > 0) {
            String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.US, "%02d:%02d", m, s)
        }
    }

    fun formatTimeSeconds(seconds: Long): String {
        val m = seconds / 60
        val s = seconds % 60
        return String.format(Locale.US, "%02d:%02d", m, s)
    }


    fun generateStopwatchReport(mainTimerMillis: Long, sampleTimers: List<SubTimer>): String {
        val formatter = java.time.format.DateTimeFormatter.ofLocalizedDateTime(java.time.format.FormatStyle.MEDIUM)
            .withLocale(java.util.Locale.getDefault())
            .withZone(java.time.ZoneId.systemDefault())
        
        val now = System.currentTimeMillis()

        if (sampleTimers.isEmpty()) {
            return buildString {
                append("⏱️ LAB STOPWATCH REPORT\n")
                append("Generated: ${formatter.format(java.time.Instant.now())}\n\n")
                append("Main Timer: ${formatTime(mainTimerMillis)}\n\n")
                append("Note: No sample sub-timers were recorded.")
            }
        }

        val activeCount = sampleTimers.count { it.isRunning }
        val totalSamples = sampleTimers.size

        val durations = sampleTimers.map { 
            if (it.isRunning) it.accumulatedTime + (now - it.lastStartTime) else it.accumulatedTime 
        }

        val avgMillis = if (durations.isNotEmpty()) durations.average().toLong() else 0L
        val maxMillis = durations.maxOrNull() ?: 0L
        val minMillis = durations.minOrNull() ?: 0L

        return buildString {
            append("⏱️ LAB STOPWATCH REPORT\n")
            append("Generated: ${formatter.format(java.time.Instant.now())}\n")
            append("Main Timer: ${formatTime(mainTimerMillis)}\n\n")

            append("📈 SUMMARY:\n")
            append("- Total Samples: $activeCount/$totalSamples active\n")
            append("- Average Time: ${formatTime(avgMillis)}\n")
            append("- Longest Time: ${formatTime(maxMillis)}\n")
            append("- Shortest Time: ${formatTime(minMillis)}\n\n")

            append("📝 SAMPLE TIMERS:\n")
            sampleTimers.forEachIndexed { index, sample ->
                val duration = durations[index]
                val state = if (sample.isRunning) "Running" else "Paused"
                append("${index + 1}. ${sample.name}\n")
                append("   • Duration: ${formatTime(duration)}\n")
                append("   • State: $state\n")
                if (index < sampleTimers.size - 1) append("\n")
            }
        }
    }
}
