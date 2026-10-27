package com.example.ui.calculators.unitconverter

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

class UnitConverterViewModel : ViewModel() {

    val categories: List<UnitCategory> = UnitConverterDatabase.categories

    private val _selectedCategory = MutableStateFlow(categories.first())
    val selectedCategory: StateFlow<UnitCategory> = _selectedCategory.asStateFlow()

    private val _fromUnit = MutableStateFlow(categories.first().units[0])
    val fromUnit: StateFlow<ConversionUnit> = _fromUnit.asStateFlow()

    private val _toUnit = MutableStateFlow(categories.first().units[1])
    val toUnit: StateFlow<ConversionUnit> = _toUnit.asStateFlow()

    private val _inputValue = MutableStateFlow("1")
    val inputValue: StateFlow<String> = _inputValue.asStateFlow()

    private val _convertedResult = MutableStateFlow("")
    val convertedResult: StateFlow<String> = _convertedResult.asStateFlow()

    private val _baseUnitFormula = MutableStateFlow("")
    val baseUnitFormula: StateFlow<String> = _baseUnitFormula.asStateFlow()

    init {
        performConversion()
    }

    fun selectCategory(category: UnitCategory) {
        if (_selectedCategory.value == category) return
        _selectedCategory.value = category
        val units = category.units
        _fromUnit.value = units.getOrElse(0) { units.first() }
        _toUnit.value = units.getOrElse(1) { units.first() }
        performConversion()
    }

    fun setFromUnit(unit: ConversionUnit) {
        _fromUnit.value = unit
        performConversion()
    }

    fun setToUnit(unit: ConversionUnit) {
        _toUnit.value = unit
        performConversion()
    }

    fun setInputValue(value: String) {
        // Allow digits, single decimal point, and negative signs
        if (value.isEmpty() || value.matches(Regex("^-?\\d*\\.?\\d*$"))) {
            _inputValue.value = value
            performConversion()
        }
    }

    fun swapUnits() {
        val temp = _fromUnit.value
        _fromUnit.value = _toUnit.value
        _toUnit.value = temp
        performConversion()
    }

    private fun performConversion() {
        val inputStr = _inputValue.value.trim()
        if (inputStr.isEmpty() || inputStr == "-" || inputStr == "." || inputStr == "-.") {
            _convertedResult.value = ""
            _baseUnitFormula.value = ""
            return
        }

        val inputDouble = inputStr.toDoubleOrNull()
        if (inputDouble == null || inputDouble.isNaN() || inputDouble.isInfinite()) {
            _convertedResult.value = "Invalid input"
            _baseUnitFormula.value = ""
            return
        }

        try {
            val from = _fromUnit.value
            val to = _toUnit.value

            // Base-unit conversion strategy:
            // 1. Convert to base unit: value * fromUnit.factorToBase
            val baseValue = inputDouble * from.factorToBase
            // 2. Convert to target unit: baseValue / toUnit.factorToBase
            val targetValue = if (to.factorToBase != 0.0) baseValue / to.factorToBase else 0.0

            _convertedResult.value = formatResult(targetValue)

            // Optional formula display for transparency
            val category = _selectedCategory.value
            val formattedBase = formatResult(baseValue)
            _baseUnitFormula.value = "Base: $formattedBase ${category.baseUnitSymbol}"
        } catch (e: Exception) {
            _convertedResult.value = "Error"
            _baseUnitFormula.value = ""
        }
    }

    /**
     * Number Formatting:
     * If the resulting number is very large (> 10^4) or very small (< 10^-4) and not zero,
     * format it using Scientific Notation (e.g., "1.25E-6").
     * Otherwise, show standard decimal format up to 4-6 decimal places with trailing zeros stripped.
     */
    private fun formatResult(value: Double): String {
        if (value == 0.0) return "0"

        val absVal = abs(value)
        val symbols = DecimalFormatSymbols(Locale.US)

        return if (absVal >= 10000.0 || absVal < 0.0001) {
            // Scientific Notation
            val sciFormat = DecimalFormat("0.####E0", symbols)
            sciFormat.format(value)
        } else {
            // Standard decimal format up to 6 decimal places, clean trailing zeros
            val decFormat = DecimalFormat("#,##0.######", symbols)
            decFormat.format(value)
        }
    }
}
