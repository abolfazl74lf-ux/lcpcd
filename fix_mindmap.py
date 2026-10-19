import re

with open("app/src/main/java/com/example/ui/workflow/WorkflowMindMapScreen.kt", "r") as f:
    content = f.read()

# Fix 'Cannot infer type for this parameter'
content = content.replace(
    "onConfirm = { title, status, branchCondition, fixedFactors, variableFactors, testResult ->",
    "onConfirm = { title: String, status: NodeStatus, branchCondition: String, fixedFactors: String, variableFactors: String, testResult: String ->"
)

# Fix Unresolved reference 'background'
if "import androidx.compose.foundation.background" not in content:
    content = content.replace(
        "import androidx.compose.foundation.horizontalScroll",
        "import androidx.compose.foundation.horizontalScroll\nimport androidx.compose.foundation.background"
    )

with open("app/src/main/java/com/example/ui/workflow/WorkflowMindMapScreen.kt", "w") as f:
    f.write(content)
