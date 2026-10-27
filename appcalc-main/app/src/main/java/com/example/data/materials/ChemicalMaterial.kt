package com.example.data.materials

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chemical_materials")
data class ChemicalMaterial(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val manufacturer: String = "",
    val molarMass: Double = 0.0,
    val casNumber: String = "",
    val structureSmiles: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
