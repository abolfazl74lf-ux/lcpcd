package com.example.ui.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

val LocalDashboardViewModel = staticCompositionLocalOf<DashboardViewModel> { 
    error("No DashboardViewModel provided") 
}

class DashboardViewModel(application: Application) : AndroidViewModel(application) {
    private val favoritesManager = FavoritesManager(application)

    val favorites: StateFlow<Set<String>> = favoritesManager.favoritesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptySet()
        )

    fun toggleFavorite(route: String) {
        viewModelScope.launch {
            favoritesManager.toggleFavorite(route)
        }
    }
}
