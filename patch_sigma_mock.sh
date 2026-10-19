cat << 'INNER_EOF' > patch_sigma.txt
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
INNER_EOF

# Replace lines 201 to 263 with the content of patch_sigma.txt
sed -i -e '201,263c\' -e "$(cat patch_sigma.txt | sed 's/$/\\/')" app/src/main/java/com/example/data/sds/remote/SdsRepository.kt
# the above might have syntax issues with sed, let's use perl
