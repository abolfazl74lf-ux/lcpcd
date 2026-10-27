package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.workflow.WorkflowNode

@Entity(tableName = "mind_map_workflows")
data class MindMapWorkflowEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val rootNodeId: String?,
    val nodes: Map<String, WorkflowNode>,
    val updatedAt: Long = System.currentTimeMillis()
)
