package com.example.ui.safety

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Official GHS Red
val GhsRed = Color(0xFFD32F2F)

/**
 * Diamond polygon shape for click bounds and touch targeting
 */
val GhsDiamondShape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    moveTo(w / 2f, 0f)
    lineTo(w, h / 2f)
    lineTo(w / 2f, h)
    lineTo(0f, h / 2f)
    close()
}

/**
 * A physical GHS Diamond Pictogram tile:
 * - Red diamond border (2.5dp stroke, #D32F2F)
 * - Pure white background
 * - Shadow elevation (~3dp)
 * - Centered, unrotated vector pictogram
 * - Micro-interaction: scale down animation (0.90f) and ripple on tap
 */
@Composable
fun GhsDiamondTile(
    item: GhsHazardItem,
    size: Dp = 72.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1.0f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 450f),
        label = "diamond_scale"
    )

    Box(
        modifier = modifier
            .size(size)
            .scale(scale)
            .testTag("ghs_tile_${item.code.lowercase()}")
            .clip(GhsDiamondShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, radius = size / 1.5f),
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        // 1. Shadowed Diamond Canvas
        Canvas(
            modifier = Modifier.size(size)
        ) {
            val w = this.size.width
            val h = this.size.height
            val strokeW = 2.5.dp.toPx()
            val margin = strokeW / 2f + 1.dp.toPx()

            val diamondPath = Path().apply {
                moveTo(w / 2f, margin)
                lineTo(w - margin, h / 2f)
                lineTo(w / 2f, h - margin)
                lineTo(margin, h / 2f)
                close()
            }

            // Outer soft drop shadow (intensifies on touch/idle)
            val shadowElevation = if (isPressed) 1.dp.toPx() else 3.dp.toPx()
            val shadowAlpha = if (isPressed) 0.08f else 0.18f
            val shadowMargin = margin + 1.dp.toPx()
            val shadowPath = Path().apply {
                moveTo(w / 2f, shadowMargin + shadowElevation)
                lineTo(w - shadowMargin, h / 2f + shadowElevation)
                lineTo(w / 2f, h - shadowMargin + shadowElevation)
                lineTo(shadowMargin, h / 2f + shadowElevation)
                close()
            }
            drawPath(shadowPath, color = Color.Black.copy(alpha = shadowAlpha))

            // White diamond body
            drawPath(diamondPath, color = Color.White)

            // Crisp GHS Red diamond border
            drawPath(
                diamondPath,
                color = GhsRed,
                style = Stroke(width = strokeW)
            )
        }

        // 2. Centered vector pictogram (unrotated)
        val iconSize = size * 0.54f
        Box(
            modifier = Modifier.size(iconSize),
            contentAlignment = Alignment.Center
        ) {
            GhsVectorPictogram(
                iconType = item.iconType,
                tint = Color(0xFF1E1E1E)
            )
        }
    }
}
