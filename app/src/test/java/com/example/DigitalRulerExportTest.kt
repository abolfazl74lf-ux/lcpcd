package com.example

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.geometry.Offset
import com.example.ui.calculators.ruler.Particle
import com.example.ui.calculators.ruler.ParticleRecord
import com.example.ui.calculators.ruler.generateAnnotatedBitmap
import com.example.ui.calculators.ruler.generateCsvData
import com.example.ui.calculators.ruler.toParticle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class DigitalRulerExportTest {

    @Test
    fun testGenerateCsvData() {
        val particles = listOf(
            Particle(
                id = 1,
                center = Offset(100f, 150f),
                radius = 20f,
                area = 1256.64f,
                diameterNm = 20.456f,
                areaNm2 = 328.789f
            ),
            Particle(
                id = 2,
                center = Offset(300f, 250f),
                radius = 15f,
                area = 706.86f,
                diameterNm = 15.123f,
                areaNm2 = 179.601f
            )
        )

        val csv = generateCsvData(particles)
        val lines = csv.trim().split("\n")

        assertEquals(3, lines.size)
        assertEquals("Particle ID,Diameter (nm),Area (nm^2)", lines[0].trim())
        assertEquals("1,20.46,328.79", lines[1].trim())
        assertEquals("2,15.12,179.60", lines[2].trim())
    }

    @Test
    fun testToParticleConversion() {
        val record = ParticleRecord(
            id = 7,
            x = 80f,
            y = 120f,
            radiusPx = 30f,
            diameterRealWorld = 15.0f,
            areaPx = 2827.4f
        )
        // 2.0 pixels per nm -> radius in nm = 15 nm, area in nm^2 = PI * 15^2 ≈ 706.86 nm^2
        val particle = record.toParticle(pixelsPerUnit = 2.0f)

        assertEquals(7, particle.id)
        assertEquals(80f, particle.center.x, 0.01f)
        assertEquals(120f, particle.center.y, 0.01f)
        assertEquals(15.0f, particle.diameterNm, 0.01f)
        assertEquals(706.86f, particle.areaNm2, 1.0f)
    }

    @Test
    fun testGenerateAnnotatedBitmap() {
        val baseBmp = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888)
        val initialPixels = IntArray(400 * 400) { Color.BLACK }
        baseBmp.setPixels(initialPixels, 0, 400, 0, 0, 400, 400)

        val particles = listOf(
            Particle(
                id = 1,
                center = Offset(100f, 100f),
                radius = 25f,
                area = 1963.5f,
                diameterNm = 25f,
                areaNm2 = 490.87f
            )
        )

        val annotated = generateAnnotatedBitmap(baseBmp, particles)
        assertNotNull("Annotated bitmap must be created", annotated)
        assertEquals(400, annotated.width)
        assertEquals(400, annotated.height)
        assertTrue("Annotated bitmap must be mutable", annotated.isMutable)
    }
}
