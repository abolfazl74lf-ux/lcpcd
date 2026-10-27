package com.example.ui.calculators.solubility

import kotlin.math.abs

enum class SolubilityStatus {
    SOLUBLE, INSOLUBLE, SLIGHTLY_SOLUBLE, DECOMPOSES
}

data class SolubilityResult(
    val status: SolubilityStatus,
    val formula: String,
    val molarMass: Double,
    val explanation: String,
    val exactSolubility: String? = null
)

object SolubilityEngine {

    /**
     * Quantitative lookup table mapping Pair(cation.displaySymbol, anion.displaySymbol)
     * to known aqueous solubility values at 20°C (or 25°C for trace precipitates).
     */
    val quantitativeSolubilityMap: Map<Pair<String, String>, String> = mapOf(
        // Notable Halide Exceptions
        ("Cu⁺" to "Cl⁻") to "0.004 g / 100 mL",
        ("Cu⁺" to "Br⁻") to "0.002 g / 100 mL",
        ("Cu⁺" to "I⁻") to "0.000042 g / 100 mL",
        ("Ag⁺" to "Cl⁻") to "0.00019 g / 100 mL",
        ("Ag⁺" to "Br⁻") to "0.000014 g / 100 mL",
        ("Ag⁺" to "I⁻") to "0.0000003 g / 100 mL",
        ("Pb²⁺" to "Cl⁻") to "0.99 g / 100 mL",
        ("Pb²⁺" to "Br⁻") to "0.84 g / 100 mL",
        ("Pb²⁺" to "I⁻") to "0.076 g / 100 mL",
        ("Hg₂²⁺" to "Cl⁻") to "0.00020 g / 100 mL",
        ("Hg₂²⁺" to "Br⁻") to "0.0000039 g / 100 mL",
        ("Hg₂²⁺" to "I⁻") to "0.00000002 g / 100 mL",
        ("Hg²⁺" to "I⁻") to "0.006 g / 100 mL",

        // Notable Sulfate Exceptions
        ("Ba²⁺" to "SO₄²⁻") to "0.00024 g / 100 mL",
        ("Pb²⁺" to "SO₄²⁻") to "0.0043 g / 100 mL",
        ("Sr²⁺" to "SO₄²⁻") to "0.0135 g / 100 mL",
        ("Ca²⁺" to "SO₄²⁻") to "0.205 g / 100 mL",
        ("Ag⁺" to "SO₄²⁻") to "0.80 g / 100 mL",
        ("Hg₂²⁺" to "SO₄²⁻") to "0.060 g / 100 mL",

        // Notable Hydroxide & Fluoride Exceptions
        ("Ca²⁺" to "OH⁻") to "0.173 g / 100 mL",
        ("Sr²⁺" to "OH⁻") to "1.77 g / 100 mL",
        ("Ba²⁺" to "OH⁻") to "3.89 g / 100 mL",
        ("Mg²⁺" to "OH⁻") to "0.00064 g / 100 mL",
        ("Cu²⁺" to "OH⁻") to "0.000003 g / 100 mL",
        ("Fe³⁺" to "OH⁻") to "0.00000002 g / 100 mL",
        ("Ca²⁺" to "F⁻") to "0.0016 g / 100 mL",
        ("Mg²⁺" to "F⁻") to "0.013 g / 100 mL",
        ("Pb²⁺" to "F⁻") to "0.067 g / 100 mL",
        ("Ag⁺" to "F⁻") to "180 g / 100 mL",

        // Common Insoluble Carbonates, Chromates & Sulfides
        ("Ca²⁺" to "CO₃²⁻") to "0.0013 g / 100 mL",
        ("Ba²⁺" to "CO₃²⁻") to "0.0024 g / 100 mL",
        ("Ag⁺" to "CO₃²⁻") to "0.0032 g / 100 mL",
        ("Pb²⁺" to "CO₃²⁻") to "0.00011 g / 100 mL",
        ("Ag⁺" to "CrO₄²⁻") to "0.0022 g / 100 mL",
        ("Pb²⁺" to "CrO₄²⁻") to "0.0000058 g / 100 mL",
        ("Pb²⁺" to "S²⁻") to "0.000000086 g / 100 mL",
        ("Hg²⁺" to "S²⁻") to "0.000000001 g / 100 mL",

        // Standard Soluble Lab Salts
        ("Na⁺" to "Cl⁻") to "35.9 g / 100 mL",
        ("Na⁺" to "OH⁻") to "109 g / 100 mL",
        ("Na⁺" to "CO₃²⁻") to "21.5 g / 100 mL",
        ("Na⁺" to "SO₄²⁻") to "19.5 g / 100 mL",
        ("Na⁺" to "NO₃⁻") to "87.6 g / 100 mL",
        ("Na⁺" to "CH₃COO⁻") to "46.4 g / 100 mL",
        ("K⁺" to "Cl⁻") to "34.2 g / 100 mL",
        ("K⁺" to "NO₃⁻") to "31.6 g / 100 mL",
        ("K⁺" to "OH⁻") to "112 g / 100 mL",
        ("K⁺" to "I⁻") to "144 g / 100 mL",
        ("K⁺" to "MnO₄⁻") to "6.4 g / 100 mL",
        ("Li⁺" to "Cl⁻") to "83.2 g / 100 mL",
        ("NH₄⁺" to "Cl⁻") to "37.2 g / 100 mL",
        ("NH₄⁺" to "SO₄²⁻") to "75.4 g / 100 mL",
        ("Ag⁺" to "NO₃⁻") to "216 g / 100 mL",
        ("Ag⁺" to "CH₃COO⁻") to "1.02 g / 100 mL",
        ("Pb²⁺" to "NO₃⁻") to "54.3 g / 100 mL",
        ("Cu²⁺" to "SO₄²⁻") to "20.3 g / 100 mL",
        ("Cu²⁺" to "Cl⁻") to "73.0 g / 100 mL",
        ("Fe²⁺" to "SO₄²⁻") to "25.6 g / 100 mL",
        ("Zn²⁺" to "SO₄²⁻") to "53.8 g / 100 mL",
        ("Mg²⁺" to "SO₄²⁻") to "35.1 g / 100 mL",
        ("Ca²⁺" to "Cl⁻") to "74.5 g / 100 mL",
        ("Hg²⁺" to "Cl⁻") to "6.5 g / 100 mL"
    )

