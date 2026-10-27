import re

file_path = "app/src/main/java/com/example/ui/notebook/LabNotebookViewModel.kt"
with open(file_path, "r") as f:
    content = f.read()

old_logic = """                val exporter = NoteExporter()
                val content = when (format) {
                    ExportFormat.MARKDOWN -> exporter.generateMarkdown(note)
                    ExportFormat.HTML -> exporter.generateHtml(note)
                }

                val exportManager = ExportManager(getApplication())
                val uri = exportManager.saveExportAndGetUri(content, format)"""

new_logic = """                val uri = if (format == ExportFormat.ZIP) {
                    val zipExporter = ZipNoteExporter(getApplication())
                    zipExporter.exportToZip(note)
                } else {
                    val exporter = NoteExporter()
                    val content = when (format) {
                        ExportFormat.MARKDOWN -> exporter.generateMarkdown(note)
                        ExportFormat.HTML -> exporter.generateHtml(note)
                        else -> ""
                    }
                    val exportManager = ExportManager(getApplication())
                    exportManager.saveExportAndGetUri(content, format)
                }"""

content = content.replace(old_logic, new_logic)

with open(file_path, "w") as f:
    f.write(content)
