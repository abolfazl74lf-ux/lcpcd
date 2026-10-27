package com.example.ui.materials

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.db.DatabaseProvider
import com.example.data.materials.ChemicalMaterial
import com.example.data.materials.MaterialsRepository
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

    private val _fetchState = MutableStateFlow<PubChemFetchState>(PubChemFetchState.Idle)
    val fetchState: StateFlow<PubChemFetchState> = _fetchState.asStateFlow()

    private val _userMessage = MutableSharedFlow<String>()
    val userMessage: SharedFlow<String> = _userMessage.asSharedFlow()

    val materials: StateFlow<List<ChemicalMaterial>> = repository.materials
        .combine(_searchQuery) { list, query ->
            if (query.isBlank()) {
                list
            } else {
                val q = query.trim().lowercase()
                list.filter {
                    it.name.lowercase().contains(q) ||
                    it.casNumber.lowercase().contains(q) ||
                    it.manufacturer.lowercase().contains(q)
                }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun resetFetchState() {
        _fetchState.value = PubChemFetchState.Idle
    }

    fun fetchByCasNumber(casNumber: String) {
        val trimmed = casNumber.trim()
        if (trimmed.isBlank()) {
            _fetchState.value = PubChemFetchState.Error("Please enter a CAS number first")
            return
        }

        viewModelScope.launch {
            _fetchState.value = PubChemFetchState.Loading
            repository.fetchFromPubChem(trimmed)
                .onSuccess { prop ->
                    val title = prop.title ?: prop.iupacName ?: ""
                    val molarMass = prop.parseMolarMass()
                    val smiles = prop.bestSmiles()
                    _fetchState.value = PubChemFetchState.Success(
                        title = title,
                        molarMass = molarMass,
                        smiles = smiles
                    )
                    _userMessage.emit("Auto-filled details for $title")
                }
                .onFailure { error ->
                    val msg = error.localizedMessage ?: "Failed to find compound for CAS: $trimmed"
                    _fetchState.value = PubChemFetchState.Error(msg)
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
