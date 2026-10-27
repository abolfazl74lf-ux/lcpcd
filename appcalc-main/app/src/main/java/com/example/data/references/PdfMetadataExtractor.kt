package com.example.data.references

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

/**
 * Extracted bibliographic metadata and page-by-page text for page-level search indexing.
 */
data class ExtractedReferenceMetadata(
    val title: String,
    val authors: String,
    val journal: String,
    val year: String,
    val doi: String,
    val pages: List<ExtractedPdfPage>,
    val pageCount: Int,
    val isCrossRefMatch: Boolean,
    val fileSize: String = "",
    val abstractText: String = "",
    val keywords: String = "",
    val volume: String = "",
    val issue: String = "",
    val pagesRange: String = "",
    val publisher: String = ""
)

/**
 * Mendeley-style scientific PDF metadata extractor and text indexing engine.
 *
 * Architecture:
 * 1. Multi-page text extraction via PdfBox-Android (all pages for FTS, pages 1-2 for metadata).
 * 2. Primary DOI detection via regular expression matching on Pages 1-2.
 * 3. CrossRef REST API client querying metadata by DOI (title, authors, container-title/journal, year).
 * 4. Fallback heuristics (embedded metadata dictionary, top-line heuristics, and font-size analysis).
 */
class PdfMetadataExtractor(private val context: Context) {

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    init {
        try {
            PDFBoxResourceLoader.init(context.applicationContext)
        } catch (t: Throwable) {
            Log.w(TAG, "PDFBoxResourceLoader warning: ${t.message}")
        }
    }

    /**
     * Extracts full-text content for FTS indexing and bibliographic metadata for reference cards.
     */
    suspend fun extract(uri: Uri): Result<ExtractedReferenceMetadata> = withContext(Dispatchers.IO) {
        runCatching {
            val fileName = queryDisplayName(uri) ?: "document_${System.currentTimeMillis()}.pdf"

            // Step 1: Stage sequential SAF stream to a temporary disk file for random access
            val tempFile = File(context.cacheDir, "metadata_stage_${System.currentTimeMillis()}.pdf")
            try {
                val inputStream: InputStream = context.contentResolver.openInputStream(uri)
                    ?: throw IllegalArgumentException("Cannot open stream for URI: $uri")

                inputStream.use { input ->
                    tempFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }

                // Step 2: Load document and extract text
                PDDocument.load(tempFile).use { document ->
                    val totalPages = document.numberOfPages
                    val docInfo = document.documentInformation

                    // 2a. Specifically extract Pages 1 and 2 for DOI & metadata analysis
                    val pages1And2Text = extractPagesText(document, startPage = 1, endPage = minOf(2, totalPages))

                    // 2b. Extract each page as a discrete ExtractedPdfPage for page-level FTS indexing
                    val extractedPages = extractAllPages(document, totalPages)

                    // Step 3: DOI Detection (Primary Strategy)
                    val detectedDoi = detectDoi(pages1And2Text)
                    Log.d(TAG, "Detected DOI: '$detectedDoi' in $fileName")

                    // Step 4: CrossRef API Integration (if DOI exists)
                    var crossRefMetadata: CrossRefResult? = null
                    if (detectedDoi.isNotBlank()) {
                        crossRefMetadata = fetchCrossRefMetadata(detectedDoi)
                    }

                    val fileSizeBytes = tempFile.length()
                    val fileSizeFormatted = formatFileSize(fileSizeBytes)

                    if (crossRefMetadata != null && crossRefMetadata.title.isNotBlank()) {
                        Log.i(TAG, "Successfully enriched from CrossRef: ${crossRefMetadata.title}")
                        val abstractText = crossRefMetadata.abstractText.ifBlank { extractAbstractFromText(pages1And2Text) }
                        val keywords = crossRefMetadata.keywords.ifBlank { extractKeywordsFromText(pages1And2Text) }
                        val publisher = crossRefMetadata.publisher.ifBlank { inferPublisherFromText(pages1And2Text) }

                        ExtractedReferenceMetadata(
                            title = crossRefMetadata.title,
                            authors = crossRefMetadata.authors.ifBlank { "Unknown Author" },
                            journal = crossRefMetadata.journal,
                            year = crossRefMetadata.year,
                            doi = detectedDoi,
                            pages = extractedPages,
                            pageCount = totalPages,
                            isCrossRefMatch = true,
                            fileSize = fileSizeFormatted,
                            abstractText = abstractText,
                            keywords = keywords,
                            volume = crossRefMetadata.volume,
                            issue = crossRefMetadata.issue,
                            pagesRange = crossRefMetadata.pagesRange,
                            publisher = publisher
                        )
                    } else {
                        // Step 5: Fallback Heuristic when DOI is absent or CrossRef lookup fails
                        val fallbackMetadata = extractFallbackMetadata(
                            document = document,
                            page1Text = pages1And2Text,
                            fallbackFileName = fileName,
                            docInfoTitle = docInfo?.title,
                            docInfoAuthor = docInfo?.author
                        )

                        ExtractedReferenceMetadata(
                            title = fallbackMetadata.title,
                            authors = CrossrefMetadataHelper.cleanAuthorAffiliations(fallbackMetadata.authors),
                            journal = fallbackMetadata.journal,
                            year = fallbackMetadata.year,
                            doi = detectedDoi,
                            pages = extractedPages,
                            pageCount = totalPages,
                            isCrossRefMatch = false,
                            fileSize = fileSizeFormatted,
                            abstractText = fallbackMetadata.abstractText,
                            keywords = fallbackMetadata.keywords,
                            volume = fallbackMetadata.volume,
                            issue = fallbackMetadata.issue,
                            pagesRange = fallbackMetadata.pagesRange,
                            publisher = fallbackMetadata.publisher
                        )
                    }
                }
            } finally {
                if (tempFile.exists()) {
                    tempFile.delete()
                }
            }
        }
    }

