package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun CalibrationTheoryContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "The Science Behind It",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = "Principle",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "The Ordinary Least Squares (OLS) regression method mathematically determines the line of best fit by minimizing the sum of the squares of the vertical deviations of the data points from the line. In analytical chemistry, this is often used alongside the Beer-Lambert Law, which states that the absorbance of a solution is directly proportional to its concentration.",
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = "Formulas",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = """Linear Regression:
y = mx + b

Where:
• y = Instrument response (e.g., Absorbance)
• m = Slope (Sensitivity)
• x = Concentration of the analyte
• b = y-intercept (Background signal)

The Coefficient of Determination (R²) indicates how well the regression line fits the data (1.0 being a perfect fit).""",
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                .padding(12.dp)
        )

        Text(
            text = "Practical Lab Tip",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Always properly \"Blank\" your instrument using the exact solvent matrix of your samples. Never extrapolate unknown concentrations beyond your highest standard point; if a sample is too concentrated, dilute it to fall within your linear dynamic range.",
            style = MaterialTheme.typography.bodyMedium
        )
        
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun PhAnalyzerTheoryContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "The Science Behind It",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = "Principle",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "This tool uses Colorimetry to determine pH. It translates raw RGB pixels into the CIELAB (L*a*b*) color space, which is designed to be perceptually uniform, mimicking how human vision perceives color differences. It then uses a Weighted K-Nearest Neighbors (KNN) algorithm to interpolate the precise continuous pH value based on known calibration references.",
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = "Formulas",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = """Euclidean Distance (ΔE) in LAB space:
ΔE = √[(L₂ - L₁)² + (a₂ - a₁)² + (b₂ - b₁)²]

A smaller ΔE indicates a closer color match to the reference pH standard.""",
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                .padding(12.dp)
        )

        Text(
            text = "Practical Lab Tip",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Consistent ambient lighting is critical. Shadows or warm/cool room lighting will skew the RGB capture. Always photograph the strip immediately after the reaction time finishes, before the pads dry out and change color.",
            style = MaterialTheme.typography.bodyMedium
        )
        
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun NmrTheoryContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "The Science Behind It",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = "Principle",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Nuclear Magnetic Resonance (NMR) spectroscopy exploits the magnetic properties of certain atomic nuclei (like 13C, 31P, 19F). When placed in a strong magnetic field, these nuclei resonate at specific radio frequencies. Local electron density surrounding the nucleus causes shielding or deshielding (e.g., from electronegative atoms or pi-systems), shifting the resonance frequency.",
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = "Formulas",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = """Chemical Shift (δ) in parts per million (ppm):
δ = [(ν_sample - ν_reference) / ν_spectrometer] × 10⁶

Where:
• ν_sample = Resonance frequency of the sample
• ν_reference = Resonance frequency of the standard
• ν_spectrometer = Operating frequency of the magnet""",
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                .padding(12.dp)
        )

        Text(
            text = "Practical Lab Tip",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Ensure you are using the correct reference standard to calibrate your 0 ppm mark (TMS for 13C, H3PO4 for 31P, and CFCl3 for 19F). Always select the appropriate deuterated solvent to avoid overlapping solvent peaks in your spectra.",
            style = MaterialTheme.typography.bodyMedium
        )
        
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun UnitConverterTheoryContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "The Science Behind It",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = "Principle",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "The International System of Units (SI) relies on base dimensions (mass, length, time, etc.) and scales them using metric prefixes. Dimensional analysis is the mathematical process of converting between these scales by multiplying by conversion factors that cancel out unwanted units.",
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = "Formulas",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = """Base-10 Scientific Notation (E-notation):
N = M × 10ⁿ

Where:
• M = Mantissa (1 ≤ M < 10)
• n = Integer exponent

Examples of SI Scaling:
• micro (μ) = 10⁻⁶
• nano (n) = 10⁻⁹
• pico (p) = 10⁻¹²""",
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                .padding(12.dp)
        )

        Text(
            text = "Practical Lab Tip",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Remember the difference between Precision (how reproducible your measurements are) and Accuracy (how close they are to the true value). After a unit conversion, strictly track your Significant Figures to avoid implying false precision in your final answer.",
            style = MaterialTheme.typography.bodyMedium
        )
        
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun IrTheoryContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "The Science Behind It",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = "Principle",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Fourier-Transform Infrared (FT-IR) spectroscopy detects molecular vibrations (stretching and bending). For a vibrational mode to be IR active, it must result in a net change in the molecule's dipole moment. Chemical bonds act like quantum mechanical springs, which can be modeled using Hooke's Law.",
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = "Formulas",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = """Hooke's Law for Bond Vibration (Wavenumber ν̃):
ν̃ = (1 / 2πc) × √(k / μ)

Where:
• ν̃ = Wavenumber (cm⁻¹)
• c = Speed of light
• k = Force constant of the bond (bond strength)
• μ = Reduced mass of the two atoms""",
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                .padding(12.dp)
        )

        Text(
            text = "Practical Lab Tip",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Always perform a proper background subtraction and completely dry your samples. Water possesses a very broad, intense O-H stretch around 3300 cm⁻¹ that can easily mask crucial functional groups in hydrophilic polymer networks or polysaccharides.",
            style = MaterialTheme.typography.bodyMedium
        )
        
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun RamanTheoryContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "The Science Behind It",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = "Principle",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Raman spectroscopy relies on the inelastic scattering of monochromatic light (Stokes and Anti-Stokes). Unlike IR, for a molecular vibration to be Raman active, it requires a change in polarizability (the electron cloud must deform). According to the mutual exclusion principle, in molecules with a center of symmetry, vibrations are either IR or Raman active, making the two techniques highly complementary.",
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = "Formulas",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = """Raman Shift (Δν):
Δν = (1 / λ_excitation) - (1 / λ_scattered)

Where:
• Δν = Raman shift in wavenumbers (cm⁻¹)
• λ_excitation = Wavelength of the incident laser (cm)
• λ_scattered = Wavelength of the scattered light (cm)""",
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                .padding(12.dp)
        )

        Text(
            text = "Practical Lab Tip",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Baseline fluorescence is the biggest enemy of Raman spectroscopy. When analyzing complex organic samples, it is highly recommended to choose a longer wavelength excitation laser (e.g., 785 nm or 1064 nm) to minimize intense fluorescence emission that can drown out weak Raman scattering signals.",
            style = MaterialTheme.typography.bodyMedium
        )
        
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun EdsTheoryContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "The Science Behind It",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = "Principle",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Energy Dispersive X-Ray Spectroscopy (EDS or EDX) works by bombarding a sample with an electron beam, which displaces inner-shell electrons. Outer-shell electrons immediately drop down to fill the vacancies, emitting characteristic X-rays. The energy of these X-rays is directly tied to the atomic structure as described by Moseley's Law.",
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = "Formulas",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = """Moseley's Law:
√ν = A × (Z - b)

Where:
• ν = Frequency of the emitted X-ray
• Z = Atomic number of the element
• A, b = Constants specific to the atomic shell (e.g., K, L, M series)""",
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                .padding(12.dp)
        )

        Text(
            text = "Practical Lab Tip",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Mapping light elements (like Carbon or Oxygen in organic matrices) is extremely challenging compared to heavy metal cations (like Copper or Magnesium) due to low X-ray yield. Always choose the appropriate conductive coating (e.g., use a Carbon coating when analyzing for Gold, and a Gold coating when analyzing for Carbon) to avoid overlapping elemental peaks.",
            style = MaterialTheme.typography.bodyMedium
        )
        
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun StructureTheoryContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "The Science Behind It",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = "Principle",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Cheminformatics translates 2D chemical topology into machine-readable formats like SMILES strings. It applies graph theory, treating atoms as nodes and chemical bonds as edges, enabling rapid database querying, sub-structure matching, and property prediction.",
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = "Formulas",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = """Molecular Weight Calculations:

Monoisotopic Mass = ∑ (Exact mass of primary isotope × count)
(Used heavily in high-resolution mass spectrometry)

Average MW = ∑ (Abundance-weighted atomic weight × count)
(Used for bulk stoichiometry and titrations)""",
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                .padding(12.dp)
        )

        Text(
            text = "Practical Lab Tip",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Always double-check stereochemistry (wedged and dashed bonds) before analysis. Isomeric forms (enantiomers and diastereomers) will have identical molecular weights and empirical formulas, but exhibit completely different biochemical interactions and physical behaviors.",
            style = MaterialTheme.typography.bodyMedium
        )
        
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun ProtonNmrTheoryContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "The Science Behind It",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = "Principle",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Protons (¹H) possess a nuclear spin of I=1/2. When placed in a magnetic field, they precess at the Larmor frequency. Local electron cloud density around the proton causes magnetic shielding or deshielding, shifting this resonance frequency. Furthermore, adjacent protons influence each other's magnetic environment through chemical bonds, resulting in spin-spin splitting (J-coupling).",
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = "Formulas",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = """Multiplicity Rule:
M = n + 1

Where:
• M = Multiplicity (number of peaks in the multiplet)
• n = Number of equivalent adjacent protons

(Note: This assumes first-order coupling where Δν >> J)""",
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                .padding(12.dp)
        )

        Text(
            text = "Practical Lab Tip",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Beware of paramagnetic metal cations (like Cu²⁺) in your sample, as their unpaired electrons drastically shorten relaxation times and cause severe peak broadening, making the spectrum unreadable. Diamagnetic ions (like Mg²⁺) will shift peaks via coordination but generally retain peak sharpness.",
            style = MaterialTheme.typography.bodyMedium
        )
        
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun CarbonNmrTheoryContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "The Science Behind 13C-NMR & DEPT",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = "Principle of 13C-NMR",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Unlike ¹H, the ¹³C isotope has a very low natural abundance (~1.1%) and a lower gyromagnetic ratio. To compensate, ¹³C-NMR uses broadband ¹H decoupling, eliminating ¹³C-¹H spin-spin J-coupling so that all carbon resonances collapse into sharp singlets across an expansive 0–220 ppm scale.",
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = "DEPT Spectral Editing (Distortionless Enhancement by Polarization Transfer)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = """DEPT experiments determine the number of attached protons for each carbon resonance:
• DEPT-45: All protonated carbons (CH, CH₂, CH₃) appear as positive signals (+).
• DEPT-90: Only methine carbons (CH) appear as positive signals (+).
• DEPT-135: CH and CH₃ appear positive (+), while CH₂ (methylene) appears inverted/negative (-).
• Quaternary Carbons (Cq): Carry no attached protons and do NOT appear in any DEPT spectrum (visible only in standard decoupled ¹³C).""",
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                .padding(12.dp)
        )

        Text(
            text = "Formulas & Chemical Shift Reference",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = """Chemical Shift (δ):
