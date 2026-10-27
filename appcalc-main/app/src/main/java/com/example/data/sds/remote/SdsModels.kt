package com.example.data.sds.remote

enum class SdsSource(val displayName: String) {
    PUBCHEM("PubChem / NIH Safety Data"),
    ECHA_CHEM("ECHA / European Chemicals Agency"),
    SIGMA_ALDRICH("Sigma-Aldrich / Millipore Index"),
    OPEN_SAFETY("Open Chemical Safety Data"),
    CHEMICAL_SAFETY("Chemical Safety")
}

data class RemoteSdsResult(
    val chemicalName: String,
    val casNumber: String,
    val molecularFormula: String,
    val source: SdsSource,
    val downloadUrl: String,
    val ghsHazardCodes: List<String>,
    val signalWord: String?,
    val extendedHazards: List<HazardSection> = emptyList()
)

data class HazardSection(
    val title: String,
    val items: List<String>
)
