package com.example.colorimeter.export

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.db.ColorMeasurementEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

object ColorExporter {

    fun formatAsText(measurements: List<ColorMeasurementEntity>): String {
        val sb = StringBuilder()
        sb.append("Colorimeter & Color Extractor Measurements\n")
        sb.append("=========================================\n\n")

        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

        for (m in measurements) {
            val dateStr = sdf.format(Date(m.timestamp))
            val imageInfo = m.imagePath?.let { "Image File: ${File(it).name}\n" } ?: ""
            sb.append("Sample: ${m.sampleName}\n")
            sb.append(imageInfo)
            sb.append("Time: $dateStr\n")
            sb.append("HEX: ${m.hex}\n")
            sb.append("RGB: (${m.red}, ${m.green}, ${m.blue})\n")
            sb.append("HSV: (${m.hue.roundToInt()}°, ${m.saturation.roundToInt()}%, ${m.value.roundToInt()}%)\n")
            sb.append("CMYK: (${m.cyan}%, ${m.magenta}%, ${m.yellow}%, ${m.black}%)\n")
            sb.append("CIE L*a*b*: (${String.format(Locale.US, "%.2f", m.cielabL)}, ${String.format(Locale.US, "%.2f", m.cielabA)}, ${String.format(Locale.US, "%.2f", m.cielabB)})\n")
            sb.append("-----------------------------------------\n")
        }

        return sb.toString()
    }

    suspend fun generateCsvFile(context: Context, measurements: List<ColorMeasurementEntity>): Result<File> = withContext(Dispatchers.IO) {
        try {
            val exportsDir = File(context.cacheDir, "exports")
            if (!exportsDir.exists()) {
                exportsDir.mkdirs()
            }

            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val file = File(exportsDir, "color_measurements_$timestamp.csv")

            FileWriter(file).use { writer ->
                // Write CSV Header
                writer.append("Sample Name,Image File,HEX,RGB,HSV,CMYK,CIE_L*,CIE_a*,CIE_b*,Red,Green,Blue,Hue (deg),Saturation (%),Value (%),Cyan (%),Magenta (%),Yellow (%),Black (%),Timestamp\n")

                val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

                for (m in measurements) {
                    val dateStr = sdf.format(Date(m.timestamp))
                    val imageFileName = m.imagePath?.let { File(it).name } ?: ""

                    val escapedTitle = if (m.sampleName.contains(",") || m.sampleName.contains("\"")) {
                        "\"${m.sampleName.replace("\"", "\"\"")}\""
                    } else {
                        m.sampleName
                    }

                    val rgbStr = "\"(${m.red}, ${m.green}, ${m.blue})\""
                    val hsvStr = "\"(${m.hue.roundToInt()}°, ${m.saturation.roundToInt()}%, ${m.value.roundToInt()}%)\""
                    val cmykStr = "\"(${m.cyan}%, ${m.magenta}%, ${m.yellow}%, ${m.black}%)\""

                    val row = listOf(
                        escapedTitle,
                        imageFileName,
                        m.hex,
                        rgbStr,
                        hsvStr,
                        cmykStr,
                        String.format(Locale.US, "%.2f", m.cielabL),
                        String.format(Locale.US, "%.2f", m.cielabA),
                        String.format(Locale.US, "%.2f", m.cielabB),
                        m.red.toString(),
                        m.green.toString(),
                        m.blue.toString(),
                        String.format(Locale.US, "%.1f", m.hue),
                        String.format(Locale.US, "%.1f", m.saturation),
                        String.format(Locale.US, "%.1f", m.value),
                        m.cyan.toString(),
                        m.magenta.toString(),
                        m.yellow.toString(),
                        m.black.toString(),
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

    fun shareText(context: Context, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Color Measurements")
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
