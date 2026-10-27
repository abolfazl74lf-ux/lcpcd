package com.example.ui.calculators.buffer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow

enum class BufferPrepMethod(val label: String) {
    TWO_COMPONENT("Two-Component Mix"),
    SINGLE_PRECURSOR("Single Precursor + Titrant")
}

enum class PrecursorForm(val roleLabel: String) {
    ACIDIC("Acidic Form"),
    BASIC("Basic / Salt Form")
}

data class PrecursorOption(
    val form: PrecursorForm,
    val name: String,
    val defaultMw: Double
)

data class BufferRecipe(
    val id: String,
    val name: String,
    val componentA: String,
    val componentB: String,
    val pKas: List<Double>,
    val defaultMwA: Double,
    val defaultMwB: Double,
    val minPh: Double,
    val maxPh: Double,
    val isComponentAAcid: Boolean = true,
    val defaultPka: Double = pKas.first(),
    val acidicPrecursorName: String = if (isComponentAAcid) componentA else "$componentA HCl",
    val acidicPrecursorMw: Double = if (isComponentAAcid) defaultMwA else defaultMwA + 36.46,
    val basicPrecursorName: String = if (!isComponentAAcid) componentA else componentB,
    val basicPrecursorMw: Double = if (!isComponentAAcid) defaultMwA else defaultMwB
) {
    val formattedPkas: String
        get() = pKas.joinToString(", ") { String.format(Locale.US, "%.2f", it) }

    val precursorOptions: List<PrecursorOption>
        get() = listOf(
            PrecursorOption(
                form = PrecursorForm.ACIDIC,
                name = acidicPrecursorName,
                defaultMw = acidicPrecursorMw
            ),
            PrecursorOption(
                form = PrecursorForm.BASIC,
                name = basicPrecursorName,
                defaultMw = basicPrecursorMw
            )
        )
}

data class BufferUiState(
    val buffer: BufferRecipe? = null,
    val prepMethod: BufferPrepMethod = BufferPrepMethod.TWO_COMPONENT,
    val selectedPrecursorForm: PrecursorForm = PrecursorForm.ACIDIC,
    val precursorOptions: List<PrecursorOption> = emptyList(),
    val activePka: Double = 7.0,
    val massA: String = "",
    val massB: String = "",
    val precursorName: String = "",
    val precursorMass: String = "",
    val totalMoles: String = "",
    val titrantType: String = "",
    val titrantMoles: String = "",
    val titrantVolumeFormatted: String = "",
    val titrantShortName: String = "",
    val acidBaseRatio: String = "",
    val bufferCapacity: String = "",
    val isOptimalRange: Boolean = true,
    val isCalculated: Boolean = false
)

class BufferViewModel : ViewModel() {
    private val _bufferId = MutableStateFlow<String?>(null)
    val prepMethod = MutableStateFlow(BufferPrepMethod.TWO_COMPONENT)
    val selectedPrecursorForm = MutableStateFlow(PrecursorForm.ACIDIC)
    val volume = MutableStateFlow("1.0") // Liters
    val molarity = MutableStateFlow("0.1") // Molar
    val targetPh = MutableStateFlow("")
    val customMwA = MutableStateFlow("")
    val customMwB = MutableStateFlow("")
    val customPrecursorMw = MutableStateFlow("")
    val titrantMolarity = MutableStateFlow("1.0") // Molar (e.g., 1M NaOH or 1M HCl)

    fun setBuffer(id: String) {
        _bufferId.value = id
        val buffer = bufferDatabase.find { it.id == id }
        if (buffer != null) {
            targetPh.value = String.format(Locale.US, "%.2f", buffer.defaultPka)
            customMwA.value = buffer.defaultMwA.toString()
            customMwB.value = buffer.defaultMwB.toString()
            val defaultForm = if (buffer.isComponentAAcid) PrecursorForm.ACIDIC else PrecursorForm.BASIC
            selectedPrecursorForm.value = defaultForm
            val selectedOption = buffer.precursorOptions.first { it.form == defaultForm }
            customPrecursorMw.value = selectedOption.defaultMw.toString()
        }
    }

    fun setPrepMethod(method: BufferPrepMethod) {
        prepMethod.value = method
    }

    fun selectPrecursorForm(form: PrecursorForm) {
        selectedPrecursorForm.value = form
        val buffer = bufferDatabase.find { it.id == _bufferId.value } ?: return
        val option = buffer.precursorOptions.find { it.form == form } ?: return
        customPrecursorMw.value = option.defaultMw.toString()
    }

