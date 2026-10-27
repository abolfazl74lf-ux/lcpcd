package com.example.data.db

import kotlinx.coroutines.flow.Flow

class MindMapWorkflowRepository(private val dao: MindMapWorkflowDao) {
    fun getAllWorkflows(): Flow<List<MindMapWorkflowEntity>> = dao.getAllWorkflows()
    suspend fun getWorkflowById(id: String) = dao.getWorkflowById(id)
    suspend fun saveWorkflow(workflow: MindMapWorkflowEntity) = dao.saveWorkflow(workflow)
    suspend fun deleteWorkflow(id: String) = dao.deleteWorkflow(id)
}
