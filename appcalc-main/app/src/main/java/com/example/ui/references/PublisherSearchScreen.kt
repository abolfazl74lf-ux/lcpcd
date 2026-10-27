package com.example.ui.references

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.net.URLEncoder

/**
 * Data model for academic publisher and indexing database targets.
 */
data class AcademicPublisher(
    val id: String,
    val name: String,
    val shortName: String,
    val domain: String,
    val internalSearchUrl: String,
    val brandColor: Color,
    val category: String,
    val supportsPdfFilter: Boolean = true
)

/**
 * Advanced search operator definition for query construction.
 */
data class SearchOperator(
    val id: String,
    val label: String,
    val operatorSyntax: String,
    val icon: ImageVector = Icons.Default.Search,
    val description: String = ""
)

/**
 * Search routing mode.
 */
enum class SearchRoutingMode {
    GOOGLE_SITE_SEARCH,
    INTERNAL_PUBLISHER_SEARCH
}

/**
 * Registry of standard academic publishers.
 */
object DefaultPublishers {
    val scienceDirect = AcademicPublisher(
        id = "sciencedirect",
        name = "ScienceDirect (Elsevier)",
        shortName = "ScienceDirect",
        domain = "www.sciencedirect.com",
        internalSearchUrl = "https://www.sciencedirect.com/search?qs=",
        brandColor = Color(0xFFFF6D00),
        category = "Multidisciplinary"
    )
    val springer = AcademicPublisher(
        id = "springer",
        name = "Springer / Nature Link",
        shortName = "Springer",
        domain = "link.springer.com",
        internalSearchUrl = "https://link.springer.com/search?query=",
        brandColor = Color(0xFF005691),
        category = "Multidisciplinary"
    )
    val wiley = AcademicPublisher(
        id = "wiley",
        name = "Wiley Online Library",
        shortName = "Wiley",
        domain = "onlinelibrary.wiley.com",
        internalSearchUrl = "https://onlinelibrary.wiley.com/action/doSearch?AllField=",
        brandColor = Color(0xFF003865),
        category = "Multidisciplinary"
    )
    val acs = AcademicPublisher(
        id = "acs",
        name = "ACS Publications (American Chemical Society)",
        shortName = "ACS",
        domain = "pubs.acs.org",
        internalSearchUrl = "https://pubs.acs.org/action/doSearch?AllField=",
        brandColor = Color(0xFF0072CE),
        category = "Chemistry & Materials"
    )
    val ieee = AcademicPublisher(
        id = "ieee",
        name = "IEEE Xplore Digital Library",
        shortName = "IEEE Xplore",
        domain = "ieeexplore.ieee.org",
        internalSearchUrl = "https://ieeexplore.ieee.org/search/searchresult.jsp?newsearch=true&queryText=",
        brandColor = Color(0xFF006699),
        category = "Engineering & Physics"
    )
    val pubmed = AcademicPublisher(
        id = "pubmed",
        name = "PubMed / NCBI (NLM)",
        shortName = "PubMed",
        domain = "pubmed.ncbi.nlm.nih.gov",
        internalSearchUrl = "https://pubmed.ncbi.nlm.nih.gov/?term=",
        brandColor = Color(0xFF20558A),
        category = "Biomedical & Life Sci"
    )
    val nature = AcademicPublisher(
        id = "nature",
        name = "Nature Publishing Group",
        shortName = "Nature",
        domain = "nature.com",
        internalSearchUrl = "https://www.nature.com/search?q=",
        brandColor = Color(0xFFE60000),
        category = "High Impact"
    )
    val scholar = AcademicPublisher(
        id = "scholar",
        name = "Google Scholar",
        shortName = "Google Scholar",
        domain = "scholar.google.com",
        internalSearchUrl = "https://scholar.google.com/scholar?q=",
        brandColor = Color(0xFF4285F4),
        category = "Broad Index"
    )
    val arxiv = AcademicPublisher(
        id = "arxiv",
        name = "arXiv Preprints (Cornell)",
        shortName = "arXiv",
        domain = "arxiv.org",
        internalSearchUrl = "https://arxiv.org/search/?searchtype=all&query=",
        brandColor = Color(0xFFB31B1B),
        category = "Open Preprints"
    )

    val all = listOf(scienceDirect, springer, wiley, acs, ieee, pubmed, nature, scholar, arxiv)
}

/**
 * Result data class containing display query and final encoded browser URL.
 */
data class BuiltSearchUrl(
    val displayQuery: String,
    val finalUrl: String
)

