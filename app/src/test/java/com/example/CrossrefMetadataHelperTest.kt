package com.example

import com.example.data.references.CrossrefMetadataHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CrossrefMetadataHelperTest {

    @Test
    fun testFindDoiInText() {
        val sampleTextWithDoi = """
            Journal of Controlled Release 328 (2020) 920–934
            Contents lists available at ScienceDirect
            https://doi.org/10.1016/j.jconrel.2020.10.027.
            Received 1 August 2020; Accepted 12 October 2020
            Hydrogels for targeted drug delivery systems
        """.trimIndent()

        val extracted = CrossrefMetadataHelper.findDoiInText(sampleTextWithDoi)
        assertEquals("10.1016/j.jconrel.2020.10.027", extracted)
    }

    @Test
    fun testFindDoiWithVariousPrefixesAndPunctuation() {
        val cases = listOf(
            "doi: 10.1038/s41586-020-2649-2;" to "10.1038/s41586-020-2649-2",
            "(10.1021/acs.nanolett.9b04500)" to "10.1021/acs.nanolett.9b04500",
            "DOI: 10.1126/science.abc1234," to "10.1126/science.abc1234",
            "Available at https://doi.org/10.1002/anie.202105123." to "10.1002/anie.202105123"
        )

        for ((input, expected) in cases) {
            val result = CrossrefMetadataHelper.findDoiInText(input)
            assertEquals("Expected $expected for input $input", expected, result)
        }
    }

    @Test
    fun testFindDoiReturnsNullWhenNonePresent() {
        val textWithoutDoi = "This is a general lab report about titration with no DOI anywhere."
        val result = CrossrefMetadataHelper.findDoiInText(textWithoutDoi)
        assertNull(result)
    }

    @Test
    fun testFormatAuthorsReadable() {
        // Single author
        assertEquals("Alice Smith", CrossrefMetadataHelper.formatAuthorsReadable(listOf("Alice Smith")))

        // Two authors
        assertEquals("Alice Smith, Bob Jones", CrossrefMetadataHelper.formatAuthorsReadable(listOf("Alice Smith", "Bob Jones")))

        // 3+ authors -> Mendeley style First Author et al.
        assertEquals("Alice Smith et al.", CrossrefMetadataHelper.formatAuthorsReadable(listOf("Alice Smith", "Bob Jones", "Carol White")))
    }

    @Test
    fun testParseCrossrefJsonResponse() {
        val sampleCrossrefJson = """
            {
              "status": "ok",
              "message-type": "work",
              "message": {
                "title": [
                  "<i>Injectable</i> Hydrogels for <b>Biomedical</b> Applications &amp; Therapy"
                ],
                "author": [
                  {
                    "given": "John",
                    "family": "Smith",
                    "sequence": "first"
                  },
                  {
                    "given": "Jane",
                    "family": "Doe",
                    "sequence": "additional"
                  },
                  {
                    "given": "Robert",
                    "family": "Taylor",
                    "sequence": "additional"
                  }
                ],
                "container-title": [
                  "Biomaterials"
                ],
                "issued": {
                  "date-parts": [
                    [
                      2021,
                      5,
                      12
                    ]
                  ]
                },
                "publisher": "Elsevier BV",
                "volume": "328",
                "issue": "4",
                "page": "920-934",
                "subject": ["Biomaterials", "Polymer Chemistry"],
                "abstract": "<jats:title>Abstract</jats:title><jats:p>Hydrogels with controlled crosslinking kinetics show enhanced mechanical integrity.</jats:p>"
              }
            }
        """.trimIndent()

        val parsed = CrossrefMetadataHelper.parseCrossrefJsonResponse("10.1016/j.biomaterials.2021.120789", sampleCrossrefJson)

        assertEquals("10.1016/j.biomaterials.2021.120789", parsed.doi)
        assertEquals("Injectable Hydrogels for Biomedical Applications & Therapy", parsed.title)
        assertEquals("John Smith et al.", parsed.authors)
        assertEquals("Biomaterials", parsed.journal)
        assertEquals("2021", parsed.year)
        assertEquals("Elsevier BV", parsed.publisher)
        assertEquals("328", parsed.volume)
        assertEquals("4", parsed.issue)
        assertEquals("920-934", parsed.pagesRange)
        assertEquals("Biomaterials, Polymer Chemistry", parsed.keywords)
        assertEquals("Hydrogels with controlled crosslinking kinetics show enhanced mechanical integrity.", parsed.abstractText)
        assertEquals(3, parsed.rawAuthorList.size)
        assertEquals("John Smith", parsed.rawAuthorList[0])
    }

    @Test
    fun testCleanAbstractXml() {
        val jatsXml = "<jats:title>Abstract</jats:title><jats:p>Synthesis of &lt;b&gt;novel&lt;/b&gt; catalysts &amp; polymers.</jats:p>"
        val cleaned = CrossrefMetadataHelper.cleanAbstractXml(jatsXml)
        assertEquals("Synthesis of <b>novel</b> catalysts & polymers.", cleaned)
    }
}
