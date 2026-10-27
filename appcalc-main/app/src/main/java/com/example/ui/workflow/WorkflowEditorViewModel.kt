package com.example.ui.workflow

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.DatabaseProvider
import com.example.data.db.WorkflowProject
import com.example.data.db.WorkflowRepository
import com.example.data.workflow.NodeStatus
import com.example.data.workflow.WorkflowNode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

@OptIn(FlowPreview::class)
class WorkflowEditorViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = DatabaseProvider.getDatabase(application).workflowDao()
    private val repository = WorkflowRepository(dao)

    private val _project = MutableStateFlow<WorkflowProject?>(null)
    val project: StateFlow<WorkflowProject?> = _project.asStateFlow()

    init {
        viewModelScope.launch {
            _project
                .filterNotNull()
                .debounce(500)
                .collect { proj ->
                    repository.insertOrUpdateProject(proj.copy(updatedAt = System.currentTimeMillis()))
                }
        }
    }

    fun loadProject(projectId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val proj = repository.getProjectById(projectId)
            _project.value = proj
        }
    }

    fun addBranch(
        parentId: String,
        title: String,
        fixedFactors: String,
        variableFactors: String,
        testResult: String
    ) {
        val currProject = _project.value ?: return
        val newChild = WorkflowNode(
            title = title,
            fixedFactors = fixedFactors,
            variableFactors = variableFactors,
            testResult = testResult
        )

        viewModelScope.launch(Dispatchers.Default) {
            val newRoot = appendChild(currProject.rootNode, parentId, newChild)
            withContext(Dispatchers.Main) {
                _project.value = currProject.copy(rootNode = newRoot)
            }
        }
    }

    private fun appendChild(node: WorkflowNode, parentId: String, newChild: WorkflowNode): WorkflowNode {
        if (node.id == parentId) {
            return node.copy(children = node.children + newChild)
        }
        return node.copy(children = node.children.map { appendChild(it, parentId, newChild) })
    }

    fun updateNode(
        nodeId: String,
        title: String,
        status: NodeStatus,
        branchCondition: String?,
        fixedFactors: String?,
        variableFactors: String?,
        testResult: String?
    ) {
        val currProject = _project.value ?: return

        viewModelScope.launch(Dispatchers.Default) {
            val newRoot = updateNodeRecursive(
                currProject.rootNode,
                nodeId,
                title,
                status,
                branchCondition,
                fixedFactors,
                variableFactors,
                testResult
            )
            withContext(Dispatchers.Main) {
                _project.value = currProject.copy(rootNode = newRoot)
            }
        }
    }

    private fun updateNodeRecursive(
        node: WorkflowNode,
        nodeId: String,
        title: String,
        status: NodeStatus,
        branchCondition: String?,
        fixedFactors: String?,
        variableFactors: String?,
        testResult: String?
    ): WorkflowNode {
        if (node.id == nodeId) {
            return node.copy(
                title = title,
                status = status,
                branchCondition = branchCondition,
                fixedFactors = fixedFactors,
                variableFactors = variableFactors,
                testResult = testResult
            )
        }
        return node.copy(children = node.children.map { 
            updateNodeRecursive(it, nodeId, title, status, branchCondition, fixedFactors, variableFactors, testResult)
        })
    }

    fun updateNodeStatus(nodeId: String, newStatus: NodeStatus) {
        val currProject = _project.value ?: return
        viewModelScope.launch(Dispatchers.Default) {
            val newRoot = updateNodeStatusRecursive(currProject.rootNode, nodeId, newStatus)
            withContext(Dispatchers.Main) {
                _project.value = currProject.copy(rootNode = newRoot)
            }
        }
    }

    private fun updateNodeStatusRecursive(node: WorkflowNode, nodeId: String, newStatus: NodeStatus): WorkflowNode {
        if (node.id == nodeId) {
            return node.copy(status = newStatus)
        }
        return node.copy(children = node.children.map { updateNodeStatusRecursive(it, nodeId, newStatus) })
    }

    fun deleteBranchCascade(nodeId: String) {
        val currProject = _project.value ?: return
        if (currProject.rootNode.id == nodeId) {
            // Cannot delete root node, or should delete entire project?
            return
        }

        viewModelScope.launch(Dispatchers.Default) {
            val newRoot = deleteNodeRecursive(currProject.rootNode, nodeId)
            withContext(Dispatchers.Main) {
                if (newRoot != null) {
                    _project.value = currProject.copy(rootNode = newRoot)
                }
            }
        }
    }

    private fun deleteNodeRecursive(node: WorkflowNode, targetId: String): WorkflowNode? {
        if (node.id == targetId) return null
        return node.copy(children = node.children.mapNotNull { deleteNodeRecursive(it, targetId) })
    }
}
