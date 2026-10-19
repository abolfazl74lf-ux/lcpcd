package com.example.ui.references

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.db.DatabaseProvider
import com.example.data.references.CrossrefMetadataHelper
import com.example.data.references.ExtractedPdfPage
import com.example.data.references.FolderEntity
import com.example.data.references.PageSearchResult
import com.example.data.references.PaperEntity
import com.example.data.references.PdfProcessResult
import com.example.data.references.PdfProcessor
import com.example.data.references.ReferenceDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Data container representing a paper and all of its matched page-level snippets.
 */
data class PaperWithMatches(
    val paper: PaperEntity,
    val pageMatches: List<PageSearchResult>
)

/**
 * UI State and operations for the Mendeley-style Scientific Reference Center.
 * Handles folder organization, PDF import via SAF with metadata & text stripping,
 * and page-level full-text search using SQLite FTS4.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ReferenceViewModel @JvmOverloads constructor(
    application: Application,
    private val referenceDao: ReferenceDao = DatabaseProvider.getDatabase(application).referenceDao(),
    private val pdfProcessor: PdfProcessor = PdfProcessor(application)
) : AndroidViewModel(application) {

    init {
        seedSamplePapersIfEmpty()
    }

    private fun seedSamplePapersIfEmpty() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val existing = referenceDao.getAllPapers().firstOrNull() ?: emptyList()
                if (existing.isEmpty()) {
                    val demoPapers = listOf(
                        PaperEntity(
                            title = "Intelligent Hydrogels in Diagnostics and Therapeutics",
                            authors = "Anujit Ghosal",
                            journal = "Advanced Drug Delivery Reviews",
                            year = "2023",
                            doi = "10.1016/j.addr.2023.114820",
                            publisher = "Elsevier",
                            uri = "",
                            abstractText = "Stimuli-responsive smart hydrogels with biomimetic recognition properties for medical diagnosis and targeted therapy."
                        ),
                        PaperEntity(
                            title = "Total Synthesis of Marine Alkaloids via Catalytic Asymmetric Halocyclization",
                            authors = "A. Martinez, L. K. Chen, J. R. Thorne",
                            journal = "J. Am. Chem. Soc.",
                            year = "2024",
                            doi = "10.1021/jacs.3c14902",
                            publisher = "ACS",
                            uri = "",
                            abstractText = "Enantioselective total synthesis utilizing chiral phosphoramide-catalyzed halocyclization of polyene precursors."
                        ),
                        PaperEntity(
                            title = "Comprehensive 2D NMR Shift Assignments for Polyoxygenated Diterpenes",
                            authors = "S. H. Vance, T. B. Alverez, R. P. Tanaka",
                            journal = "Magn. Reson. Chem.",
                            year = "2023",
                            doi = "10.1002/mrc.5298",
                            publisher = "Wiley",
                            uri = "",
                            abstractText = "Complete 1H and 13C chemical shift assignments and NOESY correlations for secondary plant diterpenoids."
                        )
                    )
                    demoPapers.forEach { paper ->
                        referenceDao.insertPaper(paper)
                    }
                }
            }
        }
    }

    // --- Folder & Selection States ---
    val folders: StateFlow<List<FolderEntity>> = referenceDao.getAllFolders()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _selectedFolderId = MutableStateFlow<Int?>(null)
    val selectedFolderId: StateFlow<Int?> = _selectedFolderId.asStateFlow()

    // --- Papers in Selected Folder (null = All Papers) ---
    val currentFolderPapers: StateFlow<List<PaperEntity>> = _selectedFolderId
        .flatMapLatest { folderId ->
            if (folderId == null) {
                referenceDao.getAllPapers()
            } else {
                referenceDao.getPapersByFolder(folderId)
            }
        }
        .catch { emit(emptyList()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // --- Search States & Page-Level FTS Results with Snippets ---
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Grouped by paper with list of page matches (ordered by page number)
    val searchResults: StateFlow<List<PaperWithMatches>> = combine(_searchQuery, _selectedFolderId) { query, folderId ->
        Pair(query, folderId)
    }
        .flatMapLatest { (query, folderId) ->
            val sanitized = sanitizeFtsQuery(query)
            if (sanitized.isBlank()) {
                flowOf(emptyList())
            } else {
                val flow = if (folderId == null) {
                    referenceDao.searchPagesWithSnippet(sanitized)
                } else {
                    referenceDao.searchPagesInFolderWithSnippet(folderId, sanitized)
                }
                flow.map { rawList ->
                    val grouped = rawList.groupBy { it.paper }
                    grouped.map { (paper, matches) ->
                        PaperWithMatches(
                            paper = paper,
                            pageMatches = matches.sortedBy { it.pageNumber }
                        )
                    }
                }.catch { e ->
                    Log.e("ReferenceViewModel", "Page FTS snippet search error: ${e.message}")
                    emit(emptyList())
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Map representation: Map<PaperEntity, List<PageSearchResult>>
    val searchResultsGrouped: StateFlow<Map<PaperEntity, List<PageSearchResult>>> = searchResults
        .map { list -> list.associate { it.paper to it.pageMatches } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyMap()
        )

    // --- Import Progress & Status States ---
    private val _isImporting = MutableStateFlow(false)
    val isImporting: StateFlow<Boolean> = _isImporting.asStateFlow()

    private val _isFetchingMetadata = MutableStateFlow(false)
    val isFetchingMetadata: StateFlow<Boolean> = _isFetchingMetadata.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    // =========================================================================
    // Folder Management
    // =========================================================================

    fun selectFolder(folderId: Int?) {
        _selectedFolderId.value = folderId
    }

    fun createFolder(name: String) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                referenceDao.insertFolder(FolderEntity(name = trimmed))
            }.onFailure { e ->
                _statusMessage.value = "Failed to create folder: ${e.localizedMessage}"
            }
        }
    }

    fun deleteFolder(folderId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                referenceDao.deleteFolderById(folderId)
                if (_selectedFolderId.value == folderId) {
                    _selectedFolderId.value = null
                }
            }.onFailure { e ->
                _statusMessage.value = "Failed to delete folder: ${e.localizedMessage}"
            }
        }
    }

    // =========================================================================
    // PDF Import & Page-Level Indexing
    // =========================================================================

    /**
     * Imports a PDF from a given SAF [Uri] on [Dispatchers.IO], extracts metadata
     * via Mendeley-style Crossref DOI lookup with local fallback, persists a local copy,
     * and inserts into Room FTS.
     */
    fun importPdf(uri: Uri, folderId: Int?) {
        viewModelScope.launch(Dispatchers.IO) {
            _isImporting.value = true
            _isFetchingMetadata.value = true
            _statusMessage.value = "Scanning DOI and fetching from Crossref..."

            runCatching {
                // 1. Process PDF metadata (Crossref DOI search with local fallback)
                val processResult = pdfProcessor.processPdf(uri).getOrThrow()
                _isFetchingMetadata.value = false
                _statusMessage.value = "Indexing ${processResult.pages.size} pages into library..."

                // 2. Persist local copy in application sandbox storage
                val localSavedUri = savePdfLocally(uri, processResult.originalFileName)

                // 3. Construct and insert PaperEntity and PageFtsEntities
                val paper = PaperEntity(
                    folderId = folderId,
                    title = processResult.title,
                    authors = processResult.author,
                    journal = processResult.journal,
                    year = processResult.year,
                    uri = localSavedUri,
                    addedDate = System.currentTimeMillis(),
                    doi = processResult.doi,
                    fileSize = processResult.fileSize,
                    abstractText = processResult.abstractText,
                    keywords = processResult.keywords,
                    volume = processResult.volume,
                    issue = processResult.issue,
                    pagesRange = processResult.pagesRange,
                    publisher = processResult.publisher
                )

                // Page 0: Comprehensive Metadata, Overview & Abstract Index
                // Enables instant FTS search across Title, Authors, Journal, DOI, Publisher, Keywords, and Abstract!
                val pagesWithMetadata = mutableListOf<ExtractedPdfPage>()
                val metaOverview = buildString {
                    append("Title: ").append(processResult.title).append("\n")
                    append("Authors: ").append(processResult.author).append("\n")
                    if (processResult.journal.isNotBlank()) append("Journal: ").append(processResult.journal).append(" ")
                    if (processResult.volume.isNotBlank()) append("Vol. ").append(processResult.volume).append(" ")
                    if (processResult.issue.isNotBlank()) append("No. ").append(processResult.issue).append(" ")
                    if (processResult.pagesRange.isNotBlank()) append("pp. ").append(processResult.pagesRange).append("\n")
                    if (processResult.year.isNotBlank()) append("Year: ").append(processResult.year).append("\n")
                    if (processResult.doi.isNotBlank()) append("DOI: ").append(processResult.doi).append("\n")
                    if (processResult.publisher.isNotBlank()) append("Publisher: ").append(processResult.publisher).append("\n")
                    if (processResult.keywords.isNotBlank()) append("Keywords: ").append(processResult.keywords).append("\n")
                    if (processResult.abstractText.isNotBlank()) append("Abstract: ").append(processResult.abstractText).append("\n")
                }
                pagesWithMetadata.add(ExtractedPdfPage(pageNumber = 0, text = metaOverview.trim()))
                pagesWithMetadata.addAll(processResult.pages)

                referenceDao.insertPaperWithPages(
                    paper = paper,
                    pages = pagesWithMetadata
                )

                _statusMessage.value = "Successfully imported: \"${processResult.title.take(30)}...\" (${processResult.pages.size} pages indexed)"
            }.onFailure { error ->
                _statusMessage.value = "Import failed: ${error.localizedMessage ?: "Unknown error"}"
            }

            _isFetchingMetadata.value = false
            _isImporting.value = false
        }
    }

    /**
     * Updates paper metadata (title, authors, journal, year, doi) in Room.
     */
    fun updatePaperMetadata(paperId: Int, title: String, authors: String, journal: String, year: String, doi: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = referenceDao.getPaperById(paperId) ?: return@launch
            val updated = existing.copy(
                title = title.trim(),
                authors = authors.trim(),
                journal = journal.trim(),
                year = year.trim(),
                doi = doi.trim()
            )
            referenceDao.updatePaper(updated)
            _statusMessage.value = "Metadata updated successfully!"
        }
    }

    /**
     * Re-queries Crossref API for an existing paper using its DOI or a newly entered DOI.
     */
    fun fetchCrossrefForPaper(paperId: Int, targetDoi: String) {
        val clean = CrossrefMetadataHelper.cleanDoi(targetDoi)
        if (clean.isBlank()) {
            _statusMessage.value = "Invalid or blank DOI"
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            _isFetchingMetadata.value = true
            _statusMessage.value = "Querying Crossref for DOI: $clean..."
            val result = CrossrefMetadataHelper.fetchMetadataByDoi(clean)
            result.onSuccess { meta ->
                val existing = referenceDao.getPaperById(paperId) ?: return@onSuccess
                val updated = existing.copy(
                    title = meta.title.ifBlank { existing.title },
                    authors = meta.authors.ifBlank { existing.authors },
                    journal = meta.journal.ifBlank { existing.journal },
                    year = meta.year.ifBlank { existing.year },
                    doi = meta.doi,
                    abstractText = meta.abstractText.ifBlank { existing.abstractText },
                    keywords = meta.keywords.ifBlank { existing.keywords },
                    volume = meta.volume.ifBlank { existing.volume },
                    issue = meta.issue.ifBlank { existing.issue },
                    pagesRange = meta.pagesRange.ifBlank { existing.pagesRange },
                    publisher = meta.publisher.ifBlank { existing.publisher }
                )
                referenceDao.updatePaper(updated)
                _statusMessage.value = "Enriched from Crossref: \"${meta.title.take(35)}...\""
            }.onFailure { e ->
                _statusMessage.value = "Crossref lookup failed: ${e.message}"
            }
            _isFetchingMetadata.value = false
        }
    }

    // =========================================================================
    // Full-Text Search
    // =========================================================================

    /**
     * Triggers page-level full-text keyword search across all indexed PDFs.
     */
    fun searchPapers(query: String) {
        _searchQuery.value = query
    }

    fun clearSearch() {
        _searchQuery.value = ""
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    // =========================================================================
    // Paper Actions
    // =========================================================================

    fun deletePaper(paperId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                referenceDao.deletePaperWithPages(paperId)
            }.onFailure { e ->
                _statusMessage.value = "Failed to delete paper: ${e.localizedMessage}"
            }
        }
    }

    fun movePaperToFolder(paperId: Int, newFolderId: Int?) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                referenceDao.updatePaperFolder(paperId, newFolderId)
            }.onFailure { e ->
                _statusMessage.value = "Failed to move paper: ${e.localizedMessage}"
            }
        }
    }

    // =========================================================================
    // Private Helpers
    // =========================================================================

    /**
     * Sanitizes user input into a safe FTS4 query with prefix wildcard support.
     * Strips SQLite FTS syntax operators and punctuation (including hyphens and slashes)
     * so chemical names, abbreviations, and DOIs (e.g., ATR-FTIR, 10.1021/acs) search cleanly without syntax errors.
     */
    private fun sanitizeFtsQuery(raw: String): String {
        val cleaned = raw.replace(Regex("[*\"\'^~:()\\-/,.;?!\\[\\]{}]"), " ").trim()
        if (cleaned.isBlank()) return ""
        val terms = cleaned.split("\\s+".toRegex()).filter { it.isNotBlank() }
        if (terms.isEmpty()) return ""
        return terms.joinToString(" ") { "$it*" }
    }

    /**
     * Copies SAF stream to internal storage for resilient persistent access.
     */
    private suspend fun savePdfLocally(sourceUri: Uri, originalName: String): String =
        withContext(Dispatchers.IO) {
            val app = getApplication<Application>()
            val dir = File(app.filesDir, "scientific_papers").apply { mkdirs() }
            val cleanName = originalName.replace(Regex("[^a-zA-Z0-9.-]"), "_")
            val targetFile = File(dir, "${System.currentTimeMillis()}_$cleanName")

            app.contentResolver.openInputStream(sourceUri)?.use { input ->
                targetFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext sourceUri.toString()

            targetFile.absolutePath
        }

    companion object {
        fun Factory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                    return ReferenceViewModel(application) as T
                }
            }
    }
}
