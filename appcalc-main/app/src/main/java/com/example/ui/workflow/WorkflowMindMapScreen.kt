package com.example.ui.workflow

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import android.widget.Toast
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.workflow.NodeStatus
import com.example.data.workflow.WorkflowNode
import kotlinx.coroutines.launch

data class TreeItem(
    val node: WorkflowNode,
    val isLastPath: List<Boolean>,
    val isExpanded: Boolean
)

fun flattenTreeList(
    node: WorkflowNode,
    collapsedNodeIds: Set<String>,
    isLastPath: List<Boolean> = emptyList()
): List<TreeItem> {
    val isExpanded = !collapsedNodeIds.contains(node.id)
    val result = mutableListOf(TreeItem(node, isLastPath, isExpanded))
    if (isExpanded && node.children.isNotEmpty()) {
        node.children.forEachIndexed { index, child ->
            val isLast = index == node.children.size - 1
            result.addAll(
                flattenTreeList(
                    node = child,
                    collapsedNodeIds = collapsedNodeIds,
                    isLastPath = isLastPath + isLast
                )
            )
        }
    }
    return result
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun WorkflowMindMapScreen(
    projectId: String,
    onBack: () -> Unit,
    viewModel: WorkflowEditorViewModel = viewModel()
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    LaunchedEffect(projectId) {
        viewModel.loadProject(projectId)
    }

    val project by viewModel.project.collectAsState()
    val title = project?.title ?: "Loading..."
    val rootNodeId = project?.rootNode?.id
    val nodes = project?.rootNode?.let { flattenTree(it) } ?: emptyMap()

    var collapsedNodeIds by remember { mutableStateOf(setOf<String>()) }
    var branchDialogNode by remember { mutableStateOf<WorkflowNode?>(null) }
    var editDialogNode by remember { mutableStateOf<WorkflowNode?>(null) }

    val flattenedTree = remember(project, collapsedNodeIds) {
        project?.rootNode?.let { flattenTreeList(it, collapsedNodeIds) } ?: emptyList()
    }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
        onResult = { uri ->
            if (uri != null) {
                coroutineScope.launch {
                    try {
                        val root = project?.rootNode
                        if (root != null) {
                            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                                MindMapPdfExporter.writeMindMapToStream(outputStream, root, title)
                            }
                        } else {
                            WorkflowPdfExporter.exportWorkflowToPdf(
                                context = context,
                                uri = uri,
                                title = title,
                                flattenedNodes = flattenedTree
                            )
                        }
                        Toast.makeText(context, "Vector PDF Exported Successfully!", Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Toast.makeText(context, "Failed to export PDF: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    )

    if (branchDialogNode != null) {
        BranchCreationDialog(
            onDismiss = { branchDialogNode = null },
            onConfirm = { title, fixedFactors, variableFactors, testResult ->
                viewModel.addBranch(
                    parentId = branchDialogNode!!.id,
                    title = title,
                    fixedFactors = fixedFactors,
                    variableFactors = variableFactors,
                    testResult = testResult
                )
                collapsedNodeIds = collapsedNodeIds - branchDialogNode!!.id
                branchDialogNode = null
            }
        )
    }


    if (editDialogNode != null) {
        EditBranchDialog(
            node = editDialogNode!!,
            onDismiss = { editDialogNode = null },
            onConfirm = { title: String, status: NodeStatus, branchCondition: String, fixedFactors: String, variableFactors: String, testResult: String ->
                viewModel.updateNode(
                    nodeId = editDialogNode!!.id,
                    title = title,
                    status = status,
                    branchCondition = branchCondition,
                    fixedFactors = fixedFactors,
                    variableFactors = variableFactors,
                    testResult = testResult
                )
                editDialogNode = null
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        val root = project?.rootNode
                        if (root != null) {
                            coroutineScope.launch {
                                val result = MindMapPdfExporter.exportMindMapToPdf(
                                    context = context,
                                    rootNode = root,
                                    projectName = title
                                )
                                result.onSuccess { uri ->
                                    val shareIntent = MindMapPdfExporter.createShareIntent(
                                        context = context,
                                        uri = uri,
                                        projectName = title
                                    )
                                    context.startActivity(android.content.Intent.createChooser(shareIntent, "Share Vector Mind Map"))
                                }.onFailure { e ->
                                    Toast.makeText(context, "Share failed: ${e.message}", Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    }) {
                        Icon(Icons.Default.Share, contentDescription = "Share Vector PDF")
                    }
                    IconButton(onClick = {
                        val filename = "${title.replace(" ", "_")}_MindMap.pdf"
                        pdfExportLauncher.launch(filename)
                    }) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = "Export PDF")
                    }
                }
            )
        }
    ) { padding ->
        if (rootNodeId == null || nodes.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("No data")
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
        }
    }
}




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
    val children = node.children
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

fun flattenTree(node: WorkflowNode): Map<String, WorkflowNode> {
    val map = mutableMapOf<String, WorkflowNode>()
    map[node.id] = node
    node.children.forEach { child ->
        map.putAll(flattenTree(child))
    }
    return map
}