δ = [(ν_sample - ν_ref) / ν_ref] × 10⁶ ppm

Typical 13C Regions:
• 0 – 50 ppm:    Aliphatic sp³ (CH₃, CH₂, CH)
• 50 – 90 ppm:   Heteroatom-attached (C-O, C-N, C-Cl)
• 65 – 90 ppm:   Alkynes (C≡C)
• 100 – 150 ppm: Alkenes (C=C) & Aromatics (Ar-C)
• 160 – 185 ppm: Esters, Amides, Carboxylic acids (C=O)
• 190 – 220 ppm: Aldehydes & Ketones (C=O)""",
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                .padding(12.dp)
        )

        Text(
            text = "Practical Lab Tip",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Solvent peaks are characteristic: CDCl₃ appears as a distinctive 1:1:1 triplet at δ 77.16 ppm due to ¹³C-²H coupling (spin I = 1 for Deuterium). In addition, quaternary carbons (Cq) and carbonyls relax slowly due to the absence of directly attached protons (long T₁). Use adequate relaxation delays (d1) if quantitative peak heights are required.",
            style = MaterialTheme.typography.bodyMedium
        )
        
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun HeteroatomNmrTheoryContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "The Science Behind It",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = "Principle",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Both ¹⁹F and ³¹P possess a nuclear spin of I=1/2 and an extraordinary 100% natural abundance. This makes them exceptionally sensitive NMR nuclei, second only to protons. They both exhibit extremely wide chemical shift ranges, making them excellent probes for subtle changes in local chemical environments.",
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = "Formulas",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = """Reference Standards for Chemical Shift (δ):

