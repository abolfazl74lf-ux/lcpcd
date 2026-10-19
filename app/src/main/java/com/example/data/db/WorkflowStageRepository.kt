package com.example.data.db

import kotlinx.coroutines.flow.Flow

class WorkflowStageRepository(private val workflowStageDao: WorkflowStageDao) {
    
    val allStages: Flow<List<WorkflowStage>> = workflowStageDao.getAllStages()

    suspend fun initializeStagesIfNeeded() {
        if (workflowStageDao.getStageCount() == 0) {
            val initialStages = listOf(
                WorkflowStage("stage_1", "Project Start", "PENDING", "", 0),
                WorkflowStage("stage_2", "Initial Tests", "PENDING", "", 1),
                WorkflowStage("stage_3", "Secondary Tests", "PENDING", "", 2),
                WorkflowStage("stage_4", "Optimization", "PENDING", "", 3),
                WorkflowStage("stage_5", "Analytics", "PENDING", "", 4),
                WorkflowStage("stage_6", "Syntactic/Mechanistic Checks", "PENDING", "", 5),
                WorkflowStage("stage_7", "Project Reporting", "PENDING", "", 6)
            )
            workflowStageDao.insertStages(initialStages)
        }
    }

    suspend fun updateStage(id: String, status: String, notes: String) {
        workflowStageDao.updateStage(id, status, notes)
    }
}
