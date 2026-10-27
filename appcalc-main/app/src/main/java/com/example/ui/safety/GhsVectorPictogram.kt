package com.example.ui.safety

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke

@Composable
fun GhsVectorPictogram(
    iconType: GhsIconType,
    modifier: Modifier = Modifier,
    tint: Color = Color(0xFF1E1E1E)
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        when (iconType) {
            GhsIconType.FLAME -> drawFlame(cx, cy, w, h, tint)
            GhsIconType.FLAME_OVER_CIRCLE -> drawFlameOverCircle(cx, cy, w, h, tint)
            GhsIconType.CORROSIVE -> drawCorrosive(cx, cy, w, h, tint)
            GhsIconType.EXPLODING_BOMB -> drawExplodingBomb(cx, cy, w, h, tint)
            GhsIconType.HEALTH_HAZARD -> drawHealthHazard(cx, cy, w, h, tint)
            GhsIconType.SKULL_CROSSBONES -> drawSkullCrossbones(cx, cy, w, h, tint)
            GhsIconType.GAS_CYLINDER -> drawGasCylinder(cx, cy, w, h, tint)
            GhsIconType.EXCLAMATION_MARK -> drawExclamationMark(cx, cy, w, h, tint)
            GhsIconType.ENVIRONMENT -> drawEnvironmental(cx, cy, w, h, tint)
        }
    }
}

// 1. FLAME (GHS02)
private fun DrawScope.drawFlame(cx: Float, cy: Float, w: Float, h: Float, tint: Color) {
    // Ground bar
    drawRoundRect(
        color = tint,
        topLeft = Offset(cx - w * 0.38f, cy + h * 0.32f),
        size = Size(w * 0.76f, h * 0.08f),
        cornerRadius = CornerRadius(h * 0.03f, h * 0.03f)
    )

    // Three rising flame tongues
    val flamePath = Path().apply {
        // Base starting point
        moveTo(cx - w * 0.28f, cy + h * 0.30f)
        // Left flame crest
        cubicTo(
            cx - w * 0.38f, cy + h * 0.05f,
            cx - w * 0.22f, cy - h * 0.12f,
            cx - w * 0.14f, cy - h * 0.02f
        )
        // Center tall plume tip
        cubicTo(
            cx - w * 0.12f, cy - h * 0.22f,
            cx - w * 0.02f, cy - h * 0.40f,
            cx + w * 0.02f, cy - h * 0.40f
        )
        cubicTo(
            cx + w * 0.08f, cy - h * 0.25f,
            cx + w * 0.06f, cy - h * 0.10f,
            cx + w * 0.16f, cy - h * 0.20f
        )
        // Right flame peak
        cubicTo(
            cx + w * 0.28f, cy - h * 0.15f,
            cx + w * 0.35f, cy + h * 0.02f,
            cx + w * 0.26f, cy + h * 0.30f
        )
        close()
    }
    drawPath(flamePath, color = tint, style = Fill)

    // Negative cutout in the center for flame depth
    val innerCutout = Path().apply {
        moveTo(cx - w * 0.08f, cy + h * 0.28f)
        cubicTo(
            cx - w * 0.10f, cy + h * 0.12f,
            cx - w * 0.02f, cy + h * 0.02f,
            cx + w * 0.02f, cy - h * 0.08f
        )
        cubicTo(
            cx + w * 0.08f, cy + h * 0.06f,
            cx + w * 0.08f, cy + h * 0.18f,
            cx + w * 0.06f, cy + h * 0.28f
        )
        close()
    }
    drawPath(innerCutout, color = Color.White, style = Fill)
}

