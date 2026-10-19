package com.example

import com.example.ui.calculators.universalstoichiometry.*
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class UniversalStoichiometryTest {

    private lateinit var viewModel: UniversalStoichiometryViewModel

    @Before
    fun setUp() {
        viewModel = UniversalStoichiometryViewModel()
    }

    @Test
    fun testDefaultInitialization() {
        val state = viewModel.uiState.value
        assertEquals("H2O", state.formula)
        assertEquals(18.015, state.molarMass, 0.001)
        assertEquals(3, state.totalAtomsInFormula)
        assertEquals(1.0, state.baseMoles!!, 0.0001)
        assertEquals(2, state.elementBreakdown.size)
    }

    @Test
    fun testFormulaParsingH2SO4() {
        viewModel.onFormulaChanged("H2SO4")
        val state = viewModel.uiState.value
        assertNull(state.formulaError)
        // H: 2 * 1.008 = 2.016, S: 32.06, O: 4 * 15.999 = 63.996 -> Total ~98.072
        assertEquals(98.072, state.molarMass, 0.01)
        assertEquals(7, state.totalAtomsInFormula)
        assertEquals(3, state.elementBreakdown.size)

        val oxygen = state.elementBreakdown.first { it.symbol == "O" }
        assertEquals(4, oxygen.count)
        assertEquals(63.996, oxygen.atomicWeight * oxygen.count, 0.01)
    }

    @Test
    fun testFormulaParsingGlucose() {
        viewModel.onFormulaChanged("C6H12O6")
        val state = viewModel.uiState.value
        assertNull(state.formulaError)
        // C: 6 * 12.011 = 72.066, H: 12 * 1.008 = 12.096, O: 6 * 15.999 = 95.994 -> 180.156
        assertEquals(180.156, state.molarMass, 0.01)
        assertEquals(24, state.totalAtomsInFormula)
    }

    @Test
    fun testMassToMolesConversion() {
        viewModel.onFormulaChanged("H2O") // Mw = 18.015
        viewModel.onMassChanged("36.03")

        val state = viewModel.uiState.value
        assertNotNull(state.baseMoles)
        assertEquals(2.0, state.baseMoles!!, 0.01)
        assertEquals("2", state.molesText)
    }

    @Test
    fun testMolesToMassConversion() {
        viewModel.onFormulaChanged("NaCl") // Na: 22.99, Cl: 35.45 -> 58.44
        viewModel.onMolesChanged("0.5")

        val state = viewModel.uiState.value
        assertNotNull(state.baseMoles)
        assertEquals(0.5, state.baseMoles!!, 0.0001)

        val parsedMass = UniversalStoichiometryViewModel.parseScientific(state.massText)
        assertNotNull(parsedMass)
        assertEquals(29.22, parsedMass!!, 0.01)
    }

    @Test
    fun testScientificNotationParser() {
        assertEquals(6.022e23, UniversalStoichiometryViewModel.parseScientific("6.022e23")!!, 1e20)
        assertEquals(6.022e23, UniversalStoichiometryViewModel.parseScientific("6.022E23")!!, 1e20)
        assertEquals(1.5e22, UniversalStoichiometryViewModel.parseScientific("1.5 * 10^22")!!, 1e19)
        assertEquals(1.5e22, UniversalStoichiometryViewModel.parseScientific("1.5 × 10²²")!!, 1e19)
        assertEquals(1.5e-3, UniversalStoichiometryViewModel.parseScientific("1.5 × 10⁻³")!!, 1e-5)
    }

    @Test
    fun testParticlesConversionMoleculesAndAtoms() {
        viewModel.onFormulaChanged("H2O") // 3 atoms per molecule
        viewModel.onMolesChanged("1.0")

        var state = viewModel.uiState.value
        assertEquals(ParticleMode.MOLECULES, state.particleMode)
        assertTrue(state.particlesText.contains("6.022"))

        // Switch to total atoms mode -> should triple to ~1.8066e24
        viewModel.onParticleModeChanged(ParticleMode.TOTAL_ATOMS)
        state = viewModel.uiState.value
        assertTrue(state.particlesText.contains("1.8066") || state.particlesText.contains("1.807"))
    }

    @Test
    fun testGasVolumeAtSTPandRTP() {
        viewModel.onMolesChanged("1.0")
        viewModel.onGasConditionChanged(GasCondition.STP)

        var state = viewModel.uiState.value
        val stpLiters = UniversalStoichiometryViewModel.parseScientific(state.gasVolumeText)
        assertNotNull(stpLiters)
        assertEquals(22.414, stpLiters!!, 0.01)

        viewModel.onGasConditionChanged(GasCondition.RTP)
        state = viewModel.uiState.value
        val rtpLiters = UniversalStoichiometryViewModel.parseScientific(state.gasVolumeText)
        assertNotNull(rtpLiters)
        assertEquals(24.465, rtpLiters!!, 0.01)
    }

    @Test
    fun testSolutionVolumeAndMolarity() {
        viewModel.onFormulaChanged("NaOH") // Mw = 39.997
        viewModel.onMolesChanged("0.25") // 0.25 moles
        viewModel.onSolutionMolarityChanged("0.5") // 0.5 M -> Volume should be 0.25 / 0.5 = 0.5 L = 500 mL

        val state = viewModel.uiState.value
        val volumeMl = UniversalStoichiometryViewModel.parseScientific(state.solutionVolumeText)
        assertNotNull(volumeMl)
        assertEquals(500.0, volumeMl!!, 0.5)
    }

    @Test
    fun testPureLiquidDensityAndVolume() {
        viewModel.onFormulaChanged("H2O") // Mw = 18.015
        viewModel.onMolesChanged("2.0") // 2 moles = 36.03 g
        viewModel.onSolutionModeChanged(SolutionCardMode.PURE_LIQUID)
        viewModel.onLiquidDensityChanged("1.0") // Density 1.0 g/mL -> Volume should be 36.03 mL

        val state = viewModel.uiState.value
        val liquidVol = UniversalStoichiometryViewModel.parseScientific(state.liquidVolumeText)
        assertNotNull(liquidVol)
        assertEquals(36.03, liquidVol!!, 0.05)
    }

    @Test
    fun testPresetApplication() {
        val sulfuricAcidPreset = UniversalStoichiometryData.PRESETS.first { it.formula == "H2SO4" }
        viewModel.applyPreset(sulfuricAcidPreset)

        val state = viewModel.uiState.value
        assertEquals("H2SO4", state.formula)
        assertEquals(98.072, state.molarMass, 0.01)
        assertNull(state.formulaError)
    }

    @Test
    fun testRecentFormulasAndSelection() {
        // Initially has defaults including H2O
        assertTrue(viewModel.uiState.value.recentFormulas.contains("H2O"))

        // Add valid formula
        viewModel.onFormulaChanged("NaCl")
        val stateAfterNaCl = viewModel.uiState.value
        assertEquals("NaCl", stateAfterNaCl.formula)
        assertEquals("NaCl", stateAfterNaCl.recentFormulas.first())

        // Click a recent item
        viewModel.onRecentSelected("H2SO4")
        val stateAfterRecent = viewModel.uiState.value
        assertEquals("H2SO4", stateAfterRecent.formula)
        assertEquals(98.072, stateAfterRecent.molarMass, 0.01)
        assertEquals("H2SO4", stateAfterRecent.recentFormulas.first())
        assertTrue(stateAfterRecent.recentFormulas.size <= 5)
    }

    @Test
    fun testReset() {
        viewModel.onFormulaChanged("C6H12O6")
        viewModel.onMolesChanged("5.0")
        viewModel.resetAll()

        val state = viewModel.uiState.value
        assertEquals("H2O", state.formula)
        assertEquals(18.015, state.molarMass, 0.01)
        assertEquals(1.0, state.baseMoles!!, 0.001)
    }
}
