package com.example.data.databases

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class DatabaseRepository {
    private val databases = listOf(
        ChemicalDatabaseItem(
            id = "pubchem",
            name = "PubChem",
            description = "Open chemistry database at the NIH. Information on chemical structures, identifiers, chemical and physical properties, biological activities, patents, health, safety, toxicity data.",
            category = DatabaseCategory.Properties,
            supportTags = listOf("Physical Properties", "Safety", "Bioactivity", "Toxicity"),
            searchUrlTemplate = "https://pubchem.ncbi.nlm.nih.gov/#query=%s",
            mainUrl = "https://pubchem.ncbi.nlm.nih.gov/"
        ),
        ChemicalDatabaseItem(
            id = "chemspider",
            name = "ChemSpider",
            description = "A free chemical structure database providing fast text and structure search access to over 100 million structures from hundreds of data sources.",
            category = DatabaseCategory.Properties,
            supportTags = listOf("Properties", "Structures", "Spectra", "Patents"),
            searchUrlTemplate = "http://www.chemspider.com/Search.aspx?q=%s",
            mainUrl = "http://www.chemspider.com/"
        ),
        ChemicalDatabaseItem(
            id = "nist",
            name = "NIST WebBook",
            description = "Provides thermochemical, thermophysical, and ion energetics data compiled by NIST under the Standard Reference Data Program.",
            category = DatabaseCategory.Spectroscopy,
            supportTags = listOf("IR", "Mass Spectra", "UV-Vis", "Thermochemistry"),
            searchUrlTemplate = "https://webbook.nist.gov/cgi/cbook.cgi?Name=%s&Units=SI",
            mainUrl = "https://webbook.nist.gov/chemistry/"
        ),
        ChemicalDatabaseItem(
            id = "sdbs",
            name = "SDBS",
            description = "Spectral Database for Organic Compounds. An integrated spectral database system for organic compounds, which includes 6 different types of spectra.",
            category = DatabaseCategory.Spectroscopy,
            supportTags = listOf("MS", "13C-NMR", "1H-NMR", "IR", "Raman", "ESR"),
            searchUrlTemplate = "https://sdbs.db.aist.go.jp/sdbs/cgi-bin/cre_index.cgi", // Note: SDBS doesn't easily support direct GET search URLs, main URL provided.
            mainUrl = "https://sdbs.db.aist.go.jp/"
        ),
        ChemicalDatabaseItem(
            id = "spectrabase",
            name = "SpectraBase",
            description = "Free access to hundreds of thousands of NMR, IR, Raman, UV-Vis, and mass spectra.",
            category = DatabaseCategory.Spectroscopy,
            supportTags = listOf("NMR", "IR", "Raman", "UV-Vis", "MS"),
            searchUrlTemplate = "https://spectrabase.com/search?q=%s",
            mainUrl = "https://spectrabase.com/"
        ),
        ChemicalDatabaseItem(
            id = "massbank",
            name = "MassBank",
            description = "High Quality Mass Spectral Database. Open access and sharing of mass spectral data for life sciences.",
            category = DatabaseCategory.Spectroscopy,
            supportTags = listOf("Mass Spectra", "LC-MS", "GC-MS"),
            searchUrlTemplate = "https://massbank.eu/MassBank/Search?query=%s",
            mainUrl = "https://massbank.eu/MassBank/"
        ),
        ChemicalDatabaseItem(
            id = "nmrshiftdb2",
            name = "NMRShiftDB2",
            description = "An open-source, open-access, open-data, open-submission database for chemical structures and their NMR data.",
            category = DatabaseCategory.Spectroscopy,
            supportTags = listOf("NMR", "13C", "1H", "Prediction"),
            searchUrlTemplate = "https://nmrshiftdb.nmr.uni-koeln.de/portal/js_pane/P-QuickLocation?text=%s",
            mainUrl = "https://nmrshiftdb.nmr.uni-koeln.de/"
        ),
        ChemicalDatabaseItem(
            id = "orgsyn",
            name = "Organic Syntheses",
            description = "Provides detailed, reliable, and carefully checked procedures for the synthesis of organic compounds.",
            category = DatabaseCategory.Synthesis,
            supportTags = listOf("Reactions", "Procedures", "Organic Chemistry"),
            searchUrlTemplate = "http://www.orgsyn.org/search.aspx?query=%s",
            mainUrl = "http://www.orgsyn.org/"
        ),
        ChemicalDatabaseItem(
            id = "cod",
            name = "Crystallography Open Database (COD)",
            description = "Open-access collection of crystal structures of organic, inorganic, metal-organic compounds and minerals, excluding biopolymers.",
            category = DatabaseCategory.Crystallography,
            supportTags = listOf("Crystal Structures", "CIF", "X-Ray Diffraction"),
            searchUrlTemplate = "https://www.crystallography.net/cod/result.php?text=%s",
            mainUrl = "https://www.crystallography.net/cod/"
        )
    )

    fun getDatabases(): Flow<List<ChemicalDatabaseItem>> = flow {
        emit(databases)
    }

    fun searchDatabases(query: String, category: DatabaseCategory?): List<ChemicalDatabaseItem> {
        return databases.filter {
            val matchesQuery = it.name.contains(query, ignoreCase = true) || 
                               it.description.contains(query, ignoreCase = true) ||
                               it.supportTags.any { tag -> tag.contains(query, ignoreCase = true) }
            val matchesCategory = category == null || it.category == category
            matchesQuery && matchesCategory
        }
    }
}
