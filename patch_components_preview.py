import re

with open("app/src/main/java/com/example/ui/workflow/WorkflowComponents.kt", "r") as f:
    content = f.read()

content = content.replace("onConfirm = { _, _, _ -> }", "onConfirm = { _, _, _, _ -> }")

with open("app/src/main/java/com/example/ui/workflow/WorkflowComponents.kt", "w") as f:
    f.write(content)
