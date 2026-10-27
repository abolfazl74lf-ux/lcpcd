package com.example.ui.todo

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.DatabaseProvider
import com.example.data.db.LabTask
import com.example.data.db.LabTaskRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LabTaskViewModel(application: Application) : AndroidViewModel(application) {
    private val database = DatabaseProvider.getDatabase(application)
    private val repository = LabTaskRepository(database.labTaskDao())

    val tasks: StateFlow<List<LabTask>> = repository.allTasks
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun addTask(text: String) {
        if (text.isNotBlank()) {
            viewModelScope.launch {
                repository.insertTask(text)
            }
        }
    }

    fun toggleTaskCompletion(task: LabTask) {
        viewModelScope.launch {
            repository.updateTaskStatus(task, !task.isCompleted)
        }
    }

    fun deleteTask(task: LabTask) {
        viewModelScope.launch {
            repository.deleteTask(task)
        }
    }
}