// 2. FLAME OVER CIRCLE / OXIDIZER (GHS03)
private fun DrawScope.drawFlameOverCircle(cx: Float, cy: Float, w: Float, h: Float, tint: Color) {
    val ringCenterY = cy + h * 0.10f
    val ringRadius = w * 0.24f
    val strokeW = w * 0.075f

    // Heavy O-Ring
    drawCircle(
        color = tint,
        radius = ringRadius,
        center = Offset(cx, ringCenterY),
        style = Stroke(width = strokeW)
    )

    // Flame burst emanating from top of the circle
    val flamePath = Path().apply {
        moveTo(cx - w * 0.18f, ringCenterY - ringRadius * 0.7f)
        cubicTo(
            cx - w * 0.30f, cy - h * 0.10f,
            cx - w * 0.15f, cy - h * 0.22f,
            cx - w * 0.10f, cy - h * 0.12f
        )
        // Center crest
        cubicTo(
            cx - w * 0.06f, cy - h * 0.30f,
            cx - w * 0.02f, cy - h * 0.40f,
            cx + w * 0.04f, cy - h * 0.40f
        )
        cubicTo(
            cx + w * 0.10f, cy - h * 0.24f,
            cx + w * 0.12f, cy - h * 0.12f,
            cx + w * 0.22f, cy - h * 0.22f
        )
        // Right crest
        cubicTo(
            cx + w * 0.28f, cy - h * 0.10f,
            cx + w * 0.28f, cy + h * 0.02f,
            cx + w * 0.16f, ringCenterY - ringRadius * 0.7f
        )
        close()
    }
    drawPath(flamePath, color = tint, style = Fill)
}

// 3. CORROSIVE (GHS05)
private fun DrawScope.drawCorrosive(cx: Float, cy: Float, w: Float, h: Float, tint: Color) {
    val strokeW = w * 0.045f

    // Left Test Tube pouring onto metal bar
    val leftTube = Path().apply {
        moveTo(cx - w * 0.38f, cy - h * 0.32f)
        lineTo(cx - w * 0.14f, cy - h * 0.14f)
        lineTo(cx - w * 0.18f, cy - h * 0.08f)
        lineTo(cx - w * 0.42f, cy - h * 0.26f)
        close()
    }
    drawPath(leftTube, color = tint, style = Stroke(width = strokeW, cap = StrokeCap.Round))

    // Right Test Tube pouring onto hand
    val rightTube = Path().apply {
        moveTo(cx + w * 0.38f, cy - h * 0.32f)
        lineTo(cx + w * 0.14f, cy - h * 0.14f)
        lineTo(cx + w * 0.18f, cy - h * 0.08f)
        lineTo(cx + w * 0.42f, cy - h * 0.26f)
        close()
    }
    drawPath(rightTube, color = tint, style = Stroke(width = strokeW, cap = StrokeCap.Round))

    // Droplets from test tubes
    drawCircle(color = tint, radius = w * 0.025f, center = Offset(cx - w * 0.14f, cy - h * 0.02f))
    drawCircle(color = tint, radius = w * 0.025f, center = Offset(cx + w * 0.14f, cy - h * 0.02f))
    drawCircle(color = tint, radius = w * 0.02f, center = Offset(cx - w * 0.14f, cy + h * 0.07f))
    drawCircle(color = tint, radius = w * 0.02f, center = Offset(cx + w * 0.14f, cy + h * 0.07f))

    // Left: Metal Bar with corrosive depression/hole
    val barPath = Path().apply {
        moveTo(cx - w * 0.38f, cy + h * 0.22f)
        lineTo(cx - w * 0.20f, cy + h * 0.22f)
        // Corroded notch
        cubicTo(
            cx - w * 0.18f, cy + h * 0.20f,
            cx - w * 0.14f, cy + h * 0.28f,
            cx - w * 0.10f, cy + h * 0.22f
        )
        lineTo(cx - w * 0.02f, cy + h * 0.22f)
        lineTo(cx - w * 0.02f, cy + h * 0.32f)
        lineTo(cx - w * 0.38f, cy + h * 0.32f)
        close()
    }
    drawPath(barPath, color = tint, style = Fill)

    // Right: Silhouette of Hand with corroded bite
    val handPath = Path().apply {
        moveTo(cx + w * 0.02f, cy + h * 0.25f)
        lineTo(cx + w * 0.10f, cy + h * 0.25f)
        // Corroded crater on flesh
        cubicTo(
            cx + w * 0.12f, cy + h * 0.20f,
            cx + w * 0.15f, cy + h * 0.28f,
            cx + w * 0.18f, cy + h * 0.23f
        )
        // Fingers
        lineTo(cx + w * 0.38f, cy + h * 0.20f)
        lineTo(cx + w * 0.38f, cy + h * 0.28f)
        lineTo(cx + w * 0.24f, cy + h * 0.34f)
        lineTo(cx + w * 0.02f, cy + h * 0.34f)
        close()
    }
    drawPath(handPath, color = tint, style = Fill)
}

