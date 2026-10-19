package com.example.ui.calculators.labtape

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.example.data.calctape.CalcTapeEntity
import com.example.data.calctape.CalculationStep
import com.example.data.db.DatabaseProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SmartLabTapeNavigationTest {

    @Test
    fun testInitWithNewTapeId_startsEmpty() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val handle = SavedStateHandle(mapOf("tapeId" to "new"))

        val viewModel = SmartTapeViewModel(app, handle)

        assertTrue(viewModel.uiState.value.steps.isEmpty())
        assertEquals("New Laboratory Session", viewModel.uiState.value.sessionTitle)
    }

    @Test
    fun testInitWithNullTapeId_startsEmpty() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val handle = SavedStateHandle()

        val viewModel = SmartTapeViewModel(app, handle)

        assertTrue(viewModel.uiState.value.steps.isEmpty())
    }

    @Test
    fun testInitWithValidTapeId_loadsTapeSessionInstantly() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val dao = DatabaseProvider.getDatabase(app).calcTapeDao()

        val testTape = CalcTapeEntity(
            id = "tape-test-123",
            title = "Buffers Molarity Tape",
            steps = listOf(
                CalculationStep(
                    id = "step-1",
                    variableName = "R1",
                    title = "NaCl mass",
                    expression = "58.44 * 0.1",
                    result = 5.844,
                    resultFormatted = "5.844",
                    unit = "g"
                )
            ),
            timestamp = System.currentTimeMillis()
        )
        dao.insertTape(testTape)

        val handle = SavedStateHandle(mapOf("tapeId" to "tape-test-123"))
        val viewModel = SmartTapeViewModel(app, handle)

        // Allow coroutine to load
        kotlinx.coroutines.delay(200)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()

        assertEquals("Buffers Molarity Tape", viewModel.uiState.value.sessionTitle)
        assertEquals(1, viewModel.uiState.value.steps.size)
        assertEquals("58.44 * 0.1", viewModel.uiState.value.steps[0].expression)
        assertEquals(5.844, viewModel.uiState.value.steps[0].result ?: 0.0, 0.001)
    }

    @Test
    fun testClearAll_clearsSteps() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = SmartTapeViewModel(app, SavedStateHandle())

        viewModel.clearAll()

        assertTrue(viewModel.uiState.value.steps.isEmpty())
    }

    @Test
    fun testImportToolCalculation_populatesMetadataAndVariable() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = SmartTapeViewModel(app, SavedStateHandle())

        val params = mapOf(
            "Mass" to "5.844 g",
            "Molecular Weight" to "58.44 g/mol",
            "Volume" to "1000 mL",
            "Molarity" to "0.1 M"
        )
        val json = com.google.gson.Gson().toJson(params)

        viewModel.importToolCalculation("Molarity Calculator", json, "0.1")

        val steps = viewModel.uiState.value.steps
        assertEquals(1, steps.size)
        val step = steps[0]
        assertEquals("R1", step.variableName)
        assertEquals("Molarity Calculator", step.importedToolName)
        assertEquals("5.844 g", step.toolMetadata?.get("Mass"))
        assertEquals("58.44 g/mol", step.toolMetadata?.get("Molecular Weight"))
        assertEquals("1000 mL", step.toolMetadata?.get("Volume"))
        assertEquals(0.1, step.result ?: 0.0, 0.0001)
        assertEquals("M", step.unit)
    }

    @Test
    fun testInitWithImportArguments_automaticallyImportsContext() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val params = mapOf("Mass" to "10 g", "Volume" to "2 L")
        val json = com.google.gson.Gson().toJson(params)

        val handle = SavedStateHandle(
            mapOf(
                "tapeId" to "active",
                "toolName" to "Molarity",
                "paramsJson" to json,
                "finalResult" to "0.0855"
            )
        )
        val viewModel = SmartTapeViewModel(app, handle)

        val steps = viewModel.uiState.value.steps
        assertEquals(1, steps.size)
        val step = steps[0]
        assertEquals("R1", step.variableName)
        assertEquals("Molarity", step.importedToolName)
        assertEquals("10 g", step.toolMetadata?.get("Mass"))
        assertEquals(0.0855, step.result ?: 0.0, 0.0001)
    }

    @Test
    fun testImportedStepCanBeUsedInSubsequentMath() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = SmartTapeViewModel(app, SavedStateHandle())

        val params = mapOf("Molarity" to "0.5 M")
        val json = com.google.gson.Gson().toJson(params)
        viewModel.importToolCalculation("Molarity Calculator", json, "0.5")

        // Add a subsequent step using R1 in expression
        viewModel.appendToken("R1")
        viewModel.appendToken("*")
        viewModel.appendToken("2")
        viewModel.calculate()

        val steps = viewModel.uiState.value.steps
        assertEquals(2, steps.size)
        assertEquals("R1", steps[0].variableName)
        assertEquals("R2", steps[1].variableName)
        assertEquals(1.0, steps[1].result ?: 0.0, 0.0001)
    }

    @Test
    fun testImportFormulaStep_evaluatesPureMathFormulaNatively() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = SmartTapeViewModel(app, SavedStateHandle())

        // Formula: Mass / (MW * Vol) => 1 / (177 * 1)
        viewModel.importFormulaStep("Molarity", "1 / (177 * 1)")

        val steps = viewModel.uiState.value.steps
        assertEquals(1, steps.size)
        val step = steps[0]
        assertEquals("R1", step.variableName)
        assertEquals("Molarity", step.title)
        assertEquals("1 / (177 * 1)", step.expression)
        assertTrue(step.isValid)
        assertEquals(1.0 / 177.0, step.result ?: 0.0, 0.0001)
        assertTrue(step.resultFormatted.startsWith("0.0056"))
    }

    @Test
    fun testInitWithStepLabelAndFormula_evaluatesAndAssignsVariable() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val handle = SavedStateHandle(
            mapOf(
                "tapeId" to "active",
                "stepLabel" to "Molarity",
                "formula" to "1 / (177 * 2)"
            )
        )
        val viewModel = SmartTapeViewModel(app, handle)

        val steps = viewModel.uiState.value.steps
        assertEquals(1, steps.size)
        val step = steps[0]
        assertEquals("R1", step.variableName)
        assertEquals("Molarity", step.title)
        assertEquals("1 / (177 * 2)", step.expression)
        assertTrue(step.isValid)
        assertEquals(1.0 / (177.0 * 2.0), step.result ?: 0.0, 0.0001)
    }

    @Test
    fun testDynamicTool_DilutionStepAddedToJournal() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = SmartTapeViewModel(app, SavedStateHandle())
        viewModel.clearAll()

        viewModel.selectTool(DynamicStepTool.DILUTION)
        viewModel.dilutionC1.value = "2.0"
        viewModel.dilutionC1Unit.value = "M"
        viewModel.dilutionV1.value = "50"
        viewModel.dilutionV1Unit.value = "mL"
        viewModel.dilutionC2.value = "0.2"
        viewModel.dilutionC2Unit.value = "M"
        viewModel.dilutionV2.value = "" // Solve for V2
        viewModel.dilutionV2Unit.value = "mL"

        viewModel.calculateAndAddCurrentToolStep()

        val steps = viewModel.uiState.value.steps
        assertEquals(1, steps.size)
        val step = steps[0]
        assertEquals("R1", step.variableName)
        assertEquals("Dilution", step.title)
        assertEquals(500.0, step.result ?: 0.0, 0.01)
        assertEquals("mL", step.unit)
        assertTrue(step.expression.contains("2.0") && step.expression.contains("50"))
    }

    @Test
    fun testDynamicTool_SpeciesConcLiquidStepAddedToJournal() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = SmartTapeViewModel(app, SavedStateHandle())
        viewModel.clearAll()

        viewModel.selectTool(DynamicStepTool.SPECIES_CONC_LIQUID)
        viewModel.specLiqFormula.value = "CuSO4"
        viewModel.specLiqElement.value = "Cu"
        viewModel.specLiqTargetConc.value = "100"
        viewModel.specLiqTargetConcUnit.value = "mg/L (ppm)"
        viewModel.specLiqTargetVol.value = "500"
        viewModel.specLiqTargetVolUnit.value = "mL"
        viewModel.specLiqStockPercent.value = "12.5"
        viewModel.specLiqStockDensity.value = "1.0"

        viewModel.calculateAndAddCurrentToolStep()

        val steps = viewModel.uiState.value.steps
        assertEquals(1, steps.size)
        val step = steps[0]
        assertEquals("R1", step.variableName)
        assertEquals("Species Conc (Liquid)", step.title)
        assertTrue(step.result != null && step.result!! > 0.0)
        assertEquals("mL", step.unit)
    }

    @Test
    fun testDynamicTool_SpeciesConcSolidStepAddedToJournal() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = SmartTapeViewModel(app, SavedStateHandle())
        viewModel.clearAll()

        viewModel.selectTool(DynamicStepTool.SPECIES_CONC_SOLID)
        viewModel.specSolFormula.value = "CuSO4*5H2O"
        viewModel.specSolElement.value = "Cu"
        viewModel.specSolTargetConc.value = "100"
        viewModel.specSolTargetConcUnit.value = "mg/L (ppm)"
        viewModel.specSolTargetVol.value = "500"
        viewModel.specSolTargetVolUnit.value = "mL"

        viewModel.calculateAndAddCurrentToolStep()

        val steps = viewModel.uiState.value.steps
        assertEquals(1, steps.size)
        val step = steps[0]
        assertEquals("R1", step.variableName)
        assertEquals("Species Conc (Solid)", step.title)
        assertTrue(step.result != null && step.result!! > 0.0)
        assertEquals("g", step.unit)
    }

    @Test
    fun testDynamicTool_NormalityStepAddedToJournal() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = SmartTapeViewModel(app, SavedStateHandle())
        viewModel.clearAll()

        viewModel.selectTool(DynamicStepTool.NORMALITY)
        viewModel.normMass.value = "4.9"
        viewModel.normMassUnit.value = "g"
        viewModel.normEqWeight.value = "49.04"
        viewModel.normVol.value = "500"
        viewModel.normVolUnit.value = "mL"
        viewModel.normReagent.value = "H2SO4"

        viewModel.calculateAndAddCurrentToolStep()

        val steps = viewModel.uiState.value.steps
        assertEquals(1, steps.size)
        val step = steps[0]
        assertEquals("R1", step.variableName)
        assertEquals("Normality", step.title)
        assertEquals(0.2, step.result ?: 0.0, 0.01)
        assertEquals("N", step.unit)
    }

    @Test
    fun testDynamicTool_ConcentrationConverterStepAddedToJournal() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = SmartTapeViewModel(app, SavedStateHandle())
        viewModel.clearAll()

        viewModel.selectTool(DynamicStepTool.CONCENTRATION_CONVERTER)
        viewModel.convMass.value = "5.844"
        viewModel.convMassUnit.value = "g"
        viewModel.convVol.value = "500"
        viewModel.convVolUnit.value = "mL"
        viewModel.convMolarMass.value = "58.44"
        viewModel.convTargetUnit.value = "M"

        viewModel.calculateAndAddCurrentToolStep()

        val steps = viewModel.uiState.value.steps
        assertEquals(1, steps.size)
        val step = steps[0]
        assertEquals("R1", step.variableName)
        assertEquals("Concentration Converter", step.title)
        assertEquals(0.2, step.result ?: 0.0, 0.01)
        assertEquals("M", step.unit)
    }

    @Test
    fun testDynamicTool_MolarityStepAddedToJournal() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = SmartTapeViewModel(app, SavedStateHandle())
        viewModel.clearAll()

        viewModel.selectTool(DynamicStepTool.MOLARITY)
        viewModel.molarityMass.value = "1.0"
        viewModel.molarityMassUnit.value = "g"
        viewModel.molarityMw.value = "177.0"
        viewModel.molarityVolume.value = "2.0"
        viewModel.molarityVolumeUnit.value = "L"

        viewModel.calculateAndAddCurrentToolStep()

        val steps = viewModel.uiState.value.steps
        assertEquals(1, steps.size)
        val step = steps[0]
        assertEquals("R1", step.variableName)
        assertEquals("Molarity", step.title)
        assertEquals("1.0 / (177.0 * 2.0)", step.expression)
        assertEquals(1.0 / (177.0 * 2.0), step.result ?: 0.0, 0.0001)
        assertEquals("M", step.unit)
    }

    @Test
    fun testSequentialMixedToolJournal_CascadingCalculations() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = SmartTapeViewModel(app, SavedStateHandle())
        viewModel.clearAll()

        // 1. Step 1: Molarity
        viewModel.selectTool(DynamicStepTool.MOLARITY)
        viewModel.molarityMass.value = "58.44"
        viewModel.molarityMw.value = "58.44"
        viewModel.molarityVolume.value = "1.0"
        viewModel.calculateAndAddCurrentToolStep()

        // 2. Step 2: Dilution referencing R1 as stock C1
        viewModel.selectTool(DynamicStepTool.DILUTION)
        viewModel.dilutionC1.value = "R1"
        viewModel.dilutionV1.value = "10"
        viewModel.dilutionC2.value = "0.1"
        viewModel.dilutionV2.value = "" // solve for V2
        viewModel.calculateAndAddCurrentToolStep()

        // 3. Step 3: Normality
        viewModel.selectTool(DynamicStepTool.NORMALITY)
        viewModel.normMass.value = "4.9"
        viewModel.normEqWeight.value = "49.04"
        viewModel.normVol.value = "500"
        viewModel.normVolUnit.value = "mL"
        viewModel.calculateAndAddCurrentToolStep()

        val steps = viewModel.uiState.value.steps
        assertEquals(3, steps.size)
        assertEquals("R1", steps[0].variableName)
        assertEquals("Molarity", steps[0].title)
        assertEquals(1.0, steps[0].result ?: 0.0, 0.001)

        assertEquals("R2", steps[1].variableName)
        assertEquals("Dilution", steps[1].title)
        assertEquals(100.0, steps[1].result ?: 0.0, 0.001)

        assertEquals("R3", steps[2].variableName)
        assertEquals("Normality", steps[2].title)
        assertEquals(0.2, steps[2].result ?: 0.0, 0.001)
    }

    @Test
    fun testDynamicTool_SaltDissolutionStepAddedToJournal() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = SmartTapeViewModel(app, SavedStateHandle())
        viewModel.clearAll()

        viewModel.selectTool(DynamicStepTool.SALT_DISSOLUTION)
        viewModel.saltMode.value = "ACID"
        viewModel.saltCompoundMass.value = "500"
        viewModel.saltCompoundMassUnit.value = "mg"
        viewModel.saltCompoundMolarMass.value = "250.0"
        viewModel.saltCompoundPka.value = "4.5"
        viewModel.saltEquivalents.value = "1.0"
        viewModel.saltAgentConc.value = "1.0"

        viewModel.calculateAndAddCurrentToolStep()

        val steps = viewModel.uiState.value.steps
        assertEquals(1, steps.size)
        val step = steps[0]
        assertEquals("R1", step.variableName)
        assertEquals("Salt Dissolution", step.title)
        assertEquals(2.0, step.result ?: 0.0, 0.01)
        assertTrue(step.unit.contains("mL"))
        assertTrue(step.unit.contains("pH 6.5"))
    }

    @Test
    fun testKeypadInputRoutedToActiveFocusedField() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = SmartTapeViewModel(app, SavedStateHandle())

        viewModel.selectTool(DynamicStepTool.DILUTION)
        viewModel.setActiveFocusedField("dilution_c1")
        viewModel.dilutionC1.value = ""

        viewModel.handleKeypadToken("2")
        viewModel.handleKeypadToken(".")
        viewModel.handleKeypadToken("5")

        assertEquals("2.5", viewModel.dilutionC1.value)

        viewModel.handleKeypadBackspace()
        assertEquals("2.", viewModel.dilutionC1.value)

        viewModel.handleKeypadClear()
        assertEquals("", viewModel.dilutionC1.value)
    }

    @Test
    fun testIntentForResult_importedMolarityFormulaEvaluatesNatively() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = SmartTapeViewModel(app, SavedStateHandle())
        viewModel.clearAll()

        // Simulate returning from MolarityCalculatorScreen in importMode
        val importedFormula = "1 / (177 * 1)"
        val importedLabel = "Molarity"
        viewModel.importFormulaStep(importedLabel, importedFormula)

        val steps = viewModel.uiState.value.steps
        assertEquals(1, steps.size)
        val step = steps[0]
        assertEquals("R1", step.variableName)
        assertEquals("Molarity", step.title)
        assertEquals("1 / (177 * 1)", step.expression)
        assertTrue(step.isValid)
        assertEquals(1.0 / 177.0, step.result ?: 0.0, 0.0001)
        assertTrue(step.resultFormatted.startsWith("0.0056"))
    }

    @Test
    fun testIntentForResult_importedDilutionFormulaEvaluatesNatively() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = SmartTapeViewModel(app, SavedStateHandle())
        viewModel.clearAll()

        // Simulate returning from DilutionCalculatorScreen in importMode
        val importedFormula = "(2.0 * 50) / 0.2"
        val importedLabel = "Dilution"
        viewModel.importFormulaStep(importedLabel, importedFormula)

        val steps = viewModel.uiState.value.steps
        assertEquals(1, steps.size)
        val step = steps[0]
        assertEquals("R1", step.variableName)
        assertEquals("Dilution", step.title)
        assertEquals("(2.0 * 50) / 0.2", step.expression)
        assertTrue(step.isValid)
        assertEquals(500.0, step.result ?: 0.0, 0.001)
    }

    @Test
    fun testAddImportedStep_assignsNextRIdentifierAndEvaluatesNatively() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = SmartTapeViewModel(app, SavedStateHandle())
        viewModel.clearAll()

        // 1. First step
        viewModel.addImportedStep("Molarity", "1 / (177 * 1)")
        assertEquals(1, viewModel.uiState.value.steps.size)
        val step1 = viewModel.uiState.value.steps[0]
        assertEquals("R1", step1.variableName)
        assertEquals("Molarity", step1.title)
        assertEquals("1 / (177 * 1)", step1.expression)
        assertEquals(1.0 / 177.0, step1.result ?: 0.0, 0.0001)
        assertTrue(step1.isValid)

        // 2. Second step with null label
        viewModel.addImportedStep(null, "R1 * 50")
        assertEquals(2, viewModel.uiState.value.steps.size)
        val step2 = viewModel.uiState.value.steps[1]
        assertEquals("R2", step2.variableName)
        assertEquals("Calculation", step2.title)
        assertEquals("R1 * 50", step2.expression)
        assertEquals((1.0 / 177.0) * 50.0, step2.result ?: 0.0, 0.0001)
        assertTrue(step2.isValid)
    }

    @Test
    fun testEmptyStart_importsStepWithoutResettingSession() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val handle = SavedStateHandle(mapOf("tapeId" to "new"))
        val viewModel = SmartTapeViewModel(app, handle)
        assertTrue(viewModel.uiState.value.steps.isEmpty())

        // Simulate returning with imported step on empty start
        viewModel.addImportedStep("Molarity", "1 / (177 * 1)")
        assertEquals(1, viewModel.uiState.value.steps.size)
        assertEquals("R1", viewModel.uiState.value.steps[0].variableName)
        assertEquals("1 / (177 * 1)", viewModel.uiState.value.steps[0].expression)
        assertEquals(1.0 / 177.0, viewModel.uiState.value.steps[0].result ?: 0.0, 0.0001)
    }

    @Test
    fun testAddImportedStep_ignoresDuplicateBackToBackAddition() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = SmartTapeViewModel(app, SavedStateHandle())
        viewModel.clearAll()

        viewModel.addImportedStep("Molarity", "1 / (177 * 1)")
        assertEquals(1, viewModel.uiState.value.steps.size)

        // Attempting to add the exact same step immediately again
        viewModel.addImportedStep("Molarity", "1 / (177 * 1)")
        assertEquals(1, viewModel.uiState.value.steps.size)
    }

    @Test
    fun testIntentForResult_importedSpeciesConcentrationSolidEvaluatesNatively() {
        val speciesViewModel = com.example.ui.calculators.speciesconcentration.SpeciesConcentrationViewModel()
        speciesViewModel.updateFormula("CuSO4")
        speciesViewModel.selectTargetElements(setOf("Cu"))
        speciesViewModel.updateTargetConcentration("100") // 100 mg/L = 0.1 g/L
        speciesViewModel.updateTargetVolume("500") // 500 mL = 0.5 L

        val (formula, label) = speciesViewModel.getExportFormula(speciesViewModel.uiState.value)
        assertTrue(label.contains("Mass of CuSO4"))

        val app = ApplicationProvider.getApplicationContext<Application>()
        val tapeViewModel = SmartTapeViewModel(app, SavedStateHandle())
        tapeViewModel.clearAll()
        tapeViewModel.addImportedStep(label, formula)

        val steps = tapeViewModel.uiState.value.steps
        assertEquals(1, steps.size)
        val step = steps[0]
        assertEquals("R1", step.variableName)
        assertEquals(label, step.title)
        assertTrue(step.isValid)
        assertTrue((step.result ?: 0.0) > 0.0)
    }

    @Test
    fun testIntentForResult_importedSpeciesConcentrationLiquidEvaluatesNatively() {
        val speciesViewModel = com.example.ui.calculators.speciesconcentration.SpeciesConcentrationViewModel()
        speciesViewModel.setPrecursorMode(com.example.ui.calculators.speciesconcentration.PrecursorMode.Liquid)
        speciesViewModel.updateFormula("NaOCl")
        speciesViewModel.selectTargetElements(setOf("Cl"))
        speciesViewModel.updateTargetConcentration("200") // 200 mg/L
        speciesViewModel.updateTargetVolume("500") // 500 mL

        val (formula, label) = speciesViewModel.getExportFormula(speciesViewModel.uiState.value)
        assertTrue(label.contains("Pipette Vol of NaOCl"))

        val app = ApplicationProvider.getApplicationContext<Application>()
        val tapeViewModel = SmartTapeViewModel(app, SavedStateHandle())
        tapeViewModel.clearAll()
        tapeViewModel.addImportedStep(label, formula)

        val steps = tapeViewModel.uiState.value.steps
        assertEquals(1, steps.size)
        val step = steps[0]
        assertEquals("R1", step.variableName)
        assertEquals(label, step.title)
        assertTrue(step.isValid)
        assertTrue((step.result ?: 0.0) > 0.0)
    }

    @Test
    fun testIntentForResult_importedNormalityMassVolumeEvaluatesNatively() {
        val normalityViewModel = com.example.ui.calculators.normality.NormalityViewModel()
        normalityViewModel.selectMode(com.example.ui.calculators.normality.NormalityMode.MASS_VOLUME)
        normalityViewModel.massInput.value = "4.9" // 4.9 g
        normalityViewModel.eqWeightInput.value = "49" // H2SO4 EqW = 49 g/eq
        normalityViewModel.volInput.value = "1000" // 1000 mL = 1 L

        val (formula, label) = normalityViewModel.getExportFormula()
        assertTrue(label.contains("Normality"))

        val app = ApplicationProvider.getApplicationContext<Application>()
        val tapeViewModel = SmartTapeViewModel(app, SavedStateHandle())
        tapeViewModel.clearAll()
        tapeViewModel.addImportedStep(label, formula)

        val steps = tapeViewModel.uiState.value.steps
        assertEquals(1, steps.size)
        val step = steps[0]
        assertEquals("R1", step.variableName)
        assertEquals(label, step.title)
        assertEquals("4.9 / (49 * 1)", step.expression)
        assertTrue(step.isValid)
        assertEquals(0.1, step.result ?: 0.0, 0.0001)
    }

    @Test
    fun testIntentForResult_importedNormalityMolarityConverterEvaluatesNatively() {
        val normalityViewModel = com.example.ui.calculators.normality.NormalityViewModel()
        normalityViewModel.selectMode(com.example.ui.calculators.normality.NormalityMode.MOLARITY_CONVERTER)
        normalityViewModel.conversionDirection.value = com.example.ui.calculators.normality.MolarityConversionDirection.M_TO_N
        normalityViewModel.converterInputVal.value = "0.25"
        normalityViewModel.converterNFactor.value = 2

        val (formula, label) = normalityViewModel.getExportFormula()
        assertTrue(label.contains("Normality"))

        val app = ApplicationProvider.getApplicationContext<Application>()
        val tapeViewModel = SmartTapeViewModel(app, SavedStateHandle())
        tapeViewModel.clearAll()
        tapeViewModel.addImportedStep(label, formula)

        val steps = tapeViewModel.uiState.value.steps
        assertEquals(1, steps.size)
        val step = steps[0]
        assertEquals("R1", step.variableName)
        assertEquals(label, step.title)
        assertEquals("0.25 * 2", step.expression)
        assertTrue(step.isValid)
        assertEquals(0.5, step.result ?: 0.0, 0.0001)
    }
}
