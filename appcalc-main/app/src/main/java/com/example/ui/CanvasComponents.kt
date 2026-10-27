package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ChemicalTool
import com.example.model.SchematicItem
import com.example.util.BitmapUtils
import com.example.util.LabApparatusRenderer
import kotlin.math.roundToInt

@Composable
fun SchematicCanvas(
    stickers: List<SchematicItem>,
    selectedStickerId: String?,
    showGrid: Boolean,
    onSelectSticker: (String?) -> Unit,
    onUpdateSticker: (SchematicItem) -> Unit,
    onDeleteSticker: (String) -> Unit,
    onDuplicateSticker: (SchematicItem) -> Unit,
    onEditTextSticker: (SchematicItem) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(Color.White)
            .testTag("canvas_area")
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        onSelectSticker(null)
                    }
                )
            }
    ) {
        if (showGrid) {
            ScientificGridOverlay()
        }

        if (stickers.isEmpty()) {
            EmptyCanvasWatermark()
        }

        stickers.forEach { item ->
            val isSelected = (item.id == selectedStickerId)
            StickerView(
                item = item,
                isSelected = isSelected,
                onSelect = { onSelectSticker(item.id) },
                onTransform = { pan, zoom, rotation ->
                    val newScale = (item.scale * zoom).coerceIn(0.4f, 4.0f)
                    val newRotation = (item.rotation + rotation) % 360f
                    val newPosition = item.position + pan
                    onUpdateSticker(
                        item.copy(
                            position = newPosition,
                            scale = newScale,
                            rotation = newRotation
                        )
                    )
                },
                onDelete = { onDeleteSticker(item.id) },
                onDuplicate = { onDuplicateSticker(item) },
                onRotateQuarter = {
                    onUpdateSticker(item.copy(rotation = (item.rotation + 90f) % 360f))
                },
                onFlipHorizontal = {
                    onUpdateSticker(item.copy(isFlippedHorizontally = !item.isFlippedHorizontally))
                },
                onColorChange = { newColor ->
                    onUpdateSticker(item.copy(tintColor = newColor))
                },
                onEdit = { onEditTextSticker(item) }
            )
        }
    }
}

