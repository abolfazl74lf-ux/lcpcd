import re

with open("app/src/main/java/com/example/ui/calculators/reagentselector/ReagentSelectorScreen.kt", "r") as f:
    content = f.read()

# Add ArrowForward import if missing
if "Icons.AutoMirrored.Filled.ArrowForward" not in content:
    content = content.replace("import androidx.compose.material.icons.automirrored.filled.ArrowBack", "import androidx.compose.material.icons.automirrored.filled.ArrowBack\nimport androidx.compose.material.icons.automirrored.filled.ArrowForward")
if "import androidx.compose.ui.text.style.TextAlign" not in content:
    content = content.replace("import androidx.compose.ui.text.style.TextOverflow", "import androidx.compose.ui.text.style.TextOverflow\nimport androidx.compose.ui.text.style.TextAlign")

# Define the new visualizer Composable
visualizer_code = """
@Composable
fun ReactionFlowVisualizer(
    sourceGroup: String,
    targetGroup: String,
    primaryReagentName: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Source Node
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f).clickable { /* interactive hook */ },
            shadowElevation = 2.dp
        ) {
            Text(
                text = sourceGroup,
                modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }

        // Reaction Arrow & Reagent
        Column(
            modifier = Modifier
                .weight(1.2f)
                .padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = primaryReagentName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(2.dp)
                        .background(MaterialTheme.colorScheme.primary)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Yields",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp).offset(x = (-4).dp)
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
        }

        // Target Node
        Surface(
            color = MaterialTheme.colorScheme.tertiaryContainer,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f).clickable { /* interactive hook */ },
            shadowElevation = 2.dp
        ) {
            Text(
                text = targetGroup,
                modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
        }
    }
}
"""

if "ReactionFlowVisualizer" not in content:
    content = content + "\n" + visualizer_code

old_card_content = """
            Text(
                text = "${transformation.sourceFunctionalGroup}  →  ${transformation.targetFunctionalGroup}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(vertical = 4.dp)
            )
            Text(
                text = transformation.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))
"""

new_card_content = """
            val firstChoiceId = transformation.recommendedReagents.firstOrNull { it.isFirstChoice }?.reagentId ?: transformation.recommendedReagents.firstOrNull()?.reagentId
            val primaryReagentName = firstChoiceId?.let { reagentsMap[it]?.name } ?: "Reagents"

            ReactionFlowVisualizer(
                sourceGroup = transformation.sourceFunctionalGroup,
                targetGroup = transformation.targetFunctionalGroup,
                primaryReagentName = primaryReagentName
            )

            Text(
                text = transformation.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))
"""

content = content.replace(old_card_content, new_card_content)

# We might also need to replace the original Divider with HorizontalDivider if that was the deprecation fix, but we can do it explicitly just in case:
content = content.replace("Divider()", "HorizontalDivider()")

with open("app/src/main/java/com/example/ui/calculators/reagentselector/ReagentSelectorScreen.kt", "w") as f:
    f.write(content)
