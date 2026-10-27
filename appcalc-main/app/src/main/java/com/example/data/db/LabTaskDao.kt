package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Delete
import kotlinx.coroutines.flow.Flow

@Dao
interface LabTaskDao {
    @Query("SELECT * FROM lab_tasks ORDER BY creationTimestamp DESC")
    fun getAllTasks(): Flow<List<LabTask>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: LabTask)

    @Update
    suspend fun updateTask(task: LabTask)

    @Delete
    suspend fun deleteTask(task: LabTask)
}
