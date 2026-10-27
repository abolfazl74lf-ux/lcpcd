import re

with open("app/src/main/java/com/example/ui/workflow/WorkflowMindMapScreen.kt", "r") as f:
    content = f.read()

# First replace LazyColumn with Box
old_tree_section = """        if (flattenedTree.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Button(onClick = { viewModel.initializeDefaultWorkflow("Baseline Synthesis", "Default step") }) {
                    Text("Initialize New Workflow")
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(bottom = 80.dp)
            ) {
                items(flattenedTree, key = { it.node.id }) { item ->
                    RenderNodeTree(
                        item = item,
                        modifier = Modifier.animateItemPlacement(tween(durationMillis = 300)),
                        onToggleExpand = {
                            collapsedNodeIds = if (item.isExpanded) {
                                collapsedNodeIds + item.node.id
                            } else {
                                collapsedNodeIds - item.node.id
                            }
                        },
                        onAddBranchClick = { branchDialogNode = it },
                        onStatusChange = { node, status -> viewModel.updateNodeStatus(node.id, status) },
                        onDeleteClick = { viewModel.deleteBranchCascade(it.id) }
                    )
                }
            }
        }"""

new_tree_section = """        if (rootNodeId == null || nodes.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Button(onClick = { viewModel.initializeDefaultWorkflow("Baseline Synthesis", "Default step") }) {
                    Text("Initialize New Workflow")
                }
            }
        } else {
            val hScrollState = rememberScrollState()
            val vScrollState = rememberScrollState()

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .horizontalScroll(hScrollState)
                    .verticalScroll(vScrollState)
            ) {
                HorizontalMindMapNode(
                    nodeId = rootNodeId!!,
                    nodesMap = nodes,
                    collapsedNodeIds = collapsedNodeIds,
                    onToggleExpand = { nodeId ->
                        collapsedNodeIds = if (collapsedNodeIds.contains(nodeId)) {
                            collapsedNodeIds + nodeId
                        } else {
                            collapsedNodeIds - nodeId
                        }
                    },
                    onAddBranchClick = { branchDialogNode = it },
                    onEditNodeClick = { editDialogNode = it },
                    onStatusChange = { node, status -> viewModel.updateNodeStatus(node.id, status) },
                    onDeleteClick = { viewModel.deleteBranchCascade(it.id) }
                )
            }
        }"""

content = content.replace(old_tree_section, new_tree_section)

# We also need to add HorizontalMindMapNode somewhere in the file
# and remove RenderNodeTree to avoid Unused errors or just leave it. Let's just remove RenderNodeTree.

# Let's remove RenderNodeTree
render_node_pattern = r"@Composable\nfun RenderNodeTree\(.*?\}\n\}"
content = re.sub(render_node_pattern, "", content, flags=re.DOTALL)

horizontal_node = """
@Composable
fun HorizontalMindMapNode(
    nodeId: String,
    nodesMap: Map<String, WorkflowNode>,
    collapsedNodeIds: Set<String>,
    onToggleExpand: (String) -> Unit,
    onAddBranchClick: (WorkflowNode) -> Unit,
    onEditNodeClick: (WorkflowNode) -> Unit,
    onStatusChange: (WorkflowNode, NodeStatus) -> Unit,
    onDeleteClick: (WorkflowNode) -> Unit
) {
    val node = nodesMap[nodeId] ?: return
    val children = node.childIds.mapNotNull { nodesMap[it] }
    val isExpanded = !collapsedNodeIds.contains(node.id)

    Row(verticalAlignment = Alignment.CenterVertically) {
        // Node Card
        Box(modifier = Modifier.width(320.dp).padding(vertical = 12.dp, horizontal = 16.dp)) {
            Box(modifier = Modifier.fillMaxWidth()) {
                WorkflowNodeCard(
                    node = node,
                    onAddBranchClick = onAddBranchClick,
                    onEditNodeClick = onEditNodeClick,
                    onStatusChange = onStatusChange,
                    onDeleteClick = onDeleteClick
                )
                
                if (children.isNotEmpty()) {
                    Surface(
                        onClick = { onToggleExpand(node.id) },
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .offset(x = 12.dp)
                            .size(24.dp),
                        shape = androidx.compose.foundation.shape.CircleShape,
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shadowElevation = 2.dp
                    ) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.Remove else Icons.Default.Add,
                            contentDescription = "Toggle Collapse",
                            modifier = Modifier.padding(4.dp),
                            tint = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }
        }

        // Children subtree
        if (isExpanded && children.isNotEmpty()) {
            var firstChildY by remember { mutableStateOf(0f) }
            var lastChildY by remember { mutableStateOf(0f) }
            val strokeColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)

            Column(
                modifier = Modifier.drawBehind {
                    val strokeWidth = 2.dp.toPx()
                    drawLine(
                        color = strokeColor,
                        start = androidx.compose.ui.geometry.Offset(0f, firstChildY),
                        end = androidx.compose.ui.geometry.Offset(0f, lastChildY),
                        strokeWidth = strokeWidth
                    )
                }
            ) {
                children.forEachIndexed { index, child ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.onPlaced {
                            val center = it.positionInParent().y + it.size.height / 2f
                            if (index == 0) firstChildY = center
                            if (index == children.lastIndex) lastChildY = center
                        }
                    ) {
                        // Horizontal line connecting vertical trunk to child
                        Box(
                            modifier = Modifier
                                .width(30.dp)
                                .height(2.dp)
                                .background(strokeColor)
                        )
                        HorizontalMindMapNode(
                            nodeId = child.id,
                            nodesMap = nodesMap,
                            collapsedNodeIds = collapsedNodeIds,
                            onToggleExpand = onToggleExpand,
                            onAddBranchClick = onAddBranchClick,
                            onEditNodeClick = onEditNodeClick,
                            onStatusChange = onStatusChange,
                            onDeleteClick = onDeleteClick
                        )
                    }
                }
            }
        }
    }
}
"""

content = content + "\n" + horizontal_node

# Add imports
if "import androidx.compose.foundation.horizontalScroll" not in content:
    content = content.replace("import androidx.compose.foundation.layout.*", "import androidx.compose.foundation.layout.*\nimport androidx.compose.foundation.horizontalScroll\nimport androidx.compose.foundation.verticalScroll\nimport androidx.compose.foundation.rememberScrollState\nimport androidx.compose.ui.layout.onPlaced\nimport androidx.compose.ui.layout.positionInParent")
    content = content.replace("import androidx.compose.foundation.background", "import androidx.compose.foundation.background\nimport androidx.compose.foundation.horizontalScroll\nimport androidx.compose.foundation.verticalScroll\nimport androidx.compose.foundation.rememberScrollState\nimport androidx.compose.ui.layout.onPlaced\nimport androidx.compose.ui.layout.positionInParent")

with open("app/src/main/java/com/example/ui/workflow/WorkflowMindMapScreen.kt", "w") as f:
    f.write(content)