// 4. EXPLODING BOMB (GHS01)
private fun DrawScope.drawExplodingBomb(cx: Float, cy: Float, w: Float, h: Float, tint: Color) {
    // Core shattered sphere
    val sphereCenter = Offset(cx - w * 0.04f, cy + h * 0.06f)
    drawCircle(
        color = tint,
        radius = w * 0.17f,
        center = sphereCenter
    )

    // Blast debris and explosion rays radiating outwards
    val strokeW = w * 0.04f
    val rayCoords = listOf(
        // Top right blast
        Offset(cx + w * 0.06f, cy - h * 0.08f) to Offset(cx + w * 0.32f, cy - h * 0.28f),
        Offset(cx + w * 0.14f, cy + h * 0.02f) to Offset(cx + w * 0.38f, cy + h * 0.04f),
        Offset(cx + w * 0.10f, cy + h * 0.15f) to Offset(cx + w * 0.32f, cy + h * 0.28f),
        // Top & left blast
        Offset(cx - w * 0.08f, cy - h * 0.12f) to Offset(cx - w * 0.18f, cy - h * 0.34f),
        Offset(cx - w * 0.22f, cy - h * 0.02f) to Offset(cx - w * 0.36f, cy - h * 0.16f),
        Offset(cx - w * 0.24f, cy + h * 0.12f) to Offset(cx - w * 0.38f, cy + h * 0.20f),
        Offset(cx - w * 0.04f, cy + h * 0.24f) to Offset(cx - w * 0.06f, cy + h * 0.38f)
    )

    rayCoords.forEach { (start, end) ->
        drawLine(
            color = tint,
            start = start,
            end = end,
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
    }

    // Exploding fragment chunks
    val chunk1 = Path().apply {
        moveTo(cx + w * 0.18f, cy - h * 0.18f)
        lineTo(cx + w * 0.26f, cy - h * 0.16f)
        lineTo(cx + w * 0.22f, cy - h * 0.24f)
        close()
    }
    drawPath(chunk1, color = tint, style = Fill)

    val chunk2 = Path().apply {
        moveTo(cx - w * 0.22f, cy - h * 0.24f)
        lineTo(cx - w * 0.28f, cy - h * 0.20f)
        lineTo(cx - w * 0.24f, cy - h * 0.30f)
        close()
    }
    drawPath(chunk2, color = tint, style = Fill)
}

// 5. HEALTH HAZARD / CARCINOGEN (GHS08)
private fun DrawScope.drawHealthHazard(cx: Float, cy: Float, w: Float, h: Float, tint: Color) {
    // Head silhouette
    drawCircle(
        color = tint,
        radius = w * 0.09f,
        center = Offset(cx, cy - h * 0.24f)
    )

    // Torso silhouette
    val torsoPath = Path().apply {
        moveTo(cx - w * 0.07f, cy - h * 0.14f)
        lineTo(cx + w * 0.07f, cy - h * 0.14f)
        // Shoulders
        lineTo(cx + w * 0.28f, cy - h * 0.02f)
        lineTo(cx + w * 0.28f, cy + h * 0.34f)
        lineTo(cx - w * 0.28f, cy + h * 0.34f)
        lineTo(cx - w * 0.28f, cy - h * 0.02f)
        close()
    }
    drawPath(torsoPath, color = tint, style = Fill)

    // Glowing explosion / 6-pointed star burst on chest (white negative space)
    val starPath = Path().apply {
        val chestCenterY = cy + h * 0.12f
        val rOuter = w * 0.16f
        val rInner = w * 0.05f
        val points = 6
        for (i in 0 until points * 2) {
            val angle = (i * Math.PI / points).toFloat()
            val r = if (i % 2 == 0) rOuter else rInner
            val px = cx + r * kotlin.math.cos(angle)
            val py = chestCenterY + r * kotlin.math.sin(angle)
            if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
    }
    drawPath(starPath, color = Color.White, style = Fill)
}

// 6. SKULL AND CROSSBONES (GHS06)
private fun DrawScope.drawSkullCrossbones(cx: Float, cy: Float, w: Float, h: Float, tint: Color) {
    val strokeW = w * 0.065f

    // Crossbones behind skull
    val bone1Start = Offset(cx - w * 0.34f, cy - h * 0.24f)
    val bone1End = Offset(cx + w * 0.34f, cy + h * 0.26f)
    val bone2Start = Offset(cx + w * 0.34f, cy - h * 0.24f)
    val bone2End = Offset(cx - w * 0.34f, cy + h * 0.26f)

    drawLine(color = tint, start = bone1Start, end = bone1End, strokeWidth = strokeW, cap = StrokeCap.Round)
    drawLine(color = tint, start = bone2Start, end = bone2End, strokeWidth = strokeW, cap = StrokeCap.Round)

    // Bone knuckles (circles at 4 bone ends)
    val knuckleOffset = w * 0.04f
    val boneEnds = listOf(bone1Start, bone1End, bone2Start, bone2End)
    boneEnds.forEach { pt ->
        drawCircle(color = tint, radius = w * 0.04f, center = pt + Offset(knuckleOffset, 0f))
        drawCircle(color = tint, radius = w * 0.04f, center = pt + Offset(-knuckleOffset, 0f))
    }

    // Skull head background (white cutout so bones don't show through)
    val skullCenterY = cy - h * 0.04f
    drawCircle(
        color = Color.White,
        radius = w * 0.21f,
        center = Offset(cx, skullCenterY)
    )
    drawRect(
        color = Color.White,
        topLeft = Offset(cx - w * 0.12f, skullCenterY),
        size = Size(w * 0.24f, h * 0.22f)
    )

    // Skull cranium
    drawCircle(
        color = tint,
        radius = w * 0.19f,
        center = Offset(cx, skullCenterY)
    )

    // Skull jaw / teeth block
    val jawPath = Path().apply {
        moveTo(cx - w * 0.11f, skullCenterY + h * 0.08f)
        lineTo(cx + w * 0.11f, skullCenterY + h * 0.08f)
        lineTo(cx + w * 0.09f, skullCenterY + h * 0.22f)
        lineTo(cx - w * 0.09f, skullCenterY + h * 0.22f)
        close()
    }
    drawPath(jawPath, color = tint, style = Fill)

    // Eye sockets (white circles)
    drawCircle(color = Color.White, radius = w * 0.045f, center = Offset(cx - w * 0.07f, skullCenterY - h * 0.02f))
    drawCircle(color = Color.White, radius = w * 0.045f, center = Offset(cx + w * 0.07f, skullCenterY - h * 0.02f))

    // Nasal cavity (white inverted triangle)
    val nosePath = Path().apply {
        moveTo(cx, skullCenterY + h * 0.03f)
        lineTo(cx - w * 0.025f, skullCenterY + h * 0.08f)
        lineTo(cx + w * 0.025f, skullCenterY + h * 0.08f)
        close()
    }
    drawPath(nosePath, color = Color.White, style = Fill)

    // Teeth slits
    val toothStroke = w * 0.02f
    drawLine(color = Color.White, start = Offset(cx - w * 0.05f, skullCenterY + h * 0.13f), end = Offset(cx - w * 0.05f, skullCenterY + h * 0.20f), strokeWidth = toothStroke)
    drawLine(color = Color.White, start = Offset(cx, skullCenterY + h * 0.13f), end = Offset(cx, skullCenterY + h * 0.20f), strokeWidth = toothStroke)
    drawLine(color = Color.White, start = Offset(cx + w * 0.05f, skullCenterY + h * 0.13f), end = Offset(cx + w * 0.05f, skullCenterY + h * 0.20f), strokeWidth = toothStroke)
}

// 7. GAS CYLINDER (GHS04)
private fun DrawScope.drawGasCylinder(cx: Float, cy: Float, w: Float, h: Float, tint: Color) {
    // Horizontal gas cylinder silhouette
    val cylinderLength = w * 0.62f
    val cylinderRadius = h * 0.15f

    // Main capsule body
    drawRoundRect(
        color = tint,
        topLeft = Offset(cx - cylinderLength / 2f + w * 0.04f, cy - cylinderRadius),
        size = Size(cylinderLength, cylinderRadius * 2f),
        cornerRadius = CornerRadius(cylinderRadius, cylinderRadius)
    )

    // Cylinder left neck / valve assembly
    drawRect(
        color = tint,
        topLeft = Offset(cx - cylinderLength / 2f - w * 0.02f, cy - h * 0.06f),
        size = Size(w * 0.06f, h * 0.12f)
    )
    drawRect(
        color = tint,
        topLeft = Offset(cx - cylinderLength / 2f - w * 0.08f, cy - h * 0.08f),
        size = Size(w * 0.06f, h * 0.16f)
    )
    // Valve wheel top
    drawRoundRect(
        color = tint,
        topLeft = Offset(cx - cylinderLength / 2f - w * 0.06f, cy - h * 0.15f),
        size = Size(w * 0.09f, h * 0.06f),
        cornerRadius = CornerRadius(w * 0.02f, w * 0.02f)
    )
}

// 8. EXCLAMATION MARK (GHS07)
private fun DrawScope.drawExclamationMark(cx: Float, cy: Float, w: Float, h: Float, tint: Color) {
    // Heavy exclamation bar tapering downwards
    val markPath = Path().apply {
        moveTo(cx - w * 0.09f, cy - h * 0.35f)
        lineTo(cx + w * 0.09f, cy - h * 0.35f)
        lineTo(cx + w * 0.065f, cy + h * 0.10f)
        lineTo(cx - w * 0.065f, cy + h * 0.10f)
        close()
    }
    drawPath(markPath, color = tint, style = Fill)

    // Round point at bottom
    drawCircle(
        color = tint,
        radius = w * 0.085f,
        center = Offset(cx, cy + h * 0.28f)
    )
}

// 9. ENVIRONMENTAL HAZARD (GHS09)
private fun DrawScope.drawEnvironmental(cx: Float, cy: Float, w: Float, h: Float, tint: Color) {
    // Water shoreline / water surface waves at bottom
    val waterPath = Path().apply {
        moveTo(cx - w * 0.38f, cy + h * 0.25f)
        cubicTo(
            cx - w * 0.20f, cy + h * 0.20f,
            cx - w * 0.10f, cy + h * 0.30f,
            cx, cy + h * 0.25f
        )
        cubicTo(
            cx + w * 0.10f, cy + h * 0.20f,
            cx + w * 0.20f, cy + h * 0.30f,
            cx + w * 0.38f, cy + h * 0.25f
        )
        lineTo(cx + w * 0.38f, cy + h * 0.35f)
        lineTo(cx - w * 0.38f, cy + h * 0.35f)
        close()
    }
    drawPath(waterPath, color = tint, style = Fill)

    // Barren leafless tree on shore (left)
    val trunkPath = Path().apply {
        moveTo(cx - w * 0.22f, cy + h * 0.25f)
        lineTo(cx - w * 0.18f, cy - h * 0.22f)
        // Branches
        lineTo(cx - w * 0.28f, cy - h * 0.32f)
        lineTo(cx - w * 0.26f, cy - h * 0.34f)
        lineTo(cx - w * 0.17f, cy - h * 0.25f)
        lineTo(cx - w * 0.08f, cy - h * 0.34f)
        lineTo(cx - w * 0.06f, cy - h * 0.32f)
        lineTo(cx - w * 0.15f, cy - h * 0.20f)
        lineTo(cx - w * 0.16f, cy + h * 0.25f)
        close()
    }
    drawPath(trunkPath, color = tint, style = Fill)

    // Dead fish floating belly-up on the right
    val fishCenter = Offset(cx + w * 0.14f, cy + h * 0.12f)
    val fishBody = Path().apply {
        moveTo(fishCenter.x - w * 0.16f, fishCenter.y)
        cubicTo(
            fishCenter.x - w * 0.08f, fishCenter.y - h * 0.10f,
            fishCenter.x + w * 0.08f, fishCenter.y - h * 0.10f,
            fishCenter.x + w * 0.16f, fishCenter.y
        )
        cubicTo(
            fishCenter.x + w * 0.08f, fishCenter.y + h * 0.06f,
            fishCenter.x - w * 0.08f, fishCenter.y + h * 0.06f,
            fishCenter.x - w * 0.16f, fishCenter.y
        )
        close()
    }
    drawPath(fishBody, color = tint, style = Fill)

    // Fish tail fin
    val tailFin = Path().apply {
        moveTo(fishCenter.x + w * 0.15f, fishCenter.y)
        lineTo(fishCenter.x + w * 0.24f, fishCenter.y - h * 0.08f)
        lineTo(fishCenter.x + w * 0.22f, fishCenter.y)
        lineTo(fishCenter.x + w * 0.24f, fishCenter.y + h * 0.08f)
        close()
    }
    drawPath(tailFin, color = tint, style = Fill)

    // Dead fish eye (white dot with cross or dot)
    drawCircle(color = Color.White, radius = w * 0.025f, center = Offset(fishCenter.x - w * 0.10f, fishCenter.y - h * 0.02f))
    drawCircle(color = tint, radius = w * 0.012f, center = Offset(fishCenter.x - w * 0.10f, fishCenter.y - h * 0.02f))
}