δ = [(ν_sample - ν_ref) / ν_ref] × 10⁶ ppm

• ν_ref for ¹⁹F: Trichlorofluoromethane (CFCl₃) at 0 ppm
• ν_ref for ³¹P: 85% Phosphoric Acid (H₃PO₄) at 0 ppm""",
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                .padding(12.dp)
        )

        Text(
            text = "Practical Lab Tip",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Chemical shifts for these heteroatoms are frequently negative, so always double-check your sign convention. Also, avoid using standard borosilicate glass tubes if analyzing trace highly-reactive fluorinated compounds that might react or leach from the glass; use PTFE (Teflon) liners instead.",
            style = MaterialTheme.typography.bodyMedium
        )
        
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun SolventTheoryContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "The Science Behind It",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = "Principle",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "The rule of \"Like dissolves like\" is governed by intermolecular forces: London dispersion, dipole-dipole interactions, and hydrogen bonding. The Dielectric Constant (ε) is often used as a macroscopic measure of a solvent's polarity and its ability to screen charges.",
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = "Formulas",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = """Hildebrand Solubility Parameter (δ):
δ = √(ΔH_v - RT) / V_m

Where:
• ΔH_v = Heat of vaporization
• R = Universal gas constant
• T = Temperature
• V_m = Molar volume