@Composable
private fun StickerView(
    item: StickerItemParam,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onTransform: (pan: Offset, zoom: Float, rotation: Float) -> Unit,
    onDelete: () -> Unit,
    onDuplicate: () -> Unit,
    onRotateQuarter: () -> Unit,
    onFlipHorizontal: () -> Unit,
    onColorChange: (Color?) -> Unit,
    onEdit: () -> Unit
) {
    val baseSizeDp = 100.dp
    val density = LocalDensity.current
    val context = LocalContext.current
    val baseSizePx = with(density) { baseSizeDp.toPx() }
    var showColorMenu by remember { mutableStateOf(false) }

    val offsetX = (item.position.x - baseSizePx / 2f).roundToInt()
    val offsetY = (item.position.y - baseSizePx / 2f).roundToInt()

    Box(
        modifier = Modifier
            .offset { IntOffset(offsetX, offsetY) }
            .size(baseSizeDp)
            .testTag("sticker_${item.id}")
            .pointerInput(item.id) {
                detectTapGestures(
                    onTap = { onSelect() }
                )
            }
            .pointerInput(item.id) {
                detectTransformGestures { _, pan, zoom, rotation ->
                    onSelect()
                    onTransform(pan, zoom, rotation)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = item.scale * (if (item.isFlippedHorizontally) -1f else 1f)
                    scaleY = item.scale
                    rotationZ = item.rotation
                },
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(
                            border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(8.dp)
                        )
                ) {
                    CornerHandle(Alignment.TopStart)
                    CornerHandle(Alignment.TopEnd)
                    CornerHandle(Alignment.BottomStart)
                    CornerHandle(Alignment.BottomEnd)
                }
            }

            if (item.isArrow) {
                ScalableReactionArrowComposable(
                    arrowLengthDp = item.arrowLength.dp,
                    color = item.tintColor ?: Color(0xFF0F172A),
                    alpha = item.alpha,
                    customText = item.customText
                )
            } else if (item.isCurvedArrow) {
                CurvedReactionArrowComposable(
                    arrowLengthDp = item.arrowLength.dp,
                    curvature = item.curvature,
                    color = item.tintColor ?: Color(0xFF7C3AED),
                    alpha = item.alpha,
                    customText = item.customText
                )
            } else if (item.tool is ChemicalTool.TextFormula) {
                val label = item.customText.ifBlank { item.tool.defaultText ?: "Formula" }
                Text(
                    text = label,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = item.tintColor ?: Color(0xFF0F172A),
                    modifier = Modifier.padding(6.dp)
                )
            } else if (LabApparatusRenderer.hasCustomRenderer(item.tool.id)) {
                val imgBmp = remember(item.tool.id) { BitmapUtils.getToolImageBitmap(context, item.tool) }
                Image(
                    bitmap = imgBmp,
                    contentDescription = item.tool.name,
                    colorFilter = item.tintColor?.let { ColorFilter.tint(it) },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                )
            } else if (item.tool.iconRes != null) {
                Image(
                    painter = painterResource(id = item.tool.iconRes),
                    contentDescription = item.tool.name,
                    colorFilter = item.tintColor?.let { ColorFilter.tint(it) },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                )
            }
        }

        if (isSelected) {
            Box(
                modifier = Modifier
                    .offset(y = (-58).dp)
                    .wrapContentSize(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.size(36.dp).testTag("delete_sticker_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onDuplicate,
                            modifier = Modifier.size(36.dp).testTag("duplicate_sticker_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Duplicate",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onRotateQuarter,
                            modifier = Modifier.size(36.dp).testTag("rotate_sticker_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.RotateRight,
                                contentDescription = "Rotate 90°",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onFlipHorizontal,
                            modifier = Modifier.size(36.dp).testTag("flip_sticker_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Flip,
                                contentDescription = "Flip horizontal",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = { showColorMenu = !showColorMenu },
                            modifier = Modifier.size(36.dp).testTag("color_sticker_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = "Color Tint",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (item.tool is ChemicalTool.TextFormula) {
                            IconButton(
                                onClick = onEdit,
                                modifier = Modifier.size(36.dp).testTag("edit_text_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit Text",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (showColorMenu) {
                QuickColorPicker(
                    onColorSelected = {
                        onColorChange(it)
                        showColorMenu = false
                    },
                    modifier = Modifier.offset(y = 62.dp)
                )
            }
        }
    }
}

private typealias StickerItemParam = SchematicItem

@Composable
private fun QuickColorPicker(
    onColorSelected: (Color?) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = listOf(
        null,
        Color(0xFF0F172A),
        Color(0xFF0284C7),
        Color(0xFFE11D48),
        Color(0xFF10B981),
        Color(0xFFD97706),
        Color(0xFF7C3AED)
    )
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            colors.forEach { color ->
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(color ?: Color(0xFF94A3B8))
                        .border(1.dp, Color.White, CircleShape)
                        .clickable { onColorSelected(color) }
                )
            }
        }
    }
}

@Composable
private fun CornerHandle(alignment: Alignment) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .wrapContentSize(alignment)
            .offset(
                x = if (alignment == Alignment.TopStart || alignment == Alignment.BottomStart) (-4).dp else 4.dp,
                y = if (alignment == Alignment.TopStart || alignment == Alignment.TopEnd) (-4).dp else 4.dp
            )
            .size(10.dp)
            .background(MaterialTheme.colorScheme.primary, CircleShape)
    )
}

@Composable
private fun ScientificGridOverlay() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val step = 40.dp.toPx()
        val gridColor = Color(0xFFF1F5F9)
        var x = 0f
        while (x <= size.width) {
            drawLine(
                color = gridColor,
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = 1.5f
            )
            x += step
        }
        var y = 0f
        while (y <= size.height) {
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.5f
            )
            y += step
        }
    }
}

@Composable
private fun EmptyCanvasWatermark() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(32.dp)
        ) {
            Text(
                text = "Chemical Schematic Canvas",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF94A3B8)
            )
            Text(
                text = "Tap any glassware, arrow, or formula below to add stickers.\nDrag to move • Pinch to zoom • Rotate with two fingers",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF94A3B8),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}
