package com.example.data.databases

enum class DatabaseCategory {
    Spectroscopy,
    Properties,
    Synthesis,
    Crystallography
}

data class ChemicalDatabaseItem(
    val id: String,
    val name: String,
    val description: String,
    val category: DatabaseCategory,
    val supportTags: List<String>,
    val searchUrlTemplate: String, // E.g., "https://pubchem.ncbi.nlm.nih.gov/#query=%s"
    val mainUrl: String
)
