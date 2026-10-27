package com.example.ui.chemschem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.VerticalAlignBottom
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ChemicalTool
import com.example.model.Sticker
import com.example.ui.CurvedReactionArrowComposable
import com.example.ui.ScalableReactionArrowComposable
import com.example.util.BitmapUtils
import com.example.util.FormulaUtils
import com.example.util.LabApparatusRenderer
import kotlin.math.atan2
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Draggable Sticker Visual Body Composable:
 * - Renders the sticker graphic/text with proper opacity, translation, scale, and rotation.
 * - Handles raw pointer dragging strictly isolated to this sticker.
 */
@Composable
fun SmoothDraggableSticker(
    sticker: Sticker,
    onSelect: () -> Unit,
    onDragMove: (panX: Float, panY: Float) -> Unit,
    onDragEnd: () -> Unit = {},
    baseSizeDp: Dp = 120.dp
) {
    val context = LocalContext.current
    val (toolWidthDpFloat, toolHeightDpFloat) = remember(
        sticker.tool,
        baseSizeDp,
        sticker.customText,
        sticker.arrowLength,
        sticker.curvature,
        sticker.customBitmap
    ) {
        BitmapUtils.getToolDimensionsDp(
            context = context,
            tool = sticker.tool,
            baseSizeDp = baseSizeDp.value,
            customText = sticker.customText,
            arrowLength = sticker.arrowLength,
            curvature = sticker.curvature,
            customBitmap = sticker.customBitmap
        )
    }
    val stickerWidthDp = toolWidthDpFloat.dp
    val stickerHeightDp = toolHeightDpFloat.dp

    val currentOnDragMove by rememberUpdatedState(onDragMove)
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    sticker.x.roundToInt(),
                    sticker.y.roundToInt()
                )
            }
            .size(width = stickerWidthDp, height = stickerHeightDp)
            .pointerInput(sticker.id) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    currentOnSelect()
                    var hasDragged = false
                    do {
                        val event = awaitPointerEvent()
                        if (event.changes.count { it.pressed } >= 2) {
                            break
                        }
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change != null && change.pressed && !change.isConsumed) {
                            val delta = change.positionChange()
                            if (delta != Offset.Zero) {
                                hasDragged = true
                                currentOnDragMove(delta.x, delta.y)
                            }
                            change.consume()
                        }
                    } while (change?.pressed == true)
                    if (hasDragged) {
                        currentOnDragEnd()
                    }
                }
            }
            .graphicsLayer {
                scaleX = sticker.scale
                scaleY = sticker.scale
                rotationZ = sticker.rotation
                transformOrigin = TransformOrigin.Center
            }
            .testTag("sticker_${sticker.id}"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = if (sticker.isFlippedHorizontally) -1f else 1f
                },
            contentAlignment = Alignment.Center
        ) {
            if (sticker.isArrow) {
                ScalableReactionArrowComposable(
                    arrowLengthDp = stickerWidthDp,
                    color = sticker.tintColor ?: Color(0xFF0F172A),
                    alpha = sticker.alpha,
                    customText = sticker.customText
                )
            } else if (sticker.isCurvedArrow) {
                CurvedReactionArrowComposable(
                    arrowLengthDp = stickerWidthDp,
                    curvature = sticker.curvature,
                    color = sticker.tintColor ?: Color(0xFF7C3AED),
                    alpha = sticker.alpha,
                    customText = sticker.customText,
                    heightDp = stickerHeightDp
                )
            } else if (sticker.tool is ChemicalTool.TextFormula) {
                val label = sticker.customText.ifBlank { sticker.tool.defaultText ?: "Formula" }
                val annotatedFormula = FormulaUtils.formatChemicalFormula(label, 22.sp)
                Text(
                    text = annotatedFormula,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = sticker.tintColor ?: Color(0xFF0F172A),
                    textAlign = TextAlign.Center,
                    softWrap = false,
                    maxLines = 1,
                    overflow = TextOverflow.Visible,
                    modifier = Modifier
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .wrapContentSize(unbounded = true)
                        .graphicsLayer { alpha = sticker.alpha }
                )
            } else if (sticker.customBitmap != null) {
                Image(
                    bitmap = sticker.customBitmap,
                    contentDescription = sticker.tool.name,
                    contentScale = ContentScale.Fit,
                    colorFilter = sticker.tintColor?.let { ColorFilter.tint(it) },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = sticker.alpha }
                )
            } else if (sticker.tool.iconRes != null) {
                Image(
                    painter = painterResource(id = sticker.tool.iconRes),
                    contentDescription = sticker.tool.name,
                    contentScale = ContentScale.Fit,
                    colorFilter = sticker.tintColor?.let { ColorFilter.tint(it) },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = sticker.alpha }
                )
            } else if (LabApparatusRenderer.hasCustomRenderer(sticker.tool.id)) {
                val imgBmp = remember(sticker.tool.id) { BitmapUtils.getToolImageBitmap(context, sticker.tool) }
                Image(
                    bitmap = imgBmp,
                    contentDescription = sticker.tool.name,
                    contentScale = ContentScale.Fit,
                    colorFilter = sticker.tintColor?.let { ColorFilter.tint(it) },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = sticker.alpha }
                )
            }
        }
    }
}

