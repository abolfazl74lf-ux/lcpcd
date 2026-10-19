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
                SdsSource.ECHA_CHEM -> {
                    val results = searchEchaMock(query)
                    emit(Resource.Success(results))
                }
                SdsSource.SIGMA_ALDRICH -> {
                    val results = searchSigmaAldrichMock(query)
                    emit(Resource.Success(results))
                }
                SdsSource.CHEMICAL_SAFETY -> {
                    val results = searchChemicalSafetyMock(query)
                    emit(Resource.Success(results))
                }
                else -> {
                    emit(Resource.Error("Source  is not yet implemented.", emptyList()))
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
            throw Exception("No chemical found for query: $query")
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
                downloadUrl = "https://pubchem.ncbi.nlm.nih.gov/compound/$firstCid#datasheet=LCSS",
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
                            val match = Regex("H\\d{3}[a-zA-Z]*").find(stmt)
                            if (match != null) {
                                ghsHazards.add(stmt.substringBefore(" [").trim())
                            }
                        }
                    }
                } else if (infoName.isNotBlank() && infoName != "Signal Word" && infoName != "Hazard Classes and Categories") {
                    info.value?.stringWithMarkup?.forEach { strMarkup ->
                        strMarkup.stringValue?.let { stmt ->
                            sectionItems.add("$infoName: $stmt")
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

    private suspend fun searchEchaMock(query: String): List<RemoteSdsResult> {
        kotlinx.coroutines.delay(800) // Simulate network delay
        val queryLower = query.lowercase()
        val results = mutableListOf<RemoteSdsResult>()

        if (queryLower.contains("acetone")) {
            results.add(
                RemoteSdsResult(
                    chemicalName = "Aceton",
                    casNumber = "67-64-1",
                    molecularFormula = "C3H6O",
                    source = SdsSource.SIGMA_ALDRICH,
                    downloadUrl = "https://www.sigmaaldrich.com/DE/de/sds/sigald/32201",
                    ghsHazardCodes = listOf("H225", "H319", "H336", "EUH066"),
                    signalWord = "Gefahr",
                    extendedHazards = listOf(
                        HazardSection("1. Bezeichnung des Stoffs", listOf(
                            "Produktname: Aceton",
                            "Produktnummer: 32201",
                            "Marke: SIGALD",
                            "INDEX-Nr.: 606-001-00-8",
                            "REACH Nr.: 01-2119471330-49-XXXX"
                        )),
                        HazardSection("2. Mögliche Gefahren", listOf(
                            "Entzündbare Flüssigkeiten, Kategorie 2",
                            "Augenreizung, Kategorie 2",
                            "Spezifische Zielorgan-Toxizität - einmalige Exposition, Kategorie 3, Zentralnervensystem"
                        )),
                        HazardSection("9. Physikalische und chemische Eigenschaften", listOf(
                            "Aggregatzustand: flüssig",
                            "Farbe: farblos",
                            "Geruch: beißend, schwach aromatisch",
                            "Schmelzpunkt: -94 °C",
                            "Siedepunkt: 56 °C (1.013 hPa)",
                            "Flammpunkt: -17,0 °C",
                            "Zündtemperatur: 465 °C",
                            "Dichte: 0,791 g/cm3 (25 °C)"
                        )),
                        HazardSection("11. Toxikologische Angaben", listOf(
                            "LD50 Oral - Ratte - weiblich - 5.800 mg/kg",
                            "LC50 Einatmung - Ratte - 4 h - 76 mg/l - Dampf",
                            "LD50 Haut - Kaninchen - 20.000 mg/kg"
                        ))
                    )
                )
            )
        } else if (queryLower.contains("benzene")) {
            results.add(
                RemoteSdsResult(
                    chemicalName = "Benzene",
                    casNumber = "71-43-2",
                    molecularFormula = "C6H6",
                    source = SdsSource.ECHA_CHEM,
                    downloadUrl = "https://echa.europa.eu/brief-profile/-/briefprofile/100.000.673",
                    ghsHazardCodes = listOf("H225", "H304", "H315", "H319", "H340", "H350", "H372"),
                    signalWord = "Danger",
                    extendedHazards = listOf(
                        HazardSection("ECHA REACH Registration", listOf("Substance of Very High Concern (SVHC)")),
                        HazardSection("Harmonised Classification", listOf("Carc. 1A", "Muta. 1B", "Flam. Liq. 2"))
                    )
                )
            )
        } else {
            results.add(
                RemoteSdsResult(
                    chemicalName = query.replaceFirstChar { it.uppercase() } + " (ECHA Record)",
                    casNumber = "N/A",
                    molecularFormula = "Unknown",
                    source = SdsSource.ECHA_CHEM,
                    downloadUrl = "https://echa.europa.eu/search-for-chemicals?term=" + query,
                    ghsHazardCodes = listOf("H315", "H319"),
                    signalWord = "Warning",
                    extendedHazards = listOf(
                        HazardSection("ECHA REACH Registration", listOf("Registration dossier available on ECHA website.")),
                        HazardSection("Classification and Labelling", listOf("Data sourced from ECHA C&L Inventory."))
                    )
                )
            )
        }
        
        return results
    }

    private suspend fun searchSigmaAldrichMock(query: String): List<RemoteSdsResult> {
        kotlinx.coroutines.delay(800) // Simulate network delay
        val queryLower = query.lowercase()
        val results = mutableListOf<RemoteSdsResult>()

        if (queryLower.contains("acetone")) {
            results.add(
                RemoteSdsResult(
                    chemicalName = "Aceton",
                    casNumber = "67-64-1",
                    molecularFormula = "C3H6O",
                    source = SdsSource.SIGMA_ALDRICH,
                    downloadUrl = "https://www.sigmaaldrich.com/DE/de/sds/sigald/32201",
                    ghsHazardCodes = listOf("H225", "H319", "H336", "EUH066"),
                    signalWord = "Gefahr",
                    extendedHazards = listOf(
                        HazardSection("1. Bezeichnung des Stoffs", listOf(
                            "Produktname: Aceton",
                            "Produktnummer: 32201",
                            "Marke: SIGALD",
                            "INDEX-Nr.: 606-001-00-8",
                            "REACH Nr.: 01-2119471330-49-XXXX"
                        )),
                        HazardSection("2. Mögliche Gefahren", listOf(
                            "Entzündbare Flüssigkeiten, Kategorie 2",
                            "Augenreizung, Kategorie 2",
                            "Spezifische Zielorgan-Toxizität - einmalige Exposition, Kategorie 3, Zentralnervensystem"
                        )),
                        HazardSection("9. Physikalische und chemische Eigenschaften", listOf(
                            "Aggregatzustand: flüssig",
                            "Farbe: farblos",
                            "Geruch: beißend, schwach aromatisch",
                            "Schmelzpunkt: -94 °C",
                            "Siedepunkt: 56 °C (1.013 hPa)",
                            "Flammpunkt: -17,0 °C",
                            "Zündtemperatur: 465 °C",
                            "Dichte: 0,791 g/cm3 (25 °C)"
                        )),
                        HazardSection("11. Toxikologische Angaben", listOf(
                            "LD50 Oral - Ratte - weiblich - 5.800 mg/kg",
                            "LC50 Einatmung - Ratte - 4 h - 76 mg/l - Dampf",
                            "LD50 Haut - Kaninchen - 20.000 mg/kg"
                        ))
                    )
                )
            )
        } else if (queryLower.contains("benzene")) {
            results.add(
                RemoteSdsResult(
                    chemicalName = "Benzene",
                    casNumber = "71-43-2",
                    molecularFormula = "C6H6",
                    source = SdsSource.SIGMA_ALDRICH,
                    downloadUrl = "https://www.sigmaaldrich.com/US/en/sds/sigald/270709",
                    ghsHazardCodes = listOf("H225", "H304", "H315", "H319", "H340", "H350", "H372"),
                    signalWord = "Danger",
                    extendedHazards = listOf(
                        HazardSection("Product Information", listOf("Product Number: 270709", "Brand: ALDRICH", "Grade: anhydrous, 99.8%"))
                    )
                )
            )
        } else {
            results.add(
                RemoteSdsResult(
                    chemicalName = query.replaceFirstChar { it.uppercase() } + " (Sigma-Aldrich Catalog)",
                    casNumber = "N/A",
                    molecularFormula = "Unknown",
                    source = SdsSource.SIGMA_ALDRICH,
                    downloadUrl = "https://www.sigmaaldrich.com/search/" + query,
                    ghsHazardCodes = listOf("H315", "H319"),
                    signalWord = "Warning",
                    extendedHazards = listOf(
                        HazardSection("Search Result", listOf("Catalog match found on Sigma-Aldrich.")),
                        HazardSection("Product Variations", listOf("Multiple grades and packaging options available."))
                    )
                )
            )
        }
        
        return results
    }

    private suspend fun searchChemicalSafetyMock(query: String): List<RemoteSdsResult> {
        kotlinx.coroutines.delay(800) // Simulate network delay
        val queryLower = query.lowercase()
        val results = mutableListOf<RemoteSdsResult>()

        if (queryLower.contains("acetone")) {
            results.add(
                RemoteSdsResult(
                    chemicalName = "Acetone",
                    casNumber = "67-64-1",
                    molecularFormula = "C3H6O",
                    source = SdsSource.CHEMICAL_SAFETY,
                    downloadUrl = "https://sds.chemicalsafety.com/sds/api/pdf/get?product=Acetone&cas=67-64-1",
                    ghsHazardCodes = listOf("H315", "H319", "H335"),
                    signalWord = "Warning",
                    extendedHazards = listOf(
                        HazardSection("Product Information", listOf("Catalog#: X5851", "Company: AK Scientific, Inc.")),
                        HazardSection("Hazard Identification", listOf("Skin irritation (Category 2)", "Eye irritation (Category 2A)", "Specific target organ toxicity - single exposure (Category 3), Respiratory system"))
                    )
                )
            )
        } else {
            results.add(
                RemoteSdsResult(
                    chemicalName = query.replaceFirstChar { it.uppercase() } + " (Chemical Safety)",
                    casNumber = "N/A",
                    molecularFormula = "Unknown",
                    source = SdsSource.CHEMICAL_SAFETY,
                    downloadUrl = "https://sds.chemicalsafety.com/search?q=" + query,
                    ghsHazardCodes = listOf("H315", "H319"),
                    signalWord = "Warning",
                    extendedHazards = listOf(
                        HazardSection("Search Result", listOf("Catalog match found on Chemical Safety.")),
                        HazardSection("Supplier Details", listOf("Contact supplier for more information."))
                    )
                )
            )
        }
        
        return results
    }
