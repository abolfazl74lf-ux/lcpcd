package com.example.data.ir

import kotlin.math.abs

/**
 * In-memory repository for Infrared (FT-IR) spectroscopic peak identification.
 * Contains a comprehensive collection of organic chemistry functional groups and characteristic frequencies.
 *
 * Zero Android UI dependencies.
 */
class IrPeakLookupRepository(
    customDatabase: List<IrFunctionalGroup>? = null
) {
    private val database: List<IrFunctionalGroup> = customDatabase ?: defaultFunctionalGroups

    /**
     * Finds all functional groups whose characteristic range [min - tolerance, max + tolerance]
     * encompasses the given [wavenumber].
     *
     * Results are sorted by proximity of [wavenumber] to the center of each group's range
     * (i.e. closest peak center first).
     */
    fun findMatches(wavenumber: Float, toleranceCm: Float = 25f): List<IrFunctionalGroup> {
        val safeTolerance = abs(toleranceCm)
        return database
            .filter { group ->
                val expandedMin = group.minWavenumber - safeTolerance
                val expandedMax = group.maxWavenumber + safeTolerance
                wavenumber in expandedMin..expandedMax
            }
            .sortedBy { group ->
                val center = (group.minWavenumber + group.maxWavenumber) / 2f
                abs(wavenumber - center)
            }
    }

    /**
     * Matches an [IrMarker] against the functional group database.
     */
    fun matchMarker(marker: IrMarker, toleranceCm: Float = 25f): IrPeakMatch {
        return IrPeakMatch(
            marker = marker,
            matchedGroups = findMatches(marker.wavenumber, toleranceCm)
        )
    }

    /**
     * Matches a collection of [IrMarker] pins against the functional group database.
     */
    fun matchMarkers(markers: List<IrMarker>, toleranceCm: Float = 25f): List<IrPeakMatch> {
        return markers.map { matchMarker(it, toleranceCm) }
    }

    /**
     * Returns all functional groups in the library, sorted by characteristic range.
     */
    fun getAllFunctionalGroups(): List<IrFunctionalGroup> = database

    /**
     * Searches functional groups by name or assignment substring.
     */
    fun searchGroups(query: String): List<IrFunctionalGroup> {
        if (query.isBlank()) return database
        val cleanQuery = query.trim().lowercase()
        val isCarbonylQuery = cleanQuery == "carbonyl" || cleanQuery == "c=o"
        return database.filter {
            it.name.lowercase().contains(cleanQuery) ||
                it.assignment.lowercase().contains(cleanQuery) ||
                (isCarbonylQuery && (it.name.contains("C=O") || it.assignment.contains("C=O")))
        }
    }

    companion object {
        /**
         * Comprehensive FTIR functional groups library covering diagnostic and fingerprint regions.
         */
        val defaultFunctionalGroups: List<IrFunctionalGroup> = listOf(
            // --- O-H & N-H Stretches (3700 - 3200 cm⁻¹) ---
            IrFunctionalGroup(
                name = "Alcohol / Phenol (Free O-H)",
                minWavenumber = 3590f,
                maxWavenumber = 3650f,
                intensity = "Variable, Sharp",
                assignment = "O-H stretch (free, non-hydrogen-bonded monomer)"
            ),
            IrFunctionalGroup(
                name = "Alcohol / Phenol (H-Bonded O-H)",
                minWavenumber = 3200f,
                maxWavenumber = 3550f,
                intensity = "Strong, Broad",
                assignment = "O-H stretch (intermolecular hydrogen-bonded dimer/polymer)"
            ),
            IrFunctionalGroup(
                name = "Carboxylic Acid (O-H Dimer)",
                minWavenumber = 2500f,
                maxWavenumber = 3300f,
                intensity = "Strong, Very Broad",
                assignment = "O-H stretch (extremely broad H-bonded dimer overlapping C-H)"
            ),
            IrFunctionalGroup(
                name = "Primary Amine (N-H Doublet)",
                minWavenumber = 3300f,
                maxWavenumber = 3500f,
                intensity = "Medium",
                assignment = "N-H stretch (doublet: asymmetric & symmetric modes)"
            ),
            IrFunctionalGroup(
                name = "Secondary Amine (N-H Singlet)",
                minWavenumber = 3300f,
                maxWavenumber = 3500f,
                intensity = "Medium",
                assignment = "N-H stretch (single sharp/medium peak)"
            ),
            IrFunctionalGroup(
                name = "Amide (N-H Stretch)",
                minWavenumber = 3180f,
                maxWavenumber = 3500f,
                intensity = "Medium - Strong",
                assignment = "N-H stretch (primary amide doublet or secondary singlet)"
            ),

            // --- C-H Stretches (3300 - 2700 cm⁻¹) ---
            IrFunctionalGroup(
                name = "Terminal Alkyne (≡C-H)",
                minWavenumber = 3250f,
                maxWavenumber = 3330f,
                intensity = "Strong, Sharp",
                assignment = "C-H stretch (sp hybridized C-H bond)"
            ),
            IrFunctionalGroup(
                name = "Alkene (=C-H)",
                minWavenumber = 3010f,
                maxWavenumber = 3100f,
                intensity = "Medium",
                assignment = "=C-H stretch (sp² hybridized C-H bond)"
            ),
            IrFunctionalGroup(
                name = "Aromatic (Ar-H)",
                minWavenumber = 3000f,
                maxWavenumber = 3100f,
                intensity = "Medium",
                assignment = "Aromatic C-H stretch (sp² hybridized)"
            ),
            IrFunctionalGroup(
                name = "Alkane (sp³ C-H)",
                minWavenumber = 2850f,
                maxWavenumber = 2960f,
                intensity = "Medium - Strong",
                assignment = "C-H stretch (sp³ CH₃, CH₂, CH aliphatic bonds)"
            ),
            IrFunctionalGroup(
                name = "Aldehyde (C-H Fermi Doublet)",
                minWavenumber = 2690f,
                maxWavenumber = 2830f,
                intensity = "Medium (Two bands)",
                assignment = "Aldehyde C-H stretching (Fermi resonance doublet ~2720 and ~2820 cm⁻¹)"
            ),

            // --- Triple Bonds & Cumulative Double Bonds (2300 - 2100 cm⁻¹) ---
            IrFunctionalGroup(
                name = "Alkyne (C≡C)",
                minWavenumber = 2100f,
                maxWavenumber = 2260f,
                intensity = "Variable, Sharp",
                assignment = "C≡C stretch (weak/inactive in symmetrical internal alkynes)"
            ),
            IrFunctionalGroup(
                name = "Nitrile (C≡N)",
                minWavenumber = 2210f,
                maxWavenumber = 2260f,
                intensity = "Medium, Sharp",
                assignment = "C≡N stretch (aliphatic or conjugated cyano group)"
            ),
            IrFunctionalGroup(
                name = "Isocyanate (-N=C=O)",
                minWavenumber = 2260f,
                maxWavenumber = 2280f,
                intensity = "Strong",
                assignment = "-N=C=O asymmetric stretch"
            ),
            IrFunctionalGroup(
                name = "Thiol (S-H)",
                minWavenumber = 2550f,
                maxWavenumber = 2600f,
                intensity = "Weak",
                assignment = "S-H stretch (distinctive weak sharp band)"
            ),

            // --- Carbonyl Region C=O (1850 - 1630 cm⁻¹) ---
            IrFunctionalGroup(
                name = "Acid Anhydride (C=O Asymmetric)",
                minWavenumber = 1800f,
                maxWavenumber = 1830f,
                intensity = "Strong",
                assignment = "Carbonyl C=O stretch (asymmetric coupling band)"
            ),
            IrFunctionalGroup(
                name = "Acid Anhydride (C=O Symmetric)",
                minWavenumber = 1740f,
                maxWavenumber = 1775f,
                intensity = "Strong",
                assignment = "Carbonyl C=O stretch (symmetric coupling band)"
            ),
            IrFunctionalGroup(
                name = "Acyl / Acid Chloride (C=O)",
                minWavenumber = 1770f,
                maxWavenumber = 1815f,
                intensity = "Strong",
                assignment = "Carbonyl C=O stretch (electronegative chlorine increases frequency)"
            ),
            IrFunctionalGroup(
                name = "Aliphatic Ester (C=O)",
                minWavenumber = 1735f,
                maxWavenumber = 1750f,
                intensity = "Strong",
                assignment = "Carbonyl C=O stretch (saturated ester)"
            ),
            IrFunctionalGroup(
                name = "Aliphatic Aldehyde (C=O)",
                minWavenumber = 1720f,
                maxWavenumber = 1740f,
                intensity = "Strong",
                assignment = "Carbonyl C=O stretch (saturated aldehyde)"
            ),
            IrFunctionalGroup(
                name = "Carboxylic Acid (C=O Dimer)",
                minWavenumber = 1710f,
                maxWavenumber = 1760f,
                intensity = "Strong",
                assignment = "Carbonyl C=O stretch (hydrogen bonded carboxylic dimer)"
            ),
            IrFunctionalGroup(
                name = "Aliphatic Ketone (C=O)",
                minWavenumber = 1705f,
                maxWavenumber = 1725f,
                intensity = "Strong",
                assignment = "Carbonyl C=O stretch (acyclic/6-ring saturated ketone)"
            ),
            IrFunctionalGroup(
                name = "Conjugated / Aryl Ketone (C=O)",
                minWavenumber = 1680f,
                maxWavenumber = 1700f,
                intensity = "Strong",
                assignment = "Carbonyl C=O stretch (resonance decreases double bond order)"
            ),
            IrFunctionalGroup(
                name = "Amide (C=O Amide I)",
                minWavenumber = 1630f,
                maxWavenumber = 1690f,
                intensity = "Strong",
                assignment = "Carbonyl C=O stretch (Amide I band with partial N resonance)"
            ),

            // --- Double Bonds C=C & N=O (1680 - 1500 cm⁻¹) ---
            IrFunctionalGroup(
                name = "Alkene (C=C Stretch)",
                minWavenumber = 1620f,
                maxWavenumber = 1680f,
                intensity = "Variable",
                assignment = "C=C stretch (isolated or conjugated double bond)"
            ),
            IrFunctionalGroup(
                name = "Amide (N-H Bend Amide II)",
                minWavenumber = 1550f,
                maxWavenumber = 1640f,
                intensity = "Medium - Strong",
                assignment = "N-H in-plane bend coupled with C-N stretch"
            ),
            IrFunctionalGroup(
                name = "Amine (N-H Bend)",
                minWavenumber = 1580f,
                maxWavenumber = 1650f,
                intensity = "Medium - Strong",
                assignment = "N-H scissoring / bending vibration"
            ),
            IrFunctionalGroup(
                name = "Nitro Compound (NO₂ Asymmetric)",
                minWavenumber = 1515f,
                maxWavenumber = 1560f,
                intensity = "Strong",
                assignment = "N-O asymmetric stretching in -NO₂ group"
            ),
            IrFunctionalGroup(
                name = "Nitro Compound (NO₂ Symmetric)",
                minWavenumber = 1345f,
                maxWavenumber = 1385f,
                intensity = "Strong",
                assignment = "N-O symmetric stretching in -NO₂ group"
            ),
            IrFunctionalGroup(
                name = "Aromatic Ring (C=C Breathing)",
                minWavenumber = 1400f,
                maxWavenumber = 1600f,
                intensity = "Medium - Strong",
                assignment = "Aromatic C=C ring skeleton vibrations (often 2-4 peaks)"
            ),

            // --- Bends & Fingerprint C-O, C-N, C-X (1500 - 400 cm⁻¹) ---
            IrFunctionalGroup(
                name = "Alkane (CH₂ Scissor & CH₃ Bend)",
                minWavenumber = 1350f,
                maxWavenumber = 1470f,
                intensity = "Medium",
                assignment = "δ(C-H) bending and scissoring vibrations"
            ),
            IrFunctionalGroup(
                name = "Sulfonyl Chloride (S=O)",
                minWavenumber = 1360f,
                maxWavenumber = 1380f,
                intensity = "Strong",
                assignment = "S=O asymmetric stretch"
            ),
            IrFunctionalGroup(
                name = "Sulfone (S=O Asymmetric)",
                minWavenumber = 1300f,
                maxWavenumber = 1350f,
                intensity = "Strong",
                assignment = "S=O asymmetric stretch in sulfone"
            ),
            IrFunctionalGroup(
                name = "Sulfone (S=O Symmetric)",
                minWavenumber = 1120f,
                maxWavenumber = 1160f,
                intensity = "Strong",
                assignment = "S=O symmetric stretch in sulfone"
            ),
            IrFunctionalGroup(
                name = "Phosphonate (P=O)",
                minWavenumber = 1140f,
                maxWavenumber = 1300f,
                intensity = "Strong",
                assignment = "P=O stretching vibration"
            ),
            IrFunctionalGroup(
                name = "Carboxylic Acid (C-O Stretch)",
                minWavenumber = 1210f,
                maxWavenumber = 1320f,
                intensity = "Strong",
                assignment = "C-O single bond stretch in -COOH"
            ),
            IrFunctionalGroup(
                name = "Ester (C-O Stretch)",
                minWavenumber = 1000f,
                maxWavenumber = 1300f,
                intensity = "Strong (Two bands)",
                assignment = "C-O ester oxygen single bond stretches"
            ),
            IrFunctionalGroup(
                name = "Alcohol (C-O Stretch)",
                minWavenumber = 1000f,
                maxWavenumber = 1260f,
                intensity = "Strong",
                assignment = "C-O stretch (primary ~1050, secondary ~1100, tertiary ~1150)"
            ),
            IrFunctionalGroup(
                name = "Amine (C-N Stretch)",
                minWavenumber = 1020f,
                maxWavenumber = 1250f,
                intensity = "Medium",
                assignment = "C-N single bond stretch"
            ),
            IrFunctionalGroup(
                name = "Sulfoxide (S=O)",
                minWavenumber = 1030f,
                maxWavenumber = 1060f,
                intensity = "Strong",
                assignment = "S=O stretching vibration"
            ),
            IrFunctionalGroup(
                name = "Alkyl Fluoride (C-F)",
                minWavenumber = 1000f,
                maxWavenumber = 1400f,
                intensity = "Strong",
                assignment = "C-F single bond stretch"
            ),
            IrFunctionalGroup(
                name = "Phosphate Ester (P-O-C)",
                minWavenumber = 970f,
                maxWavenumber = 1100f,
                intensity = "Strong",
                assignment = "P-O-C stretching vibration"
            ),
            IrFunctionalGroup(
                name = "Alkene (=C-H Out-of-Plane Bend)",
                minWavenumber = 880f,
                maxWavenumber = 990f,
                intensity = "Strong",
                assignment = "Trans / cis / vinyl out-of-plane =C-H deformation"
            ),
            IrFunctionalGroup(
                name = "Aromatic (Ar-H Out-of-Plane Bend)",
                minWavenumber = 690f,
                maxWavenumber = 900f,
                intensity = "Strong",
                assignment = "Aromatic ring substitution pattern (ortho, meta, para)"
            ),
            IrFunctionalGroup(
                name = "Alkyl Chloride (C-Cl)",
                minWavenumber = 600f,
                maxWavenumber = 800f,
                intensity = "Strong",
                assignment = "C-Cl single bond stretch"
            ),
            IrFunctionalGroup(
                name = "Alkyl Bromide (C-Br)",
                minWavenumber = 500f,
                maxWavenumber = 600f,
                intensity = "Strong",
                assignment = "C-Br single bond stretch"
            ),
            IrFunctionalGroup(
                name = "Alkyl Iodide (C-I)",
                minWavenumber = 400f,
                maxWavenumber = 500f,
                intensity = "Strong",
                assignment = "C-I single bond stretch"
            )
        ).sortedByDescending { it.minWavenumber }
    }
}
