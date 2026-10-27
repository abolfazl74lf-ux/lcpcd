import sys
import re

updates = [
    ("app/src/main/java/com/example/ui/calculators/phstrip/PhStripScreen.kt", "PhAnalyzerTheoryContent"),
    ("app/src/main/java/com/example/ui/calculators/nmr/NmrAnalyzerScreen.kt", "ProtonNmrTheoryContent"),
    ("app/src/main/java/com/example/ui/calculators/carbonnmr/CarbonNmrAnalyzerScreen.kt", "CarbonNmrTheoryContent"),
    ("app/src/main/java/com/example/ui/calculators/heteroatomnmr/HeteroatomNmrScreen.kt", "HeteroatomNmrTheoryContent"),
    ("app/src/main/java/com/example/ui/calculators/unitconverter/UnitConverterScreen.kt", "UnitConverterTheoryContent"),
    ("app/src/main/java/com/example/ui/calculators/ir/IrLookupScreen.kt", "IrTheoryContent"),
    ("app/src/main/java/com/example/ui/calculators/raman/RamanAnalyzerScreen.kt", "RamanTheoryContent"),
    ("app/src/main/java/com/example/ui/calculators/eds/EdsAnalyzerScreen.kt", "EdsTheoryContent"),
    ("app/src/main/java/com/example/ui/calculators/structure/StructureAnalyzerScreen.kt", "StructureTheoryContent"),
    ("app/src/main/java/com/example/ui/calculators/concentration/ConcentrationCalculatorScreen.kt", "ConcentrationTheoryContent"),
    ("app/src/main/java/com/example/ui/calculators/molarity/MolarityCalculatorScreen.kt", "MolarityTheoryContent"),
    ("app/src/main/java/com/example/ui/calculators/molality/MolalityCalculatorScreen.kt", "MolalityTheoryContent"),
    ("app/src/main/java/com/example/ui/calculators/ppmtomolarity/PpmToMolarityCalculatorScreen.kt", "PpmToMolarityTheoryContent"),
    ("app/src/main/java/com/example/ui/calculators/dilution/DilutionCalculatorScreen.kt", "SolutionDilutionTheoryContent"),
    ("app/src/main/java/com/example/ui/calculators/serialdilution/SerialDilutionCalculatorScreen.kt", "SerialDilutionTheoryContent"),
    ("app/src/main/java/com/example/ui/calculators/bleach/BleachCalculatorScreen.kt", "BleachDilutionTheoryContent"),
    ("app/src/main/java/com/example/ui/calculators/buffer/BufferCalculatorScreen.kt", "BufferPhTheoryContent"),
    ("app/src/main/java/com/example/ui/calculators/saltdissolution/SaltDissolutionScreen.kt", "SaltDissolutionTheoryContent"),
    ("app/src/main/java/com/example/ui/calculators/materialanalysis/MaterialAnalysisScreen.kt", "AnalysisRecommenderTheoryContent"),
]

for file_path, theory_func in updates:
    try:
        with open(file_path, "r") as f:
            content = f.read()

        # Remove the block from the end of the file
        if "    if (showTheorySheet) {\n        ModalBottomSheet(" in content:
            # We split by this and keep the first part, then append the closing brace if needed.
            # Wait, the block at the end looks like:
            #     if (showTheorySheet) {
            #         ModalBottomSheet(onDismissRequest = { showTheorySheet = false }) {
            #             ...TheoryContent()
            #         }
            #     }
            # }
            # Let's use regex to remove it
            pattern = r'    if \(showTheorySheet\) \{\n\s*ModalBottomSheet\(onDismissRequest = \{ showTheorySheet = false \}\) \{\n\s*[A-Za-z0-9_]+\(\)\n\s*\}\n\s*\}\n*\}\n*$'
            if re.search(pattern, content):
                content = re.sub(pattern, '}\n', content)
            else:
                # might be slightly different spacing
                idx = content.rfind("    if (showTheorySheet) {")
                if idx != -1:
                    content = content[:idx] + "}\n"

        # Now insert the ModalBottomSheet right after 'var showTheorySheet by remember { mutableStateOf(false) }'
        state_decl = "var showTheorySheet by remember { mutableStateOf(false) }"
        if state_decl in content:
            # Check if it already has the ModalBottomSheet right after
            if "ModalBottomSheet(onDismissRequest" not in content:
                # Insert it
                sheet_code = f"""
    if (showTheorySheet) {{
        @OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
        androidx.compose.material3.ModalBottomSheet(onDismissRequest = {{ showTheorySheet = false }}) {{
            {theory_func}()
        }}
    }}
"""
                content = content.replace(state_decl, state_decl + "\n" + sheet_code)
                
        with open(file_path, "w") as f:
            f.write(content)
        print(f"Fixed {file_path}")
    except Exception as e:
        print(f"Error fixing {file_path}: {e}")
