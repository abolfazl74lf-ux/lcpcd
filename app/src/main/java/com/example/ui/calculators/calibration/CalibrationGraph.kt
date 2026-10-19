package com.example.ui.calculators.calibration

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.PrimaryPurple
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min

@Composable
fun CalibrationCurveGraph(
    points: List<DataPoint>,
    regression: RegressionResult?,
    unknowns: List<UnknownSample> = emptyList(),
    transformX: Boolean = regression?.transformX ?: false,
    transformY: Boolean = regression?.transformY ?: false,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val tickFormat = remember {
        DecimalFormat("#,##0.##", DecimalFormatSymbols(Locale.US))
    }

    // Map raw points into active plot coordinates (linear or log10)
    val plottedPoints = remember(points, transformX, transformY) {
        points.mapNotNull { p ->
            val px = if (transformX) {
                if (p.x <= 0.0) null else log10(p.x)
            } else p.x

            val py = if (transformY) {
                if (p.y <= 0.0) null else log10(p.y)
            } else p.y

            if (px != null && py != null) {
                DataPoint(id = p.id, x = px, y = py)
            } else null
        }
    }

    // Map unknown samples into active plot coordinates
    val plottedUnknowns = remember(unknowns, transformX, transformY) {
        unknowns.mapNotNull { u ->
            val calcX = u.calculatedX
            if (calcX != null) {
                val px = if (transformX) {
                    if (calcX <= 0.0) null else log10(calcX)
                } else calcX

                val py = if (transformY) {
                    if (u.responseY <= 0.0) null else log10(u.responseY)
                } else u.responseY

                if (px != null && py != null) {
                    UnknownSample(id = u.id, responseY = py, calculatedX = px)
                } else null
            } else null
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .padding(12.dp)
            .testTag("calibration_curve_graph_container")
    ) {
        // Axis Title Indicator
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = buildString {
                    append(if (transformY) "Log₁₀(Resp. Y)" else "Resp. (Y)")
                    append(" vs. ")
                    append(if (transformX) "Log₁₀(Conc. X)" else "Conc. (X)")
                },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = PrimaryPurple
            )
            if (transformX || transformY) {
                Text(
                    text = buildString {
                        if (transformX && transformY) append("Log-Log Scale")
                        else if (transformX) append("Semi-Log (X) Scale")
                        else append("Semi-Log (Y) Scale")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
                .testTag("calibration_canvas")
        ) {
            if (plottedPoints.isEmpty()) return@Canvas

            // Calculate min/max data boundaries in transformed space
            val rawMinX = plottedPoints.minOf { it.x }
            val rawMaxX = plottedPoints.maxOf { it.x }
            val spanX = max(rawMaxX - rawMinX, 0.001)
            val minX = rawMinX - spanX * 0.08
            val maxX = rawMaxX + spanX * 0.10

            val rawMinY = plottedPoints.minOf { it.y }
            val rawMaxY = plottedPoints.maxOf { it.y }
            val spanY = max(rawMaxY - rawMinY, 0.001)
            val minY = rawMinY - spanY * 0.08
            val maxY = rawMaxY + spanY * 0.10

            val paddingLeft = 48.dp.toPx()
            val paddingBottom = 34.dp.toPx()
            val paddingTop = 16.dp.toPx()
            val paddingRight = 16.dp.toPx()

            val plotWidth = size.width - paddingLeft - paddingRight
            val plotHeight = size.height - paddingTop - paddingBottom

            fun toCanvasX(x: Double): Float {
                return (paddingLeft + ((x - minX) / (maxX - minX)) * plotWidth).toFloat()
            }

            fun toCanvasY(y: Double): Float {
                return (paddingTop + plotHeight - ((y - minY) / (maxY - minY)) * plotHeight).toFloat()
            }

            val gridColor = Color(0xFFEEEEEE)
            val axisColor = Color(0xFF757575)
            val labelStyle = TextStyle(
                color = Color(0xFF616161),
                fontSize = 9.sp,
                fontFamily = FontFamily.SansSerif
            )

            // X-Axis Grid & Ticks
            val numXTicks = 5
            val xStep = (maxX - minX) / numXTicks
            for (i in 0..numXTicks) {
                val tickVal = minX + i * xStep
                val cx = toCanvasX(tickVal)
                if (cx in paddingLeft..(size.width - paddingRight)) {
                    // Vertical grid line
                    drawLine(
                        color = gridColor,
                        start = Offset(cx, paddingTop),
                        end = Offset(cx, paddingTop + plotHeight),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    )
                    // X Tick label
                    val labelText = tickFormat.format(tickVal)
                    val textLayout = textMeasurer.measure(labelText, labelStyle)
                    drawText(
                        textMeasurer = textMeasurer,
                        text = labelText,
                        topLeft = Offset(cx - textLayout.size.width / 2f, paddingTop + plotHeight + 4.dp.toPx()),
                        style = labelStyle
                    )
                }
            }

            // Y-Axis Grid & Ticks
            val numYTicks = 5
            val yStep = (maxY - minY) / numYTicks
            for (i in 0..numYTicks) {
                val tickVal = minY + i * yStep
                val cy = toCanvasY(tickVal)
                if (cy in paddingTop..(paddingTop + plotHeight)) {
                    // Horizontal grid line
                    drawLine(
                        color = gridColor,
                        start = Offset(paddingLeft, cy),
                        end = Offset(paddingLeft + plotWidth, cy),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    )
                    // Y Tick label
                    val labelText = tickFormat.format(tickVal)
                    val textLayout = textMeasurer.measure(labelText, labelStyle)
                    drawText(
                        textMeasurer = textMeasurer,
                        text = labelText,
                        topLeft = Offset(paddingLeft - textLayout.size.width - 6.dp.toPx(), cy - textLayout.size.height / 2f),
                        style = labelStyle
                    )
                }
            }

            // Draw primary axes
            drawLine(
                color = axisColor,
                start = Offset(paddingLeft, paddingTop),
                end = Offset(paddingLeft, paddingTop + plotHeight),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = axisColor,
                start = Offset(paddingLeft, paddingTop + plotHeight),
                end = Offset(paddingLeft + plotWidth, paddingTop + plotHeight),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Draw regression curve of best fit:
            // High-resolution multi-segment path for Linear, Quadratic, and Exponential models
            if (regression != null && plottedPoints.isNotEmpty()) {
                val curvePath = Path()
                val steps = 120
                val deltaX = (maxX - minX) / steps
                var isFirstPoint = true

                for (s in 0..steps) {
                    val curX = minX + s * deltaX
                    val curY = regression.predictY(curX)
                    if (!curY.isNaN() && !curY.isInfinite()) {
                        val cx = toCanvasX(curX)
                        val cy = toCanvasY(curY)
                        if (isFirstPoint) {
                            curvePath.moveTo(cx, cy)
                            isFirstPoint = false
                        } else {
                            curvePath.lineTo(cx, cy)
                        }
                    }
                }

                if (!isFirstPoint) {
                    // Clip drawing to plotting area so curve doesn't bleed into tick labels
                    clipRect(
                        left = paddingLeft,
                        top = paddingTop,
                        right = paddingLeft + plotWidth,
                        bottom = paddingTop + plotHeight
                    ) {
                        drawPath(
                            path = curvePath,
                            color = PrimaryPurple,
                            style = Stroke(
                                width = 2.5.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        )
                    }
                }
            }

            // Draw standard points
            val pointRadius = 5.dp.toPx()
            for (p in plottedPoints) {
                val cx = toCanvasX(p.x)
                val cy = toCanvasY(p.y)
                if (cx in paddingLeft..(paddingLeft + plotWidth) && cy in paddingTop..(paddingTop + plotHeight)) {
                    // White outer ring for crisp contrast
                    drawCircle(
                        color = Color.White,
                        radius = pointRadius + 2.dp.toPx(),
                        center = Offset(cx, cy)
                    )
                    // Primary Purple filled center
                    drawCircle(
                        color = PrimaryPurple,
                        radius = pointRadius,
                        center = Offset(cx, cy)
                    )
                }
            }

            // Draw calculated unknown points along the curve if available
            val unknownColor = Color(0xFFE65100) // Deep Orange
            for (u in plottedUnknowns) {
                val calcX = u.calculatedX
                if (calcX != null) {
                    val cx = toCanvasX(calcX)
                    val cy = toCanvasY(u.responseY)
                    if (cx in paddingLeft..(paddingLeft + plotWidth) && cy in paddingTop..(paddingTop + plotHeight)) {
                        drawCircle(
                            color = Color.White,
                            radius = pointRadius + 2.dp.toPx(),
                            center = Offset(cx, cy)
                        )
                        drawCircle(
                            color = unknownColor,
                            radius = pointRadius,
                            center = Offset(cx, cy)
                        )
                    }
                }
            }
        }

        // Legend row with dynamic fit name
        val fitLegend = when (regression?.fitType) {
            FitType.LINEAR -> "Linear Fit (y=mx+b)"
            FitType.QUADRATIC -> "Quadratic Fit (y=ax²+bx+c)"
            FitType.EXPONENTIAL -> "Exponential Fit (y=a·e^bx)"
            null -> "Regression Fit"
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendItem(
                color = PrimaryPurple,
                label = if (transformX || transformY) "Standards (Transformed)" else "Standards (X, Y)"
            )
            Spacer(modifier = Modifier.width(16.dp))
            LegendLine(color = PrimaryPurple, label = fitLegend)
            if (plottedUnknowns.isNotEmpty()) {
                Spacer(modifier = Modifier.width(16.dp))
                LegendItem(color = Color(0xFFE65100), label = "Unknowns")
            }
        }
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF616161)
        )
    }
}

@Composable
private fun LegendLine(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(12.dp)
                .height(2.5.dp)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFF616161)
        )
    }
}

