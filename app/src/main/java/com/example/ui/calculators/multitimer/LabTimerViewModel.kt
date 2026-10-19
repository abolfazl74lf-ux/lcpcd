package com.example.ui.calculators.multitimer

import android.app.AlarmManager
import android.app.Application
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.DatabaseProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.max

class LabTimerViewModel(application: Application) : AndroidViewModel(application) {

    private val timerDao = DatabaseProvider.getDatabase(application).timerDao()
    private val alarmManager = application.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    val timers: StateFlow<List<TimerEntity>> = timerDao.getAllTimers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // A fast ticker purely for UI updates, ticks every 50ms
    private val _currentTimeMs = MutableStateFlow(System.currentTimeMillis())
    val currentTimeMs: StateFlow<Long> = _currentTimeMs.asStateFlow()

    init {
        viewModelScope.launch {
            while (true) {
                _currentTimeMs.value = System.currentTimeMillis()
                delay(50)
            }
        }
    }

    fun addTimer(title: String, durationMs: Long) {
        viewModelScope.launch {
            val newTimer = TimerEntity(
                title = title,
                totalDurationMs = durationMs,
                remainingDurationMs = durationMs,
                state = TimerState.IDLE
            )
            timerDao.insertTimer(newTimer)
        }
    }

    fun deleteTimer(timer: TimerEntity) {
        viewModelScope.launch {
            cancelAlarm(timer.id)
            timerDao.deleteTimer(timer)
        }
    }

    fun startTimer(timer: TimerEntity) {
        viewModelScope.launch {
            if (timer.state == TimerState.RUNNING || timer.remainingDurationMs <= 0) return@launch

            val now = System.currentTimeMillis()
            val targetEndMs = now + timer.remainingDurationMs
            val updatedTimer = timer.copy(
                state = TimerState.RUNNING,
                targetEndTimeMs = targetEndMs
            )
            timerDao.updateTimer(updatedTimer)
            scheduleAlarm(updatedTimer)
        }
    }

    fun pauseTimer(timer: TimerEntity) {
        viewModelScope.launch {
            if (timer.state != TimerState.RUNNING) return@launch

            val now = System.currentTimeMillis()
            val remaining = timer.targetEndTimeMs?.let { max(0L, it - now) } ?: timer.remainingDurationMs
            
            val updatedTimer = timer.copy(
                state = TimerState.PAUSED,
                remainingDurationMs = remaining,
                targetEndTimeMs = null
            )
            timerDao.updateTimer(updatedTimer)
            cancelAlarm(timer.id)
        }
    }

    fun resetTimer(timer: TimerEntity) {
        viewModelScope.launch {
            cancelAlarm(timer.id)
            val updatedTimer = timer.copy(
                state = TimerState.IDLE,
                remainingDurationMs = timer.totalDurationMs,
                targetEndTimeMs = null
            )
            timerDao.updateTimer(updatedTimer)
        }
    }

    private fun scheduleAlarm(timer: TimerEntity) {
        val targetEndMs = timer.targetEndTimeMs ?: return
        val intent = Intent(getApplication(), TimerAlarmReceiver::class.java).apply {
            putExtra("TIMER_ID", timer.id)
            putExtra("TIMER_TITLE", timer.title)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            getApplication(),
            timer.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, targetEndMs, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, targetEndMs, pendingIntent)
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, targetEndMs, pendingIntent)
        } else {
            alarmManager.setExact(AlarmManager.RTC_WAKEUP, targetEndMs, pendingIntent)
        }
    }

    private fun cancelAlarm(timerId: Long) {
        val intent = Intent(getApplication(), TimerAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            getApplication(),
            timerId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }
}
