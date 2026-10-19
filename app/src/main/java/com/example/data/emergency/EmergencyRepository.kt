package com.example.data.emergency

import android.content.Context
import com.example.R
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class EmergencyRepository(private val context: Context) {

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()
        
    private val adapter = moshi.adapter(EmergencyDatabase::class.java)

    private var databaseCache: EmergencyDatabase? = null

    suspend fun loadEmergencyData(): EmergencyDatabase = withContext(Dispatchers.IO) {
        databaseCache?.let { return@withContext it }

        try {
            val jsonString = context.resources.openRawResource(R.raw.emergency_data)
                .bufferedReader()
                .use { it.readText() }
            
            val db = adapter.fromJson(jsonString) 
                ?: EmergencyDatabase(emptyList(), emptyList())
            
            databaseCache = db
            db
        } catch (e: Exception) {
            e.printStackTrace()
            EmergencyDatabase(emptyList(), emptyList())
        }
    }

    suspend fun getCategories(): List<EmergencyCategory> {
        return loadEmergencyData().categories
    }

    suspend fun getItemsByCategory(categoryId: String): List<EmergencyItem> {
        return loadEmergencyData().items.filter { it.categoryId == categoryId }
    }

    suspend fun searchItems(query: String): List<EmergencyItem> {
        if (query.isBlank()) return emptyList()
        val q = query.lowercase()
        return loadEmergencyData().items.filter {
            it.title.lowercase().contains(q) || 
            it.subtitle.lowercase().contains(q) ||
            it.targetArea.lowercase().contains(q)
        }
    }
}
