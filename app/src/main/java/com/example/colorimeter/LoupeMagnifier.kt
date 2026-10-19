package com.example.colorimeter

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Context-Aware Square Magnifier (Loupe) Composable for the Colorimeter.
 *
 * Requirements fulfilled:
 * 1. Context-Aware Cropping: Crops a larger bounding box (3x the sampling zone) so the user
 *    sees the surrounding pixels and spatial context.
 * 2. Square UI Shape: Styled as a square container with RoundedCornerShape(12.dp) and a solid border.
 * 3. Inner Sampling Target: Accurately renders the exact sampling region in the center relative
 *    to the zoomed context (matching circle or rectangle ROI modes) with a center reticle crosshair.
 */
@Composable
fun LoupeMagnifier(
    touchPosition: Offset,
    containerSize: Size,
    bitmap: Bitmap?,
    modifier: Modifier = Modifier,
    roi: RoiConfiguration? = null,
    contentScaleMode: ContentScaleMode = ContentScaleMode.CROP,
    zoomScale: Float = 1f,
    panOffset: Offset = Offset.Zero,
    magnification: Float = 2.5f,
    loupeSize: Dp = 132.dp,
    contextMultiplier: Float = 3.0f,
    currentColor: Color? = null,
    currentHex: String? = null
) {
    if (containerSize.width <= 0f || containerSize.height <= 0f) return

    val density = LocalDensity.current
    val loupeSizePx = with(density) { loupeSize.toPx() }
    val loupeHalfPx = loupeSizePx / 2f
    val verticalDistancePx = with(density) { 96.dp.toPx() }
    val edgePaddingPx = with(density) { 12.dp.toPx() }

    // Position square loupe above finger; flip below if too close to top edge
    val fitsAbove = (touchPosition.y - verticalDistancePx - loupeHalfPx) >= edgePaddingPx
    val targetY = if (fitsAbove) {
        touchPosition.y - verticalDistancePx
    } else {
        touchPosition.y + verticalDistancePx
    }

    val horizontalShift = when {
        touchPosition.x > containerSize.width * 0.65f -> with(density) { -32.dp.toPx() }
        touchPosition.x < containerSize.width * 0.35f -> with(density) { 32.dp.toPx() }
        else -> 0f
    }
    val targetX = touchPosition.x + horizontalShift

    val clampedCenterX = targetX.coerceIn(
        loupeHalfPx + edgePaddingPx,
        (containerSize.width - loupeHalfPx - edgePaddingPx).coerceAtLeast(loupeHalfPx)
    )
    val clampedCenterY = targetY.coerceIn(
        loupeHalfPx + edgePaddingPx,
        (containerSize.height - loupeHalfPx - edgePaddingPx).coerceAtLeast(loupeHalfPx)
    )

    // Calculate exact sampling dimension on original Bitmap
    val (sampleWidthOnBmp, sampleHeightOnBmp) = remember(roi, bitmap, containerSize, contentScaleMode, zoomScale) {
        if (bitmap != null && !bitmap.isRecycled && bitmap.width > 0 && bitmap.height > 0) {
            val bitmapSize = IntSize(bitmap.width, bitmap.height)
            when (roi) {
                is RoiConfiguration.Circle -> {
                    val screenRadius = roi.radius * minOf(containerSize.width, containerSize.height)
                    val bmpRadius = BitmapRoiColorExtractor.mapUiDimensionToBitmapDimension(
                        uiDimension = screenRadius,
                        containerSize = containerSize,
                        bitmapSize = bitmapSize,
                        contentScaleMode = contentScaleMode,
                        zoomScale = zoomScale
                    )
                    val diam = max(bmpRadius * 2f, 12f)
                    Pair(diam, diam)
                }
                is RoiConfiguration.Rectangle -> {
                    val screenW = roi.dimensions.width * containerSize.width
                    val screenH = roi.dimensions.height * containerSize.height
                    val wBmp = BitmapRoiColorExtractor.mapUiDimensionToBitmapDimension(
                        uiDimension = screenW,
                        containerSize = containerSize,
                        bitmapSize = bitmapSize,
                        contentScaleMode = contentScaleMode,
                        zoomScale = zoomScale
                    ).coerceAtLeast(12f)
                    val hBmp = BitmapRoiColorExtractor.mapUiDimensionToBitmapDimension(
                        uiDimension = screenH,
                        containerSize = containerSize,
                        bitmapSize = bitmapSize,
                        contentScaleMode = contentScaleMode,
                        zoomScale = zoomScale
                    ).coerceAtLeast(12f)
                    Pair(wBmp, hBmp)
                }
                is RoiConfiguration.Freehand -> {
                    val s = max(min(bitmap.width, bitmap.height) * 0.08f, 16f)
                    Pair(s, s)
                }
                null -> {
                    Pair(24f, 24f)
                }
            }
        } else {
            Pair(24f, 24f)
        }
    }

    val maxSampleDimOnBmp = max(sampleWidthOnBmp, sampleHeightOnBmp)

    // 1. Context-Aware Cropping: Crop a larger bounding box (3x sampling zone)
    val croppedLoupeBitmap = remember(bitmap, touchPosition, containerSize, maxSampleDimOnBmp, contextMultiplier, zoomScale, panOffset) {
        if (bitmap != null && !bitmap.isRecycled && bitmap.width > 0 && bitmap.height > 0) {
            val bmpPos = BitmapRoiColorExtractor.mapUiOffsetToBitmapCoordinates(
                uiOffset = touchPosition,
                containerSize = containerSize,
                bitmapSize = IntSize(bitmap.width, bitmap.height),
                contentScaleMode = contentScaleMode,
                zoomScale = zoomScale,
                panOffset = panOffset
            )

            val contextCropSizePx = (maxSampleDimOnBmp * contextMultiplier).coerceIn(
                36f,
                minOf(bitmap.width, bitmap.height).toFloat()
            )

            SampleImageManager.cropSampleArea(
                originalBitmap = bitmap,
                center = bmpPos,
                sampleSizePx = contextCropSizePx
            )
        } else {
            null
        }
    }

    val loupeShape = RoundedCornerShape(12.dp)

    Box(modifier = modifier.fillMaxSize()) {
        // Subtle dotted guideline connecting touch point to the loupe
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(clampedCenterX, clampedCenterY)
            drawLine(
                color = Color.White.copy(alpha = 0.5f),
                start = center,
                end = touchPosition,
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
            )
            drawCircle(
                color = Color.White,
                radius = 3.5.dp.toPx(),
                center = touchPosition,
                style = Stroke(width = 1.5.dp.toPx())
            )
        }

        // 2. Square UI Shape with Rounded Corners (12.dp) and Solid Border
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        (clampedCenterX - loupeHalfPx).roundToInt(),
                        (clampedCenterY - loupeHalfPx).roundToInt()
                    )
                }
                .size(loupeSize)
                .shadow(elevation = 14.dp, shape = loupeShape, spotColor = Color.Black)
                .clip(loupeShape)
                .background(Color(0xFF1E1E1E))
                .border(2.dp, Color.White, loupeShape)
        ) {
            // Surrounding image context rendered via Image composable
            if (croppedLoupeBitmap != null && !croppedLoupeBitmap.isRecycled) {
                Image(
                    bitmap = croppedLoupeBitmap.asImageBitmap(),
                    contentDescription = "Magnified Context Area",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    filterQuality = FilterQuality.None // Crisp pixel-level reproduction
                )
            } else {
                // Background grid when frame is pending
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val gridSpacing = 12.dp.toPx()
                    for (x in 0..(w / gridSpacing).toInt()) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.08f),
                            start = Offset(x * gridSpacing, 0f),
                            end = Offset(x * gridSpacing, h),
                            strokeWidth = 1f
                        )
                    }
                    for (y in 0..(h / gridSpacing).toInt()) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.08f),
                            start = Offset(0f, y * gridSpacing),
                            end = Offset(w, y * gridSpacing),
                            strokeWidth = 1f
                        )
                    }
                }
            }

            // 3. Inner Sampling Target (Visual Overlay)
            // Displays the EXACT sampling size area relative to the zoomed context
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val actualCropW = (croppedLoupeBitmap?.width?.toFloat() ?: (maxSampleDimOnBmp * contextMultiplier)).coerceAtLeast(1f)
                val actualCropH = (croppedLoupeBitmap?.height?.toFloat() ?: (maxSampleDimOnBmp * contextMultiplier)).coerceAtLeast(1f)

                // Scaling ratio from cropped bitmap coordinate space to loupe UI box
                val scaleX = size.width / actualCropW
                val scaleY = size.height / actualCropH

                val targetWidthPx = sampleWidthOnBmp * scaleX
                val targetHeightPx = sampleHeightOnBmp * scaleY

                val isRectMode = (roi is RoiConfiguration.Rectangle)

                if (isRectMode) {
                    val rectTopLeft = Offset(center.x - targetWidthPx / 2f, center.y - targetHeightPx / 2f)
                    val rectSize = Size(targetWidthPx, targetHeightPx)
                    val cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())

                    // Light translucent tint indicating the exact active sampling region
                    drawRoundRect(
                        color = (currentColor ?: Color.White).copy(alpha = 0.16f),
                        topLeft = rectTopLeft,
                        size = rectSize,
                        cornerRadius = cornerRadius
                    )

                    // Outer high-contrast dark border
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.85f),
                        topLeft = rectTopLeft,
                        size = rectSize,
                        cornerRadius = cornerRadius,
                        style = Stroke(width = 2.5.dp.toPx())
                    )

                    // Inner bright dashed reticle stroke
                    drawRoundRect(
                        color = Color.White,
                        topLeft = rectTopLeft,
                        size = rectSize,
                        cornerRadius = cornerRadius,
                        style = Stroke(
                            width = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()), 0f)
                        )
                    )
                } else {
                    val targetRadiusPx = targetWidthPx / 2f

                    // Light translucent tint indicating the exact active sampling region
                    drawCircle(
                        color = (currentColor ?: Color.White).copy(alpha = 0.16f),
                        radius = targetRadiusPx,
                        center = center
                    )

                    // Outer high-contrast dark border
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.85f),
                        radius = targetRadiusPx,
                        center = center,
                        style = Stroke(width = 2.5.dp.toPx())
                    )

                    // Inner bright dashed reticle stroke
                    drawCircle(
                        color = Color.White,
                        radius = targetRadiusPx,
                        center = center,
                        style = Stroke(
                            width = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()), 0f)
                        )
                    )
                }

                // Precision Reticle Crosshairs at center
                val chLength = 12.dp.toPx()
                val chWidth = 1.5.dp.toPx()

                // Dark outline
                drawLine(
                    color = Color.Black.copy(alpha = 0.8f),
                    start = Offset(center.x - chLength - 1f, center.y),
                    end = Offset(center.x + chLength + 1f, center.y),
                    strokeWidth = chWidth + 2.dp.toPx()
                )
                drawLine(
                    color = Color.Black.copy(alpha = 0.8f),
                    start = Offset(center.x, center.y - chLength - 1f),
                    end = Offset(center.x, center.y + chLength + 1f),
                    strokeWidth = chWidth + 2.dp.toPx()
                )

                // White crosshair lines
                drawLine(
                    color = Color.White,
                    start = Offset(center.x - chLength, center.y),
                    end = Offset(center.x + chLength, center.y),
                    strokeWidth = chWidth
                )
                drawLine(
                    color = Color.White,
                    start = Offset(center.x, center.y - chLength),
                    end = Offset(center.x, center.y + chLength),
                    strokeWidth = chWidth
                )

                // Center focal point
                drawCircle(
                    color = Color.Black,
                    radius = 3.5.dp.toPx(),
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
                drawCircle(
                    color = Color(0xFFFF1744),
                    radius = 2.dp.toPx(),
                    center = center
                )

                // Outer border bezel ring
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.15f),
                    topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                    size = Size(size.width - 2.dp.toPx(), size.height - 2.dp.toPx()),
                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                    style = Stroke(width = 2.dp.toPx())
                )
            }

            // Sampled Color Badge at bottom of Loupe
            if (currentColor != null || currentHex != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 6.dp)
                        .background(Color.Black.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (currentColor != null) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(currentColor)
                                    .border(1.dp, Color.White, CircleShape)
                            )
                        }
                        if (currentHex != null) {
                            Text(
                                text = currentHex,
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }
    }
}
