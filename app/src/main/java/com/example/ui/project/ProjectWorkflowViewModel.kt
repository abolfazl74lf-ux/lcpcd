package com.example.ui.project

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.DatabaseProvider
import com.example.data.db.WorkflowStageRepository
import com.example.data.db.WorkflowStage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ProjectWorkflowViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = DatabaseProvider.getDatabase(application).workflowStageDao()
    private val repository = WorkflowStageRepository(dao)

    private val _stages = MutableStateFlow<List<WorkflowStage>>(emptyList())
    val stages: StateFlow<List<WorkflowStage>> = _stages.asStateFlow()

    init {
        viewModelScope.launch {
            repository.initializeStagesIfNeeded()
            repository.allStages.collect { 
                _stages.value = it
            }
        }
    }

    fun updateStage(id: String, status: String, notes: String) {
        viewModelScope.launch {
            repository.updateStage(id, status, notes)
        }
    }
}
