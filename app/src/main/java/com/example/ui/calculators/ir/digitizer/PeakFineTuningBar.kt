package com.example.ui.calculators.ir.digitizer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ir.CalibrationPinType
import com.example.data.ir.FtIrPeak
import com.example.data.ir.IrCalibrationAxis
import com.example.data.ir.IrMarker
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Compact floating Micro-Adjuster Composable Bar for active FT-IR peak fine-tuning.
 *
 * Placed directly below the spectrum canvas (above the "Analyze Spectrum" button).
 * Solves the high-density coordinate dragging issue where 400 - 4000 cm⁻¹ over screen
 * width makes touch dragging coarse.
 *
 * Features:
 * - Visibility: Only visible when selectedPeak != null (slideInVertically + fadeIn).
 * - Left: Active Peak Value Display (e.g. "3,180 cm⁻¹" in bold monospaced typography).
 * - Center: 4 Micro-Nudge Buttons: [-10] | [-1] | [+1] | [+10] cm⁻¹, each calling onNudge(delta).
 * - Right: Quick Delete IconButton (Trash icon with red/error tint) + Close/Deselect button (X icon).
 * - Styling: Compact height (44-48.dp), rounded surface with elevation/card background.
 */
@Composable
fun PeakFineTuningBar(
    selectedPeak: FtIrPeak?,
    onNudge: (delta: Int) -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = selectedPeak != null,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier
    ) {
        if (selectedPeak != null) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 4.dp,
                shadowElevation = 6.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("peak_fine_tuning_bar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Left: Active Peak Value Display (e.g., "3,180 cm⁻¹")
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // High-contrast Amber indicator dot
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(Color(0xFFFFB300), CircleShape)
                        )
                        val formattedWn = String.format(Locale.US, "%,d cm⁻¹", selectedPeak.wavenumber.roundToInt())
                        Text(
                            text = formattedWn,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("peak_value_display")
                        )
                    }

                    // Center: 4 Micro-Nudge Buttons [-10] | [-1] | [+1] | [+10]
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NudgeStepButton(delta = -10, onNudge = onNudge)
                        NudgeStepButton(delta = -1, onNudge = onNudge)
                        NudgeStepButton(delta = 1, onNudge = onNudge)
                        NudgeStepButton(delta = 10, onNudge = onNudge)
                    }

                    // Right: Quick Delete (Trash) and Close/Deselect (X)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        // Quick Delete IconButton
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("delete_peak_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete Selected Peak",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // Close/Deselect Button
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("close_fine_tuning_bar_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Deselect Peak",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact floating Micro-Adjuster Composable Bar for active FT-IR Calibration Pin fine-tuning.
 *
 * Placed directly below the spectrum canvas (above the "Analyze Spectrum" button).
 *
 * Features:
 * - Display the calibration handle name & current pixel/value position (with an orange/purple indicator dot).
 * - Provide [-10] [-1] [+1] [+10] micro-pixel nudges to precisely nudge the calibration pin's X-coordinate.
 * - Real-time axis recalculation as calibration pins are nudged.
 */
@Composable
fun CalibrationFineTuningBar(
    selectedPin: CalibrationPinType?,
    calibration: IrCalibrationAxis,
    onNudge: (delta: Int) -> Unit,
    onDeleteSplitPin: () -> Unit = {},
    onEditWavenumber: (() -> Unit)? = null,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = selectedPin != null,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier
    ) {
        if (selectedPin != null) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 4.dp,
                shadowElevation = 6.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("calibration_fine_tuning_bar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Left: Indicator dot, Handle info, and Edit Wavenumber Button
                    val dotColor = if (selectedPin == CalibrationPinType.MID) {
                        Color(0xFF9C27B0) // Purple for split pin
                    } else {
                        Color(0xFFFF9800) // Orange for left/right reference anchors
                    }

                    val (pinName, normX) = when (selectedPin) {
                        CalibrationPinType.START -> "Left (${calibration.startAnchor.wavenumber.roundToInt()} cm⁻¹)" to calibration.startAnchor.normalizedX
                        CalibrationPinType.END -> "Right (${calibration.endAnchor.wavenumber.roundToInt()} cm⁻¹)" to calibration.endAnchor.normalizedX
                        CalibrationPinType.MID -> "Split (${calibration.midAnchor?.wavenumber?.roundToInt() ?: 2000} cm⁻¹)" to (calibration.midAnchor?.normalizedX ?: 0.5f)
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = if (onEditWavenumber != null) {
                            Modifier
                                .clickable(onClick = onEditWavenumber)
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                        } else {
                            Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                        }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(dotColor, CircleShape)
                        )
                        Column(verticalArrangement = Arrangement.Center) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = pinName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.testTag("calibration_value_display")
                                )
                                if (onEditWavenumber != null) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Edit Wavenumber",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                            Text(
                                text = String.format(Locale.US, "pos: %.3f", normX),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Center: 4 Micro-Nudge Buttons [-10] | [-1] | [+1] | [+10]
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NudgeStepButton(delta = -10, onNudge = onNudge)
                        NudgeStepButton(delta = -1, onNudge = onNudge)
                        NudgeStepButton(delta = 1, onNudge = onNudge)
                        NudgeStepButton(delta = 10, onNudge = onNudge)
                    }

                    // Right: Actions
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (selectedPin == CalibrationPinType.MID) {
                            IconButton(
                                onClick = onDeleteSplitPin,
                                modifier = Modifier
                                    .size(34.dp)
                                    .testTag("delete_split_pin_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Remove Split Pin",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = onClose,
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("close_fine_tuning_bar_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Deselect Calibration Pin",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Overload of [PeakFineTuningBar] accepting an [IrMarker] for direct compatibility with marker models.
 */
@Composable
fun PeakFineTuningBar(
    selectedMarker: IrMarker?,
    onNudge: (delta: Int) -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val peak = selectedMarker?.let {
        FtIrPeak(
            id = it.id,
            wavenumber = it.wavenumber,
            transmission = it.transmission
        )
    }
    PeakFineTuningBar(
        selectedPeak = peak,
        onNudge = onNudge,
        onDelete = onDelete,
        onClose = onClose,
        modifier = modifier
    )
}

@Composable
private fun NudgeStepButton(
    delta: Int,
    onNudge: (delta: Int) -> Unit
) {
    val label = if (delta > 0) "+$delta" else "$delta"
    Surface(
        onClick = { onNudge(delta) },
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier
            .size(width = 34.dp, height = 30.dp)
            .testTag("nudge_button_$label")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
