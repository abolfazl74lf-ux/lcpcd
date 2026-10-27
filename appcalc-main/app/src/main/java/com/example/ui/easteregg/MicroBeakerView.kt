package com.example.ui.easteregg

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/**
 * Renders the minimalist 1 mL glass micro-beaker icon.
 * Hitbox constraint: Exactly 20x22 dp.
 * Resting state: Opacity 0.45 with subtle cyan shimmer.
 * On collect: Scale and rotate exit animation.
 */
@Composable
fun MicroBeakerIcon(
    modifier: Modifier = Modifier,
    onCollect: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    var isCollecting by remember { mutableStateOf(false) }

    val animScale = remember { Animatable(1f) }
    val animRotation = remember { Animatable(0f) }
    val animAlpha = remember { Animatable(0.45f) }

    // Subtle ambient shimmer transition on idle
    val infiniteTransition = rememberInfiniteTransition(label = "micro_beaker_shimmer")
    val shimmerAlpha by infiniteTransition.animateFloat(
        initialValue = 0.40f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmer_alpha"
    )
    val glowOffset by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 25f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_offset"
    )

    val currentAlpha = if (isCollecting) animAlpha.value else shimmerAlpha

    Box(
        modifier = modifier
            .size(width = 20.dp, height = 22.dp)
            .graphicsLayer {
                scaleX = animScale.value
                scaleY = animScale.value
                rotationZ = animRotation.value
                alpha = currentAlpha
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = !isCollecting
            ) {
                if (!isCollecting) {
                    isCollecting = true
                    coroutineScope.launch {
                        // Discovery celebration sequence: scale up, tilt, and fade out
                        launch {
                            animScale.animateTo(
                                targetValue = 1.45f,
                                animationSpec = tween(120, easing = FastOutSlowInEasing)
                            )
                            animScale.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(230, easing = FastOutSlowInEasing)
                            )
                        }
                        launch {
                            animRotation.animateTo(
                                targetValue = 42f,
                                animationSpec = tween(350, easing = FastOutSlowInEasing)
                            )
                        }
                        launch {
                            animAlpha.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(80)
                            )
                            animAlpha.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(270)
                            )
                        }
                        kotlinx.coroutines.delay(360)
                        onCollect()
                    }
                }
            }
            .testTag("lab_hunt_micro_beaker")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // 1. Cyan/Blue Liquid Layer with Meniscus (50% full ~ 0.5 mL)
            val liquidTopY = h * 0.48f
            val liquidPath = Path().apply {
                moveTo(w * 0.22f, liquidTopY)
                // Meniscus curve dipping in center
                quadraticTo(
                    w * 0.50f, liquidTopY + (h * 0.05f),
                    w * 0.78f, liquidTopY
                )
                lineTo(w * 0.78f, h * 0.82f)
                quadraticTo(w * 0.78f, h * 0.92f, w * 0.65f, h * 0.92f)
                lineTo(w * 0.35f, h * 0.92f)
                quadraticTo(w * 0.22f, h * 0.92f, w * 0.22f, h * 0.82f)
                close()
            }
            drawPath(
                path = liquidPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF38BDF8).copy(alpha = 0.75f),
                        Color(0xFF0284C7).copy(alpha = 0.90f)
                    ),
                    startY = liquidTopY,
                    endY = h * 0.92f
                )
            )

            // 2. Glass Outline (1 mL Cylinder with Beaker Lip and Pour Spout)
            val glassPath = Path().apply {
                // Pour spout top-left
                moveTo(w * 0.12f, h * 0.14f)
                lineTo(w * 0.24f, h * 0.18f)
                // Left glass wall
                lineTo(w * 0.22f, h * 0.82f)
                // Rounded bottom-left
                quadraticTo(w * 0.22f, h * 0.94f, w * 0.34f, h * 0.94f)
                // Flat bottom
                lineTo(w * 0.66f, h * 0.94f)
                // Rounded bottom-right
                quadraticTo(w * 0.78f, h * 0.94f, w * 0.78f, h * 0.82f)
                // Right glass wall
                lineTo(w * 0.78f, h * 0.18f)
                // Right lip
                lineTo(w * 0.84f, h * 0.15f)
            }
            drawPath(
                path = glassPath,
                color = Color(0xFFCBD5E1),
                style = Stroke(width = 1.35.dp.toPx(), cap = StrokeCap.Round)
            )

            // Beaker top opening rim
            drawOval(
                color = Color(0xFF94A3B8),
                topLeft = Offset(w * 0.20f, h * 0.14f),
                size = Size(w * 0.58f, h * 0.08f),
                style = Stroke(width = 1.1.dp.toPx())
            )

            // 3. Graduation Lines (0.2 mL, 0.5 mL, 1.0 mL)
            val lineStroke = 1.0.dp.toPx()
            val markColor = Color(0xFFF1F5F9).copy(alpha = 0.85f)

            // 1.0 mL mark (near top)
            drawLine(
                color = markColor,
                start = Offset(w * 0.22f, h * 0.32f),
                end = Offset(w * 0.44f, h * 0.32f),
                strokeWidth = lineStroke
            )
            // 0.5 mL mark (middle)
            drawLine(
                color = markColor,
                start = Offset(w * 0.22f, h * 0.52f),
                end = Offset(w * 0.48f, h * 0.52f),
                strokeWidth = lineStroke
            )
            // 0.2 mL mark (lower)
            drawLine(
                color = markColor,
                start = Offset(w * 0.22f, h * 0.72f),
                end = Offset(w * 0.38f, h * 0.72f),
                strokeWidth = lineStroke
            )

            // 4. Subtle Glass Specular Reflection Highlight
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.6f),
                        Color.White.copy(alpha = 0.0f)
                    ),
                    startY = h * 0.22f,
                    endY = h * 0.75f
                ),
                start = Offset(w * 0.72f, h * 0.24f),
                end = Offset(w * 0.72f, h * 0.75f),
                strokeWidth = 1.1.dp.toPx()
            )
        }
    }
}

/**
 * Non-intrusive container overlay that places the micro-beaker at the specified anchor point.
 * Ensures pointer-events: none on wrapper Box so underlying inputs and buttons receive all taps.
 */
@Composable
fun MicroBeakerOverlay(
    anchor: MicroBeakerAnchor,
    onCollect: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = anchor.alignment
    ) {
        MicroBeakerIcon(
            modifier = Modifier.offset(x = anchor.offsetX, y = anchor.offsetY),
            onCollect = onCollect
        )
    }
}
