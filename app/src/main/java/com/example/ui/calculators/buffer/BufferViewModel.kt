package com.example.ui.calculators.buffer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlin.math.pow

data class BufferRecipe(
    val id: String,
    val name: String, 
    val componentA: String, 
    val componentB: String, 
    val pKa: Double, 
    val defaultMwA: Double, 
    val defaultMwB: Double,
    val minPh: Double,
    val maxPh: Double,
    val isComponentAAcid: Boolean = true
)

data class BufferUiState(
    val buffer: BufferRecipe? = null,
    val massA: String = "",
    val massB: String = "",
    val bufferCapacity: String = "",
    val isOptimalRange: Boolean = true,
    val isCalculated: Boolean = false
)

class BufferViewModel : ViewModel() {
    private val _bufferId = MutableStateFlow<String?>(null)
    val volume = MutableStateFlow("1.0") // Liters
    val molarity = MutableStateFlow("0.1") // Molar
    val targetPh = MutableStateFlow("")
    val customMwA = MutableStateFlow("")
    val customMwB = MutableStateFlow("")

    fun setBuffer(id: String) {
        _bufferId.value = id
        val buffer = bufferDatabase.find { it.id == id }
        if (buffer != null) {
            targetPh.value = buffer.pKa.toString()
            customMwA.value = buffer.defaultMwA.toString()
            customMwB.value = buffer.defaultMwB.toString()
        }
    }

    val uiState = combine(
        _bufferId, volume, molarity, targetPh, customMwA, customMwB
    ) { args ->
        val id = args[0] as String?
        val volStr = args[1] as String
        val molStr = args[2] as String
        val phStr = args[3] as String
        val mwAStr = args[4] as String
        val mwBStr = args[5] as String

        val buffer = bufferDatabase.find { it.id == id }
        if (buffer == null) return@combine BufferUiState()

        val vol = volStr.toDoubleOrNull()
        val mol = molStr.toDoubleOrNull()
        val ph = phStr.toDoubleOrNull()
        val mwA = mwAStr.toDoubleOrNull() ?: buffer.defaultMwA
        val mwB = mwBStr.toDoubleOrNull() ?: buffer.defaultMwB

        if (vol != null && mol != null && ph != null && vol > 0 && mol > 0) {
            // Ratio (R) = 10 ^ (Target pH - pKa)
            val ratio = 10.0.pow(ph - buffer.pKa)
            
            // Concentration of Base = (Target Molarity * R) / (1 + R)
            // Concentration of Acid = Target Molarity / (1 + R)
            val baseConc = (mol * ratio) / (1.0 + ratio)
            val acidConc = mol / (1.0 + ratio)

            val concA = if (buffer.isComponentAAcid) acidConc else baseConc
            val concB = if (buffer.isComponentAAcid) baseConc else acidConc

            // Mass (g) = Concentration * Final Volume * MW
            val massA = concA * vol * mwA
            val massB = concB * vol * mwB

            // Buffer Capacity (β)
            val ka = 10.0.pow(-buffer.pKa)
            val h = 10.0.pow(-ph)
            val capacity = 2.303 * mol * (ka * h) / (ka + h).pow(2)
            val optimal = ph >= buffer.minPh && ph <= buffer.maxPh

            BufferUiState(
                buffer = buffer,
                massA = format(massA),
                massB = format(massB),
                bufferCapacity = format(capacity),
                isOptimalRange = optimal,
                isCalculated = true
            )
        } else {
            BufferUiState(buffer = buffer, isCalculated = false)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BufferUiState())

    private fun format(value: Double): String {
        return if (value < 0.01 || value > 10000) {
            String.format("%.4e", value)
        } else {
            String.format("%.4f", value).trimEnd('0').trimEnd('.')
        }
    }

    companion object {
        val bufferDatabase = listOf(
            BufferRecipe("popso", "POPSO buffer", "POPSO, free acid", "POPSO, disodium salt", 7.8, 362.38, 406.34, 7.2, 8.5, true),
            BufferRecipe("malate", "malate buffer", "malic acid", "sodium hydroxide", 5.11, 134.09, 40.00, 2.4, 6.0, true),
            BufferRecipe("citrate", "citrate buffer 4.8", "sodium dihydrogencitrate", "disodium hydrogencitrate", 4.76, 214.11, 236.09, 3.0, 6.2, true),
            BufferRecipe("maleate", "maleate buffer 6.3", "maleic acid", "disodium maleate", 6.23, 116.07, 160.04, 5.2, 7.2, true),
            BufferRecipe("hepps", "HEPPS buffer", "HEPPS, free acid", "sodium hydroxide", 8.00, 252.33, 40.00, 7.3, 8.7, true),
            BufferRecipe("tris", "Tris buffer", "Tris, free base", "hydrochloric acid", 8.06, 121.14, 36.46, 7.0, 9.0, false),
            BufferRecipe("tbe", "TBE buffer", "Tris, free base", "boric acid", 8.06, 121.14, 61.83, 7.0, 8.5, false),
            BufferRecipe("bicine", "bicine buffer", "bicine, free acid", "sodium hydroxide", 8.35, 163.17, 40.00, 7.6, 9.0, true),
            BufferRecipe("mopso", "MOPSO buffer", "MOPSO, free acid", "MOPSO, sodium salt", 6.90, 225.26, 247.24, 6.2, 7.6, true),
            BufferRecipe("ches", "CHES buffer", "CHES, free acid", "sodium hydroxide", 9.30, 207.29, 40.00, 8.6, 10.0, true),
            BufferRecipe("pipes", "PIPES buffer", "PIPES, free acid", "sodium hydroxide", 6.80, 302.37, 40.00, 6.1, 7.5, true),
            BufferRecipe("benzoate", "benzoate buffer", "benzoic acid", "sodium benzoate", 4.20, 122.12, 144.11, 3.2, 5.2, true),
            BufferRecipe("phosphate", "phosphate buffer 7.2", "sodium dihydrogenphosphate", "disodium hydrogenphosphate", 7.20, 119.98, 141.96, 5.8, 8.0, true),
            BufferRecipe("bes", "BES buffer", "BES free acid", "BES sodium salt", 7.10, 213.25, 235.23, 6.4, 7.8, true),
            BufferRecipe("hepes", "HEPES buffer", "HEPES acid", "sodium hydroxide", 7.50, 238.30, 40.00, 6.8, 8.2, true),
            BufferRecipe("ethanolamine", "ethanolamine buffer", "ethanolamine", "hydrochloric acid", 9.50, 61.08, 36.46, 8.5, 10.5, false),
            BufferRecipe("borate", "borate buffer", "boric acid", "sodium hydroxide", 9.24, 61.83, 40.00, 8.2, 10.2, true),
            BufferRecipe("aces", "ACES buffer", "ACES free acid", "ACES potassium salt", 6.90, 182.20, 220.29, 6.1, 7.5, true),
            BufferRecipe("mes", "MES buffer", "MES, free acid", "MES, sodium salt", 6.10, 195.24, 217.22, 5.5, 6.7, true),
            BufferRecipe("acetate", "acetate buffer", "acetic acid", "solid sodium acetate", 4.76, 60.05, 82.03, 3.7, 5.6, true),
            BufferRecipe("glycine", "glycine buffer", "glycine", "hydrochloric acid", 2.35, 75.07, 36.46, 2.2, 3.6, false),
            BufferRecipe("imidazole", "imidazole buffer", "imidazole", "hydrochloric acid", 7.00, 68.08, 36.46, 6.2, 7.8, false)
        )
    }
}
