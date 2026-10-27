package com.example.timelapse.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.timelapse.alarm.ACTION_ALARM_CAPTURE
import com.example.timelapse.service.TimelapseForegroundService

private const val TAG = "TimelapseAlarmReceiver"
private const val WAKELOCK_TAG = "LabCalcPro:AlarmReceiverWakeLock"
private const val WAKELOCK_TIMEOUT_MS = 45_000L // 45 seconds safety timeout

class TimelapseAlarmReceiver : BroadcastReceiver() {

    companion object {
        @Volatile
        private var wakeLock: PowerManager.WakeLock? = null

        /**
         * Acquires a partial wake lock to keep CPU active during photo capture.
         */
        @Synchronized
        fun acquireWakeLock(context: Context) {
            if (wakeLock == null) {
                val powerManager = context.applicationContext.getSystemService(Context.POWER_SERVICE) as PowerManager
                wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKELOCK_TAG).apply {
                    setReferenceCounted(false)
                }
            }
            wakeLock?.let {
                if (!it.isHeld) {
                    it.acquire(WAKELOCK_TIMEOUT_MS)
                    Log.d(TAG, "Partial WakeLock acquired (timeout: ${WAKELOCK_TIMEOUT_MS}ms)")
                }
            }
        }

        /**
         * Releases the partial wake lock, letting the CPU go back into deep sleep.
         */
        @Synchronized
        fun releaseWakeLock() {
            wakeLock?.let {
                if (it.isHeld) {
                    it.release()
                    Log.d(TAG, "Partial WakeLock released. CPU can return to sleep.")
                }
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        Log.d(TAG, "Alarm triggered broadcast received with action: $action")
        if (action == ACTION_ALARM_CAPTURE) {
            // 1. Acquire WakeLock immediately to prevent CPU from sleeping while starting service & capturing
            acquireWakeLock(context)

            // 2. Dispatch capture action to the active Foreground Service
            val serviceIntent = Intent(context, TimelapseForegroundService::class.java).apply {
                this.action = TimelapseForegroundService.ACTION_CAPTURE_PHOTO
            }
            try {
                ContextCompat.startForegroundService(context, serviceIntent)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to forward capture intent to foreground service: ${e.message}", e)
                releaseWakeLock()
            }
        }
    }
}
