cat << 'INNER_EOF' > app/src/main/java/com/example/ui/workflow/WorkflowViewModel.kt
package com.example.ui.workflow

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.DatabaseProvider
import com.example.data.db.MindMapWorkflowEntity
import com.example.data.db.MindMapWorkflowRepository
import com.example.data.workflow.NodeStatus
import com.example.data.workflow.WorkflowNode
import com.example.data.workflow.WorkflowTemplates
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class WorkflowExportData(
    @SerializedName("root_node_id")
    val rootNodeId: String?,
    
    @SerializedName("nodes")
    val nodes: Map<String, WorkflowNode>
)

@OptIn(FlowPreview::class)
class WorkflowViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = DatabaseProvider.getDatabase(application).mindMapWorkflowDao()
    private val repository = MindMapWorkflowRepository(dao)

    val currentWorkflowId = MutableStateFlow<String?>(null)
    val currentWorkflowTitle = MutableStateFlow<String>("Untitled Workflow")

    private val _nodes = MutableStateFlow<Map<String, WorkflowNode>>(emptyMap())
    val nodes: StateFlow<Map<String, WorkflowNode>> = _nodes.asStateFlow()

    private val _rootNodeId = MutableStateFlow<String?>(null)
    val rootNodeId: StateFlow<String?> = _rootNodeId.asStateFlow()

    private val gson = Gson()

    init {
        setupAutoSave()
    }

    private fun setupAutoSave() {
        viewModelScope.launch {
            combine(
                currentWorkflowId.filterNotNull(),
                currentWorkflowTitle,
                _rootNodeId,
                _nodes
            ) { id, title, rootId, nodesMap ->
                MindMapWorkflowEntity(
                    id = id,
                    title = title,
                    rootNodeId = rootId,
                    nodes = nodesMap
                )
            }
            .debounce(500)
            .collect { entity ->
                repository.saveWorkflow(entity)
            }
        }
    }

    fun initializeDefaultWorkflow(title: String, description: String) {
        val root = WorkflowNode(
            title = title,
            description = description,
            depthLevel = 0
        )
        _nodes.value = mapOf(root.id to root)
        _rootNodeId.value = root.id
        currentWorkflowTitle.value = title
        currentWorkflowId.value = UUID.randomUUID().toString()
    }

    fun loadHydrogelTemplate() {
        val template = WorkflowTemplates.getHydrogelTemplate()
        _nodes.value = template.second
        _rootNodeId.value = template.first
        currentWorkflowTitle.value = "Hydrogel Formulation"
        currentWorkflowId.value = WorkflowTemplates.hydrogelTemplateId
    }

    fun addBranch(parentId: String, title: String, condition: String, description: String) {
        val currentNodes = _nodes.value
        val parent = currentNodes[parentId] ?: return

        val child = WorkflowNode(
            parentId = parentId,
            title = title,
            description = description,
            branchCondition = condition,
            depthLevel = parent.depthLevel + 1
        )

        val updatedParent = parent.copy(childIds = parent.childIds + child.id)

        // Perform immutable map update for UDF compliance
        _nodes.update { it + (child.id to child) + (updatedParent.id to updatedParent) }
    }

    fun updateNodeStatus(nodeId: String, newStatus: NodeStatus, resultSummary: String? = null) {
        val currentNodes = _nodes.value
        val node = currentNodes[nodeId] ?: return

        val updatedNode = node.copy(
            status = newStatus,
            resultSummary = resultSummary ?: node.resultSummary
        )

        _nodes.update { it + (updatedNode.id to updatedNode) }
    }

    fun deleteBranchCascade(nodeId: String) {
        // Dispatch heavy tree traversal and object creation to Default dispatcher
        viewModelScope.launch(Dispatchers.Default) {
            val currentNodes = _nodes.value
            val nodeToDelete = currentNodes[nodeId] ?: return@launch

            val toRemove = mutableSetOf<String>()
            val queue = mutableListOf(nodeId)

            // Iterative Breadth-First Search (BFS) to safely collect all descendant node IDs
            while (queue.isNotEmpty()) {
                val currId = queue.removeFirst()
                toRemove.add(currId)
                currentNodes[currId]?.childIds?.let { queue.addAll(it) }
            }

            val newNodes = currentNodes.toMutableMap()
            
            // Unlink from parent immutably
            nodeToDelete.parentId?.let { parentId ->
                newNodes[parentId]?.let { parent ->
                    newNodes[parentId] = parent.copy(childIds = parent.childIds - nodeId)
                }
            }

            // Purge all descendants
            toRemove.forEach { newNodes.remove(it) }

            // Apply state updates on Main thread via state flows
            withContext(Dispatchers.Main) {
                _nodes.value = newNodes
                if (nodeId == _rootNodeId.value) {
                    _rootNodeId.value = null
                }
            }
        }
    }

    suspend fun exportTreeAsJson(): String = withContext(Dispatchers.Default) {
        val exportData = WorkflowExportData(
            rootNodeId = _rootNodeId.value,
            nodes = _nodes.value
        )
        gson.toJson(exportData)
    }

    fun importTreeFromJson(json: String) {
        viewModelScope.launch(Dispatchers.Default) {
            try {
                val type = object : TypeToken<WorkflowExportData>() {}.type
                val importData: WorkflowExportData = gson.fromJson(json, type)
                
                withContext(Dispatchers.Main) {
                    _nodes.value = importData.nodes
                    _rootNodeId.value = importData.rootNodeId
                    currentWorkflowId.value = UUID.randomUUID().toString()
                    currentWorkflowTitle.value = "Imported Workflow"
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
INNER_EOF
