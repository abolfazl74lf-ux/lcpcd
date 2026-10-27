package com.example.ui.dashboard

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.*
import kotlinx.coroutines.launch

/**
 * Custom Vector Icon for Concentration Converter:
 * A bold letter "C" inside a circular conversion arrow.
 */
val ConcentrationConverterVectorIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "ConcentrationConverterIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        // Outer circular conversion arrow arc
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2.1f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            // Arc around center (12, 12) with radius 9.2
            moveTo(18.5f, 5.5f)
            arcTo(
                horizontalEllipseRadius = 9.2f,
                verticalEllipseRadius = 9.2f,
                theta = 0f,
                isMoreThanHalf = true,
                isPositiveArc = false,
                x1 = 19.2f,
                y1 = 17.8f
            )
        }
        // Arrowhead at top-right (18.5, 5.5)
        path(
            fill = SolidColor(Color.Black)
        ) {
            moveTo(20.6f, 7.2f)
            lineTo(19.5f, 2.8f)
            lineTo(15.3f, 4.9f)
            close()
        }
        // Bold letter "C" in the center
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2.4f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(14.5f, 9.2f)
            curveTo(13.8f, 8.2f, 12.6f, 7.8f, 11.4f, 7.8f)
            curveTo(9.3f, 7.8f, 7.8f, 9.6f, 7.8f, 12.0f)
            curveTo(7.8f, 14.4f, 9.3f, 16.2f, 11.4f, 16.2f)
            curveTo(12.6f, 16.2f, 13.8f, 15.8f, 14.5f, 14.8f)
        }
    }.build()
}

/**
 * Custom Vector Icon for Solution Dilution Calculator:
 * A liquid droplet falling into a volumetric flask with a meniscus level.
 */
val SolutionDilutionVectorIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "SolutionDilutionIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        // Falling liquid droplet at top
        path(
            fill = SolidColor(Color.Black)
        ) {
            moveTo(12f, 2.2f)
            curveTo(12f, 2.2f, 9.8f, 4.9f, 9.8f, 6.3f)
            curveTo(9.8f, 7.5f, 10.8f, 8.5f, 12f, 8.5f)
            curveTo(13.2f, 8.5f, 14.2f, 7.5f, 14.2f, 6.3f)
            curveTo(14.2f, 4.9f, 12f, 2.2f, 12f, 2.2f)
            close()
        }
        // Volumetric flask / beaker outline
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2.0f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            // Top rim
            moveTo(8.5f, 10.5f)
            lineTo(15.5f, 10.5f)
            // Flask neck and body
            moveTo(9.6f, 10.5f)
            lineTo(9.6f, 13.0f)
            lineTo(5.5f, 19.0f)
            curveTo(4.9f, 20.0f, 5.6f, 21.2f, 6.8f, 21.2f)
            lineTo(17.2f, 21.2f)
            curveTo(18.4f, 21.2f, 19.1f, 20.0f, 18.5f, 19.0f)
            lineTo(14.4f, 13.0f)
            lineTo(14.4f, 10.5f)
        }
        // Diluted solution meniscus wave inside flask
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(7.3f, 17.3f)
            curveTo(9.6f, 16.5f, 14.4f, 18.1f, 16.7f, 17.3f)
        }
    }.build()
}

/**
 * Custom vector icon for Serial Dilution Calculator:
 * A row of three test tubes with staggered step-down liquid levels and transfer arrows.
 */
val SerialDilutionVectorIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "SerialDilutionIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        // Three test tubes (Left, Center, Right)
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.7f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            // Tube 1 (Left)
            moveTo(2.5f, 7.5f)
            lineTo(6.5f, 7.5f)
            moveTo(3.0f, 7.5f)
            lineTo(3.0f, 18.5f)
            curveTo(3.0f, 19.6f, 3.8f, 20.5f, 4.75f, 20.5f)
            curveTo(5.7f, 20.5f, 6.5f, 19.6f, 6.5f, 18.5f)
            lineTo(6.5f, 7.5f)

            // Tube 2 (Center)
            moveTo(9.75f, 7.5f)
            lineTo(14.25f, 7.5f)
            moveTo(10.25f, 7.5f)
            lineTo(10.25f, 18.5f)
            curveTo(10.25f, 19.6f, 11.05f, 20.5f, 12.0f, 20.5f)
            curveTo(12.95f, 20.5f, 13.75f, 19.6f, 13.75f, 18.5f)
            lineTo(13.75f, 7.5f)

            // Tube 3 (Right)
            moveTo(17.5f, 7.5f)
            lineTo(21.5f, 7.5f)
            moveTo(17.5f, 7.5f)
            lineTo(17.5f, 18.5f)
            curveTo(17.5f, 19.6f, 18.3f, 20.5f, 19.25f, 20.5f)
            curveTo(20.2f, 20.5f, 21.0f, 19.6f, 21.0f, 18.5f)
            lineTo(21.0f, 7.5f)

            // Step-down transfer arcs across the top of tubes
            moveTo(4.75f, 5.2f)
            curveTo(6.5f, 2.8f, 10.0f, 2.8f, 11.75f, 5.2f)
            moveTo(12.25f, 5.2f)
            curveTo(14.0f, 2.8f, 17.5f, 2.8f, 19.25f, 5.2f)
        }
        // Step-down liquid fill levels inside each tube (High -> Medium -> Low)
        path(
            fill = SolidColor(Color.Black)
        ) {
            // Tube 1 high concentration level
            moveTo(3.2f, 11.0f)
            lineTo(6.3f, 11.0f)
            lineTo(6.3f, 18.5f)
            curveTo(6.3f, 19.5f, 5.6f, 20.2f, 4.75f, 20.2f)
            curveTo(3.9f, 20.2f, 3.2f, 19.5f, 3.2f, 18.5f)
            close()

            // Tube 2 medium concentration level
            moveTo(10.45f, 14.0f)
            lineTo(13.55f, 14.0f)
            lineTo(13.55f, 18.5f)
            curveTo(13.55f, 19.5f, 12.85f, 20.2f, 12.0f, 20.2f)
            curveTo(11.15f, 20.2f, 10.45f, 19.5f, 10.45f, 18.5f)
            close()

            // Tube 3 low concentration level
            moveTo(17.7f, 17.0f)
            lineTo(20.8f, 17.0f)
            lineTo(20.8f, 18.5f)
            curveTo(20.8f, 19.5f, 20.1f, 20.2f, 19.25f, 20.2f)
            curveTo(18.4f, 20.2f, 17.7f, 19.5f, 17.7f, 18.5f)
            close()
        }
    }.build()
}

