package com.example.model

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import java.util.UUID

/**
 * Represents a single continuous freehand pencil/brush stroke drawn on the canvas.
 * @param id Unique identifier for the drawn path
 * @param points Raw touch points mapped to local canvas coordinates
 * @param color Stroke color
 * @param strokeWidth Line thickness in canvas pixels
 */
data class DrawnPath(
    val id: String = UUID.randomUUID().toString(),
    val points: List<Offset>,
    val color: Color,
    val strokeWidth: Float
)
