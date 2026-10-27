package com.example.data.db

import kotlinx.coroutines.flow.Flow

class LabTaskRepository(private val labTaskDao: LabTaskDao) {
    val allTasks: Flow<List<LabTask>> = labTaskDao.getAllTasks()

    suspend fun insertTask(text: String) {
        labTaskDao.insertTask(LabTask(text = text))
    }

    suspend fun updateTaskStatus(task: LabTask, isCompleted: Boolean) {
        labTaskDao.updateTask(task.copy(isCompleted = isCompleted))
    }

    suspend fun deleteTask(task: LabTask) {
        labTaskDao.deleteTask(task)
    }
}
