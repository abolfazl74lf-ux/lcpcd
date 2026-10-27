package com.example.ui

import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.util.FormulaUtils
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Draws a reaction arrow with a FIXED-SIZE arrowhead (tip) that never scales,
 * distorts, or balloons when the arrow body/shaft is elongated.
 */
fun DrawScope.drawFixedHeadArrow(
    start: Offset,
    end: Offset,
    color: Color,
    headLengthPx: Float,
    headWidthPx: Float,
    shaftStrokeWidthPx: Float
) {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val length = sqrt(dx * dx + dy * dy)
    if (length < 2f) return

    val angle = atan2(dy, dx)
    val cosA = cos(angle)
    val sinA = sin(angle)

    val effectiveHeadLength = headLengthPx.coerceAtMost(length * 0.7f)
    val effectiveHeadWidth = headWidthPx.coerceAtMost(length * 0.6f)

    val tipX = end.x
    val tipY = end.y

    val baseCenterX = end.x - effectiveHeadLength * cosA
    val baseCenterY = end.y - effectiveHeadLength * sinA

    val halfW = effectiveHeadWidth / 2f
    val wing1X = baseCenterX - halfW * sinA
    val wing1Y = baseCenterY + halfW * cosA
    val wing2X = baseCenterX + halfW * sinA
    val wing2Y = baseCenterY - halfW * cosA

    val notchX = end.x - (effectiveHeadLength * 0.82f) * cosA
    val notchY = end.y - (effectiveHeadLength * 0.82f) * sinA

    val shaftEndX = notchX
    val shaftEndY = notchY

    drawLine(
        color = color,
        start = start,
        end = Offset(shaftEndX, shaftEndY),
        strokeWidth = shaftStrokeWidthPx,
        cap = StrokeCap.Round
    )

    val headPath = Path().apply {
        moveTo(tipX, tipY)
        lineTo(wing1X, wing1Y)
        lineTo(notchX, notchY)
        lineTo(wing2X, wing2Y)
        close()
    }
    drawPath(headPath, color = color)
}

/**
 * Composable for rendering a scalable reaction arrow with a fixed-size arrowhead.
 */
@Composable
fun ScalableReactionArrowComposable(
    arrowLengthDp: Dp,
    modifier: Modifier = Modifier,
    color: Color = Color(0xFF0F172A),
    alpha: Float = 1f,
    customText: String = "",
    heightDp: Dp = 44.dp
) {
    val headLengthDp = 16.dp
    val headWidthDp = 16.dp
    val shaftStrokeWidthDp = 3.5.dp

    Box(
        modifier = modifier
            .size(width = arrowLengthDp, height = heightDp)
            .graphicsLayer { this.alpha = alpha },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val widthPx = size.width
            val heightPx = size.height
            val centerY = heightPx / 2f
            val start = Offset(x = 4.dp.toPx(), y = centerY)
            val end = Offset(x = widthPx - 4.dp.toPx(), y = centerY)

            drawFixedHeadArrow(
                start = start,
                end = end,
                color = color,
                headLengthPx = headLengthDp.toPx(),
                headWidthPx = headWidthDp.toPx(),
                shaftStrokeWidthPx = shaftStrokeWidthDp.toPx()
            )
        }

        if (customText.isNotBlank()) {
            val annotated = FormulaUtils.formatChemicalFormula(customText, 13.sp)
            Text(
                text = annotated,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = color,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = (-14).dp)
                    .padding(horizontal = 4.dp)
            )
        }
    }
}

/**
 * Scalable reaction arrow rendered directly between arbitrary start (x1, y1) and end (x2, y2) points.
 */
@Composable
fun ScalableArrow(
    start: Offset,
    end: Offset,
    modifier: Modifier = Modifier,
    color: Color = Color(0xFF0F172A),
    alpha: Float = 1f,
    customText: String = "",
    headLengthDp: Dp = 16.dp,
    headWidthDp: Dp = 16.dp,
    shaftStrokeWidthDp: Dp = 3.5.dp
) {
    Box(
        modifier = modifier.graphicsLayer { this.alpha = alpha }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawFixedHeadArrow(
                start = start,
                end = end,
                color = color,
                headLengthPx = headLengthDp.toPx(),
                headWidthPx = headWidthDp.toPx(),
                shaftStrokeWidthPx = shaftStrokeWidthDp.toPx()
            )
        }
        if (customText.isNotBlank()) {
            val density = LocalDensity.current
            val midX = (start.x + end.x) / 2f
            val midY = (start.y + end.y) / 2f
            val annotated = FormulaUtils.formatChemicalFormula(customText, 13.sp)
            Text(
                text = annotated,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = color,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .offset {
                        androidx.compose.ui.unit.IntOffset(
                            (midX - with(density) { 30.dp.toPx() }).toInt(),
                            (midY - with(density) { 20.dp.toPx() }).toInt()
                        )
                    }
                    .padding(horizontal = 4.dp)
            )
        }
    }
}

