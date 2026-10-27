package com.example.ui.databases

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.databases.ChemicalDatabaseItem
import com.example.data.databases.DatabaseCategory
import com.example.data.databases.DatabaseRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ChemicalDatabasesViewModel : ViewModel() {
    private val repository = DatabaseRepository()

    private val _uiState = MutableStateFlow(ChemicalDatabasesUiState())
    val uiState: StateFlow<ChemicalDatabasesUiState> = _uiState.asStateFlow()

    init {
        search("", null)
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        search(query, _uiState.value.selectedCategory)
    }

    fun onCategorySelected(category: DatabaseCategory?) {
        _uiState.update { it.copy(selectedCategory = category) }
        search(_uiState.value.searchQuery, category)
    }

    private fun search(query: String, category: DatabaseCategory?) {
        viewModelScope.launch {
            val results = repository.searchDatabases(query, category)
            _uiState.update { it.copy(databases = results) }
        }
    }
}

data class ChemicalDatabasesUiState(
    val searchQuery: String = "",
    val selectedCategory: DatabaseCategory? = null,
    val databases: List<ChemicalDatabaseItem> = emptyList()
)
