package com.example.ui.calculators.speciesconcentration

import java.util.Locale

/**
 * Advanced Stoichiometry Chemical Formula Parser.
 * Uses regex matching with support for parentheses and hydrates.
 */
object ChemicalFormulaParser {

    /**
     * Standard IUPAC atomic weights for chemical elements.
     */
    val PERIODIC_TABLE: Map<String, Double> = mapOf(
        "H" to 1.008,
        "He" to 4.0026,
        "Li" to 6.94,
        "Be" to 9.0122,
        "B" to 10.81,
        "C" to 12.011,
        "N" to 14.007,
        "O" to 15.999,
        "F" to 18.998,
        "Ne" to 20.180,
        "Na" to 22.990,
        "Mg" to 24.305,
        "Al" to 26.982,
        "Si" to 28.085,
        "P" to 30.974,
        "S" to 32.06,
        "Cl" to 35.45,
        "Ar" to 39.948,
        "K" to 39.098,
        "Ca" to 40.078,
        "Sc" to 44.956,
        "Ti" to 47.867,
        "V" to 50.942,
        "Cr" to 51.996,
        "Mn" to 54.938,
        "Fe" to 55.845,
        "Co" to 58.933,
        "Ni" to 58.693,
        "Cu" to 63.546,
        "Zn" to 65.38,
        "Ga" to 69.723,
        "Ge" to 72.630,
        "As" to 74.922,
        "Se" to 78.971,
        "Br" to 79.904,
        "Kr" to 83.798,
        "Rb" to 85.468,
        "Sr" to 87.62,
        "Y" to 88.906,
        "Zr" to 91.224,
        "Nb" to 92.906,
        "Mo" to 95.95,
        "Tc" to 98.0,
        "Ru" to 101.07,
        "Rh" to 102.91,
        "Pd" to 106.42,
        "Ag" to 107.87,
        "Cd" to 112.41,
        "In" to 114.82,
        "Sn" to 118.71,
        "Sb" to 121.76,
        "Te" to 127.60,
        "I" to 126.90,
        "Xe" to 131.29,
        "Cs" to 132.91,
        "Ba" to 137.33,
        "La" to 138.91,
        "Ce" to 140.12,
        "Pr" to 140.91,
        "Nd" to 144.24,
        "Sm" to 150.36,
        "Eu" to 151.96,
        "Gd" to 157.25,
        "Tb" to 158.93,
        "Dy" to 162.50,
        "Ho" to 164.93,
        "Er" to 167.26,
        "Tm" to 168.93,
        "Yb" to 173.05,
        "Lu" to 174.97,
        "Hf" to 178.49,
        "Ta" to 180.95,
        "W" to 183.84,
        "Re" to 186.21,
        "Os" to 190.23,
        "Ir" to 192.22,
        "Pt" to 195.08,
        "Au" to 196.97,
        "Hg" to 200.59,
        "Tl" to 204.38,
        "Pb" to 207.2,
        "Bi" to 208.98,
        "Th" to 232.04,
        "U" to 238.03
    )

    val ELEMENT_FULL_NAMES: Map<String, String> = mapOf(
        "H" to "Hydrogen", "C" to "Carbon", "N" to "Nitrogen", "O" to "Oxygen",
        "Na" to "Sodium", "Mg" to "Magnesium", "Al" to "Aluminum", "P" to "Phosphorus",
        "S" to "Sulfur", "Cl" to "Chlorine", "K" to "Potassium", "Ca" to "Calcium",
        "Cr" to "Chromium", "Mn" to "Manganese", "Fe" to "Iron", "Co" to "Cobalt",
        "Ni" to "Nickel", "Cu" to "Copper", "Zn" to "Zinc", "Br" to "Bromine",
        "Ag" to "Silver", "I" to "Iodine", "Ba" to "Barium", "Pt" to "Platinum",
        "Au" to "Gold", "Pb" to "Lead"
    )

    private val ELEMENT_REGEX = Regex("([A-Z][a-z]*)(\\d*)")
    private val PAREN_REGEX = Regex("\\(([^()]+)\\)(\\d*)")

