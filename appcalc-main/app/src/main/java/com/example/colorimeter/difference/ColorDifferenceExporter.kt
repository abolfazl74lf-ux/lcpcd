package com.example.colorimeter.difference

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ColorDifferenceExporter {

    fun formatAsText(measurements: List<DeltaEMeasurement>): String {
        val sb = StringBuilder()
        sb.append("Color Difference (ΔE*ab) Summary\n")
        sb.append("================================\n\n")

        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

        for (m in measurements) {
            val dateStr = sdf.format(Date(m.timestamp))
            sb.append("Sample: ${m.title}\n")
            sb.append("Date: $dateStr\n")
            sb.append("Reference: ${m.referenceColorHex}\n")
            sb.append("Sample: ${m.sampleColorHex}\n")
            sb.append("ΔE*ab: ${String.format(Locale.US, "%.2f", m.deltaEValue)}\n")
            sb.append("--------------------------------\n")
        }

        return sb.toString()
    }

    suspend fun generateCsvFile(context: Context, measurements: List<DeltaEMeasurement>): Result<File> = withContext(Dispatchers.IO) {
        try {
            val exportsDir = File(context.cacheDir, "exports").apply {
                if (!exists()) mkdirs()
            }

            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val file = File(exportsDir, "color_difference_$timestamp.csv")

            FileWriter(file).use { writer ->
                // Write Header: Date, Title, Reference, Sample, DeltaE
                writer.append("Date,Title,Reference,Sample,DeltaE\n")

                val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

                for (m in measurements) {
                    val dateStr = sdf.format(Date(m.timestamp))
                    val escapedTitle = if (m.title.contains(",") || m.title.contains("\"")) {
                        "\"${m.title.replace("\"", "\"\"")}\""
                    } else {
                        m.title
                    }

                    val row = listOf(
                        dateStr,
                        escapedTitle,
                        m.referenceColorHex,
                        m.sampleColorHex,
                        String.format(Locale.US, "%.2f", m.deltaEValue)
                    )
                    writer.append(row.joinToString(separator = ",")).append("\n")
                }
            }
            Result.success(file)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }

    fun shareText(context: Context, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Color Difference (ΔE) Measurements")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Share via"))
    }

    fun shareFile(context: Context, file: File, mimeType: String = "text/csv") {
        try {
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(Intent.createChooser(intent, "Export CSV"))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
