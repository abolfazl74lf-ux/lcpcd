import re

with open("app/src/main/java/com/example/ui/workflow/WorkflowComponents.kt", "r") as f:
    content = f.read()

# Let's use a simpler brute force to wipe all EditBranchDialog functions since the regex seems to be missing some blocks.
lines = content.split('\n')
new_lines = []

skip = False
brace_count = 0
for line in lines:
    if "fun EditBranchDialog(" in line:
        skip = True
        brace_count = 0
        
        # Pop any floating annotations from right before the function signature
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
    
    # Check for dangling OptIns
    if "@OptIn(ExperimentalMaterial3Api::class)" in line and "fun BranchCreationDialog" not in "\n".join(lines[lines.index(line):lines.index(line)+3]):
        # just skip it
        continue
        
    new_lines.append(line)

content = "\n".join(new_lines)

edit_dialog_code = """
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditBranchDialog(
    node: WorkflowNode,
    onDismiss: () -> Unit,
    onConfirm: (title: String, status: NodeStatus, branchCondition: String, fixedFactors: String, variableFactors: String, testResult: String) -> Unit
) {
    var title by remember { mutableStateOf(node.title) }
    var status by remember { mutableStateOf(node.status) }
    var branchCondition by remember { mutableStateOf(node.branchCondition ?: "") }
    var fixedFactors by remember { mutableStateOf(node.fixedFactors ?: "") }
    var variableFactors by remember { mutableStateOf(node.variableFactors ?: "") }
    var testResult by remember { mutableStateOf(node.testResult ?: "") }
    var expandedStatus by remember { mutableStateOf(false) }
    
    val isFormValid = title.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Branch") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Branch Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                
                ExposedDropdownMenuBox(
                    expanded = expandedStatus,
                    onExpandedChange = { expandedStatus = !expandedStatus }
                ) {
                    OutlinedTextField(
                        value = status.label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Status") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedStatus) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = expandedStatus,
                        onDismissRequest = { expandedStatus = false }
                    ) {
                        NodeStatus.values().forEach { st ->
                            DropdownMenuItem(
                                text = { Text(st.label) },
                                onClick = {
                                    status = st
                                    expandedStatus = false
                                }
                            )
                        }
                    }
                }
                
                OutlinedTextField(
                    value = branchCondition,
                    onValueChange = { branchCondition = it },
                    label = { Text("Trigger / Condition") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = fixedFactors,
                    onValueChange = { fixedFactors = it },
                    label = { Text("Fixed Factors (Constants)") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = variableFactors,
                    onValueChange = { variableFactors = it },
                    label = { Text("Variable Factors") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = testResult,
                    onValueChange = { testResult = it },
                    label = { Text("Test Results / Observations") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, status, branchCondition, fixedFactors, variableFactors, testResult) },
                enabled = isFormValid
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
"""

content = content.replace("@Composable\nfun BranchCreationDialog", edit_dialog_code + "\n@Composable\nfun BranchCreationDialog")

with open("app/src/main/java/com/example/ui/workflow/WorkflowComponents.kt", "w") as f:
    f.write(content)
