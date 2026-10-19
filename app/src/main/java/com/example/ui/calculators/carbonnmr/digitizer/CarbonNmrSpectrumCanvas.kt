package com.example.ui.calculators.carbonnmr.digitizer

import android.graphics.Bitmap
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.data.ir.NormalizedPoint
import com.example.ui.calculators.carbonnmr.Carbon13Peak
import com.example.ui.calculators.carbonnmr.CarbonNmrCalibrationAxis
import com.example.ui.calculators.carbonnmr.CarbonNmrCalibrationPinType
import com.example.ui.calculators.carbonnmr.CarbonType
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Interactive 13C-NMR Spectrum Canvas with high-precision scale and DEPT classification.
 *
 * Touch & Interaction Logic:
 * - Tap anywhere on the canvas to place a new 13C peak pin.
 * - Drag/Move: Restricted strictly to the circular top handle (radius: 24.dp) to prevent misclicks.
 * - Calibration Reticles on baseline: Downfield left (220.0 ppm) & Upfield right (0.0 ppm TMS), plus optional split.
 * - Visual Feedback: Displays shift with 1 decimal precision and assigned carbon type (e.g., `δ 24.8 (CH₃)` or `δ 175.2 (C=O)`).
 */
@Composable
fun CarbonNmrSpectrumCanvas(
    calibration: CarbonNmrCalibrationAxis,
    peaks: List<Carbon13Peak>,
    onCalibrationChanged: (CarbonNmrCalibrationAxis) -> Unit,
    onPeakAdded: (NormalizedPoint) -> Unit,
    onPeakMoved: (String, Float) -> Unit,
    onPeakSelected: (String) -> Unit,
    onPeakDeleted: (String) -> Unit,
    modifier: Modifier = Modifier,
    bitmap: Bitmap? = null,
    selectedPeakId: String? = null,
    selectedCalibrationPin: CarbonNmrCalibrationPinType? = null,
    onCalibrationPinSelected: ((CarbonNmrCalibrationPinType) -> Unit)? = null,
    onEditCalibrationPin: ((CarbonNmrCalibrationPinType) -> Unit)? = null
) {
    val infiniteTransition = rememberInfiniteTransition(label = "carbon_pin_pulse")
    val pulseFraction by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_fraction"
    )

    var activeTouchTarget by remember { mutableStateOf<TouchTarget?>(null) }
    var hasMovedDuringTouch by remember { mutableStateOf(false) }

    val handleHitRadiusDp = 24.dp // 24.dp radius handle hit area to prevent misclicks

    Box(
        modifier = modifier
            .testTag("carbon_nmr_spectrum_canvas")
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .pointerInput(calibration, peaks) {
                val hitRadiusPx = handleHitRadiusDp.toPx()

                awaitEachGesture {
                    val down: PointerInputChange = awaitFirstDown(requireUnconsumed = false)
                    hasMovedDuringTouch = false

                    val canvasWidth = size.width.toFloat()
                    val canvasHeight = size.height.toFloat()
                    val touchPos = down.position

                    // 1. Check calibration reticles at baseline
                    val startX = calibration.startAnchor.normalizedX * canvasWidth
                    val endX = calibration.endAnchor.normalizedX * canvasWidth
                    val baselineY = calibration.axisY * canvasHeight

                    val hitCalStart = hypot(touchPos.x - startX, touchPos.y - baselineY) <= hitRadiusPx
                    val hitCalEnd = hypot(touchPos.x - endX, touchPos.y - baselineY) <= hitRadiusPx

                    val midAnchor = calibration.midAnchor
                    val hitCalMid = if (midAnchor != null) {
                        val midX = midAnchor.normalizedX * canvasWidth
                        hypot(touchPos.x - midX, touchPos.y - baselineY) <= hitRadiusPx
                    } else false

                    val calTarget = when {
                        hitCalStart -> TouchTarget.CalibrationPin(CarbonNmrCalibrationPinType.START)
                        hitCalEnd -> TouchTarget.CalibrationPin(CarbonNmrCalibrationPinType.END)
                        hitCalMid -> TouchTarget.CalibrationPin(CarbonNmrCalibrationPinType.MID)
                        else -> null
                    }

                    // 2. Check peak circular top handles (y = 26.dp)
                    val topHandleY = 26.dp.toPx()
                    var hitPeak: Carbon13Peak? = null
                    for (peak in peaks.asReversed()) {
                        val pinX = peak.normalizedX * canvasWidth
                        val dist = hypot(touchPos.x - pinX, touchPos.y - topHandleY)
                        if (dist <= hitRadiusPx) {
                            hitPeak = peak
                            break
                        }
                    }

                    // Determine touch target
                    activeTouchTarget = when {
                        calTarget != null -> calTarget
                        hitPeak != null -> TouchTarget.PeakPin(hitPeak.id)
                        else -> TouchTarget.CanvasBackground
                    }

                    if (activeTouchTarget !is TouchTarget.CanvasBackground) {
                        down.consume()
                    }

                    var pointerMoved = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break

                        if (change.isConsumed) break

                        if (!change.pressed) {
                            break
                        }

                        val dragDistance = (change.position - touchPos).getDistance()
                        if (dragDistance > 5f) {
                            pointerMoved = true
                            hasMovedDuringTouch = true
                        }

                        val currentTarget = activeTouchTarget
                        if (currentTarget != null && pointerMoved) {
                            change.consume()
                            val newNormalizedX = (change.position.x / canvasWidth).coerceIn(0f, 1f)

                            when (currentTarget) {
                                is TouchTarget.CalibrationPin -> {
                                    val updatedCal = when (currentTarget.type) {
                                        CarbonNmrCalibrationPinType.START -> {
                                            val maxLim = (calibration.midAnchor?.normalizedX ?: calibration.endAnchor.normalizedX) - 0.01f
                                            calibration.copy(
                                                startAnchor = calibration.startAnchor.copy(
                                                    normalizedX = newNormalizedX.coerceIn(0.001f, maxLim)
                                                )
                                            )
                                        }
                                        CarbonNmrCalibrationPinType.END -> {
                                            val minLim = (calibration.midAnchor?.normalizedX ?: calibration.startAnchor.normalizedX) + 0.01f
                                            calibration.copy(
                                                endAnchor = calibration.endAnchor.copy(
                                                    normalizedX = newNormalizedX.coerceIn(minLim, 0.999f)
                                                )
                                            )
                                        }
                                        CarbonNmrCalibrationPinType.MID -> {
                                            val mid = calibration.midAnchor
                                            if (mid != null) {
                                                val minLim = calibration.startAnchor.normalizedX + 0.01f
                                                val maxLim = calibration.endAnchor.normalizedX - 0.01f
                                                calibration.copy(
                                                    midAnchor = mid.copy(
                                                        normalizedX = newNormalizedX.coerceIn(minLim, maxLim)
                                                    )
                                                )
                                            } else calibration
                                        }
                                    }
                                    onCalibrationChanged(updatedCal)
                                }

                                is TouchTarget.PeakPin -> {
                                    onPeakMoved(currentTarget.id, newNormalizedX)
                                }

                                is TouchTarget.CanvasBackground -> {
                                    // No drag for background
                                }
                            }
                        }
                    }

                    val finalTarget = activeTouchTarget
                    if (!hasMovedDuringTouch) {
                        when (finalTarget) {
                            is TouchTarget.CalibrationPin -> {
                                onCalibrationPinSelected?.invoke(finalTarget.type)
                            }
                            is TouchTarget.PeakPin -> {
                                onPeakSelected(finalTarget.id)
                            }
                            is TouchTarget.CanvasBackground -> {
                                val normX = (touchPos.x / canvasWidth).coerceIn(0f, 1f)
                                val normY = (touchPos.y / canvasHeight).coerceIn(0f, 1f)
                                onPeakAdded(NormalizedPoint(normX, normY))
                            }
                            null -> {}
                        }
                    }

                    activeTouchTarget = null
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val canvasWidth = size.width
            val canvasHeight = size.height
            val baselineY = calibration.axisY * canvasHeight

            // 1. Draw Spectrum Image Bitmap (if loaded)
            if (bitmap != null && !bitmap.isRecycled) {
                drawImage(
                    image = bitmap.asImageBitmap(),
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(canvasWidth.roundToInt(), canvasHeight.roundToInt())
                )
            } else {
                drawCarbonNmrPlaceholderGrid(canvasWidth, canvasHeight, baselineY)
            }

            // 2. Draw Calibration Baseline & Anchors
            drawCarbonNmrCalibrationAxis(
                calibration = calibration,
                canvasWidth = canvasWidth,
                canvasHeight = canvasHeight,
                baselineY = baselineY,
                selectedCalibrationPin = selectedCalibrationPin,
                pulseFraction = pulseFraction
            )

            // 3. Draw Peak Markers
            peaks.forEach { peak ->
                val isSelected = peak.id == selectedPeakId || peak.isSelected
                val peakX = peak.normalizedX * canvasWidth
                val topY = 26.dp.toPx()

                drawCarbonPeakMarker(
                    topCenter = Offset(peakX, topY),
                    baselinePos = Offset(peakX, baselineY),
                    peak = peak,
                    isSelected = isSelected,
                    pulseFraction = pulseFraction
                )
            }
        }
    }
}

