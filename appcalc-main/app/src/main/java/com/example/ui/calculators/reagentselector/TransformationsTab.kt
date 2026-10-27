package com.example.ui.calculators.reagentselector

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.reagents.ChemicalReagent
import com.example.data.reagents.SyntheticTransformation

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransformationsTab(
    transformations: List<SyntheticTransformation>,
    reagentsMap: Map<String, ChemicalReagent>
) {
    val categories = listOf("Reduction", "Oxidation", "CC Coupling", "Protection", "Acid/Base")
    var selectedCategory by remember { mutableStateOf<String?>(null) }

    val filteredTransformations = remember(transformations, selectedCategory) {
        if (selectedCategory == null) {
            transformations
        } else {
            transformations.filter {
                it.title.contains(selectedCategory!!, ignoreCase = true) ||
                it.description.contains(selectedCategory!!, ignoreCase = true)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text("All") }
                )
            }
            items(categories) { category ->
                FilterChip(
                    selected = selectedCategory == category,
                    onClick = { selectedCategory = category },
                    label = { Text(category) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(filteredTransformations) { transformation ->
                TransformationCard(
                    transformation = transformation,
                    reagentsMap = reagentsMap
                )
            }
        }
    }
}
