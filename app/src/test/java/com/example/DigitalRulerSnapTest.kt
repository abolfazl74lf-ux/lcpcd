package com.example

import androidx.compose.ui.geometry.Offset
import com.example.ui.calculators.ruler.calculateSnappedEndPoint
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.hypot
import kotlin.math.sqrt

class DigitalRulerSnapTest {

    @Test
    fun testSnapToHorizontal() {
        val start = Offset(100f, 100f)
        // Drag slightly tilted (10 degrees off horizontal)
        val current = Offset(200f, 115f)
        val snapped = calculateSnappedEndPoint(start, current)

        // Snapped point should be strictly horizontal: Y == start.Y
        assertEquals(start.y, snapped.y, 0.01f)
        // Distance should be preserved
        val origDist = hypot(current.x - start.x, current.y - start.y)
        val snappedDist = hypot(snapped.x - start.x, snapped.y - start.y)
        assertEquals(origDist, snappedDist, 0.01f)
    }

    @Test
    fun testSnapToVertical() {
        val start = Offset(100f, 100f)
        // Drag slightly tilted (5 degrees off vertical downwards)
        val current = Offset(108f, 250f)
        val snapped = calculateSnappedEndPoint(start, current)

        // Snapped point should be strictly vertical: X == start.X
        assertEquals(start.x, snapped.x, 0.01f)
        // Distance should be preserved
        val origDist = hypot(current.x - start.x, current.y - start.y)
        val snappedDist = hypot(snapped.x - start.x, snapped.y - start.y)
        assertEquals(origDist, snappedDist, 0.01f)
    }

    @Test
    fun testSnapTo45DegreeDiagonal() {
        val start = Offset(50f, 50f)
        // Drag close to 45 degrees
        val current = Offset(155f, 145f)
        val snapped = calculateSnappedEndPoint(start, current)

        val deltaX = snapped.x - start.x
        val deltaY = snapped.y - start.y
        // At 45 degrees, deltaX == deltaY
        assertEquals(deltaX, deltaY, 0.01f)

        val origDist = hypot(current.x - start.x, current.y - start.y)
        val snappedDist = hypot(snapped.x - start.x, snapped.y - start.y)
        assertEquals(origDist, snappedDist, 0.01f)
    }

    @Test
    fun testSnapTo135DegreeDiagonal() {
        val start = Offset(200f, 50f)
        // Drag up-left close to 135 degrees (or down-left)
        val current = Offset(105f, 145f)
        val snapped = calculateSnappedEndPoint(start, current)

        val deltaX = snapped.x - start.x
        val deltaY = snapped.y - start.y
        // At 135 degrees (down-left), -deltaX == deltaY
        assertEquals(-deltaX, deltaY, 0.01f)

        val origDist = hypot(current.x - start.x, current.y - start.y)
        val snappedDist = hypot(snapped.x - start.x, snapped.y - start.y)
        assertEquals(origDist, snappedDist, 0.01f)
    }
}