private sealed class TouchTarget {
    data class CalibrationPin(val type: CarbonNmrCalibrationPinType) : TouchTarget()
    data class PeakPin(val id: String) : TouchTarget()
    data object CanvasBackground : TouchTarget()
}

// --- Canvas Drawing Subroutines ---

private fun DrawScope.drawCarbonNmrPlaceholderGrid(
    canvasWidth: Float,
    canvasHeight: Float,
    baselineY: Float
) {
    val gridPaint = Color(0xFFE2E8F0)
    val numH = 5
    for (i in 0..numH) {
        val y = baselineY * (i / numH.toFloat())
        drawLine(
            color = gridPaint,
            start = Offset(0f, y),
            end = Offset(canvasWidth, y),
            strokeWidth = 1f
        )
    }

    val numV = 6
    for (i in 0..numV) {
        val x = canvasWidth * (i / numV.toFloat())
        drawLine(
            color = gridPaint,
            start = Offset(x, 0f),
            end = Offset(x, baselineY),
            strokeWidth = 1f
        )
    }
}

private fun DrawScope.drawCarbonNmrCalibrationAxis(
    calibration: CarbonNmrCalibrationAxis,
    canvasWidth: Float,
    canvasHeight: Float,
    baselineY: Float,
    selectedCalibrationPin: CarbonNmrCalibrationPinType?,
    pulseFraction: Float
) {
    val startX = calibration.startAnchor.normalizedX * canvasWidth
    val endX = calibration.endAnchor.normalizedX * canvasWidth
    val midAnchor = calibration.midAnchor

    // Baseline ruler line
    drawLine(
        color = Color(0xFF0288D1).copy(alpha = 0.85f), // Cyan-Blue for 13C
        start = Offset(startX, baselineY),
        end = Offset(endX, baselineY),
        strokeWidth = 2.5.dp.toPx()
    )

    // Left Anchor (220.0 ppm Downfield)
    drawCalibrationReticle(
        center = Offset(startX, baselineY),
        color = Color(0xFF0288D1),
        label = "${String.format("%.1f", calibration.startAnchor.ppm)} ppm",
        isSelected = selectedCalibrationPin == CarbonNmrCalibrationPinType.START,
        pulseFraction = pulseFraction
    )

    // Right Anchor (0.0 ppm Upfield TMS)
    drawCalibrationReticle(
        center = Offset(endX, baselineY),
        color = Color(0xFF0288D1),
        label = "${String.format("%.1f", calibration.endAnchor.ppm)} ppm",
        isSelected = selectedCalibrationPin == CarbonNmrCalibrationPinType.END,
        pulseFraction = pulseFraction
    )

    // Mid Anchor (Piecewise split)
    if (midAnchor != null) {
        val midX = midAnchor.normalizedX * canvasWidth
        drawCalibrationReticle(
            center = Offset(midX, baselineY),
            color = Color(0xFF7B1FA2),
            label = "${String.format("%.1f", midAnchor.ppm)} ppm",
            isSelected = selectedCalibrationPin == CarbonNmrCalibrationPinType.MID,
            pulseFraction = pulseFraction
        )
    }
}

