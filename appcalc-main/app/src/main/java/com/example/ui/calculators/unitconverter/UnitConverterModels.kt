package com.example.ui.calculators.unitconverter

data class ConversionUnit(
    val name: String,
    val symbol: String,
    val factorToBase: Double // Multiply by factor to reach the base unit
)

data class UnitCategory(
    val categoryName: String,
    val baseUnitSymbol: String,
    val units: List<ConversionUnit>
)