/**
 * Custom vector icon for Concentration Calculator:
 * A bold, stylized letter 'C' representing Concentration.
 */
val ConcentrationVectorIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "ConcentrationIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 3.2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(17.5f, 7.2f)
            curveTo(16.1f, 5.2f, 13.8f, 4.2f, 11.2f, 4.2f)
            curveTo(6.8f, 4.2f, 3.8f, 7.5f, 3.8f, 12.0f)
            curveTo(3.8f, 16.5f, 6.8f, 19.8f, 11.2f, 19.8f)
            curveTo(13.8f, 19.8f, 16.1f, 18.8f, 17.5f, 16.8f)
        }
    }.build()
}

/**
 * Custom vector icon for Buffer Preparation Library:
 * A stylized 'pH' badge paired with a laboratory beaker/flask and an S-shaped buffering titration curve.
 */
val BufferPreparationVectorIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "BufferPreparationIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        // Beaker / flask container outline
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.9f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(4.0f, 3.5f)
            lineTo(20.0f, 3.5f)
            moveTo(5.5f, 3.5f)
            lineTo(5.5f, 17.5f)
            curveTo(5.5f, 19.4f, 7.1f, 21.0f, 9.0f, 21.0f)
            lineTo(15.0f, 21.0f)
            curveTo(16.9f, 21.0f, 18.5f, 19.4f, 18.5f, 17.5f)
            lineTo(18.5f, 3.5f)
        }
        // Stylized "p" (left) and "H" (right) inside upper half of the vessel
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            // Letter 'p' stem & loop
            moveTo(8.0f, 8.2f)
            lineTo(8.0f, 13.8f)
            moveTo(8.0f, 8.5f)
            curveTo(10.8f, 8.5f, 10.8f, 11.5f, 8.0f, 11.5f)

            // Letter 'H' left stem, crossbar, right stem
            moveTo(12.5f, 7.2f)
            lineTo(12.5f, 12.2f)
            moveTo(12.5f, 9.7f)
            lineTo(15.8f, 9.7f)
            moveTo(15.8f, 7.2f)
            lineTo(15.8f, 12.2f)
        }
        // Buffering / Henderson-Hasselbalch inflection curve at bottom of beaker
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.7f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(7.5f, 18.2f)
            curveTo(9.5f, 18.2f, 10.2f, 16.4f, 12.0f, 16.4f)
            curveTo(13.8f, 16.4f, 14.5f, 14.6f, 16.5f, 14.6f)
        }
    }.build()
}

/**
 * Custom vector icon for Molarity Calculator:
 * A bold, stylized capital letter 'M' representing Molarity (mol/L).
 */
val MolarityVectorIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "MolarityIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 3.0f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(4.2f, 19.2f)
            lineTo(4.2f, 4.8f)
            lineTo(12.0f, 14.2f)
            lineTo(19.8f, 4.8f)
            lineTo(19.8f, 19.2f)
        }
    }.build()
}

/**
 * Custom vector icon for Solubility Predictor:
 * A laboratory beaker containing stylized '+' (cation) and '-' (anion) ion symbols
 * above dissolving / precipitate crystal particles at the bottom.
 */
val SolubilityPredictorVectorIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "SolubilityPredictorIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        // Beaker / vessel outline
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.9f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(4.0f, 3.5f)
            lineTo(20.0f, 3.5f)
            moveTo(5.5f, 3.5f)
            lineTo(5.5f, 17.5f)
            curveTo(5.5f, 19.4f, 7.1f, 21.0f, 9.0f, 21.0f)
            lineTo(15.0f, 21.0f)
            curveTo(16.9f, 21.0f, 18.5f, 19.4f, 18.5f, 17.5f)
            lineTo(18.5f, 3.5f)
        }
        // Stylized '+' (cation) and '-' (anion) symbols in solution
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            // Cation '+'
            moveTo(7.6f, 9.8f)
            lineTo(11.2f, 9.8f)
            moveTo(9.4f, 8.0f)
            lineTo(9.4f, 11.6f)

            // Anion '-'
            moveTo(13.2f, 9.8f)
            lineTo(16.4f, 9.8f)
        }
        // Dissolving / precipitate particles settling at the bottom of the beaker
        path(
            fill = SolidColor(Color.Black)
        ) {
            // Particle 1 (bottom-left)
            moveTo(8.5f, 16.2f)
            arcTo(1.1f, 1.1f, 0f, isMoreThanHalf = true, isPositiveArc = true, 8.5f, 18.4f)
            arcTo(1.1f, 1.1f, 0f, isMoreThanHalf = true, isPositiveArc = true, 8.5f, 16.2f)
            close()

            // Particle 2 (bottom-center-left)
            moveTo(11.2f, 14.5f)
            arcTo(1.0f, 1.0f, 0f, isMoreThanHalf = true, isPositiveArc = true, 11.2f, 16.5f)
            arcTo(1.0f, 1.0f, 0f, isMoreThanHalf = true, isPositiveArc = true, 11.2f, 14.5f)
            close()

            // Particle 3 (bottom-center)
            moveTo(12.3f, 17.0f)
            arcTo(1.15f, 1.15f, 0f, isMoreThanHalf = true, isPositiveArc = true, 12.3f, 19.3f)
            arcTo(1.15f, 1.15f, 0f, isMoreThanHalf = true, isPositiveArc = true, 12.3f, 17.0f)
            close()

            // Particle 4 (bottom-right)
            moveTo(15.3f, 15.8f)
            arcTo(1.1f, 1.1f, 0f, isMoreThanHalf = true, isPositiveArc = true, 15.3f, 18.0f)
            arcTo(1.1f, 1.1f, 0f, isMoreThanHalf = true, isPositiveArc = true, 15.3f, 15.8f)
            close()
        }
    }.build()
}

