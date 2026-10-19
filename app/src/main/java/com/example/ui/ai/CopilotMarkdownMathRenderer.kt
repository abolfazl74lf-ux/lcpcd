package com.example.ui.ai

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.widget.Toast

sealed interface MarkdownBlock {
    data class Header(val level: Int, val text: String) : MarkdownBlock
    data class MathEquation(val rawFormula: String, val formattedFormula: String) : MarkdownBlock
    data class Code(val language: String, val code: String) : MarkdownBlock
    data class Table(val headers: List<String>, val rows: List<List<String>>) : MarkdownBlock
    data class BulletItem(val text: String, val indentLevel: Int = 0) : MarkdownBlock
    data class NumberedItem(val number: String, val text: String) : MarkdownBlock
    data class Paragraph(val text: String) : MarkdownBlock
}

object MathLatexFormatter {
    private val greekMap = mapOf(
        "\\Delta" to "Δ", "\\alpha" to "α", "\\beta" to "β", "\\gamma" to "γ",
        "\\delta" to "δ", "\\epsilon" to "ε", "\\theta" to "θ", "\\lambda" to "λ",
        "\\mu" to "µ", "\\pi" to "π", "\\rho" to "ρ", "\\sigma" to "σ",
        "\\tau" to "τ", "\\phi" to "φ", "\\omega" to "ω", "\\Omega" to "Ω",
        "\\Sigma" to "Σ"
    )

    private val symbolMap = mapOf(
        "\\times" to "×", "\\cdot" to "·", "\\div" to "÷",
        "\\pm" to "±", "\\mp" to "∓", "\\approx" to "≈",
        "\\ne" to "≠", "\\neq" to "≠", "\\le" to "≤", "\\leq" to "≤",
        "\\ge" to "≥", "\\geq" to "≥", "\\infty" to "∞",
        "\\rightarrow" to "→", "\\to" to "→", "\\leftarrow" to "←",
        "\\rightleftharpoons" to "⇌", "\\longleftrightarrow" to "↔"
    )

    private val superscriptMap = mapOf(
        '0' to '⁰', '1' to '¹', '2' to '²', '3' to '³', '4' to '⁴',
        '5' to '⁵', '6' to '⁶', '7' to '⁷', '8' to '⁸', '9' to '⁹',
        '+' to '⁺', '-' to '⁻', '=' to '⁼', '(' to '⁽', ')' to '⁾',
        'n' to 'ⁿ', 'i' to 'ⁱ', 'x' to 'ˣ'
    )

    private val subscriptMap = mapOf(
        '0' to '₀', '1' to '₁', '2' to '₂', '3' to '₃', '4' to '₄',
        '5' to '₅', '6' to '₆', '7' to '₇', '8' to '₈', '9' to '₉',
        '+' to '₊', '-' to '₋', '=' to '₌', '(' to '₍', ')' to '₎',
        'a' to 'ₐ', 'e' to 'ₑ', 'h' to 'ₕ', 'i' to 'ᵢ', 'j' to 'ⱼ',
        'k' to 'ₖ', 'l' to 'ₗ', 'm' to 'ₘ', 'n' to 'ₙ', 'o' to 'ₒ',
        'p' to 'ₚ', 'r' to 'ᵣ', 's' to 'ₛ', 't' to 'ₜ', 'u' to 'ᵤ',
        'v' to 'ᵥ', 'x' to 'ₓ'
    )

