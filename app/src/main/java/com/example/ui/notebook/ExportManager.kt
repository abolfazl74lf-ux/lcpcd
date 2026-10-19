package com.example.ui.notebook

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.time.Instant

class ExportManager(private val context: Context) {

    fun saveExportAndGetUri(content: String, format: ExportFormat): Uri {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        
        // Clean up old exports
        exportDir.listFiles()?.forEach { it.delete() }

        val fileName = "Lab_Note_${Instant.now().toEpochMilli()}.${format.extension}"
        val file = File(exportDir, fileName)
        
        file.writeText(content)

        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }
}