/**
 * Standalone Online Publisher Search Screen with an integrated Visual Search Query Builder
 * and real-time Persian Rule-Based Parser.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PublisherSearchScreen(
    onBack: () -> Unit = {},
    viewModel: PublisherSearchViewModel = viewModel()
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val output by viewModel.searchOutput.collectAsStateWithLifecycle()

    val quickTopics = remember {
        listOf(
            "Hydrogel synthesis",
            "Perovskite solar efficiency",
            "CRISPR Cas9 editing",
            "MOF gas adsorption",
            "Graphene oxide reduction",
            "Lithium sulfur battery"
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Publisher Search",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "Visual Query Builder",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            text = "Advanced Academic Literature Gateway & Dork Builder",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("pub_search_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 8.dp,
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.navigationBarsPadding()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Button(
                        onClick = {
                            launchBrowser(context, output.finalUrl)
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("pub_search_launch_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (state.searchRoutingMode == SearchRoutingMode.GOOGLE_SITE_SEARCH) {
                                "Search ${state.selectedPublisher.shortName} via Google"
                            } else {
                                "Search ${state.selectedPublisher.shortName} Directly"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // =================================================================
            // STEP 1: Base Query Input
            // =================================================================
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("1", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                        Text(
                            text = "Base Query Keywords",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    OutlinedTextField(
                        value = state.keywords,
                        onValueChange = { viewModel.updateKeywords(it) },
                        placeholder = { Text("e.g. hydrogel, perovskite solar cell, CRISPR...") },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        },
                        trailingIcon = {
                            if (state.keywords.isNotBlank()) {
                                IconButton(onClick = { viewModel.updateKeywords("") }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pub_search_query_input")
                    )

                    // Quick Topic Suggestions
                    Text("Quick Suggestions:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(quickTopics) { topic ->
                            SuggestionChip(
                                onClick = { viewModel.selectQuickTopic(topic) },
                                label = { Text(topic, fontSize = 11.sp) },
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                    }
                }
            }

            // =================================================================
            // STEP 2: Operator Toolbar (Action Chips)
            // =================================================================
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("2", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSecondaryContainer)
                            }
                        }
                        Text(
                            text = "Operator Toolbar (Visual Query Builder)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    // Horizontally scrollable row of Action Chips: [ " " Exact ], [ OR ], [ - Exclude ], [ filetype: ]
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        // 1. [ " " Exact ] Chip
                        item {
                            FilterChip(
                                selected = state.isExactMatch,
                                onClick = { viewModel.toggleExactMatch() },
                                label = { Text("\" \" Exact", fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                                leadingIcon = {
                                    Icon(
                                        if (state.isExactMatch) Icons.Default.Check else Icons.Default.FormatQuote,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("op_chip_exact")
                            )
                        }

                        // 2. [ OR ] Chip
                        item {
                            FilterChip(
                                selected = state.isOrActive,
                                onClick = { viewModel.toggleOrOperator() },
                                label = { Text("OR Alternative", fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                                leadingIcon = {
                                    Icon(
                                        if (state.isOrActive) Icons.Default.Check else Icons.Default.AltRoute,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("op_chip_or")
                            )
                        }

                        // 3. [ - Exclude ] Chip
                        item {
                            FilterChip(
                                selected = state.isExcludeActive,
                                onClick = { viewModel.toggleExcludeOperator() },
                                label = { Text("- Exclude", fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                                leadingIcon = {
                                    Icon(
                                        if (state.isExcludeActive) Icons.Default.Check else Icons.Default.RemoveCircleOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("op_chip_exclude")
                            )
                        }

                        // 4. [ filetype: ] Chip
                        item {
                            FilterChip(
                                selected = state.isFileTypeActive,
                                onClick = { viewModel.toggleFileTypeOperator() },
                                label = { Text("filetype:${state.fileType}", fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                                leadingIcon = {
                                    Icon(
                                        if (state.isFileTypeActive) Icons.Default.Check else Icons.Default.PictureAsPdf,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("op_chip_filetype")
                            )
                        }
                    }

                    // Expandable inline controls for OR, Exclude, and Filetype
                    AnimatedVisibility(
                        visible = state.isOrActive,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("OR Alternative Keyword:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                OutlinedTextField(
                                    value = state.orTerm,
                                    onValueChange = { viewModel.updateOrTerm(it) },
                                    placeholder = { Text("e.g. polymer, nanomaterial") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = state.isExcludeActive,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Exclude Word (Removes unwanted results):", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                OutlinedTextField(
                                    value = state.excludedTerm,
                                    onValueChange = { viewModel.updateExcludedTerm(it) },
                                    placeholder = { Text("e.g. review, patent, animal") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = state.isFileTypeActive,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Format:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            listOf("pdf", "doc", "ppt", "csv").forEach { ext ->
                                val isExtSelected = state.fileType.equals(ext, ignoreCase = true)
                                FilterChip(
                                    selected = isExtSelected,
                                    onClick = { viewModel.setFileType(ext) },
                                    label = { Text(ext.uppercase(), fontSize = 11.sp) },
                                    shape = RoundedCornerShape(8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // =================================================================
            // STEP 3: Publisher Selection (Existing Grid)
            // =================================================================
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                modifier = Modifier.size(24.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("3", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onTertiaryContainer)
                                }
                            }
                            Text(
                                text = "Publisher & Domain Selection",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }

                        // Mode Selector (Google vs Native)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (state.searchRoutingMode == SearchRoutingMode.GOOGLE_SITE_SEARCH) "Google Dork" else "Native Site",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = {
                                    val nextMode = if (state.searchRoutingMode == SearchRoutingMode.GOOGLE_SITE_SEARCH) {
                                        SearchRoutingMode.INTERNAL_PUBLISHER_SEARCH
                                    } else {
                                        SearchRoutingMode.GOOGLE_SITE_SEARCH
                                    }
                                    viewModel.setRoutingMode(nextMode)
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.SwapHoriz, contentDescription = "Switch Mode", modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    // Publisher selection chips grid
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        DefaultPublishers.all.forEach { publisher ->
                            val isSelected = state.selectedPublisher.id == publisher.id
                            val animatedBorder by animateColorAsState(
                                targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                label = "border"
                            )
                            val animatedBg by animateColorAsState(
                                targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f) else MaterialTheme.colorScheme.surface,
                                label = "bg"
                            )

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = animatedBg,
                                border = BorderStroke(if (isSelected) 2.dp else 1.dp, animatedBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { viewModel.selectPublisher(publisher) }
                                    .testTag("pub_select_${publisher.id}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = publisher.brandColor.copy(alpha = 0.2f),
                                        modifier = Modifier.size(20.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = publisher.shortName.take(1),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = publisher.brandColor
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Column {
                                        Text(
                                            text = publisher.shortName,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = publisher.domain,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // =================================================================
            // STEP 4: Live Query Preview (Existing Box)
            // =================================================================
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("4", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Generated Search String",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Search Query", output.fullQueryString))
                                Toast.makeText(context, "Search string copied to clipboard", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy Query",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // Exact Dork preview
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = output.fullQueryString,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    Text(
                        text = "Target URL: ${output.finalUrl.take(75)}...",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // =================================================================
            // STEP 5: Dynamic Explanation Box (English Rule-Based Parser)
            // =================================================================
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.25f)
                ),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(24.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("5", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onTertiary)
                                }
                            }
                            Text(
                                text = "Query Analysis & Explanation",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }

                        IconButton(
                            onClick = {
                                val fullExplanation = buildString {
                                    appendLine("Query Analysis & Explanation:")
                                    output.bulletRules.forEach { appendLine("• $it") }
                                    appendLine("\n${output.summaryParagraph}")
                                }
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Query Explanation", fullExplanation))
                                Toast.makeText(context, "Explanation copied to clipboard", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy Explanation",
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f))

                    // Rule-based parsed bullet points
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        output.bulletRules.forEach { rule ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier
                                        .padding(top = 6.dp)
                                        .size(6.dp)
                                ) {}
                                Text(
                                    text = rule,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 18.sp),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Start
                                )
                            }
                        }
                    }

                    // English Natural Summary Box
                    if (output.summaryParagraph.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "In Summary:",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                                Text(
                                    text = output.summaryParagraph,
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 17.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * Backward-compatible helper method that constructs targeted search strings and URLs.
 */
