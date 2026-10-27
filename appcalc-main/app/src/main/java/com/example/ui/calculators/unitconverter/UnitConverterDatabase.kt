package com.example.ui.calculators.unitconverter

object UnitConverterDatabase {

    val categories: List<UnitCategory> = listOf(
        // 1. Mass/Weight (Base: Gram - g)
        UnitCategory(
            categoryName = "Mass / Weight",
            baseUnitSymbol = "g",
            units = listOf(
                ConversionUnit("Kilogram", "kg", 1_000.0),
                ConversionUnit("Gram", "g", 1.0),
                ConversionUnit("Milligram", "mg", 1e-3),
                ConversionUnit("Microgram", "μg", 1e-6),
                ConversionUnit("Nanogram", "ng", 1e-9),
                ConversionUnit("Picogram", "pg", 1e-12),
                ConversionUnit("Pound", "lbs", 453.59237),
                ConversionUnit("Ounce", "oz", 28.349523125)
            )
        ),

        // 2. Volume (Base: Liter - L)
        UnitCategory(
            categoryName = "Volume",
            baseUnitSymbol = "L",
            units = listOf(
                ConversionUnit("Cubic Meter", "m³", 1_000.0),
                ConversionUnit("Liter", "L", 1.0),
                ConversionUnit("Deciliter", "dL", 0.1),
                ConversionUnit("Milliliter (cc)", "mL", 1e-3),
                ConversionUnit("Microliter", "μL", 1e-6),
                ConversionUnit("Nanoliter", "nL", 1e-9),
                ConversionUnit("Gallon (US)", "gal", 3.785411784)
            )
        ),

        // 3. Distance/Length (Base: Meter - m)
        UnitCategory(
            categoryName = "Length",
            baseUnitSymbol = "m",
            units = listOf(
                ConversionUnit("Kilometer", "km", 1_000.0),
                ConversionUnit("Meter", "m", 1.0),
                ConversionUnit("Centimeter", "cm", 0.01),
                ConversionUnit("Millimeter", "mm", 1e-3),
                ConversionUnit("Micrometer", "μm", 1e-6),
                ConversionUnit("Nanometer", "nm", 1e-9),
                ConversionUnit("Picometer", "pm", 1e-12),
                ConversionUnit("Ångström", "Å", 1e-10),
                ConversionUnit("Inch", "in", 0.0254),
                ConversionUnit("Foot", "ft", 0.3048)
            )
        ),

        // 4. Density (Base: g/cm³ - equivalent to 1 g/mL)
        UnitCategory(
            categoryName = "Density",
            baseUnitSymbol = "g/cm³",
            units = listOf(
                ConversionUnit("Gram per cubic centimeter", "g/cm³", 1.0),
                ConversionUnit("Kilogram per cubic meter", "kg/m³", 0.001),
                ConversionUnit("Milligram per milliliter", "mg/mL", 0.001),
                ConversionUnit("Gram per liter", "g/L", 0.001)
            )
        ),

        // 5. Energy (Base: Joule - J)
        UnitCategory(
            categoryName = "Energy",
            baseUnitSymbol = "J",
            units = listOf(
                ConversionUnit("Joule", "J", 1.0),
                ConversionUnit("Kilojoule", "kJ", 1_000.0),
                ConversionUnit("Calorie (thermochemical)", "cal", 4.184),
                ConversionUnit("Kilocalorie", "kcal", 4184.0),
                ConversionUnit("Electronvolt", "eV", 1.602176634e-19),
                ConversionUnit("Megaelectronvolt", "MeV", 1.602176634e-13),
                ConversionUnit("Erg", "erg", 1e-7)
            )
        ),

        // 6. Pressure (Base: Pascal - Pa)
        UnitCategory(
            categoryName = "Pressure",
            baseUnitSymbol = "Pa",
            units = listOf(
                ConversionUnit("Pascal", "Pa", 1.0),
                ConversionUnit("Kilopascal", "kPa", 1_000.0),
                ConversionUnit("Megapascal", "MPa", 1_000_000.0),
                ConversionUnit("Standard Atmosphere", "atm", 101325.0),
                ConversionUnit("Bar", "bar", 100000.0),
                ConversionUnit("Torr", "Torr", 133.322368421),
                ConversionUnit("Millimeter of Mercury", "mmHg", 133.322387415)
            )
        ),

        // 7. Viscosity (Base: Pa·s)
        UnitCategory(
            categoryName = "Viscosity",
            baseUnitSymbol = "Pa·s",
            units = listOf(
                ConversionUnit("Pascal-second", "Pa·s", 1.0),
                ConversionUnit("Millipascal-second", "mPa·s", 1e-3),
                ConversionUnit("Poise", "P", 0.1),
                ConversionUnit("Centipoise", "cP", 1e-3)
            )
        )
    )
}
