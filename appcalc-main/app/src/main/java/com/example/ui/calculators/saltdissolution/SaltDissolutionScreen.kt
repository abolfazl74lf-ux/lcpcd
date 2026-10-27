package com.example.ui.calculators.saltdissolution

import androidx.compose.material.icons.outlined.Info
import com.example.ui.components.*
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import com.example.ui.components.ShareAction

import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.PrimaryPurple
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SaltDissolutionScreen(
    viewModel: SaltDissolutionViewModel,
    onBack: () -> Unit
) {
    val inputs by viewModel.inputs.collectAsStateWithLifecycle()
    val result by viewModel.result.collectAsStateWithLifecycle()

        var showTheorySheet by remember { mutableStateOf(false) }

    if (showTheorySheet) {
        @OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
        androidx.compose.material3.ModalBottomSheet(onDismissRequest = { showTheorySheet = false }) {
            com.example.ui.components.SaltDissolutionTheoryContent()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Salt Formation & Dissolution") },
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
        },
        containerColor = BackgroundLight
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Mode Toggle
            TabRow(
                selectedTabIndex = if (inputs.mode == DissolutionMode.ACID) 0 else 1,
                containerColor = Color.Transparent
            ) {
                Tab(
                    selected = inputs.mode == DissolutionMode.ACID,
                    onClick = { viewModel.updateMode(DissolutionMode.ACID) },
                    text = { Text("Dissolve Acid") }
                )
                Tab(
                    selected = inputs.mode == DissolutionMode.BASE,
                    onClick = { viewModel.updateMode(DissolutionMode.BASE) },
                    text = { Text("Dissolve Base") }
                )
            }

            Text(
                text = "Compound Properties",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = PrimaryPurple
            )

            OutlinedTextField(
                value = inputs.compoundMass,
                onValueChange = { viewModel.updateCompoundMass(it) },
                label = { Text("Mass (g)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = inputs.compoundMolarMass,
                    onValueChange = { viewModel.updateCompoundMolarMass(it) },
                    label = { Text("Molar Mass (g/mol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = inputs.compoundPka,
                    onValueChange = { viewModel.updateCompoundPka(it) },
                    label = { Text("pKa") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = inputs.equivalents,
                onValueChange = { viewModel.updateEquivalents(it) },
                label = { Text("Equivalents to Neutralize") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Neutralizing Agent",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = PrimaryPurple
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = inputs.agentMolarMass,
                    onValueChange = { viewModel.updateAgentMolarMass(it) },
                    label = { Text("Molar Mass (g/mol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = inputs.agentConcentration,
                    onValueChange = { viewModel.updateAgentConcentration(it) },
                    label = { Text("Molarity (M) - Optional") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Output Card
            if (result.agentMassRequired != null || result.targetPh != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = PrimaryPurple.copy(alpha = 0.1f)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Results",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryPurple
                        )

                        if (result.agentMassRequired != null) {
                            val agentName = if (inputs.mode == DissolutionMode.ACID) "Base" else "Acid"
                            Text(
                                text = String.format(Locale.US, "Add %.4f g of %s (Solid)", result.agentMassRequired, agentName),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        if (result.agentVolumeRequired != null) {
                            val agentName = if (inputs.mode == DissolutionMode.ACID) "Base" else "Acid"
                            Text(
                                text = String.format(Locale.US, "OR Add %.2f mL of %s (Liquid)", result.agentVolumeRequired, agentName),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        if (result.targetPh != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.WarningAmber,
                                        contentDescription = "Warning",
                                        tint = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = String.format(Locale.US, "For >99%% solubility, ensure the final solution pH is %.1f (based on pKa).", result.targetPh),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer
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
