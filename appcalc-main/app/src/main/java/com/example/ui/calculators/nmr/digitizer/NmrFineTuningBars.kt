package com.example.ui.calculators.nmr.digitizer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.calculators.nmr.Multiplicity
import com.example.ui.calculators.nmr.NmrCalibrationAxis
import com.example.ui.calculators.nmr.NmrCalibrationPinType
import com.example.ui.calculators.nmr.NmrPeak
import com.example.ui.theme.PrimaryPurple

/**
 * Floating Micro-Adjuster & Multiplicity Selector Bar for active 1H-NMR Peaks.
 *
 * Features:
 * - Active Peak Display: Shows current chemical shift (e.g. `δ 2.45 ppm`) and multiplicity.
 * - Micro-ppm Nudge Buttons: [-1.0], [-0.1], [-0.01], [+0.01], [+0.1], [+1.0] ppm.
 * - Multiplicity Chip Selector: s, d, t, q, quin, sex, m, dd, br s.
 * - "Search in Library" action button to instantly lookup matching proton environments.
 * - Delete and Close actions.
 */
@Composable
fun NmrPeakFineTuningBar(
    selectedPeak: NmrPeak?,
    onNudge: (deltaPpm: Double) -> Unit,
    onMultiplicitySelected: (Multiplicity) -> Unit,
    onSearchInLibrary: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = selectedPeak != null,
        enter = fadeIn(animationSpec = androidx.compose.animation.core.tween(250)) +
                slideInVertically(
                    initialOffsetY = { fullHeight -> fullHeight },
                    animationSpec = androidx.compose.animation.core.spring(
                        dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                        stiffness = androidx.compose.animation.core.Spring.StiffnessLow
                    )
                ),
        exit = fadeOut(animationSpec = androidx.compose.animation.core.tween(200)) +
                slideOutVertically(
                    targetOffsetY = { fullHeight -> fullHeight },
                    animationSpec = androidx.compose.animation.core.tween(200)
                ),
        modifier = modifier
    ) {
        if (selectedPeak != null) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 6.dp,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("nmr_peak_fine_tuning_bar")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Row 1: Active Peak Information, Nudge Buttons, Search & Delete
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Peak indicator & shift
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(Color(0xFFFFB300), CircleShape)
                            )
                            Text(
                                text = "δ ${String.format("%.2f", selectedPeak.ppm)} ppm",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = PrimaryPurple.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = selectedPeak.multiplicity.code,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryPurple,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }

                        // Action Buttons: Search in Library, Delete, Close
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onSearchInLibrary,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(32.dp).testTag("nmr_search_in_library_button")
                            ) {
                                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Library", style = MaterialTheme.typography.labelSmall)
                            }

                            IconButton(
                                onClick = onDelete,
                                modifier = Modifier.size(32.dp).testTag("nmr_delete_peak_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete Peak",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            IconButton(
                                onClick = onClose,
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    // Row 2: Micro-ppm Nudge Step Buttons
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Nudge:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 4.dp)
                        )

                        val nudgeSteps = listOf(-1.0, -0.10, -0.01, +0.01, +0.10, +1.0)
                        nudgeSteps.forEach { step ->
                            val label = if (step > 0) "+$step" else "$step"
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .clickable { onNudge(step) }
                                    .testTag("nmr_nudge_${label.replace(".", "_")}")
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // Row 3: Multiplicity Chip Selector
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "Multiplicity:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 4.dp)
                        )

                        Multiplicity.entries.forEach { mult ->
                            val isSelected = selectedPeak.multiplicity == mult
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) PrimaryPurple else MaterialTheme.colorScheme.surfaceContainerHighest,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 0.75.dp,
                                    color = if (isSelected) PrimaryPurple else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier
                                    .clickable { onMultiplicitySelected(mult) }
                                    .testTag("multiplicity_chip_${mult.code}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = mult.code,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "(${mult.label})",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        color = if (isSelected) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact floating Micro-Adjuster for active NMR Calibration Pins.
 */
@Composable
fun NmrCalibrationFineTuningBar(
    selectedPin: NmrCalibrationPinType?,
    calibration: NmrCalibrationAxis,
    onNudge: (deltaPx: Int) -> Unit,
    onDeleteSplitPin: () -> Unit = {},
    onEditPpm: (() -> Unit)? = null,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = selectedPin != null,
        enter = fadeIn(animationSpec = androidx.compose.animation.core.tween(250)) +
                slideInVertically(
                    initialOffsetY = { fullHeight -> fullHeight },
                    animationSpec = androidx.compose.animation.core.spring(
                        dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
                        stiffness = androidx.compose.animation.core.Spring.StiffnessLow
                    )
                ),
        exit = fadeOut(animationSpec = androidx.compose.animation.core.tween(200)) +
                slideOutVertically(
                    targetOffsetY = { fullHeight -> fullHeight },
                    animationSpec = androidx.compose.animation.core.tween(200)
                ),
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
                    .testTag("nmr_calibration_fine_tuning_bar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val dotColor = if (selectedPin == NmrCalibrationPinType.MID) Color(0xFF9C27B0) else Color(0xFFFF9800)
                    val pinName = when (selectedPin) {
                        NmrCalibrationPinType.START -> "Left (${String.format("%.1f", calibration.startAnchor.ppm)} ppm)"
                        NmrCalibrationPinType.END -> "Right (${String.format("%.1f", calibration.endAnchor.ppm)} ppm)"
                        NmrCalibrationPinType.MID -> "Split (${String.format("%.1f", calibration.midAnchor?.ppm ?: 6.0)} ppm)"
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = if (onEditPpm != null) {
                            Modifier.clickable(onClick = onEditPpm).padding(horizontal = 4.dp, vertical = 4.dp)
                        } else {
                            Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                        }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(dotColor, CircleShape)
                        )
                        Text(
                            text = pinName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (onEditPpm != null) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Anchor PPM",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    // Nudge buttons
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        listOf(-10, -1, 1, 10).forEach { delta ->
                            val label = if (delta > 0) "+$delta" else "$delta"
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                modifier = Modifier.clickable { onNudge(delta) }
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 3.dp)
                                )
                            }
                        }

                        if (selectedPin == NmrCalibrationPinType.MID) {
                            IconButton(onClick = onDeleteSplitPin, modifier = Modifier.size(28.dp)) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete Split Pin",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