private fun DrawScope.drawCalibrationReticle(
    center: Offset,
    color: Color,
    label: String,
    isSelected: Boolean = false,
    pulseFraction: Float = 0f
) {
    val ringRadius = 14.dp.toPx()
    val clearCenterRadius = 3.dp.toPx()
    val strokeWidth = 1.5.dp.toPx()
    val outlineWidth = 2.5.dp.toPx()
    val crossArmLength = ringRadius + 2.dp.toPx()

    if (isSelected) {
        val pulseWaveRadius = ringRadius + 3.dp.toPx() + (10.dp.toPx() * pulseFraction)
        val pulseAlpha = (0.75f * (1f - pulseFraction)).coerceIn(0f, 1f)
        drawCircle(
            color = Color(0xFF00E5FF).copy(alpha = pulseAlpha),
            radius = pulseWaveRadius,
            center = center,
            style = Stroke(width = 1.5.dp.toPx())
        )
    }

    drawCircle(
        color = Color.Black.copy(alpha = 0.35f),
        radius = ringRadius,
        center = center,
        style = Stroke(width = outlineWidth)
    )

    val activeColor = if (isSelected) Color(0xFFFFB300) else color
    drawCircle(
        color = activeColor.copy(alpha = 0.85f),
        radius = ringRadius,
        center = center,
        style = Stroke(width = strokeWidth)
    )

    val outlineColor = Color.Black.copy(alpha = 0.40f)
    drawLine(outlineColor, Offset(center.x - crossArmLength, center.y), Offset(center.x - clearCenterRadius, center.y), outlineWidth, StrokeCap.Round)
    drawLine(outlineColor, Offset(center.x + clearCenterRadius, center.y), Offset(center.x + crossArmLength, center.y), outlineWidth, StrokeCap.Round)
    drawLine(outlineColor, Offset(center.x, center.y - crossArmLength), Offset(center.x, center.y - clearCenterRadius), outlineWidth, StrokeCap.Round)
    drawLine(outlineColor, Offset(center.x, center.y + clearCenterRadius), Offset(center.x, center.y + crossArmLength), outlineWidth, StrokeCap.Round)

    drawLine(activeColor, Offset(center.x - crossArmLength, center.y), Offset(center.x - clearCenterRadius, center.y), strokeWidth, StrokeCap.Round)
    drawLine(activeColor, Offset(center.x + clearCenterRadius, center.y), Offset(center.x + crossArmLength, center.y), strokeWidth, StrokeCap.Round)
    drawLine(activeColor, Offset(center.x, center.y - crossArmLength), Offset(center.x, center.y - clearCenterRadius), strokeWidth, StrokeCap.Round)
    drawLine(activeColor, Offset(center.x, center.y + clearCenterRadius), Offset(center.x, center.y + crossArmLength), strokeWidth, StrokeCap.Round)

    val nativePaint = android.graphics.Paint().apply {
        textSize = 10.dp.toPx()
        isAntiAlias = true
        typeface = android.graphics.Typeface.MONOSPACE
        this.color = android.graphics.Color.WHITE
        textAlign = android.graphics.Paint.Align.CENTER
    }

    val textW = nativePaint.measureText(label)
    val textH = 10.dp.toPx()
    val badgeTop = center.y + ringRadius + 4.dp.toPx()
    val badgeRect = androidx.compose.ui.geometry.Rect(
        left = center.x - textW / 2f - 4.dp.toPx(),
        top = badgeTop,
        right = center.x + textW / 2f + 4.dp.toPx(),
        bottom = badgeTop + textH + 5.dp.toPx()
    )

    drawRoundRect(
        color = Color(0xDD0F172A),
        topLeft = badgeRect.topLeft,
        size = badgeRect.size,
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx())
    )

    drawContext.canvas.nativeCanvas.drawText(
        label,
        center.x,
        badgeTop + textH - 0.5.dp.toPx(),
        nativePaint
    )
}

