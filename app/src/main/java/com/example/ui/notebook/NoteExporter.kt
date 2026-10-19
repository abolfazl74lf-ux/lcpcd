package com.example.ui.notebook

import com.example.data.db.BlockType
import com.example.data.db.LabNote
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

enum class ExportFormat(val extension: String, val mimeType: String) {
    MARKDOWN("md", "text/markdown"),
    HTML("html", "text/html"),
    ZIP("zip", "application/zip")
}

class NoteExporter {

    private val timeFormatter = DateTimeFormatter
        .ofLocalizedDateTime(FormatStyle.MEDIUM)
        .withZone(ZoneId.systemDefault())

    fun generateMarkdown(note: LabNote): String = buildString {
        appendLine("# ${note.title}")
        appendLine("**Date:** ${timeFormatter.format(Instant.ofEpochMilli(note.timestamp))}")
        appendLine("**Total Entries:** ${note.blocks.size}")
        appendLine("\n---\n")

        note.blocks.forEach { block ->
            val timestampStr = block.timestamp?.let { 
                try { timeFormatter.format(Instant.parse(it)) } catch(e: Exception) { it }
            } ?: "Unknown Time"
            
            appendLine("### $timestampStr - `${block.type.name}`")
            
            when (block.type) {
                BlockType.TEXT -> {
                    if (block.textContent.isNotBlank()) {
                        appendLine(block.textContent)
                    }
                }
                BlockType.IMAGE -> {
                    val uris = block.getAllImageUris()
                    uris.forEach { uri ->
                        appendLine("![Captured Image]($uri)")
                    }
                    if (block.textContent.isNotBlank()) {
                        appendLine("*Caption: ${block.textContent}*")
                    }
                }
                BlockType.AUDIO -> appendLine("🎵 *Audio Recording:* [${block.mediaUri}](${block.mediaUri})")
            }
            appendLine("\n---\n")
        }
    }

    fun generateHtml(note: LabNote): String = buildString {
        appendLine("""
            <!DOCTYPE html>
            <html lang="en">
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <title>${note.title}</title>
                <style>
                    :root { --primary: #007AFF; --text: #333; --bg: #fff; --line: #e5e5ea; }
                    body { font-family: system-ui, -apple-system, sans-serif; line-height: 1.6; max-width: 800px; margin: 0 auto; padding: 2rem; color: var(--text); background: var(--bg); }
                    header { margin-bottom: 3rem; border-bottom: 2px solid var(--line); padding-bottom: 1rem; }
                    .timeline { border-left: 3px solid var(--primary); padding-left: 2rem; margin-left: 1rem; }
                    .entry { margin-bottom: 2.5rem; position: relative; }
                    .entry::before { content: ''; position: absolute; left: -39px; top: 6px; width: 14px; height: 14px; background: var(--primary); border-radius: 50%; border: 3px solid var(--bg); }
                    .time { font-size: 0.9em; color: #666; font-weight: 600; display: flex; align-items: center; gap: 8px; margin-bottom: 0.5rem; }
                    .badge { font-size: 0.75em; padding: 2px 8px; border-radius: 12px; background: #f2f2f7; text-transform: uppercase; letter-spacing: 0.5px; }
                    figure { margin: 1rem 0; }
                    img { max-width: 100%; height: auto; max-height: 65vh; object-fit: contain; border-radius: 16px; border: 1px solid var(--line); }
                    audio { width: 100%; max-width: 400px; margin-top: 0.5rem; }
                    @media print {
                        body { padding: 0; }
                        .timeline { border-left: 2px solid #000; }
                        .entry::before { background: #000; }
                        .badge { border: 1px solid #000; }
                    }
                </style>
            </head>
            <body>
                <header>
                    <h1>${note.title}</h1>
                    <p><strong>Generated:</strong> ${timeFormatter.format(Instant.now())} | <strong>Entries:</strong> ${note.blocks.size}</p>
                </header>
                <div class="timeline">
        """.trimIndent())

        note.blocks.forEach { block ->
            val timestampStr = block.timestamp?.let { 
                try { timeFormatter.format(Instant.parse(it)) } catch(e: Exception) { it }
            } ?: "Unknown Time"
            
            appendLine("""
                    <article class="entry">
                        <time class="time">$timestampStr <span class="badge">${block.type.name}</span></time>
                        <div class="content">
            """.trimIndent())

            when (block.type) {
                BlockType.TEXT -> {
                    if (block.textContent.isNotBlank()) {
                        appendLine("            <p>${block.textContent.replace("\n", "<br>")}</p>")
                    }
                }
                BlockType.IMAGE -> {
                    val uris = block.getAllImageUris()
                    uris.forEach { uri ->
                        appendLine("            <figure><img src=\"$uri\" alt=\"Lab Image\"/></figure>")
                    }
                    if (block.textContent.isNotBlank()) {
                        appendLine("            <figcaption><p><em>${block.textContent}</em></p></figcaption>")
                    }
                }
                BlockType.AUDIO -> appendLine("            <audio controls src=\"${block.mediaUri}\"></audio>")
            }

            appendLine("""
                        </div>
                    </article>
            """.trimIndent())
        }
        appendLine("    </div>\n</body>\n</html>")
    }
}
