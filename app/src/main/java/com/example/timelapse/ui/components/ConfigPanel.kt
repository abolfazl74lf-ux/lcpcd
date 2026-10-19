package com.example.timelapse.ui.components

import androidx.camera.core.CameraSelector
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Panorama
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.timelapse.model.TimelapseFocusMode
import com.example.timelapse.ui.TimelapseConfig
import java.text.NumberFormat
import java.util.Locale

private val CyanPrimary = Color(0xFF0284C7)
private val AmberAccent = Color(0xFFF59E0B)
private val GreenActive = Color(0xFF10B981)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigPanel(
    config: TimelapseConfig,
    onIntervalSelected: (Int) -> Unit,
    onDurationSelected: (Int) -> Unit,
    onTitleChanged: (String) -> Unit,
    onToggleLens: () -> Unit,
    onToggleFlash: () -> Unit,
    onFocusModeSelected: (TimelapseFocusMode) -> Unit,
    onStartSession: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showCustomIntervalDialog by remember { mutableStateOf(false) }
    var showCustomDurationDialog by remember { mutableStateOf(false) }

    val intervalPresets = listOf(
        5 to "5s",
        10 to "10s",
        30 to "30s",
        60 to "1m",
        300 to "5m",
        600 to "10m"
    )
    val isCustomInterval = config.intervalSeconds !in intervalPresets.map { it.first }

    val durationPresets = listOf(
        15 to "15m",
        30 to "30m",
        60 to "1h",
        120 to "2h",
        240 to "4h",
        480 to "8h",
        1440 to "24h"
    )
    val isCustomDuration = config.durationMinutes !in durationPresets.map { it.first }

    if (showCustomIntervalDialog) {
        CustomIntervalDialog(
            initialSeconds = config.intervalSeconds,
            onDismiss = { showCustomIntervalDialog = false },
            onConfirm = { seconds -> onIntervalSelected(seconds) }
        )
    }

    if (showCustomDurationDialog) {
        CustomDurationDialog(
            initialMinutes = config.durationMinutes,
            onDismiss = { showCustomDurationDialog = false },
            onConfirm = { minutes -> onDurationSelected(minutes) }
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("timelapse_config_panel"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // Header: Title & Lens Switcher
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Time-Lapse Settings",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Screen-off headless camera execution (up to 24 hours)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onToggleLens,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .testTag("toggle_lens_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Cameraswitch,
                        contentDescription = "Switch Camera Lens",
                        tint = CyanPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Session Label TextField
            OutlinedTextField(
                value = config.sessionTitle,
                onValueChange = onTitleChanged,
                label = { Text("Session Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("session_title_input")
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Interval selector
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Timer, contentDescription = null, tint = CyanPrimary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Capture Interval (Current: ${config.formattedInterval})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                intervalPresets.forEach { (sec, label) ->
                    val isSelected = config.intervalSeconds == sec
                    PresetPill(
                        label = label,
                        isSelected = isSelected,
                        onClick = { onIntervalSelected(sec) }
                    )
                }
                // Custom Interval button
                PresetPill(
                    label = if (isCustomInterval) "Custom (${config.formattedInterval})" else "Custom...",
                    isSelected = isCustomInterval,
                    onClick = { showCustomIntervalDialog = true },
                    modifier = Modifier.testTag("custom_interval_button")
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Duration selector
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Schedule, contentDescription = null, tint = AmberAccent, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Session Duration (Current: ${config.formattedDuration})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                durationPresets.forEach { (min, label) ->
                    val isSelected = config.durationMinutes == min
                    PresetPill(
                        label = label,
                        isSelected = isSelected,
                        onClick = { onDurationSelected(min) }
                    )
                }
                // Custom Duration button
                PresetPill(
                    label = if (isCustomDuration) "Custom (${config.formattedDuration})" else "Custom...",
                    isSelected = isCustomDuration,
                    onClick = { showCustomDurationDialog = true },
                    modifier = Modifier.testTag("custom_duration_button")
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Focus Mode Selector Row / Dropdown
            var focusDropdownExpanded by remember { mutableStateOf(false) }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.CenterFocusStrong,
                    contentDescription = null,
                    tint = CyanPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Focus Mode (Current: ${config.focusMode.displayName})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(8.dp))

            ExposedDropdownMenuBox(
                expanded = focusDropdownExpanded,
                onExpandedChange = { focusDropdownExpanded = !focusDropdownExpanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = config.focusMode.displayName,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Camera Focus Mode") },
                    supportingText = { Text(config.focusMode.shortDesc) },
                    leadingIcon = {
                        val modeIcon = when (config.focusMode) {
                            TimelapseFocusMode.AUTO -> Icons.Default.CenterFocusStrong
                            TimelapseFocusMode.MACRO -> Icons.Default.Search
                            TimelapseFocusMode.INFINITY -> Icons.Default.Panorama
                        }
                        Icon(modeIcon, contentDescription = null, tint = CyanPrimary)
                    },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = focusDropdownExpanded) },
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth()
                        .testTag("focus_mode_dropdown_field"),
                    shape = RoundedCornerShape(12.dp)
                )

                ExposedDropdownMenu(
                    expanded = focusDropdownExpanded,
                    onDismissRequest = { focusDropdownExpanded = false },
                    modifier = Modifier.testTag("focus_mode_dropdown_menu")
                ) {
                    TimelapseFocusMode.values().forEach { mode ->
                        val isSelected = config.focusMode == mode
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(
                                        text = mode.displayName,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) CyanPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = mode.shortDesc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            leadingIcon = {
                                val itemIcon = when (mode) {
                                    TimelapseFocusMode.AUTO -> Icons.Default.CenterFocusStrong
                                    TimelapseFocusMode.MACRO -> Icons.Default.Search
                                    TimelapseFocusMode.INFINITY -> Icons.Default.Panorama
                                }
                                Icon(
                                    itemIcon,
                                    contentDescription = null,
                                    tint = if (isSelected) CyanPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            trailingIcon = {
                                if (isSelected) {
                                    Icon(Icons.Default.Check, contentDescription = "Selected", tint = CyanPrimary)
                                }
                            },
                            onClick = {
                                onFocusModeSelected(mode)
                                focusDropdownExpanded = false
                            },
                            modifier = Modifier.testTag("focus_mode_option_${mode.name.lowercase()}")
                        )
                    }
                }
            }

            // Quick Selection Pills Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TimelapseFocusMode.values().forEach { mode ->
                    val isSelected = config.focusMode == mode
                    PresetPill(
                        label = when (mode) {
                            TimelapseFocusMode.AUTO -> "Auto"
                            TimelapseFocusMode.MACRO -> "Macro"
                            TimelapseFocusMode.INFINITY -> "Infinity"
                        },
                        isSelected = isSelected,
                        onClick = { onFocusModeSelected(mode) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("focus_mode_pill_${mode.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Flash / Torch Toggle Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onToggleFlash() },
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (config.isFlashEnabled) AmberAccent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (config.isFlashEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                            contentDescription = "Flash / Torch Assist",
                            tint = if (config.isFlashEnabled) AmberAccent else Color.Gray,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Camera Torch / Flash",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (config.isFlashEnabled) "Lights scene before capture, auto-off in finally" else "Off (Daylight & stealth)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = config.isFlashEnabled,
                        onCheckedChange = { onToggleFlash() },
                        modifier = Modifier.testTag("flash_toggle_switch")
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Telemetry Projection Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp)),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    val formattedPhotos = NumberFormat.getIntegerInstance().format(config.totalPhotos)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Total Photos:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$formattedPhotos shots",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = CyanPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Stitched 30fps Video:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val sec = config.videoDurationSecAt30Fps
                        val videoFormatted = if (sec >= 60f) {
                            val mins = (sec / 60).toInt()
                            val remSec = sec % 60
                            String.format(Locale.US, "%dm %04.1fs (%.1fs)", mins, remSec, sec)
                        } else {
                            String.format(Locale.US, "%.1f seconds", sec)
                        }
                        Text(
                            text = videoFormatted,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = AmberAccent
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Focus Mode:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = config.focusMode.displayName,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = CyanPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Lens Facing:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (config.lensFacing == CameraSelector.LENS_FACING_BACK) "Back Camera (Default)" else "Front Camera",
                            style = MaterialTheme.typography.bodySmall,
                            color = GreenActive
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Torch Assist:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = if (config.isFlashEnabled) "ON (350ms pre-capture)" else "OFF",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (config.isFlashEnabled) AmberAccent else Color.Gray
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Tapping START unbinds the live viewfinder to release camera hardware and launch the background engine. Persistent crash recovery protects your session against phone shutdown or process death.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Start Button
            Button(
                onClick = onStartSession,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyanPrimary,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("start_session_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "START TIME-LAPSE (BACKGROUND)",
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
private fun PresetPill(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (isSelected) CyanPrimary else MaterialTheme.colorScheme.surfaceVariant,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isSelected) CyanPrimary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        )
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
fun CustomIntervalDialog(
    initialSeconds: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var unitIsMinutes by remember { mutableStateOf(initialSeconds >= 60 && initialSeconds % 60 == 0) }
    var inputValue by remember {
        mutableStateOf(
            if (unitIsMinutes) (initialSeconds / 60).toString() else initialSeconds.toString()
        )
    }

    val parsedNumber = inputValue.trim().toIntOrNull()
    val calculatedSeconds = when {
        parsedNumber == null -> null
        unitIsMinutes -> parsedNumber * 60
        else -> parsedNumber
    }

    val isValid = calculatedSeconds != null && calculatedSeconds in 3..86400

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Custom Capture Interval", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(
                    text = "Specify how often a time-lapse frame is captured.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !unitIsMinutes,
                        onClick = { unitIsMinutes = false },
                        label = { Text("Seconds") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = unitIsMinutes,
                        onClick = { unitIsMinutes = true },
                        label = { Text("Minutes") },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = inputValue,
                    onValueChange = { newValue ->
                        if (newValue.all { it.isDigit() } && newValue.length <= 6) {
                            inputValue = newValue
                        }
                    },
                    label = { Text(if (unitIsMinutes) "Interval (Minutes)" else "Interval (Seconds)") },
                    supportingText = {
                        if (calculatedSeconds != null) {
                            if (!isValid) {
                                Text("Must be between 3 seconds and 24 hours (86,400s)", color = MaterialTheme.colorScheme.error)
                            } else if (unitIsMinutes) {
                                Text("Equals $calculatedSeconds seconds", color = CyanPrimary)
                            } else {
                                Text("Valid interval", color = CyanPrimary)
                            }
                        } else {
                            Text("Minimum: 3 seconds")
                        }
                    },
                    isError = inputValue.isNotEmpty() && !isValid,
                    singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_interval_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isValid && calculatedSeconds != null) {
                        onConfirm(calculatedSeconds.coerceIn(3, 86400))
                        onDismiss()
                    }
                },
                enabled = isValid,
                modifier = Modifier.testTag("apply_custom_interval_button")
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun CustomDurationDialog(
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var unitIsHours by remember { mutableStateOf(initialMinutes >= 60) }
    var inputValue by remember {
        mutableStateOf(
            if (unitIsHours) {
                val h = initialMinutes / 60
                val m = initialMinutes % 60
                if (m == 0) h.toString() else String.format(Locale.US, "%.1f", initialMinutes / 60.0)
            } else {
                initialMinutes.toString()
            }
        )
    }

    val parsedDouble = inputValue.trim().toDoubleOrNull()
    val calculatedMinutes = when {
        parsedDouble == null -> null
        unitIsHours -> (parsedDouble * 60.0).toInt()
        else -> parsedDouble.toInt()
    }

    val isValid = calculatedMinutes != null && calculatedMinutes in 1..1440 // Up to 24 hours (1440 min)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Custom Session Duration", fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(
                    text = "Set total time-lapse duration (up to 24 hours maximum).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = unitIsHours,
                        onClick = { unitIsHours = true },
                        label = { Text("Hours (max 24h)") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = !unitIsHours,
                        onClick = { unitIsHours = false },
                        label = { Text("Minutes") },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = inputValue,
                    onValueChange = { newValue ->
                        if (newValue.length <= 6 && (newValue.isEmpty() || newValue.matches(Regex("""^\d*\.?\d*$""")))) {
                            inputValue = newValue
                        }
                    },
                    label = { Text(if (unitIsHours) "Duration (Hours)" else "Duration (Minutes)") },
                    supportingText = {
                        if (calculatedMinutes != null) {
                            if (!isValid) {
                                Text("Must be between 1 minute and 24 hours (1,440 min)", color = MaterialTheme.colorScheme.error)
                            } else {
                                val h = calculatedMinutes / 60
                                val m = calculatedMinutes % 60
                                val summary = if (h > 0 && m > 0) "${h}h ${m}m ($calculatedMinutes min)" else if (h > 0) "${h}h ($calculatedMinutes min)" else "$m minutes"
                                Text(summary, color = AmberAccent)
                            }
                        } else {
                            Text("Max: 24 hours (1,440 min)")
                        }
                    },
                    isError = inputValue.isNotEmpty() && !isValid,
                    singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = KeyboardType.Decimal
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_duration_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isValid && calculatedMinutes != null) {
                        onConfirm(calculatedMinutes.coerceIn(1, 1440))
                        onDismiss()
                    }
                },
                enabled = isValid,
                modifier = Modifier.testTag("apply_custom_duration_button")
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
