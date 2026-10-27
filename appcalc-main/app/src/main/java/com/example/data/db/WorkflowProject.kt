package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.workflow.WorkflowNode

@Entity(tableName = "workflow_projects")
data class WorkflowProject(
    @PrimaryKey
    val id: String,
    val title: String,
    val description: String,
    val createdAt: Long,
    val updatedAt: Long,
    val rootNode: WorkflowNode
)
