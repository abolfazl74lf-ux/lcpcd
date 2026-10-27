import re

with open("app/src/main/java/com/example/ui/workflow/WorkflowMindMapScreen.kt", "r") as f:
    content = f.read()

# Update TopAppBar title
if "val nodes by viewModel.nodes.collectAsState()" in content and "val title by viewModel" not in content:
    content = content.replace("val nodes by viewModel.nodes.collectAsState()", "val title by viewModel.currentWorkflowTitle.collectAsState()\n    val nodes by viewModel.nodes.collectAsState()")

if "title = { Text(\"Workflow Mind Map\") }" in content:
    content = content.replace("title = { Text(\"Workflow Mind Map\") }", "title = { Text(title) }")

with open("app/src/main/java/com/example/ui/workflow/WorkflowMindMapScreen.kt", "w") as f:
    f.write(content)
