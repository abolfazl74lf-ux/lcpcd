import re

with open("app/src/main/java/com/example/ui/workflow/WorkflowComponents.kt", "r") as f:
    content = f.read()

# Update signature
old_sig = """fun WorkflowNodeCard(
    node: WorkflowNode,
    onAddBranchClick: (WorkflowNode) -> Unit,
    onStatusChange: (WorkflowNode, NodeStatus) -> Unit,
    onDeleteClick: (WorkflowNode) -> Unit,
    modifier: Modifier = Modifier
)"""
new_sig = """fun WorkflowNodeCard(
    node: WorkflowNode,
    onAddBranchClick: (WorkflowNode) -> Unit,
    onEditNodeClick: (WorkflowNode) -> Unit,
    onStatusChange: (WorkflowNode, NodeStatus) -> Unit,
    onDeleteClick: (WorkflowNode) -> Unit,
    modifier: Modifier = Modifier
)"""
content = content.replace(old_sig, new_sig)

# Add expanded state
content = content.replace("    ElevatedCard(", "    var expandedMenu by remember { mutableStateOf(false) }\n\n    ElevatedCard(")

# Replace Top Section up to Title
old_top_section = """            // Top Section: Branch condition badge
            if (!node.branchCondition.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                    contentColor = contentColor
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

            // Title and Action
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = node.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )"""

new_top_section = """            // Title, Action, and Menu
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
                }"""
content = content.replace(old_top_section, new_top_section)

# Fix missing preview parameter for onEditNodeClick
content = content.replace("onAddBranchClick = {},", "onAddBranchClick = {},\n                onEditNodeClick = {},")

with open("app/src/main/java/com/example/ui/workflow/WorkflowComponents.kt", "w") as f:
    f.write(content)
