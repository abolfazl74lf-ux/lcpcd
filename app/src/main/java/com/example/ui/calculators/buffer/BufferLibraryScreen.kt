package com.example.ui.calculators.buffer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.dashboard.LocalDashboardViewModel
import com.example.ui.theme.OutlineColor
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BufferLibraryScreen(
    onNavigateToCalculator: (String) -> Unit,
    onBack: () -> Unit
) {
    var showTheorySheet by remember { mutableStateOf(false) }

    if (showTheorySheet) {
        @OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
        androidx.compose.material3.ModalBottomSheet(onDismissRequest = { showTheorySheet = false }) {
            com.example.ui.components.BufferPhTheoryContent()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Buffer Preparation Library",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showTheorySheet = true }) {
                        Icon(Icons.Outlined.Info, contentDescription = "Theory")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                ) {
                    Text(
                        text = "Select a standard laboratory buffer below to calculate required component masses based on the Henderson-Hasselbalch equation.",
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            items(BufferViewModel.bufferDatabase, key = { it.id }) { buffer ->
                BufferLibraryItemCard(
                    buffer = buffer,
                    onClick = { onNavigateToCalculator(buffer.id) }
                )
            }
        }
    }
}

@Composable
fun BufferLibraryItemCard(
    buffer: BufferRecipe,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("buffer_item_${buffer.id}"),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(40.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Science,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp)
            ) {
                Text(
                    text = buffer.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "pKa = ${buffer.formattedPkas}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            BufferCapacitySparkline(
                pKas = buffer.pKas,
                modifier = Modifier
                    .weight(0.95f)
                    .height(40.dp)
                    .testTag("buffer_sparkline_${buffer.id}")
            )
        }
    }
}

