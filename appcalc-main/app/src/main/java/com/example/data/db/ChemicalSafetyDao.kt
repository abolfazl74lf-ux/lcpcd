package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ChemicalSafetyDao {
    @Query("SELECT * FROM chemical_safety_info ORDER BY name ASC")
    fun getAllChemicals(): Flow<List<ChemicalSafetyInfo>>

    @Query("SELECT * FROM chemical_safety_info WHERE name LIKE '%' || :query || '%' OR casNumber LIKE '%' || :query || '%' ORDER BY name ASC")
    fun searchChemicals(query: String): Flow<List<ChemicalSafetyInfo>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(chemicals: List<ChemicalSafetyInfo>)

    @Query("SELECT COUNT(*) FROM chemical_safety_info")
    suspend fun getCount(): Int
}
