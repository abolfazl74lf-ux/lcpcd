package com.example.colorimeter

import androidx.compose.ui.graphics.Color

data class Quad<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

data class ColorAnalysisResult(
    val color: Color,
    val hex: String,
    val rgb: Triple<Int, Int, Int>,
    val hsv: Triple<Float, Float, Float>,
    val cmyk: Quad<Int, Int, Int, Int>,
    val lab: Triple<Double, Double, Double>
)
