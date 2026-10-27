package com.example.ui.wellness.timeline

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject

object LabTimelineSessionManager {

    private const val PREFS_NAME = "labcalc_wellness"
    private const val KEY_ACTIVE_SESSION = "labcalc_active_session"

    private var prefs: SharedPreferences? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tickerJob: Job? = null

    private val _activeSession = MutableStateFlow<ActiveSessionState?>(null)
    val activeSession: StateFlow<ActiveSessionState?> = _activeSession.asStateFlow()

    private val _elapsedSeconds = MutableStateFlow(0)
    val elapsedSeconds: StateFlow<Int> = _elapsedSeconds.asStateFlow()

    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            loadActiveSession()
        }
    }

    private fun getPrefs(context: Context? = null): SharedPreferences? {
        if (prefs == null && context != null) {
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            loadActiveSession()
        }
        return prefs
    }

    private fun loadActiveSession() {
        val jsonStr = prefs?.getString(KEY_ACTIVE_SESSION, null)
        if (!jsonStr.isNullOrBlank()) {
            try {
                val json = JSONObject(jsonStr)
                val session = ActiveSessionState.fromJson(json)
                _activeSession.value = session
                val currentElapsed = session.calculateElapsedSeconds()
                _elapsedSeconds.value = currentElapsed

                if (session.isRunning) {
                    startTicker()
                }
            } catch (_: Exception) {
                _activeSession.value = null
                _elapsedSeconds.value = 0
            }
        } else {
            _activeSession.value = null
            _elapsedSeconds.value = 0
        }
    }

    private fun persist(session: ActiveSessionState?) {
        val p = prefs ?: return
        if (session != null) {
            try {
                p.edit().putString(KEY_ACTIVE_SESSION, session.toJson().toString()).apply()
            } catch (_: Exception) {}
        } else {
            p.edit().remove(KEY_ACTIVE_SESSION).apply()
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (true) {
                delay(1000L)
                val currentSession = _activeSession.value
                if (currentSession != null && currentSession.isRunning) {
                    val newElapsed = currentSession.calculateElapsedSeconds()
                    _elapsedSeconds.value = newElapsed
                } else {
                    break
                }
            }
        }
    }

    fun startOrResume(routineId: String, context: Context? = null) {
        getPrefs(context)
        val now = System.currentTimeMillis()
        val current = _activeSession.value

        val updated = if (current != null && current.routineId == routineId) {
            current.copy(
                isRunning = true,
                startTimestamp = now,
                lastSavedAt = now
            )
        } else {
            ActiveSessionState(
                routineId = routineId,
                isRunning = true,
                startTimestamp = now,
                accumulatedSeconds = 0,
                notifiedEventIds = emptyList(),
                lastSavedAt = now
            )
        }

        _activeSession.value = updated
        _elapsedSeconds.value = updated.calculateElapsedSeconds()
        persist(updated)
        startTicker()
    }

    fun pause(context: Context? = null) {
        getPrefs(context)
        tickerJob?.cancel()
        val current = _activeSession.value ?: return
        val now = System.currentTimeMillis()
        val exactElapsed = current.calculateElapsedSeconds()

        val updated = current.copy(
            isRunning = false,
            accumulatedSeconds = exactElapsed,
            lastSavedAt = now
        )

        _activeSession.value = updated
        _elapsedSeconds.value = exactElapsed
        persist(updated)
    }

    fun reset(context: Context? = null) {
        getPrefs(context)
        tickerJob?.cancel()
        _activeSession.value = null
        _elapsedSeconds.value = 0
        persist(null)
    }

    fun jumpSeconds(deltaSeconds: Int, context: Context? = null) {
        getPrefs(context)
        val current = _activeSession.value ?: return
        val now = System.currentTimeMillis()
        val currentElapsed = current.calculateElapsedSeconds()
        val targetElapsed = maxOf(0, currentElapsed + deltaSeconds)

        val updated = if (current.isRunning) {
            current.copy(
                startTimestamp = now,
                accumulatedSeconds = targetElapsed,
                lastSavedAt = now
            )
        } else {
            current.copy(
                accumulatedSeconds = targetElapsed,
                lastSavedAt = now
            )
        }

        _activeSession.value = updated
        _elapsedSeconds.value = targetElapsed
        persist(updated)
    }

    fun setMinute(minute: Int, context: Context? = null) {
        getPrefs(context)
        val current = _activeSession.value ?: return
        val now = System.currentTimeMillis()
        val targetElapsed = maxOf(0, minute * 60)

        val updated = if (current.isRunning) {
            current.copy(
                startTimestamp = now,
                accumulatedSeconds = targetElapsed,
                lastSavedAt = now
            )
        } else {
            current.copy(
                accumulatedSeconds = targetElapsed,
                lastSavedAt = now
            )
        }

        _activeSession.value = updated
        _elapsedSeconds.value = targetElapsed
        persist(updated)
    }

    fun markEventNotified(eventId: String, context: Context? = null) {
        getPrefs(context)
        val current = _activeSession.value ?: return
        if (current.notifiedEventIds.contains(eventId)) return

        val updatedList = current.notifiedEventIds + eventId
        val updated = current.copy(
            notifiedEventIds = updatedList,
            lastSavedAt = System.currentTimeMillis()
        )
        _activeSession.value = updated
        persist(updated)
    }

    fun formatTime(totalSeconds: Int): String {
        val h = totalSeconds / 3600
        val m = (totalSeconds % 3600) / 60
        val s = totalSeconds % 60
        return String.format("%02d:%02d:%02d", h, m, s)
    }
}
