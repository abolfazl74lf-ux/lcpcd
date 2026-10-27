package com.example.ui.calculators.multitimer

import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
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
    private val notificationManager =
        application.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private var mediaPlayer: MediaPlayer? = null
    private var isPlayingAlarmAudio = false

    val timers: StateFlow<List<TimerEntity>> = timerDao.getAllTimers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // A fast ticker purely for UI updates and zero-crossing detection, ticks every 50ms
    private val _currentTimeMs = MutableStateFlow(System.currentTimeMillis())
    val currentTimeMs: StateFlow<Long> = _currentTimeMs.asStateFlow()

    init {
        viewModelScope.launch {
            while (true) {
                val now = System.currentTimeMillis()
                _currentTimeMs.value = now

                // Check if any running timer has reached 0
                val currentList = timers.value
                var triggeredAny = false
                for (timer in currentList) {
                    if (timer.state == TimerState.RUNNING &&
                        timer.targetEndTimeMs != null &&
                        now >= timer.targetEndTimeMs
                    ) {
                        val ringingTimer = timer.copy(
                            state = TimerState.RINGING,
                            isRinging = true,
                            remainingDurationMs = 0L,
                            targetEndTimeMs = null
                        )
                        timerDao.updateTimer(ringingTimer)
                        triggeredAny = true
                    }
                }
                if (triggeredAny) {
                    startAlarmSoundAndVibration()
                }
                delay(50)
            }
        }

        // Sync alarm playback state with database changes (e.g., triggered by BroadcastReceiver)
        viewModelScope.launch {
            timers.collect { list ->
                val anyRinging = list.any { it.isRinging || it.state == TimerState.RINGING }
                if (anyRinging && !isPlayingAlarmAudio) {
                    startAlarmSoundAndVibration()
                } else if (!anyRinging && isPlayingAlarmAudio) {
                    stopAlarmSoundAndVibration()
                }
            }
        }
    }

    fun addTimer(
        title: String,
        durationMs: Long,
        displayUnit: TimerDisplayUnit = TimerDisplayUnit.SECONDS
    ) {
        viewModelScope.launch {
            val newTimer = TimerEntity(
                title = title,
                totalDurationMs = durationMs,
                remainingDurationMs = durationMs,
                displayUnit = displayUnit,
                state = TimerState.IDLE,
                isRinging = false
            )
            timerDao.insertTimer(newTimer)
        }
    }

    fun deleteTimer(timer: TimerEntity) {
        viewModelScope.launch {
            cancelAlarm(timer.id)
            notificationManager.cancel(timer.id.toInt())
            timerDao.deleteTimer(timer)
            if (timers.value.none { it.id != timer.id && (it.isRinging || it.state == TimerState.RINGING) }) {
                stopAlarmSoundAndVibration()
            }
        }
    }

    fun startTimer(timer: TimerEntity) {
        viewModelScope.launch {
            if (timer.state == TimerState.RUNNING) return@launch
            val durationToRun = if (timer.remainingDurationMs <= 0L) {
                timer.totalDurationMs
            } else {
                timer.remainingDurationMs
            }
            if (durationToRun <= 0L) return@launch

            val now = System.currentTimeMillis()
            val targetEndMs = now + durationToRun
            val updatedTimer = timer.copy(
                state = TimerState.RUNNING,
                isRinging = false,
                remainingDurationMs = durationToRun,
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
                isRinging = false,
                remainingDurationMs = remaining,
                targetEndTimeMs = null
            )
            timerDao.updateTimer(updatedTimer)
            cancelAlarm(timer.id)
        }
    }

    fun dismissAlarm(timer: TimerEntity) {
        viewModelScope.launch {
            cancelAlarm(timer.id)
            notificationManager.cancel(timer.id.toInt())
            val completedTimer = timer.copy(
                state = TimerState.FINISHED,
                isRinging = false,
                remainingDurationMs = 0L,
                targetEndTimeMs = null
            )
            timerDao.updateTimer(completedTimer)

            // Stop MediaPlayer and vibration if no other timers are ringing
            val othersRinging = timers.value.any {
                it.id != timer.id && (it.isRinging || it.state == TimerState.RINGING)
            }
            if (!othersRinging) {
                stopAlarmSoundAndVibration()
            }
        }
    }

    fun resetTimer(timer: TimerEntity) {
        viewModelScope.launch {
            cancelAlarm(timer.id)
            notificationManager.cancel(timer.id.toInt())
            val updatedTimer = timer.copy(
                state = TimerState.IDLE,
                isRinging = false,
                remainingDurationMs = timer.totalDurationMs,
                targetEndTimeMs = null
            )
            timerDao.updateTimer(updatedTimer)
            val othersRinging = timers.value.any {
                it.id != timer.id && (it.isRinging || it.state == TimerState.RINGING)
            }
            if (!othersRinging) {
                stopAlarmSoundAndVibration()
            }
        }
    }

    private fun startAlarmSoundAndVibration() {
        val context = getApplication<Application>()
        try {
            if (mediaPlayer == null) {
                val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)

                if (alarmUri != null) {
                    mediaPlayer = MediaPlayer().apply {
                        setDataSource(context, alarmUri)
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_ALARM)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build()
                        )
                        isLooping = true
                        prepare()
                        start()
                    }
                }
            } else if (mediaPlayer?.isPlaying == false) {
                mediaPlayer?.start()
            }
            isPlayingAlarmAudio = true
        } catch (_: Exception) {
            isPlayingAlarmAudio = true
        }

        try {
            val vibrator = getVibrator(context)
            val pattern = longArrayOf(0L, 500L, 400L)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(pattern, 0)
            }
        } catch (_: Exception) {}
    }

    private fun stopAlarmSoundAndVibration() {
        try {
            mediaPlayer?.let { player ->
                if (player.isPlaying) {
                    player.stop()
                }
                player.release()
            }
        } catch (_: Exception) {
        } finally {
            mediaPlayer = null
            isPlayingAlarmAudio = false
        }

        try {
            getVibrator(getApplication())?.cancel()
        } catch (_: Exception) {}
    }

    private fun getVibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager =
                context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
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

    override fun onCleared() {
        super.onCleared()
        stopAlarmSoundAndVibration()
    }
}
