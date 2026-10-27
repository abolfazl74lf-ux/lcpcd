package com.example.colorimeter

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterCenterFocus
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

@Composable
fun TopFloatingRoiControls(
    roi: RoiConfiguration,
    onRoiUpdated: (RoiConfiguration) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("top_floating_roi_controls"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        tonalElevation = 6.dp,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Row 1: Shape Selector (Point, Circle, Box, Freehand)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Shape selector icon/chip group
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isPoint = roi.shapeType == RoiShapeType.CIRCLE && (roi as? RoiConfiguration.Circle)?.radius == 0.025f
                    val isCircle = roi.shapeType == RoiShapeType.CIRCLE && !isPoint
                    val isRect = roi.shapeType == RoiShapeType.RECTANGLE
                    val isFreehand = roi.shapeType == RoiShapeType.FREEHAND

                    // 1. Single Point / Dot
                    FilterChip(
                        selected = isPoint,
                        onClick = {
                            onRoiUpdated(RoiConfiguration.Circle(center = roi.center, radius = 0.025f))
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.FilterCenterFocus,
                                contentDescription = "Point Reticle",
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = { Text("Point", fontSize = 11.sp) },
                        modifier = Modifier
                            .height(30.dp)
                            .testTag("roi_chip_point"),
                        shape = RoundedCornerShape(15.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )

                    // 2. Average Circle
                    FilterChip(
                        selected = isCircle,
                        onClick = {
                            onRoiUpdated(RoiConfiguration.Circle(center = roi.center, radius = 0.12f))
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.RadioButtonUnchecked,
                                contentDescription = "Circle Area",
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = { Text("Circle", fontSize = 11.sp) },
                        modifier = Modifier
                            .height(30.dp)
                            .testTag("roi_chip_circle"),
                        shape = RoundedCornerShape(15.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )

                    // 3. Average Box / Rectangle
                    FilterChip(
                        selected = isRect,
                        onClick = {
                            onRoiUpdated(
                                RoiConfiguration.Rectangle(
                                    center = roi.center,
                                    dimensions = Size(0.24f, 0.24f)
                                )
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.CropFree,
                                contentDescription = "Box Area",
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = { Text("Box", fontSize = 11.sp) },
                        modifier = Modifier
                            .height(30.dp)
                            .testTag("roi_chip_box"),
                        shape = RoundedCornerShape(15.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )

                    // 4. Freehand
                    IconButton(
                        onClick = { onRoiUpdated(RoiConfiguration.Freehand(center = roi.center)) },
                        modifier = Modifier
                            .size(30.dp)
                            .testTag("roi_chip_freehand")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Draw Freehand",
                            modifier = Modifier.size(15.dp),
                            tint = if (isFreehand) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Clear/Reset for freehand
                if (roi is RoiConfiguration.Freehand) {
                    TextButton(
                        onClick = { onRoiUpdated(RoiConfiguration.Freehand(center = roi.center)) },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        modifier = Modifier.height(26.dp)
                    ) {
                        Text("Reset", fontSize = 11.sp)
                    }
                }
            }

            // Row 2: Brush Size Bar (Slider with min / max indicators)
            when (roi) {
                is RoiConfiguration.Circle -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.FiberManualRecord,
                            contentDescription = "Min Brush Size (3px)",
                            modifier = Modifier.size(10.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "3px",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp
                        )

                        Slider(
                            value = roi.radius,
                            onValueChange = { newRadius ->
                                onRoiUpdated(roi.copy(radius = newRadius))
                            },
                            valueRange = 0.02f..0.30f,
                            modifier = Modifier
                                .weight(1f)
                                .height(26.dp)
                                .padding(horizontal = 6.dp)
                                .testTag("roi_size_slider")
                        )

                        Text(
                            text = "80px",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Icon(
                            imageVector = Icons.Default.FiberManualRecord,
                            contentDescription = "Max Brush Size (80px)",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                is RoiConfiguration.Rectangle -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CropFree,
                            contentDescription = "Min Box",
                            modifier = Modifier.size(11.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Small",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp
                        )

                        Slider(
                            value = roi.dimensions.width,
                            onValueChange = { newDim ->
                                onRoiUpdated(
                                    roi.copy(dimensions = Size(newDim, newDim))
                                )
                            },
                            valueRange = 0.06f..0.50f,
                            modifier = Modifier
                                .weight(1f)
                                .height(26.dp)
                                .padding(horizontal = 6.dp)
                                .testTag("roi_size_slider")
                        )

                        Text(
                            text = "Large",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Icon(
                            imageVector = Icons.Default.CropFree,
                            contentDescription = "Max Box",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                is RoiConfiguration.Freehand -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 1.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (roi.isClosed) "Freehand region locked • Drag to reposition" else "Draw directly on preview to sample area",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }
    }
}
