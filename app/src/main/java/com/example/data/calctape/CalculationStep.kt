package com.example.data.calctape

import com.example.ui.calculators.labtape.TapeStep
import java.util.UUID

/**
 * Data model representing an individual calculation step in the lab tape session.
 */
data class CalculationStep(
    val id: String = UUID.randomUUID().toString(),
    val variableName: String = "R1",
    val title: String = "",
    val expression: String = "",
    val result: Double? = null,
    val resultFormatted: String = "",
    val unit: String = "none",
    val isValid: Boolean = true,
    val errorMessage: String? = null,
    val toolMetadata: Map<String, String>? = null,
    val importedToolName: String? = null
)

/**
 * Mappers between UI TapeStep and Room-persisted CalculationStep.
 */
fun TapeStep.toCalculationStep(): CalculationStep = CalculationStep(
    id = this.id,
    variableName = this.variableName,
    title = this.title,
    expression = this.expression,
    result = this.result,
    resultFormatted = this.resultFormatted,
    unit = this.unit,
    isValid = this.isValid,
    errorMessage = this.errorMessage,
    toolMetadata = this.toolMetadata,
    importedToolName = this.importedToolName
)

fun CalculationStep.toTapeStep(): TapeStep = TapeStep(
    id = this.id,
    variableName = this.variableName,
    title = this.title,
    expression = this.expression,
    result = this.result,
    resultFormatted = this.resultFormatted,
    unit = this.unit,
    isValid = this.isValid,
    errorMessage = this.errorMessage,
    toolMetadata = this.toolMetadata,
    importedToolName = this.importedToolName
)
