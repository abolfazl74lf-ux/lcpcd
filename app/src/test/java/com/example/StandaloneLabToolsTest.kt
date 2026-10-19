package com.example

import com.example.ui.calculators.labtape.STANDALONE_LAB_TOOLS
import org.junit.Assert.*
import org.junit.Test

class StandaloneLabToolsTest {

    @Test
    fun testStandaloneLabToolsPopulated() {
        assertTrue("Standalone lab tools should not be empty", STANDALONE_LAB_TOOLS.isNotEmpty())
        assertTrue("Standalone lab tools should contain at least 60 tools, found ${STANDALONE_LAB_TOOLS.size}", STANDALONE_LAB_TOOLS.size >= 60)

        // Verify all required chemistry disciplines exist
        val categories = STANDALONE_LAB_TOOLS.map { it.category }.distinct()
        assertTrue("Should contain Solutions category", categories.contains("Solutions"))
        assertTrue("Should contain Reactions category", categories.contains("Reactions"))
        assertTrue("Should contain Physical category", categories.contains("Physical"))
        assertTrue("Should contain Spectroscopy category", categories.contains("Spectroscopy"))
        assertTrue("Should contain Safety category", categories.contains("Safety"))
        assertTrue("Should contain Hardware & Ref category", categories.contains("Hardware & Ref"))
        assertTrue("Should contain Research & AI category", categories.contains("Research & AI"))

        // Verify IDs are all unique
        val ids = STANDALONE_LAB_TOOLS.map { it.id }
        assertEquals("All tool IDs should be unique", ids.size, ids.distinct().size)

        // Verify test tags and routes are non-empty
        STANDALONE_LAB_TOOLS.forEach { tool ->
            assertTrue("Tool ${tool.id} has empty title", tool.title.isNotBlank())
            assertTrue("Tool ${tool.id} has empty subtitle", tool.subtitle.isNotBlank())
            assertTrue("Tool ${tool.id} has empty route", tool.route.isNotBlank())
            assertTrue("Tool ${tool.id} has empty testTag", tool.testTag.isNotBlank())
            assertTrue("Tool ${tool.id} route should indicate importMode", tool.route.contains("importMode=true"))
        }
    }

    @Test
    fun testKeyChemistryCalculatorsPresentInTapeList() {
        val toolsMap = STANDALONE_LAB_TOOLS.associateBy { it.id }

        // Solutions
        assertNotNull("Molarity should be present", toolsMap["molarity"])
        assertNotNull("Dilution should be present", toolsMap["dilution"])
        assertNotNull("Species Conc should be present", toolsMap["species_conc"])
        assertNotNull("Normality should be present", toolsMap["normality"])
        assertNotNull("Buffer pH should be present", toolsMap["buffer_ph"])
        assertNotNull("Molality should be present", toolsMap["molality"])

        // Reactions
        assertNotNull("Stoichiometry should be present", toolsMap["universal_stoichiometry"])
        assertNotNull("Molar mass should be present", toolsMap["molar_mass"])
        assertNotNull("Titration should be present", toolsMap["titration"])
        assertNotNull("Yield should be present", toolsMap["percent_yield"])
        assertNotNull("Balancer should be present", toolsMap["chemical_equation_balancer"])

        // Physical
        assertNotNull("Kinetics should be present", toolsMap["chemical_kinetics"])
        assertNotNull("Thermo should be present", toolsMap["thermodynamics"])
        assertNotNull("Colligative should be present", toolsMap["colligative_properties"])
        assertNotNull("Beer-Lambert should be present", toolsMap["beer_lambert"])

        // Spectroscopy
        assertNotNull("1H NMR should be present", toolsMap["nmr_analyzer"])
        assertNotNull("13C NMR should be present", toolsMap["carbon_nmr_analyzer"])
        assertNotNull("IR should be present", toolsMap["ir_lookup"])
        assertNotNull("Raman should be present", toolsMap["raman_analyzer"])
        assertNotNull("JSME Structure should be present", toolsMap["structure_analyzer"])

        // Safety
        assertNotNull("Offline SDS should be present", toolsMap["offline_sds"])
        assertNotNull("Incompatibility should be present", toolsMap["chemical_incompatibility"])
        assertNotNull("First Aid should be present", toolsMap["emergency_first_aid"])
        assertNotNull("NFPA should be present", toolsMap["nfpa_704"])

        // Hardware & Ref
        assertNotNull("Unit converter should be present", toolsMap["unit_converter"])
        assertNotNull("Periodic table should be present", toolsMap["periodic_table"])
        assertNotNull("Lab Calc sheet should be present", toolsMap["lab_calc_sheet"])
        assertNotNull("pH strip should be present", toolsMap["ph_strip_analyzer"])
        assertNotNull("Colorimeter should be present", toolsMap["color_meter"])
    }
}
