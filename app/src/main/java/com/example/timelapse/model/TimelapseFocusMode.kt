package com.example.timelapse.model

enum class TimelapseFocusMode(val displayName: String, val shortDesc: String) {
    AUTO("Auto (Continuous)", "Continuous auto-focus for general bench observations"),
    MACRO("Macro (Close-up)", "Locked close-range focus for petri dishes, crystals & tubes"),
    INFINITY("Infinity (Far)", "Fixed distant focus for room views & fume hood wide angles")
}
