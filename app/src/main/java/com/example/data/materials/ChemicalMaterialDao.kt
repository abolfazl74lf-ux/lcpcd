package com.example.data.materials

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ChemicalMaterialDao {

    @Query("SELECT * FROM chemical_materials ORDER BY createdAt DESC")
    fun getAllMaterials(): Flow<List<ChemicalMaterial>>

    @Query("SELECT * FROM chemical_materials WHERE id = :id")
    suspend fun getMaterialById(id: Long): ChemicalMaterial?

    @Query("SELECT * FROM chemical_materials WHERE casNumber = :casNumber LIMIT 1")
    suspend fun getMaterialByCas(casNumber: String): ChemicalMaterial?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMaterial(material: ChemicalMaterial): Long

    @Update
    suspend fun updateMaterial(material: ChemicalMaterial)

    @Delete
    suspend fun deleteMaterial(material: ChemicalMaterial)

    @Query("DELETE FROM chemical_materials WHERE id = :id")
    suspend fun deleteMaterialById(id: Long)
}
