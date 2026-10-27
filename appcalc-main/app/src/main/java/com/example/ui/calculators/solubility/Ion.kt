package com.example.ui.calculators.solubility

data class Ion(
    val name: String,
    val symbol: String, // Without charge for formula building (e.g. "Na", "SO₄")
    val displaySymbol: String, // With charge for UI (e.g. "Na⁺", "SO₄²⁻")
    val charge: Int,
    val molarMass: Double
)
