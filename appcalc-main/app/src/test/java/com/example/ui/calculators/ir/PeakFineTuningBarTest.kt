package com.example.ui.calculators.ir

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.ir.FtIrPeak
import com.example.ui.calculators.ir.digitizer.PeakFineTuningBar
import com.example.ui.theme.MyApplicationTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PeakFineTuningBarTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun peakFineTuningBar_whenPeakSelected_displaysValueAndHandlesActions() {
        var nudgedDelta: Int? = null
        var deleted = false
        var closed = false

        val testPeak = FtIrPeak(
            id = "test-peak-1",
            wavenumber = 3180f,
            transmission = 85f
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                PeakFineTuningBar(
                    selectedPeak = testPeak,
                    onNudge = { nudgedDelta = it },
                    onDelete = { deleted = true },
                    onClose = { closed = true }
                )
            }
        }

        // 1. Verify Active Peak Value Display (e.g., "3,180 cm⁻¹")
        composeTestRule.onNodeWithTag("peak_fine_tuning_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("peak_value_display").assertIsDisplayed()
        composeTestRule.onNodeWithText("3,180 cm⁻¹").assertIsDisplayed()

        // 2. Verify Micro-Nudge Buttons [-10], [-1], [+1], [+10]
        composeTestRule.onNodeWithTag("nudge_button_-10").assertIsDisplayed().performClick()
        assertEquals(-10, nudgedDelta)

        composeTestRule.onNodeWithTag("nudge_button_-1").assertIsDisplayed().performClick()
        assertEquals(-1, nudgedDelta)

        composeTestRule.onNodeWithTag("nudge_button_+1").assertIsDisplayed().performClick()
        assertEquals(1, nudgedDelta)

        composeTestRule.onNodeWithTag("nudge_button_+10").assertIsDisplayed().performClick()
        assertEquals(10, nudgedDelta)

        // 3. Verify Quick Delete Button
        composeTestRule.onNodeWithTag("delete_peak_button").assertIsDisplayed().performClick()
        assertTrue(deleted)

        // 4. Verify Close/Deselect Button
        composeTestRule.onNodeWithTag("close_fine_tuning_bar_button").assertIsDisplayed().performClick()
        assertTrue(closed)
    }

    @Test
    fun peakFineTuningBar_whenNullPeak_doesNotDisplay() {
        composeTestRule.setContent {
            MyApplicationTheme {
                PeakFineTuningBar(
                    selectedPeak = null,
                    onNudge = {},
                    onDelete = {},
                    onClose = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("peak_fine_tuning_bar").assertDoesNotExist()
    }
}
