import re

with open('app/src/main/java/com/example/ui/safety/Nfpa704Screen.kt', 'r') as f:
    content = f.read()

# Replace the layout from Spacer(modifier = Modifier.height(48.dp)) down to Spacer(modifier = Modifier.height(32.dp))
old_block = """            Spacer(modifier = Modifier.height(48.dp))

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

            Spacer(modifier = Modifier.height(16.dp))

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
            Spacer(modifier = Modifier.height(32.dp))"""

new_block = """            Spacer(modifier = Modifier.height(48.dp))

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

            Spacer(modifier = Modifier.height(32.dp))"""

if old_block in content:
    content = content.replace(old_block, new_block)
else:
    print("Could not find the block to replace!")

# Add generateSafetyInstructions at the end of the file
safety_func = """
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
"""

if "generateSafetyInstructions" not in content:
    content += safety_func

with open('app/src/main/java/com/example/ui/safety/Nfpa704Screen.kt', 'w') as f:
    f.write(content)

