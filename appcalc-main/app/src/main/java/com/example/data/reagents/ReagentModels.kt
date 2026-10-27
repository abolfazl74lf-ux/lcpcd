package com.example.data.reagents

enum class ReagentCategory {
    Reduction,
    Oxidation,
    CC_Coupling,
    Protection,
    Acylation,
    Halogenation,
    Substitution,
    Base,
    Radical_Initiator,
    Lewis_Acid,
    Hydroboration,
    Activation,
    Miscellaneous
}

data class Reagent(
    val name: String,
    val formula: String,
    val category: String,
    val description: String,
    val typicalReactions: List<String>,
    val labConditions: List<String>
)

data class ChemicalReagent(
    val id: String,
    val name: String,
    val formula: String,
    val commonName: String? = null,
    val activeSpecies: String,
    val primaryFunction: String,
    val reactionMechanism: String,
    val compatibleTargetGroups: List<String>,
    val unreactiveGroups: List<String>,
    val recommendedSolvents: List<String>,
    val keyAdvantages: String,
    val safetyHazards: List<String>,
    val category: ReagentCategory,
    val typicalReactions: List<String> = emptyList(),
    val labConditions: List<String> = emptyList()
)

data class TransformationReagentChoice(
    val reagentId: String,
    val recommendedConditions: String,
    val selectivityNotes: String,
    val isFirstChoice: Boolean
)

data class SyntheticTransformation(
    val id: String,
    val title: String,
    val description: String,
    val targetFunctionalGroup: String, // e.g., "Alcohol"
    val sourceFunctionalGroup: String, // e.g., "Ketone/Aldehyde"
    val recommendedReagents: List<TransformationReagentChoice>
)
