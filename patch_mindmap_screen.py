import re

with open("app/src/main/java/com/example/ui/workflow/WorkflowMindMapScreen.kt", "r") as f:
    content = f.read()

old_dialog_usage = """    if (branchDialogNode != null) {
        BranchCreationDialog(
            onDismiss = { branchDialogNode = null },
            onConfirm = { condition, title, description ->
                viewModel.addBranch(
                    parentId = branchDialogNode!!.id,
                    title = title,
                    condition = condition,
                    description = description
                )
                collapsedNodeIds = collapsedNodeIds - branchDialogNode!!.id
                branchDialogNode = null
            }
        )
    }"""

new_dialog_usage = """    if (branchDialogNode != null) {
        BranchCreationDialog(
            onDismiss = { branchDialogNode = null },
            onConfirm = { title, fixedFactors, variableFactors, testResult ->
                viewModel.addBranch(
                    parentId = branchDialogNode!!.id,
                    title = title,
                    fixedFactors = fixedFactors,
                    variableFactors = variableFactors,
                    testResult = testResult
                )
                collapsedNodeIds = collapsedNodeIds - branchDialogNode!!.id
                branchDialogNode = null
            }
        )
    }"""

content = content.replace(old_dialog_usage, new_dialog_usage)

with open("app/src/main/java/com/example/ui/workflow/WorkflowMindMapScreen.kt", "w") as f:
    f.write(content)