    /**
     * Extracts text within a specific page range (inclusive).
     */
    private fun extractPagesText(document: PDDocument, startPage: Int, endPage: Int): String {
        return try {
            val stripper = PDFTextStripper().apply {
                sortByPosition = true
                this.startPage = startPage
                this.endPage = endPage
            }
            stripper.getText(document).orEmpty()
        } catch (e: Throwable) {
            Log.w(TAG, "Failed to extract text for pages $startPage..$endPage: ${e.message}")
            ""
        }
    }

    /**
     * Extracts text page-by-page and sanitizes ligatures/line-breaks for SQLite FTS.
     */
    private fun extractAllPages(document: PDDocument, totalPages: Int): List<ExtractedPdfPage> {
        val stripper = PDFTextStripper().apply { sortByPosition = true }
        val pagesList = mutableListOf<ExtractedPdfPage>()

        for (page in 1..totalPages) {
            try {
                stripper.startPage = page
                stripper.endPage = page
                val text = stripper.getText(document).orEmpty()
                val cleanText = cleanTextForIndexing(text)
                if (cleanText.isNotBlank()) {
                    pagesList.add(ExtractedPdfPage(pageNumber = page, text = cleanText))
                }
            } catch (e: Throwable) {
                Log.w(TAG, "Error on page $page: ${e.message}")
            }
        }
        return pagesList
    }

    /**
     * Cleans and normalizes extracted PDF text for optimal SQLite FTS4 indexing:
     * - Normalizes Unicode ligatures (fi, fl, ffi, ffl, ft, st)
     * - Rejoins words broken by hyphenated line breaks (e.g. "poly-\nmer" -> "polymer")
     * - Strips null bytes and non-printable control characters
     * - Collapses multi-spaces while preserving searchable tokens
     */
    fun cleanTextForIndexing(text: String): String {
        if (text.isBlank()) return ""
        return text
            // 1. Normalize unicode ligatures
            .replace("\uFB00", "ff")
            .replace("\uFB01", "fi")
            .replace("\uFB02", "fl")
            .replace("\uFB03", "ffi")
            .replace("\uFB04", "ffl")
            .replace("\uFB05", "ft")
            .replace("\uFB06", "st")
            // 2. Un-hyphenate broken words across linebreaks
            .replace("(?m)(\\b[a-zA-Z]{2,})-\\s*[\\r\\n]+\\s*([a-zA-Z]{2,}\\b)".toRegex(), "$1$2")
            // 3. Remove null bytes and non-printable control characters
            .replace("[\u0000\u200B\uFEFF]".toRegex(), " ")
            .replace("[\\u0001-\\u0008\\u000B\\u000C\\u000E-\\u001F]".toRegex(), " ")
            // 4. Normalize multiple whitespace and linebreaks into clean single spaces
            .replace("\\s+".toRegex(), " ")
            .trim()
    }

