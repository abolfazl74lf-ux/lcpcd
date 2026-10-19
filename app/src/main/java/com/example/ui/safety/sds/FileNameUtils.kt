package com.example.ui.safety.sds

import java.io.File
import java.util.Locale

object FileNameUtils {
    fun generateSmartFileName(query: String, fallbackOriginalName: String, directory: File): String {
        val sanitizedQuery = query.trim()
            .replace(Regex("""[\\/:*?"<>|]"""), "")
            .split(" ")
            .joinToString(" ") { word ->
                word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
            }

        var baseName = if (sanitizedQuery.isNotBlank()) {
            sanitizedQuery
        } else {
            fallbackOriginalName.removeSuffix(".pdf").removeSuffix(".PDF")
        }
        
        if (baseName.isBlank()) {
            baseName = "document"
        }

        var fileName = "$baseName.pdf"
        var counter = 1
        var targetFile = File(directory, fileName)

        while (targetFile.exists()) {
            fileName = "$baseName ($counter).pdf"
            targetFile = File(directory, fileName)
            counter++
        }

        return fileName
    }
    
    fun sanitizeRename(newName: String): String {
        val sanitized = newName.trim().replace(Regex("""[\\/:*?"<>|]"""), "")
        if (!sanitized.lowercase().endsWith(".pdf")) {
            return "$sanitized.pdf"
        }
        return sanitized
    }
}
