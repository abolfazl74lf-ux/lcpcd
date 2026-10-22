package com.example.ui.materials

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.data.materials.ChemicalMaterial
import com.example.data.materials.PubChemNetworkClient
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.cos
import kotlin.math.sin

val INVENTORY_UNITS = listOf("g", "mg", "mL", "L", "pcs")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyMaterialsScreen(
    modifier: Modifier = Modifier,
    viewModel: MyMaterialsViewModel = run {
        val app = LocalContext.current.applicationContext as android.app.Application
        viewModel(factory = MyMaterialsViewModel.provideFactory(app))
    },
    onBack: (() -> Unit)? = null
) {
    if (onBack != null) {
        BackHandler(onBack = onBack)
    }

    val context = LocalContext.current
    val materials by viewModel.materials.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val sortOption by viewModel.sortOption.collectAsState()
    val fetchState by viewModel.fetchState.collectAsState()

    var materialToEdit by remember { mutableStateOf<ChemicalMaterial?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var previewMaterial by remember { mutableStateOf<ChemicalMaterial?>(null) }

    LaunchedEffect(Unit) {
        viewModel.userMessage.collectLatest { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Science,
                            contentDescription = "My Materials",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "My Materials",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Chemical Inventory & CAS Lookup",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    if (materials.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                val csvBuilder = StringBuilder()
                                csvBuilder.appendLine("Name,CAS,Molar Mass (g/mol),Quantity,Unit,Manufacturer,SMILES")
                                materials.forEach { item ->
                                    val safeName = item.name.replace("\"", "\"\"")
                                    val safeMfg = item.manufacturer.replace("\"", "\"\"")
                                    val safeSmiles = item.structureSmiles.replace("\"", "\"\"")
                                    csvBuilder.appendLine(
                                        "\"$safeName\",\"${item.casNumber}\",${item.molarMass},\"${item.quantity}\",\"${item.unit}\",\"$safeMfg\",\"$safeSmiles\""
                                    )
                                }
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Chemical Inventory Export")
                                    putExtra(Intent.EXTRA_TEXT, csvBuilder.toString())
                                }
                                context.startActivity(
                                    Intent.createChooser(sendIntent, "Export Chemical Inventory")
                                )
                            },
                            modifier = Modifier.testTag("export_materials_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Export Inventory"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    viewModel.resetFetchState()
                    materialToEdit = null
                    showAddDialog = true
                },
                modifier = Modifier.testTag("add_material_fab"),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Add Chemical")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.onSearchQueryChanged(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("search_materials_input"),
                placeholder = { Text("Search by name, CAS, stock, or supplier...") },
                leadingIcon = {
                    Icon(imageVector = Icons.Default.Search, contentDescription = "Search")
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                            Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            // Sort Row (Recent, Name, CAS, Molar Mass, Quantity)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Sort:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                MaterialSortOption.entries.forEach { option ->
                    FilterChip(
                        selected = sortOption == option,
                        onClick = { viewModel.onSortOptionSelected(option) },
                        label = { Text(option.label) },
                        modifier = Modifier.testTag("sort_chip_${option.name.lowercase()}")
                    )
                }
            }

            if (materials.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.size(80.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Science,
                                    contentDescription = null,
                                    modifier = Modifier.size(40.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (searchQuery.isBlank()) "No Chemicals Saved Yet" else "No matching chemicals found",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (searchQuery.isBlank())
                                "Tap the + button to add reagents or lookup via CAS number from PubChem."
                            else
                                "Try searching by a different term or clear the filter.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = 88.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(materials, key = { it.id }) { material ->
                        ChemicalMaterialCard(
                            material = material,
                            onStructureClick = { previewMaterial = material },
                            onEdit = {
                                viewModel.resetFetchState()
                                materialToEdit = material
                                showAddDialog = true
                            },
                            onDelete = {
                                viewModel.deleteMaterial(material)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddEditMaterialDialog(
            initialMaterial = materialToEdit,
            fetchState = fetchState,
            onFetchByCas = { cas -> viewModel.fetchByCasNumber(cas) },
            onDismiss = {
                showAddDialog = false
                materialToEdit = null
                viewModel.resetFetchState()
            },
            onSave = { updatedMaterial ->
                viewModel.saveMaterial(updatedMaterial)
                showAddDialog = false
                materialToEdit = null
                viewModel.resetFetchState()
            }
        )
    }

    previewMaterial?.let { item ->
        StructurePreviewDialog(
            material = item,
            onDismiss = { previewMaterial = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChemicalMaterialCard(
    material: ChemicalMaterial,
    onStructureClick: () -> Unit = {},
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    val stockDisplay = material.formattedStock()
    val structureUrl = remember(material.structureSmiles, material.casNumber) {
        PubChemNetworkClient.buildStructureImageUrl(
            smiles = material.structureSmiles,
            casNumber = material.casNumber
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("chemical_card_${material.id}"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            // 2D Molecular Structure Thumbnail (SMILES -> PubChem PNG via Coil)
            MolecularStructureThumbnail(
                imageUrl = structureUrl,
                chemicalName = material.name,
                modifier = Modifier
                    .size(84.dp)
                    .clickable(enabled = structureUrl != null) { onStructureClick() }
                    .testTag("chemical_structure_image_${material.id}")
            )

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = material.name.ifBlank { "Unnamed Chemical" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (material.manufacturer.isNotBlank()) {
                            Text(
                                text = "Supplier: ${material.manufacturer}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("edit_material_${material.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("delete_material_${material.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Key Metadata Chips: Stock, CAS, Molar Mass
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (stockDisplay.isNotBlank()) {
                        SuggestionChip(
                            onClick = {},
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.Inventory2,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            label = {
                                Text(
                                    text = "Stock: $stockDisplay",
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            colors = SuggestionChipDefaults.suggestionChipColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                labelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("stock_chip_${material.id}")
                        )
                    }

                    if (material.casNumber.isNotBlank()) {
                        SuggestionChip(
                            onClick = {
                                clipboardManager.setText(AnnotatedString(material.casNumber))
                                Toast.makeText(
                                    context,
                                    "Copied CAS: ${material.casNumber}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            label = { Text("CAS: ${material.casNumber}") }
                        )
                    }

                    if (material.molarMass > 0.0) {
                        SuggestionChip(
                            onClick = {},
                            label = {
                                Text(
                                    text = "MW: ${"%.2f".format(material.molarMass)} g/mol",
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        )
                    }
                }

                if (material.structureSmiles.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "SMILES: ${material.structureSmiles}",
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun MolecularStructureThumbnail(
    imageUrl: String?,
    chemicalName: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        if (imageUrl.isNullOrBlank()) {
            FallbackMoleculeGraphic(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
            )
        } else {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context)
                    .data(imageUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = "2D Molecular structure of $chemicalName",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp),
                loading = {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                error = {
                    FallbackMoleculeGraphic(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp)
                    )
                }
            )
        }
    }
}

@Composable
fun FallbackMoleculeGraphic(modifier: Modifier = Modifier) {
    val primaryColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = size.minDimension * 0.42f
        val path = Path()
        val vertices = (0 until 6).map { i ->
            val angle = Math.toRadians((60.0 * i) - 30.0)
            Offset(
                x = cx + (radius * cos(angle)).toFloat(),
                y = cy + (radius * sin(angle)).toFloat()
            )
        }
        vertices.forEachIndexed { idx, pt ->
            if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
        }
        path.close()
        drawPath(
            path = path,
            color = primaryColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
        drawCircle(
            color = primaryColor,
            radius = radius * 0.55f,
            center = Offset(cx, cy),
            style = Stroke(width = 1.5.dp.toPx())
        )
    }
}

@Composable
fun StructurePreviewDialog(
    material: ChemicalMaterial,
    onDismiss: () -> Unit
) {
    val structureUrl = remember(material.structureSmiles, material.casNumber) {
        PubChemNetworkClient.buildStructureImageUrl(
            smiles = material.structureSmiles,
            casNumber = material.casNumber
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = material.name.ifBlank { "Molecular Structure" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (material.casNumber.isNotBlank()) {
                    Text(
                        text = "CAS: ${material.casNumber}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MolecularStructureThumbnail(
                    imageUrl = structureUrl,
                    chemicalName = material.name,
                    modifier = Modifier.size(220.dp)
                )
                if (material.structureSmiles.isNotBlank()) {
                    Text(
                        text = "SMILES: ${material.structureSmiles}",
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditMaterialDialog(
    initialMaterial: ChemicalMaterial?,
    fetchState: PubChemFetchState,
    onFetchByCas: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (ChemicalMaterial) -> Unit
) {
    var name by remember { mutableStateOf(initialMaterial?.name ?: "") }
    var manufacturer by remember { mutableStateOf(initialMaterial?.manufacturer ?: "") }
    var molarMassText by remember {
        mutableStateOf(
            if (initialMaterial != null && initialMaterial.molarMass > 0.0)
                initialMaterial.molarMass.toString()
            else ""
        )
    }
    var casNumber by remember { mutableStateOf(initialMaterial?.casNumber ?: "") }
    var structureSmiles by remember { mutableStateOf(initialMaterial?.structureSmiles ?: "") }
    var quantityText by remember { mutableStateOf(initialMaterial?.quantity ?: "") }
    var selectedUnit by remember {
        mutableStateOf(
            initialMaterial?.unit?.takeIf { it.isNotBlank() } ?: INVENTORY_UNITS.first()
        )
    }
    var unitMenuExpanded by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(fetchState) {
        when (fetchState) {
            is PubChemFetchState.Success -> {
                if (fetchState.title.isNotBlank() && (name.isBlank() || name == initialMaterial?.name)) {
                    name = fetchState.title
                }
                if (fetchState.molarMass > 0.0) {
                    molarMassText = "%.2f".format(fetchState.molarMass)
                }
                if (fetchState.smiles.isNotBlank()) {
                    structureSmiles = fetchState.smiles
                }
                errorMessage = null
            }
            is PubChemFetchState.Error -> {
                errorMessage = fetchState.message
            }
            else -> {}
        }
    }

    val liveStructureUrl = remember(structureSmiles, casNumber) {
        PubChemNetworkClient.buildStructureImageUrl(
            smiles = structureSmiles,
            casNumber = casNumber
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialMaterial == null) "Add Chemical Material" else "Edit Chemical Material",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // CAS Number field with online PubChem Lookup button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = casNumber,
                        onValueChange = {
                            casNumber = it
                            errorMessage = null
                        },
                        label = { Text("CAS Number") },
                        placeholder = { Text("e.g. 7647-14-5") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("material_cas_input"),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Search
                        ),
                        keyboardActions = KeyboardActions(
                            onSearch = { onFetchByCas(casNumber) }
                        )
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = { onFetchByCas(casNumber) },
                        enabled = fetchState !is PubChemFetchState.Loading && casNumber.isNotBlank(),
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .testTag("fetch_cas_button")
                    ) {
                        if (fetchState is PubChemFetchState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.CloudDownload,
                                contentDescription = "Fetch via CAS",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = errorMessage != null) {
                    errorMessage?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier
                                .padding(start = 4.dp)
                                .testTag("material_dialog_error")
                        )
                    }
                }

                // Chemical Name (Always editable)
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (errorMessage == "Chemical name is required.") {
                            errorMessage = null
                        }
                    },
                    label = { Text("Chemical Name *") },
                    placeholder = { Text("e.g. Sodium Chloride") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("material_name_input"),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    )
                )

                // Quantity & Unit Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = quantityText,
                        onValueChange = { quantityText = it },
                        label = { Text("Quantity") },
                        placeholder = { Text("e.g. 500") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("material_quantity_input"),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Next
                        )
                    )

                    ExposedDropdownMenuBox(
                        expanded = unitMenuExpanded,
                        onExpandedChange = { unitMenuExpanded = !unitMenuExpanded },
                        modifier = Modifier.width(116.dp)
                    ) {
                        OutlinedTextField(
                            value = selectedUnit,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Unit") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitMenuExpanded)
                            },
                            singleLine = true,
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .testTag("material_unit_selector")
                        )
                        ExposedDropdownMenu(
                            expanded = unitMenuExpanded,
                            onDismissRequest = { unitMenuExpanded = false }
                        ) {
                            INVENTORY_UNITS.forEach { unitOption ->
                                DropdownMenuItem(
                                    text = { Text(unitOption) },
                                    onClick = {
                                        selectedUnit = unitOption
                                        unitMenuExpanded = false
                                    },
                                    modifier = Modifier.testTag("unit_option_$unitOption")
                                )
                            }
                        }
                    }
                }

                // Manufacturer / Supplier
                OutlinedTextField(
                    value = manufacturer,
                    onValueChange = { manufacturer = it },
                    label = { Text("Manufacturer / Supplier") },
                    placeholder = { Text("e.g. Sigma-Aldrich, Fisher") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("material_manufacturer_input"),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    )
                )

                // Molar Mass
                OutlinedTextField(
                    value = molarMassText,
                    onValueChange = { molarMassText = it },
                    label = { Text("Molar Mass (g/mol)") },
                    placeholder = { Text("e.g. 58.44") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("material_molarmass_input"),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Next
                    )
                )

                // SMILES Structure + Live 2D Structure Preview
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = structureSmiles,
                        onValueChange = { structureSmiles = it },
                        label = { Text("Structure (SMILES)") },
                        placeholder = { Text("e.g. [Na+].[Cl-]") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("material_smiles_input"),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Done
                        )
                    )

                    if (structureSmiles.isNotBlank() || casNumber.isNotBlank()) {
                        MolecularStructureThumbnail(
                            imageUrl = liveStructureUrl,
                            chemicalName = name.ifBlank { "Preview" },
                            modifier = Modifier.size(56.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        errorMessage = "Chemical name is required."
                        return@Button
                    }
                    val mm = molarMassText.toDoubleOrNull() ?: 0.0
                    val material = ChemicalMaterial(
                        id = initialMaterial?.id ?: 0L,
                        name = name.trim(),
                        manufacturer = manufacturer.trim(),
                        molarMass = mm,
                        casNumber = casNumber.trim(),
                        structureSmiles = structureSmiles.trim(),
                        quantity = quantityText.trim(),
                        unit = selectedUnit,
                        notes = initialMaterial?.notes ?: "",
                        createdAt = initialMaterial?.createdAt ?: System.currentTimeMillis()
                    )
                    onSave(material)
                },
                modifier = Modifier.testTag("save_material_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_material_button")
            ) {
                Text("Cancel")
            }
        }
    )
}
