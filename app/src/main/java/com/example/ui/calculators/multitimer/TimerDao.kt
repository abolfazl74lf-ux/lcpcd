package com.example.ui.calculators.multitimer

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TimerDao {
    @Query("SELECT * FROM lab_timers ORDER BY createdAt ASC")
    fun getAllTimers(): Flow<List<TimerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTimer(timer: TimerEntity): Long

    @Update
    suspend fun updateTimer(timer: TimerEntity)

    @Delete
    suspend fun deleteTimer(timer: TimerEntity)

    @Query("SELECT * FROM lab_timers WHERE id = :id")
    suspend fun getTimerById(id: Long): TimerEntity?

    @Query("UPDATE lab_timers SET state = :state, isRinging = :isRinging, remainingDurationMs = :remainingMs, targetEndTimeMs = :targetEndMs WHERE id = :id")
    suspend fun updateTimerState(
        id: Long,
        state: TimerState,
        remainingMs: Long,
        targetEndMs: Long?,
        isRinging: Boolean = false
    )
}
