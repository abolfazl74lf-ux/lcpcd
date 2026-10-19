package com.example.ui.workflow

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.DatabaseProvider
import com.example.data.db.WorkflowProject
import com.example.data.db.WorkflowRepository
import com.example.data.workflow.WorkflowNode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

class WorkflowListViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = DatabaseProvider.getDatabase(application).workflowDao()
    private val repository = WorkflowRepository(dao)

    private val _projects = MutableStateFlow<List<WorkflowProject>>(emptyList())
    val projects: StateFlow<List<WorkflowProject>> = _projects.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    init {
        viewModelScope.launch {
            repository.getAllProjects().collect { list ->
                _projects.value = list
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

            fun createProject(title: String, description: String, rootStepName: String, onCreated: (String) -> Unit) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val newProjectId = java.util.UUID.randomUUID().toString()
            val rootNode = com.example.data.workflow.WorkflowNode(
                id = java.util.UUID.randomUUID().toString(),
                title = if (title.isNotBlank()) title else "Initial Baseline",
                description = description,
                status = com.example.data.workflow.NodeStatus.IN_PROGRESS
            )
            val newProject = com.example.data.db.WorkflowProject(
                id = newProjectId,
                title = title.trim(),
                description = description.trim(),
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis(),
                rootNode = rootNode
            )
            repository.insertOrUpdateProject(newProject)
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                onCreated(newProject.id)
            }
        }
    }

    fun duplicateProject(project: WorkflowProject) {
        val duplicated = project.copy(
            id = UUID.randomUUID().toString(),
            title = "${project.title} (Copy)",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        viewModelScope.launch(Dispatchers.IO) {
            repository.insertOrUpdateProject(duplicated)
        }
    }

    fun renameProject(project: WorkflowProject, newTitle: String) {
        if (newTitle.isBlank()) return
        val renamed = project.copy(
            title = newTitle,
            updatedAt = System.currentTimeMillis()
        )
        viewModelScope.launch(Dispatchers.IO) {
            repository.insertOrUpdateProject(renamed)
        }
    }

    fun deleteProject(project: WorkflowProject) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteProject(project)
        }
    }
}
