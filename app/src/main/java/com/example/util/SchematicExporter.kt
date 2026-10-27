package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.Rect
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import com.example.model.ChemicalTool
import com.example.model.DrawnPath
import com.example.model.SchematicItem
import com.example.model.Sticker
import com.example.ui.chemschem.ArrowType
import com.example.ui.chemschem.ImportedMolecule
import com.example.ui.chemschem.VectorArrow
import com.example.ui.drawCurvedArrowOnAndroidCanvas
import com.example.ui.drawScalableArrowOnAndroidCanvas
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object SchematicExporter {

    private const val BASE_STICKER_SIZE = 180f

    /**
     * Calculates the bounding box in Bitmap pixel coordinates of all stickers rendered.
     * Takes into account each sticker's position, scale, rotation, and visual footprint.
     */
    fun calculateContentBounds(
        stickers: List<Sticker>,
        scaleFactor: Float,
        textPaint: Paint,
        bitmapWidth: Int,
        bitmapHeight: Int,
        paddingPx: Float = 80f
    ): Rect {
        if (stickers.isEmpty()) {
            return Rect(0, 0, bitmapWidth, bitmapHeight)
        }

        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = Float.MIN_VALUE
        var maxY = Float.MIN_VALUE

        for (item in stickers) {
            val itemScale = item.scale * scaleFactor

            val (halfW, halfH) = when {
                item.isArrow -> {
                    val w = (item.arrowLength.coerceIn(50f, 800f) / 2f) * itemScale
                    val h = (44f / 2f) * itemScale
                    Pair(w, h)
                }
                item.isCurvedArrow -> {
                    val w = (item.arrowLength.coerceIn(60f, 800f) / 2f) * itemScale
                    val h = ((kotlin.math.abs(item.curvature) + 40f).coerceIn(60f, 400f) / 2f) * itemScale
                    Pair(w, h)
                }
                item.tool is ChemicalTool.TextFormula -> {
                    val displayText = item.customText.ifBlank { item.tool.defaultText ?: "Formula" }
                    val bounds = Rect()
                    textPaint.getTextBounds(displayText, 0, displayText.length, bounds)
                    val w = (bounds.width() / 2f) * item.scale
                    val h = (bounds.height() / 2f) * item.scale
                    Pair(w.coerceAtLeast(20f), h.coerceAtLeast(20f))
                }
                else -> {
                    val s = (BASE_STICKER_SIZE / 2f) * itemScale
                    Pair(s, s)
                }
            }

            val cx = item.x * scaleFactor + halfW
            val cy = item.y * scaleFactor + halfH

            val rad = Math.toRadians(item.rotation.toDouble())
            val cosA = Math.cos(rad).toFloat()
            val sinA = Math.sin(rad).toFloat()

            val cornerDeltas = listOf(
                Pair(-halfW, -halfH),
                Pair(halfW, -halfH),
                Pair(halfW, halfH),
                Pair(-halfW, halfH)
            )

            for ((dx, dy) in cornerDeltas) {
                val rx = cx + (dx * cosA - dy * sinA)
                val ry = cy + (dx * sinA + dy * cosA)
                if (rx < minX) minX = rx
                if (rx > maxX) maxX = rx
                if (ry < minY) minY = ry
                if (ry > maxY) maxY = ry
            }
        }

        val safeStartX = (minX - paddingPx).toInt().coerceIn(0, bitmapWidth - 1)
        val safeStartY = (minY - paddingPx).toInt().coerceIn(0, bitmapHeight - 1)
        val safeEndX = (maxX + paddingPx).toInt().coerceIn(safeStartX + 1, bitmapWidth)
        val safeEndY = (maxY + paddingPx).toInt().coerceIn(safeStartY + 1, bitmapHeight)

        val cropWidth = (safeEndX - safeStartX).coerceIn(1, bitmapWidth - safeStartX)
        val cropHeight = (safeEndY - safeStartY).coerceIn(1, bitmapHeight - safeStartY)

        return Rect(safeStartX, safeStartY, safeStartX + cropWidth, safeStartY + cropHeight)
    }

    /**
     * Crops a bitmap to the specified bounding box safely.
     */
    fun cropBitmap(originalBitmap: Bitmap, bounds: Rect): Bitmap {
        val startX = bounds.left.coerceIn(0, originalBitmap.width - 1)
        val startY = bounds.top.coerceIn(0, originalBitmap.height - 1)
        val width = bounds.width().coerceIn(1, originalBitmap.width - startX)
        val height = bounds.height().coerceIn(1, originalBitmap.height - startY)

        return if (startX == 0 && startY == 0 && width == originalBitmap.width && height == originalBitmap.height) {
            originalBitmap
        } else {
            Bitmap.createBitmap(originalBitmap, startX, startY, width, height)
        }
    }

    /**
     * Renders all stickers from the large canvas (e.g. 2000.dp x 2000.dp)
     * onto a high-resolution Bitmap with a clean white background, optionally auto-cropping
     * to tightly bound drawn content.
     */
    fun renderStickersToBitmap(
        context: Context,
        stickers: List<Sticker>,
        canvasWidthPx: Float,
        canvasHeightPx: Float,
        showGrid: Boolean = false,
        autoCrop: Boolean = true,
        paddingPx: Float = 80f
    ): Bitmap {
        val targetWidth = 2400
        val targetHeight = 2400

        val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        canvas.drawColor(android.graphics.Color.WHITE)

        val scaleFactor = (targetWidth / canvasWidthPx.coerceAtLeast(100f))

        if (showGrid) {
            val gridPaint = Paint().apply {
                color = android.graphics.Color.argb((0.2f * 255).toInt(), 0, 0, 0)
                strokeWidth = 2.5f
                style = Paint.Style.STROKE
            }
            val step = 48f
            var x = 0f
            while (x <= targetWidth) {
                canvas.drawLine(x, 0f, x, targetHeight.toFloat(), gridPaint)
                x += step
            }
            var y = 0f
            while (y <= targetHeight) {
                canvas.drawLine(0f, y, targetWidth.toFloat(), y, gridPaint)
                y += step
            }
        }

        val textPaint = Paint().apply {
            isAntiAlias = true
            textSize = 48f * scaleFactor
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        for (item in stickers) {
            canvas.save()
            val itemScale = item.scale * scaleFactor

            val (halfW, halfH) = when {
                item.isArrow -> {
                    val w = (item.arrowLength.coerceIn(50f, 800f) / 2f) * itemScale
                    val h = (44f / 2f) * itemScale
                    Pair(w, h)
                }
                item.tool is ChemicalTool.TextFormula -> {
                    val displayText = item.customText.ifBlank { item.tool.defaultText ?: "Formula" }
                    val bounds = Rect()
                    textPaint.getTextBounds(displayText, 0, displayText.length, bounds)
                    val w = (bounds.width() / 2f) * item.scale
                    val h = (bounds.height() / 2f) * item.scale
                    Pair(w.coerceAtLeast(20f), h.coerceAtLeast(20f))
                }
                else -> {
                    val s = (BASE_STICKER_SIZE / 2f) * itemScale
                    Pair(s, s)
                }
            }

            val mappedX = item.x * scaleFactor + halfW
            val mappedY = item.y * scaleFactor + halfH
            canvas.translate(mappedX, mappedY)
            canvas.rotate(item.rotation)

            val flipX = if (item.isFlippedHorizontally) -1f else 1f
            canvas.scale(itemScale * flipX, itemScale)

            if (item.isArrow) {
                val arrowWidthPx = item.arrowLength.coerceIn(50f, 800f) * scaleFactor
                val arrowHeightPx = 44f * scaleFactor
                canvas.translate(-arrowWidthPx / 2f, -arrowHeightPx / 2f)
                val baseColor = item.tintColor?.toArgb() ?: android.graphics.Color.parseColor("#0F172A")
                drawScalableArrowOnAndroidCanvas(
                    canvas = canvas,
                    widthPx = arrowWidthPx,
                    heightPx = arrowHeightPx,
                    colorArgb = baseColor,
                    alpha = item.alpha,
                    customText = item.customText,
                    density = scaleFactor
                )
            } else if (item.isCurvedArrow) {
                val arrowWidthPx = item.arrowLength.coerceIn(60f, 800f) * scaleFactor
                val arrowHeightPx = (kotlin.math.abs(item.curvature) + 40f).coerceIn(60f, 400f) * scaleFactor
                canvas.translate(-arrowWidthPx / 2f, -arrowHeightPx / 2f)
                val baseColor = item.tintColor?.toArgb() ?: android.graphics.Color.parseColor("#7C3AED")
                drawCurvedArrowOnAndroidCanvas(
                    canvas = canvas,
                    widthPx = arrowWidthPx,
                    heightPx = arrowHeightPx,
                    curvaturePx = item.curvature * scaleFactor,
                    colorArgb = baseColor,
                    alpha = item.alpha,
                    customText = item.customText,
                    density = scaleFactor
                )
            } else if (item.tool is ChemicalTool.TextFormula) {
                val displayText = item.customText.ifBlank { item.tool.defaultText ?: "Formula" }
                val baseColor = item.tintColor?.toArgb() ?: android.graphics.Color.parseColor("#0F172A")
                val textAlpha = (item.alpha.coerceIn(0f, 1f) * 255).toInt()
                FormulaUtils.drawFormulaOnCanvas(
                    canvas = canvas,
                    rawText = displayText,
                    centerX = 0f,
                    centerY = 0f,
                    baseTextSizePx = 42f,
                    paintColor = baseColor,
                    paintAlpha = textAlpha
                )
            } else {
                val squareBmp = BitmapUtils.getToolSquareBitmap(context, item.tool)
                val halfSize = BASE_STICKER_SIZE / 2f
                val destRect = android.graphics.RectF(-halfSize, -halfSize, halfSize, halfSize)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    isFilterBitmap = true
                    alpha = (item.alpha.coerceIn(0f, 1f) * 255).toInt()
                    if (item.tintColor != null) {
                        colorFilter = PorterDuffColorFilter(item.tintColor.toArgb(), PorterDuff.Mode.SRC_IN)
                    }
                }
                canvas.drawBitmap(squareBmp, null, destRect, paint)
            }

            canvas.restore()
        }

        if (autoCrop && stickers.isNotEmpty()) {
            val contentBounds = calculateContentBounds(
                stickers = stickers,
                scaleFactor = scaleFactor,
                textPaint = textPaint,
                bitmapWidth = targetWidth,
                bitmapHeight = targetHeight,
                paddingPx = paddingPx
            )
            val cropped = cropBitmap(bitmap, contentBounds)
            if (cropped != bitmap) {
                bitmap.recycle()
            }
            return cropped
        }

        return bitmap
    }

    /**
     * Backward-compatible overload for SchematicItem
     */
    fun renderSchematicToBitmap(
        context: Context,
        stickers: List<SchematicItem>,
        width: Int,
        height: Int,
        showGrid: Boolean = false
    ): Bitmap {
        val converted = stickers.map {
            Sticker(
                id = it.id,
                tool = it.tool,
                x = it.position.x,
                y = it.position.y,
                scale = it.scale,
                rotation = it.rotation,
                customText = it.customText,
                tintColor = it.tintColor,
                isFlippedHorizontally = it.isFlippedHorizontally
            )
        }
        return renderStickersToBitmap(context, converted, width.toFloat(), height.toFloat(), showGrid)
    }

    /**
     * Saves the provided Bitmap to the user's Gallery (Pictures/ChemSchem) using MediaStore.
     */
    fun saveBitmapToGallery(
        context: Context,
        bitmap: Bitmap,
        filenamePrefix: String = "ChemSchem"
    ): Result<Uri> {
        return try {
            val timestamp = System.currentTimeMillis()
            val fileName = "${filenamePrefix}_$timestamp.png"

            val contentValues = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        Environment.DIRECTORY_PICTURES + "/ChemSchem"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }

            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                ?: return Result.failure(IllegalStateException("Failed to create MediaStore entry"))

            val outputStream = resolver.openOutputStream(uri)
                ?: return Result.failure(IllegalStateException("Failed to open output stream"))

            outputStream.use { out ->
                val success = bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                if (!success) {
                    return Result.failure(IllegalStateException("Bitmap compression failed"))
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                contentValues.clear()
                contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, contentValues, null, null)
            }

            Result.success(uri)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Launch an intent to view or share the saved schematic image.
     */
    fun openSavedImage(context: Context, uri: Uri) {
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "image/png")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Share Schematic").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        }
    }

    /**
     * True High-Resolution Off-Screen Schematic Export:
     * Directly draws original source assets onto a dedicated Android Bitmap without relying
     * on UI screen capture, ensuring crystal-clear, unpixelated export independent of UI zoom level.
     */
    fun exportHighResSchematic(
        stickers: List<Sticker>,
        context: Context,
        drawnPaths: List<DrawnPath> = emptyList(),
        importedMolecules: List<ImportedMolecule> = emptyList(),
        vectorArrows: List<VectorArrow> = emptyList()
    ): Bitmap? {
        if (stickers.isEmpty() && drawnPaths.isEmpty() && importedMolecules.isEmpty() && vectorArrows.isEmpty()) return null

        val density = context.resources.displayMetrics.density
        val padding = 80f

        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = Float.MIN_VALUE
        var maxY = Float.MIN_VALUE

        class StickerExportInfo(
            val sticker: Sticker,
            val unzoomedW: Float,
            val unzoomedH: Float
        )

        val stickerInfos = stickers.map { sticker ->
            val (toolWDp, toolHDp) = BitmapUtils.getToolDimensionsDp(
                context = context,
                tool = sticker.tool,
                baseSizeDp = 120f,
                customText = sticker.customText,
                arrowLength = sticker.arrowLength,
                curvature = sticker.curvature,
                customBitmap = sticker.customBitmap
            )
            val unzoomedW = toolWDp * density
            val unzoomedH = toolHDp * density

            val rad = Math.toRadians(sticker.rotation.toDouble())
            val cosA = Math.abs(Math.cos(rad)).toFloat()
            val sinA = Math.abs(Math.sin(rad)).toFloat()

            val scaledW = unzoomedW * sticker.scale
            val scaledH = unzoomedH * sticker.scale

            val aabbW = scaledW * cosA + scaledH * sinA
            val aabbH = scaledW * sinA + scaledH * cosA

            val centerX = sticker.offsetX + unzoomedW / 2f
            val centerY = sticker.offsetY + unzoomedH / 2f

            val itemMinX = centerX - aabbW / 2f
            val itemMaxX = centerX + aabbW / 2f
            val itemMinY = centerY - aabbH / 2f
            val itemMaxY = centerY + aabbH / 2f

            if (itemMinX < minX) minX = itemMinX
            if (itemMaxX > maxX) maxX = itemMaxX
            if (itemMinY < minY) minY = itemMinY
            if (itemMaxY > maxY) maxY = itemMaxY

            StickerExportInfo(sticker, unzoomedW, unzoomedH)
        }

        for (path in drawnPaths) {
            for (pt in path.points) {
                val pad = path.strokeWidth / 2f
                if (pt.x - pad < minX) minX = pt.x - pad
                if (pt.x + pad > maxX) maxX = pt.x + pad
                if (pt.y - pad < minY) minY = pt.y - pad
                if (pt.y + pad > maxY) maxY = pt.y + pad
            }
        }

        for (molecule in importedMolecules) {
            val scaledW = molecule.bitmap.width * molecule.scale
            val scaledH = molecule.bitmap.height * molecule.scale
            val molMinX = molecule.offset.x
            val molMaxX = molecule.offset.x + scaledW
            val molMinY = molecule.offset.y
            val molMaxY = molecule.offset.y + scaledH
            if (molMinX < minX) minX = molMinX
            if (molMaxX > maxX) maxX = molMaxX
            if (molMinY < minY) minY = molMinY
            if (molMaxY > maxY) maxY = molMaxY
        }

        for (arrow in vectorArrows) {
            val pad = 40f
            val aMinX = minOf(arrow.start.x, arrow.end.x) - pad
            val aMaxX = maxOf(arrow.start.x, arrow.end.x) + pad
            val aMinY = minOf(arrow.start.y, arrow.end.y) - pad
            val aMaxY = maxOf(arrow.start.y, arrow.end.y) + pad
            if (aMinX < minX) minX = aMinX
            if (aMaxX > maxX) maxX = aMaxX
            if (aMinY < minY) minY = aMinY
            if (aMaxY > maxY) maxY = aMaxY
        }

        if (minX == Float.MAX_VALUE || maxX == Float.MIN_VALUE) {
            minX = 0f
            maxX = 200f
            minY = 0f
            maxY = 200f
        }

        val contentWidth = maxX - minX
        val contentHeight = maxY - minY
        val outWidth = (contentWidth + padding * 2f).coerceAtLeast(100f)
        val outHeight = (contentHeight + padding * 2f).coerceAtLeast(100f)

        val outputBitmap = Bitmap.createBitmap(
            outWidth.toInt(),
            outHeight.toInt(),
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(outputBitmap)
        canvas.drawColor(android.graphics.Color.WHITE)

        for (info in stickerInfos) {
            val sticker = info.sticker
            val unzoomedW = info.unzoomedW
            val unzoomedH = info.unzoomedH

            if (sticker.isArrow) {
                val destCenterX = (sticker.offsetX - minX + padding) + (unzoomedW / 2f)
                val destCenterY = (sticker.offsetY - minY + padding) + (unzoomedH / 2f)

                canvas.save()
                canvas.translate(destCenterX, destCenterY)
                canvas.rotate(sticker.rotation)
                val flipX = if (sticker.isFlippedHorizontally) -1f else 1f
                canvas.scale(flipX, 1f)
                canvas.translate(-unzoomedW / 2f, -unzoomedH / 2f)

                val baseColor = sticker.tintColor?.toArgb() ?: android.graphics.Color.parseColor("#0F172A")
                drawScalableArrowOnAndroidCanvas(
                    canvas = canvas,
                    widthPx = unzoomedW,
                    heightPx = unzoomedH,
                    colorArgb = baseColor,
                    alpha = sticker.alpha,
                    customText = sticker.customText,
                    density = density
                )
                canvas.restore()
            } else if (sticker.isCurvedArrow) {
                val destCenterX = (sticker.offsetX - minX + padding) + (unzoomedW / 2f)
                val destCenterY = (sticker.offsetY - minY + padding) + (unzoomedH / 2f)

                canvas.save()
                canvas.translate(destCenterX, destCenterY)
                canvas.rotate(sticker.rotation)
                val flipX = if (sticker.isFlippedHorizontally) -1f else 1f
                canvas.scale(flipX, 1f)
                canvas.translate(-unzoomedW / 2f, -unzoomedH / 2f)

                val baseColor = sticker.tintColor?.toArgb() ?: android.graphics.Color.parseColor("#7C3AED")
                drawCurvedArrowOnAndroidCanvas(
                    canvas = canvas,
                    widthPx = unzoomedW,
                    heightPx = unzoomedH,
                    curvaturePx = sticker.curvature * density,
                    colorArgb = baseColor,
                    alpha = sticker.alpha,
                    customText = sticker.customText,
                    density = density
                )
                canvas.restore()
            } else if (sticker.tool is ChemicalTool.TextFormula) {
                val displayText = sticker.customText.ifBlank { sticker.tool.defaultText ?: "Formula" }
                val baseColor = sticker.tintColor?.toArgb() ?: android.graphics.Color.parseColor("#0F172A")
                val textAlpha = (sticker.alpha.coerceIn(0f, 1f) * 255).toInt()

                val destCenterX = (sticker.offsetX - minX + padding) + (unzoomedW / 2f)
                val destCenterY = (sticker.offsetY - minY + padding) + (unzoomedH / 2f)

                canvas.save()
                canvas.translate(destCenterX, destCenterY)
                canvas.rotate(sticker.rotation)
                val flipX = if (sticker.isFlippedHorizontally) -1f else 1f
                canvas.scale(sticker.scale * flipX, sticker.scale)
                FormulaUtils.drawFormulaOnCanvas(
                    canvas = canvas,
                    rawText = displayText,
                    centerX = 0f,
                    centerY = 0f,
                    baseTextSizePx = 22f * density,
                    paintColor = baseColor,
                    paintAlpha = textAlpha
                )
                canvas.restore()
            } else if (sticker.customBitmap != null) {
                val customBmp = sticker.customBitmap.asAndroidBitmap()
                if (customBmp.width > 0 && customBmp.height > 0) {
                    val matrix = Matrix()
                    val flipX = if (sticker.isFlippedHorizontally) -1f else 1f
                    val baseScaleX = unzoomedW / customBmp.width.toFloat()
                    val baseScaleY = unzoomedH / customBmp.height.toFloat()
                    val uniformScale = minOf(baseScaleX, baseScaleY) * sticker.scale

                    matrix.postTranslate(-customBmp.width / 2f, -customBmp.height / 2f)
                    matrix.postScale(uniformScale * flipX, uniformScale)
                    matrix.postRotate(sticker.rotation)

                    val destCenterX = (sticker.offsetX - minX + padding) + (unzoomedW / 2f)
                    val destCenterY = (sticker.offsetY - minY + padding) + (unzoomedH / 2f)
                    matrix.postTranslate(destCenterX, destCenterY)

                    val paint = Paint().apply {
                        isAntiAlias = true
                        isFilterBitmap = true
                        isDither = true
                        alpha = (sticker.alpha.coerceIn(0f, 1f) * 255).toInt()
                        if (sticker.tintColor != null) {
                            colorFilter = PorterDuffColorFilter(
                                sticker.tintColor.toArgb(),
                                PorterDuff.Mode.SRC_IN
                            )
                        }
                    }

                    canvas.drawBitmap(customBmp, matrix, paint)
                }
            } else {
                val squareBmp = BitmapUtils.getToolSquareBitmap(context, sticker.tool)
                if (squareBmp.width > 0 && squareBmp.height > 0) {
                    val matrix = Matrix()
                    val flipX = if (sticker.isFlippedHorizontally) -1f else 1f
                    val baseScale = unzoomedW / squareBmp.width.toFloat()
                    val uniformScale = baseScale * sticker.scale

                    matrix.postTranslate(-squareBmp.width / 2f, -squareBmp.height / 2f)
                    matrix.postScale(uniformScale * flipX, uniformScale)
                    matrix.postRotate(sticker.rotation)

                    val destCenterX = (sticker.offsetX - minX + padding) + (unzoomedW / 2f)
                    val destCenterY = (sticker.offsetY - minY + padding) + (unzoomedH / 2f)
                    matrix.postTranslate(destCenterX, destCenterY)

                    val paint = Paint().apply {
                        isAntiAlias = true
                        isFilterBitmap = true
                        isDither = true
                        alpha = (sticker.alpha.coerceIn(0f, 1f) * 255).toInt()
                        if (sticker.tintColor != null) {
                            colorFilter = PorterDuffColorFilter(
                                sticker.tintColor.toArgb(),
                                PorterDuff.Mode.SRC_IN
                            )
                        }
                    }

                    canvas.drawBitmap(squareBmp, matrix, paint)
                }
            }
        }

        // Draw smooth freehand drawing strokes
        for (path in drawnPaths) {
            val pts = path.points
            if (pts.isEmpty()) continue
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                isAntiAlias = true
                isDither = true
                color = path.color.toArgb()
                strokeWidth = path.strokeWidth
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                style = Paint.Style.STROKE
            }
            if (pts.size == 1) {
                paint.style = Paint.Style.FILL
                val cx = pts[0].x - minX + padding
                val cy = pts[0].y - minY + padding
                canvas.drawCircle(cx, cy, path.strokeWidth / 2f, paint)
            } else {
                val androidPath = android.graphics.Path()
                val startX = pts[0].x - minX + padding
                val startY = pts[0].y - minY + padding
                androidPath.moveTo(startX, startY)
                if (pts.size == 2) {
                    val p1x = pts[1].x - minX + padding
                    val p1y = pts[1].y - minY + padding
                    androidPath.lineTo(p1x, p1y)
                } else {
                    for (i in 1 until pts.size - 1) {
                        val p0x = pts[i].x - minX + padding
                        val p0y = pts[i].y - minY + padding
                        val p1x = pts[i + 1].x - minX + padding
                        val p1y = pts[i + 1].y - minY + padding
                        val midX = (p0x + p1x) / 2f
                        val midY = (p0y + p1y) / 2f
                        androidPath.quadTo(p0x, p0y, midX, midY)
                    }
                    val lastX = pts.last().x - minX + padding
                    val lastY = pts.last().y - minY + padding
                    androidPath.lineTo(lastX, lastY)
                }
                canvas.drawPath(androidPath, paint)
            }
        }

        // Draw imported 2D molecules (transparent bitmaps) with scale and rotation
        val molPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        for (molecule in importedMolecules) {
            val destX = molecule.offset.x - minX + padding
            val destY = molecule.offset.y - minY + padding
            val bmp = molecule.bitmap.asAndroidBitmap()
            canvas.save()
            canvas.translate(destX, destY)
            canvas.scale(molecule.scale, molecule.scale)
            canvas.rotate(molecule.rotation, bmp.width / 2f, bmp.height / 2f)
            canvas.drawBitmap(bmp, 0f, 0f, molPaint)
            canvas.restore()
        }

        // Draw dynamic vector arrows
        val arrowStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#0F172A")
            strokeWidth = 4f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            style = Paint.Style.STROKE
        }
        val arrowFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#0F172A")
            style = Paint.Style.FILL_AND_STROKE
            strokeWidth = 2.5f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val headLength = 24f
        val headAngle = Math.toRadians(28.0).toFloat()

        for (arrow in vectorArrows) {
            val sx = arrow.start.x - minX + padding
            val sy = arrow.start.y - minY + padding
            val ex = arrow.end.x - minX + padding
            val ey = arrow.end.y - minY + padding
            val dx = ex - sx
            val dy = ey - sy
            val dist = sqrt(dx * dx + dy * dy)
            if (dist < 6f) continue

            when (arrow.type) {
                ArrowType.REACTION_STRAIGHT -> {
                    val angle = atan2(dy, dx)
                    val shaftEndX = ex - cos(angle) * (headLength * 0.45f)
                    val shaftEndY = ey - sin(angle) * (headLength * 0.45f)
                    canvas.drawLine(sx, sy, shaftEndX, shaftEndY, arrowStrokePaint)

                    val wing1X = ex - headLength * cos(angle - headAngle)
                    val wing1Y = ey - headLength * sin(angle - headAngle)
                    val wing2X = ex - headLength * cos(angle + headAngle)
                    val wing2Y = ey - headLength * sin(angle + headAngle)
                    val headPath = android.graphics.Path().apply {
                        moveTo(ex, ey)
                        lineTo(wing1X, wing1Y)
                        lineTo(wing2X, wing2Y)
                        close()
                    }
                    canvas.drawPath(headPath, arrowFillPaint)
                }

                ArrowType.REACTION_EQUILIBRIUM -> {
                    val angle = atan2(dy, dx)
                    val nx = -sin(angle)
                    val ny = cos(angle)
                    val gap = 6f
                    val harpoonLen = 20f
                    val harpoonAngle = Math.toRadians(30.0).toFloat()

                    val topStartX = sx + nx * gap
                    val topStartY = sy + ny * gap
                    val topEndX = ex + nx * gap
                    val topEndY = ey + ny * gap
                    canvas.drawLine(topStartX, topStartY, topEndX, topEndY, arrowStrokePaint)
                    val topBarbX = topEndX - harpoonLen * cos(angle - harpoonAngle)
                    val topBarbY = topEndY - harpoonLen * sin(angle - harpoonAngle)
                    canvas.drawLine(topEndX, topEndY, topBarbX, topBarbY, arrowStrokePaint)

                    val botStartX = sx - nx * gap
                    val botStartY = sy - ny * gap
                    val botEndX = ex - nx * gap
                    val botEndY = ey - ny * gap
                    canvas.drawLine(botEndX, botEndY, botStartX, botStartY, arrowStrokePaint)
                    val revAngle = angle + PI.toFloat()
                    val botBarbX = botStartX - harpoonLen * cos(revAngle - harpoonAngle)
                    val botBarbY = botStartY - harpoonLen * sin(revAngle - harpoonAngle)
                    canvas.drawLine(botStartX, botStartY, botBarbX, botBarbY, arrowStrokePaint)
                }

                ArrowType.MECHANISM_CURVED -> {
                    val midX = (sx + ex) * 0.5f
                    val midY = (sy + ey) * 0.5f
                    val nx = -dy / dist
                    val ny = dx / dist
                    val ctrlX = midX + nx * (dist * 0.35f)
                    val ctrlY = midY + ny * (dist * 0.35f)

                    val curvePath = android.graphics.Path().apply {
                        moveTo(sx, sy)
                        quadTo(ctrlX, ctrlY, ex, ey)
                    }
                    canvas.drawPath(curvePath, arrowStrokePaint)

                    val tangentAngle = atan2(ey - ctrlY, ex - ctrlX)
                    val wing1X = ex - headLength * cos(tangentAngle - headAngle)
                    val wing1Y = ey - headLength * sin(tangentAngle - headAngle)
                    val wing2X = ex - headLength * cos(tangentAngle + headAngle)
                    val wing2Y = ey - headLength * sin(tangentAngle + headAngle)
                    val headPath = android.graphics.Path().apply {
                        moveTo(ex, ey)
                        lineTo(wing1X, wing1Y)
                        lineTo(wing2X, wing2Y)
                        close()
                    }
                    canvas.drawPath(headPath, arrowFillPaint)
                }
            }
        }

        return outputBitmap
    }
}
