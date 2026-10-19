cat << 'INNER' > app/src/main/java/com/example/data/sds/remote/SdsRepository.kt
package com.example.data.sds.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

class SdsRepository(private val dataSource: SdsRemoteDataSource = SdsRemoteDataSource()) {

    fun searchOnlineSds(query: String, source: SdsSource): Flow<Resource<List<RemoteSdsResult>>> = flow {
        emit(Resource.Loading())
        try {
            when (source) {
                SdsSource.PUBCHEM -> {
                    val results = searchPubChem(query)
                    emit(Resource.Success(results))
                }
                else -> {
                    emit(Resource.Error("Source \${source.displayName} is not yet implemented. Please select PubChem.", emptyList()))
                }
            }
        } catch (e: Exception) {
            emit(Resource.Error(e.message ?: "An unexpected error occurred during the search."))
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun searchPubChem(query: String): List<RemoteSdsResult> {
        val cidsResponse = dataSource.pubChemApi.getCidsByName(query)
        val cids = cidsResponse.body()?.identifierList?.cids
        
        if (cids.isNullOrEmpty()) {
            throw Exception("No chemical found for query: \$query")
        }

        val results = mutableListOf<RemoteSdsResult>()
        val firstCid = cids.first()

        val propsResponse = dataSource.pubChemApi.getPropertiesByCid(firstCid)
        val properties = propsResponse.body()?.propertyTable?.properties?.firstOrNull()
        
        val chemicalName = properties?.iupacName ?: query.replaceFirstChar { it.uppercase() }
        val molecularFormula = properties?.molecularFormula ?: "Unknown"

        val ghsResponse = dataSource.pubChemApi.getGhsClassification(firstCid, "Safety and Hazards")
        
        val ghsHazards = mutableListOf<String>()
        var signalWord: String? = null
        var casNumber = "N/A"
        val extendedSections = mutableListOf<HazardSection>()

        ghsResponse.body()?.record?.section?.let { sections ->
            extractGhsData(sections, ghsHazards, extendedSections) { word ->
                if (signalWord == null) signalWord = word
            }
        }

        results.add(
            RemoteSdsResult(
                chemicalName = chemicalName,
                casNumber = casNumber,
                molecularFormula = molecularFormula,
                source = SdsSource.PUBCHEM,
                downloadUrl = "https://pubchem.ncbi.nlm.nih.gov/compound/\$firstCid#datasheet=LCSS",
                ghsHazardCodes = ghsHazards.distinct(),
                signalWord = signalWord,
                extendedHazards = extendedSections
            )
        )
        return results
    }

    private fun extractGhsData(
        sections: List<PugViewSection>,
        ghsHazards: MutableList<String>,
        extendedSections: MutableList<HazardSection>,
        onSignalWordFound: (String) -> Unit
    ) {
        for (section in sections) {
            val sectionTitle = section.tocHeading ?: ""
            val sectionItems = mutableListOf<String>()
            
            section.information?.forEach { info ->
                val infoName = info.name ?: ""
                
                if (infoName == "Signal Word") {
                    info.value?.stringWithMarkup?.firstOrNull()?.stringValue?.let {
                        onSignalWordFound(it)
                    }
                }
                
                if (infoName == "GHS Hazard Statements") {
                    info.value?.stringWithMarkup?.forEach { strMarkup ->
                        strMarkup.stringValue?.let { stmt ->
                            val match = Regex("H\\\\d{3}[a-zA-Z]*").find(stmt)
                            if (match != null) {
                                ghsHazards.add(stmt.substringBefore(" [").trim())
                            }
                        }
                    }
                } else if (infoName.isNotBlank() && infoName != "Signal Word" && infoName != "Hazard Classes and Categories") {
                    info.value?.stringWithMarkup?.forEach { strMarkup ->
                        strMarkup.stringValue?.let { stmt ->
                            sectionItems.add("\$infoName: \$stmt")
                        }
                    }
                } else if (infoName.isBlank()) {
                    info.value?.stringWithMarkup?.forEach { strMarkup ->
                        strMarkup.stringValue?.let { stmt ->
                            sectionItems.add(stmt)
                        }
                    }
                }
            }
            
            if (sectionItems.isNotEmpty() && sectionTitle != "GHS Classification" && sectionTitle != "Safety and Hazards" && sectionTitle != "Hazards Identification") {
                extendedSections.add(HazardSection(sectionTitle, sectionItems.distinct()))
            }
            
            section.subSections?.let { sub ->
                extractGhsData(sub, ghsHazards, extendedSections, onSignalWordFound)
            }
        }
    }
}
INNER
