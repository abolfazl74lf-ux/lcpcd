with open("app/src/main/java/com/example/ui/workflow/WorkflowListViewModel.kt", "r") as f:
    content = f.read()

import re

new_create_project = """    fun createProject(title: String, description: String, rootStepName: String, onCreated: (String) -> Unit) {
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
    }"""

content = re.sub(r'fun createProject\(.*?\}\n    }', new_create_project, content, flags=re.DOTALL)

with open("app/src/main/java/com/example/ui/workflow/WorkflowListViewModel.kt", "w") as f:
    f.write(content)
