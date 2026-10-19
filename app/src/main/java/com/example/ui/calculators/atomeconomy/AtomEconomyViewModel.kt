package com.example.ui.calculators.atomeconomy

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class AtomEconomyViewModel : ViewModel() {
    val desiredProductMass = MutableStateFlow("")
    val totalReactantsMass = MutableStateFlow("")

    val result: StateFlow<String> = combine(
        desiredProductMass, totalReactantsMass
    ) { desiredStr, totalStr ->
        val desired = desiredStr.toDoubleOrNull() ?: return@combine ""
        val total = totalStr.toDoubleOrNull() ?: return@combine ""
        
        if (total <= 0.0) return@combine "Total reactants mass must be > 0"
        if (desired < 0.0) return@combine "Invalid input"
        if (desired > total) return@combine "Desired product cannot exceed total reactants"

        val economy = (desired / total) * 100.0
        String.format("%.2f %%", economy)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")
}
