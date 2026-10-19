import re

with open("app/src/main/java/com/example/ui/workflow/WorkflowViewModel.kt", "r") as f:
    content = f.read()

old_add_branch = """    fun addBranch(parentId: String, title: String, condition: String, description: String) {
        val currentNodes = _nodes.value
        val parent = currentNodes[parentId] ?: return

        val child = WorkflowNode(
            parentId = parentId,
            title = title,
            description = description,
            branchCondition = condition,
            depthLevel = parent.depthLevel + 1
        )"""

new_add_branch = """    fun addBranch(
        parentId: String, 
        title: String, 
        fixedFactors: String, 
        variableFactors: String, 
        testResult: String
    ) {
        val currentNodes = _nodes.value
        val parent = currentNodes[parentId] ?: return

        val child = WorkflowNode(
            parentId = parentId,
            title = title,
            fixedFactors = fixedFactors,
            variableFactors = variableFactors,
            testResult = testResult,
            depthLevel = parent.depthLevel + 1
        )"""

content = content.replace(old_add_branch, new_add_branch)

with open("app/src/main/java/com/example/ui/workflow/WorkflowViewModel.kt", "w") as f:
    f.write(content)
