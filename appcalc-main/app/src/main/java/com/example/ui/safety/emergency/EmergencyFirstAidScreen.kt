package com.example.ui.safety.emergency

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.automirrored.filled.*






import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.emergency.EmergencyCategory
import com.example.data.emergency.EmergencyItem
import com.example.data.emergency.UrgencyLevel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmergencyFirstAidScreen(
    viewModel: EmergencyFirstAidViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    BackHandler {
        if (uiState.selectedItem != null) {
            viewModel.selectItem(null)
        } else if (uiState.selectedCategory != null) {
            viewModel.selectCategory(null)
        } else {
            onBack()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when {
                            uiState.selectedItem != null -> "Protocol Details"
                            uiState.selectedCategory != null -> uiState.selectedCategory!!.title
                            else -> "Emergency First-Aid"
                        },
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (uiState.selectedItem != null) {
                            viewModel.selectItem(null)
                        } else if (uiState.selectedCategory != null) {
                            viewModel.selectCategory(null)
                        } else {
                            onBack()
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (uiState.selectedItem != null) getUrgencyColor(uiState.selectedItem!!.urgency).copy(alpha = 0.1f) else MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Crossfade(
                targetState = Triple(uiState.selectedItem != null, uiState.selectedCategory != null, uiState.searchQuery.isNotEmpty()),
                label = "ScreenState"
            ) { state ->
                when {
                    state.first -> {
                        // Protocol Detail Screen
                        ProtocolDetailScreen(uiState, viewModel)
                    }
                    state.second -> {
                        // Category Items
                        CategoryItemsScreen(uiState, viewModel)
                    }
                    else -> {
                        // Main Dashboard / Search
                        MainDashboardScreen(uiState, viewModel)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainDashboardScreen(uiState: EmergencyUiState, viewModel: EmergencyFirstAidViewModel) {
    Column(modifier = Modifier.fillMaxSize()) {
        SearchBar(
            query = uiState.searchQuery,
            onQueryChange = viewModel::onSearchQueryChanged,
            onSearch = { },
            active = false,
            onActiveChange = { },
            placeholder = { Text("Search \"HF\", \"Eye\", \"Acid\"...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (uiState.searchQuery.isNotEmpty()) {
                    IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear")
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            colors = SearchBarDefaults.colors(
                containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
            )
        ) { }

        if (uiState.searchQuery.isNotEmpty()) {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(uiState.searchResults, key = { it.id }) { item ->
                    EmergencyItemCard(item = item, onClick = { viewModel.selectItem(item) })
                }
                if (uiState.searchResults.isEmpty()) {
                    item {
                        Text(
                            "No protocols found.",
                            modifier = Modifier.padding(32.dp).fillMaxWidth(),
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(uiState.categories, key = { it.id }) { cat ->
                    CategoryCard(category = cat, onClick = { viewModel.selectCategory(cat) })
                }
            }
        }
    }
}

@Composable
fun CategoryItemsScreen(uiState: EmergencyUiState, viewModel: EmergencyFirstAidViewModel) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(uiState.items, key = { it.id }) { item ->
            EmergencyItemCard(item = item, onClick = { viewModel.selectItem(item) })
        }
    }
}

@Composable
fun ProtocolDetailScreen(uiState: EmergencyUiState, viewModel: EmergencyFirstAidViewModel) {
    val item = uiState.selectedItem ?: return
    
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        // Header
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(getUrgencyColor(item.urgency).copy(alpha = 0.1f))
                    .padding(24.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = getUrgencyColor(item.urgency),
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        item.urgency.name,
                        color = getUrgencyColor(item.urgency),
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(item.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
                Text(item.subtitle, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // Special Warning / Antidote
        if (item.specialWarning != null || item.antidoteInfo != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        if (item.specialWarning != null) {
                            Text(item.specialWarning, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                        if (item.antidoteInfo != null) {
                            if (item.specialWarning != null) Spacer(modifier = Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.MedicalServices, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Antidote: ${item.antidoteInfo}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
                            }
                        }
                    }
                }
            }
        }

        // Timer Widget
        if (item.washTimerMinutes != null) {
            item {
                TimerWidget(
                    initialSeconds = uiState.timerInitialSeconds,
                    remainingSeconds = uiState.timerRemainingSeconds,
                    isRunning = uiState.isTimerRunning,
                    onToggle = { viewModel.toggleTimer() },
                    onReset = { viewModel.resetTimer() }
                )
            }
        }

        // Immediate Steps (DOs)
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(
                    "IMMEDIATE ACTIONS (DOs)",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF2E7D32)
                )
                Spacer(modifier = Modifier.height(12.dp))
                item.immediateSteps.forEachIndexed { index, step ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF2E7D32)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("${index + 1}", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(step, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 2.dp))
                    }
                }
            }
        }

        // Forbidden Actions (DON'Ts)
        if (item.forbiddenActions.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
                    Text(
                        "FATAL MISTAKES (DON'Ts)",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFFD32F2F)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    item.forbiddenActions.forEach { step ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null, tint = Color(0xFFD32F2F), modifier = Modifier.size(28.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(step, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = Color(0xFFD32F2F), modifier = Modifier.padding(top = 2.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TimerWidget(
    initialSeconds: Int,
    remainingSeconds: Int,
    isRunning: Boolean,
    onToggle: () -> Unit,
    onReset: () -> Unit
) {
    val minutes = remainingSeconds / 60
    val seconds = remainingSeconds % 60
    val timeString = String.format("%02d:%02d", minutes, seconds)
    
    val progress = if (initialSeconds > 0) remainingSeconds.toFloat() / initialSeconds.toFloat() else 0f

    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Wash / Treatment Timer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))
            
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(150.dp)) {
                CircularProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxSize(),
                    strokeWidth = 12.dp,
                    color = if (remainingSeconds == 0) Color(0xFF2E7D32) else MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                )
                Text(
                    timeString,
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Black,
                    
                )
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                FilledTonalButton(
                    onClick = onReset,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Reset")
                }
                
                Button(
                    onClick = onToggle,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isRunning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                ) {
                    Icon(if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isRunning) "Pause" else "Start")
                }
            }
        }
    }
}

@Composable
fun CategoryCard(category: EmergencyCategory, onClick: () -> Unit) {
    val (icon, accentColor) = when (category.id) {
        "CHEM" -> Pair(Icons.Outlined.Science, Color(0xFF1E88E5))
        "BURN" -> Pair(Icons.Outlined.LocalFireDepartment, Color(0xFFF4511E))
        "GAS" -> Pair(Icons.Outlined.Air, Color(0xFF00897B))
        "CUT" -> Pair(Icons.Filled.Healing, Color(0xFFD81B60))
        "ELEC" -> Pair(Icons.Outlined.Bolt, Color(0xFFE53935))
        "BIO" -> Pair(Icons.Outlined.WarningAmber, Color(0xFFD84315))
        "GEN" -> Pair(Icons.Filled.LocalHospital, Color(0xFF7C3AED)) // Purple/violet accent with Cross/Medical icon
        else -> when (category.iconName) {
            "Science" -> Pair(Icons.Outlined.Science, Color(0xFF1E88E5))
            "LocalFireDepartment" -> Pair(Icons.Outlined.LocalFireDepartment, Color(0xFFF4511E))
            "Air" -> Pair(Icons.Outlined.Air, Color(0xFF00897B))
            "Healing" -> Pair(Icons.Filled.Healing, Color(0xFFD81B60))
            "Bolt" -> Pair(Icons.Outlined.Bolt, Color(0xFFE53935))
            "MedicalServices" -> Pair(Icons.Filled.LocalHospital, Color(0xFF7C3AED))
            else -> Pair(Icons.Outlined.WarningAmber, MaterialTheme.colorScheme.error)
        }
    }
    
    ElevatedCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 120.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.elevatedCardElevation(
            defaultElevation = 2.dp,
            pressedElevation = 4.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                    tint = accentColor
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = category.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 19.sp
                ),
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}

@Composable
fun EmergencyItemCard(item: EmergencyItem, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(getUrgencyColor(item.urgency).copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Warning,
                    contentDescription = null,
                    tint = getUrgencyColor(item.urgency)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(item.subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

fun getUrgencyColor(level: UrgencyLevel): Color {
    return when (level) {
        UrgencyLevel.CRITICAL -> Color(0xFFD32F2F) // Red
        UrgencyLevel.HIGH -> Color(0xFFF57C00)     // Orange
        UrgencyLevel.MODERATE -> Color(0xFFFBC02D) // Yellow
    }
}