/**
 * Custom vector icon for Salt Formation & Dissolution:
 * An ionic salt crystal cube dissolving in a beaker with dispersing (+) and (-) ions
 * and liquid solvation waves.
 */
val SaltFormationDissolutionVectorIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "SaltFormationDissolutionIcon",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        // Beaker / flask outline
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.9f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            // Beaker top rim
            moveTo(4.0f, 3.5f)
            lineTo(20.0f, 3.5f)
            // Left wall, rounded corner, base, rounded corner, right wall
            moveTo(5.5f, 3.5f)
            lineTo(5.5f, 17.5f)
            curveTo(5.5f, 19.4f, 7.1f, 21.0f, 9.0f, 21.0f)
            lineTo(15.0f, 21.0f)
            curveTo(16.9f, 21.0f, 18.5f, 19.4f, 18.5f, 17.5f)
            lineTo(18.5f, 3.5f)
        }
        // Liquid meniscus wave
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.4f,
            strokeLineCap = StrokeCap.Round
        ) {
            moveTo(6.0f, 8.0f)
            curveTo(8.5f, 7.0f, 15.5f, 9.0f, 18.0f, 8.0f)
        }
        // Salt crystal cube (3D isometric block at bottom-center of solution)
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.6f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            // Top face of crystal cube
            moveTo(12.0f, 12.0f)
            lineTo(14.8f, 13.5f)
            lineTo(12.0f, 15.0f)
            lineTo(9.2f, 13.5f)
            close()

            // Left face
            moveTo(9.2f, 13.5f)
            lineTo(9.2f, 17.2f)
            lineTo(12.0f, 18.8f)
            lineTo(12.0f, 15.0f)

            // Right face
            moveTo(14.8f, 13.5f)
            lineTo(14.8f, 17.2f)
            lineTo(12.0f, 18.8f)
        }
        // Formed / dissolving ions in solution
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            // Cation '+' at upper-left
            moveTo(7.5f, 11.0f)
            lineTo(10.5f, 11.0f)
            moveTo(9.0f, 9.5f)
            lineTo(9.0f, 12.5f)

            // Anion '-' at upper-right
            moveTo(13.5f, 11.0f)
            lineTo(16.5f, 11.0f)
        }
    }.build()
}

data class Category(
    val id: String,
    val name: String,
    val icon: ImageVector,
    val color: Color,
    val calculators: List<CalculatorItem>,
    val subtitle: String? = null,
    val badge: String? = null,
    val gradientColors: List<Color>? = null
)
data class CalculatorItem(
    val name: String,
    val route: String,
    val icon: ImageVector? = null,
    val subtitle: String? = null,
    val badge: String? = null,
    val isComingSoon: Boolean = false,
    val id: String? = null,
    val status: String = "active"
)

