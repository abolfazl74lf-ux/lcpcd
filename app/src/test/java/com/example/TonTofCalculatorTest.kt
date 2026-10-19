package com.example

import com.example.ui.calculators.tontof.*
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TonTofCalculatorTest {

    @Test
    fun testSimpleModeTonAndTofCalculation() = runTest {
        val viewModel = TonTofViewModel()
        viewModel.setMode(TonTofMode.SIMPLE)
        // 1.0 mmol substrate, 95% yield, 1 mol% catalyst loading, 24 h
        viewModel.setSimpleSubstrateAmount("1.0")
        viewModel.setSimpleSubstrateUnit(SubstrateAmountUnit.MMOL)
        viewModel.setSimpleYieldPct("95.0")
        viewModel.setSimpleCatInputType(CatalystInputType.MOL_PERCENT)
        viewModel.setSimpleCatLoadingMolPct("1.0")
        viewModel.setSimpleTimeValue("24")
        viewModel.setSimpleTimeUnit(TimeUnit.HOURS)

        val result = viewModel.result.first { it.isValid }
        assertTrue(result.isValid)
        assertEquals(1.0, result.substrateMmol, 0.001)
        assertEquals(0.01, result.catalystMmol, 0.0001)
        assertEquals(1.0, result.catLoadingMolPct, 0.001)
        // TON = (95 / 100) * (1.0 / 0.01) = 0.95 * 100 = 95.0
        assertEquals(95.0, result.ton, 0.01)
        // TOF (h^-1) = 95 / 24 ≈ 3.9583
        assertEquals(3.958, result.tofPerHour, 0.01)
        // TOF (s^-1) = 95 / (24 * 3600) ≈ 0.0011
        assertEquals(95.0 / (24.0 * 3600.0), result.tofPerSec, 0.0001)
    }

    @Test
    fun testDetailedModeTonAndTofCalculation() = runTest {
        val viewModel = TonTofViewModel()
        viewModel.setMode(TonTofMode.DETAILED)
        // Substrate: 500 mg, MW 150 g/mol -> n = 3.333 mmol
        viewModel.setDetailedSubstrateMass("500.0")
        viewModel.setDetailedSubstrateMassUnit(MassUnit.MG)
        viewModel.setDetailedSubstrateMw("150.0")

        // Catalyst: 5 mg, MW 1000 g/mol -> n = 0.005 mmol
        viewModel.setDetailedCatalystMass("5.0")
        viewModel.setDetailedCatalystMassUnit(MassUnit.MG)
        viewModel.setDetailedCatalystMw("1000.0")

        // 90% Yield, 10 hours
        viewModel.setDetailedProductMode(ProductInputMode.YIELD_PERCENT)
        viewModel.setDetailedYieldPct("90.0")
        viewModel.setDetailedTimeValue("10")
        viewModel.setDetailedTimeUnit(TimeUnit.HOURS)

        val result = viewModel.result.first { it.isValid }
        assertTrue(result.isValid)
        assertEquals(3.333, result.substrateMmol, 0.01)
        assertEquals(0.005, result.catalystMmol, 0.0001)
        // cat loading = (0.005 / 3.333) * 100 ≈ 0.15 mol%
        assertEquals(0.15, result.catLoadingMolPct, 0.01)
        // TON = 0.9 * (3.3333 / 0.005) = 600.0
        assertEquals(600.0, result.ton, 1.0)
        // TOF (h^-1) = 600 / 10 = 60.0 h^-1
        assertEquals(60.0, result.tofPerHour, 0.1)
    }

    @Test
    fun testZeroCatalystValidation() = runTest {
        val viewModel = TonTofViewModel()
        viewModel.setMode(TonTofMode.SIMPLE)
        viewModel.setSimpleCatLoadingMolPct("0.0")
        val result = viewModel.result.first { !it.isValid }
        assertFalse(result.isValid)
        assertNotNull(result.errorMessage)
    }
}
