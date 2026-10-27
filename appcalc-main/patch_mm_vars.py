with open("app/src/main/java/com/example/ui/workflow/WorkflowMindMapScreen.kt", "r") as f:
    lines = f.readlines()

new_lines = []
skip = False
for i, line in enumerate(lines):
    if "val pdfExportLauncher = rememberLauncherForActivityResult(" in line:
        skip = True
    
    if not skip:
        new_lines.append(line)
        
    if skip and "    )" in line and "val title by viewModel.currentWorkflowTitle" in "".join(lines[i+1:i+3]):
        skip = False
        # Insert the launcher after flattenedTree
        pass

# Now we need to insert the launcher after flattenedTree
final_lines = []
for i, line in enumerate(new_lines):
    final_lines.append(line)
    if "    } ?: emptyList()" in line and "}" in new_lines[i+1]:
        # We found the end of flattenedTree block
        final_lines.append(new_lines[i+1])
        final_lines.append("\n    val pdfExportLauncher = rememberLauncherForActivityResult(\n")
        final_lines.append('        contract = ActivityResultContracts.CreateDocument("application/pdf"),\n')
        final_lines.append("        onResult = { uri ->\n")
        final_lines.append("            if (uri != null) {\n")
        final_lines.append("                coroutineScope.launch {\n")
        final_lines.append("                    try {\n")
        final_lines.append("                        WorkflowPdfExporter.exportWorkflowToPdf(\n")
        final_lines.append("                            context = context,\n")
        final_lines.append("                            uri = uri,\n")
        final_lines.append("                            title = title,\n")
        final_lines.append("                            flattenedNodes = flattenedTree\n")
        final_lines.append("                        )\n")
        final_lines.append('                        Toast.makeText(context, "PDF Exported Successfully!", Toast.LENGTH_SHORT).show()\n')
        final_lines.append("                    } catch (e: Exception) {\n")
        final_lines.append('                        Toast.makeText(context, "Failed to export PDF: ${e.message}", Toast.LENGTH_LONG).show()\n')
        final_lines.append("                    }\n")
        final_lines.append("                }\n")
        final_lines.append("            }\n")
        final_lines.append("        }\n")
        final_lines.append("    )\n")
        # continue loop but skip the next line which is the `}` we just manually appended
        
# Actually this is error prone, let's just do a regex replace on the entire content

with open("app/src/main/java/com/example/ui/workflow/WorkflowMindMapScreen.kt", "r") as f:
    content = f.read()

import re

old_chunk = r"    val pdfExportLauncher = rememberLauncherForActivityResult\([\s\S]*?    \)\s*val title by viewModel\.currentWorkflowTitle\.collectAsState\(\)"

new_chunk = """    val title by viewModel.currentWorkflowTitle.collectAsState()"""

content = re.sub(old_chunk, new_chunk, content)

old_flatten = r"    val flattenedTree = remember\(nodes, rootNodeId, collapsedNodeIds\) \{\s*rootNodeId\?\.let \{\s*rootId ->\s*flattenTree\(rootId, nodes, collapsedNodeIds\)\s*\} \?\: emptyList\(\)\s*\}"

new_flatten = """    val flattenedTree = remember(nodes, rootNodeId, collapsedNodeIds) {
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

content = re.sub(old_flatten, new_flatten, content)

with open("app/src/main/java/com/example/ui/workflow/WorkflowMindMapScreen.kt", "w") as f:
    f.write(content)
