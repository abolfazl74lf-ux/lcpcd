package com.example.timelapse.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val AmberAccent = Color(0xFFF59E0B)
private val GreenAccent = Color(0xFF10B981)

@Composable
fun BatteryOptimizationCard(
    isIgnored: Boolean,
    canScheduleExactAlarms: Boolean,
    onRequestIgnoreBattery: () -> Unit,
    onRequestExactAlarms: () -> Unit,
    modifier: Modifier = Modifier
) {
    val needsAttention = !isIgnored || !canScheduleExactAlarms

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("battery_optimization_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = if (needsAttention) AmberAccent.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = if (needsAttention) Icons.Default.BatteryAlert else Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = if (needsAttention) AmberAccent else GreenAccent,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (needsAttention) "Background Reliability Setup" else "Background Ready (Screen-Off Safe)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (needsAttention)
                            "Allow ChronoLens to wake CPU in Doze mode for multi-hour sessions"
                        else
                            "Battery saver and exact alarms are optimized for overnight capture.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (needsAttention) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!isIgnored) {
                        Button(
                            onClick = onRequestIgnoreBattery,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmberAccent,
                                contentColor = Color.Black
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("request_battery_opt_button")
                        ) {
                            Text(
                                text = "Disable Battery Saver",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    if (!canScheduleExactAlarms) {
                        OutlinedButton(
                            onClick = onRequestExactAlarms,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("request_exact_alarm_button")
                        ) {
                            Text(
                                text = "Enable Exact Alarm",
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
