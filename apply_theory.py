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

        if "showTheorySheet" in content:
            print(f"Skipping {file_path} (already updated)")
            continue

        imports = """
import androidx.compose.material.icons.outlined.Info
import com.example.ui.components.*
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
"""
        content = re.sub(r'(package [^\n]+\n)', r'\1' + imports, content, 1)

        scaffold_idx = content.find("Scaffold(")
        if scaffold_idx != -1:
            state_str = "    var showTheorySheet by remember { mutableStateOf(false) }\n    "
            content = content[:scaffold_idx] + state_str + content[scaffold_idx:]

        actions_pattern = r'(actions\s*=\s*\{)'
        info_button_code = r'\1\n                    IconButton(onClick = { showTheorySheet = true }) {\n                        Icon(androidx.compose.material.icons.Icons.Outlined.Info, contentDescription = "Theory")\n                    }\n'
        content = re.sub(actions_pattern, info_button_code, content, count=1)

        sheet_code = f"""
    if (showTheorySheet) {{
        ModalBottomSheet(onDismissRequest = {{ showTheorySheet = false }}) {{
            {theory_func}()
        }}
    }}
}}
"""
        content = content.rstrip()
        if content.endswith("}"):
            content = content[:-1] + sheet_code

        with open(file_path, "w") as f:
            f.write(content)
        print(f"Updated {file_path}")
    except Exception as e:
        print(f"Error updating {file_path}: {e}")
