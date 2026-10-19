package com.example.ui.calculators.ir.digitizer

import android.graphics.Bitmap
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material3.ElevatedAssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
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
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ir.CalibrationAnchor
import com.example.data.ir.CalibrationPinType
import com.example.data.ir.IrCalibrationAxis
import com.example.data.ir.IrCalibrationEngine
import com.example.data.ir.IrMarker
import com.example.data.ir.NormalizedPoint
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private enum class DragTarget {
    NONE,
    PAN_CANVAS,
    BASELINE,
    START_ANCHOR,
    END_ANCHOR,
    MID_ANCHOR,
    MARKER
}

/**
 * Interactive, high-precision Zoom/Pan Canvas for IR Spectrum Digitization and Peak Analysis.
 *
 * Provides:
 * - Dual-finger pinch-to-zoom and pan, locking coordinates to the image content.
 * - Draggable horizontal baseline guide at [IrCalibrationAxis.axisY].
 * - Left/Right/Middle calibration anchor thumbs with reference cm⁻¹ tags, micro-tuning selection, and tap-to-edit.
 * - Compact top-mounted peak indicator handles with vertical dashed lines and pulse animations.
 * - Off-axis drag-to-delete threshold or dedicated delete action.
 */
@Composable
fun IrSpectrumCanvas(
    calibration: IrCalibrationAxis,
    markers: List<IrMarker>,
    onCalibrationChanged: (IrCalibrationAxis) -> Unit,
    onMarkerAdded: (NormalizedPoint) -> Unit,
    onMarkerMoved: (markerId: String, newNormalizedX: Float) -> Unit,
    onMarkerSelected: (markerId: String) -> Unit,
    onMarkerDeleted: (markerId: String) -> Unit,
    modifier: Modifier = Modifier,
    bitmap: Bitmap? = null,
    selectedPeakId: String? = null,
    selectedCalibrationPin: CalibrationPinType? = null,
    onCalibrationPinSelected: ((CalibrationPinType) -> Unit)? = null,
    onEditCalibrationPin: ((CalibrationPinType) -> Unit)? = null
) {
    val density = LocalDensity.current
    // Hit-test tolerance ~24.dp for tactile finger selection (48dp touch target diameter)
    val hitRadiusPx = with(density) { 24.dp.toPx() }
    // Vertical offset (approx. 30.dp above the finger touch position)
    val touchVerticalOffsetPx = with(density) { 30.dp.toPx() }
    val offAxisDeleteThresholdPx = with(density) { 80.dp.toPx() }

    // Pulse animation for active selected pin
    val infiniteTransition = rememberInfiniteTransition(label = "active_peak_pulse")
    val pulseFraction by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_fraction"
    )

    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    var activeDragTarget by remember { mutableStateOf(DragTarget.NONE) }
    var activeMarkerId by remember { mutableStateOf<String?>(null) }
    var isDraggingMarkerOffAxis by remember { mutableStateOf(false) }
    var currentTouchScreenPos by remember { mutableStateOf<Offset?>(null) }

    // Colors
    val baselineColor = MaterialTheme.colorScheme.primary
    val anchorColor = Color(0xFFFF9800) // Amber / Orange
    val markerColor = Color(0xFF00E5FF) // Electric Cyan
    val selectedMarkerColor = Color(0xFFFF4081) // Neon Pink / Rose
    val deleteAlertColor = MaterialTheme.colorScheme.error

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .testTag("ir_spectrum_canvas_container")
    ) {
        val canvasWidth = constraints.maxWidth.toFloat()
        val canvasHeight = constraints.maxHeight.toFloat()

        // Calculate aspect-fitted base image rectangle inside canvas
        val (baseLeft, baseTop, baseWidth, baseHeight) = remember(
            bitmap, canvasWidth, canvasHeight
        ) {
            if (bitmap != null && bitmap.width > 0 && bitmap.height > 0) {
                val scale = min(canvasWidth / bitmap.width, canvasHeight / bitmap.height)
                val bw = bitmap.width * scale
                val bh = bitmap.height * scale
                val bl = (canvasWidth - bw) / 2f
                val bt = (canvasHeight - bh) / 2f
                floatArrayOf(bl, bt, bw, bh)
            } else {
                // Default 16:9 canvas frame
                val defaultAspect = 16f / 9f
                val scale = min(canvasWidth, canvasHeight * defaultAspect)
                val bw = scale
                val bh = scale / defaultAspect
                val bl = (canvasWidth - bw) / 2f
                val bt = (canvasHeight - bh) / 2f
                floatArrayOf(bl, bt, bw, bh)
            }
        }

        val canvasCenter = Offset(canvasWidth / 2f, canvasHeight / 2f)

        // Helper: Convert normalized content coordinates (u, v) -> Screen canvas (x, y)
        fun normalizedToScreen(u: Float, v: Float): Offset {
            val contentX = baseLeft + u * baseWidth
            val contentY = baseTop + v * baseHeight
            val screenX = canvasCenter.x + (contentX - canvasCenter.x) * zoomScale + panOffset.x
            val screenY = canvasCenter.y + (contentY - canvasCenter.y) * zoomScale + panOffset.y
            return Offset(screenX, screenY)
        }

        // Helper: Convert Screen canvas (x, y) -> normalized content coordinates (u, v)
        fun screenToNormalized(screenX: Float, screenY: Float): NormalizedPoint {
            val contentX = canvasCenter.x + (screenX - canvasCenter.x - panOffset.x) / zoomScale
            val contentY = canvasCenter.y + (screenY - canvasCenter.y - panOffset.y) / zoomScale
            val u = ((contentX - baseLeft) / baseWidth).coerceIn(0f, 1f)
            val v = ((contentY - baseTop) / baseHeight).coerceIn(0f, 1f)
            return NormalizedPoint(u, v)
        }

        // Canvas with custom gesture handler
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("ir_spectrum_canvas")
                .pointerInput(calibration, markers, selectedPeakId, selectedCalibrationPin, zoomScale, panOffset) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var isMultiTouch = false
                        var touchStartPoint = down.position
                        var initialDragOffset = down.position
                        var hasMoved = false

                        val downNorm = screenToNormalized(down.position.x, down.position.y)
                        val baselineScreenY = normalizedToScreen(0.5f, calibration.axisY).y

                        // Screen positions of anchors
                        val startPos = normalizedToScreen(calibration.startAnchor.normalizedX, calibration.axisY)
                        val endPos = normalizedToScreen(calibration.endAnchor.normalizedX, calibration.axisY)
                        val midPos = calibration.midAnchor?.let {
                            normalizedToScreen(it.normalizedX, calibration.axisY)
                        }

                        // 1. Check hit ONLY against the top circular pin heads/handles (radius ~24.dp)
                        // Restrict touch hitbox strictly to the top handle and NOT along the vertical dashed line or baseline
                        val hitMarker = markers.firstOrNull { marker ->
                            val markerScreenX = normalizedToScreen(marker.normalizedX, 0f).x
                            val topY = max(normalizedToScreen(marker.normalizedX, 0f).y + 7.dp.toPx(), 14.dp.toPx())
                            val topCenter = Offset(markerScreenX, topY)

                            // Direct circular distance check to top pin head
                            val distTop = (topCenter - down.position).getDistance()
                            distTop <= hitRadiusPx
                        }

                        val inMidAnchor = midPos != null && ((midPos - down.position).getDistance() <= hitRadiusPx ||
                                (abs(down.position.x - midPos.x) <= 32.dp.toPx() && down.position.y in (midPos.y - 12.dp.toPx())..(midPos.y + 44.dp.toPx())))
                        val inStartAnchor = (startPos - down.position).getDistance() <= hitRadiusPx ||
                                (abs(down.position.x - startPos.x) <= 32.dp.toPx() && down.position.y in (startPos.y - 12.dp.toPx())..(startPos.y + 44.dp.toPx()))
                        val inEndAnchor = (endPos - down.position).getDistance() <= hitRadiusPx ||
                                (abs(down.position.x - endPos.x) <= 32.dp.toPx() && down.position.y in (endPos.y - 12.dp.toPx())..(endPos.y + 44.dp.toPx()))

                        if (hitMarker != null) {
                            activeDragTarget = DragTarget.MARKER
                            activeMarkerId = hitMarker.id
                            onMarkerSelected(hitMarker.id)
                        } else if (inMidAnchor) {
                            activeDragTarget = DragTarget.MID_ANCHOR
                            onCalibrationPinSelected?.invoke(CalibrationPinType.MID)
                        } else if (inStartAnchor) {
                            activeDragTarget = DragTarget.START_ANCHOR
                            onCalibrationPinSelected?.invoke(CalibrationPinType.START)
                        } else if (inEndAnchor) {
                            activeDragTarget = DragTarget.END_ANCHOR
                            onCalibrationPinSelected?.invoke(CalibrationPinType.END)
                        } else if (abs(down.position.y - baselineScreenY) <= hitRadiusPx) {
                            activeDragTarget = DragTarget.BASELINE
                        } else {
                            activeDragTarget = DragTarget.PAN_CANVAS
                        }

                        do {
                            val event = awaitPointerEvent()
                            val pointers = event.changes

                            if (pointers.size >= 2) {
                                isMultiTouch = true
                                activeDragTarget = DragTarget.NONE
                                activeMarkerId = null
                                currentTouchScreenPos = null

                                val zoomChange = event.calculateZoom()
                                val panChange = event.calculatePan()

                                val newScale = (zoomScale * zoomChange).coerceIn(1f, 8f)
                                val newPan = panOffset + panChange
                                zoomScale = newScale
                                panOffset = newPan

                                pointers.forEach { it.consume() }
                            } else if (!isMultiTouch && pointers.isNotEmpty()) {
                                val pointer = pointers.first()
                                if (pointer.pressed) {
                                    val delta = pointer.position - touchStartPoint
                                    if (delta.getDistance() > 6f) {
                                        hasMoved = true
                                    }

                                    val currNorm = screenToNormalized(pointer.position.x, pointer.position.y)

                                    when (activeDragTarget) {
                                        DragTarget.START_ANCHOR -> {
                                            pointer.consume()
                                            val newCalibration = calibration.copy(
                                                startAnchor = calibration.startAnchor.copy(
                                                    normalizedX = currNorm.x
                                                )
                                            )
                                            onCalibrationChanged(newCalibration)
                                        }
                                        DragTarget.END_ANCHOR -> {
                                            pointer.consume()
                                            val newCalibration = calibration.copy(
                                                endAnchor = calibration.endAnchor.copy(
                                                    normalizedX = currNorm.x
                                                )
                                            )
                                            onCalibrationChanged(newCalibration)
                                        }
                                        DragTarget.MID_ANCHOR -> {
                                            pointer.consume()
                                            calibration.midAnchor?.let { mid ->
                                                val newCalibration = calibration.copy(
                                                    midAnchor = mid.copy(normalizedX = currNorm.x)
                                                )
                                                onCalibrationChanged(newCalibration)
                                            }
                                        }
                                        DragTarget.BASELINE -> {
                                            pointer.consume()
                                            val newY = currNorm.y.coerceIn(0.1f, 0.98f)
                                            onCalibrationChanged(calibration.copy(axisY = newY))
                                        }
                                        DragTarget.MARKER -> {
                                            pointer.consume()
                                            activeMarkerId?.let { markerId ->
                                                val targetScreenX = pointer.position.x
                                                currentTouchScreenPos = pointer.position

                                                val currNormWithOffset = screenToNormalized(targetScreenX, pointer.position.y)
                                                val markerScreenX = targetScreenX
                                                val topScreenY = max(normalizedToScreen(currNormWithOffset.x, 0f).y + 7.dp.toPx(), 14.dp.toPx())
                                                val markerBaselineScreenY = normalizedToScreen(currNormWithOffset.x, calibration.axisY).y
                                                val isOutsideY = pointer.position.y < (topScreenY - offAxisDeleteThresholdPx) ||
                                                        pointer.position.y > (markerBaselineScreenY + offAxisDeleteThresholdPx * 1.5f)
                                                isDraggingMarkerOffAxis = isOutsideY

                                                onMarkerMoved(markerId, currNormWithOffset.x)
                                            }
                                        }
                                        DragTarget.PAN_CANVAS -> {
                                            if (zoomScale > 1.05f) {
                                                val panChange = pointer.positionChange()
                                                panOffset += panChange
                                                pointer.consume()
                                            }
                                        }
                                        DragTarget.NONE -> Unit
                                    }
                                }
                            }
                        } while (pointers.any { it.pressed })

                        // Gesture finished: Tap vs Drag release
                        if (!isMultiTouch && !hasMoved) {
                            // Tap handling
                            if (activeDragTarget == DragTarget.START_ANCHOR) {
                                onCalibrationPinSelected?.invoke(CalibrationPinType.START)
                                onEditCalibrationPin?.invoke(CalibrationPinType.START)
                            } else if (activeDragTarget == DragTarget.END_ANCHOR) {
                                onCalibrationPinSelected?.invoke(CalibrationPinType.END)
                                onEditCalibrationPin?.invoke(CalibrationPinType.END)
                            } else if (activeDragTarget == DragTarget.MID_ANCHOR) {
                                onCalibrationPinSelected?.invoke(CalibrationPinType.MID)
                                onEditCalibrationPin?.invoke(CalibrationPinType.MID)
                            } else if (activeDragTarget == DragTarget.BASELINE || activeDragTarget == DragTarget.PAN_CANVAS) {
                                // Tapping anywhere on the spectrum canvas viewport (outside top circular handles and calibration anchors)
                                // drops a new peak pin at that exact X-position (wavenumber)
                                onMarkerAdded(NormalizedPoint(downNorm.x.coerceIn(0f, 1f), calibration.axisY))
                            }
                        } else if (activeDragTarget == DragTarget.MARKER && isDraggingMarkerOffAxis) {
                            // Dragged off-axis deletes marker
                            activeMarkerId?.let { onMarkerDeleted(it) }
                        }

                        // Reset drag states
                        activeDragTarget = DragTarget.NONE
                        activeMarkerId = null
                        isDraggingMarkerOffAxis = false
                        currentTouchScreenPos = null
                    }
                }
        ) {
            // 1. Draw Background Image or Placeholder Grid
            if (bitmap != null) {
                val imageBitmap = bitmap.asImageBitmap()
                val dstTopLeft = normalizedToScreen(0f, 0f)
                val dstBottomRight = normalizedToScreen(1f, 1f)
                val dstSize = Size(dstBottomRight.x - dstTopLeft.x, dstBottomRight.y - dstTopLeft.y)

                drawImage(
                    image = imageBitmap,
                    dstOffset = androidx.compose.ui.unit.IntOffset(dstTopLeft.x.roundToInt(), dstTopLeft.y.roundToInt()),
                    dstSize = androidx.compose.ui.unit.IntSize(dstSize.width.roundToInt(), dstSize.height.roundToInt())
                )
            } else {
                drawDefaultSpectroscopyGrid(
                    topLeft = normalizedToScreen(0f, 0f),
                    size = Size(
                        normalizedToScreen(1f, 1f).x - normalizedToScreen(0f, 0f).x,
                        normalizedToScreen(1f, 1f).y - normalizedToScreen(0f, 0f).y
                    )
                )
            }

            // 2. Draw Horizontal Baseline Guide
            val baselineStartScreen = normalizedToScreen(0f, calibration.axisY)
            val baselineEndScreen = normalizedToScreen(1f, calibration.axisY)

            // Semi-transparent background guide strip
            drawRect(
                color = baselineColor.copy(alpha = 0.12f),
                topLeft = Offset(baselineStartScreen.x, baselineStartScreen.y - 12f),
                size = Size(baselineEndScreen.x - baselineStartScreen.x, 24f)
            )

            // Crisp baseline line
            drawLine(
                color = baselineColor,
                start = baselineStartScreen,
                end = baselineEndScreen,
                strokeWidth = 3.dp.toPx()
            )

            // Segment line between anchors
            val startAnchorScreen = normalizedToScreen(calibration.startAnchor.normalizedX, calibration.axisY)
            val endAnchorScreen = normalizedToScreen(calibration.endAnchor.normalizedX, calibration.axisY)
            drawLine(
                color = anchorColor,
                start = startAnchorScreen,
                end = endAnchorScreen,
                strokeWidth = 4.dp.toPx()
            )

            // 3. Draw Calibration Anchors (Semi-Transparent Reticles & Floating Badges)
            drawCalibrationReticle(
                center = startAnchorScreen,
                color = anchorColor,
                label = "${calibration.startAnchor.wavenumber.roundToInt()} cm⁻¹",
                isSelected = selectedCalibrationPin == CalibrationPinType.START,
                pulseFraction = pulseFraction
            )

            drawCalibrationReticle(
                center = endAnchorScreen,
                color = anchorColor,
                label = "${calibration.endAnchor.wavenumber.roundToInt()} cm⁻¹",
                isSelected = selectedCalibrationPin == CalibrationPinType.END,
                pulseFraction = pulseFraction
            )

            calibration.midAnchor?.let { mid ->
                val midAnchorScreen = normalizedToScreen(mid.normalizedX, calibration.axisY)
                drawCalibrationReticle(
                    center = midAnchorScreen,
                    color = Color(0xFF9C27B0), // Purple for split
                    label = "${mid.wavenumber.roundToInt()} cm⁻¹ (Split)",
                    isSelected = selectedCalibrationPin == CalibrationPinType.MID,
                    pulseFraction = pulseFraction
                )
            }

            // 4. Draw Compact Top-Mounted Peak Indicators (Handles, Vertical Dashed Lines & Badges)
            markers.forEach { marker ->
                val topScreenPos = normalizedToScreen(marker.normalizedX, 0f)
                val topMarkerY = max(topScreenPos.y + 7.dp.toPx(), 14.dp.toPx())
                val topMarkerCenter = Offset(topScreenPos.x, topMarkerY)
                val baselineScreenPos = normalizedToScreen(marker.normalizedX, calibration.axisY)

                val isMarkerSelected = marker.id == selectedPeakId || marker.isSelected
                val isCurrentDraggingOffAxis = (marker.id == activeMarkerId) && isDraggingMarkerOffAxis
                val currentColor = when {
                    isCurrentDraggingOffAxis -> deleteAlertColor
                    isMarkerSelected -> selectedMarkerColor
                    else -> markerColor
                }

                drawTopMountedPeakMarker(
                    topCenter = topMarkerCenter,
                    baselinePos = baselineScreenPos,
                    color = currentColor,
                    isSelected = isMarkerSelected,
                    wavenumber = marker.wavenumber,
                    isDeleting = isCurrentDraggingOffAxis,
                    pulseFraction = pulseFraction
                )
            }
        }

        // Reset Zoom button if zoomed (clean, unobtrusive overlay only visible when viewport is magnified)
        if (zoomScale > 1.05f) {
            ElevatedAssistChip(
                onClick = {
                    zoomScale = 1f
                    panOffset = Offset.Zero
                },
                label = { Text("Reset Zoom (${(zoomScale * 100).roundToInt()}%)") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.FitScreen,
                        contentDescription = "Reset Zoom",
                        modifier = Modifier.size(16.dp)
                    )
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
            )
        }
    }
}

