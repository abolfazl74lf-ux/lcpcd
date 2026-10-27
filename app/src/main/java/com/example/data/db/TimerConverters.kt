package com.example.data.db

import androidx.room.TypeConverter
import com.example.ui.calculators.multitimer.TimerDisplayUnit
import com.example.ui.calculators.multitimer.TimerState

class TimerConverters {
    @TypeConverter
    fun fromTimerState(value: TimerState): String {
        return value.name
    }

    @TypeConverter
    fun toTimerState(value: String): TimerState {
        return try {
            TimerState.valueOf(value)
        } catch (e: Exception) {
            TimerState.IDLE
        }
    }

    @TypeConverter
    fun fromTimerDisplayUnit(value: TimerDisplayUnit): String {
        return value.name
    }

    @TypeConverter
    fun toTimerDisplayUnit(value: String): TimerDisplayUnit {
        return try {
            TimerDisplayUnit.valueOf(value)
        } catch (e: Exception) {
            TimerDisplayUnit.SECONDS
        }
    }
}
