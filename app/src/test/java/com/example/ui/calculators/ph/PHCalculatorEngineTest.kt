package com.example.ui.calculators.ph

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PHCalculatorEngineTest {

    @Test
    fun testStrongAcidTargetAdjustment_stoichiometryCorrect() {
        // Target pH 3.0 in 1000 mL using 1.0 M monoprotic acid (HCl)
        val res = PHCalculatorEngine.calculateStrongTargetAdjustment(
            targetPh = 3.0,
            targetVolumeMl = 1000.0,
            stockMolarity = 1.0,
            proticity = 1,
            isAcid = true,
            tempC = 25.0
        )
        assertNotNull(res)
        assertEquals(3.0, res!!.targetPh, 0.001)
        assertEquals(1000.0, res.targetVolumeMl, 0.001)
        // [H+] = 10^-3 = 0.001 M. V_stock = 1000 * 0.001 / 1.0 = 1.0 mL
        assertEquals(1.0, res.stockVolumeMl, 0.001)
        assertEquals(999.0, res.waterVolumeMl, 0.001)
    }

    @Test
    fun testStrongAcidDiproticTargetAdjustment_accountsForProticity() {
        // Target pH 2.0 in 500 mL using 1.0 M diprotic acid (H2SO4, n=2)
        // [H+] = 10^-2 = 0.01 M. Total moles H+ = 0.01 * 0.5 = 0.005 mol
        // Stock H2SO4 delivers 2 mol H+ per mol acid => 0.005 / 2 = 0.0025 mol acid => 2.5 mL of 1.0 M
        val res = PHCalculatorEngine.calculateStrongTargetAdjustment(
            targetPh = 2.0,
            targetVolumeMl = 500.0,
            stockMolarity = 1.0,
            proticity = 2,
            isAcid = true,
            tempC = 25.0
        )
        assertNotNull(res)
        assertEquals(2.5, res!!.stockVolumeMl, 0.001)
        assertEquals(497.5, res.waterVolumeMl, 0.001)
    }

    @Test
    fun testStrongBaseTargetAdjustment_stoichiometryCorrect() {
        // Target pH 11.0 in 1000 mL using 1.0 M monoprotic base (NaOH) at 25°C (pKw ≈ 14.0)
        // pOH ≈ 3.0 => [OH-] ≈ 0.001 M. V_stock = 1000 * 0.001 / 1.0 ≈ 1.0 mL
        val res = PHCalculatorEngine.calculateStrongTargetAdjustment(
            targetPh = 11.0,
            targetVolumeMl = 1000.0,
            stockMolarity = 1.0,
            proticity = 1,
            isAcid = false,
            tempC = 25.0
        )
        assertNotNull(res)
        assertEquals(1.0, res!!.stockVolumeMl, 0.05)
        assertEquals(999.0, res.waterVolumeMl, 0.05)
    }

    @Test
    fun testBufferBuilder_equalRatioAtPKa() {
        // Target pH = 4.76, pKa = 4.76 (Acetic acid / acetate)
        // [Base]/[Acid] = 10^0 = 1.0. Fraction base = 0.5, fraction acid = 0.5
        // Target Volume = 1000 mL, buffer conc = 0.1 M => Total moles = 0.1 mol
        // moles acid = 0.05, moles base = 0.05
        // Stock acid = 1.0 M => 50.0 mL, Stock base = 1.0 M => 50.0 mL
        // Water = 1000 - 50 - 50 = 900.0 mL
        val res = PHCalculatorEngine.calculateBufferBuilder(
            targetPh = 4.76,
            pKa = 4.76,
            targetVolumeMl = 1000.0,
            bufferConcentrationM = 0.1,
            stockAcidMolarity = 1.0,
            stockBaseMolarity = 1.0
        )
        assertNotNull(res)
        assertEquals(1.0, res!!.ratioBaseToAcid, 0.001)
        assertEquals(50.0, res.acidVolumeMl, 0.01)
        assertEquals(50.0, res.baseVolumeMl, 0.01)
        assertEquals(900.0, res.waterVolumeMl, 0.01)
    }

    @Test
    fun testBufferBuilder_asymmetricRatioHendersonHasselbalch() {
        // Target pH = 5.76, pKa = 4.76 (pH = pKa + 1.0)
        // Ratio [Base]/[Acid] = 10^1.0 = 10.0
        // Fraction base = 10 / 11 = 0.90909
        // Fraction acid = 1 / 11 = 0.09091
        // Total moles = 0.1 * 1.0 = 0.1 mol
        // acid vol = 0.1 * (1/11) / 1.0 * 1000 = 9.09 mL
        // base vol = 0.1 * (10/11) / 1.0 * 1000 = 90.91 mL
        val res = PHCalculatorEngine.calculateBufferBuilder(
            targetPh = 5.76,
            pKa = 4.76,
            targetVolumeMl = 1000.0,
            bufferConcentrationM = 0.1,
            stockAcidMolarity = 1.0,
            stockBaseMolarity = 1.0
        )
        assertNotNull(res)
        assertEquals(10.0, res!!.ratioBaseToAcid, 0.01)
        assertEquals(9.09, res.acidVolumeMl, 0.02)
        assertEquals(90.91, res.baseVolumeMl, 0.02)
        assertEquals(900.0, res.waterVolumeMl, 0.05)
    }

    @Test
    fun testStandardConditions_pKwIsStrictly14() {
        val (Kw, pKw) = PHCalculatorEngine.getKwAtTemperature(25.0)
        assertEquals(14.00, pKw, 0.0001)
        assertEquals(1.0e-14, Kw, 1.0e-18)
    }

    @Test
    fun testPH12_50_calculatesPOH1_50_andRealisticConcentrations() {
        // When pH is 12.50, pOH must be 1.50 (NOT -3.90!)
        val res = PHCalculatorEngine.fromPH(12.50, 25.0)
        assertEquals(12.50, res.pH, 0.0001)
        assertEquals(1.50, res.pOH, 0.0001)
        // [OH-] = 10^-1.50 = 0.03162277 M (NOT ~7915 M!)
        assertEquals(0.03162277, res.ohConcentration, 0.0001)
        // [H+] = 10^-12.50 = 3.162277e-13 M
        assertEquals(3.162277e-13, res.hConcentration, 1.0e-16)
        assertEquals(14.00, res.pKw, 0.0001)
    }

    @Test
    fun testReverseConversions_consistentAcrossAll4Parameters() {
        // 1. fromPOH(1.50) -> pH 12.50
        val fromPoh = PHCalculatorEngine.fromPOH(1.50, 25.0)
        assertEquals(12.50, fromPoh.pH, 0.0001)
        assertEquals(0.03162277, fromPoh.ohConcentration, 0.0001)

        // 2. fromOHConcentration(0.03162277) -> pOH 1.50, pH 12.50
        val fromOh = PHCalculatorEngine.fromOHConcentration(0.03162277, 25.0)
        assertEquals(1.50, fromOh.pOH, 0.001)
        assertEquals(12.50, fromOh.pH, 0.001)

        // 3. fromHConcentration(1.0e-3) -> pH 3.00, pOH 11.00
        val fromH = PHCalculatorEngine.fromHConcentration(1.0e-3, 25.0)
        assertEquals(3.00, fromH.pH, 0.0001)
        assertEquals(11.00, fromH.pOH, 0.0001)
        assertEquals(1.0e-11, fromH.ohConcentration, 1.0e-15)
    }

    @Test
    fun testViewModelLiveSync_ph12_50UpdatesPohTo1_50() {
        val vm = PHViewModel()
        vm.onPHChanged("12.50")
        assertEquals(12.50, vm.activePH.value, 0.01)
        assertEquals(1.50, vm.activePOH.value, 0.01)
        assertEquals("1.50", vm.pohInput.value)
        assertEquals(0.03162, vm.activeOHConc.value, 0.001)

        // Test slider update
        vm.onSliderPHChanged(4.0)
        assertEquals(4.00, vm.activePH.value, 0.01)
        assertEquals(10.00, vm.activePOH.value, 0.01)
        assertEquals("4.00", vm.phInput.value)
        assertEquals("10.00", vm.pohInput.value)
    }

    @Test
    fun testStrongBase1M_calculatesPH14_andPOH0() {
        // 1 M Strong Base (Monoacidic, n=1, e.g. 1M NaOH) at 25°C
        // [OH-] = 1.0 M
        // pOH = -log10(1.0) = 0.000
        // pH = 14.00 - 0.00 = 14.000 (NOT 8.601!)
        // [H+] = 10^-14.0 = 1.0e-14 M
        val res = PHCalculatorEngine.calculateStrongBase(
            concentration = 1.0,
            basicity = 1,
            tempC = 25.0
        )
        assertEquals(1.0, res.ohConcentration, 0.0001)
        assertEquals(0.000, res.pOH, 0.0001)
        assertEquals(14.000, res.pH, 0.0001)
        assertEquals(1.0e-14, res.hConcentration, 1.0e-17)
    }

    @Test
    fun testStrongAcid1M_calculatesPH0_andPOH14() {
        // 1 M Strong Acid (Monoprotic, n=1, e.g. 1M HCl) at 25°C
        // [H+] = 1.0 M
        // pH = -log10(1.0) = 0.000
        // pOH = 14.00 - 0.00 = 14.000
        // [OH-] = 10^-14.0 = 1.0e-14 M
        val res = PHCalculatorEngine.calculateStrongAcid(
            concentration = 1.0,
            proticity = 1,
            tempC = 25.0
        )
        assertEquals(1.0, res.hConcentration, 0.0001)
        assertEquals(0.000, res.pH, 0.0001)
        assertEquals(14.000, res.pOH, 0.0001)
        assertEquals(1.0e-14, res.ohConcentration, 1.0e-17)
    }

    @Test
    fun testStrongBaseTab_viewModelProducesPH14For1MNaOH() {
        val vm = PHViewModel()
        vm.strongType.value = StrongType.BASE
        vm.strongProticity.value = 1
        vm.strongConcInput.value = "1.0"
        vm.strongConcUnit.value = ConcentrationUnit.Molar
        vm.calculateStrong()

        assertEquals(14.00, vm.activePH.value, 0.001)
        assertEquals(0.00, vm.activePOH.value, 0.001)
        assertEquals(1.0, vm.activeOHConc.value, 0.001)
        assertEquals(1.0e-14, vm.activeHConc.value, 1.0e-17)
    }
}