// --- Canvas Drawing Subroutines ---

/**
 * Draws a high-precision Reticle/Crosshair calibration handle:
 * - A thin crosshair (+) centered exactly at the calibration anchor position (1.5dp stroke with subtle outline).
 * - A translucent outer ring (alpha = 0.35f, stroke-only, radius ~14dp) keeping chart ticks, baseline, and labels underneath 100% visible.
 * - The center pixel intersection of the crosshair is completely clear/unobstructed (3dp gap radius).
 * - Pulsing accent halo when selected and sleek floating label badge below.
 */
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

    // 1. Pulsing animation halo when selected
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

    // 2. Translucent outer ring (alpha = 0.35f, stroke-only, radius ~14dp)
    // Dark shadow backing ring for contrast on light/dark charts
    drawCircle(
        color = Color.Black.copy(alpha = 0.35f),
        radius = ringRadius,
        center = center,
        style = Stroke(width = outlineWidth)
    )
    val ringColor = if (isSelected) {
        if (color == Color(0xFF9C27B0)) Color(0xFFE040FB) else Color(0xFFFFB300)
    } else {
        color.copy(alpha = 0.35f)
    }
    drawCircle(
        color = ringColor,
        radius = ringRadius,
        center = center,
        style = Stroke(width = strokeWidth)
    )

    // 3. Thin crosshair (+) with clear unobstructed center
    val armColor = if (isSelected) {
        if (color == Color(0xFF9C27B0)) Color(0xFFE040FB) else Color(0xFFFFB300)
    } else {
        color
    }

    // Outline / shadow backing pass for the 4 crosshair arms
    val outlineColor = Color.Black.copy(alpha = 0.50f)
    // Left arm outline
    drawLine(
        color = outlineColor,
        start = Offset(center.x - crossArmLength, center.y),
        end = Offset(center.x - clearCenterRadius, center.y),
        strokeWidth = outlineWidth,
        cap = StrokeCap.Round
    )
    // Right arm outline
    drawLine(
        color = outlineColor,
        start = Offset(center.x + clearCenterRadius, center.y),
        end = Offset(center.x + crossArmLength, center.y),
        strokeWidth = outlineWidth,
        cap = StrokeCap.Round
    )
    // Top arm outline
    drawLine(
        color = outlineColor,
        start = Offset(center.x, center.y - crossArmLength),
        end = Offset(center.x, center.y - clearCenterRadius),
        strokeWidth = outlineWidth,
        cap = StrokeCap.Round
    )
    // Bottom arm outline
    drawLine(
        color = outlineColor,
        start = Offset(center.x, center.y + clearCenterRadius),
        end = Offset(center.x, center.y + crossArmLength),
        strokeWidth = outlineWidth,
        cap = StrokeCap.Round
    )

    // High-contrast foreground crosshair arms (1.5dp stroke)
    // Left arm
    drawLine(
        color = armColor,
        start = Offset(center.x - crossArmLength, center.y),
        end = Offset(center.x - clearCenterRadius, center.y),
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round
    )
    // Right arm
    drawLine(
        color = armColor,
        start = Offset(center.x + clearCenterRadius, center.y),
        end = Offset(center.x + crossArmLength, center.y),
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round
    )
    // Top arm
    drawLine(
        color = armColor,
        start = Offset(center.x, center.y - crossArmLength),
        end = Offset(center.x, center.y - clearCenterRadius),
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round
    )
    // Bottom arm
    drawLine(
        color = armColor,
        start = Offset(center.x, center.y + clearCenterRadius),
        end = Offset(center.x, center.y + crossArmLength),
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round
    )

    // 4. Floating Tag badge below the Reticle
    val textPaint = android.graphics.Paint().apply {
        this.color = android.graphics.Color.WHITE
        this.textSize = 26f
        this.isAntiAlias = true
        this.typeface = if (isSelected) android.graphics.Typeface.DEFAULT_BOLD else android.graphics.Typeface.DEFAULT
    }
    val textWidth = textPaint.measureText(label)
    val badgeWidth = textWidth + 20f
    val badgeHeight = 38f
    val badgeTop = center.y + ringRadius + 6.dp.toPx()
    val badgeLeft = center.x - (badgeWidth / 2f)

    val badgeBgColor = if (isSelected) Color(0xEE0F172A) else Color(0xDD212121)
    drawRoundRect(
        color = badgeBgColor,
        topLeft = Offset(badgeLeft, badgeTop),
        size = Size(badgeWidth, badgeHeight),
        cornerRadius = CornerRadius(10f, 10f)
    )

    val badgeBorderColor = if (isSelected) {
        if (color == Color(0xFF9C27B0)) Color(0xFFE040FB) else Color(0xFFFFB300)
    } else {
        color.copy(alpha = 0.5f)
    }
    drawRoundRect(
        color = badgeBorderColor,
        topLeft = Offset(badgeLeft, badgeTop),
        size = Size(badgeWidth, badgeHeight),
        cornerRadius = CornerRadius(10f, 10f),
        style = Stroke(width = 1.dp.toPx())
    )

    drawContext.canvas.nativeCanvas.drawText(
        label,
        badgeLeft + 10f,
        badgeTop + 26f,
        textPaint
    )
}

