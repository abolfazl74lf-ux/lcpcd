package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "offline_sds")
data class OfflineSdsEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val chemicalName: String,
    val casNumber: String,
    val molecularFormula: String,
    val sourceName: String,
    val localPdfPath: String,
    val fileSizeFormatted: String,
    val ghsSymbolsJson: String,
    val dateAddedTimestamp: Long,
    val customTags: String
)
