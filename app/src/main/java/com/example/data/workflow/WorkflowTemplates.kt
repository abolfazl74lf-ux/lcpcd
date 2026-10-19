package com.example.data.workflow

import java.util.UUID

object WorkflowTemplates {

    val hydrogelTemplateId = "template_hydrogel_1"

    fun getHydrogelTemplate(): Pair<String, Map<String, WorkflowNode>> {
        val root = WorkflowNode(
            id = hydrogelTemplateId,
            title = "Hydrogel Synthesis",
            description = "Optimization of cross-linking density",
            status = NodeStatus.PENDING,
            children = listOf(
                WorkflowNode(
                    title = "Pre-polymer prep",
                    status = NodeStatus.PENDING,
                    fixedFactors = "Monomer A: 10g",
                    variableFactors = "Crosslinker B",
                    children = listOf(
                        WorkflowNode(
                            title = "High Crosslinker (5%)",
                            branchCondition = "If high mechanical strength needed",
                            status = NodeStatus.PENDING,
                            children = listOf()
                        ),
                        WorkflowNode(
                            title = "Low Crosslinker (1%)",
                            branchCondition = "If high swelling ratio needed",
                            status = NodeStatus.PENDING,
                            children = listOf()
                        )
                    )
                )
            )
        )
        val map = mutableMapOf<String, WorkflowNode>()
        fun flatten(node: WorkflowNode) {
            map[node.id] = node
            node.children.forEach { flatten(it) }
        }
        flatten(root)
        return root.id to map
    }
}
