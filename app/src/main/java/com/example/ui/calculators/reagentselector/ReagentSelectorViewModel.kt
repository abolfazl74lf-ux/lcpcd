package com.example.ui.calculators.reagentselector

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.reagents.ChemicalReagent
import com.example.data.reagents.ReagentCategory
import com.example.data.reagents.ReagentRepository
import com.example.data.reagents.SyntheticTransformation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ReagentSelectorViewModel : ViewModel() {
    val repository = ReagentRepository()

    private val _uiState = MutableStateFlow(ReagentSelectorUiState())
    val uiState: StateFlow<ReagentSelectorUiState> = _uiState.asStateFlow()

    init {
        searchReagents()
        searchTransformations()
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        searchReagents()
        searchTransformations()
    }

    fun onCategorySelected(category: ReagentCategory?) {
        _uiState.update { it.copy(selectedCategory = category) }
        searchReagents()
    }
    
    fun onTabSelected(index: Int) {
        _uiState.update { it.copy(selectedTabIndex = index) }
    }

    private fun searchReagents() {
        viewModelScope.launch {
            val results = repository.searchReagents(_uiState.value.searchQuery, _uiState.value.selectedCategory)
            _uiState.update { it.copy(reagents = results) }
        }
    }
    
    private fun searchTransformations() {
        viewModelScope.launch {
            val results = repository.searchTransformations(_uiState.value.searchQuery)
            _uiState.update { it.copy(transformations = results) }
        }
    }
}

data class ReagentSelectorUiState(
    val searchQuery: String = "",
    val selectedCategory: ReagentCategory? = null,
    val selectedTabIndex: Int = 0,
    val reagents: List<ChemicalReagent> = emptyList(),
    val transformations: List<SyntheticTransformation> = emptyList()
)
