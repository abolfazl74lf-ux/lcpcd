import re

with open("app/src/main/java/com/example/ui/workflow/WorkflowMindMapScreen.kt", "r") as f:
    content = f.read()

inject_edit_node = """    var branchDialogNode by remember { mutableStateOf<WorkflowNode?>(null) }
    var editDialogNode by remember { mutableStateOf<WorkflowNode?>(null) }"""

content = content.replace("    var branchDialogNode by remember { mutableStateOf<WorkflowNode?>(null) }", inject_edit_node)

inject_edit_dialog = """
    if (editDialogNode != null) {
        EditBranchDialog(
            node = editDialogNode!!,
            onDismiss = { editDialogNode = null },
            onConfirm = { title, status, branchCondition, fixedFactors, variableFactors, testResult ->
                viewModel.updateNode(
                    nodeId = editDialogNode!!.id,
                    title = title,
                    status = status,
                    branchCondition = branchCondition,
                    fixedFactors = fixedFactors,
                    variableFactors = variableFactors,
                    testResult = testResult
                )
                editDialogNode = null
            }
        )
    }

    Scaffold("""

content = content.replace("    Scaffold(", inject_edit_dialog)

with open("app/src/main/java/com/example/ui/workflow/WorkflowMindMapScreen.kt", "w") as f:
    f.write(content)
