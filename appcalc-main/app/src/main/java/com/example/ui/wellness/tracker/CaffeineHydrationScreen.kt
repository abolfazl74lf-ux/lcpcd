package com.example.ui.wellness.tracker

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val WaterCyan = Color(0xFF0284C7)
private val WaterBg = Color(0xFFE0F2FE)
private val CaffeineAmber = Color(0xFFB45309)
private val CaffeineBg = Color(0xFFFEF3C7)
private val SageGreen = Color(0xFF2E7D6E)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaffeineHydrationScreen(
    viewModel: CaffeineHydrationViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showCustomCaffeineDialog by remember { mutableStateOf(false) }
    var customDrinkName by remember { mutableStateOf("") }
    var customDrinkMg by remember { mutableStateOf("80") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "Caffeine & Hydration",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            "Bench Fluid Balance & Half-Life Kinetics",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.undoLastWater() }) {
                        Icon(Icons.Default.Undo, contentDescription = "Undo Water")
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Section 1: Hydration Tracker Card
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = WaterBg),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(WaterCyan.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.WaterDrop, contentDescription = null, tint = WaterCyan)
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        "Lab Hydration Tracker",
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0369A1),
                                        fontSize = 16.sp
                                    )
                                    Text(
                                        "Target: ${uiState.waterGoalMl} mL / day",
                                        fontSize = 12.sp,
                                        color = Color(0xFF0284C7)
                                    )
                                }
                            }

                            TextButton(onClick = { viewModel.resetWater() }) {
                                Text("Reset", fontSize = 12.sp, color = WaterCyan)
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        // Water Metrics
                        val waterProgress = (uiState.waterIntakeMl.toFloat() / uiState.waterGoalMl.toFloat()).coerceIn(0f, 1f)
                        val ozEquivalent = (uiState.waterIntakeMl * 0.033814).toInt()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text(
                                    "${uiState.waterIntakeMl} mL",
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF0C4A6E)
                                )
                                Text(
                                    "≈ $ozEquivalent fl oz (${(waterProgress * 100).toInt()}% of goal)",
                                    fontSize = 13.sp,
                                    color = Color(0xFF0284C7),
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            if (waterProgress >= 1f) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFFDCFCE7),
                                    contentColor = Color(0xFF166534)
                                ) {
                                    Text(
                                        "Goal Achieved! ✓",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        LinearProgressIndicator(
                            progress = { waterProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .clip(RoundedCornerShape(6.dp)),
                            color = WaterCyan,
                            trackColor = Color.White
                        )

                        Spacer(Modifier.height(16.dp))

                        // Quick Log Buttons
                        Text(
                            "Quick Add Bench Water:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF0369A1)
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                200 to "Glass",
                                350 to "Cup",
                                500 to "Lab Bottle",
                                750 to "Flask"
                            ).forEach { (amount, label) ->
                                Button(
                                    onClick = { viewModel.addWater(amount) },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = WaterCyan),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(vertical = 8.dp)
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("+$amount", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        Text(label, fontSize = 9.sp, color = Color.Gray)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Section 2: Caffeine Pharmacokinetics & Sleep Readiness
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = CaffeineBg),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(CaffeineAmber.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Coffee, contentDescription = null, tint = CaffeineAmber)
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        "Caffeine Pharmacokinetics",
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF78350F),
                                        fontSize = 16.sp
                                    )
                                    Text(
                                        "Elimination Half-Life: 5.0h",
                                        fontSize = 12.sp,
                                        color = CaffeineAmber
                                    )
                                }
                            }

                            TextButton(onClick = { viewModel.resetCaffeine() }) {
                                Text("Clear", fontSize = 12.sp, color = CaffeineAmber)
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        // Active Systemic Caffeine + Sleep window
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Card(
                                modifier = Modifier.weight(1f),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Active in Blood", fontSize = 11.sp, color = Color.Gray)
                                    Text(
                                        String.format(Locale.US, "%.1f mg", uiState.activeSystemicCaffeineMg),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 20.sp,
                                        color = Color(0xFF78350F)
                                    )
                                    Text(
                                        "Consumed: ${uiState.totalCaffeineConsumedTodayMg.toInt()} mg",
                                        fontSize = 10.sp,
                                        color = Color.DarkGray
                                    )
                                }
                            }

                            Card(
                                modifier = Modifier.weight(1f),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("Sleep Window (<25mg)", fontSize = 11.sp, color = Color.Gray)
                                    if (uiState.sleepReadinessHoursRemaining > 0) {
                                        Text(
                                            String.format(Locale.US, "≈ %.1fh", uiState.sleepReadinessHoursRemaining),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 20.sp,
                                            color = Color(0xFF4338CA)
                                        )
                                        Text("to deep sleep zone", fontSize = 10.sp, color = Color.DarkGray)
                                    } else {
                                        Text(
                                            "Clear to Sleep ✓",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 16.sp,
                                            color = SageGreen
                                        )
                                        Text("Active < 25 mg", fontSize = 10.sp, color = SageGreen)
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        // FDA Safety Progress Bar
                        val fdaFraction = (uiState.totalCaffeineConsumedTodayMg / uiState.fdaSafetyLimitMg).toFloat().coerceIn(0f, 1.2f)
                        val fdaBarColor = when {
                            uiState.totalCaffeineConsumedTodayMg > 400.0 -> Color(0xFFDC2626)
                            uiState.totalCaffeineConsumedTodayMg > 250.0 -> Color(0xFFD97706)
                            else -> SageGreen
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Daily Safety Limit (FDA 400 mg):",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF92400E)
                            )
                            Text(
                                "${uiState.totalCaffeineConsumedTodayMg.toInt()} / 400 mg",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = fdaBarColor
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { fdaFraction.coerceAtMost(1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = fdaBarColor,
                            trackColor = Color.White
                        )

                        Spacer(Modifier.height(16.dp))

                        // Log Beverage Presets
                        Text(
                            "Log Coffee / Tea Preset:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF78350F)
                        )
                        Spacer(Modifier.height(8.dp))

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(CAFFEINE_PRESETS) { preset ->
                                FilledTonalButton(
                                    onClick = { viewModel.logCaffeinePreset(preset) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color.White, contentColor = Color(0xFF78350F))
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(preset.name, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        Text("${preset.caffeineMg.toInt()} mg", fontSize = 10.sp, color = CaffeineAmber)
                                    }
                                }
                            }
                            item {
                                OutlinedButton(
                                    onClick = { showCustomCaffeineDialog = true },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("+ Custom")
                                }
                            }
                        }
                    }
                }
            }

            // Section 3: Today's Beverage History
            if (uiState.caffeineLogs.isNotEmpty()) {
                item {
                    Text(
                        "Today's Caffeine Timeline",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall
                    )
                }

                val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
                items(uiState.caffeineLogs.reversed()) { log ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(log.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text(
                                    "${log.caffeineMg.toInt()} mg • Logged at ${timeFormat.format(Date(log.timestampMs))}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { viewModel.removeCaffeineEntry(log.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Gray, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCustomCaffeineDialog) {
        AlertDialog(
            onDismissRequest = { showCustomCaffeineDialog = false },
            title = { Text("Log Custom Caffeine") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = customDrinkName,
                        onValueChange = { customDrinkName = it },
                        label = { Text("Beverage Name") },
                        placeholder = { Text("e.g., Energy Chew, Chemex") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = customDrinkMg,
                        onValueChange = { customDrinkMg = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Caffeine Amount (mg)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val name = customDrinkName.ifBlank { "Custom Beverage" }
                        val mg = customDrinkMg.toDoubleOrNull() ?: 50.0
                        viewModel.logCustomCaffeine(name, mg)
                        customDrinkName = ""
                        showCustomCaffeineDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SageGreen)
                ) {
                    Text("Add Entry")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomCaffeineDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