    val uiState = combine(
        _bufferId,
        prepMethod,
        selectedPrecursorForm,
        volume,
        molarity,
        targetPh,
        customMwA,
        customMwB,
        customPrecursorMw,
        titrantMolarity
    ) { args ->
        val id = args[0] as String?
        val method = args[1] as BufferPrepMethod
        val precursorForm = args[2] as PrecursorForm
        val volStr = args[3] as String
        val molStr = args[4] as String
        val phStr = args[5] as String
        val mwAStr = args[6] as String
        val mwBStr = args[7] as String
        val precursorMwStr = args[8] as String
        val titrantMolStr = args[9] as String

        val buffer = bufferDatabase.find { it.id == id }
        if (buffer == null) return@combine BufferUiState()

        val selectedOption = buffer.precursorOptions.find { it.form == precursorForm }
            ?: buffer.precursorOptions.first()

        val vol = volStr.toDoubleOrNull()
        val mol = molStr.toDoubleOrNull()
        val ph = phStr.toDoubleOrNull()
        val mwA = mwAStr.toDoubleOrNull() ?: buffer.defaultMwA
        val mwB = mwBStr.toDoubleOrNull() ?: buffer.defaultMwB
        val precursorMw = precursorMwStr.toDoubleOrNull() ?: selectedOption.defaultMw
        val titrantMol = (titrantMolStr.toDoubleOrNull() ?: 1.0).coerceAtLeast(0.0001)

        val cleanTitrantMol = format(titrantMol)
        // Smart Titrant Determination based on Selected Precursor Form
        val titrantType = if (precursorForm == PrecursorForm.ACIDIC) {
            "Strong Base (e.g., ${cleanTitrantMol}M NaOH or KOH)"
        } else {
            "Strong Acid (e.g., ${cleanTitrantMol}M HCl)"
        }
        val titrantShortName = if (precursorForm == PrecursorForm.ACIDIC) "NaOH / KOH" else "HCl"

        if (vol != null && mol != null && ph != null && vol > 0 && mol > 0) {
            // Select the closest dissociation step (pKa) to the target pH for polyprotic buffers
            val activePka = buffer.pKas.minByOrNull { abs(it - ph) } ?: buffer.defaultPka

            // Henderson-Hasselbalch Ratio (R) = [A-] / [HA] = 10 ^ (Target pH - activePka)
            val ratio = 10.0.pow(ph - activePka)

            // Two-Component Mix calculations
            val baseConc = (mol * ratio) / (1.0 + ratio)
            val acidConc = mol / (1.0 + ratio)

            val concA = if (buffer.isComponentAAcid) acidConc else baseConc
            val concB = if (buffer.isComponentAAcid) baseConc else acidConc

            val massA = concA * vol * mwA
            val massB = concB * vol * mwB

            // Single Precursor + Titrant calculations
            // 1. Total moles of the buffer system required (Total Molarity * Final Volume)
            val totalMoles = mol * vol
            // 2. Exact Mass of the selected starting precursor needed to supply ALL of those moles
            val precursorMass = totalMoles * precursorMw
            // 3. Theoretical moles of specific titrant required based on Henderson-Hasselbalch:
            //    - Starting with Acidic form (HA): titrate with Strong Base to form [A-] = totalMoles * (R / (1 + R))
            //    - Starting with Basic/Salt form (A-): titrate with Strong Acid to form [HA] = totalMoles * (1 / (1 + R))
            val titrantFraction = if (precursorForm == PrecursorForm.ACIDIC) {
                ratio / (1.0 + ratio)
            } else {
                1.0 / (1.0 + ratio)
            }
            val titrantMoles = totalMoles * titrantFraction
            val titrantVolumeL = titrantMoles / titrantMol
            val titrantVolumeFormatted = if (titrantVolumeL < 1.0) {
                "${format(titrantVolumeL * 1000.0)} mL"
            } else {
                "${format(titrantVolumeL)} L"
            }

            // Total Buffer Capacity (β) summed across all pKa steps
            val h = 10.0.pow(-ph)
            val capacity = buffer.pKas.sumOf { pKa ->
                val ka = 10.0.pow(-pKa)
                2.303 * mol * (ka * h) / (ka + h).pow(2)
            }
            val inAnyPkaWindow = buffer.pKas.any { pKa -> ph >= (pKa - 1.0) && ph <= (pKa + 1.0) }
            val optimal = inAnyPkaWindow || (ph >= buffer.minPh && ph <= buffer.maxPh)

            BufferUiState(
                buffer = buffer,
                prepMethod = method,
                selectedPrecursorForm = precursorForm,
                precursorOptions = buffer.precursorOptions,
                activePka = activePka,
                massA = format(massA),
                massB = format(massB),
                precursorName = selectedOption.name,
                precursorMass = format(precursorMass),
                totalMoles = format(totalMoles),
                titrantType = titrantType,
                titrantMoles = format(titrantMoles),
                titrantVolumeFormatted = titrantVolumeFormatted,
                titrantShortName = titrantShortName,
                acidBaseRatio = format(ratio),
                bufferCapacity = format(capacity),
                isOptimalRange = optimal,
                isCalculated = true
            )
        } else {
            BufferUiState(
                buffer = buffer,
                prepMethod = method,
                selectedPrecursorForm = precursorForm,
                precursorOptions = buffer.precursorOptions,
                activePka = buffer.defaultPka,
                precursorName = selectedOption.name,
                titrantType = titrantType,
                titrantShortName = titrantShortName,
                isCalculated = false
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BufferUiState())

    private fun format(value: Double): String {
        return if (value == 0.0) {
            "0"
        } else if (value < 0.01 || value > 10000) {
            String.format(Locale.US, "%.4e", value)
        } else {
            String.format(Locale.US, "%.4f", value).trimEnd('0').trimEnd('.')
        }
    }

    companion object {
        val bufferDatabase = listOf(
            BufferRecipe(
                id = "popso",
                name = "POPSO buffer",
                componentA = "POPSO, free acid",
                componentB = "POPSO, disodium salt",
                pKas = listOf(7.80),
                defaultMwA = 362.38,
                defaultMwB = 406.34,
                minPh = 7.2,
                maxPh = 8.5,
                isComponentAAcid = true
            ),
            BufferRecipe(
                id = "malate",
                name = "malate buffer",
                componentA = "malic acid",
                componentB = "sodium hydroxide",
                pKas = listOf(3.40, 5.11),
                defaultMwA = 134.09,
                defaultMwB = 40.00,
                minPh = 2.4,
                maxPh = 6.1,
                isComponentAAcid = true,
                defaultPka = 5.11,
                acidicPrecursorName = "malic acid",
                acidicPrecursorMw = 134.09,
                basicPrecursorName = "disodium malate",
                basicPrecursorMw = 178.05
            ),
            BufferRecipe(
                id = "citrate",
                name = "citrate buffer",
                componentA = "sodium dihydrogencitrate",
                componentB = "disodium hydrogencitrate",
                pKas = listOf(3.13, 4.76, 6.40),
                defaultMwA = 214.11,
                defaultMwB = 236.09,
                minPh = 2.1,
                maxPh = 7.4,
                isComponentAAcid = true,
                defaultPka = 4.76,
                acidicPrecursorName = "citric acid (anhydrous)",
                acidicPrecursorMw = 192.12,
                basicPrecursorName = "trisodium citrate dihydrate",
                basicPrecursorMw = 294.10
            ),
            BufferRecipe(
                id = "maleate",
                name = "maleate buffer",
                componentA = "maleic acid",
                componentB = "disodium maleate",
                pKas = listOf(1.92, 6.23),
                defaultMwA = 116.07,
                defaultMwB = 160.04,
                minPh = 1.0,
                maxPh = 7.2,
                isComponentAAcid = true,
                defaultPka = 6.23
            ),
            BufferRecipe(
                id = "hepps",
                name = "HEPPS buffer",
                componentA = "HEPPS, free acid",
                componentB = "sodium hydroxide",
                pKas = listOf(8.00),
                defaultMwA = 252.33,
                defaultMwB = 40.00,
                minPh = 7.3,
                maxPh = 8.7,
                isComponentAAcid = true,
                acidicPrecursorName = "HEPPS, free acid",
                acidicPrecursorMw = 252.33,
                basicPrecursorName = "HEPPS, sodium salt",
                basicPrecursorMw = 274.31
            ),
            BufferRecipe(
                id = "tris",
                name = "Tris buffer",
                componentA = "Tris, free base",
                componentB = "hydrochloric acid",
                pKas = listOf(8.06),
                defaultMwA = 121.14,
                defaultMwB = 36.46,
                minPh = 7.0,
                maxPh = 9.0,
                isComponentAAcid = false,
                acidicPrecursorName = "Tris HCl",
                acidicPrecursorMw = 157.60,
                basicPrecursorName = "Tris, free base",
                basicPrecursorMw = 121.14
            ),
            BufferRecipe(
                id = "tbe",
                name = "TBE buffer",
                componentA = "Tris, free base",
                componentB = "boric acid",
                pKas = listOf(8.06, 9.24),
                defaultMwA = 121.14,
                defaultMwB = 61.83,
                minPh = 7.0,
                maxPh = 10.2,
                isComponentAAcid = false,
                defaultPka = 8.06,
                acidicPrecursorName = "boric acid",
                acidicPrecursorMw = 61.83,
                basicPrecursorName = "Tris, free base",
                basicPrecursorMw = 121.14
            ),
            BufferRecipe(
                id = "bicine",
                name = "bicine buffer",
                componentA = "bicine, free acid",
                componentB = "sodium hydroxide",
                pKas = listOf(8.35),
                defaultMwA = 163.17,
                defaultMwB = 40.00,
                minPh = 7.6,
                maxPh = 9.0,
                isComponentAAcid = true,
                acidicPrecursorName = "bicine, free acid",
                acidicPrecursorMw = 163.17,
                basicPrecursorName = "bicine, sodium salt",
                basicPrecursorMw = 185.15
            ),
            BufferRecipe(
                id = "mopso",
                name = "MOPSO buffer",
                componentA = "MOPSO, free acid",
                componentB = "MOPSO, sodium salt",
                pKas = listOf(6.90),
                defaultMwA = 225.26,
                defaultMwB = 247.24,
                minPh = 6.2,
                maxPh = 7.6,
                isComponentAAcid = true
            ),
            BufferRecipe(
                id = "ches",
                name = "CHES buffer",
                componentA = "CHES, free acid",
                componentB = "sodium hydroxide",
                pKas = listOf(9.30),
                defaultMwA = 207.29,
                defaultMwB = 40.00,
                minPh = 8.6,
                maxPh = 10.0,
                isComponentAAcid = true,
                acidicPrecursorName = "CHES, free acid",
                acidicPrecursorMw = 207.29,
                basicPrecursorName = "CHES, sodium salt",
                basicPrecursorMw = 229.27
            ),
            BufferRecipe(
                id = "pipes",
                name = "PIPES buffer",
                componentA = "PIPES, free acid",
                componentB = "sodium hydroxide",
                pKas = listOf(6.80),
                defaultMwA = 302.37,
                defaultMwB = 40.00,
                minPh = 6.1,
                maxPh = 7.5,
                isComponentAAcid = true,
                acidicPrecursorName = "PIPES, free acid",
                acidicPrecursorMw = 302.37,
                basicPrecursorName = "PIPES, disodium salt",
                basicPrecursorMw = 346.33
            ),
            BufferRecipe(
                id = "benzoate",
                name = "benzoate buffer",
                componentA = "benzoic acid",
                componentB = "sodium benzoate",
                pKas = listOf(4.20),
                defaultMwA = 122.12,
                defaultMwB = 144.11,
                minPh = 3.2,
                maxPh = 5.2,
                isComponentAAcid = true
            ),
            BufferRecipe(
                id = "phosphate",
                name = "phosphate buffer",
                componentA = "sodium dihydrogenphosphate",
                componentB = "disodium hydrogenphosphate",
                pKas = listOf(2.15, 7.20, 12.35),
                defaultMwA = 119.98,
                defaultMwB = 141.96,
                minPh = 1.2,
                maxPh = 13.4,
                isComponentAAcid = true,
                defaultPka = 7.20
            ),
            BufferRecipe(
                id = "bes",
                name = "BES buffer",
                componentA = "BES free acid",
                componentB = "BES sodium salt",
                pKas = listOf(7.10),
                defaultMwA = 213.25,
                defaultMwB = 235.23,
                minPh = 6.4,
                maxPh = 7.8,
                isComponentAAcid = true
            ),
            BufferRecipe(
                id = "hepes",
                name = "HEPES buffer",
                componentA = "HEPES acid",
                componentB = "sodium hydroxide",
                pKas = listOf(7.50),
                defaultMwA = 238.30,
                defaultMwB = 40.00,
                minPh = 6.8,
                maxPh = 8.2,
                isComponentAAcid = true,
                acidicPrecursorName = "HEPES, free acid",
                acidicPrecursorMw = 238.30,
                basicPrecursorName = "HEPES, sodium salt",
                basicPrecursorMw = 260.28
            ),
            BufferRecipe(
                id = "ethanolamine",
                name = "ethanolamine buffer",
                componentA = "ethanolamine",
                componentB = "hydrochloric acid",
                pKas = listOf(9.50),
                defaultMwA = 61.08,
                defaultMwB = 36.46,
                minPh = 8.5,
                maxPh = 10.5,
                isComponentAAcid = false,
                acidicPrecursorName = "ethanolamine hydrochloride",
                acidicPrecursorMw = 97.54,
                basicPrecursorName = "ethanolamine, free base",
                basicPrecursorMw = 61.08
            ),
            BufferRecipe(
                id = "borate",
                name = "borate buffer",
                componentA = "boric acid",
                componentB = "sodium hydroxide",
                pKas = listOf(9.24, 12.74),
                defaultMwA = 61.83,
                defaultMwB = 40.00,
                minPh = 8.2,
                maxPh = 13.7,
                isComponentAAcid = true,
                defaultPka = 9.24,
                acidicPrecursorName = "boric acid",
                acidicPrecursorMw = 61.83,
                basicPrecursorName = "sodium tetraborate decahydrate (borax)",
                basicPrecursorMw = 381.37
            ),
            BufferRecipe(
                id = "aces",
                name = "ACES buffer",
                componentA = "ACES free acid",
                componentB = "ACES potassium salt",
                pKas = listOf(6.90),
                defaultMwA = 182.20,
                defaultMwB = 220.29,
                minPh = 6.1,
                maxPh = 7.5,
                isComponentAAcid = true
            ),
            BufferRecipe(
                id = "mes",
                name = "MES buffer",
                componentA = "MES, free acid",
                componentB = "MES, sodium salt",
                pKas = listOf(6.10),
                defaultMwA = 195.24,
                defaultMwB = 217.22,
                minPh = 5.5,
                maxPh = 6.7,
                isComponentAAcid = true
            ),
            BufferRecipe(
                id = "acetate",
                name = "acetate buffer",
                componentA = "acetic acid",
                componentB = "solid sodium acetate",
                pKas = listOf(4.76),
                defaultMwA = 60.05,
                defaultMwB = 82.03,
                minPh = 3.7,
                maxPh = 5.6,
                isComponentAAcid = true
            ),
            BufferRecipe(
                id = "glycine",
                name = "glycine buffer",
                componentA = "glycine",
                componentB = "hydrochloric acid",
                pKas = listOf(2.35, 9.60),
                defaultMwA = 75.07,
                defaultMwB = 36.46,
                minPh = 1.4,
                maxPh = 10.6,
                isComponentAAcid = false,
                defaultPka = 2.35,
                acidicPrecursorName = "glycine hydrochloride",
                acidicPrecursorMw = 111.53,
                basicPrecursorName = "glycine (zwitterion / sodium salt)",
                basicPrecursorMw = 75.07
            ),
            BufferRecipe(
                id = "imidazole",
                name = "imidazole buffer",
                componentA = "imidazole",
                componentB = "hydrochloric acid",
                pKas = listOf(7.00),
                defaultMwA = 68.08,
                defaultMwB = 36.46,
                minPh = 6.2,
                maxPh = 7.8,
                isComponentAAcid = false,
                acidicPrecursorName = "imidazole hydrochloride",
                acidicPrecursorMw = 104.54,
                basicPrecursorName = "imidazole, free base",
                basicPrecursorMw = 68.08
            ),
            BufferRecipe(
                id = "mops",
                name = "MOPS buffer",
                componentA = "MOPS, free acid",
                componentB = "MOPS, sodium salt",
                pKas = listOf(7.20),
                defaultMwA = 209.26,
                defaultMwB = 231.25,
                minPh = 6.5,
                maxPh = 7.9,
                isComponentAAcid = true,
                acidicPrecursorName = "MOPS, free acid",
                acidicPrecursorMw = 209.26,
                basicPrecursorName = "MOPS, sodium salt",
                basicPrecursorMw = 231.25
            ),
            BufferRecipe(
                id = "tricine",
                name = "tricine buffer",
                componentA = "tricine, free acid",
                componentB = "tricine, sodium salt",
                pKas = listOf(8.15),
                defaultMwA = 179.17,
                defaultMwB = 201.15,
                minPh = 7.4,
                maxPh = 8.8,
                isComponentAAcid = true,
                acidicPrecursorName = "tricine, free acid",
                acidicPrecursorMw = 179.17,
                basicPrecursorName = "tricine, sodium salt",
                basicPrecursorMw = 201.15
            ),
            BufferRecipe(
                id = "tes",
                name = "TES buffer",
                componentA = "TES, free acid",
                componentB = "TES, sodium salt",
                pKas = listOf(7.50),
                defaultMwA = 229.25,
                defaultMwB = 251.23,
                minPh = 6.8,
                maxPh = 8.2,
                isComponentAAcid = true,
                acidicPrecursorName = "TES, free acid",
                acidicPrecursorMw = 229.25,
                basicPrecursorName = "TES, sodium salt",
                basicPrecursorMw = 251.23
            ),
            BufferRecipe(
                id = "taps",
                name = "TAPS buffer",
                componentA = "TAPS, free acid",
                componentB = "TAPS, sodium salt",
                pKas = listOf(8.40),
                defaultMwA = 243.28,
                defaultMwB = 265.26,
                minPh = 7.7,
                maxPh = 9.1,
                isComponentAAcid = true,
                acidicPrecursorName = "TAPS, free acid",
                acidicPrecursorMw = 243.28,
                basicPrecursorName = "TAPS, sodium salt",
                basicPrecursorMw = 265.26
            ),
            BufferRecipe(
                id = "caps",
                name = "CAPS buffer",
                componentA = "CAPS, free acid",
                componentB = "CAPS, sodium salt",
                pKas = listOf(10.40),
                defaultMwA = 221.32,
                defaultMwB = 243.30,
                minPh = 9.7,
                maxPh = 11.1,
                isComponentAAcid = true,
                acidicPrecursorName = "CAPS, free acid",
                acidicPrecursorMw = 221.32,
                basicPrecursorName = "CAPS, sodium salt",
                basicPrecursorMw = 243.30
            ),
            BufferRecipe(
                id = "ada",
                name = "ADA buffer",
                componentA = "ADA, free acid",
                componentB = "ADA, disodium salt",
                pKas = listOf(6.60),
                defaultMwA = 190.15,
                defaultMwB = 234.12,
                minPh = 6.0,
                maxPh = 7.2,
                isComponentAAcid = true,
                acidicPrecursorName = "ADA, free acid",
                acidicPrecursorMw = 190.15,
                basicPrecursorName = "ADA, monosodium salt",
                basicPrecursorMw = 212.13
            ),
            BufferRecipe(
                id = "tapso",
                name = "TAPSO buffer",
                componentA = "TAPSO, free acid",
                componentB = "TAPSO, sodium salt",
                pKas = listOf(7.60),
                defaultMwA = 259.28,
                defaultMwB = 281.26,
                minPh = 7.0,
                maxPh = 8.2,
                isComponentAAcid = true,
                acidicPrecursorName = "TAPSO, free acid",
                acidicPrecursorMw = 259.28,
                basicPrecursorName = "TAPSO, sodium salt",
                basicPrecursorMw = 281.26
            ),
            BufferRecipe(
                id = "dipso",
                name = "DIPSO buffer",
                componentA = "DIPSO, free acid",
                componentB = "DIPSO, sodium salt",
                pKas = listOf(7.60),
                defaultMwA = 243.28,
                defaultMwB = 265.26,
                minPh = 7.0,
                maxPh = 8.2,
                isComponentAAcid = true,
                acidicPrecursorName = "DIPSO, free acid",
                acidicPrecursorMw = 243.28,
                basicPrecursorName = "DIPSO, sodium salt",
                basicPrecursorMw = 265.26
            ),
            BufferRecipe(
                id = "heppso",
                name = "HEPPSO buffer",
                componentA = "HEPPSO, free acid",
                componentB = "HEPPSO, sodium salt",
                pKas = listOf(7.80),
                defaultMwA = 268.33,
                defaultMwB = 290.31,
                minPh = 7.1,
                maxPh = 8.5,
                isComponentAAcid = true,
                acidicPrecursorName = "HEPPSO, free acid",
                acidicPrecursorMw = 268.33,
                basicPrecursorName = "HEPPSO, sodium salt",
                basicPrecursorMw = 290.31
            ),
            BufferRecipe(
                id = "ampso",
                name = "AMPSO buffer",
                componentA = "AMPSO, free acid",
                componentB = "AMPSO, sodium salt",
                pKas = listOf(9.00),
                defaultMwA = 227.28,
                defaultMwB = 249.26,
                minPh = 8.3,
                maxPh = 9.7,
                isComponentAAcid = true,
                acidicPrecursorName = "AMPSO, free acid",
                acidicPrecursorMw = 227.28,
                basicPrecursorName = "AMPSO, sodium salt",
                basicPrecursorMw = 249.26
            ),
            BufferRecipe(
                id = "capso",
                name = "CAPSO buffer",
                componentA = "CAPSO, free acid",
                componentB = "CAPSO, sodium salt",
                pKas = listOf(9.60),
                defaultMwA = 237.32,
                defaultMwB = 259.30,
                minPh = 8.9,
                maxPh = 10.3,
                isComponentAAcid = true,
                acidicPrecursorName = "CAPSO, free acid",
                acidicPrecursorMw = 237.32,
                basicPrecursorName = "CAPSO, sodium salt",
                basicPrecursorMw = 259.30
            ),
            BufferRecipe(
                id = "cabs",
                name = "CABS buffer",
                componentA = "CABS, free acid",
                componentB = "CABS, sodium salt",
                pKas = listOf(10.70),
                defaultMwA = 235.34,
                defaultMwB = 257.32,
                minPh = 10.0,
                maxPh = 11.4,
                isComponentAAcid = true,
                acidicPrecursorName = "CABS, free acid",
                acidicPrecursorMw = 235.34,
                basicPrecursorName = "CABS, sodium salt",
                basicPrecursorMw = 257.32
            ),
            BufferRecipe(
                id = "bis_tris",
                name = "Bis-Tris buffer",
                componentA = "Bis-Tris, free base",
                componentB = "Bis-Tris hydrochloride",
                pKas = listOf(6.50),
                defaultMwA = 209.24,
                defaultMwB = 245.70,
                minPh = 5.8,
                maxPh = 7.2,
                isComponentAAcid = false,
                acidicPrecursorName = "Bis-Tris hydrochloride",
                acidicPrecursorMw = 245.70,
                basicPrecursorName = "Bis-Tris, free base",
                basicPrecursorMw = 209.24
            ),
            BufferRecipe(
                id = "bis_tris_propane",
                name = "Bis-Tris propane buffer",
                componentA = "Bis-Tris propane, free base",
                componentB = "hydrochloric acid",
                pKas = listOf(6.80, 9.00),
                defaultMwA = 282.34,
                defaultMwB = 36.46,
                minPh = 6.3,
                maxPh = 9.5,
                isComponentAAcid = false,
                defaultPka = 6.80,
                acidicPrecursorName = "Bis-Tris propane dihydrochloride",
                acidicPrecursorMw = 355.26,
                basicPrecursorName = "Bis-Tris propane, free base",
                basicPrecursorMw = 282.34
            ),
            BufferRecipe(
                id = "pbs",
                name = "PBS (phosphate-buffered saline)",
                componentA = "potassium dihydrogenphosphate (KH2PO4)",
                componentB = "disodium hydrogenphosphate (Na2HPO4)",
                pKas = listOf(2.15, 7.20, 12.35),
                defaultMwA = 136.09,
                defaultMwB = 141.96,
                minPh = 6.5,
                maxPh = 7.9,
                isComponentAAcid = true,
                defaultPka = 7.20,
                acidicPrecursorName = "potassium dihydrogenphosphate (KH2PO4)",
                acidicPrecursorMw = 136.09,
                basicPrecursorName = "disodium hydrogenphosphate (Na2HPO4)",
                basicPrecursorMw = 141.96
            ),
            BufferRecipe(
                id = "tbs",
                name = "TBS (Tris-buffered saline)",
                componentA = "Tris, free base",
                componentB = "Tris hydrochloride",
                pKas = listOf(8.06),
                defaultMwA = 121.14,
                defaultMwB = 157.60,
                minPh = 7.2,
                maxPh = 8.2,
                isComponentAAcid = false,
                acidicPrecursorName = "Tris hydrochloride",
                acidicPrecursorMw = 157.60,
                basicPrecursorName = "Tris, free base",
                basicPrecursorMw = 121.14
            ),
            BufferRecipe(
                id = "tae",
                name = "TAE buffer",
                componentA = "Tris, free base",
                componentB = "glacial acetic acid",
                pKas = listOf(4.76, 8.06),
                defaultMwA = 121.14,
                defaultMwB = 60.05,
                minPh = 7.6,
                maxPh = 8.5,
                isComponentAAcid = false,
                defaultPka = 8.06,
                acidicPrecursorName = "Tris acetate",
                acidicPrecursorMw = 181.19,
                basicPrecursorName = "Tris, free base",
                basicPrecursorMw = 121.14
            ),
            BufferRecipe(
                id = "carbonate",
                name = "carbonate-bicarbonate buffer",
                componentA = "sodium bicarbonate (NaHCO3)",
                componentB = "sodium carbonate (Na2CO3, anhydrous)",
                pKas = listOf(6.35, 10.33),
                defaultMwA = 84.01,
                defaultMwB = 105.99,
                minPh = 5.4,
                maxPh = 11.3,
                isComponentAAcid = true,
                defaultPka = 10.33,
                acidicPrecursorName = "sodium bicarbonate (NaHCO3)",
                acidicPrecursorMw = 84.01,
                basicPrecursorName = "sodium carbonate (Na2CO3, anhydrous)",
                basicPrecursorMw = 105.99
            ),
            BufferRecipe(
                id = "succinate",
                name = "succinate buffer",
                componentA = "succinic acid",
                componentB = "disodium succinate (anhydrous)",
                pKas = listOf(4.21, 5.64),
                defaultMwA = 118.09,
                defaultMwB = 162.05,
                minPh = 3.2,
                maxPh = 6.6,
                isComponentAAcid = true,
                defaultPka = 5.64,
                acidicPrecursorName = "succinic acid",
                acidicPrecursorMw = 118.09,
                basicPrecursorName = "disodium succinate (anhydrous)",
                basicPrecursorMw = 162.05
            ),
            BufferRecipe(
                id = "formate",
                name = "formate buffer",
                componentA = "formic acid",
                componentB = "sodium formate",
                pKas = listOf(3.75),
                defaultMwA = 46.03,
                defaultMwB = 68.01,
                minPh = 2.8,
                maxPh = 4.8,
                isComponentAAcid = true,
                acidicPrecursorName = "formic acid",
                acidicPrecursorMw = 46.03,
                basicPrecursorName = "sodium formate",
                basicPrecursorMw = 68.01
            ),
            BufferRecipe(
                id = "cacodylate",
                name = "cacodylate buffer",
                componentA = "cacodylic acid",
                componentB = "sodium cacodylate trihydrate",
                pKas = listOf(6.27),
                defaultMwA = 138.00,
                defaultMwB = 214.03,
                minPh = 5.0,
                maxPh = 7.4,
                isComponentAAcid = true,
                acidicPrecursorName = "cacodylic acid",
                acidicPrecursorMw = 138.00,
                basicPrecursorName = "sodium cacodylate trihydrate",
                basicPrecursorMw = 214.03
            ),
            BufferRecipe(
                id = "histidine",
                name = "histidine buffer",
                componentA = "L-histidine monohydrochloride monohydrate",
                componentB = "L-histidine, free base",
                pKas = listOf(1.82, 6.00, 9.17),
                defaultMwA = 209.63,
                defaultMwB = 155.15,
                minPh = 5.0,
                maxPh = 7.0,
                isComponentAAcid = true,
                defaultPka = 6.00,
                acidicPrecursorName = "L-histidine monohydrochloride monohydrate",
                acidicPrecursorMw = 209.63,
                basicPrecursorName = "L-histidine, free base",
                basicPrecursorMw = 155.15
            ),
            BufferRecipe(
                id = "phthalate",
                name = "phthalate buffer",
                componentA = "potassium hydrogen phthalate (KHP)",
                componentB = "dipotassium phthalate",
                pKas = listOf(2.95, 5.41),
                defaultMwA = 204.22,
                defaultMwB = 242.31,
                minPh = 2.2,
                maxPh = 6.2,
                isComponentAAcid = true,
                defaultPka = 5.41,
                acidicPrecursorName = "potassium hydrogen phthalate (KHP)",
                acidicPrecursorMw = 204.22,
                basicPrecursorName = "dipotassium phthalate",
                basicPrecursorMw = 242.31
            ),
            BufferRecipe(
                id = "tartrate",
                name = "tartrate buffer",
                componentA = "L-(+)-tartaric acid",
                componentB = "disodium L-tartrate dihydrate",
                pKas = listOf(2.98, 4.34),
                defaultMwA = 150.09,
                defaultMwB = 230.08,
                minPh = 2.0,
                maxPh = 5.3,
                isComponentAAcid = true,
                defaultPka = 4.34,
                acidicPrecursorName = "L-(+)-tartaric acid",
                acidicPrecursorMw = 150.09,
                basicPrecursorName = "disodium L-tartrate dihydrate",
                basicPrecursorMw = 230.08
            ),
            BufferRecipe(
                id = "oxalate",
                name = "oxalate buffer",
                componentA = "oxalic acid dihydrate",
                componentB = "sodium oxalate",
                pKas = listOf(1.25, 4.14),
                defaultMwA = 126.07,
                defaultMwB = 134.00,
                minPh = 1.2,
                maxPh = 5.2,
                isComponentAAcid = true,
                defaultPka = 4.14,
                acidicPrecursorName = "oxalic acid dihydrate",
                acidicPrecursorMw = 126.07,
                basicPrecursorName = "sodium oxalate",
                basicPrecursorMw = 134.00
            ),
            BufferRecipe(
                id = "ampd",
                name = "AMPD buffer",
                componentA = "AMPD, free base",
                componentB = "AMPD hydrochloride",
                pKas = listOf(8.80),
                defaultMwA = 105.14,
                defaultMwB = 141.60,
                minPh = 7.8,
                maxPh = 9.7,
                isComponentAAcid = false,
                acidicPrecursorName = "AMPD hydrochloride",
                acidicPrecursorMw = 141.60,
                basicPrecursorName = "AMPD, free base",
                basicPrecursorMw = 105.14
            ),
            BufferRecipe(
                id = "amp",
                name = "AMP (2-amino-2-methyl-1-propanol) buffer",
                componentA = "AMP, free base",
                componentB = "AMP hydrochloride",
                pKas = listOf(9.70),
                defaultMwA = 89.14,
                defaultMwB = 125.60,
                minPh = 8.7,
                maxPh = 10.7,
                isComponentAAcid = false,
                acidicPrecursorName = "AMP hydrochloride",
                acidicPrecursorMw = 125.60,
                basicPrecursorName = "AMP, free base",
                basicPrecursorMw = 89.14
            )
        )
    }
}
