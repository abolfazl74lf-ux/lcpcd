package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "workflow_stages")
data class WorkflowStage(
    @PrimaryKey val id: String,
    val title: String,
    val status: String, // PENDING, IN_PROGRESS, DONE
    val notes: String,
    val orderIndex: Int
)
