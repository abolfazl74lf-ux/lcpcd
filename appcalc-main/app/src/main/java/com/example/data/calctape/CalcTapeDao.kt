package com.example.data.calctape

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for calculator-specific tape archives.
 */
@Dao
interface CalcTapeDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTape(tape: CalcTapeEntity): Long

    @Update
    suspend fun updateTape(tape: CalcTapeEntity)

    @Delete
    suspend fun deleteTape(tape: CalcTapeEntity)

    @Query("DELETE FROM calc_tapes WHERE id = :id")
    suspend fun deleteTapeById(id: String)

    @Query("SELECT * FROM calc_tapes ORDER BY timestamp DESC")
    fun getAllTapes(): Flow<List<CalcTapeEntity>>

    @Query("SELECT * FROM calc_tapes WHERE id = :id LIMIT 1")
    suspend fun getTapeById(id: String): CalcTapeEntity?

    @Query("SELECT * FROM calc_tapes WHERE title LIKE '%' || :query || '%' ORDER BY timestamp DESC")
    fun searchTapes(query: String): Flow<List<CalcTapeEntity>>
}
