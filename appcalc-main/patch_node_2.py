import re

with open("app/src/main/java/com/example/data/workflow/WorkflowNode.kt", "r") as f:
    content = f.read()

# Replace the end of WorkflowNode class
pattern = r"    @SerializedName\(\"timestamp\"\)\n    val timestamp: Long = System.currentTimeMillis\(\)\n\)"
replacement = """    @SerializedName("timestamp")
    val timestamp: Long = System.currentTimeMillis(),
    @SerializedName("fixed_factors")
    val fixedFactors: String? = null,
    @SerializedName("variable_factors")
    val variableFactors: String? = null,
    @SerializedName("test_result")
    val testResult: String? = null
)"""

content = re.sub(pattern, replacement, content)

with open("app/src/main/java/com/example/data/workflow/WorkflowNode.kt", "w") as f:
    f.write(content)
