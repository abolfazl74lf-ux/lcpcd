package com.example.colorimeter

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterCenterFocus
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoiControlBar(
    roi: RoiConfiguration,
    onRoiUpdated: (RoiConfiguration) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(16.dp)),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
        tonalElevation = 4.dp
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth()
            ) {
                SegmentedButton(
                    selected = roi.shapeType == RoiShapeType.CIRCLE && (roi as? RoiConfiguration.Circle)?.radius == 0.05f,
                    onClick = { onRoiUpdated(RoiConfiguration.Circle(radius = 0.05f)) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 4)
                ) {
                    Icon(Icons.Default.FilterCenterFocus, contentDescription = "Point")
                }
                SegmentedButton(
                    selected = roi.shapeType == RoiShapeType.CIRCLE && (roi as? RoiConfiguration.Circle)?.radius != 0.05f,
                    onClick = { onRoiUpdated(RoiConfiguration.Circle(radius = 0.2f)) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 4)
                ) {
                    Icon(Icons.Default.RadioButtonUnchecked, contentDescription = "Circle")
                }
                SegmentedButton(
                    selected = roi.shapeType == RoiShapeType.RECTANGLE,
                    onClick = { onRoiUpdated(RoiConfiguration.Rectangle()) },
                    shape = SegmentedButtonDefaults.itemShape(index = 2, count = 4)
                ) {
                    Icon(Icons.Default.CropFree, contentDescription = "Rectangle")
                }
                SegmentedButton(
                    selected = roi.shapeType == RoiShapeType.FREEHAND,
                    onClick = { onRoiUpdated(RoiConfiguration.Freehand()) },
                    shape = SegmentedButtonDefaults.itemShape(index = 3, count = 4)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Freehand")
                }
            }

            when (roi) {
                is RoiConfiguration.Circle -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Radius", style = MaterialTheme.typography.labelMedium)
                        Spacer(modifier = Modifier.width(8.dp))
                        Slider(
                            value = roi.radius,
                            onValueChange = { onRoiUpdated(roi.copy(radius = it)) },
                            valueRange = 0.05f..0.5f,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                is RoiConfiguration.Rectangle -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Scale", style = MaterialTheme.typography.labelMedium)
                        Spacer(modifier = Modifier.width(8.dp))
                        Slider(
                            value = roi.dimensions.width,
                            onValueChange = { 
                                onRoiUpdated(roi.copy(dimensions = androidx.compose.ui.geometry.Size(it, it))) 
                            },
                            valueRange = 0.1f..0.8f,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                is RoiConfiguration.Freehand -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (roi.isClosed) "Region captured" else "Draw on screen to capture region",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Button(
                            onClick = { onRoiUpdated(RoiConfiguration.Freehand()) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text("Clear", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}