@Composable
fun BufferCapacitySparkline(
    pKas: List<Double>,
    modifier: Modifier = Modifier,
    minScalePh: Float = 0f,
    maxScalePh: Float = 14f
) {
    val curveColor = MaterialTheme.colorScheme.primary
    val axisColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f)
    val tickColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
    val labelColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
    val textMeasurer = rememberTextMeasurer()

    val sortedPkas = remember(pKas) { pKas.sorted() }
    val minEffectivePh = remember(sortedPkas, minScalePh, maxScalePh) {
        ((sortedPkas.firstOrNull() ?: 7.0) - 1.0).coerceIn(minScalePh.toDouble(), maxScalePh.toDouble())
    }
    val maxEffectivePh = remember(sortedPkas, minScalePh, maxScalePh) {
        ((sortedPkas.lastOrNull() ?: 7.0) + 1.0).coerceIn(minScalePh.toDouble(), maxScalePh.toDouble())
    }

    val lowLabel = remember(minEffectivePh) { String.format(Locale.US, "%.1f", minEffectivePh) }
    val highLabel = remember(maxEffectivePh) { String.format(Locale.US, "%.1f", maxEffectivePh) }
    val labelStyle = TextStyle(
        color = labelColor,
        fontSize = 9.sp,
        fontWeight = FontWeight.Medium
    )

    Canvas(modifier = modifier) {
        if (sortedPkas.isEmpty()) return@Canvas

        val horizontalPadding = 8.dp.toPx()
        val usableWidth = (size.width - horizontalPadding * 2f).coerceAtLeast(1f)
        val scaleSpan = (maxScalePh - minScalePh).coerceAtLeast(1f)

        fun phToX(ph: Double): Float {
            val fraction = ((ph.toFloat() - minScalePh) / scaleSpan).coerceIn(0f, 1f)
            return horizontalPadding + fraction * usableWidth
        }

        val baselineY = size.height * 0.60f
        val peakY = 4.dp.toPx()

        // 1. Subtle horizontal pH baseline (pH 0 to 14)
        drawLine(
            color = axisColor,
            start = Offset(horizontalPadding, baselineY),
            end = Offset(size.width - horizontalPadding, baselineY),
            strokeWidth = 1.dp.toPx(),
            cap = StrokeCap.Round
        )

        // 2. Iterate through each pKa value and draw its buffering capacity bell curve (pKa - 1 to pKa + 1)
        sortedPkas.forEach { pKa ->
            val lowPh = (pKa - 1.0).coerceIn(minScalePh.toDouble(), maxScalePh.toDouble())
            val highPh = (pKa + 1.0).coerceIn(minScalePh.toDouble(), maxScalePh.toDouble())
            val peakPh = pKa.coerceIn(minScalePh.toDouble(), maxScalePh.toDouble())

            val xStart = phToX(lowPh)
            val xPeak = phToX(peakPh)
            val xEnd = phToX(highPh)
            val curveSpan = (xEnd - xStart).coerceAtLeast(4f)

            val bellCurvePath = Path().apply {
                moveTo(xStart, baselineY)
                cubicTo(
                    xStart + curveSpan * 0.25f, baselineY,
                    xPeak - curveSpan * 0.20f, peakY,
                    xPeak, peakY
                )
                cubicTo(
                    xPeak + curveSpan * 0.20f, peakY,
                    xEnd - curveSpan * 0.25f, baselineY,
                    xEnd, baselineY
                )
            }

            val fillPath = Path().apply {
                addPath(bellCurvePath)
                lineTo(xEnd, baselineY)
                lineTo(xStart, baselineY)
                close()
            }

            // Additive blending so overlapping pKa zones visually merge into a continuous high-capacity zone
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        curveColor.copy(alpha = 0.38f),
                        curveColor.copy(alpha = 0.06f)
                    ),
                    startY = peakY,
                    endY = baselineY
                ),
                blendMode = BlendMode.Plus
            )

            drawPath(
                path = bellCurvePath,
                color = curveColor.copy(alpha = 0.9f),
                style = Stroke(
                    width = 1.6.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // Subtle vertical tick mark on the baseline at exact pKa
            drawLine(
                color = tickColor,
                start = Offset(xPeak, baselineY - 2.dp.toPx()),
                end = Offset(xPeak, baselineY + 2.5.dp.toPx()),
                strokeWidth = 1.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Peak indicator dot at exact pKa
            drawCircle(
                color = curveColor,
                radius = 2.dp.toPx(),
                center = Offset(xPeak, peakY)
            )
        }

        // 3. Clean outer effective buffering boundary labels (min(pKa) - 1 and max(pKa) + 1)
        val xMinStart = phToX(minEffectivePh)
        val xMaxEnd = phToX(maxEffectivePh)
        val xFirstPeak = phToX(sortedPkas.first().coerceIn(minScalePh.toDouble(), maxScalePh.toDouble()))
        val xLastPeak = phToX(sortedPkas.last().coerceIn(minScalePh.toDouble(), maxScalePh.toDouble()))

        val lowMeasured = textMeasurer.measure(text = lowLabel, style = labelStyle)
        val highMeasured = textMeasurer.measure(text = highLabel, style = labelStyle)
        val labelTopY = (baselineY + 2.dp.toPx()).coerceAtMost(size.height - lowMeasured.size.height)

        val lowX = (xMinStart - lowMeasured.size.width * 0.75f)
            .coerceIn(0f, (xFirstPeak - lowMeasured.size.width - 1.dp.toPx()).coerceAtLeast(0f))
        val minHighX = (lowX + lowMeasured.size.width + 4.dp.toPx())
            .coerceAtLeast(xLastPeak + 1.dp.toPx())
            .coerceAtMost((size.width - highMeasured.size.width).coerceAtLeast(0f))
        val highX = (xMaxEnd - highMeasured.size.width * 0.25f)
            .coerceIn(
                minHighX,
                (size.width - highMeasured.size.width).coerceAtLeast(0f)
            )

        drawText(
            textLayoutResult = lowMeasured,
            topLeft = Offset(lowX, labelTopY)
        )
        drawText(
            textLayoutResult = highMeasured,
            topLeft = Offset(highX, labelTopY)
        )
    }
}