val categories = listOf(
    Category(
        id = "ai_assistant",
        name = "AI Assistant",
        subtitle = "Next-Gen Voice & Prediction Tools",
        badge = "AI Powered",
        icon = Icons.Default.AutoAwesome,
        color = Color(0xFFEDE7F6),
        gradientColors = listOf(Color(0xFF6366F1), Color(0xFF9333EA)),
        calculators = listOf(
            CalculatorItem(
                name = "Voice Lab Copilot",
                route = "voice-lab-copilot",
                icon = Icons.Default.Mic,
                subtitle = "Hands-free voice note logger & calculator controller",
                badge = "Active",
                id = "voice-lab-copilot",
                status = "active"
            ),
            CalculatorItem(
                name = "Reaction Path Predictor",
                route = "reaction-ai-predictor",
                icon = Icons.Default.Psychology,
                subtitle = "Predict organic reaction pathways & retrosynthesis",
                badge = "Coming Soon",
                id = "reaction-ai-predictor",
                isComingSoon = true,
                status = "coming_soon"
            ),
            CalculatorItem(
                name = "Spectra Auto-Interpreter (IR/NMR)",
                route = "spectra-vision-analyzer",
                icon = Icons.Default.Analytics,
                subtitle = "Multimodal AI spectrum interpretation & peak assignment",
                badge = "Vision AI",
                id = "spectra-vision-analyzer",
                isComingSoon = false,
                status = "ready"
            )
        )
    ),
    Category(
        id = "solutions",
        name = "Solution / Analytical Chem",
        icon = Icons.Default.Science,
        color = Bento1,
        calculators = listOf(
            CalculatorItem(
                name = "Target pH Adjuster",
                route = "target_ph_adjuster",
                icon = Icons.Default.Colorize,
                subtitle = "Calculate stock volume to reach target pH"
            ),
            CalculatorItem(
                name = "Salt Formation & Dissolution",
                route = "salt_dissolution",
                icon = SaltFormationDissolutionVectorIcon,
                subtitle = "Calculate stoichiometric base for acid neutralization & final salt concentration"
            ),
            CalculatorItem(
                name = "Solubility Predictor",
                route = "solubility_predictor",
                icon = SolubilityPredictorVectorIcon,
                subtitle = "Predict salt solubility and view precipitation rules"
            ),
            CalculatorItem(
                name = "Molarity Calculator",
                route = "molarity",
                icon = MolarityVectorIcon,
                subtitle = "Omni-directional solver for mass, volume, MW & molarity"
            ),
            CalculatorItem(
                name = "Buffer Preparation Library",
                route = "buffer_ph",
                icon = BufferPreparationVectorIcon,
                subtitle = "Calculate masses and titration volumes for pH buffers"
            ),
            CalculatorItem(
                name = "Concentration Calculator",
                route = "concentration",
                icon = ConcentrationVectorIcon,
                subtitle = "Dynamic solver for Molarity, %, and Density"
            ),
            CalculatorItem(
                name = "Serial Dilution Calculator",
                route = "serial_dilution",
                icon = SerialDilutionVectorIcon,
                subtitle = "Calculate multi-step dilutions (e.g., 1:10) & tube protocols"
            ),
            CalculatorItem(
                name = "Dilution Calculator",
                route = "solution_dilution",
                icon = SolutionDilutionVectorIcon,
                subtitle = "Calculate C₁V₁ = C₂V₂ parameters"
            ),
            CalculatorItem("Species Concentration Calculator", "species_concentration", icon = Icons.Default.Science, subtitle = "Precursor mass & stock volume from formula and target elemental species"),
            CalculatorItem(
                name = "Molality Calculator",
                route = "molality",
                icon = Icons.Default.Scale,
                subtitle = "Moles of solute per kilogram of solvent (mol/kg)"
            ),
            CalculatorItem(
                name = "Concentration Converter",
                route = "ppm_molarity",
                icon = ConcentrationConverterVectorIcon,
                subtitle = "Interconvert Molarity, ppm, % w/w, % w/v & % v/v"
            ),
            CalculatorItem(
                name = "Normality Calculator",
                route = "normality",
                subtitle = "Analytical solution prep & Eq. Weight DB"
            )
        )
    ),
    Category(
        id = "reactions",
        name = "Reactions & Stoichiometry",
        subtitle = "Stoichiometry, yield, limiting reagents & equation balancing",
        icon = Icons.Default.FlashOn,
        color = Bento3,
        calculators = listOf(
            CalculatorItem(
                name = "Universal Stoichiometry & Molar Converter",
                route = "universal_stoichiometry",
                icon = Icons.Default.SwapHoriz,
                subtitle = "Omnidirectional mass, moles, molecules & gas volume"
            ),
            CalculatorItem(
                name = "Molar Mass & Molecular Weight Calculator",
                route = "molar_mass",
                icon = Icons.Default.Scale,
                subtitle = "Empirical/molecular formula & mass % breakdown"
            ),
            CalculatorItem(
                name = "Molar Mass of Gas Calculator",
                route = "molar_mass_gas",
                icon = Icons.Default.Air,
                subtitle = "Ideal Gas Law PV=nRT & gas density"
            ),
            CalculatorItem(
                name = "Percent Yield Calculator",
                route = "percent_yield",
                icon = Icons.Default.Percent,
                subtitle = "Limiting reactant, theoretical yield & actual % recovery"
            ),
            CalculatorItem(
                name = "Chemical Equation Balancer",
                route = "chemical_equation_balancer",
                icon = Icons.Default.Balance,
                subtitle = "Stoichiometric coefficients & atom conservation audit"
            ),
            CalculatorItem(
                name = "Titration & Neutralization Calculator",
                route = "titration",
                icon = Icons.Default.Science,
                subtitle = "Equivalence point, pH curves & neutralization stoichiometry"
            ),
            CalculatorItem(
                name = "Reaction Kinetics & Arrhenius",
                route = "chemical_kinetics",
                icon = Icons.Default.Speed,
                subtitle = "Rate laws, activation energy (Ea) & half-life"
            ),
            CalculatorItem(
                name = "Catalyst TON & TOF Calculator",
                route = "/reactions/ton-tof",
                icon = Icons.Default.ElectricBolt,
                subtitle = "Turnover Number (TON), Turnover Frequency (TOF) & loading"
            ),
            CalculatorItem(
                name = "Atom Economy Calculator",
                route = "atom_economy",
                icon = Icons.Default.Eco,
                subtitle = "Green chemistry metric & theoretical atom utilization"
            ),
            CalculatorItem(
                name = "Reagent Selector",
                route = "reagent_selector_screen",
                icon = Icons.Default.ListAlt,
                subtitle = "Comprehensive analytical reagent lookup & properties"
            )
        )
    ),
    Category(
        id = "physical",
        name = "Physical Chemistry",
        icon = Icons.Default.Thermostat,
        color = Bento4,
        calculators = listOf(
            CalculatorItem(
                name = "Chemical Kinetics & Arrhenius",
                route = "chemical_kinetics",
                icon = Icons.Default.Speed,
                subtitle = "Activation Energy (Ea), Integrated Rate Laws (0, 1st, 2nd order), Half-Life"
            ),
            CalculatorItem(
                name = "Thermodynamics & Equilibrium",
                route = "thermodynamics",
                icon = Icons.Default.Thermostat,
                subtitle = "Gibbs Free Energy (ΔG), Enthalpy (ΔH), Entropy (ΔS), Van 't Hoff Eq"
            ),
            CalculatorItem(
                name = "Colligative Properties Suite",
                route = "colligative_properties",
                icon = Icons.Default.Opacity,
                subtitle = "Osmotic Pressure, Freezing Point Depression, Boiling Point Elevation, Raoult's Law"
            ),
            CalculatorItem(
                name = "Electrochemistry & Nernst Equation",
                route = "electrochemistry",
                icon = Icons.Default.Bolt,
                subtitle = "Cell Potential (E_cell), Nernst Non-Standard Eq, Faraday's Electrolysis"
            ),
            CalculatorItem(
                name = "Real Gases & Phase Equilibria",
                route = "real_gases",
                icon = Icons.Default.Air,
                subtitle = "Van der Waals Real Gas Eq, Clausius-Clapeyron Vapor Pressure"
            ),
            CalculatorItem(
                name = "Beer-Lambert & Spectrophotometry",
                route = "beer_lambert",
                icon = Icons.Default.LightMode,
                subtitle = "Absorbance, Transmittance (%T), Molar Extinction (ε), Path Length"
            )
        )
    ),
    Category(
        id = "spectroscopy",
        name = "Spectroscopy & Analysis",
        icon = Icons.Default.Visibility,
        color = Color(0xFFE8F5E9),
        calculators = listOf(
            CalculatorItem("31P / 19F NMR Analyzer", "heteroatom_nmr_analyzer"),
            CalculatorItem("13C-NMR Analyzer", "carbon_nmr_analyzer"),
            CalculatorItem("1H-NMR Peak Analyzer", "nmr_analyzer"),
            CalculatorItem("Raman Peak Analyzer", "raman_analyzer"),
            CalculatorItem("IR Frequency Lookup", "ir_lookup"),
            CalculatorItem("Free Chemical Databases", "chemical_databases"),
            CalculatorItem("Solvent & Miscibility Guide", "solvent_miscibility"),
            CalculatorItem("EDS Peak Analyzer", "eds_analyzer"),
            CalculatorItem("Material Analysis Recommender", "material_analysis"),
            CalculatorItem("pKa Calculator", "pka", icon = Icons.Default.Science, subtitle = "Acid dissociation constants Ka and pKa")
        )
    ),
    Category(
        id = "safety",
        name = "Lab Safety",
        icon = Icons.Default.Warning,
        color = Color(0xFFFFEBEE),
        calculators = listOf(
            CalculatorItem("NFPA 704 Diamond Guide", "nfpa_704"),
            CalculatorItem("Chemical Incompatibility", "chemical_incompatibility"),
            CalculatorItem("Emergency First-Aid", "emergency_first_aid"),
            CalculatorItem("GHS Hazard Symbols", "ghs_symbols"),
            CalculatorItem("Labware Cleaning Protocols", "labware_cleaning_guide"),
            CalculatorItem("Offline SDS Library", "offline_sds")
        )
    ),
    Category(
        id = "reference",
        name = "Reference Tools / General Chem",
        icon = Icons.Default.MenuBook,
        color = Color(0xFFF3E5F5),
        calculators = listOf(
            CalculatorItem(
                name = "MolSketch",
                route = "structure_analyzer",
                icon = Icons.Default.Hub,
                subtitle = "Native 2D molecule sketcher, ring fusion, & SMILES"
            ),
            CalculatorItem(
                name = "LabSetup",
                route = "chem_sketch",
                icon = Icons.Default.Architecture,
                subtitle = "92+ glassware, equipment, reaction arrows & schematic canvas"
            ),
            CalculatorItem("My Materials (Inventory)", "my_materials", icon = Icons.Default.Inventory2, subtitle = "Manage lab chemicals offline with PubChem CAS auto-fill"),
            CalculatorItem("Scientific Reference Center", "scientific_reference_center", icon = Icons.Default.LibraryBooks, subtitle = "PDF ingestion, full-text search, DOI metadata & nested folders"),
            CalculatorItem("Periodic Table", "periodic_table", icon = Icons.Default.TableChart, subtitle = "Interactive elements, electron configs, molar weights"),
            CalculatorItem("Lab Calc Sheet", "lab_calc_sheet", icon = Icons.Default.TableView, subtitle = "Mini spreadsheet, cell formulas, SUM/AVERAGE & CSV export"),
            CalculatorItem(
                name = "Calibration Curve & Regression",
                route = "calibration_curve",
                icon = Icons.Default.AutoGraph,
                subtitle = "Linear & non-linear curve fitting, regression models and interpolation"
            ),
            CalculatorItem(
                name = "4-Row pH Strip Analyzer",
                route = "ph_strip_analyzer",
                icon = Icons.Default.Colorize,
                subtitle = "Multi-row universal indicator strip scanner and CIELAB color matching"
            ),
            CalculatorItem(
                name = "Multi-Step Lab Stopwatch",
                route = "stopwatch",
                icon = Icons.Default.Timer,
                subtitle = "Sequential multi-sample tracking and lap timing"
            ),
            CalculatorItem(
                name = "Multi-Timer",
                route = "multitimer",
                icon = Icons.Default.HourglassTop,
                subtitle = "Concurrent countdown timers with custom user presets"
            ),
            CalculatorItem(
                name = "Scientific Unit Converter",
                route = "unit_converter",
                icon = Icons.Default.Calculate,
                subtitle = "Comprehensive multi-category conversions (Mass, Volume, Length, Density, etc.)"
            ),
            CalculatorItem(
                name = "Colorimeter & Color Extractor",
                route = "color_meter",
                icon = Icons.Default.Colorize,
                subtitle = "Live camera & image color sampling (RGB, HEX, HSV, CMYK) with software blank calibration"
            ),
            CalculatorItem("Color Difference (Delta E)", "color_difference", icon = Icons.Default.Compare, subtitle = "CIELAB ΔE*ab color comparison between reference & sample"),
            CalculatorItem("ChronoLens Time-Lapse", "timelapse", icon = Icons.Default.Timelapse, subtitle = "Background interval camera, screen-off headless capture & MP4 stitcher"),
            CalculatorItem("Lux Meter", "lux_meter", icon = Icons.Default.LightMode, subtitle = "Real-time ambient light measurement (lx, fc, EV) and illuminance data logging"),
            CalculatorItem("Dual Voice Data Logger", "audio_logger", icon = Icons.Default.Mic, subtitle = "Hands-free dual audio recording for sample IDs and lab measurements playback"),
            CalculatorItem("Digital Ruler & Particle Size", "digital_ruler", icon = Icons.Default.Straighten, subtitle = "Physical screen caliper, TEM/SEM nanoparticle auto-measurement & CSV data export")
        )
    ),
    Category(
        id = "wellness",
        name = "Lab Wellness & Focus",
        subtitle = "Ergonomics, Smart Timers, Soundscapes & Researcher Health",
        icon = Icons.Default.SelfImprovement,
        color = Color(0xFFE2EFE9),
        calculators = listOf(
            CalculatorItem(
                name = "Lab Pomodoro & Incubation Sync",
                route = "lab_pomodoro",
                icon = Icons.Default.Timer,
                subtitle = "Sync focus sprints with bench incubation steps"
            ),
            CalculatorItem(
                name = "Researcher Caffeine & Hydration Tracker",
                route = "caffeine_hydration",
                icon = Icons.Default.WaterDrop,
                subtitle = "Fluid balance, caffeine half-life & sleep readiness"
            ),
            CalculatorItem(
                name = "Pipetting & Microscope Stretch Coach",
                route = "ergonomics_stretch",
                icon = Icons.Default.AccessibilityNew,
                subtitle = "Guided ergonomics for RSI, carpal tunnel & neck strain"
            ),
            CalculatorItem(
                name = "Ambient Soundscapes & Focus Beats",
                route = "ambient_soundscapes",
                icon = Icons.Default.GraphicEq,
                subtitle = "Binaural beats & fume hood acoustic masking"
            ),
            CalculatorItem(
                name = "LabFlow: The Apparatus Architect",
                route = "lab_flow",
                icon = Icons.Default.Science,
                subtitle = "Glassware puzzle, fluid dynamics & daily synthesis challenge"
            ),
            CalculatorItem(
                name = "CipherLab: Fact Architect",
                route = "cipher_lab",
                icon = Icons.Default.Psychology,
                subtitle = "Two-stage scientific riddle word hunt & fact reconstruction"
            ),
            CalculatorItem(
                name = "Lab Timeline & Routine Scheduler",
                route = "lab-timeline-scheduler",
                icon = Icons.Default.ViewTimeline,
                subtitle = "Concurrent Gantt timeline, parallel tracks & sync alerts"
            )
        )
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    dashboardViewModel: DashboardViewModel,
    onNavigateToCategory: (String) -> Unit,
    onNavigateToCalculator: (String) -> Unit,
    onNavigateToFavorites: () -> Unit,
    onNavigateToNotebook: () -> Unit,
    onNavigateToWorkflow: () -> Unit,
    onNavigateToEmergency: () -> Unit = { onNavigateToCalculator("emergency_first_aid") },
    onNavigateToLabCalculator: () -> Unit = { onNavigateToCalculator("lab_calculator") },
    onNavigateToSearch: () -> Unit = { onNavigateToCalculator("search_tools") }
) {
    val favorites by dashboardViewModel.favorites.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val interactionSource = remember { MutableInteractionSource() }
                        val isPressed by interactionSource.collectIsPressedAsState()
                        val scale by animateFloatAsState(
                            targetValue = if (isPressed) 0.95f else 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessLow
                            ),
                            label = "launcherBadgeScale"
                        )
                        val infiniteTransition = rememberInfiniteTransition(label = "pulseTransition")
                        val pulseAlpha by infiniteTransition.animateFloat(
                            initialValue = 0.35f,
                            targetValue = 0.85f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(1400, easing = FastOutSlowInEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "pulseAlpha"
                        )

                        val tooltipState = rememberTooltipState()
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = {
                                PlainTooltip(
                                    containerColor = Color(0xFF1E293B),
                                    contentColor = Color.White,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Smart Lab Tape Calculator", fontSize = 12.sp)
                                }
                            },
                            state = tooltipState
                        ) {
                            Box(
                                modifier = Modifier
                                    .testTag("btnOpenLabCalculator")
                                    .graphicsLayer {
                                        scaleX = scale
                                        scaleY = scale
                                    }
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                Color(0xFF5E35B1),
                                                Color(0xFF7E57C2)
                                            )
                                        )
                                    )
                                    .border(
                                        width = 1.2.dp,
                                        color = Color(0xFFD1C4E9).copy(alpha = pulseAlpha),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = ripple(bounded = true, color = Color.White),
                                        onClick = onNavigateToLabCalculator
                                    )
                                    .focusable()
                                    .semantics {
                                        contentDescription = "Smart Lab Tape Calculator"
                                        role = Role.Button
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("C", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("LabCalc Pro", fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                    }
                },
                actions = {
                    IconButton(
                        onClick = onNavigateToSearch,
                        modifier = Modifier.testTag("btnSearchTools")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search Tools",
                            tint = PrimaryPurple
                        )
                    }
                    IconButton(
                        onClick = onNavigateToWorkflow,
                        modifier = Modifier.testTag("btnProjectWorkflow")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountTree,
                            contentDescription = "Project Workflow Mind Map",
                            tint = PrimaryPurple
                        )
                    }
                    IconButton(
                        onClick = onNavigateToNotebook,
                        modifier = Modifier.testTag("btnLabNotebook")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Book,
                            contentDescription = "Lab Notebook",
                            tint = PrimaryPurple
                        )
                    }
                    IconButton(
                        onClick = onNavigateToFavorites,
                        modifier = Modifier.testTag("btnFavorites")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Quick Access Favorites",
                            tint = Color(0xFFFFB300)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = TextDark
                )
            )
        },
        containerColor = BackgroundLight
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(categories) { category ->
                    CategoryCard(
                        category = category,
                        onClick = { onNavigateToCategory(category.id) }
                    )
                }
            }

            // Dedicated Emergency Floating Action Button (Fixed Bottom-Left, Symmetrical to Bottom-Right Gadget)
            EmergencySosFab(
                onClick = onNavigateToEmergency,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 20.dp, bottom = 24.dp)
            )

            // Lab Task Gadget (Bottom-Right)
            com.example.ui.todo.LabTaskGadget()
        }
    }
}

