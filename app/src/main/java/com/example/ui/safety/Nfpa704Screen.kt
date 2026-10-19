package com.example.ui.safety

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Nfpa704Screen(onBack: () -> Unit) {
    var health by remember { mutableIntStateOf(0) }
    var flammability by remember { mutableIntStateOf(0) }
    var instability by remember { mutableIntStateOf(0) }
    var special by remember { mutableStateOf("") }

    val healthDesc = when (health) {
        4 -> "4 - Lethal: Very short exposure could cause death or major residual injury."
        3 -> "3 - Extreme Danger: Short exposure could cause serious temporary or moderate residual injury."
        2 -> "2 - Hazardous: Intense or continued but not chronic exposure could cause temporary incapacitation."
        1 -> "1 - Slightly Hazardous: Exposure would cause irritation with only minor residual injury."
        else -> "0 - Normal Material: No health hazard beyond that of ordinary combustible material."
    }

    val flammDesc = when (flammability) {
        4 -> "4 - Below 73°F (23°C): Will rapidly or completely vaporize at normal pressure and temperature, or is readily dispersed in air and will burn readily."
        3 -> "3 - Below 100°F (38°C): Liquids and solids that can be ignited under almost all ambient temperature conditions."
        2 -> "2 - Below 200°F (93°C): Must be moderately heated or exposed to relatively high ambient temperature before ignition can occur."
        1 -> "1 - Above 200°F (93°C): Must be preheated before ignition can occur."
        else -> "0 - Will Not Burn: Materials that will not burn under typical fire conditions."
    }

    val instDesc = when (instability) {
        4 -> "4 - May Detonate: Readily capable of detonation or explosive decomposition at normal temperatures and pressures."
        3 -> "3 - Explosive: Capable of detonation or explosive decomposition but requires a strong initiating source."
        2 -> "2 - Unstable: Undergoes violent chemical change at elevated temperatures and pressures, reacts violently with water, or may form explosive mixtures with water."
        1 -> "1 - Normally Stable: Normally stable, but can become unstable at elevated temperatures and pressures."
        else -> "0 - Stable: Normally stable, even under fire exposure conditions, and is not reactive with water."
    }

    val specialDesc = when (special) {
        "OX" -> "OX - Oxidizer: Allows chemicals to burn without an air supply."
        "W" -> "W - Use No Water: Reacts with water in an unusual or dangerous manner."
        "SA" -> "SA - Simple Asphyxiant: Gas that reduces or displaces oxygen."
        else -> "None - No special hazard."
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("NFPA 704 Diamond Guide") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(32.dp))

            // The Diamond
            Box(
                modifier = Modifier
                    .size(160.dp)
                    .rotate(45f)
                    .border(2.dp, Color.Black)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(modifier = Modifier.weight(1f)) {
                        // TL -> Red
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(Color(0xFFD32F2F))
                                .border(1.dp, Color.Black),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = flammability.toString(),
                                modifier = Modifier.rotate(-45f),
                                color = Color.White,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        // TR -> Yellow
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(Color(0xFFFBC02D))
                                .border(1.dp, Color.Black),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = instability.toString(),
                                modifier = Modifier.rotate(-45f),
                                color = Color.Black,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Row(modifier = Modifier.weight(1f)) {
                        // BL -> Blue
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(Color(0xFF1976D2))
                                .border(1.dp, Color.Black),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = health.toString(),
                                modifier = Modifier.rotate(-45f),
                                color = Color.White,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        // BR -> White
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(Color.White)
                                .border(1.dp, Color.Black),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = special,
                                modifier = Modifier.rotate(-45f),
                                color = Color.Black,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                textDecoration = if (special == "W") TextDecoration.LineThrough else TextDecoration.None
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(48.dp))

            // Selectors
            Text("Adjust Values", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                HazardSlider("Flammability (Red)", flammability, { flammability = it }, Color(0xFFD32F2F))
                HazardSlider("Health (Blue)", health, { health = it }, Color(0xFF1976D2))
                HazardSlider("Instability (Yellow)", instability, { instability = it }, Color(0xFFFBC02D))
                
                Spacer(modifier = Modifier.height(8.dp))
                Text("Special Hazard (White)", style = MaterialTheme.typography.labelLarge)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    val specials = listOf("", "OX", "W", "SA")
                    specials.forEach { opt ->
                        FilterChip(
                            selected = special == opt,
                            onClick = { special = opt },
                            label = { 
                                Text(
                                    if (opt.isEmpty()) "None" else opt, 
                                    textDecoration = if (opt == "W") TextDecoration.LineThrough else TextDecoration.None
                                ) 
                            }
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(32.dp))

            // Explanation Cards
            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Hazard Meanings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Flammability (Red):", color = Color(0xFFD32F2F), fontWeight = FontWeight.SemiBold)
                    Text(flammDesc, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Health (Blue):", color = Color(0xFF1976D2), fontWeight = FontWeight.SemiBold)
                    Text(healthDesc, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Instability (Yellow):", color = Color(0xFFFBC02D), fontWeight = FontWeight.SemiBold)
                    Text(instDesc, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Special (White):", color = Color.Gray, fontWeight = FontWeight.SemiBold)
                    Text(specialDesc, style = MaterialTheme.typography.bodyMedium)
                }
            }

            // Safety Requirements & Handling
            val safetyInstructions = generateSafetyInstructions(health, flammability, instability, special)
            if (safetyInstructions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                ElevatedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Safety Requirements & Handling", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(12.dp))
                        safetyInstructions.forEach { instruction ->
                            Row(modifier = Modifier.padding(vertical = 4.dp)) {
                                Text("•", fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 8.dp))
                                Text(instruction, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun HazardSlider(label: String, value: Int, onValueChange: (Int) -> Unit, color: Color) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = color, fontWeight = FontWeight.Medium)
            Text(value.toString(), fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.toInt()) },
            valueRange = 0f..4f,
            steps = 3,
            colors = SliderDefaults.colors(
                thumbColor = color,
                activeTrackColor = color.copy(alpha = 0.7f),
                inactiveTrackColor = color.copy(alpha = 0.2f)
            )
        )
    }
}

fun generateSafetyInstructions(health: Int, flammability: Int, instability: Int, special: String): List<String> {
    val instructions = mutableListOf<String>()
    
    if (flammability >= 3) {
        instructions.add("Keep away from heat, sparks, and open flames.")
    } else if (flammability == 2) {
        instructions.add("Avoid prolonged exposure to heat or sparks.")
    }

    if (health >= 2) {
        instructions.add("Use protective gloves and safety goggles. Work under a chemical fume hood.")
    } else if (health == 1) {
        instructions.add("Use basic personal protective equipment (gloves, safety glasses).")
    }

    if (instability >= 2) {
        instructions.add("Handle with extreme care. Keep away from incompatible materials.")
    }

    when (special) {
        "OX" -> instructions.add("Store away from combustible materials. Severe oxidation hazard.")
        "W" -> instructions.add("Do not mix with water. Reacts violently with water.")
        "SA" -> instructions.add("Ensure adequate ventilation. Risk of asphyxiation.")
    }

    if (instructions.isEmpty()) {
        instructions.add("Use standard laboratory safety precautions.")
    }

    return instructions
}