fun buildSearchUrl(
    query: String,
    publisher: AcademicPublisher,
    selectedOperatorIds: List<String>,
    operatorsList: List<SearchOperator>,
    mode: SearchRoutingMode
): BuiltSearchUrl {
    val cleanKeyword = query.ifBlank { "scientific research" }
    val isExact = selectedOperatorIds.contains("exact_title") || selectedOperatorIds.contains("exact")

    val operatorSyntaxes = selectedOperatorIds.mapNotNull { opId ->
        operatorsList.find { it.id == opId }?.operatorSyntax
    }

    return when (mode) {
        SearchRoutingMode.GOOGLE_SITE_SEARCH -> {
            val queryParts = mutableListOf<String>()

            // CRITICAL: Do NOT wrap query in quotes unless explicitly exact
            if (isExact) {
                queryParts.add("\"$cleanKeyword\"")
            } else {
                queryParts.add(cleanKeyword)
            }

            queryParts.add("site:${publisher.domain}")

            operatorSyntaxes.forEach { op ->
                if (!op.startsWith("allintitle:") && !op.startsWith("site:")) {
                    queryParts.add(op)
                }
            }

            val fullQuery = queryParts.joinToString(" ")
            val encodedQuery = URLEncoder.encode(fullQuery, "UTF-8")
            BuiltSearchUrl(
                displayQuery = fullQuery,
                finalUrl = "https://www.google.com/search?q=$encodedQuery"
            )
        }

        SearchRoutingMode.INTERNAL_PUBLISHER_SEARCH -> {
            val encodedTerm = URLEncoder.encode(cleanKeyword, "UTF-8")
            BuiltSearchUrl(
                displayQuery = "${publisher.shortName} Search: $cleanKeyword",
                finalUrl = "${publisher.internalSearchUrl}$encodedTerm"
            )
        }
    }
}

/**
 * Dispatches an ACTION_VIEW intent to open the web browser.
 */
private fun launchBrowser(context: Context, url: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "No web browser found: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
    }
}
