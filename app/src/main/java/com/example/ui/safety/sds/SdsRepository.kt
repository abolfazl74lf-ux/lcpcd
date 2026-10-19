package com.example.ui.safety.sds

import android.content.Context
import com.example.R
import com.example.data.db.ChemicalSafetyDao
import com.example.data.db.ChemicalSafetyInfo
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.InputStreamReader

class SdsRepository(
    private val safetyDao: ChemicalSafetyDao,
    private val context: Context
) {
    fun getAllChemicals(): Flow<List<ChemicalSafetyInfo>> {
        return safetyDao.getAllChemicals()
    }

    fun searchChemicals(query: String): Flow<List<ChemicalSafetyInfo>> {
        return safetyDao.searchChemicals(query)
    }

    suspend fun seedDatabaseIfEmpty() {
        withContext(Dispatchers.IO) {
            if (safetyDao.getCount() == 0) {
                try {
                    val inputStream = context.resources.openRawResource(R.raw.sds_seed)
                    val reader = InputStreamReader(inputStream)
                    val jsonString = reader.readText()
                    reader.close()
                    val type = object : TypeToken<List<ChemicalSafetyInfo>>() {}.type
                    val chemicals: List<ChemicalSafetyInfo> = Gson().fromJson(jsonString, type)
                    safetyDao.insertAll(chemicals)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }
}
