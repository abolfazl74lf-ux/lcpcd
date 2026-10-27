package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chemical_safety_info")
data class ChemicalSafetyInfo(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val casNumber: String,
    val formula: String,
    val ghsPictogramCodes: List<String>,
    val hazards: String,
    val firstAid: String
)
