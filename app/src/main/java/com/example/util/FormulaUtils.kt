package com.example.util

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit

/**
 * Utility for formatting and rendering chemical formulas with subscripts
 * both in Jetpack Compose UI and offline Android Graphics Canvas export.
 */
object FormulaUtils {

    /**
     * Converts Persian/Arabic digits and legacy Unicode subscripts into standard English digits (0-9).
     * This allows typing formulas like "CuSO4" on Persian/Arabic keyboards seamlessly.
     */
    fun normalizeChemicalFormulaDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                // Persian / Extended Arabic-Indic digits (۰-۹)
                in '\u06F0'..'\u06F9' -> sb.append((ch.code - '\u06F0'.code + '0'.code).toChar())
                // Eastern Arabic-Indic digits (٠-٩)
                in '\u0660'..'\u0669' -> sb.append((ch.code - '\u0660'.code + '0'.code).toChar())
                // Legacy Unicode subscript digits (₀-₉)
                '₀' -> sb.append('0')
                '₁' -> sb.append('1')
                '₂' -> sb.append('2')
                '₃' -> sb.append('3')
                '₄' -> sb.append('4')
                '₅' -> sb.append('5')
                '₆' -> sb.append('6')
                '₇' -> sb.append('7')
                '₈' -> sb.append('8')
                '₉' -> sb.append('9')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Represents a single parsed character of a chemical formula with subscript status.
     */
    data class FormulaChar(
        val char: Char,
        val isSubscript: Boolean
    )

    /**
     * Parses the string and determines which digits are chemical subscripts.
     * Digits that follow a letter, a closing parenthesis/bracket, or another subscript digit
     * are identified as subscripts. Coefficients at the beginning or after spaces/operators remain normal.
     */
    fun parseChemicalFormula(rawText: String): List<FormulaChar> {
        val text = normalizeChemicalFormulaDigits(rawText)
        val result = ArrayList<FormulaChar>(text.length)
        var isPreviousSubscript = false
        var prevChar: Char? = null

        for (i in 0 until text.length) {
            val ch = text[i]
            val isSubscript = when {
                ch in '0'..'9' -> {
                    val followsLetterOrClosingParen = prevChar != null && (
                        prevChar.isLetter() || prevChar == ')' || prevChar == ']' || prevChar == '}'
                    )
                    followsLetterOrClosingParen || isPreviousSubscript
                }
                else -> false
            }
            result.add(FormulaChar(ch, isSubscript))
            isPreviousSubscript = isSubscript
            prevChar = ch
        }
        return result
    }

    /**
     * Builds an [AnnotatedString] using Compose's SpanStyle with [BaselineShift.Subscript]
     * and a scaled down font size (0.75x) instead of unsupported Unicode characters.
     */
    fun formatChemicalFormula(rawText: String, baseFontSize: TextUnit): AnnotatedString {
        val parsed = parseChemicalFormula(rawText)
        return buildAnnotatedString {
            for (item in parsed) {
                if (item.isSubscript) {
                    withStyle(
                        SpanStyle(
                            baselineShift = BaselineShift.Subscript,
                            fontSize = baseFontSize * 0.75f
                        )
                    ) {
                        append(item.char)
                    }
                } else {
                    append(item.char)
                }
            }
        }
    }

    /**
     * Measures total advance width and height of a formula for layout and export.
     */
    fun measureFormulaDimensions(
        rawText: String,
        baseTextSizePx: Float
    ): Pair<Float, Float> {
        val parsed = parseChemicalFormula(rawText)
        if (parsed.isEmpty()) return Pair(0f, baseTextSizePx)

        val mainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = baseTextSizePx
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = baseTextSizePx * 0.75f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        var totalWidth = 0f
        val buffer = CharArray(1)
        for (item in parsed) {
            buffer[0] = item.char
            totalWidth += if (item.isSubscript) {
                subPaint.measureText(buffer, 0, 1)
            } else {
                mainPaint.measureText(buffer, 0, 1)
            }
        }
        val fontMetrics = mainPaint.fontMetrics
        val height = fontMetrics.descent - fontMetrics.ascent + (baseTextSizePx * 0.3f)
        return Pair(totalWidth, height)
    }

    /**
     * Renders a chemical formula onto an offline [android.graphics.Canvas] with crisp anti-aliasing
     * and proper subscript baseline shifts and font sizing, centered horizontally and vertically at ([centerX], [centerY]).
     */
    fun drawFormulaOnCanvas(
        canvas: Canvas,
        rawText: String,
        centerX: Float,
        centerY: Float,
        baseTextSizePx: Float,
        paintColor: Int,
        paintAlpha: Int = 255
    ): Float {
        val parsed = parseChemicalFormula(rawText)
        if (parsed.isEmpty()) return 0f

        val mainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            isAntiAlias = true
            isDither = true
            isFilterBitmap = true
            textSize = baseTextSizePx
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = paintColor
            alpha = paintAlpha
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            isAntiAlias = true
            isDither = true
            isFilterBitmap = true
            textSize = baseTextSizePx * 0.75f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = paintColor
            alpha = paintAlpha
        }

        // 1. Measure total advance width
        val charWidths = FloatArray(parsed.size)
        val buffer = CharArray(1)
        var totalWidth = 0f
        for (i in parsed.indices) {
            val item = parsed[i]
            buffer[0] = item.char
            val w = if (item.isSubscript) {
                subPaint.measureText(buffer, 0, 1)
            } else {
                mainPaint.measureText(buffer, 0, 1)
            }
            charWidths[i] = w
            totalWidth += w
        }

        // 2. Vertical centering: calculate baseline Y so normal text centers at centerY
        val fontMetrics = mainPaint.fontMetrics
        val baselineY = centerY - (fontMetrics.ascent + fontMetrics.descent) / 2f
        val subscriptYOffset = baseTextSizePx * 0.22f // Downward shift for subscripts

        // 3. Draw characters from left to right starting at centerX - totalWidth / 2f
        var currentX = centerX - (totalWidth / 2f)
        for (i in parsed.indices) {
            val item = parsed[i]
            buffer[0] = item.char
            if (item.isSubscript) {
                canvas.drawText(buffer, 0, 1, currentX, baselineY + subscriptYOffset, subPaint)
            } else {
                canvas.drawText(buffer, 0, 1, currentX, baselineY, mainPaint)
            }
            currentX += charWidths[i]
        }
        return totalWidth
    }
}
