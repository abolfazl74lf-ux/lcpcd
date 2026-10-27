package com.example

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class LabCalcApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        try {
            com.example.ui.wellness.timeline.LabTimelineSessionManager.init(this)
        } catch (_: Throwable) {}

        // Initialize heavy libraries asynchronously to avoid blocking the main thread and SurfaceSyncGroup during cold start
        CoroutineScope(Dispatchers.IO).launch {
            try {
                com.tom_roush.pdfbox.android.PDFBoxResourceLoader.init(this@LabCalcApplication)
            } catch (_: Throwable) {}
        }
    }
}
