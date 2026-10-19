package com.example.ui.notebook

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.db.BlockType
import com.example.data.db.LabNote
import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ZipNoteExporter(private val context: Context) {

    fun exportToZip(note: LabNote): Uri {
        val timestamp = Instant.now().toEpochMilli()
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        
        val tempDirName = "Lab_Report_$timestamp"
        val tempDir = File(exportDir, tempDirName).apply { mkdirs() }
        val mediaDir = File(tempDir, "media").apply { mkdirs() }

        var imageCounter = 1
        var audioCounter = 1

        val timeFormatter = DateTimeFormatter
            .ofLocalizedDateTime(FormatStyle.MEDIUM)
            .withZone(ZoneId.systemDefault())

        val markdownContent = buildString {
            // YAML frontmatter
            appendLine("---")
            appendLine("title: \"${note.title}\"")
            appendLine("date: \"${Instant.ofEpochMilli(note.timestamp)}\"")
            appendLine("entries: ${note.blocks.size}")
            appendLine("---")
            appendLine()
            appendLine("# ${note.title}")
            appendLine()

            note.blocks.forEach { block ->
                val blockTime = block.timestamp?.let {
                    try { timeFormatter.format(Instant.parse(it)) } catch(e: Exception) { it }
                } ?: "Unknown Time"

                when (block.type) {
                    BlockType.TEXT -> {
                        if (block.textContent.isNotBlank()) {
                            appendLine("### $blockTime - Text")
                            appendLine(block.textContent)
                            appendLine()
                        }
                    }
                    BlockType.IMAGE -> {
                        val uris = block.getAllImageUris()
                        uris.forEach { uri ->
                            val extension = getExtensionFromUri(uri) ?: "jpg"
                            val fileName = "image_$imageCounter.$extension"
                            val destFile = File(mediaDir, fileName)
                            if (copyMedia(uri, destFile)) {
                                appendLine("### $blockTime - Image")
                                appendLine("![](media/$fileName)")
                                appendLine()
                                imageCounter++
                            }
                        }
                        if (block.textContent.isNotBlank()) {
                            appendLine("Caption: ${block.textContent}")
                            appendLine()
                        }
                    }
                    BlockType.AUDIO -> {
                        val extension = getExtensionFromUri(block.mediaUri) ?: "3gp"
                        val fileName = "audio_$audioCounter.$extension"
                        val destFile = File(mediaDir, fileName)
                        if (copyMedia(block.mediaUri, destFile)) {
                            appendLine("### $blockTime - Audio")
                            appendLine("[Audio Entry](media/$fileName)")
                            appendLine()
                            audioCounter++
                        }
                    }
                }
            }
        }

        File(tempDir, "report.md").writeText(markdownContent)

        val zipFile = File(exportDir, "$tempDirName.zip")
        zipDirectory(tempDir, zipFile)

        // Clean up temp directory
        tempDir.deleteRecursively()

        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            zipFile
        )
    }

    private fun getExtensionFromUri(uriString: String?): String? {
        if (uriString == null) return null
        val uri = Uri.parse(uriString)
        val path = uri.path ?: return null
        val lastDot = path.lastIndexOf('.')
        return if (lastDot != -1) path.substring(lastDot + 1) else null
    }

    private fun copyMedia(uriString: String?, destFile: File): Boolean {
        if (uriString == null) return false
        return try {
            val uri = Uri.parse(uriString)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    private fun zipDirectory(sourceDir: File, zipFile: File) {
        ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
            sourceDir.walkTopDown().filter { it.isFile }.forEach { file ->
                val zipEntryName = file.absolutePath.substring(sourceDir.absolutePath.length + 1)
                val zipEntry = ZipEntry(zipEntryName)
                zos.putNextEntry(zipEntry)
                file.inputStream().use { it.copyTo(zos) }
                zos.closeEntry()
            }
        }
    }
}
