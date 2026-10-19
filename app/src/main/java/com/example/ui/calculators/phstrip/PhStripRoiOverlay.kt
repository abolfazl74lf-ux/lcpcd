package com.example.ui.calculators.phstrip

import android.graphics.Bitmap
import android.graphics.Rect
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

// Distinct colors for the 4 strip rows (matching Python ROW_COLORS)
val ROW_THEME_COLORS = listOf(
    Color(0xFFFF5722), // Row 0: Orange-Red
    Color(0xFF4CAF50), // Row 1: Green
    Color(0xFF2196F3), // Row 2: Blue
    Color(0xFFE91E63)  // Row 3: Pink
)

val ROW_NAMES = listOf("R0 (Red)", "R1 (Green)", "R2 (Blue)", "R3 (Pink)")

/**
 * Interactive image canvas supporting precise 4-ROI placement in Bitmap pixel space.
 * Features a Unified Canvas Architecture and Fat Finger Fix for exact pad targeting.
 */
@Composable
fun PhStripRoiOverlay(
    bitmap: Bitmap?,
    roiCenters: androidx.compose.runtime.snapshots.SnapshotStateList<Offset>,
    selectedRoiSize: Int = 100,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    var draggedRoiIndex by remember { mutableStateOf<Int?>(null) }
    val imageBitmap = remember(bitmap) { bitmap?.asImageBitmap() }

    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF1E1E24))
            .testTag("ph_roi_overlay_container"),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap == null || imageBitmap == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "No image loaded",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.8f)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Load a test strip photo or use a demo strip to begin",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.5f)
                )
            }
            return@BoxWithConstraints
        }

        val bmpWidth = bitmap.width.toFloat()
        val bmpHeight = bitmap.height.toFloat()

        // Unified Canvas handling both image rendering and ROI interactions
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(bitmap, roiCenters) {
                    detectTapGestures(
                        onTap = { tapOffset ->
                            if (roiCenters.size < 4) {
                                val scale = minOf(size.width / bmpWidth, size.height / bmpHeight)
                                val renderedWidth = bmpWidth * scale
                                val renderedHeight = bmpHeight * scale
                                val offsetX = (size.width - renderedWidth) / 2f
                                val offsetY = (size.height - renderedHeight) / 2f

                                val bmpX = ((tapOffset.x - offsetX) / scale).coerceIn(0f, bmpWidth)
                                val bmpY = ((tapOffset.y - offsetY) / scale).coerceIn(0f, bmpHeight)
                                
                                roiCenters.add(Offset(bmpX, bmpY))
                            }
                        }
                    )
                }
                .pointerInput(bitmap, roiCenters) {
                    detectDragGestures(
                        onDragStart = { startOffset ->
                            val scale = minOf(size.width / bmpWidth, size.height / bmpHeight)
                            val renderedWidth = bmpWidth * scale
                            val renderedHeight = bmpHeight * scale
                            val offsetX = (size.width - renderedWidth) / 2f
                            val offsetY = (size.height - renderedHeight) / 2f

                            val bmpX = (startOffset.x - offsetX) / scale
                            val bmpY = (startOffset.y - offsetY) / scale

                            // Hit Detection: Find closest ROI center point
                            var closestIndex: Int? = null
                            var minDistance = Float.MAX_VALUE
                            
                            // Reasonable touch radius to snap to an ROI (e.g., 60dp mapped to bitmap space)
                            val touchRadiusBmp = 60.dp.toPx() / scale 

                            roiCenters.forEachIndexed { index, center ->
                                val dist = kotlin.math.hypot(bmpX - center.x, bmpY - center.y)
                                
                                if (dist < minDistance && dist < touchRadiusBmp) {
                                    minDistance = dist
                                    closestIndex = index
                                }
                            }
                            
                            draggedRoiIndex = closestIndex
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            draggedRoiIndex?.let { index ->
                                val scale = minOf(size.width / bmpWidth, size.height / bmpHeight)
                                val deltaX = dragAmount.x / scale
                                val deltaY = dragAmount.y / scale
                                
                                roiCenters[index] = Offset(
                                    x = (roiCenters[index].x + deltaX).coerceIn(0f, bmpWidth),
                                    y = (roiCenters[index].y + deltaY).coerceIn(0f, bmpHeight)
                                )
                            }
                        },
                        onDragEnd = { draggedRoiIndex = null },
                        onDragCancel = { draggedRoiIndex = null }
                    )
                }
        ) {
            val canvasWidth = size.width
            val canvasHeight = size.height

            // 1. Calculate aspect-fit scaling and centering
            val scale = minOf(canvasWidth / bmpWidth, canvasHeight / bmpHeight)
            val renderedWidth = bmpWidth * scale
            val renderedHeight = bmpHeight * scale
            val offsetX = (canvasWidth - renderedWidth) / 2f
            val offsetY = (canvasHeight - renderedHeight) / 2f

            // 2. Render base image precisely centered
            drawImage(
                image = imageBitmap,
                dstOffset = IntOffset(offsetX.roundToInt(), offsetY.roundToInt()),
                dstSize = IntSize(renderedWidth.roundToInt(), renderedHeight.roundToInt())
            )

            val boxWidthScreen = selectedRoiSize.toFloat()
            val boxHeightScreen = selectedRoiSize.toFloat()
            val roiHalfBmp = (selectedRoiSize / 2f) / scale

            // 3. Draw the 4 ROIs
            roiCenters.forEachIndexed { i, center ->
                val color = ROW_THEME_COLORS[i % ROW_THEME_COLORS.size]
                
                val cxBmp = center.x
                val cyBmp = center.y

                
                // Screen coordinates for this ROI center
                val screenCx = (cxBmp * scale) + offsetX
                val screenCy = (cyBmp * scale) + offsetY
                
                val isDragged = i == draggedRoiIndex
                
                // 4. Fat Finger Fix
                var drawCy = screenCy
                if (isDragged) {
                    drawCy -= 100f // offset upwards visually so finger doesn't block it
                    
                    // Vertical dashed tether from visual center down to actual touch point
                    drawLine(
                        color = color.copy(alpha = 0.85f),
                        start = Offset(screenCx, drawCy + boxHeightScreen / 2f),
                        end = Offset(screenCx, screenCy),
                        strokeWidth = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    )
                    
                    // Touch contact ring at user's actual finger position
                    drawCircle(
                        color = Color.White.copy(alpha = 0.25f),
                        radius = 22.dp.toPx(),
                        center = Offset(screenCx, screenCy)
                    )
                    drawCircle(
                        color = color,
                        radius = 5.dp.toPx(),
                        center = Offset(screenCx, screenCy)
                    )
                }
                
                val boxLeft = screenCx - boxWidthScreen / 2f
                val boxTop = drawCy - boxHeightScreen / 2f
                
                // Translucent fill
                drawRect(
                    color = color.copy(alpha = 0.16f),
                    topLeft = Offset(boxLeft, boxTop),
                    size = Size(boxWidthScreen, boxHeightScreen)
                )
                
                // Outer drop shadow for contrast
                drawRect(
                    color = Color.Black.copy(alpha = 0.65f),
                    topLeft = Offset(boxLeft - 1.5f, boxTop - 1.5f),
                    size = Size(boxWidthScreen + 3f, boxHeightScreen + 3f),
                    style = Stroke(width = 3.dp.toPx())
                )
                
                // Crisp border
                drawRect(
                    color = color,
                    topLeft = Offset(boxLeft, boxTop),
                    size = Size(boxWidthScreen, boxHeightScreen),
                    style = Stroke(width = 2.dp.toPx())
                )
                
                // Target ring
                drawCircle(
                    color = color.copy(alpha = 0.6f),
                    radius = (boxWidthScreen / 2f) * 0.75f,
                    center = Offset(screenCx, drawCy),
                    style = Stroke(width = 1.dp.toPx())
                )
                
                // Precise Center Crosshair (+)
                val crossLength = (boxWidthScreen / 2f * 0.85f).coerceAtLeast(10.dp.toPx())
                
                // Crosshair dark outline
                drawLine(
                    color = Color.Black.copy(alpha = 0.85f),
                    start = Offset(screenCx - crossLength, drawCy),
                    end = Offset(screenCx + crossLength, drawCy),
                    strokeWidth = 3.dp.toPx()
                )
                drawLine(
                    color = Color.Black.copy(alpha = 0.85f),
                    start = Offset(screenCx, drawCy - crossLength),
                    end = Offset(screenCx, drawCy + crossLength),
                    strokeWidth = 3.dp.toPx()
                )
                
                // Crosshair bright core
                drawLine(
                    color = color,
                    start = Offset(screenCx - crossLength, drawCy),
                    end = Offset(screenCx + crossLength, drawCy),
                    strokeWidth = 1.5.dp.toPx()
                )
                drawLine(
                    color = color,
                    start = Offset(screenCx, drawCy - crossLength),
                    end = Offset(screenCx, drawCy + crossLength),
                    strokeWidth = 1.5.dp.toPx()
                )
                
                // Center point
                drawCircle(
                    color = Color(0xFFFF1744),
                    radius = 2.5.dp.toPx(),
                    center = Offset(screenCx, drawCy)
                )
                
                // Row Badge
                val labelText = "R$i"
                val textLayoutResult = textMeasurer.measure(
                    text = labelText,
                    style = TextStyle(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                )
                
                val labelBadgeWidth = textLayoutResult.size.width + 16f
                val labelBadgeHeight = textLayoutResult.size.height + 8f
                val badgeTop = (boxTop - labelBadgeHeight - 4f).coerceAtLeast(offsetY)
                
                drawRoundRect(
                    color = color.copy(alpha = 0.9f),
                    topLeft = Offset(boxLeft, badgeTop),
                    size = Size(labelBadgeWidth, labelBadgeHeight),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                
                drawText(
                    textLayoutResult = textLayoutResult,
                    topLeft = Offset(boxLeft + 8f, badgeTop + 4f)
                )
            }
        }
    }
}

