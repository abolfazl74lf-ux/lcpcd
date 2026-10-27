with open('app/src/main/java/com/example/ui/calculators/molarmass/MolarMassViewModel.kt', 'r') as f:
    text = f.read()

# Add ELEMENT_NAMES
element_names_str = """        val ELEMENT_NAMES = mapOf(
            "H" to "Hydrogen", "He" to "Helium", "Li" to "Lithium", "Be" to "Beryllium", "B" to "Boron", "C" to "Carbon", "N" to "Nitrogen",
            "O" to "Oxygen", "F" to "Fluorine", "Ne" to "Neon", "Na" to "Sodium", "Mg" to "Magnesium", "Al" to "Aluminum", "Si" to "Silicon",
            "P" to "Phosphorus", "S" to "Sulfur", "Cl" to "Chlorine", "Ar" to "Argon", "K" to "Potassium", "Ca" to "Calcium", "Sc" to "Scandium",
            "Ti" to "Titanium", "V" to "Vanadium", "Cr" to "Chromium", "Mn" to "Manganese", "Fe" to "Iron", "Co" to "Cobalt", "Ni" to "Nickel",
            "Cu" to "Copper", "Zn" to "Zinc", "Ga" to "Gallium", "Ge" to "Germanium", "As" to "Arsenic", "Se" to "Selenium", "Br" to "Bromine",
            "Kr" to "Krypton", "Rb" to "Rubidium", "Sr" to "Strontium", "Y" to "Yttrium", "Zr" to "Zirconium", "Nb" to "Niobium", "Mo" to "Molybdenum",
            "Tc" to "Technetium", "Ru" to "Ruthenium", "Rh" to "Rhodium", "Pd" to "Palladium", "Ag" to "Silver", "Cd" to "Cadmium", "In" to "Indium",
            "Sn" to "Tin", "Sb" to "Antimony", "Te" to "Tellurium", "I" to "Iodine", "Xe" to "Xenon", "Cs" to "Cesium", "Ba" to "Barium",
            "La" to "Lanthanum", "Ce" to "Cerium", "Pr" to "Praseodymium", "Nd" to "Neodymium", "Pm" to "Promethium", "Sm" to "Samarium", "Eu" to "Europium",
            "Gd" to "Gadolinium", "Tb" to "Terbium", "Dy" to "Dysprosium", "Ho" to "Holmium", "Er" to "Erbium", "Tm" to "Thulium", "Yb" to "Ytterbium",
            "Lu" to "Lutetium", "Hf" to "Hafnium", "Ta" to "Tantalum", "W" to "Tungsten", "Re" to "Rhenium", "Os" to "Osmium", "Ir" to "Iridium",
            "Pt" to "Platinum", "Au" to "Gold", "Hg" to "Mercury", "Tl" to "Thallium", "Pb" to "Lead", "Bi" to "Bismuth", "Po" to "Polonium",
            "At" to "Astatine", "Rn" to "Radon", "Fr" to "Francium", "Ra" to "Radium", "Ac" to "Actinium", "Th" to "Thorium", "Pa" to "Protactinium",
            "U" to "Uranium", "Np" to "Neptunium", "Pu" to "Plutonium", "Am" to "Americium", "Cm" to "Curium", "Bk" to "Berkelium", "Cf" to "Californium",
            "Es" to "Einsteinium", "Fm" to "Fermium", "Md" to "Mendelevium", "No" to "Nobelium", "Lr" to "Lawrencium", "Rf" to "Rutherfordium", "Db" to "Dubnium",
            "Sg" to "Seaborgium", "Bh" to "Bohrium", "Hs" to "Hassium", "Mt" to "Meitnerium", "Ds" to "Darmstadtium", "Rg" to "Roentgenium", "Cn" to "Copernicium",
            "Nh" to "Nihonium", "Fl" to "Flerovium", "Mc" to "Moscovium", "Lv" to "Livermorium", "Ts" to "Tennessine", "Og" to "Oganesson"
        )
"""
text = text.replace("    }\n\n}\n\ndata class ElementBreakdown(", f"    }}\n\n{element_names_str}}}\n\ndata class ElementBreakdown(")

# Add name to ElementBreakdown
text = text.replace("data class ElementBreakdown(\n    val symbol: String,", "data class ElementBreakdown(\n    val symbol: String,\n    val name: String,")

# Update ElementBreakdown instatiation
text = text.replace("ElementBreakdown(symbol, count, atomicWeight, mass, percentage)", 'ElementBreakdown(symbol, ELEMENT_NAMES[symbol] ?: "Unknown", count, atomicWeight, mass, percentage)')

with open('app/src/main/java/com/example/ui/calculators/molarmass/MolarMassViewModel.kt', 'w') as f:
    f.write(text)

