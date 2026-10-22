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
    val quantity: String = "",
    val unit: String = "g",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    fun formattedStock(): String {
        val q = quantity.trim()
        if (q.isEmpty()) return ""
        val num = q.toDoubleOrNull()
        val cleanQ = if (num != null && num == num.toLong().toDouble()) {
            num.toLong().toString()
        } else {
            q
        }
        return if (unit.isNotBlank()) "$cleanQ ${unit.trim()}" else cleanQ
    }
}

typealias ChemicalItem = ChemicalMaterial
