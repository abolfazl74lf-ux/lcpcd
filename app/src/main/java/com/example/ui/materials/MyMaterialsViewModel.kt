package com.example.ui.materials

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.db.DatabaseProvider
import com.example.data.materials.ChemicalMaterial
import com.example.data.materials.MaterialsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface PubChemFetchState {
    object Idle : PubChemFetchState
    object Loading : PubChemFetchState
    data class Success(
        val title: String,
        val molarMass: Double,
        val smiles: String
    ) : PubChemFetchState
    data class Error(val message: String) : PubChemFetchState
}

enum class MaterialSortOption(val label: String) {
    RECENT("Recent"),
    NAME("Name"),
    CAS("CAS"),
    MOLAR_MASS("Molar Mass"),
    QUANTITY("Quantity")
}

class MyMaterialsViewModel(
    application: Application,
    private val repository: MaterialsRepository
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application,
        MaterialsRepository(
            DatabaseProvider.getDatabase(application).chemicalMaterialDao()
        )
    )

    companion object {
        const val FALLBACK_ERROR_MESSAGE = "Lookup failed, please fill details manually"

        fun provideFactory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MyMaterialsViewModel(application) as T
                }
            }
    }

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortOption = MutableStateFlow(MaterialSortOption.RECENT)
    val sortOption: StateFlow<MaterialSortOption> = _sortOption.asStateFlow()

    private val _fetchState = MutableStateFlow<PubChemFetchState>(PubChemFetchState.Idle)
    val fetchState: StateFlow<PubChemFetchState> = _fetchState.asStateFlow()

    private val _userMessage = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val userMessage: SharedFlow<String> = _userMessage.asSharedFlow()

    val materials: StateFlow<List<ChemicalMaterial>> = combine(
        repository.materials,
        _searchQuery,
        _sortOption
    ) { list, query, sort ->
        val filtered = if (query.isBlank()) {
            list
        } else {
            val q = query.trim().lowercase()
            list.filter {
                it.name.lowercase().contains(q) ||
                    it.casNumber.lowercase().contains(q) ||
                    it.manufacturer.lowercase().contains(q) ||
                    it.structureSmiles.lowercase().contains(q) ||
                    it.formattedStock().lowercase().contains(q)
            }
        }
        when (sort) {
            MaterialSortOption.RECENT -> filtered.sortedByDescending { it.createdAt }
            MaterialSortOption.NAME -> filtered.sortedBy { it.name.lowercase() }
            MaterialSortOption.CAS -> filtered.sortedBy { it.casNumber.ifBlank { "zzzz" } }
            MaterialSortOption.MOLAR_MASS -> filtered.sortedByDescending { it.molarMass }
            MaterialSortOption.QUANTITY -> filtered.sortedByDescending { it.quantity.toDoubleOrNull() ?: 0.0 }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun onSortOptionSelected(option: MaterialSortOption) {
        _sortOption.value = option
    }

    fun resetFetchState() {
        _fetchState.value = PubChemFetchState.Idle
    }

    fun fetchByCasNumber(casNumber: String) {
        val trimmed = casNumber.trim()
        if (trimmed.isBlank()) {
            _fetchState.value = PubChemFetchState.Error("Please enter a CAS number first")
            viewModelScope.launch {
                _userMessage.emit("Please enter a CAS number first")
            }
            return
        }

        viewModelScope.launch {
            _fetchState.value = PubChemFetchState.Loading
            try {
                repository.fetchFromPubChem(trimmed)
                    .onSuccess { prop ->
                        val title = (prop.title?.takeIf { it.isNotBlank() } ?: prop.iupacName).orEmpty().trim()
                        val molarMass = prop.parseMolarMass()
                        val smiles = prop.bestSmiles()

                        if (title.isBlank() && molarMass <= 0.0 && smiles.isBlank()) {
                            _fetchState.value = PubChemFetchState.Error(FALLBACK_ERROR_MESSAGE)
                            _userMessage.emit(FALLBACK_ERROR_MESSAGE)
                        } else {
                            _fetchState.value = PubChemFetchState.Success(
                                title = title,
                                molarMass = molarMass,
                                smiles = smiles
                            )
                            val label = title.ifBlank { trimmed }
                            _userMessage.emit("Auto-filled details for $label")
                        }
                    }
                    .onFailure {
                        _fetchState.value = PubChemFetchState.Error(FALLBACK_ERROR_MESSAGE)
                        _userMessage.emit(FALLBACK_ERROR_MESSAGE)
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _fetchState.value = PubChemFetchState.Error(FALLBACK_ERROR_MESSAGE)
                _userMessage.emit(FALLBACK_ERROR_MESSAGE)
            }
        }
    }

    fun saveMaterial(material: ChemicalMaterial) {
        viewModelScope.launch {
            repository.saveMaterial(material)
            _userMessage.emit("Saved: ${material.name}")
        }
    }

    fun deleteMaterial(material: ChemicalMaterial) {
        viewModelScope.launch {
            repository.deleteMaterial(material)
            _userMessage.emit("Deleted: ${material.name}")
        }
    }
}
