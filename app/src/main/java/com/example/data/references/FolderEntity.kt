package com.example.data.references

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entity representing a research folder/category in the Scientific Reference Center.
 */
@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String
)
