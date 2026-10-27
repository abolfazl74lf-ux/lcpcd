import re

with open("app/src/main/java/com/example/data/workflow/WorkflowNode.kt", "r") as f:
    content = f.read()

replacement = """    @SerializedName("child_ids")
    val childIds: List<String> = emptyList(),
    @SerializedName("depth_level")
    val depthLevel: Int = 0,
    @SerializedName("timestamp")
    val timestamp: Long = System.currentTimeMillis(),
    @SerializedName("fixed_factors")
    val fixedFactors: String? = null,
    @SerializedName("variable_factors")
    val variableFactors: String? = null,
    @SerializedName("test_result")
    val testResult: String? = null
)"""

content = content.replace("""    @SerializedName("child_ids")
    val childIds: List<String> = emptyList(),
    @SerializedName("depth_level")
    val depthLevel: Int = 0,
    @SerializedName("timestamp")
    val timestamp: Long = System.currentTimeMillis()
)""", replacement)

with open("app/src/main/java/com/example/data/workflow/WorkflowNode.kt", "w") as f:
    f.write(content)
