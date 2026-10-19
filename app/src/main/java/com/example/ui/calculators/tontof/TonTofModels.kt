package com.example.ui.calculators.tontof

data class TonTofResult(
    val isValid: Boolean = false,
    val errorMessage: String? = null,
    val substrateMmol: Double = 0.0,
    val catalystMmol: Double = 0.0,
    val catLoadingMolPct: Double = 0.0,
    val catLoadingWtPct: Double? = null,
    val yieldPct: Double = 0.0,
    val ton: Double = 0.0,
    val tofPerHour: Double = 0.0,
    val tofPerSec: Double = 0.0,
    val timeInHours: Double = 0.0,
    val timeInSeconds: Double = 0.0
)

enum class TonTofMode {
    SIMPLE,
    DETAILED
}

enum class SubstrateAmountUnit(val label: String, val toMmol: Double) {
    MMOL("mmol", 1.0),
    MOL("mol", 1000.0),
    UMOL("µmol", 0.001)
}

enum class CatalystInputType {
    MOL_PERCENT,
    AMOUNT
}

enum class CatalystAmountUnit(val label: String, val toMmol: Double) {
    UMOL("µmol", 0.001),
    MMOL("mmol", 1.0),
    MOL("mol", 1000.0)
}

enum class MassUnit(val label: String, val toGrams: Double) {
    MG("mg", 0.001),
    G("g", 1.0),
    UG("µg", 0.000001),
    KG("kg", 1000.0)
}

enum class TimeUnit(val label: String, val toHours: Double, val toSeconds: Double) {
    SECONDS("s", 1.0 / 3600.0, 1.0),
    MINUTES("min", 1.0 / 60.0, 60.0),
    HOURS("h", 1.0, 3600.0),
    DAYS("days", 24.0, 86400.0)
}

enum class ProductInputMode {
    ISOLATED_MASS,
    YIELD_PERCENT
}

data class TonTofPreset(
    val name: String,
    val description: String,
    val mode: TonTofMode,
    // Simple Mode values
    val simpleSubstrateAmount: String = "1.0",
    val simpleSubstrateUnit: SubstrateAmountUnit = SubstrateAmountUnit.MMOL,
    val simpleYieldPct: String = "95.0",
    val simpleCatInputType: CatalystInputType = CatalystInputType.MOL_PERCENT,
    val simpleCatLoadingMolPct: String = "1.0",
    val simpleCatAmount: String = "0.01",
    val simpleCatAmountUnit: CatalystAmountUnit = CatalystAmountUnit.MMOL,
    val simpleTimeValue: String = "24",
    val simpleTimeUnit: TimeUnit = TimeUnit.HOURS,
    // Detailed Mode values
    val detailedSubstrateMass: String = "100.0",
    val detailedSubstrateMassUnit: MassUnit = MassUnit.MG,
    val detailedSubstrateMw: String = "150.0",
    val detailedCatalystMass: String = "1.5",
    val detailedCatalystMassUnit: MassUnit = MassUnit.MG,
    val detailedCatalystMw: String = "300.0",
    val detailedProductMode: ProductInputMode = ProductInputMode.YIELD_PERCENT,
    val detailedProductMass: String = "95.0",
    val detailedProductMassUnit: MassUnit = MassUnit.MG,
    val detailedProductMw: String = "150.0",
    val detailedYieldPct: String = "95.0",
    val detailedTimeValue: String = "24",
    val detailedTimeUnit: TimeUnit = TimeUnit.HOURS
)
