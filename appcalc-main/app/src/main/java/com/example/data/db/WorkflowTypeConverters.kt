package com.example.data.db

import androidx.room.TypeConverter
import com.example.data.workflow.WorkflowNode
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class WorkflowTypeConverters {
    private val gson = Gson()

    @TypeConverter
    fun fromWorkflowNode(node: WorkflowNode): String {
        return gson.toJson(node)
    }

    @TypeConverter
    fun toWorkflowNode(json: String): WorkflowNode {
        val type = object : TypeToken<WorkflowNode>() {}.type
        return gson.fromJson(json, type)
    }
}
