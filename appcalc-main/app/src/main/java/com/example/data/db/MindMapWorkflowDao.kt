package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MindMapWorkflowDao {
    @Query("SELECT * FROM mind_map_workflows ORDER BY updatedAt DESC")
    fun getAllWorkflows(): Flow<List<MindMapWorkflowEntity>>

    @Query("SELECT * FROM mind_map_workflows WHERE id = :id LIMIT 1")
    suspend fun getWorkflowById(id: String): MindMapWorkflowEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveWorkflow(workflow: MindMapWorkflowEntity)

    @Query("DELETE FROM mind_map_workflows WHERE id = :id")
    suspend fun deleteWorkflow(id: String)
}