@Composable
fun EmergencySosFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "emergency_sos_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sos_scale"
    )
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.60f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sos_glow"
    )

    Box(
        modifier = modifier
            .testTag("emergency_sos_fab_wrapper")
            .size(56.dp),
        contentAlignment = Alignment.Center
    ) {
        // Red subtle radiating glow aura for active readiness (scaled without inflating layout bounds)
        Box(
            modifier = Modifier
                .size(56.dp)
                .scale(pulseScale * 1.15f)
                .clip(CircleShape)
                .background(Color(0xFFEF4444).copy(alpha = glowAlpha))
        )

        // 56dp Circular Medical Red/Crimson Floating Action Button
        Surface(
            onClick = onClick,
            modifier = Modifier
                .size(56.dp)
                .scale(pulseScale)
                .testTag("emergency_sos_fab"),
            shape = CircleShape,
            color = Color.Transparent,
            shadowElevation = 6.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFFEF4444), Color(0xFFB91C1C))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.LocalHospital,
                    contentDescription = "Emergency First-Aid SOS (1-Tap)",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

@Composable
fun CategoryCard(category: Category, onClick: () -> Unit) {
    val isGradient = category.gradientColors != null
    val isWellness = category.id == "wellness" || category.name.contains("Wellness", ignoreCase = true)
    val activeTimelineSession by com.example.ui.wellness.timeline.LabTimelineSessionManager.activeSession.collectAsStateWithLifecycle()
    val activeTimelineSeconds by com.example.ui.wellness.timeline.LabTimelineSessionManager.elapsedSeconds.collectAsStateWithLifecycle()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(148.dp)
            .clickable(onClick = onClick),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isGradient) Color.Transparent else category.color
        )
    ) {
        val backgroundModifier = if (isGradient && category.gradientColors != null) {
            Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(category.gradientColors))
        } else {
            Modifier.fillMaxSize()
        }

        val contentTextColor = if (isGradient) Color.White else TextDark
        val iconTint = if (isGradient) Color.White else TextDark
        val iconBg = if (isGradient) Color.White.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.6f)

        Column(
            modifier = backgroundModifier
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = category.icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                }

                if (isWellness && activeTimelineSession?.isRunning == true) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF065F46)
                    ) {
                        Text(
                            text = "🟢 ${com.example.ui.wellness.timeline.LabTimelineSessionManager.formatTime(activeTimelineSeconds)}",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF6EE7B7),
                            fontSize = 10.sp
                        )
                    }
                } else if (!category.badge.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isGradient) Color.White.copy(alpha = 0.25f) else PrimaryPurple.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = category.badge,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isGradient) Color.White else PrimaryPurple,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            Column {
                Text(
                    text = category.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = contentTextColor,
                    lineHeight = 17.sp,
                    maxLines = 2,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
                if (!category.subtitle.isNullOrBlank()) {
                    Text(
                        text = category.subtitle,
                        fontSize = 10.sp,
                        color = contentTextColor.copy(alpha = 0.85f),
                        lineHeight = 12.sp,
                        maxLines = 2,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
                Text(
                    text = "${category.calculators.size} Tools",
                    fontSize = 11.sp,
                    color = contentTextColor.copy(alpha = 0.75f),
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryListScreen(
    categoryName: String,
    dashboardViewModel: DashboardViewModel,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit
) {
    val category = categories.find {
        it.id.equals(categoryName, ignoreCase = true) ||
        it.name.equals(categoryName, ignoreCase = true) ||
        (categoryName == "ai_assistant" && (it.id == "ai_assistant" || it.name == "AI Assistant")) ||
        (categoryName == "ai-assistant" && (it.id == "ai_assistant" || it.name == "AI Assistant")) ||
        (categoryName == "AI Assistant" && (it.id == "ai_assistant" || it.name == "AI Assistant")) ||
        (categoryName == "stoichiometry" && (it.id == "reactions" || it.name == "Reactions & Stoichiometry")) ||
        (categoryName == "Chemical Reactions" && (it.id == "reactions" || it.name == "Reactions & Stoichiometry")) ||
        (categoryName == "wellness" && (it.id == "wellness" || it.name == "Lab Wellness & Focus")) ||
        (categoryName == "Physical & General Chem" && (it.id == "physical" || it.name == "Physical Chemistry")) ||
        (categoryName == "Mixtures & Solutions" && (it.id == "solutions" || it.name == "Solution / Analytical Chem")) ||
        (categoryName == "Other Tools" && (it.id == "reference" || it.name == "Reference Tools / General Chem"))
    }
    val favorites by dashboardViewModel.favorites.collectAsStateWithLifecycle()
    val isWellnessCategory = category?.id == "wellness" || category?.name?.contains("Wellness", ignoreCase = true) == true
    val isAiCategory = category?.id == "ai_assistant" || category?.name?.contains("AI Assistant", ignoreCase = true) == true
    val context = androidx.compose.ui.platform.LocalContext.current
    val activeAiProvider by com.example.data.ai.AiKeyVaultRepository.getInstance(context).activeProvider.collectAsStateWithLifecycle()
    val activeTimelineSession by com.example.ui.wellness.timeline.LabTimelineSessionManager.activeSession.collectAsStateWithLifecycle()
    val activeTimelineSeconds by com.example.ui.wellness.timeline.LabTimelineSessionManager.elapsedSeconds.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (category != null) {
                            val isGradient = category.gradientColors != null
                            val headerBg = if (isGradient && category.gradientColors != null) {
                                Brush.linearGradient(category.gradientColors)
                            } else {
                                Brush.linearGradient(listOf(category.color, category.color))
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.Transparent,
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(headerBg, RoundedCornerShape(8.dp))
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        category.icon,
                                        contentDescription = null,
                                        tint = if (isGradient) Color.White else PrimaryPurple,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                        }
                        Column {
                            Text(
                                text = category?.name ?: categoryName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (!category?.subtitle.isNullOrBlank()) {
                                Text(
                                    text = category!!.subtitle!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 11.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (isAiCategory) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF6366F1).copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, Color(0xFF6366F1).copy(alpha = 0.35f)),
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onNavigate("ai_key_vault") }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Key,
                                    contentDescription = "API Keys",
                                    tint = Color(0xFF6366F1),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "API Keys",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color(0xFF4F46E5)
                                )
                            }
                        }
                    }
                }
            )
        },
        containerColor = BackgroundLight
    ) { padding ->
        if (category != null) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)
            ) {
                if (isAiCategory) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onNavigate("ai_key_vault") },
                            color = Color(0xFFF5F3FF),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color(0xFFDDD6FE)),
                            tonalElevation = 1.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFF6366F1)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.Key,
                                            contentDescription = "API Keys",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "API Key Vault",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color(0xFF1E1B4B)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = Color(0xFF10B981).copy(alpha = 0.15f)
                                            ) {
                                                val providerDisplayName = com.example.data.ai.AiProvidersRegistry.providers[activeAiProvider]?.name ?: activeAiProvider.name
                                                Text(
                                                    text = "Active: $providerDisplayName",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                                    color = Color(0xFF047857),
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "Configure Gemini, OpenAI, Claude, Grok, OpenRouter, Groq",
                                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                            color = Color(0xFF6B7280),
                                            maxLines = 1
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFF6366F1),
                                    modifier = Modifier.clip(RoundedCornerShape(8.dp))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = "Configure",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White
                                        )
                                        Icon(
                                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                val displayCalculators = if (isAiCategory) {
                    category.calculators.filter { it.route != "ai_key_vault" && it.id != "ai_key_vault" }
                } else {
                    category.calculators
                }

                items(displayCalculators) { calc ->
                    val isFavorite = favorites.contains(calc.route)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (calc.isComingSoon) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            "${calc.name} is coming soon in the next AI update!",
                                            duration = SnackbarDuration.Short
                                        )
                                    }
                                } else {
                                    onNavigate(calc.route)
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = category.color,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                when (calc.route) {
                                    "normality" -> {
                                        Text(
                                            text = "N",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 18.sp,
                                            color = PrimaryPurple
                                        )
                                    }
                                    "molality" -> {
                                        Text(
                                            text = "m",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                            fontSize = 20.sp,
                                            color = PrimaryPurple
                                        )
                                    }
                                    "ppm_molarity" -> {
                                        ConcentrationConverterLeadingIcon(
                                            tint = PrimaryPurple,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                    else -> {
                                        Icon(
                                            imageVector = calc.icon ?: Icons.Default.Biotech,
                                            contentDescription = null,
                                            tint = PrimaryPurple,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = calc.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextDark,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (calc.badge != null) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (calc.isComingSoon) Color(0xFFF3E8FF) else Color(0xFFE8F5E9)
                                    ) {
                                        Text(
                                            text = calc.badge,
                                            color = if (calc.isComingSoon) Color(0xFF7C3AED) else Color(0xFF2E7D32),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            if (!calc.subtitle.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = calc.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 16.sp
                                )
                            }
                        }

                        if (!calc.isComingSoon) {
                            IconButton(onClick = { dashboardViewModel.toggleFavorite(calc.route) }) {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                                    contentDescription = if (isFavorite) "Remove from favorites" else "Add to favorites",
                                    tint = if (isFavorite) Color(0xFFFFC107) else OutlineColor,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Coming Soon",
                                tint = OutlineColor.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .padding(end = 12.dp)
                                    .size(18.dp)
                            )
                        }
                    }
                    HorizontalDivider(color = OutlineColor.copy(alpha = 0.3f))
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Category not found")
            }
        }
    }
}

