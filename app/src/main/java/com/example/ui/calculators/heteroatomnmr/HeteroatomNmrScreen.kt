package com.example.ui.calculators.heteroatomnmr

import androidx.compose.material.icons.outlined.Info
import com.example.ui.components.*
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import com.example.ui.components.ShareAction

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.BackgroundLight
import com.example.ui.theme.PrimaryPurple
import com.example.ui.theme.TextDark

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HeteroatomNmrScreen(
    viewModel: HeteroatomNmrViewModel,
    onBack: () -> Unit
) {
    val selectedNucleus by viewModel.selectedNucleus.collectAsStateWithLifecycle()
    val inputShift by viewModel.inputShift.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()

        var showTheorySheet by remember { mutableStateOf(false) }

    if (showTheorySheet) {
        @OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
        androidx.compose.material3.ModalBottomSheet(onDismissRequest = { showTheorySheet = false }) {
            HeteroatomNmrTheoryContent()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("31P / 19F NMR Analyzer") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showTheorySheet = true }) {
                        Icon(androidx.compose.material.icons.Icons.Outlined.Info, contentDescription = "Theory")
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
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // Nucleus Toggle
            TabRow(
                selectedTabIndex = if (selectedNucleus == "31P") 0 else 1,
                containerColor = Color.Transparent
            ) {
                Tab(
                    selected = selectedNucleus == "31P",
                    onClick = { viewModel.updateNucleus("31P") },
                    text = { Text("31P-NMR") }
                )
                Tab(
                    selected = selectedNucleus == "19F",
                    onClick = { viewModel.updateNucleus("19F") },
                    text = { Text("19F-NMR") }
                )
            }
            
            // Note about KeyboardType: We use Text here instead of Decimal or Number 
            // to universally guarantee the user can type the minus sign "-" across all OEM Android keyboards, 
            // since 19F and 31P shifts are frequently negative.
            OutlinedTextField(
                value = inputShift,
                onValueChange = { viewModel.updateInput(it) },
                label = { Text("Chemical Shift (ppm)") },
                placeholder = { Text(if (selectedNucleus == "19F") "e.g. -76.0" else "e.g. 29.0") },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = "Search", tint = PrimaryPurple)
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            if (searchResults.isEmpty()) {
                Text(
                    text = "No matching shifts found within ±5.0 ppm.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextDark.copy(alpha = 0.7f),
                    modifier = Modifier.padding(top = 16.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    item {
                        Text(
                            text = if (inputShift.isBlank()) "Common $selectedNucleus Shifts" else "Matching Results",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryPurple,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                    items(searchResults) { peak ->
                        HeteroatomNmrPeakCard(peak)
                    }
                }
            }
        }
    }
}

@Composable
fun HeteroatomNmrPeakCard(peak: HeteroatomNmrPeak) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = peak.environment,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryPurple
                )
                Text(
                    text = "${peak.minPpm} to ${peak.maxPpm}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
            }
            
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Notes: ",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextDark
                )
                Text(
                    text = peak.notes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextDark,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }

}
