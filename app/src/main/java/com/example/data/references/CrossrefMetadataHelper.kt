package com.example.data.references

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

/**
 * High-fidelity academic metadata fetched from the Crossref REST API.
 */
data class CrossrefMetadata(
    val doi: String,
    val title: String,
    val authors: String,
    val journal: String,
    val year: String,
    val publisher: String = "",
    val rawAuthorList: List<String> = emptyList(),
    val abstractText: String = "",
    val keywords: String = "",
    val volume: String = "",
    val issue: String = "",
    val pagesRange: String = ""
)

/**
 * Mendeley-style DOI extractor and Crossref REST API network client.
 *
 * Adheres to Crossref's Polite Pool requirement by providing a polite User-Agent header
 * including contact mailto, ensuring higher rate limits and reliable metadata resolution.
 */
object CrossrefMetadataHelper {

    private const val TAG = "CrossrefMetadataHelper"
    private const val CROSSREF_BASE_URL = "https://api.crossref.org/works/"
    private const val CONTACT_EMAIL = "abolfazl74x@gmail.com"
    private const val USER_AGENT = "LabCalculator-ReferenceCenter/1.0 (mailto:$CONTACT_EMAIL)"

    /**
     * Strict DOI pattern matching academic DOIs:
     * \b(10\.\d{4,9}/[-._;()/:A-Za-z0-9]+)\b (case-insensitive)
     */
    private val DOI_PATTERN = Pattern.compile(
        "\\b(10\\.\\d{4,9}/[-._;()/:A-Za-z0-9]+)\\b",
        Pattern.CASE_INSENSITIVE
    )

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    /**
     * Scans the provided text (typically pages 1-2 of a PDF) and extracts the primary academic DOI.
     * Uses multi-strategy parsing to handle real-world PDF text stripping artifacts:
     * 1. Direct regex match
     * 2. Whitespace/line-break normalized match
     * 3. Prefix-based keyword lookup (doi:, https://doi.org/, dx.doi.org/)
     */
    fun findDoiInText(text: String): String? {
        if (text.isBlank()) return null

        // 1. Direct standard search
        val matcher = DOI_PATTERN.matcher(text)
        if (matcher.find()) {
            val candidate = cleanDoi(matcher.group(1).orEmpty())
            if (candidate.isNotBlank() && candidate.length > 7) {
                return candidate
            }
        }

        // 2. Normalize common PDF text stripping breaks: e.g. "10.1016/\n j.biomaterials" or "10. 1016 /"
        val normalized = text
            .replace("(?i)https?://(?:dx\\.)?doi\\.org/\\s*".toRegex(), "doi:10.")
            .replace("(?i)doi\\s*[:\\.]?\\s*10\\.".toRegex(), "doi:10.")
            .replace("(10\\.\\d{4,9})\\s*/\\s*".toRegex(), "$1/")
            .replace("(?i)(10\\.\\d{4,9}/[^\\s\n\r]+)[\n\r]+\\s*([a-zA-Z0-9.-]+)".toRegex(), "$1$2")

        val normMatcher = DOI_PATTERN.matcher(normalized)
        if (normMatcher.find()) {
            val candidate = cleanDoi(normMatcher.group(1).orEmpty())
            if (candidate.isNotBlank() && candidate.length > 7) {
                return candidate
            }
        }

        // 3. Fallback: Search after "doi" or "DOI" keyword
        val doiIndex = text.indexOf("doi", ignoreCase = true)
        if (doiIndex != -1) {
            val sub = text.substring(doiIndex, minOf(text.length, doiIndex + 140))
            val subMatcher = Pattern.compile("10\\.\\d{4,9}/[^\\s\"<>]+", Pattern.CASE_INSENSITIVE).matcher(sub)
            if (subMatcher.find()) {
                val candidate = cleanDoi(subMatcher.group(0).orEmpty())
                if (candidate.isNotBlank()) return candidate
            }
        }

        return null
    }

    /**
     * Cleans common trailing punctuation and URL artifacts from a detected DOI.
     */
    fun cleanDoi(rawDoi: String): String {
        return rawDoi.trim()
            .removePrefix("https://doi.org/")
            .removePrefix("http://doi.org/")
            .removePrefix("http://dx.doi.org/")
            .removePrefix("https://dx.doi.org/")
            .removePrefix("doi.org/")
            .removePrefix("doi:")
            .removePrefix("DOI:")
            .trim()
            .trimEnd('.', ',', ';', ')', '}', ']', '/', ':', '>', '\'', '\"')
    }

