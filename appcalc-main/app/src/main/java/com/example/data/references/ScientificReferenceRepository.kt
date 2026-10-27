package com.example.data.references

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Repository orchestrating PDF extraction, local disk persistence,
 * and Room FTS (Full-Text Search) indexing.
 */
class ScientificReferenceRepository(
    private val context: Context,
    private val referenceDao: ScientificReferenceDao
) {

    /**
     * Returns a reactive flow of references.
     * When [query] is blank, all references or folder-filtered references are returned.
     * When [query] is non-blank, Mendeley-style FTS MATCH query is executed.
     */
    fun searchReferences(
        query: String,
        folderId: String? = null
    ): Flow<List<ScientificReferenceEntity>> {
        val trimmed = query.trim()
        val flow = if (trimmed.isBlank()) {
            if (folderId == null) {
                referenceDao.getAllReferences()
            } else {
                referenceDao.getReferencesByFolder(folderId)
            }
        } else {
            val ftsQuery = formatFtsQuery(trimmed)
            if (folderId == null) {
                referenceDao.searchReferencesFts(ftsQuery)
            } else {
                referenceDao.searchReferencesFts(ftsQuery).map { list ->
                    list.filter { it.folderId == folderId }
                }
            }
        }
        return flow.catch { e ->
            e.printStackTrace()
            emit(emptyList())
        }.flowOn(Dispatchers.IO)
    }

    /**
     * Ingests a new PDF:
     * 1. Extracts metadata & entire text content via [PdfReferenceExtractor]
     * 2. Saves to internal storage
     * 3. Indexes document into Room FTS table for instant searching
     */
    suspend fun ingestPdf(
        uri: Uri,
        folderId: String? = null
    ): Result<ScientificReferenceEntity> = withContext(Dispatchers.IO) {
        val extractionResult = PdfReferenceExtractor.extractFromUri(context, uri, folderId)
        extractionResult.mapCatching { extracted ->
            val entity = ScientificReferenceEntity(
                id = UUID.randomUUID().toString(),
                title = extracted.title,
                authors = extracted.authors,
                journal = extracted.journal,
                year = extracted.year,
                doi = extracted.doi,
                folderId = folderId,
                filePath = extracted.localFilePath,
                fileSize = extracted.fileSizeFormatted,
                dateAdded = System.currentTimeMillis(),
                pageCount = extracted.pageCount,
                fullText = extracted.fullText
            )
            val rowId = referenceDao.insertReference(entity)
            entity.copy(rowid = rowId.toInt())
        }
    }

    suspend fun deleteReference(reference: ScientificReferenceEntity) = withContext(Dispatchers.IO) {
        referenceDao.deleteReference(reference)
        // Also delete cached file if present
        if (reference.filePath.isNotBlank()) {
            val file = File(reference.filePath)
            if (file.exists()) {
                file.delete()
            }
        }
    }

    suspend fun updateFolder(paperId: String, folderId: String?) = withContext(Dispatchers.IO) {
        referenceDao.updateFolder(paperId, folderId)
    }

    /**
     * Seeds initial curated reference papers with full text if the library is empty.
     */
    suspend fun seedDefaultsIfEmpty() = withContext(Dispatchers.IO) {
        runCatching {
            val existing = referenceDao.getAllReferences()
            // Check once using firstOrNull logic
            val list = existing.first()
            if (list.isEmpty()) {
                val now = System.currentTimeMillis()
                val defaults = listOf(
                    ScientificReferenceEntity(
                        id = "p_1",
                        title = "Total Synthesis of Marine Alkaloids via Catalytic Asymmetric Halocyclization",
                        authors = "A. Martinez, L. K. Chen, J. R. Thorne",
                        journal = "J. Am. Chem. Soc.",
                        year = "2024",
                        doi = "10.1021/jacs.3c14902",
                        folderId = "f_synthesis",
                        fileSize = "2.4 MB",
                        dateAdded = now - 86400000L * 3,
                        pageCount = 8,
                        fullText = """
                            Total Synthesis of Marine Alkaloids via Catalytic Asymmetric Halocyclization.
                            A. Martinez, L. K. Chen, J. R. Thorne. Department of Chemistry, University of California, Berkeley.
                            Abstract: Marine sponge pyrrole-imidazole alkaloids represent a diverse family of secondary metabolites with potent cytotoxic and antimicrobial properties.
                            Herein we report an enantioselective total synthesis utilizing a chiral phosphoramide-catalyzed halocyclization of polyene precursors.
                            The key bromocyclization proceeded in 84% yield and 92% ee under mild conditions.
                            Reagents and methods: N-bromosuccinimide (NBS), (R)-BINOL phosphate catalyst, dichloromethane at -78 C.
                            1H NMR (500 MHz, CDCl3): delta 7.82 (d, J = 8.1 Hz, 2H), 7.34 (m, 3H), 4.45 (dd, J = 11.2, 4.3 Hz, 1H), 2.15 (s, 3H).
                            Mass Spectrometry (HRMS-ESI): m/z calculated for C24H28BrN3O2 [M+H]+ 470.1438, found 470.1441.
                        """.trimIndent()
                    ),
                    ScientificReferenceEntity(
                        id = "p_2",
                        title = "Comprehensive 2D NMR Shift Assignments for Polyoxygenated Diterpenes",
                        authors = "S. H. Vance, T. B. Alverez, R. P. Tanaka",
                        journal = "Magn. Reson. Chem.",
                        year = "2023",
                        doi = "10.1002/mrc.5298",
                        folderId = "f_nmr",
                        fileSize = "3.1 MB",
                        dateAdded = now - 86400000L * 5,
                        pageCount = 12,
                        fullText = """
                            Comprehensive 2D NMR Shift Assignments for Polyoxygenated Diterpenes.
                            S. H. Vance, T. B. Alverez, R. P. Tanaka. NMR Facility, Department of Chemistry.
                            Abstract: Structural elucidation of congested clerodane and kaurane diterpenoids relies heavily on gradient-selected COSY, HSQC, and long-range HMBC correlations.
                            We provide definitive 1H and 13C chemical shift assignments for seven novel oxygenated metabolites isolated from Euphorbia species.
                            Key correlation peaks between H-14 (delta 5.12) and C-1 (delta 142.3) unambiguously confirmed the trans-decalin ring junction stereochemistry.
                            NOESY spectroscopy demonstrated spatial proximity of beta-oriented angular methyl groups.
                        """.trimIndent()
                    ),
                    ScientificReferenceEntity(
                        id = "p_3",
                        title = "In-Situ ATR-FTIR Spectroscopic Monitoring of Continuous Flow Esterifications",
                        authors = "E. R. Watson, K. Lin, D. Moreau",
                        journal = "Org. Process Res. Dev.",
                        year = "2024",
                        doi = "10.1021/acs.oprd.4c00115",
                        folderId = "f_ftir",
                        fileSize = "1.9 MB",
                        dateAdded = now - 86400000L * 9,
                        pageCount = 6,
                        fullText = """
                            In-Situ ATR-FTIR Spectroscopic Monitoring of Continuous Flow Esterifications.
                            E. R. Watson, K. Lin, D. Moreau. Process Chemistry & Flow Technologies Lab.
                            Abstract: Continuous flow microreactors coupled with attenuated total reflectance Fourier transform infrared (ATR-FTIR) flow cells provide real-time reaction kinetics.
                            The disappearance of the carboxylic acid carbonyl stretch at 1710 cm-1 and simultaneous emergence of the ester carbonyl vibration at 1738 cm-1 were tracked with a 5-second sampling resolution.
                            Activation energy calculated at 58.4 kJ/mol via Arrhenius plots across varying temperature regimes (40 C to 95 C).
                        """.trimIndent()
                    ),
                    ScientificReferenceEntity(
                        id = "p_4",
                        title = "Standard Guidelines for Laboratory Pyrophoric Reagent Safe Handling & Quenching",
                        authors = "EHS Safety Working Group",
                        journal = "ACS Chem. Health Saf.",
                        year = "2022",
                        doi = "10.1021/acs.chas.2c00034",
                        folderId = "f_safety",
                        fileSize = "1.2 MB",
                        dateAdded = now - 86400000L * 18,
                        pageCount = 14,
                        fullText = """
                            Standard Guidelines for Laboratory Pyrophoric Reagent Safe Handling & Quenching.
                            Environmental Health & Safety Academic Consortium.
                            Abstract: Pyrophoric liquids such as tert-butyllithium (t-BuLi), trialkylaluminums, and diethylzinc ignite spontaneously upon contact with atmospheric oxygen or moisture.
                            This reference manual outlines mandatory syringe and cannula transfer protocols, inert gas Schlenk lines, blast shield placement, and controlled isopropanol-heptane quenching procedures.
                            Always verify positive argon or nitrogen pressure prior to needle insertion into septa.
                        """.trimIndent()
                    ),
                    ScientificReferenceEntity(
                        id = "p_5",
                        title = "Quantitative Determination of Trace Impurities in Active Pharmaceutical Ingredients by HPLC-MS/MS",
                        authors = "P. J. Dubois, M. Schneider, H. Zhang",
                        journal = "Anal. Chem.",
                        year = "2024",
                        doi = "10.1021/acs.analchem.4c00821",
                        folderId = "f_analytical",
                        fileSize = "2.8 MB",
                        dateAdded = now - 86400000L * 30,
                        pageCount = 9,
                        fullText = """
                            Quantitative Determination of Trace Impurities in Active Pharmaceutical Ingredients by HPLC-MS/MS.
                            P. J. Dubois, M. Schneider, H. Zhang. Analytical Science Institute.
                            Abstract: Regulatory requirements mandate quantification of mutagenic nitrosamine impurities below parts-per-billion (ppb) thresholds in finished drug products.
                            We describe an ultra-high performance liquid chromatography-tandem mass spectrometry (UHPLC-MS/MS) method with electrospray ionization (ESI+).
                            Limit of quantification (LOQ) reached 0.05 ng/mL with linear calibration curves (R2 > 0.9998) over three orders of magnitude.
                        """.trimIndent()
                    )
                )
                defaults.forEach { referenceDao.insertReference(it) }
            }
        }.onFailure { it.printStackTrace() }
    }

    /**
     * Sanitizes raw user input into a safe SQLite FTS prefix search token query.
     * Example: "marine alkaloid" -> "marine* alkaloid*"
     */
    private fun formatFtsQuery(raw: String): String {
        val clean = raw.replace(Regex("[^a-zA-Z0-9\\s]"), " ").trim()
        val tokens = clean.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return raw
        return tokens.joinToString(" ") { "$it*" }
    }
}