Substances with similar δ values (matching cohesive energy densities) are likely to be mutually soluble.""",
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                .padding(12.dp)
        )

        Text(
            text = "Practical Lab Tip",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "When working with highly polar polyelectrolytes, simple water isn't always enough due to strong inter-chain hydrogen bonding. Adding a co-solvent or adjusting the ionic strength (using salts) can screen the charges and force the polymer chains to uncoil and dissolve properly.",
            style = MaterialTheme.typography.bodyMedium
        )
        
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun AnalysisRecommenderTheoryContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "The Science Behind It",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = "Principle",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Building a complete physical and chemical profile of a complex matrix requires a multi-modal approach. No single instrument can provide all the answers. Characterization requires orthogonal techniques that independently measure structural, morphological, thermal, and elemental properties to corroborate findings and eliminate artifacts.",
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = "Decision Logic",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = """Orthogonal Characterization Tree:

• Structural / Functional Groups:
  → FT-IR, NMR, Raman

• Elemental / Compositional:
  → EDS / EDX, XPS, ICP-OES

• Morphological / Topological:
  → SEM, TEM, AFM

• Thermal / Mechanical:
  → TGA, DSC, Rheometry""",
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                .padding(12.dp)
        )

        Text(
            text = "Practical Lab Tip",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "A single analytical technique is rarely definitive. When characterizing complex systems like crosslinked hydrogel networks or stimuli-responsive sensors, combine techniques logically. For instance, use FT-IR to confirm chemical crosslinking bonds, SEM to evaluate the internal porous morphology, and shear-recovery rheometry to quantify mechanical stability. Always perform non-destructive tests before destructive ones.",
            style = MaterialTheme.typography.bodyMedium
        )
        
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun ConcentrationTheoryContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "The Science Behind It",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = "Principle",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Concentration can be expressed in various ways depending on the physical states of the solute and solvent. The most common percentages are weight/volume (w/v) for solid solutes in liquid solvents, weight/weight (w/w) for solid mixtures or precise liquid preparations, and volume/volume (v/v) for liquid mixtures.",
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = "Formulas",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = """Percentage Concentrations:

% (w/v) = (Mass of solute in g / Volume of solution in mL) × 100

% (w/w) = (Mass of solute in g / Total mass of solution in g) × 100

