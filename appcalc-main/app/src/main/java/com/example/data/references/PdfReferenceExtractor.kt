package com.example.data.references

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import java.util.regex.Pattern

/**
 * Result data class containing extracted bibliographic metadata and the entire text.
 */
data class ExtractedPdfData(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val authors: String,
    val journal: String,
    val year: String,
    val doi: String,
    val pageCount: Int,
    val fullText: String,
    val fileSizeFormatted: String,
    val localFilePath: String,
    val abstractText: String = "",
    val keywords: String = "",
    val publisher: String = ""
)

/**
 * Mendeley-style PDF text and metadata extractor.
 * Uses native PDFBox-Android to parse PDF metadata headers and extract
 * the complete text stream for Room FTS indexing.
 */
object PdfReferenceExtractor {

    @Volatile
    private var isInitialized = false

    private fun ensureInitialized(context: Context) {
        if (!isInitialized) {
            synchronized(this) {
                if (!isInitialized) {
                    PDFBoxResourceLoader.init(context.applicationContext)
                    isInitialized = true
                }
            }
        }
    }

    /**
     * Parses a PDF from a given [Uri], extracts all available metadata and full text,
     * caches a local copy in internal storage, and returns [ExtractedPdfData].
     */
    suspend fun extractFromUri(
        context: Context,
        uri: Uri,
        folderId: String? = null
    ): Result<ExtractedPdfData> = withContext(Dispatchers.IO) {
        runCatching {
            ensureInitialized(context)

            // 1. Resolve original display name & size
            var originalFileName = "paper_${System.currentTimeMillis()}.pdf"
            var fileSizeBytes = 0L

            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex != -1) {
                        cursor.getString(nameIndex)?.let { originalFileName = it }
                    }
                    val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIndex != -1) {
                        fileSizeBytes = cursor.getLong(sizeIndex)
                    }
                }
            }

            // 2. Persist local copy in internal storage
            val safeName = originalFileName.replace(Regex("[^a-zA-Z0-9.-]"), "_")
            val targetDir = File(context.filesDir, "scientific_references").apply { mkdirs() }
            val localFile = File(targetDir, "${System.currentTimeMillis()}_$safeName")

            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                localFile.outputStream().use { outputStream ->
                    inputStream.copyTo(outputStream)
                }
            } ?: throw IllegalStateException("Could not open input stream for URI: $uri")

            if (fileSizeBytes <= 0L) {
                fileSizeBytes = localFile.length()
            }
            val formattedSize = formatFileSize(fileSizeBytes)

            // 3. Load PDF via PDFBox and extract full text + metadata
            PDDocument.load(localFile).use { document ->
                val pageCount = document.numberOfPages
                val info = document.documentInformation

                // Extract complete text stream using PDFTextStripper
                val stripper = PDFTextStripper().apply {
                    sortByPosition = true
                }
                val rawFullText = stripper.getText(document).orEmpty()
                val fullText = cleanTextForIndexing(rawFullText)

                // Extract pages 1-2 text specifically for DOI scanning
                val pages1And2Stripper = PDFTextStripper().apply {
                    sortByPosition = true
                    startPage = 1
                    endPage = minOf(2, pageCount)
                }
                val pages1And2Text = pages1And2Stripper.getText(document).orEmpty()

                // Strict DOI Regex matching (Pages 1-2 first, then fallback to full text)
                val detectedDoi = CrossrefMetadataHelper.findDoiInText(pages1And2Text)
                    ?: CrossrefMetadataHelper.findDoiInText(fullText)
                    ?: ""

                // Crossref API query
                var crossrefMetadata: CrossrefMetadata? = null
                if (detectedDoi.isNotBlank()) {
                    crossrefMetadata = CrossrefMetadataHelper.fetchMetadataByDoi(detectedDoi).getOrNull()
                }

                // Extract or infer Title with Crossref priority and local fallback
                val rawTitle = info?.title?.trim()
                val title = when {
                    crossrefMetadata != null && crossrefMetadata.title.isNotBlank() -> crossrefMetadata.title
                    !rawTitle.isNullOrBlank() && !rawTitle.equals("untitled", ignoreCase = true) -> cleanMetadataString(rawTitle)
                    else -> inferTitleFromText(fullText, originalFileName)
                }

                // Extract or infer Authors with Crossref priority and local fallback
                val rawAuthor = info?.author?.trim()
                val authors = when {
                    crossrefMetadata != null && crossrefMetadata.authors.isNotBlank() -> crossrefMetadata.authors
                    !rawAuthor.isNullOrBlank() -> cleanMetadataString(rawAuthor)
                    else -> inferAuthorsFromText(fullText)
                }

                // Extract Journal with Crossref priority and local fallback
                val journal = when {
                    crossrefMetadata != null && crossrefMetadata.journal.isNotBlank() -> crossrefMetadata.journal
                    else -> inferJournal(info?.subject, fullText)
                }

                // Extract Year with Crossref priority and local fallback
                val year = when {
                    crossrefMetadata != null && crossrefMetadata.year.isNotBlank() -> crossrefMetadata.year
                    else -> extractYear(info?.creationDate?.time?.toString(), fullText)
                }

                val publisher = crossrefMetadata?.publisher.orEmpty()
                val abstractText = crossrefMetadata?.abstractText.orEmpty()
                val keywords = crossrefMetadata?.keywords.orEmpty()

                ExtractedPdfData(
                    title = title,
                    authors = authors,
                    journal = journal,
                    year = year,
                    doi = detectedDoi,
                    pageCount = pageCount,
                    fullText = fullText,
                    fileSizeFormatted = formattedSize,
                    localFilePath = localFile.absolutePath,
                    abstractText = abstractText,
                    keywords = keywords,
                    publisher = publisher
                )
            }
        }
    }

    private fun inferTitleFromText(fullText: String, fallbackFileName: String): String {
        val lines = fullText.lines()
            .map { it.trim() }
            .filter { it.isNotBlank() && it.length > 5 }

        // Scientific papers usually have the title in the first 1-3 lines before authors/abstract
        for (line in lines.take(6)) {
            // Skip common headers or DOI lines
            if (line.startsWith("http", ignoreCase = true) ||
                line.contains("doi:", ignoreCase = true) ||
                line.contains("ISSN", ignoreCase = true) ||
                line.contains("Volume", ignoreCase = true) ||
                line.length < 10
            ) {
                continue
            }
            return line.take(180)
        }

        return fallbackFileName.substringBeforeLast(".")
            .replace("_", " ")
            .replace("-", " ")
            .trim()
    }

    private fun inferAuthorsFromText(fullText: String): String {
        // Look for common patterns near beginning of document
        val lines = fullText.lines().map { it.trim() }.filter { it.isNotBlank() }
        for (i in 1..lines.take(8).lastIndex) {
            val line = lines[i]
            if (line.contains("Department of", ignoreCase = true) ||
                line.contains("University", ignoreCase = true) ||
                line.contains("Abstract", ignoreCase = true)
            ) {
                // Preceding line often contains authors
                val candidate = lines.getOrNull(i - 1)
                if (candidate != null && candidate.length in 5..120 && candidate.any { it == ',' || it == '&' }) {
                    return candidate
                }
            }
        }
        return "Unknown Authors"
    }

    private fun extractDoi(text: String): String {
        val doiPattern = Pattern.compile("10\\.\\d{4,9}/[-._;()/:A-Za-z0-9]+")
        val matcher = doiPattern.matcher(text)
        return if (matcher.find()) matcher.group(0).orEmpty() else ""
    }

    private fun extractYear(creationDateStr: String?, text: String): String {
        if (!creationDateStr.isNullOrBlank()) {
            val yearMatcher = Pattern.compile("\\b(19|20)\\d{2}\\b").matcher(creationDateStr)
            if (yearMatcher.find()) return yearMatcher.group(0)
        }
        val firstPage = text.take(2000)
        val yearMatcher = Pattern.compile("\\b(19|20)\\d{2}\\b").matcher(firstPage)
        return if (yearMatcher.find()) yearMatcher.group(0) else ""
    }

    private fun inferJournal(subject: String?, text: String): String {
        if (!subject.isNullOrBlank() && subject.length < 80) {
            return subject.trim()
        }
        val firstPart = text.take(1500)
        val journals = listOf(
            "J. Am. Chem. Soc.", "ACS Catalysis", "Nature", "Science",
            "Angew. Chem. Int. Ed.", "Anal. Chem.", "J. Org. Chem.",
            "Chemical Science", "Nature Chemistry", "Org. Lett."
        )
        for (j in journals) {
            if (firstPart.contains(j, ignoreCase = true)) {
                return j
            }
        }
        return ""
    }

    private fun cleanMetadataString(s: String): String {
        return s.replace("\n", " ")
            .replace("\r", " ")
            .replace("\\s+".toRegex(), " ")
            .trim()
    }

    private fun cleanTextForIndexing(text: String): String {
        if (text.isBlank()) return ""
        return text
            .replace("\uFB00", "ff")
            .replace("\uFB01", "fi")
            .replace("\uFB02", "fl")
            .replace("\uFB03", "ffi")
            .replace("\uFB04", "ffl")
            .replace("\uFB05", "ft")
            .replace("\uFB06", "st")
            .replace("(?m)(\\b[a-zA-Z]{2,})-\\s*[\\r\\n]+\\s*([a-zA-Z]{2,}\\b)".toRegex(), "$1$2")
            .replace("[\u0000\u200B\uFEFF]".toRegex(), " ")
            .replace("[\\u0001-\\u0008\\u000B\\u000C\\u000E-\\u001F]".toRegex(), " ")
            .replace("\\s+".toRegex(), " ")
            .trim()
    }

    private fun formatFileSize(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1.0) {
            "%.1f MB".format(mb)
        } else {
            val kb = bytes / 1024.0
            "%.0f KB".format(kb)
        }
    }
}
