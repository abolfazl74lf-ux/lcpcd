package com.example.ui.workflow

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.dp
import kotlin.math.max

@Composable
fun TreeBranchLayout(
    modifier: Modifier = Modifier,
    lineColor: androidx.compose.ui.graphics.Color,
    content: @Composable () -> Unit
) {
    Layout(
        content = content,
        modifier = modifier
    ) { measurables, constraints ->
        val placeables = measurables.map { it.measure(constraints) }
        val width = placeables.maxOfOrNull { it.width } ?: 0
        val height = placeables.sumOf { it.height }
        
        layout(width, height) {
            var yPosition = 0
            val childCenters = mutableListOf<Int>()
            
            placeables.forEach { placeable ->
                placeable.placeRelative(x = 0, y = yPosition)
                childCenters.add(yPosition + placeable.height / 2)
                yPosition += placeable.height
            }
        }
    }
}
