cat << 'INNER_EOF' > app/src/main/java/com/example/data/db/MindMapWorkflowEntity.kt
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
INNER_EOF

cat << 'INNER_EOF' > app/src/main/java/com/example/data/db/WorkflowNodeTypeConverters.kt
package com.example.data.db

import androidx.room.TypeConverter
import com.example.data.workflow.WorkflowNode
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class WorkflowNodeTypeConverters {
    private val gson = Gson()

    @TypeConverter
    fun fromNodeMap(map: Map<String, WorkflowNode>?): String {
        if (map == null) return "{}"
        return gson.toJson(map)
    }

    @TypeConverter
    fun toNodeMap(json: String?): Map<String, WorkflowNode> {
        if (json.isNullOrBlank()) return emptyMap()
        val type = object : TypeToken<Map<String, WorkflowNode>>() {}.type
        return try {
            gson.fromJson(json, type) ?: emptyMap()
        } catch (e: Exception) {
            emptyMap()
        }
    }
}
INNER_EOF

cat << 'INNER_EOF' > app/src/main/java/com/example/data/db/MindMapWorkflowDao.kt
package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MindMapWorkflowDao {
    @Query("SELECT * FROM mind_map_workflows ORDER BY updatedAt DESC")
    fun getAllWorkflows(): Flow<List<MindMapWorkflowEntity>>

    @Query("SELECT * FROM mind_map_workflows WHERE id = :id LIMIT 1")
    suspend fun getWorkflowById(id: String): MindMapWorkflowEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveWorkflow(workflow: MindMapWorkflowEntity)

    @Query("DELETE FROM mind_map_workflows WHERE id = :id")
    suspend fun deleteWorkflow(id: String)
}
INNER_EOF

cat << 'INNER_EOF' > app/src/main/java/com/example/data/db/MindMapWorkflowRepository.kt
package com.example.data.db

import kotlinx.coroutines.flow.Flow

class MindMapWorkflowRepository(private val dao: MindMapWorkflowDao) {
    fun getAllWorkflows(): Flow<List<MindMapWorkflowEntity>> = dao.getAllWorkflows()
    suspend fun getWorkflowById(id: String) = dao.getWorkflowById(id)
    suspend fun saveWorkflow(workflow: MindMapWorkflowEntity) = dao.saveWorkflow(workflow)
    suspend fun deleteWorkflow(id: String) = dao.deleteWorkflow(id)
}
INNER_EOF

cat << 'INNER_EOF' > app/src/main/java/com/example/data/workflow/WorkflowTemplates.kt
package com.example.data.workflow

object WorkflowTemplates {
    val hydrogelTemplateId = "template_hydrogel_01"
    
    fun getHydrogelTemplate(): Pair<String?, Map<String, WorkflowNode>> {
        val root = WorkflowNode(
            id = "node_root",
            title = "Base Formulation Setup (Chitosan + PVA)",
            description = "Prepare baseline hydrogel solution with 2% Chitosan and 5% PVA.",
            status = NodeStatus.COMPLETED,
            depthLevel = 0,
            childIds = listOf("node_branch1", "node_branch2")
        )

        val branch1 = WorkflowNode(
            id = "node_branch1",
            parentId = "node_root",
            title = "Mechanical Strength & Swelling Test",
            branchCondition = "Ratio 1:1",
            description = "Test physical properties under various pH conditions.",
            status = NodeStatus.IN_PROGRESS,
            depthLevel = 1,
            childIds = listOf("node_ph5", "node_ph7", "node_ph9")
        )

        val branch2 = WorkflowNode(
            id = "node_branch2",
            parentId = "node_root",
            title = "High Viscosity & Degradation Test",
            branchCondition = "Ratio 2:1",
            description = "Evaluate degradation over 7 days in PBS.",
            status = NodeStatus.PENDING,
            depthLevel = 1,
            childIds = emptyList()
        )

        val ph5 = WorkflowNode(
            id = "node_ph5",
            parentId = "node_branch1",
            title = "Swelling at pH 5.4",
            branchCondition = "Acidic",
            description = "Simulate tumor microenvironment.",
            status = NodeStatus.PENDING,
            depthLevel = 2,
            childIds = emptyList()
        )

        val ph7 = WorkflowNode(
            id = "node_ph7",
            parentId = "node_branch1",
            title = "Swelling at pH 7.4",
            branchCondition = "Neutral",
            description = "Simulate physiological conditions.",
            status = NodeStatus.PENDING,
            depthLevel = 2,
            childIds = emptyList()
        )

        val ph9 = WorkflowNode(
            id = "node_ph9",
            parentId = "node_branch1",
            title = "Swelling at pH 9.0",
            branchCondition = "Basic",
            description = "Basic medium control.",
            status = NodeStatus.PENDING,
            depthLevel = 2,
            childIds = emptyList()
        )

        val nodesMap = mapOf(
            root.id to root,
            branch1.id to branch1,
            branch2.id to branch2,
            ph5.id to ph5,
            ph7.id to ph7,
            ph9.id to ph9
        )
        return root.id to nodesMap
    }
}
INNER_EOF