    fun format(latex: String): String {
        var result = latex.trim()

        // Remove wrapping $$ or $ or \[ \]
        result = result.removePrefix("$$").removeSuffix("$$")
        result = result.removePrefix("\\[").removeSuffix("\\]")
        result = result.removePrefix("$").removeSuffix("$").trim()

        // Handle \text{...} or \mathrm{...}
        val textRegex = Regex("""\\(?:text|mathrm|mathbf)\{([^}]+)\}""")
        result = textRegex.replace(result) { it.groupValues[1] }

        // Handle \frac{a}{b}
        val fracRegex = Regex("""\\frac\{([^}]+)\}\{([^}]+)\}""")
        result = fracRegex.replace(result) {
            val num = it.groupValues[1].trim()
            val den = it.groupValues[2].trim()
            if (num.length <= 4 && den.length <= 4) "$num / $den" else "($num) / ($den)"
        }

        // Handle \sqrt{x}
        val sqrtRegex = Regex("""\\sqrt\{([^}]+)\}""")
        result = sqrtRegex.replace(result) { "√(${it.groupValues[1]})" }

        // Replace Greek letters
        for ((tex, unicode) in greekMap) {
            result = result.replace(tex, unicode)
        }

        // Replace mathematical symbols
        for ((tex, unicode) in symbolMap) {
            result = result.replace(tex, unicode)
        }

        // Replace superscripts ^{...} or ^x
        val superBracketRegex = Regex("""\^\{([^}]+)\}""")
        result = superBracketRegex.replace(result) { match ->
            match.groupValues[1].map { superscriptMap[it] ?: it }.joinToString("")
        }
        val superSingleRegex = Regex("""\^([0-9+\-nix])""")
        result = superSingleRegex.replace(result) { match ->
            match.groupValues[1].map { superscriptMap[it] ?: it }.joinToString("")
        }

        // Replace subscripts _{...} or _x
        val subBracketRegex = Regex("""_\{([^}]+)\}""")
        result = subBracketRegex.replace(result) { match ->
            match.groupValues[1].map { subscriptMap[it] ?: it }.joinToString("")
        }
        val subSingleRegex = Regex("""_([0-9+\-aehijklmnoprstuvx])""")
        result = subSingleRegex.replace(result) { match ->
            match.groupValues[1].map { subscriptMap[it] ?: it }.joinToString("")
        }

        // Clean up remaining unparsed LaTeX control characters
        result = result.replace("\\,", " ")
            .replace("\\;", " ")
            .replace("\\quad", "   ")
            .replace("\\left(", "(")
            .replace("\\right)", ")")
            .replace("\\left[", "[")
            .replace("\\right]", "]")
            .replace("\\", "")

        return result
    }
}

