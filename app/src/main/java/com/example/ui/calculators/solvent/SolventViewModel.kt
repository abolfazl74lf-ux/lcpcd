package com.example.ui.calculators.solvent

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class Solvent(
    val name: String, 
    val polarityIndex: Double?, 
    val refractiveIndex: Double?, 
    val uvCutoff: Int?, 
    val boilingPoint: Int?, 
    val viscosity: Double?, 
    val waterSolubility: Double?
)

class SolventViewModel : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _solventA = MutableStateFlow<Solvent?>(null)
    val solventA: StateFlow<Solvent?> = _solventA.asStateFlow()

    private val _solventB = MutableStateFlow<Solvent?>(null)
    val solventB: StateFlow<Solvent?> = _solventB.asStateFlow()

    val solvents = solventList

    fun updateSearchQuery(query: String) {
        _searchQuery.update { query }
    }

    fun setSolventA(solvent: Solvent?) {
        _solventA.update { solvent }
    }

    fun setSolventB(solvent: Solvent?) {
        _solventB.update { solvent }
    }

    fun isMiscible(solvent1: Solvent?, solvent2: Solvent?): Boolean? {
        if (solvent1 == null || solvent2 == null) return null
        if (solvent1.name == solvent2.name) return true

        val pair1 = Pair(solvent1.name, solvent2.name)
        val pair2 = Pair(solvent2.name, solvent1.name)

        return !immisciblePairs.contains(pair1) && !immisciblePairs.contains(pair2)
    }

    companion object {
        val solventList = listOf(
            Solvent("Acetic Acid", 6.2, 1.372, 230, 118, 1.26, 100.0),
            Solvent("Acetone", 5.1, 1.359, 330, 56, 0.32, 100.0),
            Solvent("Acetonitrile", 5.8, 1.344, 190, 82, 0.37, 100.0),
            Solvent("Benzene", 2.7, 1.501, 280, 80, 0.65, 0.18),
            Solvent("n-Butanol", 4.0, 1.394, 254, 125, 0.73, 0.43),
            Solvent("Butyl Acetate", 3.9, 1.399, 215, 118, 2.98, 7.81),
            Solvent("Carbon Tetrachloride", 1.6, 1.466, 263, 77, 0.97, 0.08),
            Solvent("Chloroform", 4.1, 1.446, 245, 61, 0.57, 0.815),
            Solvent("Cyclohexane", 0.2, 1.426, 200, 81, 1.00, 0.01),
            Solvent("1,2-Dichloroethane", 3.5, 1.444, 225, 84, 0.79, 0.81),
            Solvent("Dichloromethane", 3.1, 1.424, 235, 41, 0.44, 1.6),
            Solvent("Dimethylformamide", 6.4, 1.431, 268, 155, 0.92, 100.0),
            Solvent("Dimethyl Sulfoxide", 7.2, 1.478, 268, 189, 2.00, 100.0),
            Solvent("Dioxane", 4.8, 1.422, 215, 101, 1.54, 100.0),
            Solvent("Ethanol", 5.2, 1.360, 210, 78, 1.20, 100.0),
            Solvent("Ethyl Acetate", 4.4, 1.372, 260, 77, 0.45, 8.7),
            Solvent("Di-Ethyl Ether", 2.8, 1.353, 220, 35, 0.32, 6.89),
            Solvent("Heptane", 0.0, 1.387, 200, 98, 0.39, 0.0003),
            Solvent("Hexane", 0.0, 1.375, 200, 69, 0.33, 0.001),
            Solvent("Methanol", 5.1, 1.329, 205, 65, 0.60, 100.0),
            Solvent("Methyl-t-Butyl Ether", 2.5, 1.369, 210, 55, 0.27, 4.8),
            Solvent("Methyl Ethyl Ketone", 4.7, 1.379, 329, 80, 0.45, 24.0),
            Solvent("Pentane", 0.0, 1.358, 200, 36, 0.23, 0.004),
            Solvent("n-Propanol", 4.0, 1.384, 210, 97, 2.27, 100.0),
            Solvent("Iso-Propanol", 3.9, 1.377, 210, 82, 2.30, 100.0),
            Solvent("Di-Iso-Propyl Ether", 2.2, 1.368, 220, 68, 0.37, null),
            Solvent("Tetrahydrofuran", 4.0, 1.407, 215, 65, 0.55, 100.0),
            Solvent("Toluene", 2.4, 1.496, 285, 111, 0.59, 0.051),
            Solvent("Trichloroethylene", 1.0, 1.477, 273, 87, 0.57, 0.11),
            Solvent("Water", 9.0, 1.333, 200, 100, 1.00, 100.0),
            Solvent("Xylene", 2.5, 1.500, 290, 139, 0.61, 0.018)
        ).sortedBy { it.name }

        val immisciblePairs = setOf(
            // Water & Aliphatics
            Pair("Water", "Cyclohexane"),
            Pair("Water", "Heptane"),
            Pair("Water", "Hexane"),
            Pair("Water", "Pentane"),
            
            // Water & Aromatics
            Pair("Water", "Benzene"),
            Pair("Water", "Toluene"),
            Pair("Water", "Xylene"),
            
            // Water & Chlorinated
            Pair("Water", "Carbon Tetrachloride"),
            Pair("Water", "Chloroform"),
            Pair("Water", "1,2-Dichloroethane"),
            Pair("Water", "Dichloromethane"),
            Pair("Water", "Trichloroethylene"),
            
            // Water & Ethers
            Pair("Water", "Di-Ethyl Ether"),
            Pair("Water", "Di-Iso-Propyl Ether"),
            Pair("Water", "Methyl-t-Butyl Ether"),
            
            // Water & Esters / Higher Alcohols
            Pair("Water", "Butyl Acetate"),
            Pair("Water", "Ethyl Acetate"),
            Pair("Water", "n-Butanol"),
            
            // Methanol & Aliphatics
            Pair("Methanol", "Cyclohexane"),
            Pair("Methanol", "Heptane"),
            Pair("Methanol", "Hexane"),
            Pair("Methanol", "Pentane"),
            
            // Acetonitrile & Aliphatics
            Pair("Acetonitrile", "Cyclohexane"),
            Pair("Acetonitrile", "Heptane"),
            Pair("Acetonitrile", "Hexane"),
            Pair("Acetonitrile", "Pentane"),
            
            // DMSO & Aliphatics / Ethers
            Pair("Dimethyl Sulfoxide", "Cyclohexane"),
            Pair("Dimethyl Sulfoxide", "Heptane"),
            Pair("Dimethyl Sulfoxide", "Hexane"),
            Pair("Dimethyl Sulfoxide", "Pentane"),
            Pair("Dimethyl Sulfoxide", "Di-Ethyl Ether"),
            Pair("Dimethyl Sulfoxide", "Di-Iso-Propyl Ether"),
            
            // DMF & Aliphatics
            Pair("Dimethylformamide", "Cyclohexane"),
            Pair("Dimethylformamide", "Heptane"),
            Pair("Dimethylformamide", "Hexane"),
            Pair("Dimethylformamide", "Pentane")
        )
    }
}
