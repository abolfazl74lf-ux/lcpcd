package com.example.ui.calculators.solubility

object IonDB {
    val cations = listOf(
        Ion("Lithium", "Li", "Li⁺", 1, 6.94),
        Ion("Sodium", "Na", "Na⁺", 1, 22.99),
        Ion("Potassium", "K", "K⁺", 1, 39.10),
        Ion("Rubidium", "Rb", "Rb⁺", 1, 85.47),
        Ion("Cesium", "Cs", "Cs⁺", 1, 132.91),
        Ion("Ammonium", "NH₄", "NH₄⁺", 1, 18.04),
        Ion("Silver", "Ag", "Ag⁺", 1, 107.87),
        Ion("Copper(I)", "Cu", "Cu⁺", 1, 63.55),
        Ion("Magnesium", "Mg", "Mg²⁺", 2, 24.30),
        Ion("Calcium", "Ca", "Ca²⁺", 2, 40.08),
        Ion("Strontium", "Sr", "Sr²⁺", 2, 87.62),
        Ion("Barium", "Ba", "Ba²⁺", 2, 137.33),
        Ion("Zinc", "Zn", "Zn²⁺", 2, 65.38),
        Ion("Cadmium", "Cd", "Cd²⁺", 2, 112.41),
        Ion("Cobalt(II)", "Co", "Co²⁺", 2, 58.93),
        Ion("Nickel(II)", "Ni", "Ni²⁺", 2, 58.69),
        Ion("Copper(II)", "Cu", "Cu²⁺", 2, 63.55),
        Ion("Lead(II)", "Pb", "Pb²⁺", 2, 207.2),
        Ion("Iron(II)", "Fe", "Fe²⁺", 2, 55.85),
        Ion("Iron(III)", "Fe", "Fe³⁺", 3, 55.85),
        Ion("Aluminum", "Al", "Al³⁺", 3, 26.98),
        Ion("Mercury(I)", "Hg₂", "Hg₂²⁺", 2, 401.18),
        Ion("Mercury(II)", "Hg", "Hg²⁺", 2, 200.59)
    ).sortedBy { it.name }

    val anions = listOf(
        Ion("Fluoride", "F", "F⁻", -1, 19.00),
        Ion("Chloride", "Cl", "Cl⁻", -1, 35.45),
        Ion("Bromide", "Br", "Br⁻", -1, 79.90),
        Ion("Iodide", "I", "I⁻", -1, 126.90),
        Ion("Hydroxide", "OH", "OH⁻", -1, 17.01),
        Ion("Nitrate", "NO₃", "NO₃⁻", -1, 62.00),
        Ion("Nitrite", "NO₂", "NO₂⁻", -1, 46.01),
        Ion("Acetate", "CH₃COO", "CH₃COO⁻", -1, 59.04),
        Ion("Chlorate", "ClO₃", "ClO₃⁻", -1, 83.45),
        Ion("Perchlorate", "ClO₄", "ClO₄⁻", -1, 99.45),
        Ion("Permanganate", "MnO₄", "MnO₄⁻", -1, 118.94),
        Ion("Cyanide", "CN", "CN⁻", -1, 26.02),
        Ion("Oxide", "O", "O²⁻", -2, 16.00),
        Ion("Sulfide", "S", "S²⁻", -2, 32.06),
        Ion("Sulfite", "SO₃", "SO₃²⁻", -2, 80.06),
        Ion("Sulfate", "SO₄", "SO₄²⁻", -2, 96.06),
        Ion("Carbonate", "CO₃", "CO₃²⁻", -2, 60.01),
        Ion("Chromate", "CrO₄", "CrO₄²⁻", -2, 115.99),
        Ion("Dichromate", "Cr₂O₇", "Cr₂O₇²⁻", -2, 215.99),
        Ion("Phosphate", "PO₄", "PO₄³⁻", -3, 94.97)
    ).sortedBy { it.name }
}
