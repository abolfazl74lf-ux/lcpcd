package com.example.ui.easteregg

import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Curated pool of non-intrusive anchor points across different tools.
 * Safe positions ensure no collision with primary action buttons, inputs, or FABs.
 */
enum class MicroBeakerAnchor(
    val route: String,
    val toolName: String,
    val locationDescription: String,
    val alignment: Alignment,
    val offsetX: Dp,
    val offsetY: Dp
) {
    DASHBOARD_HEADER(
        route = "dashboard",
        toolName = "Main Dashboard",
        locationDescription = "Perched subtly above category cards",
        alignment = Alignment.TopEnd,
        offsetX = (-16).dp,
        offsetY = 68.dp
    ),
    FAVORITES_FOOTER(
        route = "favorites",
        toolName = "Starred Tools",
        locationDescription = "Tucked in the bottom corner margin",
        alignment = Alignment.BottomStart,
        offsetX = 20.dp,
        offsetY = (-76).dp
    ),
    SDS_SEARCH_FOOTER(
        route = "offline_sds",
        toolName = "Offline SDS Library",
        locationDescription = "Resting near SDS footer notes",
        alignment = Alignment.BottomEnd,
        offsetX = (-20).dp,
        offsetY = (-80).dp
    ),
    BEER_LAMBERT_CORNER(
        route = "beer_lambert",
        toolName = "Beer-Lambert Spectrophotometry",
        locationDescription = "Top corner of absorbance calibration card",
        alignment = Alignment.TopEnd,
        offsetX = (-16).dp,
        offsetY = 72.dp
    ),
    UNIT_CONVERTER_CORNER(
        route = "unit_converter",
        toolName = "Unit Converter",
        locationDescription = "Discreetly docked in secondary toolbar margin",
        alignment = Alignment.TopEnd,
        offsetX = (-20).dp,
        offsetY = 68.dp
    ),
    PH_ANALYZER_FOOTER(
        route = "ph_strip_analyzer",
        toolName = "pH Strip Analyzer",
        locationDescription = "Lower margin of colorimetric scale",
        alignment = Alignment.BottomStart,
        offsetX = 16.dp,
        offsetY = (-76).dp
    )
}

data class MicrochemistryFact(
    val id: String,
    val title: String,
    val fact: String,
    val microscalePrinciple: String,
    val emoji: String = "🔬"
)

object MicrochemistryFactsCatalog {
    val FACTS = listOf(
        MicrochemistryFact(
            id = "fact_capillary",
            title = "Surface Tension & Capillary Dominance",
            fact = "At the 1 mL microscale, gravitational forces are eclipsed by surface tension. Liquids form tight convex or concave menisci that allow micro-drops to defy gravity in thin glass capillaries.",
            microscalePrinciple = "Bond Number (Bo) << 1 indicates surface tension dominates over buoyancy.",
            emoji = "💧"
        ),
        MicrochemistryFact(
            id = "fact_green_chem",
            title = "1000x Waste Reduction",
            fact = "Switching from standard 250 mL macroscale synthetic glassware to 1 mL microscale vials reduces hazardous solvent waste and reagent consumption by over 99.6%, earning microchemistry a central pillar in Green Chemistry.",
            microscalePrinciple = "Atom Economy & E-Factor minimization in academic research benches.",
            emoji = "🌿"
        ),
        MicrochemistryFact(
            id = "fact_reynolds",
            title = "Strict Laminar Flow",
            fact = "In microscale fluidics and micro-beakers, fluid flows strictly in smooth, parallel laminar sheets without turbulence. Mixing occurs purely through molecular diffusion rather than turbulent vortices.",
            microscalePrinciple = "Low Reynolds Number (Re < 10) eliminates convective vortex mixing.",
            emoji = "🌀"
        ),
        MicrochemistryFact(
            id = "fact_thermal",
            title = "Ultra-Fast Thermal Equilibrium",
            fact = "A 1 mL reaction vessel possesses an extraordinarily high surface-area-to-volume ratio (~6 cm⁻¹), enabling near-instantaneous heat dissipation and virtually eliminating hazardous runaway exotherms.",
            microscalePrinciple = "Heat Transfer: q = h · A · ΔT scales dramatically with high A/V ratios.",
            emoji = "⚡"
        ),
        MicrochemistryFact(
            id = "fact_evaporation",
            title = "Sub-Milligram Gravimetric Precision",
            fact = "Microchemists using 1 mL beakers frequently manipulate microgram (μg) quantities using quartz crystal microbalances capable of detecting mass variations equivalent to a single monolayer of adsorbed gas.",
            microscalePrinciple = "Sauerbrey Equation: Δf = -Cf · Δm relates resonant frequency shift to nanogram mass.",
            emoji = "⚖️"
        ),
        MicrochemistryFact(
            id = "fact_borosilicate",
            title = "Type 1 Class A Borosilicate Glass",
            fact = "Precision 1 mL micro-beakers are crafted from low-expansion Type 3.3 borosilicate glass, withstanding thermal shocks from -50°C dry-ice baths to +500°C bunsen flames without fracturing.",
            microscalePrinciple = "Coefficient of thermal expansion α ≈ 3.3 × 10⁻⁶ K⁻¹ prevents micro-fracturing.",
            emoji = "🧪"
        )
    )

    fun getFactForDate(dateString: String): MicrochemistryFact {
        val hash = kotlin.math.abs(dateString.hashCode())
        return FACTS[hash % FACTS.size]
    }
}
