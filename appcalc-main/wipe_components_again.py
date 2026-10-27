import re

with open("app/src/main/java/com/example/ui/workflow/WorkflowComponents.kt", "r") as f:
    content = f.read()

# Completely remove all occurrences of EditBranchDialog, again.
lines = content.split('\n')
new_lines = []

skip = False
brace_count = 0
for line in lines:
    if "fun EditBranchDialog(" in line:
        skip = True
        brace_count = 0
        
        # Pop any floating annotations
        if new_lines and "@Composable" in new_lines[-1]:
            new_lines.pop()
        if new_lines and "@OptIn" in new_lines[-1]:
            new_lines.pop()
            
    if skip:
        brace_count += line.count("{")
        brace_count -= line.count("}")
        if brace_count == 0 and "}" in line:
            skip = False
        continue
        
    new_lines.append(line)

content = "\n".join(new_lines)

with open("app/src/main/java/com/example/ui/workflow/WorkflowComponents.kt", "w") as f:
    f.write(content)
