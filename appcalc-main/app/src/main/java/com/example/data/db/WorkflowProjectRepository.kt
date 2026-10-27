package com.example.data.db

import kotlinx.coroutines.flow.Flow

class WorkflowRepository(private val workflowDao: WorkflowDao) {
    fun getAllProjects(): Flow<List<WorkflowProject>> {
        return workflowDao.getAllProjects()
    }

    suspend fun getProjectById(projectId: String): WorkflowProject? {
        return workflowDao.getProjectById(projectId)
    }

    suspend fun insertOrUpdateProject(project: WorkflowProject) {
        workflowDao.insertOrUpdateProject(project)
    }

    suspend fun deleteProject(project: WorkflowProject) {
        workflowDao.deleteProject(project)
    }

    suspend fun deleteProjectById(projectId: String) {
        workflowDao.deleteProjectById(projectId)
    }
}