% (v/v) = (Volume of solute in mL / Total volume of solution in mL) × 100""",
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                .padding(12.dp)
        )

        Text(
            text = "Practical Lab Tip",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "When preparing highly viscous polymer solutions (like chitosan or carboxymethyl cellulose precursors), weight/weight (w/w) percentage is practically much more accurate than weight/volume (w/v) because highly viscous fluids trap air bubbles and make accurate volumetric reading very difficult.",
            style = MaterialTheme.typography.bodyMedium
        )
        
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun MolarityTheoryContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "The Science Behind It",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = "Principle",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Molarity (M) is defined as the number of moles of solute per liter of solution. Because it is dependent on volume, it is sensitive to temperature changes (thermal expansion or contraction of the solvent alters the molarity).",
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = "Formulas",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = """Molarity (M):
M = n / V

Where:
• n = Number of moles of solute
• V = Volume of the solution in liters (L)

To find moles (n):
n = Mass of solute (g) / Molecular Weight (g/mol)""",
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                .padding(12.dp)
        )

        Text(
            text = "Practical Lab Tip",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Volumetric flasks are typically calibrated at 20°C. If you are dissolving an analyte that causes a highly exothermic or endothermic reaction, wait for the solution to return to room temperature before topping off to the final meniscus line.",
            style = MaterialTheme.typography.bodyMedium
        )
        
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun MolalityTheoryContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "The Science Behind It",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = "Principle",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Molality (m) is defined as the number of moles of solute per kilogram of solvent. Unlike Molarity, Molality is temperature-independent because mass does not change with temperature.",
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = "Formulas",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = """Molality (m):
m = n_solute / m_solvent (kg)

Where:
• n_solute = Solute Mass (g) / Solute Molar Mass (g/mol)
• m_solvent = Mass of solvent in kilograms (kg)

Solvent Mass from Volume (kg):
m_solvent (kg) = (Volume [mL] × Density [g/mL]) / 1000""",
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                .padding(12.dp)
        )

        Text(
            text = "Practical Lab Tip",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "This unit is essential for thermodynamic studies, such as determining colligative properties (boiling point elevation, freezing point depression) or conducting kinetic and thermodynamic studies at varying temperatures.",
            style = MaterialTheme.typography.bodyMedium
        )
        
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun PpmToMolarityTheoryContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "The Science Behind It",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = "Principle",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Parts Per Million (PPM) is a mass ratio, often expressed as milligrams of solute per liter of water (assuming a density of 1 g/mL for dilute aqueous solutions). Bridging the gap between this mass ratio and a molar concentration requires the solute's molecular weight.",
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = "Formulas",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = """PPM to Molarity Conversion:
M = (PPM / 1000) / MW

Where:
• M = Molarity (mol/L)
• PPM = Parts per million (mg/L)
• MW = Molecular Weight of the solute (g/mol)
• 1000 = Conversion factor (mg to g)""",
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                .padding(12.dp)
        )

        Text(
            text = "Practical Lab Tip",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Crucial for trace analyte detection. When analyzing low-concentration recoveries (like glucose in serum samples) or evaluating false-positive interference signals (like ascorbic acid reduction), converting trace PPM values to Molarity is required to understand the exact stoichiometric ratios of the reaction.",
            style = MaterialTheme.typography.bodyMedium
        )
        
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun SolutionDilutionTheoryContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "The Science Behind It",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = "Principle",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Solution dilution relies on the conservation of moles. When a solvent is added to a solution, the total volume increases and the concentration decreases, but the absolute number of solute molecules remains perfectly constant.",
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = "Formulas",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = """Dilution Equation:
C₁V₁ = C₂V₂

Where:
• C₁ = Initial Concentration
• V₁ = Initial Volume
• C₂ = Final Concentration
• V₂ = Final Volume""",
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                .padding(12.dp)
        )

        Text(
            text = "Practical Lab Tip",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Always ensure thorough mixing (vortexing or inversion) after dilution. When diluting concentrated strong acids, strictly follow the rule of \"adding acid to water, never water to acid\" to safely dissipate the enormous heat of hydration.",
            style = MaterialTheme.typography.bodyMedium
        )
        
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun SerialDilutionTheoryContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "The Science Behind It",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = "Principle",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Serial dilution is a step-wise dilution process. It is used to achieve a massive, logarithmic reduction in concentration quickly and accurately, which is physically impossible to do in a single step due to volumetric limits of standard lab equipment.",
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = "Formulas",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = """Dilution Factor (DF):
DF = V_final / V_transfer