    /**
     * Requirement 2: Strict DOI Regex matching on text of Pages 1-2.
     * Evaluates: \b(10\.\d{4,9}/[-._;()/:A-Za-z0-9]+)\b (case-insensitive)
     */
    fun detectDoi(text: String): String {
        return CrossrefMetadataHelper.findDoiInText(text) ?: ""
    }

    /**
     * Requirement 3: CrossRef REST API Integration.
     * Fetches metadata from https://api.crossref.org/works/{doi} and parses JSON.
     */
    private suspend fun fetchCrossRefMetadata(doi: String): CrossRefResult? {
        val result = CrossrefMetadataHelper.fetchMetadataByDoi(doi)
        return result.getOrNull()?.let { meta ->
            CrossRefResult(
                title = meta.title,
                authors = meta.authors,
                journal = meta.journal,
                year = meta.year,
                publisher = meta.publisher,
                abstractText = meta.abstractText,
                keywords = meta.keywords,
                volume = meta.volume,
                issue = meta.issue,
                pagesRange = meta.pagesRange
            )
        }
    }

    /**
     * Requirement 4: Fallback Heuristics.
     *
     * =========================================================================
     * FONT-SIZE HEURISTIC EXPLANATION (When no DOI is found):
     * =========================================================================
     * In academic research papers, document titles are formatted in the largest
     * font point size on Page 1 (e.g., 18pt–24pt), positioned in the upper half
     * before the author list and abstract (typically 10pt–12pt).
     *
     * How to implement this in PdfBox-Android:
     * 1. Subclass `PDFTextStripper` (see [FontSizeTitleExtractor] below).
     * 2. Override `processTextPosition(text: TextPosition)`.
     * 3. For Page 1 (`getCurrentPageNo() == 1`), evaluate `text.fontSizeInPt`.
     * 4. Record the glyphs associated with the highest font size into a buffer.
     * 5. The largest text run in the top half of the page is selected as the Title.
     * 6. The immediately subsequent text run (with smaller font size, e.g. 11pt)
     *    located prior to the "Abstract" heading is extracted as the Authors.
     * =========================================================================
     */
    private fun extractFallbackMetadata(
        document: PDDocument,
        page1Text: String,
        fallbackFileName: String,
        docInfoTitle: String?,
        docInfoAuthor: String?
    ): FallbackResult {
        // Attempt Font-Size Heuristic on Page 1 first
        val fontSizeTitle = try {
            val titleExtractor = FontSizeTitleExtractor()
            titleExtractor.extractLargestTextOnPage1(document)
        } catch (_: Throwable) {
            ""
        }

        // Title Selection Hierarchy:
        // 1. Font-size heuristic title (if length is plausible for an article title and not a header)
        // 2. Embedded PDF Document Information title (if not generic/empty)
        // 3. First non-metadata line from page 1 matching academic title criteria
        // 4. File name
        val title = when {
            fontSizeTitle.isNotBlank() && fontSizeTitle.length in 15..250 && !isInvalidTitleLine(fontSizeTitle) -> fontSizeTitle
            !docInfoTitle.isNullOrBlank() && !docInfoTitle.equals("untitled", ignoreCase = true) && !isInvalidTitleLine(docInfoTitle) -> cleanMetadata(docInfoTitle)
            else -> inferTitleFromText(page1Text, fallbackFileName)
        }

        val authors = if (!docInfoAuthor.isNullOrBlank()) {
            CrossrefMetadataHelper.cleanAuthorAffiliations(docInfoAuthor)
        } else {
            inferAuthorsFromText(page1Text)
        }

        val year = extractYearFromText(page1Text)
        val journal = inferJournalFromText(page1Text)
        val publisher = inferPublisherFromText(page1Text)
        val abstractText = extractAbstractFromText(page1Text)
        val keywords = extractKeywordsFromText(page1Text)

        return FallbackResult(
            title = title,
            authors = authors,
            journal = journal,
            year = year,
            publisher = publisher,
            abstractText = abstractText,
            keywords = keywords
        )
    }

