package com.example.ui.workflow

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object WorkflowPdfExporter {
    suspend fun exportWorkflowToPdf(
        context: Context,
        uri: Uri,
        title: String,
        flattenedNodes: List<TreeItem>
    ) {
        withContext(Dispatchers.IO) {
            val document = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 Size
            var page = document.startPage(pageInfo)
            var canvas = page.canvas

            val titlePaint = TextPaint().apply {
                color = Color.BLACK
                textSize = 24f
                isFakeBoldText = true
            }

            val headerPaint = TextPaint().apply {
                color = Color.DKGRAY
                textSize = 16f
                isFakeBoldText = true
            }

            val bodyPaint = TextPaint().apply {
                color = Color.BLACK
                textSize = 12f
            }
            
            val indentSize = 25f
            var currentY = 50f
            val startX = 50f
            val endX = 545f
            val maxWidth = endX - startX

            // Draw title
            canvas.drawText(title, startX, currentY, titlePaint)
            currentY += 35f
            
            // Draw Subtitle / Meta
            val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
            val dateStr = dateFormat.format(Date())
            canvas.drawText("Laboratory Workflow Report - Generated on $dateStr", startX, currentY, bodyPaint)
            currentY += 40f

            fun checkPageBreak(requiredHeight: Float) {
                if (currentY + requiredHeight > 800f) {
                    document.finishPage(page)
                    page = document.startPage(pageInfo)
                    canvas = page.canvas
                    currentY = 50f
                }
            }

            fun drawWrappedText(text: String, paint: TextPaint, xOffset: Float = 0f): Float {
                val availableWidth = (maxWidth - xOffset).toInt()
                if (availableWidth <= 0 || text.isEmpty()) return 0f
                
                val staticLayout = StaticLayout.Builder.obtain(text, 0, text.length, paint, availableWidth)
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setLineSpacing(0f, 1.2f)
                    .setIncludePad(false)
                    .build()
                
                checkPageBreak(staticLayout.height.toFloat() + 10f)
                
                canvas.save()
                canvas.translate(startX + xOffset, currentY)
                staticLayout.draw(canvas)
                canvas.restore()
                
                val height = staticLayout.height.toFloat()
                currentY += height + 8f
                return height
            }

            flattenedNodes.forEach { item ->
                val node = item.node
                val indent = (item.isLastPath.size * indentSize).coerceAtMost(250f) // cap indent
                
                // Block Header (Title & Status)
                currentY += 15f
                checkPageBreak(40f)
                val statusText = "[${node.status.name}]"
                drawWrappedText("${node.title} $statusText", headerPaint, indent)
                
                // Draw Condition
                if (!node.branchCondition.isNullOrBlank()) {
                    drawWrappedText("Condition: ${node.branchCondition}", bodyPaint, indent + 15f)
                }
                
                // Draw Description
                if (node.description.isNotBlank()) {
                    drawWrappedText("Description: ${node.description}", bodyPaint, indent + 15f)
                }
                
                // Draw Fixed Factors
                if (!node.fixedFactors.isNullOrBlank()) {
                    drawWrappedText("Fixed Factors: ${node.fixedFactors}", bodyPaint, indent + 15f)
                }
                
                // Draw Variable Factors
                if (!node.variableFactors.isNullOrBlank()) {
                    drawWrappedText("Variable Factors: ${node.variableFactors}", bodyPaint, indent + 15f)
                }
                
                // Draw Result
                val combinedResult = node.testResult ?: node.resultSummary
                if (!combinedResult.isNullOrBlank()) {
                    val resultPaint = TextPaint(bodyPaint).apply { 
                        isFakeBoldText = true
                        color = Color.parseColor("#1B5E20") // Dark Green
                    }
                    drawWrappedText("Findings: $combinedResult", resultPaint, indent + 15f)
                }
                
                // Add a small divider
                currentY += 5f
                checkPageBreak(5f)
                val linePaint = Paint().apply { color = Color.LTGRAY; strokeWidth = 1f }
                canvas.drawLine(startX + indent, currentY, endX, currentY, linePaint)
                currentY += 10f
            }

            document.finishPage(page)

            // Write to content resolver
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                document.writeTo(outputStream)
            }
            document.close()
        }
    }
}
