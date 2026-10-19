package com.example.ui.easteregg

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class MicroBeakerState(
    val todayDate: String = "",
    val isCollectedToday: Boolean = false,
    val activeAnchor: MicroBeakerAnchor = MicroBeakerAnchor.DASHBOARD_HEADER,
    val totalCollected: Int = 0,
    val currentStreak: Int = 0,
    val showRewardModal: Boolean = false,
    val currentFact: MicrochemistryFact? = null
)

class MicroBeakerManager(private val context: Context) {

    private val prefs = context.getSharedPreferences("labcalc_beaker_prefs", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(MicroBeakerState())
    val state: StateFlow<MicroBeakerState> = _state.asStateFlow()

    init {
        refreshState()
    }

    fun getTodayDateString(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    private fun getYesterdayDateString(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(cal.time)
    }

    fun refreshState() {
        val today = getTodayDateString()
        val savedDate = prefs.getString(KEY_DAILY_SEED, null)
        val isCollected = savedDate == today
        val total = prefs.getInt(KEY_TOTAL_COLLECTED, 0)
        val streak = prefs.getInt(KEY_STREAK, 0)

        // Deterministic daily anchor selection
        val anchors = MicroBeakerAnchor.values()
        val anchorIndex = kotlin.math.abs(today.hashCode()) % anchors.size
        val activeAnchor = anchors[anchorIndex]

        val fact = MicrochemistryFactsCatalog.getFactForDate(today)

        _state.update {
            it.copy(
                todayDate = today,
                isCollectedToday = isCollected,
                activeAnchor = activeAnchor,
                totalCollected = total,
                currentStreak = streak,
                currentFact = fact
            )
        }
    }

    fun collectBeaker(): Boolean {
        val today = getTodayDateString()
        if (_state.value.isCollectedToday) {
            return false
        }

        // Trigger subtle haptic feedback vibration (40ms constraint)
        triggerHapticFeedback40ms()

        val lastDate = prefs.getString(KEY_DAILY_SEED, "") ?: ""
        val yesterday = getYesterdayDateString()
        val prevStreak = prefs.getInt(KEY_STREAK, 0)
        val newStreak = if (lastDate == yesterday) prevStreak + 1 else 1

        val newTotal = prefs.getInt(KEY_TOTAL_COLLECTED, 0) + 1

        // Mark today as collected in persistent storage
        prefs.edit()
            .putString(KEY_DAILY_SEED, today)
            .putInt(KEY_TOTAL_COLLECTED, newTotal)
            .putInt(KEY_STREAK, newStreak)
            .apply()

        val fact = MicrochemistryFactsCatalog.getFactForDate(today)

        _state.update {
            it.copy(
                isCollectedToday = true,
                totalCollected = newTotal,
                currentStreak = newStreak,
                showRewardModal = true,
                currentFact = fact
            )
        }

        return true
    }

    fun dismissRewardModal() {
        _state.update { it.copy(showRewardModal = false) }
    }

    fun resetDailyCollectionForTesting() {
        prefs.edit().remove(KEY_DAILY_SEED).apply()
        refreshState()
    }

    private fun triggerHapticFeedback40ms() {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }

            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(
                        VibrationEffect.createOneShot(40, VibrationEffect.DEFAULT_AMPLITUDE)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(40)
                }
            }
        } catch (_: Exception) {
            // Graceful fallback if no vibrator available
        }
    }

    companion object {
        const val KEY_DAILY_SEED = "labcalc_beaker_daily_seed"
        const val KEY_TOTAL_COLLECTED = "labcalc_beaker_total_collected"
        const val KEY_STREAK = "labcalc_beaker_streak"

        @Volatile
        private var instance: MicroBeakerManager? = null

        fun getInstance(context: Context): MicroBeakerManager {
            return instance ?: synchronized(this) {
                instance ?: MicroBeakerManager(context.applicationContext).also { instance = it }
            }
        }
    }
}