/**
 * Renders the same fixed-head scalable reaction arrow onto an offline [android.graphics.Canvas]
 * for high-resolution gallery exports.
 */
fun drawScalableArrowOnAndroidCanvas(
    canvas: android.graphics.Canvas,
    widthPx: Float,
    heightPx: Float,
    colorArgb: Int,
    alpha: Float,
    customText: String,
    density: Float
) {
    val centerY = heightPx / 2f
    val startX = 4f * density
    val endX = widthPx - 4f * density
    val headLengthPx = 16f * density
    val headWidthPx = 16f * density
    val shaftStrokeWidthPx = 3.5f * density

    val length = endX - startX
    if (length < 2f) return

    val effectiveHeadLength = headLengthPx.coerceAtMost(length * 0.7f)
    val effectiveHeadWidth = headWidthPx.coerceAtMost(length * 0.6f)

    val tipX = endX
    val tipY = centerY
    val baseCenterX = endX - effectiveHeadLength
    val baseCenterY = centerY
    val halfW = effectiveHeadWidth / 2f
    val wing1X = baseCenterX
    val wing1Y = baseCenterY - halfW
    val wing2X = baseCenterX
    val wing2Y = baseCenterY + halfW
    val notchX = endX - effectiveHeadLength * 0.82f
    val notchY = centerY

    val shaftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        isAntiAlias = true
        isDither = true
        color = colorArgb
        this.alpha = (alpha.coerceIn(0f, 1f) * 255).toInt()
        style = Paint.Style.STROKE
        strokeWidth = shaftStrokeWidthPx
        strokeCap = Paint.Cap.ROUND
    }

    canvas.drawLine(startX, centerY, notchX, centerY, shaftPaint)

    val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        isAntiAlias = true
        isDither = true
        color = colorArgb
        this.alpha = (alpha.coerceIn(0f, 1f) * 255).toInt()
        style = Paint.Style.FILL
    }
    val headPath = android.graphics.Path().apply {
        moveTo(tipX, tipY)
        lineTo(wing1X, wing1Y)
        lineTo(notchX, notchY)
        lineTo(wing2X, wing2Y)
        close()
    }
    canvas.drawPath(headPath, headPaint)

    if (customText.isNotBlank()) {
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            isAntiAlias = true
            isDither = true
            textSize = 13f * density
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = colorArgb
            this.alpha = (alpha.coerceIn(0f, 1f) * 255).toInt()
            textAlign = Paint.Align.CENTER
        }
        val bounds = Rect()
        textPaint.getTextBounds(customText, 0, customText.length, bounds)
        val textY = centerY - 10f * density
        canvas.drawText(customText, widthPx / 2f, textY, textPaint)
    }
}

/**
 * Draws a curved reaction mechanism arrow using a quadratic Bezier curve
 * with a FIXED-SIZE arrowhead (tip) that never scales, distorts, or balloons.
 */
fun DrawScope.drawCurvedFixedHeadArrow(
    start: Offset,
    end: Offset,
    curvaturePx: Float,
    color: Color,
    headLengthPx: Float,
    headWidthPx: Float,
    shaftStrokeWidthPx: Float
) {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val chordLength = sqrt(dx * dx + dy * dy)
    if (chordLength < 4f) return

    val nx = dy / chordLength
    val ny = -dx / chordLength

    val midX = (start.x + end.x) / 2f
    val midY = (start.y + end.y) / 2f

    val p1X = midX + 2f * nx * curvaturePx
    val p1Y = midY + 2f * ny * curvaturePx

    val tanDx = end.x - p1X
    val tanDy = end.y - p1Y
    val tanAngle = atan2(tanDy, tanDx)
    val cosA = cos(tanAngle)
    val sinA = sin(tanAngle)

    val effectiveHeadLength = headLengthPx.coerceAtMost(chordLength * 0.7f)
    val effectiveHeadWidth = headWidthPx.coerceAtMost(chordLength * 0.7f)

    val tipX = end.x
    val tipY = end.y

    val baseCenterX = tipX - effectiveHeadLength * cosA
    val baseCenterY = tipY - effectiveHeadLength * sinA

    val halfW = effectiveHeadWidth / 2f
    val wing1X = baseCenterX - halfW * sinA
    val wing1Y = baseCenterY + halfW * cosA
    val wing2X = baseCenterX + halfW * sinA
    val wing2Y = baseCenterY - halfW * cosA

    val notchX = tipX - (effectiveHeadLength * 0.82f) * cosA
    val notchY = tipY - (effectiveHeadLength * 0.82f) * sinA

    val curveArcLen = sqrt(chordLength * chordLength + 4f * curvaturePx * curvaturePx).coerceAtLeast(10f)
    val tEnd = (1f - (effectiveHeadLength * 0.82f) / curveArcLen).coerceIn(0.2f, 0.98f)

    val q1X = (1f - tEnd) * start.x + tEnd * p1X
    val q1Y = (1f - tEnd) * start.y + tEnd * p1Y
    val q2X = (1f - tEnd) * (1f - tEnd) * start.x + 2f * (1f - tEnd) * tEnd * p1X + tEnd * tEnd * end.x
    val q2Y = (1f - tEnd) * (1f - tEnd) * start.y + 2f * (1f - tEnd) * tEnd * p1Y + tEnd * tEnd * end.y

    val shaftPath = Path().apply {
        moveTo(start.x, start.y)
        quadraticBezierTo(q1X, q1Y, q2X, q2Y)
    }
    drawPath(
        path = shaftPath,
        color = color,
        style = Stroke(
            width = shaftStrokeWidthPx,
            cap = StrokeCap.Round
        )
    )

    val headPath = Path().apply {
        moveTo(tipX, tipY)
        lineTo(wing1X, wing1Y)
        lineTo(notchX, notchY)
        lineTo(wing2X, wing2Y)
        close()
    }
    drawPath(headPath, color = color)
}

