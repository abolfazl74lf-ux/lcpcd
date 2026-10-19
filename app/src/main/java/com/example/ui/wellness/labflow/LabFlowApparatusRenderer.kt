package com.example.ui.wellness.labflow

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun GridTileView(
    tile: GridTile,
    isHighlightedLeak: Boolean,
    onTileClick: () -> Unit,
    modifier: Modifier = Modifier,
    isHintTarget: Boolean = false,
    showPortAlignmentHints: Boolean = false,
    adjacentConnectedPorts: Set<Direction> = emptySet()
) {
    // Rotation animation
    val animatedRotation = remember { Animatable(tile.rotation.toFloat()) }
    LaunchedEffect(tile.rotation) {
        val target = tile.rotation.toFloat()
        var current = animatedRotation.value % 360f
        if (current < 0) current += 360f
        var diff = target - current
        if (diff > 180f) diff -= 360f
        if (diff < -180f) diff += 360f
        animatedRotation.animateTo(
            targetValue = current + diff,
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
        )
    }

    // 1. Fluid progress animation: smooth traversal through pipe (~400ms)
    val fluidProgress = remember { Animatable(if (tile.state.hasFluid) 1f else 0f) }
    LaunchedEffect(tile.state.hasFluid) {
        if (tile.state.hasFluid) {
            fluidProgress.snapTo(0f)
            fluidProgress.animateTo(1f, animationSpec = tween(400, easing = LinearEasing))
        } else {
            fluidProgress.snapTo(0f)
        }
    }

    // 4. Flask filling animation: smooth level rise (~1000ms ease-out)
    val flaskFillProgress = remember { Animatable(if (tile.state.hasFluid) 1f else 0f) }
    LaunchedEffect(tile.state.hasFluid) {
        if (tile.state.hasFluid) {
            flaskFillProgress.snapTo(0f)
            flaskFillProgress.animateTo(1f, animationSpec = tween(1000, easing = FastOutSlowInEasing))
        } else {
            flaskFillProgress.snapTo(0f)
        }
    }

    // Clocks for physics loops: vapor rise, condenser drip, meniscus ripple, laminar flow
    val infiniteTransition = rememberInfiniteTransition(label = "labflow_physics_transition")

    val bubblePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bubble_phase"
    )

    // 2. Continuous upward vapor flow clock
    val vaporPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "vapor_phase"
    )

    // 3. Condenser droplet accumulation & detachment fall clock
    val condenserDripPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "condenser_drip_phase"
    )

    // 4. Surface ripple oscillation on target flask meniscus
    val surfaceRipplePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "surface_ripple_phase"
    )

    // Laminar stream line texture movement
    val laminarFlowOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 40f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "laminar_flow_offset"
    )

    val leakPulse by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "leak_pulse"
    )

    val hintPulse by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hint_pulse"
    )

    val backgroundColor = when {
        isHighlightedLeak -> Color(0xFFEF4444).copy(alpha = 0.25f * leakPulse)
        isHintTarget -> Color(0xFF06B6D4).copy(alpha = 0.35f * hintPulse)
        tile.state.hasFluid -> Color(0xFF0F2B2B)
        tile.locked -> Color(0xFF1E293B)
        tile.type == TileType.EMPTY -> Color(0xFF0F172A).copy(alpha = 0.4f)
        else -> Color(0xFF1E293B).copy(alpha = 0.9f)
    }

    val borderColor = when {
        isHighlightedLeak -> Color(0xFFEF4444)
        isHintTarget -> Color(0xFF22D3EE)
        tile.state.hasFluid -> Color(0xFF10B981)
        tile.locked -> Color(0xFF64748B)
        tile.type == TileType.EMPTY -> Color(0xFF334155).copy(alpha = 0.3f)
        else -> Color(0xFF475569)
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .padding(2.5.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(backgroundColor)
            .border(
                width = if (isHighlightedLeak || isHintTarget) 2.5.dp else if (tile.state.hasFluid) 1.5.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(
                enabled = !tile.locked,
                onClick = onTileClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (tile.type == TileType.EMPTY) {
                // Subtle crosshair blueprint grid slot
                val crossLen = 6.dp.toPx()
                val gridColor = Color(0xFF475569).copy(alpha = 0.6f)
                drawLine(gridColor, Offset(center.x - crossLen, center.y), Offset(center.x + crossLen, center.y), strokeWidth = 1.5.dp.toPx())
                drawLine(gridColor, Offset(center.x, center.y - crossLen), Offset(center.x, center.y + crossLen), strokeWidth = 1.5.dp.toPx())
                drawCircle(
                    color = Color(0xFF38BDF8).copy(alpha = 0.4f),
                    radius = 2.5.dp.toPx(),
                    center = center
                )
                return@Canvas
            }

            if (tile.locked) {
                drawLatticeSupport()
            }

            rotate(degrees = animatedRotation.value, pivot = center) {
                drawGlasswareTile(
                    tile = tile,
                    fluidProgress = fluidProgress.value,
                    flaskFillProgress = flaskFillProgress.value,
                    bubblePhase = bubblePhase,
                    vaporPhase = vaporPhase,
                    condenserDripPhase = condenserDripPhase,
                    surfaceRipplePhase = surfaceRipplePhase,
                    laminarFlowOffset = laminarFlowOffset,
                    isLeak = isHighlightedLeak
                )
            }

            drawPortIndicators(tile, showPortAlignmentHints, adjacentConnectedPorts)
        }
    }
}

private fun DrawScope.drawLatticeSupport() {
    val rodColor = Color(0xFF475569)
    val clampColor = Color(0xFF94A3B8)
    drawLine(
        color = rodColor,
        start = Offset(size.width * 0.15f, 0f),
        end = Offset(size.width * 0.15f, size.height),
        strokeWidth = 3.dp.toPx()
    )
    drawRect(
        color = clampColor,
        topLeft = Offset(size.width * 0.11f, size.height * 0.42f),
        size = Size(size.width * 0.16f, size.height * 0.16f)
    )
}

private fun DrawScope.drawPortIndicators(
    tile: GridTile,
    showAlignment: Boolean = false,
    connectedPorts: Set<Direction> = emptySet()
) {
    val ports = tile.activePorts()
    val r = 3.dp.toPx()

    fun getColor(dir: Direction): Color {
        if (tile.state.hasFluid) return Color(0xFF10B981)
        if (!showAlignment) return Color(0xFF38BDF8).copy(alpha = 0.6f)
        return if (connectedPorts.contains(dir)) {
            Color(0xFF10B981) // Aligned joint
        } else {
            Color(0xFFF59E0B) // Unsealed joint
        }
    }

    if (ports.contains(Direction.N)) {
        drawCircle(color = getColor(Direction.N), radius = r, center = Offset(size.width / 2f, 4.dp.toPx()))
    }
    if (ports.contains(Direction.S)) {
        drawCircle(color = getColor(Direction.S), radius = r, center = Offset(size.width / 2f, size.height - 4.dp.toPx()))
    }
    if (ports.contains(Direction.W)) {
        drawCircle(color = getColor(Direction.W), radius = r, center = Offset(4.dp.toPx(), size.height / 2f))
    }
    if (ports.contains(Direction.E)) {
        drawCircle(color = getColor(Direction.E), radius = r, center = Offset(size.width - 4.dp.toPx(), size.height / 2f))
    }
}

private fun DrawScope.drawGlasswareTile(
    tile: GridTile,
    fluidProgress: Float,
    flaskFillProgress: Float,
    bubblePhase: Float,
    vaporPhase: Float,
    condenserDripPhase: Float,
    surfaceRipplePhase: Float,
    laminarFlowOffset: Float,
    isLeak: Boolean
) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f
    val pipeRadius = w * 0.14f

    val glassColor = Color(0xFFE2E8F0)
    val glassStroke = 2.5.dp.toPx()

    val fluidColor = when (tile.state.phase) {
        "organic" -> Color(0xFFF59E0B) // Amber
        "aqueous" -> Color(0xFF38BDF8) // Cyan
        else -> Color(0xFF10B981) // Emerald
    }

    when (tile.type) {
        TileType.STRAIGHT_PIPE -> {
            // Conduit from North to South
            if (tile.state.hasFluid && fluidProgress > 0f) {
                val flowH = h * fluidProgress
                // Outer fluid stream with rounded caps
                drawLine(
                    color = fluidColor,
                    start = Offset(cx, 0f),
                    end = Offset(cx, flowH),
                    strokeWidth = pipeRadius * 1.5f,
                    cap = StrokeCap.Round
                )
                // Glowing inner core
                drawLine(
                    color = Color.White.copy(alpha = 0.6f),
                    start = Offset(cx, 0f),
                    end = Offset(cx, flowH),
                    strokeWidth = pipeRadius * 0.55f,
                    cap = StrokeCap.Round
                )
                // Laminar flow stream dashes
                if (fluidProgress >= 0.99f) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.35f),
                        start = Offset(cx, 0f),
                        end = Offset(cx, h),
                        strokeWidth = pipeRadius * 0.75f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), laminarFlowOffset),
                        cap = StrokeCap.Round
                    )
                }
                drawAnimatedBubblesVertical(cx, flowH, bubblePhase, fluidColor)
            }
            // Glass walls
            drawLine(glassColor, Offset(cx - pipeRadius, 0f), Offset(cx - pipeRadius, h), glassStroke)
            drawLine(glassColor, Offset(cx + pipeRadius, 0f), Offset(cx + pipeRadius, h), glassStroke)
            drawGroundGlassJoint(cx, 8.dp.toPx(), pipeRadius * 2.4f)
            drawGroundGlassJoint(cx, h - 8.dp.toPx(), pipeRadius * 2.4f)
            drawKeckClip(cx, 10.dp.toPx(), pipeRadius * 2.2f)
        }

        TileType.ELBOW_90 -> {
            // Corner from North to East (base rot 0)
            val centerPath = Path().apply {
                moveTo(cx, 0f)
                quadraticBezierTo(cx, cy, w, cy)
            }

            if (tile.state.hasFluid && fluidProgress > 0f) {
                val pathMeasure = PathMeasure()
                pathMeasure.setPath(centerPath, false)
                val totalLen = pathMeasure.length
                val segment = Path()
                pathMeasure.getSegment(0f, totalLen * fluidProgress, segment, true)

                // Outer fluid with rounded caps
                drawPath(
                    path = segment,
                    color = fluidColor,
                    style = Stroke(width = pipeRadius * 1.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                // Glowing inner core
                drawPath(
                    path = segment,
                    color = Color.White.copy(alpha = 0.6f),
                    style = Stroke(width = pipeRadius * 0.55f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                if (fluidProgress >= 0.99f) {
                    drawPath(
                        path = centerPath,
                        color = Color.White.copy(alpha = 0.35f),
                        style = Stroke(
                            width = pipeRadius * 0.75f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), laminarFlowOffset),
                            cap = StrokeCap.Round
                        )
                    )
                }
            }

            // Glass walls
            val outerPath = Path().apply {
                moveTo(cx - pipeRadius, 0f)
                quadraticBezierTo(cx - pipeRadius, cy + pipeRadius, w, cy + pipeRadius)
            }
            val innerPath = Path().apply {
                moveTo(cx + pipeRadius, 0f)
                quadraticBezierTo(cx + pipeRadius, cy - pipeRadius, w, cy - pipeRadius)
            }
            drawPath(outerPath, glassColor, style = Stroke(glassStroke))
            drawPath(innerPath, glassColor, style = Stroke(glassStroke))

            drawGroundGlassJoint(cx, 8.dp.toPx(), pipeRadius * 2.3f)
            drawGroundGlassJointRotated(w - 8.dp.toPx(), cy, pipeRadius * 2.3f)
            drawKeckClip(cx, 10.dp.toPx(), pipeRadius * 2.2f)
        }

        TileType.T_JUNCTION -> {
            // Ports: N, E, W
            if (tile.state.hasFluid && fluidProgress > 0f) {
                val trunkP = (fluidProgress / 0.5f).coerceIn(0f, 1f)
                val trunkY = cy * trunkP
                drawLine(
                    color = fluidColor,
                    start = Offset(cx, 0f),
                    end = Offset(cx, trunkY),
                    strokeWidth = pipeRadius * 1.5f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.6f),
                    start = Offset(cx, 0f),
                    end = Offset(cx, trunkY),
                    strokeWidth = pipeRadius * 0.55f,
                    cap = StrokeCap.Round
                )

                if (fluidProgress > 0.5f) {
                    val branchP = ((fluidProgress - 0.5f) / 0.5f).coerceIn(0f, 1f)
                    val branchDist = cx * branchP
                    // East branch
                    drawLine(
                        fluidColor,
                        Offset(cx, cy),
                        Offset(cx + branchDist, cy),
                        pipeRadius * 1.5f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        Color.White.copy(alpha = 0.6f),
                        Offset(cx, cy),
                        Offset(cx + branchDist, cy),
                        pipeRadius * 0.55f,
                        cap = StrokeCap.Round
                    )
                    // West branch
                    drawLine(
                        fluidColor,
                        Offset(cx, cy),
                        Offset(cx - branchDist, cy),
                        pipeRadius * 1.5f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        Color.White.copy(alpha = 0.6f),
                        Offset(cx, cy),
                        Offset(cx - branchDist, cy),
                        pipeRadius * 0.55f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // Glass walls
            drawLine(glassColor, Offset(cx - pipeRadius, 0f), Offset(cx - pipeRadius, cy - pipeRadius), glassStroke)
            drawLine(glassColor, Offset(cx + pipeRadius, 0f), Offset(cx + pipeRadius, cy - pipeRadius), glassStroke)
            drawLine(glassColor, Offset(0f, cy - pipeRadius), Offset(cx - pipeRadius, cy - pipeRadius), glassStroke)
            drawLine(glassColor, Offset(cx + pipeRadius, cy - pipeRadius), Offset(w, cy - pipeRadius), glassStroke)
            drawLine(glassColor, Offset(0f, cy + pipeRadius), Offset(w, cy + pipeRadius), glassStroke)

            drawGroundGlassJoint(cx, 8.dp.toPx(), pipeRadius * 2.3f)
            drawGroundGlassJointRotated(8.dp.toPx(), cy, pipeRadius * 2.3f)
            drawGroundGlassJointRotated(w - 8.dp.toPx(), cy, pipeRadius * 2.3f)
        }

        TileType.FOUR_WAY -> {
            // Ports: N, E, S, W
            if (tile.state.hasFluid && fluidProgress > 0f) {
                val flowSpan = h * fluidProgress
                drawLine(
                    fluidColor,
                    Offset(cx, 0f),
                    Offset(cx, flowSpan),
                    pipeRadius * 1.5f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    Color.White.copy(alpha = 0.6f),
                    Offset(cx, 0f),
                    Offset(cx, flowSpan),
                    pipeRadius * 0.55f,
                    cap = StrokeCap.Round
                )
                if (fluidProgress > 0.4f) {
                    val branchSpan = w * ((fluidProgress - 0.4f) / 0.6f)
                    drawLine(
                        fluidColor,
                        Offset(cx - branchSpan / 2f, cy),
                        Offset(cx + branchSpan / 2f, cy),
                        pipeRadius * 1.5f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        Color.White.copy(alpha = 0.6f),
                        Offset(cx - branchSpan / 2f, cy),
                        Offset(cx + branchSpan / 2f, cy),
                        pipeRadius * 0.55f,
                        cap = StrokeCap.Round
                    )
                }
            }
            drawLine(glassColor, Offset(cx - pipeRadius, 0f), Offset(cx - pipeRadius, cy - pipeRadius), glassStroke)
            drawLine(glassColor, Offset(cx + pipeRadius, 0f), Offset(cx + pipeRadius, cy - pipeRadius), glassStroke)
            drawLine(glassColor, Offset(cx - pipeRadius, cy + pipeRadius), Offset(cx - pipeRadius, h), glassStroke)
            drawLine(glassColor, Offset(cx + pipeRadius, cy + pipeRadius), Offset(cx + pipeRadius, h), glassStroke)

            drawLine(glassColor, Offset(0f, cy - pipeRadius), Offset(cx - pipeRadius, cy - pipeRadius), glassStroke)
            drawLine(glassColor, Offset(cx + pipeRadius, cy - pipeRadius), Offset(w, cy - pipeRadius), glassStroke)
            drawLine(glassColor, Offset(0f, cy + pipeRadius), Offset(cx - pipeRadius, cy + pipeRadius), glassStroke)
            drawLine(glassColor, Offset(cx + pipeRadius, cy + pipeRadius), Offset(w, cy + pipeRadius), glassStroke)

            drawGroundGlassJoint(cx, 8.dp.toPx(), pipeRadius * 2.3f)
            drawGroundGlassJoint(cx, h - 8.dp.toPx(), pipeRadius * 2.3f)
            drawGroundGlassJointRotated(8.dp.toPx(), cy, pipeRadius * 2.3f)
            drawGroundGlassJointRotated(w - 8.dp.toPx(), cy, pipeRadius * 2.3f)
        }

        TileType.THREE_WAY_STOPCOCK -> {
            // Ports: N, S, E with central PTFE stopcock plug
            if (tile.state.hasFluid && fluidProgress > 0f) {
                val flowSpan = h * fluidProgress
                drawLine(
                    fluidColor,
                    Offset(cx, 0f),
                    Offset(cx, flowSpan),
                    pipeRadius * 1.5f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    Color.White.copy(alpha = 0.6f),
                    Offset(cx, 0f),
                    Offset(cx, flowSpan),
                    pipeRadius * 0.55f,
                    cap = StrokeCap.Round
                )
                if (fluidProgress > 0.5f) {
                    val branchE = (w - cx) * ((fluidProgress - 0.5f) / 0.5f)
                    drawLine(
                        fluidColor,
                        Offset(cx, cy),
                        Offset(cx + branchE, cy),
                        pipeRadius * 1.5f,
                        cap = StrokeCap.Round
                    )
                }
            }
            drawLine(glassColor, Offset(cx - pipeRadius, 0f), Offset(cx - pipeRadius, h), glassStroke)
            drawLine(glassColor, Offset(cx + pipeRadius, 0f), Offset(cx + pipeRadius, cy - pipeRadius), glassStroke)
            drawLine(glassColor, Offset(cx + pipeRadius, cy + pipeRadius), Offset(cx + pipeRadius, h), glassStroke)
            drawLine(glassColor, Offset(cx + pipeRadius, cy - pipeRadius), Offset(w, cy - pipeRadius), glassStroke)
            drawLine(glassColor, Offset(cx + pipeRadius, cy + pipeRadius), Offset(w, cy + pipeRadius), glassStroke)

            // PTFE Stopcock valve plug in center
            drawCircle(
                color = Color(0xFF0284C7),
                radius = pipeRadius * 1.3f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = Color(0xFF38BDF8),
                radius = pipeRadius * 0.7f,
                center = Offset(cx, cy)
            )
            // Valve handle bar
            drawLine(
                color = Color.White,
                start = Offset(cx - pipeRadius * 0.8f, cy),
                end = Offset(cx + pipeRadius * 0.8f, cy),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        TileType.CONDENSER_LIEBIG -> {
            // Ports: N, S. Central condensation tube inside water-cooling jacket
            val jacketWidth = w * 0.65f
            val jacketLeft = cx - jacketWidth / 2f
            val jacketRight = cx + jacketWidth / 2f
            val jacketTop = h * 0.15f
            val jacketBottom = h * 0.85f

            // Cooling water in outer jacket (soft cyan)
            drawRoundRect(
                color = Color(0xFF0284C7).copy(alpha = 0.22f),
                topLeft = Offset(jacketLeft, jacketTop),
                size = Size(jacketWidth, jacketBottom - jacketTop),
                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
            )

            // Cooling water inlet/outlet nipples
            drawLine(glassColor, Offset(jacketLeft, h * 0.28f), Offset(jacketLeft - 6.dp.toPx(), h * 0.28f), 2.dp.toPx())
            drawLine(glassColor, Offset(jacketRight, h * 0.72f), Offset(jacketRight + 6.dp.toPx(), h * 0.72f), 2.dp.toPx())

            // 3. CONDENSATION & DRIPPING ANIMATION
            val innerTipY = h * 0.80f
            if (tile.state.hasFluid && fluidProgress > 0f) {
                val flowSpan = innerTipY * fluidProgress
                // Central liquid core
                drawLine(
                    color = fluidColor,
                    start = Offset(cx, 0f),
                    end = Offset(cx, flowSpan),
                    strokeWidth = pipeRadius * 1.2f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.65f),
                    start = Offset(cx, 0f),
                    end = Offset(cx, flowSpan),
                    strokeWidth = pipeRadius * 0.45f,
                    cap = StrokeCap.Round
                )

                // Micro-condensation mist beads forming on inner glass walls
                val mistAlpha = (fluidProgress * 0.75f).coerceIn(0f, 0.75f)
                drawCircle(Color.White.copy(alpha = mistAlpha), 1.5.dp.toPx(), Offset(cx - pipeRadius * 0.5f, h * 0.32f))
                drawCircle(Color.White.copy(alpha = mistAlpha), 1.8.dp.toPx(), Offset(cx + pipeRadius * 0.45f, h * 0.42f))
                drawCircle(Color.White.copy(alpha = mistAlpha), 1.4.dp.toPx(), Offset(cx - pipeRadius * 0.4f, h * 0.56f))
                drawCircle(Color.White.copy(alpha = mistAlpha), 1.6.dp.toPx(), Offset(cx + pipeRadius * 0.4f, h * 0.68f))

                // Condenser tip: droplet accumulation & detachment fall
                if (fluidProgress >= 0.7f) {
                    if (condenserDripPhase <= 0.55f) {
                        // Phase A: Droplet accumulation at tip
                        val dropScale = (condenserDripPhase / 0.55f).coerceIn(0.2f, 1.0f)
                        val dropR = 3.2.dp.toPx() * dropScale
                        drawCircle(
                            color = fluidColor,
                            radius = dropR,
                            center = Offset(cx, innerTipY + dropR * 0.8f)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.75f),
                            radius = dropR * 0.35f,
                            center = Offset(cx - dropR * 0.25f, innerTipY + dropR * 0.5f)
                        )
                    } else {
                        // Phase B: Droplet detachment and drop fall with ease-in gravity (t^2 acceleration)
                        val fallP = (condenserDripPhase - 0.55f) / 0.45f
                        val fallDist = fallP * fallP * (h - innerTipY)
                        val dropY = innerTipY + fallDist
                        val dropAlpha = (1f - fallP * 0.55f).coerceIn(0.2f, 1f)
                        val dropW = 3.6.dp.toPx() * (1f - fallP * 0.2f)
                        val dropH = 6.2.dp.toPx() * (1f + fallP * 0.35f)
                        drawOval(
                            color = fluidColor.copy(alpha = dropAlpha),
                            topLeft = Offset(cx - dropW / 2f, dropY),
                            size = Size(dropW, dropH)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = dropAlpha * 0.8f),
                            radius = 1.2.dp.toPx(),
                            center = Offset(cx - 0.8.dp.toPx(), dropY + dropH * 0.3f)
                        )
                    }
                }
            }

            // Outer jacket glass outline
            drawRoundRect(
                color = glassColor,
                topLeft = Offset(jacketLeft, jacketTop),
                size = Size(jacketWidth, jacketBottom - jacketTop),
                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                style = Stroke(glassStroke)
            )

            // Inner conduit
            drawLine(glassColor, Offset(cx - pipeRadius * 0.7f, 0f), Offset(cx - pipeRadius * 0.7f, innerTipY), 1.5.dp.toPx())
            drawLine(glassColor, Offset(cx + pipeRadius * 0.7f, 0f), Offset(cx + pipeRadius * 0.7f, innerTipY), 1.5.dp.toPx())
            // Tapered drip tip
            drawLine(glassColor, Offset(cx - pipeRadius * 0.7f, innerTipY), Offset(cx - 2.dp.toPx(), innerTipY + 4.dp.toPx()), 1.5.dp.toPx())
            drawLine(glassColor, Offset(cx + pipeRadius * 0.7f, innerTipY), Offset(cx + 2.dp.toPx(), innerTipY + 4.dp.toPx()), 1.5.dp.toPx())

            drawGroundGlassJoint(cx, 8.dp.toPx(), pipeRadius * 2f)
            drawGroundGlassJoint(cx, h - 8.dp.toPx(), pipeRadius * 2f)
            drawKeckClip(cx, 10.dp.toPx(), pipeRadius * 2f)
        }

        TileType.SEP_FUNNEL -> {
            val funnelTopY = h * 0.18f
            val funnelBottomY = h * 0.68f
            val bulbWidth = w * 0.70f

            val funnelBody = Path().apply {
                moveTo(cx - pipeRadius, 0f)
                lineTo(cx - pipeRadius, funnelTopY)
                cubicTo(cx - bulbWidth / 2f, funnelTopY, cx - bulbWidth / 2f, cy, cx - pipeRadius * 0.6f, funnelBottomY)
                lineTo(cx - pipeRadius * 0.6f, h)
                lineTo(cx + pipeRadius * 0.6f, h)
                lineTo(cx + pipeRadius * 0.6f, funnelBottomY)
                cubicTo(cx + bulbWidth / 2f, cy, cx + bulbWidth / 2f, funnelTopY, cx + pipeRadius, funnelTopY)
                lineTo(cx + pipeRadius, 0f)
                close()
            }

            val sideArm = Path().apply {
                moveTo(cx + pipeRadius * 0.8f, cy - 6.dp.toPx())
                lineTo(w, cy - 6.dp.toPx())
                lineTo(w, cy + 6.dp.toPx())
                lineTo(cx + pipeRadius * 0.8f, cy + 6.dp.toPx())
            }

            if (tile.state.hasFluid && fluidProgress > 0f) {
                // Top layer: Organic phase (Amber)
                drawRoundRect(
                    color = Color(0xFFF59E0B).copy(alpha = 0.85f * fluidProgress),
                    topLeft = Offset(cx - bulbWidth * 0.35f, funnelTopY + 4.dp.toPx()),
                    size = Size(bulbWidth * 0.7f, (funnelBottomY - funnelTopY) * 0.45f),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
                // Bottom layer: Aqueous phase (Cyan)
                drawRoundRect(
                    color = Color(0xFF38BDF8).copy(alpha = 0.85f * fluidProgress),
                    topLeft = Offset(cx - bulbWidth * 0.28f, cy),
                    size = Size(bulbWidth * 0.56f, (funnelBottomY - cy) * 0.85f),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
                // Phase boundary with gentle meniscus
                val meniscusPhaseY = cy + sin(surfaceRipplePhase * 2 * PI.toFloat()) * 1.2.dp.toPx()
                drawLine(
                    color = Color.White.copy(alpha = 0.8f),
                    start = Offset(cx - bulbWidth * 0.32f, meniscusPhaseY),
                    end = Offset(cx + bulbWidth * 0.32f, meniscusPhaseY),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
                // Side light phase outflow
                drawLine(
                    color = Color(0xFFF59E0B),
                    start = Offset(cx + pipeRadius, cy),
                    end = Offset(w, cy),
                    strokeWidth = 8.dp.toPx() * fluidProgress,
                    cap = StrokeCap.Round
                )
                // Bottom heavy phase outflow
                drawLine(
                    color = Color(0xFF38BDF8),
                    start = Offset(cx, funnelBottomY),
                    end = Offset(cx, h),
                    strokeWidth = (pipeRadius * 0.8f) * fluidProgress,
                    cap = StrokeCap.Round
                )
            }

            drawPath(funnelBody, glassColor, style = Stroke(glassStroke))
            drawPath(sideArm, glassColor, style = Stroke(glassStroke))

            // PTFE Stopcock valve key
            drawRect(
                color = Color(0xFFEF4444),
                topLeft = Offset(cx - pipeRadius * 1.1f, funnelBottomY + 4.dp.toPx()),
                size = Size(pipeRadius * 2.2f, 7.dp.toPx())
            )
        }

        TileType.DRYING_TUBE_TRAP -> {
            val bulbRadius = w * 0.25f
            if (tile.state.hasFluid && fluidProgress > 0f) {
                drawLine(
                    color = fluidColor,
                    start = Offset(cx, 0f),
                    end = Offset(cx, h * fluidProgress),
                    strokeWidth = pipeRadius * 1.5f,
                    cap = StrokeCap.Round
                )
            }
            drawLine(glassColor, Offset(cx - pipeRadius, 0f), Offset(cx - pipeRadius, h), glassStroke)
            drawLine(glassColor, Offset(cx + pipeRadius, 0f), Offset(cx + pipeRadius, h), glassStroke)

            drawCircle(
                color = Color(0xFF334155),
                radius = bulbRadius,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = glassColor,
                radius = bulbRadius,
                center = Offset(cx, cy),
                style = Stroke(glassStroke)
            )

            // Desiccant granules
            val beadColor = Color(0xFFE2E8F0)
            val beadOffsets = listOf(
                Offset(cx - 6.dp.toPx(), cy - 6.dp.toPx()),
                Offset(cx + 5.dp.toPx(), cy - 5.dp.toPx()),
                Offset(cx - 2.dp.toPx(), cy + 6.dp.toPx()),
                Offset(cx + 6.dp.toPx(), cy + 4.dp.toPx()),
                Offset(cx, cy - 1.dp.toPx())
            )
            beadOffsets.forEach { pos ->
                drawCircle(color = beadColor, radius = 2.dp.toPx(), center = pos)
            }
        }

        TileType.SOURCE_FLASK -> {
            // Boiling round bottom flask with electric heating mantle
            val flaskRadius = w * 0.36f
            val flaskCenter = Offset(cx, cy + 4.dp.toPx())

            // Heating mantle base (amber / orange coils)
            drawArc(
                brush = Brush.verticalGradient(listOf(Color(0xFFEA580C), Color(0xFF9A3412))),
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(cx - flaskRadius * 1.15f, flaskCenter.y - flaskRadius * 0.8f),
                size = Size(flaskRadius * 2.3f, flaskRadius * 2.0f)
            )

            // Liquid boiling inside bottom half of flask
            drawCircle(
                color = Color(0xFF10B981).copy(alpha = 0.85f),
                radius = flaskRadius * 0.88f,
                center = flaskCenter
            )

            // Boiling bubbles rising inside liquid
            val b1 = (bubblePhase * 14.dp.toPx())
            val b2 = (((bubblePhase + 0.5f) % 1f) * 14.dp.toPx())
            drawCircle(Color.White.copy(alpha = 0.9f), 2.5.dp.toPx(), Offset(cx - 6.dp.toPx(), flaskCenter.y + 8.dp.toPx() - b1))
            drawCircle(Color.White.copy(alpha = 0.9f), 2.dp.toPx(), Offset(cx + 8.dp.toPx(), flaskCenter.y + 10.dp.toPx() - b2))
            drawCircle(Color.White.copy(alpha = 0.9f), 3.dp.toPx(), Offset(cx + 1.dp.toPx(), flaskCenter.y + 12.dp.toPx() - b1))

            // 2. VAPOR / GAS EMISSION (Rising Stream)
            // Floating gas particles (opacity 0.4 to 0.8) with continuous upward flow & subtle fading
            for (i in 0 until 4) {
                val p = (vaporPhase + i * 0.25f) % 1.0f
                val py = flaskCenter.y - p * (flaskRadius * 0.92f)
                val px = cx + sin(p * 2 * PI.toFloat() + i * 1.5f) * 6.dp.toPx()
                val particleAlpha = if (p < 0.45f) {
                    (0.35f + 0.9f * p).coerceIn(0.35f, 0.78f)
                } else {
                    (0.78f * (1f - (p - 0.45f) / 0.55f)).coerceIn(0f, 0.78f)
                }
                val particleR = 2.2.dp.toPx() + p * 3.6.dp.toPx()
                drawCircle(
                    color = Color(0xFFE2E8F0).copy(alpha = particleAlpha),
                    radius = particleR,
                    center = Offset(px, py)
                )
            }

            // Smooth rising vapor stream wisp
            val vaporWave = Path().apply {
                val startY = flaskCenter.y - flaskRadius * 0.15f
                val endY = flaskCenter.y - flaskRadius * 0.85f
                moveTo(cx - 3.dp.toPx(), startY)
                cubicTo(
                    cx + sin(vaporPhase * 2 * PI.toFloat()) * 5.dp.toPx(),
                    startY - (startY - endY) * 0.35f,
                    cx - sin(vaporPhase * 2 * PI.toFloat()) * 5.dp.toPx(),
                    startY - (startY - endY) * 0.7f,
                    cx + 2.dp.toPx(),
                    endY
                )
            }
            drawPath(
                path = vaporWave,
                color = Color.White.copy(alpha = 0.45f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )

            // Glass round flask boundary
            drawCircle(
                color = glassColor,
                radius = flaskRadius,
                center = flaskCenter,
                style = Stroke(glassStroke)
            )

            // Flask neck to bottom port (exiting South)
            drawLine(glassColor, Offset(cx - pipeRadius, flaskCenter.y + flaskRadius * 0.7f), Offset(cx - pipeRadius, h), glassStroke)
            drawLine(glassColor, Offset(cx + pipeRadius, flaskCenter.y + flaskRadius * 0.7f), Offset(cx + pipeRadius, h), glassStroke)

            // Fluid exiting south conduit
            drawLine(
                color = Color(0xFF10B981),
                start = Offset(cx, flaskCenter.y + flaskRadius * 0.7f),
                end = Offset(cx, h),
                strokeWidth = pipeRadius * 1.5f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White.copy(alpha = 0.6f),
                start = Offset(cx, flaskCenter.y + flaskRadius * 0.7f),
                end = Offset(cx, h),
                strokeWidth = pipeRadius * 0.55f,
                cap = StrokeCap.Round
            )
            drawGroundGlassJoint(cx, h - 8.dp.toPx(), pipeRadius * 2.2f)
        }

        TileType.TARGET_PRODUCT -> {
            drawReceiverFlask(
                cx = cx,
                cy = cy,
                w = w,
                h = h,
                pipeRadius = pipeRadius,
                glassColor = glassColor,
                glassStroke = glassStroke,
                fillColor = Color(0xFF10B981),
                isWaste = false,
                hasFluid = tile.state.hasFluid,
                flaskFillProgress = flaskFillProgress,
                surfaceRipplePhase = surfaceRipplePhase
            )
        }

        TileType.TARGET_WASTE -> {
            drawReceiverFlask(
                cx = cx,
                cy = cy,
                w = w,
                h = h,
                pipeRadius = pipeRadius,
                glassColor = glassColor,
                glassStroke = glassStroke,
                fillColor = Color(0xFF38BDF8),
                isWaste = true,
                hasFluid = tile.state.hasFluid,
                flaskFillProgress = flaskFillProgress,
                surfaceRipplePhase = surfaceRipplePhase
            )
        }

        TileType.FLASK_HEATED -> {
            val flaskRadius = w * 0.36f
            val flaskCenter = Offset(cx, cy + 6.dp.toPx())

            // Electric heating mantle base
            drawArc(
                brush = Brush.verticalGradient(listOf(Color(0xFFEA580C), Color(0xFF9A3412))),
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(cx - flaskRadius * 1.15f, flaskCenter.y - flaskRadius * 0.2f),
                size = Size(flaskRadius * 2.3f, flaskRadius * 1.35f)
            )

            // Liquid boiling inside flask
            drawCircle(
                color = Color(0xFF10B981).copy(alpha = 0.85f),
                radius = flaskRadius * 0.88f,
                center = flaskCenter
            )

            // Boiling bubbles rising
            val b1 = (bubblePhase * 14.dp.toPx())
            val b2 = (((bubblePhase + 0.5f) % 1f) * 14.dp.toPx())
            drawCircle(Color.White.copy(alpha = 0.9f), 2.5.dp.toPx(), Offset(cx - 6.dp.toPx(), flaskCenter.y + 8.dp.toPx() - b1))
            drawCircle(Color.White.copy(alpha = 0.9f), 2.dp.toPx(), Offset(cx + 8.dp.toPx(), flaskCenter.y + 10.dp.toPx() - b2))
            drawCircle(Color.White.copy(alpha = 0.9f), 3.dp.toPx(), Offset(cx + 1.dp.toPx(), flaskCenter.y + 12.dp.toPx() - b1))

            // Rising vapor particles upwards towards North
            for (i in 0 until 4) {
                val p = (vaporPhase + i * 0.25f) % 1.0f
                val py = flaskCenter.y - p * (flaskRadius + 12.dp.toPx())
                val px = cx + sin(p * 2 * PI.toFloat() + i * 1.5f) * 6.dp.toPx()
                val particleAlpha = if (p < 0.45f) {
                    (0.35f + 0.9f * p).coerceIn(0.35f, 0.78f)
                } else {
                    (0.78f * (1f - (p - 0.45f) / 0.55f)).coerceIn(0f, 0.78f)
                }
                drawCircle(
                    color = Color(0xFFE2E8F0).copy(alpha = particleAlpha),
                    radius = 2.2.dp.toPx() + p * 3.6.dp.toPx(),
                    center = Offset(px, py)
                )
            }

            // Glass round flask boundary
            drawCircle(
                color = glassColor,
                radius = flaskRadius,
                center = flaskCenter,
                style = Stroke(glassStroke)
            )

            // Flask neck exiting North
            drawLine(glassColor, Offset(cx - pipeRadius, 0f), Offset(cx - pipeRadius, flaskCenter.y - flaskRadius * 0.7f), glassStroke)
            drawLine(glassColor, Offset(cx + pipeRadius, 0f), Offset(cx + pipeRadius, flaskCenter.y - flaskRadius * 0.7f), glassStroke)

            // Fluid / vapor stream exiting North
            if (tile.state.hasFluid && fluidProgress > 0f) {
                drawLine(
                    color = fluidColor,
                    start = Offset(cx, flaskCenter.y - flaskRadius * 0.7f),
                    end = Offset(cx, 0f),
                    strokeWidth = pipeRadius * 1.5f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.6f),
                    start = Offset(cx, flaskCenter.y - flaskRadius * 0.7f),
                    end = Offset(cx, 0f),
                    strokeWidth = pipeRadius * 0.55f,
                    cap = StrokeCap.Round
                )
            }
            drawGroundGlassJoint(cx, 8.dp.toPx(), pipeRadius * 2.2f)
        }

        TileType.PUMP_PERISTALTIC -> {
            val pumpRadius = w * 0.32f
            val pumpCenter = Offset(cx, cy)

            // Fluid stream through pipe
            if (tile.state.hasFluid && fluidProgress > 0f) {
                drawLine(
                    color = fluidColor,
                    start = Offset(cx, h),
                    end = Offset(cx, 0f),
                    strokeWidth = pipeRadius * 1.5f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.6f),
                    start = Offset(cx, h),
                    end = Offset(cx, 0f),
                    strokeWidth = pipeRadius * 0.55f,
                    cap = StrokeCap.Round
                )
            }

            // Pipe walls S and N
            drawLine(glassColor, Offset(cx - pipeRadius, 0f), Offset(cx - pipeRadius, cy - pumpRadius), glassStroke)
            drawLine(glassColor, Offset(cx + pipeRadius, 0f), Offset(cx + pipeRadius, cy - pumpRadius), glassStroke)
            drawLine(glassColor, Offset(cx - pipeRadius, cy + pumpRadius), Offset(cx - pipeRadius, h), glassStroke)
            drawLine(glassColor, Offset(cx + pipeRadius, cy + pumpRadius), Offset(cx + pipeRadius, h), glassStroke)

            // Pump casing housing
            drawCircle(
                color = Color(0xFF1E293B),
                radius = pumpRadius,
                center = pumpCenter
            )
            drawCircle(
                color = Color(0xFF38BDF8),
                radius = pumpRadius,
                center = pumpCenter,
                style = Stroke(glassStroke)
            )

            // Central rotating rotor hub
            drawCircle(
                color = Color(0xFF64748B),
                radius = pumpRadius * 0.38f,
                center = pumpCenter
            )

            // Peristaltic rollers rotating around center
            val rollerAngleBase = bubblePhase * 2f * PI.toFloat()
            for (i in 0 until 3) {
                val angle = rollerAngleBase + i * (2f * PI.toFloat() / 3f)
                val rx = cx + cos(angle) * (pumpRadius * 0.62f)
                val ry = cy + sin(angle) * (pumpRadius * 0.62f)
                drawCircle(
                    color = Color(0xFF38BDF8),
                    radius = 4.5.dp.toPx(),
                    center = Offset(rx, ry)
                )
                drawCircle(
                    color = Color.White,
                    radius = 2.dp.toPx(),
                    center = Offset(rx, ry)
                )
            }

            drawGroundGlassJoint(cx, 8.dp.toPx(), pipeRadius * 2.2f)
            drawGroundGlassJoint(cx, h - 8.dp.toPx(), pipeRadius * 2.2f)
        }

        TileType.VIGREUX_COLUMN -> {
            if (tile.state.hasFluid && fluidProgress > 0f) {
                val flowH = h * fluidProgress
                drawLine(
                    color = fluidColor,
                    start = Offset(cx, h),
                    end = Offset(cx, h - flowH),
                    strokeWidth = pipeRadius * 1.5f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.5f),
                    start = Offset(cx, h),
                    end = Offset(cx, h - flowH),
                    strokeWidth = pipeRadius * 0.5f,
                    cap = StrokeCap.Round
                )
                for (i in 0 until 3) {
                    val p = (vaporPhase + i * 0.33f) % 1.0f
                    val py = h - p * flowH
                    val px = cx + sin(p * 3 * PI.toFloat() + i) * 4.dp.toPx()
                    drawCircle(
                        color = Color.White.copy(alpha = 0.6f * (1f - p)),
                        radius = 2.dp.toPx(),
                        center = Offset(px, py)
                    )
                }
            }

            // Glass walls
            drawLine(glassColor, Offset(cx - pipeRadius, 0f), Offset(cx - pipeRadius, h), glassStroke)
            drawLine(glassColor, Offset(cx + pipeRadius, 0f), Offset(cx + pipeRadius, h), glassStroke)

            // Vigreux column indentations
            val spikeCount = 5
            for (i in 1..spikeCount) {
                val spikeY = h * (i.toFloat() / (spikeCount + 1))
                drawLine(
                    color = glassColor,
                    start = Offset(cx - pipeRadius, spikeY),
                    end = Offset(cx - pipeRadius * 0.2f, spikeY + 2.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = glassColor,
                    start = Offset(cx + pipeRadius, spikeY + 3.dp.toPx()),
                    end = Offset(cx + pipeRadius * 0.2f, spikeY + 5.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            drawGroundGlassJoint(cx, 8.dp.toPx(), pipeRadius * 2.2f)
            drawGroundGlassJoint(cx, h - 8.dp.toPx(), pipeRadius * 2.2f)
            drawKeckClip(cx, 10.dp.toPx(), pipeRadius * 2f)
        }

        TileType.ADAPTER_CLAISEN -> {
            if (tile.state.hasFluid && fluidProgress > 0f) {
                drawLine(
                    color = fluidColor,
                    start = Offset(cx, h),
                    end = Offset(cx, cy),
                    strokeWidth = pipeRadius * 1.5f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = fluidColor,
                    start = Offset(cx, cy),
                    end = Offset(cx, 0f),
                    strokeWidth = pipeRadius * 1.5f,
                    cap = StrokeCap.Round
                )
                if (fluidProgress > 0.4f) {
                    val branchProgress = ((fluidProgress - 0.4f) / 0.6f).coerceIn(0f, 1f)
                    drawLine(
                        color = fluidColor,
                        start = Offset(cx, cy),
                        end = Offset(cx + (w - cx) * branchProgress, cy),
                        strokeWidth = pipeRadius * 1.5f,
                        cap = StrokeCap.Round
                    )
                }
            }

            // Glass walls
            drawLine(glassColor, Offset(cx - pipeRadius, 0f), Offset(cx - pipeRadius, h), glassStroke)
            drawLine(glassColor, Offset(cx + pipeRadius, 0f), Offset(cx + pipeRadius, cy - pipeRadius), glassStroke)
            drawLine(glassColor, Offset(cx + pipeRadius, cy + pipeRadius), Offset(cx + pipeRadius, h), glassStroke)
            drawLine(glassColor, Offset(cx + pipeRadius, cy - pipeRadius), Offset(w, cy - pipeRadius), glassStroke)
            drawLine(glassColor, Offset(cx + pipeRadius, cy + pipeRadius), Offset(w, cy + pipeRadius), glassStroke)

            drawGroundGlassJoint(cx, 8.dp.toPx(), pipeRadius * 2.2f)
            drawGroundGlassJoint(cx, h - 8.dp.toPx(), pipeRadius * 2.2f)
            drawGroundGlassJointRotated(w - 8.dp.toPx(), cy, pipeRadius * 2.2f)
        }

        TileType.VACUUM_ADAPTER -> {
            if (tile.state.hasFluid && fluidProgress > 0f) {
                val flowH = h * fluidProgress
                drawLine(
                    color = fluidColor,
                    start = Offset(cx, 0f),
                    end = Offset(cx, flowH),
                    strokeWidth = pipeRadius * 1.5f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.6f),
                    start = Offset(cx, 0f),
                    end = Offset(cx, flowH),
                    strokeWidth = pipeRadius * 0.55f,
                    cap = StrokeCap.Round
                )
            }

            // Glass conduit N to S
            drawLine(glassColor, Offset(cx - pipeRadius, 0f), Offset(cx - pipeRadius, h), glassStroke)
            drawLine(glassColor, Offset(cx + pipeRadius, 0f), Offset(cx + pipeRadius, cy - pipeRadius * 0.6f), glassStroke)
            drawLine(glassColor, Offset(cx + pipeRadius, cy + pipeRadius * 0.6f), Offset(cx + pipeRadius, h), glassStroke)

            // Side vacuum hose barb arm to East
            val barbArmTop = cy - pipeRadius * 0.6f
            val barbArmBottom = cy + pipeRadius * 0.6f
            drawLine(glassColor, Offset(cx + pipeRadius, barbArmTop), Offset(w, barbArmTop), glassStroke)
            drawLine(glassColor, Offset(cx + pipeRadius, barbArmBottom), Offset(w, barbArmBottom), glassStroke)

            // Hose barb ridges
            for (i in 1..3) {
                val bx = w - i * 5.dp.toPx()
                drawLine(Color(0xFF38BDF8), Offset(bx, barbArmTop - 2.dp.toPx()), Offset(bx, barbArmBottom + 2.dp.toPx()), 1.5.dp.toPx())
            }

            drawGroundGlassJoint(cx, 8.dp.toPx(), pipeRadius * 2.2f)
            drawGroundGlassJoint(cx, h - 8.dp.toPx(), pipeRadius * 2.2f)
        }

        TileType.FLASK_RECEIVER -> {
            drawReceiverFlask(
                cx = cx,
                cy = cy,
                w = w,
                h = h,
                pipeRadius = pipeRadius,
                glassColor = glassColor,
                glassStroke = glassStroke,
                fillColor = Color(0xFFF59E0B),
                isWaste = false,
                hasFluid = tile.state.hasFluid,
                flaskFillProgress = flaskFillProgress,
                surfaceRipplePhase = surfaceRipplePhase
            )
        }

        TileType.EMPTY -> {}
        else -> {}
    }
}

// 4. FLASK FILLING ANIMATION (Target Meniscus & Ripple)
private fun DrawScope.drawReceiverFlask(
    cx: Float,
    cy: Float,
    w: Float,
    h: Float,
    pipeRadius: Float,
    glassColor: Color,
    glassStroke: Float,
    fillColor: Color,
    isWaste: Boolean,
    hasFluid: Boolean,
    flaskFillProgress: Float,
    surfaceRipplePhase: Float
) {
    val flaskTopY = h * 0.28f
    val flaskBottomY = h * 0.92f
    val baseHalfWidth = w * 0.42f

    // Neck
    drawLine(glassColor, Offset(cx - pipeRadius, 0f), Offset(cx - pipeRadius, flaskTopY), glassStroke)
    drawLine(glassColor, Offset(cx + pipeRadius, 0f), Offset(cx + pipeRadius, flaskTopY), glassStroke)
    drawGroundGlassJoint(cx, 8.dp.toPx(), pipeRadius * 2.2f)

    // Conical Erlenmeyer flask body
    val erlenPath = Path().apply {
        moveTo(cx - pipeRadius, flaskTopY)
        lineTo(cx - baseHalfWidth, flaskBottomY)
        quadraticBezierTo(cx - baseHalfWidth, flaskBottomY + 4.dp.toPx(), cx - baseHalfWidth + 6.dp.toPx(), flaskBottomY + 4.dp.toPx())
        lineTo(cx + baseHalfWidth - 6.dp.toPx(), flaskBottomY + 4.dp.toPx())
        quadraticBezierTo(cx + baseHalfWidth, flaskBottomY + 4.dp.toPx(), cx + baseHalfWidth, flaskBottomY)
        lineTo(cx + pipeRadius, flaskTopY)
        close()
    }

    if (hasFluid && flaskFillProgress > 0f) {
        val maxFillHeight = (flaskBottomY - flaskTopY) * 0.65f
        val currentFillHeight = maxFillHeight * flaskFillProgress
        val liquidLevelY = flaskBottomY - currentFillHeight

        // Conical width at liquidLevelY
        val progressRatio = currentFillHeight / (flaskBottomY - flaskTopY)
        val surfaceHalfWidth = (baseHalfWidth * 0.85f) - progressRatio * (baseHalfWidth * 0.35f)

        // Realistic concave meniscus: edges raised against glass wall, dipped in center
        val rippleAmp = if (flaskFillProgress < 1f) 1.8.dp.toPx() else 0.7.dp.toPx()
        val meniscusRipple = sin(surfaceRipplePhase * 2 * PI.toFloat()) * rippleAmp
        val meniscusEdgeY = liquidLevelY - 2.dp.toPx()
        val meniscusCenterY = liquidLevelY + 1.5.dp.toPx() + meniscusRipple

        // Filling liquid body with curved meniscus
        val liquidPath = Path().apply {
            moveTo(cx - baseHalfWidth * 0.85f, flaskBottomY + 2.dp.toPx())
            lineTo(cx - surfaceHalfWidth, meniscusEdgeY)
            quadraticBezierTo(cx, meniscusCenterY, cx + surfaceHalfWidth, meniscusEdgeY)
            lineTo(cx + baseHalfWidth * 0.85f, flaskBottomY + 2.dp.toPx())
            close()
        }
        drawPath(liquidPath, color = fillColor.copy(alpha = 0.85f))

        // Glowing meniscus surface highlight
        val meniscusHighlight = Path().apply {
            moveTo(cx - surfaceHalfWidth, meniscusEdgeY)
            quadraticBezierTo(cx, meniscusCenterY, cx + surfaceHalfWidth, meniscusEdgeY)
        }
        drawPath(
            path = meniscusHighlight,
            color = Color.White.copy(alpha = 0.7f),
            style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
        )

        // Pouring liquid stream from neck down to meniscus surface
        val streamEndY = meniscusCenterY.coerceAtMost(flaskBottomY)
        drawLine(
            color = fillColor,
            start = Offset(cx, 0f),
            end = Offset(cx, streamEndY),
            strokeWidth = pipeRadius * 0.8f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.White.copy(alpha = 0.65f),
            start = Offset(cx, 0f),
            end = Offset(cx, streamEndY),
            strokeWidth = pipeRadius * 0.35f,
            cap = StrokeCap.Round
        )

        // Expanding ripple rings at liquid surface impact point
        val rippleR = (surfaceRipplePhase * 8.dp.toPx()).coerceAtLeast(1.dp.toPx())
        val rippleAlpha = (1f - surfaceRipplePhase) * 0.65f
        drawOval(
            color = Color.White.copy(alpha = rippleAlpha),
            topLeft = Offset(cx - rippleR, streamEndY - rippleR * 0.35f),
            size = Size(rippleR * 2f, rippleR * 0.7f),
            style = Stroke(1.2.dp.toPx())
        )
    }

    drawPath(erlenPath, glassColor, style = Stroke(glassStroke))

    // Graduated volume tick marks
    val tickColor = Color.White.copy(alpha = 0.5f)
    for (i in 1..3) {
        val ty = flaskBottomY - i * 10.dp.toPx()
        drawLine(tickColor, Offset(cx - 8.dp.toPx(), ty), Offset(cx + 8.dp.toPx(), ty), 1.dp.toPx())
    }

    // Waste vs Product emblem badge
    if (isWaste) {
        drawCircle(color = Color(0xFFEF4444), radius = 4.dp.toPx(), center = Offset(cx, flaskBottomY - 14.dp.toPx()))
    } else {
        drawCircle(color = Color(0xFF10B981), radius = 4.dp.toPx(), center = Offset(cx, flaskBottomY - 14.dp.toPx()))
    }
}

private fun DrawScope.drawGroundGlassJoint(cx: Float, y: Float, width: Float) {
    val h = 6.dp.toPx()
    drawRoundRect(
        color = Color(0xFF94A3B8).copy(alpha = 0.65f),
        topLeft = Offset(cx - width / 2f, y - h / 2f),
        size = Size(width, h),
        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
    )
}

private fun DrawScope.drawGroundGlassJointRotated(x: Float, cy: Float, height: Float) {
    val w = 6.dp.toPx()
    drawRoundRect(
        color = Color(0xFF94A3B8).copy(alpha = 0.65f),
        topLeft = Offset(x - w / 2f, cy - height / 2f),
        size = Size(w, height),
        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
    )
}

private fun DrawScope.drawKeckClip(cx: Float, y: Float, width: Float) {
    drawRoundRect(
        color = Color(0xFFFACC15),
        topLeft = Offset(cx - width * 0.45f, y - 2.5.dp.toPx()),
        size = Size(width * 0.9f, 5.dp.toPx()),
        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
    )
}

private fun DrawScope.drawAnimatedBubblesVertical(cx: Float, h: Float, bubblePhase: Float, fluidColor: Color) {
    val bubbleColor = Color.White.copy(alpha = 0.85f)
    val y1 = ((bubblePhase * h) % h)
    val y2 = (((bubblePhase + 0.5f) * h) % h)
    drawCircle(bubbleColor, 2.5.dp.toPx(), Offset(cx - 3.dp.toPx(), y1))
    drawCircle(bubbleColor, 2.dp.toPx(), Offset(cx + 2.dp.toPx(), y2))
}
