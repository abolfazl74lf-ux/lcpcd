package com.example.ui.wellness.tracker

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.ln
import kotlin.math.max

data class CaffeineLogEntry(
    val id: Long = System.currentTimeMillis(),
    val name: String,
    val caffeineMg: Double,
    val timestampMs: Long = System.currentTimeMillis()
)

data class CaffeinePreset(
    val id: String,
    val name: String,
    val caffeineMg: Double,
    val description: String
)

val CAFFEINE_PRESETS = listOf(
    CaffeinePreset("espresso", "Espresso Shot", 65.0, "Single 30 mL shot"),
    CaffeinePreset("drip", "Drip / Filter Coffee", 120.0, "Standard 250 mL mug"),
    CaffeinePreset("coldbrew", "Cold Brew / V60", 180.0, "Concentrated 350 mL brew"),
    CaffeinePreset("blacktea", "Black Tea / Earl Grey", 50.0, "Steeped 250 mL cup"),
    CaffeinePreset("greentea", "Green Tea / Matcha", 35.0, "Steeped 200 mL cup"),
    CaffeinePreset("energy", "Energy Drink", 160.0, "Standard 250-350 mL can")
)

data class CaffeineHydrationUiState(
    // Hydration
    val waterIntakeMl: Int = 750,
    val waterGoalMl: Int = 2500,
    val waterHistory: List<Int> = listOf(250, 500),

    // Caffeine
    val caffeineLogs: List<CaffeineLogEntry> = listOf(
        CaffeineLogEntry(
            id = 1L,
            name = "Morning Drip Coffee",
            caffeineMg = 120.0,
            timestampMs = System.currentTimeMillis() - (4 * 3600 * 1000L) // 4 hours ago
        )
    ),
    val totalCaffeineConsumedTodayMg: Double = 120.0,
    val activeSystemicCaffeineMg: Double = 68.9,
    val sleepReadinessHoursRemaining: Double = 0.0,
    val fdaSafetyLimitMg: Double = 400.0
)

class CaffeineHydrationViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(CaffeineHydrationUiState())
    val uiState: StateFlow<CaffeineHydrationUiState> = _uiState.asStateFlow()

    init {
        recalculateCaffeineMetrics()
    }

    // Hydration Actions
    fun addWater(amountMl: Int) {
        _uiState.update { current ->
            val nextIntake = current.waterIntakeMl + amountMl
            val nextHistory = current.waterHistory + amountMl
            current.copy(waterIntakeMl = nextIntake, waterHistory = nextHistory)
        }
    }

    fun undoLastWater() {
        _uiState.update { current ->
            if (current.waterHistory.isNotEmpty()) {
                val last = current.waterHistory.last()
                val nextHistory = current.waterHistory.dropLast(1)
                val nextIntake = max(0, current.waterIntakeMl - last)
                current.copy(waterIntakeMl = nextIntake, waterHistory = nextHistory)
            } else {
                current
            }
        }
    }

    fun setWaterGoal(goalMl: Int) {
        _uiState.update { it.copy(waterGoalMl = goalMl.coerceAtLeast(500)) }
    }

    fun resetWater() {
        _uiState.update { it.copy(waterIntakeMl = 0, waterHistory = emptyList()) }
    }

    // Caffeine Actions
    fun logCaffeinePreset(preset: CaffeinePreset) {
        logCustomCaffeine(preset.name, preset.caffeineMg)
    }

    fun logCustomCaffeine(name: String, mg: Double) {
        val entry = CaffeineLogEntry(
            name = name,
            caffeineMg = mg,
            timestampMs = System.currentTimeMillis()
        )
        _uiState.update { current ->
            current.copy(caffeineLogs = current.caffeineLogs + entry)
        }
        recalculateCaffeineMetrics()
    }

    fun removeCaffeineEntry(id: Long) {
        _uiState.update { current ->
            current.copy(caffeineLogs = current.caffeineLogs.filter { it.id != id })
        }
        recalculateCaffeineMetrics()
    }

    fun resetCaffeine() {
        _uiState.update { current ->
            current.copy(caffeineLogs = emptyList())
        }
        recalculateCaffeineMetrics()
    }

    private fun recalculateCaffeineMetrics() {
        val now = System.currentTimeMillis()
        val halfLifeHours = 5.0

        val logs = _uiState.value.caffeineLogs
        val totalToday = logs.sumOf { it.caffeineMg }

        var activeMg = 0.0
        for (log in logs) {
            val deltaHours = max(0.0, (now - log.timestampMs) / (1000.0 * 3600.0))
            // C(t) = C0 * 0.5^(t / half_life)
            val decay = Math.pow(0.5, deltaHours / halfLifeHours)
            activeMg += log.caffeineMg * decay
        }

        // Sleep readiness: Safe restorative sleep threshold is approx < 25 mg in bloodstream
        // 25 = Active * (0.5)^(t / 5)
        // ln(25 / Active) = (t / 5) * ln(0.5)
        // t = 5 * ln(Active / 25) / ln(2)
        val sleepHours = if (activeMg > 25.0) {
            (halfLifeHours * ln(activeMg / 25.0) / ln(2.0)).coerceAtLeast(0.0)
        } else {
            0.0
        }

        _uiState.update { current ->
            current.copy(
                totalCaffeineConsumedTodayMg = totalToday,
                activeSystemicCaffeineMg = activeMg,
                sleepReadinessHoursRemaining = sleepHours
            )
        }
    }
}
