import re

with open("app/src/main/java/com/example/ui/workflow/WorkflowViewModel.kt", "r") as f:
    content = f.read()

update_code = """
    fun updateNode(
        nodeId: String,
        title: String,
        status: NodeStatus,
        branchCondition: String?,
        fixedFactors: String?,
        variableFactors: String?,
        testResult: String?
    ) {
        val currentNodes = _nodes.value
        val node = currentNodes[nodeId] ?: return
        val updatedNode = node.copy(
            title = title,
            status = status,
            branchCondition = branchCondition,
            fixedFactors = fixedFactors,
            variableFactors = variableFactors,
            testResult = testResult
        )
        _nodes.update { it + (updatedNode.id to updatedNode) }
    }
"""

if "fun updateNode(" not in content:
    content = content.replace("fun updateNodeStatus", update_code + "\n    fun updateNodeStatus")

with open("app/src/main/java/com/example/ui/workflow/WorkflowViewModel.kt", "w") as f:
    f.write(content)
