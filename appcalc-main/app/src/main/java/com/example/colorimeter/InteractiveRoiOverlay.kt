package com.example.colorimeter

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp

@Composable
fun InteractiveRoiOverlay(
    roi: RoiConfiguration,
    onRoiUpdated: (RoiConfiguration) -> Unit,
    modifier: Modifier = Modifier,
    bitmap: Bitmap? = null,
    contentScaleMode: ContentScaleMode = ContentScaleMode.CROP,
    zoomScale: Float = 1f,
    panOffset: Offset = Offset.Zero,
    currentColor: Color? = null,
    currentHex: String? = null
) {
    val currentRoi by rememberUpdatedState(roi)
    val onRoiUpdatedState by rememberUpdatedState(onRoiUpdated)

    // Smooth state variable tracking the reticle center Offset without recomposition loops
    var reticleOffset by remember { mutableStateOf(roi.center) }
    var isDragging by remember { mutableStateOf(false) }
    var containerSize by remember { mutableStateOf(Size.Zero) }

    // Synchronize external roi center changes only when not actively dragging
    LaunchedEffect(roi.center) {
        if (!isDragging) {
            reticleOffset = roi.center
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged {
                containerSize = Size(it.width.toFloat(), it.height.toFloat())
            }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                // 1. Separate Drag Gesture Detector: smooth accumulation of dragAmount and change.consume()
                .pointerInput(roi.shapeType) {
                    detectDragGestures(
                        onDragStart = {
                            isDragging = true
                        },
                        onDragEnd = {
                            isDragging = false
                            val current = currentRoi
                            if (current is RoiConfiguration.Freehand) {
                                onRoiUpdatedState(current.copy(isClosed = true))
                            }
                        },
                        onDragCancel = {
                            isDragging = false
                        }
                    ) { change, dragAmount ->
                        val width = size.width.toFloat()
                        val height = size.height.toFloat()
                        val buttonMargin = 88.dp.toPx()

                        // Do not consume if touch is inside the Pause/Resume FAB bounds
                        if (change.position.x >= (width - buttonMargin) && change.position.y >= (height - buttonMargin)) {
                            return@detectDragGestures
                        }

                        // CRITICAL: Consume the change so the gesture does not jump back and forth
                        change.consume()

                        if (width > 0 && height > 0) {
                            val cornerXLimit = ((width - buttonMargin) / width).coerceIn(0.70f, 0.88f)
                            val cornerYLimit = ((height - buttonMargin) / height).coerceIn(0.70f, 0.88f)

                            when (val current = currentRoi) {
                                is RoiConfiguration.Circle -> {
                                    val minDim = minOf(width, height)
                                    val rNormX = if (width > 0) (current.radius * minDim) / width else 0f
                                    val rNormY = if (height > 0) (current.radius * minDim) / height else 0f

                                    val minX = rNormX.coerceAtMost(0.49f)
                                    val maxX = (1f - rNormX).coerceAtLeast(minX)
                                    val minY = rNormY.coerceAtMost(0.49f)
                                    val maxY = (1f - rNormY).coerceAtLeast(minY)

                                    val rawX = (reticleOffset.x + dragAmount.x / width).coerceIn(minX, maxX)
                                    val rawY = (reticleOffset.y + dragAmount.y / height).coerceIn(minY, maxY)

                                    val (newX, newY) = if (rawX > cornerXLimit && rawY > cornerYLimit) {
                                        if ((rawX - cornerXLimit) < (rawY - cornerYLimit)) {
                                            Pair(cornerXLimit, rawY)
                                        } else {
                                            Pair(rawX, cornerYLimit)
                                        }
                                    } else {
                                        Pair(rawX, rawY)
                                    }

                                    val newCenter = Offset(newX, newY)
                                    reticleOffset = newCenter
                                    onRoiUpdatedState(current.copy(center = newCenter, radius = current.radius))
                                }
                                is RoiConfiguration.Rectangle -> {
                                    val halfW = (current.dimensions.width / 2f).coerceAtMost(0.49f)
                                    val halfH = (current.dimensions.height / 2f).coerceAtMost(0.49f)

                                    val minX = halfW
                                    val maxX = (1f - halfW).coerceAtLeast(minX)
                                    val minY = halfH
                                    val maxY = (1f - halfH).coerceAtLeast(minY)

                                    val rawX = (reticleOffset.x + dragAmount.x / width).coerceIn(minX, maxX)
                                    val rawY = (reticleOffset.y + dragAmount.y / height).coerceIn(minY, maxY)

                                    val (newX, newY) = if (rawX > cornerXLimit && rawY > cornerYLimit) {
                                        if ((rawX - cornerXLimit) < (rawY - cornerYLimit)) {
                                            Pair(cornerXLimit, rawY)
                                        } else {
                                            Pair(rawX, cornerYLimit)
                                        }
                                    } else {
                                        Pair(rawX, rawY)
                                    }

                                    val newCenter = Offset(newX, newY)
                                    reticleOffset = newCenter
                                    onRoiUpdatedState(current.copy(center = newCenter, dimensions = current.dimensions))
                                }
                                is RoiConfiguration.Freehand -> {
                                    if (!current.isClosed) {
                                        val currentPoints = current.pathPoints.toMutableList()
                                        val rawX = (change.position.x / width).coerceIn(0f, 1f)
                                        val rawY = (change.position.y / height).coerceIn(0f, 1f)
                                        val (newX, newY) = if (rawX > cornerXLimit && rawY > cornerYLimit) {
                                            if ((rawX - cornerXLimit) < (rawY - cornerYLimit)) {
                                                Pair(cornerXLimit, rawY)
                                            } else {
                                                Pair(rawX, cornerYLimit)
                                            }
                                        } else {
                                            Pair(rawX, rawY)
                                        }
                                        val newPt = Offset(newX, newY)
                                        currentPoints.add(newPt)
                                        reticleOffset = newPt
                                        onRoiUpdatedState(current.copy(pathPoints = currentPoints))
                                    } else {
                                        val dx = dragAmount.x / width
                                        val dy = dragAmount.y / height
                                        val rawX = (reticleOffset.x + dx).coerceIn(0.05f, 0.95f)
                                        val rawY = (reticleOffset.y + dy).coerceIn(0.05f, 0.95f)
                                        val (newCenterX, newCenterY) = if (rawX > cornerXLimit && rawY > cornerYLimit) {
                                            if ((rawX - cornerXLimit) < (rawY - cornerYLimit)) {
                                                Pair(cornerXLimit, rawY)
                                            } else {
                                                Pair(rawX, cornerYLimit)
                                            }
                                        } else {
                                            Pair(rawX, rawY)
                                        }
                                        val newCenter = Offset(newCenterX, newCenterY)
                                        reticleOffset = newCenter
                                        val shiftedPoints = current.pathPoints.map { pt ->
                                            Offset(
                                                (pt.x + dx).coerceIn(0f, 1f),
                                                (pt.y + dy).coerceIn(0f, 1f)
                                            )
                                        }
                                        onRoiUpdatedState(current.copy(center = newCenter, pathPoints = shiftedPoints))
                                    }
                                }
                            }
                        }
                    }
                }
                // 2. Separate Tap Gesture Detector: sets reticleOffset directly to absolute local tap position
                .pointerInput(roi.shapeType) {
                    detectTapGestures { tapOffset ->
                        val width = size.width.toFloat()
                        val height = size.height.toFloat()
                        val buttonMargin = 88.dp.toPx()
                        if (width > 0 && height > 0) {
                            // Do not intercept taps within the bottom-right action button area
                            if (tapOffset.x >= (width - buttonMargin) && tapOffset.y >= (height - buttonMargin)) {
                                return@detectTapGestures
                            }

                            val cornerXLimit = ((width - buttonMargin) / width).coerceIn(0.70f, 0.88f)
                            val cornerYLimit = ((height - buttonMargin) / height).coerceIn(0.70f, 0.88f)

                            val rawX = (tapOffset.x / width).coerceIn(0.05f, 0.95f)
                            val rawY = (tapOffset.y / height).coerceIn(0.05f, 0.95f)

                            val (newX, newY) = if (rawX > cornerXLimit && rawY > cornerYLimit) {
                                if ((rawX - cornerXLimit) < (rawY - cornerYLimit)) {
                                    Pair(cornerXLimit, rawY)
                                } else {
                                    Pair(rawX, cornerYLimit)
                                }
                            } else {
                                Pair(rawX, rawY)
                            }

                            val newCenter = Offset(newX, newY)
                            reticleOffset = newCenter

                            when (val current = currentRoi) {
                                is RoiConfiguration.Circle -> {
                                    onRoiUpdatedState(current.copy(center = newCenter, radius = current.radius))
                                }
                                is RoiConfiguration.Rectangle -> {
                                    onRoiUpdatedState(current.copy(center = newCenter, dimensions = current.dimensions))
                                }
                                is RoiConfiguration.Freehand -> {
                                    onRoiUpdatedState(current.copy(center = newCenter))
                                }
                            }
                        }
                    }
                }
        ) {
            val canvasWidth = size.width
            val canvasHeight = size.height

            val strokeColor = Color.White.copy(alpha = 0.9f)
            val shadowColor = Color.Black.copy(alpha = 0.5f)
            val strokeWidth = 2.dp.toPx()
            val dashedEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)

            when (roi) {
                is RoiConfiguration.Circle -> {
                    val cx = reticleOffset.x * canvasWidth
                    val cy = reticleOffset.y * canvasHeight
                    val r = roi.radius * minOf(canvasWidth, canvasHeight)

                    // Outer contrast ring
                    drawCircle(
                        color = shadowColor,
                        radius = r + 1.dp.toPx(),
                        center = Offset(cx, cy),
                        style = Stroke(width = strokeWidth + 1.dp.toPx())
                    )
                    // White dashed circle
                    drawCircle(
                        color = strokeColor,
                        radius = r,
                        center = Offset(cx, cy),
                        style = Stroke(width = strokeWidth, pathEffect = dashedEffect)
                    )

                    // Reticle crosshair & center dot
                    val crosshairLength = (r * 0.4f).coerceIn(8.dp.toPx(), 20.dp.toPx())
                    // Horizontal crosshairs
                    drawLine(
                        color = strokeColor,
                        start = Offset(cx - crosshairLength, cy),
                        end = Offset(cx + crosshairLength, cy),
                        strokeWidth = 1.5.dp.toPx()
                    )
                    // Vertical crosshairs
                    drawLine(
                        color = strokeColor,
                        start = Offset(cx, cy - crosshairLength),
                        end = Offset(cx, cy + crosshairLength),
                        strokeWidth = 1.5.dp.toPx()
                    )
                    // Center reticle point
                    drawCircle(color = Color.Red, radius = 3.5.dp.toPx(), center = Offset(cx, cy))
                    drawCircle(color = Color.White, radius = 1.5.dp.toPx(), center = Offset(cx, cy))
                }
                is RoiConfiguration.Rectangle -> {
                    val cx = reticleOffset.x * canvasWidth
                    val cy = reticleOffset.y * canvasHeight
                    val rw = roi.dimensions.width * canvasWidth
                    val rh = roi.dimensions.height * canvasHeight

                    // Outer contrast rect
                    drawRect(
                        color = shadowColor,
                        topLeft = Offset(cx - rw / 2 - 1.dp.toPx(), cy - rh / 2 - 1.dp.toPx()),
                        size = Size(rw + 2.dp.toPx(), rh + 2.dp.toPx()),
                        style = Stroke(width = strokeWidth + 1.dp.toPx())
                    )
                    // White dashed rect
                    drawRect(
                        color = strokeColor,
                        topLeft = Offset(cx - rw / 2, cy - rh / 2),
                        size = Size(rw, rh),
                        style = Stroke(width = strokeWidth, pathEffect = dashedEffect)
                    )

                    // Center reticle
                    val crosshairLength = (minOf(rw, rh) * 0.35f).coerceIn(8.dp.toPx(), 20.dp.toPx())
                    drawLine(
                        color = strokeColor,
                        start = Offset(cx - crosshairLength, cy),
                        end = Offset(cx + crosshairLength, cy),
                        strokeWidth = 1.5.dp.toPx()
                    )
                    drawLine(
                        color = strokeColor,
                        start = Offset(cx, cy - crosshairLength),
                        end = Offset(cx, cy + crosshairLength),
                        strokeWidth = 1.5.dp.toPx()
                    )
                    drawCircle(color = Color.Red, radius = 3.5.dp.toPx(), center = Offset(cx, cy))
                    drawCircle(color = Color.White, radius = 1.5.dp.toPx(), center = Offset(cx, cy))
                }
                is RoiConfiguration.Freehand -> {
                    if (roi.pathPoints.isNotEmpty()) {
                        val path = Path()
                        val first = roi.pathPoints.first()
                        path.moveTo(first.x * canvasWidth, first.y * canvasHeight)

                        for (i in 1 until roi.pathPoints.size) {
                            val p = roi.pathPoints[i]
                            path.lineTo(p.x * canvasWidth, p.y * canvasHeight)
                        }

                        if (roi.isClosed) {
                            path.close()
                        }

                        drawPath(
                            path = path,
                            color = strokeColor,
                            style = Stroke(width = strokeWidth, pathEffect = dashedEffect)
                        )
                    }
                }
            }
        }

        // Floating Magnifying Loupe Overlay: active when user is dragging the reticle
        if (isDragging && containerSize.width > 0f && containerSize.height > 0f) {
            val touchPx = Offset(
                reticleOffset.x * containerSize.width,
                reticleOffset.y * containerSize.height
            )
            LoupeMagnifier(
                touchPosition = touchPx,
                containerSize = containerSize,
                bitmap = bitmap,
                roi = currentRoi,
                contentScaleMode = contentScaleMode,
                zoomScale = zoomScale,
                panOffset = panOffset,
                magnification = 2.5f,
                currentColor = currentColor,
                currentHex = currentHex
            )
        }
    }
}