Total Dilution Factor:
Total DF = DF₁ × DF₂ × ... × DFₙ

Final Concentration:
C_final = C_initial / Total DF""",
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                .padding(12.dp)
        )

        Text(
            text = "Practical Lab Tip",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Volumetric errors compound geometrically in serial dilutions. Always use properly calibrated micropipettes, and strongly consider changing pipette tips between transfers to prevent cross-contamination or droplet retention on the tip walls.",
            style = MaterialTheme.typography.bodyMedium
        )
        
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun SpeciesConcentrationTheoryContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "The Science Behind It",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = "Principle",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Species concentration calculations determine the precise quantity of a precursor chemical (either a solid salt to be weighed or a concentrated liquid stock to be pipetted) needed to establish a specific concentration of one or more constituent elemental ions or polyatomic groups in solution.",
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = "Mathematical Formulas",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = """1. Elemental / Polyatomic Mass Fraction:
Mass Fraction = (Combined Target Mass) / (Total Compound Molar Mass)

2. Solid Salt Precursor Mass (grams):
m_compound = (Target Concentration [g/L] × Solution Volume [L]) / Mass Fraction

3. Liquid Stock Precursor Volume:
Effective Stock [g/L] = Stock Conc (%) × 10 × Stock Density × Mass Fraction
Required Volume = (Target Concentration [g/L] × Solution Volume [L]) / Effective Stock [g/L]""",
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                .padding(12.dp)
        )

        Text(
            text = "Practical Lab Tip",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Always verify whether your precursor salt is anhydrous or hydrated (e.g., CuSO₄ vs CuSO₄·5H₂O, or CaCl₂ vs CaCl₂·2H₂O). The water of crystallization contributes significantly to total molar mass and alters the target species mass fraction.",
            style = MaterialTheme.typography.bodyMedium
        )
        
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun BufferPhTheoryContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "The Science Behind It",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = "Principle",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Buffer solutions resist drastic changes in pH upon the addition of strong acids or bases. This buffer capacity relies on a dynamic equilibrium between a weak acid (HA) and its conjugate base (A⁻).",
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = "Formulas",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = """Henderson-Hasselbalch Equation:
pH = pKₐ + log([A⁻] / [HA])

Where:
• pKₐ = Acid dissociation constant
• [A⁻] = Concentration of conjugate base
• [HA] = Concentration of weak acid""",
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                .padding(12.dp)
        )

        Text(
            text = "Practical Lab Tip",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "High ionic strength alters activity coefficients, meaning the theoretical Henderson-Hasselbalch pH might deviate from reality. When evaluating polyelectrolyte charge screening or metal-cation interactions (like Copper or Magnesium binding), always verify the final buffer pH empirically with a calibrated electrode.",
            style = MaterialTheme.typography.bodyMedium
        )
        
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun SaltDissolutionTheoryContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "The Science Behind It",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = "Principle",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Salt dissolution involves a dynamic equilibrium in a saturated solution between a solid, poorly soluble ionic compound and its dissociated ions in an aqueous matrix. The Common Ion Effect demonstrates that adding an ion already present in the equilibrium will drastically reduce the salt's solubility.",
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = "Formulas",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = """Solubility Product Constant (Kₛₚ):
Kₛₚ = [A⁺]ᵃ[B⁻]ᵇ

For a generic salt AₐB_b ⇌ aA⁺ + bB⁻

