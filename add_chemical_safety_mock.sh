cat << 'INNER_EOF' >> app/src/main/java/com/example/data/sds/remote/SdsRepository.kt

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
}
INNER_EOF