private fun DrawScope.drawTopMountedPeakMarker(
    topCenter: Offset,
    baselinePos: Offset,
    color: Color,
    isSelected: Boolean,
    wavenumber: Float,
    isDeleting: Boolean,
    pulseFraction: Float = 0f
) {
    // Outer diameter: 13-14.dp (outer radius = 6.5.dp)
    // Inner core diameter: 6.dp (radius = 3.dp)
    val outerRadius = 6.5.dp.toPx()
    val innerCoreRadius = 3.dp.toPx()

    // Subtle vertical dashed line running from the top marker down to the actual peak absorption valley
    val lineStart = Offset(topCenter.x, topCenter.y + outerRadius + 3.dp.toPx())
    val lineEnd = baselinePos

    drawLine(
        color = if (isSelected) Color(0xFFFFB300) else color.copy(alpha = 0.75f),
        start = lineStart,
        end = lineEnd,
        strokeWidth = if (isSelected) 2.dp.toPx() else 1.25.dp.toPx(),
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
    )

    // Downward pointer pip from top marker circle into the dashed line
    val pipPath = Path().apply {
        moveTo(topCenter.x - 3.dp.toPx(), topCenter.y + outerRadius)
        lineTo(topCenter.x + 3.dp.toPx(), topCenter.y + outerRadius)
        lineTo(topCenter.x, topCenter.y + outerRadius + 3.5.dp.toPx())
        close()
    }
    drawPath(path = pipPath, color = color)

    // When selected, apply the pulsing ring animation to the top-mounted marker
    if (isSelected) {
        val pulseWaveRadius = outerRadius + 3.dp.toPx() + (8.dp.toPx() * pulseFraction)
        val pulseAlpha = (0.75f * (1f - pulseFraction)).coerceIn(0f, 1f)
        drawCircle(
            color = Color(0xFF00E5FF).copy(alpha = pulseAlpha),
            radius = pulseWaveRadius,
            center = topCenter,
            style = Stroke(width = 1.5.dp.toPx())
        )
        // High-contrast accent ring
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

    // Colored marker circle body
    drawCircle(
        color = color,
        radius = outerRadius,
        center = topCenter
    )

    // 6dp inner core
    drawCircle(
        color = Color.White,
        radius = innerCoreRadius,
        center = topCenter
    )

    // Floating cm⁻¹ Badge positioned directly below top-mounted marker
    val label = if (isDeleting) "Delete" else "${wavenumber.roundToInt()} cm⁻¹"
    val textPaint = android.graphics.Paint().apply {
        this.color = android.graphics.Color.WHITE
        this.textSize = if (isSelected) 26f else 22f
        this.isAntiAlias = true
        this.typeface = if (isSelected) {
            android.graphics.Typeface.DEFAULT_BOLD
        } else {
            android.graphics.Typeface.DEFAULT
        }
    }

    val textWidth = textPaint.measureText(label)
    val badgeW = textWidth + 18f
    val badgeH = 36f
    val badgeX = topCenter.x - (badgeW / 2f)
    val badgeY = topCenter.y + outerRadius + 7.dp.toPx()

    val badgeBgColor = when {
        isDeleting -> Color(0xEEB71C1C)
        isSelected -> Color(0xEE0F172A)
        else -> Color(0xDD1E293B)
    }

    drawRoundRect(
        color = badgeBgColor,
        topLeft = Offset(badgeX, badgeY),
        size = Size(badgeW, badgeH),
        cornerRadius = CornerRadius(10f, 10f)
    )

    if (isSelected) {
        drawRoundRect(
            color = Color(0xFFFFB300),
            topLeft = Offset(badgeX, badgeY),
            size = Size(badgeW, badgeH),
            cornerRadius = CornerRadius(10f, 10f),
            style = Stroke(width = 1.5.dp.toPx())
        )
    }

    drawContext.canvas.nativeCanvas.drawText(
        label,
        badgeX + 9f,
        badgeY + 25f,
        textPaint
    )
}

private fun DrawScope.drawDefaultSpectroscopyGrid(
    topLeft: Offset,
    size: Size
) {
    // Elegant dark grid background for clean visual presentation
    drawRect(
        color = Color(0xFF0F172A),
        topLeft = topLeft,
        size = size
    )

    // Grid lines
    val gridColor = Color(0xFF1E293B)
    val numCols = 10
    val numRows = 6

    for (i in 0..numCols) {
        val x = topLeft.x + (size.width / numCols) * i
        drawLine(
            color = gridColor,
            start = Offset(x, topLeft.y),
            end = Offset(x, topLeft.y + size.height),
            strokeWidth = 1f
        )
    }

    for (j in 0..numRows) {
        val y = topLeft.y + (size.height / numRows) * j
        drawLine(
            color = gridColor,
            start = Offset(topLeft.x, y),
            end = Offset(topLeft.x + size.width, y),
            strokeWidth = 1f
        )
    }

    // Border
    drawRect(
        color = Color(0xFF334155),
        topLeft = topLeft,
        size = size,
        style = Stroke(width = 2f)
    )
}