/**
 * Independent Overlay for Selected Sticker Bounding Box & Corner Handles.
 */
@Composable
fun StickerTransformOverlay(
    sticker: Sticker,
    onDragMove: (panX: Float, panY: Float) -> Unit,
    onDragEnd: () -> Unit = {},
    onRotateDelta: (delta: Float) -> Unit,
    onRotateEnd: () -> Unit = {},
    onScaleFactor: (factor: Float) -> Unit,
    onSetScale: (scale: Float) -> Unit,
    onScaleEnd: () -> Unit = {},
    onSetArrowLength: (length: Float) -> Unit = {},
    onArrowLengthEnd: () -> Unit = {},
    onSetCurvature: (curvature: Float) -> Unit = {},
    onCurvatureEnd: () -> Unit = {},
    onDelete: () -> Unit,
    onDuplicate: () -> Unit,
    canvasScale: Float = 1f,
    baseSizeDp: Dp = 120.dp
) {
    val density = LocalDensity.current
    val currentSticker by rememberUpdatedState(sticker)
    val currentOnDragMove by rememberUpdatedState(onDragMove)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    val currentOnRotateDelta by rememberUpdatedState(onRotateDelta)
    val currentOnRotateEnd by rememberUpdatedState(onRotateEnd)
    val currentOnSetScale by rememberUpdatedState(onSetScale)
    val currentOnScaleEnd by rememberUpdatedState(onScaleEnd)
    val currentOnSetArrowLength by rememberUpdatedState(onSetArrowLength)
    val currentOnArrowLengthEnd by rememberUpdatedState(onArrowLengthEnd)
    val currentOnSetCurvature by rememberUpdatedState(onSetCurvature)
    val currentOnCurvatureEnd by rememberUpdatedState(onCurvatureEnd)
    val currentOnDelete by rememberUpdatedState(onDelete)
    val currentOnDuplicate by rememberUpdatedState(onDuplicate)

    var overlayCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var rotateHandleCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var resizeHandleCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var lastDragAngle by remember { mutableFloatStateOf(0f) }
    var initialResizeDistance by remember { mutableFloatStateOf(1f) }
    var initialResizeScale by remember { mutableFloatStateOf(1f) }

    val context = LocalContext.current
    val (toolWidthDpFloat, toolHeightDpFloat) = remember(
        sticker.tool,
        baseSizeDp,
        sticker.customText,
        sticker.arrowLength,
        sticker.curvature,
        sticker.customBitmap
    ) {
        BitmapUtils.getToolDimensionsDp(
            context = context,
            tool = sticker.tool,
            baseSizeDp = baseSizeDp.value,
            customText = sticker.customText,
            arrowLength = sticker.arrowLength,
            curvature = sticker.curvature,
            customBitmap = sticker.customBitmap
        )
    }
    val stickerWidthDp = toolWidthDpFloat.dp
    val stickerHeightDp = toolHeightDpFloat.dp
    val halfBoxWidthPx = with(density) { (stickerWidthDp / 2f).toPx() }
    val halfBoxHeightPx = with(density) { (stickerHeightDp / 2f).toPx() }

    val effectiveScale = (canvasScale * sticker.scale).coerceAtLeast(0.15f)
    val handleTouchSizeDp = 48.dp / effectiveScale
    val handleTouchCanvasPx = with(density) { handleTouchSizeDp.toPx() }
    val halfHandleTouchDp = handleTouchSizeDp / 2f
    val handleVisualSizeDp = 28.dp / effectiveScale
    val handleIconSizeDp = 16.dp / effectiveScale
    val handleBorderSizeDp = 1.5.dp / effectiveScale
    val strokeWidthDp = 1.5.dp / effectiveScale

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    sticker.x.roundToInt(),
                    sticker.y.roundToInt()
                )
            }
            .size(width = stickerWidthDp, height = stickerHeightDp)
            .pointerInput(sticker.id) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val touchPos = down.position
                    val boxW = size.width.toFloat()
                    val boxH = size.height.toFloat()
                    val handleHitRadius = handleTouchCanvasPx * 0.9f
                    val hitRadiusSq = handleHitRadius * handleHitRadius
                    val isNearTopLeft = (touchPos.x * touchPos.x + touchPos.y * touchPos.y) <= hitRadiusSq
                    val isNearTopRight = ((touchPos.x - boxW) * (touchPos.x - boxW) + touchPos.y * touchPos.y) <= hitRadiusSq
                    val isNearBottomLeft = (touchPos.x * touchPos.x + (touchPos.y - boxH) * (touchPos.y - boxH)) <= hitRadiusSq
                    val isNearBottomRight = ((touchPos.x - boxW) * (touchPos.x - boxW) + (touchPos.y - boxH) * (touchPos.y - boxH)) <= hitRadiusSq
                    val isNearCenterEnd = (sticker.isArrow || sticker.isCurvedArrow) && ((touchPos.x - boxW) * (touchPos.x - boxW) + (touchPos.y - boxH / 2f) * (touchPos.y - boxH / 2f)) <= hitRadiusSq
                    val isNearTopCenter = sticker.isCurvedArrow && ((touchPos.x - boxW / 2f) * (touchPos.x - boxW / 2f) + touchPos.y * touchPos.y) <= hitRadiusSq

                    if (isNearTopLeft || isNearTopRight || isNearBottomLeft || isNearBottomRight || isNearCenterEnd || isNearTopCenter) {
                        return@awaitEachGesture
                    }

                    down.consume()
                    var hasDragged = false
                    do {
                        val event = awaitPointerEvent()
                        if (event.changes.count { it.pressed } >= 2) {
                            break
                        }
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change != null && change.pressed && !change.isConsumed) {
                            val delta = change.positionChange()
                            if (delta != Offset.Zero) {
                                hasDragged = true
                                currentOnDragMove(delta.x, delta.y)
                            }
                            change.consume()
                        }
                    } while (change?.pressed == true)
                    if (hasDragged) {
                        currentOnDragEnd()
                    }
                }
            }
            .graphicsLayer {
                scaleX = sticker.scale
                scaleY = sticker.scale
                rotationZ = sticker.rotation
                transformOrigin = TransformOrigin.Center
            }
            .onGloballyPositioned { coords ->
                overlayCoordinates = coords
            }
            .testTag("sticker_overlay_${sticker.id}"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(
                    border = BorderStroke(strokeWidthDp, MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)),
                    shape = RoundedCornerShape(4.dp)
                )
        )

        // Top-Left Handle: Duplicate
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = -halfHandleTouchDp, y = -halfHandleTouchDp)
                .size(handleTouchSizeDp)
                .pointerInput(sticker.id) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        do {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            change?.consume()
                        } while (change?.pressed == true)
                        currentOnDuplicate()
                    }
                }
                .testTag("handle_duplicate_${sticker.id}"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(handleVisualSizeDp)
                    .graphicsLayer { rotationZ = -sticker.rotation }
                    .shadow(4.dp, CircleShape)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                    .border(handleBorderSizeDp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = "Duplicate Sticker",
                    tint = Color.White,
                    modifier = Modifier.size(handleIconSizeDp)
                )
            }
        }

        // Top-Right Handle: Rotate
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = halfHandleTouchDp, y = -halfHandleTouchDp)
                .size(handleTouchSizeDp)
                .onGloballyPositioned { coords ->
                    rotateHandleCoordinates = coords
                }
                .pointerInput(sticker.id) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        val windowTouchStart = rotateHandleCoordinates?.localToWindow(down.position)
                        val center = overlayCoordinates?.localToWindow(Offset(halfBoxWidthPx, halfBoxHeightPx))
                        if (windowTouchStart != null && center != null) {
                            lastDragAngle = Math.toDegrees(
                                atan2(
                                    (windowTouchStart.y - center.y).toDouble(),
                                    (windowTouchStart.x - center.x).toDouble()
                                )
                            ).toFloat()
                        }
                        do {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change != null && change.pressed) {
                                val windowTouch = rotateHandleCoordinates?.localToWindow(change.position)
                                val currentCenter = overlayCoordinates?.localToWindow(Offset(halfBoxWidthPx, halfBoxHeightPx))
                                if (windowTouch != null && currentCenter != null) {
                                    val currentAngle = Math.toDegrees(
                                        atan2(
                                            (windowTouch.y - currentCenter.y).toDouble(),
                                            (windowTouch.x - currentCenter.x).toDouble()
                                        )
                                    ).toFloat()
                                    var delta = currentAngle - lastDragAngle
                                    if (delta > 180f) delta -= 360f
                                    if (delta < -180f) delta += 360f
                                    currentOnRotateDelta(delta)
                                    lastDragAngle = currentAngle
                                }
                                change.consume()
                            }
                        } while (change?.pressed == true)
                        currentOnRotateEnd()
                    }
                }
                .testTag("handle_rotate_${sticker.id}"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(handleVisualSizeDp)
                    .graphicsLayer { rotationZ = -sticker.rotation }
                    .shadow(4.dp, CircleShape)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                    .border(handleBorderSizeDp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.RotateRight,
                    contentDescription = "Rotate 360°",
                    tint = Color.White,
                    modifier = Modifier.size(handleIconSizeDp)
                )
            }
        }

        // Bottom-Left Handle: Delete
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = -halfHandleTouchDp, y = halfHandleTouchDp)
                .size(handleTouchSizeDp)
                .pointerInput(sticker.id) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        do {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            change?.consume()
                        } while (change?.pressed == true)
                        currentOnDelete()
                    }
                }
                .testTag("handle_delete_${sticker.id}"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(handleVisualSizeDp)
                    .graphicsLayer { rotationZ = -sticker.rotation }
                    .shadow(4.dp, CircleShape)
                    .background(Color(0xFFEF4444), CircleShape)
                    .border(handleBorderSizeDp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Delete Sticker",
                    tint = Color.White,
                    modifier = Modifier.size(handleIconSizeDp)
                )
            }
        }

        // Bottom-Right Handle: Resize
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = halfHandleTouchDp, y = halfHandleTouchDp)
                .size(handleTouchSizeDp)
                .onGloballyPositioned { coords ->
                    resizeHandleCoordinates = coords
                }
                .pointerInput(sticker.id) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        val windowTouchStart = resizeHandleCoordinates?.localToWindow(down.position)
                        val center = overlayCoordinates?.localToWindow(Offset(halfBoxWidthPx, halfBoxHeightPx))
                        if (windowTouchStart != null && center != null) {
                            val dx = windowTouchStart.x - center.x
                            val dy = windowTouchStart.y - center.y
                            initialResizeDistance = sqrt(dx * dx + dy * dy).coerceAtLeast(10f)
                            initialResizeScale = currentSticker.scale
                        }
                        do {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change != null && change.pressed) {
                                val windowTouch = resizeHandleCoordinates?.localToWindow(change.position)
                                val currentCenter = overlayCoordinates?.localToWindow(Offset(halfBoxWidthPx, halfBoxHeightPx))
                                if (windowTouch != null && currentCenter != null && initialResizeDistance > 10f) {
                                    val dx = windowTouch.x - currentCenter.x
                                    val dy = windowTouch.y - currentCenter.y
                                    val currentDistance = sqrt(dx * dx + dy * dy)
                                    val factor = currentDistance / initialResizeDistance
                                    if (currentSticker.isArrow || currentSticker.isCurvedArrow) {
                                        val targetLength = (currentSticker.arrowLength * factor).coerceIn(50f, 800f)
                                        currentOnSetArrowLength(targetLength)
                                    } else {
                                        val targetScale = (initialResizeScale * factor).coerceIn(0.4f, 4.0f)
                                        currentOnSetScale(targetScale)
                                    }
                                }
                                change.consume()
                            }
                        } while (change?.pressed == true)
                        if (currentSticker.isArrow || currentSticker.isCurvedArrow) {
                            currentOnArrowLengthEnd()
                        } else {
                            currentOnScaleEnd()
                        }
                    }
                }
                .testTag("handle_resize_${sticker.id}"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(handleVisualSizeDp)
                    .graphicsLayer { rotationZ = -sticker.rotation }
                    .shadow(4.dp, CircleShape)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                    .border(handleBorderSizeDp, Color.White, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.OpenInFull,
                    contentDescription = "Resize Sticker",
                    tint = Color.White,
                    modifier = Modifier.size(handleIconSizeDp)
                )
            }
        }

        // Center-End Handle: Arrow Length Stretch Handle
        if (sticker.isArrow || sticker.isCurvedArrow) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = halfHandleTouchDp, y = 0.dp)
                    .size(handleTouchSizeDp)
                    .pointerInput(sticker.id) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            val initialLength = currentSticker.arrowLength
                            val startCenter = overlayCoordinates?.localToWindow(Offset(halfBoxWidthPx, halfBoxHeightPx))
                            val startTouch = overlayCoordinates?.localToWindow(down.position)
                            val initialDist = if (startCenter != null && startTouch != null) {
                                val dx = startTouch.x - startCenter.x
                                val dy = startTouch.y - startCenter.y
                                sqrt(dx * dx + dy * dy).coerceAtLeast(10f)
                            } else 50f
                            do {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                if (change != null && change.pressed) {
                                    val currentCenter = overlayCoordinates?.localToWindow(Offset(halfBoxWidthPx, halfBoxHeightPx))
                                    val currentTouch = overlayCoordinates?.localToWindow(change.position)
                                    if (currentCenter != null && currentTouch != null) {
                                        val dx = currentTouch.x - currentCenter.x
                                        val dy = currentTouch.y - currentCenter.y
                                        val currentDist = sqrt(dx * dx + dy * dy)
                                        val factor = currentDist / initialDist
                                        val targetLength = (initialLength * factor).coerceIn(50f, 800f)
                                        currentOnSetArrowLength(targetLength)
                                    }
                                    change.consume()
                                }
                            } while (change?.pressed == true)
                            currentOnArrowLengthEnd()
                        }
                    }
                    .testTag("handle_arrow_stretch_${sticker.id}"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(handleVisualSizeDp)
                        .graphicsLayer { rotationZ = -sticker.rotation }
                        .shadow(4.dp, CircleShape)
                        .background(MaterialTheme.colorScheme.tertiary, CircleShape)
                        .border(handleBorderSizeDp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.OpenInFull,
                        contentDescription = "Stretch Arrow Tip",
                        tint = Color.White,
                        modifier = Modifier.size(handleIconSizeDp)
                    )
                }
            }
        }

        // Center-Top Handle: Curvature Bend Handle for Curved Arrow
        if (sticker.isCurvedArrow) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(x = 0.dp, y = -halfHandleTouchDp)
                    .size(handleTouchSizeDp)
                    .pointerInput(sticker.id) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            do {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                if (change != null && change.pressed) {
                                    val deltaY = change.positionChange().y
                                    val newCurvature = (currentSticker.curvature - deltaY).coerceIn(-120f, 120f)
                                    currentOnSetCurvature(newCurvature)
                                    change.consume()
                                }
                            } while (change?.pressed == true)
                            currentOnCurvatureEnd()
                        }
                    }
                    .testTag("handle_arrow_curvature_${sticker.id}"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(handleVisualSizeDp)
                        .graphicsLayer { rotationZ = -sticker.rotation }
                        .shadow(4.dp, CircleShape)
                        .background(Color(0xFF7C3AED), CircleShape)
                        .border(handleBorderSizeDp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.RotateRight,
                        contentDescription = "Adjust Curvature",
                        tint = Color.White,
                        modifier = Modifier.size(handleIconSizeDp)
                    )
                }
            }
        }
    }
}

