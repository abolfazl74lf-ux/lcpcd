package com.example.ui.workflow

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import com.example.data.workflow.NodeStatus
import com.example.data.workflow.WorkflowNode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

/**
 * High-performance, 100% pure Vector-based PDF generation engine for hierarchical
 * Workflow Mind Maps. Directly renders vector paths, multi-line typography via StaticLayout,
 * rounded surfaces, badges, and orthogonal cubic Bézier connecting spines onto Android's
 * [PdfDocument] canvas for infinite zoom clarity.
 */
object MindMapPdfExporter {

    // Standard A4 Landscape Dimensions at 72 DPI (Points)
    private const val A4_WIDTH = 842f
    private const val A4_HEIGHT = 595f

    // Node Card Dimensions & Radii
    private const val CARD_WIDTH = 190f
    private const val CARD_HEIGHT = 88f
    private const val CARD_CORNER_RADIUS = 12f

    // Tree Spacing
    private const val H_SPACING = 60f
    private const val V_SPACING = 28f

    // Canvas Margins (accomodates header banner and meta footer)
    private const val PADDING_LEFT = 50f
    private const val PADDING_RIGHT = 50f
    private const val PADDING_TOP = 85f
    private const val PADDING_BOTTOM = 55f

    // Color Palette Constants
    private const val COLOR_APP_PRIMARY = "#1976D2"
    private const val COLOR_HEADER_TITLE = "#1A1C1E"
    private const val COLOR_TEXT_MUTED = "#757575"
    private const val COLOR_DIVIDER = "#E0E2EC"
    private const val COLOR_CONNECTOR = "#90A4AE"
    private const val COLOR_CARD_BORDER = "#E0E2EC"
    private const val COLOR_CARD_BG = "#FFFFFF"
    private const val COLOR_CONDITION_BG = "#EDE7F6"
    private const val COLOR_CONDITION_TEXT = "#3949AB"

    /**
     * Internal layout node representing computed coordinates on the vector PDF page.
     */
    internal data class NodeLayout(
        val node: WorkflowNode,
        val depth: Int,
        var x: Float = 0f,
        var yCenter: Float = 0f,
        val children: MutableList<NodeLayout> = mutableListOf()
    ) {
        val left: Float get() = x
        val right: Float get() = x + CARD_WIDTH
        val top: Float get() = yCenter - CARD_HEIGHT / 2f
        val bottom: Float get() = yCenter + CARD_HEIGHT / 2f
    }

