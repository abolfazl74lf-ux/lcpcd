package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ColorMeasurementDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(measurement: ColorMeasurementEntity): Long

    @Delete
    suspend fun delete(measurement: ColorMeasurementEntity)

    @Query("DELETE FROM color_measurements WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM color_measurements")
    suspend fun clearAll()

    @Query("SELECT * FROM color_measurements ORDER BY timestamp DESC")
    fun getAllMeasurements(): Flow<List<ColorMeasurementEntity>>
}