object MarkdownParser {
    fun parse(rawText: String): List<MarkdownBlock> {
        val lines = rawText.lines()
        val blocks = mutableListOf<MarkdownBlock>()
        var i = 0

        while (i < lines.size) {
            val line = lines[i]
            val trimmed = line.trim()

            // 1. Code Block ```
            if (trimmed.startsWith("```")) {
                val language = trimmed.removePrefix("```").trim()
                val codeLines = mutableListOf<String>()
                i++
                while (i < lines.size && !lines[i].trim().startsWith("```")) {
                    codeLines.add(lines[i])
                    i++
                }
                if (i < lines.size) i++ // consume ending ```
                blocks.add(MarkdownBlock.Code(language, codeLines.joinToString("\n")))
                continue
            }

            // 2. Block LaTeX Math ($$ ... $$)
            if (trimmed.startsWith("$$")) {
                val mathLines = mutableListOf<String>()
                if (trimmed.endsWith("$$") && trimmed.length > 2) {
                    val formula = trimmed.removePrefix("$$").removeSuffix("$$").trim()
                    blocks.add(MarkdownBlock.MathEquation(formula, MathLatexFormatter.format(formula)))
                    i++
                    continue
                } else {
                    mathLines.add(trimmed.removePrefix("$$"))
                    i++
                    while (i < lines.size && !lines[i].trim().endsWith("$$")) {
                        mathLines.add(lines[i])
                        i++
                    }
                    if (i < lines.size) {
                        mathLines.add(lines[i].trim().removeSuffix("$$"))
                        i++
                    }
                    val fullFormula = mathLines.joinToString(" ").trim()
                    blocks.add(MarkdownBlock.MathEquation(fullFormula, MathLatexFormatter.format(fullFormula)))
                    continue
                }
            }

            // 3. LaTeX \[ ... \]
            if (trimmed.startsWith("\\[")) {
                val mathLines = mutableListOf<String>()
                if (trimmed.endsWith("\\]")) {
                    val formula = trimmed.removePrefix("\\[").removeSuffix("\\]").trim()
                    blocks.add(MarkdownBlock.MathEquation(formula, MathLatexFormatter.format(formula)))
                    i++
                    continue
                } else {
                    mathLines.add(trimmed.removePrefix("\\["))
                    i++
                    while (i < lines.size && !lines[i].trim().endsWith("\\]")) {
                        mathLines.add(lines[i])
                        i++
                    }
                    if (i < lines.size) {
                        mathLines.add(lines[i].trim().removeSuffix("\\]"))
                        i++
                    }
                    val fullFormula = mathLines.joinToString(" ").trim()
                    blocks.add(MarkdownBlock.MathEquation(fullFormula, MathLatexFormatter.format(fullFormula)))
                    continue
                }
            }

            // 4. Headers (#, ##, ###)
            if (trimmed.startsWith("#")) {
                val level = trimmed.takeWhile { it == '#' }.length
                val headerText = trimmed.removePrefix("#".repeat(level)).trim()
                blocks.add(MarkdownBlock.Header(level, headerText))
                i++
                continue
            }

            // 5. Tables (| col | col |)
            if (trimmed.startsWith("|") && trimmed.endsWith("|")) {
                val tableLines = mutableListOf<String>()
                while (i < lines.size && lines[i].trim().startsWith("|") && lines[i].trim().endsWith("|")) {
                    tableLines.add(lines[i].trim())
                    i++
                }
                if (tableLines.size >= 2) {
                    val headers = tableLines[0].split("|").filter { it.isNotBlank() }.map { it.trim() }
                    val isDivider = tableLines[1].contains("---")
                    val startRow = if (isDivider) 2 else 1
                    val rows = tableLines.drop(startRow).map { r ->
                        r.split("|").filter { it.isNotBlank() }.map { it.trim() }
                    }
                    blocks.add(MarkdownBlock.Table(headers, rows))
                    continue
                } else {
                    // Fall back to paragraph
                    tableLines.forEach { blocks.add(MarkdownBlock.Paragraph(it)) }
                    continue
                }
            }

            // 6. Bullet lists (*, -, •, +)
            val bulletMatch = Regex("""^(\s*)([\*\-•\+])\s+(.*)$""").find(line)
            if (bulletMatch != null) {
                val indent = bulletMatch.groupValues[1].length / 2
                val text = bulletMatch.groupValues[3]
                blocks.add(MarkdownBlock.BulletItem(text, indent))
                i++
                continue
            }

            // 7. Numbered lists (1. , 2. )
            val numMatch = Regex("""^(\s*)(\d+[\.\)])\s+(.*)$""").find(line)
            if (numMatch != null) {
                val num = numMatch.groupValues[2]
                val text = numMatch.groupValues[3]
                blocks.add(MarkdownBlock.NumberedItem(num, text))
                i++
                continue
            }

            // 8. Standalone Math formula on a single line (starts with $$ or has obvious formula)
            if (trimmed.startsWith("$$") || (trimmed.startsWith("\$") && trimmed.endsWith("\$") && trimmed.length > 2)) {
                val formula = trimmed.removePrefix("$").removeSuffix("$").removePrefix("$").removeSuffix("$").trim()
                blocks.add(MarkdownBlock.MathEquation(formula, MathLatexFormatter.format(formula)))
                i++
                continue
            }

            // 9. Blank line
            if (trimmed.isEmpty()) {
                i++
                continue
            }

            // 10. Default Paragraph
            blocks.add(MarkdownBlock.Paragraph(line))
            i++
        }

        return blocks
    }
}

fun formatInlineMarkdownAndMath(text: String, isUser: Boolean = false): AnnotatedString {
    return buildAnnotatedString {
        var remaining = text

        // Process inline math ($...$) first
        val parts = remaining.split(Regex("""(?<!\\)\$"""))
        if (parts.size > 2 && parts.size % 2 == 1) {
            for (idx in parts.indices) {
                if (idx % 2 == 1) {
                    // Inside $...$ inline math
                    val mathFormatted = MathLatexFormatter.format(parts[idx])
                    withStyle(
                        SpanStyle(
                            fontWeight = FontWeight.SemiBold,
                            fontStyle = FontStyle.Italic,
                            color = if (isUser) Color.White else Color(0xFF0284C7)
                        )
                    ) {
                        append(" $mathFormatted ")
                    }
                } else {
                    // Normal inline text: format bold, italic, code
                    appendStyledInlineText(parts[idx], isUser)
                }
            }
        } else {
            appendStyledInlineText(remaining, isUser)
        }
    }
}