/**
 * Custom Canvas-drawn leading icon for Concentration Converter:
 * A bold letter "C" centered inside a circular conversion arrow.
 */
@Composable
fun ConcentrationConverterLeadingIcon(
    tint: Color = PrimaryPurple,
    modifier: Modifier = Modifier.size(28.dp)
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 2.1.dp.toPx()
            val inset = strokeWidth / 2f + 1.dp.toPx()
            val arcDiameter = size.minDimension - inset * 2f
            val arcTopLeft = Offset(
                (size.width - arcDiameter) / 2f,
                (size.height - arcDiameter) / 2f
            )
            val arcSize = Size(arcDiameter, arcDiameter)

            // Draw circular conversion arc around the "C" (from 35° to 315°, leaving gap on right with arrowhead at top-right)
            drawArc(
                color = tint,
                startAngle = 40f,
                sweepAngle = 275f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // Draw arrowhead at the end of the arc (angle = 315° / -45°)
            val radius = arcDiameter / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            val endAngleRad = Math.toRadians(315.0)
            val tipX = center.x + (radius * kotlin.math.cos(endAngleRad)).toFloat()
            val tipY = center.y + (radius * kotlin.math.sin(endAngleRad)).toFloat()

            val arrowSize = 4.5.dp.toPx()
            val arrowPath = Path().apply {
                moveTo(tipX + arrowSize * 0.25f, tipY + arrowSize * 0.2f)
                lineTo(tipX - arrowSize * 0.95f, tipY + arrowSize * 0.15f)
                lineTo(tipX - arrowSize * 0.1f, tipY - arrowSize * 0.9f)
                close()
            }
            drawPath(path = arrowPath, color = tint)
        }

        Text(
            text = "C",
            fontWeight = FontWeight.ExtraBold,
            fontSize = 13.sp,
            color = tint
        )
    }
}

