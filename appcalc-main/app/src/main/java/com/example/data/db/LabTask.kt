package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "lab_tasks")
data class LabTask(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val text: String,
    val isCompleted: Boolean = false,
    val creationTimestamp: Long = System.currentTimeMillis()
)
