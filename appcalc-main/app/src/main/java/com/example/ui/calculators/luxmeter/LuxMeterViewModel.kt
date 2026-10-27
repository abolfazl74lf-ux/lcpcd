package com.example.ui.calculators.luxmeter

import android.app.Application
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.DatabaseProvider
import com.example.data.db.LuxMeasurementEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.log2

class LuxMeterViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = DatabaseProvider.getDatabase(application).luxMeasurementDao()
    private val sensorManager = application.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val lightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)

    val savedMeasurements: StateFlow<List<LuxMeasurementEntity>> = dao.getAllMeasurements()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _lux = MutableStateFlow(0f)
    val lux: StateFlow<Float> = _lux.asStateFlow()

    private val _footCandle = MutableStateFlow(0f)
    val footCandle: StateFlow<Float> = _footCandle.asStateFlow()

    private val _ev = MutableStateFlow(0f)
    val ev: StateFlow<Float> = _ev.asStateFlow()

    private val _category = MutableStateFlow("Dark/Night")
    val category: StateFlow<String> = _category.asStateFlow()

    private val _hasSensor = MutableStateFlow(lightSensor != null)
    val hasSensor: StateFlow<Boolean> = _hasSensor.asStateFlow()

    private val sensorEventListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent?) {
            if (event?.sensor?.type == Sensor.TYPE_LIGHT) {
                val currentLux = event.values[0]
                _lux.value = currentLux
                _footCandle.value = currentLux / 10.764f
                _ev.value = if (currentLux > 0f) log2(currentLux / 2.5f) else 0f
                _category.value = when {
                    currentLux <= 50 -> "Dark/Night"
                    currentLux <= 200 -> "Dim lighting"
                    currentLux <= 1000 -> "Office/Normal room"
                    currentLux <= 10000 -> "Overcast day"
                    else -> "Direct Sunlight"
                }
            }
        }
        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    }

    fun startListening() {
        lightSensor?.let {
            sensorManager.registerListener(sensorEventListener, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    fun stopListening() {
        sensorManager.unregisterListener(sensorEventListener)
    }

    fun saveCurrentReading(title: String = "Untitled Sample") {
        viewModelScope.launch {
            val entity = LuxMeasurementEntity(
                title = title.ifBlank { "Untitled Sample" },
                lux = _lux.value,
                category = _category.value,
                footCandle = _footCandle.value,
                exposureValue = _ev.value,
                timestamp = System.currentTimeMillis()
            )
            dao.insert(entity)
        }
    }

    fun deleteMeasurement(id: Long) {
        viewModelScope.launch {
            dao.deleteById(id)
        }
    }

    fun updateMeasurementTitle(id: Long, newTitle: String) {
        val trimmed = newTitle.trim().ifBlank { "Untitled Sample" }
        viewModelScope.launch {
            dao.updateTitle(id, trimmed)
        }
    }
}