Where:
• [A⁺], [B⁻] = Molar concentrations of ions
• a, b = Stoichiometric coefficients""",
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                .padding(12.dp)
        )

        Text(
            text = "Practical Lab Tip",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Kₛₚ is highly temperature-dependent. Additionally, beware of competing complexation reactions in your matrix; the presence of chelating agents (like EDTA) can artificially increase the apparent solubility of a salt by continuously removing free metal cations from the equilibrium.",
            style = MaterialTheme.typography.bodyMedium
        )
        
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun TitrationTheoryContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Titration & Quantitative Assay Principles",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Text(
            text = "1. Stoichiometric Equivalence Principle",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Titrimetric analysis is grounded in the exact stoichiometric equivalence between a titrant of known concentration and an analyte in solution according to the balanced chemical reaction:\n\n" +
                    "  a Titrant + b Analyte → Products\n\n" +
                    "At the equivalence point, the molar ratio of consumed titrant to reacted analyte strictly equals a / b. Therefore:\n" +
                    "  n(Analyte) = n(Titrant) × (b / a)\n" +
                    "  C(Analyte) × V(Analyte) = C(Titrant) × V(Titrant) × (b / a)",
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = "Equivalence Formulas",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = """• Analyte Molarity:
  C_analyte = (C_titrant × V_titrant × b) / (V_analyte × a)

• Millimoles Reacted:
  mmol_titrant = C_titrant(M) × V_titrant(mL)
  mmol_analyte = mmol_titrant × (b / a)

• Normality Relationship:
  N_analyte × V_analyte = N_titrant × V_titrant""",
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                .padding(12.dp)
        )

        Text(
            text = "2. Assay & Sample Purity (% w/w and % w/v)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "When assaying active pharmaceutical ingredients (API) or raw chemical raw materials, the pure mass of the analyte is derived from its molecular weight (Mw) and total consumed moles, scaled by the dilution factor (Total Flask Volume / Aliquot Pipetted):\n\n" +
                    "• Pure Analyte Mass (mg) = mmol(Analyte, aliquot) × Dilution Factor × Mw (g/mol)\n" +
                    "• % Assay (w/w, solid) = [Pure Mass (g) / Sample Weighed (g)] × 100%\n" +
                    "• % Assay (w/v, liquid) = [Pure Mass (g) / Sample Volume (mL)] × 100%",
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = "3. Back-Titration Principle",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Back-titration is deployed when the primary reaction is sluggish, the analyte is an insoluble solid (e.g. CaCO₃, antacids, aspirin), or direct endpoint detection lacks a sharp indicator color transition.\n\n" +
                    "• Step 1: Known stoichiometric excess of Reagent 1 is added to the sample.\n" +
                    "• Step 2: Unreacted excess Reagent 1 is quantified by back-titration with standard Reagent 2.\n" +
                    "• Balance: Reacted Reagent 1 = Total Initial Reagent 1 - Unreacted Excess Reagent 1.",
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = "4. Key Analytical Presets & Indicators",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "• H₂O₂ Assay: Permanganate self-indicating redox (faint pink at endpoint).\n" +
                    "• Water Hardness: Complexometric EDTA titration with Eriochrome Black T indicator at buffered pH 10 (wine-red to sky-blue).\n" +
                    "• Vinegar Acidity: Standard NaOH neutralization with Phenolphthalein (colorless to faint pink, pH 8.2).\n" +
                    "• Vitamin C: Direct redox with I₂ or DCPIP using starch indicator (colorless to blue-black).\n" +
                    "• Chloride (Mohr): Argentometric precipitation with AgNO₃ using K₂CrO₄ indicator (white AgCl precipitate to persistent brick-red Ag₂CrO₄).",
            style = MaterialTheme.typography.bodyMedium
        )

        Text(
            text = "Practical Lab Best Practices",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "1. Eliminate all air bubbles in the buret tip prior to taking the initial reading.\n" +
                    "2. Read the bottom of the meniscus at eye level (for colorless/pale titrants) or top of the meniscus for dark solutions like KMnO₄.\n" +
                    "3. Standardize secondary titrants (e.g., NaOH against KHP, KMnO₄ against sodium oxalate) to determine actual molarity before sample titration.\n" +
                    "4. Perform titrations in triplicate (concordant readings within ±0.05 - 0.10 mL) for high analytical precision.",
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(modifier = Modifier.height(32.dp))
    }
}

