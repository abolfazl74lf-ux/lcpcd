cat << 'INNER_EOF' >> app/src/main/java/com/example/data/sds/remote/SdsRepository.kt

    private suspend fun searchEchaMock(query: String): List<RemoteSdsResult> {
        kotlinx.coroutines.delay(800) // Simulate network delay
        val queryLower = query.lowercase()
        val results = mutableListOf<RemoteSdsResult>()

        if (queryLower.contains("acetone")) {
            results.add(
                RemoteSdsResult(
                    chemicalName = "Acetone",
                    casNumber = "67-64-1",
                    molecularFormula = "C3H6O",
                    source = SdsSource.ECHA_CHEM,
                    downloadUrl = "https://echa.europa.eu/brief-profile/-/briefprofile/100.000.599",
                    ghsHazardCodes = listOf("H225", "H319", "H336", "EUH066"),
                    signalWord = "Danger",
                    extendedHazards = listOf(
                        HazardSection("ECHA REACH Registration", listOf("Registered substance", "Tonnage data: 1 000 000 - 10 000 000 tonnes per annum")),
                        HazardSection("Harmonised Classification (Annex VI of CLP)", listOf("Flam. Liq. 2", "Eye Irrit. 2", "STOT SE 3"))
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
INNER_EOF
