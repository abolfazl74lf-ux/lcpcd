package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VoicePairLogDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: VoicePairLogEntity): Long

    @Update
    suspend fun update(log: VoicePairLogEntity)

    @Delete
    suspend fun delete(log: VoicePairLogEntity)

    @Query("SELECT * FROM dual_voice_logs ORDER BY createdAt ASC")
    fun getAllLogs(): Flow<List<VoicePairLogEntity>>
}
