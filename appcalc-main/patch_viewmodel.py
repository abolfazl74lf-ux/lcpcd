with open("app/src/main/java/com/example/ui/workflow/WorkflowListViewModel.kt", "r") as f:
    content = f.read()

import re

new_create_project = """    fun createProject(title: String, description: String, rootStepName: String, onCreated: (String) -> Unit) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val newProjectId = java.util.UUID.randomUUID().toString()
            val newProject = com.example.data.db.WorkflowProject(
                id = newProjectId,
                title = title,
                description = description,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis(),
                rootNode = com.example.data.workflow.WorkflowNode(title = rootStepName.ifBlank { "Baseline Experiment" })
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
