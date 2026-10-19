import re

with open("app/src/main/java/com/example/ui/workflow/WorkflowComponents.kt", "r") as f:
    content = f.read()

# Replace BranchCreationDialog
dialog_pattern = r"@Composable\nfun BranchCreationDialog.*?onDismissRequest = onDismiss.*?\n}"

new_dialog = """@Composable
fun BranchCreationDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String, fixedFactors: String, variableFactors: String, testResult: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var fixedFactors by remember { mutableStateOf("") }
    var variableFactors by remember { mutableStateOf("") }
    var testResult by remember { mutableStateOf("") }

    val isFormValid = title.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create New Branch") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Step / Branch Title (Required)") },
                    placeholder = { Text("e.g., Secondary Crosslinking") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = fixedFactors,
                    onValueChange = { fixedFactors = it },
                    label = { Text("Fixed Factors") },
                    placeholder = { Text("e.g., Constant temp, solvent, RPM") },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = "Fixed Factors") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = variableFactors,
                    onValueChange = { variableFactors = it },
                    label = { Text("Variable Factors") },
                    placeholder = { Text("e.g., pH, concentration") },
                    leadingIcon = { Icon(Icons.Default.Tune, contentDescription = "Variable Factors") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = testResult,
                    onValueChange = { testResult = it },
                    label = { Text("Test Results & Findings") },
                    placeholder = { Text("e.g., Yield, gelation time") },
                    leadingIcon = { Icon(Icons.Default.CheckCircle, contentDescription = "Results") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title.trim(), fixedFactors.trim(), variableFactors.trim(), testResult.trim()) },
                enabled = isFormValid
            ) {
                Text("Add Branch")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}"""

content = re.sub(dialog_pattern, new_dialog, content, flags=re.DOTALL)

old_card_middle_pattern = r"// Middle Section: Title, Description, Status Chip.*?StatusChip\(status = node\.status\)\n            \}"

new_card_middle = """// Middle Section: Title and Detailed Info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = node.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (node.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = node.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = contentColor.copy(alpha = 0.8f)
                        )
                    }
                    
                    if (!node.fixedFactors.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp), tint = contentColor.copy(alpha = 0.8f))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Fixed: ${node.fixedFactors}", style = MaterialTheme.typography.bodySmall, color = contentColor.copy(alpha = 0.9f))
                        }
                    }
                    if (!node.variableFactors.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp), tint = contentColor.copy(alpha = 0.8f))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Variable: ${node.variableFactors}", style = MaterialTheme.typography.bodySmall, color = contentColor.copy(alpha = 0.9f))
                        }
                    }
                    
                    val combinedResult = node.testResult ?: node.resultSummary
                    if (!combinedResult.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.Top) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = combinedResult,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = contentColor
                                )
                            }
                        }
                    }
                }
                StatusChip(status = node.status)
            }"""

content = re.sub(old_card_middle_pattern, new_card_middle, content, flags=re.DOTALL)

with open("app/src/main/java/com/example/ui/workflow/WorkflowComponents.kt", "w") as f:
    f.write(content)
