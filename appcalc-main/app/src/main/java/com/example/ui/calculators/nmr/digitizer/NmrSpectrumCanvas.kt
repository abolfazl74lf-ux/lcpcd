package com.example.ui.calculators.nmr.digitizer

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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.data.ir.NormalizedPoint
import com.example.ui.calculators.nmr.Multiplicity
import com.example.ui.calculators.nmr.NmrCalibrationAxis
import com.example.ui.calculators.nmr.NmrCalibrationPinType
import com.example.ui.calculators.nmr.NmrPeak
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * High-Precision Interactive 1H-NMR Spectrum Canvas.
 *
 * Implements decoupled touch interaction:
 * - Dragging & Selection is exclusively restricted to the circular top handle (radius: 24.dp).
 * - Tapping anywhere else on the chart canvas drops a new 1H-NMR peak pin.
 * - Displays chemical shift (ppm) and multiplicity (e.g. `δ 1.25 (t)`) with high-contrast pills.
 * - Displays calibration reticles for downfield/upfield anchors and optional split point.
 */
@Composable
fun NmrSpectrumCanvas(
    calibration: NmrCalibrationAxis,
    peaks: List<NmrPeak>,
    onCalibrationChanged: (NmrCalibrationAxis) -> Unit,
    onPeakAdded: (NormalizedPoint) -> Unit,
    onPeakMoved: (String, Float) -> Unit,
    onPeakSelected: (String) -> Unit,
    onPeakDeleted: (String) -> Unit,
    modifier: Modifier = Modifier,
    bitmap: Bitmap? = null,
    selectedPeakId: String? = null,
    selectedCalibrationPin: NmrCalibrationPinType? = null,
    onCalibrationPinSelected: ((NmrCalibrationPinType) -> Unit)? = null,
    onEditCalibrationPin: ((NmrCalibrationPinType) -> Unit)? = null
) {
    // Pulsing animation for selected marker handles
    val infiniteTransition = rememberInfiniteTransition(label = "nmr_pin_pulse")
    val pulseFraction by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_fraction"
    )

    // Touch interaction tracking state
    var activeTouchTarget by remember { mutableStateOf<TouchTarget?>(null) }
    var hasMovedDuringTouch by remember { mutableStateOf(false) }

    val handleHitRadiusPx = 24.dp // 24.dp hit radius for circular pin handles

    Box(
        modifier = modifier
            .testTag("nmr_spectrum_canvas")
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .pointerInput(calibration, peaks) {
                val hitRadiusPx = handleHitRadiusPx.toPx()

                awaitEachGesture {
                    val down: PointerInputChange = awaitFirstDown(requireUnconsumed = false)
                    hasMovedDuringTouch = false

                    val canvasWidth = size.width.toFloat()
                    val canvasHeight = size.height.toFloat()
                    val touchPos = down.position

                    // 1. Check calibration reticle anchors (bottom baseline)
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
                        hitCalStart -> TouchTarget.CalibrationPin(NmrCalibrationPinType.START)
                        hitCalEnd -> TouchTarget.CalibrationPin(NmrCalibrationPinType.END)
                        hitCalMid -> TouchTarget.CalibrationPin(NmrCalibrationPinType.MID)
                        else -> null
                    }

                    // 2. Check peak circular top handles (strictly at top of canvas: y = 26.dp)
                    val topHandleY = 26.dp.toPx()
                    var hitPeak: NmrPeak? = null
                    for (peak in peaks.asReversed()) {
                        val pinX = peak.normalizedX * canvasWidth
                        val dist = hypot(touchPos.x - pinX, touchPos.y - topHandleY)
                        if (dist <= hitRadiusPx) {
                            hitPeak = peak
                            break
                        }
                    }

                    // Assign active touch target
                    activeTouchTarget = when {
                        calTarget != null -> calTarget
                        hitPeak != null -> TouchTarget.PeakPin(hitPeak.id)
                        else -> TouchTarget.CanvasBackground
                    }

                    // Consume the down event if a handle was hit to prevent parent dragging
                    if (activeTouchTarget !is TouchTarget.CanvasBackground) {
                        down.consume()
                    }

                    // Track drag movements
                    var pointerMoved = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break

                        if (change.isConsumed) break

                        if (!change.pressed) {
                            // Touch released / up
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
                                        NmrCalibrationPinType.START -> {
                                            val maxLim = (calibration.midAnchor?.normalizedX ?: calibration.endAnchor.normalizedX) - 0.01f
                                            calibration.copy(
                                                startAnchor = calibration.startAnchor.copy(
                                                    normalizedX = newNormalizedX.coerceIn(0.001f, maxLim)
                                                )
                                            )
                                        }
                                        NmrCalibrationPinType.END -> {
                                            val minLim = (calibration.midAnchor?.normalizedX ?: calibration.startAnchor.normalizedX) + 0.01f
                                            calibration.copy(
                                                endAnchor = calibration.endAnchor.copy(
                                                    normalizedX = newNormalizedX.coerceIn(minLim, 0.999f)
                                                )
                                            )
                                        }
                                        NmrCalibrationPinType.MID -> {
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
                                    // No dragging on canvas background
                                }
                            }
                        }
                    }

                    // Handle tap / release events if pointer did not drag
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
                                // Tap-to-add peak pin anywhere on the chart canvas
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
                // Draw clean placeholder grid
                drawNmrPlaceholderGrid(canvasWidth, canvasHeight, baselineY)
            }

            // 2. Draw Calibration Baseline & Anchors
            drawNmrCalibrationAxis(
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

                drawNmrPeakMarker(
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
    data class CalibrationPin(val type: NmrCalibrationPinType) : TouchTarget()
    data class PeakPin(val id: String) : TouchTarget()
    data object CanvasBackground : TouchTarget()
}

// --- Canvas Drawing Routines ---

private fun DrawScope.drawNmrPlaceholderGrid(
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

private fun DrawScope.drawNmrCalibrationAxis(
    calibration: NmrCalibrationAxis,
    canvasWidth: Float,
    canvasHeight: Float,
    baselineY: Float,
    selectedCalibrationPin: NmrCalibrationPinType?,
    pulseFraction: Float
) {
    val startX = calibration.startAnchor.normalizedX * canvasWidth
    val endX = calibration.endAnchor.normalizedX * canvasWidth
    val midAnchor = calibration.midAnchor

    // Draw baseline ruler
    drawLine(
        color = Color(0xFFFF9800).copy(alpha = 0.85f),
        start = Offset(startX, baselineY),
        end = Offset(endX, baselineY),
        strokeWidth = 2.5.dp.toPx()
    )

    // Left Anchor Reticle (High ppm downfield, e.g. 12.0 ppm)
    drawCalibrationReticle(
        center = Offset(startX, baselineY),
        color = Color(0xFFFF9800),
        label = "${String.format("%.1f", calibration.startAnchor.ppm)} ppm",
        isSelected = selectedCalibrationPin == NmrCalibrationPinType.START,
        pulseFraction = pulseFraction
    )

    // Right Anchor Reticle (0.0 ppm TMS reference)
    drawCalibrationReticle(
        center = Offset(endX, baselineY),
        color = Color(0xFFFF9800),
        label = "${String.format("%.1f", calibration.endAnchor.ppm)} ppm",
        isSelected = selectedCalibrationPin == NmrCalibrationPinType.END,
        pulseFraction = pulseFraction
    )

    // Split Anchor Reticle (if 3-point active)
    if (midAnchor != null) {
        val midX = midAnchor.normalizedX * canvasWidth
        drawCalibrationReticle(
            center = Offset(midX, baselineY),
            color = Color(0xFF9C27B0),
            label = "${String.format("%.1f", midAnchor.ppm)} ppm",
            isSelected = selectedCalibrationPin == NmrCalibrationPinType.MID,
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

    // Pulse halo when selected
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

    // Shadow backing ring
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

    // Crosshair arms
    val outlineColor = Color.Black.copy(alpha = 0.40f)
    drawLine(outlineColor, Offset(center.x - crossArmLength, center.y), Offset(center.x - clearCenterRadius, center.y), outlineWidth, StrokeCap.Round)
    drawLine(outlineColor, Offset(center.x + clearCenterRadius, center.y), Offset(center.x + crossArmLength, center.y), outlineWidth, StrokeCap.Round)
    drawLine(outlineColor, Offset(center.x, center.y - crossArmLength), Offset(center.x, center.y - clearCenterRadius), outlineWidth, StrokeCap.Round)
    drawLine(outlineColor, Offset(center.x, center.y + clearCenterRadius), Offset(center.x, center.y + crossArmLength), outlineWidth, StrokeCap.Round)

    drawLine(activeColor, Offset(center.x - crossArmLength, center.y), Offset(center.x - clearCenterRadius, center.y), strokeWidth, StrokeCap.Round)
    drawLine(activeColor, Offset(center.x + clearCenterRadius, center.y), Offset(center.x + crossArmLength, center.y), strokeWidth, StrokeCap.Round)
    drawLine(activeColor, Offset(center.x, center.y - crossArmLength), Offset(center.x, center.y - clearCenterRadius), strokeWidth, StrokeCap.Round)
    drawLine(activeColor, Offset(center.x, center.y + clearCenterRadius), Offset(center.x, center.y + crossArmLength), strokeWidth, StrokeCap.Round)

    // Label Badge below reticle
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
        color = Color(0xDD1E293B),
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

private fun DrawScope.drawNmrPeakMarker(
    topCenter: Offset,
    baselinePos: Offset,
    peak: NmrPeak,
    isSelected: Boolean,
    pulseFraction: Float
) {
    val outerRadius = 10.dp.toPx()
    val color = if (isSelected) Color(0xFFFFB300) else Color(0xFF6750A4) // Amber if selected, vibrant purple otherwise

    // Dashed vertical line to baseline
    val lineStart = Offset(topCenter.x, topCenter.y + outerRadius + 2.dp.toPx())
    drawLine(
        color = if (isSelected) Color(0xFFFFB300) else color.copy(alpha = 0.75f),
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
    drawPath(path = pipPath, color = color)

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

    // Main circular handle body
    drawCircle(
        color = color,
        radius = outerRadius,
        center = topCenter
    )

    // Inner bright center pip
    drawCircle(
        color = Color.White,
        radius = 3.dp.toPx(),
        center = topCenter
    )

    // Multiplicity & Shift Label Tag: e.g. "δ 1.25 (t)"
    val labelText = "δ ${String.format("%.2f", peak.ppm)} (${peak.multiplicity.code})"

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

    // Pill background
    drawRoundRect(
        color = Color(0xEB1E293B),
        topLeft = badgeRect.topLeft,
        size = badgeRect.size,
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx())
    )

    // Accent outline if selected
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
