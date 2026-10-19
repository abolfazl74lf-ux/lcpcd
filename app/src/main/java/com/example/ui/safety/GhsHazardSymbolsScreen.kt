package com.example.ui.safety

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.dashboard.LocalDashboardViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GhsHazardSymbolsScreen(onBack: () -> Unit) {
    var selectedItem by remember { mutableStateOf<GhsHazardItem?>(null) }
    val dashboardViewModel = LocalDashboardViewModel.current
    val favorites by dashboardViewModel.favorites.collectAsState()
    val isFavorite = favorites.contains("ghs_symbols")

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "GHS Hazard Symbols",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Globally Harmonized Chemical Labeling",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { dashboardViewModel.toggleFavorite("ghs_symbols") }) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                            tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.surface)
        ) {
            // Centered 1-2-3-2-1 Symmetrical Diamond Cluster
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .padding(bottom = 72.dp),
                contentAlignment = Alignment.Center
            ) {
                GhsSymmetricalDiamondCluster(
                    items = standardGhsHazardItems,
                    onItemClick = { selectedItem = it },
                    modifier = Modifier.wrapContentSize()
                )
            }

            // Pinned Bottom Hint Pill
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceColorAtElevation(4.dp).copy(alpha = 0.92f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .testTag("ghs_floating_info_bar")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Tap any pictogram for GHS classifications & safety protocols",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Interactive ModalBottomSheet for the selected Hazard Item
            selectedItem?.let { item ->
                GhsHazardDetailBottomSheet(
                    item = item,
                    onDismiss = { selectedItem = null }
                )
            }
        }
    }
}

/**
 * Mathematically Perfect, Symmetrical Diamond Cluster Layout:
 * Arranges the 9 GHS hazard pictograms in a 1 - 2 - 3 - 2 - 1 diamond-of-diamonds pattern:
 *
 *   Row 0 (Top): 1 symbol  [Exploding Bomb]
 *   Row 1:       2 symbols [Flame, Oxidizer]
 *   Row 2 (Mid): 3 symbols [Gas Cylinder, Corrosion, Toxic/Skull]
 *   Row 3:       2 symbols [Exclamation, Health Hazard]
 *   Row 4 (Bot): 1 symbol  [Aquatic/Environment]
 *
 * Spacing Geometry:
 * - Base diamond size W: ~72.dp
 * - Rotated 45 degrees
 * - Horizontal center-to-center step: DeltaX = W + sqrt(2) * g
 *   -> horizontal gap between adjacent bounding boxes in a row: g * sqrt(2)
 * - Vertical center-to-center step: DeltaY = DeltaX / 2 = W/2 + g/sqrt(2)
 *   -> negative vertical spacing between consecutive rows: -(W/2 - g/sqrt(2))
 * This ensures:
 * 1. The tip of each upper diamond nests precisely between the side tips of the two diamonds below it.
 * 2. Every diagonal edge-to-edge gap between adjacent diamond borders is uniform and exactly equal to g (~7.dp).
 */
@Composable
fun GhsSymmetricalDiamondCluster(
    items: List<GhsHazardItem>,
    onItemClick: (GhsHazardItem) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .testTag("ghs_diamond_cluster"),
        contentAlignment = Alignment.Center
    ) {
        val availableWidth = maxWidth

        // Base diamond size (~72.dp on standard mobile screens)
        val diamondSize: Dp = when {
            availableWidth < 340.dp -> 64.dp
            availableWidth < 380.dp -> 70.dp
            availableWidth < 600.dp -> 72.dp
            else -> 80.dp
        }

        // Uniform inter-diamond gap g (~7.dp)
        val interDiamondGap: Dp = when {
            availableWidth < 340.dp -> 6.dp
            else -> 7.dp
        }

        // Exact geometric spacing derivations:
        // DeltaX = W + sqrt(2) * g -> horizontalGap between diamond boxes = sqrt(2) * g
        val horizontalGap: Dp = (interDiamondGap.value * 1.41421356f).dp
        // DeltaY = W/2 + g/sqrt(2) -> vertical spacing in Column = DeltaY - W = -(W/2 - g/sqrt(2))
        val verticalOverlap: Dp = -((diamondSize.value / 2f) - (interDiamondGap.value / 1.41421356f)).dp

        // Extract pictograms by their standard semantic identity
        val explodingBomb = items.find { it.iconType == GhsIconType.EXPLODING_BOMB } ?: items[0]
        val flame = items.find { it.iconType == GhsIconType.FLAME } ?: items[1]
        val oxidizer = items.find { it.iconType == GhsIconType.FLAME_OVER_CIRCLE } ?: items[2]
        val gasCylinder = items.find { it.iconType == GhsIconType.GAS_CYLINDER } ?: items[3]
        val corrosion = items.find { it.iconType == GhsIconType.CORROSIVE } ?: items[4]
        val toxicSkull = items.find { it.iconType == GhsIconType.SKULL_CROSSBONES } ?: items[5]
        val exclamation = items.find { it.iconType == GhsIconType.EXCLAMATION_MARK } ?: items[6]
        val healthHazard = items.find { it.iconType == GhsIconType.HEALTH_HAZARD } ?: items[7]
        val environment = items.find { it.iconType == GhsIconType.ENVIRONMENT } ?: items[8]

        // 1 - 2 - 3 - 2 - 1 Symmetrical Diamond Pattern
        val row0 = listOf(explodingBomb)
        val row1 = listOf(flame, oxidizer)
        val row2 = listOf(gasCylinder, corrosion, toxicSkull)
        val row3 = listOf(exclamation, healthHazard)
        val row4 = listOf(environment)

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(verticalOverlap),
            modifier = Modifier.wrapContentSize()
        ) {
            // Row 0 (Top): 1 symbol [Exploding Bomb]
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                row0.forEach { item ->
                    GhsDiamondTile(
                        item = item,
                        size = diamondSize,
                        onClick = { onItemClick(item) }
                    )
                }
            }

            // Row 1: 2 symbols [Flame, Oxidizer]
            Row(
                horizontalArrangement = Arrangement.spacedBy(horizontalGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                row1.forEach { item ->
                    GhsDiamondTile(
                        item = item,
                        size = diamondSize,
                        onClick = { onItemClick(item) }
                    )
                }
            }

            // Row 2 (Mid): 3 symbols [Gas Cylinder, Corrosion, Toxic/Skull]
            Row(
                horizontalArrangement = Arrangement.spacedBy(horizontalGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                row2.forEach { item ->
                    GhsDiamondTile(
                        item = item,
                        size = diamondSize,
                        onClick = { onItemClick(item) }
                    )
                }
            }

            // Row 3: 2 symbols [Exclamation, Health Hazard]
            Row(
                horizontalArrangement = Arrangement.spacedBy(horizontalGap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                row3.forEach { item ->
                    GhsDiamondTile(
                        item = item,
                        size = diamondSize,
                        onClick = { onItemClick(item) }
                    )
                }
            }

            // Row 4 (Bot): 1 symbol [Aquatic/Environment]
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                row4.forEach { item ->
                    GhsDiamondTile(
                        item = item,
                        size = diamondSize,
                        onClick = { onItemClick(item) }
                    )
                }
            }
        }
    }
}

/**
 * Backward compatibility alias for the cluster composable
 */
@Composable
fun GhsHoneycombCluster(
    items: List<GhsHazardItem>,
    onItemClick: (GhsHazardItem) -> Unit,
    modifier: Modifier = Modifier
) = GhsSymmetricalDiamondCluster(items = items, onItemClick = onItemClick, modifier = modifier)
