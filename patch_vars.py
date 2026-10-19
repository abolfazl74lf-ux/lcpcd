import re

with open("app/src/main/java/com/example/ui/workflow/WorkflowMindMapScreen.kt", "r") as f:
    content = f.read()

# Replace the launcher instantiation
old_launcher = r"    val pdfExportLauncher = rememberLauncherForActivityResult\([\s\S]*?flattenedNodes = flattenedTree[\s\S]*?\)[\s\S]*?val title by viewModel\.currentWorkflowTitle\.collectAsState\(\)"

# Build the new order
new_launcher = """    val title by viewModel.currentWorkflowTitle.collectAsState()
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
    )
    
    // We already moved the rest, but since we matched all the way to `val title by...` we need to remove the duplicate ones left over.
"""

# The earlier python script did not replace properly due to whitespace/formatting mismatch. We'll just do it more robustly.

with open("app/src/main/java/com/example/ui/workflow/WorkflowMindMapScreen.kt", "r") as f:
    lines = f.readlines()
    
# We will just write a specific file instead
