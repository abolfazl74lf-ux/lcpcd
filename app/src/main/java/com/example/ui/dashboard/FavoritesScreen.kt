package com.example.ui.dashboard

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    dashboardViewModel: DashboardViewModel,
    onNavigateToCalculator: (String) -> Unit,
    onBack: () -> Unit
) {
    val favorites by dashboardViewModel.favorites.collectAsStateWithLifecycle()
    val favoriteCalculators = categories.flatMap { it.calculators }.distinctBy { it.route }.filter { favorites.contains(it.route) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Quick Access") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        containerColor = BackgroundLight
    ) { padding ->
        if (favoriteCalculators.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Outlined.StarBorder,
                    contentDescription = null,
                    tint = OutlineColor,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "No favorite tools yet. Star your most used lab tools to access them quickly.",
                    textAlign = TextAlign.Center,
                    color = TextDark.copy(alpha = 0.7f),
                    fontSize = 16.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                items(favoriteCalculators) { calc ->
                    val isFavorite = favorites.contains(calc.route)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToCalculator(calc.route) }
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        when (calc.route) {
                            "ppm_molarity" -> {
                                ConcentrationConverterLeadingIcon(
                                    tint = PrimaryPurple,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            else -> {
                                Icon(
                                    imageVector = calc.icon ?: Icons.Default.Biotech,
                                    contentDescription = null,
                                    tint = PrimaryPurple,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = calc.name,
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextDark,
                            modifier = Modifier.weight(1f)
                        )
                        
                        IconButton(onClick = { dashboardViewModel.toggleFavorite(calc.route) }) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                                contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                                tint = if (isFavorite) Color(0xFFFFC107) else OutlineColor,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    HorizontalDivider(color = OutlineColor.copy(alpha = 0.3f))
                }
            }
        }
    }
}
