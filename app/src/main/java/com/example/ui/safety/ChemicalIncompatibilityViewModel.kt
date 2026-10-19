package com.example.ui.safety

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.UUID

enum class HazardType(val displayName: String) {
    TOXIC_GAS("Toxic Gas"),
    EXPLOSION("Explosion"),
    FIRE("Fire"),
    HEAT_GENERATION("Heat Generation"),
    CORROSIVE_FUMES("Corrosive Fumes")
}

data class IncompatibilityRecord(
    val id: String = UUID.randomUUID().toString(),
    val chemicalName: String,
    val incompatibleWith: List<String>,
    val hazardType: HazardType,
    val description: String
)

class ChemicalIncompatibilityViewModel : ViewModel() {
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

        private val allRecords = listOf(
        IncompatibilityRecord(
            chemicalName = "Bleach (Sodium Hypochlorite)",
            incompatibleWith = listOf("Ammonia", "Acids", "Organic Amines"),
            hazardType = HazardType.TOXIC_GAS,
            description = "Mixing with ammonia produces toxic chloramine gas. Mixing with acids produces toxic chlorine gas."
        ),
        IncompatibilityRecord(
            chemicalName = "Nitric Acid",
            incompatibleWith = listOf("Organics", "Flammables", "Acetic Acid", "Cyanides"),
            hazardType = HazardType.EXPLOSION,
            description = "A powerful oxidizer that can cause fire or violent explosions when mixed with organic or flammable materials."
        ),
        IncompatibilityRecord(
            chemicalName = "Alkali Metals (Sodium, Potassium)",
            incompatibleWith = listOf("Water", "Alcohols", "Acids"),
            hazardType = HazardType.FIRE,
            description = "Reacts violently with water to generate flammable hydrogen gas and excessive heat, often resulting in ignition or explosion."
        ),
        IncompatibilityRecord(
            chemicalName = "Acetic Acid",
            incompatibleWith = listOf("Chromic Acid", "Nitric Acid", "Perchloric Acid", "Permanganates"),
            hazardType = HazardType.FIRE,
            description = "Can cause fire or explosion when mixed with strong oxidizing agents."
        ),
        IncompatibilityRecord(
            chemicalName = "Cyanides",
            incompatibleWith = listOf("Acids"),
            hazardType = HazardType.TOXIC_GAS,
            description = "Reacts rapidly with all acids to evolve highly toxic, lethal hydrogen cyanide (HCN) gas."
        ),
        IncompatibilityRecord(
            chemicalName = "Acetone",
            incompatibleWith = listOf("Concentrated Sulfuric Acid", "Nitric Acid", "Hydrogen Peroxide"),
            hazardType = HazardType.EXPLOSION,
            description = "Forms explosive peroxides or undergoes violent exothermic reactions when mixed with strong oxidizers and acids."
        ),
        IncompatibilityRecord(
            chemicalName = "Hydrogen Peroxide (Concentrated)",
            incompatibleWith = listOf("Transition Metals (Fe, Cu, Cr)", "Most Organics", "Flammables"),
            hazardType = HazardType.EXPLOSION,
            description = "Violent, catalytic decomposition can occur producing oxygen gas, leading to rapid overpressurization and explosions."
        ),
        IncompatibilityRecord(
            chemicalName = "Sulfides",
            incompatibleWith = listOf("Acids"),
            hazardType = HazardType.TOXIC_GAS,
            description = "Mixing with acids releases highly toxic, foul-smelling hydrogen sulfide (H2S) gas."
        ),
        IncompatibilityRecord(
            chemicalName = "Azides",
            incompatibleWith = listOf("Acids", "Heavy Metals (Copper, Lead, Zinc)"),
            hazardType = HazardType.EXPLOSION,
            description = "Reacts with acids to form volatile and highly explosive hydrazoic acid. Reacts with heavy metals to form friction-sensitive explosive salts."
        ),
        IncompatibilityRecord(
            chemicalName = "Chlorates & Perchlorates",
            incompatibleWith = listOf("Organics", "Reducing Agents", "Sulfur", "Powdered Metals"),
            hazardType = HazardType.EXPLOSION,
            description = "Potent oxidizers that form highly unstable, explosive mixtures with combustible materials."
        ),
        IncompatibilityRecord(
            chemicalName = "Potassium Permanganate",
            incompatibleWith = listOf("Glycerol", "Ethylene Glycol", "Benzaldehyde", "Sulfuric Acid"),
            hazardType = HazardType.FIRE,
            description = "Spontaneous ignition or explosion occurs shortly after mixing with glycerol or other easily oxidizable organics."
        ),
        IncompatibilityRecord(
            chemicalName = "Sodium Hydroxide (Lye)",
            incompatibleWith = listOf("Aluminum", "Zinc", "Magnesium", "Acids"),
            hazardType = HazardType.HEAT_GENERATION,
            description = "Reacts exothermically with acids. Reacts with amphoteric metals to generate highly flammable hydrogen gas."
        ),
        IncompatibilityRecord(
            chemicalName = "Ammonium Nitrate",
            incompatibleWith = listOf("Heavy Metals", "Acids", "Flammable Liquids", "Organic Materials"),
            hazardType = HazardType.EXPLOSION,
            description = "A strong oxidizer that can detonate when contaminated with organics, metals, or confined and heated."
        ),
        IncompatibilityRecord(
            chemicalName = "Mercury",
            incompatibleWith = listOf("Ammonia", "Nitric Acid + Ethanol"),
            hazardType = HazardType.EXPLOSION,
            description = "Mixing with ammonia can form shock-sensitive, explosive compounds (e.g., Millon's base derivatives)."
        ),
        IncompatibilityRecord(
            chemicalName = "Silver Nitrate",
            incompatibleWith = listOf("Ethanol (and other alcohols)", "Ammonia"),
            hazardType = HazardType.EXPLOSION,
            description = "Mixing with ethanol and nitric acid forms silver fulminate, a highly sensitive primary explosive. Mixing with ammonia forms explosive fulminating silver."
        ),
        IncompatibilityRecord(
            chemicalName = "Calcium Hypochlorite",
            incompatibleWith = listOf("Phenol", "Glycerol", "Amines", "Acids"),
            hazardType = HazardType.FIRE,
            description = "Violent exothermic reaction often resulting in spontaneous ignition when mixed with various organic compounds."
        ),
        IncompatibilityRecord(
            chemicalName = "Sulfuric Acid",
            incompatibleWith = listOf("Chlorates", "Perchlorates", "Permanganates", "Water (if added improperly)"),
            hazardType = HazardType.EXPLOSION,
            description = "Reacts with chlorates/permanganates to form highly unstable and explosive chlorine dioxide or manganese heptoxide."
        ),
        IncompatibilityRecord(
            chemicalName = "Hydrofluoric Acid (HF)",
            incompatibleWith = listOf("Glass", "Ceramics", "Ammonia", "Silica"),
            hazardType = HazardType.CORROSIVE_FUMES,
            description = "Dissolves glass and silica, releasing toxic silicon tetrafluoride gas. Penetrates tissue deeply causing severe, delayed burns."
        ),
        IncompatibilityRecord(
            chemicalName = "Phosphorus (White)",
            incompatibleWith = listOf("Air", "Oxygen", "Halogens", "Oxidizing Agents"),
            hazardType = HazardType.FIRE,
            description = "Pyrophoric material that ignites spontaneously when exposed to air, producing highly toxic phosphorus pentoxide fumes."
        ),
        IncompatibilityRecord(
            chemicalName = "Chloroform",
            incompatibleWith = listOf("Acetone + Base", "Alkali Metals", "Aluminum"),
            hazardType = HazardType.EXPLOSION,
            description = "Reacts highly exothermically with acetone in the presence of base. Can form highly toxic phosgene gas upon prolonged exposure to light and oxygen."
        ),
        IncompatibilityRecord(
            chemicalName = "Dimethyl Sulfoxide (DMSO)",
            incompatibleWith = listOf("Acid Chlorides", "Strong Oxidizers", "Silver Fluoride"),
            hazardType = HazardType.EXPLOSION,
            description = "Can undergo violent or explosive reactions when mixed with acid chlorides, cyanuric chloride, or strong oxidizers."
        ),
        IncompatibilityRecord(
            chemicalName = "Formaldehyde",
            incompatibleWith = listOf("Hydrogen Chloride", "Phenol", "Strong Oxidizers"),
            hazardType = HazardType.TOXIC_GAS,
            description = "Mixing with hydrogen chloride yields bis(chloromethyl)ether, an extremely potent human carcinogen."
        ),
        IncompatibilityRecord(
            chemicalName = "Aniline",
            incompatibleWith = listOf("Nitric Acid", "Hydrogen Peroxide", "Strong Oxidizers"),
            hazardType = HazardType.FIRE,
            description = "Spontaneous ignition occurs when combined with strong oxidizers like nitric acid or hydrogen peroxide."
        ),
        IncompatibilityRecord(
            chemicalName = "Glycerol",
            incompatibleWith = listOf("Potassium Permanganate", "Chromium Trioxide", "Calcium Hypochlorite"),
            hazardType = HazardType.FIRE,
            description = "Highly exothermic oxidation causing spontaneous combustion when mixed with strong solid oxidants."
        ),
        IncompatibilityRecord(
            chemicalName = "Diethyl Ether",
            incompatibleWith = listOf("Oxygen/Air", "Halogens", "Strong Oxidizers"),
            hazardType = HazardType.EXPLOSION,
            description = "Forms highly explosive, shock-sensitive peroxides upon prolonged exposure to air and light. Reacts violently with halogens."
        ),
        IncompatibilityRecord(
            chemicalName = "Chromic Acid",
            incompatibleWith = listOf("Acetic Acid", "Alcohols", "Camphor", "Glycerol", "Flammables"),
            hazardType = HazardType.FIRE,
            description = "A powerful oxidizer that can ignite organic and flammable liquids/solids on contact."
        ),
        IncompatibilityRecord(
            chemicalName = "Hydrazine",
            incompatibleWith = listOf("Hydrogen Peroxide", "Nitric Acid", "Oxidizing Agents"),
            hazardType = HazardType.EXPLOSION,
            description = "Hypergolic fuel that ignites spontaneously and explosively upon contact with oxidizers."
        ),
        IncompatibilityRecord(
            chemicalName = "Sodium Borohydride",
            incompatibleWith = listOf("Water (if not highly alkaline)", "Acids", "Oxidizers", "Metal Salts"),
            hazardType = HazardType.FIRE,
            description = "Reacts vigorously with acids and water to release massive amounts of highly flammable hydrogen gas."
        ),
        IncompatibilityRecord(
            chemicalName = "Nitrites",
            incompatibleWith = listOf("Amines", "Ammonium Salts", "Cyanides"),
            hazardType = HazardType.EXPLOSION,
            description = "Reacts with secondary amines to form carcinogenic nitrosamines. Can explode when mixed with cyanides or heated with ammonium salts."
        ),
        IncompatibilityRecord(
            chemicalName = "Phosphorus Pentoxide",
            incompatibleWith = listOf("Water", "Alcohols", "Organic compounds"),
            hazardType = HazardType.HEAT_GENERATION,
            description = "Reacts violently and highly exothermically with water and organic compounds, capable of igniting combustible materials."
        ),
        IncompatibilityRecord(
            chemicalName = "Isocyanates",
            incompatibleWith = listOf("Water", "Alcohols", "Amines", "Acids"),
            hazardType = HazardType.TOXIC_GAS,
            description = "Reacts readily with water to release carbon dioxide gas, potentially leading to container rupture and dispersal of toxic material."
        ),
        IncompatibilityRecord(
            chemicalName = "Carbon Tetrachloride",
            incompatibleWith = listOf("Alkali Metals", "Aluminum Powder", "Barium", "Magnesium"),
            hazardType = HazardType.EXPLOSION,
            description = "Can detonate violently upon impact or heating when mixed with reactive metals or metallic powders."
        )
    ).sortedBy { it.chemicalName }


    val filteredRecords: StateFlow<List<IncompatibilityRecord>> = _searchQuery
        .map { query ->
            if (query.isBlank()) {
                allRecords
            } else {
                val lowerQuery = query.lowercase()
                allRecords.filter { record ->
                    record.chemicalName.lowercase().contains(lowerQuery) ||
                    record.incompatibleWith.any { it.lowercase().contains(lowerQuery) }
                }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = allRecords
        )

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }
}
