package com.example.ui.calculators.periodictable

import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.dashboard.LocalDashboardViewModel
import com.example.ui.theme.OutlineColor
import androidx.compose.ui.graphics.Color

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeriodicTableScreen(
    viewModel: PeriodicTableViewModel,
    onBack: () -> Unit
) {
    val elements by viewModel.elements.collectAsStateWithLifecycle()
    val selectedElement by viewModel.selectedElement.collectAsStateWithLifecycle()
    var showBottomSheet by remember { mutableStateOf(false) }

    
    val dashboardViewModel = LocalDashboardViewModel.current
    val favorites by dashboardViewModel.favorites.collectAsStateWithLifecycle()
    val isFavorite = favorites.contains("periodic_table")
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Periodic Table of Elements") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { dashboardViewModel.toggleFavorite("periodic_table") }) {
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            PeriodicTableGrid(
                elements = elements,
                onElementClick = {
                    viewModel.selectElement(it)
                    showBottomSheet = true
                }
            )
        }
        
        if (showBottomSheet && selectedElement != null) {
            ModalBottomSheet(
                onDismissRequest = { showBottomSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ) {
                ElementDetailSheet(element = selectedElement!!)
            }
        }
    }
}

@Composable
fun PeriodicTableGrid(
    elements: List<Element>,
    onElementClick: (Element) -> Unit
) {
    val horizontalScroll = rememberScrollState()
    val verticalScroll = rememberScrollState()
    
    val cellSize = 64.dp
    val spacing = 4.dp
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .horizontalScroll(horizontalScroll)
            .verticalScroll(verticalScroll)
            .padding(16.dp)
    ) {
        // 18 columns, 7 rows + 2 rows for lanthanides/actinides
        Box(
            modifier = Modifier
                .width((cellSize * 18) + (spacing * 17))
                .height((cellSize * 10) + (spacing * 9))
        ) {
            elements.forEach { element ->
                // Calculate grid position
                val col = element.group - 1
                val row = if (element.category == "Lanthanide") {
                    8
                } else if (element.category == "Actinide") {
                    9
                } else {
                    element.period - 1
                }
                
                val actualCol = if (element.category == "Lanthanide" || element.category == "Actinide") {
                    // Lanthanides start at atomic number 57 (La), placed below
                    // Actinides start at 89 (Ac)
                    // We'll place them in columns 3 to 17 in rows 8 and 9
                    when (element.atomicNumber) {
                        in 57..71 -> element.atomicNumber - 57 + 2
                        in 89..103 -> element.atomicNumber - 89 + 2
                        else -> col
                    }
                } else {
                    col
                }

                // Elements with group = 0 (sometimes used for unknown/predictive) or invalid groups
                // We handle normal ones:
                if (actualCol >= 0) {
                    Box(
                        modifier = Modifier
                            .offset(
                                x = (cellSize + spacing) * actualCol,
                                y = (cellSize + spacing) * row
                            )
                    ) {
                        ElementCell(element = element, size = cellSize, onClick = { onElementClick(element) })
                    }
                }
            }
        }
    }
}

@Composable
fun ElementCell(element: Element, size: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    val backgroundColor = getCategoryColor(element.category)
    
    Box(
        modifier = Modifier
            .size(size)
            .background(backgroundColor, RoundedCornerShape(4.dp))
            .border(1.dp, Color.Black.copy(alpha = 0.1f), RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(4.dp),
    ) {
        Text(
            text = element.atomicNumber.toString(),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.TopStart),
            color = Color.Black.copy(alpha = 0.7f)
        )
        
        Text(
            text = element.symbol,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.Center),
            color = Color.Black
        )
        
        Text(
            text = element.atomicMass.toString(),
            fontSize = 9.sp,
            modifier = Modifier.align(Alignment.BottomCenter),
            color = Color.Black.copy(alpha = 0.7f)
        )
    }
}

fun getCategoryColor(category: String): Color {
    return when (category) {
        "Nonmetal" -> Color(0xFFA0E6FF)
        "Alkali Metal" -> Color(0xFFFF9999)
        "Alkaline Earth Metal" -> Color(0xFFFFDAB9)
        "Transition Metal" -> Color(0xFFFFC0C0)
        "Post-Transition Metal" -> Color(0xFFCCCCCC)
        "Metalloid" -> Color(0xFFCCCC99)
        "Halogen" -> Color(0xFFFFFF99)
        "Noble Gas" -> Color(0xFFE6E6FA)
        "Lanthanide" -> Color(0xFFFFB3E6)
        "Actinide" -> Color(0xFFFF99CC)
        else -> Color(0xFFE0E0E0)
    }
}

@Composable
fun ElementDetailSheet(element: Element) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp)
            .padding(bottom = 24.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .background(getCategoryColor(element.category), RoundedCornerShape(12.dp))
                    .border(1.dp, Color.Black.copy(alpha = 0.1f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = element.symbol,
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
            }
            Spacer(modifier = Modifier.width(20.dp))
            Column {
                Text(
                    text = element.name,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = element.category,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        HorizontalDivider()
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            DetailItem("Atomic Number", element.atomicNumber.toString(), Modifier.weight(1f))
            DetailItem("Atomic Mass", "${element.atomicMass} u", Modifier.weight(1f))
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            DetailItem("Group / Period", "${element.group} / ${element.period}", Modifier.weight(1f))
            DetailItem("Electron Config", element.electronConfiguration, Modifier.weight(1f))
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Text(
            text = "Applications",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            text = element.applications,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun DetailItem(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold
        )
    }
}
