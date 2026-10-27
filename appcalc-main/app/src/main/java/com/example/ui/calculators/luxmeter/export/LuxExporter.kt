package com.example.ui.calculators.luxmeter.export

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.db.LuxMeasurementEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object LuxExporter {
    fun formatAsText(measurements: List<LuxMeasurementEntity>): String {
        val sb = StringBuilder()
        sb.append("Lux Measurements Summary\n")
        sb.append("========================\n\n")

        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

        for (m in measurements) {
            val dateStr = sdf.format(Date(m.timestamp))
            sb.append("Sample: ${m.title}\n")
            sb.append("Time: $dateStr\n")
            sb.append("Lux: ${String.format(Locale.US, "%.1f", m.lux)} lx\n")
            sb.append("Foot-candle: ${String.format(Locale.US, "%.2f", m.footCandle)} fc\n")
            sb.append("EV: ${String.format(Locale.US, "%.2f", m.exposureValue)}\n")
            sb.append("Category: ${m.category}\n")
            sb.append("------------------------\n")
        }

        return sb.toString()
    }

    suspend fun generateCsvFile(context: Context, measurements: List<LuxMeasurementEntity>): Result<File> = withContext(Dispatchers.IO) {
        try {
            val exportsDir = File(context.cacheDir, "exports")
            if (!exportsDir.exists()) {
                exportsDir.mkdirs()
            }

            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val file = File(exportsDir, "lux_measurements_$timestamp.csv")

            FileWriter(file).use { writer ->
                // Write Header
                writer.append("Sample Name,Illuminance (lx),Foot-candle (fc),Exposure Value (EV),Environment Category,Timestamp\n")
                
                val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

                for (m in measurements) {
                    val dateStr = sdf.format(Date(m.timestamp))
                    
                    // Escape title if it contains commas or quotes
                    val escapedTitle = if (m.title.contains(",") || m.title.contains("\"")) {
                        "\"${m.title.replace("\"", "\"\"")}\""
                    } else {
                        m.title
                    }

                    val row = listOf(
                        escapedTitle,
                        String.format(Locale.US, "%.2f", m.lux),
                        String.format(Locale.US, "%.2f", m.footCandle),
                        String.format(Locale.US, "%.2f", m.exposureValue),
                        m.category,
                        dateStr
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

    fun generateCsvString(measurements: List<LuxMeasurementEntity>): String {
        val sb = StringBuilder()
        // Header
        sb.append("Sample Name,Illuminance (lx),Foot-candle (fc),Exposure Value (EV),Environment Category,Timestamp\n")
        
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

        for (m in measurements) {
            val dateStr = sdf.format(Date(m.timestamp))
            
            // Escape title if it contains commas or quotes
            val escapedTitle = if (m.title.contains(",") || m.title.contains("\"")) {
                "\"${m.title.replace("\"", "\"\"")}\""
            } else {
                m.title
            }

            val row = listOf(
                escapedTitle,
                String.format(Locale.US, "%.2f", m.lux),
                String.format(Locale.US, "%.2f", m.footCandle),
                String.format(Locale.US, "%.2f", m.exposureValue),
                m.category,
                dateStr
            )
            sb.append(row.joinToString(separator = ",")).append("\n")
        }
        return sb.toString()
    }

    fun shareText(context: Context, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Lux Measurements")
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
            context.startActivity(Intent.createChooser(intent, "Share CSV"))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
