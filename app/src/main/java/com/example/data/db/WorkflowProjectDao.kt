package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkflowDao {
    @Query("SELECT * FROM workflow_projects ORDER BY updatedAt DESC")
    fun getAllProjects(): Flow<List<WorkflowProject>>

    @Query("SELECT * FROM workflow_projects WHERE id = :projectId")
    suspend fun getProjectById(projectId: String): WorkflowProject?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateProject(project: WorkflowProject)

    @Delete
    suspend fun deleteProject(project: WorkflowProject)

    @Query("DELETE FROM workflow_projects WHERE id = :projectId")
    suspend fun deleteProjectById(projectId: String)
}
