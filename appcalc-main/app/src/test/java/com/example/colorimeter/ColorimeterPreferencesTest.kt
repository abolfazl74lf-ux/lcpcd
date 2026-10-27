package com.example.colorimeter

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorimeterPreferencesTest {

    @Test
    fun testDefaultPreferencesValues() {
        val defaultPrefs = ColorimeterPreferences()
        assertEquals(ReticleShape.CIRCLE, defaultPrefs.reticleShape)
        assertEquals(0.12f, defaultPrefs.reticleSize, 0.001f)
        assertEquals(ColorimeterInputMode.LIVE_CAMERA, defaultPrefs.inputMode)
        assertEquals(CameraFacing.BACK, defaultPrefs.cameraFacing)
        assertFalse(defaultPrefs.torchEnabled)
        assertEquals(0, defaultPrefs.exposureCompensationIndex)
        assertEquals(0.0f, defaultPrefs.exposureCompensationEv, 0.001f)
        assertEquals(ColorimeterFocusMode.AUTO, defaultPrefs.focusMode)
    }

    @Test
    fun testPreferencesModifications() {
        val updated = ColorimeterPreferences(
            reticleShape = ReticleShape.BOX,
            reticleSize = 0.25f,
            inputMode = ColorimeterInputMode.FROM_IMAGE,
            cameraFacing = CameraFacing.FRONT,
            torchEnabled = true,
            exposureCompensationIndex = 3,
            exposureCompensationEv = 0.5f,
            focusMode = ColorimeterFocusMode.MACRO
        )

        assertEquals(ReticleShape.BOX, updated.reticleShape)
        assertEquals(0.25f, updated.reticleSize, 0.001f)
        assertEquals(ColorimeterInputMode.FROM_IMAGE, updated.inputMode)
        assertEquals(CameraFacing.FRONT, updated.cameraFacing)
        assertTrue(updated.torchEnabled)
        assertEquals(3, updated.exposureCompensationIndex)
        assertEquals(0.5f, updated.exposureCompensationEv, 0.001f)
        assertEquals(ColorimeterFocusMode.MACRO, updated.focusMode)
    }

    @Test
    fun testReticleShapeEnums() {
        assertEquals("Point (1px)", ReticleShape.POINT.displayName)
        assertEquals("Circle Area", ReticleShape.CIRCLE.displayName)
        assertEquals("Box Area", ReticleShape.BOX.displayName)
        assertEquals("Custom Freehand", ReticleShape.FREEHAND.displayName)
    }

    @Test
    fun testFocusModeEnums() {
        assertEquals("Auto (Continuous)", ColorimeterFocusMode.AUTO.displayName)
        assertEquals("Macro (Close-up)", ColorimeterFocusMode.MACRO.displayName)
        assertEquals("Infinity (Far)", ColorimeterFocusMode.INFINITY.displayName)
    }
}
