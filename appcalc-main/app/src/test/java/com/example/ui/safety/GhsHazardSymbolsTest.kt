package com.example.ui.safety

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class GhsHazardSymbolsTest {

    @Test
    fun testAllNineGhsSymbolsPresent() {
        assertEquals("Standard GHS must have exactly 9 pictograms", 9, standardGhsHazardItems.size)

        // Verify each icon type is unique and represented
        val iconTypes = standardGhsHazardItems.map { it.iconType }.toSet()
        assertEquals(9, iconTypes.size)

        // Verify codes GHS01 through GHS09 exist
        val codes = standardGhsHazardItems.map { it.code }.toSet()
        for (i in 1..9) {
            val code = "GHS0$i"
            assertTrue("Expected code $code to be present", codes.contains(code))
        }
    }

    @Test
    fun testGhsMetadataCompleteness() {
        standardGhsHazardItems.forEach { item ->
            assertNotNull(item.id)
            assertTrue(item.titleEn.isNotBlank())
            assertTrue(item.title.isNotBlank())
            assertTrue(item.overviewEn.isNotBlank())
            assertTrue(item.overview.isNotBlank())
            assertTrue(item.hazardClasses.isNotEmpty())
            assertTrue(item.precautionaryActions.isNotEmpty())
            assertTrue(item.signalWord == GhsSignalWord.DANGER || item.signalWord == GhsSignalWord.WARNING)
        }
    }
}