    /**
     * Sanitizes author names extracted from PDFs to remove footnote/superscript artifacts,
     * such as "Chunyin Lu a", "Jianhui Qiu a*", "Cuicui Dinga" -> "Chunyin Lu, Jianhui Qiu, Cuicui Ding"
     */
    fun cleanAuthorAffiliations(rawAuthors: String): String {
        if (rawAuthors.isBlank() || rawAuthors.equals("Unknown Author", ignoreCase = true)) {
            return "Unknown Author"
        }

        val tokens = rawAuthors.split(Regex("[,;&]"))
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val cleaned = tokens.map { token ->
            var name = token
                // Remove email addresses
                .replace(Regex("<[^>]+>|\\S+@\\S+"), "")
                // Remove bracketed numbers like [1] or (1,2)
                .replace(Regex("\\[[^\\]]+\\]|\\([^\\)]+\\)"), "")
                // Remove footnote symbols: *, †, ‡, §, #
                .replace(Regex("[*†‡§#]+"), "")
                // Remove trailing standalone affiliation letters/digits e.g. "Lu a", "Qiu a", "Smith 1", "Wang b"
                .replace(Regex("\\s+[a-zA-Z0-9]{1,2}$"), "")
                .trim()

            // Remove trailing single lowercase letter glued to word if preceded by lowercase pinyin (e.g. "Dinga" -> "Ding")
            if (name.length > 5 && name.endsWith("a") &&
                (name.endsWith("nga") || name.endsWith("ana") || name.endsWith("ua"))
            ) {
                name = name.dropLast(1)
            }

            name
        }.filter { it.length >= 2 && !it.contains("department", ignoreCase = true) && !it.contains("university", ignoreCase = true) }

        return formatAuthorsReadable(cleaned)
    }

    /**
     * Asynchronously queries Crossref for academic work metadata matching the given DOI.
     * Returns a [Result] containing [CrossrefMetadata] or failure on network/parsing issues.
     */
    suspend fun fetchMetadataByDoi(doi: String): Result<CrossrefMetadata> = withContext(Dispatchers.IO) {
        val cleanDoi = cleanDoi(doi)
        if (cleanDoi.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("DOI cannot be blank"))
        }

        runCatching {
            val encodedDoi = URLEncoder.encode(cleanDoi, "UTF-8")
            val requestUrl = "$CROSSREF_BASE_URL$encodedDoi"

            val request = Request.Builder()
                .url(requestUrl)
                .header("User-Agent", USER_AGENT)
                .header("Accept", "application/json")
                .get()
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val code = response.code
                    throw IllegalStateException("Crossref API responded with HTTP $code for DOI $cleanDoi")
                }

                val responseBody = response.body?.string()
                    ?: throw IllegalStateException("Empty response body from Crossref API")