/**
 * Composable for rendering a curved reaction arrow with a fixed-size arrowhead.
 */
@Composable
fun CurvedReactionArrowComposable(
    arrowLengthDp: Dp,
    modifier: Modifier = Modifier,
    curvature: Float = 50f,
    color: Color = Color(0xFF7C3AED),
    alpha: Float = 1f,
    customText: String = "",
    heightDp: Dp? = null
) {
    val headLengthDp = 16.dp
    val headWidthDp = 16.dp
    val shaftStrokeWidthDp = 3.5.dp
    val resolvedHeightDp = heightDp ?: (kotlin.math.abs(curvature) + 40f).coerceIn(60f, 400f).dp

    Box(
        modifier = modifier
            .size(width = arrowLengthDp, height = resolvedHeightDp)
            .graphicsLayer { this.alpha = alpha },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val widthPx = size.width
            val heightPx = size.height
            val padX = 10.dp.toPx()
            val baselineY = if (curvature >= 0) heightPx - 14.dp.toPx() else 14.dp.toPx()

            val start = Offset(padX, baselineY)
            val end = Offset(widthPx - padX, baselineY)
            val curvaturePx = curvature.dp.toPx()

            drawCurvedFixedHeadArrow(
                start = start,
                end = end,
                curvaturePx = curvaturePx,
                color = color,
                headLengthPx = headLengthDp.toPx(),
                headWidthPx = headWidthDp.toPx(),
                shaftStrokeWidthPx = shaftStrokeWidthDp.toPx()
            )
        }

        if (customText.isNotBlank()) {
            val annotated = FormulaUtils.formatChemicalFormula(customText, 13.sp)
            val textOffsetY = if (curvature >= 0) {
                (-((kotlin.math.abs(curvature) / 2f) + 12f)).dp
            } else {
                (((kotlin.math.abs(curvature) / 2f) + 12f)).dp
            }
            Text(
                text = annotated,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = color,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = textOffsetY)
                    .padding(horizontal = 4.dp)
            )
        }
    }
}

/**
 * Curved reaction arrow rendered directly between arbitrary start (x1, y1) and end (x2, y2) points.
 */
@Composable
fun CurvedScalableArrow(
    start: Offset,
    end: Offset,
    modifier: Modifier = Modifier,
    curvature: Float = 50f,
    color: Color = Color(0xFF7C3AED),
    alpha: Float = 1f,
    customText: String = "",
    headLengthDp: Dp = 16.dp,
    headWidthDp: Dp = 16.dp,
    shaftStrokeWidthDp: Dp = 3.5.dp
) {
    Box(
        modifier = modifier.graphicsLayer { this.alpha = alpha }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCurvedFixedHeadArrow(
                start = start,
                end = end,
                curvaturePx = curvature.dp.toPx(),
                color = color,
                headLengthPx = headLengthDp.toPx(),
                headWidthPx = headWidthDp.toPx(),
                shaftStrokeWidthPx = shaftStrokeWidthDp.toPx()
            )
        }
        if (customText.isNotBlank()) {
            val midX = (start.x + end.x) / 2f
            val midY = (start.y + end.y) / 2f
            val density = LocalDensity.current
            val annotated = FormulaUtils.formatChemicalFormula(customText, 13.sp)
            Text(
                text = annotated,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = color,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .offset {
                        androidx.compose.ui.unit.IntOffset(
                            (midX - with(density) { 30.dp.toPx() }).toInt(),
                            (midY - with(density) { (curvature / 2f + 16f).dp.toPx() }).toInt()
                        )
                    }
                    .padding(horizontal = 4.dp)
            )
        }
    }
}

