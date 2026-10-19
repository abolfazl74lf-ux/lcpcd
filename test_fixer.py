import sys
import re

with open("app/src/test/java/com/example/PhAnalyzerTest.kt", "r") as f:
    content = f.read()

# Just reset it
content = """package com.example

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import androidx.test.core.app.ApplicationProvider
import com.example.ui.calculators.phstrip.PhAnalyzerViewModel
import com.example.ui.calculators.phstrip.RgbColor

@RunWith(RobolectricTestRunner::class)
class PhAnalyzerTest {

    @Test
    fun testDefaultCalibrationLoaded() {
        val viewModel = PhAnalyzerViewModel(ApplicationProvider.getApplicationContext(), numRows = 4)
        assertTrue("References should be loaded by default", viewModel.isCalibrated.value)
        val refs = viewModel.references.value
        assertTrue("Should have default references", refs.isNotEmpty())
    }

    @Test
    fun testBasicPrediction() {
        val viewModel = PhAnalyzerViewModel(ApplicationProvider.getApplicationContext(), numRows = 4)
        
        // Use a color that is exactly pH 7.0 in the default universal strip
        // From Universal chart: 7.0 is roughly Orange, Olive, Olive, Orange
        // RgbColor(230, 140, 50), RgbColor(130, 150, 60), RgbColor(140, 160, 60), RgbColor(210, 140, 50)
        
        val testColors = listOf(
            RgbColor(230, 140, 50),
            RgbColor(130, 150, 60),
            RgbColor(140, 160, 60),
            RgbColor(210, 140, 50)
        )
        
        val result = viewModel.predict(testColors, k = 1)
        assertNotNull("Prediction should not be null", result)
        assertEquals(7.0, result!!.predictedPh, 1.0)
    }
}
"""

with open("app/src/test/java/com/example/PhAnalyzerTest.kt", "w") as f:
    f.write(content)
