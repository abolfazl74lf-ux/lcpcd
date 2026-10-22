package com.example

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import com.example.ui.calculators.ruler.ParticleAnalyzer
import com.example.ui.calculators.ruler.ParticleDetectionParams
import com.example.ui.calculators.ruler.ParticleRecord
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ParticleAnalyzerTest {

    private fun createSyntheticTestBitmap(
        width: Int,
        height: Int,
        backgroundColor: Int,
        drawParticles: (Bitmap) -> Unit
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val initialPixels = IntArray(width * height) { backgroundColor }
        bitmap.setPixels(initialPixels, 0, width, 0, 0, width, height)
        drawParticles(bitmap)
        return bitmap
    }

    private fun drawDisk(bitmap: Bitmap, cx: Int, cy: Int, radius: Int, color: Int) {
        val rSq = radius * radius
        val minY = (cy - radius).coerceAtLeast(0)
        val maxY = (cy + radius).coerceAtMost(bitmap.height - 1)
        val minX = (cx - radius).coerceAtLeast(0)
        val maxX = (cx + radius).coerceAtMost(bitmap.width - 1)

        for (y in minY..maxY) {
            val dy = y - cy
            for (x in minX..maxX) {
                val dx = x - cx
                if (dx * dx + dy * dy <= rSq) {
                    bitmap.setPixel(x, y, color)
                }
            }
        }
    }

    @Test
    fun testTwoTouchingParticlesSeparation() = runBlocking {
        val width = 200
        val height = 200
        val darkColor = Color.rgb(20, 20, 20)
        val whiteColor = Color.rgb(250, 250, 250)

        val bitmap = createSyntheticTestBitmap(width, height, whiteColor) { bmp ->
            // Particle 1: center at (70, 100), radius 20
            drawDisk(bmp, 70, 100, 20, darkColor)
            // Particle 2: center at (108, 100), radius 20 (touching)
            drawDisk(bmp, 108, 100, 20, darkColor)
        }

        // Calibration factor: 2 pixels per nm -> diameter should be ~20 nm
        val pixelsPerNm = 2.0f
        val params = ParticleDetectionParams(
            minRadiusPx = 5f,
            maxRadiusPx = 50f,
            sensitivity = 0.5f,
            separationFactor = 0.70f,
            circularityThreshold = 0.35f
        )

        val detected = ParticleAnalyzer.autoDetectParticles(
            bitmap = bitmap,
            pixelsPerUnit = pixelsPerNm,
            params = params
        )

        assertEquals("Cluster should be separated into 2 individual particles", 2, detected.size)

        // Check that centers are near (70, 100) and (108, 100)
        val sortedByX = detected.sortedBy { it.x }
        assertTrue("First particle center near 70, was ${sortedByX[0].x}", sortedByX[0].x in 65f..75f)
        assertTrue("Second particle center near 108, was ${sortedByX[1].x}", sortedByX[1].x in 103f..113f)

        // Check real-world diameter (~20 nm) and irregular contour points
        assertEquals(20f, sortedByX[0].diameterRealWorld, 5f)
        assertEquals(20f, sortedByX[1].diameterRealWorld, 5f)
        assertTrue("Detected particles must include OpenCV contour outline points", sortedByX[0].contourPoints.size >= 3)
        assertTrue("Detected particles must include OpenCV contour outline points", sortedByX[1].contourPoints.size >= 3)
    }

    @Test
    fun testNoiseSpecksRejection() = runBlocking {
        val width = 100
        val height = 100
        val darkColor = Color.rgb(10, 10, 10)
        val whiteColor = Color.rgb(250, 250, 250)

        val bitmap = createSyntheticTestBitmap(width, height, whiteColor) { bmp ->
            // Draw tiny 1-2 pixel noise specks (well below minRadiusPx = 6)
            bmp.setPixel(10, 10, darkColor)
            bmp.setPixel(50, 50, darkColor)
            drawDisk(bmp, 80, 80, 2, darkColor)
        }

        val detected = ParticleAnalyzer.autoDetectParticles(
            bitmap = bitmap,
            pixelsPerUnit = 1.0f,
            params = ParticleDetectionParams(minRadiusPx = 6f)
        )

        assertTrue("Noise specks below minRadius must be rejected. Detected: $detected", detected.isEmpty())
    }

    @Test
    fun testFreehandLassoEquivalentDiameter() {
        // Draw a 40x40 square lasso loop around a non-spherical particle (Area = 1600 px^2)
        val lassoLoop = listOf(
            androidx.compose.ui.geometry.Offset(100f, 100f),
            androidx.compose.ui.geometry.Offset(140f, 100f),
            androidx.compose.ui.geometry.Offset(140f, 140f),
            androidx.compose.ui.geometry.Offset(100f, 140f)
        )
        val particle = ParticleAnalyzer.createParticleFromLasso(
            lassoBitmapPoints = lassoLoop,
            nextId = 5,
            pixelsPerUnit = 2.0f
        )
        assertNotNull(particle)
        assertTrue(particle!!.isManual)
        assertEquals(4, particle.contourPoints.size)
        assertEquals(120f, particle.x, 1f)
        assertEquals(120f, particle.y, 1f)
        // Equivalent diameter for Area ~ 1600..1680 px^2 at 2 px/nm is ~22.6 nm
        assertEquals(22.8f, particle.diameterRealWorld, 2.0f)
    }

    @Test
    fun testSummaryAndCsvGeneration() {
        val particles = listOf(
            ParticleRecord(1, 100f, 100f, 20f, 40f, isManual = false),
            ParticleRecord(2, 200f, 200f, 15f, 30f, isManual = true)
        )

        val summary = ParticleAnalyzer.computeSummary(
            particles = particles,
            unit = "nm",
            pixelsPerUnit = 1.0f
        )

        assertEquals(2, summary.count)
        assertEquals(35f, summary.meanDiameter, 0.01f)
        assertEquals(30f, summary.minDiameter, 0.01f)
        assertEquals(40f, summary.maxDiameter, 0.01f)

        val csv = ParticleAnalyzer.generateCsv(summary)
        assertTrue(csv.contains("Particle_ID,Center_X_px,Center_Y_px,Radius_px,Diameter_nm,Type"))
        assertTrue(csv.contains("Auto"))
        assertTrue(csv.contains("Manual"))
        assertTrue(csv.contains("Total Count: 2"))
    }
}
