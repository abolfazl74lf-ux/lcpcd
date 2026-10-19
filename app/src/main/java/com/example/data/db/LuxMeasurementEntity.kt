package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "lux_measurements")
data class LuxMeasurementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val lux: Float,
    val category: String,
    val footCandle: Float,
    val exposureValue: Float,
    val timestamp: Long
)
