package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkflowStageDao {
    @Query("SELECT * FROM workflow_stages ORDER BY orderIndex ASC")
    fun getAllStages(): Flow<List<WorkflowStage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStages(stages: List<WorkflowStage>)

    @Query("UPDATE workflow_stages SET status = :status, notes = :notes WHERE id = :id")
    suspend fun updateStage(id: String, status: String, notes: String)

    @Query("SELECT COUNT(*) FROM workflow_stages")
    suspend fun getStageCount(): Int
}
