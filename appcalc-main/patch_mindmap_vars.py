import re

with open("app/src/main/java/com/example/ui/workflow/WorkflowMindMapScreen.kt", "r") as f:
    content = f.read()

old_launcher_order = """    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
        onResult = { uri ->
            if (uri != null) {
                coroutineScope.launch {
                    try {
                        WorkflowPdfExporter.exportWorkflowToPdf(
                            context = context,
                            uri = uri,
                            title = title,
                            flattenedNodes = flattenedTree
                        )
                        Toast.makeText(context, "PDF Exported Successfully!", Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Toast.makeText(context, "Failed to export PDF: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    )
    
    val title by viewModel.currentWorkflowTitle.collectAsState()
    val nodes by viewModel.nodes.collectAsState()
    val rootNodeId by viewModel.rootNodeId.collectAsState()
    var collapsedNodeIds by remember { mutableStateOf(setOf<String>()) }
    var branchDialogNode by remember { mutableStateOf<WorkflowNode?>(null) }

    val flattenedTree = remember(nodes, rootNodeId, collapsedNodeIds) {
        rootNodeId?.let { rootId ->
            flattenTree(rootId, nodes, collapsedNodeIds)
        } ?: emptyList()
    }"""

new_launcher_order = """    val title by viewModel.currentWorkflowTitle.collectAsState()
    val nodes by viewModel.nodes.collectAsState()
    val rootNodeId by viewModel.rootNodeId.collectAsState()
    var collapsedNodeIds by remember { mutableStateOf(setOf<String>()) }
    var branchDialogNode by remember { mutableStateOf<WorkflowNode?>(null) }

    val flattenedTree = remember(nodes, rootNodeId, collapsedNodeIds) {
        rootNodeId?.let { rootId ->
            flattenTree(rootId, nodes, collapsedNodeIds)
        } ?: emptyList()
    }
    
    val pdfExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
        onResult = { uri ->
            if (uri != null) {
                coroutineScope.launch {
                    try {
                        WorkflowPdfExporter.exportWorkflowToPdf(
                            context = context,
                            uri = uri,
                            title = title,
                            flattenedNodes = flattenedTree
                        )
                        Toast.makeText(context, "PDF Exported Successfully!", Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Toast.makeText(context, "Failed to export PDF: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    )"""

content = content.replace(old_launcher_order, new_launcher_order)

with open("app/src/main/java/com/example/ui/workflow/WorkflowMindMapScreen.kt", "w") as f:
    f.write(content)
