package com.example.data.references

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.PrimaryKey

/**
 * Page-level Full-Text Search virtual table entity using FTS4.
 * Enables granular, multi-snippet searching by indexing individual PDF pages
 * mapped back to [PaperEntity.id] and [pageNumber].
 */
@Entity(tableName = "pages_fts")
@Fts4
data class PageFtsEntity(
    @PrimaryKey
    @ColumnInfo(name = "rowid")
    val rowid: Int = 0,
    val paperId: Int,
    val pageNumber: Int,
    val pageText: String
)