/**
 * Floating Settings Panel for selected sticker.
 */
@Composable
fun StickerSettingsPanel(
    sticker: Sticker,
    currentIndex: Int,
    totalCount: Int,
    onAlphaChange: (Float) -> Unit,
    onAlphaChangeFinished: () -> Unit = {},
    onCurvatureChange: (Float) -> Unit = {},
    onCurvatureChangeFinished: () -> Unit = {},
    onFlipHorizontal: () -> Unit,
    onBringForward: () -> Unit,
    onSendBackward: () -> Unit,
    onBringToFront: () -> Unit,
    onSendToBack: () -> Unit,
    onClose: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sticker_settings_panel")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Layers,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Layer ${if (currentIndex >= 0) currentIndex + 1 else 1} of $totalCount",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.weight(1f))

                IconButton(
                    onClick = onFlipHorizontal,
                    modifier = Modifier.size(34.dp).testTag("flip_horizontal_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Flip,
                        contentDescription = "Flip Horizontal",
                        tint = if (sticker.isFlippedHorizontally) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onSendToBack,
                    enabled = currentIndex > 0,
                    modifier = Modifier.size(34.dp).testTag("send_to_back_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.VerticalAlignBottom,
                        contentDescription = "Send to Back",
                        tint = if (currentIndex > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                        modifier = Modifier.size(19.dp)
                    )
                }

                IconButton(
                    onClick = onSendBackward,
                    enabled = currentIndex > 0,
                    modifier = Modifier.size(34.dp).testTag("panel_send_backward_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Send Backward",
                        tint = if (currentIndex > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onBringForward,
                    enabled = currentIndex in 0 until totalCount - 1,
                    modifier = Modifier.size(34.dp).testTag("panel_bring_forward_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowUp,
                        contentDescription = "Bring Forward",
                        tint = if (currentIndex in 0 until totalCount - 1) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onBringToFront,
                    enabled = currentIndex in 0 until totalCount - 1,
                    modifier = Modifier.size(34.dp).testTag("bring_to_front_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.VerticalAlignTop,
                        contentDescription = "Bring to Front",
                        tint = if (currentIndex in 0 until totalCount - 1) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                        modifier = Modifier.size(19.dp)
                    )
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(28.dp).padding(start = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Done",
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Opacity,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Opacity",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = sticker.alpha,
                    onValueChange = onAlphaChange,
                    onValueChangeFinished = onAlphaChangeFinished,
                    valueRange = 0.05f..1f,
                    modifier = Modifier
                        .weight(1f)
                        .height(24.dp)
                        .testTag("opacity_slider")
                )
                Text(
                    text = "${(sticker.alpha * 100).toInt()}%",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.width(38.dp),
                    textAlign = TextAlign.End
                )
            }

            if (sticker.isCurvedArrow) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.RotateRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Curvature",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = sticker.curvature,
                        onValueChange = onCurvatureChange,
                        onValueChangeFinished = onCurvatureChangeFinished,
                        valueRange = -100f..100f,
                        modifier = Modifier
                            .weight(1f)
                            .height(24.dp)
                            .testTag("curvature_slider")
                    )
                    Text(
                        text = "${sticker.curvature.toInt()}dp",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.width(42.dp),
                        textAlign = TextAlign.End
                    )
                }
            }
        }
    }
}
