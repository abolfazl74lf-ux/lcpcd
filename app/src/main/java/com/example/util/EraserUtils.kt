package com.example.util

import androidx.compose.ui.geometry.Offset
import com.example.model.DrawnPath

/**
 * Utility functions for touch-based eraser detection and geometric hit testing.
 */
object EraserUtils {

    /**
     * Calculates the squared distance from a point [p] to a line segment defined by [v] and [w].
     */
    fun distToSegmentSquared(p: Offset, v: Offset, w: Offset): Float {
        val l2 = (v.x - w.x) * (v.x - w.x) + (v.y - w.y) * (v.y - w.y)
        if (l2 == 0f) {
            val dx = p.x - v.x
            val dy = p.y - v.y
            return dx * dx + dy * dy
        }
        val t = (((p.x - v.x) * (w.x - v.x) + (p.y - v.y) * (w.y - v.y)) / l2).coerceIn(0f, 1f)
        val projX = v.x + t * (w.x - v.x)
        val projY = v.y + t * (w.y - v.y)
        val dx = p.x - projX
        val dy = p.y - projY
        return dx * dx + dy * dy
    }

    /**
     * Determines whether the given [path] intersects an eraser circle centered at [touchPos] with [radius].
     * Considers the path's own stroke width to ensure accurate touch detection.
     */
    fun isPathIntersectingCircle(path: DrawnPath, touchPos: Offset, radius: Float): Boolean {
        val pts = path.points
        if (pts.isEmpty()) return false

        val effectiveRadius = radius + (path.strokeWidth / 2f)
        val effectiveRadiusSq = effectiveRadius * effectiveRadius

        if (pts.size == 1) {
            val dx = pts[0].x - touchPos.x
            val dy = pts[0].y - touchPos.y
            return (dx * dx + dy * dy) <= effectiveRadiusSq
        }

        for (i in 0 until pts.size - 1) {
            val p1 = pts[i]
            val p2 = pts[i + 1]
            if (distToSegmentSquared(touchPos, p1, p2) <= effectiveRadiusSq) {
                return true
            }
        }
        return false
    }

    /**
     * Erases any path intersecting the eraser circle at [touchPos] with [radius].
     * Returns true if any path was removed from the mutable list.
     */
    fun eraseIntersectedFromList(
        pathsList: MutableList<DrawnPath>,
        touchPos: Offset,
        radius: Float
    ): Boolean {
        val toRemove = pathsList.filter { isPathIntersectingCircle(it, touchPos, radius) }
        return if (toRemove.isNotEmpty()) {
            pathsList.removeAll(toRemove)
            true
        } else {
            false
        }
    }
}
