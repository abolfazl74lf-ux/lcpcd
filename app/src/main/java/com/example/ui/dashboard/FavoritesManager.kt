package com.example.ui.dashboard

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "favorites")

class FavoritesManager(private val context: Context) {
    companion object {
        val FAVORITES_KEY = stringSetPreferencesKey("favorite_routes")
    }

    val favoritesFlow: Flow<Set<String>> = context.dataStore.data
        .map { preferences ->
            val set = preferences[FAVORITES_KEY] ?: emptySet()
            if (set.contains("yield") || set.contains("limiting_reactant")) {
                (set - "yield" - "limiting_reactant") + "percent_yield"
            } else {
                set
            }
        }

    suspend fun toggleFavorite(route: String) {
        val canonicalRoute = when (route) {
            "yield", "limiting_reactant" -> "percent_yield"
            else -> route
        }
        context.dataStore.edit { preferences ->
            val currentFavorites = preferences[FAVORITES_KEY] ?: emptySet()
            val newFavorites = currentFavorites.toMutableSet()
            if (canonicalRoute == "percent_yield") {
                val isFav = newFavorites.contains("percent_yield") || newFavorites.contains("yield") || newFavorites.contains("limiting_reactant")
                if (isFav) {
                    newFavorites.remove("percent_yield")
                    newFavorites.remove("yield")
                    newFavorites.remove("limiting_reactant")
                } else {
                    newFavorites.add("percent_yield")
                }
            } else {
                if (newFavorites.contains(canonicalRoute)) {
                    newFavorites.remove(canonicalRoute)
                } else {
                    newFavorites.add(canonicalRoute)
                }
            }
            preferences[FAVORITES_KEY] = newFavorites
        }
    }
}
