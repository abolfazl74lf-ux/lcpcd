package com.example.timelapse

import com.example.timelapse.ui.TimelapseConfig
import org.junit.Assert.assertEquals
import org.junit.Test

class TimelapseConfigTest {

    @Test
    fun testDefaultCalculations() {
        val config = TimelapseConfig(intervalSeconds = 10, durationMinutes = 60)
        // 60 minutes * 60 = 3600s / 10s = 360 photos
        assertEquals(360, config.totalPhotos)
        assertEquals(12.0f, config.videoDurationSecAt30Fps, 0.01f)
        assertEquals("1h", config.formattedDuration)
        assertEquals("10s", config.formattedInterval)
    }

    @Test
    fun test24HourMaximumCalculations() {
        // 24 hours = 1440 minutes
        val config = TimelapseConfig(intervalSeconds = 30, durationMinutes = 1440)
        // 1440 * 60 = 86400s / 30s = 2880 photos
        assertEquals(2880, config.totalPhotos)
        assertEquals(96.0f, config.videoDurationSecAt30Fps, 0.01f)
        assertEquals("24h", config.formattedDuration)
        assertEquals("30s", config.formattedInterval)
    }

    @Test
    fun testCustomIntervalAndDurationFormatting() {
        val config = TimelapseConfig(intervalSeconds = 90, durationMinutes = 150)
        // 150 min = 2h 30m
        assertEquals("2h 30m", config.formattedDuration)
        // 90 sec = 1m 30s
        assertEquals("1m 30s", config.formattedInterval)
        // 150 * 60 = 9000s / 90s = 100 photos
        assertEquals(100, config.totalPhotos)
        assertEquals(100 / 30f, config.videoDurationSecAt30Fps, 0.01f)
    }

    @Test
    fun testFocusModeOptions() {
        val defaultConfig = TimelapseConfig()
        assertEquals(com.example.timelapse.model.TimelapseFocusMode.AUTO, defaultConfig.focusMode)

        val macroConfig = defaultConfig.copy(focusMode = com.example.timelapse.model.TimelapseFocusMode.MACRO)
        assertEquals(com.example.timelapse.model.TimelapseFocusMode.MACRO, macroConfig.focusMode)
        assertEquals("Macro (Close-up)", macroConfig.focusMode.displayName)

        val infinityConfig = defaultConfig.copy(focusMode = com.example.timelapse.model.TimelapseFocusMode.INFINITY)
        assertEquals(com.example.timelapse.model.TimelapseFocusMode.INFINITY, infinityConfig.focusMode)
        assertEquals("Infinity (Far)", infinityConfig.focusMode.displayName)
    }

    @Test
    fun testOutputFpsVideoDurationCalculation() {
        // 360 photos (10s interval over 60m)
        val config24 = TimelapseConfig(intervalSeconds = 10, durationMinutes = 60, outputFps = 24)
        assertEquals(360, config24.totalPhotos)
        assertEquals(15.0f, config24.estimatedVideoSeconds, 0.01f)

        val config30 = TimelapseConfig(intervalSeconds = 10, durationMinutes = 60, outputFps = 30)
        assertEquals(12.0f, config30.estimatedVideoSeconds, 0.01f)

        val config60 = TimelapseConfig(intervalSeconds = 10, durationMinutes = 60, outputFps = 60)
        assertEquals(6.0f, config60.estimatedVideoSeconds, 0.01f)
    }
}
