package com.example.ui.calculators.solubility

import kotlin.math.abs

enum class SolubilityStatus {
    SOLUBLE, INSOLUBLE, SLIGHTLY_SOLUBLE, DECOMPOSES
}

data class SolubilityResult(
    val status: SolubilityStatus,
    val formula: String,
    val molarMass: Double,
    val explanation: String
)

object SolubilityEngine {
    
    private fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)
    private fun lcm(a: Int, b: Int): Int = if (a == 0 || b == 0) 0 else (a * b) / gcd(a, b)
    
    private fun formatSubscript(num: Int): String {
        if (num <= 1) return ""
        return num.toString().map { 
            when(it) {
                '0' -> '₀'; '1' -> '₁'; '2' -> '₂'; '3' -> '₃'; '4' -> '₄'
                '5' -> '₅'; '6' -> '₆'; '7' -> '₇'; '8' -> '₈'; '9' -> '₉'
                else -> it
            }
        }.joinToString("")
    }

    private fun isPolyatomic(symbol: String): Boolean {
        // A simple heuristic: more than one uppercase letter or contains a subscript digit
        val uppercaseCount = symbol.count { it.isUpperCase() }
        val hasSubscript = symbol.any { it in "₀₁₂₃₄₅₆₇₈₉" || it.isDigit() }
        return uppercaseCount > 1 || hasSubscript
    }

    private fun generateFormula(cation: Ion, anion: Ion): String {
        val catCharge = abs(cation.charge)
        val anCharge = abs(anion.charge)
        val l = lcm(catCharge, anCharge)
        val catCount = l / catCharge
        val anCount = l / anCharge
        
        val catStr = if (catCount > 1 && isPolyatomic(cation.symbol)) "(${cation.symbol})${formatSubscript(catCount)}" 
                     else "${cation.symbol}${formatSubscript(catCount)}"
                     
        val anStr = if (anCount > 1 && isPolyatomic(anion.symbol)) "(${anion.symbol})${formatSubscript(anCount)}" 
                    else "${anion.symbol}${formatSubscript(anCount)}"
                    
        return "$catStr$anStr"
    }

    private fun calculateMolarMass(cation: Ion, anion: Ion): Double {
        val catCharge = abs(cation.charge)
        val anCharge = abs(anion.charge)
        val l = lcm(catCharge, anCharge)
        val catCount = l / catCharge
        val anCount = l / anCharge
        return (cation.molarMass * catCount) + (anion.molarMass * anCount)
    }

    fun predict(cation: Ion, anion: Ion): SolubilityResult {
        val formula = generateFormula(cation, anion)
        val molarMass = calculateMolarMass(cation, anion)
        
        var status = SolubilityStatus.INSOLUBLE
        var explanation = "Generally insoluble by default unless a specific rule applies."

        val group1AndAmmonium = listOf("Li⁺", "Na⁺", "K⁺", "Rb⁺", "Cs⁺", "NH₄⁺")
        val solubleAnions = listOf("NO₃⁻", "CH₃COO⁻", "ClO₃⁻", "ClO₄⁻")
        val halides = listOf("Cl⁻", "Br⁻", "I⁻")
        val halideExceptions = listOf("Ag⁺", "Pb²⁺", "Hg₂²⁺")
        
        val sulfates = listOf("SO₄²⁻")
        val sulfateExceptions = listOf("Ba²⁺", "Pb²⁺", "Sr²⁺")
        val sulfateSlight = listOf("Ca²⁺", "Ag⁺")
        
        val hydroxides = listOf("OH⁻")
        val hydroxideSlight = listOf("Ca²⁺", "Sr²⁺", "Ba²⁺")
        
        val sulfides = listOf("S²⁻")
        val sulfideExceptions = listOf("Mg²⁺", "Ca²⁺", "Sr²⁺", "Ba²⁺")

        if (cation.displaySymbol in group1AndAmmonium) {
            status = SolubilityStatus.SOLUBLE
            explanation = "Salts containing Group 1 elements (alkali metals) or ammonium (NH₄⁺) are generally soluble."
        } else if (anion.displaySymbol in solubleAnions) {
            status = SolubilityStatus.SOLUBLE
            explanation = "Salts containing nitrates (NO₃⁻), acetates (CH₃COO⁻), chlorates, and perchlorates are generally soluble."
        } else if (anion.displaySymbol in halides) {
            if (cation.displaySymbol in halideExceptions) {
                status = SolubilityStatus.INSOLUBLE
                explanation = "Halides (Cl⁻, Br⁻, I⁻) are generally soluble, EXCEPT those of Ag⁺, Pb²⁺, and Hg₂²⁺."
            } else {
                status = SolubilityStatus.SOLUBLE
                explanation = "Halides (Cl⁻, Br⁻, I⁻) are generally soluble."
            }
        } else if (anion.displaySymbol in sulfates) {
            if (cation.displaySymbol in sulfateExceptions) {
                status = SolubilityStatus.INSOLUBLE
                explanation = "Sulfates (SO₄²⁻) are generally soluble, EXCEPT those of Ba²⁺, Pb²⁺, and Sr²⁺."
            } else if (cation.displaySymbol in sulfateSlight) {
                status = SolubilityStatus.SLIGHTLY_SOLUBLE
                explanation = "Sulfates (SO₄²⁻) of Ca²⁺ and Ag⁺ are slightly soluble."
            } else {
                status = SolubilityStatus.SOLUBLE
                explanation = "Sulfates (SO₄²⁻) are generally soluble."
            }
        } else if (anion.displaySymbol in hydroxides) {
            if (cation.displaySymbol in group1AndAmmonium) {
                status = SolubilityStatus.SOLUBLE
                explanation = "Hydroxides (OH⁻) are insoluble EXCEPT those of Group 1 and NH₄⁺."
            } else if (cation.displaySymbol in hydroxideSlight) {
                status = SolubilityStatus.SLIGHTLY_SOLUBLE
                explanation = "Hydroxides (OH⁻) of Ca²⁺, Sr²⁺, and Ba²⁺ are slightly soluble."
            } else {
                status = SolubilityStatus.INSOLUBLE
                explanation = "Hydroxides (OH⁻) are generally insoluble."
            }
        } else if (anion.displaySymbol in sulfides) {
            if (cation.displaySymbol in sulfideExceptions || cation.displaySymbol in group1AndAmmonium) {
                status = SolubilityStatus.SOLUBLE
                explanation = "Sulfides (S²⁻) are insoluble EXCEPT those of Group 1, Group 2, and NH₄⁺."
            } else {
                status = SolubilityStatus.INSOLUBLE
                explanation = "Sulfides (S²⁻) are generally insoluble."
            }
        } else {
            status = SolubilityStatus.INSOLUBLE
            explanation = "Most carbonates, phosphates, chromates, and other salts are insoluble unless they contain Group 1 metals or ammonium."
        }

        return SolubilityResult(status, formula, molarMass, explanation)
    }
}
