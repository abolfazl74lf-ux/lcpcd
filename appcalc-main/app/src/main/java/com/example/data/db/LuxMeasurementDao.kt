package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LuxMeasurementDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(measurement: LuxMeasurementEntity): Long

    @Delete
    suspend fun delete(measurement: LuxMeasurementEntity)

    @Query("DELETE FROM lux_measurements WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE lux_measurements SET title = :title WHERE id = :id")
    suspend fun updateTitle(id: Long, title: String)

    @Query("SELECT * FROM lux_measurements ORDER BY timestamp DESC")
    fun getAllMeasurements(): Flow<List<LuxMeasurementEntity>>
}
