package com.example.colorimeter

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size

enum class RoiShapeType {
    CIRCLE, RECTANGLE, FREEHAND
}

sealed class RoiConfiguration {
    abstract val shapeType: RoiShapeType
    abstract var center: Offset // normalized 0.0 to 1.0

    abstract val samplingSize: Float
    abstract fun copyWithCenter(newCenter: Offset): RoiConfiguration
    abstract fun copyWithSize(newSize: Float): RoiConfiguration

    data class Circle(
        override var center: Offset = Offset(0.5f, 0.5f),
        var radius: Float = 0.1f // normalized 0.0 to 1.0 (relative to min(width, height))
    ) : RoiConfiguration() {
        override val shapeType: RoiShapeType = RoiShapeType.CIRCLE
        override val samplingSize: Float get() = radius
        override fun copyWithCenter(newCenter: Offset): Circle = copy(center = newCenter, radius = radius)
        override fun copyWithSize(newSize: Float): Circle = copy(radius = newSize)
    }

    data class Rectangle(
        override var center: Offset = Offset(0.5f, 0.5f),
        var dimensions: Size = Size(0.2f, 0.2f) // normalized width, height
    ) : RoiConfiguration() {
        override val shapeType: RoiShapeType = RoiShapeType.RECTANGLE
        override val samplingSize: Float get() = dimensions.width
        override fun copyWithCenter(newCenter: Offset): Rectangle = copy(center = newCenter, dimensions = dimensions)
        override fun copyWithSize(newSize: Float): Rectangle = copy(dimensions = Size(newSize, newSize))
    }

    data class Freehand(
        override var center: Offset = Offset(0.5f, 0.5f),
        var pathPoints: List<Offset> = emptyList(), // normalized points relative to bounds
        var isClosed: Boolean = false
    ) : RoiConfiguration() {
        override val shapeType: RoiShapeType = RoiShapeType.FREEHAND
        override val samplingSize: Float get() = 0f
        override fun copyWithCenter(newCenter: Offset): Freehand = copy(center = newCenter)
        override fun copyWithSize(newSize: Float): Freehand = this
    }
}
