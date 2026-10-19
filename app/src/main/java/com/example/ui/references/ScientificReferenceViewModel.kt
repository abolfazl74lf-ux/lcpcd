package com.example.ui.references

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.db.DatabaseProvider
import com.example.data.references.ScientificReferenceEntity
import com.example.data.references.ScientificReferenceRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/**
 * Ingestion state for PDF parsing and indexing.
 */
data class IngestionStatus(
    val isExtracting: Boolean = false,
    val isFetchingMetadata: Boolean = false,
    val extractionMessage: String? = null,
    val errorMessage: String? = null
)

/**
 * UI State for the Mendeley-style Scientific Reference Manager.
 */
data class ReferenceCenterUiState(
    val papers: List<ScientificReferenceEntity> = emptyList(),
    val searchQuery: String = "",
    val selectedFolderId: String? = null,
    val isExtracting: Boolean = false,
    val isFetchingMetadata: Boolean = false,
    val extractionMessage: String? = null,
    val errorMessage: String? = null
)

/**
 * ViewModel managing PDF full-text indexing, Mendeley-style FTS queries,
 * and reference folder filtering.
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class ScientificReferenceViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: ScientificReferenceRepository = ScientificReferenceRepository(
        application.applicationContext,
        DatabaseProvider.getDatabase(application).scientificReferenceDao()
    )
) : AndroidViewModel(application) {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _selectedFolderId = MutableStateFlow<String?>(null)
    val selectedFolderId = _selectedFolderId.asStateFlow()

    private val _ingestionStatus = MutableStateFlow(IngestionStatus())
    val ingestionStatus = _ingestionStatus.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                repository.seedDefaultsIfEmpty()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /**
     * Reactive Stream: Emits matching reference papers whenever the search bar input
     * or folder selection changes. Debounces user typing by 250ms for smooth FTS queries.
     */
    private val papersStream: Flow<List<ScientificReferenceEntity>> =
        combine(_searchQuery.debounce(250), _selectedFolderId) { query, folderId ->
            Pair(query, folderId)
        }.flatMapLatest { (query, folderId) ->
            repository.searchReferences(query, folderId)
        }

    /**
     * Combined UI State exposed to the Compose layer.
     */
    val uiState: StateFlow<ReferenceCenterUiState> = combine(
        papersStream,
        _searchQuery,
        _selectedFolderId,
        _ingestionStatus
    ) { papers, query, folder, status ->
        ReferenceCenterUiState(
            papers = papers,
            searchQuery = query,
            selectedFolderId = folder,
            isExtracting = status.isExtracting,
            isFetchingMetadata = status.isFetchingMetadata,
            extractionMessage = status.extractionMessage,
            errorMessage = status.errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ReferenceCenterUiState()
    )

    /**
     * Updates the search query from the UI search bar to trigger instant FTS.
     */
    fun onSearchQueryChanged(newQuery: String) {
        _searchQuery.value = newQuery
    }

    /**
     * Filters references by folder.
     */
    fun onFolderSelected(folderId: String?) {
        _selectedFolderId.value = folderId
    }

    /**
     * Processes a selected PDF Uri:
     * 1. Sets extraction and Crossref fetching status
     * 2. Extracts metadata via Mendeley-style Crossref DOI lookup with local fallback
     * 3. Saves to internal storage and indexes into Room FTS
     */
    fun ingestPdf(uri: Uri) {
        viewModelScope.launch {
            _ingestionStatus.value = IngestionStatus(
                isExtracting = true,
                isFetchingMetadata = true,
                extractionMessage = "Scanning DOI and fetching from Crossref..."
            )

            val result = repository.ingestPdf(uri, _selectedFolderId.value)
            result.onSuccess {
                _ingestionStatus.value = IngestionStatus(isExtracting = false, isFetchingMetadata = false)
            }.onFailure { error ->
                _ingestionStatus.value = IngestionStatus(
                    isExtracting = false,
                    isFetchingMetadata = false,
                    errorMessage = error.message ?: "Failed to extract and index PDF"
                )
            }
        }
    }

    /**
     * Deletes a reference from the FTS table and internal storage.
     */
    fun deleteReference(paper: ScientificReferenceEntity) {
        viewModelScope.launch {
            try {
                repository.deleteReference(paper)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /**
     * Moves a reference to another folder.
     */
    fun moveReferenceToFolder(paperId: String, folderId: String?) {
        viewModelScope.launch {
            try {
                repository.updateFolder(paperId, folderId)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun clearError() {
        _ingestionStatus.value = _ingestionStatus.value.copy(errorMessage = null)
    }

    companion object {
        fun Factory(application: Application): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val db = DatabaseProvider.getDatabase(application)
                val repo = ScientificReferenceRepository(application.applicationContext, db.scientificReferenceDao())
                return ScientificReferenceViewModel(application, repo) as T
            }
        }
    }
}
