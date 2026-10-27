package com.example.ui.calculators.carbonnmr.digitizer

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
import com.example.ui.calculators.carbonnmr.Carbon13Peak
import com.example.ui.calculators.carbonnmr.CarbonNmrCalibrationAxis
import com.example.ui.calculators.carbonnmr.CarbonNmrCalibrationPinType
import com.example.ui.calculators.carbonnmr.CarbonType
import com.example.ui.theme.PrimaryPurple

/**
 * Floating Fine-Tuning & Carbon/DEPT Type Classification Bar for active 13C-NMR Peaks.
 *
 * Requirements:
 * - Active Peak Display: Shows current chemical shift (e.g. `δ 172.5 ppm`) with 1 decimal precision.
 * - Step Buttons tailored for 13C wide range: [-10.0], [-1.0], [-0.1], [+0.1], [+1.0], [+10.0] ppm.
 * - Carbon Type & DEPT Signal Classification Chips:
 *   * C (Quat) (Quaternary Carbon / Cq - no DEPT)
 *   * CH (Methine - DEPT-90 / DEPT-135 positive)
 *   * CH₂ (Methylene - DEPT-135 negative/inverted)
 *   * CH₃ (Methyl - DEPT-135 positive)
 *   * C=O (Carbonyl)
 *   * Arom / Olef (Aromatic / Alkene)
 *   * Unassigned (Default)
 * - Shift Library Cross-Reference: "Lookup in Library" button to switch to Library tab and filter ±5.0 ppm.
 * - Delete button (Bin icon) to remove the selected peak.
 */
@Composable
fun CarbonNmrPeakFineTuningBar(
    selectedPeak: Carbon13Peak?,
    onNudge: (deltaPpm: Double) -> Unit,
    onCarbonTypeSelected: (CarbonType) -> Unit,
    onLookupInLibrary: () -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit,
    onDirectEditPpm: (() -> Unit)? = null,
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
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 5.dp,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("carbon_nmr_peak_fine_tuning_bar")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Row 1: Active Peak Chemical Shift Display, Direct Edit, Lookup in Library, Delete, Close
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Peak shift indicator
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = if (onDirectEditPpm != null) {
                                Modifier.clickable(onClick = onDirectEditPpm).padding(vertical = 2.dp)
                            } else Modifier
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(Color(0xFF0288D1), CircleShape)
                            )
                            Text(
                                text = "δ ${String.format("%.1f", selectedPeak.ppm)} ppm",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.testTag("active_carbon_peak_display")
                            )
                            if (selectedPeak.carbonType != CarbonType.UNASSIGNED) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = PrimaryPurple.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = selectedPeak.carbonType.code,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryPurple,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (onDirectEditPpm != null) {
                                Icon(
                                    Icons.Default.Edit,
                                    contentDescription = "Edit Shift",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        // Actions: Lookup in Library, Delete, Close
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onLookupInLibrary,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .height(34.dp)
                                    .testTag("lookup_in_library_button")
                            ) {
                                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Lookup in Library", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                            }

                            IconButton(
                                onClick = onDelete,
                                modifier = Modifier
                                    .size(34.dp)
                                    .testTag("delete_carbon_peak_button")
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

                    // Row 2: Step Buttons Tailored for 13C Wide Range [-10.0], [-1.0], [-0.1], [+0.1], [+1.0], [+10.0]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Step (ppm):",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 2.dp)
                        )

                        val steps = listOf(-10.0, -1.0, -0.1, +0.1, +1.0, +10.0)
                        steps.forEach { step ->
                            val label = if (step > 0) "+$step" else "$step"
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .clickable { onNudge(step) }
                                    .testTag("step_button_${label.replace(".", "_").replace("+", "plus").replace("-", "minus")}")
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    // Row 3: Carbon Type & DEPT Signal Classification Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Type / DEPT:",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 2.dp)
                        )

                        // List of required options: C (Quat), CH, CH2, CH3, C=O, Arom / Olef, Unassigned
                        val carbonTypes = listOf(
                            CarbonType.QUATERNARY,
                            CarbonType.METHINE,
                            CarbonType.METHYLENE,
                            CarbonType.METHYL,
                            CarbonType.CARBONYL,
                            CarbonType.AROMATIC_OLEFINIC,
                            CarbonType.UNASSIGNED
                        )

                        carbonTypes.forEach { type ->
                            val isSelected = selectedPeak.carbonType == type
                            val chipColor = if (isSelected) PrimaryPurple else MaterialTheme.colorScheme.surfaceContainerHighest
                            val textColor = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = chipColor,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 0.75.dp,
                                    color = if (isSelected) PrimaryPurple else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier
                                    .clickable { onCarbonTypeSelected(type) }
                                    .testTag("carbon_type_chip_${type.name.lowercase()}")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = type.code,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = textColor
                                    )
                                    if (type != CarbonType.UNASSIGNED) {
                                        Text(
                                            text = type.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 9.sp,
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
}

/**
 * Floating Micro-Adjuster for active 13C Calibration Pins.
 */
@Composable
fun CarbonNmrCalibrationFineTuningBar(
    selectedPin: CarbonNmrCalibrationPinType?,
    calibration: CarbonNmrCalibrationAxis,
    onNudge: (deltaPx: Int) -> Unit,
    onDeleteSplitPin: () -> Unit = {},
    onEditPpm: (() -> Unit)? = null,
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
                    .testTag("carbon_nmr_calibration_fine_tuning_bar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val dotColor = if (selectedPin == CarbonNmrCalibrationPinType.MID) Color(0xFF7B1FA2) else Color(0xFF0288D1)
                    val pinName = when (selectedPin) {
                        CarbonNmrCalibrationPinType.START -> "Left (${String.format("%.1f", calibration.startAnchor.ppm)} ppm)"
                        CarbonNmrCalibrationPinType.END -> "Right (${String.format("%.1f", calibration.endAnchor.ppm)} ppm)"
                        CarbonNmrCalibrationPinType.MID -> "Split (${String.format("%.1f", calibration.midAnchor?.ppm ?: 100.0)} ppm)"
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

                    // Nudge buttons [-10, -1, +1, +10]
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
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
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                )
                            }
                        }

                        if (selectedPin == CarbonNmrCalibrationPinType.MID) {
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