    /**
     * Exports a [WorkflowNode] tree directly to a high-resolution Vector PDF in background [Dispatchers.IO].
     * Returns a shareable `content://` [Uri] using Android's [FileProvider].
     */
    suspend fun exportMindMapToPdf(
        context: Context,
        rootNode: WorkflowNode,
        projectName: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val exportDir = File(context.cacheDir, "mindmaps").apply {
                if (!exists()) mkdirs()
            }
            val sanitizedName = projectName.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(40)
            val pdfFile = File(exportDir, "${sanitizedName}_mindmap_${System.currentTimeMillis()}.pdf")

            FileOutputStream(pdfFile).use { outputStream ->
                writeMindMapToStream(outputStream, rootNode, projectName)
            }

            val authority = "${context.packageName}.fileprovider"
            try {
                FileProvider.getUriForFile(context, authority, pdfFile)
            } catch (e: Exception) {
                FileProvider.getUriForFile(context, "${context.packageName}.provider", pdfFile)
            }
        }
    }

    /**
     * Writes the 100% Vector PDF representation of the workflow tree to any [OutputStream].
     */
    fun writeMindMapToStream(
        outputStream: OutputStream,
        rootNode: WorkflowNode,
        projectName: String
    ) {
        val nDepth = calculateDepth(rootNode)
        val nLeaves = calculateLeaves(rootNode)
        val totalNodes = countTotalNodes(rootNode)

        // 1. Dynamic Page Sizing Requirements
        // W_page = max(W_A4, paddingLeft + (N_depth * (cardWidth + hSpacing)) + paddingRight)
        // H_page = max(H_A4, paddingTop + (N_leaves * (cardHeight + vSpacing)) + paddingBottom)
        val requiredWidth = PADDING_LEFT + (nDepth * (CARD_WIDTH + H_SPACING)) + PADDING_RIGHT
        val requiredHeight = PADDING_TOP + (nLeaves * (CARD_HEIGHT + V_SPACING)) + PADDING_BOTTOM

        val pageWidth = max(A4_WIDTH, requiredWidth)
        val pageHeight = max(A4_HEIGHT, requiredHeight)

        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(
            pageWidth.toInt(),
            pageHeight.toInt(),
            1
        ).create()
        val page = document.startPage(pageInfo)
        val canvas = page.canvas

        try {
            // 2. Node Coordinate Positioning Pass
            val rootLayout = buildLayoutTree(rootNode, depth = 0)
            val leafSlotHeight = CARD_HEIGHT + V_SPACING
            val treeContentHeight = nLeaves * leafSlotHeight
            val availableVerticalSpace = pageHeight - PADDING_TOP - PADDING_BOTTOM
            val startY = if (availableVerticalSpace > treeContentHeight) {
                PADDING_TOP + (availableVerticalSpace - treeContentHeight) / 2f
            } else {
                PADDING_TOP
            }

            var leafCounter = 0
            fun measureNodeCoordinates(layout: NodeLayout) {
                layout.x = PADDING_LEFT + layout.depth * (CARD_WIDTH + H_SPACING)

                if (layout.children.isEmpty()) {
                    // Leaf slot positioning
                    val slotTop = startY + leafCounter * leafSlotHeight
                    layout.yCenter = slotTop + CARD_HEIGHT / 2f
                    leafCounter++
                } else {
                    // Recursive bottom-up measuring
                    layout.children.forEach { child ->
                        measureNodeCoordinates(child)
                    }
                    // Y_parent = (Y_child_first + Y_child_last) / 2
                    val firstChildY = layout.children.first().yCenter
                    val lastChildY = layout.children.last().yCenter
                    layout.yCenter = (firstChildY + lastChildY) / 2f
                }
            }

            measureNodeCoordinates(rootLayout)

            // 3. Render Canvas Elements
            drawBackgroundCanvas(canvas, pageWidth, pageHeight)
            drawHeader(canvas, pageWidth, projectName)
            drawTreeConnectors(canvas, rootLayout)
            drawTreeNodes(canvas, rootLayout)
            drawFooter(canvas, pageWidth, pageHeight, totalNodes, nDepth, nLeaves)

            document.finishPage(page)
            document.writeTo(outputStream)
        } finally {
            document.close()
        }
    }

    /**
     * Subtle background grid or tint for clean technical blueprint presentation.
     */
    private fun drawBackgroundCanvas(canvas: Canvas, width: Float, height: Float) {
        val bgPaint = Paint().apply {
            color = Color.parseColor("#FAFAFC")
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, width, height, bgPaint)

        // Top primary accent bar
        val accentPaint = Paint().apply {
            color = Color.parseColor(COLOR_APP_PRIMARY)
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, width, 4f, accentPaint)
    }

    /**
     * Header & Meta-Info Banner
     */
    private fun drawHeader(canvas: Canvas, pageWidth: Float, projectName: String) {
        val appTagPaint = TextPaint().apply {
            isAntiAlias = true
            color = Color.parseColor(COLOR_APP_PRIMARY)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val titlePaint = TextPaint().apply {
            isAntiAlias = true
            color = Color.parseColor(COLOR_HEADER_TITLE)
            textSize = 17f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val metaPaint = TextPaint().apply {
            isAntiAlias = true
            color = Color.parseColor(COLOR_TEXT_MUTED)
            textSize = 8.5f
            textAlign = Paint.Align.RIGHT
        }

        val subMetaPaint = TextPaint().apply {
            isAntiAlias = true
            color = Color.parseColor("#9E9E9E")
            textSize = 7.5f
            textAlign = Paint.Align.RIGHT
        }

        val dividerPaint = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor(COLOR_DIVIDER)
            strokeWidth = 1f
        }

        val startX = PADDING_LEFT
        val endX = pageWidth - PADDING_RIGHT

        // Left Header Titles
        canvas.drawText("LAB CALCULATOR  •  WORKFLOW MIND MAP", startX, 28f, appTagPaint)
        val displayTitle = if (projectName.isBlank()) "Laboratory Workflow" else projectName
        val truncatedTitle = TextUtils.ellipsize(displayTitle, titlePaint, endX - startX - 220f, TextUtils.TruncateAt.END).toString()
        canvas.drawText(truncatedTitle, startX, 48f, titlePaint)

        // Right Header Metadata
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        val dateStr = dateFormat.format(Date())
        canvas.drawText("Exported: $dateStr", endX, 28f, metaPaint)
        canvas.drawText("100% Pure Vector Canvas Engine", endX, 42f, subMetaPaint)

        // Header Divider Line
        canvas.drawLine(startX, 62f, endX, 62f, dividerPaint)
    }

    /**
     * Orthogonal connector lines and smooth cubic Bézier spines with flow arrows & joints.
     */
    private fun drawTreeConnectors(canvas: Canvas, layout: NodeLayout) {
        val connectorPaint = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor(COLOR_CONNECTOR)
            strokeWidth = 2f
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        val arrowPaint = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor(COLOR_CONNECTOR)
            style = Paint.Style.FILL
        }

        val jointDotPaint = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor(COLOR_CONNECTOR)
            style = Paint.Style.FILL
        }

        fun drawConnectorsRecursive(parent: NodeLayout) {
            if (parent.children.isNotEmpty()) {
                val xParentRight = parent.right
                val yParentCenter = parent.yCenter
                val xMid = xParentRight + H_SPACING / 2f

                // Draw subtle dot joint at parent right anchor
                canvas.drawCircle(xParentRight, yParentCenter, 2.5f, jointDotPaint)

                // If multiple children, draw a small split joint at xMid
                if (parent.children.size > 1) {
                    canvas.drawCircle(xMid, yParentCenter, 2f, jointDotPaint)
                }

                parent.children.forEach { child ->
                    val xChildLeft = child.left
                    val yChildCenter = child.yCenter

                    // Smooth cubic Bézier spine through intermediate branch spine
                    val spinePath = Path().apply {
                        moveTo(xParentRight, yParentCenter)
                        cubicTo(
                            xMid, yParentCenter,
                            xMid, yChildCenter,
                            xChildLeft - 7f, yChildCenter
                        )
                    }
                    canvas.drawPath(spinePath, connectorPaint)

                    // Directional flow arrow head pointing into child left anchor
                    val arrowPath = Path().apply {
                        moveTo(xChildLeft, yChildCenter)
                        lineTo(xChildLeft - 7f, yChildCenter - 4f)
                        lineTo(xChildLeft - 7f, yChildCenter + 4f)
                        close()
                    }
                    canvas.drawPath(arrowPath, arrowPaint)

                    // Recurse for nested branches
                    drawConnectorsRecursive(child)
                }
            }
        }

        drawConnectorsRecursive(layout)
    }

    /**
     * Vector drawing of node cards (surfaces, pills, and StaticLayout typography).
     */
    private fun drawTreeNodes(canvas: Canvas, rootLayout: NodeLayout) {
        val shadowPaint = Paint().apply {
            isAntiAlias = true
            color = Color.argb(18, 0, 0, 0)
            style = Paint.Style.FILL
        }

        val cardBgPaint = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor(COLOR_CARD_BG)
            style = Paint.Style.FILL
        }

        val borderPaint = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor(COLOR_CARD_BORDER)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        val conditionBgPaint = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor(COLOR_CONDITION_BG)
            style = Paint.Style.FILL
        }

        val conditionTextPaint = TextPaint().apply {
            isAntiAlias = true
            color = Color.parseColor(COLOR_CONDITION_TEXT)
            textSize = 7.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val statusBgPaint = Paint().apply {
            isAntiAlias = true
            style = Paint.Style.FILL
        }

        val statusTextPaint = TextPaint().apply {
            isAntiAlias = true
            color = Color.WHITE
            textSize = 7.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val titlePaint = TextPaint().apply {
            isAntiAlias = true
            color = Color.parseColor("#1A1C1E")
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val descPaint = TextPaint().apply {
            isAntiAlias = true
            color = Color.parseColor("#555555")
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }

        val metaSmallPaint = TextPaint().apply {
            isAntiAlias = true
            color = Color.parseColor("#9E9E9E")
            textSize = 7.5f
        }

        fun drawNodeCard(layout: NodeLayout) {
            val node = layout.node
            val left = layout.left
            val top = layout.top
            val right = layout.right
            val bottom = layout.bottom

            // 1. Subtle drop-shadow
            val shadowRect = RectF(left + 1f, top + 2f, right + 1.5f, bottom + 2.5f)
            canvas.drawRoundRect(shadowRect, CARD_CORNER_RADIUS, CARD_CORNER_RADIUS, shadowPaint)

            // 2. Card Surface
            val cardRect = RectF(left, top, right, bottom)
            canvas.drawRoundRect(cardRect, CARD_CORNER_RADIUS, CARD_CORNER_RADIUS, cardBgPaint)
            canvas.drawRoundRect(cardRect, CARD_CORNER_RADIUS, CARD_CORNER_RADIUS, borderPaint)

            // 3. Condition Pill (Top-anchored capsule if condition exists)
            val conditionStr = node.condition ?: node.branchCondition
            var contentStartY = top + 10f
            val contentLeft = left + 12f
            val contentWidth = (CARD_WIDTH - 24f).toInt()

            if (!conditionStr.isNullOrBlank()) {
                val triggerLabel = if (conditionStr.startsWith("Trigger:", ignoreCase = true)) {
                    conditionStr
                } else {
                    "Trigger: $conditionStr"
                }
                val labelWidth = conditionTextPaint.measureText(triggerLabel)
                val pillWidth = (labelWidth + 14f).coerceAtMost(contentWidth.toFloat())
                val pillRect = RectF(contentLeft, top + 8f, contentLeft + pillWidth, top + 22f)
                canvas.drawRoundRect(pillRect, 7f, 7f, conditionBgPaint)

                val truncatedTrigger = TextUtils.ellipsize(triggerLabel, conditionTextPaint, pillWidth - 8f, TextUtils.TruncateAt.END).toString()
                canvas.drawText(truncatedTrigger, contentLeft + 6f, top + 18f, conditionTextPaint)

                contentStartY = top + 27f
            }

            // 4. Multi-line Node Title (StaticLayout)
            val maxTitleLines = if (!conditionStr.isNullOrBlank()) 1 else 2
            val titleLayout = StaticLayout.Builder.obtain(
                node.title,
                0,
                node.title.length,
                titlePaint,
                contentWidth
            )
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setMaxLines(maxTitleLines)
                .setEllipsize(TextUtils.TruncateAt.END)
                .setIncludePad(false)
                .build()

            canvas.save()
            canvas.translate(contentLeft, contentStartY)
            titleLayout.draw(canvas)
            canvas.restore()

            // 5. Node Description (StaticLayout)
            val descText = node.description.trim()
            if (descText.isNotBlank()) {
                val descStartY = contentStartY + titleLayout.height + 2f
                val descLayout = StaticLayout.Builder.obtain(
                    descText,
                    0,
                    descText.length,
                    descPaint,
                    contentWidth
                )
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setMaxLines(1)
                    .setEllipsize(TextUtils.TruncateAt.END)
                    .setIncludePad(false)
                    .build()

                canvas.save()
                canvas.translate(contentLeft, descStartY)
                descLayout.draw(canvas)
                canvas.restore()
            }

            // 6. Status Badge (Right/Bottom aligned pill)
            val status = node.status
            val statusLabel = when (status) {
                NodeStatus.COMPLETED -> "Success"
                NodeStatus.RUNNING, NodeStatus.IN_PROGRESS -> "In Progress"
                NodeStatus.FAILED -> "Failed"
                NodeStatus.PENDING -> "Pending"
                NodeStatus.SKIPPED -> "Skipped"
            }
            statusBgPaint.color = status.colorHex.toInt()

            val statusTextWidth = statusTextPaint.measureText(statusLabel)
            val statusPillWidth = statusTextWidth + 16f
            val statusPillHeight = 15f
            val statusPillRight = right - 10f
            val statusPillLeft = statusPillRight - statusPillWidth
            val statusPillBottom = bottom - 8f
            val statusPillTop = statusPillBottom - statusPillHeight

            val statusRect = RectF(statusPillLeft, statusPillTop, statusPillRight, statusPillBottom)
            canvas.drawRoundRect(statusRect, 7.5f, 7.5f, statusBgPaint)

            // Status white bullet dot
            val dotPaint = Paint().apply {
                isAntiAlias = true
                color = Color.WHITE
                style = Paint.Style.FILL
            }
            canvas.drawCircle(statusPillLeft + 6f, statusPillTop + 7.5f, 2f, dotPaint)
            canvas.drawText(statusLabel, statusPillLeft + 11.5f, statusPillTop + 10.5f, statusTextPaint)

            // 7. Left-bottom branch count indicator
            if (layout.children.isNotEmpty()) {
                val branchCountText = "${layout.children.size} branch${if (layout.children.size > 1) "es" else ""}"
                canvas.drawText(branchCountText, contentLeft, bottom - 10f, metaSmallPaint)
            }
        }

        fun drawNodesRecursive(layout: NodeLayout) {
            drawNodeCard(layout)
            layout.children.forEach { drawNodesRecursive(it) }
        }

        drawNodesRecursive(rootLayout)
    }

    /**
     * Footer & Page Information
     */
    private fun drawFooter(
        canvas: Canvas,
        pageWidth: Float,
        pageHeight: Float,
        totalNodes: Int,
        depth: Int,
        leaves: Int
    ) {
        val dividerPaint = Paint().apply {
            isAntiAlias = true
            color = Color.parseColor(COLOR_DIVIDER)
            strokeWidth = 1f
        }

        val footerNotePaint = TextPaint().apply {
            isAntiAlias = true
            color = Color.parseColor(COLOR_TEXT_MUTED)
            textSize = 7.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }

        val statsPaint = TextPaint().apply {
            isAntiAlias = true
            color = Color.parseColor("#424242")
            textSize = 8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        val pageNumberPaint = TextPaint().apply {
            isAntiAlias = true
            color = Color.parseColor(COLOR_TEXT_MUTED)
            textSize = 8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }

        val startX = PADDING_LEFT
        val endX = pageWidth - PADDING_RIGHT
        val footerLineY = pageHeight - 34f

        // Top Divider Line of Footer
        canvas.drawLine(startX, footerLineY, endX, footerLineY, dividerPaint)

        // Left Confidentiality Note
        canvas.drawText(
            "CONFIDENTIAL & PROPRIETARY  —  Generated by Lab Calculator Workflow Mind Map",
            startX,
            footerLineY + 16f,
            footerNotePaint
        )

        // Center Stats
        val statsStr = "Total Nodes: $totalNodes   |   Depth: $depth   |   Branches: $leaves"
        canvas.drawText(statsStr, pageWidth / 2f, footerLineY + 16f, statsPaint)

        // Right Page Number
        canvas.drawText("Page 1 of 1", endX, footerLineY + 16f, pageNumberPaint)
    }

    // Tree Layout Helper Functions
    private fun buildLayoutTree(node: WorkflowNode, depth: Int): NodeLayout {
        val layout = NodeLayout(node = node, depth = depth)
        node.children.forEach { child ->
            layout.children.add(buildLayoutTree(child, depth + 1))
        }
        return layout
    }

    private fun calculateDepth(node: WorkflowNode): Int {
        if (node.children.isEmpty()) return 1
        return 1 + (node.children.maxOfOrNull { calculateDepth(it) } ?: 0)
    }

    private fun calculateLeaves(node: WorkflowNode): Int {
        if (node.children.isEmpty()) return 1
        return node.children.sumOf { calculateLeaves(it) }
    }

    private fun countTotalNodes(node: WorkflowNode): Int {
        return 1 + node.children.sumOf { countTotalNodes(it) }
    }

    /**
     * Intent helper for triggering ACTION_SEND to share the exported PDF.
     */
    fun createShareIntent(context: Context, uri: Uri, projectName: String): Intent {
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Workflow Mind Map - $projectName")
            putExtra(
                Intent.EXTRA_TEXT,
                "Exported vector workflow mind map for $projectName (Generated by Lab Calculator)."
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    /**
     * Intent helper for triggering ACTION_VIEW to open the PDF in an external reader.
     */
    fun createViewIntent(context: Context, uri: Uri): Intent {
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
