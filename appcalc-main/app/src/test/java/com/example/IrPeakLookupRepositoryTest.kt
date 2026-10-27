package com.example

import com.example.data.ir.IrMarker
import com.example.data.ir.IrPeakLookupRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.math.abs

class IrPeakLookupRepositoryTest {

    private lateinit var repository: IrPeakLookupRepository

    @Before
    fun setUp() {
        repository = IrPeakLookupRepository()
    }

    @Test
    fun testFindMatchesReturnsExpectedFunctionalGroups() {
        // Carbonyl ketone peak at 1715 cm⁻¹
        val matches1715 = repository.findMatches(1715f, toleranceCm = 10f)
        assertTrue("Matches should contain carbonyl groups for 1715 cm⁻¹", matches1715.isNotEmpty())
        assertTrue(
            "Matches should contain Aliphatic Ketone",
            matches1715.any { it.name.contains("Ketone") }
        )

        // Broad O-H peak around 3350 cm⁻¹
        val matches3350 = repository.findMatches(3350f, toleranceCm = 25f)
        assertTrue("Matches for 3350 cm⁻¹ should include H-bonded alcohol or amine", matches3350.isNotEmpty())
        assertTrue(
            "Matches should contain Alcohol / Phenol",
            matches3350.any { it.name.contains("Alcohol") }
        )

        // Nitrile C≡N at 2250 cm⁻¹
        val matches2250 = repository.findMatches(2250f, toleranceCm = 5f)
        assertTrue("Matches should identify Nitrile at 2250 cm⁻¹", matches2250.any { it.name.contains("Nitrile") })
    }

    @Test
    fun testMatchesAreSortedByProximityToRangeCenter() {
        // Query near center of Aliphatic Ketone (range 1705 - 1725, center = 1715)
        val matches = repository.findMatches(1715f, toleranceCm = 25f)
        assertTrue(matches.size >= 2)

        for (i in 0 until matches.size - 1) {
            val distCurrent = abs(1715f - ((matches[i].minWavenumber + matches[i].maxWavenumber) / 2f))
            val distNext = abs(1715f - ((matches[i + 1].minWavenumber + matches[i + 1].maxWavenumber) / 2f))
            assertTrue(
                "Results must be sorted by distance to center: $distCurrent <= $distNext",
                distCurrent <= distNext
            )
        }
    }

    @Test
    fun testToleranceExpansionEncompassesNearBoundaryPeaks() {
        // Aliphatic Ketone is 1705 - 1725.
        // At 1700 cm⁻¹:
        // With tolerance 0, it should NOT match.
        val matchesZeroTol = repository.findMatches(1700f, toleranceCm = 0f)
        assertFalse(matchesZeroTol.any { it.name == "Aliphatic Ketone (C=O)" })

        // With tolerance 10, 1700 is within [1705 - 10, 1725 + 10] = [1695, 1735], so it SHOULD match!
        val matchesWithTol = repository.findMatches(1700f, toleranceCm = 10f)
        assertTrue(matchesWithTol.any { it.name == "Aliphatic Ketone (C=O)" })
    }

    @Test
    fun testMatchMarkerAndMatchMarkers() {
        val marker1 = IrMarker(id = "m1", normalizedX = 0.5f, wavenumber = 1715f)
        val marker2 = IrMarker(id = "m2", normalizedX = 0.2f, wavenumber = 2900f)

        val singleMatch = repository.matchMarker(marker1, toleranceCm = 15f)
        assertEquals("m1", singleMatch.marker.id)
        assertTrue(singleMatch.matchedGroups.isNotEmpty())

        val batchMatches = repository.matchMarkers(listOf(marker1, marker2))
        assertEquals(2, batchMatches.size)
        assertEquals("m1", batchMatches[0].marker.id)
        assertEquals("m2", batchMatches[1].marker.id)
        assertTrue(batchMatches[1].matchedGroups.any { it.name.contains("Alkane") })
    }

    @Test
    fun testSearchFunctionalGroupsByNameOrAssignment() {
        val carbonyls = repository.searchGroups("carbonyl")
        assertTrue("Search for 'carbonyl' should yield multiple groups", carbonyls.size >= 4)

        val ohSearch = repository.searchGroups("O-H")
        assertTrue(ohSearch.isNotEmpty())
    }

    @Test
    fun testZeroMatchesForFarOutOfBoundsQuery() {
        val matches = repository.findMatches(8000f, toleranceCm = 10f)
        assertTrue(matches.isEmpty())
    }
}
