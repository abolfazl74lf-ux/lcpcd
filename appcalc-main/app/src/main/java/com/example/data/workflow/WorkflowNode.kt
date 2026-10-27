package com.example.data.workflow

import androidx.compose.ui.graphics.Color
import com.google.gson.annotations.SerializedName
import java.util.UUID

enum class NodeStatus(val label: String, val colorToken: Long) {
    @SerializedName("PENDING")
    PENDING("Pending", 0xFF9E9E9E), // Grey
    @SerializedName("IN_PROGRESS")
    IN_PROGRESS("In Progress", 0xFF2196F3), // Blue
    @SerializedName("RUNNING")
    RUNNING("In Progress", 0xFF2196F3), // Synonym for IN_PROGRESS
    @SerializedName("COMPLETED")
    COMPLETED("Success", 0xFF4CAF50), // Green
    @SerializedName("FAILED")
    FAILED("Failed", 0xFFE91E63), // Red/Pink
    @SerializedName("SKIPPED")
    SKIPPED("Skipped", 0xFFFF9800); // Orange

    val colorHex: Long
        get() = colorToken

    val color: Color
        get() = Color(colorToken)
}

data class WorkflowNode(
    @SerializedName("id")
    val id: String = UUID.randomUUID().toString(),
    @SerializedName("title")
    val title: String,
    @SerializedName("description")
    val description: String = "",
    @SerializedName("branch_condition")
    val branchCondition: String? = null,
    @SerializedName("status")
    val status: NodeStatus = NodeStatus.PENDING,
    @SerializedName("result_summary")
    val resultSummary: String? = null,
    @SerializedName("fixed_factors")
    val fixedFactors: String? = null,
    @SerializedName("variable_factors")
    val variableFactors: String? = null,
    @SerializedName("test_result")
    val testResult: String? = null,
    @SerializedName("children")
    val children: List<WorkflowNode> = emptyList(),
    @SerializedName("timestamp")
    val timestamp: Long = System.currentTimeMillis()
) {
    val condition: String?
        get() = branchCondition

    constructor(
        id: String = UUID.randomUUID().toString(),
        title: String,
        description: String? = null,
        condition: String? = null,
        status: NodeStatus = NodeStatus.PENDING,
        children: List<WorkflowNode> = emptyList()
    ) : this(
        id = id,
        title = title,
        description = description ?: "",
        branchCondition = condition,
        status = status,
        resultSummary = null,
        fixedFactors = null,
        variableFactors = null,
        testResult = null,
        children = children,
        timestamp = System.currentTimeMillis()
    )
}

val WorkflowNode.isLeaf: Boolean
    get() = children.isEmpty()

val WorkflowNode.hasChildren: Boolean
    get() = children.isNotEmpty()
