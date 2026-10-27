import re

with open("app/src/main/java/com/example/ui/workflow/WorkflowComponents.kt", "r") as f:
    content = f.read()

# I accidentally wiped out WorkflowNodeCard and BranchCreationDialog during the aggressive duplication wipe.
# Let's restore WorkflowNodeCard.
node_card = """
@Composable
fun WorkflowNodeCard(
    node: WorkflowNode,
    onAddBranchClick: (WorkflowNode) -> Unit,
    onEditNodeClick: (WorkflowNode) -> Unit,
    onStatusChange: (WorkflowNode, NodeStatus) -> Unit,
    onDeleteClick: (WorkflowNode) -> Unit,
    modifier: Modifier = Modifier
) {
    var expandedMenu by remember { mutableStateOf(false) }

    val containerColor = when (node.status) {
        NodeStatus.PENDING -> MaterialTheme.colorScheme.surfaceVariant
        NodeStatus.IN_PROGRESS -> MaterialTheme.colorScheme.primaryContainer
        NodeStatus.COMPLETED -> MaterialTheme.colorScheme.secondaryContainer
        NodeStatus.FAILED -> MaterialTheme.colorScheme.errorContainer
        NodeStatus.SKIPPED -> MaterialTheme.colorScheme.tertiaryContainer
    }

    val contentColor = when (node.status) {
        NodeStatus.PENDING -> MaterialTheme.colorScheme.onSurfaceVariant
        NodeStatus.IN_PROGRESS -> MaterialTheme.colorScheme.onPrimaryContainer
        NodeStatus.COMPLETED -> MaterialTheme.colorScheme.onSecondaryContainer
        NodeStatus.FAILED -> MaterialTheme.colorScheme.onErrorContainer
        NodeStatus.SKIPPED -> MaterialTheme.colorScheme.onTertiaryContainer
    }

    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = containerColor,
            contentColor = contentColor
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Title, Action, and Menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (!node.branchCondition.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                            contentColor = contentColor,
                            modifier = Modifier.padding(bottom = 8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CallSplit,
                                    contentDescription = "Branch",
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Branch: ${node.branchCondition}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Text(
                        text = node.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                
                Box {
                    IconButton(onClick = { expandedMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Menu")
                    }
                    DropdownMenu(
                        expanded = expandedMenu,
                        onDismissRequest = { expandedMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit Branch") },
                            onClick = {
                                expandedMenu = false
                                onEditNodeClick(node)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Add Sub-branch") },
                            onClick = {
                                expandedMenu = false
                                onAddBranchClick(node)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete") },
                            onClick = {
                                expandedMenu = false
                                onDeleteClick(node)
                            }
                        )
                    }
                }
            }

            if (node.description.isNotBlank()) {
                Text(
                    text = node.description,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            if (!node.fixedFactors.isNullOrBlank()) {
                HorizontalDivider(color = contentColor.copy(alpha = 0.2f))
                Column {
                    Text(
                        text = "Fixed Factors:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = contentColor.copy(alpha = 0.7f)
                    )
                    Text(
                        text = node.fixedFactors,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            if (!node.variableFactors.isNullOrBlank()) {
                Column {
                    Text(
                        text = "Variable Factors:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = contentColor.copy(alpha = 0.7f)
                    )
                    Text(
                        text = node.variableFactors,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            if (!node.testResult.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.3f),
                    contentColor = contentColor,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Results & Observations:",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = contentColor.copy(alpha = 0.7f)
                        )
                        Text(
                            text = node.testResult,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }

            if (node.status == NodeStatus.FAILED && !node.resultSummary.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f),
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Failure Analysis:",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.7f)
                        )
                        Text(
                            text = node.resultSummary,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }

        }
    }
}
"""

creation_dialog = """
@Composable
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
                    label = { Text("Branch Title") },
                    singleLine = true,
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
                    label = { Text("Expected Outcome / Target") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, fixedFactors, variableFactors, testResult) },
                enabled = isFormValid
            ) {
                Text("Create")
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

content = content + "\n\n" + node_card + "\n\n" + creation_dialog

with open("app/src/main/java/com/example/ui/workflow/WorkflowComponents.kt", "w") as f:
    f.write(content)

