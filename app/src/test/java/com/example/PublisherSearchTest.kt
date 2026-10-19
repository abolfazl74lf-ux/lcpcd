package com.example

import androidx.compose.ui.graphics.Color
import com.example.ui.references.AcademicPublisher
import com.example.ui.references.DefaultPublishers
import com.example.ui.references.PublisherSearchUiState
import com.example.ui.references.PublisherSearchViewModel
import com.example.ui.references.SearchOperator
import com.example.ui.references.SearchRoutingMode
import com.example.ui.references.buildSearchUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URLEncoder

class PublisherSearchTest {

    @Test
    fun testBuildSearchUrlWithoutQuotes() {
        val publisher = AcademicPublisher(
            id = "sciencedirect",
            name = "ScienceDirect (Elsevier)",
            shortName = "ScienceDirect",
            domain = "www.sciencedirect.com",
            internalSearchUrl = "https://www.sciencedirect.com/search?qs=",
            brandColor = Color(0xFFFF6D00),
            category = "Multidisciplinary"
        )

        val operators = listOf(
            SearchOperator(
                id = "pdf",
                label = "PDF Only",
                operatorSyntax = "filetype:pdf"
            )
        )

        val result = buildSearchUrl(
            query = "hydrogel",
            publisher = publisher,
            selectedOperatorIds = listOf("pdf"),
            operatorsList = operators,
            mode = SearchRoutingMode.GOOGLE_SITE_SEARCH
        )

        // Verify the exact query format: hydrogel site:www.sciencedirect.com filetype:pdf
        val expectedQuery = "hydrogel site:www.sciencedirect.com filetype:pdf"
        assertEquals(expectedQuery, result.displayQuery)
        assertFalse("Query should not contain double quotes around keyword", result.displayQuery.contains("\"hydrogel\""))

        // Verify URL encoding using java.net.URLEncoder.encode(expectedQuery, "UTF-8")
        val expectedEncoded = URLEncoder.encode(expectedQuery, "UTF-8")
        val expectedUrl = "https://www.google.com/search?q=$expectedEncoded"
        assertEquals(expectedUrl, result.finalUrl)
    }

    @Test
    fun testViewModelSearchStringWithoutQuotesByDefault() {
        val state = PublisherSearchUiState(
            keywords = "hydrogel",
            isExactMatch = false,
            selectedPublisher = DefaultPublishers.scienceDirect,
            fileType = "pdf",
            isFileTypeActive = true
        )

        val query = PublisherSearchViewModel.buildSearchString(state)
        assertEquals("hydrogel site:www.sciencedirect.com filetype:pdf", query)
        assertFalse(query.contains("\"hydrogel\""))
    }

    @Test
    fun testViewModelExactMatchAddsQuotes() {
        val state = PublisherSearchUiState(
            keywords = "hydrogel synthesis",
            isExactMatch = true,
            selectedPublisher = DefaultPublishers.scienceDirect,
            fileType = "pdf",
            isFileTypeActive = true
        )

        val query = PublisherSearchViewModel.buildSearchString(state)
        assertEquals("\"hydrogel synthesis\" site:www.sciencedirect.com filetype:pdf", query)
        assertTrue(query.contains("\"hydrogel synthesis\""))
    }

    @Test
    fun testViewModelWithOrAndExcludeOperators() {
        val state = PublisherSearchUiState(
            keywords = "hydrogel",
            isExactMatch = false,
            isOrActive = true,
            orTerm = "polymer",
            isExcludeActive = true,
            excludedTerm = "review",
            selectedPublisher = DefaultPublishers.springer,
            fileType = "pdf",
            isFileTypeActive = true
        )

        val query = PublisherSearchViewModel.buildSearchString(state)
        assertEquals("hydrogel OR polymer -review site:link.springer.com filetype:pdf", query)
    }

    @Test
    fun testEnglishExplanationRules() {
        val state = PublisherSearchUiState(
            keywords = "MOF",
            isExactMatch = true,
            isOrActive = true,
            orTerm = "COF",
            isExcludeActive = true,
            excludedTerm = "review",
            selectedPublisher = DefaultPublishers.acs,
            fileType = "pdf",
            isFileTypeActive = true
        )

        val (bullets, summary) = PublisherSearchViewModel.generateExplanation(state)

        // Rule 2: Searching for: [keywords]
        assertTrue("Must include base keyword rule", bullets.contains("Searching for: MOF"))

        // Rule 3: Exact match required for: [word]
        assertTrue("Must include exact match rule", bullets.contains("Exact match required for: \"MOF\""))

        // Rule 4: Results must contain at least one of these terms.
        assertTrue("Must include OR rule", bullets.contains("Results must contain at least one of these terms."))

        // Rule 5: Restricted exclusively to the domain: [Publisher/URL]
        assertTrue("Must include site domain rule", bullets.contains("Restricted exclusively to the domain: pubs.acs.org"))

        // Rule 6: Filtering for downloadable [fileType] documents only.
        assertTrue("Must include filetype rule", bullets.contains("Filtering for downloadable PDF documents only."))

        // Rule 7: Excluding any results containing the word: [excludedWord]
        assertTrue("Must include exclude rule", bullets.contains("Excluding any results containing the word: review"))

        // Rule 8: Summary Paragraph format
        assertTrue("Summary must start with In summary", summary.startsWith("In summary:"))
        assertTrue("Summary must reference PDF documents", summary.contains("PDF documents"))
        assertTrue("Summary must reference publisher name", summary.contains("ACS"))
        assertTrue("Summary must reference keywords", summary.contains("MOF"))
        assertTrue("Summary must reference exclusion", summary.contains("review"))
    }
}