    /**
     * Comprehensive CRC Handbook dataset mapping Pair("Cation Name (Symbol)", "Anion Name (Symbol)")
     * to exact quantitative or qualitative solubility values.
     */
    val exactSolubilityData: Map<Pair<String, String>, String> = mapOf(
        // Comprehensive Aluminum Compounds Solubility Data (CRC Handbook)
        Pair("Aluminum (Al³⁺)", "Acetate (CH₃COO⁻)") to "Soluble",
        Pair("Aluminum (Al³⁺)", "Borate (BO₃³⁻)") to "Insoluble",
        Pair("Aluminum (Al³⁺)", "Borohydride (BH₄⁻)") to "Reacts with water",
        Pair("Aluminum (Al³⁺)", "Bromate (BrO₃⁻)") to "Soluble",
        Pair("Aluminum (Al³⁺)", "Bromide (Br⁻)") to "Reacts with water",
        Pair("Aluminum (Al³⁺)", "Carbide (C⁴⁻)") to "Reacts with water",
        Pair("Aluminum (Al³⁺)", "Chlorate (ClO₃⁻)") to "Very Soluble",
        Pair("Aluminum (Al³⁺)", "Chloride (Cl⁻)") to "45.1 g / 100 mL",
        Pair("Aluminum (Al³⁺)", "Ethanolate (C₂H₅O⁻)") to "Reacts with water",
        Pair("Aluminum (Al³⁺)", "Fluoride (F⁻)") to "0.50 g / 100 mL",
        Pair("Aluminum (Al³⁺)", "Hexafluorosilicate (SiF₆²⁻)") to "Soluble",
        Pair("Aluminum (Al³⁺)", "Hydride (H⁻)") to "Reacts with water",
        Pair("Aluminum (Al³⁺)", "Hydroxide (OH⁻)") to "Insoluble",
        Pair("Aluminum (Al³⁺)", "Iodide (I⁻)") to "Reacts with water",
        Pair("Aluminum (Al³⁺)", "Lactate (C₃H₅O₃⁻)") to "Very Soluble",
        Pair("Aluminum (Al³⁺)", "Molybdate (MoO₄²⁻)") to "Insoluble",
        Pair("Aluminum (Al³⁺)", "Nitrate (NO₃⁻)") to "68.9 g / 100 mL",
        Pair("Aluminum (Al³⁺)", "Nitride (N³⁻)") to "Reacts with water",
        Pair("Aluminum (Al³⁺)", "Oleate (C₁₈H₃₃O₂⁻)") to "Insoluble",
        Pair("Aluminum (Al³⁺)", "Oxalate (C₂O₄²⁻)") to "Insoluble",
        Pair("Aluminum (Al³⁺)", "Oxide (O²⁻)") to "Insoluble",
        Pair("Aluminum (Al³⁺)", "Palmitate (C₁₆H₃₁O₂⁻)") to "Insoluble",
        Pair("Aluminum (Al³⁺)", "Perchlorate (ClO₄⁻)") to "55.0 g / 100 mL",
        Pair("Aluminum (Al³⁺)", "Phosphate (PO₄³⁻)") to "Insoluble",
        Pair("Aluminum (Al³⁺)", "Phosphide (P³⁻)") to "Reacts with water",
        Pair("Aluminum (Al³⁺)", "Selenide (Se²⁻)") to "Reacts with water",
        Pair("Aluminum (Al³⁺)", "Silicate (SiO₃²⁻)") to "Insoluble",
        Pair("Aluminum (Al³⁺)", "Stearate (C₁₈H₃₅O₂⁻)") to "Insoluble",
        Pair("Aluminum (Al³⁺)", "Sulfate (SO₄²⁻)") to "38.5 g / 100 mL",
        Pair("Aluminum (Al³⁺)", "Sulfide (S²⁻)") to "Reacts with water",
        Pair("Aluminum (Al³⁺)", "Thiocyanate (SCN⁻)") to "Soluble",

        // Zinc (Zn²⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Zinc (Zn²⁺)", "Acetate (CH₃COO⁻)") to "30.0 g / 100 mL",
        Pair("Zinc (Zn²⁺)", "Arsenate (AsO₄³⁻)") to "0.000078 g / 100 mL",
        Pair("Zinc (Zn²⁺)", "Borate (BO₃³⁻)") to "0.007 g / 100 mL",
        Pair("Zinc (Zn²⁺)", "Bromide (Br⁻)") to "488.0 g / 100 mL",
        Pair("Zinc (Zn²⁺)", "Carbonate (CO₃²⁻)") to "0.000091 g / 100 mL",
        Pair("Zinc (Zn²⁺)", "Chlorate (ClO₃⁻)") to "200.0 g / 100 mL",
        Pair("Zinc (Zn²⁺)", "Chloride (Cl⁻)") to "408.0 g / 100 mL",
        Pair("Zinc (Zn²⁺)", "Chromate (CrO₄²⁻)") to "3.08 g / 100 mL",
        Pair("Zinc (Zn²⁺)", "Cyanide (CN⁻)") to "0.00047 g / 100 mL",
        Pair("Zinc (Zn²⁺)", "Fluoride (F⁻)") to "1.55 g / 100 mL",
        Pair("Zinc (Zn²⁺)", "Formate (HCOO⁻)") to "5.2 g / 100 mL",
        Pair("Zinc (Zn²⁺)", "Hydroxide (OH⁻)") to "0.000042 g / 100 mL",
        Pair("Zinc (Zn²⁺)", "Iodate (IO₃⁻)") to "0.64 g / 100 mL",
        Pair("Zinc (Zn²⁺)", "Iodide (I⁻)") to "438.0 g / 100 mL",
        Pair("Zinc (Zn²⁺)", "Nitrate (NO₃⁻)") to "120.0 g / 100 mL",
        Pair("Zinc (Zn²⁺)", "Oxalate (C₂O₄²⁻)") to "0.0026 g / 100 mL",
        Pair("Zinc (Zn²⁺)", "Oxide (O²⁻)") to "Insoluble",
        Pair("Zinc (Zn²⁺)", "Perchlorate (ClO₄⁻)") to "121.3 g / 100 mL",
        Pair("Zinc (Zn²⁺)", "Phosphate (PO₄³⁻)") to "Insoluble",
        Pair("Zinc (Zn²⁺)", "Selenate (SeO₄²⁻)") to "63.4 g / 100 mL",
        Pair("Zinc (Zn²⁺)", "Sulfate (SO₄²⁻)") to "57.7 g / 100 mL",
        Pair("Zinc (Zn²⁺)", "Sulfide (S²⁻)") to "Insoluble",
        Pair("Zinc (Zn²⁺)", "Sulfite (SO₃²⁻)") to "0.224 g / 100 mL",

        // Tungsten(II) (W²⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Tungsten(II) (W²⁺)", "Bromide (Br⁻)") to "Insoluble",
        Pair("Tungsten(II) (W²⁺)", "Chloride (Cl⁻)") to "Slightly Soluble",
        Pair("Tungsten(II) (W²⁺)", "Iodide (I⁻)") to "Insoluble",

        // Tungsten(III) (W³⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Tungsten(III) (W³⁺)", "Bromide (Br⁻)") to "Insoluble",
        Pair("Tungsten(III) (W³⁺)", "Chloride (Cl⁻)") to "Reacts with water",
        Pair("Tungsten(III) (W³⁺)", "Iodide (I⁻)") to "Insoluble",

        // Tungsten(IV) (W⁴⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Tungsten(IV) (W⁴⁺)", "Bromide (Br⁻)") to "Reacts with water",
        Pair("Tungsten(IV) (W⁴⁺)", "Chloride (Cl⁻)") to "Reacts with water",
        Pair("Tungsten(IV) (W⁴⁺)", "Fluoride (F⁻)") to "Reacts with water",
        Pair("Tungsten(IV) (W⁴⁺)", "Iodide (I⁻)") to "Reacts with water",
        Pair("Tungsten(IV) (W⁴⁺)", "Oxide (O²⁻)") to "Insoluble",
        Pair("Tungsten(IV) (W⁴⁺)", "Sulfide (S²⁻)") to "Insoluble",

        // Tungsten(V) (W⁵⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Tungsten(V) (W⁵⁺)", "Bromide (Br⁻)") to "Reacts with water",
        Pair("Tungsten(V) (W⁵⁺)", "Chloride (Cl⁻)") to "Reacts with water",
        Pair("Tungsten(V) (W⁵⁺)", "Fluoride (F⁻)") to "Reacts with water",

        // Tungsten(VI) (W⁶⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Tungsten(VI) (W⁶⁺)", "Bromide (Br⁻)") to "Reacts with water",
        Pair("Tungsten(VI) (W⁶⁺)", "Chloride (Cl⁻)") to "Reacts with water",
        Pair("Tungsten(VI) (W⁶⁺)", "Fluoride (F⁻)") to "Reacts with water",
        Pair("Tungsten(VI) (W⁶⁺)", "Oxide (O²⁻)") to "Insoluble",
        Pair("Tungsten(VI) (W⁶⁺)", "Sulfide (S²⁻)") to "Slightly Soluble",

        // Tin(II) (Sn²⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Tin(II) (Sn²⁺)", "Bromide (Br⁻)") to "85.0 g / 100 mL",
        Pair("Tin(II) (Sn²⁺)", "Chloride (Cl⁻)") to "178.0 g / 100 mL",
        Pair("Tin(II) (Sn²⁺)", "Fluoride (F⁻)") to "Slightly Soluble",
        Pair("Tin(II) (Sn²⁺)", "Hydroxide (OH⁻)") to "Insoluble",
        Pair("Tin(II) (Sn²⁺)", "Iodide (I⁻)") to "0.98 g / 100 mL",
        Pair("Tin(II) (Sn²⁺)", "Oxalate (C₂O₄²⁻)") to "Insoluble",
        Pair("Tin(II) (Sn²⁺)", "Oxide (O²⁻)") to "Insoluble",
        Pair("Tin(II) (Sn²⁺)", "Sulfate (SO₄²⁻)") to "18.8 g / 100 mL",
        Pair("Tin(II) (Sn²⁺)", "Sulfide (S²⁻)") to "Insoluble",

        // Tin(IV) (Sn⁴⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Tin(IV) (Sn⁴⁺)", "Bromide (Br⁻)") to "Very Soluble",
        Pair("Tin(IV) (Sn⁴⁺)", "Chloride (Cl⁻)") to "Reacts with water",
        Pair("Tin(IV) (Sn⁴⁺)", "Fluoride (F⁻)") to "Reacts with water",
        Pair("Tin(IV) (Sn⁴⁺)", "Iodide (I⁻)") to "Reacts with water",
        Pair("Tin(IV) (Sn⁴⁺)", "Oxide (O²⁻)") to "Insoluble",
        Pair("Tin(IV) (Sn⁴⁺)", "Sulfide (S²⁻)") to "Insoluble",

        // Titanium(II) (Ti²⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Titanium(II) (Ti²⁺)", "Bromide (Br⁻)") to "Reacts with water",
        Pair("Titanium(II) (Ti²⁺)", "Chloride (Cl⁻)") to "Reacts with water",
        Pair("Titanium(II) (Ti²⁺)", "Iodide (I⁻)") to "Reacts with water",
        Pair("Titanium(II) (Ti²⁺)", "Oxide (O²⁻)") to "Insoluble",
        Pair("Titanium(II) (Ti²⁺)", "Sulfide (S²⁻)") to "Insoluble",

        // Titanium(III) (Ti³⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Titanium(III) (Ti³⁺)", "Bromide (Br⁻)") to "Soluble",
        Pair("Titanium(III) (Ti³⁺)", "Chloride (Cl⁻)") to "Reacts with water",
        Pair("Titanium(III) (Ti³⁺)", "Fluoride (F⁻)") to "Insoluble",
        Pair("Titanium(III) (Ti³⁺)", "Sulfate (SO₄²⁻)") to "Soluble",

        // Titanium(IV) (Ti⁴⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Titanium(IV) (Ti⁴⁺)", "Bromide (Br⁻)") to "Reacts with water",
        Pair("Titanium(IV) (Ti⁴⁺)", "Chloride (Cl⁻)") to "Reacts with water",
        Pair("Titanium(IV) (Ti⁴⁺)", "Fluoride (F⁻)") to "Reacts with water",
        Pair("Titanium(IV) (Ti⁴⁺)", "Iodide (I⁻)") to "Reacts with water",
        Pair("Titanium(IV) (Ti⁴⁺)", "Oxide (O²⁻)") to "Insoluble",
        Pair("Titanium(IV) (Ti⁴⁺)", "Sulfate (SO₄²⁻)") to "Reacts with water",

        // Strontium (Sr²⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Strontium (Sr²⁺)", "Acetate (CH₃COO⁻)") to "2.10 g / 100 mL",
        Pair("Strontium (Sr²⁺)", "Bromate (BrO₃⁻)") to "3.77 g / 100 mL",
        Pair("Strontium (Sr²⁺)", "Bromide (Br⁻)") to "107.0 g / 100 mL",
        Pair("Strontium (Sr²⁺)", "Carbide (C⁴⁻)") to "Insoluble",
        Pair("Strontium (Sr²⁺)", "Carbonate (CO₃²⁻)") to "0.00034 g / 100 mL",
        Pair("Strontium (Sr²⁺)", "Chlorate (ClO₃⁻)") to "176.0 g / 100 mL",
        Pair("Strontium (Sr²⁺)", "Chloride (Cl⁻)") to "54.7 g / 100 mL",
        Pair("Strontium (Sr²⁺)", "Chromate (CrO₄²⁻)") to "0.106 g / 100 mL",
        Pair("Strontium (Sr²⁺)", "Fluoride (F⁻)") to "0.021 g / 100 mL",
        Pair("Strontium (Sr²⁺)", "Formate (HCOO⁻)") to "9.10 g / 100 mL",
        Pair("Strontium (Sr²⁺)", "Hydroxide (OH⁻)") to "2.25 g / 100 mL",
        Pair("Strontium (Sr²⁺)", "Iodate (IO₃⁻)") to "0.165 g / 100 mL",
        Pair("Strontium (Sr²⁺)", "Iodide (I⁻)") to "177.0 g / 100 mL",
        Pair("Strontium (Sr²⁺)", "Nitrate (NO₃⁻)") to "80.2 g / 100 mL",
        Pair("Strontium (Sr²⁺)", "Nitrite (NO₂⁻)") to "72.1 g / 100 mL",
        Pair("Strontium (Sr²⁺)", "Oxalate (C₂O₄²⁻)") to "0.00005 g / 100 mL",
        Pair("Strontium (Sr²⁺)", "Oxide (O²⁻)") to "Reacts with water",
        Pair("Strontium (Sr²⁺)", "Perchlorate (ClO₄⁻)") to "306.0 g / 100 mL",
        Pair("Strontium (Sr²⁺)", "Permanganate (MnO₄⁻)") to "250.0 g / 100 mL",
        Pair("Strontium (Sr²⁺)", "Phosphate (PO₄³⁻)") to "0.000011 g / 100 mL",
        Pair("Strontium (Sr²⁺)", "Selenate (SeO₄²⁻)") to "0.115 g / 100 mL",
        Pair("Strontium (Sr²⁺)", "Sulfate (SO₄²⁻)") to "0.0135 g / 100 mL",
        Pair("Strontium (Sr²⁺)", "Sulfite (SO₃²⁻)") to "0.0015 g / 100 mL",
        Pair("Strontium (Sr²⁺)", "Thiosulfate (S₂O₃²⁻)") to "36.3 g / 100 mL",
        Pair("Strontium (Sr²⁺)", "Tungstate (WO₄²⁻)") to "0.14 g / 100 mL",

        // Sodium (Na⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Sodium (Na⁺)", "Acetate (CH₃COO⁻)") to "50.4 g / 100 mL",
        Pair("Sodium (Na⁺)", "Arsenate (AsO₄³⁻)") to "Soluble",
        Pair("Sodium (Na⁺)", "Arsenite (AsO₂⁻)") to "Soluble",
        Pair("Sodium (Na⁺)", "Azide (N₃⁻)") to "40.8 g / 100 mL",
        Pair("Sodium (Na⁺)", "Borohydride (BH₄⁻)") to "55.0 g / 100 mL",
        Pair("Sodium (Na⁺)", "Bromate (BrO₃⁻)") to "39.4 g / 100 mL",
        Pair("Sodium (Na⁺)", "Bromide (Br⁻)") to "94.6 g / 100 mL",
        Pair("Sodium (Na⁺)", "Carbonate (CO₃²⁻)") to "30.7 g / 100 mL",
        Pair("Sodium (Na⁺)", "Chlorate (ClO₃⁻)") to "100.0 g / 100 mL",
        Pair("Sodium (Na⁺)", "Chloride (Cl⁻)") to "36.0 g / 100 mL",
        Pair("Sodium (Na⁺)", "Chlorite (ClO₂⁻)") to "64.0 g / 100 mL",
        Pair("Sodium (Na⁺)", "Chromate (CrO₄²⁻)") to "87.6 g / 100 mL",
        Pair("Sodium (Na⁺)", "Citrate (C₆H₅O₇³⁻)") to "92.0 g / 100 mL",
        Pair("Sodium (Na⁺)", "Cyanide (CN⁻)") to "58.2 g / 100 mL",
        Pair("Sodium (Na⁺)", "Dichromate (Cr₂O₇²⁻)") to "187.0 g / 100 mL",
        Pair("Sodium (Na⁺)", "Dihydrogen Phosphate (H₂PO₄⁻)") to "94.9 g / 100 mL",
        Pair("Sodium (Na⁺)", "Fluoride (F⁻)") to "4.13 g / 100 mL",
        Pair("Sodium (Na⁺)", "Formate (HCOO⁻)") to "94.9 g / 100 mL",
        Pair("Sodium (Na⁺)", "Hexafluoroantimonate (SbF₆⁻)") to "129.0 g / 100 mL",
        Pair("Sodium (Na⁺)", "Hexafluorophosphate (PF₆⁻)") to "103.0 g / 100 mL",
        Pair("Sodium (Na⁺)", "Hexafluorosilicate (SiF₆²⁻)") to "0.67 g / 100 mL",
        Pair("Sodium (Na⁺)", "Hydrogen Arsenate (HAsO₄²⁻)") to "51.0 g / 100 mL",
        Pair("Sodium (Na⁺)", "Hydrogen Carbonate (HCO₃⁻)") to "10.3 g / 100 mL",
        Pair("Sodium (Na⁺)", "Hydrogen Fluoride (HF₂⁻)") to "3.25 g / 100 mL",
        Pair("Sodium (Na⁺)", "Hydrogen Phosphate (HPO₄²⁻)") to "11.8 g / 100 mL",
        Pair("Sodium (Na⁺)", "Hydrogen Sulfate (HSO₄⁻)") to "28.5 g / 100 mL",
        Pair("Sodium (Na⁺)", "Hydroxide (OH⁻)") to "100.0 g / 100 mL",
        Pair("Sodium (Na⁺)", "Hypochlorite (ClO⁻)") to "79.9 g / 100 mL",
        Pair("Sodium (Na⁺)", "Iodate (IO₃⁻)") to "9.47 g / 100 mL",
        Pair("Sodium (Na⁺)", "Iodide (I⁻)") to "184.0 g / 100 mL",
        Pair("Sodium (Na⁺)", "Metabisulfite (S₂O₅²⁻)") to "66.7 g / 100 mL",
        Pair("Sodium (Na⁺)", "Molybdate (MoO₄²⁻)") to "65.0 g / 100 mL",
        Pair("Sodium (Na⁺)", "Nitrate (NO₃⁻)") to "91.2 g / 100 mL",
        Pair("Sodium (Na⁺)", "Nitrite (NO₂⁻)") to "84.8 g / 100 mL",
        Pair("Sodium (Na⁺)", "Nitroferricyanide ([Fe(CN)₅(NO)]²⁻)") to "40.0 g / 100 mL",
        Pair("Sodium (Na⁺)", "Oxalate (C₂O₄²⁻)") to "3.61 g / 100 mL",
        Pair("Sodium (Na⁺)", "Perchlorate (ClO₄⁻)") to "205.0 g / 100 mL",
        Pair("Sodium (Na⁺)", "Periodate (IO₄⁻)") to "14.4 g / 100 mL",
        Pair("Sodium (Na⁺)", "Permanganate (MnO₄⁻)") to "14.4 g / 100 mL",
        Pair("Sodium (Na⁺)", "Phosphate (PO₄³⁻)") to "14.4 g / 100 mL",
        Pair("Sodium (Na⁺)", "Phosphinate (H₂PO₂⁻)") to "100.0 g / 100 mL",
        Pair("Sodium (Na⁺)", "Selenate (SeO₄²⁻)") to "58.5 g / 100 mL",
        Pair("Sodium (Na⁺)", "Selenite (SeO₃²⁻)") to "89.8 g / 100 mL",
        Pair("Sodium (Na⁺)", "Sulfate (SO₄²⁻)") to "28.1 g / 100 mL",
        Pair("Sodium (Na⁺)", "Sulfide (S²⁻)") to "20.6 g / 100 mL",
        Pair("Sodium (Na⁺)", "Sulfite (SO₃²⁻)") to "30.7 g / 100 mL",
        Pair("Sodium (Na⁺)", "Tetraborate (B₄O₇²⁻)") to "3.17 g / 100 mL",
        Pair("Sodium (Na⁺)", "Tetrafluoroborate (BF₄⁻)") to "108.0 g / 100 mL",
        Pair("Sodium (Na⁺)", "Thiocyanate (SCN⁻)") to "151.0 g / 100 mL",
        Pair("Sodium (Na⁺)", "Thiosulfate (S₂O₃²⁻)") to "76.4 g / 100 mL",
        Pair("Sodium (Na⁺)", "Tungstate (WO₄²⁻)") to "74.2 g / 100 mL",
        Pair("Sodium (Na⁺)", "Vanadate (VO₃⁻)") to "21.0 g / 100 mL",

        // Silver(I) (Ag⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Silver(I) (Ag⁺)", "Acetate (CH₃COO⁻)") to "1.04 g / 100 mL",
        Pair("Silver(I) (Ag⁺)", "Arsenate (AsO₄³⁻)") to "0.00085 g / 100 mL",
        Pair("Silver(I) (Ag⁺)", "Bromate (BrO₃⁻)") to "0.193 g / 100 mL",
        Pair("Silver(I) (Ag⁺)", "Bromide (Br⁻)") to "0.000014 g / 100 mL",
        Pair("Silver(I) (Ag⁺)", "Carbonate (CO₃²⁻)") to "0.0036 g / 100 mL",
        Pair("Silver(I) (Ag⁺)", "Chlorate (ClO₃⁻)") to "17.6 g / 100 mL",
        Pair("Silver(I) (Ag⁺)", "Chloride (Cl⁻)") to "0.00019 g / 100 mL",
        Pair("Silver(I) (Ag⁺)", "Chromate (CrO₄²⁻)") to "0.000014 g / 100 mL",
        Pair("Silver(I) (Ag⁺)", "Cyanide (CN⁻)") to "0.000011 g / 100 mL",
        Pair("Silver(I) (Ag⁺)", "Fluoride (F⁻)") to "172.0 g / 100 mL",
        Pair("Silver(I) (Ag⁺)", "Iodate (IO₃⁻)") to "0.053 g / 100 mL",
        Pair("Silver(I) (Ag⁺)", "Iodide (I⁻)") to "0.000003 g / 100 mL",
        Pair("Silver(I) (Ag⁺)", "Nitrate (NO₃⁻)") to "234.0 g / 100 mL",
        Pair("Silver(I) (Ag⁺)", "Nitrite (NO₂⁻)") to "0.415 g / 100 mL",
        Pair("Silver(I) (Ag⁺)", "Oxalate (C₂O₄²⁻)") to "0.0043 g / 100 mL",
        Pair("Silver(I) (Ag⁺)", "Oxide (O²⁻)") to "0.0025 g / 100 mL",
        Pair("Silver(I) (Ag⁺)", "Perchlorate (ClO₄⁻)") to "558.0 g / 100 mL",
        Pair("Silver(I) (Ag⁺)", "Permanganate (MnO₄⁻)") to "0.91 g / 100 mL",
        Pair("Silver(I) (Ag⁺)", "Phosphate (PO₄³⁻)") to "0.0064 g / 100 mL",
        Pair("Silver(I) (Ag⁺)", "Selenate (SeO₄²⁻)") to "0.118 g / 100 mL",
        Pair("Silver(I) (Ag⁺)", "Sulfate (SO₄²⁻)") to "0.84 g / 100 mL",
        Pair("Silver(I) (Ag⁺)", "Sulfite (SO₃²⁻)") to "0.00046 g / 100 mL",
        Pair("Silver(I) (Ag⁺)", "Tungstate (WO₄²⁻)") to "0.015 g / 100 mL",

        // Silver(II) (Ag²⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Silver(II) (Ag²⁺)", "Fluoride (F⁻)") to "Reacts with water",
        Pair("Silver(II) (Ag²⁺)", "Oxide (O²⁻)") to "0.0027 g / 100 mL",

        // Molybdenum(II) (Mo²⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Molybdenum(II) (Mo²⁺)", "Bromide (Br⁻)") to "Insoluble",
        Pair("Molybdenum(II) (Mo²⁺)", "Chloride (Cl⁻)") to "Insoluble",
        Pair("Molybdenum(II) (Mo²⁺)", "Iodide (I⁻)") to "Insoluble",

        // Molybdenum(III) (Mo³⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Molybdenum(III) (Mo³⁺)", "Bromide (Br⁻)") to "Insoluble",
        Pair("Molybdenum(III) (Mo³⁺)", "Chloride (Cl⁻)") to "Insoluble",
        Pair("Molybdenum(III) (Mo³⁺)", "Fluoride (F⁻)") to "Insoluble",
        Pair("Molybdenum(III) (Mo³⁺)", "Iodide (I⁻)") to "Insoluble",
        Pair("Molybdenum(III) (Mo³⁺)", "Oxide (O²⁻)") to "Insoluble",

        // Molybdenum(IV) (Mo⁴⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Molybdenum(IV) (Mo⁴⁺)", "Bromide (Br⁻)") to "Reacts with water",
        Pair("Molybdenum(IV) (Mo⁴⁺)", "Chloride (Cl⁻)") to "Reacts with water",
        Pair("Molybdenum(IV) (Mo⁴⁺)", "Fluoride (F⁻)") to "Reacts with water",
        Pair("Molybdenum(IV) (Mo⁴⁺)", "Iodide (I⁻)") to "Insoluble",
        Pair("Molybdenum(IV) (Mo⁴⁺)", "Oxide (O²⁻)") to "Insoluble",
        Pair("Molybdenum(IV) (Mo⁴⁺)", "Sulfide (S²⁻)") to "Insoluble",

        // Molybdenum(V) (Mo⁵⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Molybdenum(V) (Mo⁵⁺)", "Chloride (Cl⁻)") to "Reacts with water",
        Pair("Molybdenum(V) (Mo⁵⁺)", "Fluoride (F⁻)") to "Reacts with water",

        // Molybdenum(VI) (Mo⁶⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Molybdenum(VI) (Mo⁶⁺)", "Fluoride (F⁻)") to "Reacts with water",
        Pair("Molybdenum(VI) (Mo⁶⁺)", "Oxide (O²⁻)") to "0.14 g / 100 mL",
        Pair("Molybdenum(VI) (Mo⁶⁺)", "Sulfide (S²⁻)") to "Insoluble",

        // Nickel(II) (Ni²⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Nickel(II) (Ni²⁺)", "Acetate (CH₃COO⁻)") to "16.0 g / 100 mL",
        Pair("Nickel(II) (Ni²⁺)", "Arsenate (AsO₄³⁻)") to "Insoluble",
        Pair("Nickel(II) (Ni²⁺)", "Bromide (Br⁻)") to "131.0 g / 100 mL",
        Pair("Nickel(II) (Ni²⁺)", "Carbonate (CO₃²⁻)") to "0.0043 g / 100 mL",
        Pair("Nickel(II) (Ni²⁺)", "Chlorate (ClO₃⁻)") to "Very Soluble",
        Pair("Nickel(II) (Ni²⁺)", "Chloride (Cl⁻)") to "67.5 g / 100 mL",
        Pair("Nickel(II) (Ni²⁺)", "Chromate (CrO₄²⁻)") to "Slightly Soluble",
        Pair("Nickel(II) (Ni²⁺)", "Cyanide (CN⁻)") to "Insoluble",
        Pair("Nickel(II) (Ni²⁺)", "Fluoride (F⁻)") to "2.56 g / 100 mL",
        Pair("Nickel(II) (Ni²⁺)", "Hydroxide (OH⁻)") to "0.00015 g / 100 mL",
        Pair("Nickel(II) (Ni²⁺)", "Iodate (IO₃⁻)") to "1.1 g / 100 mL",
        Pair("Nickel(II) (Ni²⁺)", "Iodide (I⁻)") to "154.0 g / 100 mL",
        Pair("Nickel(II) (Ni²⁺)", "Nitrate (NO₃⁻)") to "99.2 g / 100 mL",
        Pair("Nickel(II) (Ni²⁺)", "Oxalate (C₂O₄²⁻)") to "0.0012 g / 100 mL",
        Pair("Nickel(II) (Ni²⁺)", "Oxide (O²⁻)") to "Insoluble",
        Pair("Nickel(II) (Ni²⁺)", "Perchlorate (ClO₄⁻)") to "158.8 g / 100 mL",
        Pair("Nickel(II) (Ni²⁺)", "Sulfate (SO₄²⁻)") to "40.4 g / 100 mL",
        Pair("Nickel(II) (Ni²⁺)", "Sulfide (S²⁻)") to "Insoluble",
        Pair("Nickel(II) (Ni²⁺)", "Thiocyanate (SCN⁻)") to "55.0 g / 100 mL",

        // Potassium (K⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Potassium (K⁺)", "Arsenate (AsO₄³⁻)") to "125.0 g / 100 mL",
        Pair("Potassium (K⁺)", "Bromate (BrO₃⁻)") to "8.17 g / 100 mL",
        Pair("Potassium (K⁺)", "Bromide (Br⁻)") to "67.8 g / 100 mL",
        Pair("Potassium (K⁺)", "Carbonate (CO₃²⁻)") to "111.0 g / 100 mL",
        Pair("Potassium (K⁺)", "Chlorate (ClO₃⁻)") to "8.61 g / 100 mL",
        Pair("Potassium (K⁺)", "Chloride (Cl⁻)") to "35.5 g / 100 mL",
        Pair("Potassium (K⁺)", "Chromate (CrO₄²⁻)") to "65.0 g / 100 mL",
        Pair("Potassium (K⁺)", "Cyanide (CN⁻)") to "69.9 g / 100 mL",
        Pair("Potassium (K⁺)", "Dichromate (Cr₂O₇²⁻)") to "15.1 g / 100 mL",
        Pair("Potassium (K⁺)", "Fluoride (F⁻)") to "102.0 g / 100 mL",
        Pair("Potassium (K⁺)", "Formate (HCOO⁻)") to "331.0 g / 100 mL",
        Pair("Potassium (K⁺)", "Hydroxide (OH⁻)") to "121.0 g / 100 mL",
        Pair("Potassium (K⁺)", "Iodate (IO₃⁻)") to "9.22 g / 100 mL",
        Pair("Potassium (K⁺)", "Iodide (I⁻)") to "148.0 g / 100 mL",
        Pair("Potassium (K⁺)", "Nitrate (NO₃⁻)") to "38.3 g / 100 mL",
        Pair("Potassium (K⁺)", "Nitrite (NO₂⁻)") to "312.0 g / 100 mL",
        Pair("Potassium (K⁺)", "Oxalate (C₂O₄²⁻)") to "36.4 g / 100 mL",
        Pair("Potassium (K⁺)", "Perchlorate (ClO₄⁻)") to "2.08 g / 100 mL",
        Pair("Potassium (K⁺)", "Permanganate (MnO₄⁻)") to "7.60 g / 100 mL",
        Pair("Potassium (K⁺)", "Persulfate (S₂O₈²⁻)") to "4.70 g / 100 mL",
        Pair("Potassium (K⁺)", "Phosphate (PO₄³⁻)") to "106.0 g / 100 mL",
        Pair("Potassium (K⁺)", "Sulfate (SO₄²⁻)") to "12.0 g / 100 mL",
        Pair("Potassium (K⁺)", "Sulfide (S²⁻)") to "Soluble",
        Pair("Potassium (K⁺)", "Sulfite (SO₃²⁻)") to "106.0 g / 100 mL",
        Pair("Potassium (K⁺)", "Thiocyanate (SCN⁻)") to "238.0 g / 100 mL",
        Pair("Potassium (K⁺)", "Thiosulfate (S₂O₃²⁻)") to "165.0 g / 100 mL",

        // Mercury(I) (Hg₂²⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Mercury(I) (Hg₂²⁺)", "Acetate (CH₃COO⁻)") to "Slightly Soluble",
        Pair("Mercury(I) (Hg₂²⁺)", "Bromate (BrO₃⁻)") to "Insoluble",
        Pair("Mercury(I) (Hg₂²⁺)", "Bromide (Br⁻)") to "Insoluble",
        Pair("Mercury(I) (Hg₂²⁺)", "Carbonate (CO₃²⁻)") to "0.0000045 g / 100 mL",
        Pair("Mercury(I) (Hg₂²⁺)", "Chlorate (ClO₃⁻)") to "Slightly Soluble",
        Pair("Mercury(I) (Hg₂²⁺)", "Chloride (Cl⁻)") to "0.0004 g / 100 mL",
        Pair("Mercury(I) (Hg₂²⁺)", "Chromate (CrO₄²⁻)") to "Insoluble",
        Pair("Mercury(I) (Hg₂²⁺)", "Fluoride (F⁻)") to "Reacts with water",
        Pair("Mercury(I) (Hg₂²⁺)", "Iodate (IO₃⁻)") to "0.0032 g / 100 mL",
        Pair("Mercury(I) (Hg₂²⁺)", "Iodide (I⁻)") to "Insoluble",
        Pair("Mercury(I) (Hg₂²⁺)", "Nitrate (NO₃⁻)") to "Slightly Soluble",
        Pair("Mercury(I) (Hg₂²⁺)", "Nitrite (NO₂⁻)") to "Reacts with water",
        Pair("Mercury(I) (Hg₂²⁺)", "Oxalate (C₂O₄²⁻)") to "Insoluble",
        Pair("Mercury(I) (Hg₂²⁺)", "Oxide (O²⁻)") to "Insoluble",
        Pair("Mercury(I) (Hg₂²⁺)", "Perchlorate (ClO₄⁻)") to "44.0 g / 100 mL",
        Pair("Mercury(I) (Hg₂²⁺)", "Sulfate (SO₄²⁻)") to "0.051 g / 100 mL",
        Pair("Mercury(I) (Hg₂²⁺)", "Sulfide (S²⁻)") to "Insoluble",
        Pair("Mercury(I) (Hg₂²⁺)", "Thiocyanate (SCN⁻)") to "0.03 g / 100 mL",

        // Mercury(II) (Hg²⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Mercury(II) (Hg²⁺)", "Acetate (CH₃COO⁻)") to "25.0 g / 100 mL",
        Pair("Mercury(II) (Hg²⁺)", "Bromate (BrO₃⁻)") to "0.15 g / 100 mL",
        Pair("Mercury(II) (Hg²⁺)", "Bromide (Br⁻)") to "0.61 g / 100 mL",
        Pair("Mercury(II) (Hg²⁺)", "Chlorate (ClO₃⁻)") to "25.0 g / 100 mL",
        Pair("Mercury(II) (Hg²⁺)", "Chloride (Cl⁻)") to "7.31 g / 100 mL",
        Pair("Mercury(II) (Hg²⁺)", "Chromate (CrO₄²⁻)") to "Slightly Soluble",
        Pair("Mercury(II) (Hg²⁺)", "Cyanide (CN⁻)") to "11.4 g / 100 mL",
        Pair("Mercury(II) (Hg²⁺)", "Dichromate (Cr₂O₇²⁻)") to "Insoluble",
        Pair("Mercury(II) (Hg²⁺)", "Fluoride (F⁻)") to "Reacts with water",
        Pair("Mercury(II) (Hg²⁺)", "Iodate (IO₃⁻)") to "Insoluble",
        Pair("Mercury(II) (Hg²⁺)", "Iodide (I⁻)") to "0.0055 g / 100 mL",
        Pair("Mercury(II) (Hg²⁺)", "Nitrate (NO₃⁻)") to "Soluble",
        Pair("Mercury(II) (Hg²⁺)", "Oxalate (C₂O₄²⁻)") to "Insoluble",
        Pair("Mercury(II) (Hg²⁺)", "Oxide (O²⁻)") to "Insoluble",
        Pair("Mercury(II) (Hg²⁺)", "Phosphate (PO₄³⁻)") to "Insoluble",
        Pair("Mercury(II) (Hg²⁺)", "Sulfate (SO₄²⁻)") to "Reacts with water",
        Pair("Mercury(II) (Hg²⁺)", "Sulfide (S²⁻)") to "Insoluble",
        Pair("Mercury(II) (Hg²⁺)", "Thiocyanate (SCN⁻)") to "0.070 g / 100 mL",

        // Magnesium (Mg²⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Magnesium (Mg²⁺)", "Acetate (CH₃COO⁻)") to "65.6 g / 100 mL",
        Pair("Magnesium (Mg²⁺)", "Bromate (BrO₃⁻)") to "98.0 g / 100 mL",
        Pair("Magnesium (Mg²⁺)", "Bromide (Br⁻)") to "102.0 g / 100 mL",
        Pair("Magnesium (Mg²⁺)", "Carbonate (CO₃²⁻)") to "0.18 g / 100 mL",
        Pair("Magnesium (Mg²⁺)", "Chlorate (ClO₃⁻)") to "142.0 g / 100 mL",
        Pair("Magnesium (Mg²⁺)", "Chloride (Cl⁻)") to "56.0 g / 100 mL",
        Pair("Magnesium (Mg²⁺)", "Chromate (CrO₄²⁻)") to "54.8 g / 100 mL",
        Pair("Magnesium (Mg²⁺)", "Fluoride (F⁻)") to "0.013 g / 100 mL",
        Pair("Magnesium (Mg²⁺)", "Hydroxide (OH⁻)") to "0.00069 g / 100 mL",
        Pair("Magnesium (Mg²⁺)", "Iodate (IO₃⁻)") to "11.1 g / 100 mL",
        Pair("Magnesium (Mg²⁺)", "Iodide (I⁻)") to "146.0 g / 100 mL",
        Pair("Magnesium (Mg²⁺)", "Nitrate (NO₃⁻)") to "71.2 g / 100 mL",
        Pair("Magnesium (Mg²⁺)", "Oxalate (C₂O₄²⁻)") to "0.038 g / 100 mL",
        Pair("Magnesium (Mg²⁺)", "Oxide (O²⁻)") to "Insoluble",
        Pair("Magnesium (Mg²⁺)", "Perchlorate (ClO₄⁻)") to "100.0 g / 100 mL",
        Pair("Magnesium (Mg²⁺)", "Phosphate (PO₄³⁻)") to "0.00009 g / 100 mL",
        Pair("Magnesium (Mg²⁺)", "Sulfate (SO₄²⁻)") to "35.7 g / 100 mL",
        Pair("Magnesium (Mg²⁺)", "Sulfide (S²⁻)") to "Reacts with water",
        Pair("Magnesium (Mg²⁺)", "Sulfite (SO₃²⁻)") to "0.79 g / 100 mL",
        Pair("Magnesium (Mg²⁺)", "Thiosulfate (S₂O₃²⁻)") to "93.0 g / 100 mL",

        // Manganese(II) (Mn²⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Manganese(II) (Mn²⁺)", "Acetate (CH₃COO⁻)") to "Soluble",
        Pair("Manganese(II) (Mn²⁺)", "Bromide (Br⁻)") to "151.0 g / 100 mL",
        Pair("Manganese(II) (Mn²⁺)", "Carbonate (CO₃²⁻)") to "0.00008 g / 100 mL",
        Pair("Manganese(II) (Mn²⁺)", "Chloride (Cl⁻)") to "77.3 g / 100 mL",
        Pair("Manganese(II) (Mn²⁺)", "Fluoride (F⁻)") to "1.02 g / 100 mL",
        Pair("Manganese(II) (Mn²⁺)", "Hydroxide (OH⁻)") to "0.00034 g / 100 mL",
        Pair("Manganese(II) (Mn²⁺)", "Iodide (I⁻)") to "Soluble",
        Pair("Manganese(II) (Mn²⁺)", "Nitrate (NO₃⁻)") to "161.0 g / 100 mL",
        Pair("Manganese(II) (Mn²⁺)", "Oxalate (C₂O₄²⁻)") to "0.032 g / 100 mL",
        Pair("Manganese(II) (Mn²⁺)", "Oxide (O²⁻)") to "Insoluble",
        Pair("Manganese(II) (Mn²⁺)", "Sulfate (SO₄²⁻)") to "63.7 g / 100 mL",
        Pair("Manganese(II) (Mn²⁺)", "Sulfide (S²⁻)") to "Insoluble",

        // Manganese(III) (Mn³⁺) Compounds Solubility Data
        Pair("Manganese(III) (Mn³⁺)", "Fluoride (F⁻)") to "Reacts with water",
        Pair("Manganese(III) (Mn³⁺)", "Oxide (O²⁻)") to "Insoluble",

        // Manganese(IV) (Mn⁴⁺) Compounds Solubility Data
        Pair("Manganese(IV) (Mn⁴⁺)", "Oxide (O²⁻)") to "Insoluble",

        // Lithium (Li⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Lithium (Li⁺)", "Acetate (CH₃COO⁻)") to "45.0 g / 100 mL",
        Pair("Lithium (Li⁺)", "Arsenate (AsO₄³⁻)") to "Slightly Soluble",
        Pair("Lithium (Li⁺)", "Bromate (BrO₃⁻)") to "65.4 g / 100 mL",
        Pair("Lithium (Li⁺)", "Bromide (Br⁻)") to "181.0 g / 100 mL",
        Pair("Lithium (Li⁺)", "Carbide (C⁴⁻)") to "Reacts with water",
        Pair("Lithium (Li⁺)", "Carbonate (CO₃²⁻)") to "1.30 g / 100 mL",
        Pair("Lithium (Li⁺)", "Chlorate (ClO₃⁻)") to "459.0 g / 100 mL",
        Pair("Lithium (Li⁺)", "Chloride (Cl⁻)") to "84.5 g / 100 mL",
        Pair("Lithium (Li⁺)", "Chromate (CrO₄²⁻)") to "Very Soluble",
        Pair("Lithium (Li⁺)", "Fluoride (F⁻)") to "0.134 g / 100 mL",
        Pair("Lithium (Li⁺)", "Formate (HCOO⁻)") to "Soluble",
        Pair("Lithium (Li⁺)", "Hydroxide (OH⁻)") to "12.5 g / 100 mL",
        Pair("Lithium (Li⁺)", "Iodate (IO₃⁻)") to "77.9 g / 100 mL",
        Pair("Lithium (Li⁺)", "Iodide (I⁻)") to "165.0 g / 100 mL",
        Pair("Lithium (Li⁺)", "Molybdate (MoO₄²⁻)") to "44.8 g / 100 mL",
        Pair("Lithium (Li⁺)", "Nitrate (NO₃⁻)") to "102.0 g / 100 mL",
        Pair("Lithium (Li⁺)", "Nitride (N³⁻)") to "Reacts with water",
        Pair("Lithium (Li⁺)", "Nitrite (NO₂⁻)") to "139.5 g / 100 mL",
        Pair("Lithium (Li⁺)", "Oxalate (C₂O₄²⁻)") to "2.12 g / 100 mL",
        Pair("Lithium (Li⁺)", "Oxide (O²⁻)") to "2.0 g / 100 mL",
        Pair("Lithium (Li⁺)", "Perchlorate (ClO₄⁻)") to "58.7 g / 100 mL",
        Pair("Lithium (Li⁺)", "Phosphate (PO₄³⁻)") to "0.027 g / 100 mL",
        Pair("Lithium (Li⁺)", "Sulfate (SO₄²⁻)") to "34.2 g / 100 mL",
        Pair("Lithium (Li⁺)", "Thiocyanate (SCN⁻)") to "120.0 g / 100 mL",

        // Lead(II) (Pb²⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Lead(II) (Pb²⁺)", "Acetate (CH₃COO⁻)") to "44.3 g / 100 mL",
        Pair("Lead(II) (Pb²⁺)", "Bromate (BrO₃⁻)") to "1.33 g / 100 mL",
        Pair("Lead(II) (Pb²⁺)", "Bromide (Br⁻)") to "0.975 g / 100 mL",
        Pair("Lead(II) (Pb²⁺)", "Carbonate (CO₃²⁻)") to "Insoluble",
        Pair("Lead(II) (Pb²⁺)", "Chlorate (ClO₃⁻)") to "144.0 g / 100 mL",
        Pair("Lead(II) (Pb²⁺)", "Chloride (Cl⁻)") to "1.08 g / 100 mL",
        Pair("Lead(II) (Pb²⁺)", "Chromate (CrO₄²⁻)") to "0.000017 g / 100 mL",
        Pair("Lead(II) (Pb²⁺)", "Cyanide (CN⁻)") to "Slightly Soluble",
        Pair("Lead(II) (Pb²⁺)", "Fluoride (F⁻)") to "0.067 g / 100 mL",
        Pair("Lead(II) (Pb²⁺)", "Formate (HCOO⁻)") to "1.6 g / 100 mL",
        Pair("Lead(II) (Pb²⁺)", "Hydroxide (OH⁻)") to "0.00012 g / 100 mL",
        Pair("Lead(II) (Pb²⁺)", "Iodate (IO₃⁻)") to "0.0025 g / 100 mL",
        Pair("Lead(II) (Pb²⁺)", "Iodide (I⁻)") to "0.076 g / 100 mL",
        Pair("Lead(II) (Pb²⁺)", "Nitrate (NO₃⁻)") to "59.7 g / 100 mL",
        Pair("Lead(II) (Pb²⁺)", "Oxalate (C₂O₄²⁻)") to "0.00025 g / 100 mL",
        Pair("Lead(II) (Pb²⁺)", "Oxide (O²⁻)") to "Insoluble",
        Pair("Lead(II) (Pb²⁺)", "Perchlorate (ClO₄⁻)") to "441.0 g / 100 mL",
        Pair("Lead(II) (Pb²⁺)", "Phosphate (PO₄³⁻)") to "Insoluble",
        Pair("Lead(II) (Pb²⁺)", "Sulfate (SO₄²⁻)") to "0.0044 g / 100 mL",
        Pair("Lead(II) (Pb²⁺)", "Sulfide (S²⁻)") to "Insoluble",
        Pair("Lead(II) (Pb²⁺)", "Thiocyanate (SCN⁻)") to "0.05 g / 100 mL",

        // Iron(II) (Fe²⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Iron(II) (Fe²⁺)", "Acetate (CH₃COO⁻)") to "Soluble",
        Pair("Iron(II) (Fe²⁺)", "Bromide (Br⁻)") to "120.0 g / 100 mL",
        Pair("Iron(II) (Fe²⁺)", "Carbonate (CO₃²⁻)") to "0.000062 g / 100 mL",
        Pair("Iron(II) (Fe²⁺)", "Chloride (Cl⁻)") to "65.0 g / 100 mL",
        Pair("Iron(II) (Fe²⁺)", "Fluoride (F⁻)") to "Slightly Soluble",
        Pair("Iron(II) (Fe²⁺)", "Hydroxide (OH⁻)") to "0.000052 g / 100 mL",
        Pair("Iron(II) (Fe²⁺)", "Iodide (I⁻)") to "Soluble",
        Pair("Iron(II) (Fe²⁺)", "Nitrate (NO₃⁻)") to "87.5 g / 100 mL",
        Pair("Iron(II) (Fe²⁺)", "Oxalate (C₂O₄²⁻)") to "0.078 g / 100 mL",
        Pair("Iron(II) (Fe²⁺)", "Oxide (O²⁻)") to "Insoluble",
        Pair("Iron(II) (Fe²⁺)", "Perchlorate (ClO₄⁻)") to "210.0 g / 100 mL",
        Pair("Iron(II) (Fe²⁺)", "Phosphate (PO₄³⁻)") to "Insoluble",
        Pair("Iron(II) (Fe²⁺)", "Sulfate (SO₄²⁻)") to "29.5 g / 100 mL",
        Pair("Iron(II) (Fe²⁺)", "Sulfide (S²⁻)") to "Insoluble",
        Pair("Iron(II) (Fe²⁺)", "Tartrate (C₄H₄O₆²⁻)") to "0.88 g / 100 mL",
        Pair("Iron(II) (Fe²⁺)", "Thiocyanate (SCN⁻)") to "Soluble",

        // Iron(III) (Fe³⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Iron(III) (Fe³⁺)", "Acetate (CH₃COO⁻)") to "Insoluble",
        Pair("Iron(III) (Fe³⁺)", "Bromide (Br⁻)") to "455.0 g / 100 mL",
        Pair("Iron(III) (Fe³⁺)", "Chloride (Cl⁻)") to "91.2 g / 100 mL",
        Pair("Iron(III) (Fe³⁺)", "Chromate (CrO₄²⁻)") to "Insoluble",
        Pair("Iron(III) (Fe³⁺)", "Dichromate (Cr₂O₇²⁻)") to "Soluble",
        Pair("Iron(III) (Fe³⁺)", "Fluoride (F⁻)") to "5.92 g / 100 mL",
        Pair("Iron(III) (Fe³⁺)", "Formate (HCOO⁻)") to "Soluble",
        Pair("Iron(III) (Fe³⁺)", "Hydroxide (OH⁻)") to "Insoluble",
        Pair("Iron(III) (Fe³⁺)", "Nitrate (NO₃⁻)") to "82.5 g / 100 mL",
        Pair("Iron(III) (Fe³⁺)", "Oxalate (C₂O₄²⁻)") to "Soluble",
        Pair("Iron(III) (Fe³⁺)", "Oxide (O²⁻)") to "Insoluble",
        Pair("Iron(III) (Fe³⁺)", "Phosphate (PO₄³⁻)") to "Insoluble",
        Pair("Iron(III) (Fe³⁺)", "Sulfate (SO₄²⁻)") to "440.0 g / 100 mL",
        Pair("Iron(III) (Fe³⁺)", "Thiocyanate (SCN⁻)") to "Soluble",

        // Gold(I) (Au⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Gold(I) (Au⁺)", "Bromide (Br⁻)") to "Insoluble",
        Pair("Gold(I) (Au⁺)", "Chloride (Cl⁻)") to "0.000031 g / 100 mL",
        Pair("Gold(I) (Au⁺)", "Cyanide (CN⁻)") to "Insoluble",
        Pair("Gold(I) (Au⁺)", "Iodide (I⁻)") to "Insoluble",
        Pair("Gold(I) (Au⁺)", "Sulfide (S²⁻)") to "Insoluble",

        // Gold(III) (Au³⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Gold(III) (Au³⁺)", "Bromide (Br⁻)") to "Soluble",
        Pair("Gold(III) (Au³⁺)", "Chloride (Cl⁻)") to "68.0 g / 100 mL",
        Pair("Gold(III) (Au³⁺)", "Cyanide (CN⁻)") to "Very Soluble",
        Pair("Gold(III) (Au³⁺)", "Hydroxide (OH⁻)") to "Insoluble",
        Pair("Gold(III) (Au³⁺)", "Oxide (O²⁻)") to "Insoluble",

        // Copper(I) (Cu⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Copper(I) (Cu⁺)", "Acetate (CH₃COO⁻)") to "Reacts with water",
        Pair("Copper(I) (Cu⁺)", "Bromide (Br⁻)") to "0.0012 g / 100 mL",
        Pair("Copper(I) (Cu⁺)", "Chloride (Cl⁻)") to "0.0047 g / 100 mL",
        Pair("Copper(I) (Cu⁺)", "Cyanide (CN⁻)") to "Insoluble",
        Pair("Copper(I) (Cu⁺)", "Iodide (I⁻)") to "0.000020 g / 100 mL",
        Pair("Copper(I) (Cu⁺)", "Oxide (O²⁻)") to "Insoluble",
        Pair("Copper(I) (Cu⁺)", "Sulfide (S²⁻)") to "Insoluble",
        Pair("Copper(I) (Cu⁺)", "Thiocyanate (SCN⁻)") to "Insoluble",

        // Copper(II) (Cu²⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Copper(II) (Cu²⁺)", "Acetate (CH₃COO⁻)") to "Soluble",
        Pair("Copper(II) (Cu²⁺)", "Bromide (Br⁻)") to "126.0 g / 100 mL",
        Pair("Copper(II) (Cu²⁺)", "Carbonate (CO₃²⁻)") to "Insoluble",
        Pair("Copper(II) (Cu²⁺)", "Chlorate (ClO₃⁻)") to "164.0 g / 100 mL",
        Pair("Copper(II) (Cu²⁺)", "Chloride (Cl⁻)") to "75.7 g / 100 mL",
        Pair("Copper(II) (Cu²⁺)", "Chromate (CrO₄²⁻)") to "Insoluble",
        Pair("Copper(II) (Cu²⁺)", "Cyanide (CN⁻)") to "Insoluble",
        Pair("Copper(II) (Cu²⁺)", "Fluoride (F⁻)") to "0.075 g / 100 mL",
        Pair("Copper(II) (Cu²⁺)", "Formate (HCOO⁻)") to "12.5 g / 100 mL",
        Pair("Copper(II) (Cu²⁺)", "Hydroxide (OH⁻)") to "Insoluble",
        Pair("Copper(II) (Cu²⁺)", "Iodate (IO₃⁻)") to "0.15 g / 100 mL",
        Pair("Copper(II) (Cu²⁺)", "Nitrate (NO₃⁻)") to "145.0 g / 100 mL",
        Pair("Copper(II) (Cu²⁺)", "Oxalate (C₂O₄²⁻)") to "0.0026 g / 100 mL",
        Pair("Copper(II) (Cu²⁺)", "Oxide (O²⁻)") to "Insoluble",
        Pair("Copper(II) (Cu²⁺)", "Perchlorate (ClO₄⁻)") to "146.0 g / 100 mL",
        Pair("Copper(II) (Cu²⁺)", "Phosphate (PO₄³⁻)") to "Insoluble",
        Pair("Copper(II) (Cu²⁺)", "Sulfate (SO₄²⁻)") to "22.0 g / 100 mL",
        Pair("Copper(II) (Cu²⁺)", "Sulfide (S²⁻)") to "Insoluble",
        Pair("Copper(II) (Cu²⁺)", "Tartrate (C₄H₄O₆²⁻)") to "Slightly Soluble",

        // Cobalt(II) (Co²⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Cobalt(II) (Co²⁺)", "Acetate (CH₃COO⁻)") to "Very Soluble",
        Pair("Cobalt(II) (Co²⁺)", "Bromate (BrO₃⁻)") to "Very Soluble",
        Pair("Cobalt(II) (Co²⁺)", "Bromide (Br⁻)") to "113.2 g / 100 mL",
        Pair("Cobalt(II) (Co²⁺)", "Carbonate (CO₃²⁻)") to "0.00014 g / 100 mL",
        Pair("Cobalt(II) (Co²⁺)", "Chlorate (ClO₃⁻)") to "Soluble",
        Pair("Cobalt(II) (Co²⁺)", "Chloride (Cl⁻)") to "56.2 g / 100 mL",
        Pair("Cobalt(II) (Co²⁺)", "Chromate (CrO₄²⁻)") to "Insoluble",
        Pair("Cobalt(II) (Co²⁺)", "Cyanide (CN⁻)") to "Insoluble",
        Pair("Cobalt(II) (Co²⁺)", "Fluoride (F⁻)") to "1.42 g / 100 mL",
        Pair("Cobalt(II) (Co²⁺)", "Formate (HCOO⁻)") to "5.03 g / 100 mL",
        Pair("Cobalt(II) (Co²⁺)", "Hydroxide (OH⁻)") to "Slightly Soluble",
        Pair("Cobalt(II) (Co²⁺)", "Iodate (IO₃⁻)") to "0.46 g / 100 mL",
        Pair("Cobalt(II) (Co²⁺)", "Iodide (I⁻)") to "203.0 g / 100 mL",
        Pair("Cobalt(II) (Co²⁺)", "Nitrate (NO₃⁻)") to "103.0 g / 100 mL",
        Pair("Cobalt(II) (Co²⁺)", "Nitrite (NO₂⁻)") to "0.49 g / 100 mL",
        Pair("Cobalt(II) (Co²⁺)", "Oxalate (C₂O₄²⁻)") to "0.0037 g / 100 mL",
        Pair("Cobalt(II) (Co²⁺)", "Oxide (O²⁻)") to "Insoluble",
        Pair("Cobalt(II) (Co²⁺)", "Perchlorate (ClO₄⁻)") to "113.0 g / 100 mL",
        Pair("Cobalt(II) (Co²⁺)", "Phosphate (PO₄³⁻)") to "Insoluble",
        Pair("Cobalt(II) (Co²⁺)", "Sulfate (SO₄²⁻)") to "38.3 g / 100 mL",
        Pair("Cobalt(II) (Co²⁺)", "Sulfide (S²⁻)") to "Insoluble",
        Pair("Cobalt(II) (Co²⁺)", "Thiocyanate (SCN⁻)") to "Soluble",

        // Cobalt(III) (Co³⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Cobalt(III) (Co³⁺)", "Fluoride (F⁻)") to "Reacts with water",
        Pair("Cobalt(III) (Co³⁺)", "Hydroxide (OH⁻)") to "Insoluble",
        Pair("Cobalt(III) (Co³⁺)", "Oxide (O²⁻)") to "Insoluble",

        // Chromium(II) (Cr²⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Chromium(II) (Cr²⁺)", "Acetate (CH₃COO⁻)") to "Slightly Soluble",
        Pair("Chromium(II) (Cr²⁺)", "Bromide (Br⁻)") to "Soluble",
        Pair("Chromium(II) (Cr²⁺)", "Chloride (Cl⁻)") to "Soluble",
        Pair("Chromium(II) (Cr²⁺)", "Fluoride (F⁻)") to "Slightly Soluble",
        Pair("Chromium(II) (Cr²⁺)", "Formate (HCOO⁻)") to "Soluble",
        Pair("Chromium(II) (Cr²⁺)", "Iodide (I⁻)") to "Soluble",
        Pair("Chromium(II) (Cr²⁺)", "Oxalate (C₂O₄²⁻)") to "Slightly Soluble",

        // Chromium(III) (Cr³⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Chromium(III) (Cr³⁺)", "Acetate (CH₃COO⁻)") to "Slightly Soluble",
        Pair("Chromium(III) (Cr³⁺)", "Bromide (Br⁻)") to "Soluble",
        Pair("Chromium(III) (Cr³⁺)", "Chloride (Cl⁻)") to "Slightly Soluble",
        Pair("Chromium(III) (Cr³⁺)", "Fluoride (F⁻)") to "Insoluble",
        Pair("Chromium(III) (Cr³⁺)", "Hydroxide (OH⁻)") to "Insoluble",
        Pair("Chromium(III) (Cr³⁺)", "Iodide (I⁻)") to "Slightly Soluble",
        Pair("Chromium(III) (Cr³⁺)", "Nitrate (NO₃⁻)") to "Very Soluble",
        Pair("Chromium(III) (Cr³⁺)", "Oxide (O²⁻)") to "Insoluble",
        Pair("Chromium(III) (Cr³⁺)", "Perchlorate (ClO₄⁻)") to "58.0 g / 100 mL",
        Pair("Chromium(III) (Cr³⁺)", "Phosphate (PO₄³⁻)") to "Insoluble",
        Pair("Chromium(III) (Cr³⁺)", "Sulfate (SO₄²⁻)") to "64.0 g / 100 mL",

        // Chromium(VI) (Cr⁶⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Chromium(VI) (Cr⁶⁺)", "Fluoride (F⁻)") to "Reacts with water",
        Pair("Chromium(VI) (Cr⁶⁺)", "Oxide (O²⁻)") to "169.0 g / 100 mL",

        // Cerium(III) (Ce³⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Cerium(III) (Ce³⁺)", "Acetate (CH₃COO⁻)") to "26.0 g / 100 mL",
        Pair("Cerium(III) (Ce³⁺)", "Bromide (Br⁻)") to "Soluble",
        Pair("Cerium(III) (Ce³⁺)", "Carbonate (CO₃²⁻)") to "Insoluble",
        Pair("Cerium(III) (Ce³⁺)", "Chloride (Cl⁻)") to "Soluble",
        Pair("Cerium(III) (Ce³⁺)", "Fluoride (F⁻)") to "Insoluble",
        Pair("Cerium(III) (Ce³⁺)", "Hydroxide (OH⁻)") to "Insoluble",
        Pair("Cerium(III) (Ce³⁺)", "Iodide (I⁻)") to "Soluble",
        Pair("Cerium(III) (Ce³⁺)", "Nitrate (NO₃⁻)") to "176.0 g / 100 mL",
        Pair("Cerium(III) (Ce³⁺)", "Oxalate (C₂O₄²⁻)") to "Insoluble",
        Pair("Cerium(III) (Ce³⁺)", "Oxide (O²⁻)") to "Insoluble",
        Pair("Cerium(III) (Ce³⁺)", "Sulfate (SO₄²⁻)") to "Soluble",
        Pair("Cerium(III) (Ce³⁺)", "Sulfide (S²⁻)") to "Insoluble",

        // Cerium(IV) (Ce⁴⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Cerium(IV) (Ce⁴⁺)", "Fluoride (F⁻)") to "Insoluble",
        Pair("Cerium(IV) (Ce⁴⁺)", "Hydroxide (OH⁻)") to "Insoluble",
        Pair("Cerium(IV) (Ce⁴⁺)", "Oxide (O²⁻)") to "Insoluble",
        Pair("Cerium(IV) (Ce⁴⁺)", "Sulfate (SO₄²⁻)") to "9.66 g / 100 mL",

        // Calcium (Ca²⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Calcium (Ca²⁺)", "Acetate (CH₃COO⁻)") to "Soluble",
        Pair("Calcium (Ca²⁺)", "Bromide (Br⁻)") to "156.0 g / 100 mL",
        Pair("Calcium (Ca²⁺)", "Carbonate (CO₃²⁻)") to "0.00066 g / 100 mL",
        Pair("Calcium (Ca²⁺)", "Chlorate (ClO₃⁻)") to "197.0 g / 100 mL",
        Pair("Calcium (Ca²⁺)", "Chloride (Cl⁻)") to "81.3 g / 100 mL",
        Pair("Calcium (Ca²⁺)", "Chromate (CrO₄²⁻)") to "13.2 g / 100 mL",
        Pair("Calcium (Ca²⁺)", "Cyanide (CN⁻)") to "Soluble",
        Pair("Calcium (Ca²⁺)", "Fluoride (F⁻)") to "0.0016 g / 100 mL",
        Pair("Calcium (Ca²⁺)", "Hydroxide (OH⁻)") to "0.160 g / 100 mL",
        Pair("Calcium (Ca²⁺)", "Iodate (IO₃⁻)") to "0.306 g / 100 mL",
        Pair("Calcium (Ca²⁺)", "Iodide (I⁻)") to "215.0 g / 100 mL",
        Pair("Calcium (Ca²⁺)", "Nitrate (NO₃⁻)") to "144.0 g / 100 mL",
        Pair("Calcium (Ca²⁺)", "Nitrite (NO₂⁻)") to "94.6 g / 100 mL",
        Pair("Calcium (Ca²⁺)", "Oxalate (C₂O₄²⁻)") to "0.00061 g / 100 mL",
        Pair("Calcium (Ca²⁺)", "Oxide (O²⁻)") to "Reacts with water",
        Pair("Calcium (Ca²⁺)", "Perchlorate (ClO₄⁻)") to "188.0 g / 100 mL",
        Pair("Calcium (Ca²⁺)", "Permanganate (MnO₄⁻)") to "331.0 g / 100 mL",
        Pair("Calcium (Ca²⁺)", "Phosphate (PO₄³⁻)") to "0.00012 g / 100 mL",
        Pair("Calcium (Ca²⁺)", "Sulfate (SO₄²⁻)") to "0.205 g / 100 mL",
        Pair("Calcium (Ca²⁺)", "Sulfide (S²⁻)") to "Slightly Soluble",
        Pair("Calcium (Ca²⁺)", "Sulfite (SO₃²⁻)") to "0.0070 g / 100 mL",
        Pair("Calcium (Ca²⁺)", "Tartrate (C₄H₄O₆²⁻)") to "0.04 g / 100 mL",
        Pair("Calcium (Ca²⁺)", "Thiocyanate (SCN⁻)") to "Very Soluble",

        // Cadmium (Cd²⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Cadmium (Cd²⁺)", "Acetate (CH₃COO⁻)") to "Soluble",
        Pair("Cadmium (Cd²⁺)", "Bromide (Br⁻)") to "115.0 g / 100 mL",
        Pair("Cadmium (Cd²⁺)", "Carbonate (CO₃²⁻)") to "Insoluble",
        Pair("Cadmium (Cd²⁺)", "Chloride (Cl⁻)") to "120.0 g / 100 mL",
        Pair("Cadmium (Cd²⁺)", "Chromate (CrO₄²⁻)") to "Insoluble",
        Pair("Cadmium (Cd²⁺)", "Cyanide (CN⁻)") to "1.7 g / 100 mL",
        Pair("Cadmium (Cd²⁺)", "Dichromate (Cr₂O₇²⁻)") to "Soluble",
        Pair("Cadmium (Cd²⁺)", "Fluoride (F⁻)") to "4.36 g / 100 mL",
        Pair("Cadmium (Cd²⁺)", "Hydroxide (OH⁻)") to "0.00015 g / 100 mL",
        Pair("Cadmium (Cd²⁺)", "Iodate (IO₃⁻)") to "0.091 g / 100 mL",
        Pair("Cadmium (Cd²⁺)", "Iodide (I⁻)") to "86.2 g / 100 mL",
        Pair("Cadmium (Cd²⁺)", "Nitrate (NO₃⁻)") to "156.0 g / 100 mL",
        Pair("Cadmium (Cd²⁺)", "Oxalate (C₂O₄²⁻)") to "0.0060 g / 100 mL",
        Pair("Cadmium (Cd²⁺)", "Oxide (O²⁻)") to "Insoluble",
        Pair("Cadmium (Cd²⁺)", "Perchlorate (ClO₄⁻)") to "191.5 g / 100 mL",
        Pair("Cadmium (Cd²⁺)", "Phosphate (PO₄³⁻)") to "Insoluble",
        Pair("Cadmium (Cd²⁺)", "Sulfate (SO₄²⁻)") to "76.7 g / 100 mL",
        Pair("Cadmium (Cd²⁺)", "Sulfide (S²⁻)") to "Insoluble",
        Pair("Cadmium (Cd²⁺)", "Sulfite (SO₃²⁻)") to "0.05 g / 100 mL",

        // Boron (B³⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Boron (B³⁺)", "Bromide (Br⁻)") to "Reacts with water",
        Pair("Boron (B³⁺)", "Carbide (C⁴⁻)") to "Insoluble",
        Pair("Boron (B³⁺)", "Chloride (Cl⁻)") to "Reacts with water",
        Pair("Boron (B³⁺)", "Fluoride (F⁻)") to "Soluble",
        Pair("Boron (B³⁺)", "Iodide (I⁻)") to "Insoluble",
        Pair("Boron (B³⁺)", "Nitride (N³⁻)") to "Insoluble",
        Pair("Boron (B³⁺)", "Oxide (O²⁻)") to "2.2 g / 100 mL",
        Pair("Boron (B³⁺)", "Phosphide (P³⁻)") to "Reacts with water",

        // Beryllium (Be²⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Beryllium (Be²⁺)", "Acetate (CH₃COO⁻)") to "Insoluble",
        Pair("Beryllium (Be²⁺)", "Bromide (Br⁻)") to "Very Soluble",
        Pair("Beryllium (Be²⁺)", "Carbonate (CO₃²⁻)") to "0.36 g / 100 mL",
        Pair("Beryllium (Be²⁺)", "Chloride (Cl⁻)") to "71.5 g / 100 mL",
        Pair("Beryllium (Be²⁺)", "Fluoride (F⁻)") to "Very Soluble",
        Pair("Beryllium (Be²⁺)", "Formate (HCOO⁻)") to "Reacts with water",
        Pair("Beryllium (Be²⁺)", "Hydroxide (OH⁻)") to "Insoluble",
        Pair("Beryllium (Be²⁺)", "Iodide (I⁻)") to "Reacts with water",
        Pair("Beryllium (Be²⁺)", "Nitrate (NO₃⁻)") to "107.0 g / 100 mL",
        Pair("Beryllium (Be²⁺)", "Oxalate (C₂O₄²⁻)") to "Very Soluble",
        Pair("Beryllium (Be²⁺)", "Oxide (O²⁻)") to "Insoluble",
        Pair("Beryllium (Be²⁺)", "Perchlorate (ClO₄⁻)") to "198.0 g / 100 mL",
        Pair("Beryllium (Be²⁺)", "Sulfate (SO₄²⁻)") to "41.3 g / 100 mL",
        Pair("Beryllium (Be²⁺)", "Sulfide (S²⁻)") to "Reacts with water",

        // Bismuth(III) (Bi³⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Bismuth(III) (Bi³⁺)", "Acetate (CH₃COO⁻)") to "Insoluble",
        Pair("Bismuth(III) (Bi³⁺)", "Bromide (Br⁻)") to "Reacts with water",
        Pair("Bismuth(III) (Bi³⁺)", "Chloride (Cl⁻)") to "Reacts with water",
        Pair("Bismuth(III) (Bi³⁺)", "Citrate (C₆H₅O₇³⁻)") to "Insoluble",
        Pair("Bismuth(III) (Bi³⁺)", "Fluoride (F⁻)") to "Insoluble",
        Pair("Bismuth(III) (Bi³⁺)", "Hydroxide (OH⁻)") to "Insoluble",
        Pair("Bismuth(III) (Bi³⁺)", "Iodide (I⁻)") to "0.00078 g / 100 mL",
        Pair("Bismuth(III) (Bi³⁺)", "Nitrate (NO₃⁻)") to "Reacts with water",
        Pair("Bismuth(III) (Bi³⁺)", "Oxalate (C₂O₄²⁻)") to "Insoluble",
        Pair("Bismuth(III) (Bi³⁺)", "Oxide (O²⁻)") to "Insoluble",
        Pair("Bismuth(III) (Bi³⁺)", "Phosphate (PO₄³⁻)") to "Insoluble",
        Pair("Bismuth(III) (Bi³⁺)", "Sulfate (SO₄²⁻)") to "Reacts with water",
        Pair("Bismuth(III) (Bi³⁺)", "Sulfide (S²⁻)") to "Insoluble",

        // Barium (Ba²⁺) Compounds Solubility Data (from CRC Handbook)
        Pair("Barium (Ba²⁺)", "Acetate (CH₃COO⁻)") to "79.2 g / 100 mL",
        Pair("Barium (Ba²⁺)", "Bromate (BrO₃⁻)") to "0.79 g / 100 mL",
        Pair("Barium (Ba²⁺)", "Bromide (Br⁻)") to "100.0 g / 100 mL",
        Pair("Barium (Ba²⁺)", "Carbonate (CO₃²⁻)") to "0.0014 g / 100 mL",
        Pair("Barium (Ba²⁺)", "Chlorate (ClO₃⁻)") to "37.9 g / 100 mL",
        Pair("Barium (Ba²⁺)", "Chloride (Cl⁻)") to "37.0 g / 100 mL",
        Pair("Barium (Ba²⁺)", "Chromate (CrO₄²⁻)") to "0.00026 g / 100 mL",
        Pair("Barium (Ba²⁺)", "Cyanide (CN⁻)") to "Very Soluble",
        Pair("Barium (Ba²⁺)", "Fluoride (F⁻)") to "0.161 g / 100 mL",
        Pair("Barium (Ba²⁺)", "Formate (HCOO⁻)") to "Soluble",
        Pair("Barium (Ba²⁺)", "Hydroxide (OH⁻)") to "4.91 g / 100 mL",
        Pair("Barium (Ba²⁺)", "Iodate (IO₃⁻)") to "0.0396 g / 100 mL",
        Pair("Barium (Ba²⁺)", "Iodide (I⁻)") to "221.0 g / 100 mL",
        Pair("Barium (Ba²⁺)", "Nitrate (NO₃⁻)") to "10.3 g / 100 mL",
        Pair("Barium (Ba²⁺)", "Nitrite (NO₂⁻)") to "79.5 g / 100 mL",
        Pair("Barium (Ba²⁺)", "Oxalate (C₂O₄²⁻)") to "0.0075 g / 100 mL",
        Pair("Barium (Ba²⁺)", "Oxide (O²⁻)") to "1.5 g / 100 mL",
        Pair("Barium (Ba²⁺)", "Perchlorate (ClO₄⁻)") to "312.0 g / 100 mL",
        Pair("Barium (Ba²⁺)", "Permanganate (MnO₄⁻)") to "62.5 g / 100 mL",
        Pair("Barium (Ba²⁺)", "Sulfate (SO₄²⁻)") to "0.00031 g / 100 mL",
        Pair("Barium (Ba²⁺)", "Sulfide (S²⁻)") to "8.94 g / 100 mL",
        Pair("Barium (Ba²⁺)", "Sulfite (SO₃²⁻)") to "0.0011 g / 100 mL",
        Pair("Barium (Ba²⁺)", "Tartrate (C₄H₄O₆²⁻)") to "Soluble",
        Pair("Barium (Ba²⁺)", "Thiocyanate (SCN⁻)") to "167.0 g / 100 mL",
        Pair("Barium (Ba²⁺)", "Thiosulfate (S₂O₃²⁻)") to "0.2 g / 100 mL",

        // Arsenic(III) Compounds Solubility Data (from CRC Handbook)
        Pair("Arsenic(III) (As³⁺)", "Bromide (Br⁻)") to "Reacts with water",
        Pair("Arsenic(III) (As³⁺)", "Chloride (Cl⁻)") to "Reacts with water",
        Pair("Arsenic(III) (As³⁺)", "Fluoride (F⁻)") to "Reacts with water",
        Pair("Arsenic(III) (As³⁺)", "Iodide (I⁻)") to "Slightly Soluble",
        Pair("Arsenic(III) (As³⁺)", "Oxide (O²⁻)") to "2.05 g / 100 mL",
        Pair("Arsenic(III) (As³⁺)", "Selenide (Se²⁻)") to "Insoluble",
        Pair("Arsenic(III) (As³⁺)", "Sulfide (S²⁻)") to "Insoluble",

        // Arsenic(V) Compounds Solubility Data (from CRC Handbook)
        Pair("Arsenic(V) (As⁵⁺)", "Fluoride (F⁻)") to "Reacts with water",
        Pair("Arsenic(V) (As⁵⁺)", "Oxide (O²⁻)") to "65.8 g / 100 mL",
        Pair("Arsenic(V) (As⁵⁺)", "Sulfide (S²⁻)") to "Insoluble",

        // Common Ammonium Compounds Solubility Data (at approx 20-25°C, from CRC Handbook)
        Pair("Ammonium (NH₄⁺)", "Acetate (CH₃COO⁻)") to "148.0 g / 100 mL",
        Pair("Ammonium (NH₄⁺)", "Benzoate (C₇H₅O₂⁻)") to "20.2 g / 100 mL",
        Pair("Ammonium (NH₄⁺)", "Bromide (Br⁻)") to "78.3 g / 100 mL",
        Pair("Ammonium (NH₄⁺)", "Carbonate (CO₃²⁻)") to "100.0 g / 100 mL",
        Pair("Ammonium (NH₄⁺)", "Chlorate (ClO₃⁻)") to "28.7 g / 100 mL",
        Pair("Ammonium (NH₄⁺)", "Chloride (Cl⁻)") to "39.5 g / 100 mL",
        Pair("Ammonium (NH₄⁺)", "Chromate (CrO₄²⁻)") to "37.0 g / 100 mL",
        Pair("Ammonium (NH₄⁺)", "Cyanide (CN⁻)") to "Very Soluble",
        Pair("Ammonium (NH₄⁺)", "Dichromate (Cr₂O₇²⁻)") to "35.6 g / 100 mL",
        Pair("Ammonium (NH₄⁺)", "Fluoride (F⁻)") to "83.5 g / 100 mL",
        Pair("Ammonium (NH₄⁺)", "Formate (HCOO⁻)") to "143.0 g / 100 mL",
        Pair("Ammonium (NH₄⁺)", "Hydroxide (OH⁻)") to "Exists only in solution",
        Pair("Ammonium (NH₄⁺)", "Iodate (IO₃⁻)") to "3.84 g / 100 mL",
        Pair("Ammonium (NH₄⁺)", "Iodide (I⁻)") to "178.0 g / 100 mL",
        Pair("Ammonium (NH₄⁺)", "Nitrate (NO₃⁻)") to "213.0 g / 100 mL",
        Pair("Ammonium (NH₄⁺)", "Nitrite (NO₂⁻)") to "221.0 g / 100 mL",
        Pair("Ammonium (NH₄⁺)", "Oxalate (C₂O₄²⁻)") to "5.20 g / 100 mL",
        Pair("Ammonium (NH₄⁺)", "Perchlorate (ClO₄⁻)") to "24.5 g / 100 mL",
        Pair("Ammonium (NH₄⁺)", "Permanganate (MnO₄⁻)") to "7.9 g / 100 mL",
        Pair("Ammonium (NH₄⁺)", "Persulfate (S₂O₈²⁻)") to "83.5 g / 100 mL",
        Pair("Ammonium (NH₄⁺)", "Phosphate (PO₄³⁻)") to "25.0 g / 100 mL",
        Pair("Ammonium (NH₄⁺)", "Stearate (C₁₈H₃₅O₂⁻)") to "Slightly Soluble",
        Pair("Ammonium (NH₄⁺)", "Sulfate (SO₄²⁻)") to "76.4 g / 100 mL",
        Pair("Ammonium (NH₄⁺)", "Sulfide (S²⁻)") to "Soluble",
        Pair("Ammonium (NH₄⁺)", "Sulfite (SO₃²⁻)") to "64.2 g / 100 mL",
        Pair("Ammonium (NH₄⁺)", "Tartrate (C₄H₄O₆²⁻)") to "Soluble",
        Pair("Ammonium (NH₄⁺)", "Thiocyanate (SCN⁻)") to "181.0 g / 100 mL",
        Pair("Ammonium (NH₄⁺)", "Thiosulfate (S₂O₃²⁻)") to "Very Soluble"
    )