    /**
     * Parses a chemical formula string into a Map of (Element symbol -> Count).
     * Supports:
     * - Standard formulas: "CuSO4", "H2O", "C6H12O6"
     * - Parentheses: "(NH4)2SO4", "Ca(OH)2", "Fe(NO3)3"
     * - Hydrates / dots: "CuSO4.5H2O", "FeSO4*7H2O", "CaCl2.2H2O"
     */
    fun parseFormula(rawFormula: String): Map<String, Int> {
        val clean = rawFormula.trim().replace(" ", "")
        if (clean.isBlank()) return emptyMap()

        val totalCounts = mutableMapOf<String, Int>()
        val parts = clean.split('.', '*')

        for (part in parts) {
            if (part.isBlank()) continue

            // Check for leading multiplier (e.g. "5H2O" -> multiplier 5)
            var digitIndex = 0
            while (digitIndex < part.length && part[digitIndex].isDigit()) {
                digitIndex++
            }
            val partMultiplier = if (digitIndex > 0) {
                part.substring(0, digitIndex).toIntOrNull() ?: 1
            } else {
                1
            }
            var subFormula = part.substring(digitIndex)

            // Resolve parentheses recursively using regex
            var safetyLoop = 0
            while (PAREN_REGEX.containsMatchIn(subFormula) && safetyLoop < 10) {
                safetyLoop++
                subFormula = PAREN_REGEX.replace(subFormula) { matchResult ->
                    val inner = matchResult.groupValues[1]
                    val multStr = matchResult.groupValues[2]
                    val mult = if (multStr.isNotEmpty()) multStr.toIntOrNull() ?: 1 else 1

                    val innerElements = ELEMENT_REGEX.findAll(inner)
                    innerElements.joinToString("") { m ->
                        val elem = m.groupValues[1]
                        val cnt = if (m.groupValues[2].isNotEmpty()) m.groupValues[2].toIntOrNull() ?: 1 else 1
                        "$elem${cnt * mult}"
                    }
                }
            }

            // Extract element symbols and counts
            val matches = ELEMENT_REGEX.findAll(subFormula)
            for (match in matches) {
                val element = match.groupValues[1]
                val countStr = match.groupValues[2]
                val count = if (countStr.isNotEmpty()) countStr.toIntOrNull() ?: 1 else 1

                totalCounts[element] = (totalCounts[element] ?: 0) + (count * partMultiplier)
            }
        }

        return totalCounts
    }

    /**
     * Calculates the total molar mass (g/mol) of the parsed chemical formula.
     */
    fun calculateMolarMass(counts: Map<String, Int>): Double {
        if (counts.isEmpty()) return 0.0
        var total = 0.0
        for ((symbol, count) in counts) {
            val weight = PERIODIC_TABLE[symbol] ?: 0.0
            total += weight * count
        }
        return total
    }

    /**
     * Computes the combined mass of a set of target elements present in the formula:
     * Sum of (AtomicWeight of element * Count in formula) for each element in [targetElements].
     */
    fun calculateCombinedTargetMass(targetElements: Set<String>, counts: Map<String, Int>): Double {
        if (targetElements.isEmpty() || counts.isEmpty()) return 0.0
        return targetElements.sumOf { elem ->
            val weight = PERIODIC_TABLE[elem] ?: 0.0
            val count = counts[elem] ?: 0
            weight * count
        }
    }

    /**
     * Computes the combined mass fraction of a set of target elements in the compound:
     * Combined Target Mass / Total Compound Molar Mass
     */
    fun calculateCombinedMassFraction(targetElements: Set<String>, counts: Map<String, Int>, totalMolarMass: Double): Double {
        if (totalMolarMass <= 0.0 || targetElements.isEmpty()) return 0.0
        val combinedMass = calculateCombinedTargetMass(targetElements, counts)
        return combinedMass / totalMolarMass
    }

    /**
     * Formats selected elements into a formula string (e.g. "SO4" or "PO4" or "Cu").
     */
    fun formatCombinedFormula(targetElements: Set<String>, counts: Map<String, Int>): String {
        if (targetElements.isEmpty()) return ""
        // Order elements: non-O/H first, then O, then H or alphabetical
        val ordered = targetElements.sortedWith { a, b ->
            when {
                a == "O" && b != "O" -> 1
                b == "O" && a != "O" -> -1
                a == "H" && b != "H" -> 1
                b == "H" && a != "H" -> -1
                else -> a.compareTo(b)
            }
        }
        return ordered.joinToString("") { elem ->
            val count = counts[elem] ?: 1
            if (count > 1) "$elem$count" else elem
        }
    }

    /**
     * Computes the mass fraction of a target element in the compound:
     * (AtomicWeight of selectedTargetElement * Count in formula) / TotalMolarMass
     */
    fun calculateMassFraction(targetElement: String, counts: Map<String, Int>, totalMolarMass: Double): Double {
        if (totalMolarMass <= 0.0) return 0.0
        val count = counts[targetElement] ?: return 0.0
        val atomicWeight = PERIODIC_TABLE[targetElement] ?: return 0.0
        return (atomicWeight * count) / totalMolarMass
    }

    /**
     * Returns true if all element symbols in the parsed map exist in the Periodic Table.
     */
    fun isValidFormula(counts: Map<String, Int>): Boolean {
        if (counts.isEmpty()) return false
        return counts.keys.all { PERIODIC_TABLE.containsKey(it) }
    }
}
