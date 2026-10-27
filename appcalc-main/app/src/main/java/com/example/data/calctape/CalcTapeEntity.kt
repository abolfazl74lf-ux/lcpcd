package com.example.data.calctape

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

/**
 * Room Entity specifically archiving Smart Lab Tape sessions.
 * Preserves the calculation title, creation timestamp, and structured steps.
 */
@Entity(tableName = "calc_tapes")
data class CalcTapeEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val timestamp: Long = System.currentTimeMillis(),
    val steps: List<CalculationStep> = emptyList()
)
