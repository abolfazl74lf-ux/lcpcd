import re

with open("app/src/main/java/com/example/ui/workflow/WorkflowMindMapScreen.kt", "r") as f:
    content = f.read()

# Add imports
imports_to_add = """import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.PictureAsPdf
"""
content = content.replace("import android.widget.Toast", imports_to_add + "import android.widget.Toast")

# Add the launcher inside the composable, right after the coroutineScope declaration
launcher_code = """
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
"""
content = content.replace("val coroutineScope = rememberCoroutineScope()", "val coroutineScope = rememberCoroutineScope()" + launcher_code)

# Replace the Share action with PDF Export action
old_share_action = """                    IconButton(onClick = {
                        coroutineScope.launch {
                            val json = viewModel.exportTreeAsJson()
                            Toast.makeText(context, "Tree Exported!", Toast.LENGTH_SHORT).show()
                            println("EXPORTED JSON:\\n$json")
                        }
                    }) {
                        Icon(Icons.Default.Share, contentDescription = "Export JSON")
                    }"""

new_pdf_action = """                    IconButton(onClick = {
                        val filename = "${title.replace(" ", "_")}_Report.pdf"
                        pdfExportLauncher.launch(filename)
                    }) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = "Export PDF")
                    }"""

content = content.replace(old_share_action, new_pdf_action)

with open("app/src/main/java/com/example/ui/workflow/WorkflowMindMapScreen.kt", "w") as f:
    f.write(content)