                parseCrossrefJsonResponse(cleanDoi, responseBody)
            }
        }
    }

    /**
     * Parses the JSON payload from api.crossref.org/works/{doi}.
     */
    fun parseCrossrefJsonResponse(doi: String, jsonString: String): CrossrefMetadata {
        val root = JSONObject(jsonString)
        val message = root.optJSONObject("message")
            ?: throw IllegalArgumentException("Missing 'message' object in Crossref JSON response")

        // 1. Title Extraction
        val titleArray = message.optJSONArray("title")
        val rawTitle = if (titleArray != null && titleArray.length() > 0) {
            titleArray.optString(0)
        } else {
            message.optString("title", "")
        }
        val title = cleanHtmlAndWhitespace(rawTitle)

        // 2. Authors Extraction & Formatting (e.g. "Smith et al." or "First Author, Second Author")
        val authorArray = message.optJSONArray("author")
        val formattedAuthorsList = mutableListOf<String>()

        if (authorArray != null) {
            for (i in 0 until authorArray.length()) {
                val authorObj = authorArray.optJSONObject(i) ?: continue
                val given = authorObj.optString("given", "").trim()
                val family = authorObj.optString("family", "").trim()
                val fullName = when {
                    given.isNotBlank() && family.isNotBlank() -> "$given $family"
                    family.isNotBlank() -> family
                    given.isNotBlank() -> given
                    else -> authorObj.optString("name", "").trim()
                }
                if (fullName.isNotBlank()) {
                    formattedAuthorsList.add(cleanHtmlAndWhitespace(fullName))
                }
            }
        }

        val readableAuthors = formatAuthorsReadable(formattedAuthorsList)

        // 3. Journal / Container Title
        val containerArray = message.optJSONArray("container-title")
        val rawJournal = if (containerArray != null && containerArray.length() > 0) {
            containerArray.optString(0)
        } else {
            message.optString("container-title", "")
        }
        val journal = cleanHtmlAndWhitespace(rawJournal)

        // 4. Publication Year Extraction
        val year = extractYearFromCrossrefMessage(message)

        // 5. Publisher
        val publisher = cleanHtmlAndWhitespace(message.optString("publisher", ""))

        // 6. Abstract (Crossref often provides JATS XML / HTML formatted abstract)
        val rawAbstract = message.optString("abstract", "")
        val abstractText = cleanAbstractXml(rawAbstract)

        // 7. Subject / Keywords list
        val subjectArray = message.optJSONArray("subject")
        val keywordsList = mutableListOf<String>()
        if (subjectArray != null) {
            for (i in 0 until subjectArray.length()) {
                val kw = subjectArray.optString(i, "").trim()
                if (kw.isNotBlank()) keywordsList.add(cleanHtmlAndWhitespace(kw))
            }
        }
        val keywords = keywordsList.joinToString(", ")

        // 8. Citation info: Volume, Issue, Pages
        val volume = cleanHtmlAndWhitespace(message.optString("volume", ""))
        val issue = cleanHtmlAndWhitespace(message.optString("issue", ""))
        val pagesRange = cleanHtmlAndWhitespace(message.optString("page", ""))

        return CrossrefMetadata(
            doi = doi,
            title = title,
            authors = readableAuthors,
            journal = journal,
            year = year,
            publisher = publisher,
            rawAuthorList = formattedAuthorsList,
            abstractText = abstractText,
            keywords = keywords,
            volume = volume,
            issue = issue,
            pagesRange = pagesRange
        )
    }

    /**
     * Formats an author list into standard academic citation style:
     * - 1 Author: "John Smith"
     * - 2 Authors: "John Smith, Jane Doe"
     * - 3+ Authors: "John Smith et al."
     */
    fun formatAuthorsReadable(authors: List<String>): String {
        return when {
            authors.isEmpty() -> "Unknown Author"
            authors.size == 1 -> authors[0]
            authors.size == 2 -> "${authors[0]}, ${authors[1]}"
            else -> "${authors[0]} et al."
        }
    }

    /**
     * Extracts publication year from Crossref message JSON.
     * Prioritizes published-print, published-online, and issued date-parts.
     */
    private fun extractYearFromCrossrefMessage(message: JSONObject): String {
        val dateCandidates = listOfNotNull(
            message.optJSONObject("published-print"),
            message.optJSONObject("published-online"),
            message.optJSONObject("issued"),
            message.optJSONObject("created")
        )

        for (dateObj in dateCandidates) {
            val dateParts = dateObj.optJSONArray("date-parts") ?: continue
            if (dateParts.length() > 0) {
                val firstPart = dateParts.optJSONArray(0) ?: continue
                if (firstPart.length() > 0) {
                    val yearInt = firstPart.optInt(0, 0)
                    if (yearInt in 1700..2100) {
                        return yearInt.toString()
                    }
                }
            }
        }
        return ""
    }

    private fun cleanHtmlAndWhitespace(text: String): String {
        return text
            .replace("<[^>]*>".toRegex(), "")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&nbsp;", " ")
            .replace("\r", " ")
            .replace("\n", " ")
            .replace("\\s+".toRegex(), " ")
            .trim()
    }

    /**
     * Cleans JATS XML / HTML tags (e.g. <jats:p>, <jats:title>Abstract</jats:title>)
     * commonly returned in Crossref API abstract payloads.
     */
    fun cleanAbstractXml(rawAbstract: String): String {
        if (rawAbstract.isBlank()) return ""
        return rawAbstract
            .replace("(?i)<jats:title>\\s*abstract\\s*</jats:title>".toRegex(), "")
            .replace("(?i)<title>\\s*abstract\\s*</title>".toRegex(), "")
            .replace("<[^>]*>".toRegex(), " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&nbsp;", " ")
            .replace("\r", " ")
            .replace("\n", " ")
            .replace("\\s+".toRegex(), " ")
            .trim()
    }
}