/**
 * Renders the same fixed-head curved reaction arrow onto an offline [android.graphics.Canvas]
 * for high-resolution gallery exports.
 */
fun drawCurvedArrowOnAndroidCanvas(
    canvas: android.graphics.Canvas,
    widthPx: Float,
    heightPx: Float,
    curvaturePx: Float,
    colorArgb: Int,
    alpha: Float,
    customText: String,
    density: Float
) {
    val padX = 10f * density
    val baselineY = if (curvaturePx >= 0) heightPx - 14f * density else 14f * density
    val startX = padX
    val startY = baselineY
    val endX = widthPx - padX
    val endY = baselineY

    val dx = endX - startX
    val dy = endY - startY
    val chordLength = sqrt(dx * dx + dy * dy)
    if (chordLength < 4f) return

    val nx = dy / chordLength
    val ny = -dx / chordLength
    val midX = (startX + endX) / 2f
    val midY = (startY + endY) / 2f
    val p1X = midX + 2f * nx * curvaturePx
    val p1Y = midY + 2f * ny * curvaturePx

    val tanDx = endX - p1X
    val tanDy = endY - p1Y
    val tanAngle = atan2(tanDy, tanDx)
    val cosA = cos(tanAngle)
    val sinA = sin(tanAngle)

    val headLengthPx = 16f * density
    val headWidthPx = 16f * density
    val shaftStrokeWidthPx = 3.5f * density

    val effectiveHeadLength = headLengthPx.coerceAtMost(chordLength * 0.7f)
    val effectiveHeadWidth = headWidthPx.coerceAtMost(chordLength * 0.7f)

    val tipX = endX
    val tipY = endY
    val baseCenterX = tipX - effectiveHeadLength * cosA
    val baseCenterY = tipY - effectiveHeadLength * sinA
    val halfW = effectiveHeadWidth / 2f
    val wing1X = baseCenterX - halfW * sinA
    val wing1Y = baseCenterY + halfW * cosA
    val wing2X = baseCenterX + halfW * sinA
    val wing2Y = baseCenterY - halfW * cosA
    val notchX = tipX - (effectiveHeadLength * 0.82f) * cosA
    val notchY = tipY - (effectiveHeadLength * 0.82f) * sinA

    val curveArcLen = sqrt(chordLength * chordLength + 4f * curvaturePx * curvaturePx).coerceAtLeast(10f)
    val tEnd = (1f - (effectiveHeadLength * 0.82f) / curveArcLen).coerceIn(0.2f, 0.98f)
    val q1X = (1f - tEnd) * startX + tEnd * p1X
    val q1Y = (1f - tEnd) * startY + tEnd * p1Y
    val q2X = (1f - tEnd) * (1f - tEnd) * startX + 2f * (1f - tEnd) * tEnd * p1X + tEnd * tEnd * endX
    val q2Y = (1f - tEnd) * (1f - tEnd) * startY + 2f * (1f - tEnd) * tEnd * p1Y + tEnd * tEnd * endY

    val shaftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        isAntiAlias = true
        isDither = true
        color = colorArgb
        this.alpha = (alpha.coerceIn(0f, 1f) * 255).toInt()
        style = Paint.Style.STROKE
        strokeWidth = shaftStrokeWidthPx
        strokeCap = Paint.Cap.ROUND
    }
    val shaftPath = android.graphics.Path().apply {
        moveTo(startX, startY)
        quadTo(q1X, q1Y, q2X, q2Y)
    }
    canvas.drawPath(shaftPath, shaftPaint)

    val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        isAntiAlias = true
        isDither = true
        color = colorArgb
        this.alpha = (alpha.coerceIn(0f, 1f) * 255).toInt()
        style = Paint.Style.FILL
    }
    val headPath = android.graphics.Path().apply {
        moveTo(tipX, tipY)
        lineTo(wing1X, wing1Y)
        lineTo(notchX, notchY)
        lineTo(wing2X, wing2Y)
        close()
    }
    canvas.drawPath(headPath, headPaint)

    if (customText.isNotBlank()) {
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            isAntiAlias = true
            isDither = true
            textSize = 13f * density
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = colorArgb
            this.alpha = (alpha.coerceIn(0f, 1f) * 255).toInt()
            textAlign = Paint.Align.CENTER
        }
        val textY = if (curvaturePx >= 0) {
            baselineY - curvaturePx - 10f * density
        } else {
            baselineY - curvaturePx + 20f * density
        }
        canvas.drawText(customText, widthPx / 2f, textY, textPaint)
    }
}