    fun getExactSolubility(cation: Ion, anion: Ion): String? {
        val fullKey = Pair(
            "${cation.name} (${cation.displaySymbol})",
            "${anion.name} (${anion.displaySymbol})"
        )
        return exactSolubilityData[fullKey]
            ?: quantitativeSolubilityMap[cation.displaySymbol to anion.displaySymbol]
    }
    
    private fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)
    private fun lcm(a: Int, b: Int): Int = if (a == 0 || b == 0) 0 else (a * b) / gcd(a, b)
    
    private fun formatSubscript(num: Int): String {
        if (num <= 1) return ""
        return num.toString().map { 
            when(it) {
                '0' -> '₀'; '1' -> '₁'; '2' -> '₂'; '3' -> '₃'; '4' -> '₄'
                '5' -> '₅'; '6' -> '₆'; '7' -> '₇'; '8' -> '₈'; '9' -> '₉'
                else -> it
            }
        }.joinToString("")
    }

    private fun isPolyatomic(symbol: String): Boolean {
        // A simple heuristic: more than one uppercase letter or contains a subscript digit
        val uppercaseCount = symbol.count { it.isUpperCase() }
        val hasSubscript = symbol.any { it in "₀₁₂₃₄₅₆₇₈₉" || it.isDigit() }
        return uppercaseCount > 1 || hasSubscript
    }

    private fun generateFormula(cation: Ion, anion: Ion): String {
        val catCharge = abs(cation.charge)
        val anCharge = abs(anion.charge)
        val l = lcm(catCharge, anCharge)
        val catCount = l / catCharge
        val anCount = l / anCharge
        
        val catStr = if (catCount > 1 && isPolyatomic(cation.symbol)) "(${cation.symbol})${formatSubscript(catCount)}" 
                     else "${cation.symbol}${formatSubscript(catCount)}"
                     
        val anStr = if (anCount > 1 && isPolyatomic(anion.symbol)) "(${anion.symbol})${formatSubscript(anCount)}" 
                    else "${anion.symbol}${formatSubscript(anCount)}"
                    
        return "$catStr$anStr"
    }

    private fun calculateMolarMass(cation: Ion, anion: Ion): Double {
        val catCharge = abs(cation.charge)
        val anCharge = abs(anion.charge)
        val l = lcm(catCharge, anCharge)
        val catCount = l / catCharge
        val anCount = l / anCharge
        return (cation.molarMass * catCount) + (anion.molarMass * anCount)
    }

    fun predict(cation: Ion, anion: Ion): SolubilityResult {
        val formula = generateFormula(cation, anion)
        val molarMass = calculateMolarMass(cation, anion)
        return evaluateSolubility(cation, anion, formula, molarMass)
    }

    fun evaluateSolubility(
        cation: Ion,
        anion: Ion,
        formula: String = generateFormula(cation, anion),
        molarMass: Double = calculateMolarMass(cation, anion)
    ): SolubilityResult {
        val group1AndAmmonium = setOf("Li⁺", "Na⁺", "K⁺", "Rb⁺", "Cs⁺", "NH₄⁺")
        val alwaysSolubleAnions = setOf(
            "NO₃⁻", "CH₃COO⁻", "ClO₃⁻", "ClO₄⁻", "NO₂⁻", "MnO₄⁻",
            "BrO₃⁻", "C₃H₅O₃⁻", "SCN⁻", "SiF₆²⁻"
        )
        val waterReactiveAnions = setOf("BH₄⁻", "C⁴⁻", "C₂H₅O⁻", "H⁻", "N³⁻", "P³⁻")
        val halides = setOf("Cl⁻", "Br⁻", "I⁻")
        val halideExceptions = setOf("Ag⁺", "Pb²⁺", "Hg₂²⁺", "Cu⁺")

        val sulfateExceptions = setOf("Ba²⁺", "Pb²⁺", "Sr²⁺", "Ca²⁺", "Ag⁺", "Hg₂²⁺")

        val hydroxideSlightlySoluble = setOf("Ca²⁺", "Sr²⁺", "Ba²⁺")
        val alkalineEarthSulfides = setOf("Mg²⁺", "Ca²⁺", "Sr²⁺", "Ba²⁺")
        val fluorideExceptions = setOf("Mg²⁺", "Ca²⁺", "Sr²⁺", "Ba²⁺", "Pb²⁺", "Cu⁺")

        var status: SolubilityStatus
        var explanation: String

        when (anion.displaySymbol) {
            // 0. Strongly Water-Reactive Anions (Hydrides, Nitrides, Phosphides, Carbides, Borohydrides, Alkoxides)
            in waterReactiveAnions -> {
                status = SolubilityStatus.DECOMPOSES
                explanation = "${anion.name}s (${anion.displaySymbol}) undergo vigorous hydrolysis or reaction upon contact with water, meaning $formula reacts with water."
            }

            // 1. Halides (Cl⁻, Br⁻, I⁻)
            in halides -> {
                if (cation.displaySymbol in halideExceptions || (anion.displaySymbol == "I⁻" && cation.displaySymbol == "Hg²⁺")) {
                    status = SolubilityStatus.INSOLUBLE
                    explanation = "Halides (Cl⁻, Br⁻, I⁻) are generally soluble, but ${cation.name} (${cation.displaySymbol}) is a notable exception, making $formula insoluble."
                } else {
                    status = SolubilityStatus.SOLUBLE
                    explanation = "Halides (Cl⁻, Br⁻, I⁻) are generally soluble, and ${cation.name} (${cation.displaySymbol}) is not an exception, making $formula soluble."
                }
            }

            // 2. Fluorides (F⁻)
            "F⁻" -> {
                if (cation.displaySymbol in fluorideExceptions) {
                    status = SolubilityStatus.INSOLUBLE
                    explanation = "Fluorides (F⁻) are generally soluble with alkali metals, but ${cation.name} (${cation.displaySymbol}) is a notable exception, making $formula insoluble."
                } else {
                    status = SolubilityStatus.SOLUBLE
                    explanation = "Fluorides (F⁻) paired with ${cation.name} (${cation.displaySymbol}) are soluble in water, making $formula soluble."
                }
            }

            // 3. Sulfates (SO₄²⁻)
            "SO₄²⁻" -> {
                if (cation.displaySymbol in sulfateExceptions) {
                    status = SolubilityStatus.INSOLUBLE
                    explanation = "Sulfates (SO₄²⁻) are generally soluble, but ${cation.name} (${cation.displaySymbol}) is a notable exception, making $formula insoluble."
                } else {
                    status = SolubilityStatus.SOLUBLE
                    explanation = "Sulfates (SO₄²⁻) are generally soluble, and ${cation.name} (${cation.displaySymbol}) is not an exception, making $formula soluble."
                }
            }

            // 4. Hydroxides (OH⁻)
            "OH⁻" -> {
                when (cation.displaySymbol) {
                    in group1AndAmmonium -> {
                        status = SolubilityStatus.SOLUBLE
                        explanation = "Hydroxides (OH⁻) are generally insoluble, but ${cation.name} (${cation.displaySymbol}) is a notable exception, making $formula soluble."
                    }
                    in hydroxideSlightlySoluble -> {
                        status = SolubilityStatus.SLIGHTLY_SOLUBLE
                        explanation = "Hydroxides (OH⁻) are generally insoluble, but ${cation.name} (${cation.displaySymbol}) is a marginally soluble alkaline earth exception, making $formula slightly soluble."
                    }
                    else -> {
                        status = SolubilityStatus.INSOLUBLE
                        explanation = "Hydroxides (OH⁻) are generally insoluble, and ${cation.name} (${cation.displaySymbol}) is not an exception, making $formula insoluble."
                    }
                }
            }

            // 5. Sulfides (S²⁻) and Selenides (Se²⁻)
            "S²⁻", "Se²⁻" -> {
                when (cation.displaySymbol) {
                    in group1AndAmmonium -> {
                        status = SolubilityStatus.SOLUBLE
                        explanation = "${anion.name}s (${anion.displaySymbol}) are generally insoluble, but ${cation.name} (${cation.displaySymbol}) is a notable exception, making $formula soluble."
                    }
                    in alkalineEarthSulfides -> {
                        status = SolubilityStatus.SOLUBLE
                        explanation = "${anion.name}s (${anion.displaySymbol}) are generally insoluble, but alkaline earth metal ${cation.name} (${cation.displaySymbol}) is an exception, making $formula soluble."
                    }
                    else -> {
                        status = SolubilityStatus.INSOLUBLE
                        explanation = "${anion.name}s (${anion.displaySymbol}) are generally insoluble, and ${cation.name} (${cation.displaySymbol}) is not an exception, making $formula insoluble."
                    }
                }
            }

            // 6. Nitrates, Acetates, Chlorates, Perchlorates, Nitrites, Permanganates, Bromates, Lactates, Thiocyanates, Hexafluorosilicates
            in alwaysSolubleAnions -> {
                status = SolubilityStatus.SOLUBLE
                explanation = "Salts containing ${anion.name.lowercase()} (${anion.displaySymbol}) ions are generally soluble in water, making $formula soluble."
            }

            // 7. Carbonates, Phosphates, Borates, Silicates, Oxalates, Molybdates, Fatty Acid Salts, etc.
            else -> {
                if (cation.displaySymbol in group1AndAmmonium) {
                    status = SolubilityStatus.SOLUBLE
                    explanation = "${anion.name}s (${anion.displaySymbol}) are generally insoluble, but ${cation.name} (${cation.displaySymbol}) is a Group 1 / ammonium exception, making $formula soluble."
                } else {
                    status = SolubilityStatus.INSOLUBLE
                    explanation = "${anion.name}s (${anion.displaySymbol}) are generally insoluble unless paired with Group 1 alkali metals or ammonium (NH₄⁺), making $formula insoluble."
                }
            }
        }

        val exactSolubility = getExactSolubility(cation, anion)
        if (exactSolubility != null) {
            val numericGrams = exactSolubility.substringBefore("g / 100 mL").trim().toDoubleOrNull()
            when {
                exactSolubility.equals("Reacts with water", ignoreCase = true) -> {
                    status = SolubilityStatus.DECOMPOSES
                    explanation = "According to CRC Handbook reference data, $formula (${cation.name} ${anion.name.lowercase()}) hydrolyzes or reacts chemically with water rather than dissolving intact."
                }
                exactSolubility.equals("Insoluble", ignoreCase = true) -> {
                    status = SolubilityStatus.INSOLUBLE
                }
                exactSolubility.equals("Slightly Soluble", ignoreCase = true) -> {
                    status = SolubilityStatus.SLIGHTLY_SOLUBLE
                }
                exactSolubility.equals("Soluble", ignoreCase = true) ||
                exactSolubility.equals("Very Soluble", ignoreCase = true) -> {
                    status = SolubilityStatus.SOLUBLE
                }
                numericGrams != null -> {
                    val isClassicHalideException = cation.displaySymbol in halideExceptions && anion.displaySymbol in halides
                    if (numericGrams >= 1.0 && status != SolubilityStatus.SOLUBLE && !isClassicHalideException) {
                        status = SolubilityStatus.SOLUBLE
                        explanation = "According to CRC Handbook reference data, $formula dissolves in water at $exactSolubility, making it soluble."
                    } else if (numericGrams < 0.05 && status == SolubilityStatus.SOLUBLE) {
                        status = SolubilityStatus.INSOLUBLE
                        explanation = "According to CRC Handbook reference data, $formula has a low aqueous solubility of $exactSolubility, making it sparingly soluble / insoluble."
                    }
                }
            }
        }

        return SolubilityResult(status, formula, molarMass, explanation, exactSolubility)
    }
}