private fun AnnotatedString.Builder.appendStyledInlineText(text: String, isUser: Boolean) {
    // Regex for bold **text**, italic *text*, and inline code `text`
    val tokenRegex = Regex("""(\*\*[^*]+\*\*|\*[^*]+\*|`[^`]+`)""")
    var lastIndex = 0

    tokenRegex.findAll(text).forEach { match ->
        val range = match.range
        if (range.first > lastIndex) {
            append(text.substring(lastIndex, range.first))
        }
        val token = match.value
        when {
            token.startsWith("**") && token.endsWith("**") -> {
                val inner = token.substring(2, token.length - 2)
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                    append(inner)
                }
            }
            token.startsWith("*") && token.endsWith("*") -> {
                val inner = token.substring(1, token.length - 1)
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                    append(inner)
                }
            }
            token.startsWith("`") && token.endsWith("`") -> {
                val inner = token.substring(1, token.length - 1)
                withStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        background = if (isUser) Color(0x33FFFFFF) else Color(0x1F000000),
                        fontSize = 13.sp
                    )
                ) {
                    append(" $inner ")
                }
            }
        }
        lastIndex = range.last + 1
    }

    if (lastIndex < text.length) {
        append(text.substring(lastIndex))
    }
}

@Composable
fun CopilotMarkdownContent(
    content: String,
    isUser: Boolean = false,
    modifier: Modifier = Modifier
) {
    val blocks = MarkdownParser.parse(content)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        blocks.forEach { block ->
            when (block) {
                is MarkdownBlock.Header -> {
                    val style = when (block.level) {
                        1 -> MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        2 -> MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        else -> MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    Text(
                        text = formatInlineMarkdownAndMath(block.text, isUser),
                        style = style,
                        color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                    )
                }

                is MarkdownBlock.MathEquation -> {
                    // Centered, beautiful formula card
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isUser) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                            else MaterialTheme.colorScheme.surface
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isUser) Color.White.copy(alpha = 0.4f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(bottom = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Functions,
                                    contentDescription = null,
                                    tint = if (isUser) Color.White else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "FORMULA",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isUser) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = block.formattedFormula,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    textAlign = TextAlign.Center
                                ),
                                color = if (isUser) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                is MarkdownBlock.Code -> {
                    val clipboard = LocalClipboardManager.current
                    val ctx = LocalContext.current
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF0F172A),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = block.language.ifBlank { "code" }.uppercase(),
                                    color = Color(0xFF94A3B8),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(block.code))
                                        Toast.makeText(ctx, "Code copied", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.size(20.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "Copy code",
                                        tint = Color(0xFF94A3B8),
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = block.code,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                color = Color(0xFFE2E8F0),
                                lineHeight = 16.sp
                            )
                        }
                    }
                }

                is MarkdownBlock.Table -> {
                    val scrollState = rememberScrollState()
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isUser) Color.Transparent else MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .horizontalScroll(scrollState)
                    ) {
                        Column(modifier = Modifier.padding(6.dp)) {
                            // Headers
                            Row(
                                modifier = Modifier
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                                    .padding(vertical = 6.dp, horizontal = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                block.headers.forEach { h ->
                                    Text(
                                        text = h,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        modifier = Modifier.widthIn(min = 70.dp)
                                    )
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            // Rows
                            block.rows.forEach { row ->
                                Row(
                                    modifier = Modifier.padding(vertical = 4.dp, horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    row.forEach { cell ->
                                        Text(
                                            text = formatInlineMarkdownAndMath(cell, isUser),
                                            fontSize = 12.sp,
                                            modifier = Modifier.widthIn(min = 70.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                is MarkdownBlock.BulletItem -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = (block.indentLevel * 12 + 4).dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "•",
                            fontWeight = FontWeight.Bold,
                            color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                            fontSize = 14.sp
                        )
                        Text(
                            text = formatInlineMarkdownAndMath(block.text, isUser),
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                            color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is MarkdownBlock.NumberedItem -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = block.number,
                            fontWeight = FontWeight.Bold,
                            color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                            fontSize = 13.sp
                        )
                        Text(
                            text = formatInlineMarkdownAndMath(block.text, isUser),
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
                            color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is MarkdownBlock.Paragraph -> {
                    Text(
                        text = formatInlineMarkdownAndMath(block.text, isUser),
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, lineHeight = 19.sp),
                        color = if (isUser) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
