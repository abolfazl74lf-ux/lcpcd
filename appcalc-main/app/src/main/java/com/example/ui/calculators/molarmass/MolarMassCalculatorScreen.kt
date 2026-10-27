package com.example.ui.calculators.molarmass

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.runtime.saveable.rememberSaveable
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import com.example.ui.components.ShareAction

import androidx.compose.runtime.Composable
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.dashboard.LocalDashboardViewModel
import com.example.ui.theme.OutlineColor
import androidx.compose.ui.graphics.Color

import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.components.ChemicalCanvasView
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Delete

import androidx.compose.material.icons.filled.ReceiptLong
import androidx.navigation.NavController
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MolarMassCalculatorScreen(
    viewModel: MolarMassViewModel,
    onBack: () -> Unit,
    importMode: Boolean = false,
    navController: NavController? = null,
    onSendToTape: ((stepLabel: String, formula: String) -> Unit)? = null
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var isEraserMode by remember { mutableStateOf(false) }
    var showElementBreakdownSheet by rememberSaveable { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val context = LocalContext.current

    val dashboardViewModel = LocalDashboardViewModel.current
    val favorites by dashboardViewModel.favorites.collectAsStateWithLifecycle()
    val isFavorite = favorites.contains("molar_mass")

    val sendToTapeAction = {
        val mwVal = if (state.totalMass > 0) String.format(Locale.US, "%.4f", state.totalMass) else "0"
        val label = if (state.formula.isNotBlank()) "MW(${state.formula})" else "Molar Mass"
        if (navController?.previousBackStackEntry != null) {
            navController.previousBackStackEntry?.savedStateHandle?.set("importedFormula", mwVal)
            navController.previousBackStackEntry?.savedStateHandle?.set("importedLabel", label)
            navController.popBackStack()
        } else if (onSendToTape != null) {
            onSendToTape.invoke(label, mwVal)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (importMode) "Molar Mass (Tape Mode)" else "Molar Mass Calculator") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    val shareText = "Molar Mass Calculator\n\nFormula: ${state.formula}\nMolar Mass: ${if (state.totalMass > 0) String.format("%.4f", state.totalMass) else "0.0000"} g/mol\n\nComposition:\n" + state.elements.joinToString("\n") { "- ${it.symbol}: ${it.count} x ${it.atomicWeight} = ${String.format("%.4f", it.mass)} (${String.format("%.2f", it.percentage)}%)" }
                    if (state.totalMass > 0) { ShareAction(text = shareText) }

                    if (importMode || onSendToTape != null) {
                        IconButton(
                            onClick = { sendToTapeAction() },
                            modifier = Modifier.testTag(if (importMode) "action_return_to_tape" else "action_send_to_tape")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ReceiptLong,
                                contentDescription = if (importMode) "Calculate & Return to Tape" else "Send to Tape",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    IconButton(onClick = { dashboardViewModel.toggleFavorite("molar_mass") }) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                            contentDescription = "Favorite",
                            tint = if (isFavorite) Color(0xFFFFC107) else OutlineColor
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (importMode) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("tape_import_mode_banner"),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Smart Lab Tape Mode",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Enter chemical formula and tap 'Calculate & Return to Tape'.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }
                }
            }
            // Header Info & Input
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedTextField(
                    value = state.formula,
                    onValueChange = { viewModel.updateFormula(it) },
                    label = { Text("Chemical Formula (e.g. CuSO4*5H2O, C6H12O6)") },
                    isError = state.isError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                    supportingText = {
                        if (state.isError) {
                            Text(text = state.errorMessage, color = MaterialTheme.colorScheme.error)
                        } else {
                            Text(text = "Supports nested brackets (), [] and hydrates . or *")
                        }
                    },
                    trailingIcon = {
                        if (state.isError) {
                            Icon(Icons.Default.Warning, contentDescription = "Error", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (state.isError) MaterialTheme.colorScheme.errorContainer 
                                         else MaterialTheme.colorScheme.primary,
                        contentColor = if (state.isError) MaterialTheme.colorScheme.onErrorContainer 
                                       else Color.White
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .padding(24.dp)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "Total Molar Mass", 
                            style = MaterialTheme.typography.labelMedium,
                            color = if (state.isError) MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)
                                    else Color.White.copy(alpha = 0.8f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        val displayMass = if (state.totalMass > 0) String.format("%.4f", state.totalMass) else "0.0000"
                        Text(
                            text = "$displayMass g/mol",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (state.isError) MaterialTheme.colorScheme.onErrorContainer else Color.White
                        )
                        
                        if (state.iupacName.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                "IUPAC Name:", 
                                style = MaterialTheme.typography.labelMedium,
                                color = if (state.isError) MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)
                                        else Color.White.copy(alpha = 0.8f)
                            )
                            Text(
                                text = state.iupacName,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (state.isError) MaterialTheme.colorScheme.onErrorContainer else Color.White
                            )
                        }
                        
                        if (state.elements.isNotEmpty() && !state.isError) {
                            Spacer(modifier = Modifier.height(16.dp))
                            AssistChip(
                                onClick = { showElementBreakdownSheet = true },
                                label = { Text("View Element Composition") },
                                leadingIcon = {
                                    Icon(
                                        Icons.Outlined.PieChart,
                                        contentDescription = "Pie Chart",
                                        modifier = Modifier.size(AssistChipDefaults.IconSize)
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    labelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    leadingIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            )
                        }
                    }
                }
            }

            if (importMode || onSendToTape != null) {
                Button(
                    onClick = { sendToTapeAction() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag(if (importMode) "calculate_and_return_to_tape_button" else "button_send_to_tape"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.ReceiptLong, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (importMode) "Calculate & Return to Tape" else "Send Context to Smart Lab Tape")
                }
            }

            HorizontalDivider()

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Chemical Drawing Tool",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        IconToggleButton(
                            checked = isEraserMode,
                            onCheckedChange = { isEraserMode = it }
                        ) {
                            Icon(
                                imageVector = if (isEraserMode) Icons.Default.Edit else Icons.Default.Delete,
                                contentDescription = if (isEraserMode) "Switch to Draw Mode" else "Switch to Eraser Mode",
                                tint = if (isEraserMode) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                    ) {
                        AndroidView(
                            factory = { context ->
                                ChemicalCanvasView(context).apply {
                                    onStructureChanged = { formula ->
                                        viewModel.updateFormula(formula)
                                    }
                                    onSmilesGenerated = { smiles ->
                                        viewModel.fetchIupacName(smiles)
                                    }
                                }
                            },
                            update = { view ->
                                view.isEraserMode = isEraserMode
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
            HorizontalDivider()
        }
    }

    if (showElementBreakdownSheet) {
        ModalBottomSheet(
            onDismissRequest = { showElementBreakdownSheet = false },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Elemental Composition",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${state.formula} — ${String.format("%.4f", state.totalMass)} g/mol",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { showElementBreakdownSheet = false }) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                ) {
                    items(state.elements) { elem ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = elem.symbol,
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = elem.name,
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.bodyLarge
                                            )
                                            Text(
                                                text = "× ${elem.count}  •  ${String.format("%.4f", elem.mass)} g/mol",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Text(
                                        text = String.format("%.2f%%", elem.percentage),
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { (elem.percentage / 100f).toFloat() },
                                    modifier = Modifier.fillMaxWidth(),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                                )
                            }
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Button(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val reportText = buildString {
                            append("Elemental Breakdown: ${state.formula}\n")
                            append("Total Mass: ${String.format("%.4f", state.totalMass)} g/mol\n\n")
                            state.elements.forEach { elem ->
                                append("${elem.symbol}: ${elem.count} atoms, ${String.format("%.2f%%", elem.percentage)}\n")
                            }
                        }
                        clipboard.setPrimaryClip(ClipData.newPlainText("Molar Mass Breakdown", reportText))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Copy Summary")
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