    private fun isInvalidTitleLine(line: String): Boolean {
        val trimmed = line.trim()
        if (trimmed.length < 12) return true
        val lower = trimmed.lowercase()

        // Strict section header blacklists that prevent titles like "1 Abstracts", "Introduction", etc.
        val headerPatterns = listOf(
            "^\\d+[-.\\s]*abstracts?$",
            "^abstracts?$",
            "^introduction$",
            "^contents$",
            "^table of contents$",
            "^front matter$",
            "^back matter$",
            "^index$",
            "^keywords?$",
            "^authors?$",
            "^review article$",
            "^research article$",
            "^original article$",
            "^full length article$",
            "^short communication$",
            "^graphical abstract$",
            "^editorial$",
            "^commentary$"
        )

        for (pattern in headerPatterns) {
            if (trimmed.matches(Regex(pattern, RegexOption.IGNORE_CASE))) return true
        }

        if (lower.startsWith("http") || lower.startsWith("doi") ||
            lower.contains("issn") || lower.contains("isbn") ||
            lower.contains("all rights reserved") ||
            lower.contains("sciencedirect") || lower.contains("elsevier") ||
            lower.contains("springer") || lower.contains("wiley") ||
            lower.contains("received ") || lower.contains("accepted ") ||
            lower.contains("published online") || lower.contains("article in press")
        ) return true

        return false
    }

    private fun inferTitleFromText(text: String, fallbackFileName: String): String {
        val lines = text.lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() && !isInvalidTitleLine(it) }
            .toList()

        for (line in lines.take(6)) {
            if (line.length in 15..220 && !line.contains("@")) {
                return cleanMetadata(line)
            }
        }
        return lines.firstOrNull() ?: fallbackFileName.substringBeforeLast(".")
            .replace("_", " ").replace("-", " ").trim()
    }

    private fun inferAuthorsFromText(text: String): String {
        val lines = text.lines().map { it.trim() }.filter { it.isNotBlank() }
        for (i in 1..minOf(12, lines.lastIndex)) {
            val line = lines[i]
            if (line.contains("Department", ignoreCase = true) ||
                line.contains("University", ignoreCase = true) ||
                line.contains("Faculty", ignoreCase = true) ||
                line.contains("Laboratory", ignoreCase = true) ||
                line.contains("Institute", ignoreCase = true) ||
                line.contains("Abstract", ignoreCase = true)
            ) {
                val candidate = lines.getOrNull(i - 1)
                if (candidate != null && candidate.length in 4..160 && (candidate.contains(",") || candidate.contains("&") || candidate.contains(" and "))) {
                    return CrossrefMetadataHelper.cleanAuthorAffiliations(candidate)
                }
            }
        }
        return "Unknown Author"
    }

    private fun formatFileSize(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1.0) {
            "%.1f MB".format(Locale.US, mb)
        } else {
            val kb = bytes / 1024.0
            "%.0f KB".format(Locale.US, kb)
        }
    }

    private fun extractYearFromText(text: String): String {
        val matcher = Pattern.compile("\\b(19|20)\\d{2}\\b").matcher(text.take(2000))
        return if (matcher.find()) matcher.group(0).orEmpty() else ""
    }

    private fun inferJournalFromText(text: String): String {
        val sample = text.take(1500)
        val knownJournals = listOf(
            "Nature", "Science", "Cell", "ACS Nano", "J. Am. Chem. Soc.",
            "Chemical Science", "Angewandte Chemie", "Advanced Materials",
            "Physical Review Letters", "Biomaterials", "Polymer Chemistry"
        )
        for (j in knownJournals) {
            if (sample.contains(j, ignoreCase = true)) return j
        }
        return ""
    }

    private fun extractAbstractFromText(text: String): String {
        val pattern = Pattern.compile(
            "(?i)\\babstract[:.\\s\\n]+(.*?)(?=\\b(?:keywords?|key\\s*words?|index\\s*terms?|1\\.?\\s+introduction|introduction)\\b|\\n\\s*\\n\\s*\\n)",
            Pattern.DOTALL
        )
        val matcher = pattern.matcher(text)
        if (matcher.find()) {
            val candidate = matcher.group(1).orEmpty().replace("\\s+".toRegex(), " ").trim()
            if (candidate.length in 40..3500) {
                return candidate
            }
        }
        return ""
    }

    private fun extractKeywordsFromText(text: String): String {
        val pattern = Pattern.compile(
            "(?i)\\b(?:keywords?|key\\s*words?|index\\s*terms?)[:.\\s\\n]+(.*?)(?=\\b(?:1\\.?\\s+introduction|introduction|pacs|contents?|doi|received)\\b|\\n\\s*\\n)",
            Pattern.DOTALL
        )
        val matcher = pattern.matcher(text)
        if (matcher.find()) {
            val candidate = matcher.group(1).orEmpty().replace("\\s+".toRegex(), " ").trim()
                .trimEnd('.', ';', ',')
            if (candidate.length in 5..350) {
                return candidate
            }
        }
        return ""
    }

    private fun inferPublisherFromText(text: String): String {
        val sample = text.take(2000).lowercase()
        return when {
            sample.contains("elsevier") || sample.contains("sciencedirect") -> "Elsevier"
            sample.contains("springer") || sample.contains("nature portfolio") -> "Springer Nature"
            sample.contains("american chemical society") || sample.contains("acs publications") -> "ACS"
            sample.contains("wiley") -> "Wiley"
            sample.contains("ieee") -> "IEEE"
            sample.contains("royal society of chemistry") || sample.contains("rsc publishing") -> "RSC"
            sample.contains("mdpi") -> "MDPI"
            sample.contains("frontiers") -> "Frontiers"
            sample.contains("plos") -> "PLOS"
            sample.contains("oxford university press") -> "Oxford University Press"
            else -> ""
        }
    }

    private fun cleanMetadata(value: String): String {
        return value.replace("\r", " ").replace("\n", " ").replace("\\s+".toRegex(), " ").trim()
    }

    private fun queryDisplayName(uri: Uri): String? {
        return try {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx != -1) cursor.getString(idx) else null
                } else null
            }
        } catch (_: Exception) {
            null
        }
    }

    private data class CrossRefResult(
        val title: String,
        val authors: String,
        val journal: String,
        val year: String,
        val publisher: String = "",
        val abstractText: String = "",
        val keywords: String = "",
        val volume: String = "",
        val issue: String = "",
        val pagesRange: String = ""
    )

    private data class FallbackResult(
        val title: String,
        val authors: String,
        val journal: String,
        val year: String,
        val publisher: String = "",
        val abstractText: String = "",
        val keywords: String = "",
        val volume: String = "",
        val issue: String = "",
        val pagesRange: String = ""
    )

    companion object {
        private const val TAG = "PdfMetadataExtractor"
    }
}

