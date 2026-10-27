package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "color_measurements")
data class ColorMeasurementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sampleName: String,
    val hex: String,
    val red: Int,
    val green: Int,
    val blue: Int,
    val hue: Float,
    val saturation: Float,
    val value: Float,
    val cyan: Int,
    val magenta: Int,
    val yellow: Int,
    val black: Int,
    val cielabL: Double,
    val cielabA: Double,
    val cielabB: Double,
    val timestamp: Long,
    val imagePath: String? = null
)