private fun DrawScope.drawCarbonPeakMarker(
    topCenter: Offset,
    baselinePos: Offset,
    peak: Carbon13Peak,
    isSelected: Boolean,
    pulseFraction: Float
) {
    val outerRadius = 10.dp.toPx()
    // Distinct color palette per carbon type
    val pinColor = when (peak.carbonType) {
        CarbonType.QUATERNARY -> Color(0xFFE91E63) // Deep Pink
        CarbonType.METHINE -> Color(0xFF2E7D32)   // Green
        CarbonType.METHYLENE -> Color(0xFF0288D1) // Cyan-Blue
        CarbonType.METHYL -> Color(0xFFF57C00)    // Orange
        CarbonType.CARBONYL -> Color(0xFFD32F2F)  // Crimson Red
        CarbonType.AROMATIC_OLEFINIC -> Color(0xFF7B1FA2) // Purple
        CarbonType.UNASSIGNED -> Color(0xFF455A64) // Blue Grey
    }

    val activeColor = if (isSelected) Color(0xFFFFB300) else pinColor

    // Dashed line to baseline
    val lineStart = Offset(topCenter.x, topCenter.y + outerRadius + 2.dp.toPx())
    drawLine(
        color = if (isSelected) Color(0xFFFFB300) else activeColor.copy(alpha = 0.75f),
        start = lineStart,
        end = baselinePos,
        strokeWidth = if (isSelected) 2.dp.toPx() else 1.25.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
    )

    // Downward pip
    val pipPath = Path().apply {
        moveTo(topCenter.x - 3.dp.toPx(), topCenter.y + outerRadius)
        lineTo(topCenter.x + 3.dp.toPx(), topCenter.y + outerRadius)
        lineTo(topCenter.x, topCenter.y + outerRadius + 3.5.dp.toPx())
        close()
    }
    drawPath(path = pipPath, color = activeColor)

    // Pulsing halo when selected
    if (isSelected) {
        val pulseWaveRadius = outerRadius + 3.dp.toPx() + (8.dp.toPx() * pulseFraction)
        val pulseAlpha = (0.75f * (1f - pulseFraction)).coerceIn(0f, 1f)
        drawCircle(
            color = Color(0xFF00E5FF).copy(alpha = pulseAlpha),
            radius = pulseWaveRadius,
            center = topCenter,
            style = Stroke(width = 1.5.dp.toPx())
        )
        drawCircle(
            color = Color(0xFFFFB300),
            radius = outerRadius + 2.5.dp.toPx(),
            center = topCenter,
            style = Stroke(width = 2.dp.toPx())
        )
    }

    // Outer white rim
    drawCircle(
        color = Color.White,
        radius = outerRadius + 1.5.dp.toPx(),
        center = topCenter
    )

    // Main circular handle body (24.dp touch zone around it)
    drawCircle(
        color = activeColor,
        radius = outerRadius,
        center = topCenter
    )

    // Inner center dot
    drawCircle(
        color = Color.White,
        radius = 3.dp.toPx(),
        center = topCenter
    )

    // Visual Feedback: Display shift with 1 decimal place and assigned carbon type
    // e.g. "δ 24.8 (CH₃)" or "175.2 ppm (C=O)" or "δ 128.4"
    val labelText = if (peak.carbonType != CarbonType.UNASSIGNED) {
        "δ ${String.format("%.1f", peak.ppm)} (${peak.carbonType.code})"
    } else {
        "δ ${String.format("%.1f", peak.ppm)}"
    }

    val textPaint = android.graphics.Paint().apply {
        textSize = 10.5.dp.toPx()
        isAntiAlias = true
        typeface = android.graphics.Typeface.DEFAULT_BOLD
        this.color = if (isSelected) android.graphics.Color.YELLOW else android.graphics.Color.WHITE
        textAlign = android.graphics.Paint.Align.CENTER
    }

    val textW = textPaint.measureText(labelText)
    val textH = 10.5.dp.toPx()

    val badgeTop = topCenter.y + outerRadius + 6.dp.toPx()
    val badgeWidth = textW + 8.dp.toPx()
    val badgeHeight = textH + 5.dp.toPx()

    val badgeLeft = topCenter.x - badgeWidth / 2f
    val badgeRect = androidx.compose.ui.geometry.Rect(
        left = badgeLeft,
        top = badgeTop,
        right = badgeLeft + badgeWidth,
        bottom = badgeTop + badgeHeight
    )

    drawRoundRect(
        color = Color(0xEB0F172A),
        topLeft = badgeRect.topLeft,
        size = badgeRect.size,
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx())
    )

    if (isSelected) {
        drawRoundRect(
            color = Color(0xFFFFB300),
            topLeft = badgeRect.topLeft,
            size = badgeRect.size,
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx()),
            style = Stroke(width = 1.dp.toPx())
        )
    }

    drawContext.canvas.nativeCanvas.drawText(
        labelText,
        topCenter.x,
        badgeTop + textH - 0.5.dp.toPx(),
        textPaint
    )
}