/**
 * Concrete PdfBox-Android Font-Size Title Extractor.
 *
 * Scans Page 1 text positions and accumulates glyphs formatted with the maximum font size
 * to identify academic titles formatted with dominant display typefaces.
 */
class FontSizeTitleExtractor : PDFTextStripper() {

    private var maxFontSize = 0f
    private val largestTextRuns = mutableListOf<Pair<Float, String>>()
    private val currentRunBuilder = StringBuilder()
    private var currentRunFontSize = 0f

    init {
        sortByPosition = true
        startPage = 1
        endPage = 1
    }

    fun extractLargestTextOnPage1(document: PDDocument): String {
        maxFontSize = 0f
        largestTextRuns.clear()
        currentRunBuilder.clear()
        currentRunFontSize = 0f

        getText(document)
        flushCurrentRun()

        // Filter text runs matching the maximum font size (with a 0.5pt tolerance)
        val titleCandidates = largestTextRuns.filter { it.first >= maxFontSize - 0.5f }
            .map { it.second.trim() }
            .filter { it.length > 5 && !it.startsWith("http", ignoreCase = true) }

        return titleCandidates.joinToString(" ").replace("\\s+".toRegex(), " ").trim()
    }

    override fun processTextPosition(text: TextPosition) {
        val fontSize = text.fontSizeInPt

        if (fontSize > maxFontSize) {
            maxFontSize = fontSize
        }

        if (Math.abs(fontSize - currentRunFontSize) < 0.5f) {
            currentRunBuilder.append(text.unicode)
        } else {
            flushCurrentRun()
            currentRunFontSize = fontSize
            currentRunBuilder.append(text.unicode)
        }

        super.processTextPosition(text)
    }

    private fun flushCurrentRun() {
        if (currentRunBuilder.isNotBlank()) {
            largestTextRuns.add(Pair(currentRunFontSize, currentRunBuilder.toString()))
            currentRunBuilder.clear()
        }
    }
}
