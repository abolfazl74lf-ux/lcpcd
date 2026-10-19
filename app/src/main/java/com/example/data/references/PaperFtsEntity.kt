package com.example.data.references

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.PrimaryKey

/**
 * Full-Text Search virtual table entity using FTS4.
 * Stores extracted full-text content mapped to [PaperEntity.id] for deep text search.
 */
@Entity(tableName = "papers_fts")
@Fts4
data class PaperFtsEntity(
    @PrimaryKey
    @ColumnInfo(name = "rowid")
    val rowid: Int = 0,
    val paperId: Int,
    val fullTextContent: String
)
