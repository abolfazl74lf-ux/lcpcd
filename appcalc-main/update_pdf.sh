cat << 'INNER' > app/src/main/java/com/example/data/sds/local/PdfGenerator.kt
package com.example.data.sds.local

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.sds.remote.RemoteSdsResult
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfGenerator {
    fun generateSdsPdf(result: RemoteSdsResult, outputFile: File) {
        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 size
        var page = document.startPage(pageInfo)
        var canvas: Canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.BLACK
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val headerPaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val subHeaderPaint = Paint().apply {
            color = Color.BLACK
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val normalPaint = Paint().apply {
            color = Color.BLACK
            textSize = 12f
        }

        val linkPaint = Paint().apply {
            color = Color.BLUE
            textSize = 12f
            isUnderlineText = true
        }

        var y = 50f
        val startX = 50f
        val maxPageHeight = 800f

        fun checkPage() {
            if (y > maxPageHeight) {
                document.finishPage(page)
                page = document.startPage(pageInfo)
                canvas = page.canvas
                y = 50f
            }
        }

        fun drawWrappedText(text: String, x: Float, paint: Paint) {
            val words = text.split(" ")
            var line = ""
            for (word in words) {
                val testLine = if (line.isEmpty()) word else "\$line \$word"
                val width = paint.measureText(testLine)
                if (width > (595 - startX * 2)) {
                    canvas.drawText(line, x, y, paint)
                    y += 15f
                    checkPage()
                    line = word
                } else {
                    line = testLine
                }
            }
            if (line.isNotEmpty()) {
                canvas.drawText(line, x, y, paint)
                y += 15f
                checkPage()
            }
        }

        // Title
        canvas.drawText("Safety Data Sheet Summary", startX, y, titlePaint)
        y += 40f
        checkPage()

        // Chemical Info
        canvas.drawText("Chemical Name: \${result.chemicalName}", startX, y, headerPaint)
        y += 20f
        canvas.drawText("CAS Number: \${result.casNumber}", startX, y, normalPaint)
        y += 20f
        canvas.drawText("Molecular Formula: \${result.molecularFormula}", startX, y, normalPaint)
        y += 30f
        checkPage()

        // Hazard Info
        canvas.drawText("1. GHS Hazard Information", startX, y, headerPaint)
        y += 20f
        checkPage()
        
        if (!result.signalWord.isNullOrBlank()) {
            canvas.drawText("Signal Word: \${result.signalWord}", startX, y, normalPaint)
            y += 20f
            checkPage()
        }

        if (result.ghsHazardCodes.isNotEmpty()) {
            canvas.drawText("GHS Hazard Statements:", startX, y, normalPaint)
            y += 15f
            checkPage()
            result.ghsHazardCodes.forEach { hazard ->
                drawWrappedText("- \$hazard", startX + 10f, normalPaint)
            }
        } else {
            canvas.drawText("No GHS Hazard Statements found.", startX, y, normalPaint)
            y += 20f
        }
        y += 20f
        checkPage()
        
        // Extended Hazards
        if (result.extendedHazards.isNotEmpty()) {
            canvas.drawText("2. Extended Safety and Hazards", startX, y, headerPaint)
            y += 20f
            checkPage()
            
            result.extendedHazards.forEach { section ->
                canvas.drawText(section.title, startX, y, subHeaderPaint)
                y += 15f
                checkPage()
                
                section.items.forEach { item ->
                    drawWrappedText("- \$item", startX + 10f, normalPaint)
                }
                y += 10f
                checkPage()
            }
        }

        // Source Info
        y += 20f
        checkPage()
        canvas.drawText("Data Source: \${result.source.displayName}", startX, y, headerPaint)
        y += 20f
        canvas.drawText("Original Link:", startX, y, normalPaint)
        y += 15f
        checkPage()
        
        drawWrappedText(result.downloadUrl, startX, linkPaint)
        y += 30f
        checkPage()

        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        canvas.drawText("Generated on: \${dateFormat.format(Date())}", startX, y, normalPaint)

        document.finishPage(page)

        FileOutputStream(outputFile).use { out ->
            document.writeTo(out)
        }
        document.close()
    }
}
INNER
