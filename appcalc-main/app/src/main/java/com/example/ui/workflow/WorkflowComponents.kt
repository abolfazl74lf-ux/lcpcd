package com.example.ui.workflow

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.data.workflow.NodeStatus
import com.example.data.workflow.WorkflowNode














@Composable
private fun StatusChip(status: NodeStatus) {
    val icon = getStatusIcon(status)
    
    // For the chip itself, we want it to be legible regardless of the parent container color.
    // Using a bright contrasting combination.
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
        modifier = Modifier.wrapContentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = status.label,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = status.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun getStatusIcon(status: NodeStatus): ImageVector {
    return when (status) {
        NodeStatus.PENDING -> Icons.Default.Schedule
        NodeStatus.IN_PROGRESS, NodeStatus.RUNNING -> Icons.Default.PlayArrow
        NodeStatus.COMPLETED -> Icons.Default.CheckCircle
        NodeStatus.FAILED -> Icons.Default.Cancel
        NodeStatus.SKIPPED -> Icons.Default.FastForward
    }
}

// ==========================================
// Previews
// ==========================================

@Preview(showBackground = true)













@Preview(showBackground = true, name = "Pending Root Node")
@Composable
fun WorkflowNodeCardPreviewPending() {
    MaterialTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            WorkflowNodeCard(
                node = WorkflowNode(
                    title = "Baseline Synthesis",
                    description = "Mix 50ml of Reagent A with 50ml of Reagent B.",
                    status = NodeStatus.PENDING
                ),
                onAddBranchClick = {},
                onEditNodeClick = {},
                onStatusChange = { _, _ -> },
                onDeleteClick = {}
            )
        }
    }
}

@Preview(showBackground = true, name = "In Progress Branch Node")
@Composable
fun WorkflowNodeCardPreviewInProgress() {
    MaterialTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            WorkflowNodeCard(
                node = WorkflowNode(
                    title = "Secondary Crosslinking",
                    description = "Apply heat at 70°C for 30 minutes.",
                    branchCondition = "pH = 7.4",
                    status = NodeStatus.IN_PROGRESS
                ),
                onAddBranchClick = {},
                onEditNodeClick = {},
                onStatusChange = { _, _ -> },
                onDeleteClick = {}
            )
        }
    }
}

@Preview(showBackground = true, name = "Failed Node with Result")
@Composable
fun WorkflowNodeCardPreviewFailed() {
    MaterialTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            WorkflowNodeCard(
                node = WorkflowNode(
                    title = "Viscosity Test",
                    description = "Measure viscosity using rotational viscometer.",
                    branchCondition = "Yield > 50%",
                    status = NodeStatus.FAILED,
                    resultSummary = "Viscosity too low (< 100 cP). Coagulation failed."
                ),
                onAddBranchClick = {},
                onEditNodeClick = {},
                onStatusChange = { _, _ -> },
                onDeleteClick = {}
            )
        }
    }
}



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
        NodeStatus.IN_PROGRESS, NodeStatus.RUNNING -> MaterialTheme.colorScheme.primaryContainer
        NodeStatus.COMPLETED -> MaterialTheme.colorScheme.secondaryContainer
        NodeStatus.FAILED -> MaterialTheme.colorScheme.errorContainer
        NodeStatus.SKIPPED -> MaterialTheme.colorScheme.tertiaryContainer
    }

    val contentColor = when (node.status) {
        NodeStatus.PENDING -> MaterialTheme.colorScheme.onSurfaceVariant
        NodeStatus.IN_PROGRESS, NodeStatus.RUNNING -> MaterialTheme.colorScheme.onPrimaryContainer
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
