package com.example.data.references

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Result data class containing extracted PDF metadata and its page-by-page content.
 */
data class PdfProcessResult(
    val title: String,
    val author: String,
    val creationDate: String,
    val year: String,
    val pages: List<ExtractedPdfPage>,
    val pageCount: Int,
    val originalFileName: String,
    val journal: String = "",
    val doi: String = "",
    val fileSize: String = "",
    val abstractText: String = "",
    val keywords: String = "",
    val volume: String = "",
    val issue: String = "",
    val pagesRange: String = "",
    val publisher: String = ""
)

/**
 * Robust utility for reading PDF files selected via Storage Access Framework (SAF).
 * Delegates to [PdfMetadataExtractor] for Mendeley-style DOI detection, CrossRef API integration,
 * and page-level FTS text stripping.
 */
class PdfProcessor(private val context: Context) {

    private val extractor = PdfMetadataExtractor(context)

    /**
     * Processes a PDF file from a given content [Uri] obtained via SAF.
     */
    suspend fun processPdf(uri: Uri): Result<PdfProcessResult> = withContext(Dispatchers.IO) {
        extractor.extract(uri).map { meta ->
            PdfProcessResult(
                title = meta.title,
                author = meta.authors,
                creationDate = "",
                year = meta.year,
                pages = meta.pages,
                pageCount = meta.pageCount,
                originalFileName = "paper_${System.currentTimeMillis()}.pdf",
                journal = meta.journal,
                doi = meta.doi,
                fileSize = meta.fileSize,
                abstractText = meta.abstractText,
                keywords = meta.keywords,
                volume = meta.volume,
                issue = meta.issue,
                pagesRange = meta.pagesRange,
                publisher = meta.publisher
            )
        }
    }
}
